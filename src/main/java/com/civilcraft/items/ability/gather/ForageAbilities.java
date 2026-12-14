package com.civilcraft.items.ability.gather;

import static com.civilcraft.stats.Stat.MINING_SPEED;
import static com.civilcraft.stats.Stat.SPEED;

import com.civilcraft.core.Tasks;
import com.civilcraft.gather.GatherBlocks;
import com.civilcraft.gather.Gathering;
import com.civilcraft.gather.PlacedBlocks;
import com.civilcraft.items.AbilityUse;
import com.civilcraft.items.CustomItems;
import com.civilcraft.items.ability.slayer.Gear;
import com.civilcraft.items.ability.slayer.PlayerState;
import com.civilcraft.stats.StatMap;
import com.civilcraft.vfx.Displays;
import com.civilcraft.vfx.Scene;
import com.civilcraft.vfx.SceneVfx;
import com.civilcraft.vfx.Sfx;
import com.civilcraft.vfx.Xf;
import eu.pb4.polymer.virtualentity.api.elements.DisplayElement;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LeavesBlock;
import net.minecraft.world.level.block.SaplingBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

/** The foraging line: Fell, Timber!, Canopy Stride and Sap Rush. */
public final class ForageAbilities {
	private static final int SPLITTING_LOGS = 12;
	private static final int SPLITTING_COOLDOWN = 40;
	private static final int TIMBERFALL_LOGS = 48;
	private static final int TIMBERFALL_COOLDOWN = 20;
	private static final int LEAF_REACH = 3;
	private static final int MAX_LEAVES = 160;
	private static final double THROW_RANGE = 16;
	private static final double THROW_SPEED = 1.6;
	private static final double THROW_DROP = 0.025;
	private static final int LOG_RADIUS = 6;
	private static final int SAP_RUSH_EVERY = 80;
	private static final int SAP_RUSH_TICKS = 200;

	private static final PlayerState<long[]> FELL_READY = PlayerState.of(() -> new long[1]);
	private static final PlayerState<int[]> LOG_COUNT = PlayerState.of(() -> new int[1]);
	private static final Worn WINGS = new Worn(player -> Gear.setForm(player, "canopy") > 0);
	private static boolean ready;

	private ForageAbilities() {
	}

	public static void init() {
		if (ready) {
			return;
		}
		ready = true;
		Chain.init();
		Buffs.init();
		Gathering.HARVEST.register(ForageAbilities::harvested);
	}

	private static void harvested(Gathering.Harvest harvest) {
		if (harvest.kind() != Gathering.Kind.FORAGING) {
			return;
		}
		ServerPlayer player = harvest.player();
		String held = CustomItems.idOf(player.getMainHandItem());
		if (!Chain.active() && ("splitting_axe".equals(held) || "timberfall_axe".equals(held))) {
			boolean big = "timberfall_axe".equals(held);
			long[] ready = FELL_READY.get(player);
			if (Tasks.tick() >= ready[0]) {
				List<BlockPos> logs = connectedLogs(player.level(), harvest.pos(), harvest.state(), big ? TIMBERFALL_LOGS : SPLITTING_LOGS);
				if (!logs.isEmpty()) {
					ready[0] = Tasks.tick() + (big ? TIMBERFALL_COOLDOWN : SPLITTING_COOLDOWN);
					fell(player, held, logs, harvest.pos(), big);
				}
			}
		}
		if (Gear.setForm(player, "canopy") > 0 && ++LOG_COUNT.get(player)[0] >= SAP_RUSH_EVERY) {
			LOG_COUNT.get(player)[0] = 0;
			sapRush(player);
		}
	}

	/** Logs of the same wood joined to the spot, not counting any a player built. */
	private static List<BlockPos> connectedLogs(ServerLevel level, BlockPos start, BlockState sample, int limit) {
		String wood = GatherBlocks.woodType(sample);
		return Flood.connected(start, limit, pos -> {
			BlockState state = level.getBlockState(pos);
			return state.is(BlockTags.LOGS) && wood.equals(GatherBlocks.woodType(state)) && !PlacedBlocks.isPlaced(level, pos);
		});
	}

	private static void fell(ServerPlayer player, String toolId, List<BlockPos> logs, BlockPos broken, boolean big) {
		ServerLevel level = player.level();
		List<BlockPos> felled = new ArrayList<>(logs);
		felled.add(broken);
		Chain.breakAll(player, toolId, logs, 1, false, state -> state.is(BlockTags.LOGS), pos -> topple(level, pos, level.getBlockState(pos)));
		if (big) {
			Tasks.later(logs.size() + 2, () -> clearLeaves(player, level, felled));
		}
	}

	/** The block that was there falls over as a display. */
	private static void topple(ServerLevel level, BlockPos pos, BlockState state) {
		float lean = level.getRandom().nextBoolean() ? 80 : -80;
		Scene scene = Scene.at(level, Vec3.atCenterOf(pos)).budget(SceneVfx.Kind.COSMETIC, 1).lifetime(16);
		DisplayElement log = scene.add(Displays.block(state, Xf.identity().centered()));
		scene.at(1, () -> scene.tween(log, Xf.at(0, -0.4, 0).rotZ(lean).centered(), 10));
		scene.at(12, () -> scene.tween(log, Xf.at(0, -0.4, 0).rotZ(lean).scale(0.05f).centered(), 4));
		scene.start();
		Sfx.play(level, Vec3.atCenterOf(pos), SoundEvents.WOOD.breakSound().orElseThrow().value(), 0.7f, 0.8f + level.getRandom().nextFloat() * 0.4f);
	}

	/** Natural leaves around a felled tree drop at once, and a sapling from them goes back into the stump. */
	private static void clearLeaves(ServerPlayer player, ServerLevel level, List<BlockPos> felled) {
		List<BlockPos> leaves = new ArrayList<>();
		for (BlockPos log : felled) {
			for (BlockPos pos : BlockPos.betweenClosed(log.offset(-LEAF_REACH, -LEAF_REACH, -LEAF_REACH), log.offset(LEAF_REACH, LEAF_REACH, LEAF_REACH))) {
				BlockState state = level.getBlockState(pos);
				if (leaves.size() < MAX_LEAVES && state.is(BlockTags.LEAVES) && !state.getValue(LeavesBlock.PERSISTENT) && !leaves.contains(pos)
					&& com.civilcraft.world.protect.Protection.allow(player, com.civilcraft.world.protect.Protection.Action.BREAK, pos)) {
					leaves.add(pos.immutable());
				}
			}
		}
		BlockPos stump = felled.stream().min(Comparator.comparingInt(BlockPos::getY)).orElseThrow();
		BlockState[] sapling = {null};
		for (BlockPos pos : leaves) {
			BlockState leaf = level.getBlockState(pos);
			for (ItemStack drop : Block.getDrops(leaf, level, pos, null, null, ItemStack.EMPTY)) {
				if (sapling[0] == null && Block.byItem(drop.getItem()) instanceof SaplingBlock plant) {
					sapling[0] = plant.defaultBlockState();
				} else {
					Block.popResource(level, pos, drop);
				}
			}
			level.destroyBlock(pos, false);
		}
		if (!leaves.isEmpty()) {
			Sfx.play(level, Vec3.atCenterOf(stump).add(0, 3, 0), SoundEvents.AZALEA_LEAVES.breakSound().orElseThrow().value(), 1f, 0.8f);
			Sfx.burst(level, Vec3.atCenterOf(stump).add(0, 3, 0), ParticleTypes.FALLING_SPORE_BLOSSOM, 30, 0.2);
		}
		if (sapling[0] != null && level.getBlockState(stump).isAir() && sapling[0].canSurvive(level, stump)
			&& com.civilcraft.world.protect.Protection.allow(player, com.civilcraft.world.protect.Protection.Action.PLACE, stump)) {
			level.setBlock(stump, sapling[0], Block.UPDATE_ALL);
		} else if (sapling[0] != null) {
			Block.popResource(level, stump, new ItemStack(sapling[0].getBlock()));
		}
	}

	/** Hurls the axe along an arc; the first log it strikes brings the whole tree down. */
	public static boolean timber(AbilityUse use) {
		ServerPlayer player = use.player();
		ServerLevel level = use.level();
		ItemStack axe = use.stack().copyWithCount(1);
		Vec3 start = player.getEyePosition().add(0, -0.3, 0);
		Scene scene = Scene.at(level, start).budget(SceneVfx.Kind.ESSENTIAL, 1);
		DisplayElement flying = scene.add(Displays.fullBright(Displays.item(axe, Xf.identity().scale(0.9f))));
		scene.start();
		Sfx.play(level, start, SoundEvents.TRIDENT_THROW.value(), 1f, 0.8f);
		Vec3[] pos = {start};
		Vec3[] velocity = {player.getLookAngle().scale(THROW_SPEED)};
		float[] spin = {0};
		Tasks.Handle[] flight = {null};
		flight[0] = Tasks.every(1, () -> {
			Vec3 next = pos[0].add(velocity[0]);
			BlockPos cell = BlockPos.containing(next);
			BlockState state = level.getBlockState(cell);
			boolean spent = next.distanceTo(start) >= THROW_RANGE || !player.isAlive() || player.level() != level;
			boolean hit = state.is(BlockTags.LOGS);
			if (hit || spent || state.isSolidRender()) {
				flight[0].cancel();
				if (hit) {
					felTree(player, level, cell, state);
				}
				returnAxe(player, scene, flying, pos[0].subtract(start));
				return;
			}
			pos[0] = next;
			velocity[0] = velocity[0].add(0, -THROW_DROP, 0);
			spin[0] += 70;
			scene.tween(flying, Xf.at(next.subtract(start)).rotZ(spin[0]).scale(0.9f), 1);
		});
		return true;
	}

	private static void felTree(ServerPlayer player, ServerLevel level, BlockPos hit, BlockState state) {
		if (PlacedBlocks.isPlaced(level, hit)) {
			return;
		}
		List<BlockPos> tree = new ArrayList<>();
		tree.add(hit);
		tree.addAll(connectedLogs(level, hit, state, TIMBERFALL_LOGS - 1));
		Chain.breakAll(player, null, tree, 1, false, s -> s.is(BlockTags.LOGS), pos -> topple(level, pos, level.getBlockState(pos)));
		Tasks.later(tree.size() + 2, () -> clearLeaves(player, level, tree));
	}

	/** The axe flies back to the player's hand and is gone. */
	private static void returnAxe(ServerPlayer player, Scene scene, DisplayElement flying, Vec3 from) {
		Vec3 hand = player.getEyePosition().add(0, -0.3, 0).subtract(scene.pos());
		scene.at(scene.age() + 1, () -> scene.tween(flying, Xf.at(hand).rotZ(540).scale(0.9f), 6));
		scene.at(scene.age() + 8, scene::stop);
		Sfx.play(player.level(), player.position(), SoundEvents.TRIDENT_RETURN, 0.8f, 1.2f);
	}

	/** The Canopy Stride set bonus, once a second: speed and leaf wings while a log is within 6 blocks. */
	public static void canopy(ServerPlayer player) {
		boolean near = nearLog(player.level(), player.blockPosition());
		Buffs.set(player, "canopy_stride", near, StatMap.of(SPEED, 30), "canopy");
		WINGS.show(player, near, ForageAbilities::wingScene);
	}

	private static boolean nearLog(ServerLevel level, BlockPos centre) {
		for (BlockPos pos : BlockPos.betweenClosed(centre.offset(-LOG_RADIUS, -LOG_RADIUS, -LOG_RADIUS), centre.offset(LOG_RADIUS, LOG_RADIUS, LOG_RADIUS))) {
			if (level.getBlockState(pos).is(BlockTags.LOGS)) {
				return true;
			}
		}
		return false;
	}

	private static Scene wingScene(ServerPlayer player) {
		Scene scene = Scene.on(player).budget(SceneVfx.Kind.COSMETIC, 4);
		List<DisplayElement> panels = new ArrayList<>();
		for (int i = 0; i < 4; i++) {
			DisplayElement leaf = Displays.fullBright(Displays.block(Blocks.OAK_LEAVES.defaultBlockState(), Xf.identity().scale(0.1f).centered()));
			leaf.setOverridePos(player.position());
			leaf.setTeleportDuration(3);
			panels.add(scene.add(leaf));
		}
		int[] frame = {0};
		scene.every(3, () -> {
			frame[0]++;
			double yaw = Math.toRadians(player.getYRot());
			Vec3 right = new Vec3(-Math.cos(yaw), 0, -Math.sin(yaw));
			Vec3 back = new Vec3(Math.sin(yaw), 0, -Math.cos(yaw));
			float flap = frame[0] % 2 == 0 ? 14 : -8;
			for (int i = 0; i < panels.size(); i++) {
				int side = i < 2 ? -1 : 1;
				int row = i % 2;
				DisplayElement leaf = panels.get(i);
				leaf.setOverridePos(player.position().add(0, 1.5 - row * 0.4, 0).add(right.scale(side * (0.4 + row * 0.2))).add(back.scale(0.3)));
				scene.tween(leaf, Xf.identity().rotY(-player.getYRot()).rotZ(side * (40 + flap)).scale(0.7f, 0.5f, 0.08f).centered(), 3);
			}
		});
		return scene.start();
	}

	/** Every 80 logs: ten seconds of faster mining, with an amber trail at the wearer's feet. */
	private static void sapRush(ServerPlayer player) {
		Buffs.give(player, "sap_rush", StatMap.of(MINING_SPEED, 150), SAP_RUSH_TICKS);
		Sfx.play(player.level(), player.position(), SoundEvents.HONEY_BLOCK_SLIDE, 1f, 1.4f);
		Tasks.Handle[] trail = {null};
		long end = Tasks.tick() + SAP_RUSH_TICKS;
		trail[0] = Tasks.every(4, () -> {
			if (Tasks.tick() >= end || !player.isAlive()) {
				trail[0].cancel();
				return;
			}
			player.level().sendParticles(new DustParticleOptions(0xFFB300, 1.1f), player.getX(), player.getY() + 0.15, player.getZ(), 4, 0.25, 0.05, 0.25, 0);
		});
	}
}
