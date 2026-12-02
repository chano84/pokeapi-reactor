package com.betwarrior.trainer.application.pokemon;

import java.time.Clock;
import java.util.Optional;

import com.betwarrior.trainer.application.port.PokemonRepository;
import com.betwarrior.trainer.application.port.TrainerRepository;
import com.betwarrior.trainer.application.port.Transactions;
import com.betwarrior.trainer.application.support.SerializedStorage;
import com.betwarrior.trainer.domain.error.InvalidPokeball;
import com.betwarrior.trainer.domain.error.TrainerNotFound;
import com.betwarrior.trainer.domain.error.UnknownItem;
import com.betwarrior.trainer.domain.pokemon.AbilityRef;
import com.betwarrior.trainer.domain.pokemon.CaptureInfo;
import com.betwarrior.trainer.domain.pokemon.ItemRef;
import com.betwarrior.trainer.domain.pokemon.OwnedPokemon;
import com.betwarrior.trainer.domain.pokemon.PokemonTraits;
import com.betwarrior.trainer.domain.pokemon.ResourceNames;
import com.betwarrior.trainer.domain.species.ItemInfo;
import com.betwarrior.trainer.domain.species.SpeciesCatalog;
import com.betwarrior.trainer.domain.species.SpeciesInfo;
import com.betwarrior.trainer.domain.storage.Location;
import com.betwarrior.trainer.domain.storage.Placement;
import com.betwarrior.trainer.domain.storage.SlotAllocator;
import com.betwarrior.trainer.domain.trainer.Trainer;

import reactor.core.publisher.Mono;

/**
 * US1 - Capturar (FR-011, FR-012). Orden:
 * <ol>
 * <li>Validaciones locales (fecha, OT) y existencia del entrenador: fallan rápido sin llamar a PokéAPI.</li>
 * <li>Especie, pokéball y objeto equipado en paralelo contra el catálogo; {@link CapturePolicy}.</li>
 * <li>En una transacción: bump de versión del entrenador (serializa capturas concurrentes),
 * slots ocupados, {@link SlotAllocator}, insert ({@link SerializedStorage}).</li>
 * </ol>
 * Las llamadas a PokéAPI quedan fuera de la transacción para no retener conexiones durante I/O remoto.
 */
public class CapturePokemon {

	private final TrainerRepository trainers;
	private final PokemonRepository pokemons;
	private final SpeciesCatalog catalog;
	private final SerializedStorage storage;
	private final Clock clock;

	public CapturePokemon(TrainerRepository trainers, PokemonRepository pokemons, SpeciesCatalog catalog,
			Transactions transactions, Clock clock) {
		this.trainers = trainers;
		this.pokemons = pokemons;
		this.catalog = catalog;
		this.storage = new SerializedStorage(trainers, transactions);
		this.clock = clock;
	}

	public Mono<OwnedPokemon> capture(CaptureCommand command) {
		return Mono.defer(() -> {
			var pokeball = new ItemRef(ResourceNames.normalize("capture.pokeball", command.pokeball()));
			var capture = CaptureInfo.captured(command.originalTrainer(), pokeball,
					command.caughtAt(), command.metLevel(), command.metLocation(), clock);

			return requireTrainer(command)
					.then(Mono.zip(
							catalog.findSpecies(command.species()),
							pokeball(pokeball.name()),
							heldItem(command.heldItem())))
					.map(lookup -> {
						SpeciesInfo species = lookup.getT1();
						ItemInfo ball = lookup.getT2();
						AbilityRef ability = CapturePolicy.validate(species, command.ability(), command.gender(),
								command.moves(), ball);
						return new Draft(species, ability, lookup.getT3(), capture);
					})
					.flatMap(draft -> store(command, draft));
		});
	}

	private Mono<Trainer> requireTrainer(CaptureCommand command) {
		return trainers.findById(command.trainer())
				.switchIfEmpty(Mono.error(() -> new TrainerNotFound(command.trainer().value())));
	}

	private Mono<ItemInfo> pokeball(String name) {
		return catalog.findItem(name)
				.onErrorMap(UnknownItem.class, e -> new InvalidPokeball(e.item()));
	}

	private Mono<Optional<ItemRef>> heldItem(Optional<String> name) {
		return name.map(item -> catalog.findItem(item).map(info -> Optional.of(new ItemRef(info.name()))))
				.orElseGet(() -> Mono.just(Optional.empty()));
	}

	private Mono<OwnedPokemon> store(CaptureCommand command, Draft draft) {
		return storage.run(command.trainer(), trainer -> Mono.zip(
						pokemons.occupiedSlots(trainer.id(), Location.TEAM),
						pokemons.occupiedSlots(trainer.id(), Location.BOX))
				.map(slots -> SlotAllocator.forCapture(slots.getT1(), slots.getT2(), trainer.capacity()))
				.map(placement -> newPokemon(command, draft, placement))
				.flatMap(pokemons::insert));
	}

	private static OwnedPokemon newPokemon(CaptureCommand command, Draft draft, Placement placement) {
		var traits = new PokemonTraits(draft.species().ref(), command.individualValues(), command.effortValues(), command.nature(),
				draft.ability(), command.gender(), command.shiny(), command.moves(), draft.heldItem());
		return OwnedPokemon.capture(command.trainer(), traits, placement, draft.capture());
	}

	private record Draft(SpeciesInfo species, AbilityRef ability, Optional<ItemRef> heldItem, CaptureInfo capture) {
	}
}
