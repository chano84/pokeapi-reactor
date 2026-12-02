package com.betwarrior.trainer.domain.storage;

import java.util.Set;

import com.betwarrior.trainer.domain.error.StorageFull;
import com.betwarrior.trainer.domain.trainer.StorageCapacity;

/** Asignación de slots (data-model §2): siempre el menor slot libre del destino. */
public final class SlotAllocator {

	private SlotAllocator() {
	}

	/** Captura: equipo si hay lugar; si no, baúl; si tampoco, {@link StorageFull} (FR-014). */
	public static Placement forCapture(Set<Integer> teamSlots, Set<Integer> boxSlots, StorageCapacity capacity) {
		if (teamSlots.size() < capacity.team()) {
			return in(Location.TEAM, teamSlots, capacity);
		}
		return in(Location.BOX, boxSlots, capacity);
	}

	/** Ubicación concreta (traslados, FR-015). */
	public static Placement in(Location location, Set<Integer> occupied, StorageCapacity capacity) {
		int max = capacity.of(location);
		for (int slot = 1; slot <= max; slot++) {
			if (!occupied.contains(slot)) {
				return new Placement(location, slot);
			}
		}
		throw new StorageFull(location, max);
	}
}
