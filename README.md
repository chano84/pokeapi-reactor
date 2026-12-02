[![build](https://github.com/SirSkaro/pokeapi-reactor/actions/workflows/coverage-report.yml/badge.svg)](https://github.com/SirSkaro/pokeapi-reactor/actions/workflows/coverage-report.yml)
![Coverage](.github/badges/jacoco.svg)
![Branches](.github/badges/branches.svg)
[![License: MIT](https://img.shields.io/badge/License-MIT-yellow.svg)](https://opensource.org/licenses/MIT)

# pokeapi-reactor + trainer-service

Monorepo Maven con dos módulos:

| Módulo | Qué es |
|---|---|
| [`pokeapi-client/`](pokeapi-client/) | La librería heredada: cliente reactivo de [PokéAPI](https://pokeapi.co/) con caché. Migrada a Java 25 / Spring Boot 4 y con tres bugs corregidos. [Documentación original](pokeapi-client/README.md). |
| [`trainer-service/`](trainer-service/) | Servicio nuevo: gestiona los Pokémon **individuales** de cada entrenador, con un Equipo Activo (máx. 6) y un Baúl (máx. 30, configurable). |

La librería solo sabe qué es un Pikachu. El servicio sabe que *este* Pikachu tiene IVs 31/30/29…,
naturaleza Jolly, la habilidad `static`, cuatro movimientos, una Light Ball, y que está en el slot 1
del equipo de Ash.

## Qué hace el servicio

| Operación | Endpoint |
|---|---|
| Registrar un entrenador | `POST /trainers` · `GET /trainers/{trainerId}` |
| Capturar un Pokémon (equipo si hay lugar, si no el baúl) | `POST /trainers/{trainerId}/pokemon` |
| Ver el detalle de un ejemplar | `GET /trainers/{trainerId}/pokemon/{pokemonId}` |
| Ver el equipo, con tipos, stats base y sprite de cada especie | `GET /trainers/{trainerId}/team` |
| Ver el baúl paginado | `GET /trainers/{trainerId}/box?page=0&size=10` |
| Mover entre equipo y baúl | `POST /trainers/{trainerId}/pokemon/{pokemonId}/transfer` |
| Evolucionar un miembro del equipo (bonus) | `POST /trainers/{trainerId}/pokemon/{pokemonId}/evolution` |

El contrato completo está en [`openapi.yaml`](specs/001-pokemon-storage/contracts/openapi.yaml),
es la única fuente de verdad (las interfaces HTTP y los DTOs se generan desde él) y se sirve en
`http://localhost:8080/swagger-ui.html`.

### Ejemplo de captura

```http
POST /trainers/{trainerId}/pokemon
Content-Type: application/json
```

```json
{
  "species": "pikachu",
  "individualValues": { "hp": 31, "attack": 30, "defense": 29, "specialAttack": 28, "specialDefense": 27, "speed": 26 },
  "effortValues":     { "hp": 4,  "attack": 252, "defense": 0, "specialAttack": 0,  "specialDefense": 0,  "speed": 252 },
  "nature": "JOLLY",
  "ability": "static",
  "gender": "FEMALE",
  "shiny": false,
  "moves": ["thunderbolt", "quick-attack", "iron-tail", "thunder-wave"],
  "heldItem": "light-ball",
  "capture": {
    "pokeball": "ultra-ball",
    "caughtAt": "2026-11-20T15:30:00Z",
    "metLevel": 5,
    "metLocation": "viridian-forest"
  }
}
```

- `heldItem` es opcional.
- `capture.originalTrainerId` también es opcional. Si se omite, el entrenador original es el que
  captura (el `trainerId` de la ruta), que es el caso normal de una captura propia. Se informa solo
  cuando el ejemplar viene de otro entrenador, por ejemplo en un intercambio. No se valida que ese
  entrenador exista en el sistema. La respuesta siempre trae `originalTrainerId` resuelto.
- La respuesta (`201`) devuelve el detalle del ejemplar con su `placement`: `TEAM` si había lugar en
  el equipo y, si no, `BOX`, en ambos casos en el menor slot libre.

Reglas que se validan contra PokéAPI al capturar: la habilidad pertenece a la especie, cada
movimiento lo puede aprender, el género es compatible (`gender_rate`), la Pokéball es realmente una
Pokéball y el objeto equipado existe. Reglas propias: IVs 0–31, EVs 0–252 con suma ≤ 510, 1–4
movimientos sin repetir, fecha de captura no futura.

Errores en formato Problem Details (RFC 9457):

| Código | Cuándo |
|---|---|
| 400 | Payload inválido (IV 32, EVs > 510, `size` > 30…), con `errors[].field` |
| 404 | Entrenador o ejemplar inexistente, o de otro entrenador (no se revela que existe) |
| 409 | Sin espacio, ya está en el destino, evolucionar desde el baúl |
| 422 | Incoherente con PokéAPI: habilidad, movimiento, género, Pokéball, especie, evolución inválida |
| 503 | PokéAPI no responde y el dato no está en caché. No se escribe nada |

## Arquitectura

Hexagonal por paquetes dentro de `trainer-service`; ArchUnit rompe el build si una capa depende de
otra que no debe ([`LayerDependencyTest`](trainer-service/src/test/java/com/betwarrior/trainer/architecture/LayerDependencyTest.java)).

```mermaid
flowchart LR
    client([Cliente HTTP]) --> api
    subgraph trainer-service
        api["api<br/>controllers generados desde el contrato<br/>mappers · Problem Details"]
        app["application<br/>casos de uso · puertos<br/>SerializedStorage"]
        dom["domain<br/>OwnedPokemon · Trainer · value objects<br/>SlotAllocator · EvolutionTree · errores sealed"]
        infra["infrastructure<br/>R2DBC · PokeApiSpeciesCatalog · config"]
        api --> app --> dom
        infra -. implementa puertos .-> app
        infra -. implementa SpeciesCatalog .-> dom
    end
    infra --> pg[(PostgreSQL)]
    infra --> lib[pokeapi-client] --> pokeapi([PokéAPI])
```

- **domain**: Java puro, sin Spring. Records inmutables con sus invariantes en el constructor
  (`IndividualValues`, `EffortValues`, `MoveSet`, `Placement`…), y una jerarquía `sealed` de errores
  cuya categoría decide el status HTTP con un `switch` exhaustivo.
- **application**: un caso de uso por operación (`CapturePokemon`, `TransferPokemon`,
  `EvolvePokemon`…), sin anotaciones de Spring; se cablean en
  [`ApplicationConfig`](trainer-service/src/main/java/com/betwarrior/trainer/infrastructure/config/ApplicationConfig.java).
- **infrastructure**: SQL explícito sobre R2DBC y la capa anticorrupción hacia PokéAPI, que traduce
  recursos de la librería a tipos del dominio y sus fallas a errores de dominio.

Dos agregados:

- **`Trainer`**: nombre, capacidad y una versión.
- **`OwnedPokemon`**: el ejemplar en posesión de un entrenador: identidad, dueño, `Placement`
  (`TEAM`/`BOX` + slot) y captura, más sus `PokemonTraits` (especie, IVs, EVs, naturaleza,
  habilidad, género, movimientos, objeto). Un traslado cambia solo la ubicación; una evolución,
  solo los rasgos.

No hay un agregado único con las dos listas: mover un Pokémon no carga el baúl entero.

## Decisiones principales

Detalle con alternativas descartadas en [`research.md`](specs/001-pokemon-storage/research.md).

- **Monorepo multi-módulo** en lugar de convertir la librería en aplicación: la librería sigue siendo
  publicable (el CD publica solo el padre y `pokeapi-client`).
- **Java 25 + Spring Boot 4.1**: única combinación con soporte vigente. La librería migró a Jakarta y
  Jackson 3.
- **Capacidad bajo concurrencia** (SC-002), en tres capas:
  1. El primer slot libre se calcula leyendo solo los slots ocupados.
  2. Cada operación de un entrenador toma el lock de su fila e incrementa su versión en la misma
     transacción, así que las operaciones del mismo entrenador quedan en fila.
  3. La base tiene `UNIQUE (owner_id, location, slot)`, `CHECK (slot >= 1)` y
     `CHECK (location <> 'TEAM' OR slot <= 6)` (migración `V2`). Aunque la aplicación fallara, el
     equipo no puede tener un séptimo miembro.

  El tamaño del equipo es fijo (`StorageCapacity.TEAM_SIZE = 6`): la aplicación no arranca si
  `trainer.storage.team-capacity` tiene otro valor. El tamaño del baúl sí se configura.

  La primera versión usaba solo bloqueo optimista. El test de 50 capturas simultáneas mostró que,
  con tanta contención, se rechazaban capturas válidas, y por eso se cambió al lock.
- **PokéAPI fuera de las transacciones**: se consulta antes de escribir, con caché Caffeine de 24 h y
  timeout de 3 s. Si falla, la operación se rechaza entera.
- **Contract-first** con openapi-generator: el contrato no puede divergir del código.
- **Bugs corregidos en la librería**, cada uno con su test:
  - `Item.category` era una lista y PokéAPI devuelve un objeto.
  - La caché guardaba también los errores: un 503 pasajero dejaba una especie "inexistente" por 24 h.
  - `EvolutionChain` no se podía pedir con el cliente tipado.

## Cómo correrlo

Requisitos: JDK 25, Docker y acceso a internet para PokéAPI (solo al correr la app; los tests
simulan PokéAPI).

```bash
docker compose up -d postgres
```

```bash
./mvnw -pl trainer-service -am spring-boot:run
```

Variables opcionales: `DB_HOST`, `DB_PORT`, `DB_NAME`, `DB_USER`, `DB_PASSWORD`, `POKEAPI_BASE_URI`.
Capacidades y caché en [`application.yml`](trainer-service/src/main/resources/application.yml)
(`trainer.storage.*`, `trainer.pokeapi.*`).

Recorrido manual de punta a punta (16 escenarios): [`quickstart.md`](specs/001-pokemon-storage/quickstart.md).

## Cómo testearlo

```bash
./mvnw verify
```

| Tipo | Sufijo | Qué usa |
|---|---|---|
| Unitarios (dominio, casos de uso, ArchUnit) | `*Test` | JUnit 5, AssertJ, repositorios en memoria |
| Integración | `*IT` | App completa, PostgreSQL con Testcontainers, PokéAPI con MockWebServer y JSON reales |

`./mvnw test` corre solo los unitarios (sin Docker). El build falla si la cobertura de cualquier
paquete del dominio baja del 90 % de líneas o ramas; el reporte queda en
`trainer-service/target/site/jacoco/`. Entre los IT está `ConcurrentCaptureIT`: 50 capturas
simultáneas → 36 creadas, 14 con 409, sin slots repetidos.

## Guía de mantenimiento

- **Una regla nueva sobre un ejemplar** (por ejemplo, no más de un objeto igual en el equipo):
  - Si depende solo de los rasgos, va como invariante en su record o en `PokemonTraits`; si depende
    de la posesión (dueño, ubicación), en `OwnedPokemon` (`domain/pokemon`).
  - Si depende de datos de especie, va en `CapturePolicy` (`application/pokemon`).
  - Si depende del almacenamiento, va en `SlotAllocator` (`domain/storage`).
  - El test va primero, en `test/domain` o `test/application`.
- **Un error nuevo**: una clase que extienda la categoría correcta (`Conflict`,
  `BusinessRuleViolation`…). El status y el `type` del Problem Details salen solos; agregarla a
  `DomainErrorsTest`.
- **Un endpoint nuevo**:
  1. Editar `openapi.yaml`.
  2. Compilar para regenerar la interfaz.
  3. Escribir el caso de uso en `application` y registrarlo en `ApplicationConfig`.
  4. Implementar el método en el controller (`api`) y escribir su `*ApiIT`.
- **Un dato nuevo de PokéAPI**: ampliar `SpeciesInfo` y mapearlo en `PokeApiSpeciesCatalog`;
  agregar el fixture JSON real en `src/test/resources/pokeapi/`.
- **Una columna nueva**: una migración `V3__…sql` en `db/migration` (nunca editar las ya
  aplicadas, `V1` y `V2`) y el mapeo en `PokemonPersistenceAdapter`.
- **Un campo nuevo en el request**: si es opcional, el valor por defecto se resuelve en el mapper
  (`PokemonApiMapper`), igual que `originalTrainerId`. Así el dominio siempre recibe un valor
  completo.

## Evolución futura

- **Autenticación**: hoy cualquiera opera sobre cualquier `trainerId`. Lo natural es un JWT cuyo
  `sub` sea el entrenador, con un filtro que compare contra la ruta.
- **Equipo degradado sin PokéAPI**: devolver los ejemplares con `species: null` en lugar de 503
  cuando la especie no está en caché (R10).
- **Varias cajas**: el baúl ya es una ubicación con slots; pasar a `BOX_1…BOX_n` con nombre propio es
  extender `Location` y el `CHECK` de la tabla.
- **Intercambios entre entrenadores**: una operación que mueva un ejemplar de dueño tomando los
  locks de ambos entrenadores en orden por id (para no generar deadlocks). El `originalTrainer` de
  la captura ya distingue al entrenador original del actual.
- **Caché distribuida**: con varias instancias, Redis detrás del mismo `CacheManager` que usa la
  librería.

## Especificación

El trabajo se hizo con Spec Kit; los artefactos están en
[`specs/001-pokemon-storage/`](specs/001-pokemon-storage/): spec, plan, research, data model,
contrato, quickstart y tareas.
