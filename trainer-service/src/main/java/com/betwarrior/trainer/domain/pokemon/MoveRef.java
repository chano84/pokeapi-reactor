package com.betwarrior.trainer.domain.pokemon;

public record MoveRef(String name) {

	public MoveRef {
		name = ResourceNames.normalize("moves", name);
	}
}
