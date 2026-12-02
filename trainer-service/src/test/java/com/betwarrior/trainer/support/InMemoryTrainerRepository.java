package com.betwarrior.trainer.support;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

import com.betwarrior.trainer.application.port.TrainerRepository;
import com.betwarrior.trainer.domain.error.ConcurrentUpdate;
import com.betwarrior.trainer.domain.trainer.Trainer;
import com.betwarrior.trainer.domain.trainer.TrainerId;

import reactor.core.publisher.Mono;

/** Repositorio falso con la misma semántica de versión que el adaptador real. */
public class InMemoryTrainerRepository implements TrainerRepository {

	private final Map<TrainerId, Trainer> trainers = new ConcurrentHashMap<>();

	@Override
	public Mono<Trainer> insert(Trainer trainer) {
		trainers.put(trainer.id(), trainer);
		return Mono.just(trainer);
	}

	@Override
	public Mono<Trainer> findById(TrainerId id) {
		return Mono.justOrEmpty(trainers.get(id));
	}

	/** Sin concurrencia real en los tests unitarios: equivale a {@link #findById}. */
	@Override
	public Mono<Trainer> lockForStorage(TrainerId id) {
		return findById(id);
	}

	@Override
	public Mono<Trainer> bumpVersion(Trainer trainer) {
		return Mono.fromCallable(() -> {
			var bumped = new Trainer(trainer.id(), trainer.name(), trainer.capacity(), trainer.version() + 1);
			if (!trainers.replace(trainer.id(), trainer, bumped)) {
				throw new ConcurrentUpdate(trainer.id().value());
			}
			return bumped;
		});
	}
}
