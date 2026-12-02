package com.betwarrior.trainer.domain.error;

public final class UnknownItem extends BusinessRuleViolation {

	private final String item;

	public UnknownItem(String item) {
		super("No existe el objeto '" + item + "'");
		this.item = item;
	}

	public String item() {
		return item;
	}
}
