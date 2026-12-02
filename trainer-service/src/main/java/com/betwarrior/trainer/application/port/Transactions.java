package com.betwarrior.trainer.application.port;

import reactor.core.publisher.Mono;

/** Ejecuta un flujo reactivo dentro de una transacción. Mantiene la capa de aplicación libre de Spring. */
public interface Transactions {

	<T> Mono<T> inTransaction(Mono<T> work);
}
