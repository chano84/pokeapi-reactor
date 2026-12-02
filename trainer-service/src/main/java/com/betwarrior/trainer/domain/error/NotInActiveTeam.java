package com.betwarrior.trainer.domain.error;

import java.util.UUID;

public final class NotInActiveTeam extends Conflict {

	private final UUID pokemonId;

	public NotInActiveTeam(UUID pokemonId) {
		super("El ejemplar " + pokemonId + " no está en el equipo activo");
		this.pokemonId = pokemonId;
	}

	public UUID pokemonId() {
		return pokemonId;
	}
}
