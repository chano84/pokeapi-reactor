package com.betwarrior.trainer.domain.error;

/** El recurso de la ruta no existe o no pertenece al entrenador. → 404 */
public sealed abstract class NotFound extends DomainError
		permits TrainerNotFound, PokemonNotFound {

	protected NotFound(String message) {
		super(message);
	}
}
