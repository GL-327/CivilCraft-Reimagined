package com.civilcraft.items.ability.gather;

import com.civilcraft.core.Tasks;
import com.civilcraft.core.text.Txt;
import com.civilcraft.gather.GatherBlocks;
import com.civilcraft.gather.Gathering;
import com.civilcraft.items.AbilityUse;
import com.civilcraft.items.CustomItems;
import com.civilcraft.items.ability.slayer.Gear;
import com.civilcraft.items.ability.slayer.PlayerState;
import com.civilcraft.vfx.Beam;
import com.civilcraft.vfx.Burst;
import com.civilcraft.vfx.FloatingItem;
import com.civilcraft.vfx.Shockwave;
import com.civilcraft.vfx.Sfx;
import com.civilcraft.vfx.Clickable;
import com.civilcraft.world.protect.Protection;
import java.util.List;
import java.util.Set;
import net.fabricmc.fabric.api.event.player.PlayerBlockBreakEvents;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

/** The mining line: Ore Sense, Fault Line, Vein Memory, Mother Lode, Glimmer Seam and Sonar Pick. */
public final class MiningAbilities {
	private static final double ORE_SENSE_CHANCE = 0.10;
	private static final int ORE_SENSE_RADIUS = 4;
	private static final int ORE_SENSE_TICKS = 100;
	private static final int FAULT_TICKS = 200;
	private static final int FAULT_DEPTH = 2;
	private static final int VEIN_BLOCKS = 7;
	private static final int VEIN_GAP = 2;
	private static final int VEIN_COOLDOWN = 20;
	private static final int LODE_RADIUS = 24;
	private static final int LODE_TICKS = 400;
	private static final int LODE_FORTUNE = 50;
	private static final double GLIMMER_CHANCE = 0.02;
	private static final int GLIMMER_TICKS = 120;
	private static final int GLIMMER_PUNCHES = 3;
	private static final int GLIMMER_BONUS = 8;
	private static final int SONAR_EVERY = 40;
	private static final int SONAR_RADIUS = 12;
	private static final int SONAR_TICKS = 160;
	private static final int SONAR_FORTUNE = 30;

	private static final PlayerState<long[]> FAULT_UNTIL = PlayerState.of(() -> new long[1]);
	private static final PlayerState<long[]> VEIN_READY = PlayerState.of(() -> new long[1]);
	private static final PlayerState<String[]> LAST_ORE = PlayerState.of(() -> new String[1]);
	private static final PlayerState<int[]> SONAR_COUNT = PlayerState.of(() -> new int[1]);
	private static boolean ready;

	private MiningAbilities() {
	}

	public static void init() {
		if (ready) {
			return;
		}
		ready = true;
		Lodes.init();
		Chain.init();
		Gathering.HARVEST.register(MiningAbilities::harvested);
		PlayerBlockBreakEvents.AFTER.register((level, player, pos, state, blockEntity) -> {
			if (player instanceof ServerPlayer sp && level instanceof ServerLevel world) {
				faultLine(sp, world, pos, state);
				danielsVein(sp, pos, state);
			}
		});
	}

	private static void harvested(Gathering.Harvest harvest) {
		if (harvest.kind() != Gathering.Kind.MINING || !GatherBlocks.isOre(harvest.state())) {
			return;
		}
		ServerPlayer player = harvest.player();
		String held = CustomItems.idOf(player.getMainHandItem());
		if ("tempered_pickaxe".equals(held) && player.getRandom().nextDouble() < ORE_SENSE_CHANCE) {
			Set<Block> family = OreType.family(OreType.key(harvest.state().getBlock()));
			Lodes.reveal(player, Lodes.find(player.level(), harvest.pos(), ORE_SENSE_RADIUS, state -> family.contains(state.getBlock())),
				ORE_SENSE_TICKS, 0xFFFFAA, 0);
		}
		if (Gear.setForm(player, "prospector") > 0 && player.getRandom().nextDouble() < GLIMMER_CHANCE) {
			glimmer(harvest);
		}
		if (Gear.setForm(player, "deepdelver") > 0 && ++SONAR_COUNT.get(player)[0] >= SONAR_EVERY) {
			SONAR_COUNT.get(player)[0] = 0;
			sonar(player);
		}
	}

	/**
	 * Daniel's pickaxe remembers the ore it broke and follows the vein. It hangs off the block break itself rather than the
	 * harvest, so it also runs in creative and on ores a player placed, where no harvest is counted.
	 */
	private static void danielsVein(ServerPlayer player, BlockPos pos, BlockState state) {
		if (!GatherBlocks.isOre(state) || !"daniels_pickaxe".equals(CustomItems.idOf(player.getMainHandItem()))) {
			return;
		}
		LAST_ORE.get(player)[0] = OreType.key(state.getBlock());
		if (!Chain.active()) {
			veinMemory(player, pos, state);
		}
	}

	/** Breaking an ore also breaks the ore touching it, a block every two ticks. */
	private static void veinMemory(ServerPlayer player, BlockPos origin, BlockState broken) {
		long[] ready = VEIN_READY.get(player);
		if (Tasks.tick() < ready[0]) {
			return;
		}
		ServerLevel level = player.level();
		Set<Block> family = OreType.family(OreType.key(broken.getBlock()));
		List<BlockPos> vein = Flood.connected(origin, VEIN_BLOCKS, pos -> family.contains(level.getBlockState(pos).getBlock()));
		if (vein.isEmpty()) {
			return;
		}
		ready[0] = Tasks.tick() + VEIN_COOLDOWN;
		Chain.breakAll(player, "daniels_pickaxe", vein, VEIN_GAP, false, state -> family.contains(state.getBlock()), pos -> crack(level, pos));
	}

	private static void crack(ServerLevel level, BlockPos pos) {
		Vec3 at = Vec3.atCenterOf(pos);
		level.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, level.getBlockState(pos)), at.x, at.y, at.z, 10, 0.3, 0.3, 0.3, 0.05);
		Sfx.play(level, at, SoundEvents.AMETHYST_BLOCK_CHIME, 0.5f, 1.2f + level.getRandom().nextFloat() * 0.4f);
	}

	public static boolean motherLode(AbilityUse use) {
		ServerPlayer player = use.player();
		ServerLevel level = use.level();
		String[] last = LAST_ORE.peek(player.getUUID());
		if (last == null || last[0] == null) {
			Txt.actionBar(player, "&cMine an ore first.");
			return false;
		}
		Set<Block> family = OreType.family(last[0]);
		List<BlockPos> ores = Lodes.find(level, player.blockPosition(), LODE_RADIUS, state -> family.contains(state.getBlock()));
		if (ores.isEmpty()) {
			Txt.actionBar(player, "&7No ore of that kind nearby.");
			return false;
		}
		Lodes.reveal(player, ores, LODE_TICKS, 0xFFD24A, LODE_FORTUNE);
		Sfx.play(level, player.position(), SoundEvents.AMETHYST_CLUSTER.breakSound().orElseThrow().value(), 1f, 0.6f);
		Sfx.circle(level, player.position().add(0, 0.2, 0), 3, ParticleTypes.END_ROD, 24);
		tether(player, level, ores, family);
		return true;
	}

	/** A gold beam from the pick to the nearest ore that is left. */
	private static void tether(ServerPlayer player, ServerLevel level, List<BlockPos> ores, Set<Block> family) {
		long end = Tasks.tick() + LODE_TICKS;
		Beam[] beam = {null};
		Tasks.Handle[] ticker = {null};
		ticker[0] = Tasks.every(4, () -> {
			BlockPos nearest = nearestLeft(level, player, ores, family);
			boolean over = Tasks.tick() >= end || !player.isAlive() || player.level() != level || nearest == null;
			if (over) {
				if (beam[0] != null) {
					beam[0].stop();
				}
				ticker[0].cancel();
				return;
			}
			Vec3 from = player.getEyePosition().add(player.getLookAngle().scale(0.6)).add(0, -0.35, 0);
			Vec3 to = Vec3.atCenterOf(nearest);
			if (beam[0] == null) {
				beam[0] = Beam.sustain(level, from, to, new Beam.Options(0xFFD24A, 0.07f, 0, false));
			} else {
				beam[0].aim(from, to);
			}
		});
	}

	private static BlockPos nearestLeft(ServerLevel level, ServerPlayer player, List<BlockPos> ores, Set<Block> family) {
		BlockPos best = null;
		double bestDistance = Double.MAX_VALUE;
		for (BlockPos pos : ores) {
			double distance = pos.distToCenterSqr(player.position());
			if (distance < bestDistance && family.contains(level.getBlockState(pos).getBlock())) {
				best = pos;
				bestDistance = distance;
			}
		}
		return best;
	}

	public static boolean faultLineCast(AbilityUse use) {
		ServerPlayer player = use.player();
		FAULT_UNTIL.get(player)[0] = Tasks.tick() + FAULT_TICKS;
		Shockwave.ring(use.level(), player.position(), 3, Shockwave.Options.DEFAULT);
		Sfx.play(use.level(), player.position(), SoundEvents.GENERIC_EXPLODE.value(), 0.6f, 0.6f);
		Txt.actionBar(player, "&6Fault Line &7is open for 10s");
		return true;
	}

	/** While the line is open, each block broken also breaks the next two behind it (same or softer, never a container or protected block). */
	private static void faultLine(ServerPlayer player, ServerLevel level, BlockPos pos, BlockState broken) {
		long[] until = FAULT_UNTIL.peek(player.getUUID());
		if (until == null || Tasks.tick() >= until[0] || Chain.active() || !"seismic_pickaxe".equals(CustomItems.idOf(player.getMainHandItem()))) {
			return;
		}
		Direction behind = Direction.getApproximateNearest(Vec3.atCenterOf(pos).subtract(player.getEyePosition()));
		float hardness = broken.getDestroySpeed(level, pos);
		for (int step = 1; step <= FAULT_DEPTH; step++) {
			BlockPos next = pos.relative(behind, step);
			BlockState state = level.getBlockState(next);
			float softness = state.getDestroySpeed(level, next);
			if (state.isAir() || softness < 0 || softness > hardness || state.getBlock() instanceof EntityBlock || !state.getFluidState().isEmpty()
				|| !Protection.allow(player, Protection.Action.BREAK, next)) {
				continue;
			}
			Chain.breakAll(player, "seismic_pickaxe", List.of(next), step, false, s -> !s.isAir(), at -> crack(level, at));
		}
	}

	/** A glimmer of the ore hangs where it was mined; three punches shake loose eight more of its drop. */
	private static void glimmer(Gathering.Harvest harvest) {
		if (harvest.drops().isEmpty()) {
			return;
		}
		ServerPlayer player = harvest.player();
		ItemStack drop = harvest.drops().get(0).copyWithCount(GLIMMER_BONUS);
		FloatingItem glimmer = FloatingItem.levitate(player.level(), Vec3.atCenterOf(harvest.pos()).add(0, -0.4, 0), new ItemStack(drop.getItem()),
			new FloatingItem.Options(0.8, 0.12, 1.0f, 60, 10));
		int[] punches = {0};
		Clickable.attach(glimmer.scene(), 0.9f, 1.6f, (puncher, isAttack) -> {
			if (!isAttack || puncher != player || ++punches[0] < GLIMMER_PUNCHES) {
				return;
			}
			glimmer.burst();
			glimmer.stop();
			Gathering.give(player, drop.copy());
			Sfx.play(player.level(), player.position(), SoundEvents.AMETHYST_BLOCK_CHIME, 1f, 1.5f);
		});
		Tasks.later(GLIMMER_TICKS, glimmer::stop);
	}

	/** An expanding shell of tinted glass; every ore it reaches glows through the walls and pays extra. */
	private static void sonar(ServerPlayer player) {
		ServerLevel level = player.level();
		Vec3 centre = player.position().add(0, 1, 0);
		Burst.sphere(level, centre, SONAR_RADIUS, Blocks.TINTED_GLASS.defaultBlockState(), new Burst.Options(60, 12, 4, 8, 0.7f));
		Sfx.play(level, centre, SoundEvents.SCULK_CLICKING, 1.2f, 0.7f);
		Lodes.reveal(player, Lodes.find(level, player.blockPosition(), SONAR_RADIUS, GatherBlocks::isOre), SONAR_TICKS, 0x55EEFF, SONAR_FORTUNE);
	}
}
