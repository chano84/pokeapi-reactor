package com.betwarrior.trainer.domain.species;

import reactor.core.publisher.Mono;

/**
 * Puerto hacia la fuente de datos de especies (hoy PokéAPI). Errores:
 * {@link com.betwarrior.trainer.domain.error.SpeciesNotFound} /
 * {@link com.betwarrior.trainer.domain.error.UnknownItem} si no existe, y
 * {@link com.betwarrior.trainer.domain.error.CatalogUnavailable} si la fuente no responde.
 */
public interface SpeciesCatalog {

	Mono<SpeciesInfo> findSpecies(String name);

	Mono<ItemInfo> findItem(String name);

	/** Línea evolutiva completa a la que pertenece la especie, desde su forma base. */
	Mono<EvolutionTree> findEvolutionTree(String speciesName);
}
