package com.betwarrior.trainer.domain.error;

import java.util.UUID;

public final class PokemonNotFound extends NotFound {

	private final UUID pokemonId;

	public PokemonNotFound(UUID pokemonId) {
		super("No existe el ejemplar " + pokemonId);
		this.pokemonId = pokemonId;
	}

	public UUID pokemonId() {
		return pokemonId;
	}
}
