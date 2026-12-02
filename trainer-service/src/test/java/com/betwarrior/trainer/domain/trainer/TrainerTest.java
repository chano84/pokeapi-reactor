package com.betwarrior.trainer.domain.trainer;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullAndEmptySource;
import org.junit.jupiter.params.provider.ValueSource;

import com.betwarrior.trainer.domain.error.InvalidInput;
import com.betwarrior.trainer.domain.storage.Location;

class TrainerTest {

	@Nested
	class Name {

		@Test
		void acceptsOneToFiftyCharactersAndTrims() {
			assertThat(new TrainerName("  Ash ").value()).isEqualTo("Ash");
			assertThat(new TrainerName("A").value()).isEqualTo("A");
			assertThat(new TrainerName("x".repeat(50)).value()).hasSize(50);
		}

		@ParameterizedTest
		@NullAndEmptySource
		@ValueSource(strings = { "   " })
		void rejectsBlank(String value) {
			assertThatThrownBy(() -> new TrainerName(value))
					.isInstanceOf(InvalidInput.class)
					.extracting("field").isEqualTo("name");
		}

		@Test
		void rejectsMoreThanFiftyCharacters() {
			assertThatThrownBy(() -> new TrainerName("x".repeat(51)))
					.isInstanceOf(InvalidInput.class);
		}
	}

	@Nested
	class Capacity {

		@Test
		void teamIsAlwaysSixAndBoxIsConfigurable() {
			var capacity = StorageCapacity.withBox(30);

			assertThat(capacity.team()).isEqualTo(6);
			assertThat(capacity.box()).isEqualTo(30);
			assertThat(capacity.of(Location.TEAM)).isEqualTo(6);
			assertThat(capacity.of(Location.BOX)).isEqualTo(30);
		}

		@Test
		void rejectsTeamOtherThanSix() {
			assertThatThrownBy(() -> new StorageCapacity(7, 30)).isInstanceOf(InvalidInput.class);
		}

		@ParameterizedTest
		@ValueSource(ints = { 0, -1 })
		void rejectsBoxBelowOne(int box) {
			assertThatThrownBy(() -> StorageCapacity.withBox(box)).isInstanceOf(InvalidInput.class);
		}
	}

	@Test
	void registerCreatesNewTrainerAtVersionZero() {
		var trainer = Trainer.register(new TrainerName("Misty"), StorageCapacity.withBox(30));

		assertThat(trainer.id()).isNotNull();
		assertThat(trainer.name().value()).isEqualTo("Misty");
		assertThat(trainer.version()).isZero();
	}
}
