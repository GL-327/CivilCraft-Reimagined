package com.civilcraft.settlement.scan;

/**
 * One block as the scanner sees it.
 *
 * @param block the block id, used for variety and for job sites
 * @param floor an open block that can still be stood on (a carpet, a bed)
 */
public record Cell(Kind kind, String block, Feature feature, boolean floor) {
	public static final Cell AIR = new Cell(Kind.AIR, "minecraft:air", Feature.NONE, false);
	public static final Cell UNKNOWN = new Cell(Kind.UNKNOWN, "unknown", Feature.NONE, false);

	public static Cell solid(String block) {
		return new Cell(Kind.SOLID, block, Feature.NONE, false);
	}

	public static Cell of(Kind kind, String block) {
		return new Cell(kind, block, Feature.NONE, false);
	}

	public static Cell featured(Kind kind, String block, Feature feature) {
		return new Cell(kind, block, feature, kind == Kind.OPEN && feature != Feature.NONE);
	}

	/** Whether a player can walk into this block. */
	public boolean passable() {
		return kind == Kind.AIR || kind == Kind.OPEN || kind == Kind.PASSAGE;
	}

	/** Whether a player standing on top of this block is held up. */
	public boolean supports() {
		return kind == Kind.SOLID || kind == Kind.OPEN && floor;
	}
}
