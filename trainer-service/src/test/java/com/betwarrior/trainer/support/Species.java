package com.betwarrior.trainer.support;

import java.util.List;
import java.util.Set;

import com.betwarrior.trainer.domain.pokemon.StatValues;
import com.betwarrior.trainer.domain.pokemon.AbilityRef;
import com.betwarrior.trainer.domain.pokemon.SpeciesRef;
import com.betwarrior.trainer.domain.species.BaseStats;
import com.betwarrior.trainer.domain.species.SpeciesInfo;

/** SpeciesInfo de prueba con datos reales de PokéAPI (mismos valores que los fixtures). */
public final class Species {

	private Species() {
	}

	public static SpeciesInfo pikachu() {
		return new SpeciesInfo(new SpeciesRef(25, "pikachu"), List.of("electric"),
				new BaseStats(new StatValues(35, 55, 40, 50, 50, 90)),
				"https://example.test/25.png", "https://example.test/shiny/25.png",
				List.of(new AbilityRef("static", 1, false), new AbilityRef("lightning-rod", 3, true)),
				Set.of("thunderbolt", "quick-attack", "iron-tail", "thunder-wave", "thunder-shock"),
				4);
	}

	public static SpeciesInfo withGenderRate(SpeciesInfo base, int genderRate) {
		return new SpeciesInfo(base.ref(), base.types(), base.baseStats(), base.sprite(), base.shinySprite(),
				base.abilities(), base.learnableMoves(), genderRate);
	}
}
