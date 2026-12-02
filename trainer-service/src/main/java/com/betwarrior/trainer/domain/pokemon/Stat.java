package com.betwarrior.trainer.domain.pokemon;

/** Las seis estadísticas. {@link #fieldName()} es el nombre de la propiedad en el contrato JSON. */
public enum Stat {
	HP("hp"),
	ATTACK("attack"),
	DEFENSE("defense"),
	SPECIAL_ATTACK("specialAttack"),
	SPECIAL_DEFENSE("specialDefense"),
	SPEED("speed");

	private final String fieldName;

	Stat(String fieldName) {
		this.fieldName = fieldName;
	}

	public String fieldName() {
		return fieldName;
	}
}
