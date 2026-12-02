package com.betwarrior.trainer.infrastructure.pokeapi;

import org.springframework.cache.CacheManager;
import org.springframework.cache.caffeine.CaffeineCacheManager;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Import;

import com.betwarrior.trainer.infrastructure.config.TrainerProperties;
import com.github.benmanes.caffeine.cache.Caffeine;

import io.netty.channel.ChannelOption;
import reactor.netty.http.client.HttpClient;
import skaro.pokeapi.PokeApiReactorCachingConfiguration;

/**
 * Cliente de PokéAPI provisto por la librería pokeapi-client, con caché (research R6).
 * Los datos de especie son estáticos: TTL largo. Los errores no se cachean (fix en la librería).
 */
@Configuration(proxyBeanMethods = false)
@Import(PokeApiReactorCachingConfiguration.class)
public class PokeApiClientConfig {

	private static final int MAX_CACHED_RESOURCES = 10_000;

	@Bean
	HttpClient pokeApiHttpClient(TrainerProperties properties) {
		var timeout = properties.pokeapi().timeout();
		return HttpClient.create()
				.compress(true)
				.followRedirect(true)
				.option(ChannelOption.CONNECT_TIMEOUT_MILLIS, (int) timeout.toMillis())
				.responseTimeout(timeout);
	}

	@Bean
	CacheManager pokeApiCacheManager(TrainerProperties properties) {
		var cacheManager = new CaffeineCacheManager(); // cachés creadas a demanda, una por tipo de recurso
		cacheManager.setCaffeine(Caffeine.newBuilder()
				.expireAfterWrite(properties.pokeapi().cacheTtl())
				.maximumSize(MAX_CACHED_RESOURCES));
		return cacheManager;
	}
}
