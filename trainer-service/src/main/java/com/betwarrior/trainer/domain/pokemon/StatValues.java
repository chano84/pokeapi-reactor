package com.betwarrior.trainer.domain.pokemon;

import com.betwarrior.trainer.domain.error.InvalidInput;

/**
 * Un valor por estadística: la forma que comparten IVs, EVs y stats base. No impone rangos; cada
 * tipo que lo contiene declara los suyos ({@link IndividualValues}, {@link EffortValues}). Por eso
 * es composición y no herencia: los tres significan cosas distintas y no son intercambiables.
 */
public record StatValues(int hp, int attack, int defense, int specialAttack, int specialDefense, int speed) {

	public int get(Stat stat) {
		return switch (stat) {
			case HP -> hp;
			case ATTACK -> attack;
			case DEFENSE -> defense;
			case SPECIAL_ATTACK -> specialAttack;
			case SPECIAL_DEFENSE -> specialDefense;
			case SPEED -> speed;
		};
	}

	public int total() {
		return hp + attack + defense + specialAttack + specialDefense + speed;
	}

	/**
	 * Cada estadística en {@code 0..max}. El error nombra el campo como en el contrato
	 * ({@code individualValues.speed}) para que la API lo devuelva en {@code errors[].field}.
	 */
	void requireEachBetween(int max, String fieldPrefix, String label) {
		for (Stat stat : Stat.values()) {
			int value = get(stat);
			if (value < 0 || value > max) {
				throw new InvalidInput(fieldPrefix + "." + stat.fieldName(),
						"El " + label + " de " + stat.fieldName() + " debe estar entre 0 y " + max + " (vino " + value + ")");
			}
		}
	}
}
