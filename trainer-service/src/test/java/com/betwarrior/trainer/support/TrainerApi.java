package com.betwarrior.trainer.support;

import java.util.Map;
import java.util.UUID;

import org.springframework.http.MediaType;
import org.springframework.test.web.reactive.server.WebTestClient;

/** Atajos HTTP compartidos por los tests de API. */
public final class TrainerApi {

	private TrainerApi() {
	}

	public static UUID createTrainer(WebTestClient client, String name) {
		return idOf(client.post().uri("/trainers")
				.contentType(MediaType.APPLICATION_JSON)
				.bodyValue(Map.of("name", name)), client);
	}

	public static UUID capture(WebTestClient client, UUID trainer, Map<String, Object> request) {
		return idOf(client.post().uri("/trainers/{id}/pokemon", trainer)
				.contentType(MediaType.APPLICATION_JSON)
				.bodyValue(request), client);
	}

	private static UUID idOf(WebTestClient.RequestHeadersSpec<?> request, WebTestClient client) {
		return UUID.fromString(request.exchange()
				.expectStatus().isCreated()
				.expectBody(Map.class).returnResult().getResponseBody().get("id").toString());
	}
}
