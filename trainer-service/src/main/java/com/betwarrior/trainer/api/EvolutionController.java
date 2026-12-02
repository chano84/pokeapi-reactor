package com.betwarrior.trainer.api;

import java.util.UUID;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ServerWebExchange;

import com.betwarrior.trainer.api.generated.EvolutionApi;
import com.betwarrior.trainer.api.generated.model.EvolveRequest;
import com.betwarrior.trainer.api.generated.model.PokemonDetail;
import com.betwarrior.trainer.api.mapper.PokemonApiMapper;
import com.betwarrior.trainer.application.pokemon.EvolvePokemon;
import com.betwarrior.trainer.domain.pokemon.PokemonId;
import com.betwarrior.trainer.domain.trainer.TrainerId;

import reactor.core.publisher.Mono;

/** US5 evolución (bonus). */
@RestController
class EvolutionController implements EvolutionApi {

	private final EvolvePokemon evolvePokemon;

	EvolutionController(EvolvePokemon evolvePokemon) {
		this.evolvePokemon = evolvePokemon;
	}

	@Override
	public Mono<ResponseEntity<PokemonDetail>> evolvePokemon(UUID trainerId, UUID pokemonId,
			Mono<EvolveRequest> request, ServerWebExchange exchange) {
		return request
				.flatMap(body -> evolvePokemon.evolve(new TrainerId(trainerId), new PokemonId(pokemonId),
						body.getTargetSpecies()))
				.map(PokemonApiMapper::toDetail)
				.map(ResponseEntity::ok);
	}
}
