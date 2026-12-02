package com.betwarrior.trainer.infrastructure.persistence.trainer;

import java.util.UUID;

import org.springframework.data.annotation.Id;
import org.springframework.data.relational.core.mapping.Table;

/** Fila de la tabla {@code trainer}. Separada del agregado de dominio (research R5). */
@Table("trainer")
record TrainerRow(@Id UUID id, String name, short teamCapacity, short boxCapacity, long version) {
}
