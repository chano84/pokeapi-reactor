package com.betwarrior.trainer.infrastructure.persistence;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.UUID;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.dao.DataIntegrityViolationException;

import com.betwarrior.trainer.application.port.PokemonRepository;
import com.betwarrior.trainer.application.port.TrainerRepository;
import com.betwarrior.trainer.domain.error.ConcurrentUpdate;
import com.betwarrior.trainer.domain.pokemon.AbilityRef;
import com.betwarrior.trainer.domain.pokemon.OwnedPokemon;
import com.betwarrior.trainer.domain.pokemon.SpeciesRef;
import com.betwarrior.trainer.domain.storage.Location;
import com.betwarrior.trainer.domain.storage.Placement;
import com.betwarrior.trainer.domain.trainer.StorageCapacity;
import com.betwarrior.trainer.domain.trainer.Trainer;
import com.betwarrior.trainer.domain.trainer.TrainerId;
import com.betwarrior.trainer.domain.trainer.TrainerName;
import com.betwarrior.trainer.support.Pokemons;
import com.betwarrior.trainer.support.PostgresTestBase;

import reactor.core.publisher.Mono;
import reactor.test.StepVerifier;

class PokemonPersistenceAdapterIT extends PostgresTestBase {

	@Autowired
	PokemonRepository pokemons;

	@Autowired
	TrainerRepository trainers;

	private TrainerId owner;

	@BeforeEach
	void createOwner() {
		owner = trainers.insert(Trainer.register(new TrainerName("Ash"), StorageCapacity.withBox(30))).block().id();
	}

	@Test
	void roundTripsEveryField() {
		var pikachu = Pokemons.pikachu(owner, new Placement(Location.TEAM, 1));

		StepVerifier.create(pokemons.insert(pikachu).then(pokemons.findByOwnerAndId(owner, pikachu.id())))
				.assertNext(found -> assertThat(found).isEqualTo(pikachu))
				.verifyComplete();
	}

	@Test
	void doesNotFindAnotherTrainersPokemon() {
		var pikachu = pokemons.insert(Pokemons.pikachu(owner, new Placement(Location.TEAM, 1))).block();

		StepVerifier.create(pokemons.findByOwnerAndId(TrainerId.random(), pikachu.id())).verifyComplete();
	}

	@Test
	void listsOccupiedSlotsByLocation() {
		pokemons.insert(Pokemons.pikachu(owner, new Placement(Location.TEAM, 1))).block();
		pokemons.insert(Pokemons.pikachu(owner, new Placement(Location.TEAM, 3))).block();
		pokemons.insert(Pokemons.pikachu(owner, new Placement(Location.BOX, 2))).block();

		StepVerifier.create(pokemons.occupiedSlots(owner, Location.TEAM)).expectNext(java.util.Set.of(1, 3)).verifyComplete();
		StepVerifier.create(pokemons.occupiedSlots(owner, Location.BOX)).expectNext(java.util.Set.of(2)).verifyComplete();
	}

	@Test
	void databaseRejectsDuplicateSlotAsConcurrentUpdate() {
		pokemons.insert(Pokemons.pikachu(owner, new Placement(Location.TEAM, 1))).block();

		StepVerifier.create(pokemons.insert(Pokemons.pikachu(owner, new Placement(Location.TEAM, 1))))
				.expectError(ConcurrentUpdate.class)
				.verify();
	}

	@Test
	void updateChangesPlacementSpeciesAndAbilityOnly() {
		var pikachu = pokemons.insert(Pokemons.pikachu(owner, new Placement(Location.TEAM, 1))).block();
		var raichu = Pokemons.traits(new SpeciesRef(26, "raichu"), new AbilityRef("static", 1, false),
				pikachu.traits().moves());
		var changed = new OwnedPokemon(pikachu.id(), pikachu.owner(), raichu, new Placement(Location.BOX, 4),
				pikachu.capture());

		StepVerifier.create(pokemons.update(changed).then(pokemons.findByOwnerAndId(owner, pikachu.id())))
				.assertNext(found -> assertThat(found).isEqualTo(changed))
				.verifyComplete();
	}

	@Test
	void updateIntoATakenSlotIsConcurrentUpdate() {
		pokemons.insert(Pokemons.pikachu(owner, new Placement(Location.BOX, 1))).block();
		var other = pokemons.insert(Pokemons.pikachu(owner, new Placement(Location.TEAM, 1))).block();

		StepVerifier.create(pokemons.update(other.moveTo(new Placement(Location.BOX, 1))))
				.expectError(ConcurrentUpdate.class)
				.verify();
	}

	@Test
	void databaseRejectsEffortValuesAbove510EvenIfTheDomainIsBypassed() {
		StepVerifier.create(rawInsert("TEAM", 1, "252,252,7,0,0,0"))
				.expectError(DataIntegrityViolationException.class).verify();
	}

	@Test
	void databaseRejectsATeamSlotBeyondSixEvenIfTheDomainIsBypassed() {
		StepVerifier.create(rawInsert("TEAM", 7, "0,0,0,0,0,0"))
				.expectError(DataIntegrityViolationException.class).verify();
	}

	@Test
	void boxSlotsAreNotCappedByTheTable() {
		// El máximo del baúl depende de cada entrenador: lo aplica el dominio, no un CHECK fijo.
		StepVerifier.create(rawInsert("BOX", 7, "0,0,0,0,0,0")).verifyComplete();
	}

	/** INSERT directo, salteando el dominio, para probar las restricciones de la tabla. */
	private Mono<Void> rawInsert(String location, int slot, String effortValues) {
		return databaseClient.sql("""
				INSERT INTO owned_pokemon (id, owner_id, species_id, species_name, location, slot,
				  iv_hp, iv_attack, iv_defense, iv_sp_attack, iv_sp_defense, iv_speed,
				  ev_hp, ev_attack, ev_defense, ev_sp_attack, ev_sp_defense, ev_speed,
				  nature, ability_name, ability_slot, ability_hidden, gender, shiny, moves,
				  original_trainer, pokeball, caught_at, met_level, met_location)
				VALUES (:id, :owner, 25, 'pikachu', :location, :slot, 0,0,0,0,0,0, %s,
				  'HARDY', 'static', 1, false, 'MALE', false, ARRAY['tackle'],
				  :owner, 'poke-ball', now(), 5, 'route-1')
				""".formatted(effortValues))
				.bind("id", UUID.randomUUID())
				.bind("owner", owner.value())
				.bind("location", location)
				.bind("slot", (short) slot)
				.then();
	}
}
