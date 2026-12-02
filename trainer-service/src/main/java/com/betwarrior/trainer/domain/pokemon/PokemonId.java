package com.betwarrior.trainer.domain.pokemon;

import java.util.Objects;
import java.util.UUID;

/** Identidad del ejemplar: no cambia en toda su vida, ni al evolucionar (FR-001). */
public record PokemonId(UUID value) {

	public PokemonId {
		Objects.requireNonNull(value, "PokemonId requiere un valor");
	}

	public static PokemonId random() {
		return new PokemonId(UUID.randomUUID());
	}

	@Override
	public String toString() {
		return value.toString();
	}
}
