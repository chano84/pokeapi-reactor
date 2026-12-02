package skaro.pokeapi.cache;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.concurrent.atomic.AtomicInteger;

import org.junit.jupiter.api.Test;
import org.springframework.cache.concurrent.ConcurrentMapCacheManager;

import reactor.core.publisher.Mono;
import reactor.test.StepVerifier;
import skaro.pokeapi.resource.pokemon.Pokemon;

/**
 * Un error de PokéAPI (timeout, 5xx) es transitorio: no debe quedar cacheado, o la caché
 * repetiría el error hasta que expire la entrada.
 */
class ReactiveCacheManagerCacheFacadeErrorTest {

	private final ReactiveCacheManagerCacheFacade facade =
			new ReactiveCacheManagerCacheFacade(new ConcurrentMapCacheManager());

	@Test
	void doesNotCacheErrors() {
		AtomicInteger calls = new AtomicInteger();
		Pokemon pikachu = new Pokemon();
		pikachu.setName("pikachu");

		CacheSpec<Pokemon> spec = CacheSpec.get(Pokemon.class, "pikachu")
				.orCache(() -> Mono.defer(() -> calls.incrementAndGet() == 1
						? Mono.error(new IllegalStateException("PokéAPI caída"))
						: Mono.just(pikachu)));

		StepVerifier.create(facade.get(spec)).expectError(IllegalStateException.class).verify();
		StepVerifier.create(facade.get(spec)).expectNext(pikachu).verifyComplete();
		StepVerifier.create(facade.get(spec)).expectNext(pikachu).verifyComplete();

		assertThat(calls).hasValue(2); // el error no se cacheó; el valor sí
	}
}
