package com.civilcraft.items.ability.reatom;

import static com.civilcraft.stats.Stat.CRIT_DAMAGE;
import static com.civilcraft.stats.Stat.DEFENSE;
import static com.civilcraft.stats.Stat.HEALTH;
import static com.civilcraft.stats.Stat.STRENGTH;

import com.civilcraft.core.Tasks;
import com.civilcraft.items.ability.gather.Buffs;
import com.civilcraft.items.ability.slayer.Gear;
import com.civilcraft.items.ability.slayer.PlayerState;
import com.civilcraft.stats.StatMap;
import com.civilcraft.stats.damage.DamageEvents;
import com.civilcraft.vfx.Displays;
import com.civilcraft.vfx.Fx;
import com.civilcraft.vfx.Scene;
import com.civilcraft.vfx.SceneVfx;
import com.civilcraft.vfx.Xf;
import eu.pb4.polymer.virtualentity.api.elements.ItemDisplayElement;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.server.level.ServerPlayer;

/**
 * The two sets. Ashcast settles over you when you stand still. Emberbuilt takes a charge of heat from every kill. Both keep an
 * aura of smoke and embers running while the whole set is on and stop it themselves the moment it is not.
 */
public final class Frames {
	public static final String ASHCAST = "ashcast";
	public static final String EMBERBUILT = "emberbuilt";

	static final int SETTLE_AFTER = 3;
	static final double STILL = 0.6;
	static final int HEAT_MOST = 5;
	static final int HEAT_TICKS = 200;
	private static final String SETTLED = "ashcast_settled";
	private static final String HEAT = "emberbuilt_heat";

	private static final PlayerState<List<Scene>> AURAS = PlayerState.of(ArrayList::new, scenes -> scenes.forEach(Scene::stop));
	private static final PlayerState<double[]> WATCH = PlayerState.of(() -> new double[4]);
	private static final PlayerState<int[]> CHARGES = PlayerState.of(() -> new int[2]);
	private static boolean ready;

	private Frames() {
	}

	public static void init() {
		if (ready) {
			return;
		}
		ready = true;
		DamageEvents.MOB_KILLED.register((killer, mob, profile, shares) -> {
			if (killer != null && Gear.setForm(killer, EMBERBUILT) > 0) {
				heat(killer);
				Fx.burst(killer.level(), Smoke.chest(mob), 1.0, Smoke.EMBER, 8, 16, "ember");
			}
		});
	}

	/** Stats Ashcast gives while you stand settled. */
	public static StatMap settled() {
		return StatMap.of(DEFENSE, 150, HEALTH, 60);
	}

	/** Stats Emberbuilt gives for a number of charges of heat, counted up to five. */
	public static StatMap heated(int charges) {
		int count = Math.min(HEAT_MOST, Math.max(0, charges));
		return StatMap.of(STRENGTH, 30 * count, CRIT_DAMAGE, 8 * count);
	}

	/** Once a second while all four pieces of Ashcast are worn. */
	public static void ashcast(ServerPlayer player) {
		aura(player, ASHCAST);
		double[] watch = WATCH.get(player);
		boolean still = Math.hypot(player.getX() - watch[0], player.getZ() - watch[1]) < STILL;
		watch[0] = player.getX();
		watch[1] = player.getZ();
		watch[2] = still ? watch[2] + 1 : 0;
		if (watch[2] < SETTLE_AFTER) {
			return;
		}
		if (!Buffs.has(player, SETTLED)) {
			Fx.ring(player.level(), player.position(), 2.4, Smoke.ASH, 16, "ring_cracked");
			Fx.burst(player.level(), player.position().add(0, 2.0, 0), 1.2, Smoke.SMOKE, 10, 24, "smoke_puff");
		}
		Buffs.give(player, SETTLED, settled(), 30);
	}

	/** Once a second while all four pieces of Emberbuilt are worn. */
	public static void emberbuilt(ServerPlayer player) {
		aura(player, EMBERBUILT);
		int[] charges = CHARGES.get(player);
		if (charges[0] > 0 && Tasks.tick() - charges[1] > HEAT_TICKS) {
			charges[0] = 0;
		}
	}

	private static void heat(ServerPlayer player) {
		int[] charges = CHARGES.get(player);
		if (Tasks.tick() - charges[1] > HEAT_TICKS) {
			charges[0] = 0;
		}
		charges[0] = Math.min(HEAT_MOST, charges[0] + 1);
		charges[1] = (int) Tasks.tick();
		Buffs.give(player, HEAT, heated(charges[0]), HEAT_TICKS);
		Smoke.tell(player, "&6Heat " + charges[0]);
	}

	/** Starts the set's aura if it is not running. Each scene ends itself once the set is off. */
	private static void aura(ServerPlayer player, String set) {
		List<Scene> scenes = AURAS.get(player);
		if (!scenes.isEmpty() && scenes.stream().noneMatch(Scene::isEnded)) {
			return;
		}
		scenes.forEach(Scene::stop);
		scenes.clear();
		if (set.equals(ASHCAST)) {
			scenes.add(Fx.aura(player, Smoke.SMOKE, 0, "smoke_puff"));
			scenes.add(Fx.aura(player, Smoke.ASH, 0, "wisp"));
		} else {
			scenes.add(Fx.aura(player, Smoke.EMBER, 0, "ember"));
			scenes.add(Fx.aura(player, Smoke.SMOKE, 0, "smoke_puff"));
			scenes.add(brand(player));
		}
		for (Scene scene : scenes) {
			scene.every(20, () -> {
				if (Gear.setForm(player, set) == 0) {
					scenes.forEach(Scene::stop);
				}
			});
		}
	}

	/** A cracked ring of ember on the ground that turns slowly under the wearer, brighter with every charge of heat. */
	private static Scene brand(ServerPlayer player) {
		Scene scene = Scene.on(player).budget(SceneVfx.Kind.COSMETIC, 2);
		ItemDisplayElement ring = scene.add(Displays.fullBright(Displays.item(Fx.stack("ring_cracked", Smoke.EMBER), Xf.at(0, 0.05, 0).rotX(90).scale(2.2f))));
		ItemDisplayElement core = scene.add(Displays.fullBright(Displays.item(Fx.stack("circle_sectors", Smoke.GLOW), Xf.at(0, 0.07, 0).rotX(90).scale(1.5f))));
		scene.every(2, () -> {
			int charges = CHARGES.get(player)[0];
			float swell = 2.2f + 0.12f * charges;
			scene.tween(ring, Xf.at(0, 0.05, 0).rotY(scene.age() * 3f).rotX(90).scale(swell), 2);
			scene.tween(core, Xf.at(0, 0.07, 0).rotY(-scene.age() * 5f).rotX(90).scale(1.5f), 2);
		});
		return scene.start();
	}
}
