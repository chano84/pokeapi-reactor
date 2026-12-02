package com.betwarrior.trainer.domain.pokemon;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;

import com.betwarrior.trainer.domain.error.InvalidInput;

/** Los seis valores por estadística que comparten IVs, EVs y stats base. */
class StatValuesTest {

	private static final StatValues VALUES = new StatValues(1, 2, 3, 4, 5, 6);

	@Test
	void readsEachStat() {
		assertThat(VALUES.get(Stat.HP)).isEqualTo(1);
		assertThat(VALUES.get(Stat.ATTACK)).isEqualTo(2);
		assertThat(VALUES.get(Stat.DEFENSE)).isEqualTo(3);
		assertThat(VALUES.get(Stat.SPECIAL_ATTACK)).isEqualTo(4);
		assertThat(VALUES.get(Stat.SPECIAL_DEFENSE)).isEqualTo(5);
		assertThat(VALUES.get(Stat.SPEED)).isEqualTo(6);
	}

	@Test
	void totalsAllStats() {
		assertThat(VALUES.total()).isEqualTo(21);
	}

	@Test
	void acceptsTheWholeRange() {
		new StatValues(0, 10, 0, 10, 0, 10).requireEachBetween(10, "individualValues", "IV");
	}

	@ParameterizedTest
	@EnumSource(Stat.class)
	void namesTheOffendingStatAsInTheContract(Stat stat) {
		var values = withOnly(stat, 11);

		assertThatThrownBy(() -> values.requireEachBetween(10, "individualValues", "IV"))
				.isInstanceOf(InvalidInput.class)
				.hasMessage("El IV de " + stat.fieldName() + " debe estar entre 0 y 10 (vino 11)")
				.extracting("field").isEqualTo("individualValues." + stat.fieldName());
	}

	@Test
	void rejectsNegativeValues() {
		assertThatThrownBy(() -> withOnly(Stat.SPEED, -1).requireEachBetween(10, "effortValues", "EV"))
				.isInstanceOf(InvalidInput.class)
				.extracting("field").isEqualTo("effortValues.speed");
	}

	@Test
	void fieldNamesMatchTheJsonProperties() {
		assertThat(Stat.SPECIAL_ATTACK.fieldName()).isEqualTo("specialAttack");
		assertThat(Stat.HP.fieldName()).isEqualTo("hp");
	}

	private static StatValues withOnly(Stat stat, int value) {
		return new StatValues(
				stat == Stat.HP ? value : 0,
				stat == Stat.ATTACK ? value : 0,
				stat == Stat.DEFENSE ? value : 0,
				stat == Stat.SPECIAL_ATTACK ? value : 0,
				stat == Stat.SPECIAL_DEFENSE ? value : 0,
				stat == Stat.SPEED ? value : 0);
	}
}
