package com.betwarrior.trainer.domain.error;

import com.betwarrior.trainer.domain.storage.Location;

public final class StorageFull extends Conflict {

	private final Location location;
	private final int capacity;

	public StorageFull(Location location, int capacity) {
		super((location == Location.TEAM ? "El equipo activo" : "El baúl") + " está lleno (" + capacity + "/" + capacity + ")");
		this.location = location;
		this.capacity = capacity;
	}

	public Location location() {
		return location;
	}

	public int capacity() {
		return capacity;
	}
}
