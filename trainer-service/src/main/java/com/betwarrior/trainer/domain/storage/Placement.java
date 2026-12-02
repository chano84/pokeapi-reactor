package com.betwarrior.trainer.domain.storage;

import java.util.Objects;

import com.betwarrior.trainer.domain.error.InvalidInput;

/** Dónde está un ejemplar: equipo o baúl, y en qué slot (FR-013). El tope del slot depende de la capacidad. */
public record Placement(Location location, int slot) {

	public Placement {
		Objects.requireNonNull(location, "location");
		if (slot < 1) {
			throw new InvalidInput("placement.slot", "El slot debe ser mayor o igual a 1");
		}
	}
}
