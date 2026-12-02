package com.betwarrior.trainer.application.storage;

import com.betwarrior.trainer.domain.pokemon.OwnedPokemon;
import com.betwarrior.trainer.domain.species.SpeciesInfo;

/**
 * Vista compuesta de lectura (data-model §4): el ejemplar (nuestro) junto a los datos de su especie
 * (PokéAPI). No es un agregado: se arma en cada consulta y no se persiste.
 */
public record TeamMemberView(OwnedPokemon pokemon, SpeciesInfo species) {

	/** La imagen depende del ejemplar: un variocolor se muestra con el sprite shiny de su especie. */
	public String sprite() {
		return pokemon.traits().shiny() ? species.shinySprite() : species.sprite();
	}
}
