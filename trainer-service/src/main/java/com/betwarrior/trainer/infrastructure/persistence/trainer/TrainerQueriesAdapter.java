package com.betwarrior.trainer.infrastructure.persistence.trainer;

import org.springframework.r2dbc.core.DatabaseClient;
import org.springframework.stereotype.Component;

import com.betwarrior.trainer.application.port.TrainerQueries;
import com.betwarrior.trainer.domain.trainer.TrainerId;

import reactor.core.publisher.Mono;

@Component
class TrainerQueriesAdapter implements TrainerQueries {

	private final DatabaseClient db;

	TrainerQueriesAdapter(DatabaseClient db) {
		this.db = db;
	}

	@Override
	public Mono<Occupancy> occupancy(TrainerId trainerId) {
		return db.sql("""
				SELECT count(*) FILTER (WHERE location = 'TEAM') AS team,
				       count(*) FILTER (WHERE location = 'BOX')  AS box
				FROM owned_pokemon
				WHERE owner_id = :owner
				""")
				.bind("owner", trainerId.value())
				.map(row -> new Occupancy(
						row.get("team", Long.class).intValue(),
						row.get("box", Long.class).intValue()))
				.one();
	}
}
