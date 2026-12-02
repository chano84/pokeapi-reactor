package com.betwarrior.trainer.support;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * Payloads de captura (JSON como Map mutable) según contracts/openapi.yaml. Omiten
 * {@code capture.originalTrainerId}, como un cliente en una captura propia: el servicio usa al
 * entrenador que captura. Para otro entrenador original, {@link #withOriginalTrainer}.
 */
public final class CaptureRequests {

	private CaptureRequests() {
	}

	public static Map<String, Object> pikachu() {
		Map<String, Object> request = new HashMap<>();
		request.put("species", "pikachu");
		request.put("individualValues", stats(31, 30, 29, 28, 27, 26));
		request.put("effortValues", stats(4, 252, 0, 0, 0, 252));
		request.put("nature", "JOLLY");
		request.put("ability", "static");
		request.put("gender", "FEMALE");
		request.put("shiny", false);
		request.put("moves", List.of("thunderbolt", "quick-attack", "iron-tail", "thunder-wave"));
		request.put("heldItem", "light-ball");
		request.put("capture", new HashMap<>(Map.of(
				"pokeball", "ultra-ball",
				"caughtAt", "2026-11-20T15:30:00Z",
				"metLevel", 5,
				"metLocation", "viridian-forest")));
		return request;
	}

	public static Map<String, Object> magnemite() {
		Map<String, Object> request = pikachu();
		request.put("species", "magnemite");
		request.put("ability", "sturdy");
		request.put("gender", "GENDERLESS");
		request.put("moves", List.of("thunderbolt", "tackle"));
		request.remove("heldItem");
		return request;
	}

	/** Ejemplar de cualquier especie con fixture: macho, sin objeto. */
	public static Map<String, Object> of(String species, String ability, String... moves) {
		Map<String, Object> request = pikachu();
		request.put("species", species);
		request.put("ability", ability);
		request.put("gender", "MALE");
		request.put("moves", List.of(moves));
		request.remove("heldItem");
		return request;
	}

	public static Map<String, Integer> stats(int hp, int attack, int defense, int spAttack, int spDefense, int speed) {
		Map<String, Integer> stats = new HashMap<>();
		stats.put("hp", hp);
		stats.put("attack", attack);
		stats.put("defense", defense);
		stats.put("specialAttack", spAttack);
		stats.put("specialDefense", spDefense);
		stats.put("speed", speed);
		return stats;
	}

	@SuppressWarnings("unchecked")
	public static Map<String, Object> captureData(Map<String, Object> request) {
		return (Map<String, Object>) request.get("capture");
	}

	/** El mismo payload declarando explícitamente al entrenador original (por ejemplo, un intercambio). */
	public static Map<String, Object> withOriginalTrainer(Map<String, Object> request, UUID originalTrainerId) {
		captureData(request).put("originalTrainerId", originalTrainerId.toString());
		return request;
	}
}
