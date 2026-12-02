package com.betwarrior.trainer.domain.error;

public final class MoveNotLearnable extends BusinessRuleViolation {

	private final String species;
	private final String move;

	public MoveNotLearnable(String species, String move) {
		super(species + " no puede aprender el movimiento '" + move + "'");
		this.species = species;
		this.move = move;
	}

	public String species() {
		return species;
	}

	public String move() {
		return move;
	}
}
