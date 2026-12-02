package com.betwarrior.trainer.application.port;

import com.betwarrior.trainer.domain.trainer.Trainer;
import com.betwarrior.trainer.domain.trainer.TrainerId;

import reactor.core.publisher.Mono;

/** Puerto de persistencia del agregado Entrenador. */
public interface TrainerRepository {

	Mono<Trainer> insert(Trainer trainer);

	/** Vacío si no existe. */
	Mono<Trainer> findById(TrainerId id);

	/**
	 * Lee el entrenador tomando el lock de su fila hasta el fin de la transacción en curso
	 * ({@code SELECT … FOR UPDATE}): serializa las operaciones de almacenamiento del mismo entrenador.
	 * Vacío si no existe.
	 */
	Mono<Trainer> lockForStorage(TrainerId id);

	/**
	 * Bloqueo optimista (research R4): incrementa la versión solo si sigue siendo
	 * {@code trainer.version()}. Si otra operación la cambió antes, emite
	 * {@link com.betwarrior.trainer.domain.error.ConcurrentUpdate}.
	 */
	Mono<Trainer> bumpVersion(Trainer trainer);
}
