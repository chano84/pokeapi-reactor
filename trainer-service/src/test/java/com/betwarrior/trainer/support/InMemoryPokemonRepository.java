package com.betwarrior.trainer.support;

import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

import com.betwarrior.trainer.application.port.PokemonRepository;
import com.betwarrior.trainer.domain.error.ConcurrentUpdate;
import com.betwarrior.trainer.domain.pokemon.OwnedPokemon;
import com.betwarrior.trainer.domain.pokemon.PokemonId;
import com.betwarrior.trainer.domain.storage.Location;
import com.betwarrior.trainer.domain.trainer.TrainerId;

import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

/** Repositorio falso que replica el UNIQUE (owner, location, slot) de la base. */
public class InMemoryPokemonRepository implements PokemonRepository {

	private final Map<PokemonId, OwnedPokemon> pokemons = new LinkedHashMap<>();

	public InMemoryPokemonRepository with(OwnedPokemon... initial) {
		for (OwnedPokemon p : initial) {
			pokemons.put(p.id(), p);
		}
		return this;
	}

	public OwnedPokemon get(PokemonId id) {
		return pokemons.get(id);
	}

	@Override
	public synchronized Mono<OwnedPokemon> insert(OwnedPokemon pokemon) {
		return Mono.fromCallable(() -> {
			requireFreeSlot(pokemon);
			pokemons.put(pokemon.id(), pokemon);
			return pokemon;
		});
	}

	@Override
	public synchronized Mono<OwnedPokemon> update(OwnedPokemon pokemon) {
		return Mono.fromCallable(() -> {
			requireFreeSlot(pokemon);
			pokemons.put(pokemon.id(), pokemon);
			return pokemon;
		});
	}

	@Override
	public Mono<OwnedPokemon> findByOwnerAndId(TrainerId owner, PokemonId id) {
		return Mono.justOrEmpty(pokemons.get(id)).filter(p -> p.owner().equals(owner));
	}

	@Override
	public Mono<Set<Integer>> occupiedSlots(TrainerId owner, Location location) {
		return Mono.fromCallable(() -> pokemons.values().stream()
				.filter(p -> p.owner().equals(owner) && p.placement().location() == location)
				.map(p -> p.placement().slot())
				.collect(Collectors.toUnmodifiableSet()));
	}

	@Override
	public Flux<OwnedPokemon> findByOwnerAndLocation(TrainerId owner, Location location, int page, int size) {
		return Flux.fromStream(() -> pokemons.values().stream()
				.filter(p -> p.owner().equals(owner) && p.placement().location() == location)
				.sorted(Comparator.comparingInt(p -> p.placement().slot()))
				.skip((long) page * size)
				.limit(size));
	}

	@Override
	public Mono<Long> countByOwnerAndLocation(TrainerId owner, Location location) {
		return findByOwnerAndLocation(owner, location, 0, Integer.MAX_VALUE).count();
	}

	private void requireFreeSlot(OwnedPokemon pokemon) {
		boolean taken = pokemons.values().stream()
				.anyMatch(other -> !other.id().equals(pokemon.id())
						&& other.owner().equals(pokemon.owner())
						&& other.placement().equals(pokemon.placement()));
		if (taken) {
			throw new ConcurrentUpdate(pokemon.owner().value());
		}
	}
}
