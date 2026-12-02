package com.betwarrior.trainer.domain.pokemon;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import com.betwarrior.trainer.domain.error.InvalidInput;
import com.betwarrior.trainer.domain.trainer.TrainerId;

/** data-model.md › CaptureInfo.metLevel (1–100) y CaptureInfo.caughtAt (no futura). */
class CaptureInfoTest {

	private static final Instant NOW = Instant.parse("2026-12-01T12:00:00Z");
	private static final Clock CLOCK = Clock.fixed(NOW, ZoneOffset.UTC);
	private static final TrainerId OT = TrainerId.random();
	private static final ItemRef BALL = new ItemRef("ultra-ball");

	@ParameterizedTest
	@ValueSource(ints = { 1, 100 })
	void acceptsLevelBoundaries(int level) {
		assertThat(CaptureInfo.captured(OT, BALL, NOW, level, "viridian-forest", CLOCK).metLevel()).isEqualTo(level);
	}

	@ParameterizedTest
	@ValueSource(ints = { 0, 101 })
	void rejectsLevelOutOfRange(int level) {
		assertThatThrownBy(() -> CaptureInfo.captured(OT, BALL, NOW, level, "viridian-forest", CLOCK))
				.isInstanceOf(InvalidInput.class)
				.extracting("field").isEqualTo("capture.metLevel");
	}

	@Test
	void acceptsCaptureAtThisInstant() {
		assertThat(CaptureInfo.captured(OT, BALL, NOW, 5, "route-1", CLOCK).caughtAt()).isEqualTo(NOW);
	}

	@Test
	void rejectsFutureCaptureDate() {
		assertThatThrownBy(() -> CaptureInfo.captured(OT, BALL, NOW.plusSeconds(1), 5, "route-1", CLOCK))
				.isInstanceOf(InvalidInput.class)
				.extracting("field").isEqualTo("capture.caughtAt");
	}

	@Test
	void rejectsBlankLocation() {
		assertThatThrownBy(() -> CaptureInfo.captured(OT, BALL, NOW, 5, " ", CLOCK))
				.isInstanceOf(InvalidInput.class)
				.extracting("field").isEqualTo("capture.metLocation");
	}

	@Test
	void rejectsMissingOrTooLongLocation() {
		assertThatThrownBy(() -> CaptureInfo.captured(OT, BALL, NOW, 5, null, CLOCK))
				.isInstanceOf(InvalidInput.class);
		assertThatThrownBy(() -> CaptureInfo.captured(OT, BALL, NOW, 5, "x".repeat(CaptureInfo.MAX_LOCATION_LENGTH + 1), CLOCK))
				.isInstanceOf(InvalidInput.class);
	}

	@Test
	void stripsLocationAndAcceptsMaximumLength() {
		assertThat(CaptureInfo.captured(OT, BALL, NOW, 5, "  viridian-forest ", CLOCK).metLocation())
				.isEqualTo("viridian-forest");
		assertThat(CaptureInfo.captured(OT, BALL, NOW, 5, "x".repeat(CaptureInfo.MAX_LOCATION_LENGTH), CLOCK).metLocation())
				.hasSize(CaptureInfo.MAX_LOCATION_LENGTH);
	}

	@Test
	void captureDateIsRequired() {
		assertThatThrownBy(() -> CaptureInfo.captured(OT, BALL, null, 5, "route-1", CLOCK))
				.isInstanceOf(NullPointerException.class);
	}
}
