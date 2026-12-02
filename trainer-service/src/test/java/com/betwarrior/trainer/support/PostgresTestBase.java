package com.betwarrior.trainer.support;

import org.junit.jupiter.api.BeforeEach;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.cache.CacheManager;
import org.springframework.boot.webtestclient.autoconfigure.AutoConfigureWebTestClient;
import org.springframework.context.annotation.Import;
import org.springframework.r2dbc.core.DatabaseClient;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.web.reactive.server.WebTestClient;

/**
 * Base de los tests de integración: aplicación completa + PostgreSQL (Testcontainers) +
 * PokéAPI simulada (MockWebServer). Cada test arranca con la base vacía, PokéAPI disponible y la
 * caché de especies vacía (el contexto de Spring se comparte entre tests).
 */
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@AutoConfigureWebTestClient
@Import(TestcontainersConfiguration.class)
public abstract class PostgresTestBase {

	protected static final PokeApiMockServer pokeApi = PokeApiMockServer.shared();

	@Autowired
	protected WebTestClient webClient;

	@Autowired
	protected DatabaseClient databaseClient;

	@Autowired
	private CacheManager cacheManager;

	@DynamicPropertySource
	static void pokeApiProperties(DynamicPropertyRegistry registry) {
		registry.add("skaro.pokeapi.base-uri", pokeApi::baseUri);
	}

	@BeforeEach
	void resetState() {
		pokeApi.reset();
		clearPokeApiCache();
		databaseClient.sql("TRUNCATE owned_pokemon, trainer").then().block();
	}

	protected void clearPokeApiCache() {
		cacheManager.getCacheNames().forEach(name -> cacheManager.getCache(name).clear());
	}
}
