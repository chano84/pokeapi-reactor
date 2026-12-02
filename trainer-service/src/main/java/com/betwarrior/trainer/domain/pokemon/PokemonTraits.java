package com.betwarrior.trainer.domain.pokemon;

import java.util.List;
import java.util.Objects;
import java.util.Optional;

import com.betwarrior.trainer.domain.error.InvalidEvolution;
import com.betwarrior.trainer.domain.species.EvolutionTree;

/**
 * Lo que el ejemplar es: su especie y sus rasgos individuales. Value object sin identidad propia: la
 * identidad, el dueño, la ubicación y la captura son de {@link OwnedPokemon}, que lo contiene.
 * <p>
 * IVs, EVs, naturaleza, género, variocolor, movimientos y objeto no cambian al evolucionar
 * (FR-024); solo cambian la especie y la habilidad.
 */
public record PokemonTraits(
		SpeciesRef species,
		IndividualValues individualValues,
		EffortValues effortValues,
		Nature nature,
		AbilityRef ability,
		Gender gender,
		boolean shiny,
		MoveSet moves,
		Optional<ItemRef> heldItem) {

	public PokemonTraits {
		Objects.requireNonNull(species, "species");
		Objects.requireNonNull(individualValues, "individualValues");
		Objects.requireNonNull(effortValues, "effortValues");
		Objects.requireNonNull(nature, "nature");
		Objects.requireNonNull(ability, "ability");
		Objects.requireNonNull(gender, "gender");
		Objects.requireNonNull(moves, "moves");
		Objects.requireNonNull(heldItem, "heldItem");
	}

	/**
	 * Evolución hacia una evolución directa (FR-022, R8): cambia especie y habilidad; el resto se conserva.
	 *
	 * @param targetAbilities habilidades de la especie destino
	 */
	public PokemonTraits evolveTo(SpeciesRef target, EvolutionTree line, List<AbilityRef> targetAbilities) {
		if (!line.isDirectEvolution(species.name(), target.name())) {
			throw new InvalidEvolution(species.name(), target.name());
		}
		return new PokemonTraits(target, individualValues, effortValues, nature, abilityAfterEvolution(targetAbilities), gender, shiny,
				moves, heldItem);
	}

	/** Research R8: oculta si era oculta; si no, la del mismo slot; si no existe, la del slot 1. */
	private AbilityRef abilityAfterEvolution(List<AbilityRef> candidates) {
		if (candidates.isEmpty()) {
			throw new IllegalStateException("La especie destino no tiene habilidades");
		}
		Optional<AbilityRef> sameKind = ability.hidden()
				? candidates.stream().filter(AbilityRef::hidden).findFirst()
				: Optional.empty();
		return sameKind
				.or(() -> candidates.stream().filter(a -> a.slot() == ability.slot()).findFirst())
				.or(() -> candidates.stream().filter(a -> a.slot() == 1).findFirst())
				.orElse(candidates.getFirst());
	}
}
