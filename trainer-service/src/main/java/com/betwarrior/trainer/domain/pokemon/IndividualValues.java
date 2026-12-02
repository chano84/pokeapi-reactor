package com.betwarrior.trainer.domain.pokemon;

import java.util.Objects;

/** Genética del ejemplar: 0–31 por estadística (FR-002). */
public record IndividualValues(StatValues values) {

	public static final int MAX = 31;

	public IndividualValues {
		Objects.requireNonNull(values, "values");
		values.requireEachBetween(MAX, "individualValues", "IV");
	}
}
