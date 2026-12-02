package com.betwarrior.trainer.domain.pokemon;

import java.util.Locale;

import com.betwarrior.trainer.domain.error.InvalidInput;

/** Normaliza nombres de recursos de PokéAPI (especies, habilidades, movimientos, objetos): minúsculas, sin espacios. */
public final class ResourceNames {

	private ResourceNames() {
	}

	public static String normalize(String field, String raw) {
		String value = raw == null ? "" : raw.strip().toLowerCase(Locale.ROOT);
		if (value.isEmpty()) {
			throw new InvalidInput(field, "El campo " + field + " es obligatorio");
		}
		return value;
	}
}
