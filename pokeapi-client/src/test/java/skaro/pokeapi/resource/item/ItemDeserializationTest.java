package skaro.pokeapi.resource.item;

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
 * Deserializa una respuesta real de PokéAPI (/item/ultra-ball) con la configuración de producción
 * de la librería (WebClient + decoder snake_case), no con un ObjectMapper de test.
 */
class ItemDeserializationTest {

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
	void deserializesCategoryAsSingleResource() throws IOException {
		pokeApi.enqueue(new MockResponse()
				.setBody(fixture("item/ultra-ball.json"))
				.addHeader("Content-Type", "application/json"));

		contextRunner().run(context -> {
			Item item = context.getBean(PokeApiClient.class)
					.getResource(Item.class, "ultra-ball")
					.block(Duration.ofSeconds(5));

			assertThat(item).isNotNull();
			assertThat(item.getName()).isEqualTo("ultra-ball");
			assertThat(item.getCategory().getName()).isEqualTo("standard-balls");
		});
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
