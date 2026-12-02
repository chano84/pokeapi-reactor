package com.betwarrior.trainer.support;

import java.io.IOException;
import java.io.InputStream;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;

import okhttp3.mockwebserver.Dispatcher;
import okhttp3.mockwebserver.MockResponse;
import okhttp3.mockwebserver.MockWebServer;
import okhttp3.mockwebserver.RecordedRequest;

/**
 * PokéAPI simulada que sirve fixtures reales (recortados) desde src/test/resources/pokeapi/.
 * Una ruta /api/v2/{recurso}/{nombre}/ devuelve pokeapi/{recurso}/{nombre}.json, o 404 si no existe.
 * Los tests nunca dependen de la red (constitución V).
 */
public final class PokeApiMockServer {

	private static final String PREFIX = "/api/v2/";
	private static PokeApiMockServer shared;

	private final MockWebServer server = new MockWebServer();
	private final AtomicInteger requestCount = new AtomicInteger();
	private volatile int forcedStatus = 0;
	private volatile long delayMillis = 0;

	private PokeApiMockServer() {
		server.setDispatcher(new FixtureDispatcher());
		try {
			server.start();
		} catch (IOException e) {
			throw new UncheckedIOException(e);
		}
	}

	/** Un único servidor por JVM, compartido por los contextos de Spring cacheados. */
	public static synchronized PokeApiMockServer shared() {
		if (shared == null) {
			shared = new PokeApiMockServer();
		}
		return shared;
	}

	public String baseUri() {
		return server.url(PREFIX).toString();
	}

	/** Toda request responde con este status (por ejemplo 503) hasta el próximo reset(). */
	public void respondWithStatus(int status) {
		this.forcedStatus = status;
	}

	/** Demora cada respuesta, para simular timeouts. */
	public void delayResponses(long millis) {
		this.delayMillis = millis;
	}

	public int requestCount() {
		return requestCount.get();
	}

	public void reset() {
		forcedStatus = 0;
		delayMillis = 0;
		requestCount.set(0);
	}

	private final class FixtureDispatcher extends Dispatcher {
		@Override
		public MockResponse dispatch(RecordedRequest request) {
			requestCount.incrementAndGet();
			MockResponse response = resolve(request.getPath());
			if (delayMillis > 0) {
				response.setBodyDelay(delayMillis, TimeUnit.MILLISECONDS);
			}
			return response;
		}

		private MockResponse resolve(String path) {
			if (forcedStatus != 0) {
				return new MockResponse().setResponseCode(forcedStatus);
			}
			if (path == null || !path.startsWith(PREFIX)) {
				return new MockResponse().setResponseCode(404);
			}
			String resource = path.substring(PREFIX.length()).replaceAll("/+$", "").split("\\?")[0];
			String fixture = "/pokeapi/" + resource + ".json";
			try (InputStream body = PokeApiMockServer.class.getResourceAsStream(fixture)) {
				if (body == null) {
					return new MockResponse().setResponseCode(404).setBody("Not Found");
				}
				return new MockResponse()
						.addHeader("Content-Type", "application/json")
						.setBody(new String(body.readAllBytes(), StandardCharsets.UTF_8));
			} catch (IOException e) {
				throw new UncheckedIOException(e);
			}
		}
	}
}
