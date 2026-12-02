package com.betwarrior.trainer.application.port;

import java.util.Set;

import com.betwarrior.trainer.domain.pokemon.OwnedPokemon;
import com.betwarrior.trainer.domain.pokemon.PokemonId;
import com.betwarrior.trainer.domain.storage.Location;
import com.betwarrior.trainer.domain.trainer.TrainerId;

import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

/** Puerto de persistencia del agregado Ejemplar. */
public interface PokemonRepository {

	/**
	 * Si el slot ya está ocupado (carrera que la base detecta con su UNIQUE), emite
	 * {@link com.betwarrior.trainer.domain.error.ConcurrentUpdate} para que el caso de uso reintente.
	 */
	Mono<OwnedPokemon> insert(OwnedPokemon pokemon);

	/**
	 * Reemplaza el estado mutable del ejemplar (ubicación; especie y habilidad al evolucionar). Igual
	 * que {@link #insert}, un slot ya tomado emite {@code ConcurrentUpdate}.
	 */
	Mono<OwnedPokemon> update(OwnedPokemon pokemon);

	/** Vacío si no existe o pertenece a otro entrenador. */
	Mono<OwnedPokemon> findByOwnerAndId(TrainerId owner, PokemonId id);

	Mono<Set<Integer>> occupiedSlots(TrainerId owner, Location location);

	/** Página de ejemplares de una ubicación, ordenados por slot. {@code page} empieza en 0. */
	Flux<OwnedPokemon> findByOwnerAndLocation(TrainerId owner, Location location, int page, int size);

	Mono<Long> countByOwnerAndLocation(TrainerId owner, Location location);
}
