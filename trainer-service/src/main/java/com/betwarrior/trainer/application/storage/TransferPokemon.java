package com.betwarrior.trainer.application.storage;

import com.betwarrior.trainer.application.port.PokemonRepository;
import com.betwarrior.trainer.application.port.TrainerRepository;
import com.betwarrior.trainer.application.port.Transactions;
import com.betwarrior.trainer.application.support.SerializedStorage;
import com.betwarrior.trainer.domain.error.PokemonNotFound;
import com.betwarrior.trainer.domain.pokemon.OwnedPokemon;
import com.betwarrior.trainer.domain.pokemon.PokemonId;
import com.betwarrior.trainer.domain.storage.Location;
import com.betwarrior.trainer.domain.trainer.TrainerId;

import reactor.core.publisher.Mono;

/**
 * US4 - Trasladar entre equipo y baúl (FR-015, FR-016). Misma transacción, bloqueo optimista y
 * reintentos que la captura: la ocupación del destino se lee con la versión del entrenador ya tomada.
 * Ante un rechazo no se escribe nada.
 */
public class TransferPokemon {

	private final PokemonRepository pokemons;
	private final SerializedStorage storage;

	public TransferPokemon(TrainerRepository trainers, PokemonRepository pokemons, Transactions transactions) {
		this.pokemons = pokemons;
		this.storage = new SerializedStorage(trainers, transactions);
	}

	public Mono<OwnedPokemon> transfer(TrainerId trainerId, PokemonId pokemonId, Location destination) {
		return storage.run(trainerId, trainer -> pokemons.findByOwnerAndId(trainerId, pokemonId)
				.switchIfEmpty(Mono.error(() -> new PokemonNotFound(pokemonId.value())))
				.zipWhen(pokemon -> pokemons.occupiedSlots(trainerId, destination))
				.map(found -> found.getT1().transferTo(destination, found.getT2(), trainer.capacity()))
				.flatMap(pokemons::update));
	}
}
