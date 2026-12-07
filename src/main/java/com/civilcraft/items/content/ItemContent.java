package com.civilcraft.items.content;

/** Every content table, in the order they register. Add a line here for each new theme file. */
public final class ItemContent {
	private ItemContent() {
	}

	public static void registerAll() {
		Materials.register();
		DropMaterials.register();
		Weapons.register();
		Tools.register();
		StarterGear.register();
		SlayerGear.register();
		SettlementItems.register();
		EconomyItems.register();
	}
}
