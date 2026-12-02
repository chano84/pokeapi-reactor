package com.betwarrior.trainer.api;

import static com.betwarrior.trainer.support.TrainerApi.capture;
import static com.betwarrior.trainer.support.TrainerApi.createTrainer;
import static org.hamcrest.Matchers.endsWith;

import java.util.UUID;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;

import com.betwarrior.trainer.support.CaptureRequests;
import com.betwarrior.trainer.support.PostgresTestBase;

/** US3 - escenario 5 de quickstart.md: vista compuesta ejemplar + especie (FR-018, research R10). */
class ActiveTeamApiIT extends PostgresTestBase {

	private static final String PROBLEM = "https://pokeapi-reactor/problems/";

	private UUID trainerId;

	@BeforeEach
	void createAsh() {
		trainerId = createTrainer(webClient, "Ash");
	}

	@Test
	void listsTeamOrderedBySlotWithSpeciesData() {
		var shinyPikachu = CaptureRequests.pikachu();
		shinyPikachu.put("shiny", true);
		UUID first = capture(webClient, trainerId, CaptureRequests.pikachu());
		capture(webClient, trainerId, CaptureRequests.magnemite());
		capture(webClient, trainerId, shinyPikachu);

		webClient.get().uri("/trainers/{t}/team", trainerId)
				.exchange()
				.expectStatus().isOk()
				.expectBody()
				.jsonPath("$.length()").isEqualTo(3)
				.jsonPath("$[0].pokemon.id").isEqualTo(first.toString())
				.jsonPath("$[0].pokemon.placement.slot").isEqualTo(1)
				.jsonPath("$[0].pokemon.individualValues.speed").isEqualTo(26)
				.jsonPath("$[0].species.id").isEqualTo(25)
				.jsonPath("$[0].species.name").isEqualTo("pikachu")
				.jsonPath("$[0].species.types[0]").isEqualTo("electric")
				.jsonPath("$[0].species.baseStats.hp").isEqualTo(35)
				.jsonPath("$[0].species.baseStats.speed").isEqualTo(90)
				.jsonPath("$[0].species.sprite").value(endsWith("/25.png"))
				.jsonPath("$[1].pokemon.placement.slot").isEqualTo(2)
				.jsonPath("$[1].species.name").isEqualTo("magnemite")
				.jsonPath("$[1].species.types[0]").isEqualTo("electric")
				.jsonPath("$[1].species.types[1]").isEqualTo("steel")
				.jsonPath("$[2].pokemon.placement.slot").isEqualTo(3)
				.jsonPath("$[2].pokemon.shiny").isEqualTo(true)
				.jsonPath("$[2].species.sprite").value(endsWith("/shiny/25.png"));
	}

	@Test
	void emptyTeamIsAnEmptyList() {
		webClient.get().uri("/trainers/{t}/team", trainerId)
				.exchange()
				.expectStatus().isOk()
				.expectBody().json("[]");
	}

	@Test
	void pokeApiDownWithoutCacheIs503() {
		capture(webClient, trainerId, CaptureRequests.pikachu());
		clearPokeApiCache();
		pokeApi.respondWithStatus(503);

		webClient.get().uri("/trainers/{t}/team", trainerId)
				.exchange()
				.expectStatus().isEqualTo(HttpStatus.SERVICE_UNAVAILABLE)
				.expectHeader().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON)
				.expectBody().jsonPath("$.type").isEqualTo(PROBLEM + "catalog-unavailable");
	}

	@Test
	void pokeApiDownButSpeciesCachedStillWorks() {
		capture(webClient, trainerId, CaptureRequests.pikachu());
		pokeApi.respondWithStatus(503);

		webClient.get().uri("/trainers/{t}/team", trainerId)
				.exchange()
				.expectStatus().isOk()
				.expectBody().jsonPath("$.length()").isEqualTo(1);
	}

	@Test
	void unknownTrainerIs404() {
		webClient.get().uri("/trainers/{t}/team", UUID.randomUUID())
				.exchange()
				.expectStatus().isNotFound()
				.expectBody().jsonPath("$.type").isEqualTo(PROBLEM + "trainer-not-found");
	}
}
