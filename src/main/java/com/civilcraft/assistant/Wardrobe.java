package com.civilcraft.assistant;

import com.civilcraft.core.Perms;
import com.civilcraft.core.Tasks;
import com.civilcraft.core.config.Config;
import com.civilcraft.core.gui.Icon;
import com.civilcraft.core.gui.Menu;
import com.civilcraft.core.player.Profiles;
import java.util.List;
import java.util.OptionalInt;
import java.util.concurrent.ThreadLocalRandom;
import net.fabricmc.fabric.api.entity.event.v1.ServerPlayerEvents;
import net.minecraft.core.component.DataComponents;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.ARGB;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.DyedItemColor;

/**
 * Where a player chooses how their M.I.C.A looks and whether they hear her: the colour of her hair and of her eyes, what she wears and her voice. {@code /ai look} opens it,
 * and it opens by itself once, the first time she meets them. Every choice shows on her at once, because she steps out to be looked at.
 */
final class Wardrobe extends Menu {
	private static final int OFFER_TICKS = 160;
	private static final int PRESENT_TICKS = 30 * 20;
	private static final int[] HAIR_SLOTS = {1, 2, 3, 4, 5, 6, 7, 10, 11, 12, 13, 14, 15, 16};
	private static final int EYES_ROW = 18;
	private static final int BOTTOMS_ROW = 28;
	private static final int TOPS_ROW = 33;
	private static final int LEGS_ROW = 37;
	private static final int SURPRISE = 45;
	private static final int VOICE = 47;
	private static final int DONE = 49;
	private static final int APPEAR = 51;
	private static final int HINT = 53;

	private Wardrobe(ServerPlayer player) {
		super(player, "&8How should I look?", 6);
	}

	static void init() {
		ServerPlayerEvents.JOIN.register(player -> Tasks.later(OFFER_TICKS, () -> offer(player)));
	}

	/** The first time only: she asks, and her wardrobe opens. */
	private static void offer(ServerPlayer player) {
		if (player.hasDisconnected() || Stage.sheet().body.empty()) {
			return;
		}
		AssistantData data = Profiles.of(player).get(Assistant.DATA);
		if (data.look.chosen) {
			return;
		}
		data.look.chosen = true;
		Profiles.of(player).markDirty();
		Assistant.say(player, "One thing first. How do you want me to look? I've opened my wardrobe for you, and /ai look brings it back.",
			Direction.of("happy", "cheer", null, "heart", Direction.Place.OUT));
		open(player);
	}

	static void open(ServerPlayer player) {
		new Wardrobe(player).open();
		Stage.present(player, PRESENT_TICKS);
	}

	/** {@code /ai look hair lilac} or {@code /ai look eyes #5aa8ff}: any colour at all, for those the lists do not satisfy. */
	static int colour(ServerPlayer player, boolean hair, String typed) {
		OptionalInt colour = Look.colour(typed, hair ? Look.HAIR : Look.EYES);
		if (colour.isEmpty()) {
			Assistant.say(player, "I don't know that colour. Give me a name from my wardrobe or six hex digits like #b98ce0.",
				Direction.of("think", "cheek", null, "question", null));
			return 0;
		}
		Look look = Profiles.of(player).get(Assistant.DATA).look;
		if (hair) {
			look.hair = colour.getAsInt();
		} else {
			look.eyes = colour.getAsInt();
		}
		changed(player);
		Assistant.say(player, "There. How's that?", Direction.of("happy", "hips", "hop", null, Direction.Place.OUT));
		return 1;
	}

	private static void changed(ServerPlayer player) {
		Look look = Profiles.of(player).get(Assistant.DATA).look;
		look.chosen = true;
		Profiles.of(player).markDirty();
		Stage.present(player, PRESENT_TICKS);
	}

	@Override
	protected void draw() {
		Look look = Profiles.of(player).get(Assistant.DATA).look;
		for (int i = 0; i < Look.HAIR.size() && i < HAIR_SLOTS.length; i++) {
			Look.Swatch swatch = Look.HAIR.get(i);
			swatch(HAIR_SLOTS[i], Items.LEATHER_HELMET, "Hair", swatch, look.hair == swatch.rgb(), () -> look.hair = swatch.rgb());
		}
		for (int i = 0; i < Look.EYES.size() && i < 9; i++) {
			Look.Swatch swatch = Look.EYES.get(i);
			swatch(EYES_ROW + i, Items.LEATHER_HORSE_ARMOR, "Eyes", swatch, look.eyes == swatch.rgb(), () -> look.eyes = swatch.rgb());
		}
		// What she has on: a piece switched off since it was chosen shows as the default she wears instead.
		Look worn = look.shown();
		pieces(BOTTOMS_ROW, Items.LEATHER_LEGGINGS, "bottom", Look.BOTTOMS, worn.bottom, id -> look.bottom = id);
		// A top is drawn as her whole upper body, so what says it has been drawn is the part of it that moves.
		pieces(TOPS_ROW, Items.LEATHER_CHESTPLATE, "bust", Look.TOPS, worn.top, id -> look.top = id);
		pieces(LEGS_ROW, Items.LEATHER_BOOTS, "legs", Look.LEGS, worn.legs, id -> look.legs = id);
		set(SURPRISE, Icon.of(Items.GLOWSTONE_DUST).name("&dSurprise me").lore("&7A hair and an eye colour picked for you."), () -> {
			ThreadLocalRandom random = ThreadLocalRandom.current();
			look.hair = Look.HAIR.get(random.nextInt(Look.HAIR.size())).rgb();
			look.eyes = Look.EYES.get(random.nextInt(Look.EYES.size())).rgb();
			changed(player);
			refresh();
		});
		AssistantData data = Profiles.of(player).get(Assistant.DATA);
		set(VOICE, Icon.of(Items.NOTE_BLOCK).name("&fMy voice: " + (data.voice ? "&aon" : "&7off")).lore("&7The small sounds I make as I talk.", "&eClick to switch"), () -> {
			data.voice = !data.voice;
			Profiles.of(player).markDirty();
			if (data.voice) {
				Assistant.say(player, "There. You can hear me again.");
			}
			refresh();
		});
		set(APPEAR, Icon.of(Items.SPYGLASS).name("&fHow I appear").lore("&7As myself, a small light or words only,", "&7my size, bounce and how chatty I am.",
			"&eClick to open"), () -> Presence.open(player));
		set(HINT, Icon.of(Items.PAPER).name("&fAny colour at all").lore("&7/ai look hair #b98ce0", "&7/ai look eyes #5aa8ff",
			"&7Her name and her lines take the colour of her eyes."));
		closeButton(DONE);
		fill(Icon.filler());
	}

	private void swatch(int slot, Item item, String what, Look.Swatch swatch, boolean chosen, Runnable choose) {
		// Leather takes a dye, so the icon itself is the colour on offer.
		ItemStack dyed = new ItemStack(item);
		dyed.set(DataComponents.DYED_COLOR, new DyedItemColor(ARGB.opaque(swatch.rgb())));
		Icon icon = Icon.of(dyed).name("&#" + Look.hex(swatch.rgb()) + swatch.name()).lore("&7" + what, chosen ? "&aThis is how I look now" : "&eClick to choose");
		set(slot, chosen ? icon.glint() : icon, () -> {
			choose.run();
			changed(player);
			refresh();
		});
	}

	/** A row of things to wear. Only what has been drawn is offered, and what is kept for staff only to them. */
	private void pieces(int first, Item item, String part, List<Look.Piece> pieces, String worn, java.util.function.Consumer<String> wear) {
		int slot = first;
		for (Look.Piece piece : pieces) {
			// What the server switched off is offered to nobody, and what it keeps for staff only to them.
			Look.Offer offer = Look.offer(piece, Config.get().assistantWardrobe);
			boolean staffOnly = offer == Look.Offer.STAFF;
			if (!Stage.sheet().body.has(part, piece.id()) || offer == Look.Offer.OFF || staffOnly && !(Config.get().assistantStaffWardrobe && Perms.isAdmin(player))) {
				continue;
			}
			boolean chosen = piece.id().equals(worn);
			String pick = chosen ? "&aI'm wearing this" : "&eClick to choose";
			Icon icon = staffOnly ? Icon.of(item).name("&6" + piece.label()).lore("&7Kept for staff", pick) : Icon.of(item).name("&f" + piece.label()).lore(pick);
			set(slot++, chosen ? icon.glint() : icon, () -> {
				wear.accept(piece.id());
				changed(player);
				refresh();
			});
		}
	}
}
