package com.betwarrior.trainer.application.storage;

import java.util.List;

import com.betwarrior.trainer.application.port.PokemonRepository;
import com.betwarrior.trainer.application.port.TrainerRepository;
import com.betwarrior.trainer.domain.error.TrainerNotFound;
import com.betwarrior.trainer.domain.species.SpeciesCatalog;
import com.betwarrior.trainer.domain.storage.Location;
import com.betwarrior.trainer.domain.trainer.TrainerId;

import reactor.core.publisher.Mono;

/**
 * US3 - Equipo activo combinado con su especie (FR-018, research R10).
 * <p>
 * Las especies se resuelven con {@code flatMapSequential}: en paralelo (hasta 6, casi siempre en caché)
 * pero emitidas en el orden de slot. Se devuelve la lista completa y no un stream: si PokéAPI falla a
 * mitad del equipo, la respuesta tiene que ser un 503 y no un 200 cortado a la mitad.
 */
public class GetActiveTeam {

	private final TrainerRepository trainers;
	private final PokemonRepository pokemons;
	private final SpeciesCatalog catalog;

	public GetActiveTeam(TrainerRepository trainers, PokemonRepository pokemons, SpeciesCatalog catalog) {
		this.trainers = trainers;
		this.pokemons = pokemons;
		this.catalog = catalog;
	}

	public Mono<List<TeamMemberView>> get(TrainerId id) {
		return trainers.findById(id)
				.switchIfEmpty(Mono.error(() -> new TrainerNotFound(id.value())))
				.flatMapMany(trainer -> pokemons.findByOwnerAndLocation(id, Location.TEAM, 0, trainer.capacity().team()))
				.flatMapSequential(pokemon -> catalog.findSpecies(pokemon.traits().species().name())
						.map(species -> new TeamMemberView(pokemon, species)))
				.collectList();
	}
}
