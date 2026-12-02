package com.betwarrior.trainer.api;

import java.util.UUID;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ServerWebExchange;
import org.springframework.web.util.UriComponentsBuilder;

import com.betwarrior.trainer.api.generated.TrainersApi;
import com.betwarrior.trainer.api.generated.model.CreateTrainerRequest;
import com.betwarrior.trainer.api.generated.model.Trainer;
import com.betwarrior.trainer.api.mapper.TrainerApiMapper;
import com.betwarrior.trainer.application.trainer.CreateTrainer;
import com.betwarrior.trainer.application.trainer.GetTrainer;
import com.betwarrior.trainer.domain.trainer.TrainerId;

import reactor.core.publisher.Mono;

@RestController
class TrainersController implements TrainersApi {

	private final CreateTrainer createTrainer;
	private final GetTrainer getTrainer;

	TrainersController(CreateTrainer createTrainer, GetTrainer getTrainer) {
		this.createTrainer = createTrainer;
		this.getTrainer = getTrainer;
	}

	@Override
	public Mono<ResponseEntity<Trainer>> createTrainer(Mono<CreateTrainerRequest> request, ServerWebExchange exchange) {
		return request
				.flatMap(body -> createTrainer.create(body.getName()))
				.map(TrainerApiMapper::toDto)
				.map(dto -> ResponseEntity
						.created(UriComponentsBuilder.fromUri(exchange.getRequest().getURI())
								.path("/{id}").buildAndExpand(dto.getId()).toUri())
						.body(dto));
	}

	@Override
	public Mono<ResponseEntity<Trainer>> getTrainer(UUID trainerId, ServerWebExchange exchange) {
		return getTrainer.get(new TrainerId(trainerId))
				.map(TrainerApiMapper::toDto)
				.map(ResponseEntity::ok);
	}
}
