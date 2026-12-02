package com.betwarrior.trainer.domain.species;

import java.util.Objects;

import com.betwarrior.trainer.domain.pokemon.StatValues;

/** Estadísticas base de una especie (dato estático de PokéAPI, sin reglas propias). */
public record BaseStats(StatValues values) {

	public BaseStats {
		Objects.requireNonNull(values, "values");
	}
}
