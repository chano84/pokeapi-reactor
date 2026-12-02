package com.betwarrior.trainer.domain.pokemon;

import java.util.List;
import java.util.Objects;
import java.util.Set;

import com.betwarrior.trainer.domain.error.AlreadyInLocation;
import com.betwarrior.trainer.domain.error.NotInActiveTeam;
import com.betwarrior.trainer.domain.species.EvolutionTree;
import com.betwarrior.trainer.domain.storage.Location;
import com.betwarrior.trainer.domain.storage.Placement;
import com.betwarrior.trainer.domain.storage.SlotAllocator;
import com.betwarrior.trainer.domain.trainer.StorageCapacity;
import com.betwarrior.trainer.domain.trainer.TrainerId;

/**
 * Agregado Ejemplar: un Pokémon concreto en posesión de un entrenador. Separa lo que el ejemplar es
 * ({@link PokemonTraits}) de su relación con el entrenador: identidad, dueño, ubicación y captura.
 * <p>
 * Inmutable: cada cambio de estado (traslado, evolución) devuelve una copia con la misma identidad.
 * Un traslado cambia solo la ubicación; una evolución, solo los rasgos.
 */
public record OwnedPokemon(
		PokemonId id,
		TrainerId owner,
		PokemonTraits traits,
		Placement placement,
		CaptureInfo capture) {

	public OwnedPokemon {
		Objects.requireNonNull(id, "id");
		Objects.requireNonNull(owner, "owner");
		Objects.requireNonNull(traits, "traits");
		Objects.requireNonNull(placement, "placement");
		Objects.requireNonNull(capture, "capture");
	}

	/** Alta de un ejemplar recién capturado, con identidad nueva. */
	public static OwnedPokemon capture(TrainerId owner, PokemonTraits traits, Placement placement, CaptureInfo capture) {
		return new OwnedPokemon(PokemonId.random(), owner, traits, placement, capture);
	}

	/**
	 * Traslado (FR-015): al menor slot libre del destino. Que ya esté en el destino se informa antes
	 * que la falta de lugar: mover al equipo un ejemplar que ya está en un equipo lleno es
	 * {@link AlreadyInLocation}, no {@code StorageFull}.
	 *
	 * @param occupied slots ocupados en el destino
	 */
	public OwnedPokemon transferTo(Location destination, Set<Integer> occupied, StorageCapacity capacity) {
		requireNotIn(destination);
		return moveTo(SlotAllocator.in(destination, occupied, capacity));
	}

	/** Copia con otra ubicación y la misma identidad. */
	public OwnedPokemon moveTo(Placement target) {
		requireNotIn(target.location());
		return new OwnedPokemon(id, owner, traits, target, capture);
	}

	private void requireNotIn(Location location) {
		if (placement.location() == location) {
			throw new AlreadyInLocation(id.value(), location);
		}
	}

	/**
	 * Evolución (FR-021 a FR-024): la regla de posesión (solo desde el equipo activo) se valida acá y
	 * antes que la de especie; el cambio de especie y habilidad lo decide {@link PokemonTraits#evolveTo}.
	 * Conserva identidad, dueño, ubicación y captura.
	 *
	 * @param targetAbilities habilidades de la especie destino
	 */
	public OwnedPokemon evolveTo(SpeciesRef target, EvolutionTree line, List<AbilityRef> targetAbilities) {
		if (placement.location() != Location.TEAM) {
			throw new NotInActiveTeam(id.value());
		}
		return new OwnedPokemon(id, owner, traits.evolveTo(target, line, targetAbilities), placement, capture);
	}
}
