package com.betwarrior.trainer.domain.pokemon;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import com.betwarrior.trainer.domain.error.InvalidInput;

/** data-model.md › EffortValues.*: 0–252 por estadística, suma ≤ 510. */
class EffortValuesTest {

	@Test
	void acceptsMaximumDistribution() {
		var effortValues = new EffortValues(new StatValues(252, 252, 6, 0, 0, 0));
		assertThat(effortValues.total()).isEqualTo(510);
	}

	@Test
	void acceptsAllZero() {
		assertThat(new EffortValues(new StatValues(0, 0, 0, 0, 0, 0)).total()).isZero();
	}

	@ParameterizedTest
	@ValueSource(ints = { -1, 253 })
	void rejectsSingleStatOutOfRange(int invalid) {
		assertThatThrownBy(() -> new EffortValues(new StatValues(0, invalid, 0, 0, 0, 0)))
				.isInstanceOf(InvalidInput.class)
				.extracting("field").isEqualTo("effortValues.attack");
	}

	@Test
	void rejectsTotalAbove510() {
		assertThatThrownBy(() -> new EffortValues(new StatValues(252, 252, 7, 0, 0, 0)))
				.isInstanceOf(InvalidInput.class)
				.hasMessageContaining("511")
				.extracting("field").isEqualTo("effortValues");
	}
}
