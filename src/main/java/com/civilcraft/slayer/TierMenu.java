package com.civilcraft.slayer;

import com.civilcraft.assistant.Assistant;
import com.civilcraft.core.gui.Icon;
import com.civilcraft.core.gui.Layout;
import com.civilcraft.core.gui.Menu;
import com.civilcraft.core.text.Txt;
import com.civilcraft.vfx.Sfx;
import com.civilcraft.world.station.Station;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.item.Items;
import org.jspecify.annotations.Nullable;

/**
 * One specimen's contracts: every tier with its health, damage, fee, charge, pay, needs and drops. At an altar a tier
 * can be picked and signed, and the open contract dropped. Both take a second, deliberate click.
 */
final class TierMenu extends Menu {
	private static final int ROWS = 5;
	private static final int HEADER = 4;
	private static final int TIER_ROW = 1;
	private static final int ACTION = 31;
	private static final int LEFT = 30;
	private static final int RIGHT = 32;
	/** How long a first click on Drop stays armed, in ticks. */
	private static final int DROP_WINDOW = 100;

	private final @Nullable Station station;
	private final SlayerFamily family;
	private int selected;
	private boolean signing;
	private int dropArmedAt = -DROP_WINDOW - 1;
	private int lastClick = -SlayerMenu.CLICK_GAP;

	TierMenu(ServerPlayer player, @Nullable Station station, SlayerFamily family) {
		super(player, "&8" + family.name() + " bounty &7" + family.designation(), ROWS);
		this.station = station;
		this.family = family;
		autoRefresh(20);
	}

	@Override
	protected void draw() {
		Icon pane = Icon.of(SlayerText.pane(family)).name("&r");
		for (int column = 0; column < 9; column++) {
			set(column, pane);
			if (column > 0 && column < 8) {
				set(bottom(column), pane);
			}
		}
		set(HEADER, header());
		Quest quest = Slayers.quest(player);
		List<SlayerTier> tiers = family.tiers();
		int[] slots = Layout.row(TIER_ROW, tiers.size());
		for (int i = 0; i < slots.length; i++) {
			SlayerTier tier = tiers.get(i);
			set(slots[i], tierIcon(tier, quest), () -> click(() -> pick(tier)));
		}
		drawActions(quest);
	}

	private Icon header() {
		long xp = Slayers.xp(player.getUUID(), family.mobs());
		int level = Levels.forXp(xp);
		List<String> lore = new ArrayList<>();
		lore.add("&8Specimen " + family.designation());
		lore.add("&7Filed as &f" + family.boss());
		lore.add("");
		lore.addAll(SlayerText.levelLines(family, xp));
		lore.add("");
		lore.add("&7" + family.hint());
		lore.add("&7Kills further out charge it faster.");
		return Icon.of(family.icon()).name(SlayerText.colour(family) + family.name() + " &8" + (level == 0 ? "unranked" : Txt.roman(level)))
			.lore(lore).count(Math.max(1, level));
	}

	private Icon tierIcon(SlayerTier tier, @Nullable Quest quest) {
		String colour = SlayerText.colour(family);
		List<SlayerFamily.Condition> needs = Quests.conditions(player, family, tier.number());
		String denial = Quests.denial(player, family, tier.number());
		List<String> lore = new ArrayList<>();
		lore.add("&f" + tier.boss().name());
		lore.add("");
		lore.addAll(SlayerText.tierLines(tier, Quests.fee(tier)));
		if (!needs.isEmpty()) {
			lore.add("");
			lore.add("&7Needs:");
			lore.addAll(SlayerText.conditionLines(needs));
		}
		lore.add("");
		lore.add("&7Recovered from it:");
		lore.addAll(SlayerText.dropLines(tier.loot()));
		lore.add("");
		if (denial != null) {
			lore.add("&cLocked. " + denial + ".");
		} else if (quest != null) {
			lore.add("&7Close your open contract first.");
		} else if (station == null) {
			lore.add("&8Sign it at a Bounty Altar.");
		} else if (selected == tier.number()) {
			lore.add("&aPicked. Sign it below.");
		} else {
			lore.add("&eClick to pick this tier");
		}
		String name = denial != null
			? "&7Tier " + Txt.roman(tier.number()) + " &c(locked)"
			: colour + "Tier " + Txt.roman(tier.number());
		Icon icon = denial != null ? Icon.of(Items.IRON_BARS) : Icon.of(family.icon()).count(tier.number());
		icon.name(name).lore(lore);
		return selected == tier.number() ? icon.glint() : icon;
	}

	private void drawActions(@Nullable Quest quest) {
		if (quest != null) {
			SlayerFamily held = Slayers.family(quest.family);
			if (held == null) {
				return;
			}
			boolean droppable = station != null && held == family && !quest.fighting;
			set(droppable ? LEFT : ACTION, SlayerMenu.contractIcon(player, held, quest));
			if (droppable) {
				set(RIGHT, dropIcon(), () -> click(this::drop));
			}
			return;
		}
		SlayerTier tier = selected == 0 ? null : family.tier(selected);
		if (station == null) {
			set(ACTION, Icon.of(Items.CAULDRON).name("&7Signed at the altar").lore("&7Contracts are signed and paid", "&7for at a Bounty Altar."));
		} else if (tier == null) {
			set(ACTION, Icon.of(Items.PAPER).name("&7Pick a tier above").lore("&7Then sign it here."));
		} else {
			set(LEFT, signIcon(tier), () -> click(() -> sign(tier)));
			set(RIGHT, Icon.of(Items.CONCRETE.red()).name("&cCancel"), () -> click(() -> {
				selected = 0;
				refresh();
			}));
		}
	}

	private Icon signIcon(SlayerTier tier) {
		return Icon.of(Items.CONCRETE.lime()).name("&aSign and pay &e" + Txt.num(Quests.fee(tier)) + " coins").lore(
			SlayerText.colour(family) + family.designation() + " &7tier " + Txt.roman(tier.number()),
			"&7Charge: &f" + Txt.num(tier.kills()) + " &7kills",
			"&7Pay: &e" + Txt.num(tier.coins()) + " coins &7and &f" + Txt.num(tier.xp()) + " bounty XP",
			"",
			"&7The fee stays spent if you",
			"&7drop the contract or fall.");
	}

	private Icon dropIcon() {
		if (armed()) {
			return Icon.of(Items.CONCRETE.red()).name("&cClick again to drop it").lore("&7The fee stays spent.").glint();
		}
		return Icon.of(Items.BARRIER).name("&cDrop this contract").lore("&7The fee stays spent.", "", "&eClick twice to drop");
	}

	private void pick(SlayerTier tier) {
		String denial = Quests.denial(player, family, tier.number());
		String refusal = denial != null ? denial + "."
			: Slayers.quest(player) != null ? "You already hold a contract."
			: station == null ? "Contracts are signed at a Bounty Altar."
			: null;
		if (refusal != null) {
			Txt.send(player, "&c" + refusal);
			Sfx.play(player.level(), player.position(), SoundEvents.VILLAGER_NO, 1f, 1f);
			return;
		}
		selected = selected == tier.number() ? 0 : tier.number();
		refresh();
	}

	/** Pays and signs once. Whatever the outcome, the pick is cleared so the next sign needs a fresh pick. */
	private void sign(SlayerTier tier) {
		if (signing || station == null) {
			return;
		}
		signing = true;
		selected = 0;
		String error = Quests.start(player, family, tier);
		if (error != null) {
			signing = false;
			Txt.send(player, "&c" + error);
			Sfx.play(player.level(), player.position(), SoundEvents.VILLAGER_NO, 1f, 1f);
			refresh();
			return;
		}
		player.closeContainer();
		SlayerAltar.flare(station, player, family);
		Assistant.say(player, "Signed. " + family.designation() + " is on your file now, the one they call " + family.boss() + ". Charge it and it will come to you.");
	}

	private void drop() {
		if (!armed()) {
			dropArmedAt = player.tickCount;
			refresh();
			return;
		}
		dropArmedAt = -DROP_WINDOW - 1;
		if (Quests.abandon(player)) {
			Txt.send(player, "&7Contract dropped. The fee stays spent.");
			Sfx.play(player.level(), player.position(), SoundEvents.BOOK_PAGE_TURN, 1f, 0.8f);
		}
		refresh();
	}

	private boolean armed() {
		return player.tickCount - dropArmedAt <= DROP_WINDOW;
	}

	/** Runs a click's action unless another click on this screen just ran one. */
	private void click(Runnable action) {
		if (player.tickCount - lastClick < SlayerMenu.CLICK_GAP) {
			return;
		}
		lastClick = player.tickCount;
		action.run();
	}
}
