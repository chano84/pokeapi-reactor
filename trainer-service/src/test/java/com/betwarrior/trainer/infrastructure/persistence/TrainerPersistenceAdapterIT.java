package com.betwarrior.trainer.infrastructure.persistence;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;

import com.betwarrior.trainer.application.port.TrainerRepository;
import com.betwarrior.trainer.application.port.Transactions;
import com.betwarrior.trainer.domain.error.ConcurrentUpdate;
import com.betwarrior.trainer.domain.trainer.StorageCapacity;
import com.betwarrior.trainer.domain.trainer.Trainer;
import com.betwarrior.trainer.domain.trainer.TrainerId;
import com.betwarrior.trainer.domain.trainer.TrainerName;
import com.betwarrior.trainer.support.PostgresTestBase;

import reactor.test.StepVerifier;

class TrainerPersistenceAdapterIT extends PostgresTestBase {

	@Autowired
	TrainerRepository trainers;

	@Autowired
	Transactions transactions;

	@Test
	void insertsAndFindsTrainer() {
		var trainer = Trainer.register(new TrainerName("Brock"), StorageCapacity.withBox(30));

		StepVerifier.create(trainers.insert(trainer).then(trainers.findById(trainer.id())))
				.assertNext(found -> assertThat(found).isEqualTo(trainer))
				.verifyComplete();
	}

	@Test
	void findByIdIsEmptyWhenMissing() {
		StepVerifier.create(trainers.findById(TrainerId.random())).verifyComplete();
	}

	@Test
	void bumpVersionIncrementsWhenVersionMatches() {
		var trainer = trainers.insert(Trainer.register(new TrainerName("Brock"), StorageCapacity.withBox(30))).block();

		StepVerifier.create(trainers.bumpVersion(trainer))
				.assertNext(bumped -> assertThat(bumped.version()).isEqualTo(1))
				.verifyComplete();
	}

	@Test
	void bumpVersionFailsWithStaleVersion() {
		var trainer = trainers.insert(Trainer.register(new TrainerName("Brock"), StorageCapacity.withBox(30))).block();
		trainers.bumpVersion(trainer).block(); // otra operación ganó la carrera

		StepVerifier.create(trainers.bumpVersion(trainer))
				.expectError(ConcurrentUpdate.class)
				.verify();
	}

	@Test
	void lockForStorageReadsTheCurrentTrainer() {
		var trainer = trainers.insert(Trainer.register(new TrainerName("Misty"), StorageCapacity.withBox(20))).block();
		trainers.bumpVersion(trainer).block();

		StepVerifier.create(transactions.inTransaction(trainers.lockForStorage(trainer.id())))
				.assertNext(locked -> {
					assertThat(locked.name()).isEqualTo(trainer.name());
					assertThat(locked.capacity()).isEqualTo(StorageCapacity.withBox(20));
					assertThat(locked.version()).isEqualTo(1);
				})
				.verifyComplete();
	}

	@Test
	void lockForStorageIsEmptyForUnknownTrainer() {
		StepVerifier.create(transactions.inTransaction(trainers.lockForStorage(TrainerId.random())))
				.verifyComplete();
	}
}
