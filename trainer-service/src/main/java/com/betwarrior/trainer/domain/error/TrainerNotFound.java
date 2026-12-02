package com.betwarrior.trainer.domain.error;

import java.util.UUID;

public final class TrainerNotFound extends NotFound {

	private final UUID trainerId;

	public TrainerNotFound(UUID trainerId) {
		super("No existe el entrenador " + trainerId);
		this.trainerId = trainerId;
	}

	public UUID trainerId() {
		return trainerId;
	}
}
