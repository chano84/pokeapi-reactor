package com.betwarrior.trainer.domain.error;

import java.util.UUID;

public final class ConcurrentUpdate extends Conflict {

	private final UUID trainerId;

	public ConcurrentUpdate(UUID trainerId) {
		super("Otra operación modificó al entrenador " + trainerId + " al mismo tiempo; reintentar");
		this.trainerId = trainerId;
	}

	public UUID trainerId() {
		return trainerId;
	}
}
