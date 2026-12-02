package com.betwarrior.trainer.domain.pokemon;

import java.util.Arrays;
import java.util.HashSet;
import java.util.List;
import java.util.Objects;

import com.betwarrior.trainer.domain.error.InvalidInput;

/** Entre 1 y 4 movimientos distintos (FR-008). Inmutable. */
public record MoveSet(List<MoveRef> moves) {

	public static final int MAX_MOVES = 4;

	public MoveSet {
		Objects.requireNonNull(moves, "moves");
		if (moves.isEmpty() || moves.size() > MAX_MOVES) {
			throw new InvalidInput("moves", "Un ejemplar conoce entre 1 y " + MAX_MOVES + " movimientos (vinieron " + moves.size() + ")");
		}
		var seen = new HashSet<String>();
		for (MoveRef move : moves) {
			if (!seen.add(move.name())) {
				throw new InvalidInput("moves", "El movimiento '" + move.name() + "' está repetido");
			}
		}
		moves = List.copyOf(moves);
	}

	public static MoveSet of(String... names) {
		return new MoveSet(Arrays.stream(names).map(MoveRef::new).toList());
	}

	public List<String> names() {
		return moves.stream().map(MoveRef::name).toList();
	}
}
