package com.betwarrior.trainer.support;

import com.betwarrior.trainer.application.port.Transactions;

import reactor.core.publisher.Mono;

/** Sin transacción real: para tests unitarios de casos de uso. */
public class DirectTransactions implements Transactions {

	@Override
	public <T> Mono<T> inTransaction(Mono<T> work) {
		return work;
	}
}
