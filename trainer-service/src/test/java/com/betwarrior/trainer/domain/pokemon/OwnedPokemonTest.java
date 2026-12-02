package com.betwarrior.trainer.domain.pokemon;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.util.Set;

import org.junit.jupiter.api.Test;

import com.betwarrior.trainer.domain.error.AlreadyInLocation;
import com.betwarrior.trainer.domain.error.StorageFull;
import com.betwarrior.trainer.domain.storage.Location;
import com.betwarrior.trainer.domain.storage.Placement;
import com.betwarrior.trainer.domain.trainer.StorageCapacity;
import com.betwarrior.trainer.domain.trainer.TrainerId;
import com.betwarrior.trainer.support.Pokemons;

class OwnedPokemonTest {

	private static final StorageCapacity CAPACITY = StorageCapacity.withBox(3);
	private static final Set<Integer> FULL_TEAM = Set.of(1, 2, 3, 4, 5, 6);

	private final OwnedPokemon inTeam = Pokemons.pikachu(TrainerId.random(), new Placement(Location.TEAM, 6));

	@Test
	void transferTakesTheLowestFreeSlotAndKeepsEverythingElse() {
		var moved = inTeam.transferTo(Location.BOX, Set.of(1, 3), CAPACITY);

		assertThat(moved.placement()).isEqualTo(new Placement(Location.BOX, 2));
		assertThat(moved).usingRecursiveComparison().ignoringFields("placement").isEqualTo(inTeam);
	}

	@Test
	void transferToTheCurrentLocationIsAlreadyInLocationBeforeCheckingCapacity() {
		assertThatThrownBy(() -> inTeam.transferTo(Location.TEAM, FULL_TEAM, CAPACITY))
				.isInstanceOf(AlreadyInLocation.class)
				.extracting("location").isEqualTo(Location.TEAM);
	}

	@Test
	void transferToAFullLocationIsStorageFull() {
		var inBox = Pokemons.pikachu(TrainerId.random(), new Placement(Location.BOX, 1));

		assertThatThrownBy(() -> inBox.transferTo(Location.TEAM, FULL_TEAM, CAPACITY))
				.isInstanceOf(StorageFull.class);
	}

	@Test
	void moveToRejectsTheSameLocation() {
		assertThatThrownBy(() -> inTeam.moveTo(new Placement(Location.TEAM, 1)))
				.isInstanceOf(AlreadyInLocation.class);
		assertThat(inTeam.moveTo(new Placement(Location.BOX, 1)).placement()).isEqualTo(new Placement(Location.BOX, 1));
	}
}
