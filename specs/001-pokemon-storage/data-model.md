# Data Model: Baúl de Pokémon y Equipo Activo

**Feature**: [spec.md](./spec.md) · **Decisiones**: [research.md](./research.md)

## 1. Modelo de dominio

```text
Trainer  (aggregate root)                OwnedPokemon  (aggregate root)
├─ TrainerId id                          ├─ PokemonId id            (inmutable, FR-001)
├─ TrainerName name                      ├─ TrainerId owner         (dueño actual, FR-010)
├─ StorageCapacity capacity              ├─ PokemonTraits traits    (qué es el ejemplar)
│   ├─ team = 6                          │   ├─ SpeciesRef species      (cambia al evolucionar)
│   └─ box  = 30 (configurable)          │   ├─ IndividualValues individualValues  (inmutable, FR-024)
└─ long version                          │   ├─ EffortValues effortValues          (inmutable, FR-024)
                                         │   ├─ Nature nature           (inmutable, FR-024)
                                         │   ├─ AbilityRef ability      (cambia al evolucionar)
                                         │   ├─ Gender gender
                                         │   ├─ boolean shiny
                                         │   ├─ MoveSet moves
                                         │   └─ Optional<ItemRef> heldItem
                                         ├─ Placement placement     (cambia al trasladar)
                                         └─ CaptureInfo capture     (inmutable, FR-007)
```

`OwnedPokemon` referencia a `Trainer` por id, no por objeto: son agregados distintos (R4).

### Value objects (`record`, validan en el constructor)

| Tipo | Campos | Invariantes | FR |
|---|---|---|---|
| `TrainerId`, `PokemonId` | `UUID value` | no nulo | FR-001 |
| `TrainerName` | `String value` | 1–50 caracteres, sin espacios al inicio ni al final | FR-026 |
| `StorageCapacity` | `int team, int box` | `team` = 6, `box` ≥ 1 | FR-011, FR-012 |
| `StatValues` | `hp, attack, defense, specialAttack, specialDefense, speed` | ninguna: solo la forma común (`get(Stat)`, `total()`) | — |
| `IndividualValues` | `StatValues values` | cada uno en 0–31 | FR-002 |
| `EffortValues` | `StatValues values` | cada uno en 0–252; suma ≤ 510 | FR-003 |
| `SpeciesRef` | `int id, String name` | `name` normalizado en minúsculas | — |
| `AbilityRef` | `String name, int slot, boolean hidden` | `slot` ≥ 1 | FR-005 |
| `MoveRef` | `String name` | normalizado | — |
| `MoveSet` | `List<MoveRef> moves` | 1–4 elementos, sin repetidos, lista inmutable | FR-008 |
| `ItemRef` | `String name` | normalizado | FR-009 |
| `CaptureInfo` | `TrainerId originalTrainer, ItemRef pokeball, Instant caughtAt, int metLevel, String metLocation` | `originalTrainer` siempre presente (si el request lo omite, es quien captura; no se valida que exista); `metLevel` en 1–100; `caughtAt` no futuro (se valida con un `Clock` inyectado) | FR-007, FR-010 |
| `Placement` | `Location location, int slot` | `slot` ≥ 1 (el tope depende de `StorageCapacity`) | FR-013 |

### Enums

- `Stat`: `HP, ATTACK, DEFENSE, SPECIAL_ATTACK, SPECIAL_DEFENSE, SPEED`.
- `Nature`: las 25, cada una con `increased` y `decreased` (`null` en las 5 neutras: Hardy, Docile,
  Serious, Bashful, Quirky). Expone `modifierFor(Stat)` → 1.1 / 0.9 / 1.0. (FR-004)
- `Gender`: `MALE, FEMALE, GENDERLESS`. (FR-006)
- `Location`: `TEAM, BOX`.

### Validaciones contra la especie (necesitan `SpeciesInfo`, las hace `CapturePolicy`)

| Regla | Fuente | Error |
|---|---|---|
| La especie existe | `pokemon/{name}` | `SpeciesNotFound` |
| La habilidad está entre las de la especie | `pokemon.abilities[].ability.name` | `AbilityNotAllowed` |
| Cada movimiento es aprendible | `pokemon.moves[].move.name` | `MoveNotLearnable` |
| El género es coherente con `gender_rate`: -1 ⇒ `GENDERLESS`; 0 ⇒ `MALE`; 8 ⇒ `FEMALE`; 1–7 ⇒ `MALE` o `FEMALE` | `pokemon-species.gender_rate` | `GenderNotAllowed` |
| El objeto equipado existe | `item/{name}` | `UnknownItem` |
| La Pokéball es un objeto de categoría `standard-balls`, `special-balls` o `apricorn-balls` | `item/{name}.category` | `InvalidPokeball` |

### Errores de dominio (jerarquía `sealed`)

```text
sealed interface DomainError
├─ InvalidInput          (value objects: IV, EV, movimientos, nivel, fecha)       → 400
├─ TrainerNotFound, PokemonNotFound                                               → 404
├─ StorageFull(location), AlreadyInLocation, NotInActiveTeam, ConcurrentUpdate    → 409
├─ SpeciesNotFound, AbilityNotAllowed, MoveNotLearnable, GenderNotAllowed,
│  UnknownItem, InvalidPokeball, InvalidEvolution                                 → 422
└─ CatalogUnavailable                                                             → 503
```

## 2. Transiciones de estado

```text
                capturar (hay lugar en el equipo)
     (nuevo) ──────────────────────────────────────▶ TEAM[slot]
        │                                             │   ▲
        │ capturar (equipo lleno, hay lugar en baúl)  │   │ transfer → TEAM
        ▼                                transfer → BOX   │ (equipo con lugar)
     BOX[slot] ◀──────────────────────────────────────┘   │
        └─────────────────────────────────────────────────┘

     TEAM[slot] ── evolve(target) ──▶ TEAM[mismo slot]  (cambian especie y habilidad)
```

- Capturar con equipo y baúl llenos → `StorageFull`, no se crea el ejemplar.
- `transfer` al lugar donde ya está → `AlreadyInLocation`.
- `evolve` estando en `BOX` → `NotInActiveTeam`.
- El slot asignado es siempre el **menor slot libre** del destino.

## 3. Esquema relacional (PostgreSQL)

```sql
CREATE TABLE trainer (
    id            uuid        PRIMARY KEY,
    name          varchar(50) NOT NULL,
    team_capacity smallint    NOT NULL DEFAULT 6  CHECK (team_capacity = 6),
    box_capacity  smallint    NOT NULL DEFAULT 30 CHECK (box_capacity >= 1),
    version       bigint      NOT NULL DEFAULT 0,
    created_at    timestamptz NOT NULL DEFAULT now()
);

CREATE TABLE owned_pokemon (
    id                 uuid        PRIMARY KEY,
    owner_id           uuid        NOT NULL REFERENCES trainer(id),
    species_id         integer     NOT NULL,
    species_name       varchar(50) NOT NULL,
    location           varchar(4)  NOT NULL CHECK (location IN ('TEAM', 'BOX')),
    slot               smallint    NOT NULL CHECK (slot >= 1),
    iv_hp smallint NOT NULL CHECK (iv_hp BETWEEN 0 AND 31),
    -- … iv_attack, iv_defense, iv_sp_attack, iv_sp_defense, iv_speed (mismo CHECK)
    ev_hp smallint NOT NULL CHECK (ev_hp BETWEEN 0 AND 252),
    -- … ev_attack, ev_defense, ev_sp_attack, ev_sp_defense, ev_speed (mismo CHECK)
    nature             varchar(10) NOT NULL,
    ability_name       varchar(50) NOT NULL,
    ability_slot       smallint    NOT NULL,
    ability_hidden     boolean     NOT NULL,
    gender             varchar(10) NOT NULL CHECK (gender IN ('MALE', 'FEMALE', 'GENDERLESS')),
    shiny              boolean     NOT NULL,
    moves              text[]      NOT NULL CHECK (cardinality(moves) BETWEEN 1 AND 4),
    held_item          varchar(50),
    original_trainer   uuid        NOT NULL,
    pokeball           varchar(50) NOT NULL,
    caught_at          timestamptz NOT NULL,
    met_level          smallint    NOT NULL CHECK (met_level BETWEEN 1 AND 100),
    met_location       varchar(100) NOT NULL,
    created_at         timestamptz NOT NULL DEFAULT now(),
    updated_at         timestamptz NOT NULL DEFAULT now(),
    CONSTRAINT ev_total CHECK (ev_hp + ev_attack + ev_defense + ev_sp_attack + ev_sp_defense + ev_speed <= 510),
    CONSTRAINT uq_owner_location_slot UNIQUE (owner_id, location, slot)
);

CREATE INDEX ix_owned_pokemon_owner_location ON owned_pokemon (owner_id, location, slot);

-- V2__team_slot_range.sql
ALTER TABLE owned_pokemon ADD CONSTRAINT team_slot_range CHECK (location <> 'TEAM' OR slot <= 6);
```

Notas:
- `original_trainer` **no** tiene FK: el entrenador original puede no existir en este sistema
  (por ejemplo, un futuro intercambio).
- Tope superior del slot:
  - Equipo: 6 es un valor fijo, así que la base también lo garantiza con `team_slot_range` (`V2`).
    Un intento de ocupar el slot 7 del equipo se rechaza aunque la aplicación fallara.
  - Baúl: depende de `box_capacity` del entrenador, así que se valida en la aplicación
    (`SlotAllocator`). Un `CHECK` no puede leer otra tabla con una subconsulta en PostgreSQL.
  - En ambos casos la base garantiza que no haya slots repetidos (`uq_owner_location_slot`).
- Mover un ejemplar es un único `UPDATE` de `location` y `slot` (más el incremento de
  `trainer.version`) en la misma transacción.

## 4. Vista compuesta del equipo (lectura)

`TeamMemberView` = `OwnedPokemon` + `SpeciesInfo`:

| De `OwnedPokemon` | De `SpeciesInfo` (PokéAPI, cacheado) |
|---|---|
| id, slot, y de sus `PokemonTraits`: especie, IVs, EVs, naturaleza, habilidad, género, shiny, movimientos, objeto; captura | nombre, tipos, stats base, sprite (normal o shiny según `shiny`) |
