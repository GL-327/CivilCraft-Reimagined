package com.civilcraft.world.copies;

import com.civilcraft.core.Tasks;
import com.civilcraft.core.text.Txt;
import com.civilcraft.research.Research;
import com.civilcraft.vfx.Clickable;
import com.civilcraft.vfx.Scene;
import com.civilcraft.vfx.SceneVfx;
import com.civilcraft.vfx.Sfx;
import com.civilcraft.world.capitol.Capitol;
import com.civilcraft.world.copies.land.Noise;
import com.civilcraft.world.protect.Protection;
import com.civilcraft.world.station.Dressing;
import com.civilcraft.world.structure.StructureSpec;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/**
 * The tunnels. Broken ones stand in the wild of the server world, every copy has one where people come out, and every copy has
 * one in its boss's place that leads on down. A broken tunnel is repaired once, for everybody.
 */
public final class Gates {
	enum Kind {
		/** In the wild of the server world. */
		WILD,
		/** Where people come out in a copy. */
		ARRIVAL,
		/** The way down out of a copy. */
		DOWN
	}

	/** A tunnel somebody is standing at. */
	record Gate(Kind kind, @Nullable Copy copy, @Nullable String cell) {
		boolean repaired() {
			return switch (kind) {
				case ARRIVAL -> true;
				case DOWN -> !copy.last() && CopyState.world(copy).downRepaired;
				case WILD -> CopyState.STORE.get().wild.get(cell).repaired;
			};
		}

		/** Where it leads when nobody asks for anywhere else. */
		@Nullable Copy onward() {
			return kind == Kind.WILD ? Copies.first() : kind == Kind.DOWN ? Copies.after(copy) : null;
		}
	}

	private static final String SPEC = "broken_tunnel";
	private static final int GRID = 1_500;
	private static final int FIRST_NEAREST = 620;
	private static final int FIRST_FURTHEST = 960;
	private static final int NEVER_NEARER = 600;
	private static final int BUILD_RANGE = 150;
	private static final int SHOW_RANGE = 110;
	private static final int TICK = 40;
	private static final String FIRST = "first";
	/** The research that halves a repair and shows tunnels on the map. */
	public static final String KNOWS_HOW = "copies_1";

	private static final Map<Gate, Scene> SCENES = new HashMap<>();

	private Gates() {
	}

	static void init() {
		ServerLifecycleEvents.SERVER_STARTED.register(server -> Tasks.every(TICK, Gates::tick));
		ServerLifecycleEvents.SERVER_STOPPED.register(server -> SCENES.clear());
	}

	static void opened(Copy copy, ServerLevel level, CopySites sites) {
	}

	static void closed(Copy copy) {
		for (Iterator<Map.Entry<Gate, Scene>> it = SCENES.entrySet().iterator(); it.hasNext(); ) {
			Map.Entry<Gate, Scene> entry = it.next();
			if (entry.getKey().copy() == copy) {
				entry.getValue().stop();
				it.remove();
			}
		}
	}

	private static void tick() {
		ServerLevel overworld = Tasks.server().overworld();
		for (ServerPlayer player : overworld.players()) {
			wildNear(overworld, player);
		}
		for (Map.Entry<String, CopyState.Wild> entry : CopyState.STORE.get().wild.entrySet()) {
			CopyState.Wild wild = entry.getValue();
			if (wild.built) {
				show(overworld, new Gate(Kind.WILD, null, entry.getKey()), new BlockPos(wild.x, wild.y, wild.z));
			}
		}
		for (Copy copy : CopyWorlds.loaded()) {
			ServerLevel level = CopyWorlds.level(copy);
			CopySites sites = CopyWorlds.sites(copy);
			show(level, new Gate(Kind.ARRIVAL, copy, null), sites.arrival());
			// Every one of the boss's places has the way down in it. The first is keyed as it always was.
			for (CopySites.Placed place : sites.bossPlaces()) {
				show(level, new Gate(Kind.DOWN, copy, place.key().equals("boss") ? null : place.key()), place.zone("tunnel"));
			}
		}
	}

	/** Puts a tunnel's light and its click box up while somebody is near enough to see it, and takes them down again after. */
	private static void show(ServerLevel level, Gate gate, BlockPos at) {
		boolean near = level.players().stream().anyMatch(player -> Math.hypot(player.getX() - at.getX(), player.getZ() - at.getZ()) < SHOW_RANGE);
		Scene scene = SCENES.get(gate);
		if (scene != null && (!near || scene.isEnded())) {
			scene.stop();
			SCENES.remove(gate);
			scene = null;
		}
		if (near && scene == null && level.isLoaded(at)) {
			Scene host = Scene.at(level, Vec3.atBottomCenterOf(at)).budget(SceneVfx.Kind.ESSENTIAL, 16);
			boolean open = gate.repaired();
			int colour = !open ? 0x3A3A44 : gate.copy() == null ? 0x8A5CFF : gate.copy().colour;
			Gateway.build(host, colour, 0.6f, open);
			Clickable.attach(host, 2.8f, 4.6f, (player, attack) -> new GateMenu(player, gate, at).open());
			Dressing.label(host, 5.1, Txt.of(title(gate))).scale(2.5f);
			SCENES.put(gate, host.start());
		}
	}

	/** Draws a tunnel again after it has changed. A way down is drawn again in every place that has it. */
	static void redraw(Gate gate) {
		if (gate.kind() == Kind.DOWN) {
			SCENES.keySet().stream().filter(each -> each.kind() == Kind.DOWN && each.copy() == gate.copy()).toList().forEach(each -> SCENES.remove(each).stop());
			return;
		}
		Scene scene = SCENES.remove(gate);
		if (scene != null) {
			scene.stop();
		}
	}

	private static String title(Gate gate) {
		if (gate.kind() == Kind.DOWN && gate.copy().last()) {
			return "&8&lLEADS NOWHERE";
		}
		if (!gate.repaired()) {
			return "&8&lBROKEN TUNNEL";
		}
		String colour = gate.copy() == null ? "&d" : gate.copy().tint();
		return switch (gate.kind()) {
			case WILD -> colour + "&lTUNNEL";
			case ARRIVAL -> colour + "&l" + gate.copy().name.toUpperCase(java.util.Locale.ROOT) + " &7" + (gate.copy().uncounted() ? "no reading" : "copy " + gate.copy().number);
			case DOWN -> colour + "&lTHE WAY DOWN";
		};
	}

	static Cost repairs(Gate gate, ServerPlayer player) {
		Cost cost = new Cost();
		if (gate.kind() == Kind.DOWN) {
			List<Copy.Ore> ores = gate.copy().ores();
			cost.with(ores.get(0).pureId(), 8).with(ores.get(1).pureId(), 6).with(ores.get(2).pureId(), 4);
		} else {
			cost.with("minecraft:iron_ingot", 32).with("minecraft:redstone", 24).with("raw_kerrite", 12);
		}
		return Research.unlocked(player, KNOWS_HOW) ? cost.eased() : cost;
	}

	/** Why this person cannot repair it yet, or null. */
	static @Nullable String barred(Gate gate, ServerPlayer player) {
		if (gate.kind() == Kind.DOWN && gate.copy().last()) {
			return "There is nothing to mend it to.";
		}
		return gate.kind() == Kind.DOWN && !CopyLog.hasBeaten(player, gate.copy()) && !player.isCreative() ? "What guards it has to fall first." : null;
	}

	static void repair(Gate gate, ServerPlayer player, BlockPos at) {
		if (gate.repaired() || barred(gate, player) != null || !repairs(gate, player).take(player)) {
			return;
		}
		if (gate.kind() == Kind.DOWN) {
			CopyState.world(gate.copy()).downRepaired = true;
		} else {
			CopyState.Wild wild = CopyState.STORE.get().wild.get(gate.cell());
			wild.repaired = true;
			wild.by = player.getGameProfile().name();
		}
		CopyState.changed();
		redraw(gate);
		Vec3 middle = Vec3.atBottomCenterOf(at).add(0, 2, 0);
		Sfx.play(player.level(), middle, SoundEvents.BEACON_ACTIVATE, 1.4f, 0.6f);
		Sfx.risingChime(player.level(), middle, 6, 3, 0.6f);
		Copy to = gate.onward();
		Txt.broadcast("&f" + player.getGameProfile().name() + " &7repaired a tunnel to &f" + (to == null ? "nowhere" : "copy " + to.number) + "&7. It is open to anyone who may go there.");
	}

	// ------------------------------------------------------------------ the wild ones

	/** Where the tunnel of one square of the grid stands, or null when that is too near the Capitol. */
	private static BlockPos spot(long seed, int cx, int cz) {
		long hash = Noise.hash(seed ^ 0x7A11L, cx, cz);
		return new BlockPos((int) ((cx + 0.15 + 0.7 * Noise.unit(hash)) * GRID), 0, (int) ((cz + 0.15 + 0.7 * Noise.unit(Noise.mix(hash + 1))) * GRID));
	}

	/** The one everybody can count on: between 620 and 960 blocks from the Capitol. */
	private static BlockPos first(long seed) {
		BlockPos centre = Capitol.center();
		double angle = Noise.unit(Noise.hash(seed, 5, 9)) * Math.PI * 2, far = FIRST_NEAREST + (FIRST_FURTHEST - FIRST_NEAREST) * Noise.unit(Noise.hash(seed, 6, 9));
		return centre.offset((int) (Math.cos(angle) * far), 0, (int) (Math.sin(angle) * far));
	}

	private static void wildNear(ServerLevel level, ServerPlayer player) {
		long seed = level.getSeed();
		raise(level, player, FIRST, first(seed));
		int cx = Math.floorDiv(player.getBlockX(), GRID), cz = Math.floorDiv(player.getBlockZ(), GRID);
		for (int i = cx - 1; i <= cx + 1; i++) {
			for (int j = cz - 1; j <= cz + 1; j++) {
				BlockPos at = spot(seed, i, j);
				if (Math.hypot(at.getX() - Capitol.center().getX(), at.getZ() - Capitol.center().getZ()) > NEVER_NEARER) {
					raise(level, player, i + "," + j, at);
				}
			}
		}
	}

	/** Builds the tunnel once its ground is loaded, on the driest and flattest spot close by, and never on somebody's land. */
	private static void raise(ServerLevel level, ServerPlayer player, String cell, BlockPos around) {
		CopyState.Wild wild = CopyState.STORE.get().wild.get(cell);
		if (wild != null && wild.built || Math.hypot(player.getX() - around.getX(), player.getZ() - around.getZ()) > BUILD_RANGE) {
			return;
		}
		StructureSpec spec = StructureSpec.load(SPEC);
		if (spec == null) {
			return;
		}
		BlockPos best = null;
		int bestScore = Integer.MAX_VALUE, half = spec.sizeX() / 2 + 1;
		for (int dx = -32; dx <= 32; dx += 16) {
			for (int dz = -32; dz <= 32; dz += 16) {
				int x = around.getX() + dx, z = around.getZ() + dz, low = Integer.MAX_VALUE, high = Integer.MIN_VALUE;
				boolean fine = true;
				for (int sx = -half; sx <= half && fine; sx += half) {
					for (int sz = -half; sz <= half && fine; sz += half) {
						BlockPos at = new BlockPos(x + sx, 64, z + sz);
						if (!level.isLoaded(at)) {
							fine = false;
							break;
						}
						int y = level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, at.getX(), at.getZ());
						fine = level.getFluidState(new BlockPos(at.getX(), y - 1, at.getZ())).isEmpty() && Protection.allow(player, Protection.Action.BREAK, at.atY(y));
						low = Math.min(low, y);
						high = Math.max(high, y);
					}
				}
				if (fine && high - low < bestScore) {
					bestScore = high - low;
					best = new BlockPos(x, level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x, z), z);
				}
			}
		}
		if (best == null || bestScore > 14) {
			return;
		}
		int rotation = Math.floorMod(around.getX() * 31 + around.getZ(), 4);
		CopySites.Placed placed = new CopySites.Placed(cell, "Broken tunnel", spec, best.getX() - spec.sizeX() / 2, best.getY() - 1, best.getZ() - spec.sizeZ() / 2, rotation, List.of());
		for (int x = placed.x() >> 4; x <= placed.x() + placed.width() >> 4; x++) {
			for (int z = placed.z() >> 4; z <= placed.z() + placed.depth() >> 4; z++) {
				CopySites.build(level, new ChunkPos(x, z), placed, Blk.of("stone"), false, level.getSeed());
			}
		}
		BlockPos gate = placed.zone("tunnel");
		wild = new CopyState.Wild();
		wild.x = gate.getX();
		wild.y = gate.getY();
		wild.z = gate.getZ();
		wild.built = true;
		CopyState.STORE.get().wild.put(cell, wild);
		CopyState.changed();
	}

	/** A tunnel's place for the map. */
	public record Pin(double x, double z, boolean repaired) {
	}

	/** Tunnels to mark for somebody who knows how to look: the ones that stand and the nearest one that does not yet. */
	public static List<Pin> pins(ServerPlayer player) {
		List<Pin> pins = new ArrayList<>();
		if (player.level() != Tasks.server().overworld()) {
			Copy copy = Copies.of(player.level());
			if (copy != null && CopyWorlds.isOpen(copy)) {
				BlockPos arrival = CopyWorlds.sites(copy).arrival();
				pins.add(new Pin(arrival.getX(), arrival.getZ(), true));
				if (Research.unlocked(player, KNOWS_HOW)) {
					for (CopySites.Placed boss : CopyWorlds.sites(copy).bossPlaces()) {
						pins.add(new Pin(boss.middleX(), boss.middleZ(), CopyState.world(copy).downRepaired));
					}
				}
			}
			return pins;
		}
		boolean knows = Research.unlocked(player, KNOWS_HOW);
		Map<String, CopyState.Wild> wild = CopyState.STORE.get().wild;
		wild.values().forEach(each -> {
			if (each.built && (knows || each.repaired)) {
				pins.add(new Pin(each.x, each.z, each.repaired));
			}
		});
		if (knows && (wild.get(FIRST) == null || !wild.get(FIRST).built)) {
			BlockPos first = first(player.level().getSeed());
			pins.add(new Pin(first.getX(), first.getZ(), false));
		}
		return pins;
	}

	/** Where the first tunnel stands or will stand, for the guide and for admins. */
	public static BlockPos firstTunnel() {
		CopyState.Wild wild = CopyState.STORE.get().wild.get(FIRST);
		return wild != null && wild.built ? new BlockPos(wild.x, wild.y, wild.z) : first(Tasks.server().overworld().getSeed());
	}
}
