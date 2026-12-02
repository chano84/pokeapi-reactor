package com.betwarrior.trainer.infrastructure.config;

import java.time.Clock;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import com.betwarrior.trainer.application.port.TrainerQueries;
import com.betwarrior.trainer.application.pokemon.CapturePokemon;
import com.betwarrior.trainer.application.pokemon.EvolvePokemon;
import com.betwarrior.trainer.application.pokemon.GetPokemonDetail;
import com.betwarrior.trainer.application.port.PokemonRepository;
import com.betwarrior.trainer.application.port.TrainerRepository;
import com.betwarrior.trainer.application.port.Transactions;
import com.betwarrior.trainer.domain.species.SpeciesCatalog;
import com.betwarrior.trainer.application.storage.GetActiveTeam;
import com.betwarrior.trainer.application.storage.GetBox;
import com.betwarrior.trainer.application.storage.TransferPokemon;
import com.betwarrior.trainer.application.trainer.CreateTrainer;
import com.betwarrior.trainer.application.trainer.GetTrainer;
import com.betwarrior.trainer.domain.trainer.StorageCapacity;

/**
 * Cableado de los casos de uso. Las clases de application no llevan anotaciones de Spring
 * (verificado por ArchUnit); se instancian acá.
 */
@Configuration(proxyBeanMethods = false)
public class ApplicationConfig {

	@Bean
	StorageCapacity defaultStorageCapacity(TrainerProperties properties) {
		return new StorageCapacity(properties.storage().teamCapacity(), properties.storage().boxCapacity());
	}

	@Bean
	CreateTrainer createTrainer(TrainerRepository trainers, StorageCapacity defaultStorageCapacity) {
		return new CreateTrainer(trainers, defaultStorageCapacity);
	}

	@Bean
	GetTrainer getTrainer(TrainerRepository trainers, TrainerQueries queries) {
		return new GetTrainer(trainers, queries);
	}

	@Bean
	CapturePokemon capturePokemon(TrainerRepository trainers, PokemonRepository pokemons, SpeciesCatalog catalog,
			Transactions transactions, Clock clock) {
		return new CapturePokemon(trainers, pokemons, catalog, transactions, clock);
	}

	@Bean
	GetPokemonDetail getPokemonDetail(PokemonRepository pokemons) {
		return new GetPokemonDetail(pokemons);
	}

	@Bean
	GetActiveTeam getActiveTeam(TrainerRepository trainers, PokemonRepository pokemons, SpeciesCatalog catalog) {
		return new GetActiveTeam(trainers, pokemons, catalog);
	}

	@Bean
	GetBox getBox(TrainerRepository trainers, PokemonRepository pokemons) {
		return new GetBox(trainers, pokemons);
	}

	@Bean
	TransferPokemon transferPokemon(TrainerRepository trainers, PokemonRepository pokemons, Transactions transactions) {
		return new TransferPokemon(trainers, pokemons, transactions);
	}

	@Bean
	EvolvePokemon evolvePokemon(TrainerRepository trainers, PokemonRepository pokemons, SpeciesCatalog catalog,
			Transactions transactions) {
		return new EvolvePokemon(trainers, pokemons, catalog, transactions);
	}
}
