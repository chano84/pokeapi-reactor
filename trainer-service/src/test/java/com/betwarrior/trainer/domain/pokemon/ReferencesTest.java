package com.betwarrior.trainer.domain.pokemon;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullSource;
import org.junit.jupiter.params.provider.ValueSource;

import com.betwarrior.trainer.domain.error.InvalidInput;

/** Referencias a recursos de PokéAPI: nombres normalizados, ids y slots positivos. */
class ReferencesTest {

	@Test
	void namesAreTrimmedAndLowercased() {
		assertThat(ResourceNames.normalize("species", "  Pikachu ")).isEqualTo("pikachu");
	}

	@ParameterizedTest
	@NullSource
	@ValueSource(strings = { "", "   " })
	void blankNamesAreRejectedWithTheirField(String raw) {
		assertThatThrownBy(() -> ResourceNames.normalize("heldItem", raw))
				.isInstanceOf(InvalidInput.class)
				.extracting("field").isEqualTo("heldItem");
	}

	@Test
	void speciesIdMustBePositive() {
		assertThatThrownBy(() -> new SpeciesRef(0, "missingno"))
				.isInstanceOf(InvalidInput.class)
				.extracting("field").isEqualTo("species");
	}

	@Test
	void abilitySlotMustBePositive() {
		assertThatThrownBy(() -> new AbilityRef("static", 0, false))
				.isInstanceOf(InvalidInput.class)
				.extracting("field").isEqualTo("ability");
	}
}
