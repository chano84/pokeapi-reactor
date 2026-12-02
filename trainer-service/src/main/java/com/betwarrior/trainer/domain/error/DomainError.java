package com.betwarrior.trainer.domain.error;

/**
 * Raíz de los errores de dominio. Jerarquía sealed de dos niveles: la categoría determina el código
 * HTTP (traducción exhaustiva en api.error.ProblemDetailsHandler) y la clase concreta el "type"
 * del Problem Details. Agregar una categoría rompe la compilación del handler hasta mapearla.
 */
public sealed abstract class DomainError extends RuntimeException
		permits InvalidInput, NotFound, Conflict, BusinessRuleViolation, CatalogUnavailable {

	protected DomainError(String message) {
		super(message);
	}

	protected DomainError(String message, Throwable cause) {
		super(message, cause);
	}

	/** Identificador estable del error, en kebab-case: StorageFull → "storage-full". */
	public String code() {
		return getClass().getSimpleName()
				.replaceAll("([a-z0-9])([A-Z])", "$1-$2")
				.toLowerCase();
	}
}
