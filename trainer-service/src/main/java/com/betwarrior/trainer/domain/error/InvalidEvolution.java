package com.betwarrior.trainer.domain.error;

public final class InvalidEvolution extends BusinessRuleViolation {

	private final String from;
	private final String to;

	public InvalidEvolution(String from, String to) {
		super(to + " no es una evolución directa de " + from);
		this.from = from;
		this.to = to;
	}

	public String from() {
		return from;
	}

	public String to() {
		return to;
	}
}
