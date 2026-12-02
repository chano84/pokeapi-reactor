package com.betwarrior.trainer.domain.pokemon;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.Arrays;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;

/** data-model.md › Enums Nature: 25 naturalezas, +10 % / -10 %, 5 neutras. */
class NatureTest {

	@Test
	void thereAreTwentyFiveNatures() {
		assertThat(Nature.values()).hasSize(25);
	}

	@Test
	void exactlyFiveAreNeutral() {
		assertThat(Arrays.stream(Nature.values()).filter(Nature::isNeutral))
				.containsExactlyInAnyOrder(Nature.HARDY, Nature.DOCILE, Nature.SERIOUS, Nature.BASHFUL, Nature.QUIRKY);
	}

	@ParameterizedTest
	@EnumSource(value = Nature.class, names = { "HARDY", "DOCILE", "SERIOUS", "BASHFUL", "QUIRKY" })
	void neutralNaturesDoNotModifyAnyStat(Nature nature) {
		for (Stat stat : Stat.values()) {
			assertThat(nature.modifierFor(stat)).isEqualTo(1.0);
		}
	}

	@Test
	void adamantRaisesAttackAndLowersSpecialAttack() {
		assertThat(Nature.ADAMANT.modifierFor(Stat.ATTACK)).isEqualTo(1.1);
		assertThat(Nature.ADAMANT.modifierFor(Stat.SPECIAL_ATTACK)).isEqualTo(0.9);
		assertThat(Nature.ADAMANT.modifierFor(Stat.SPEED)).isEqualTo(1.0);
	}

	@Test
	void hpIsNeverModified() {
		for (Nature nature : Nature.values()) {
			assertThat(nature.modifierFor(Stat.HP)).isEqualTo(1.0);
		}
	}

	@Test
	void everyStatExceptHpIsRaisedByExactlyFourNonNeutralNatures() {
		for (Stat stat : Stat.values()) {
			long raising = Arrays.stream(Nature.values()).filter(n -> n.modifierFor(stat) > 1.0).count();
			assertThat(raising).isEqualTo(stat == Stat.HP ? 0 : 4);
		}
	}
}
