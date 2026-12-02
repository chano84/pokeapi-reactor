package com.betwarrior.trainer.application.pokemon;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.assertj.core.api.Assertions.assertThatNoException;

import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;

import com.betwarrior.trainer.domain.error.AbilityNotAllowed;
import com.betwarrior.trainer.domain.error.GenderNotAllowed;
import com.betwarrior.trainer.domain.error.InvalidPokeball;
import com.betwarrior.trainer.domain.error.MoveNotLearnable;
import com.betwarrior.trainer.domain.pokemon.AbilityRef;
import com.betwarrior.trainer.domain.pokemon.Gender;
import com.betwarrior.trainer.domain.pokemon.MoveSet;
import com.betwarrior.trainer.domain.species.ItemInfo;
import com.betwarrior.trainer.support.Species;

/** data-model.md › tabla "Validaciones contra la especie". */
class CapturePolicyTest {

	private static final ItemInfo ULTRA_BALL = new ItemInfo("ultra-ball", "standard-balls");
	private static final MoveSet MOVES = MoveSet.of("thunderbolt", "quick-attack");

	private static AbilityRef validate(String ability, Gender gender, MoveSet moves, ItemInfo ball) {
		return CapturePolicy.validate(Species.pikachu(), ability, gender, moves, ball);
	}

	@Nested
	class Ability {

		@Test
		void resolvesAbilityWithItsSlotAndHiddenFlagFromTheSpecies() {
			assertThat(validate("lightning-rod", Gender.MALE, MOVES, ULTRA_BALL))
					.isEqualTo(new AbilityRef("lightning-rod", 3, true));
		}

		@Test
		void isCaseInsensitive() {
			assertThat(validate(" Static ", Gender.MALE, MOVES, ULTRA_BALL).name()).isEqualTo("static");
		}

		@Test
		void rejectsAbilityOfAnotherSpecies() {
			assertThatThrownBy(() -> validate("levitate", Gender.MALE, MOVES, ULTRA_BALL))
					.isInstanceOf(AbilityNotAllowed.class)
					.hasMessageContaining("levitate");
		}
	}

	@Nested
	class Moves {

		@Test
		void rejectsMoveTheSpeciesCannotLearn() {
			assertThatThrownBy(() -> validate("static", Gender.MALE, MoveSet.of("thunderbolt", "splash"), ULTRA_BALL))
					.isInstanceOf(MoveNotLearnable.class)
					.hasMessageContaining("splash");
		}
	}

	@Nested
	class GenderRules {

		@ParameterizedTest(name = "gender_rate {0} admite {1}")
		@CsvSource({ "-1, GENDERLESS", "0, MALE", "8, FEMALE", "4, MALE", "4, FEMALE", "1, FEMALE", "7, MALE" })
		void allowed(int genderRate, Gender gender) {
			var species = Species.withGenderRate(Species.pikachu(), genderRate);
			assertThatNoException().isThrownBy(
					() -> CapturePolicy.validate(species, "static", gender, MOVES, ULTRA_BALL));
		}

		@ParameterizedTest(name = "gender_rate {0} rechaza {1}")
		@CsvSource({ "-1, MALE", "-1, FEMALE", "0, FEMALE", "0, GENDERLESS", "8, MALE", "4, GENDERLESS" })
		void rejected(int genderRate, Gender gender) {
			var species = Species.withGenderRate(Species.pikachu(), genderRate);
			assertThatThrownBy(() -> CapturePolicy.validate(species, "static", gender, MOVES, ULTRA_BALL))
					.isInstanceOf(GenderNotAllowed.class);
		}
	}

	@Nested
	class Pokeball {

		@ParameterizedTest
		@ValueSource(strings = { "standard-balls", "special-balls", "apricorn-balls" })
		void acceptsBallCategories(String category) {
			assertThatNoException().isThrownBy(
					() -> validate("static", Gender.MALE, MOVES, new ItemInfo("some-ball", category)));
		}

		@Test
		void rejectsItemThatIsNotABall() {
			assertThatThrownBy(() -> validate("static", Gender.MALE, MOVES, new ItemInfo("potion", "healing")))
					.isInstanceOf(InvalidPokeball.class)
					.hasMessageContaining("potion");
		}
	}
}
