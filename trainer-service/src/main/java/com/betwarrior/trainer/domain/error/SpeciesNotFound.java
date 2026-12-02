package com.betwarrior.trainer.domain.error;

public final class SpeciesNotFound extends BusinessRuleViolation {

	private final String species;

	public SpeciesNotFound(String species) {
		super("No existe la especie '" + species + "'");
		this.species = species;
	}

	public String species() {
		return species;
	}
}
