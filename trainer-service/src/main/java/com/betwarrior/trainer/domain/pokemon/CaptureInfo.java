package com.betwarrior.trainer.domain.pokemon;

import java.time.Clock;
import java.time.Instant;
import java.util.Objects;

import com.betwarrior.trainer.domain.error.InvalidInput;
import com.betwarrior.trainer.domain.trainer.TrainerId;

/**
 * Datos de origen, inmutables (FR-007). El entrenador original (OT) se registra aparte del dueño
 * actual (FR-010).
 */
public record CaptureInfo(TrainerId originalTrainer, ItemRef pokeball, Instant caughtAt, int metLevel, String metLocation) {

	public static final int MAX_LOCATION_LENGTH = 100;

	public CaptureInfo {
		Objects.requireNonNull(originalTrainer, "originalTrainer");
		Objects.requireNonNull(pokeball, "pokeball");
		Objects.requireNonNull(caughtAt, "caughtAt");
		if (metLevel < 1 || metLevel > 100) {
			throw new InvalidInput("capture.metLevel", "El nivel de captura debe estar entre 1 y 100 (vino " + metLevel + ")");
		}
		metLocation = metLocation == null ? "" : metLocation.strip();
		if (metLocation.isEmpty() || metLocation.length() > MAX_LOCATION_LENGTH) {
			throw new InvalidInput("capture.metLocation",
					"La ubicación de captura es obligatoria y tiene hasta " + MAX_LOCATION_LENGTH + " caracteres");
		}
	}

	/**
	 * Captura nueva: además valida que la fecha no sea futura. La reconstrucción desde la base usa el
	 * constructor, porque una fecha guardada ya fue validada.
	 */
	public static CaptureInfo captured(TrainerId originalTrainer, ItemRef pokeball, Instant caughtAt, int metLevel,
			String metLocation, Clock clock) {
		if (caughtAt != null && caughtAt.isAfter(clock.instant())) {
			throw new InvalidInput("capture.caughtAt", "La fecha de captura no puede ser futura");
		}
		return new CaptureInfo(originalTrainer, pokeball, caughtAt, metLevel, metLocation);
	}
}
