package com.betwarrior.trainer.domain.species;

import java.util.Set;

/** Objeto del catálogo de PokéAPI con su categoría. */
public record ItemInfo(String name, String category) {

	private static final Set<String> POKEBALL_CATEGORIES = Set.of("standard-balls", "special-balls", "apricorn-balls");

	public boolean isPokeball() {
		return POKEBALL_CATEGORIES.contains(category);
	}
}
