package com.betwarrior.trainer.domain.species;

import java.util.List;
import java.util.Optional;
import java.util.Set;

import com.betwarrior.trainer.domain.pokemon.AbilityRef;
import com.betwarrior.trainer.domain.pokemon.Gender;
import com.betwarrior.trainer.domain.pokemon.SpeciesRef;

/**
 * Datos de especie traducidos desde PokéAPI (capa anticorrupción, research R6). No se persisten:
 * se consultan y se cachean.
 *
 * @param genderRate octavos de probabilidad de ser hembra: -1 sin género, 0 solo macho, 8 solo hembra
 */
public record SpeciesInfo(
		SpeciesRef ref,
		List<String> types,
		BaseStats baseStats,
		String sprite,
		String shinySprite,
		List<AbilityRef> abilities,
		Set<String> learnableMoves,
		int genderRate) {

	public static final int GENDERLESS = -1;
	public static final int MALE_ONLY = 0;
	public static final int FEMALE_ONLY = 8;

	public SpeciesInfo {
		types = List.copyOf(types);
		abilities = List.copyOf(abilities);
		learnableMoves = Set.copyOf(learnableMoves);
	}

	public Optional<AbilityRef> ability(String name) {
		return abilities.stream().filter(a -> a.name().equals(name)).findFirst();
	}

	public boolean canLearn(String move) {
		return learnableMoves.contains(move);
	}

	public boolean allows(Gender gender) {
		return switch (genderRate) {
			case GENDERLESS -> gender == Gender.GENDERLESS;
			case MALE_ONLY -> gender == Gender.MALE;
			case FEMALE_ONLY -> gender == Gender.FEMALE;
			default -> gender != Gender.GENDERLESS;
		};
	}
}
