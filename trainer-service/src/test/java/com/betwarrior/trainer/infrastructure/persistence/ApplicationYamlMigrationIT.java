package com.betwarrior.trainer.infrastructure.persistence;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.r2dbc.core.DatabaseClient;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.testcontainers.postgresql.PostgreSQLContainer;
import org.testcontainers.utility.DockerImageName;

/**
 * Arranque con la configuración real de application.yml (variables DB_*), sin {@code @ServiceConnection}:
 * con R2DBC en el classpath Boot no crea un DataSource JDBC, así que Flyway necesita su propia URL.
 * El resto de los IT no lo detecta porque {@code @ServiceConnection} le da a Flyway la conexión por
 * otra vía (hallazgo de la ejecución manual del quickstart, T080).
 */
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.NONE)
class ApplicationYamlMigrationIT {

	static final PostgreSQLContainer postgres = new PostgreSQLContainer(DockerImageName.parse("postgres:17"));

	static {
		postgres.start();
	}

	@DynamicPropertySource
	static void databaseVariables(DynamicPropertyRegistry registry) {
		registry.add("DB_HOST", postgres::getHost);
		registry.add("DB_PORT", () -> postgres.getMappedPort(PostgreSQLContainer.POSTGRESQL_PORT));
		registry.add("DB_NAME", postgres::getDatabaseName);
		registry.add("DB_USER", postgres::getUsername);
		registry.add("DB_PASSWORD", postgres::getPassword);
	}

	@Autowired
	DatabaseClient db;

	@Test
	void migratesTheSchemaOnStartup() {
		var tables = db.sql("SELECT table_name FROM information_schema.tables WHERE table_schema = 'public'")
				.map(row -> row.get("table_name", String.class))
				.all().collectList().block();

		assertThat(tables).contains("trainer", "owned_pokemon");
	}
}
