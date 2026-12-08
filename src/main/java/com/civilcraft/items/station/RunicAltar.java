package com.civilcraft.items.station;

import com.civilcraft.CivilCraft;
import com.civilcraft.core.Tasks;
import com.civilcraft.core.text.Txt;
import com.civilcraft.economy.MarketMakerService;
import com.civilcraft.items.Gates;
import com.civilcraft.items.Recipe;
import com.civilcraft.items.Tooltips;
import com.civilcraft.vfx.Beam;
import com.civilcraft.vfx.Billboard;
import com.civilcraft.vfx.Burst;
import com.civilcraft.vfx.Displays;
import com.civilcraft.vfx.FloatingItem;
import com.civilcraft.vfx.Scene;
import com.civilcraft.vfx.SceneVfx;
import com.civilcraft.vfx.Sfx;
import com.civilcraft.vfx.Xf;
import com.civilcraft.world.station.Dressing;
import com.civilcraft.world.station.Station;
import com.civilcraft.world.station.StationType;
import com.civilcraft.world.station.StationTypes;
import eu.pb4.polymer.virtualentity.api.elements.ItemDisplayElement;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;

/**
 * The Runic Altar: every recipe of the altar station and every in-place upgrade, done by hand. The crafter places the
 * base item (or the first ingredient) in the middle, then an ingredient per pedestal; when the last one lands a short
 * ritual runs and the result floats above the altar until they take it. Everything held is saved with the station.
 */
public final class RunicAltar {
	private static final int RITUAL_TICKS = 75;
	private static final int SYNC_TICKS = 5;
	private static final int RITUAL_COLOUR = 0xB070FF;
	private static final double RING_RADIUS = 1.5;
	private static final double RING_HEIGHT = 0.55;
	private static final double CENTRE_HEIGHT = 1.3;

	/** Stations whose ritual is playing, by station id, until this server tick. Visual only: the result is already saved. */
	private static final Map<UUID, Long> RITUAL_UNTIL = new HashMap<>();

	/** What the displays of one loaded altar currently show, so unchanged state costs no packets. */
	private static final class View {
		String signature;
		boolean ritual;
	}

	private RunicAltar() {
	}

	public static void init() {
		StationTypes.register(StationType.of("runic_altar", "&5Runic Altar")
			.block(Blocks.ENCHANTING_TABLE)
			.prompt("Craft")
			.dress(RunicAltar::dress)
			.onUse(RunicAltar::use)
			.tick(RunicAltar::tick)
			.onPickUp(RunicAltar::pickUp));
		ServerLifecycleEvents.SERVER_STOPPED.register(server -> RITUAL_UNTIL.clear());
	}

	private static void dress(Scene host, Station station) {
		FloatingItem centre = Dressing.floatingItem(host, ItemStack.EMPTY, CENTRE_HEIGHT);
		Billboard board = Dressing.label(host, 2.6, lines(new AltarState(), false));
		ItemDisplayElement[] ring = new ItemDisplayElement[AltarState.PEDESTALS];
		for (int i = 0; i < ring.length; i++) {
			ring[i] = host.add(Displays.fullBright(Displays.item(ItemStack.EMPTY, spot(i, ring.length, 0))));
		}
		View view = new View();
		host.every(SYNC_TICKS, () -> sync(host, station, view, centre, board, ring));
	}

	private static void sync(Scene host, Station station, View view, FloatingItem centre, Billboard board, ItemDisplayElement[] ring) {
		boolean ritual = ritualRunning(station);
		String saved = station.get("state");
		String signature = (saved == null ? "" : saved) + (ritual ? "!" : "");
		if (signature.equals(view.signature)) {
			return;
		}
		view.signature = signature;
		AltarState state;
		try {
			state = AltarState.fromJson(saved);
		} catch (RuntimeException e) {
			CivilCraft.LOGGER.error("Unreadable altar at {}", station.pos, e);
			return;
		}
		centre.setItem(ritual ? ItemStack.EMPTY : state.hasResult() ? state.result() : state.centre());
		for (int i = 0; i < ring.length; i++) {
			ring[i].setItem(ritual ? ItemStack.EMPTY : state.pedestal(i));
		}
		host.touch();
		board.setLines(lines(state, ritual));
		if (view.ritual && !ritual && state.hasResult()) {
			centre.flash(RITUAL_COLOUR);
		}
		view.ritual = ritual;
	}

	private static List<Component> lines(AltarState state, boolean ritual) {
		List<Component> lines = new ArrayList<>();
		lines.add(Txt.of("&5&lRunic Altar"));
		lines.add(Txt.of("&8Unclassified Apparatus"));
		if (ritual) {
			lines.add(Txt.of("&dThe runes awaken..."));
		} else if (state.idle()) {
			lines.add(Txt.of("&7Right-click with an item"));
			lines.add(Txt.of("&7to craft or upgrade"));
		} else if (state.hasResult()) {
			lines.add(Txt.of("&aComplete: ").copy().append(Tooltips.name(state.result())));
			lines.add(Txt.of("&7Right-click to take it"));
		} else {
			Recipe recipe = state.recipe();
			if (recipe == null) {
				lines.add(Txt.of("&cUnknown recipe"));
				lines.add(Txt.of("&7Sneak + right-click to get your items back"));
			} else {
				lines.add(Txt.of(RecipePick.title(recipe)));
				lines.add(Txt.of("&7Still needed:"));
				for (Recipe.Ingredient in : state.remaining()) {
					lines.add(Txt.of("&f" + in.count() + "x &7" + RecipePick.nameOf(in.id())));
				}
				lines.add(Txt.of("&8Sneak + right-click: take back"));
			}
		}
		if (!state.idle()) {
			lines.add(Txt.of("&8Crafter: " + Sessions.nameOf(state.owner())));
		}
		return lines;
	}

	private static void use(ServerPlayer player, Station station) {
		AltarState state = load(station);
		if (state.idle()) {
			start(player, station, state);
			return;
		}
		if (!player.getUUID().equals(state.owner())) {
			Txt.actionBar(player, "&cIn use by " + Sessions.nameOf(state.owner()));
			return;
		}
		if (ritualRunning(station)) {
			Txt.actionBar(player, "&dThe ritual is not over yet");
		} else if (player.isShiftKeyDown()) {
			giveBack(player, station, state);
		} else if (state.hasResult()) {
			ItemStack made = state.takeResult();
			save(station, state);
			StationItems.give(player, made);
			Txt.actionBar(player, "&aTaken");
		} else if (state.ready()) {
			complete(player, station, state);
		} else if (!player.getMainHandItem().isEmpty()) {
			addIngredient(player, station, state);
		} else {
			Txt.send(player, "&5Altar &8| &7Still needed: " + needed(state));
		}
	}

	private static void start(ServerPlayer player, Station station, AltarState state) {
		ItemStack held = player.getMainHandItem();
		if (held.isEmpty()) {
			Txt.actionBar(player, "&7Hold the item to craft or upgrade, or its first ingredient");
			return;
		}
		List<Recipe> fits = AltarState.candidates(held);
		if (fits.isEmpty()) {
			Txt.actionBar(player, "&cNothing at the altar uses that");
			return;
		}
		List<Recipe> open = fits.stream().filter(recipe -> Gates.open(player, recipe)).toList();
		if (open.isEmpty()) {
			Txt.send(player, "&cLocked. " + firstLock(player, fits.getFirst()));
		} else if (open.size() == 1) {
			begin(player, station, open.getFirst());
		} else {
			new RecipePick(player, open, recipe -> begin(player, station, recipe)).open();
		}
	}

	/** Starts the chosen recipe; the state is read again because a menu click can come later than the first one. */
	private static void begin(ServerPlayer player, Station station, Recipe recipe) {
		AltarState state = load(station);
		if (!state.idle()) {
			Txt.actionBar(player, "&cIn use by " + Sessions.nameOf(state.owner()));
		} else if (!state.begin(player.getUUID(), recipe, player.getMainHandItem(), System.currentTimeMillis())) {
			Txt.actionBar(player, "&cThat item does not fit any more");
		} else {
			save(station, state);
			Sfx.play(level(station), station.anchor(), SoundEvents.ENCHANTMENT_TABLE_USE, 0.8f, 1.2f);
			Txt.send(player, "&5Altar &8| &7Place on the pedestals: " + needed(state));
			if (state.ready()) {
				complete(player, station, state);
			}
		}
	}

	private static void addIngredient(ServerPlayer player, Station station, AltarState state) {
		ItemStack held = player.getMainHandItem();
		switch (state.add(held, System.currentTimeMillis())) {
			case PLACED -> {
				save(station, state);
				Sfx.play(level(station), station.anchor(), SoundEvents.AMETHYST_BLOCK_PLACE, 1f, 1.1f);
				if (state.ready()) {
					complete(player, station, state);
				}
			}
			case NOT_NEEDED -> Txt.actionBar(player, "&cThe altar does not need that");
			case TOO_FEW -> Txt.actionBar(player, "&cYou need " + state.shortBy(held) + " of that");
		}
	}

	private static void complete(ServerPlayer player, Station station, AltarState state) {
		Recipe recipe = state.recipe();
		if (recipe == null || !Gates.open(player, recipe)) {
			Txt.send(player, "&cThe runes stay dark. " + (recipe == null ? "" : firstLock(player, recipe)));
			return;
		}
		// The pedestals are emptied by finish(), and an upgrade's base item stays hidden until the ritual is over.
		List<ItemStack> flying = new ArrayList<>();
		for (int i = 0; i < AltarState.PEDESTALS; i++) {
			flying.add(state.pedestal(i).copy());
		}
		if (!recipe.isUpgrade()) {
			flying.add(state.centre().copy());
		}
		flying.removeIf(ItemStack::isEmpty);
		state.finish(System.currentTimeMillis());
		save(station, state);
		RITUAL_UNTIL.put(station.id, Tasks.tick() + RITUAL_TICKS);
		MarketMakerService.pulse("altar_crafts", 1);
		ritual(level(station), station.anchor(), flying);
		Txt.actionBar(player, "&dThe ritual begins");
	}

	private static void ritual(ServerLevel level, Vec3 anchor, List<ItemStack> items) {
		int n = items.size();
		Scene scene = Scene.at(level, anchor).budget(SceneVfx.Kind.COSMETIC, n);
		List<ItemDisplayElement> flying = new ArrayList<>();
		for (int i = 0; i < n; i++) {
			flying.add(scene.add(Displays.fullBright(Displays.item(items.get(i), spot(i, n, 0)))));
		}
		Vec3 heart = anchor.add(0, CENTRE_HEIGHT, 0);
		Sfx.play(level, anchor, SoundEvents.ENCHANTMENT_TABLE_USE, 1.2f, 0.7f);
		for (int stage = 1; stage <= 3; stage++) {
			int s = stage;
			scene.at(1 + 15 * (stage - 1), () -> {
				for (int i = 0; i < n; i++) {
					scene.tween(flying.get(i), spot(i, n, s), 15);
				}
				Sfx.helix(level, anchor.add(0, 0.3, 0), 1.6 - 0.4 * s, 1.4, 1.5, ParticleTypes.ENCHANT, 40);
				Sfx.play(level, anchor, SoundEvents.AMETHYST_BLOCK_CHIME, 1f, 0.8f + 0.2f * s);
			});
		}
		scene.at(46, () -> {
			for (int i = 0; i < n; i++) {
				scene.tween(flying.get(i), Xf.at(0, CENTRE_HEIGHT, 0).scale(0.05f), 8);
			}
		});
		scene.at(55, () -> Beam.fire(level, heart.add(0, -0.4, 0), heart.add(0, 8, 0), new Beam.Options(RITUAL_COLOUR, 0.5f, 16, true)));
		scene.at(57, () -> {
			if (n > 0) {
				Burst.sphere(level, heart, 2.2, items.getFirst(), new Burst.Options(18, 4, 2, 6, 0.5f));
			}
			Sfx.burst(level, heart, ParticleTypes.END_ROD, 50, 0.35);
			Sfx.burst(level, heart, ParticleTypes.WITCH, 30, 0.5);
			Sfx.risingChime(level, anchor, 6, 3, 0.7f);
		});
		scene.lifetime(RITUAL_TICKS - 5).start();
	}

	/** Where item {@code i} of {@code n} floats: a ring at first, spiralling inward and upward over three stages. */
	private static Xf spot(int i, int n, int stage) {
		double angle = Math.PI * 2 * i / Math.max(1, n) + Math.toRadians(120.0 * stage);
		double radius = RING_RADIUS - 0.4 * stage;
		return Xf.at(Math.cos(angle) * radius, RING_HEIGHT + 0.3 * stage, Math.sin(angle) * radius).scale(0.45f - 0.08f * stage);
	}

	private static void giveBack(ServerPlayer player, Station station, AltarState state) {
		List<ItemStack> back = state.cancel();
		save(station, state);
		back.forEach(stack -> StationItems.give(player, stack));
		Txt.actionBar(player, "&7Everything returned");
	}

	/** Once a second: a session left alone for a long time goes back to its owner if they are online. */
	private static void tick(Station station) {
		ServerPlayer owner = Sessions.expiredOwner(station);
		if (owner != null) {
			giveBack(owner, station, load(station));
		}
	}

	private static void pickUp(ServerPlayer by, Station station) {
		AltarState state = load(station);
		ServerPlayer receiver = Sessions.receiver(state.owner(), by);
		state.cancel().forEach(stack -> StationItems.give(receiver, stack));
		RITUAL_UNTIL.remove(station.id);
	}

	private static String needed(AltarState state) {
		List<String> parts = new ArrayList<>();
		for (Recipe.Ingredient in : state.remaining()) {
			parts.add("&f" + in.count() + "x &7" + RecipePick.nameOf(in.id()));
		}
		return parts.isEmpty() ? "&anothing more" : String.join("&7, ", parts);
	}

	private static String firstLock(ServerPlayer player, Recipe recipe) {
		for (Recipe.Gate gate : recipe.gates()) {
			if (!Gates.open(player, gate)) {
				return Gates.describe(gate);
			}
		}
		return "";
	}

	private static boolean ritualRunning(Station station) {
		Long until = RITUAL_UNTIL.get(station.id);
		return until != null && Tasks.tick() < until;
	}

	private static AltarState load(Station station) {
		return AltarState.fromJson(station.get("state"));
	}

	private static void save(Station station, AltarState state) {
		Sessions.save(station, state.idle() ? "" : state.toJson(), state.owner(), state.touched());
	}

	private static ServerLevel level(Station station) {
		return Tasks.server().getLevel(station.dimension);
	}
}
