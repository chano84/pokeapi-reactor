package com.betwarrior.trainer.infrastructure.config;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import jakarta.validation.ConstraintViolation;
import jakarta.validation.Validation;
import jakarta.validation.Validator;

/**
 * La configuración falla al arrancar con un mensaje claro si no respeta el dominio: el equipo tiene
 * exactamente 6 lugares (StorageCapacity) y el baúl al menos 1.
 */
class TrainerPropertiesTest {

	private static final Validator validator = Validation.buildDefaultValidatorFactory().getValidator();

	@ParameterizedTest(name = "team={0}, box={1} → válido={2}")
	@CsvSource({
			"6, 30, true",
			"6, 1, true",
			"5, 30, false",
			"7, 30, false",
			"6, 0, false" })
	void storageMatchesTheDomainRules(int team, int box, boolean valid) {
		var violations = validator.validate(new TrainerProperties.Storage(team, box));

		assertThat(violations.isEmpty()).isEqualTo(valid);
	}

	@ParameterizedTest
	@CsvSource({ "5", "7" })
	void teamCapacityViolationNamesTheProperty(int team) {
		var violations = validator.validate(new TrainerProperties.Storage(team, 30));

		assertThat(violations).extracting(ConstraintViolation::getPropertyPath).map(Object::toString)
				.containsExactly("teamCapacity");
	}
}
