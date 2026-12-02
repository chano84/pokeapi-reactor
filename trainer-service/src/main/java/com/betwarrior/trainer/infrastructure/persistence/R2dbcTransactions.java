package com.betwarrior.trainer.infrastructure.persistence;

import org.springframework.stereotype.Component;
import org.springframework.transaction.ReactiveTransactionManager;
import org.springframework.transaction.reactive.TransactionalOperator;

import com.betwarrior.trainer.application.port.Transactions;

import reactor.core.publisher.Mono;

/**
 * Transacciones R2DBC. Se inyecta explícitamente el ReactiveTransactionManager: con Flyway también
 * existe un transaction manager JDBC (research R5) y no debe usarse en runtime.
 */
@Component
class R2dbcTransactions implements Transactions {

	private final TransactionalOperator operator;

	R2dbcTransactions(ReactiveTransactionManager transactionManager) {
		this.operator = TransactionalOperator.create(transactionManager);
	}

	@Override
	public <T> Mono<T> inTransaction(Mono<T> work) {
		return operator.transactional(work);
	}
}
