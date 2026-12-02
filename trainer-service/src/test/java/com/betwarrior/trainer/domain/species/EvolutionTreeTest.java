package com.betwarrior.trainer.domain.species;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.List;

import org.junit.jupiter.api.Test;

import com.betwarrior.trainer.domain.pokemon.SpeciesRef;

class EvolutionTreeTest {

	static final EvolutionTree BULBASAUR_LINE = node(1, "bulbasaur", node(2, "ivysaur", node(3, "venusaur")));
	static final EvolutionTree EEVEE_LINE = node(133, "eevee", node(134, "vaporeon"), node(135, "jolteon"),
			node(197, "umbreon"));
	static final EvolutionTree MAGIKARP_LINE = node(129, "magikarp", node(130, "gyarados"));

	@Test
	void directEvolutionIsValid() {
		assertThat(BULBASAUR_LINE.isDirectEvolution("bulbasaur", "ivysaur")).isTrue();
		assertThat(BULBASAUR_LINE.isDirectEvolution("ivysaur", "venusaur")).isTrue();
	}

	@Test
	void skippingAStageIsInvalid() {
		assertThat(BULBASAUR_LINE.isDirectEvolution("bulbasaur", "venusaur")).isFalse();
	}

	@Test
	void evolvingBackwardsIsInvalid() {
		assertThat(BULBASAUR_LINE.isDirectEvolution("ivysaur", "bulbasaur")).isFalse();
	}

	@Test
	void everyBranchOfABranchedLineIsValid() {
		assertThat(EEVEE_LINE.isDirectEvolution("eevee", "vaporeon")).isTrue();
		assertThat(EEVEE_LINE.isDirectEvolution("eevee", "umbreon")).isTrue();
		assertThat(EEVEE_LINE.isDirectEvolution("vaporeon", "umbreon")).isFalse();
	}

	@Test
	void finalStageHasNoEvolutions() {
		assertThat(MAGIKARP_LINE.isDirectEvolution("gyarados", "magikarp")).isFalse();
		assertThat(MAGIKARP_LINE.evolutionsOf("gyarados")).isEmpty();
	}

	@Test
	void speciesOutsideTheTreeIsInvalid() {
		assertThat(MAGIKARP_LINE.isDirectEvolution("pikachu", "raichu")).isFalse();
		assertThat(MAGIKARP_LINE.isDirectEvolution("magikarp", "raichu")).isFalse();
	}

	@Test
	void listsDirectEvolutions() {
		assertThat(EEVEE_LINE.evolutionsOf("eevee")).extracting(SpeciesRef::name)
				.containsExactly("vaporeon", "jolteon", "umbreon");
	}

	static EvolutionTree node(int id, String name, EvolutionTree... evolvesTo) {
		return new EvolutionTree(new SpeciesRef(id, name), List.of(evolvesTo));
	}
}
