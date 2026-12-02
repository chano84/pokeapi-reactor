package com.betwarrior.trainer.domain.pokemon;

public record ItemRef(String name) {

	public ItemRef {
		name = ResourceNames.normalize("item", name);
	}
}
