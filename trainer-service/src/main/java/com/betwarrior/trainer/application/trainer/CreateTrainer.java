package com.betwarrior.trainer.application.trainer;

import com.betwarrior.trainer.application.port.TrainerRepository;
import com.betwarrior.trainer.application.port.TrainerQueries.Occupancy;
import com.betwarrior.trainer.domain.trainer.StorageCapacity;
import com.betwarrior.trainer.domain.trainer.Trainer;
import com.betwarrior.trainer.domain.trainer.TrainerName;

import reactor.core.publisher.Mono;

/** Alta de entrenador (FR-026). Todo entrenador nuevo usa la capacidad configurada. */
public class CreateTrainer {

	private final TrainerRepository trainers;
	private final StorageCapacity defaultCapacity;

	public CreateTrainer(TrainerRepository trainers, StorageCapacity defaultCapacity) {
		this.trainers = trainers;
		this.defaultCapacity = defaultCapacity;
	}

	public Mono<TrainerOverview> create(String name) {
		return Mono.fromSupplier(() -> Trainer.register(new TrainerName(name), defaultCapacity))
				.flatMap(trainers::insert)
				.map(trainer -> new TrainerOverview(trainer, new Occupancy(0, 0)));
	}
}
