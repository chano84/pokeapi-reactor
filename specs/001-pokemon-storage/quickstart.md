# Quickstart: validar el Baúl de Pokémon y Equipo Activo

Guía para comprobar de punta a punta que la feature funciona. Payloads completos en
[contracts/openapi.yaml](./contracts/openapi.yaml); reglas en [data-model.md](./data-model.md).

## Prerrequisitos

- JDK 25 o superior
- Docker (PostgreSQL local y Testcontainers)
- Acceso a internet para PokéAPI (solo para la ejecución manual; los tests usan MockWebServer)

## Levantar

```bash
docker compose up -d postgres
```

```bash
./mvnw -pl trainer-service -am spring-boot:run
```

La documentación interactiva queda en `http://localhost:8080/swagger-ui.html`.

## Tests automáticos

```bash
./mvnw verify
```

Esperado: build en verde con tests unitarios de dominio, integración (Testcontainers y
MockWebServer), ArchUnit y reporte JaCoCo en `trainer-service/target/site/jacoco/`.

## Escenarios manuales

Variables usadas abajo: `T` = id de entrenador, `P` = id de ejemplar.

| # | Paso | Esperado | Cubre |
|---|---|---|---|
| 1 | `POST /trainers` `{"name":"Ash"}` | 201, `Location` y `id` → guardar como `T` | FR-026 |
| 2 | `POST /trainers/T/pokemon` con un Pikachu válido (ejemplo en el contrato) | 201, `placement = {TEAM, 1}` → guardar `P` | US1, FR-014 |
| 3 | `GET /trainers/T/pokemon/P` | 200, mismos valores enviados más `placement` | US2 |
| 4 | Repetir el paso 2 cinco veces más y una sexta | La séptima captura queda con `placement.location = BOX` | US1-2 |
| 5 | `GET /trainers/T/team` | 200, 6 elementos ordenados por slot, cada uno con `species.types` y `baseStats` | US3, FR-018 |
| 6 | `GET /trainers/T/box?page=0&size=10` | 200, 1 elemento, `totalItems = 1`, `capacity = 30` | US3, FR-019 |
| 7 | `POST /trainers/T/pokemon/{id del baúl}/transfer` `{"destination":"TEAM"}` | 409 `storage-full` | US4-2 |
| 8 | `POST /trainers/T/pokemon/P/transfer` `{"destination":"BOX"}` y repetir el paso 7 | El primero devuelve 200 `{BOX, 2}`; el segundo 200 `{TEAM, 1}` | US4-1 |
| 9 | Capturar con `effortValues.hp = 253`, o EVs que sumen 511, o `individualValues.speed = 32` | 400 indicando el campo | US1-4 |
| 10 | Capturar un Pikachu con `ability = "levitate"` | 422 `ability-not-allowed` | US1-5 |
| 11 | Capturar un Magnemite con `gender = "MALE"` | 422 `gender-not-allowed` | Edge case |
| 12 | `GET /trainers/T/pokemon/{uuid aleatorio}` | 404 | US2-2 |
| 13 | Capturar un Magikarp con `ability = "swift-swim"` en el equipo y `POST …/evolution` `{"targetSpecies":"gyarados"}` | 200, mismo `id`, mismo `slot`, `ability.name = "intimidate"`, genética intacta | US5-1, US5-3 |
| 14 | Capturar un Bulbasaur y evolucionarlo a `venusaur` | 422 `invalid-evolution` | US5-2 |
| 15 | Evolucionar un Eevee a `vaporeon` y otro a `umbreon` | 200 en ambos (línea ramificada) | US5-1 |
| 16 | Evolucionar un ejemplar que está en el baúl | 409 `not-in-active-team` | US5-4 |

## Concurrencia (SC-002)

Cubierta por un test de integración que lanza 50 capturas simultáneas para un mismo entrenador
con capacidad 6 + 30 y verifica: 36 creadas, 14 rechazadas con 409, ningún slot duplicado.
