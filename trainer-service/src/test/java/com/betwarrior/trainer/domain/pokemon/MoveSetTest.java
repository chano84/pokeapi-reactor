package com.betwarrior.trainer.domain.pokemon;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.util.ArrayList;
import java.util.List;

import org.junit.jupiter.api.Test;

import com.betwarrior.trainer.domain.error.InvalidInput;

/** data-model.md › MoveSet.moves: 1–4 movimientos distintos, lista inmutable. */
class MoveSetTest {

	@Test
	void acceptsOneToFourMoves() {
		assertThat(MoveSet.of("tackle").moves()).hasSize(1);
		assertThat(MoveSet.of("thunderbolt", "quick-attack", "iron-tail", "thunder-wave").moves()).hasSize(4);
	}

	@Test
	void normalizesNames() {
		assertThat(MoveSet.of(" Thunderbolt ").names()).containsExactly("thunderbolt");
	}

	@Test
	void rejectsEmpty() {
		assertThatThrownBy(() -> new MoveSet(List.of()))
				.isInstanceOf(InvalidInput.class)
				.extracting("field").isEqualTo("moves");
	}

	@Test
	void rejectsMoreThanFour() {
		assertThatThrownBy(() -> MoveSet.of("a", "b", "c", "d", "e"))
				.isInstanceOf(InvalidInput.class)
				.extracting("field").isEqualTo("moves");
	}

	@Test
	void rejectsDuplicatesEvenWithDifferentCase() {
		assertThatThrownBy(() -> MoveSet.of("tackle", "TACKLE"))
				.isInstanceOf(InvalidInput.class)
				.hasMessageContaining("tackle");
	}

	@Test
	void isImmutable() {
		var source = new ArrayList<>(List.of(new MoveRef("tackle")));
		var moveSet = new MoveSet(source);
		source.add(new MoveRef("splash"));

		assertThat(moveSet.moves()).hasSize(1);
		assertThatThrownBy(() -> moveSet.moves().add(new MoveRef("splash")))
				.isInstanceOf(UnsupportedOperationException.class);
	}
}
