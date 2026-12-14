package com.civilcraft.items.ability.wreckage;

import com.civilcraft.core.Tasks;
import com.civilcraft.items.AbilityUse;
import com.civilcraft.items.ability.slayer.Gear;
import com.civilcraft.stats.damage.Damage;
import com.civilcraft.stats.damage.Hit;
import com.civilcraft.vfx.Fx;
import com.civilcraft.vfx.Sfx;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import net.minecraft.core.BlockPos;
import net.minecraft.network.protocol.game.ClientboundBlockUpdatePacket;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

/**
 * Door Cutter: cuts a line straight ahead and goes through it. A wall up to five blocks thick shows as cut open for a few
 * seconds and the wielder steps out the far side. The wall itself is never touched: the cut is only drawn for nearby players
 * and put back as it was.
 */
public final class Cutter {
	public static final String DAGGER = "door_cutter";

	static final double REACH = 12;
	static final double WALL = 5;
	static final int WIND = 5;
	static final int OPEN = 50;
	static final double CUT = 1.7;
	private static final double STEP = 0.5;
	private static final int MOST_BLOCKS = 90;
	private static final double SHOW_RANGE = 48;

	private Cutter() {
	}

	/** Weapon hits dealt to every enemy on the line. */
	public static double cut() {
		return CUT;
	}

	public static boolean cut(AbilityUse use) {
		ServerPlayer player = use.player();
		ServerLevel level = player.level();
		Vec3 look = player.getLookAngle();
		Vec3 dir = new Vec3(look.x, 0, look.z);
		if (dir.lengthSqr() < 1e-6) {
			Hue.tell(player, "&cLook along the ground to cut");
			return false;
		}
		dir = dir.normalize();
		Vec3 start = player.position();
		Vec3 end = reach(player, level, start, dir);
		if (end == null || end.distanceTo(start) < 1.5) {
			Hue.tell(player, "&cNothing there to cut through");
			return false;
		}
		Vec3 line = dir;
		Set<BlockPos> wall = wall(level, start, end, line);
		double base = Damage.meleeBase(player) * CUT;
		Vec3 tip = player.getEyePosition().add(line.scale(0.9)).add(0, -0.3, 0);

		// Wind-up: the torch strikes and the first sparks come off the wall.
		Fx.orb(level, tip, 0.3, Hue.WHITE, WIND + 2);
		Fx.burst(level, tip, 0.6, Hue.HAZARD, 8, 10, "weld_flash");
		Sfx.play(level, start, SoundEvents.BLAZE_SHOOT.value(), 1.0f, 0.5f);
		Sfx.play(level, start, SoundEvents.ANVIL.placeSound().orElseThrow().value(), 0.8f, 1.8f);

		// Strike: the line is cut, the door shows open and the wielder is through it.
		Tasks.later(WIND, () -> {
			if (player.isRemoved() || !player.isAlive()) {
				return;
			}
			double length = start.distanceTo(end);
			Fx.beam(level, start.add(0, 1.0, 0), end.add(0, 1.0, 0), Hue.WHITE, 8);
			Fx.beam(level, start.add(0, 0.25, 0), end.add(0, 0.25, 0), Hue.ORANGE, 10);
			for (double d = 0; d <= length; d += 2) {
				Vec3 at = start.add(line.scale(d)).add(0, 1.0, 0);
				Fx.burst(level, at, 0.7, Hue.HAZARD, 4, 10, "weld_flash");
			}
			showOpen(level, wall, true);
			Sfx.play(level, start, SoundEvents.IRON_GOLEM_ATTACK, 1.2f, 0.6f);
			player.teleportTo(end.x, end.y, end.z);
			Fx.afterimage(player, Hue.ORANGE, 14);
			Fx.slash(level, end.add(0, 1.0, 0), player.getYRot(), 0, 3.4, Hue.WHITE, 8, "slash_thin");
			for (LivingEntity enemy : Gear.along(player, start.add(0, 0.9, 0), end.add(0, 0.9, 0), 1.2)) {
				Damage.deal(enemy, player, Hit.melee(base).knockback(0.3).ignoringIFrames());
				Fx.impact(level, enemy.position(), 0.6, Hue.ORANGE);
			}
		});

		// Follow-through: embers hang along the cut while it is still hot.
		Tasks.later(WIND + 4, () -> {
			Fx.trail(player, Hue.ORANGE, 12, "ember");
			for (double d = 1; d < start.distanceTo(end); d += 3) {
				Fx.burst(level, start.add(line.scale(d)).add(0, 0.9, 0), 1.0, Hue.ORANGE, 5, 20, "ember");
			}
		});

		// Aftermath: the door closes, the cut cools to smoke and every block is shown as it was.
		Tasks.later(WIND + OPEN, () -> {
			showOpen(level, wall, false);
			for (BlockPos pos : wall) {
				if (pos.getY() % 2 == 0) {
					Fx.burst(level, Vec3.atCenterOf(pos), 0.5, Hue.STEEL, 2, 14, "smoke_puff");
				}
			}
			Sfx.play(level, end, SoundEvents.ANVIL_LAND, 0.7f, 1.6f);
		});
		return true;
	}

	/** The furthest standing place along the line, going through up to {@code WALL} blocks of wall. Null if there is none. */
	private static Vec3 reach(ServerPlayer player, ServerLevel level, Vec3 start, Vec3 dir) {
		Vec3 best = null;
		double run = 0;
		for (double d = STEP; d <= REACH; d += STEP) {
			Vec3 pos = start.add(dir.scale(d));
			if (!level.getWorldBorder().isWithinBounds(pos.x, pos.z)) {
				break;
			}
			if (level.noCollision(player.getBoundingBox().move(pos.subtract(start)))) {
				run = 0;
				Vec3 stand = standing(player, level, start, pos);
				if (stand != null) {
					best = stand;
				}
			} else {
				run += STEP;
				if (run > WALL) {
					break;
				}
			}
		}
		return best;
	}

	/** The point dropped onto the floor if there is dry footing within three blocks, else null. */
	private static Vec3 standing(ServerPlayer player, ServerLevel level, Vec3 start, Vec3 pos) {
		Vec3 from = pos.add(0, 0.2, 0);
		BlockHitResult down = level.clip(new ClipContext(from, from.add(0, -3.2, 0), ClipContext.Block.COLLIDER, ClipContext.Fluid.ANY, player));
		if (down.getType() == HitResult.Type.MISS || !level.getFluidState(down.getBlockPos()).isEmpty()) {
			return null;
		}
		Vec3 spot = new Vec3(pos.x, down.getLocation().y, pos.z);
		return level.noCollision(player.getBoundingBox().move(spot.subtract(start))) ? spot : null;
	}

	/** Every solid block along the cut at foot and head height that has no block entity to lose. */
	private static Set<BlockPos> wall(ServerLevel level, Vec3 start, Vec3 end, Vec3 dir) {
		Set<BlockPos> found = new LinkedHashSet<>();
		double length = start.distanceTo(end);
		for (double d = 0; d <= length + 0.5 && found.size() < MOST_BLOCKS; d += 0.4) {
			for (double h : new double[] {0.1, 1.1, 1.8}) {
				BlockPos pos = BlockPos.containing(start.add(dir.scale(d)).add(0, h, 0));
				BlockState state = level.getBlockState(pos);
				if (!state.isAir() && !state.getCollisionShape(level, pos).isEmpty() && level.getBlockEntity(pos) == null) {
					found.add(pos);
				}
			}
		}
		return found;
	}

	/** Shows the cut blocks as air to players nearby, or as they really are. Nothing in the world changes. */
	private static void showOpen(ServerLevel level, Set<BlockPos> wall, boolean open) {
		if (wall.isEmpty()) {
			return;
		}
		BlockPos first = wall.iterator().next();
		List<ServerPlayer> watchers = level.players().stream().filter(p -> p.distanceToSqr(Vec3.atCenterOf(first)) <= SHOW_RANGE * SHOW_RANGE).toList();
		BlockState air = Blocks.AIR.defaultBlockState();
		for (BlockPos pos : wall) {
			BlockState shown = open ? air : level.getBlockState(pos);
			for (ServerPlayer watcher : watchers) {
				watcher.connection.send(new ClientboundBlockUpdatePacket(pos, shown));
			}
		}
	}
}
