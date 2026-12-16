package com.civilcraft.world.travel;

import com.civilcraft.core.Tasks;
import com.civilcraft.core.combat.CombatTag;
import com.civilcraft.core.text.Txt;
import com.civilcraft.world.copies.Copies;
import com.civilcraft.world.copies.CopyWorlds;
import java.util.HashMap;
import java.util.Map;
import java.util.OptionalInt;
import java.util.UUID;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.minecraft.commands.Commands;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.VoxelShape;
import com.civilcraft.vfx.Sfx;

/** {@code /top}: from deep underground to the open air straight above, once in a while and never in a fight. */
public final class Top {
	/** Below this height a player is deep enough to ask. */
	public static final int DEPTH = 16;
	public static final int COOLDOWN_TICKS = 3 * 60 * 20;
	/** How far round the column a copy's ground is searched when the column itself has no good spot. */
	private static final int COPY_REACH = 6;

	private static final Map<UUID, Long> READY_AT = new HashMap<>();

	private Top() {
	}

	static void init() {
		CommandRegistrationCallback.EVENT.register((dispatcher, context, selection) -> dispatcher.register(Commands.literal("top").executes(ctx -> {
			use(ctx.getSource().getPlayerOrException());
			return 1;
		})));
		ServerLifecycleEvents.SERVER_STOPPED.register(server -> READY_AT.clear());
	}

	private static void use(ServerPlayer player) {
		if (CombatTag.refuse(player)) {
			return;
		}
		long now = Tasks.tick();
		long ready = READY_AT.getOrDefault(player.getUUID(), 0L);
		if (now < ready) {
			Txt.send(player, "&cYou can use /top again in " + Txt.time(TopColumn.cooldownSeconds(now, ready)) + ".");
			return;
		}
		if (player.getY() >= DEPTH) {
			Txt.send(player, "&cYou are not deep enough for that. /top works below y " + DEPTH + ".");
			return;
		}
		ServerLevel level = player.level();
		Vec3 at = surfaceAbove(level, player);
		if (at == null) {
			Txt.send(player, "&cThere is no surface above you here.");
			return;
		}
		READY_AT.put(player.getUUID(), now + COOLDOWN_TICKS);
		Sfx.burst(level, player.position().add(0, 1, 0), ParticleTypes.PORTAL, 18, 0.25);
		player.teleportTo(level, at.x, at.y, at.z, java.util.Set.of(), player.getYRot(), player.getXRot(), true);
		player.resetFallDistance();
		Sfx.play(level, at, SoundEvents.ENDERMAN_TELEPORT, 0.9f, 1.15f);
		Sfx.burst(level, at.add(0, 1, 0), ParticleTypes.PORTAL, 18, 0.25);
		Txt.actionBar(player, "&bThe chip lifts you to the surface");
	}

	/** Where straight above the player the open air starts, or null when there is nowhere to stand. */
	private static Vec3 surfaceAbove(ServerLevel level, ServerPlayer player) {
		BlockPos feet = player.blockPosition();
		int x = feet.getX();
		int z = feet.getZ();
		if (Copies.of(level) != null) {
			// A run has its own way up and down, and this is not it.
			if (com.civilcraft.world.copies.Runs.on(player)) {
				return null;
			}
			return copyGround(level, x, z, feet.getY(), player);
		}
		if (level.dimension() != Level.OVERWORLD) {
			return null;
		}
		level.getChunk(x >> 4, z >> 4);
		int top = level.getHeight(Heightmap.Types.MOTION_BLOCKING, x, z);
		OptionalInt found = TopColumn.highest(y -> kind(level, new BlockPos(x, y, z)), top, feet.getY() + 1);
		return found.isPresent() ? stand(level, x, found.getAsInt(), z, player) : null;
	}

	/** In a copy the ground is whatever its land says, and the search keeps clear of anything hung over it. */
	private static Vec3 copyGround(ServerLevel level, int x, int z, int below, ServerPlayer player) {
		for (int r = 0; r <= COPY_REACH; r++) {
			for (int dx = -r; dx <= r; dx++) {
				for (int dz = -r; dz <= r; dz++) {
					if (Math.max(Math.abs(dx), Math.abs(dz)) != r) {
						continue;
					}
					int cx = x + dx;
					int cz = z + dz;
					OptionalInt ground = CopyWorlds.groundHeight(level, cx, cz);
					if (ground.isEmpty() || level.getChunkSource().getChunkNow(cx >> 4, cz >> 4) == null) {
						continue;
					}
					int feet = ground.getAsInt() + 1;
					if (feet > below + 1 && TopColumn.stands(y -> kind(level, new BlockPos(cx, y, cz)), feet)) {
						return stand(level, cx, feet, cz, player);
					}
				}
			}
		}
		return null;
	}

	/** The point to set the player at: over the middle of the block they were under, on the top of what they stand on. */
	private static Vec3 stand(ServerLevel level, int x, int feet, int z, ServerPlayer player) {
		BlockPos under = new BlockPos(x, feet - 1, z);
		BlockState ground = level.getBlockState(under);
		double y = feet;
		if (kind(level, under) == TopColumn.Kind.SOLID) {
			VoxelShape shape = ground.getCollisionShape(level, under);
			y = under.getY() + Math.max(1.0, shape.max(Direction.Axis.Y));
		}
		boolean sameColumn = x == player.getBlockX() && z == player.getBlockZ();
		return new Vec3(sameColumn ? player.getX() : x + 0.5, y, sameColumn ? player.getZ() : z + 0.5);
	}

	private static TopColumn.Kind kind(ServerLevel level, BlockPos pos) {
		if (!level.isInWorldBounds(pos)) {
			return TopColumn.Kind.AIR;
		}
		BlockState state = level.getBlockState(pos);
		if (state.is(BlockTags.LEAVES)) {
			return TopColumn.Kind.LEAVES;
		}
		if (state.is(Blocks.FIRE) || state.is(Blocks.SOUL_FIRE) || state.is(Blocks.CACTUS) || state.is(Blocks.SWEET_BERRY_BUSH)
			|| state.is(Blocks.POWDER_SNOW) || state.is(Blocks.COBWEB) || state.is(Blocks.MAGMA_BLOCK) || state.is(Blocks.CAMPFIRE)
			|| state.is(Blocks.SOUL_CAMPFIRE) || state.is(Blocks.WITHER_ROSE)) {
			return TopColumn.Kind.HAZARD;
		}
		boolean empty = state.getCollisionShape(level, pos).isEmpty();
		if (!state.getFluidState().isEmpty() && empty) {
			return state.getFluidState().is(net.minecraft.tags.FluidTags.LAVA) ? TopColumn.Kind.LAVA : TopColumn.Kind.WATER;
		}
		return empty ? TopColumn.Kind.AIR : TopColumn.Kind.SOLID;
	}
}
