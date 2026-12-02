package com.betwarrior.trainer.domain.pokemon;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.util.List;

import org.junit.jupiter.api.Test;

import com.betwarrior.trainer.domain.error.InvalidEvolution;
import com.betwarrior.trainer.domain.species.EvolutionTree;
import com.betwarrior.trainer.support.Pokemons;

/** Rasgos del ejemplar: al evolucionar cambian especie y habilidad, y nada más (FR-022 a FR-024, R8). */
class PokemonTraitsTest {

	private static final SpeciesRef MAGIKARP = new SpeciesRef(129, "magikarp");
	private static final SpeciesRef GYARADOS = new SpeciesRef(130, "gyarados");
	private static final EvolutionTree MAGIKARP_LINE = new EvolutionTree(MAGIKARP,
			List.of(new EvolutionTree(GYARADOS, List.of())));
	private static final List<AbilityRef> GYARADOS_ABILITIES = List.of(
			new AbilityRef("intimidate", 1, false), new AbilityRef("moxie", 3, true));

	@Test
	void evolutionChangesOnlySpeciesAndAbility() {
		var magikarp = magikarp(new AbilityRef("swift-swim", 1, false));

		var gyarados = magikarp.evolveTo(GYARADOS, MAGIKARP_LINE, GYARADOS_ABILITIES);

		assertThat(gyarados.species()).isEqualTo(GYARADOS);
		assertThat(gyarados.ability()).isEqualTo(new AbilityRef("intimidate", 1, false));
		assertThat(gyarados).usingRecursiveComparison().ignoringFields("species", "ability").isEqualTo(magikarp);
	}

	@Test
	void hiddenAbilityStaysHidden() {
		assertThat(magikarp(new AbilityRef("rattled", 3, true)).evolveTo(GYARADOS, MAGIKARP_LINE, GYARADOS_ABILITIES).ability())
				.isEqualTo(new AbilityRef("moxie", 3, true));
	}

	@Test
	void hiddenAbilityFallsBackToTheSameSlotWhenTheTargetHasNoHiddenAbility() {
		var evolved = magikarp(new AbilityRef("rattled", 3, true)).evolveTo(GYARADOS, MAGIKARP_LINE,
				List.of(new AbilityRef("intimidate", 1, false), new AbilityRef("moxie", 3, false)));

		assertThat(evolved.ability()).isEqualTo(new AbilityRef("moxie", 3, false));
	}

	@Test
	void fallsBackToSlotOneWhenTheTargetHasNoAbilityInTheSameSlot() {
		var eevee = new SpeciesRef(133, "eevee");
		var vaporeon = new SpeciesRef(134, "vaporeon");
		var tree = new EvolutionTree(eevee, List.of(new EvolutionTree(vaporeon, List.of())));
		var traits = Pokemons.traits(eevee, new AbilityRef("adaptability", 2, false), MoveSet.of("tackle"));

		var evolved = traits.evolveTo(vaporeon, tree,
				List.of(new AbilityRef("water-absorb", 1, false), new AbilityRef("hydration", 3, true)));

		assertThat(evolved.ability()).isEqualTo(new AbilityRef("water-absorb", 1, false));
	}

	@Test
	void targetMustBeADirectEvolution() {
		assertThatThrownBy(() -> magikarp(new AbilityRef("swift-swim", 1, false))
				.evolveTo(new SpeciesRef(26, "raichu"), MAGIKARP_LINE, GYARADOS_ABILITIES))
				.isInstanceOf(InvalidEvolution.class)
				.hasMessageContaining("magikarp").hasMessageContaining("raichu");
	}

	@Test
	void targetWithoutAbilitiesIsAnInconsistentCatalog() {
		assertThatThrownBy(() -> magikarp(new AbilityRef("swift-swim", 1, false))
				.evolveTo(GYARADOS, MAGIKARP_LINE, List.of()))
				.isInstanceOf(IllegalStateException.class);
	}

	@Test
	void everyTraitIsRequired() {
		var p = Pokemons.pikachuTraits();
		assertThatThrownBy(() -> new PokemonTraits(null, p.individualValues(), p.effortValues(), p.nature(), p.ability(), p.gender(),
				p.shiny(), p.moves(), p.heldItem()))
				.isInstanceOf(NullPointerException.class).hasMessage("species");
	}

	private static PokemonTraits magikarp(AbilityRef ability) {
		return Pokemons.traits(MAGIKARP, ability, MoveSet.of("splash", "tackle"));
	}
}
