package com.betwarrior.trainer.domain.error;

/** Un valor no respeta las invariantes de su tipo (rango de IV, suma de EVs, etc.). → 400 */
public final class InvalidInput extends DomainError {

	private final String field;

	public InvalidInput(String field, String message) {
		super(message);
		this.field = field;
	}

	public String field() {
		return field;
	}
}
