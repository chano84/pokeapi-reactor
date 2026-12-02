package com.betwarrior.trainer.application.storage;

import java.util.List;

import com.betwarrior.trainer.domain.pokemon.OwnedPokemon;

/** Página del baúl con el total ocupado y la capacidad del entrenador. */
public record BoxView(List<OwnedPokemon> items, int page, int size, long totalItems, int capacity) {

	public BoxView {
		items = List.copyOf(items);
	}
}
