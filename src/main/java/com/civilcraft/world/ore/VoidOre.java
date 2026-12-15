package com.civilcraft.world.ore;

/**
 * The elements the voids held, as ore. Each one is a table row: what it looks like to a client, how hard it is to cut, how deep
 * it sits, how many veins a chunk gets and how its share falls as fidelity rises. Everything an owner may want to tune is here.
 *
 * <p>In the game each ore is a block of its own with its own face ({@link VoidOreBlocks}). The {@code skin} is the vanilla
 * block it falls back to when it has none, which is the case in tests. Which blocks are really ore is also remembered in
 * the chunk, see {@link OreMarks}.
 *
 * <p>Fidelity rule: at or under {@code fullBelow} a chunk gets its full {@code veins}. From there the share falls in a straight
 * line to {@code nearShare} at {@code goneAbove} and stays there for anything more faithful.
 */
public enum VoidOre {
	KERRITE("kerrite", "Kerrite", "minecraft:calcite", 0, -8, 112, 7, 6, 80, 100, 0.25, 1, 3, 12, 6,
		"A soft pale metal. Nearly every void held some, so it turns up even near the Capitol."),
	SULPHINE("sulphine", "Sulphine", "minecraft:ochre_froglight", 0, -32, 56, 3, 5, 80, 98, 0.12, 2, 4, 14, 8,
		"A yellow chemical that burns clean and long. It fuels the Laser Drill."),
	VANTITE("vantite", "Vantite", "minecraft:gilded_blackstone", 1, -48, 40, 3, 4, 66, 92, 0, 1, 2, 24, 6,
		"A dense dark metal that holds a cut edge."),
	ORREL("orrel", "Orrel", "minecraft:oxidized_copper", 1, -32, 56, 4, 5, 66, 90, 0, 1, 2, 22, 6,
		"A green rock that rings when struck."),
	LUMENITE("lumenite", "Lumenite", "minecraft:sea_lantern", 2, -64, 16, 3, 4, 52, 78, 0, 1, 3, 40, 5,
		"A blue mineral that gives off its own light."),
	MARROWSTONE("marrowstone", "Marrowstone", "minecraft:bone_block", 2, -64, 32, 3, 4, 48, 74, 0, 1, 2, 40, 5,
		"A pale rock with red veins. It is lighter than it looks."),
	QUARKITE("quarkite", "Quarkite", "minecraft:crying_obsidian", 3, -64, -8, 2, 3, 14, 30, 0, 1, 1, 90, 4,
		"A solid of the smallest particles. It only holds together deep in the copies."),
	NULLIUM("nullium", "Nullium", "minecraft:amethyst_block", 3, -64, -32, 1.5, 3, 4, 12, 0, 1, 1, 140, 3,
		"What a void held when it held almost nothing. Only the deepest copies still have it.");

	public final String id;
	public final String displayName;
	/** The vanilla block a client sees. */
	public final String skin;
	/** The tool tier needed by hand: 0 any pickaxe, 1 stone, 2 iron, 3 diamond. */
	public final int tier;
	public final int minY;
	public final int maxY;
	/** Veins a chunk gets at full share. A fraction is a chance of one more. */
	public final double veins;
	/** Blocks a vein tries to fill. */
	public final int size;
	public final double fullBelow;
	public final double goneAbove;
	public final double nearShare;
	public final int dropMin;
	public final int dropMax;
	/** Mining experience for one block cut by hand. */
	public final int xp;
	/** Raw pieces it takes to make one pure one. */
	public final int refineCost;
	public final String blurb;

	VoidOre(String id, String name, String skin, int tier, int minY, int maxY, double veins, int size, double fullBelow, double goneAbove,
		double nearShare, int dropMin, int dropMax, int xp, int refineCost, String blurb) {
		this.id = id;
		this.displayName = name;
		this.skin = skin;
		this.tier = tier;
		this.minY = minY;
		this.maxY = maxY;
		this.veins = veins;
		this.size = size;
		this.fullBelow = fullBelow;
		this.goneAbove = goneAbove;
		this.nearShare = nearShare;
		this.dropMin = dropMin;
		this.dropMax = dropMax;
		this.xp = xp;
		this.refineCost = refineCost;
		this.blurb = blurb;
	}

	public String rawId() {
		return "raw_" + id;
	}

	public String pureId() {
		return "pure_" + id;
	}
}
