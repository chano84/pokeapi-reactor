package com.betwarrior.trainer.domain.trainer;

import com.betwarrior.trainer.domain.error.InvalidInput;

/** Nombre del entrenador: 1 a 50 caracteres, sin espacios al inicio ni al final. */
public record TrainerName(String value) {

	public static final int MAX_LENGTH = 50;

	public TrainerName {
		value = value == null ? "" : value.strip();
		if (value.isEmpty()) {
			throw new InvalidInput("name", "El nombre del entrenador es obligatorio");
		}
		if (value.length() > MAX_LENGTH) {
			throw new InvalidInput("name", "El nombre no puede superar " + MAX_LENGTH + " caracteres");
		}
	}
}
