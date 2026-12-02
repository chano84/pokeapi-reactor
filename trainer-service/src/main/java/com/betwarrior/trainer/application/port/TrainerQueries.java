package com.betwarrior.trainer.application.port;

import com.betwarrior.trainer.domain.trainer.TrainerId;

import reactor.core.publisher.Mono;

/** Consultas de lectura sobre los ejemplares de un entrenador. */
public interface TrainerQueries {

	/** Cantidad de ejemplares en el equipo y en el baúl. */
	Mono<Occupancy> occupancy(TrainerId trainerId);

	record Occupancy(int team, int box) {
	}
}
