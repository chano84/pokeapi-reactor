package com.betwarrior.trainer.infrastructure.pokeapi;

import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.function.Supplier;
import java.util.stream.Collectors;

import org.springframework.stereotype.Component;
import org.springframework.web.reactive.function.client.WebClientResponseException;

import com.betwarrior.trainer.domain.pokemon.StatValues;
import com.betwarrior.trainer.domain.error.CatalogUnavailable;
import com.betwarrior.trainer.domain.error.DomainError;
import com.betwarrior.trainer.domain.error.SpeciesNotFound;
import com.betwarrior.trainer.domain.error.UnknownItem;
import com.betwarrior.trainer.domain.pokemon.AbilityRef;
import com.betwarrior.trainer.domain.pokemon.ResourceNames;
import com.betwarrior.trainer.domain.pokemon.SpeciesRef;
import com.betwarrior.trainer.domain.species.BaseStats;
import com.betwarrior.trainer.domain.species.EvolutionTree;
import com.betwarrior.trainer.domain.species.ItemInfo;
import com.betwarrior.trainer.domain.species.SpeciesCatalog;
import com.betwarrior.trainer.domain.species.SpeciesInfo;

import reactor.core.publisher.Mono;
import skaro.pokeapi.client.PokeApiClient;
import skaro.pokeapi.resource.evolutionchain.ChainLink;
import skaro.pokeapi.resource.evolutionchain.EvolutionChain;
import skaro.pokeapi.resource.item.Item;
import skaro.pokeapi.resource.pokemon.Pokemon;
import skaro.pokeapi.resource.pokemon.PokemonStat;
import skaro.pokeapi.resource.pokemon.PokemonType;
import skaro.pokeapi.resource.pokemonspecies.PokemonSpecies;
import skaro.pokeapi.resource.pokemonspecies.PokemonSpeciesVariety;

/**
 * Capa anticorrupción sobre la librería pokeapi-client (research R6): traduce los recursos de
 * PokéAPI a {@link SpeciesInfo}/{@link ItemInfo} y sus fallas a errores de dominio.
 * <p>
 * Una especie se arma con dos recursos: {@code pokemon-species} (género, variedades) y el
 * {@code pokemon} de su variedad por defecto (tipos, stats, habilidades, movimientos, sprites).
 * Se pide por nombre con {@code getResource} y no con {@code followResource}: este último usa la
 * URL absoluta que devuelve PokéAPI y saltearía la base URI configurada.
 */
@Component
public class PokeApiSpeciesCatalog implements SpeciesCatalog {

	private final PokeApiClient client;

	public PokeApiSpeciesCatalog(PokeApiClient client) {
		this.client = client;
	}

	@Override
	public Mono<SpeciesInfo> findSpecies(String name) {
		return Mono.defer(() -> {
			String species = ResourceNames.normalize("species", name);
			return client.getResource(PokemonSpecies.class, species)
					.flatMap(s -> client.getResource(Pokemon.class, defaultVariety(s)).map(p -> toSpeciesInfo(s, p)))
					.onErrorMap(error -> translate(error, () -> new SpeciesNotFound(species)));
		});
	}

	@Override
	public Mono<ItemInfo> findItem(String name) {
		return Mono.defer(() -> {
			String item = ResourceNames.normalize("item", name);
			return client.getResource(Item.class, item)
					.map(i -> new ItemInfo(i.getName(), i.getCategory() == null ? null : i.getCategory().getName()))
					.onErrorMap(error -> translate(error, () -> new UnknownItem(item)));
		});
	}

	/**
	 * La URL de {@code evolution_chain} es absoluta (apunta a pokeapi.co): se toma solo su id y se pide
	 * con {@code getResource}, igual que el resto, para respetar la base URI configurada.
	 */
	@Override
	public Mono<EvolutionTree> findEvolutionTree(String speciesName) {
		return Mono.defer(() -> {
			String species = ResourceNames.normalize("species", speciesName);
			return client.getResource(PokemonSpecies.class, species)
					.flatMap(s -> client.getResource(EvolutionChain.class, lastPathSegment(s.getEvolutionChain().getUrl())))
					.map(chain -> toTree(chain.getChain()))
					.onErrorMap(error -> translate(error, () -> new SpeciesNotFound(species)));
		});
	}

	private static EvolutionTree toTree(ChainLink link) {
		var species = link.getSpecies();
		return new EvolutionTree(
				new SpeciesRef(Integer.parseInt(lastPathSegment(species.getUrl())), species.getName()),
				link.getEvolvesTo().stream().map(PokeApiSpeciesCatalog::toTree).toList());
	}

	/** {@code https://pokeapi.co/api/v2/evolution-chain/64/} → {@code 64}. */
	static String lastPathSegment(String url) {
		String trimmed = url.endsWith("/") ? url.substring(0, url.length() - 1) : url;
		return trimmed.substring(trimmed.lastIndexOf('/') + 1);
	}

	private static String defaultVariety(PokemonSpecies species) {
		return species.getVarieties().stream()
				.filter(v -> Boolean.TRUE.equals(v.getIsDefault()))
				.findFirst()
				.map(PokemonSpeciesVariety::getPokemon)
				.map(p -> p.getName())
				.orElse(species.getName());
	}

	private static SpeciesInfo toSpeciesInfo(PokemonSpecies species, Pokemon pokemon) {
		List<String> types = pokemon.getTypes().stream()
				.sorted(Comparator.comparing(PokemonType::getSlot))
				.map(t -> t.getType().getName())
				.toList();
		List<AbilityRef> abilities = pokemon.getAbilities().stream()
				.map(a -> new AbilityRef(a.getAbility().getName(), a.getSlot(), Boolean.TRUE.equals(a.getIsHidden())))
				.toList();
		var moves = pokemon.getMoves().stream()
				.map(m -> m.getMove().getName())
				.collect(Collectors.toSet());
		var sprites = pokemon.getSprites();

		return new SpeciesInfo(
				new SpeciesRef(species.getId(), species.getName()),
				types,
				baseStats(pokemon.getStats()),
				sprites == null ? null : sprites.getFrontDefault(),
				sprites == null ? null : sprites.getFrontShiny(),
				abilities,
				moves,
				species.getGenderRate());
	}

	private static BaseStats baseStats(List<PokemonStat> stats) {
		Map<String, Integer> byName = stats.stream()
				.collect(Collectors.toMap(s -> s.getStat().getName(), PokemonStat::getBaseStat));
		return new BaseStats(new StatValues(
				byName.getOrDefault("hp", 0),
				byName.getOrDefault("attack", 0),
				byName.getOrDefault("defense", 0),
				byName.getOrDefault("special-attack", 0),
				byName.getOrDefault("special-defense", 0),
				byName.getOrDefault("speed", 0)));
	}

	/** 404 → el recurso no existe (regla de negocio); cualquier otra falla → PokéAPI no disponible. */
	private static Throwable translate(Throwable error, Supplier<DomainError> notFound) {
		if (error instanceof DomainError) {
			return error;
		}
		if (error instanceof WebClientResponseException.NotFound) {
			return notFound.get();
		}
		return new CatalogUnavailable("No se pudo consultar PokéAPI: " + error.getMessage(), error);
	}
}
