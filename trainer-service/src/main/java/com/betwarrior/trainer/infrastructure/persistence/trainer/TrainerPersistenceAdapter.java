package com.betwarrior.trainer.infrastructure.persistence.trainer;

import static org.springframework.data.relational.core.query.Criteria.where;
import static org.springframework.data.relational.core.query.Query.query;

import org.springframework.data.r2dbc.core.R2dbcEntityTemplate;
import org.springframework.r2dbc.core.DatabaseClient;
import org.springframework.stereotype.Component;

import com.betwarrior.trainer.application.port.TrainerRepository;
import com.betwarrior.trainer.domain.error.ConcurrentUpdate;
import com.betwarrior.trainer.domain.trainer.StorageCapacity;
import com.betwarrior.trainer.domain.trainer.Trainer;
import com.betwarrior.trainer.domain.trainer.TrainerId;
import com.betwarrior.trainer.domain.trainer.TrainerName;

import reactor.core.publisher.Mono;

@Component
class TrainerPersistenceAdapter implements TrainerRepository {

	private final R2dbcEntityTemplate template;
	private final DatabaseClient db;

	TrainerPersistenceAdapter(R2dbcEntityTemplate template, DatabaseClient db) {
		this.template = template;
		this.db = db;
	}

	@Override
	public Mono<Trainer> insert(Trainer trainer) {
		return template.insert(toRow(trainer)).map(TrainerPersistenceAdapter::toDomain);
	}

	@Override
	public Mono<Trainer> findById(TrainerId id) {
		return template.selectOne(query(where("id").is(id.value())), TrainerRow.class)
				.map(TrainerPersistenceAdapter::toDomain);
	}

	@Override
	public Mono<Trainer> lockForStorage(TrainerId id) {
		return db.sql("SELECT id, name, team_capacity, box_capacity, version FROM trainer WHERE id = :id FOR UPDATE")
				.bind("id", id.value())
				.map(row -> new Trainer(id,
						new TrainerName(row.get("name", String.class)),
						new StorageCapacity(row.get("team_capacity", Short.class), row.get("box_capacity", Short.class)),
						row.get("version", Long.class)))
				.one();
	}

	@Override
	public Mono<Trainer> bumpVersion(Trainer trainer) {
		return db.sql("UPDATE trainer SET version = version + 1 WHERE id = :id AND version = :version")
				.bind("id", trainer.id().value())
				.bind("version", trainer.version())
				.fetch().rowsUpdated()
				.flatMap(updated -> updated == 1
						? Mono.just(new Trainer(trainer.id(), trainer.name(), trainer.capacity(), trainer.version() + 1))
						: Mono.error(new ConcurrentUpdate(trainer.id().value())));
	}

	private static TrainerRow toRow(Trainer t) {
		return new TrainerRow(t.id().value(), t.name().value(),
				(short) t.capacity().team(), (short) t.capacity().box(), t.version());
	}

	private static Trainer toDomain(TrainerRow row) {
		return new Trainer(new TrainerId(row.id()), new TrainerName(row.name()),
				new StorageCapacity(row.teamCapacity(), row.boxCapacity()), row.version());
	}
}
