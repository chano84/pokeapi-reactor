package com.betwarrior.trainer.api;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;

import com.betwarrior.trainer.support.PostgresTestBase;

/** Swagger UI sirve el contrato versionado en specs/ (T076). */
class ApiDocsIT extends PostgresTestBase {

	@Test
	void servesTheContract() {
		String contract = webClient.get().uri("/openapi.yaml")
				.exchange()
				.expectStatus().isOk()
				.expectBody(String.class).returnResult().getResponseBody();

		assertThat(contract).startsWith("openapi: 3").contains("/trainers/{trainerId}/team");
	}

	@Test
	void swaggerUiPointsAtTheContract() {
		webClient.get().uri("/swagger-ui.html")
				.exchange()
				.expectStatus().is3xxRedirection();

		webClient.get().uri("/v3/api-docs/swagger-config")
				.exchange()
				.expectStatus().isOk()
				.expectBody().jsonPath("$.url").isEqualTo("/openapi.yaml");
	}
}
