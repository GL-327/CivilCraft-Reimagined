package com.civilcraft.world.tunnel;

import com.civilcraft.core.Tasks;
import com.civilcraft.world.protect.Protection;
import java.util.List;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.RandomSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.level.gamerules.GameRules;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.AABB;

/**
 * The copies are crowded. Around each player in one there is always a pack of things that came through, more the deeper the
 * copy, day or night, on the surface or below it. They roll their level and their faults like any other wild mob there.
 * Copy 101 has none of this: it mends whoever stands in it.
 */
final class CopySpawns {
	private static final int PERIOD = 40;
	private static final double COUNT_RANGE = 40;
	private static final int NEAREST = 16;
	private static final int FURTHEST = 34;
	private static final int TRIES = 6;
	/** Which kinds come through, from the shallowest copy they appear in. */
	private record Kind(EntityType<? extends Monster> type, int from, int weight) {
	}

	private static final List<Kind> KINDS = List.of(
		new Kind(EntityTypes.ZOMBIE, 1, 10), new Kind(EntityTypes.SKELETON, 1, 8), new Kind(EntityTypes.SPIDER, 1, 7),
		new Kind(EntityTypes.CREEPER, 1, 5), new Kind(EntityTypes.HUSK, 15, 5), new Kind(EntityTypes.STRAY, 20, 5),
		new Kind(EntityTypes.CAVE_SPIDER, 25, 4), new Kind(EntityTypes.WITCH, 30, 3), new Kind(EntityTypes.ENDERMAN, 35, 3),
		new Kind(EntityTypes.BOGGED, 45, 4), new Kind(EntityTypes.PILLAGER, 55, 3), new Kind(EntityTypes.VINDICATOR, 70, 2));

	private CopySpawns() {
	}

	static void init() {
		ServerLifecycleEvents.SERVER_STARTED.register(server -> Tasks.every(PERIOD, CopySpawns::tick));
	}

	/** How many monsters a copy keeps around one player: 6 in copy 1, 22 in copy 100. */
	static int crowd(int copy) {
		return 6 + (int) Math.round(Math.min(copy, Depth.LAST_OPEN) * 0.16);
	}

	private static void tick() {
		for (ServerPlayer player : Tasks.server().getPlayerList().getPlayers()) {
			if (!(player.level() instanceof ServerLevel level) || player.isSpectator()) {
				continue;
			}
			int copy = Tunnel.copyNumber(level);
			if (copy == 0) {
				continue;
			}
			if (Depth.heaven(copy)) {
				player.addEffect(new MobEffectInstance(MobEffects.REGENERATION, PERIOD + 20, 0, true, false));
				continue;
			}
			if (player.isCreative() || !level.getGameRules().get(GameRules.SPAWN_MOBS)) {
				continue;
			}
			int near = level.getEntitiesOfClass(Monster.class, new AABB(player.blockPosition()).inflate(COUNT_RANGE)).size();
			int missing = crowd(copy) - near;
			if (missing > 0) {
				spawnNear(level, player, copy, missing > 5 ? 2 : 1);
			}
		}
	}

	private static void spawnNear(ServerLevel level, ServerPlayer player, int copy, int count) {
		RandomSource random = player.getRandom();
		int surface = level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, player.getBlockX(), player.getBlockZ());
		boolean below = player.getY() < surface - 10;
		for (int made = 0, tries = 0; made < count && tries < TRIES; tries++) {
			double angle = random.nextDouble() * Math.PI * 2;
			double distance = NEAREST + random.nextDouble() * (FURTHEST - NEAREST);
			int x = player.getBlockX() + (int) Math.round(Math.cos(angle) * distance);
			int z = player.getBlockZ() + (int) Math.round(Math.sin(angle) * distance);
			BlockPos pos = below ? cave(level, x, player.getBlockY(), z) : new BlockPos(x, level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x, z), z);
			if (pos == null || !level.isLoaded(pos) || !standable(level, pos) || !Protection.allowsSpawn(level, pos)) {
				continue;
			}
			if (pick(copy, random).spawn(level, pos, EntitySpawnReason.NATURAL) != null) {
				made++;
			}
		}
	}

	/** Two blocks of air over solid ground near the player's own height, or null. */
	private static BlockPos cave(ServerLevel level, int x, int y, int z) {
		for (int dy = 6; dy >= -6; dy--) {
			BlockPos pos = new BlockPos(x, y + dy, z);
			if (level.isLoaded(pos) && standable(level, pos)) {
				return pos;
			}
		}
		return null;
	}

	private static boolean standable(ServerLevel level, BlockPos pos) {
		return level.getBlockState(pos).isAir() && level.getBlockState(pos.above()).isAir() && level.getFluidState(pos.below()).isEmpty()
			&& level.getBlockState(pos.below()).isFaceSturdy(level, pos.below(), net.minecraft.core.Direction.UP);
	}

	static EntityType<? extends Monster> pick(int copy, RandomSource random) {
		int total = 0;
		for (Kind kind : KINDS) {
			if (copy >= kind.from) {
				total += kind.weight;
			}
		}
		int roll = random.nextInt(total);
		for (Kind kind : KINDS) {
			if (copy >= kind.from && (roll -= kind.weight) < 0) {
				return kind.type;
			}
		}
		return EntityTypes.ZOMBIE;
	}
}
