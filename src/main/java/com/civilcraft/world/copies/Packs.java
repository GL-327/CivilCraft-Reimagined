package com.civilcraft.world.copies;

import com.civilcraft.core.Tasks;
import com.civilcraft.core.text.Txt;
import com.civilcraft.mobs.MobTiers;
import com.civilcraft.mobs.MobType;
import com.civilcraft.mobs.Mobs;
import com.civilcraft.world.protect.Protection;
import com.civilcraft.world.tunnel.CopyMobs;
import java.util.List;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.level.gamerules.GameRules;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/**
 * What lives in a copy. Round each person there is always a handful of the copy's own creatures, more the deeper it is and more
 * again once the place has noticed them. Structures have their own people, who come out the first time somebody walks up.
 */
final class Packs {
	static final String TAG = "cc_copy_local";
	static final String HUNTER_TAG = "cc_copy_hunter";
	private static final int PERIOD = 30;
	private static final double NEAREST = 18;
	private static final double FURTHEST = 42;
	private static final double COUNTED = 52;
	private static final double FORGOTTEN = 96;
	private static final int GUARD_RANGE = 30;
	/** How far under somebody in the air the ground may be and still have something walking on it. */
	private static final int BELOW = 70;

	private Packs() {
	}

	static void init() {
		ServerLifecycleEvents.SERVER_STARTED.register(server -> {
			Tasks.every(PERIOD, Packs::tick);
			Tasks.every(20, Packs::breathe);
		});
	}

	static int crowd(Copy copy, boolean watched) {
		return 9 + (int) Math.round(9 * copy.depth()) + (watched ? 4 : 0);
	}

	private static void breathe() {
		for (ServerPlayer player : Tasks.server().getPlayerList().getPlayers()) {
			Copy copy = Copies.of(player.level());
			if (copy != null && player.isAlive() && !player.isSpectator()) {
				copy.breathe(player, player.level());
			}
		}
		for (ServerPlayer player : Tasks.server().getPlayerList().getPlayers()) {
			if (player.isAlive() && !player.isSpectator() && Tasks.tick() % Kit.CHARM_PERIOD == 0) {
				Kit.tickCharms(player);
			}
		}
	}

	private static void tick() {
		for (Copy copy : CopyWorlds.loaded()) {
			ServerLevel level = CopyWorlds.level(copy);
			for (ServerPlayer player : List.copyOf(level.players())) {
				if (player.isSpectator()) {
					continue;
				}
				sites(copy, level, player);
				// Somebody in creative sees what lives here too. Nothing here goes after them, the same as at home.
				if (copy.locals().isEmpty() || !level.getGameRules().get(GameRules.SPAWN_MOBS) || BossPlaces.fight(copy) != null) {
					continue;
				}
				List<Mob> near = level.getEntitiesOfClass(Mob.class, new AABB(player.blockPosition()).inflate(FORGOTTEN), mob -> mob.entityTags().contains(TAG));
				near.stream().filter(mob -> mob.distanceTo(player) > FORGOTTEN - 8 && mob.getTarget() == null && !mob.isPersistenceRequired())
					.forEach(Mob::discard);
				// Counted across the ground, so the ones far below somebody flying are not made again and again.
				long counted = near.stream().filter(mob -> Math.hypot(mob.getX() - player.getX(), mob.getZ() - player.getZ()) < COUNTED).count();
				int wanted = crowd(copy, Notice.watched(player));
				for (int i = counted * 2 < wanted ? 2 : 1; i > 0 && counted < wanted; i--, counted++) {
					one(copy, level, player);
				}
			}
		}
	}

	private static void one(Copy copy, ServerLevel level, ServerPlayer player) {
		RandomSource random = player.getRandom();
		int total = copy.locals().stream().mapToInt(Copy.Local::weight).sum(), roll = random.nextInt(total);
		MobType type = copy.locals().getLast().type();
		for (Copy.Local local : copy.locals()) {
			if ((roll -= local.weight()) < 0) {
				type = local.type();
				break;
			}
		}
		for (int i = 0; i < 6; i++) {
			double angle = random.nextDouble() * Math.PI * 2, far = NEAREST + random.nextDouble() * (FURTHEST - NEAREST);
			int x = (int) (player.getX() + Math.cos(angle) * far), z = (int) (player.getZ() + Math.sin(angle) * far);
			BlockPos spot = standable(level, x, player.getBlockY(), z);
			if (spot == null || !Protection.allowsSpawn(level, spot) || CopyWorlds.sites(copy).arrival().closerThan(spot, 24)) {
				continue;
			}
			double chance = 0.05 + 0.3 * copy.depth() + (Notice.watched(player) ? 0.15 : 0);
			int ceiling = 1 + (int) Math.round(6 * copy.depth());
			// A deep copy's creatures are high level, and high level ones are never plain.
			int tier = Math.min(ceiling, com.civilcraft.mobs.MobTiers.floorTier(copy.mobLevel()));
			while (tier < ceiling && random.nextDouble() < chance) {
				tier++;
			}
			int number = (int) Double.parseDouble(copy.number);
			if (!copy.uncounted() && random.nextInt(5) == 0) {
				// Something that strayed in from another copy and came through wrong.
				CopyMobs.pick(number, random).spawn(level, spot, EntitySpawnReason.NATURAL);
				return;
			}
			spawn(copy, type, level, Vec3.atBottomCenterOf(spot), tier, 1);
			return;
		}
	}

	/** Ground near somebody's own height, or the open surface when they are on it. */
	static BlockPos standable(ServerLevel level, int x, int y, int z) {
		if (!level.hasChunk(x >> 4, z >> 4)) {
			return null;
		}
		int top = level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x, z);
		if (top - y <= 20 && y - top <= BELOW && fits(level, new BlockPos(x, top, z))) {
			return new BlockPos(x, top, z);
		}
		for (int dy = 6; dy >= -8; dy--) {
			BlockPos pos = new BlockPos(x, y + dy, z);
			if (fits(level, pos)) {
				return pos;
			}
		}
		return null;
	}

	private static boolean fits(ServerLevel level, BlockPos pos) {
		return level.getBlockState(pos).getCollisionShape(level, pos).isEmpty() && level.getBlockState(pos.above()).isAir() && level.getFluidState(pos).isEmpty()
			&& level.getBlockState(pos.below()).isFaceSturdy(level, pos.below(), Direction.UP);
	}

	/** One of the copy's creatures at the copy's level. {@code tough} multiplies its health. Its type gives health and damage as a vanilla mob's. */
	static Mob spawn(Copy copy, MobType type, ServerLevel level, Vec3 at, int tier, double tough) {
		int mobLevel = Math.max(1, copy.mobLevel() + level.getRandom().nextInt(5) - 2);
		Mob mob = Mobs.spawnConfigured(type, level, at, mobLevel, tier, MobTiers.maxHp(type.maxHp(), mobLevel, tier) * tough, type.damage(), type.scale());
		mob.addTag(TAG);
		return mob;
	}

	/** Names a structure to somebody who walks up to it for the first time, and lets its people out. */
	private static void sites(Copy copy, ServerLevel level, ServerPlayer player) {
		for (CopySites.Placed placed : CopyWorlds.sites(copy).near(player.getBlockX(), player.getBlockZ(), 80)) {
			double reach = Math.max(placed.width(), placed.depth()) / 2.0;
			double off = Math.hypot(placed.middleX() - player.getX(), placed.middleZ() - player.getZ()) - reach;
			if (off < 10) {
				CopyLog log = CopyLog.of(player);
				if (log.found.add(copy.number + ":" + placed.name())) {
					CopyLog.changed(player);
					Txt.title(player, "", "&f" + placed.name(), 10, 50, 20);
				}
			}
			if (off < GUARD_RANGE && !placed.guards().isEmpty()
				&& CopyState.world(copy).guarded.putIfAbsent(placed.key(), System.currentTimeMillis()) == null) {
				CopyState.changed();
				guard(copy, level, placed);
			}
		}
	}

	private static void guard(Copy copy, ServerLevel level, CopySites.Placed placed) {
		int i = 0;
		for (String id : placed.guards()) {
			MobType type = MobType.byId(id);
			if (type == null) {
				continue;
			}
			double angle = Math.PI * 2 * i++ / placed.guards().size();
			int x = (int) (placed.middleX() + Math.cos(angle) * placed.width() * 0.3), z = (int) (placed.middleZ() + Math.sin(angle) * placed.depth() * 0.3);
			BlockPos spot = standable(level, x, placed.y() + 1, z);
			Mob mob = spawn(copy, type, level, Vec3.atBottomCenterOf(spot != null ? spot : Landing.surface(level, x, z)), 2, 1.5);
			mob.setPersistenceRequired();
		}
	}
}
