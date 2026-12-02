package com.betwarrior.trainer.api;

import java.util.UUID;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ServerWebExchange;
import org.springframework.web.util.UriComponentsBuilder;

import com.betwarrior.trainer.api.generated.PokemonApi;
import com.betwarrior.trainer.api.generated.model.CapturePokemonRequest;
import com.betwarrior.trainer.api.generated.model.PokemonDetail;
import com.betwarrior.trainer.api.mapper.PokemonApiMapper;
import com.betwarrior.trainer.application.pokemon.CapturePokemon;
import com.betwarrior.trainer.application.pokemon.GetPokemonDetail;
import com.betwarrior.trainer.domain.pokemon.PokemonId;
import com.betwarrior.trainer.domain.trainer.TrainerId;

import reactor.core.publisher.Mono;

/** US1 captura y US2 detalle de un ejemplar. */
@RestController
class PokemonController implements PokemonApi {

	private final CapturePokemon capturePokemon;
	private final GetPokemonDetail getPokemonDetail;

	PokemonController(CapturePokemon capturePokemon, GetPokemonDetail getPokemonDetail) {
		this.capturePokemon = capturePokemon;
		this.getPokemonDetail = getPokemonDetail;
	}

	@Override
	public Mono<ResponseEntity<PokemonDetail>> capturePokemon(UUID trainerId, Mono<CapturePokemonRequest> request,
			ServerWebExchange exchange) {
		var trainer = new TrainerId(trainerId);
		return request
				.map(body -> PokemonApiMapper.toCommand(trainer, body))
				.flatMap(capturePokemon::capture)
				.map(PokemonApiMapper::toDetail)
				.map(dto -> ResponseEntity
						.created(UriComponentsBuilder.fromUri(exchange.getRequest().getURI())
								.path("/{id}").buildAndExpand(dto.getId()).toUri())
						.body(dto));
	}

	@Override
	public Mono<ResponseEntity<PokemonDetail>> getPokemon(UUID trainerId, UUID pokemonId, ServerWebExchange exchange) {
		return getPokemonDetail.get(new TrainerId(trainerId), new PokemonId(pokemonId))
				.map(PokemonApiMapper::toDetail)
				.map(ResponseEntity::ok);
	}
}
