# Implementation Plan: Baúl de Pokémon y Equipo Activo

**Branch**: `001-pokemon-storage` | **Date**: 2026-12-01 | **Spec**: [spec.md](./spec.md)

**Input**: Feature specification from `/specs/001-pokemon-storage/spec.md`

## Summary

Agregar al repositorio heredado una aplicación `trainer-service` que gestiona los Pokémon
individuales de cada entrenador (captura, detalle, equipo activo, baúl, traslados y evolución).
La librería existente pasa a ser el módulo `pokeapi-client` y actúa como fuente de los datos de
especie detrás de una capa anticorrupción. El dominio es hexagonal, con value objects inmutables
que validan sus invariantes. La persistencia es reactiva (R2DBC + PostgreSQL) y la capacidad se
garantiza con bloqueo optimista más restricciones en la base. La API se define contract-first en
OpenAPI. Detalle de cada decisión en [research.md](./research.md).

## Technical Context

**Language/Version**: Java 25 (LTS)

**Primary Dependencies**: Spring Boot 4.1 (WebFlux, Data R2DBC, Validation, Cache), Caffeine,
Flyway, openapi-generator-maven-plugin, springdoc-openapi (Swagger UI), `pokeapi-client` (módulo
interno)

**Storage**: PostgreSQL 17 (R2DBC en runtime, JDBC solo para las migraciones de Flyway)

**Testing**: JUnit 5, AssertJ, Reactor Test, WebTestClient, MockWebServer, Testcontainers
(PostgreSQL), ArchUnit, JaCoCo

**Target Platform**: servicio HTTP en Linux/contenedor; desarrollo en macOS con Docker

**Project Type**: web-service (API REST) + librería cliente existente, en un monorepo Maven

**Performance Goals**: equipo con especies cacheadas en menos de 1 s; primera carga en menos de 3 s
(SC-003)

**Constraints**: sin llamadas bloqueantes en el camino de la request; timeout de 3 s por llamada a
PokéAPI; capacidad nunca superada bajo concurrencia (SC-002)

**Scale/Scope**: alcance de desafío técnico; hasta 36 ejemplares por entrenador (6 + 30); 8
endpoints

## Constitution Check

*GATE: Must pass before Phase 0 research. Re-check after Phase 1 design.*

| Principio | Cómo lo cumple el plan | Pre | Post |
|---|---|---|---|
| I. Dominio aislado | Paquetes `domain` / `application` / `infrastructure` / `api`; puertos `SpeciesCatalog`, `TrainerRepository`, `PokemonRepository`; tests ArchUnit (R3) | ✅ | ✅ |
| II. Invariantes en el tipo | Value objects `record` con validación en constructor; jerarquía `sealed DomainError` → HTTP exhaustivo ([data-model §1](./data-model.md)) | ✅ | ✅ |
| III. Especie ≠ Ejemplar | Solo se persisten datos del ejemplar; especie vía `SpeciesCatalog` con caché; DTOs de `skaro.pokeapi` confinados al adaptador (R6) | ✅ | ✅ |
| IV. Contrato primero | [contracts/openapi.yaml](./contracts/openapi.yaml), interfaces generadas, Problem Details, tabla de códigos (R9) | ✅ | ✅ |
| V. Reglas con test | Test unitario por invariante; MockWebServer para PokéAPI; Testcontainers para persistencia y concurrencia (R11) | ✅ | ✅ |
| VI. Reactivo | WebFlux + R2DBC; Flyway corre antes de aceptar requests (fuera del camino de la request) | ✅ | ✅ |
| VII. Simplicidad y decisiones | Un único módulo para la app (no un módulo por capa); decisiones en research.md, a volcar en el README | ✅ | ✅ |
| Restricciones tecnológicas (v1.1.0) | Java 25, Boot 4.1, multi-módulo, unicidad de slot + bloqueo optimista (R1, R2, R4) | ✅ | ✅ |

**Resultado**: sin violaciones. No hay entradas en Complexity Tracking.

## Project Structure

### Documentation (this feature)

```text
specs/001-pokemon-storage/
├── plan.md              # Este archivo
├── research.md          # Fase 0: decisiones y alternativas
├── data-model.md        # Fase 1: dominio, estados y esquema
├── quickstart.md        # Fase 1: guía de validación
├── contracts/
│   └── openapi.yaml     # Fase 1: contrato HTTP
├── checklists/
│   └── requirements.md
└── tasks.md             # Fase 2 (/speckit-tasks, aún no creado)
```

### Source Code (repository root)

```text
pom.xml                                   # POM padre (packaging pom, Java 25, Boot 4.1 BOM)
docker-compose.yml                        # PostgreSQL local
pokeapi-client/                           # librería heredada, movida con git mv
├── pom.xml
└── src/
    ├── main/java/skaro/pokeapi/...       # cambios: jakarta, SNAKE_CASE, fix Item.category (R7)
    └── test/java/skaro/pokeapi/...
trainer-service/
├── pom.xml                               # depende de pokeapi-client; openapi-generator
└── src/
    ├── main/
    │   ├── java/com/betwarrior/trainer/
    │   │   ├── TrainerServiceApplication.java
    │   │   ├── domain/
    │   │   │   ├── trainer/              # Trainer, TrainerId, TrainerName, StorageCapacity
    │   │   │   ├── pokemon/              # OwnedPokemon, PokemonTraits, IVs, EVs, StatValues, Nature, MoveSet, …
    │   │   │   ├── storage/              # Placement, Location, SlotAllocator
    │   │   │   ├── species/              # SpeciesCatalog (puerto), SpeciesInfo, EvolutionTree
    │   │   │   └── error/                # sealed DomainError y subtipos
    │   │   ├── application/              # CapturePokemon, TransferPokemon, EvolvePokemon,
    │   │   │                             # queries (team, box, detail), CapturePolicy, puertos repo
    │   │   ├── infrastructure/
    │   │   │   ├── pokeapi/              # PokeApiSpeciesCatalog (anticorrupción), config caché
    │   │   │   └── persistence/          # entidades R2DBC, mappers, adaptadores de repositorio
    │   │   └── api/                      # implementación de las interfaces generadas, mappers
    │   │                                 # DTO↔dominio, ProblemDetails handler
    │   └── resources/
    │       ├── application.yml
    │       ├── openapi.yaml              # copia del contrato de specs/.../contracts
    │       └── db/migration/V1__init.sql
    └── test/
        ├── java/com/betwarrior/trainer/
        │   ├── domain/                   # unit: invariantes, Nature, EvolutionTree, evolve
        │   ├── application/              # unit con fakes de puertos
        │   ├── infrastructure/           # MockWebServer + Testcontainers
        │   ├── api/                      # WebTestClient end-to-end
        │   └── architecture/             # ArchUnit
        └── resources/pokeapi/            # fixtures JSON reales (pikachu, eevee, magikarp, …)
```

**Structure Decision**: monorepo Maven con dos módulos (R2). `pokeapi-client` conserva la
librería con cambios mínimos y versionados; `trainer-service` contiene toda la funcionalidad nueva
con arquitectura hexagonal por paquetes (R3). El contrato vive en `specs/` como fuente de verdad y
se copia a `resources/` en el build para generar las interfaces.

## Fases de implementación (insumo para `/speckit-tasks`)

1. **Refactor estructural**: POM padre, `git mv` a `pokeapi-client`, migración a Java 25 / Boot 4.1,
   fix de `Item.category` con test. La librería debe seguir pasando sus tests.
2. **Esqueleto de `trainer-service`**: app, docker-compose, Flyway V1, generación desde OpenAPI,
   handler de Problem Details, tests ArchUnit.
3. **US1 + US2 (P1)**: value objects y sus tests, `SpeciesCatalog` + adaptador, `CapturePolicy`,
   `SlotAllocator`, captura con bloqueo optimista, detalle.
4. **US3 + US4 (P2)**: equipo (vista compuesta), baúl paginado, traslado.
5. **US5 (P3)**: `EvolutionTree`, `evolve`, endpoint.
6. **Cierre**: test de concurrencia (SC-002), README (decisiones, cómo correr, evolución futura).

## Riesgos

| Riesgo | Mitigación |
|---|---|
| Boot 4 y Jackson 3 rompen los codecs de la librería | Mantener Jackson 2 explícito en `pokeapi-client` si la migración no es trivial; tests de deserialización con fixtures reales |
| Rate limit o caída de PokéAPI en la demo | Caché Caffeine de 24 h; los tests no dependen de la red |
| R2DBC y arrays `text[]` | Testcontainers lo cubre temprano (fase 2); fallback: columna `varchar` con lista separada por comas |

## Complexity Tracking

Sin violaciones de la constitución: no aplica.
