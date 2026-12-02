package com.betwarrior.trainer.api;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.Instant;
import java.time.OffsetDateTime;
import java.util.Map;
import java.util.UUID;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;

import com.betwarrior.trainer.support.CaptureRequests;
import com.betwarrior.trainer.support.PostgresTestBase;

/** US2 - escenarios 3 y 12 de quickstart.md. */
class GetPokemonApiIT extends PostgresTestBase {

	private static final String PROBLEM = "https://pokeapi-reactor/problems/";

	private UUID trainerId;

	@BeforeEach
	void createTrainer() {
		trainerId = createTrainer("Ash");
	}

	@Test
	void returnsEverythingSentOnCapturePlusPlacement() {
		UUID pokemonId = capture(trainerId, CaptureRequests.pikachu());

		webClient.get().uri("/trainers/{t}/pokemon/{p}", trainerId, pokemonId)
				.exchange()
				.expectStatus().isOk()
				.expectBody()
				.jsonPath("$.id").isEqualTo(pokemonId.toString())
				.jsonPath("$.trainerId").isEqualTo(trainerId.toString())
				.jsonPath("$.species.id").isEqualTo(25)
				.jsonPath("$.species.name").isEqualTo("pikachu")
				.jsonPath("$.placement.location").isEqualTo("TEAM")
				.jsonPath("$.placement.slot").isEqualTo(1)
				.jsonPath("$.individualValues.hp").isEqualTo(31)
				.jsonPath("$.individualValues.attack").isEqualTo(30)
				.jsonPath("$.individualValues.defense").isEqualTo(29)
				.jsonPath("$.individualValues.specialAttack").isEqualTo(28)
				.jsonPath("$.individualValues.specialDefense").isEqualTo(27)
				.jsonPath("$.individualValues.speed").isEqualTo(26)
				.jsonPath("$.effortValues.hp").isEqualTo(4)
				.jsonPath("$.effortValues.attack").isEqualTo(252)
				.jsonPath("$.effortValues.speed").isEqualTo(252)
				.jsonPath("$.nature").isEqualTo("JOLLY")
				.jsonPath("$.ability.name").isEqualTo("static")
				.jsonPath("$.ability.slot").isEqualTo(1)
				.jsonPath("$.ability.hidden").isEqualTo(false)
				.jsonPath("$.gender").isEqualTo("FEMALE")
				.jsonPath("$.shiny").isEqualTo(false)
				.jsonPath("$.moves[0]").isEqualTo("thunderbolt")
				.jsonPath("$.moves[3]").isEqualTo("thunder-wave")
				.jsonPath("$.heldItem").isEqualTo("light-ball")
				.jsonPath("$.capture.originalTrainerId").isEqualTo(trainerId.toString())
				.jsonPath("$.capture.pokeball").isEqualTo("ultra-ball")
				.jsonPath("$.capture.caughtAt").value(v -> assertThat(OffsetDateTime.parse(v.toString()).toInstant())
						.isEqualTo(Instant.parse("2026-11-20T15:30:00Z")))
				.jsonPath("$.capture.metLevel").isEqualTo(5)
				.jsonPath("$.capture.metLocation").isEqualTo("viridian-forest");
	}

	@Test
	void doesNotNeedPokeApi() {
		UUID pokemonId = capture(trainerId, CaptureRequests.pikachu());
		pokeApi.respondWithStatus(503);
		int requestsBefore = pokeApi.requestCount();

		webClient.get().uri("/trainers/{t}/pokemon/{p}", trainerId, pokemonId)
				.exchange()
				.expectStatus().isOk();

		assertThat(pokeApi.requestCount()).isEqualTo(requestsBefore);
	}

	@Test
	void unknownPokemonIs404() {
		expectNotFound(trainerId, UUID.randomUUID());
	}

	@Test
	void anotherTrainersPokemonIs404() {
		UUID misty = createTrainer("Misty");
		UUID mistysPokemon = capture(misty, CaptureRequests.pikachu());

		expectNotFound(trainerId, mistysPokemon);
	}

	private void expectNotFound(UUID trainer, UUID pokemon) {
		webClient.get().uri("/trainers/{t}/pokemon/{p}", trainer, pokemon)
				.exchange()
				.expectStatus().isEqualTo(HttpStatus.NOT_FOUND)
				.expectHeader().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON)
				.expectBody()
				.jsonPath("$.type").isEqualTo(PROBLEM + "pokemon-not-found");
	}

	private UUID createTrainer(String name) {
		return UUID.fromString(webClient.post().uri("/trainers")
				.contentType(MediaType.APPLICATION_JSON)
				.bodyValue(Map.of("name", name))
				.exchange()
				.expectStatus().isCreated()
				.expectBody(Map.class).returnResult().getResponseBody().get("id").toString());
	}

	private UUID capture(UUID trainer, Map<String, Object> request) {
		return UUID.fromString(webClient.post().uri("/trainers/{id}/pokemon", trainer)
				.contentType(MediaType.APPLICATION_JSON)
				.bodyValue(request)
				.exchange()
				.expectStatus().isCreated()
				.expectBody(Map.class).returnResult().getResponseBody().get("id").toString());
	}
}
