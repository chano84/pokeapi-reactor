package com.betwarrior.trainer.domain.pokemon;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.util.List;

import org.junit.jupiter.api.Test;

import com.betwarrior.trainer.domain.error.NotInActiveTeam;
import com.betwarrior.trainer.domain.species.EvolutionTree;
import com.betwarrior.trainer.domain.storage.Location;
import com.betwarrior.trainer.domain.storage.Placement;
import com.betwarrior.trainer.domain.trainer.TrainerId;
import com.betwarrior.trainer.support.Pokemons;

/**
 * Evolución desde el agregado: la regla de posesión (solo desde el equipo) y lo que se conserva del
 * ejemplar. Las reglas de especie y habilidad están en {@link PokemonTraitsTest}.
 */
class OwnedPokemonEvolveTest {

	private static final SpeciesRef MAGIKARP = new SpeciesRef(129, "magikarp");
	private static final SpeciesRef GYARADOS = new SpeciesRef(130, "gyarados");
	private static final EvolutionTree MAGIKARP_LINE = new EvolutionTree(MAGIKARP,
			List.of(new EvolutionTree(GYARADOS, List.of())));
	private static final List<AbilityRef> GYARADOS_ABILITIES = List.of(
			new AbilityRef("intimidate", 1, false), new AbilityRef("moxie", 3, true));

	@Test
	void keepsIdentityOwnerPlacementAndCaptureAndEvolvesTheTraits() {
		var magikarp = magikarp(new Placement(Location.TEAM, 3));

		var gyarados = magikarp.evolveTo(GYARADOS, MAGIKARP_LINE, GYARADOS_ABILITIES);

		assertThat(gyarados.traits())
				.isEqualTo(magikarp.traits().evolveTo(GYARADOS, MAGIKARP_LINE, GYARADOS_ABILITIES));
		assertThat(gyarados).usingRecursiveComparison().ignoringFields("traits").isEqualTo(magikarp);
	}

	@Test
	void onlyActiveTeamMembersCanEvolve() {
		var boxed = magikarp(new Placement(Location.BOX, 1));

		assertThatThrownBy(() -> boxed.evolveTo(GYARADOS, MAGIKARP_LINE, GYARADOS_ABILITIES))
				.isInstanceOf(NotInActiveTeam.class);
	}

	@Test
	void theTeamRuleIsReportedBeforeAnInvalidTarget() {
		var boxed = magikarp(new Placement(Location.BOX, 1));

		assertThatThrownBy(() -> boxed.evolveTo(new SpeciesRef(26, "raichu"), MAGIKARP_LINE, GYARADOS_ABILITIES))
				.isInstanceOf(NotInActiveTeam.class);
	}

	private static OwnedPokemon magikarp(Placement placement) {
		var p = Pokemons.pikachu(TrainerId.random(), placement);
		return Pokemons.withTraits(p, Pokemons.traits(MAGIKARP, new AbilityRef("swift-swim", 1, false),
				MoveSet.of("splash", "tackle")));
	}
}
