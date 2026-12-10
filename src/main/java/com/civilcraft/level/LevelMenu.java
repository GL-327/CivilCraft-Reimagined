package com.civilcraft.level;

import com.civilcraft.core.gui.Icon;
import com.civilcraft.core.gui.Layout;
import com.civilcraft.core.gui.Menu;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;

/** {@code /level}: the file level and the points behind it. */
final class LevelMenu extends Menu {
	private LevelMenu(ServerPlayer player) {
		super(player, "&8File level", 3);
	}

	static void open(ServerPlayer player) {
		new LevelMenu(player).open();
	}

	@Override
	protected void draw() {
		LevelMath.Breakdown now = PlayerLevels.breakdown(player);
		set(4, Icon.of(Items.WRITTEN_BOOK).name(PlayerLevels.COLOUR + "&lFile level " + now.level()).lore(
			"&7Points &f" + now.total(),
			"&7Next level in &f" + now.toNext() + " &7points",
			"",
			"&7Every " + LevelMath.POINTS_PER_LEVEL + " points is a level.",
			"&7Mobs that spawn near you are",
			"&7matched to it, within what",
			"&7the ground allows."));
		int[] slots = Layout.row(1, 4);
		set(slots[0], source(Items.EXPERIENCE_BOTTLE, "Skills", now.skills(), LevelMath.PER_SKILL_LEVEL, "each skill level above 1"));
		set(slots[1], source(Items.BOOKSHELF, "Collections", now.collections(), LevelMath.PER_COLLECTION_TIER, "each collection tier"));
		set(slots[2], source(Items.BONE, "Bestiary", now.bestiary(), LevelMath.PER_BESTIARY_TIER, "each bestiary tier"));
		set(slots[3], source(Items.IRON_SWORD, "Slayer", now.slayer(), LevelMath.PER_SLAYER_LEVEL, "each slayer level"));
	}

	private static Icon source(Item item, String name, int points, int each, String what) {
		return Icon.of(item).name("&f" + name + "&7: " + PlayerLevels.COLOUR + points + " &7points")
			.lore("&7" + each + (each == 1 ? " point" : " points") + " for " + what);
	}
}
