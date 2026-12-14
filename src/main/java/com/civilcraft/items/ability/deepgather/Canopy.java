package com.civilcraft.items.ability.deepgather;

import static com.civilcraft.stats.Stat.FORAGING_FORTUNE;

import com.civilcraft.core.Tasks;
import com.civilcraft.core.text.Txt;
import com.civilcraft.gather.GatherBlocks;
import com.civilcraft.gather.Gathering;
import com.civilcraft.gather.PlacedBlocks;
import com.civilcraft.items.AbilityUse;
import com.civilcraft.items.CustomItems;
import com.civilcraft.items.ability.gather.Buffs;
import com.civilcraft.items.ability.gather.Chain;
import com.civilcraft.items.ability.gather.Flood;
import com.civilcraft.items.ability.gather.Lodes;
import com.civilcraft.items.ability.slayer.PlayerState;
import com.civilcraft.stats.StatMap;
import com.civilcraft.vfx.Displays;
import com.civilcraft.vfx.Fx;
import com.civilcraft.vfx.Scene;
import com.civilcraft.vfx.SceneVfx;
import com.civilcraft.vfx.Sfx;
import com.civilcraft.vfx.Xf;
import eu.pb4.polymer.virtualentity.api.elements.DisplayElement;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;

/**
 * The foraging pair. The Rigline Axe drops a tree crown first and sends its logs down a line to your pack. The Resin Adze taps a
 * tree so that every log in it pays extra while the resin runs.
 */
public final class Canopy {
	public static final String AXE = "rigline_axe";
	public static final String ADZE = "resin_adze";

	static final int FELL_LOGS = 32;
	static final int LINE_LOGS = 64;
	static final int FELL_COOLDOWN = 20;
	static final int TAP_LOGS = 40;
	static final int TAP_TICKS = 400;
	static final int TAP_FORTUNE = 100;
	static final int FLOW_STEP = 10;
	static final int FLOW_MAX = 100;
	static final int FLOW_WINDOW = 60;
	private static final PlayerState<long[]> FELL_READY = PlayerState.of(() -> new long[1]);
	private static final PlayerState<long[]> FLOW = PlayerState.of(() -> new long[2]);
	private static boolean ready;

	private Canopy() {
	}

	public static void init() {
		if (ready) {
			return;
		}
		ready = true;
		Chain.init();
		Buffs.init();
		Lodes.init();
		Gathering.HARVEST.register(Canopy::harvested);
	}

	private static List<BlockPos> tree(ServerLevel level, BlockPos start, BlockState sample, int limit) {
		String wood = GatherBlocks.woodType(sample);
		List<BlockPos> logs = new ArrayList<>(Flood.connected(start, limit, pos -> {
			BlockState state = level.getBlockState(pos);
			return state.is(BlockTags.LOGS) && wood.equals(GatherBlocks.woodType(state)) && !PlacedBlocks.isPlaced(level, pos);
		}));
		logs.sort((a, b) -> Integer.compare(b.getY(), a.getY()));
		return logs;
	}

	private static void harvested(Gathering.Harvest harvest) {
		ServerPlayer player = harvest.player();
		if (harvest.kind() != Gathering.Kind.FORAGING) {
			return;
		}
		String held = CustomItems.idOf(player.getMainHandItem());
		if (ADZE.equals(held)) {
			long[] flow = FLOW.get(player);
			long now = Tasks.tick();
			flow[1] = now - flow[0] <= FLOW_WINDOW ? Math.min(FLOW_MAX / FLOW_STEP, flow[1] + 1) : 1;
			flow[0] = now;
			Buffs.give(player, "resin_flow", StatMap.of(FORAGING_FORTUNE, FLOW_STEP * (int) flow[1]), FLOW_WINDOW);
		}
		if (!AXE.equals(held) || Chain.active()) {
			return;
		}
		long[] ready = FELL_READY.get(player);
		if (Tasks.tick() < ready[0]) {
			return;
		}
		List<BlockPos> logs = tree(player.level(), harvest.pos(), harvest.state(), FELL_LOGS);
		if (!logs.isEmpty()) {
			ready[0] = Tasks.tick() + FELL_COOLDOWN;
			slide(player, logs);
		}
	}

	/** Crown first, each log riding a line to the player and into their pack. */
	private static void slide(ServerPlayer player, List<BlockPos> logs) {
		ServerLevel level = player.level();
		Chain.breakAll(player, AXE, logs, 1, true, state -> state.is(BlockTags.LOGS), pos -> ride(player, level, pos, level.getBlockState(pos)));
	}

	private static void ride(ServerPlayer player, ServerLevel level, BlockPos pos, BlockState state) {
		Vec3 from = Vec3.atCenterOf(pos);
		Vec3 to = player.position().add(0, 1.0, 0).subtract(from);
		Scene scene = Scene.at(level, from).budget(SceneVfx.Kind.COSMETIC, 1).lifetime(12);
		DisplayElement log = scene.add(Displays.block(state, Xf.identity().scale(0.9f).centered()));
		scene.at(1, () -> scene.tween(log, Xf.at(to).rotZ(120).scale(0.3f).centered(), 8));
		scene.start();
		Sfx.play(level, from, SoundEvents.WOOD.breakSound().orElseThrow().value(), 0.5f, 1.0f + level.getRandom().nextFloat() * 0.5f);
	}

	/** Ride the Line: a rope runs from the crown to you and the whole tree comes down it. */
	public static boolean rig(AbilityUse use) {
		ServerPlayer player = use.player();
		ServerLevel level = use.level();
		BlockHitResult hit = Deep.looking(player, 24);
		BlockState state = hit == null ? null : level.getBlockState(hit.getBlockPos());
		if (state == null || !state.is(BlockTags.LOGS) || PlacedBlocks.isPlaced(level, hit.getBlockPos())) {
			Txt.actionBar(player, "&7Look at a tree you did not build.");
			return false;
		}
		List<BlockPos> logs = tree(level, hit.getBlockPos(), state, LINE_LOGS - 1);
		logs.add(hit.getBlockPos());
		logs.sort((a, b) -> Integer.compare(b.getY(), a.getY()));
		Vec3 crown = Vec3.atCenterOf(logs.get(0));
		Vec3 foot = Vec3.atBottomCenterOf(logs.get(logs.size() - 1));
		Vec3 hand = player.getEyePosition().add(0, -0.4, 0);
		// Wind-up: a ring at the foot and a spark at the crown mark the tree.
		Fx.circle(level, foot.add(0, 0.05, 0), 2.2, Deep.GREEN, 12);
		Fx.orb(level, crown, 0.7, Deep.AMBER, 10);
		Sfx.play(level, hand, SoundEvents.CROSSBOW_LOADING_END.value(), 1f, 0.8f);
		// Strike: the rope snaps taut from the crown to the player.
		Tasks.later(8, () -> {
			Fx.beam(level, crown, hand, Deep.AMBER, logs.size() + 14);
			Fx.bolt(level, crown, hand, Deep.GREEN, 6);
			Sfx.play(level, crown, SoundEvents.CHAIN.placeSound().orElseThrow().value(), 1.2f, 0.6f);
			// Follow-through: the logs come off one by one and slide down.
			Chain.breakAll(player, AXE, logs, 1, true, s -> s.is(BlockTags.LOGS), pos -> ride(player, level, pos, level.getBlockState(pos)));
		});
		// Aftermath: leaves shake loose at the foot.
		Tasks.later(10 + logs.size(), () -> {
			Fx.burst(level, foot.add(0, 1.5, 0), 2.0, Deep.GREEN, 14, 24, "spore");
			Fx.impact(level, foot, 0.8, Deep.GREEN);
		});
		return true;
	}

	/** Tap: the tree you look at bleeds resin from every log. Each one pays extra Foraging Fortune until the resin sets. */
	public static boolean tap(AbilityUse use) {
		ServerPlayer player = use.player();
		ServerLevel level = use.level();
		BlockHitResult hit = Deep.looking(player, 6);
		BlockState state = hit == null ? null : level.getBlockState(hit.getBlockPos());
		if (state == null || !state.is(BlockTags.LOGS) || PlacedBlocks.isPlaced(level, hit.getBlockPos())) {
			Txt.actionBar(player, "&7Look at a tree you did not build.");
			return false;
		}
		BlockPos start = hit.getBlockPos();
		List<BlockPos> logs = tree(level, start, state, TAP_LOGS - 1);
		logs.add(start);
		Vec3 base = Vec3.atCenterOf(start);
		// Wind-up: the spout goes in and a bead forms.
		Fx.burst(level, base, 0.6, Deep.RESIN, 4, 12, "resin_drop");
		Sfx.play(level, base, SoundEvents.HONEY_BLOCK.placeSound().orElseThrow().value(), 1f, 0.7f);
		// Strike: the resin runs up the trunk from the tap.
		Tasks.later(6, () -> {
			Fx.pillar(level, Vec3.atBottomCenterOf(start), 5.0, 0.5, Deep.RESIN, 18);
			Fx.ring(level, Vec3.atBottomCenterOf(start).add(0, 0.06, 0), 2.4, Deep.RESIN, 14, "ring_double");
			Sfx.play(level, base, SoundEvents.HONEY_DRINK.value(), 1f, 0.6f);
		});
		// Follow-through: a drop forms on each log, lowest first, as the resin reaches it.
		int shown = 0;
		for (BlockPos pos : logs) {
			if (shown++ >= 30) {
				break;
			}
			Vec3 at = Vec3.atCenterOf(pos);
			Tasks.later(6 + Math.max(0, pos.getY() - start.getY()) * 2, () -> Fx.burst(level, at, 0.7, Deep.RESIN, 3, 14, "resin_drop"));
		}
		// Aftermath: the tree is marked and pays until the resin sets.
		Tasks.later(8, () -> Lodes.reveal(player, logs, TAP_TICKS, Deep.RESIN, TAP_FORTUNE));
		Tasks.later(TAP_TICKS, () -> Fx.burst(level, base, 1.2, Deep.RESIN, 8, 16, "ember"));
		return true;
	}
}
