---
description: "Lista de tareas de implementación: Baúl de Pokémon y Equipo Activo"
---

# Tasks: Baúl de Pokémon y Equipo Activo

**Input**: Design documents from `/specs/001-pokemon-storage/`

**Prerequisites**: [plan.md](./plan.md), [spec.md](./spec.md), [research.md](./research.md),
[data-model.md](./data-model.md), [contracts/openapi.yaml](./contracts/openapi.yaml),
[quickstart.md](./quickstart.md)

**Tests**: INCLUIDOS. La constitución (principio V, NON-NEGOTIABLE) exige un test por regla de
negocio. En cada historia los tests se escriben primero y deben fallar antes de implementar.
Convención: `*Test` = unitario (surefire, sin Docker); `*IT` = integración con Testcontainers
(failsafe, `./mvnw verify`, requiere Docker).

**Organization**: tareas agrupadas por historia de usuario; cada historia es un incremento
testeable por sí mismo.

## Format: `[ID] [P?] [Story] Description`

- **[P]**: se puede hacer en paralelo (otro archivo, sin dependencias pendientes)
- **[Story]**: historia a la que pertenece (US1…US5)

## Path Conventions

Monorepo Maven ([plan.md › Project Structure](./plan.md)). Abreviaturas usadas en las rutas:

- `app/` = `trainer-service/src/main/java/com/betwarrior/trainer/`
- `test/` = `trainer-service/src/test/java/com/betwarrior/trainer/`
- `lib/` = `pokeapi-client/src/main/java/skaro/pokeapi/`

---

## Phase 1: Setup (refactor estructural)

**Purpose**: convertir el repo en monorepo, migrar la librería heredada y crear el módulo de la app.

- [X] T001 Crear el POM padre en `pom.xml` (packaging `pom`, módulos `pokeapi-client` y `trainer-service`, Java 25, parent/BOM Spring Boot 4.1, plugin JaCoCo compartido); conservar `mvnw` y `.mvn/` en la raíz (research R1, R2)
- [X] T002 Mover la librería con `git mv src pokeapi-client/src` y crear `pokeapi-client/pom.xml` a partir del POM original (mismas dependencias, `spring-boot-maven-plugin` con `skip=true`, exclusiones JaCoCo)
- [X] T003 Migrar `javax.validation` → `jakarta.validation` y `PropertyNamingStrategy.SNAKE_CASE` → `PropertyNamingStrategies.SNAKE_CASE` en `lib/PokeApiConfigurationProperties.java` y `lib/PokeApiReactorBaseConfiguration.java`
- [X] T004 Ajustar los codecs Jackson de `lib/PokeApiReactorBaseConfiguration.java` a Spring Framework 7 / Boot 4.1 (mantener Jackson 2 explícito en `pokeapi-client/pom.xml` si migrar a Jackson 3 no es trivial; documentar la elección) y dejar en verde `./mvnw -pl pokeapi-client verify` (research R1)
- [X] T005 [P] Escribir el test de deserialización de un ítem con fixture real en `pokeapi-client/src/test/resources/item/ultra-ball.json` y `pokeapi-client/src/test/java/skaro/pokeapi/resource/item/ItemDeserializationTest.java` (debe fallar con el modelo actual) (research R7)
- [X] T006 Corregir el tipo de `Item.category` a `NamedApiResource<ItemCategory>` en `lib/resource/item/Item.java` y subir la versión de `pokeapi-client/pom.xml` a `2.0.0` (cambio incompatible) (research R7)
- [X] T007 Crear `trainer-service/pom.xml` con dependencias: `pokeapi-client`, WebFlux, Data R2DBC, `r2dbc-postgresql`, Flyway + driver JDBC PostgreSQL (solo para migraciones), Validation, Cache, Caffeine, springdoc-openapi-webflux; tests: reactor-test, mockwebserver, Testcontainers PostgreSQL, ArchUnit
- [X] T008 [P] Crear `docker-compose.yml` en la raíz con PostgreSQL 17 (base, usuario y puerto alineados con `application.yml`)
- [X] T009 [P] Crear `app/TrainerServiceApplication.java` y `trainer-service/src/main/resources/application.yml` (R2DBC, Flyway por JDBC, `skaro.pokeapi.base-uri`, `trainer.storage.box-capacity: 30`, `trainer.pokeapi.timeout: 3s`)

**Checkpoint**: `./mvnw verify` compila los dos módulos y los tests de la librería pasan.

---

## Phase 2: Foundational (bloquea todas las historias)

**Purpose**: contrato, esquema, errores, alta de entrenadores (FR-026) e infraestructura de tests.

**⚠️ CRITICAL**: ninguna historia puede empezar hasta terminar esta fase.

- [X] T010 Configurar `openapi-generator-maven-plugin` en `trainer-service/pom.xml` (`generatorName=spring`, `reactive=true`, `interfaceOnly=true`, `useSpringBoot3=true`, `useJakartaEe=true`, paquetes `com.betwarrior.trainer.api.generated` y `…api.generated.model`), leyendo `specs/001-pokemon-storage/contracts/openapi.yaml` directamente como fuente única de verdad; excluir el código generado de JaCoCo (research R9)
- [X] T011 Crear la migración `trainer-service/src/main/resources/db/migration/V1__init.sql` con las tablas `trainer` y `owned_pokemon` según data-model.md §3 (todas las columnas, `CHECK`, `ev_total`, `uq_owner_location_slot`, índice)
- [X] T012 [P] Crear la jerarquía `sealed` de errores en `app/domain/error/DomainError.java` y sus subtipos en `app/domain/error/` según data-model.md §1 › Errores de dominio
- [X] T013 [P] Crear `app/api/error/ProblemDetailsHandler.java`: traducción exhaustiva con `switch` sobre `DomainError` a Problem Details (`type`, `title`, `status`, `detail`, `errors[]`) según la tabla de códigos de research R9; también traduce los errores de validación del request (400)
- [X] T014 [P] Crear el test de arquitectura `test/architecture/LayerDependencyTest.java` con ArchUnit: `domain` no depende de Spring, R2DBC, Jackson ni `skaro.pokeapi`; `domain` ← `application` ← `api`; solo `infrastructure` importa `skaro.pokeapi` (constitución I)
- [X] T015 [P] Crear la base de tests de integración `test/support/PostgresTestBase.java` (Testcontainers PostgreSQL 17 + `@DynamicPropertySource` para R2DBC y Flyway)
- [X] T016 [P] Crear `test/support/PokeApiMockServer.java` (MockWebServer con dispatcher por ruta) y fixtures JSON reales en `trainer-service/src/test/resources/pokeapi/`: `pokemon/{pikachu,magnemite,bulbasaur,ivysaur,eevee,vaporeon,umbreon,magikarp,gyarados}.json`, `pokemon-species/` de las mismas especies, `evolution-chain/{1,10,34,64,67}.json` (bulbasaur, pikachu, magnemite, magikarp, eevee); además raichu y venusaur e `item/{ultra-ball,light-ball,potion}.json`
- [X] T017 [P] Crear `app/infrastructure/config/ClockConfig.java` (bean `Clock` UTC, reemplazable en tests)
- [X] T018 [P] Escribir `test/domain/trainer/TrainerTest.java`: límites de data-model.md `TrainerName.value` y `StorageCapacity.team` / `StorageCapacity.box`
- [X] T019 Crear `TrainerId`, `TrainerName`, `StorageCapacity` y el agregado `Trainer` (con `version`) en `app/domain/trainer/` según data-model.md (`Trainer.*`, `TrainerName.value`, `StorageCapacity.team`, `StorageCapacity.box`)
- [X] T020 Crear el puerto `app/application/port/TrainerRepository.java` (`save`, `findById`, `bumpVersion(id, expectedVersion)` para bloqueo optimista) y el adaptador `app/infrastructure/persistence/trainer/` (`TrainerEntity`, `TrainerR2dbcRepository`, `TrainerPersistenceAdapter`) (research R4, R5)
- [X] T021 [P] Escribir `test/infrastructure/persistence/TrainerPersistenceAdapterIT.java` (extiende `PostgresTestBase`): guardar, buscar y `bumpVersion` con una versión vieja → falla
- [X] T022 Crear los casos de uso `app/application/trainer/CreateTrainer.java` y `app/application/trainer/GetTrainer.java`; `GetTrainer` devuelve la ocupación de equipo y baúl contando filas de `owned_pokemon` por `location` mediante el puerto `app/application/port/TrainerQueries.java` y su adaptador en `app/infrastructure/persistence/trainer/`
- [X] T023 [P] Escribir `test/api/TrainersApiIT.java` (WebTestClient + Testcontainers): `POST /trainers` → 201 con `Location`; nombre vacío → 400; `GET /trainers/{id}` → 200 con ocupación 0/6 y 0/30; id inexistente → 404
- [X] T024 Implementar la interfaz generada `TrainersApi` en `app/api/TrainersController.java` con su mapper `app/api/mapper/TrainerApiMapper.java`
- [X] T025 Crear `app/infrastructure/pokeapi/PokeApiClientConfig.java`: importar `PokeApiReactorCachingConfiguration` de la librería, `CacheManager` Caffeine con TTL de 24 h y timeout configurable (research R6). Incluye fix en la librería: `lib/cache/ReactiveCacheManagerCacheFacade.java` no debe cachear señales de error (test `pokeapi-client/src/test/java/skaro/pokeapi/cache/ReactiveCacheManagerCacheFacadeErrorTest.java`)

**Checkpoint**: se pueden crear y consultar entrenadores; ArchUnit pasa; la base de tests está lista.

---

## Phase 3: User Story 1 - Capturar un Pokémon (Priority: P1) 🎯 MVP

**Goal**: dar de alta un ejemplar validado contra su especie y ubicarlo automáticamente en el
equipo o el baúl.

**Independent Test**: escenarios 1, 2, 4, 9, 10 y 11 de [quickstart.md](./quickstart.md).

### Tests for User Story 1 ⚠️ (escribir primero, deben fallar)

- [X] T026 [P] [US1] Escribir `test/domain/pokemon/IndividualValuesTest.java` y `test/domain/pokemon/EffortValuesTest.java`: valores límite válidos e inválidos de data-model.md `IndividualValues.*` y `EffortValues.*` (incluida la suma de 510 y 511)
- [X] T027 [P] [US1] Escribir `test/domain/pokemon/MoveSetTest.java` (0, 1, 4 y 5 movimientos; repetidos; inmutabilidad) y `test/domain/pokemon/CaptureInfoTest.java` (nivel 0, 1, 100 y 101; fecha futura con `Clock` fijo)
- [X] T028 [P] [US1] Escribir `test/domain/pokemon/NatureTest.java`: hay 25 naturalezas, las 5 neutras devuelven 1.0, y por ejemplo `ADAMANT.modifierFor(ATTACK)` = 1.1 y `modifierFor(SPECIAL_ATTACK)` = 0.9
- [X] T029 [P] [US1] Escribir `test/domain/storage/SlotAllocatorTest.java`: primer slot libre con huecos, equipo lleno → baúl, ambos llenos → `StorageFull`
- [X] T030 [P] [US1] Escribir `test/application/pokemon/CapturePolicyTest.java` con un `SpeciesCatalog` falso: cada fila de la tabla "Validaciones contra la especie" de data-model.md (`gender_rate` -1/0/8/4, habilidad, movimiento, objeto, Pokéball)
- [X] T031 [P] [US1] Escribir `test/infrastructure/pokeapi/PokeApiSpeciesCatalogTest.java` con `PokeApiMockServer`: mapeo de `pikachu` a `SpeciesInfo`, 404 → `SpeciesNotFound`, 500 o timeout → `CatalogUnavailable`, categoría de ítem
- [X] T032 [P] [US1] Escribir `test/infrastructure/persistence/PokemonPersistenceAdapterIT.java`: guardar y leer un ejemplar completo (ida y vuelta de todos los campos, `text[]` incluido); la base rechaza un slot duplicado y EVs que suman más de 510
- [X] T033 [P] [US1] Escribir `test/api/CapturePokemonApiIT.java`: 201 en `TEAM` slot 1; 7.ª captura → `BOX`; equipo y baúl llenos → 409; IV 32 → 400; habilidad ajena → 422; especie inexistente → 422; entrenador inexistente → 404; PokéAPI caída → 503

### Implementation for User Story 1

- [X] T034 [P] [US1] Crear los enums `Stat` y `Nature` (25 valores con stat aumentada y reducida, `modifierFor`) en `app/domain/pokemon/Stat.java` y `app/domain/pokemon/Nature.java` según data-model.md › Enums `Nature`
- [X] T035 [P] [US1] Crear los records `IndividualValues` y `EffortValues` en `app/domain/pokemon/` según data-model.md `IndividualValues.*` y `EffortValues.*`
- [X] T036 [P] [US1] Crear los records `MoveRef` y `MoveSet` en `app/domain/pokemon/` según data-model.md `MoveSet.moves`
- [X] T037 [P] [US1] Crear `PokemonId`, `SpeciesRef`, `AbilityRef`, `ItemRef` y el enum `Gender` en `app/domain/pokemon/` según data-model.md `SpeciesRef.name`, `AbilityRef.slot` e `ItemRef.name` (normalización a minúsculas)
- [X] T038 [P] [US1] Crear el record `CaptureInfo` en `app/domain/pokemon/CaptureInfo.java` según data-model.md `CaptureInfo.metLevel` y `CaptureInfo.caughtAt` (fábrica que recibe `Clock`)
- [X] T039 [P] [US1] Crear `Location` y el record `Placement` en `app/domain/storage/` según data-model.md `Placement.slot`
- [X] T040 [US1] Crear el agregado `OwnedPokemon` (sin setters; constructor completo) en `app/domain/pokemon/` (depende de T034–T039). Tuvo un value object `Genetics` (IVs + EVs + naturaleza) que se eliminó después: no tenía reglas propias y los EVs no son genéticos
- [X] T041 [US1] Crear `app/domain/storage/SlotAllocator.java`: menor slot libre según los slots ocupados y `StorageCapacity`; política de captura equipo → baúl → `StorageFull` (data-model §2)
- [X] T042 [US1] Crear el puerto `app/domain/species/SpeciesCatalog.java` (`findSpecies`, `findItem`) y los tipos `SpeciesInfo` (id, nombre, tipos, stats base, sprites normal y shiny, habilidades con slot y oculta, movimientos aprendibles, `genderRate`) e `ItemInfo` (nombre, categoría) en `app/domain/species/`
- [X] T043 [US1] Implementar `app/infrastructure/pokeapi/PokeApiSpeciesCatalog.java`: combina `pokemon/{name}` y `pokemon-species/{name}` en `SpeciesInfo`, resuelve `item/{name}`, aplica el timeout y traduce los errores; ningún tipo `skaro.pokeapi` sale de este paquete (research R6)
- [X] T044 [US1] Crear `app/application/pokemon/CapturePolicy.java`: validaciones contra la especie de data-model.md (tabla), acumulando la primera violación como `DomainError`
- [X] T045 [US1] Crear el puerto `app/application/port/PokemonRepository.java` (`insert`, `findByOwnerAndId`, `occupiedSlots(owner, location)`) y el adaptador `app/infrastructure/persistence/pokemon/` (`OwnedPokemonEntity`, `OwnedPokemonR2dbcRepository`, `OwnedPokemonMapper`, `PokemonPersistenceAdapter`) mapeando data-model.md §3 `owned_pokemon.*`
- [X] T046 [US1] Crear `app/application/pokemon/CapturePokemon.java`: valida con `CapturePolicy`, asigna el slot con `SlotAllocator`, inserta e incrementa `trainer.version` en una transacción (`TransactionalOperator`), y reintenta hasta 3 veces ante conflicto de versión o de slot; agotados los reintentos → `ConcurrentUpdate` (research R4)
- [X] T047 [US1] Crear `app/api/mapper/PokemonApiMapper.java` (DTO generado ↔ dominio, en ambos sentidos)
- [X] T048 [US1] Implementar `capturePokemon` de la interfaz generada `PokemonApi` en `app/api/PokemonController.java` (201 con `Location: /trainers/{t}/pokemon/{id}`)

**Checkpoint**: US1 completa; T026–T033 en verde.

---

## Phase 4: User Story 2 - Consultar el detalle de un ejemplar (Priority: P1)

**Goal**: ver toda la metadata técnica, genética y de origen de un ejemplar.

**Independent Test**: escenarios 3 y 12 de [quickstart.md](./quickstart.md).

### Tests for User Story 2 ⚠️

- [X] T049 [P] [US2] Escribir `test/api/GetPokemonApiIT.java`: 200 con los mismos valores enviados en la captura más `placement`; uuid inexistente → 404; ejemplar de otro entrenador → 404 (FR-020); no depende de PokéAPI (mock server apagado)

### Implementation for User Story 2

- [X] T050 [US2] Crear la consulta `app/application/pokemon/GetPokemonDetail.java` sobre `PokemonRepository.findByOwnerAndId` (`PokemonNotFound` si no existe o es de otro entrenador)
- [X] T051 [US2] Implementar `getPokemon` en `app/api/PokemonController.java`

**Checkpoint**: MVP (US1 + US2) demostrable.

---

## Phase 5: User Story 3 - Ver el equipo activo y el baúl (Priority: P2)

**Goal**: listar el equipo con la vista compuesta ejemplar + especie, y el baúl paginado.

**Independent Test**: escenarios 5 y 6 de [quickstart.md](./quickstart.md).

### Tests for User Story 3 ⚠️

- [X] T052 [P] [US3] Escribir `test/api/ActiveTeamApiIT.java`: 3 ejemplares ordenados por slot con `species.types`, `baseStats` y sprite shiny cuando `shiny=true`; equipo vacío → `[]`; PokéAPI caída sin caché → 503
- [X] T053 [P] [US3] Escribir `test/api/BoxApiIT.java`: 25 ejemplares con `size=10` → 3 páginas ordenadas por slot, `totalItems=25`, `capacity=30`; `size=31` → 400; baúl vacío → `items: []`

### Implementation for User Story 3

- [X] T054 [US3] Agregar `findByOwnerAndLocation(owner, location, page, size)` y `countByOwnerAndLocation` a `app/application/port/PokemonRepository.java` y su implementación en `app/infrastructure/persistence/pokemon/PokemonPersistenceAdapter.java` (orden por slot)
- [X] T055 [P] [US3] Crear `app/application/storage/TeamMemberView.java` (record `OwnedPokemon` + `SpeciesInfo`, data-model §4)
- [X] T056 [US3] Crear `app/application/storage/GetActiveTeam.java`: lee el equipo y resuelve las especies con `flatMapSequential`, conservando el orden (research R10)
- [X] T057 [US3] Crear `app/application/storage/GetBox.java` (página + total + capacidad)
- [X] T058 [US3] Implementar `getActiveTeam` y `getBox` de la interfaz generada `StorageApi` en `app/api/StorageController.java`, con el mapeo `SpeciesInfo` → `SpeciesSummary` en `app/api/mapper/StorageApiMapper.java`

**Checkpoint**: US3 completa; independiente de US4.

---

## Phase 6: User Story 4 - Mover ejemplares entre equipo y baúl (Priority: P2)

**Goal**: trasladar ejemplares respetando los límites.

**Independent Test**: escenarios 7 y 8 de [quickstart.md](./quickstart.md).

### Tests for User Story 4 ⚠️

- [X] T059 [P] [US4] Escribir `test/application/storage/TransferPokemonTest.java` con repositorios falsos: equipo → baúl ocupa el menor slot libre; baúl → equipo lleno → `StorageFull`; mismo destino → `AlreadyInLocation`
- [X] T060 [P] [US4] Escribir `test/api/TransferPokemonApiIT.java`: 200 con el nuevo `Placement`; 409 `storage-full`; 409 `already-in-location`; ejemplar de otro entrenador → 404; `destination` inválido → 400

### Implementation for User Story 4

- [X] T061 [US4] Agregar `OwnedPokemon.moveTo(Placement)` y `OwnedPokemon.transferTo(Location, occupied, capacity)` en `app/domain/pokemon/OwnedPokemon.java` (copia con la misma identidad; `AlreadyInLocation` se evalúa antes que `StorageFull`; el slot sale de `SlotAllocator.in`), con `test/domain/pokemon/OwnedPokemonTest.java`
- [X] T062 [US4] Agregar `update(OwnedPokemon)` (ubicación, y especie/habilidad para US5) a `app/application/port/PokemonRepository.java` y su implementación en `app/infrastructure/persistence/pokemon/PokemonPersistenceAdapter.java`
- [X] T063 [US4] Crear `app/application/storage/TransferPokemon.java` con la misma transacción, bloqueo optimista y reintentos que `CapturePokemon` (helper común `OptimisticRetry.run(trainerId, work)` en `app/application/support/OptimisticRetry.java`, usado también por la captura)
- [X] T064 [US4] Implementar `transferPokemon` en `app/api/StorageController.java`

**Checkpoint**: alcance obligatorio de la consigna completo (US1–US4).

---

## Phase 7: User Story 5 - Evolucionar un ejemplar (Priority: P3, bonus)

**Goal**: evolucionar un ejemplar del equipo conservando identidad, genética y slot.

**Independent Test**: escenarios 13 a 16 de [quickstart.md](./quickstart.md).

### Tests for User Story 5 ⚠️

- [X] T065 [P] [US5] Escribir `test/domain/species/EvolutionTreeTest.java`: bulbasaur → ivysaur válido, bulbasaur → venusaur inválido, eevee → vaporeon/umbreon válidos, gyarados sin evoluciones, especie fuera del árbol
- [X] T066 [P] [US5] Escribir `test/domain/pokemon/OwnedPokemonEvolveTest.java`: conserva id, slot, genética, movimientos, objeto y captura; habilidad por mismo slot (magikarp `swift-swim` → gyarados `intimidate`) con fallback a slot 1; desde el baúl → `NotInActiveTeam`
- [X] T067 [P] [US5] Agregar casos de cadena evolutiva (chains 1, 64, 67) a `test/infrastructure/pokeapi/PokeApiSpeciesCatalogTest.java`
- [X] T068 [P] [US5] Escribir `test/api/EvolvePokemonApiIT.java`: 200 magikarp → gyarados con el mismo id y slot; 422 `invalid-evolution`; 409 `not-in-active-team`; 404; 503

### Implementation for User Story 5

- [X] T069 [P] [US5] Crear `app/domain/species/EvolutionTree.java` (árbol inmutable de `SpeciesRef`; `isDirectEvolution(from, to)`) (research R8)
- [X] T070 [US5] Agregar `findEvolutionTree(speciesName)` a `app/domain/species/SpeciesCatalog.java` e implementarlo en `app/infrastructure/pokeapi/PokeApiSpeciesCatalog.java` (species → id de `evolution_chain` → `getResource(EvolutionChain, id)` → `ChainLink` mapeado recursivamente a `EvolutionTree`). Requirió corregir `EvolutionChain` en la librería (research R7)
- [X] T071 [US5] Agregar `OwnedPokemon.evolveTo(SpeciesRef, EvolutionTree, List<AbilityRef>)` en `app/domain/pokemon/OwnedPokemon.java` con la regla de habilidad de research R8
- [X] T072 [US5] Reutilizar `PokemonRepository.update(OwnedPokemon)` (T062), que ya actualiza `species_id`, `species_name` y `ability_*` y nunca toca genética ni captura; agregar el caso de evolución a `test/infrastructure/persistence/PokemonPersistenceAdapterIT.java`
- [X] T073 [US5] Crear `app/application/pokemon/EvolvePokemon.java` (carga el ejemplar, el árbol y las habilidades de la especie destino; evoluciona y persiste en una transacción)
- [X] T074 [US5] Implementar `evolvePokemon` de la interfaz generada `EvolutionApi` en `app/api/EvolutionController.java`

**Checkpoint**: las 5 historias completas.

---

## Phase 8: Polish & Cross-Cutting Concerns

- [X] T075 Escribir `test/infrastructure/ConcurrentCaptureIT.java`: 50 capturas concurrentes para un mismo entrenador con capacidad 6 + 30 → 36 creadas, 14 con 409, sin slots duplicados (SC-002). Destapó que con solo bloqueo optimista entraban 33: se agregó el lock de la fila del entrenador (`SerializedStorage`, research R4)
- [X] T076 [P] Configurar springdoc para servir el contrato en `/swagger-ui.html` desde `trainer-service/src/main/resources/application.yml` (el build copia el contrato a `static/` y Swagger UI apunta a él)
- [X] T077 [P] Actualizar `.github/workflows/coverage-report.yml` y `.github/workflows/maven-publish.yml` a Java 25 y a la estructura multi-módulo (publicar solo `pokeapi-client`)
- [X] T078 Reescribir `README.md`: qué se hizo, arquitectura (diagrama de capas y agregados), decisiones y alternativas (resumen de research.md), cómo correr y testear (quickstart), guía de mantenimiento (dónde agregar una regla o un endpoint) y evolución futura (autenticación, degradación del equipo sin PokéAPI, varias cajas, intercambios)
- [X] T079 Revisar la cobertura JaCoCo de `trainer-service` (dominio ≥ 90 %) y completar los tests faltantes en `test/domain/` (regla `jacoco:check` por paquete de dominio ≥ 90 % de líneas y ramas en `verify`)
- [X] T080 Ejecutar a mano los 16 escenarios de `specs/001-pokemon-storage/quickstart.md` contra la app levantada con `docker-compose.yml` y corregir las diferencias (Flyway no migraba fuera de los tests: `spring.flyway.url` + `ApplicationYamlMigrationIT`, research R5)

---

## Dependencies & Execution Order

### Phase Dependencies

```text
Phase 1 Setup ──▶ Phase 2 Foundational ──┬──▶ Phase 3 US1 ──▶ Phase 4 US2
                                          │          │
                                          │          ├──▶ Phase 5 US3
                                          │          ├──▶ Phase 6 US4
                                          │          └──▶ Phase 7 US5
                                          └──────────────────────────▶ Phase 8 Polish (al final)
```

### User Story Dependencies

- **US1 (P1)**: depende solo de Foundational. Define los value objects, `OwnedPokemon`,
  `SpeciesCatalog` y `PokemonRepository`, que usan las demás historias.
- **US2 (P1)**: necesita US1 (ejemplares que consultar). Es chica: puede ir junto con US1.
- **US3 (P2)**: necesita US1. Independiente de US2 y US4.
- **US4 (P2)**: necesita US1. Independiente de US3. Reusa el helper de reintentos (T063).
- **US5 (P3)**: necesita US1. Independiente de US3 y US4.

Con US1 terminada, US3, US4 y US5 pueden avanzar en paralelo. Ojo: comparten
`OwnedPokemon.java`, `PokemonRepository.java` y `PokemonPersistenceAdapter.java`, así que conviene
integrar esos tres archivos de a una historia por vez.

### Within Each User Story

Tests (deben fallar) → value objects / dominio → puertos y adaptadores → caso de uso → controller.

## Parallel Execution Examples

**Phase 1**: T005, T008 y T009 juntos (archivos distintos) mientras se completa T004.

**Phase 2**: tras T010–T011, en paralelo: T012, T013, T014, T015, T016, T017, T018.

**US1, tests**: T026 a T033 en paralelo (ocho archivos de test distintos).

**US1, dominio**: T034 a T039 en paralelo; después T040 → T041.

**US3**: T052 ‖ T053, después T055 ‖ T054.

**US5**: T065 ‖ T066 ‖ T067 ‖ T068, después T069.

## Implementation Strategy

### MVP primero

1. Phase 1 + Phase 2 (refactor + base): el repo compila con la nueva estructura.
2. Phase 3 + Phase 4 (US1 + US2): capturar y consultar. **Parar y validar** con los escenarios
   1–4 y 9–12 del quickstart. Es el primer entregable defendible.

### Entrega incremental

3. US3 → validar escenarios 5–6.
4. US4 → validar escenarios 7–8. Con esto la consigna obligatoria está completa.
5. US5 (bonus) → escenarios 13–16.
6. Polish: el test de concurrencia y el README son críticos para la defensa; no dejarlos para el
   último minuto.

### Si falta tiempo

La consigna prioriza calidad sobre completitud. Orden de recorte sugerido: T080 → T079 → T077 →
US5 entera (documentar el diseño de research R8 en el README como trabajo futuro).
