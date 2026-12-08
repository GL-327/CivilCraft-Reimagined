package com.civilcraft.drius;

import com.civilcraft.core.Perms;
import com.civilcraft.core.Tasks;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.minecraft.commands.Commands;
import com.civilcraft.core.config.Config;
import com.civilcraft.core.hud.ActionBar;
import com.civilcraft.core.player.Profiles;
import com.civilcraft.core.text.Txt;
import com.civilcraft.gather.Gathering;
import com.civilcraft.items.CustomItems;
import com.civilcraft.records.Records;
import com.civilcraft.settlement.Settlements;
import com.civilcraft.vfx.Clickable;
import com.civilcraft.vfx.Displays;
import com.civilcraft.vfx.Scene;
import com.civilcraft.vfx.SceneVfx;
import com.civilcraft.vfx.Xf;
import com.civilcraft.world.miscopy.Miscopy;
import com.civilcraft.world.tunnel.Copies;
import com.civilcraft.world.tunnel.Copies.Handle;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.Set;
import java.util.UUID;
import net.fabricmc.fabric.api.entity.event.v1.ServerPlayerEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.Vec3;

/**
 * The dead of Division 13 and above, lying where they fell. Packet-only: in the home world a body exists because the
 * chunk hashes to one, in a tunnel copy because the copy was handed some when it became ready. Nothing is stored
 * except which home bodies a player has stripped.
 */
final class Fallen {
	private static final int SCAN_TICKS = 40;
	private static final int SCAN_CHUNKS = 3;
	private static final int HOLD_TICKS = 60;
	private static final int CHECK_TICKS = 5;
	private static final double STILL = 0.4;
	private static final double REACH = 3.5;
	private static final int COPY_SPREAD = 40;
	private static final int COPY_TRIES = 12;

	private static final class Body {
		final String key;
		final boolean inCopy;
		final Scene scene;
		/** Players who stripped a copy body. Copies do not outlive a run, so this never reaches a profile. */
		final Set<UUID> stripped = new HashSet<>();

		Body(String key, boolean inCopy, Scene scene) {
			this.key = key;
			this.inCopy = inCopy;
			this.scene = scene;
		}
	}

	private record Copy(Handle handle, List<Body> bodies) {
	}

	private record Hold(Body body, Vec3 from, long since) {
	}

	private static final Map<Long, Body> HOME = new HashMap<>();
	private static final List<Copy> COPIES = new ArrayList<>();
	private static final Map<UUID, Hold> HOLDS = new HashMap<>();
	private static final Random RANDOM = new Random();

	private Fallen() {
	}

	static void init() {
		ServerLifecycleEvents.SERVER_STARTED.register(server -> {
			Tasks.every(SCAN_TICKS, Fallen::scanHome);
			Tasks.every(CHECK_TICKS, Fallen::checkHolds);
		});
		ServerLifecycleEvents.SERVER_STOPPED.register(server -> reset());
		ServerPlayerEvents.LEAVE.register(player -> HOLDS.remove(player.getUUID()));
		// For looking at a body without walking 3,000 blocks to find one. It fades like the ones in a copy do.
		CommandRegistrationCallback.EVENT.register((dispatcher, context, selection) -> dispatcher.register(Commands.literal("cca")
			.then(Commands.literal("drius").requires(Perms.admin()).then(Commands.literal("body").executes(c -> {
				ServerPlayer player = c.getSource().getPlayerOrException();
				lie(player.level(), player.position().add(player.getLookAngle().multiply(2.5, 0, 2.5)), player.getYRot() + 180, "admin:" + player.getUUID(), true);
				return 1;
			})))));
	}

	private static void reset() {
		HOME.values().forEach(body -> body.scene.stop());
		COPIES.forEach(copy -> copy.bodies.forEach(body -> body.scene.stop()));
		HOME.clear();
		COPIES.clear();
		HOLDS.clear();
	}

	// The home world

	private static void scanHome() {
		ServerLevel level = Tasks.server().overworld();
		Config config = Config.get();
		Set<Long> wanted = new HashSet<>();
		for (ServerPlayer player : level.players()) {
			ChunkPos at = player.chunkPosition();
			for (int dx = -SCAN_CHUNKS; dx <= SCAN_CHUNKS; dx++) {
				for (int dz = -SCAN_CHUNKS; dz <= SCAN_CHUNKS; dz++) {
					int cx = at.x() + dx, cz = at.z() + dz;
					if (CorpseRules.hit(cx, cz, config.driusCorpseOdds)) {
						wanted.add(ChunkPos.pack(cx, cz));
					}
				}
			}
		}
		HOME.entrySet().removeIf(entry -> {
			if (wanted.contains(entry.getKey()) && !entry.getValue().scene.isEnded()) {
				return false;
			}
			entry.getValue().scene.stop();
			return true;
		});
		for (long key : wanted) {
			if (!HOME.containsKey(key)) {
				buildHome(level, ChunkPos.unpack(key), config);
			}
		}
	}

	private static void buildHome(ServerLevel level, ChunkPos pos, Config config) {
		LevelChunk chunk = level.getChunkSource().getChunkNow(pos.x(), pos.z());
		if (chunk == null) {
			return;
		}
		int fidelity = Miscopy.fidelity(level, new BlockPos(pos.x() * 16 + 8, 64, pos.z() * 16 + 8));
		CorpseRules.Spot spot = CorpseRules.spot(pos.x(), pos.z(), fidelity, config.driusCorpseOdds, config.driusCorpseFidelity);
		if (spot == null) {
			return;
		}
		int x = pos.x() * 16 + spot.localX(), z = pos.z() * 16 + spot.localZ();
		int top = chunk.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, spot.localX(), spot.localZ());
		BlockPos ground = new BlockPos(x, top - 1, z);
		if (!lyingGround(level, chunk.getBlockState(ground)) || Settlements.at(level, ground) != null) {
			return;
		}
		Body body = lie(level, new Vec3(x + 0.5, top, z + 0.5), spot.yaw(), "h:" + pos.x() + ":" + pos.z(), false);
		HOME.put(pos.pack(), body);
	}

	private static boolean lyingGround(ServerLevel level, BlockState state) {
		return !state.isAir() && state.getFluidState().isEmpty() && !state.is(BlockTags.LEAVES);
	}

	// Tunnel copies

	/** Called once a copy is ready: lays out the fallen of its depth on the ground at random spots. */
	static void copyReady(Handle copy) {
		int count = CorpseRules.copyCount(copy.depth());
		ServerLevel level = copy.level();
		List<Body> bodies = new ArrayList<>(count);
		for (int i = 0; i < count; i++) {
			Vec3 at = copySpot(level, copy.spot());
			if (at != null) {
				bodies.add(lie(level, at, RANDOM.nextFloat() * 360, "c:" + copy.depth() + ":" + i, true));
			}
		}
		COPIES.removeIf(old -> release(old));
		COPIES.add(new Copy(copy, bodies));
	}

	private static boolean release(Copy copy) {
		if (Copies.active().contains(copy.handle)) {
			return false;
		}
		copy.bodies.forEach(body -> body.scene.stop());
		return true;
	}

	private static Vec3 copySpot(ServerLevel level, BlockPos centre) {
		for (int i = 0; i < COPY_TRIES; i++) {
			int x = centre.getX() + RANDOM.nextInt(-COPY_SPREAD, COPY_SPREAD + 1);
			int z = centre.getZ() + RANDOM.nextInt(-COPY_SPREAD, COPY_SPREAD + 1);
			int top = level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x, z);
			if (lyingGround(level, level.getBlockState(new BlockPos(x, top - 1, z)))) {
				return new Vec3(x + 0.5, top, z + 0.5);
			}
		}
		return null;
	}

	// The body

	private static Body lie(ServerLevel level, Vec3 ground, float yaw, String key, boolean inCopy) {
		Scene scene = Scene.at(level, ground).budget(SceneVfx.Kind.COSMETIC, 10);
		if (inCopy) {
			scene.lifetime((Config.get().tunnelWindowMinutes + 2) * 1200);
		}
		part(scene, yaw, -0.16, 0.11, 0.5, 0.26, 0.22, 0.85, 0, 0, Blocks.POLISHED_BLACKSTONE.defaultBlockState());
		part(scene, yaw, 0.17, 0.11, 0.58, 0.26, 0.22, 0.85, 0, 0, Blocks.POLISHED_BLACKSTONE.defaultBlockState());
		part(scene, yaw, -0.16, 0.27, 0.95, 0.28, 0.2, 0.3, 0, 0, Blocks.DEEPSLATE_TILES.defaultBlockState());
		part(scene, yaw, 0.17, 0.27, 1.03, 0.28, 0.2, 0.3, 0, 0, Blocks.DEEPSLATE_TILES.defaultBlockState());
		part(scene, yaw, 0, 0.55, 0.0, 0.52, 0.62, 0.3, -14, 0, Blocks.POLISHED_DEEPSLATE.defaultBlockState());
		part(scene, yaw, 0, 0.58, 0.18, 0.4, 0.34, 0.06, -14, 0, Displays.concrete(0x3A3D45));
		part(scene, yaw, -0.36, 0.3, 0.12, 0.17, 0.58, 0.17, -8, 0, Blocks.DEEPSLATE_TILES.defaultBlockState());
		part(scene, yaw, 0.36, 0.3, 0.3, 0.17, 0.17, 0.62, 0, 0, Blocks.DEEPSLATE_TILES.defaultBlockState());
		part(scene, yaw, 0.05, 1.07, 0.04, 0.32, 0.32, 0.32, -10, 20, Blocks.POLISHED_BLACKSTONE.defaultBlockState());
		part(scene, yaw, 0.03, 1.07, 0.22, 0.24, 0.07, 0.03, -10, 20, Displays.glass(0x2F6BFF));
		Body body = new Body(key, inCopy, scene);
		Clickable.attach(scene, 1.5f, 1.1f, (player, attack) -> start(player, body));
		scene.start();
		return body;
	}

	/** One block of the figure, placed in its own frame (forward is +Z) and turned with the whole figure. */
	private static void part(Scene scene, float yaw, double x, double y, double z, double sx, double sy, double sz, float tilt, float roll, BlockState block) {
		double turn = Math.toRadians(yaw);
		double wx = x * Math.cos(turn) + z * Math.sin(turn);
		double wz = -x * Math.sin(turn) + z * Math.cos(turn);
		Xf xf = Xf.at(wx, y, wz).centered().scale((float) sx, (float) sy, (float) sz).rotY(yaw).rotX(tilt).rotZ(roll);
		scene.add(Displays.skyLit(Displays.block(block, xf)));
	}

	// Salvage

	private static boolean stripped(ServerPlayer player, Body body) {
		return body.inCopy ? body.stripped.contains(player.getUUID()) : Profiles.of(player).get(DriusData.KEY).salvaged.contains(body.key);
	}

	private static void start(ServerPlayer player, Body body) {
		if (stripped(player, body)) {
			ActionBar.flash(player, Txt.of("&7Nothing left to take."), 40);
			return;
		}
		HOLDS.put(player.getUUID(), new Hold(body, player.position(), Tasks.tick()));
		ActionBar.flash(player, Txt.of("&7Salvaging. Hold still."), 20);
	}

	private static void checkHolds() {
		Iterator<Map.Entry<UUID, Hold>> it = HOLDS.entrySet().iterator();
		while (it.hasNext()) {
			Map.Entry<UUID, Hold> entry = it.next();
			Hold hold = entry.getValue();
			ServerPlayer player = Tasks.server().getPlayerList().getPlayer(entry.getKey());
			if (player == null || hold.body.scene.isEnded() || player.level() != hold.body.scene.level()) {
				it.remove();
				continue;
			}
			boolean moved = player.position().subtract(hold.from).horizontalDistance() > STILL;
			if (moved || player.position().distanceTo(hold.body.scene.pos()) > REACH) {
				ActionBar.flash(player, Txt.of("&7Salvage interrupted."), 30);
				it.remove();
				continue;
			}
			long held = Tasks.tick() - hold.since;
			if (held >= HOLD_TICKS) {
				it.remove();
				finish(player, hold.body);
			} else {
				ActionBar.flash(player, Txt.of("&7Salvaging " + Txt.bar(held / (double) HOLD_TICKS, 12, 0x6FA8FF, 0x444444).getString()), 10);
			}
		}
	}

	private static void finish(ServerPlayer player, Body body) {
		if (stripped(player, body)) {
			return;
		}
		if (body.inCopy) {
			body.stripped.add(player.getUUID());
		} else {
			Profiles.of(player).get(DriusData.KEY).salvaged.add(body.key);
			Profiles.of(player).markDirty();
		}
		CorpseRules.Salvage salvage = CorpseRules.salvage(RANDOM, body.inCopy);
		Gathering.give(player, CustomItems.stack("division_scrap", salvage.scrap()));
		String took = salvage.scrap() + " Division Scrap";
		if (salvage.fragment()) {
			Gathering.give(player, CustomItems.stack("drius_core_fragment", 1));
			took += ", 1 Drius Core Fragment";
		}
		Txt.send(player, "&7Salvaged " + took + ".");
		Records.corpse(player);
	}
}
