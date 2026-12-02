package com.betwarrior.trainer.api;

import static com.betwarrior.trainer.support.TrainerApi.capture;
import static com.betwarrior.trainer.support.TrainerApi.createTrainer;

import java.util.Map;
import java.util.UUID;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.test.web.reactive.server.WebTestClient.BodyContentSpec;
import org.springframework.test.web.reactive.server.WebTestClient.ResponseSpec;

import com.betwarrior.trainer.support.CaptureRequests;
import com.betwarrior.trainer.support.PostgresTestBase;

/** US5 - escenarios 13 a 16 de quickstart.md. */
class EvolvePokemonApiIT extends PostgresTestBase {

	private static final String PROBLEM = "https://pokeapi-reactor/problems/";
	private static final HttpStatus UNPROCESSABLE = HttpStatus.valueOf(422);

	private UUID trainerId;

	@BeforeEach
	void createAsh() {
		trainerId = createTrainer(webClient, "Ash");
	}

	@Test
	void magikarpEvolvesIntoGyaradosKeepingIdSlotAndGenetics() {
		capture(webClient, trainerId, CaptureRequests.pikachu());
		capture(webClient, trainerId, CaptureRequests.pikachu());
		UUID magikarp = capture(webClient, trainerId, magikarp());

		evolve(magikarp, "Gyarados")
				.expectStatus().isOk()
				.expectBody()
				.jsonPath("$.id").isEqualTo(magikarp.toString())
				.jsonPath("$.species.id").isEqualTo(130)
				.jsonPath("$.species.name").isEqualTo("gyarados")
				.jsonPath("$.placement.location").isEqualTo("TEAM")
				.jsonPath("$.placement.slot").isEqualTo(3)
				.jsonPath("$.ability.name").isEqualTo("intimidate")
				.jsonPath("$.individualValues.speed").isEqualTo(26)
				.jsonPath("$.effortValues.attack").isEqualTo(252)
				.jsonPath("$.nature").isEqualTo("JOLLY")
				.jsonPath("$.moves[0]").isEqualTo("splash")
				.jsonPath("$.capture.metLocation").isEqualTo("viridian-forest");

		webClient.get().uri("/trainers/{t}/pokemon/{p}", trainerId, magikarp).exchange()
				.expectBody().jsonPath("$.species.name").isEqualTo("gyarados");
	}

	@Test
	void branchedLineAllowsEveryBranch() {
		UUID first = capture(webClient, trainerId, eevee());
		UUID second = capture(webClient, trainerId, eevee());

		evolve(first, "vaporeon").expectStatus().isOk()
				.expectBody().jsonPath("$.ability.name").isEqualTo("water-absorb");
		evolve(second, "umbreon").expectStatus().isOk()
				.expectBody().jsonPath("$.species.name").isEqualTo("umbreon");
	}

	@Test
	void skippingAStageIs422() {
		UUID bulbasaur = capture(webClient, trainerId,
				CaptureRequests.of("bulbasaur", "overgrow", "tackle"));

		expectProblem(evolve(bulbasaur, "venusaur"), UNPROCESSABLE, "invalid-evolution");
	}

	@Test
	void finalStageCannotEvolve() {
		UUID magikarp = capture(webClient, trainerId, magikarp());
		evolve(magikarp, "gyarados").expectStatus().isOk();

		expectProblem(evolve(magikarp, "magikarp"), UNPROCESSABLE, "invalid-evolution");
	}

	@Test
	void unknownTargetSpeciesIs422() {
		UUID magikarp = capture(webClient, trainerId, magikarp());

		expectProblem(evolve(magikarp, "missingno"), UNPROCESSABLE, "species-not-found");
	}

	@Test
	void boxedPokemonIs409NotInActiveTeam() {
		UUID magikarp = capture(webClient, trainerId, magikarp());
		webClient.post().uri("/trainers/{t}/pokemon/{p}/transfer", trainerId, magikarp)
				.contentType(MediaType.APPLICATION_JSON)
				.bodyValue(Map.of("destination", "BOX"))
				.exchange().expectStatus().isOk();

		expectProblem(evolve(magikarp, "gyarados"), HttpStatus.CONFLICT, "not-in-active-team");
	}

	@Test
	void unknownPokemonIs404() {
		expectProblem(evolve(UUID.randomUUID(), "gyarados"), HttpStatus.NOT_FOUND, "pokemon-not-found");
	}

	@Test
	void pokeApiDownIs503AndNothingChanges() {
		UUID magikarp = capture(webClient, trainerId, magikarp());
		clearPokeApiCache();
		pokeApi.respondWithStatus(503);

		expectProblem(evolve(magikarp, "gyarados"), HttpStatus.SERVICE_UNAVAILABLE, "catalog-unavailable");
		webClient.get().uri("/trainers/{t}/pokemon/{p}", trainerId, magikarp).exchange()
				.expectBody().jsonPath("$.species.name").isEqualTo("magikarp");
	}

	@Test
	void missingTargetSpeciesIs400() {
		UUID magikarp = capture(webClient, trainerId, magikarp());

		expectProblem(webClient.post().uri("/trainers/{t}/pokemon/{p}/evolution", trainerId, magikarp)
				.contentType(MediaType.APPLICATION_JSON)
				.bodyValue(Map.of())
				.exchange(), HttpStatus.BAD_REQUEST, "invalid-input");
	}

	private Map<String, Object> magikarp() {
		return CaptureRequests.of("magikarp", "swift-swim", "splash", "tackle");
	}

	private Map<String, Object> eevee() {
		return CaptureRequests.of("eevee", "adaptability", "tackle");
	}

	private ResponseSpec evolve(UUID pokemon, String target) {
		return webClient.post().uri("/trainers/{t}/pokemon/{p}/evolution", trainerId, pokemon)
				.contentType(MediaType.APPLICATION_JSON)
				.bodyValue(Map.of("targetSpecies", target))
				.exchange();
	}

	private static BodyContentSpec expectProblem(ResponseSpec response, HttpStatus status, String code) {
		return response
				.expectStatus().isEqualTo(status)
				.expectHeader().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON)
				.expectBody()
				.jsonPath("$.type").isEqualTo(PROBLEM + code);
	}
}
