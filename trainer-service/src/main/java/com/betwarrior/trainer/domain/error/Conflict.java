package com.betwarrior.trainer.domain.error;

/** El estado actual impide la operación. → 409 */
public sealed abstract class Conflict extends DomainError
		permits StorageFull, AlreadyInLocation, NotInActiveTeam, ConcurrentUpdate {

	protected Conflict(String message) {
		super(message);
	}
}
