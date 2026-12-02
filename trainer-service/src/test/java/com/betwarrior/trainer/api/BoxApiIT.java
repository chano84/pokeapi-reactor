package com.betwarrior.trainer.api;

import static com.betwarrior.trainer.support.TrainerApi.createTrainer;

import java.util.UUID;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;

import com.betwarrior.trainer.application.port.PokemonRepository;
import com.betwarrior.trainer.domain.storage.Location;
import com.betwarrior.trainer.domain.storage.Placement;
import com.betwarrior.trainer.domain.trainer.TrainerId;
import com.betwarrior.trainer.support.Pokemons;
import com.betwarrior.trainer.support.PostgresTestBase;

/** US3 - escenario 6 de quickstart.md: baúl paginado y ordenado por slot (FR-019). */
class BoxApiIT extends PostgresTestBase {

	private static final String PROBLEM = "https://pokeapi-reactor/problems/";

	@Autowired
	PokemonRepository pokemons;

	private UUID trainerId;

	@BeforeEach
	void createAsh() {
		trainerId = createTrainer(webClient, "Ash");
	}

	@Test
	void pagesTwentyFivePokemonInSlotOrder() {
		// Se insertan en orden inverso: el orden de la respuesta tiene que salir del slot, no de la inserción.
		var owner = new TrainerId(trainerId);
		for (int slot = 25; slot >= 1; slot--) {
			pokemons.insert(Pokemons.pikachu(owner, new Placement(Location.BOX, slot))).block();
		}
		pokemons.insert(Pokemons.pikachu(owner, new Placement(Location.TEAM, 1))).block();

		page(0).jsonPath("$.items.length()").isEqualTo(10)
				.jsonPath("$.items[0].placement.slot").isEqualTo(1)
				.jsonPath("$.items[9].placement.slot").isEqualTo(10)
				.jsonPath("$.items[0].placement.location").isEqualTo("BOX")
				.jsonPath("$.page").isEqualTo(0)
				.jsonPath("$.size").isEqualTo(10)
				.jsonPath("$.totalItems").isEqualTo(25)
				.jsonPath("$.capacity").isEqualTo(30);
		page(1).jsonPath("$.items[0].placement.slot").isEqualTo(11);
		page(2).jsonPath("$.items.length()").isEqualTo(5)
				.jsonPath("$.items[4].placement.slot").isEqualTo(25);
		page(3).jsonPath("$.items.length()").isEqualTo(0).jsonPath("$.totalItems").isEqualTo(25);
	}

	@Test
	void emptyBoxHasNoItems() {
		page(0).jsonPath("$.items.length()").isEqualTo(0)
				.jsonPath("$.totalItems").isEqualTo(0)
				.jsonPath("$.capacity").isEqualTo(30);
	}

	@Test
	void doesNotNeedPokeApi() {
		pokemons.insert(Pokemons.pikachu(new TrainerId(trainerId), new Placement(Location.BOX, 1))).block();
		pokeApi.respondWithStatus(503);

		page(0).jsonPath("$.items.length()").isEqualTo(1);
	}

	@Test
	void sizeAbove30Is400() {
		webClient.get().uri("/trainers/{t}/box?size=31", trainerId)
				.exchange()
				.expectStatus().isBadRequest()
				.expectBody()
				.jsonPath("$.type").isEqualTo(PROBLEM + "invalid-input")
				.jsonPath("$.errors[0].field").isEqualTo("size");
	}

	@Test
	void unknownTrainerIs404() {
		webClient.get().uri("/trainers/{t}/box", UUID.randomUUID())
				.exchange()
				.expectStatus().isNotFound()
				.expectBody().jsonPath("$.type").isEqualTo(PROBLEM + "trainer-not-found");
	}

	private org.springframework.test.web.reactive.server.WebTestClient.BodyContentSpec page(int page) {
		return webClient.get().uri("/trainers/{t}/box?page={p}&size=10", trainerId, page)
				.exchange()
				.expectStatus().isOk()
				.expectBody();
	}
}
