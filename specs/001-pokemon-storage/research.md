# Research: Baúl de Pokémon y Equipo Activo

**Feature**: [spec.md](./spec.md) · **Plan**: [plan.md](./plan.md) · **Date**: 2026-12-01

Cada decisión sigue el formato Decisión / Rationale / Alternativas. Las marcadas con ⚖️ son buenos
temas para la defensa técnica.

## R1. Versión de Java y Spring Boot

- **Decisión**: Java 25 (LTS) + Spring Boot 4.1.
- **Rationale**: Boot 3.5 perdió soporte OSS el 2026-06-30 y 4.0 lo pierde en 2026-12; 4.1 tiene
  soporte hasta 2027-07. Java 25 es la LTS vigente y habilita `record`, `sealed` y pattern matching
  en `switch`, que la constitución (principio II) usa para invariantes y errores exhaustivos.
- **Alternativas**: quedarse en Boot 2.4/Java 11 (sin soporte desde hace años, sin records);
  Boot 3.5 (EOL); Boot 4.0 (EOL en semanas).
- **Impacto en la librería heredada**: `javax.validation` → `jakarta.validation`;
  `PropertyNamingStrategy.SNAKE_CASE` (deprecado) → `PropertyNamingStrategies.SNAKE_CASE`; revisar
  los codecs Jackson. **Resuelto en T004**: la librería migró a Jackson 3 (`tools.jackson`,
  `JsonMapper` + `JacksonJsonDecoder/Encoder`); las entidades no cambiaron porque las anotaciones
  siguen en `com.fasterxml.jackson.annotation`. Además, los tests pasaron de `SpringExtension` a
  `MockitoExtension` (Boot 4 ya no inicializa `@Mock` vía Spring) y se quitó el único uso de JUnit 4.

## R2. Estructura del repositorio ⚖️

- **Decisión**: Maven multi-módulo con un POM padre:
  - `pokeapi-client/`: la librería heredada movida con `git mv` (preserva historial).
  - `trainer-service/`: aplicación Spring Boot nueva que depende de `pokeapi-client`.
- **Rationale**: el repo original es una librería publicable (`spring-boot-maven-plugin` con
  `skip=true`). Mezclar una aplicación dentro rompería su propósito. Separarla mantiene la librería
  reutilizable y deja claro para un nuevo integrante dónde está cada cosa.
- **Alternativas**: (a) convertir el repo entero en aplicación: pierde la librería; (b) repo nuevo
  que consuma la librería publicada: la consigna pide refactorizar *este* repo; (c) un módulo Maven
  por capa hexagonal: más aislamiento, pero demasiada ceremonia para el alcance (ver R3).

## R3. Arquitectura interna de `trainer-service`

- **Decisión**: hexagonal por paquetes dentro de un único módulo, verificada con ArchUnit:
  `domain` ← `application` ← `api`, e `infrastructure` implementa puertos de `domain`/`application`.
- **Rationale**: cumple el principio I con la mitad de la ceremonia que módulos separados; ArchUnit
  hace que una violación rompa el build igual que lo haría un módulo.
- **Alternativas**: módulos Maven por capa (más fuerte pero más lento de navegar); capas
  tradicionales controller/service/repository sin puertos (acopla el dominio a Spring y PokéAPI).

## R4. Agregados y consistencia de capacidad ⚖️

- **Decisión**: dos agregados, `Trainer` y `OwnedPokemon`. La capacidad se aplica en
  `StorageService` (application) con tres capas de defensa:
  1. Cálculo del primer slot libre a partir de los slots ocupados (consulta liviana, no carga
     ejemplares completos).
  2. Serialización por entrenador: cada operación de almacenamiento toma el lock de la fila del
     entrenador (`SELECT … FOR UPDATE`) e incrementa `trainer.version` en la misma transacción.
     Dos operaciones concurrentes del mismo entrenador quedan en fila; las de entrenadores
     distintos no se bloquean. El chequeo de versión sigue como red: si falla, se reintenta
     (máx. 3 intentos con backoff corto).
  3. Restricción `UNIQUE (owner_id, location, slot)` y `CHECK` de rango de slot en la base:
     `slot >= 1` siempre y `slot <= 6` en el equipo (este último agregado en `V2`; `V1` solo
     tenía el mínimo). El máximo del baúl depende de cada entrenador y lo aplica el dominio.
- **Rationale**: un agregado `Trainer` con todas las listas obligaría a cargar el baúl entero para
  mover un Pokémon y mezclaría genética con almacenamiento. El lock se toma solo durante la
  escritura (las consultas a PokéAPI quedan antes y fuera de la transacción), así que la conexión
  bloqueada dura milisegundos.
- **Cambio en la Fase 8**: la decisión original era solo bloqueo optimista. `ConcurrentCaptureIT`
  (50 capturas simultáneas) mostró que las invariantes se cumplían, pero entraban 33 de 36: con
  tanta contención los perdedores agotaban los 3 reintentos y recibían 409 aunque había lugar.
  Tomar el lock antes del incremento (el "cambio de una línea" previsto abajo) lo resuelve: 36
  creadas y 14 `storage-full`, de forma estable.
- **Alternativas**: agregado único `Trainer` (consistencia trivial, escala peor); solo bloqueo
  optimista (correcto, pero rechaza operaciones válidas bajo contención alta; más reintentos con
  jitter lo mitigan sin garantizarlo); solo la constraint de unicidad (correcto pero da errores
  feos al usuario).

## R5. Persistencia

- **Decisión**: PostgreSQL + Spring Data R2DBC + Flyway (las migraciones corren por JDBC al
  arrancar; el resto del sistema usa solo R2DBC).
- **Esquema**: IVs y EVs como 12 columnas `smallint` con `CHECK` (rango y suma ≤ 510);
  movimientos como `text[]` con `CHECK (cardinality BETWEEN 1 AND 4)`. Ver
  [data-model.md](./data-model.md).
- **Rationale**: los `CHECK` replican las invariantes del dominio como red de seguridad; columnas
  explícitas son consultables y legibles. Entidades de persistencia separadas de las de dominio
  (los `record` de dominio no se anotan).
- **Alternativas**: MongoDB reactivo (el ejemplar encaja como documento, pero la unicidad de slot y
  las transacciones entre entrenador y ejemplar son más débiles); JSONB para stats (menos
  ceremonia, pierde los `CHECK` por columna); tabla aparte para movimientos (normalizado, pero un
  join extra para un dato que siempre se lee completo).
- **Hallazgo de la Fase 8 (T080)**: con R2DBC en el classpath Spring Boot no crea un `DataSource`
  JDBC, así que configurar `spring.datasource.*` no hacía migrar a Flyway. Al levantar la app
  contra el Postgres de `docker-compose.yml` el primer `POST /trainers` dio 500 (tabla
  inexistente). Los IT no lo detectaban porque `@ServiceConnection` le da a Flyway la conexión por
  otra vía. Se configura `spring.flyway.url/user/password` y `ApplicationYamlMigrationIT` arranca
  con las variables `DB_*` reales, sin `@ServiceConnection`.

## R6. Capa anticorrupción hacia PokéAPI

- **Decisión**: puerto `SpeciesCatalog` en `domain` con tipos propios (`SpeciesInfo`,
  `EvolutionTree`), implementado por `PokeApiSpeciesCatalog` en `infrastructure` usando el
  `PokeApiClient` de la librería.
- **Recursos consultados**:
  - `pokemon/{species}` (variedad por defecto): habilidades con `slot`/`is_hidden`, movimientos
    aprendibles, stats base, tipos, sprites.
  - `pokemon-species/{species}`: `gender_rate` (-1 sin género, 0 solo macho, 8 solo hembra) y URL de
    la cadena evolutiva.
  - `evolution-chain/{id}`: árbol `ChainLink`.
  - `item/{name}`: existencia del objeto equipado y categoría de la Pokéball.
- **Caché**: la librería ya soporta `CacheManager`; se usa Caffeine con TTL de 24 h (los datos de
  especie son estáticos).
- **Errores**: 404 de PokéAPI → `SpeciesNotFound`/`UnknownReference` (dominio); timeout o 5xx →
  `CatalogUnavailable` → HTTP 503. Timeout de 3 s por llamada.

## R7. Bug en la librería heredada: `Item.category` ⚖️

- **Hallazgo**: `skaro.pokeapi.resource.item.Item` declara
  `List<NamedApiResource<ItemCategory>> category`, pero PokéAPI devuelve un **objeto**, no una
  lista. Cualquier `getResource(Item.class, …)` fallaría al deserializar.
- **Decisión**: corregir el tipo a `NamedApiResource<ItemCategory>` con un test de deserialización
  sobre un JSON real de PokéAPI (MockWebServer). Es un cambio incompatible de la API pública de la
  librería → subir versión mayor de `pokeapi-client`.
- **Rationale**: es necesario para validar Pokéballs (categorías `standard-balls`,
  `special-balls`, `apricorn-balls`) y es un buen ejemplo de "refactor del heredado" para la
  defensa.
- **Alternativa**: enum local de Pokéballs (evita el bug, pero duplica datos de PokéAPI y viola el
  principio III).

### Otros hallazgos en la librería (encontrados durante la implementación)

| Bug | Síntoma | Corrección | Test |
|---|---|---|---|
| La caché guardaba también los errores | Un 404/503 o un timeout quedaba cacheado durante todo el TTL: PokéAPI caída un instante = especie "inexistente" por 24 h | `ReactiveCacheManagerCacheFacade.writeToCache` no escribe señales de error | `ReactiveCacheManagerCacheFacadeErrorTest` |
| `EvolutionChain` no implementaba `PokeApiResource` | El endpoint `evolution-chain` está registrado, pero `getResource(EvolutionChain.class, id)` no compilaba | Implementa la interfaz; `getName()` devuelve `null` (las cadenas no tienen nombre en PokéAPI) | `EvolutionChainResourceTest` |

Pendientes conocidos, sin corregir porque este servicio no los usa: `Machine`, `Characteristic`,
`ContestEffect` y `SuperContestEffect` tienen el mismo problema que `EvolutionChain`, y el campo
`EvolutionChain.item` no recibe `baby_trigger_item` (nombre distinto al del JSON).

## R8. Validación de evolución

- **Decisión**: `EvolutionTree.isDirectEvolution(from, to)` busca el nodo de `from` en el árbol y
  verifica que `to` esté entre sus hijos inmediatos (`evolves_to`). Cubre líneas simples y
  ramificadas (Eevee) con el mismo algoritmo.
- **Habilidad**: se elige la habilidad de la nueva especie con el mismo `slot` que la actual; si no
  existe, la de `slot` 1. La habilidad oculta (`is_hidden`) se mantiene oculta si la especie destino
  tiene una.
- **Alternativas**: dejar que el cliente elija la nueva habilidad (más flexible, pero la consigna
  pide que el sistema la reemplace); usar `evolves_from_species` de la especie destino (más barato,
  pero no detecta líneas donde la cadena tiene variantes regionales; se descarta por menor
  robustez).

## R9. Diseño de la API ⚖️

- **Decisión**: contrato OpenAPI 3.0.3 (3.1 tiene soporte parcial en openapi-generator) en [contracts/openapi.yaml](./contracts/openapi.yaml),
  interfaces generadas con `openapi-generator-maven-plugin` (`spring`, `reactive=true`,
  `interfaceOnly=true`). Errores con Problem Details (RFC 9457).
- **Recursos**: todo cuelga de `/trainers/{trainerId}` porque los ejemplares solo existen en el
  contexto de un entrenador (FR-020).
- **Traslado**: `POST /trainers/{id}/pokemon/{pokemonId}/transfer` con `{"destination": "BOX"}`.
  Se modela como comando porque no es idempotente (la spec exige rechazar si ya está en destino).
  - Alternativa: `PUT …/placement` idempotente (más "REST puro"; requeriría que mover al mismo
    lugar sea un no-op exitoso en vez de 409). Queda documentada como opción.
  - Alternativa: `POST /team/{id}` y `DELETE /team/{id}` (expresivo, pero dos endpoints para una
    misma operación y semántica de DELETE engañosa: no se borra nada).
- **Evolución**: `POST /trainers/{id}/pokemon/{pokemonId}/evolution` con `{"targetSpecies": …}`.
- **Códigos**:

  | Situación | Código |
  |---|---|
  | Payload mal formado o fuera de rango (IV 32, EVs > 510, 5 movimientos) | 400 |
  | Entrenador o ejemplar de la ruta inexistente (o de otro entrenador) | 404 |
  | Sin espacio, ya está en destino, evolucionar desde el baúl, conflicto de concurrencia agotado | 409 |
  | Incoherente con la especie (habilidad, movimiento, género, especie/objeto inexistente, evolución inválida) | 422 |
  | PokéAPI no disponible | 503 |

## R10. Vista del equipo y degradación

- **Decisión**: el listado del equipo resuelve las especies con `flatMapSequential` (paralelo,
  conserva el orden por slot; como mucho 6 llamadas, casi siempre cacheadas). Si PokéAPI no está
  disponible y la especie no está en caché → 503. Detalle y baúl no dependen de PokéAPI.
- **Alternativa**: degradar devolviendo el equipo sin datos de especie (`species: null`). Más
  resiliente, pero complica el contrato; se documenta como evolución.

## R11. Testing

- **Decisión**: JUnit 5 + AssertJ para dominio (sin Spring); `WebTestClient` para la API;
  MockWebServer (ya presente en el repo) para PokéAPI con fixtures JSON reales; Testcontainers
  (Postgres) para repositorios y concurrencia; ArchUnit para capas; JaCoCo (ya presente).
- **Rationale**: cumple el principio V; Docker está disponible en el entorno de desarrollo.
