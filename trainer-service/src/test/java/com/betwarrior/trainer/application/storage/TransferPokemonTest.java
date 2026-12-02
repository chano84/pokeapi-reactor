package com.betwarrior.trainer.application.storage;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import com.betwarrior.trainer.domain.error.AlreadyInLocation;
import com.betwarrior.trainer.domain.error.PokemonNotFound;
import com.betwarrior.trainer.domain.error.StorageFull;
import com.betwarrior.trainer.domain.error.TrainerNotFound;
import com.betwarrior.trainer.domain.pokemon.OwnedPokemon;
import com.betwarrior.trainer.domain.storage.Location;
import com.betwarrior.trainer.domain.storage.Placement;
import com.betwarrior.trainer.domain.trainer.StorageCapacity;
import com.betwarrior.trainer.domain.trainer.Trainer;
import com.betwarrior.trainer.domain.trainer.TrainerId;
import com.betwarrior.trainer.domain.trainer.TrainerName;
import com.betwarrior.trainer.support.DirectTransactions;
import com.betwarrior.trainer.support.InMemoryPokemonRepository;
import com.betwarrior.trainer.support.InMemoryTrainerRepository;
import com.betwarrior.trainer.support.Pokemons;

import reactor.test.StepVerifier;

class TransferPokemonTest {

	private final InMemoryTrainerRepository trainers = new InMemoryTrainerRepository();
	private final InMemoryPokemonRepository pokemons = new InMemoryPokemonRepository();
	private final TransferPokemon transfer = new TransferPokemon(trainers, pokemons, new DirectTransactions());

	private Trainer ash;

	@BeforeEach
	void createAsh() {
		ash = trainers.insert(Trainer.register(new TrainerName("Ash"), StorageCapacity.withBox(3))).block();
	}

	@Test
	void teamToBoxTakesTheLowestFreeBoxSlot() {
		var pikachu = at(Location.TEAM, 2);
		at(Location.BOX, 1);
		at(Location.BOX, 3);

		StepVerifier.create(transfer.transfer(ash.id(), pikachu.id(), Location.BOX))
				.assertNext(moved -> {
					assertThat(moved.id()).isEqualTo(pikachu.id());
					assertThat(moved.placement()).isEqualTo(new Placement(Location.BOX, 2));
					assertThat(moved.traits()).isEqualTo(pikachu.traits());
					assertThat(moved.capture()).isEqualTo(pikachu.capture());
				})
				.verifyComplete();
		assertThat(pokemons.get(pikachu.id()).placement()).isEqualTo(new Placement(Location.BOX, 2));
	}

	@Test
	void freedTeamSlotIsReusedByTheNextMove() {
		var first = at(Location.TEAM, 1);
		var boxed = at(Location.BOX, 1);
		transfer.transfer(ash.id(), first.id(), Location.BOX).block();

		StepVerifier.create(transfer.transfer(ash.id(), boxed.id(), Location.TEAM))
				.assertNext(moved -> assertThat(moved.placement()).isEqualTo(new Placement(Location.TEAM, 1)))
				.verifyComplete();
	}

	@Test
	void boxToFullTeamIsStorageFullAndNothingChanges() {
		for (int slot = 1; slot <= 6; slot++) {
			at(Location.TEAM, slot);
		}
		var boxed = at(Location.BOX, 1);

		StepVerifier.create(transfer.transfer(ash.id(), boxed.id(), Location.TEAM))
				.expectErrorSatisfies(e -> assertThat(e).isInstanceOf(StorageFull.class)
						.extracting("location").isEqualTo(Location.TEAM))
				.verify();
		assertThat(pokemons.get(boxed.id()).placement()).isEqualTo(new Placement(Location.BOX, 1));
	}

	@Test
	void sameDestinationIsAlreadyInLocationEvenIfThatLocationIsFull() {
		OwnedPokemon pikachu = null;
		for (int slot = 1; slot <= 6; slot++) {
			pikachu = at(Location.TEAM, slot);
		}
		var last = pikachu;

		StepVerifier.create(transfer.transfer(ash.id(), last.id(), Location.TEAM))
				.expectError(AlreadyInLocation.class)
				.verify();
	}

	@Test
	void anotherTrainersPokemonIsNotFound() {
		var misty = trainers.insert(Trainer.register(new TrainerName("Misty"), StorageCapacity.withBox(3))).block();
		var mistys = Pokemons.pikachu(misty.id(), new Placement(Location.TEAM, 1));
		pokemons.with(mistys);

		StepVerifier.create(transfer.transfer(ash.id(), mistys.id(), Location.BOX))
				.expectError(PokemonNotFound.class)
				.verify();
	}

	@Test
	void unknownTrainerIsNotFound() {
		StepVerifier.create(transfer.transfer(TrainerId.random(), at(Location.TEAM, 1).id(), Location.BOX))
				.expectError(TrainerNotFound.class)
				.verify();
	}

	@Test
	void bumpsTheTrainerVersion() {
		var pikachu = at(Location.TEAM, 1);
		transfer.transfer(ash.id(), pikachu.id(), Location.BOX).block();

		assertThat(trainers.findById(ash.id()).block().version()).isEqualTo(ash.version() + 1);
	}

	private OwnedPokemon at(Location location, int slot) {
		var pokemon = Pokemons.pikachu(ash.id(), new Placement(location, slot));
		pokemons.with(pokemon);
		return pokemon;
	}
}
