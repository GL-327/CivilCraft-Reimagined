package com.civilcraft.slayer;

import com.civilcraft.core.gui.Icon;
import com.civilcraft.core.gui.Layout;
import com.civilcraft.core.gui.Menu;
import com.civilcraft.core.text.Txt;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.Items;

/** {@code /slayer}: your level in every family, your quest, and each boss with its drops. Quests start at an altar. */
final class SlayerMenu extends Menu {
	private static final int MAX_FAMILIES = 7;

	private SlayerMenu(ServerPlayer player) {
		super(player, "&5Slayers", Layout.rows(shown()) + 3);
		autoRefresh(20);
	}

	static void open(ServerPlayer player) {
		new SlayerMenu(player).open();
	}

	@Override
	protected void draw() {
		List<SlayerFamily> families = new ArrayList<>(Slayers.families());
		int[] slots = Layout.grid(1, shown());
		for (int i = 0; i < slots.length; i++) {
			set(slots[i], familyIcon(families.get(i)));
		}
		drawQuest((1 + Layout.rows(shown())) * 9 + 4);
	}

	private static int shown() {
		return Math.min(Slayers.families().size(), MAX_FAMILIES);
	}

	private Icon familyIcon(SlayerFamily family) {
		int level = Slayers.level(player, family.mobs());
		long xp = Slayers.xp(player.getUUID(), family.mobs());
		List<String> lore = new ArrayList<>();
		lore.add("&7Boss: &f" + family.boss() + " &8| &7Specimen " + family.designation());
		lore.add("&7Level: &d" + (level == 0 ? "none yet" : Txt.roman(level)) + " &7(" + Txt.num(xp) + " XP"
			+ (Levels.toNext(xp) > 0 ? ", " + Txt.num(Levels.toNext(xp)) + " to next" : "") + ")");
		for (SlayerTier tier : family.tiers()) {
			lore.add("");
			lore.add("&dTier " + Txt.roman(tier.number()) + " &7- " + tier.gear().label + ", " + Txt.compact(tier.boss().profile().maxHp()) + " HP, fee " + Txt.num(tier.fee()));
			lore.addAll(SlayerText.dropLines(tier.loot()));
		}
		return Icon.of(family.icon()).name("&d" + family.name() + " Slayer").lore(lore);
	}

	private void drawQuest(int slot) {
		Quest quest = Slayers.quest(player);
		SlayerFamily family = quest == null ? null : Slayers.family(quest.family);
		if (quest == null || family == null) {
			set(slot, Icon.of(Items.PAPER).name("&7No active quest").lore("&7Pay the fee at a Slayer Altar", "&7to start one."));
			return;
		}
		set(slot, Icon.of(family.icon()).name("&dYour quest: " + family.boss() + " &7(tier " + Txt.roman(quest.tier) + ")").lore(
			SlayerText.bar(quest.progress(), 20),
			"&7Charge: &f" + Txt.num(Math.floor(quest.charge)) + "&7/&f" + Txt.num(quest.needed),
			quest.fighting ? "&cThe boss is up" : quest.isFull() ? "&aFully charged" : "&7Kill " + family.name().toLowerCase() + " mobs to charge it"));
	}
}
