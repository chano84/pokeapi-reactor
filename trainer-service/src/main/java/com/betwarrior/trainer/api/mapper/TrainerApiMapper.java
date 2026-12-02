package com.betwarrior.trainer.api.mapper;

import com.betwarrior.trainer.api.generated.model.Occupancy;
import com.betwarrior.trainer.api.generated.model.Trainer;
import com.betwarrior.trainer.application.trainer.TrainerOverview;

/** Dominio → DTO generado desde el contrato. */
public final class TrainerApiMapper {

	private TrainerApiMapper() {
	}

	public static Trainer toDto(TrainerOverview overview) {
		var trainer = overview.trainer();
		var capacity = trainer.capacity();
		return new Trainer(
				trainer.id().value(),
				trainer.name().value(),
				new Occupancy(overview.occupancy().team(), capacity.team()),
				new Occupancy(overview.occupancy().box(), capacity.box()));
	}
}
