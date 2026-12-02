package com.betwarrior.trainer.api;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.Map;
import java.util.UUID;

import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;

import com.betwarrior.trainer.support.PostgresTestBase;

class TrainersApiIT extends PostgresTestBase {

	@Test
	void createsTrainerWithLocationAndEmptyStorage() {
		var location = webClient.post().uri("/trainers")
				.contentType(MediaType.APPLICATION_JSON)
				.bodyValue(Map.of("name", "Ash"))
				.exchange()
				.expectStatus().isCreated()
				.expectBody()
				.jsonPath("$.id").isNotEmpty()
				.jsonPath("$.name").isEqualTo("Ash")
				.jsonPath("$.team.used").isEqualTo(0)
				.jsonPath("$.team.capacity").isEqualTo(6)
				.jsonPath("$.box.used").isEqualTo(0)
				.jsonPath("$.box.capacity").isEqualTo(30)
				.returnResult().getResponseHeaders().getLocation();

		assertThat(location).isNotNull();
		webClient.get().uri(location).exchange()
				.expectStatus().isOk()
				.expectBody().jsonPath("$.name").isEqualTo("Ash");
	}

	@Test
	void rejectsBlankNameWithProblemDetails() {
		webClient.post().uri("/trainers")
				.contentType(MediaType.APPLICATION_JSON)
				.bodyValue(Map.of("name", "   "))
				.exchange()
				.expectStatus().isBadRequest()
				.expectHeader().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON)
				.expectBody()
				.jsonPath("$.type").isEqualTo("https://pokeapi-reactor/problems/invalid-input")
				.jsonPath("$.errors[0].field").isEqualTo("name");
	}

	@Test
	void rejectsMissingNameViaContractValidation() {
		webClient.post().uri("/trainers")
				.contentType(MediaType.APPLICATION_JSON)
				.bodyValue(Map.of())
				.exchange()
				.expectStatus().isBadRequest()
				.expectBody().jsonPath("$.errors[0].field").isEqualTo("name");
	}

	@Test
	void returns404ForUnknownTrainer() {
		webClient.get().uri("/trainers/{id}", UUID.randomUUID())
				.exchange()
				.expectStatus().isEqualTo(HttpStatus.NOT_FOUND)
				.expectBody().jsonPath("$.type").isEqualTo("https://pokeapi-reactor/problems/trainer-not-found");
	}

	@Test
	void returns400ForMalformedId() {
		webClient.get().uri("/trainers/not-a-uuid")
				.exchange()
				.expectStatus().isBadRequest();
	}
}
