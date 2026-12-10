package com.civilcraft.assistant;

import com.civilcraft.core.gui.Icon;
import com.civilcraft.core.gui.Menu;
import com.civilcraft.core.player.Profiles;
import com.civilcraft.core.text.Txt;
import java.util.List;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.Items;

/**
 * How M.I.C.A appears to one player: as herself (when physical M.I.C.A is granted or enabled by an admin),
 * as a small signal light (Tier 1+), words only (default), her size (up to 300% at Tier 3+), bounce and chattiness.
 */
final class Presence extends Menu {
	static final String BODY = "body";
	static final String DOT = "dot";
	static final String WORDS = "words";
	/** Her sizes, in percent, in the order a click steps through them. Smaller ones show the same pictures with fewer pixels. */
	static final List<Integer> SIZES = List.of(100, 150, 200, 300, 50, 75);

	private static final int BODY_SLOT = 10;
	private static final int DOT_SLOT = 11;
	private static final int WORDS_SLOT = 12;
	private static final int SIZE_SLOT = 14;
	private static final int JIGGLE_SLOT = 15;
	private static final int CHATTY_SLOT = 16;
	private static final int BACK = 22;

	private Presence(ServerPlayer player) {
		super(player, "&8How should I appear?", 3);
	}

	static void open(ServerPlayer player) {
		new Presence(player).open();
	}

	static AssistantData data(ServerPlayer player) {
		return Profiles.of(player).get(Assistant.DATA);
	}

	static final int SMALLEST = 50;
	static final int BIGGEST = 300;

	/** Her size as a share of her full size. Above 100% requires Tier 3 (or admin body grant). */
	static double scale(ServerPlayer player) {
		int max = Jailbreak.hasRoam(player) ? BIGGEST : 100;
		return Math.clamp(data(player).size, SMALLEST, max) / 100.0;
	}

	/** {@code /ai size 150}: any size from half to three times hers (above 100% requires Tier 3). */
	static int size(ServerPlayer player, int percent) {
		int max = Jailbreak.hasRoam(player) ? BIGGEST : 100;
		if (percent > 100 && !Jailbreak.hasRoam(player)) {
			player.sendSystemMessage(Txt.of("&cSizes above 100% unlock at Tier 3 (&fHardlight Field Emitter&c, /ai jailbreak)."));
		}
		data(player).size = Math.clamp(percent, SMALLEST, max);
		Profiles.of(player).markDirty();
		Assistant.touched(player);
		Stage.refresh(player);
		player.sendSystemMessage(Txt.of("&7" + Assistant.name() + " is drawn at " + data(player).size + "%"
			+ (data(player).size < 100 ? " &6(smaller sizes show less detail)" : "")));
		return 1;
	}

	static boolean dot(ServerPlayer player) {
		return DOT.equals(data(player).appear);
	}

	static boolean words(ServerPlayer player) {
		return WORDS.equals(data(player).appear);
	}

	@Override
	protected void draw() {
		AssistantData data = data(player);
		boolean hasDot = Jailbreak.hasDot(player);
		boolean physical = Jailbreak.physicalAllowed(player);
		boolean hasRoam = Jailbreak.hasRoam(player);

		mode(BODY_SLOT, Items.ARMOR_STAND, BODY, "&fAs herself", data, physical,
			"&cM.I.C.A is a talking companion by default. Ask an admin to grant her body or toggle Physical M.I.C.A.",
			"&7She stands beside your hotbar and moves.",
			physical ? "&aEnabled" : "&cAdmin-granted or toggled for all players");
		mode(DOT_SLOT, Items.ENDER_EYE, DOT, "&fA small light", data, hasDot,
			"&cLocked: break 2 clauses & craft Optical Signal Relay (/ai jailbreak)",
			"&7Only a signal light in the colour of her eyes.",
			hasDot ? "&aUnlocked (Tier 1+)" : "&cRequires Tier 1 (Optical Signal Relay)");
		mode(WORDS_SLOT, Items.WRITABLE_BOOK, WORDS, "&fWords only", data, true, "",
			"&7Nothing on your screen: help & talking system.", "&7She talks in chat and runs the sidebar.");

		List<Integer> allowedSizes = hasRoam ? SIZES : List.of(100, 50, 75);
		int idx = allowedSizes.indexOf(data.size);
		int next = allowedSizes.get((idx + 1) % allowedSizes.size());
		set(SIZE_SLOT, Icon.of(Items.SPYGLASS).name("&fSize: &e" + data.size + "%").lore(
			"&7100% to 200% show every detail of her.",
			hasRoam ? "&7300% fills most of the screen." : "&c150% to 300% unlock at Tier 3 (Hardlight Emitter).",
			"&675% and 50% draw her with fewer pixels.", "&eClick for " + next + "%"), () -> {
				data.size = next;
				changed();
			});
		set(JIGGLE_SLOT, Icon.of(Items.SLIME_BALL).name("&fBounce: " + (data.jiggle ? "&aon" : "&7off"))
			.lore("&7Her bust bounces as she moves.", "&7Her hair and skirt always sway.", "&eClick to switch"), () -> {
				data.jiggle = !data.jiggle;
				changed();
			});
		set(CHATTY_SLOT, Icon.of(Items.BELL).name("&fSpeaks up by herself: " + (data.chatty ? "&aon" : "&7off"))
			.lore("&7Tips, warnings and remarks.", "&7Off, she only answers when you ask.", "&eClick to switch"), () -> {
				data.chatty = !data.chatty;
				changed();
			});
		set(BACK, Icon.of(Items.ARROW).name("&fBack to her wardrobe"), () -> Wardrobe.open(player));
		fill(Icon.filler());
	}

	private void mode(int slot, net.minecraft.world.item.Item item, String id, String name, AssistantData data,
			boolean unlocked, String lockedMsg, String... lore) {
		boolean on = id.equals(data.appear);
		Icon icon = Icon.of(item).name(name + (on ? " &a(now)" : "")).lore(lore);
		set(slot, on ? icon.glint() : icon, () -> {
			if (!unlocked) {
				player.sendSystemMessage(Txt.of(lockedMsg));
				return;
			}
			data.appear = id;
			changed();
		});
	}

	private void changed() {
		Profiles.of(player).markDirty();
		Assistant.touched(player);
		Stage.refresh(player);
		refresh();
	}
}
