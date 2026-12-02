-- El equipo activo tiene 6 lugares (FR-011): la tabla lo impone como red de seguridad, igual que
-- el resto de las invariantes (research R5). V1 solo exigía slot >= 1.
-- El máximo del baúl depende de cada entrenador (trainer.box_capacity) y lo aplica el dominio.
ALTER TABLE owned_pokemon
    ADD CONSTRAINT team_slot_range CHECK (location <> 'TEAM' OR slot <= 6);
