package com.betwarrior.trainer.support;

import java.time.Instant;
import java.util.Optional;

import com.betwarrior.trainer.domain.pokemon.StatValues;
import com.betwarrior.trainer.domain.pokemon.AbilityRef;
import com.betwarrior.trainer.domain.pokemon.CaptureInfo;
import com.betwarrior.trainer.domain.pokemon.EffortValues;
import com.betwarrior.trainer.domain.pokemon.Gender;
import com.betwarrior.trainer.domain.pokemon.IndividualValues;
import com.betwarrior.trainer.domain.pokemon.ItemRef;
import com.betwarrior.trainer.domain.pokemon.MoveSet;
import com.betwarrior.trainer.domain.pokemon.Nature;
import com.betwarrior.trainer.domain.pokemon.OwnedPokemon;
import com.betwarrior.trainer.domain.pokemon.PokemonTraits;
import com.betwarrior.trainer.domain.pokemon.SpeciesRef;
import com.betwarrior.trainer.domain.storage.Placement;
import com.betwarrior.trainer.domain.trainer.TrainerId;

/** Ejemplares de dominio válidos para tests. */
public final class Pokemons {

	public static final Instant CAUGHT_AT = Instant.parse("2026-11-20T15:30:00Z");

	private Pokemons() {
	}

	/** Pikachu hembra variocolor con Light Ball, en la ubicación pedida. */
	public static OwnedPokemon pikachu(TrainerId owner, Placement placement) {
		return OwnedPokemon.capture(owner, pikachuTraits(), placement,
				new CaptureInfo(owner, new ItemRef("ultra-ball"), CAUGHT_AT, 5, "viridian-forest"));
	}

	public static PokemonTraits pikachuTraits() {
		return new PokemonTraits(new SpeciesRef(25, "pikachu"),
				new IndividualValues(new StatValues(31, 30, 29, 28, 27, 26)),
				new EffortValues(new StatValues(4, 252, 0, 0, 0, 252)), Nature.JOLLY,
				new AbilityRef("lightning-rod", 3, true), Gender.FEMALE, true,
				MoveSet.of("thunderbolt", "quick-attack", "iron-tail", "thunder-wave"),
				Optional.of(new ItemRef("light-ball")));
	}

	/** Los rasgos de Pikachu con otra especie, habilidad y movimientos. */
	public static PokemonTraits traits(SpeciesRef species, AbilityRef ability, MoveSet moves) {
		var p = pikachuTraits();
		return new PokemonTraits(species, p.individualValues(), p.effortValues(), p.nature(), ability, p.gender(), p.shiny(), moves,
				p.heldItem());
	}

	/** El mismo ejemplar (identidad, dueño, ubicación y captura) con otros rasgos. */
	public static OwnedPokemon withTraits(OwnedPokemon pokemon, PokemonTraits traits) {
		return new OwnedPokemon(pokemon.id(), pokemon.owner(), traits, pokemon.placement(), pokemon.capture());
	}
}
