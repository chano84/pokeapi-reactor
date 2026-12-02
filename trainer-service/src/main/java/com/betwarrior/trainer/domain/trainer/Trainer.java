package com.betwarrior.trainer.domain.trainer;

import java.util.Objects;

/**
 * Agregado Entrenador. No contiene sus ejemplares (son otro agregado, research R4): su
 * {@code version} se incrementa en cada operación de almacenamiento para serializar
 * capturas y traslados concurrentes del mismo entrenador (bloqueo optimista).
 */
public record Trainer(TrainerId id, TrainerName name, StorageCapacity capacity, long version) {

	public Trainer {
		Objects.requireNonNull(id);
		Objects.requireNonNull(name);
		Objects.requireNonNull(capacity);
	}

	public static Trainer register(TrainerName name, StorageCapacity capacity) {
		return new Trainer(TrainerId.random(), name, capacity, 0);
	}
}
