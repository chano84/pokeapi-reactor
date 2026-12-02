package com.betwarrior.trainer.support;

import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.context.annotation.Bean;
import org.testcontainers.postgresql.PostgreSQLContainer;
import org.testcontainers.utility.DockerImageName;

/**
 * PostgreSQL efímero para los tests de integración. @ServiceConnection configura tanto R2DBC
 * (runtime) como JDBC (Flyway) apuntando al contenedor. El contenedor vive lo que vive el contexto
 * de Spring, que se cachea entre clases de test.
 */
@TestConfiguration(proxyBeanMethods = false)
public class TestcontainersConfiguration {

	@Bean
	@ServiceConnection
	PostgreSQLContainer postgres() {
		return new PostgreSQLContainer(DockerImageName.parse("postgres:17"));
	}
}
