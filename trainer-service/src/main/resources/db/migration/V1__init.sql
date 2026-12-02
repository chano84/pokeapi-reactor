-- Esquema inicial. Ver specs/001-pokemon-storage/data-model.md §3.
-- Los CHECK replican las invariantes del dominio como red de seguridad (research R5).

CREATE TABLE trainer (
    id            uuid        PRIMARY KEY,
    name          varchar(50) NOT NULL,
    team_capacity smallint    NOT NULL DEFAULT 6  CHECK (team_capacity = 6),
    box_capacity  smallint    NOT NULL DEFAULT 30 CHECK (box_capacity >= 1),
    version       bigint      NOT NULL DEFAULT 0,
    created_at    timestamptz NOT NULL DEFAULT now()
);

CREATE TABLE owned_pokemon (
    id               uuid         PRIMARY KEY,
    owner_id         uuid         NOT NULL REFERENCES trainer (id),
    species_id       integer      NOT NULL,
    species_name     varchar(50)  NOT NULL,
    location         varchar(4)   NOT NULL CHECK (location IN ('TEAM', 'BOX')),
    slot             smallint     NOT NULL CHECK (slot >= 1),

    iv_hp            smallint     NOT NULL CHECK (iv_hp BETWEEN 0 AND 31),
    iv_attack        smallint     NOT NULL CHECK (iv_attack BETWEEN 0 AND 31),
    iv_defense       smallint     NOT NULL CHECK (iv_defense BETWEEN 0 AND 31),
    iv_sp_attack     smallint     NOT NULL CHECK (iv_sp_attack BETWEEN 0 AND 31),
    iv_sp_defense    smallint     NOT NULL CHECK (iv_sp_defense BETWEEN 0 AND 31),
    iv_speed         smallint     NOT NULL CHECK (iv_speed BETWEEN 0 AND 31),

    ev_hp            smallint     NOT NULL CHECK (ev_hp BETWEEN 0 AND 252),
    ev_attack        smallint     NOT NULL CHECK (ev_attack BETWEEN 0 AND 252),
    ev_defense       smallint     NOT NULL CHECK (ev_defense BETWEEN 0 AND 252),
    ev_sp_attack     smallint     NOT NULL CHECK (ev_sp_attack BETWEEN 0 AND 252),
    ev_sp_defense    smallint     NOT NULL CHECK (ev_sp_defense BETWEEN 0 AND 252),
    ev_speed         smallint     NOT NULL CHECK (ev_speed BETWEEN 0 AND 252),

    nature           varchar(10)  NOT NULL,
    ability_name     varchar(50)  NOT NULL,
    ability_slot     smallint     NOT NULL CHECK (ability_slot >= 1),
    ability_hidden   boolean      NOT NULL,
    gender           varchar(10)  NOT NULL CHECK (gender IN ('MALE', 'FEMALE', 'GENDERLESS')),
    shiny            boolean      NOT NULL,
    moves            text[]       NOT NULL CHECK (cardinality(moves) BETWEEN 1 AND 4),
    held_item        varchar(50),

    -- Sin FK: el entrenador original puede no existir en este sistema (intercambios futuros).
    original_trainer uuid         NOT NULL,
    pokeball         varchar(50)  NOT NULL,
    caught_at        timestamptz  NOT NULL,
    met_level        smallint     NOT NULL CHECK (met_level BETWEEN 1 AND 100),
    met_location     varchar(100) NOT NULL,

    created_at       timestamptz  NOT NULL DEFAULT now(),
    updated_at       timestamptz  NOT NULL DEFAULT now(),

    CONSTRAINT ev_total CHECK (
        ev_hp + ev_attack + ev_defense + ev_sp_attack + ev_sp_defense + ev_speed <= 510
    ),
    -- Dos ejemplares de un mismo entrenador no comparten ubicación y slot (FR-013).
    -- El índice de esta constraint también sirve para listar por (owner, location) ordenado por slot.
    CONSTRAINT uq_owner_location_slot UNIQUE (owner_id, location, slot)
);
