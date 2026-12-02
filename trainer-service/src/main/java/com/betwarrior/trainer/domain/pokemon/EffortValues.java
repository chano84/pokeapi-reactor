package com.betwarrior.trainer.domain.pokemon;

import java.util.Objects;

import com.betwarrior.trainer.domain.error.InvalidInput;

/** Puntos de entrenamiento: 0–252 por estadística y 510 en total como máximo (FR-003). */
public record EffortValues(StatValues values) {

	public static final int MAX_PER_STAT = 252;
	public static final int MAX_TOTAL = 510;

	public EffortValues {
		Objects.requireNonNull(values, "values");
		values.requireEachBetween(MAX_PER_STAT, "effortValues", "EV");
		if (values.total() > MAX_TOTAL) {
			throw new InvalidInput("effortValues", "La suma de EVs es " + values.total() + " y el máximo es " + MAX_TOTAL);
		}
	}

	public int total() {
		return values.total();
	}
}
