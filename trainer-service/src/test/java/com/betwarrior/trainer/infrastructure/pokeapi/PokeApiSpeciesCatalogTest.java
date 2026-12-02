package com.betwarrior.trainer.infrastructure.pokeapi;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.function.Consumer;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.boot.test.context.runner.ApplicationContextRunner;
import org.springframework.context.annotation.Configuration;

import com.betwarrior.trainer.domain.pokemon.StatValues;
import com.betwarrior.trainer.domain.error.CatalogUnavailable;
import com.betwarrior.trainer.domain.error.SpeciesNotFound;
import com.betwarrior.trainer.domain.error.UnknownItem;
import com.betwarrior.trainer.domain.pokemon.AbilityRef;
import com.betwarrior.trainer.domain.pokemon.SpeciesRef;
import com.betwarrior.trainer.domain.species.BaseStats;
import com.betwarrior.trainer.domain.species.ItemInfo;
import com.betwarrior.trainer.domain.species.SpeciesCatalog;
import com.betwarrior.trainer.infrastructure.config.TrainerProperties;
import com.betwarrior.trainer.support.PokeApiMockServer;

import reactor.test.StepVerifier;

/** Capa anticorrupción (research R6) contra PokéAPI simulada con fixtures reales. Sin Spring Boot completo ni base. */
class PokeApiSpeciesCatalogTest {

	private static final PokeApiMockServer pokeApi = PokeApiMockServer.shared();

	private final ApplicationContextRunner runner = new ApplicationContextRunner()
			.withUserConfiguration(TestConfig.class, PokeApiClientConfig.class, PokeApiSpeciesCatalog.class)
			.withPropertyValues(
					"skaro.pokeapi.base-uri=" + pokeApi.baseUri(),
					"trainer.storage.team-capacity=6",
					"trainer.storage.box-capacity=30",
					"trainer.pokeapi.timeout=500ms",
					"trainer.pokeapi.cache-ttl=1h");

	@BeforeEach
	void reset() {
		pokeApi.reset();
	}

	@Test
	void mapsSpeciesFromPokemonAndPokemonSpecies() {
		withCatalog(catalog -> StepVerifier.create(catalog.findSpecies("pikachu"))
				.assertNext(species -> {
					assertThat(species.ref()).isEqualTo(new SpeciesRef(25, "pikachu"));
					assertThat(species.types()).containsExactly("electric");
					assertThat(species.baseStats()).isEqualTo(new BaseStats(new StatValues(35, 55, 40, 50, 50, 90)));
					assertThat(species.abilities()).containsExactly(
							new AbilityRef("static", 1, false), new AbilityRef("lightning-rod", 3, true));
					assertThat(species.learnableMoves()).contains("thunderbolt", "quick-attack").doesNotContain("splash");
					assertThat(species.genderRate()).isEqualTo(4);
					assertThat(species.sprite()).endsWith("/25.png");
					assertThat(species.shinySprite()).endsWith("/shiny/25.png");
				})
				.verifyComplete());
	}

	@Test
	void keepsTypeOrderBySlot() {
		withCatalog(catalog -> StepVerifier.create(catalog.findSpecies("magnemite"))
				.assertNext(species -> assertThat(species.types()).containsExactly("electric", "steel"))
				.verifyComplete());
	}

	@Test
	void normalizesTheRequestedName() {
		withCatalog(catalog -> StepVerifier.create(catalog.findSpecies("  Pikachu "))
				.assertNext(species -> assertThat(species.ref().name()).isEqualTo("pikachu"))
				.verifyComplete());
	}

	@Test
	void unknownSpeciesIsSpeciesNotFound() {
		withCatalog(catalog -> StepVerifier.create(catalog.findSpecies("missingno"))
				.expectErrorSatisfies(e -> assertThat(e).isInstanceOf(SpeciesNotFound.class).hasMessageContaining("missingno"))
				.verify());
	}

	@Test
	void serverErrorIsCatalogUnavailable() {
		pokeApi.respondWithStatus(503);
		withCatalog(catalog -> StepVerifier.create(catalog.findSpecies("pikachu"))
				.expectError(CatalogUnavailable.class)
				.verify());
	}

	@Test
	void timeoutIsCatalogUnavailable() {
		pokeApi.delayResponses(1_500);
		withCatalog(catalog -> StepVerifier.create(catalog.findSpecies("pikachu"))
				.expectError(CatalogUnavailable.class)
				.verify());
	}

	@Test
	void secondLookupIsServedFromCache() {
		withCatalog(catalog -> {
			catalog.findSpecies("pikachu").block();
			int requestsAfterFirstLookup = pokeApi.requestCount();
			catalog.findSpecies("pikachu").block();

			assertThat(pokeApi.requestCount()).isEqualTo(requestsAfterFirstLookup);
		});
	}

	@Test
	void mapsItemWithItsCategory() {
		withCatalog(catalog -> StepVerifier.create(catalog.findItem("ultra-ball"))
				.expectNext(new ItemInfo("ultra-ball", "standard-balls"))
				.verifyComplete());
	}

	@Test
	void unknownItemIsUnknownItem() {
		withCatalog(catalog -> StepVerifier.create(catalog.findItem("master-sword"))
				.expectError(UnknownItem.class)
				.verify());
	}

	@Test
	void buildsALinearEvolutionTreeFromTheSpeciesChain() {
		withCatalog(catalog -> StepVerifier.create(catalog.findEvolutionTree("bulbasaur"))
				.assertNext(tree -> {
					assertThat(tree.species()).isEqualTo(new SpeciesRef(1, "bulbasaur"));
					assertThat(tree.isDirectEvolution("bulbasaur", "ivysaur")).isTrue();
					assertThat(tree.isDirectEvolution("ivysaur", "venusaur")).isTrue();
					assertThat(tree.isDirectEvolution("bulbasaur", "venusaur")).isFalse();
				})
				.verifyComplete());
	}

	@Test
	void buildsABranchedEvolutionTree() {
		withCatalog(catalog -> StepVerifier.create(catalog.findEvolutionTree("eevee"))
				.assertNext(tree -> assertThat(tree.evolutionsOf("eevee")).extracting(SpeciesRef::name)
						.hasSize(8).contains("vaporeon", "umbreon", "sylveon"))
				.verifyComplete());
	}

	@Test
	void treeIsTheSameFromAnyStageOfTheLine() {
		withCatalog(catalog -> StepVerifier.create(catalog.findEvolutionTree("gyarados"))
				.assertNext(tree -> {
					assertThat(tree.species()).isEqualTo(new SpeciesRef(129, "magikarp"));
					assertThat(tree.evolutionsOf("gyarados")).isEmpty();
				})
				.verifyComplete());
	}

	@Test
	void evolutionTreeOfUnknownSpeciesIsSpeciesNotFound() {
		withCatalog(catalog -> StepVerifier.create(catalog.findEvolutionTree("missingno"))
				.expectError(SpeciesNotFound.class)
				.verify());
	}

	private void withCatalog(Consumer<SpeciesCatalog> test) {
		runner.run(context -> test.accept(context.getBean(SpeciesCatalog.class)));
	}

	@Configuration(proxyBeanMethods = false)
	@EnableConfigurationProperties(TrainerProperties.class)
	static class TestConfig {
	}
}
