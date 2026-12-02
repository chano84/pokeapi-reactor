package com.betwarrior.trainer.infrastructure.persistence.pokemon;

import java.time.Instant;
import java.util.Arrays;
import java.util.HashSet;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.r2dbc.core.DatabaseClient;
import org.springframework.stereotype.Component;

import com.betwarrior.trainer.application.port.PokemonRepository;
import com.betwarrior.trainer.domain.pokemon.StatValues;
import com.betwarrior.trainer.domain.error.ConcurrentUpdate;
import com.betwarrior.trainer.domain.error.PokemonNotFound;
import com.betwarrior.trainer.domain.pokemon.AbilityRef;
import com.betwarrior.trainer.domain.pokemon.CaptureInfo;
import com.betwarrior.trainer.domain.pokemon.EffortValues;
import com.betwarrior.trainer.domain.pokemon.Gender;
import com.betwarrior.trainer.domain.pokemon.IndividualValues;
import com.betwarrior.trainer.domain.pokemon.ItemRef;
import com.betwarrior.trainer.domain.pokemon.MoveRef;
import com.betwarrior.trainer.domain.pokemon.MoveSet;
import com.betwarrior.trainer.domain.pokemon.Nature;
import com.betwarrior.trainer.domain.pokemon.OwnedPokemon;
import com.betwarrior.trainer.domain.pokemon.PokemonId;
import com.betwarrior.trainer.domain.pokemon.PokemonTraits;
import com.betwarrior.trainer.domain.pokemon.SpeciesRef;
import com.betwarrior.trainer.domain.storage.Location;
import com.betwarrior.trainer.domain.storage.Placement;
import com.betwarrior.trainer.domain.trainer.TrainerId;

import io.r2dbc.spi.Readable;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

/**
 * Persistencia del Ejemplar con SQL explícito sobre {@link DatabaseClient}: el agregado es plano
 * pero ancho (30 columnas, un array) y el SQL a mano deja visible el mapeo columna por columna.
 */
@Component
class PokemonPersistenceAdapter implements PokemonRepository {

	private static final String SLOT_CONSTRAINT = "uq_owner_location_slot";

	private static final String INSERT = """
			INSERT INTO owned_pokemon (id, owner_id, species_id, species_name, location, slot,
			  iv_hp, iv_attack, iv_defense, iv_sp_attack, iv_sp_defense, iv_speed,
			  ev_hp, ev_attack, ev_defense, ev_sp_attack, ev_sp_defense, ev_speed,
			  nature, ability_name, ability_slot, ability_hidden, gender, shiny, moves, held_item,
			  original_trainer, pokeball, caught_at, met_level, met_location)
			VALUES (:id, :owner, :speciesId, :speciesName, :location, :slot,
			  :ivHp, :ivAttack, :ivDefense, :ivSpAttack, :ivSpDefense, :ivSpeed,
			  :evHp, :evAttack, :evDefense, :evSpAttack, :evSpDefense, :evSpeed,
			  :nature, :abilityName, :abilitySlot, :abilityHidden, :gender, :shiny, :moves, :heldItem,
			  :originalTrainer, :pokeball, :caughtAt, :metLevel, :metLocation)
			""";

	private final DatabaseClient db;

	PokemonPersistenceAdapter(DatabaseClient db) {
		this.db = db;
	}

	@Override
	public Mono<OwnedPokemon> insert(OwnedPokemon p) {
		var t = p.traits();
		var spec = db.sql(INSERT)
				.bind("id", p.id().value())
				.bind("owner", p.owner().value())
				.bind("speciesId", t.species().id())
				.bind("speciesName", t.species().name())
				.bind("location", p.placement().location().name())
				.bind("slot", (short) p.placement().slot())
				.bind("ivHp", (short) t.individualValues().values().hp())
				.bind("ivAttack", (short) t.individualValues().values().attack())
				.bind("ivDefense", (short) t.individualValues().values().defense())
				.bind("ivSpAttack", (short) t.individualValues().values().specialAttack())
				.bind("ivSpDefense", (short) t.individualValues().values().specialDefense())
				.bind("ivSpeed", (short) t.individualValues().values().speed())
				.bind("evHp", (short) t.effortValues().values().hp())
				.bind("evAttack", (short) t.effortValues().values().attack())
				.bind("evDefense", (short) t.effortValues().values().defense())
				.bind("evSpAttack", (short) t.effortValues().values().specialAttack())
				.bind("evSpDefense", (short) t.effortValues().values().specialDefense())
				.bind("evSpeed", (short) t.effortValues().values().speed())
				.bind("nature", t.nature().name())
				.bind("abilityName", t.ability().name())
				.bind("abilitySlot", (short) t.ability().slot())
				.bind("abilityHidden", t.ability().hidden())
				.bind("gender", t.gender().name())
				.bind("shiny", t.shiny())
				.bind("moves", t.moves().names().toArray(String[]::new))
				.bind("originalTrainer", p.capture().originalTrainer().value())
				.bind("pokeball", p.capture().pokeball().name())
				.bind("caughtAt", p.capture().caughtAt())
				.bind("metLevel", (short) p.capture().metLevel())
				.bind("metLocation", p.capture().metLocation());
		spec = t.heldItem().isPresent()
				? spec.bind("heldItem", t.heldItem().get().name())
				: spec.bindNull("heldItem", String.class);

		return spec.then()
				.onErrorMap(PokemonPersistenceAdapter::isSlotTaken, e -> new ConcurrentUpdate(p.owner().value()))
				.thenReturn(p);
	}

	/**
	 * Solo las columnas que pueden cambiar: la ubicación (traslado) y la especie y habilidad
	 * (evolución). La captura y el resto de los rasgos son inmutables (FR-007, FR-024) y no se tocan
	 * aunque el objeto traiga otros valores.
	 */
	@Override
	public Mono<OwnedPokemon> update(OwnedPokemon p) {
		var t = p.traits();
		return db.sql("""
				UPDATE owned_pokemon
				SET location = :location, slot = :slot,
				    species_id = :speciesId, species_name = :speciesName,
				    ability_name = :abilityName, ability_slot = :abilitySlot, ability_hidden = :abilityHidden,
				    updated_at = now()
				WHERE id = :id AND owner_id = :owner
				""")
				.bind("location", p.placement().location().name())
				.bind("slot", (short) p.placement().slot())
				.bind("speciesId", t.species().id())
				.bind("speciesName", t.species().name())
				.bind("abilityName", t.ability().name())
				.bind("abilitySlot", (short) t.ability().slot())
				.bind("abilityHidden", t.ability().hidden())
				.bind("id", p.id().value())
				.bind("owner", p.owner().value())
				.fetch().rowsUpdated()
				.onErrorMap(PokemonPersistenceAdapter::isSlotTaken, e -> new ConcurrentUpdate(p.owner().value()))
				.flatMap(updated -> updated == 1
						? Mono.just(p)
						: Mono.error(new PokemonNotFound(p.id().value())));
	}

	@Override
	public Mono<OwnedPokemon> findByOwnerAndId(TrainerId owner, PokemonId id) {
		return db.sql("SELECT * FROM owned_pokemon WHERE id = :id AND owner_id = :owner")
				.bind("id", id.value())
				.bind("owner", owner.value())
				.map(PokemonPersistenceAdapter::toDomain)
				.one();
	}

	@Override
	public Mono<Set<Integer>> occupiedSlots(TrainerId owner, Location location) {
		return db.sql("SELECT slot FROM owned_pokemon WHERE owner_id = :owner AND location = :location")
				.bind("owner", owner.value())
				.bind("location", location.name())
				.map(row -> (int) row.get("slot", Short.class))
				.all()
				.collect(HashSet<Integer>::new, Set::add)
				.map(Set::copyOf);
	}

	@Override
	public Flux<OwnedPokemon> findByOwnerAndLocation(TrainerId owner, Location location, int page, int size) {
		return db.sql("""
				SELECT * FROM owned_pokemon
				WHERE owner_id = :owner AND location = :location
				ORDER BY slot
				LIMIT :limit OFFSET :offset
				""")
				.bind("owner", owner.value())
				.bind("location", location.name())
				.bind("limit", size)
				.bind("offset", (long) page * size)
				.map(PokemonPersistenceAdapter::toDomain)
				.all();
	}

	@Override
	public Mono<Long> countByOwnerAndLocation(TrainerId owner, Location location) {
		return db.sql("SELECT count(*) AS total FROM owned_pokemon WHERE owner_id = :owner AND location = :location")
				.bind("owner", owner.value())
				.bind("location", location.name())
				.map(row -> row.get("total", Long.class))
				.one();
	}

	private static boolean isSlotTaken(Throwable error) {
		return error instanceof DataIntegrityViolationException
				&& error.getMessage() != null && error.getMessage().contains(SLOT_CONSTRAINT);
	}

	/** Las seis columnas de un grupo de stats: {@code iv_hp … iv_speed}, {@code ev_hp … ev_speed}. */
	private static StatValues stats(Readable row, String prefix) {
		return new StatValues(i(row, prefix + "hp"), i(row, prefix + "attack"), i(row, prefix + "defense"),
				i(row, prefix + "sp_attack"), i(row, prefix + "sp_defense"), i(row, prefix + "speed"));
	}

	static OwnedPokemon toDomain(Readable row) {
		var traits = new PokemonTraits(
				new SpeciesRef(row.get("species_id", Integer.class), row.get("species_name", String.class)),
				new IndividualValues(stats(row, "iv_")),
				new EffortValues(stats(row, "ev_")),
				Nature.valueOf(row.get("nature", String.class)),
				new AbilityRef(row.get("ability_name", String.class), i(row, "ability_slot"),
						row.get("ability_hidden", Boolean.class)),
				Gender.valueOf(row.get("gender", String.class)),
				row.get("shiny", Boolean.class),
				new MoveSet(Arrays.stream(row.get("moves", String[].class)).map(MoveRef::new).toList()),
				Optional.ofNullable(row.get("held_item", String.class)).map(ItemRef::new));

		return new OwnedPokemon(
				new PokemonId(row.get("id", UUID.class)),
				new TrainerId(row.get("owner_id", UUID.class)),
				traits,
				new Placement(Location.valueOf(row.get("location", String.class)), i(row, "slot")),
				new CaptureInfo(new TrainerId(row.get("original_trainer", UUID.class)),
						new ItemRef(row.get("pokeball", String.class)),
						row.get("caught_at", Instant.class),
						i(row, "met_level"),
						row.get("met_location", String.class)));
	}

	private static int i(Readable row, String column) {
		return row.get(column, Short.class);
	}
}
