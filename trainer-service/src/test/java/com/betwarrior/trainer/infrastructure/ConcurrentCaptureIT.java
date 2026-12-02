package com.betwarrior.trainer.infrastructure;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.Duration;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.function.Function;
import java.util.stream.Collectors;

import org.junit.jupiter.api.Test;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.http.MediaType;
import org.springframework.web.reactive.function.client.WebClient;

import com.betwarrior.trainer.support.CaptureRequests;
import com.betwarrior.trainer.support.PostgresTestBase;
import com.betwarrior.trainer.support.TrainerApi;

import reactor.core.publisher.Flux;

/**
 * SC-002: 50 capturas simultáneas para el mismo entrenador (capacidad 6 + 30). Entran exactamente
 * 36, las 14 restantes reciben 409 storage-full, y ningún slot se repite ni se sale de rango.
 */
class ConcurrentCaptureIT extends PostgresTestBase {

	private static final int REQUESTS = 50;

	@LocalServerPort
	private int port;

	@Test
	void fiftyConcurrentCapturesNeverExceedCapacity() {
		UUID trainer = TrainerApi.createTrainer(webClient, "Ash");
		WebClient http = WebClient.create("http://localhost:" + port);
		Map<String, Object> request = CaptureRequests.magnemite();

		List<Integer> statuses = Flux.range(0, REQUESTS)
				.flatMap(i -> http.post().uri("/trainers/{id}/pokemon", trainer)
						.contentType(MediaType.APPLICATION_JSON)
						.bodyValue(request)
						.exchangeToMono(response -> response.releaseBody()
								.thenReturn(response.statusCode().value())), REQUESTS)
				.collectList()
				.block(Duration.ofSeconds(60));

		Map<Integer, Long> byStatus = statuses.stream()
				.collect(Collectors.groupingBy(Function.identity(), Collectors.counting()));
		assertThat(byStatus).containsOnly(Map.entry(201, 36L), Map.entry(409, 14L));

		assertThat(slots(trainer, "TEAM")).containsExactly(1, 2, 3, 4, 5, 6);
		assertThat(slots(trainer, "BOX")).hasSize(30).doesNotHaveDuplicates()
				.allSatisfy(slot -> assertThat(slot).isBetween(1, 30));
	}

	private List<Integer> slots(UUID trainer, String location) {
		return databaseClient.sql("SELECT slot FROM owned_pokemon WHERE owner_id = :owner AND location = :location ORDER BY slot")
				.bind("owner", trainer)
				.bind("location", location)
				.map(row -> row.get("slot", Integer.class))
				.all()
				.collectList()
				.block();
	}
}
