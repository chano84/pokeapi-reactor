package com.betwarrior.trainer.application.pokemon;

import com.betwarrior.trainer.domain.error.AbilityNotAllowed;
import com.betwarrior.trainer.domain.error.GenderNotAllowed;
import com.betwarrior.trainer.domain.error.InvalidPokeball;
import com.betwarrior.trainer.domain.error.MoveNotLearnable;
import com.betwarrior.trainer.domain.pokemon.AbilityRef;
import com.betwarrior.trainer.domain.pokemon.Gender;
import com.betwarrior.trainer.domain.pokemon.MoveSet;
import com.betwarrior.trainer.domain.pokemon.MoveRef;
import com.betwarrior.trainer.domain.pokemon.ResourceNames;
import com.betwarrior.trainer.domain.species.ItemInfo;
import com.betwarrior.trainer.domain.species.SpeciesInfo;

/**
 * Coherencia del ejemplar con su especie (data-model.md › "Validaciones contra la especie").
 * Función pura: recibe los datos de PokéAPI ya resueltos. Falla con la primera violación.
 */
public final class CapturePolicy {

	private CapturePolicy() {
	}

	/** @return la habilidad tal como la define la especie (con su slot y si es oculta) */
	public static AbilityRef validate(SpeciesInfo species, String ability, Gender gender, MoveSet moves, ItemInfo pokeball) {
		String speciesName = species.ref().name();
		String abilityName = ResourceNames.normalize("ability", ability);

		AbilityRef resolved = species.ability(abilityName)
				.orElseThrow(() -> new AbilityNotAllowed(speciesName, abilityName));

		for (MoveRef move : moves.moves()) {
			if (!species.canLearn(move.name())) {
				throw new MoveNotLearnable(speciesName, move.name());
			}
		}
		if (!species.allows(gender)) {
			throw new GenderNotAllowed(speciesName, gender.name());
		}
		if (!pokeball.isPokeball()) {
			throw new InvalidPokeball(pokeball.name());
		}
		return resolved;
	}
}
