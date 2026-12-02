package com.betwarrior.trainer.api.mapper;

import java.net.URI;

import com.betwarrior.trainer.api.generated.model.BoxPage;
import com.betwarrior.trainer.api.generated.model.SpeciesSummary;
import com.betwarrior.trainer.api.generated.model.Stats;
import com.betwarrior.trainer.api.generated.model.TeamMember;
import com.betwarrior.trainer.application.storage.BoxView;
import com.betwarrior.trainer.application.storage.TeamMemberView;

/** Vistas de almacenamiento → DTOs del contrato. */
public final class StorageApiMapper {

	private StorageApiMapper() {
	}

	public static TeamMember toDto(TeamMemberView view) {
		var species = view.species();
		var stats = species.baseStats().values();
		var summary = new SpeciesSummary(
				species.ref().id(),
				species.ref().name(),
				species.types(),
				new Stats(stats.hp(), stats.attack(), stats.defense(), stats.specialAttack(), stats.specialDefense(),
						stats.speed()),
				view.sprite() == null ? null : URI.create(view.sprite()));
		return new TeamMember(PokemonApiMapper.toDetail(view.pokemon()), summary);
	}

	public static BoxPage toDto(BoxView view) {
		return new BoxPage(
				view.items().stream().map(PokemonApiMapper::toDetail).toList(),
				view.page(),
				view.size(),
				Math.toIntExact(view.totalItems()),
				view.capacity());
	}
}
