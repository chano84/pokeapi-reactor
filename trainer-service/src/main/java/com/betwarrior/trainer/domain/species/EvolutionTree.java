package com.betwarrior.trainer.domain.species;

import java.util.List;
import java.util.Objects;
import java.util.Optional;

import com.betwarrior.trainer.domain.pokemon.SpeciesRef;

/**
 * Línea evolutiva completa (research R8): un nodo por especie con sus evoluciones directas. El mismo
 * algoritmo cubre líneas simples (Bulbasaur) y ramificadas (Eevee). Inmutable.
 */
public record EvolutionTree(SpeciesRef species, List<EvolutionTree> evolvesTo) {

	public EvolutionTree {
		Objects.requireNonNull(species, "species");
		evolvesTo = List.copyOf(evolvesTo);
	}

	/** {@code to} es hijo inmediato de {@code from}: no se saltean etapas ni se retrocede. */
	public boolean isDirectEvolution(String from, String to) {
		return evolutionsOf(from).stream().anyMatch(next -> next.name().equals(to));
	}

	/** Evoluciones directas de una especie; vacío si es etapa final o no pertenece a esta línea. */
	public List<SpeciesRef> evolutionsOf(String name) {
		return find(name)
				.map(node -> node.evolvesTo().stream().map(EvolutionTree::species).toList())
				.orElse(List.of());
	}

	private Optional<EvolutionTree> find(String name) {
		if (species.name().equals(name)) {
			return Optional.of(this);
		}
		return evolvesTo.stream().map(child -> child.find(name)).flatMap(Optional::stream).findFirst();
	}
}
