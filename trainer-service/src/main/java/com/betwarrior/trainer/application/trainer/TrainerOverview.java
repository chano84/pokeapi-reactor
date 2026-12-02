package com.betwarrior.trainer.application.trainer;

import com.betwarrior.trainer.application.port.TrainerQueries.Occupancy;
import com.betwarrior.trainer.domain.trainer.Trainer;

/** Entrenador con la ocupación actual de su equipo y su baúl. */
public record TrainerOverview(Trainer trainer, Occupancy occupancy) {
}
