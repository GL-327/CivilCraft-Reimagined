package com.civilcraft.world.tunnel.run;

/** Where a run is. The team waits for the copy to be built, walks to origin, fights the keeper, then chooses at the open tunnel. */
enum Phase {
	BUILDING,
	EXPLORING,
	KEEPER,
	OPEN,
	ENDED;

	/** An admin skip jumps from exploring straight to open. A run can end from anywhere, and nothing follows the end. */
	boolean canGo(Phase to) {
		if (this == ENDED) {
			return false;
		}
		return switch (to) {
			case BUILDING -> this == OPEN;
			case EXPLORING -> this == BUILDING;
			case KEEPER -> this == EXPLORING;
			case OPEN -> this == EXPLORING || this == KEEPER;
			case ENDED -> true;
		};
	}
}
