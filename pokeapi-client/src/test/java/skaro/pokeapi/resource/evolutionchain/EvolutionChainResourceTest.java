package skaro.pokeapi.resource.evolutionchain;

import static org.assertj.core.api.Assertions.assertThat;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.time.Duration;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.boot.test.context.runner.ApplicationContextRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.io.ClassPathResource;

import okhttp3.mockwebserver.MockResponse;
import okhttp3.mockwebserver.MockWebServer;
import reactor.netty.http.client.HttpClient;
import skaro.pokeapi.PokeApiReactorNonCachingConfiguration;
import skaro.pokeapi.client.PokeApiClient;

/**
 * {@code evolution-chain} está registrado como endpoint, pero {@link EvolutionChain} no implementaba
 * {@code PokeApiResource} y el cliente tipado no podía pedirlo (no compilaba). Respuesta real de
 * PokéAPI (/evolution-chain/67, línea ramificada de Eevee) con la configuración de producción.
 */
class EvolutionChainResourceTest {

	private MockWebServer pokeApi;

	@BeforeEach
	void startServer() throws IOException {
		pokeApi = new MockWebServer();
		pokeApi.start();
	}

	@AfterEach
	void stopServer() throws IOException {
		pokeApi.shutdown();
	}

	@Test
	void fetchesEvolutionChainThroughTheTypedClient() throws Exception {
		pokeApi.enqueue(new MockResponse()
				.setBody(fixture("evolution-chain/67.json"))
				.addHeader("Content-Type", "application/json"));

		contextRunner().run(context -> {
			EvolutionChain chain = context.getBean(PokeApiClient.class)
					.getResource(EvolutionChain.class, "67")
					.block(Duration.ofSeconds(5));

			assertThat(chain).isNotNull();
			assertThat(chain.getId()).isEqualTo(67);
			assertThat(chain.getName()).isNull();
			assertThat(chain.getChain().getSpecies().getName()).isEqualTo("eevee");
			assertThat(chain.getChain().getEvolvesTo())
					.extracting(link -> link.getSpecies().getName())
					.contains("vaporeon", "umbreon")
					.hasSize(8);
		});
		assertThat(pokeApi.takeRequest().getPath()).isEqualTo("/evolution-chain/67");
	}

	private ApplicationContextRunner contextRunner() {
		return new ApplicationContextRunner()
				.withUserConfiguration(PokeApiReactorNonCachingConfiguration.class, TestHttpConfiguration.class)
				.withPropertyValues("skaro.pokeapi.base-uri=" + pokeApi.url("/").toString());
	}

	private static String fixture(String path) throws IOException {
		return new ClassPathResource(path).getContentAsString(StandardCharsets.UTF_8);
	}

	@Configuration
	@EnableConfigurationProperties
	static class TestHttpConfiguration {
		@Bean
		HttpClient httpClient() {
			return HttpClient.create();
		}
	}
}
