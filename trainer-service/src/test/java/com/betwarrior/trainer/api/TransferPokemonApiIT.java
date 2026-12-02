package com.betwarrior.trainer.api;

import static com.betwarrior.trainer.support.TrainerApi.capture;
import static com.betwarrior.trainer.support.TrainerApi.createTrainer;

import java.util.Map;
import java.util.UUID;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.test.web.reactive.server.WebTestClient.ResponseSpec;

import com.betwarrior.trainer.support.CaptureRequests;
import com.betwarrior.trainer.support.PostgresTestBase;

/** US4 - escenarios 7 y 8 de quickstart.md. */
class TransferPokemonApiIT extends PostgresTestBase {

	private static final String PROBLEM = "https://pokeapi-reactor/problems/";

	private UUID trainerId;

	@BeforeEach
	void createAsh() {
		trainerId = createTrainer(webClient, "Ash");
	}

	@Test
	void movesToTheBoxAndBackReflectingTheNewPlacement() {
		UUID pikachu = capture(webClient, trainerId, CaptureRequests.pikachu());

		transfer(trainerId, pikachu, "BOX")
				.expectStatus().isOk()
				.expectBody()
				.jsonPath("$.location").isEqualTo("BOX")
				.jsonPath("$.slot").isEqualTo(1);
		webClient.get().uri("/trainers/{t}/pokemon/{p}", trainerId, pikachu).exchange()
				.expectBody().jsonPath("$.placement.location").isEqualTo("BOX");
		webClient.get().uri("/trainers/{t}", trainerId).exchange()
				.expectBody().jsonPath("$.team.used").isEqualTo(0).jsonPath("$.box.used").isEqualTo(1);

		transfer(trainerId, pikachu, "TEAM")
				.expectStatus().isOk()
				.expectBody()
				.jsonPath("$.location").isEqualTo("TEAM")
				.jsonPath("$.slot").isEqualTo(1);
	}

	@Test
	void quickstartScenarios7And8() {
		UUID first = null;
		for (int i = 0; i < 6; i++) {
			UUID id = capture(webClient, trainerId, CaptureRequests.pikachu());
			first = first == null ? id : first;
		}
		UUID boxed = capture(webClient, trainerId, CaptureRequests.pikachu());

		expectProblem(transfer(trainerId, boxed, "TEAM"), HttpStatus.CONFLICT, "storage-full");

		transfer(trainerId, first, "BOX").expectStatus().isOk()
				.expectBody().jsonPath("$.location").isEqualTo("BOX").jsonPath("$.slot").isEqualTo(2);
		transfer(trainerId, boxed, "TEAM").expectStatus().isOk()
				.expectBody().jsonPath("$.location").isEqualTo("TEAM").jsonPath("$.slot").isEqualTo(1);
	}

	@Test
	void sameLocationIs409AlreadyInLocation() {
		UUID pikachu = capture(webClient, trainerId, CaptureRequests.pikachu());

		expectProblem(transfer(trainerId, pikachu, "TEAM"), HttpStatus.CONFLICT, "already-in-location");
	}

	@Test
	void anotherTrainersPokemonIs404() {
		UUID misty = createTrainer(webClient, "Misty");
		UUID mistys = capture(webClient, misty, CaptureRequests.pikachu());

		expectProblem(transfer(trainerId, mistys, "BOX"), HttpStatus.NOT_FOUND, "pokemon-not-found");
	}

	@Test
	void unknownDestinationIs400() {
		UUID pikachu = capture(webClient, trainerId, CaptureRequests.pikachu());

		expectProblem(transfer(trainerId, pikachu, "DAYCARE"), HttpStatus.BAD_REQUEST, "invalid-input");
	}

	@Test
	void missingDestinationIs400() {
		UUID pikachu = capture(webClient, trainerId, CaptureRequests.pikachu());

		expectProblem(webClient.post().uri("/trainers/{t}/pokemon/{p}/transfer", trainerId, pikachu)
				.contentType(MediaType.APPLICATION_JSON)
				.bodyValue(Map.of())
				.exchange(), HttpStatus.BAD_REQUEST, "invalid-input")
				.jsonPath("$.errors[0].field").isEqualTo("destination");
	}

	private ResponseSpec transfer(UUID trainer, UUID pokemon, String destination) {
		return webClient.post().uri("/trainers/{t}/pokemon/{p}/transfer", trainer, pokemon)
				.contentType(MediaType.APPLICATION_JSON)
				.bodyValue(Map.of("destination", destination))
				.exchange();
	}

	private static org.springframework.test.web.reactive.server.WebTestClient.BodyContentSpec expectProblem(
			ResponseSpec response, HttpStatus status, String code) {
		return response
				.expectStatus().isEqualTo(status)
				.expectHeader().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON)
				.expectBody()
				.jsonPath("$.type").isEqualTo(PROBLEM + code);
	}
}
