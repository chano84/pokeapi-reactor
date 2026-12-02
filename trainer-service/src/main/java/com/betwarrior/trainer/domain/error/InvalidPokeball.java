package com.betwarrior.trainer.domain.error;

public final class InvalidPokeball extends BusinessRuleViolation {

	private final String item;

	public InvalidPokeball(String item) {
		super("'" + item + "' no es una Pokéball");
		this.item = item;
	}

	public String item() {
		return item;
	}
}
