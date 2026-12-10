package com.civilcraft.items.ability.deepgather;

import static com.civilcraft.stats.Stat.FISHING_SPEED;
import static com.civilcraft.stats.Stat.SEA_CREATURE_CHANCE;

import com.civilcraft.core.Tasks;
import com.civilcraft.core.text.Txt;
import com.civilcraft.gather.Fishing;
import com.civilcraft.gather.Gathering;
import com.civilcraft.items.AbilityUse;
import com.civilcraft.items.CustomItems;
import com.civilcraft.items.ability.gather.Buffs;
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
import java.util.List;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.projectile.FishingHook;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.storage.loot.BuiltInLootTables;
import net.minecraft.world.level.storage.loot.LootParams;
import net.minecraft.world.level.storage.loot.parameters.LootContextParamSets;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;
import net.minecraft.world.phys.Vec3;

/**
 * The fishing pair. The Sounding Rod listens to the water under the bobber and hauls up a shoal. The Tidewheel Rod stills the water
 * round the bobber for a while and keeps a table of the catches it has seen.
 */
public final class Soundings {
	public static final String ROD = "sounding_rod";
	public static final String WHEEL = "tidewheel_rod";

	static final int SHOAL = 5;
	static final int SLACK_TICKS = 400;
	static final int SLACK_SPEED = 120;
	static final int SLACK_CHANCE = 6;
	static final int TABLE_STEP = 6;
	static final int TABLE_MAX = 10;
	static final int TABLE_WINDOW = 600;
	private static final PlayerState<long[]> TABLE = PlayerState.of(() -> new long[2]);
	private static boolean ready;

	private Soundings() {
	}

	public static void init() {
		if (ready) {
			return;
		}
		ready = true;
		Buffs.init();
		Fishing.CATCH.register(Soundings::caught);
	}

	private static void caught(Fishing.Catch fish) {
		ServerPlayer player = fish.player();
		if (!WHEEL.equals(CustomItems.idOf(player.getMainHandItem()))) {
			return;
		}
		long[] table = TABLE.get(player);
		long now = Tasks.tick();
		table[1] = now - table[0] <= TABLE_WINDOW ? Math.min(TABLE_MAX, table[1] + 1) : 1;
		table[0] = now;
		Buffs.give(player, "tide_table", StatMap.of(FISHING_SPEED, TABLE_STEP * (int) table[1]), TABLE_WINDOW);
	}

	private static FishingHook water(ServerPlayer player) {
		FishingHook hook = player.fishing;
		if (hook == null || !hook.isInWater()) {
			Txt.actionBar(player, "&cCast your line into water first.");
			return null;
		}
		return hook;
	}

	/** Sound: a ping goes down, shows what swims under the bobber and then the shoal is drawn in. */
	public static boolean sound(AbilityUse use) {
		ServerPlayer player = use.player();
		ServerLevel level = use.level();
		FishingHook hook = water(player);
		if (hook == null) {
			return false;
		}
		Vec3 at = hook.position();
		ItemStack rod = use.stack();
		// Wind-up: the dish rings and the first sweep spreads on the surface.
		Fx.ring(level, at.add(0, 0.1, 0), 1.5, Deep.BLUE, 12, "sonar_sweep");
		Fx.orb(level, at.add(0, 0.3, 0), 0.5, Deep.BLUE, 10);
		Sfx.play(level, at, SoundEvents.SCULK_CLICKING, 1.4f, 0.5f);
		// Strike: the ping runs down and out, and the fish under it show as shapes that rise.
		Tasks.later(6, () -> {
			Deep.waves(level, at.add(0, 0.1, 0), 12, Deep.BLUE, 3, "sonar_sweep");
			Fx.pillar(level, at.add(0, -3.0, 0), 3.0, 0.4, Deep.BLUE, 14);
			Sfx.play(level, at, SoundEvents.BUBBLE_COLUMN_UPWARDS_AMBIENT, 1.2f, 0.6f);
		});
		List<DisplayElement> shapes = new ArrayList<>();
		Scene scene = Scene.at(level, at).budget(SceneVfx.Kind.COSMETIC, SHOAL).lifetime(60);
		for (int i = 0; i < SHOAL; i++) {
			double a = i * Math.PI * 2 / SHOAL;
			shapes.add(scene.add(Displays.fullBright(Displays.item(new ItemStack(i % 2 == 0 ? Items.COD : Items.SALMON), Xf.at(Math.cos(a) * 2.2, -3.2, Math.sin(a) * 2.2).scale(0.5f))), 0, 0, 0));
		}
		scene.at(8, () -> {
			for (int i = 0; i < SHOAL; i++) {
				double a = i * Math.PI * 2 / SHOAL;
				scene.tween(shapes.get(i), Xf.at(Math.cos(a) * 1.6, -1.2, Math.sin(a) * 1.6).rotY((float) (i * 70)).scale(0.6f), 16);
			}
		});
		scene.start();
		// Follow-through: one fish at a time leaves the shoal in an arc to the angler. Each is a real catch.
		for (int i = 0; i < SHOAL; i++) {
			int k = i;
			Tasks.later(26 + i * 6, () -> pull(player, level, at, rod, shapes.get(k), scene, k));
		}
		// Aftermath: the water settles.
		Tasks.later(26 + SHOAL * 6 + 6, () -> {
			Fx.ring(level, at.add(0, 0.1, 0), 3.0, Deep.BLUE, 16, "ring_double");
			Sfx.play(level, at, SoundEvents.GENERIC_SPLASH, 0.8f, 1.2f);
		});
		return true;
	}

	private static void pull(ServerPlayer player, ServerLevel level, Vec3 at, ItemStack rod, DisplayElement shape, Scene scene, int k) {
		if (!player.isAlive() || player.level() != level || scene.isEnded()) {
			return;
		}
		LootParams params = new LootParams.Builder(level)
			.withParameter(LootContextParams.ORIGIN, at)
			.withParameter(LootContextParams.TOOL, rod)
			.withParameter(LootContextParams.THIS_ENTITY, player)
			.create(LootContextParamSets.FISHING);
		List<ItemStack> loot = new ArrayList<>(level.getServer().reloadableRegistries().getLootTable(BuiltInLootTables.FISHING).getRandomItems(params));
		Fishing.caught(player, loot, false, false);
		Vec3 to = player.position().add(0, 1.0, 0).subtract(at);
		scene.tween(shape, Xf.at(to.x * 0.5, 2.0, to.z * 0.5).rotZ(160).scale(0.7f), 5);
		Tasks.later(5, () -> {
			scene.tween(shape, Xf.at(to).rotZ(320).scale(0.2f), 4);
			for (ItemStack stack : loot) {
				Gathering.give(player, stack);
			}
		});
		Sfx.play(level, at, SoundEvents.GENERIC_SPLASH, 0.7f, 1.0f + k * 0.12f);
		Fx.burst(level, at, 0.8, Deep.BLUE, 4, 12, "spark");
	}

	/** Slack Tide: the water round the bobber goes still, bites come faster and the sea gives more. */
	public static boolean slack(AbilityUse use) {
		ServerPlayer player = use.player();
		ServerLevel level = use.level();
		FishingHook hook = water(player);
		if (hook == null) {
			return false;
		}
		Vec3 at = hook.position();
		// Wind-up: the dial is set and a light gathers.
		Fx.orb(level, at.add(0, 0.8, 0), 0.7, Deep.BLUE, 12);
		Fx.ring(level, at.add(0, 0.1, 0), 1.2, Deep.BLUE, 10, "ring_double");
		Sfx.play(level, at, SoundEvents.BELL_BLOCK, 1f, 0.5f);
		// Strike: a dome of still water closes over it.
		Tasks.later(8, () -> {
			Fx.dome(level, at, 3.5, Deep.BLUE, 40);
			Fx.impact(level, at, 0.7, Deep.BLUE);
			Buffs.give(player, "slack_tide", StatMap.of(FISHING_SPEED, SLACK_SPEED, SEA_CREATURE_CHANCE, SLACK_CHANCE), SLACK_TICKS);
			Sfx.play(level, at, SoundEvents.BEACON_ACTIVATE, 1f, 1.5f);
		});
		// Follow-through: a flat dial turns on the surface for as long as the tide is slack.
		Tasks.later(8, () -> {
			Scene scene = Scene.at(level, at.add(0, 0.12, 0)).budget(SceneVfx.Kind.COSMETIC, 2).lifetime(SLACK_TICKS);
			DisplayElement dial = scene.add(Displays.fullBright(Displays.item(Fx.stack("sonar_sweep", Deep.BLUE), Xf.identity().rotX(90).scale(5.5f))));
			scene.every(4, () -> scene.tween(dial, Xf.identity().rotX(90).rotZ(scene.age() * 4f).scale(5.5f), 4));
			scene.at(SLACK_TICKS - 12, () -> scene.tween(dial, Xf.identity().rotX(90).scale(0.2f), 10));
			scene.start();
		});
		// Aftermath: a ring and a chime when it ends.
		Tasks.later(SLACK_TICKS, () -> {
			Fx.ring(level, at.add(0, 0.1, 0), 4.0, Deep.BLUE, 16, "ring_double");
			Sfx.play(level, at, SoundEvents.BELL_RESONATE, 0.8f, 1.2f);
		});
		return true;
	}
}
