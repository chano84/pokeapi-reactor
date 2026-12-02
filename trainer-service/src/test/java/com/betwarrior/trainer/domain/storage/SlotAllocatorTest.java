package com.betwarrior.trainer.domain.storage;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.util.Set;
import java.util.stream.Collectors;
import java.util.stream.IntStream;

import org.junit.jupiter.api.Test;

import com.betwarrior.trainer.domain.error.StorageFull;
import com.betwarrior.trainer.domain.trainer.StorageCapacity;

/** data-model.md §2: siempre el menor slot libre; captura equipo → baúl → StorageFull. */
class SlotAllocatorTest {

	private static final StorageCapacity CAPACITY = StorageCapacity.withBox(3);

	@Test
	void firstCaptureGoesToTeamSlotOne() {
		assertThat(SlotAllocator.forCapture(Set.of(), Set.of(), CAPACITY))
				.isEqualTo(new Placement(Location.TEAM, 1));
	}

	@Test
	void fillsTheLowestGap() {
		assertThat(SlotAllocator.forCapture(Set.of(1, 2, 4), Set.of(), CAPACITY))
				.isEqualTo(new Placement(Location.TEAM, 3));
	}

	@Test
	void goesToBoxWhenTeamIsFull() {
		assertThat(SlotAllocator.forCapture(slots(1, 6), Set.of(2), CAPACITY))
				.isEqualTo(new Placement(Location.BOX, 1));
	}

	@Test
	void failsWhenTeamAndBoxAreFull() {
		assertThatThrownBy(() -> SlotAllocator.forCapture(slots(1, 6), slots(1, 3), CAPACITY))
				.isInstanceOf(StorageFull.class)
				.extracting("location").isEqualTo(Location.BOX);
	}

	@Test
	void placesInASpecificLocation() {
		assertThat(SlotAllocator.in(Location.BOX, Set.of(1), CAPACITY)).isEqualTo(new Placement(Location.BOX, 2));
		assertThatThrownBy(() -> SlotAllocator.in(Location.TEAM, slots(1, 6), CAPACITY))
				.isInstanceOf(StorageFull.class)
				.extracting("location").isEqualTo(Location.TEAM);
	}

	private static Set<Integer> slots(int from, int to) {
		return IntStream.rangeClosed(from, to).boxed().collect(Collectors.toSet());
	}
}
