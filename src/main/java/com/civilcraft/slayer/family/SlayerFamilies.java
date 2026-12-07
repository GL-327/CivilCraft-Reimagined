package com.civilcraft.slayer.family;

/** Every slayer family, in the order the altar lists them. A new family is one new file plus one line here. */
public final class SlayerFamilies {
	private SlayerFamilies() {
	}

	public static void registerAll() {
		ZombieSlayer.register();
		SpiderSlayer.register();
		SkeletonSlayer.register();
		SlimeSlayer.register();
		EndermanSlayer.register();
		PiglinSlayer.register();
		WardenSlayer.register();
	}
}
