package com.betwarrior.trainer.domain.pokemon;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import com.betwarrior.trainer.domain.error.InvalidInput;

/** data-model.md › IndividualValues.*: cada estadística en 0–31. */
class IndividualValuesTest {

	@Test
	void acceptsBoundaries() {
		assertThat(new IndividualValues(new StatValues(0, 31, 0, 31, 0, 31)).values().attack()).isEqualTo(31);
	}

	@ParameterizedTest
	@ValueSource(ints = { -1, 32 })
	void rejectsOutOfRangeAndNamesTheField(int invalid) {
		assertThatThrownBy(() -> new IndividualValues(new StatValues(31, 31, 31, 31, 31, invalid)))
				.isInstanceOf(InvalidInput.class)
				.extracting("field").isEqualTo("individualValues.speed");
	}

	@Test
	void reportsEachStatByName() {
		assertThatThrownBy(() -> new IndividualValues(new StatValues(32, 0, 0, 0, 0, 0)))
				.extracting("field").isEqualTo("individualValues.hp");
		assertThatThrownBy(() -> new IndividualValues(new StatValues(0, 0, 0, 32, 0, 0)))
				.extracting("field").isEqualTo("individualValues.specialAttack");
	}
}
