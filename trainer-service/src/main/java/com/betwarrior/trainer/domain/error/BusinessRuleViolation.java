package com.betwarrior.trainer.domain.error;

/** El ejemplar no es coherente con su especie o con PokéAPI. → 422 */
public sealed abstract class BusinessRuleViolation extends DomainError
		permits SpeciesNotFound, AbilityNotAllowed, MoveNotLearnable, GenderNotAllowed, UnknownItem, InvalidPokeball, InvalidEvolution {

	protected BusinessRuleViolation(String message) {
		super(message);
	}
}
