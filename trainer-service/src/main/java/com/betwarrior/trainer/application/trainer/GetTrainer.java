package com.betwarrior.trainer.application.trainer;

import com.betwarrior.trainer.application.port.TrainerQueries;
import com.betwarrior.trainer.application.port.TrainerRepository;
import com.betwarrior.trainer.domain.error.TrainerNotFound;
import com.betwarrior.trainer.domain.trainer.TrainerId;

import reactor.core.publisher.Mono;

public class GetTrainer {

	private final TrainerRepository trainers;
	private final TrainerQueries queries;

	public GetTrainer(TrainerRepository trainers, TrainerQueries queries) {
		this.trainers = trainers;
		this.queries = queries;
	}

	public Mono<TrainerOverview> get(TrainerId id) {
		return trainers.findById(id)
				.switchIfEmpty(Mono.error(() -> new TrainerNotFound(id.value())))
				.zipWhen(trainer -> queries.occupancy(id), TrainerOverview::new);
	}
}
