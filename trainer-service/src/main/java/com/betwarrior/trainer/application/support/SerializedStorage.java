package com.betwarrior.trainer.application.support;

import java.time.Duration;
import java.util.function.Function;

import com.betwarrior.trainer.application.port.TrainerRepository;
import com.betwarrior.trainer.application.port.Transactions;
import com.betwarrior.trainer.domain.error.ConcurrentUpdate;
import com.betwarrior.trainer.domain.error.TrainerNotFound;
import com.betwarrior.trainer.domain.trainer.Trainer;
import com.betwarrior.trainer.domain.trainer.TrainerId;

import reactor.core.publisher.Mono;
import reactor.util.retry.Retry;
import reactor.util.retry.RetryBackoffSpec;

/**
 * Operación de almacenamiento serializada por entrenador (research R4), compartida por captura,
 * traslado y evolución.
 * <p>
 * Cada intento, en una transacción: toma el lock de la fila del entrenador
 * ({@link TrainerRepository#lockForStorage}), incrementa su versión y ejecuta el trabajo leyendo los
 * slots ya dentro de la transacción. Dos operaciones del mismo entrenador quedan en fila; las de
 * entrenadores distintos no se bloquean entre sí.
 * <p>
 * El chequeo de versión y la restricción de unicidad de slot siguen como segunda red: ante
 * {@link ConcurrentUpdate} se reintenta todo el bloque; si se agotan los intentos, se propaga (409).
 * Con solo bloqueo optimista, 50 capturas simultáneas agotaban los reintentos y rechazaban capturas
 * válidas (ConcurrentCaptureIT).
 */
public final class SerializedStorage {

	public static final int MAX_RETRIES = 3;
	private static final Duration MIN_BACKOFF = Duration.ofMillis(20);

	private final TrainerRepository trainers;
	private final Transactions transactions;

	public SerializedStorage(TrainerRepository trainers, Transactions transactions) {
		this.trainers = trainers;
		this.transactions = transactions;
	}

	public <T> Mono<T> run(TrainerId trainerId, Function<Trainer, Mono<T>> work) {
		Mono<T> attempt = trainers.lockForStorage(trainerId)
				.switchIfEmpty(Mono.error(() -> new TrainerNotFound(trainerId.value())))
				.flatMap(trainers::bumpVersion)
				.flatMap(work);
		return Mono.defer(() -> transactions.inTransaction(attempt))
				.retryWhen(onConcurrentUpdate());
	}

	static RetryBackoffSpec onConcurrentUpdate() {
		return Retry.backoff(MAX_RETRIES, MIN_BACKOFF)
				.filter(ConcurrentUpdate.class::isInstance)
				.onRetryExhaustedThrow((spec, signal) -> signal.failure());
	}
}
