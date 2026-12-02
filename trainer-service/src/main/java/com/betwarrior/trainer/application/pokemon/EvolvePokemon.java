package com.betwarrior.trainer.application.pokemon;

import com.betwarrior.trainer.application.port.PokemonRepository;
import com.betwarrior.trainer.application.port.TrainerRepository;
import com.betwarrior.trainer.application.port.Transactions;
import com.betwarrior.trainer.application.support.SerializedStorage;
import com.betwarrior.trainer.domain.error.NotInActiveTeam;
import com.betwarrior.trainer.domain.error.PokemonNotFound;
import com.betwarrior.trainer.domain.pokemon.OwnedPokemon;
import com.betwarrior.trainer.domain.pokemon.PokemonId;
import com.betwarrior.trainer.domain.species.SpeciesCatalog;
import com.betwarrior.trainer.domain.storage.Location;
import com.betwarrior.trainer.domain.trainer.TrainerId;

import reactor.core.publisher.Mono;

/**
 * US5 - Evolucionar (FR-021 a FR-024). Orden:
 * <ol>
 * <li>Lectura previa del ejemplar: 404 o 409 sin consultar PokéAPI.</li>
 * <li>Especie destino y línea evolutiva de la especie actual en paralelo, fuera de la transacción.</li>
 * <li>Con {@link SerializedStorage}: relee el ejemplar (un traslado concurrente pudo moverlo al baúl),
 * {@code evolveTo} revalida todas las reglas y se persiste.</li>
 * </ol>
 */
public class EvolvePokemon {

	private final PokemonRepository pokemons;
	private final SpeciesCatalog catalog;
	private final SerializedStorage storage;

	public EvolvePokemon(TrainerRepository trainers, PokemonRepository pokemons, SpeciesCatalog catalog,
			Transactions transactions) {
		this.pokemons = pokemons;
		this.catalog = catalog;
		this.storage = new SerializedStorage(trainers, transactions);
	}

	public Mono<OwnedPokemon> evolve(TrainerId trainerId, PokemonId pokemonId, String targetSpecies) {
		return find(trainerId, pokemonId)
				.flatMap(current -> {
					if (current.placement().location() != Location.TEAM) {
						return Mono.error(new NotInActiveTeam(pokemonId.value()));
					}
					return Mono.zip(catalog.findSpecies(targetSpecies), catalog.findEvolutionTree(current.traits().species().name()));
				})
				.flatMap(lookup -> storage.run(trainerId, trainer -> find(trainerId, pokemonId)
						.map(pokemon -> pokemon.evolveTo(lookup.getT1().ref(), lookup.getT2(), lookup.getT1().abilities()))
						.flatMap(pokemons::update)));
	}

	private Mono<OwnedPokemon> find(TrainerId trainerId, PokemonId pokemonId) {
		return pokemons.findByOwnerAndId(trainerId, pokemonId)
				.switchIfEmpty(Mono.error(() -> new PokemonNotFound(pokemonId.value())));
	}
}
