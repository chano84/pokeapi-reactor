package com.betwarrior.trainer.application.pokemon;

import java.time.Instant;
import java.util.Optional;

import com.betwarrior.trainer.domain.pokemon.EffortValues;
import com.betwarrior.trainer.domain.pokemon.Gender;
import com.betwarrior.trainer.domain.pokemon.IndividualValues;
import com.betwarrior.trainer.domain.pokemon.MoveSet;
import com.betwarrior.trainer.domain.pokemon.Nature;
import com.betwarrior.trainer.domain.trainer.TrainerId;

/**
 * Pedido de captura ya convertido a tipos de dominio: las invariantes propias del ejemplar (IVs, EVs,
 * movimientos) ya se validaron al construirlo. Lo que depende de la especie se valida en el caso de uso.
 */
public record CaptureCommand(
		TrainerId trainer,
		String species,
		IndividualValues individualValues,
		EffortValues effortValues,
		Nature nature,
		String ability,
		Gender gender,
		boolean shiny,
		MoveSet moves,
		Optional<String> heldItem,
		TrainerId originalTrainer,
		String pokeball,
		Instant caughtAt,
		int metLevel,
		String metLocation) {
}
