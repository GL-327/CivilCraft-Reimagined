package com.civilcraft.slayer;

import com.civilcraft.assistant.Assistant;
import com.civilcraft.core.gui.Confirm;
import com.civilcraft.core.gui.Icon;
import com.civilcraft.core.gui.Layout;
import com.civilcraft.core.gui.Menu;
import com.civilcraft.core.text.Txt;
import com.civilcraft.vfx.Sfx;
import com.civilcraft.mobs.Family;
import com.civilcraft.slayer.understudy.Understudy;
import com.civilcraft.world.station.Station;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.item.Items;
import org.jspecify.annotations.Nullable;

/** The altar's chest menu: pick a family, then a tier, see the price, the requirements and the drops. */
final class AltarMenu extends Menu {
	private static final int MAX_FAMILIES = 7;
	/** Below the families, in the middle of its own row. */
	private static final int UNDERSTUDY_SLOT = 31;

	private final Station station;
	private final @Nullable SlayerFamily family;

	AltarMenu(ServerPlayer player, Station station) {
		this(player, station, null);
	}

	private AltarMenu(ServerPlayer player, Station station, @Nullable SlayerFamily family) {
		super(player, family == null ? "&5Slayer Altar" : "&5" + family.boss(), family == null ? Layout.height(Math.min(Slayers.families().size(), MAX_FAMILIES)) + 1 : Layout.height(family.tiers().size()));
		this.station = station;
		this.family = family;
		autoRefresh(20);
	}

	@Override
	protected void draw() {
		Quest quest = Slayers.quest(player);
		if (family != null) {
			drawFamily(family);
		} else if (quest != null) {
			drawQuest(quest);
		} else {
			drawFamilies();
		}
		if (family == null) {
			set(UNDERSTUDY_SLOT, Understudy.icon(player), () -> Understudy.ask(player));
		}
	}

	private void drawFamilies() {
		List<SlayerFamily> families = new ArrayList<>(Slayers.families());
		int[] slots = Layout.grid(1, Math.min(families.size(), MAX_FAMILIES));
		for (int i = 0; i < slots.length; i++) {
			SlayerFamily each = families.get(i);
			int level = Slayers.level(player, each.mobs());
			List<String> lore = new ArrayList<>();
			lore.add("&7Boss: &f" + each.boss() + " &8| &7Specimen " + each.designation());
			lore.add("&7Your level: &d" + (level == 0 ? "none yet" : Txt.roman(level)));
			lore.add("");
			lore.add("&eClick to choose a tier");
			set(slots[i], Icon.of(each.icon()).name("&d" + each.name() + " Slayer").lore(lore),
				() -> new AltarMenu(player, station, each).open());
		}
	}

	private void drawFamily(SlayerFamily chosen) {
		int level = Slayers.level(player, chosen.mobs());
		long xp = Slayers.xp(player.getUUID(), chosen.mobs());
		List<String> info = new ArrayList<>();
		info.add("&7Boss: &f" + chosen.boss() + " &8| &7Specimen " + chosen.designation());
		info.add("&7Level: &d" + (level == 0 ? "none yet" : Txt.roman(level)));
		info.add("&7XP: &f" + Txt.num(xp) + (Levels.toNext(xp) > 0 ? " &7(" + Txt.num(Levels.toNext(xp)) + " to next)" : ""));
		set(4, Icon.of(chosen.icon()).name("&d" + chosen.name() + " Slayer").lore(info));
		int[] slots = Layout.grid(1, chosen.tiers().size());
		int at = 0;
		for (SlayerTier tier : chosen.tiers()) {
			int slot = slots[at++];
			List<String> lore = new ArrayList<>(SlayerText.tierLines(tier));
			String denial = chosen.denial(tier.number(), Slayers.combatLevel(player), id -> Slayers.level(player.getUUID(), mobsOf(id)));
			lore.add("");
			lore.add(denial == null ? "&aYou can hunt this boss" : "&c" + denial);
			lore.add("");
			lore.add("&7Drops:");
			lore.addAll(SlayerText.dropLines(tier.loot()));
			Icon icon = Icon.of(tier.number() == 1 ? chosen.icon() : Items.NETHER_STAR).name("&d" + chosen.boss() + " &7- Tier " + Txt.roman(tier.number())).lore(lore);
			set(slot, denial == null ? icon.glint() : icon, () -> {
				if (denial == null) {
					confirm(chosen, tier);
				} else {
					Txt.send(player, "&c" + denial);
				}
			});
		}
	}

	private void drawQuest(Quest quest) {
		SlayerFamily active = Slayers.family(quest.family);
		List<String> lore = new ArrayList<>();
		lore.add(SlayerText.bar(quest.progress(), 20));
		lore.add("&7Charge: &f" + Txt.num(Math.floor(quest.charge)) + "&7/&f" + Txt.num(quest.needed));
		lore.add("");
		lore.add(quest.fighting ? "&cThe boss is up" : quest.isFull() ? "&aFully charged: the ritual begins on open ground" : "&7Kill " + (active == null ? "" : active.name().toLowerCase()) + " mobs to charge it");
		set(13, Icon.of(active == null ? Items.PAPER : active.icon()).name("&dYour quest: " + (active == null ? quest.family : active.boss())).lore(lore));
		if (!quest.fighting) {
			set(22, Icon.of(Items.BARRIER).name("&cAbandon the quest").lore("&7The fee is not refunded."), () ->
				Confirm.ask(player, "&8Abandon the quest?", Icon.of(Items.BARRIER).name("&cAbandon").lore("&7No refund."), () -> {
					Quests.abandon(player);
					new AltarMenu(player, station).open();
				}));
		}
	}

	private void confirm(SlayerFamily chosen, SlayerTier tier) {
		Icon summary = Icon.of(chosen.icon()).name("&d" + chosen.boss() + " &7- Tier " + Txt.roman(tier.number()))
			.lore("&7Fee: &e" + Txt.num(Quests.fee(tier)) + " coins", "&7Charge: &f" + Txt.num(tier.kills()) + " kills");
		Confirm.ask(player, "&8Pay " + Txt.num(Quests.fee(tier)) + " coins?", summary, () -> begin(chosen, tier));
	}

	private void begin(SlayerFamily chosen, SlayerTier tier) {
		String error = Quests.start(player, chosen, tier);
		if (error != null) {
			Txt.send(player, "&c" + error);
			Sfx.play(player.level(), player.position(), SoundEvents.VILLAGER_NO, 1f, 1f);
			return;
		}
		player.closeContainer();
		SlayerAltar.flare(station, player, chosen);
		Assistant.say(player, "Contract's live. " + chosen.designation() + ", the one people call " + chosen.boss() + ". Charge the altar and it will come to you.");
	}

	private static Family mobsOf(String id) {
		SlayerFamily other = Slayers.family(id);
		return other == null ? Family.OTHER : other.mobs();
	}
}
