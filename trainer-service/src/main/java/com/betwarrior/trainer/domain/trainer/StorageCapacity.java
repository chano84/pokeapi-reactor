package com.betwarrior.trainer.domain.trainer;

import com.betwarrior.trainer.domain.error.InvalidInput;
import com.betwarrior.trainer.domain.storage.Location;

/** Capacidad del equipo activo (siempre 6) y del baúl (configurable, mínimo 1). FR-011, FR-012. */
public record StorageCapacity(int team, int box) {

	public static final int TEAM_SIZE = 6;

	public StorageCapacity {
		if (team != TEAM_SIZE) {
			throw new InvalidInput("teamCapacity", "El equipo activo tiene exactamente " + TEAM_SIZE + " lugares");
		}
		if (box < 1) {
			throw new InvalidInput("boxCapacity", "El baúl debe tener al menos 1 lugar");
		}
	}

	public static StorageCapacity withBox(int box) {
		return new StorageCapacity(TEAM_SIZE, box);
	}

	public int of(Location location) {
		return switch (location) {
			case TEAM -> team;
			case BOX -> box;
		};
	}
}
