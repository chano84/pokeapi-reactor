package com.betwarrior.trainer.domain.error;

/** PokéAPI no respondió (timeout o error 5xx). → 503 */
public final class CatalogUnavailable extends DomainError {

	public CatalogUnavailable(String message, Throwable cause) {
		super(message, cause);
	}
}
