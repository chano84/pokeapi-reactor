package com.betwarrior.trainer.application.storage;

import com.betwarrior.trainer.application.port.PokemonRepository;
import com.betwarrior.trainer.application.port.TrainerRepository;
import com.betwarrior.trainer.domain.error.TrainerNotFound;
import com.betwarrior.trainer.domain.storage.Location;
import com.betwarrior.trainer.domain.trainer.TrainerId;

import reactor.core.publisher.Mono;

/** US3 - Baúl paginado y ordenado por slot (FR-019). Solo datos propios: no consulta PokéAPI. */
public class GetBox {

	private final TrainerRepository trainers;
	private final PokemonRepository pokemons;

	public GetBox(TrainerRepository trainers, PokemonRepository pokemons) {
		this.trainers = trainers;
		this.pokemons = pokemons;
	}

	/** {@code page} ≥ 0 y {@code size} entre 1 y 30 ya los valida el contrato en la API. */
	public Mono<BoxView> get(TrainerId id, int page, int size) {
		return trainers.findById(id)
				.switchIfEmpty(Mono.error(() -> new TrainerNotFound(id.value())))
				.flatMap(trainer -> Mono.zip(
						pokemons.findByOwnerAndLocation(id, Location.BOX, page, size).collectList(),
						pokemons.countByOwnerAndLocation(id, Location.BOX),
						(items, total) -> new BoxView(items, page, size, total, trainer.capacity().box())));
	}
}
