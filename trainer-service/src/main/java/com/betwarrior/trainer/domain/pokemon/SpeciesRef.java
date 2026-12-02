package com.betwarrior.trainer.domain.pokemon;

import com.betwarrior.trainer.domain.error.InvalidInput;

/** Referencia a una especie de PokéAPI. El ejemplar no copia los datos de la especie (constitución III). */
public record SpeciesRef(int id, String name) {

	public SpeciesRef {
		if (id < 1) {
			throw new InvalidInput("species", "Id de especie inválido: " + id);
		}
		name = ResourceNames.normalize("species", name);
	}
}
