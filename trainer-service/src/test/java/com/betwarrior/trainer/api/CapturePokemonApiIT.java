package com.betwarrior.trainer.api;

import static com.betwarrior.trainer.support.CaptureRequests.captureData;
import static com.betwarrior.trainer.support.CaptureRequests.stats;
import static org.assertj.core.api.Assertions.assertThat;

import java.util.List;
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

/** US1 - escenarios 1, 2, 4, 9, 10 y 11 de quickstart.md. */
class CapturePokemonApiIT extends PostgresTestBase {

	private static final String PROBLEM = "https://pokeapi-reactor/problems/";
	private static final HttpStatus UNPROCESSABLE = HttpStatus.valueOf(422);

	private UUID trainerId;

	@BeforeEach
	void createTrainer() {
		trainerId = UUID.fromString(webClient.post().uri("/trainers")
				.contentType(MediaType.APPLICATION_JSON)
				.bodyValue(Map.of("name", "Ash"))
				.exchange()
				.expectStatus().isCreated()
				.expectBody(Map.class).returnResult().getResponseBody().get("id").toString());
	}

	@Test
	void firstCaptureGoesToTeamSlotOne() {
		var location = post(CaptureRequests.pikachu())
				.expectStatus().isCreated()
				.expectBody()
				.jsonPath("$.id").isNotEmpty()
				.jsonPath("$.trainerId").isEqualTo(trainerId.toString())
				.jsonPath("$.species.id").isEqualTo(25)
				.jsonPath("$.species.name").isEqualTo("pikachu")
				.jsonPath("$.placement.location").isEqualTo("TEAM")
				.jsonPath("$.placement.slot").isEqualTo(1)
				.jsonPath("$.individualValues.speed").isEqualTo(26)
				.jsonPath("$.effortValues.attack").isEqualTo(252)
				.jsonPath("$.nature").isEqualTo("JOLLY")
				.jsonPath("$.ability.name").isEqualTo("static")
				.jsonPath("$.ability.slot").isEqualTo(1)
				.jsonPath("$.ability.hidden").isEqualTo(false)
				.jsonPath("$.gender").isEqualTo("FEMALE")
				.jsonPath("$.moves.length()").isEqualTo(4)
				.jsonPath("$.heldItem").isEqualTo("light-ball")
				.jsonPath("$.capture.pokeball").isEqualTo("ultra-ball")
				.jsonPath("$.capture.metLevel").isEqualTo(5)
				.returnResult().getResponseHeaders().getLocation();

		assertThat(location).isNotNull();
		assertThat(location.getPath()).startsWith("/trainers/" + trainerId + "/pokemon/");
	}

	@Test
	void originalTrainerDefaultsToTheCapturingTrainer() {
		post(CaptureRequests.pikachu())
				.expectStatus().isCreated()
				.expectBody()
				.jsonPath("$.capture.originalTrainerId").isEqualTo(trainerId.toString());
	}

	@Test
	void explicitOriginalTrainerIsKeptEvenIfNotRegisteredHere() {
		// Un Pokémon recibido por intercambio: lo capturó otro entrenador, que puede no existir en este servicio.
		UUID capturedBy = UUID.randomUUID();

		String id = post(CaptureRequests.withOriginalTrainer(CaptureRequests.pikachu(), capturedBy))
				.expectStatus().isCreated()
				.expectBody()
				.jsonPath("$.trainerId").isEqualTo(trainerId.toString())
				.jsonPath("$.capture.originalTrainerId").isEqualTo(capturedBy.toString())
				.returnResult().getResponseHeaders().getLocation().getPath();

		webClient.get().uri(id).exchange()
				.expectStatus().isOk()
				.expectBody().jsonPath("$.capture.originalTrainerId").isEqualTo(capturedBy.toString());
	}

	@Test
	void seventhCaptureGoesToTheBox() {
		for (int i = 1; i <= 6; i++) {
			post(CaptureRequests.pikachu()).expectStatus().isCreated()
					.expectBody().jsonPath("$.placement.slot").isEqualTo(i);
		}

		post(CaptureRequests.pikachu())
				.expectStatus().isCreated()
				.expectBody()
				.jsonPath("$.placement.location").isEqualTo("BOX")
				.jsonPath("$.placement.slot").isEqualTo(1);
	}

	@Test
	void rejectsCaptureWhenTeamAndBoxAreFull() {
		for (int i = 0; i < 6 + 30; i++) {
			post(CaptureRequests.pikachu()).expectStatus().isCreated();
		}

		expectProblem(post(CaptureRequests.pikachu()), HttpStatus.CONFLICT, "storage-full");
		webClient.get().uri("/trainers/{id}", trainerId).exchange()
				.expectBody().jsonPath("$.box.used").isEqualTo(30).jsonPath("$.team.used").isEqualTo(6);
	}

	@Test
	void rejectsIndividualValueAbove31() {
		var request = CaptureRequests.pikachu();
		request.put("individualValues", stats(31, 31, 31, 31, 31, 32));

		expectProblem(post(request), HttpStatus.BAD_REQUEST, "invalid-input")
				.jsonPath("$.errors[0].field").isEqualTo("individualValues.speed");
	}

	@Test
	void rejectsEffortValuesAbove510() {
		var request = CaptureRequests.pikachu();
		request.put("effortValues", stats(252, 252, 7, 0, 0, 0));

		expectProblem(post(request), HttpStatus.BAD_REQUEST, "invalid-input")
				.jsonPath("$.errors[0].field").isEqualTo("effortValues");
	}

	@Test
	void rejectsDuplicateMoves() {
		var request = CaptureRequests.pikachu();
		request.put("moves", List.of("thunderbolt", "thunderbolt"));

		expectProblem(post(request), HttpStatus.BAD_REQUEST, "invalid-input")
				.jsonPath("$.errors[0].field").isEqualTo("moves");
	}

	@Test
	void rejectsFutureCaptureDate() {
		var request = CaptureRequests.pikachu();
		captureData(request).put("caughtAt", "2999-01-01T00:00:00Z");

		expectProblem(post(request), HttpStatus.BAD_REQUEST, "invalid-input")
				.jsonPath("$.errors[0].field").isEqualTo("capture.caughtAt");
	}

	@Test
	void rejectsAbilityOfAnotherSpecies() {
		var request = CaptureRequests.pikachu();
		request.put("ability", "levitate");

		expectProblem(post(request), UNPROCESSABLE, "ability-not-allowed");
	}

	@Test
	void rejectsMoveTheSpeciesCannotLearn() {
		var request = CaptureRequests.pikachu();
		request.put("moves", List.of("thunderbolt", "splash"));

		expectProblem(post(request), UNPROCESSABLE, "move-not-learnable");
	}

	@Test
	void rejectsUnknownSpecies() {
		var request = CaptureRequests.pikachu();
		request.put("species", "missingno");

		expectProblem(post(request), UNPROCESSABLE, "species-not-found");
	}

	@Test
	void rejectsGenderForGenderlessSpecies() {
		var request = CaptureRequests.magnemite();
		request.put("gender", "MALE");

		expectProblem(post(request), UNPROCESSABLE, "gender-not-allowed");
	}

	@Test
	void acceptsGenderlessSpeciesWithoutHeldItem() {
		post(CaptureRequests.magnemite())
				.expectStatus().isCreated()
				.expectBody()
				.jsonPath("$.gender").isEqualTo("GENDERLESS")
				.jsonPath("$.heldItem").doesNotExist();
	}

	@Test
	void rejectsItemThatIsNotAPokeball() {
		var request = CaptureRequests.pikachu();
		captureData(request).put("pokeball", "potion");

		expectProblem(post(request), UNPROCESSABLE, "invalid-pokeball");
	}

	@Test
	void rejectsUnknownPokeball() {
		var request = CaptureRequests.pikachu();
		captureData(request).put("pokeball", "master-sword");

		expectProblem(post(request), UNPROCESSABLE, "invalid-pokeball");
	}

	@Test
	void rejectsUnknownHeldItem() {
		var request = CaptureRequests.pikachu();
		request.put("heldItem", "master-sword");

		expectProblem(post(request), UNPROCESSABLE, "unknown-item");
	}

	@Test
	void returns404ForUnknownTrainer() {
		expectProblem(webClient.post().uri("/trainers/{id}/pokemon", UUID.randomUUID())
				.contentType(MediaType.APPLICATION_JSON)
				.bodyValue(CaptureRequests.pikachu())
				.exchange(), HttpStatus.NOT_FOUND, "trainer-not-found");
	}

	@Test
	void returns503WhenPokeApiIsDown() {
		pokeApi.respondWithStatus(503);

		expectProblem(post(CaptureRequests.pikachu()), HttpStatus.SERVICE_UNAVAILABLE, "catalog-unavailable");
	}

	private ResponseSpec post(Map<String, Object> request) {
		return webClient.post().uri("/trainers/{id}/pokemon", trainerId)
				.contentType(MediaType.APPLICATION_JSON)
				.bodyValue(request)
				.exchange();
	}

	private static BodyContentSpec expectProblem(
			ResponseSpec response, HttpStatus status, String code) {
		return response
				.expectStatus().isEqualTo(status)
				.expectHeader().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON)
				.expectBody()
				.jsonPath("$.type").isEqualTo(PROBLEM + code)
				.jsonPath("$.status").isEqualTo(status.value());
	}
}
