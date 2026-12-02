package com.betwarrior.trainer.api;

import java.util.UUID;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ServerWebExchange;

import com.betwarrior.trainer.api.generated.StorageApi;
import com.betwarrior.trainer.api.generated.model.BoxPage;
import com.betwarrior.trainer.api.generated.model.Placement;
import com.betwarrior.trainer.api.generated.model.TeamMember;
import com.betwarrior.trainer.api.generated.model.TransferRequest;
import com.betwarrior.trainer.api.mapper.StorageApiMapper;
import com.betwarrior.trainer.application.storage.GetActiveTeam;
import com.betwarrior.trainer.application.storage.GetBox;
import com.betwarrior.trainer.application.storage.TransferPokemon;
import com.betwarrior.trainer.domain.pokemon.PokemonId;
import com.betwarrior.trainer.domain.storage.Location;
import com.betwarrior.trainer.domain.trainer.TrainerId;

import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

/** US3 equipo y baúl, US4 traslados. */
@RestController
class StorageController implements StorageApi {

	private final GetActiveTeam getActiveTeam;
	private final GetBox getBox;
	private final TransferPokemon transferPokemon;

	StorageController(GetActiveTeam getActiveTeam, GetBox getBox, TransferPokemon transferPokemon) {
		this.getActiveTeam = getActiveTeam;
		this.getBox = getBox;
		this.transferPokemon = transferPokemon;
	}

	@Override
	public Mono<ResponseEntity<Flux<TeamMember>>> getActiveTeam(UUID trainerId, ServerWebExchange exchange) {
		// La lista ya está completa: el status se decide antes de empezar a escribir el body.
		return getActiveTeam.get(new TrainerId(trainerId))
				.map(team -> ResponseEntity.ok(Flux.fromIterable(team).map(StorageApiMapper::toDto)));
	}

	@Override
	public Mono<ResponseEntity<BoxPage>> getBox(UUID trainerId, Integer page, Integer size, ServerWebExchange exchange) {
		return getBox.get(new TrainerId(trainerId), page, size)
				.map(StorageApiMapper::toDto)
				.map(ResponseEntity::ok);
	}

	@Override
	public Mono<ResponseEntity<Placement>> transferPokemon(UUID trainerId, UUID pokemonId,
			Mono<TransferRequest> request, ServerWebExchange exchange) {
		return request
				.flatMap(body -> transferPokemon.transfer(new TrainerId(trainerId), new PokemonId(pokemonId),
						Location.valueOf(body.getDestination().name())))
				.map(moved -> new Placement(
						com.betwarrior.trainer.api.generated.model.Location.valueOf(moved.placement().location().name()),
						moved.placement().slot()))
				.map(ResponseEntity::ok);
	}
}
