package com.betwarrior.trainer.domain.pokemon;

import static com.betwarrior.trainer.domain.pokemon.Stat.ATTACK;
import static com.betwarrior.trainer.domain.pokemon.Stat.DEFENSE;
import static com.betwarrior.trainer.domain.pokemon.Stat.SPECIAL_ATTACK;
import static com.betwarrior.trainer.domain.pokemon.Stat.SPECIAL_DEFENSE;
import static com.betwarrior.trainer.domain.pokemon.Stat.SPEED;

/**
 * Las 25 naturalezas (FR-004): cada una aumenta una estadística un 10 % y reduce otra un 10 %.
 * Las 5 neutras (Hardy, Docile, Serious, Bashful, Quirky) no modifican ninguna.
 * Enum local y no consulta a PokéAPI: son datos fijos y así se validan sin red.
 */
public enum Nature {
	HARDY(null, null),
	LONELY(ATTACK, DEFENSE),
	BRAVE(ATTACK, SPEED),
	ADAMANT(ATTACK, SPECIAL_ATTACK),
	NAUGHTY(ATTACK, SPECIAL_DEFENSE),
	BOLD(DEFENSE, ATTACK),
	DOCILE(null, null),
	RELAXED(DEFENSE, SPEED),
	IMPISH(DEFENSE, SPECIAL_ATTACK),
	LAX(DEFENSE, SPECIAL_DEFENSE),
	TIMID(SPEED, ATTACK),
	HASTY(SPEED, DEFENSE),
	SERIOUS(null, null),
	JOLLY(SPEED, SPECIAL_ATTACK),
	NAIVE(SPEED, SPECIAL_DEFENSE),
	MODEST(SPECIAL_ATTACK, ATTACK),
	MILD(SPECIAL_ATTACK, DEFENSE),
	QUIET(SPECIAL_ATTACK, SPEED),
	BASHFUL(null, null),
	RASH(SPECIAL_ATTACK, SPECIAL_DEFENSE),
	CALM(SPECIAL_DEFENSE, ATTACK),
	GENTLE(SPECIAL_DEFENSE, DEFENSE),
	SASSY(SPECIAL_DEFENSE, SPEED),
	CAREFUL(SPECIAL_DEFENSE, SPECIAL_ATTACK),
	QUIRKY(null, null);

	private final Stat increased;
	private final Stat decreased;

	Nature(Stat increased, Stat decreased) {
		this.increased = increased;
		this.decreased = decreased;
	}

	public boolean isNeutral() {
		return increased == null;
	}

	public double modifierFor(Stat stat) {
		if (stat == increased) {
			return 1.1;
		}
		if (stat == decreased) {
			return 0.9;
		}
		return 1.0;
	}
}
