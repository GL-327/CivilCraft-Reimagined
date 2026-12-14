package com.civilcraft.items.ability.deepgather;

import static com.civilcraft.stats.Stat.FARMING_FORTUNE;
import static com.civilcraft.stats.Stat.FISHING_SPEED;
import static com.civilcraft.stats.Stat.FORAGING_FORTUNE;
import static com.civilcraft.stats.Stat.MINING_FORTUNE;

import com.civilcraft.core.Tasks;
import com.civilcraft.gather.GatherBlocks;
import com.civilcraft.gather.Gathering;
import com.civilcraft.items.ability.gather.Buffs;
import com.civilcraft.items.ability.slayer.Gear;
import com.civilcraft.items.ability.slayer.PlayerState;
import com.civilcraft.items.relic.Relics;
import com.civilcraft.stats.StatMap;
import com.civilcraft.vfx.Displays;
import com.civilcraft.vfx.Fx;
import com.civilcraft.vfx.Scene;
import com.civilcraft.vfx.SceneVfx;
import com.civilcraft.vfx.Xf;
import com.civilcraft.world.protect.Protection;
import eu.pb4.polymer.virtualentity.api.elements.ItemDisplayElement;
import java.util.ArrayList;
import java.util.List;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Display;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.CropBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

/** The two worn sets and the two relics. Each set keeps an aura running while it is whole and stops it the moment it is not. */
public final class Rigs {
	public static final String SEAMWARDEN = "seamwarden";
	public static final String LAMPWRIGHT = "lampwright";
	public static final String STYLUS = "strata_stylus";
	public static final String GLASS = "weather_glass";

	static final int DEEP_FORTUNE = 50;
	static final int FIELD_FORTUNE = 45;
	static final int STYLUS_STEP = 6;
	static final int STYLUS_MAX = 5;
	static final int LONG_DAY_EVERY = 10;
	static final int LONG_DAY_CROPS = 6;
	private static final PlayerState<List<Scene>> AURAS = PlayerState.of(ArrayList::new, scenes -> scenes.forEach(Scene::stop));
	private static final PlayerState<int[]> BEAT = PlayerState.of(() -> new int[1]);
	private static final PlayerState<long[]> STACK = PlayerState.of(() -> new long[2]);
	private static boolean ready;

	private Rigs() {
	}

	public static void init() {
		if (ready) {
			return;
		}
		ready = true;
		Buffs.init();
		Gathering.HARVEST.register(Rigs::stylus);
		ServerLifecycleEvents.SERVER_STARTED.register(server -> Tasks.every(20, Rigs::glass));
	}

	/** Strata Stylus: each ore mined adds Mining Fortune for a few seconds, up to five times. */
	private static void stylus(Gathering.Harvest harvest) {
		ServerPlayer player = harvest.player();
		if (harvest.kind() != Gathering.Kind.MINING || !GatherBlocks.isOre(harvest.state()) || !Relics.has(player, STYLUS)) {
			return;
		}
		long[] stack = STACK.get(player);
		stack[1] = Tasks.tick() - stack[0] <= 200 ? Math.min(STYLUS_MAX, stack[1] + 1) : 1;
		stack[0] = Tasks.tick();
		Buffs.give(player, "strata_stylus", StatMap.of(MINING_FORTUNE, STYLUS_STEP * (int) stack[1]), 200);
	}

	/** Weather Glass: in rain the glass gives Foraging Fortune, Farming Fortune and Fishing Speed. */
	private static void glass() {
		for (ServerPlayer player : Tasks.server().getPlayerList().getPlayers()) {
			boolean on = Relics.has(player, GLASS) && player.level().isRaining();
			Buffs.set(player, "weather_glass", on, StatMap.of(FORAGING_FORTUNE, 20, FARMING_FORTUNE, 20, FISHING_SPEED, 12), null);
		}
	}

	/** Once a second while all four pieces of Seamwarden are worn. */
	public static void seamwarden(ServerPlayer player) {
		aura(player, SEAMWARDEN, Deep.AMBER, "shard");
		ServerLevel level = player.level();
		BlockPos pos = player.blockPosition();
		boolean deep = pos.getY() < 60 && !level.canSeeSky(pos);
		Buffs.set(player, "seamwarden_deep", deep, StatMap.of(MINING_FORTUNE, DEEP_FORTUNE), SEAMWARDEN);
		if (deep && ++BEAT.get(player)[0] % 6 == 0) {
			Fx.ring(level, player.position().add(0, 0.06, 0), 2.4, Deep.TEAL, 16, "seismic_wave");
		}
	}

	/** Once a second while all four pieces of Lampwright are worn. */
	public static void lampwright(ServerPlayer player) {
		aura(player, LAMPWRIGHT, Deep.GREEN, "spore");
		ServerLevel level = player.level();
		BlockPos centre = player.blockPosition();
		List<BlockPos> young = new ArrayList<>();
		boolean near = false;
		for (BlockPos pos : BlockPos.betweenClosed(centre.offset(-5, -2, -5), centre.offset(5, 2, 5))) {
			BlockState state = level.getBlockState(pos);
			if (state.getBlock() instanceof CropBlock crop) {
				near = true;
				if (!crop.isMaxAge(state) && pos.distSqr(centre) <= 16 && young.size() < LONG_DAY_CROPS) {
					young.add(pos.immutable());
				}
			}
		}
		Buffs.set(player, "lampwright_field", near, StatMap.of(FARMING_FORTUNE, FIELD_FORTUNE), LAMPWRIGHT);
		if (!young.isEmpty() && ++BEAT.get(player)[0] % LONG_DAY_EVERY == 0) {
			for (BlockPos pos : young) {
				BlockState state = level.getBlockState(pos);
				if (state.getBlock() instanceof CropBlock crop && !crop.isMaxAge(state)
					&& !Protection.evaluate(Protection.Query.block(Protection.Action.BREAK, player, pos)).denied()) {
					level.setBlock(pos, crop.getStateForAge(crop.getAge(state) + 1), Block.UPDATE_CLIENTS);
					Fx.burst(level, Vec3.atCenterOf(pos), 0.5, Deep.MAGENTA, 2, 12, "spore");
				}
			}
		}
	}

	private static void aura(ServerPlayer player, String set, int rgb, String sprite) {
		List<Scene> scenes = AURAS.get(player);
		if (!scenes.isEmpty() && scenes.stream().noneMatch(Scene::isEnded)) {
			return;
		}
		scenes.forEach(Scene::stop);
		scenes.clear();
		scenes.add(Fx.aura(player, rgb, 0, sprite));
		scenes.add(set.equals(SEAMWARDEN) ? lamp(player, "seismic_wave", Deep.AMBER, 0.5f, 90f) : lamp(player, "lamp_bloom", Deep.MAGENTA, 0.9f, 0f));
		for (Scene scene : scenes) {
			scene.every(20, () -> {
				if (Gear.setForm(player, set) == 0) {
					scenes.forEach(Scene::stop);
				}
			});
		}
	}

	/** A sprite that turns over the head: a flat seismic ring for the miner, a facing bloom for the farmer. */
	private static Scene lamp(ServerPlayer player, String sprite, int rgb, float size, float flat) {
		float top = player.getBbHeight() + 0.45f;
		Scene scene = Scene.on(player).budget(SceneVfx.Kind.COSMETIC, 1);
		ItemDisplayElement shown = scene.add(Displays.fullBright(Displays.item(Fx.stack(sprite, rgb), Xf.at(0, top, 0).rotX(flat).scale(size))));
		if (flat == 0f) {
			Displays.billboard(shown, Display.BillboardConstraints.CENTER);
		}
		scene.every(2, () -> scene.tween(shown, Xf.at(0, top + 0.04 * Math.sin(scene.age() / 6.0), 0).rotX(flat).rotZ(flat == 0f ? 0f : scene.age() * 5f)
			.scale((float) (size * (1 + 0.1 * Math.sin(scene.age() / 5.0)))), 2));
		return scene.start();
	}
}
