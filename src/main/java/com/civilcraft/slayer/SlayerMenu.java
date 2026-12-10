package com.civilcraft.slayer;

import com.civilcraft.core.gui.Icon;
import com.civilcraft.core.gui.Layout;
import com.civilcraft.core.gui.Menu;
import com.civilcraft.core.text.Txt;
import com.civilcraft.slayer.understudy.Understudy;
import com.civilcraft.vfx.Sfx;
import com.civilcraft.world.station.Station;
import eu.pb4.sgui.api.SguiUtils;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.item.Items;
import org.jspecify.annotations.Nullable;

/**
 * The bounty board: one icon per specimen with the player's level, their open contract and any pay waiting for them.
 * {@code /bounty} opens it anywhere to read and collect. At a Bounty Altar it also signs and drops contracts and calls
 * up the Understudy.
 */
final class SlayerMenu extends Menu {
	private static final int ROWS = 6;
	private static final int MAX_FAMILIES = 7;
	private static final int HEADER = 4;
	private static final int CONTRACT = 38;
	private static final int PAY = 40;
	private static final int UNDERSTUDY = 42;
	/** Ticks between two clicks that both count, so a double click cannot run an action twice. */
	static final int CLICK_GAP = 5;

	private final @Nullable Station station;
	private boolean opened;
	private boolean openedFromMenu;
	private int lastClick = -CLICK_GAP;

	private SlayerMenu(ServerPlayer player, @Nullable Station station) {
		super(player, station == null ? "&8Bounty Board" : "&8Bounty Altar", ROWS);
		this.station = station;
		autoRefresh(20);
	}

	static void open(ServerPlayer player) {
		new SlayerMenu(player, null).open();
	}

	static void open(ServerPlayer player, Station station) {
		new SlayerMenu(player, station).open();
	}

	@Override
	public boolean open() {
		// Coming back from a contract screen must not turn that screen into this board's way back.
		if (!opened) {
			opened = true;
			openedFromMenu = SguiUtils.getCurrentGui(player) instanceof Menu current && current != this;
		}
		return super.open();
	}

	@Override
	protected void backButton(int slot) {
		if (openedFromMenu) {
			super.backButton(slot);
		}
	}

	@Override
	protected void draw() {
		set(HEADER, header());
		Quest quest = Slayers.quest(player);
		List<SlayerFamily> families = new ArrayList<>(Slayers.families());
		int[] slots = Layout.grid(1, Math.min(families.size(), MAX_FAMILIES));
		for (int i = 0; i < slots.length; i++) {
			SlayerFamily family = families.get(i);
			set(slots[i], familyIcon(family, quest), () -> click(() -> new TierMenu(player, station, family).open()));
		}
		drawContract(quest);
		drawPay();
		if (station != null) {
			set(UNDERSTUDY, Understudy.icon(player), () -> click(() -> Understudy.ask(player)));
		}
	}

	private Icon header() {
		return Icon.of(Items.WRITABLE_BOOK).name(SlayerText.HOUSE + (station == null ? "Bounty Board" : "Bounty Altar")).lore(
			"&7Containment contracts on the seven",
			"&7specimens. The copy keeps rebuilding",
			"&7them and the desk keeps paying to",
			"&7have them put back.",
			"",
			"&81 &7Sign a contract at a Bounty Altar.",
			"&82 &7Kill its kind near you to charge it.",
			"&83 &7Stand on open ground. It comes.",
			"&84 &7Put it down and collect your pay.");
	}

	private Icon familyIcon(SlayerFamily family, @Nullable Quest quest) {
		String colour = SlayerText.colour(family);
		long xp = Slayers.xp(player.getUUID(), family.mobs());
		int level = Levels.forXp(xp);
		boolean open = quest != null && quest.family.equals(family.id());
		String locked = Quests.denial(player, family, 1);
		List<String> lore = new ArrayList<>();
		lore.add("&8Specimen " + family.designation());
		lore.add("&7Filed as &f" + family.boss());
		lore.add("");
		lore.addAll(SlayerText.levelLines(family, xp));
		lore.add("");
		if (open) {
			lore.add(colour + "Your contract is open on this one.");
		} else if (locked != null) {
			lore.add("&c" + locked + ".");
		} else {
			long ready = family.tiers().stream().filter(t -> Quests.denial(player, family, t.number()) == null).count();
			lore.add("&7Tiers open to you: &f" + ready + " &7of &f" + family.tiers().size());
		}
		lore.add("");
		lore.add("&eClick to read the contracts");
		String name = (locked != null && !open ? "&7" : colour) + family.name() + " &8" + (level == 0 ? "unranked" : Txt.roman(level));
		Icon icon = Icon.of(family.icon()).name(name).lore(lore).count(Math.max(1, level));
		return open ? icon.glint() : icon;
	}

	private void drawContract(@Nullable Quest quest) {
		SlayerFamily family = quest == null ? null : Slayers.family(quest.family);
		if (quest == null || family == null) {
			set(CONTRACT, Icon.of(Items.PAPER).name("&7No open contract").lore(
				station == null ? "&7Sign one at a Bounty Altar." : "&7Pick a specimen above to sign one."));
			return;
		}
		set(CONTRACT, contractIcon(player, family, quest).lore("", "&eClick to see it"),
			() -> click(() -> new TierMenu(player, station, family).open()));
	}

	/** The open contract: which specimen, how far charged and what to do next. Shared with the contract screen. */
	static Icon contractIcon(ServerPlayer player, SlayerFamily family, Quest quest) {
		String colour = SlayerText.colour(family);
		List<String> lore = new ArrayList<>();
		lore.add("&7Specimen: &f" + family.boss());
		lore.add("");
		lore.add(SlayerText.bar(quest.progress(), SlayerText.BAR_WIDTH, colour));
		lore.add("&7Charge: &f" + Txt.num(Math.floor(quest.charge)) + "&7/&f" + Txt.num(quest.needed));
		lore.add("");
		if (quest.fighting) {
			lore.add("&cIt is up. Put it down.");
		} else if (quest.isFull()) {
			lore.add("&aCharged. Stand on open ground");
			lore.add("&aand it will come to you.");
		} else {
			lore.add("&7" + family.hint());
		}
		return Icon.of(family.icon()).name(colour + "Open contract: &f" + family.designation() + " &7tier " + Txt.roman(quest.tier)).lore(lore).glint();
	}

	private void drawPay() {
		List<SlayerData.Payout> owed = Quests.unclaimed(player);
		if (owed.isEmpty()) {
			set(PAY, Icon.of(Items.GOLD_NUGGET).name("&7Nothing to collect").lore("&7Pay for a closed contract", "&7waits here until you take it."));
			return;
		}
		List<String> lore = new ArrayList<>();
		long coins = 0;
		long xp = 0;
		for (SlayerData.Payout payout : owed) {
			SlayerFamily family = Slayers.family(payout.family);
			String label = family == null ? payout.family : SlayerText.colour(family) + family.designation();
			lore.add(label + " &7tier " + Txt.roman(payout.tier) + " &8| &e" + Txt.num(payout.coins) + " &8| &f" + Txt.num(payout.xp) + " XP");
			coins += payout.coins;
			xp += payout.xp;
		}
		lore.add("");
		lore.add("&7Total: &e" + Txt.num(coins) + " coins &7and &f" + Txt.num(xp) + " bounty XP");
		lore.add("");
		lore.add("&eClick to collect");
		set(PAY, Icon.of(Items.GOLD_INGOT).name("&eCollect your pay").lore(lore).count(owed.size()).glint(), () -> click(() -> {
			if (Quests.claim(player) > 0) {
				Sfx.play(player.level(), player.position(), SoundEvents.EXPERIENCE_ORB_PICKUP, 1f, 1f);
			}
			refresh();
		}));
	}

	/** Runs a click's action unless another click on this board just ran one. */
	private void click(Runnable action) {
		if (player.tickCount - lastClick < CLICK_GAP) {
			return;
		}
		lastClick = player.tickCount;
		action.run();
	}
}
