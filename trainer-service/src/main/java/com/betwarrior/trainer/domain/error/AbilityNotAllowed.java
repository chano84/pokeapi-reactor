package com.betwarrior.trainer.domain.error;

public final class AbilityNotAllowed extends BusinessRuleViolation {

	private final String species;
	private final String ability;

	public AbilityNotAllowed(String species, String ability) {
		super(species + " no puede tener la habilidad '" + ability + "'");
		this.species = species;
		this.ability = ability;
	}

	public String species() {
		return species;
	}

	public String ability() {
		return ability;
	}
}
