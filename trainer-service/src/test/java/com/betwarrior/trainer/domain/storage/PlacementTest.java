package com.betwarrior.trainer.domain.storage;

import static org.assertj.core.api.Assertions.assertThatThrownBy;

import org.junit.jupiter.api.Test;

import com.betwarrior.trainer.domain.error.InvalidInput;

class PlacementTest {

	@Test
	void slotsStartAtOne() {
		assertThatThrownBy(() -> new Placement(Location.BOX, 0))
				.isInstanceOf(InvalidInput.class)
				.extracting("field").isEqualTo("placement.slot");
	}
}
