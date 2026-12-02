package com.betwarrior.trainer.application.storage;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.time.Duration;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import com.betwarrior.trainer.application.port.PokemonRepository;
import com.betwarrior.trainer.application.port.TrainerRepository;
import com.betwarrior.trainer.domain.error.CatalogUnavailable;
import com.betwarrior.trainer.domain.error.TrainerNotFound;
import com.betwarrior.trainer.domain.pokemon.OwnedPokemon;
import com.betwarrior.trainer.domain.pokemon.PokemonTraits;
import com.betwarrior.trainer.domain.pokemon.SpeciesRef;
import com.betwarrior.trainer.domain.species.SpeciesCatalog;
import com.betwarrior.trainer.domain.storage.Location;
import com.betwarrior.trainer.domain.storage.Placement;
import com.betwarrior.trainer.domain.trainer.StorageCapacity;
import com.betwarrior.trainer.domain.trainer.Trainer;
import com.betwarrior.trainer.domain.trainer.TrainerName;
import com.betwarrior.trainer.support.Pokemons;
import com.betwarrior.trainer.support.Species;

import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;
import reactor.test.StepVerifier;

@ExtendWith(MockitoExtension.class)
class GetActiveTeamTest {

	@Mock
	TrainerRepository trainers;
	@Mock
	PokemonRepository pokemons;
	@Mock
	SpeciesCatalog catalog;

	private final Trainer ash = Trainer.register(new TrainerName("Ash"), StorageCapacity.withBox(30));

	@Test
	void keepsSlotOrderEvenWhenTheFirstSpeciesArrivesLast() {
		var first = Pokemons.pikachu(ash.id(), new Placement(Location.TEAM, 1));
		var second = withSpecies(Pokemons.pikachu(ash.id(), new Placement(Location.TEAM, 2)), new SpeciesRef(26, "raichu"));
		when(trainers.findById(ash.id())).thenReturn(Mono.just(ash));
		when(pokemons.findByOwnerAndLocation(ash.id(), Location.TEAM, 0, 6)).thenReturn(Flux.just(first, second));
		when(catalog.findSpecies("pikachu")).thenReturn(Mono.just(Species.pikachu()).delayElement(Duration.ofMillis(100)));
		when(catalog.findSpecies("raichu")).thenReturn(Mono.just(Species.pikachu()));

		StepVerifier.create(new GetActiveTeam(trainers, pokemons, catalog).get(ash.id()))
				.assertNext(team -> assertThat(team).extracting(TeamMemberView::pokemon).containsExactly(first, second))
				.verifyComplete();
	}

	@Test
	void catalogFailureFailsTheWholeTeam() {
		when(trainers.findById(ash.id())).thenReturn(Mono.just(ash));
		when(pokemons.findByOwnerAndLocation(ash.id(), Location.TEAM, 0, 6))
				.thenReturn(Flux.just(Pokemons.pikachu(ash.id(), new Placement(Location.TEAM, 1))));
		when(catalog.findSpecies("pikachu")).thenReturn(Mono.error(new CatalogUnavailable("caída", null)));

		StepVerifier.create(new GetActiveTeam(trainers, pokemons, catalog).get(ash.id()))
				.expectError(CatalogUnavailable.class)
				.verify();
	}

	@Test
	void unknownTrainerDoesNotQueryPokemon() {
		when(trainers.findById(ash.id())).thenReturn(Mono.empty());

		StepVerifier.create(new GetActiveTeam(trainers, pokemons, catalog).get(ash.id()))
				.expectError(TrainerNotFound.class)
				.verify();
		verify(pokemons, never()).findByOwnerAndLocation(eq(ash.id()), eq(Location.TEAM), anyInt(), anyInt());
	}

	@Test
	void spriteIsShinyOnlyForShinyPokemon() {
		var shiny = Pokemons.pikachu(ash.id(), new Placement(Location.TEAM, 1)); // el fixture es shiny
		var t = shiny.traits();
		var regular = Pokemons.withTraits(shiny, new PokemonTraits(t.species(), t.individualValues(), t.effortValues(), t.nature(),
				t.ability(), t.gender(), false, t.moves(), t.heldItem()));

		assertThat(new TeamMemberView(shiny, Species.pikachu()).sprite()).isEqualTo(Species.pikachu().shinySprite());
		assertThat(new TeamMemberView(regular, Species.pikachu()).sprite()).isEqualTo(Species.pikachu().sprite());
	}

	private static OwnedPokemon withSpecies(OwnedPokemon p, SpeciesRef species) {
		var t = p.traits();
		return Pokemons.withTraits(p, Pokemons.traits(species, t.ability(), t.moves()));
	}
}
