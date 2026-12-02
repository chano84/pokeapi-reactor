package com.betwarrior.trainer.infrastructure.config;

import java.time.Duration;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.validation.annotation.Validated;

import com.betwarrior.trainer.domain.trainer.StorageCapacity;

import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;

/** Propiedades {@code trainer.*} de application.yml. */
@Validated
@ConfigurationProperties("trainer")
public record TrainerProperties(@Valid @NotNull Storage storage, @Valid @NotNull PokeApi pokeapi) {

	/**
	 * El equipo tiene exactamente {@link StorageCapacity#TEAM_SIZE} lugares (FR-011): se valida acá para
	 * que una configuración distinta falle al arrancar nombrando la propiedad, y no después al construir
	 * {@link StorageCapacity}. El baúl es configurable (FR-012).
	 */
	public record Storage(
			@Min(value = StorageCapacity.TEAM_SIZE, message = "El equipo activo tiene exactamente 6 lugares")
			@Max(value = StorageCapacity.TEAM_SIZE, message = "El equipo activo tiene exactamente 6 lugares")
			int teamCapacity,
			@Min(1) int boxCapacity) {
	}

	public record PokeApi(@NotNull Duration timeout, @NotNull Duration cacheTtl) {
	}
}
