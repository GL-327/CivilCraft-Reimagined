package com.civilcraft.items.ability.deepgather;

import com.civilcraft.core.Tasks;
import com.civilcraft.core.text.Txt;
import com.civilcraft.gather.GatherBlocks;
import com.civilcraft.gather.Gathering;
import com.civilcraft.items.AbilityUse;
import com.civilcraft.items.CustomItems;
import com.civilcraft.items.ability.gather.Chain;
import com.civilcraft.items.ability.gather.Flood;
import com.civilcraft.items.ability.gather.Lodes;
import com.civilcraft.items.ability.gather.OreType;
import com.civilcraft.vfx.Fx;
import com.civilcraft.vfx.Sfx;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;

/**
 * The mining pair. The Faultmap Pick follows a seam once it is opened and maps every ore in reach on demand. The Coring Drill bores
 * a straight shaft and hands the whole core to the player.
 */
public final class Seams {
	public static final String PICK = "faultmap_pick";
	public static final String DRILL = "coring_drill";

	static final int SEAM_BLOCKS = 18;
	static final int SEAM_GAP = 2;
	static final int MAP_RADIUS = 20;
	static final int MAP_TICKS = 300;
	static final int MAP_FORTUNE = 60;
	static final int SHAFT = 28;
	static final float SHAFT_HARDEST = 5f;
	private static boolean ready;

	private Seams() {
	}

	public static void init() {
		if (ready) {
			return;
		}
		ready = true;
		Chain.init();
		Lodes.init();
		Gathering.HARVEST.register(Seams::harvested);
	}

	/** Breaking an ore with the pick opens its seam: the connected ore of the same kind breaks in a line of cracks. */
	private static void harvested(Gathering.Harvest harvest) {
		ServerPlayer player = harvest.player();
		if (harvest.kind() != Gathering.Kind.MINING || !GatherBlocks.isOre(harvest.state()) || Chain.active() || !PICK.equals(CustomItems.idOf(player.getMainHandItem()))) {
			return;
		}
		ServerLevel level = player.level();
		Set<Block> family = OreType.family(OreType.key(harvest.state().getBlock()));
		List<BlockPos> seam = Flood.connected(harvest.pos(), SEAM_BLOCKS, pos -> family.contains(level.getBlockState(pos).getBlock()));
		if (seam.isEmpty()) {
			return;
		}
		Fx.ring(level, Vec3.atBottomCenterOf(harvest.pos()), 1.6, Deep.AMBER, 10, "seismic_wave");
		Chain.breakAll(player, PICK, seam, SEAM_GAP, false, state -> family.contains(state.getBlock()), pos -> crack(level, pos));
	}

	private static void crack(ServerLevel level, BlockPos pos) {
		Vec3 at = Vec3.atCenterOf(pos);
		level.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, level.getBlockState(pos)), at.x, at.y, at.z, 8, 0.3, 0.3, 0.3, 0.05);
		Fx.burst(level, at, 0.8, Deep.AMBER, 3, 10, "shard");
		Sfx.play(level, at, SoundEvents.AMETHYST_BLOCK_CHIME, 0.5f, 1.0f + level.getRandom().nextFloat() * 0.5f);
	}

	/** Survey Pulse: a wave leaves the pick, reaches each ore in turn and leaves them all marked for a while. */
	public static boolean survey(AbilityUse use) {
		ServerPlayer player = use.player();
		ServerLevel level = use.level();
		Vec3 base = player.position();
		List<BlockPos> ores = Lodes.find(level, player.blockPosition(), MAP_RADIUS, GatherBlocks::isOre);
		if (ores.isEmpty()) {
			Txt.actionBar(player, "&7No ore within " + MAP_RADIUS + " blocks.");
			return false;
		}
		// Wind-up: the pick is driven into the ground and the ground answers.
		Fx.circle(level, base.add(0, 0.05, 0), 3.2, Deep.AMBER, 14);
		Fx.orb(level, base.add(0, 1.0, 0), 0.8, Deep.TEAL, 10);
		Sfx.play(level, base, SoundEvents.ANVIL_LAND, 0.8f, 0.5f);
		// Strike: the shock and the first rings.
		Tasks.later(8, () -> {
			Fx.impact(level, base, 1.4, Deep.AMBER);
			Fx.pillar(level, base, 3.0, 0.5, Deep.TEAL, 14);
			Sfx.play(level, base, SoundEvents.SCULK_CLICKING, 1.4f, 0.5f);
			Deep.waves(level, base, MAP_RADIUS, Deep.TEAL, 3, "seismic_wave");
		});
		// Follow-through: each ore lights as the wave reaches it, up to a few dozen.
		int shown = 0;
		for (BlockPos pos : ores) {
			if (shown++ >= 24) {
				break;
			}
			Vec3 at = Vec3.atCenterOf(pos);
			Tasks.later(8 + Deep.reach(at.distanceTo(base), 1.4), () -> {
				Fx.burst(level, at, 0.9, Deep.TEAL, 4, 14, "star4");
				Sfx.play(level, at, SoundEvents.AMETHYST_BLOCK_CHIME, 0.4f, 1.6f);
			});
		}
		// Aftermath: the map stays on the rock and pays extra Mining Fortune.
		Tasks.later(8 + Deep.reach(MAP_RADIUS, 1.4), () -> {
			Lodes.reveal(player, ores, MAP_TICKS, Deep.TEAL, MAP_FORTUNE);
			Sfx.risingChime(level, player.position(), 4, 3, 1.0f);
			Txt.actionBar(player, "&bSurvey Pulse &7mapped " + ores.size() + " ore");
		});
		return true;
	}

	/** Bore: a one block shaft along the way you look, broken a block a tick, with the whole core going into your pack. */
	public static boolean bore(AbilityUse use) {
		ServerPlayer player = use.player();
		ServerLevel level = use.level();
		BlockHitResult hit = Deep.looking(player, 6);
		if (hit == null) {
			Txt.actionBar(player, "&7Look at the rock you want to bore.");
			return false;
		}
		Direction dir = hit.getDirection().getOpposite();
		List<BlockPos> shaft = new ArrayList<>();
		BlockPos at = hit.getBlockPos();
		for (int i = 0; i < SHAFT; i++, at = at.relative(dir)) {
			if (level.getBlockState(at).isAir()) {
				continue;
			}
			if (!Deep.breakable(player, level, at, SHAFT_HARDEST)) {
				break;
			}
			shaft.add(at);
		}
		if (shaft.isEmpty()) {
			Txt.actionBar(player, "&7The bit cannot cut that.");
			return false;
		}
		Vec3 mouth = Vec3.atCenterOf(hit.getBlockPos());
		Vec3 end = Vec3.atCenterOf(shaft.get(shaft.size() - 1));
		// Wind-up: the bit spins up against the face.
		Fx.circle(level, mouth.add(0, -0.45, 0), 1.6, Deep.AMBER, 10);
		Fx.orb(level, mouth.relative(hit.getDirection(), 0.8), 0.6, Deep.AMBER, 10);
		Sfx.play(level, mouth, SoundEvents.GRINDSTONE_USE, 1.2f, 0.6f);
		// Strike: the beam runs down the line and the blocks go one a tick.
		Tasks.later(8, () -> {
			Fx.beam(level, mouth, end, Deep.AMBER, shaft.size() + 8);
			Fx.crack(level, mouth.add(0, -0.45, 0), 1.8, Deep.AMBER, 20);
			Chain.breakAll(player, DRILL, shaft, 1, true, state -> !state.isAir(), pos -> grind(level, pos));
		});
		// Aftermath: the core comes out, rings mark the mouth and dust rolls off the far end.
		Tasks.later(10 + shaft.size(), () -> {
			Fx.impact(level, end, 1.0, Deep.AMBER);
			Fx.shards(level, mouth, 1.2, Deep.TEAL, 10, 20);
			Fx.ring(level, mouth, 2.4, Deep.TEAL, 16, "seismic_wave");
			Sfx.play(level, end, SoundEvents.GENERIC_EXPLODE.value(), 0.6f, 1.4f);
		});
		return true;
	}

	private static void grind(ServerLevel level, BlockPos pos) {
		Vec3 at = Vec3.atCenterOf(pos);
		level.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, level.getBlockState(pos)), at.x, at.y, at.z, 6, 0.3, 0.3, 0.3, 0.04);
		if (level.getRandom().nextInt(3) == 0) {
			Fx.burst(level, at, 0.6, Deep.AMBER, 2, 8, "ember");
		}
	}
}
