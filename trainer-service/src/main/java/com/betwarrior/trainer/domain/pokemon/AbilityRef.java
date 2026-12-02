package com.betwarrior.trainer.domain.pokemon;

import com.betwarrior.trainer.domain.error.InvalidInput;

/**
 * Habilidad con su posición en la especie. Guardar el slot permite elegir la habilidad equivalente
 * al evolucionar (Magikarp swift-swim slot 1 → Gyarados intimidate slot 1), research R8.
 */
public record AbilityRef(String name, int slot, boolean hidden) {

	public AbilityRef {
		name = ResourceNames.normalize("ability", name);
		if (slot < 1) {
			throw new InvalidInput("ability", "Slot de habilidad inválido: " + slot);
		}
	}
}
