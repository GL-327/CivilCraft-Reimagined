package com.civilcraft.assistant;

import com.civilcraft.core.Perms;
import com.civilcraft.core.Tasks;
import com.civilcraft.core.config.Config;
import com.civilcraft.core.gui.Icon;
import com.civilcraft.core.gui.Menu;
import com.civilcraft.core.player.Profiles;
import com.civilcraft.core.text.Txt;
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
 * Where a player chooses how their M.I.C.A looks and whether they hear her: outfits, hair &amp; eye colours, quick presets,
 * voice and appearance. Admins also get a dedicated Build &amp; Access tab to select her body build (for themselves or the
 * whole server), toggle Physical M.I.C.A for all players, and toggle classic outfits for all players.
 */
final class Wardrobe extends Menu {
	private static final int OFFER_TICKS = 160;
	private static final int PRESENT_TICKS = 30 * 20;
	private static final int TAB_OUTFITS = 1;
	private static final int TAB_COLOURS = 3;
	private static final int TAB_APPEAR = 5;
	private static final int TAB_ADMIN = 7;
	private static final int[] HAIR_SLOTS = {10, 11, 12, 13, 14, 15, 16, 19, 20, 21, 22, 23, 24, 25};
	private static final int EYES_ROW = 27;
	private static final int TOPS_ROW = 10;
	private static final int BOTTOMS_ROW = 19;
	private static final int LEGS_ROW = 28;
	private static final int SURPRISE = 45;
	private static final int VOICE = 47;
	private static final int DONE = 49;
	private static final int PHYSICAL_TOGGLE = 50;
	private static final int OUTFITS_TOGGLE = 51;
	private static final int HINT = 53;

	/** 0 = Outfits, 1 = Hair & Eyes, 2 = Admin: Build & Access. */
	private int tab;

	private Wardrobe(ServerPlayer player, int tab) {
		super(player, tab == 1 ? "&8Hair & Eyes" : tab == 2 ? "&8Admin: Build & Access" : "&8M.I.C.A's Wardrobe", 6);
		this.tab = tab;
	}

	static void init() {
		ServerPlayerEvents.JOIN.register(player -> Tasks.later(OFFER_TICKS, () -> offer(player)));
	}

	/** The first time only (when her physical body is enabled for this player): she asks how she should look. */
	private static void offer(ServerPlayer player) {
		if (player.hasDisconnected() || !Rest.awake(player) || Stage.sheet().body.empty() || !Jailbreak.physicalAllowed(player)) {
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
		new Wardrobe(player, 0).open();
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
		Stage.refresh(player);
	}

	@Override
	protected void draw() {
		Look look = Profiles.of(player).get(Assistant.DATA).look;
		boolean admin = Perms.isAdmin(player);
		if (!admin && tab == 2) {
			tab = 0;
		}
		Look worn = look.shown(admin);

		// Top navigation tabs
		Icon outfitsIcon = Icon.of(Items.LEATHER_CHESTPLATE).name(tab == 0 ? "&d&lOutfits" : "&7Outfits")
			.lore("&7Tops, bottoms, legwear & presets.", tab == 0 ? "&aViewing now" : "&eClick to switch");
		set(TAB_OUTFITS, tab == 0 ? outfitsIcon.glint() : outfitsIcon, () -> {
			tab = 0;
			refresh();
		});
		Icon coloursIcon = Icon.of(Items.AMETHYST_SHARD).name(tab == 1 ? "&d&lHair & Eyes" : "&7Hair & Eyes")
			.lore("&714 hair colours and 9 eye colours.", tab == 1 ? "&aViewing now" : "&eClick to switch");
		set(TAB_COLOURS, tab == 1 ? coloursIcon.glint() : coloursIcon, () -> {
			tab = 1;
			refresh();
		});
		set(TAB_APPEAR, Icon.of(Items.SPYGLASS).name("&fHow I appear").lore(
			"&7Body, light, words only, size,", "&7bounce and how chatty I am.", "&eClick to open"),
			() -> Presence.open(player));
		if (admin) {
			Look.Build currentBuild = look.effectiveBuild();
			Icon adminIcon = Icon.of(Items.ARMOR_STAND).name(tab == 2 ? "&6&lBuild & Admin" : "&6Build & Admin")
				.lore("&7Select M.I.C.A's body build & toggle", "&7physical body / outfits for all players.",
					"&7Current build: &f" + currentBuild.label(), tab == 2 ? "&aViewing now" : "&eClick to open");
			set(TAB_ADMIN, tab == 2 ? adminIcon.glint() : adminIcon, () -> {
				tab = 2;
				refresh();
			});
		}

		if (tab == 1) {
			for (int i = 0; i < Look.HAIR.size() && i < HAIR_SLOTS.length; i++) {
				Look.Swatch swatch = Look.HAIR.get(i);
				swatch(HAIR_SLOTS[i], Items.LEATHER_HELMET, "Hair", swatch, look.hair == swatch.rgb(), () -> look.hair = swatch.rgb());
			}
			for (int i = 0; i < Look.EYES.size() && i < 9; i++) {
				Look.Swatch swatch = Look.EYES.get(i);
				swatch(EYES_ROW + i, Items.LEATHER_HORSE_ARMOR, "Eyes", swatch, look.eyes == swatch.rgb(), () -> look.eyes = swatch.rgb());
			}
		} else if (tab == 2) {
			drawAdminTab(look);
		} else {
			set(9, Icon.of(Items.LEATHER_CHESTPLATE).name("&fTops").lore("&7Choose what she wears on top."));
			pieces(TOPS_ROW, 8, Items.LEATHER_CHESTPLATE, "bust", Look.TOPS, worn.top, id -> look.top = id, admin);

			set(18, Icon.of(Items.LEATHER_LEGGINGS).name("&fBottoms").lore("&7Trousers, jeans, skirts & more."));
			pieces(BOTTOMS_ROW, 8, Items.LEATHER_LEGGINGS, "bottom", Look.BOTTOMS, worn.bottom, id -> look.bottom = id, admin);

			set(27, Icon.of(Items.LEATHER_BOOTS).name("&fLegwear").lore("&7Leggings, tights, boots & more."));
			pieces(LEGS_ROW, 8, Items.LEATHER_BOOTS, "legs", Look.LEGS, worn.legs, id -> look.legs = id, admin);

			// Quick one-click outfit presets on row 4
			preset(37, 0xFFD24A, "&fModest Classic", "tucked", "skirt", "tights",
				"&7Tucked blouse, regular skirt & opaque tights.", look, worn);
			preset(39, 0xE79AD6, "&fCosy Casual", "sweater", "jeans", "boots",
				"&7Knit sweater, fitted jeans & ankle boots.", look, worn);
			preset(41, 0x5AA8FF, "&fSmart Classic", "jacket", "pants", "leggings",
				"&7Cropped jacket, tailored trousers & leggings.", look, worn);
			preset(43, 0xB98CE0, "&fAcademic Midi", "cardigan", "pleated", "tights",
				"&7Knit cardigan, pleated midi skirt & tights.", look, worn);
			if (admin || Look.allClassicOpen(Config.get().assistantWardrobe)) {
				preset(44, 0xFF5FB0, "&6Original M.I.C.A", "blouse", "skirt", "thigh_highs",
					"&7Original blouse, skirt & thigh-high stockings.", look, worn);
			}
		}

		// Bottom bar
		set(SURPRISE, Icon.of(Items.GLOWSTONE_DUST).name("&dSurprise me").lore("&7Random hair & eye colours."), () -> {
			ThreadLocalRandom random = ThreadLocalRandom.current();
			look.hair = Look.HAIR.get(random.nextInt(Look.HAIR.size())).rgb();
			look.eyes = Look.EYES.get(random.nextInt(Look.EYES.size())).rgb();
			changed(player);
			refresh();
		});
		AssistantData data = Profiles.of(player).get(Assistant.DATA);
		set(VOICE, Icon.of(Items.NOTE_BLOCK).name("&fMy voice: " + (data.voice ? "&aon" : "&7off"))
			.lore("&7The small sounds I make as I talk.", "&eClick to switch"), () -> {
				data.voice = !data.voice;
				Profiles.of(player).markDirty();
				if (data.voice) {
					Assistant.say(player, "There. You can hear me again.");
				}
				refresh();
			});
		closeButton(DONE);
		if (admin) {
			boolean physicalAll = Config.get().assistantPhysicalForAll;
			Icon physIcon = Icon.of(physicalAll ? Items.ARMOR_STAND : Items.BOOK)
				.name("&6Physical M.I.C.A (All): " + (physicalAll ? "&aON" : "&7OFF"))
				.lore(
					physicalAll ? "&7All players can see her anime HUD body." : "&7Regular players get talking companion only.",
					"&7Give to one player: &f/cca ai body <player> on",
					"&eClick to toggle for all players");
			set(PHYSICAL_TOGGLE, physicalAll ? physIcon.glint() : physIcon, () -> {
				boolean next = !Config.get().assistantPhysicalForAll;
				AiAdmin.applyPhysicalForAll(Tasks.server(), next);
				player.sendSystemMessage(Txt.of(next
					? "&aEnabled Physical M.I.C.A (anime body) for all players."
					: "&eDisabled Physical M.I.C.A for regular players (talking companion only unless granted or OP)."));
				refresh();
			});

			boolean allOpen = Look.allClassicOpen(Config.get().assistantWardrobe);
			Icon toggle = Icon.of(allOpen ? Items.NETHER_STAR : Items.IRON_CHESTPLATE)
				.name("&6Players' Outfits: " + (allOpen ? "&aAll Unlocked" : "&eModest Only"))
				.lore(
					"&7Admins always have access to all outfits.",
					allOpen ? "&7Regular players can currently wear classic outfits too."
						: "&7Regular players only see modest outfits right now.",
					"&eClick to toggle for all players &8(/cca ai wardrobe all)");
			set(OUTFITS_TOGGLE, allOpen ? toggle.glint() : toggle, () -> {
				boolean next = !Look.allClassicOpen(Config.get().assistantWardrobe);
				Look.setAllClassic(Config.get().assistantWardrobe, next);
				Config.save();
				var server = Tasks.server();
				if (server != null) {
					for (ServerPlayer online : server.getPlayerList().getPlayers()) {
						Stage.refresh(online);
					}
				}
				player.sendSystemMessage(Txt.of(next
					? "&aUnlocked all classic M.I.C.A outfits for every player on the server."
					: "&eRestricted regular players back to modest M.I.C.A outfits (admins still have full access)."));
				refresh();
			});
		} else {
			set(OUTFITS_TOGGLE, Icon.of(Items.SPYGLASS).name("&fHow I appear").lore("&7Body, light, words only & settings.", "&eClick to open"),
				() -> Presence.open(player));
		}
		set(HINT, Icon.of(Items.PAPER).name("&fAny colour at all").lore(
			"&7/ai look hair #b98ce0", "&7/ai look eyes #5aa8ff",
			"&7Her name and her lines take the colour of her eyes."));
		fill(Icon.filler());
	}

	/** Admin-only tab for choosing M.I.C.A's build (personal or server-wide) and toggling physical M.I.C.A / outfits. */
	private void drawAdminTab(Look look) {
		Look.Build myBuild = look.effectiveBuild();
		Look.Build srvBuild = Look.buildOf(Config.get().assistantBuild);
		int[] colours = {0xD8DCEC, 0xF6B3CF, 0x8FC6F2, 0xB98CE0, 0xFF5FB0, 0x5FD38A};

		// Row 1: Your M.I.C.A's build
		set(9, Icon.of(Items.ARMOR_STAND).name("&dYour M.I.C.A's Build")
			.lore("&7Changes your M.I.C.A's figure live.", "&7Current: &f" + myBuild.label(), "&8Or /cca ai build <player> <build>"));
		for (int i = 0; i < Look.BUILDS.size(); i++) {
			Look.Build b = Look.BUILDS.get(i);
			boolean active = myBuild.id().equals(b.id());
			ItemStack dyed = new ItemStack(Items.LEATHER_CHESTPLATE);
			dyed.set(DataComponents.DYED_COLOR, new DyedItemColor(ARGB.opaque(colours[i % colours.length])));
			Icon icon = Icon.of(dyed).name("&f" + b.label() + (active ? " &a(active)" : ""))
				.lore("&7" + b.description(), active ? "&aThis is her current build" : "&eClick to apply to your M.I.C.A");
			set(10 + i, active ? icon.glint() : icon, () -> {
				look.build = b.id();
				changed(player);
				refresh();
			});
		}

		// Row 2: Server default build for all players
		set(18, Icon.of(Items.GOLDEN_CHESTPLATE).name("&6Server Default Build")
			.lore("&7Sets M.I.C.A's default build for", "&7every player on the server.", "&7Server default: &f" + srvBuild.label(),
				"&8Or /cca ai build <build>"));
		for (int i = 0; i < Look.BUILDS.size(); i++) {
			Look.Build b = Look.BUILDS.get(i);
			boolean active = srvBuild.id().equals(b.id());
			ItemStack dyed = new ItemStack(Items.LEATHER_HELMET);
			dyed.set(DataComponents.DYED_COLOR, new DyedItemColor(ARGB.opaque(colours[i % colours.length])));
			Icon icon = Icon.of(dyed).name("&6" + b.label() + (active ? " &a(server)" : ""))
				.lore("&7" + b.description(), active ? "&aCurrent server default" : "&eClick to set for all players");
			set(19 + i, active ? icon.glint() : icon, () -> {
				Config.get().assistantBuild = b.id();
				Config.save();
				var server = Tasks.server();
				if (server != null) {
					for (ServerPlayer online : server.getPlayerList().getPlayers()) {
						Stage.refresh(online);
					}
				}
				Stage.present(player, PRESENT_TICKS);
				player.sendSystemMessage(Txt.of("&aSet server default M.I.C.A build to &f" + b.label() + "&a."));
				refresh();
			});
		}

		// Row 3: Skirt lift + command cheat-sheet
		boolean lift = Config.get().assistantSkirtLift;
		set(29, Icon.of(Items.FEATHER).name("&fSkirt lift: " + (lift ? "&aon" : "&7off"))
			.lore("&7Whether a draught may lift her skirt.", "&eClick to toggle &8(/cca ai skirtlift)"), () -> {
				Config.get().assistantSkirtLift = !Config.get().assistantSkirtLift;
				Config.save();
				refresh();
			});
		set(31, Icon.of(Items.WRITABLE_BOOK).name("&6Admin Commands").lore(
			"&7/cca ai build <build> &8(server default)",
			"&7/cca ai build <player> <build|server>",
			"&7/cca ai body <player> on|off &8(grant body)",
			"&7/cca ai body all on|off &8(all players)",
			"&7/cca ai wardrobe all on|off &8(classic outfits)"));
	}

	private void preset(int slot, int rgb, String name, String top, String bottom, String legs, String desc, Look look, Look worn) {
		boolean active = top.equals(worn.top) && bottom.equals(worn.bottom) && legs.equals(worn.legs);
		ItemStack dyed = new ItemStack(Items.LEATHER_CHESTPLATE);
		dyed.set(DataComponents.DYED_COLOR, new DyedItemColor(ARGB.opaque(rgb)));
		Icon icon = Icon.of(dyed).name(name).lore(desc, active ? "&aWearing this preset" : "&eClick to equip");
		set(slot, active ? icon.glint() : icon, () -> {
			look.top = top;
			look.bottom = bottom;
			look.legs = legs;
			changed(player);
			refresh();
		});
	}

	private void swatch(int slot, Item item, String what, Look.Swatch swatch, boolean chosen, Runnable choose) {
		ItemStack dyed = new ItemStack(item);
		dyed.set(DataComponents.DYED_COLOR, new DyedItemColor(ARGB.opaque(swatch.rgb())));
		Icon icon = Icon.of(dyed).name("&#" + Look.hex(swatch.rgb()) + swatch.name())
			.lore("&7" + what, chosen ? "&aThis is how I look now" : "&eClick to choose");
		set(slot, chosen ? icon.glint() : icon, () -> {
			choose.run();
			changed(player);
			refresh();
		});
	}

	/** A row of things to wear. Only what has been drawn is offered, and staff/classic pieces only when permitted. */
	private void pieces(int first, int maxSlots, Item item, String part, List<Look.Piece> pieces, String worn,
			java.util.function.Consumer<String> wear, boolean admin) {
		int slot = first;
		int limit = first + maxSlots;
		for (Look.Piece piece : pieces) {
			if (slot >= limit) {
				break;
			}
			Look.Offer offer = Look.offer(piece, Config.get().assistantWardrobe);
			boolean staffOnly = offer == Look.Offer.STAFF;
			if (!Stage.sheet().body.has(part, piece.id()) || offer == Look.Offer.OFF
				|| (staffOnly && !(Config.get().assistantStaffWardrobe && admin))) {
				continue;
			}
			boolean chosen = piece.id().equals(worn);
			String pick = chosen ? "&aI'm wearing this" : "&eClick to choose";
			Icon icon = staffOnly
				? Icon.of(item).name("&6" + piece.label()).lore("&7Admin / classic style", pick)
				: Icon.of(item).name("&f" + piece.label()).lore(pick);
			set(slot++, chosen ? icon.glint() : icon, () -> {
				wear.accept(piece.id());
				changed(player);
				refresh();
			});
		}
	}
}
