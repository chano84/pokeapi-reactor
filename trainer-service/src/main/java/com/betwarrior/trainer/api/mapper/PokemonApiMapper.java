package com.betwarrior.trainer.api.mapper;

import java.time.ZoneOffset;
import java.util.Optional;

import com.betwarrior.trainer.api.generated.model.Ability;
import com.betwarrior.trainer.api.generated.model.CaptureData;
import com.betwarrior.trainer.api.generated.model.CapturePokemonRequest;
import com.betwarrior.trainer.api.generated.model.PokemonDetail;
import com.betwarrior.trainer.api.generated.model.PokemonDetailSpecies;
import com.betwarrior.trainer.application.pokemon.CaptureCommand;
import com.betwarrior.trainer.domain.pokemon.StatValues;
import com.betwarrior.trainer.domain.pokemon.EffortValues;
import com.betwarrior.trainer.domain.pokemon.Gender;
import com.betwarrior.trainer.domain.pokemon.IndividualValues;
import com.betwarrior.trainer.domain.pokemon.MoveSet;
import com.betwarrior.trainer.domain.pokemon.Nature;
import com.betwarrior.trainer.domain.pokemon.OwnedPokemon;
import com.betwarrior.trainer.domain.trainer.TrainerId;

/**
 * DTO generado ↔ dominio. Construir los value objects acá dispara sus invariantes (IVs, EVs,
 * movimientos): los errores salen como {@code InvalidInput} con el campo del contrato.
 * Los enums del contrato y del dominio tienen los mismos nombres; se traducen por nombre.
 */
public final class PokemonApiMapper {

	private PokemonApiMapper() {
	}

	public static CaptureCommand toCommand(TrainerId trainer, CapturePokemonRequest request) {
		var individualValues = request.getIndividualValues();
		var effortValues = request.getEffortValues();
		CaptureData capture = request.getCapture();
		return new CaptureCommand(
				trainer,
				request.getSpecies(),
				new IndividualValues(new StatValues(individualValues.getHp(), individualValues.getAttack(), individualValues.getDefense(),
						individualValues.getSpecialAttack(), individualValues.getSpecialDefense(), individualValues.getSpeed())),
				new EffortValues(new StatValues(effortValues.getHp(), effortValues.getAttack(), effortValues.getDefense(),
						effortValues.getSpecialAttack(), effortValues.getSpecialDefense(), effortValues.getSpeed())),
				Nature.valueOf(request.getNature().name()),
				request.getAbility(),
				Gender.valueOf(request.getGender().name()),
				Boolean.TRUE.equals(request.getShiny()),
				MoveSet.of(request.getMoves().toArray(String[]::new)),
				Optional.ofNullable(request.getHeldItem()),
				originalTrainer(trainer, capture),
				capture.getPokeball(),
				capture.getCaughtAt().toInstant(),
				capture.getMetLevel(),
				capture.getMetLocation());
	}

	/**
	 * El entrenador original es opcional en el request: si se omite, es quien captura. El dominio
	 * siempre recibe uno, así que todo ejemplar tiene entrenador original.
	 */
	private static TrainerId originalTrainer(TrainerId capturer, CaptureData capture) {
		return capture.getOriginalTrainerId() == null ? capturer : new TrainerId(capture.getOriginalTrainerId());
	}

	public static PokemonDetail toDetail(OwnedPokemon pokemon) {
		var traits = pokemon.traits();
		var iv = traits.individualValues().values();
		var ev = traits.effortValues().values();
		var c = pokemon.capture();
		var detail = new PokemonDetail(
				pokemon.id().value(),
				pokemon.owner().value(),
				new PokemonDetailSpecies(traits.species().id(), traits.species().name()),
				new com.betwarrior.trainer.api.generated.model.Placement(
						com.betwarrior.trainer.api.generated.model.Location.valueOf(pokemon.placement().location().name()),
						pokemon.placement().slot()),
				new com.betwarrior.trainer.api.generated.model.IndividualValues(iv.hp(), iv.attack(),
						iv.defense(), iv.specialAttack(), iv.specialDefense(), iv.speed()),
				new com.betwarrior.trainer.api.generated.model.EffortValues(ev.hp(), ev.attack(),
						ev.defense(), ev.specialAttack(), ev.specialDefense(), ev.speed()),
				com.betwarrior.trainer.api.generated.model.Nature.valueOf(traits.nature().name()),
				new Ability(traits.ability().name(), traits.ability().slot(), traits.ability().hidden()),
				com.betwarrior.trainer.api.generated.model.Gender.valueOf(traits.gender().name()),
				traits.shiny(),
				traits.moves().names(),
				new CaptureData(c.pokeball().name(), c.caughtAt().atOffset(ZoneOffset.UTC), c.metLevel(),
						c.metLocation())
						.originalTrainerId(c.originalTrainer().value()));   // opcional al capturar, siempre resuelto al responder
		traits.heldItem().ifPresent(item -> detail.setHeldItem(item.name()));
		return detail;
	}
}
