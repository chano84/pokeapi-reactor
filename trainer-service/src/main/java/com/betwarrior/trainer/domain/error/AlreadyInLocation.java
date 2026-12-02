package com.betwarrior.trainer.domain.error;

import java.util.UUID;

import com.betwarrior.trainer.domain.storage.Location;

public final class AlreadyInLocation extends Conflict {

	private final UUID pokemonId;
	private final Location location;

	public AlreadyInLocation(UUID pokemonId, Location location) {
		super("El ejemplar " + pokemonId + " ya está en " + location);
		this.pokemonId = pokemonId;
		this.location = location;
	}

	public UUID pokemonId() {
		return pokemonId;
	}

	public Location location() {
		return location;
	}
}
