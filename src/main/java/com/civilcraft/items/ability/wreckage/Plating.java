package com.civilcraft.items.ability.wreckage;

import static com.civilcraft.stats.Stat.CRIT_DAMAGE;
import static com.civilcraft.stats.Stat.DEFENSE;
import static com.civilcraft.stats.Stat.SPEED;
import static com.civilcraft.stats.Stat.STRENGTH;

import com.civilcraft.items.ability.gather.Buffs;
import com.civilcraft.items.ability.slayer.Gear;
import com.civilcraft.items.ability.slayer.PlayerState;
import com.civilcraft.stats.StatMap;
import com.civilcraft.stats.Vitals;
import com.civilcraft.stats.damage.Damage;
import com.civilcraft.vfx.Displays;
import com.civilcraft.vfx.Fx;
import com.civilcraft.vfx.Scene;
import com.civilcraft.vfx.SceneVfx;
import com.civilcraft.vfx.Xf;
import eu.pb4.polymer.virtualentity.api.elements.ItemDisplayElement;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Display;

/**
 * The two suits. Crewseal shuts itself tight when an enemy is close. Ringplate lights its seams while the wearer is moving
 * fast or off the ground. Both keep an aura going for as long as the whole set is on and end it themselves when it is not.
 */
public final class Plating {
	public static final String CREWSEAL = "crewseal";
	public static final String RINGPLATE = "ringplate";

	static final double NEAR = 6;
	static final double MEND = 0.02;
	static final int MEND_EVERY = 4;
	private static final String SEALED = "crewseal_sealed";
	private static final String LIT = "ringplate_lit";

	private static final PlayerState<List<Scene>> AURAS = PlayerState.of(ArrayList::new, scenes -> scenes.forEach(Scene::stop));
	private static final PlayerState<int[]> BEAT = PlayerState.of(() -> new int[1]);

	private Plating() {
	}

	/** What Crewseal gives while an enemy is within {@code NEAR} blocks. */
	public static StatMap sealed() {
		return StatMap.of(DEFENSE, 50, STRENGTH, 25);
	}

	/** What Ringplate gives while the wearer is sprinting or in the air. */
	public static StatMap lit() {
		return StatMap.of(SPEED, 40, CRIT_DAMAGE, 30);
	}

	/** Once a second while all four pieces of Crewseal are worn. */
	public static void crewseal(ServerPlayer player) {
		aura(player, CREWSEAL);
		boolean near = !Gear.nearby(player.level(), player.position(), NEAR, Gear.enemies(player)).isEmpty();
		Buffs.set(player, SEALED, near, sealed(), CREWSEAL);
		int[] beat = BEAT.get(player);
		if (near && ++beat[0] % MEND_EVERY == 0) {
			Damage.heal(player, Vitals.maxHp(player) * MEND);
			Fx.ring(player.level(), player.position(), 1.6, Hue.HAZARD, 12, "ring_clean");
		}
	}

	/** Once a second while all four pieces of Ringplate are worn. */
	public static void ringplate(ServerPlayer player) {
		aura(player, RINGPLATE);
		Buffs.set(player, LIT, player.isSprinting() || !player.onGround(), lit(), RINGPLATE);
	}

	/** Starts the suit's aura if it is not running. Each scene ends itself once the set is off. */
	private static void aura(ServerPlayer player, String set) {
		List<Scene> scenes = AURAS.get(player);
		if (!scenes.isEmpty() && scenes.stream().noneMatch(Scene::isEnded)) {
			return;
		}
		scenes.forEach(Scene::stop);
		scenes.clear();
		if (set.equals(CREWSEAL)) {
			scenes.add(Fx.aura(player, Hue.HAZARD, 0, "weld_flash"));
			scenes.add(beacon(player));
		} else {
			scenes.add(Fx.aura(player, Hue.RIM, 0, "iris_aperture"));
			scenes.add(segment(player));
		}
		for (Scene scene : scenes) {
			scene.every(20, () -> {
				if (Gear.setForm(player, set) == 0) {
					scenes.forEach(Scene::stop);
				}
			});
		}
	}

	/** An amber lamp over the head that turns and flashes, and a dotted hazard ring turning slowly under the feet. */
	private static Scene beacon(ServerPlayer player) {
		float top = player.getBbHeight() + 0.45f;
		Scene scene = Scene.on(player).budget(SceneVfx.Kind.COSMETIC, 2);
		ItemDisplayElement lamp = scene.add(Displays.billboard(Displays.fullBright(Displays.item(Fx.stack("orb_core", Hue.HAZARD), Xf.at(0, top, 0).scale(0.4f))),
			Display.BillboardConstraints.CENTER));
		ItemDisplayElement ground = scene.add(Displays.fullBright(Displays.item(Fx.stack("ring_dotted", Hue.ORANGE), Xf.at(0, 0.05, 0).rotX(90).scale(1.8f))));
		scene.every(4, () -> {
			boolean on = (scene.age() / 4) % 3 != 2;
			scene.tween(lamp, Xf.at(0, top, 0).scale(on ? 0.55f : 0.15f), 2);
			scene.tween(ground, Xf.at(0, 0.05, 0).rotY(scene.age() * 3f).rotX(90).scale(1.8f), 4);
		});
		return scene.start();
	}

	/** A ring segment that turns flat over the head, with its edge lit. */
	private static Scene segment(ServerPlayer player) {
		float top = player.getBbHeight() + 0.5f;
		Scene scene = Scene.on(player).budget(SceneVfx.Kind.COSMETIC, 2);
		ItemDisplayElement arc = scene.add(Displays.fullBright(Displays.item(Fx.stack("ring_segment", Hue.STEEL), Xf.at(0, top, 0).rotX(90).scale(0.9f))));
		ItemDisplayElement edge = scene.add(Displays.fullBright(Displays.item(Fx.stack("ring_clean", Hue.RIM), Xf.at(0, top + 0.02, 0).rotX(90).scale(1.1f))));
		scene.every(2, () -> {
			scene.tween(arc, Xf.at(0, top + 0.03 * Math.sin(scene.age() / 7.0), 0).rotY(scene.age() * 8f).rotX(90).scale(0.9f), 2);
			scene.tween(edge, Xf.at(0, top + 0.05 + 0.03 * Math.sin(scene.age() / 7.0), 0).rotY(-scene.age() * 5f).rotX(90).scale(1.1f), 2);
		});
		return scene.start();
	}
}
