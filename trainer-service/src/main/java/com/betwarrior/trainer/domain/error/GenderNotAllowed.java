package com.betwarrior.trainer.domain.error;

public final class GenderNotAllowed extends BusinessRuleViolation {

	private final String species;
	private final String gender;

	public GenderNotAllowed(String species, String gender) {
		super(species + " no admite el género " + gender);
		this.species = species;
		this.gender = gender;
	}

	public String species() {
		return species;
	}

	public String gender() {
		return gender;
	}
}
