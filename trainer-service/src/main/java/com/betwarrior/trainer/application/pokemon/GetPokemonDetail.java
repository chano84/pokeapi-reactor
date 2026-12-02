package com.betwarrior.trainer.application.pokemon;

import com.betwarrior.trainer.application.port.PokemonRepository;
import com.betwarrior.trainer.domain.error.PokemonNotFound;
import com.betwarrior.trainer.domain.pokemon.OwnedPokemon;
import com.betwarrior.trainer.domain.pokemon.PokemonId;
import com.betwarrior.trainer.domain.trainer.TrainerId;

import reactor.core.publisher.Mono;

/**
 * US2 - Detalle de un ejemplar. Solo lee datos propios: no consulta PokéAPI.
 * <p>
 * La búsqueda filtra por dueño (FR-020): un ejemplar de otro entrenador responde igual que uno
 * inexistente, para no revelar qué identificadores existen.
 */
public class GetPokemonDetail {

	private final PokemonRepository pokemons;

	public GetPokemonDetail(PokemonRepository pokemons) {
		this.pokemons = pokemons;
	}

	public Mono<OwnedPokemon> get(TrainerId owner, PokemonId id) {
		return pokemons.findByOwnerAndId(owner, id)
				.switchIfEmpty(Mono.error(() -> new PokemonNotFound(id.value())));
	}
}
