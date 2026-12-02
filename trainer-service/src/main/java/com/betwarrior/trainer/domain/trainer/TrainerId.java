package com.betwarrior.trainer.domain.trainer;

import java.util.Objects;
import java.util.UUID;

public record TrainerId(UUID value) {

	public TrainerId {
		Objects.requireNonNull(value, "TrainerId requiere un valor");
	}

	public static TrainerId random() {
		return new TrainerId(UUID.randomUUID());
	}

	@Override
	public String toString() {
		return value.toString();
	}
}
