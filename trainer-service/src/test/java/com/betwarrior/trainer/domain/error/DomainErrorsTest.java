package com.betwarrior.trainer.domain.error;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.UUID;
import java.util.stream.Stream;

import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;

import com.betwarrior.trainer.domain.storage.Location;

/**
 * Catálogo de errores: la categoría decide el status HTTP, {@code code()} es el sufijo del "type" de
 * Problem Details (parte del contrato) y cada error conserva los datos que lo explican.
 */
class DomainErrorsTest {

	private static final UUID ID = UUID.fromString("00000000-0000-0000-0000-000000000001");

	static Stream<Arguments> errors() {
		return Stream.of(
				error(new StorageFull(Location.TEAM, 6), Conflict.class, "storage-full",
						e -> e.location() == Location.TEAM && e.capacity() == 6),
				error(new AlreadyInLocation(ID, Location.BOX), Conflict.class, "already-in-location",
						e -> e.pokemonId().equals(ID) && e.location() == Location.BOX),
				error(new NotInActiveTeam(ID), Conflict.class, "not-in-active-team", e -> e.pokemonId().equals(ID)),
				error(new ConcurrentUpdate(ID), Conflict.class, "concurrent-update", e -> e.trainerId().equals(ID)),
				error(new TrainerNotFound(ID), NotFound.class, "trainer-not-found", e -> e.trainerId().equals(ID)),
				error(new PokemonNotFound(ID), NotFound.class, "pokemon-not-found", e -> e.pokemonId().equals(ID)),
				error(new SpeciesNotFound("missingno"), BusinessRuleViolation.class, "species-not-found",
						e -> e.species().equals("missingno")),
				error(new AbilityNotAllowed("pikachu", "levitate"), BusinessRuleViolation.class, "ability-not-allowed",
						e -> e.species().equals("pikachu") && e.ability().equals("levitate")),
				error(new MoveNotLearnable("pikachu", "surf"), BusinessRuleViolation.class, "move-not-learnable",
						e -> e.species().equals("pikachu") && e.move().equals("surf")),
				error(new GenderNotAllowed("magnemite", "MALE"), BusinessRuleViolation.class, "gender-not-allowed",
						e -> e.species().equals("magnemite") && e.gender().equals("MALE")),
				error(new InvalidPokeball("potion"), BusinessRuleViolation.class, "invalid-pokeball",
						e -> e.item().equals("potion")),
				error(new InvalidEvolution("magikarp", "raichu"), BusinessRuleViolation.class, "invalid-evolution",
						e -> e.from().equals("magikarp") && e.to().equals("raichu")));
	}

	@ParameterizedTest(name = "{2}")
	@MethodSource("errors")
	void categoryCodeAndData(DomainError error, Class<?> category, String code, boolean dataKept) {
		assertThat(error).isInstanceOf(category);
		assertThat(error.code()).isEqualTo(code);
		assertThat(error.getMessage()).isNotBlank();
		assertThat(dataKept).isTrue();
	}

	private static <E extends DomainError> Arguments error(E error, Class<?> category, String code,
			java.util.function.Predicate<E> data) {
		return Arguments.of(error, category, code, data.test(error));
	}
}
