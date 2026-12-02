<!--
Sync Impact Report
- Version change: 1.0.0 → 1.1.0
- Modified sections: Restricciones Tecnológicas (Java 21 / Boot 3.x → Java 25 LTS / Boot 4.1)
- Reason: Spring Boot 3.5 alcanzó fin de soporte OSS el 2026-06-30 y 4.0 lo alcanza en 2026-12;
  4.1 tiene soporte OSS hasta 2027-07. Java 25 es la LTS vigente y está soportada por Boot 4.1.
- Principles: sin cambios
- Deferred TODOs: none
-->

# pokeapi-reactor Constitution

## Core Principles

### I. Dominio aislado (arquitectura hexagonal)

- El paquete `domain` MUST NOT importar Spring, R2DBC, Jackson ni `skaro.pokeapi.*`.
- Todo acceso externo (PokéAPI, base de datos) MUST pasar por un puerto (interfaz) definido en el
  dominio, implementado por un adaptador en `infrastructure`.
- Las dependencias apuntan siempre hacia adentro: `api` → `application` → `domain` ← `infrastructure`.
- La regla MUST verificarse con tests de ArchUnit que fallen el build ante una violación.

**Rationale**: el dominio es lo que se evalúa y lo que más cambia; aislarlo permite testearlo sin
red ni base y reemplazar la fuente de datos sin tocar reglas de negocio.

### II. Invariantes en el tipo

- Toda regla de validez de un concepto (rango de IVs, tope de EVs, máximo de movimientos, etc.)
  MUST vivir en el constructor del value object correspondiente.
- Un objeto de dominio en estado inválido MUST ser imposible de construir.
- Los value objects MUST ser inmutables (`record`). Los errores de dominio MUST modelarse como una
  jerarquía `sealed` para que su traducción a HTTP sea exhaustiva y verificada por el compilador.

**Rationale**: concentrar la validación en el tipo evita reglas duplicadas o faltantes en
controllers y services.

### III. Especie ≠ Ejemplar (capa anticorrupción)

- PokéAPI es la única fuente de verdad de los datos de **especie** (tipos, stats base, habilidades
  posibles, cadena evolutiva). Esos datos MUST NOT persistirse como propios; solo se cachean.
- El sistema persiste únicamente datos de **ejemplar** (genética, origen, ubicación, estado).
- Los DTOs de `skaro.pokeapi.resource.*` MUST traducirse a tipos de dominio en el adaptador y
  nunca filtrarse fuera de `infrastructure`.

**Rationale**: separar lo estático de lo individual evita datos desactualizados y acopla el
dominio a un contrato propio, no al de un tercero.

### IV. Contrato primero

- Los endpoints MUST definirse primero en una especificación OpenAPI versionada en el repo, y
  las interfaces HTTP MUST generarse o validarse contra ella.
- Los errores MUST responder con Problem Details (RFC 9457) y códigos HTTP semánticos
  (400 entrada inválida, 404 inexistente, 409 conflicto de capacidad/estado, 422 regla de negocio).

**Rationale**: el diseño RESTful es un criterio explícito de evaluación; el contrato es
documentación y acuerdo con los consumidores antes de escribir código.

### V. Reglas de negocio con test (NON-NEGOTIABLE)

- Cada regla de dominio MUST tener al menos un test unitario que la ejercite en su caso válido y
  en su límite inválido.
- La integración con PokéAPI MUST testearse con un servidor simulado (MockWebServer), nunca contra
  la API real. La persistencia MUST testearse contra una base real efímera (Testcontainers).

**Rationale**: las reglas son el corazón del desafío y la principal fuente de regresiones.

### VI. Reactivo de punta a punta

- Ninguna operación en el camino de una request MUST bloquear el hilo (sin `block()`, sin JDBC).
- Las llamadas a PokéAPI MUST reutilizar el cliente y la caché existentes de la librería.

**Rationale**: el proyecto heredado es WebFlux; mezclar código bloqueante degrada todo el sistema.

### VII. Simplicidad y decisiones documentadas

- Se implementa lo que pide la consigna; toda abstracción extra MUST justificarse.
- Toda decisión arquitectónica no obvia MUST registrarse en el README (contexto, decisión,
  alternativas, trade-offs).

**Rationale**: el desafío se defiende en una charla técnica; las decisiones valen tanto como el código.

## Restricciones Tecnológicas

- Java 25 (LTS) y Spring Boot 4.1 (migración desde Java 11 / Boot 2.4).
- Maven multi-módulo: `pokeapi-client` (librería heredada, cambios mínimos) y `trainer-service`
  (aplicación nueva).
- Spring WebFlux, R2DBC con PostgreSQL, migraciones versionadas de esquema.
- Las restricciones de capacidad MUST reforzarse también en la base (unicidad de slot por
  entrenador y ubicación) y con bloqueo optimista sobre el entrenador.

## Flujo de Desarrollo

- Spec-driven con Spec Kit: `constitution` → `specify` → `clarify` → `plan` → `tasks` → `implement`.
- El desarrollo asistido por IA está permitido; todo código generado MUST ser revisado y cubierto
  por tests antes de integrarse.
- Quality gate: `mvn verify` en verde, incluyendo tests unitarios, de integración, de arquitectura
  (ArchUnit) y reporte de cobertura (JaCoCo).

## Governance

- Esta constitución prevalece sobre cualquier otra práctica del proyecto. Los planes de
  implementación (`/speckit-plan`) MUST verificar su cumplimiento y justificar toda excepción.
- Las enmiendas se hacen editando este archivo con versionado semántico: MAJOR por eliminar o
  redefinir un principio, MINOR por agregar uno, PATCH por aclaraciones.
- Toda revisión de código MUST verificar los principios I, II y V.

**Version**: 1.1.0 | **Ratified**: 2026-12-01 | **Last Amended**: 2026-12-01
