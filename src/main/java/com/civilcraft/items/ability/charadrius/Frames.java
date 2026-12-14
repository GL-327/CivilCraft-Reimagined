package com.civilcraft.items.ability.charadrius;

import static com.civilcraft.stats.Stat.CRIT_DAMAGE;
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
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.Display;

/**
 * The two frames. Whitebird takes sickness off everyone near it. Sootbird feeds on the sickness it wears. Both keep an aura
 * running for as long as the whole set is on, and stop it themselves the moment it is not.
 */
public final class Frames {
	public static final String WHITEBIRD = "whitebird";
	public static final String SOOTBIRD = "sootbird";

	static final int ABSOLVE_EVERY = 4;
	static final double ABSOLVE_RANGE = 8;
	static final double ABSOLVE_HEAL = 0.03;
	static final int MOST_SICK = 4;
	static final int FEED_TICKS = 30;
	private static final String FEED = "sootbird_feed";

	private static final PlayerState<List<Scene>> AURAS = PlayerState.of(ArrayList::new, scenes -> scenes.forEach(Scene::stop));
	private static final PlayerState<int[]> BEAT = PlayerState.of(() -> new int[1]);

	private Frames() {
	}

	/** Strength and Crit Damage the Sootbird frame gives for each sickness the wearer carries, counted up to four. */
	public static StatMap fed(int sicknesses) {
		int count = Math.min(MOST_SICK, sicknesses);
		return StatMap.of(STRENGTH, 35 * count, CRIT_DAMAGE, 15 * count);
	}

	/** Once a second while all four pieces of Whitebird are worn. */
	public static void whitebird(ServerPlayer player) {
		aura(player, WHITEBIRD);
		int[] beat = BEAT.get(player);
		if (++beat[0] % ABSOLVE_EVERY != 0) {
			return;
		}
		ServerLevel level = player.level();
		for (ServerPlayer other : level.players()) {
			if (!Gear.friendly(player, other) || !other.isAlive() || other.distanceTo(player) > ABSOLVE_RANGE) {
				continue;
			}
			List<MobEffectInstance> sick = Lancet.sicknesses(other);
			if (sick.isEmpty()) {
				continue;
			}
			other.removeEffect(sick.getFirst().getEffect());
			Damage.heal(other, Vitals.maxHp(other) * ABSOLVE_HEAL);
			Fx.burst(level, Rite.chest(other), 0.9, Rite.PALE, 8, 14, "fleck");
			Fx.ring(level, other.position(), 1.4, Rite.GOLD, 14, "ring_double");
		}
	}

	/** Once a second while all four pieces of Sootbird are worn. */
	public static void sootbird(ServerPlayer player) {
		aura(player, SOOTBIRD);
		int sick = Lancet.sicknesses(player).size();
		if (sick > 0) {
			Buffs.give(player, FEED, fed(sick), FEED_TICKS);
		}
	}

	/** Starts the frame's aura if it is not running. Each scene ends itself once the set is off. */
	private static void aura(ServerPlayer player, String set) {
		List<Scene> scenes = AURAS.get(player);
		if (!scenes.isEmpty() && scenes.stream().noneMatch(Scene::isEnded)) {
			return;
		}
		scenes.forEach(Scene::stop);
		scenes.clear();
		if (set.equals(WHITEBIRD)) {
			scenes.add(Fx.aura(player, Rite.PALE, 0, "fleck"));
			scenes.add(halo(player));
		} else {
			scenes.add(Fx.aura(player, Rite.SOOT, 0, "fleck"));
			scenes.add(light(player));
		}
		for (Scene scene : scenes) {
			scene.every(20, () -> {
				if (Gear.setForm(player, set) == 0) {
					scenes.forEach(Scene::stop);
				}
			});
		}
	}

	/** A ring of gold above the head that turns slowly. */
	private static Scene halo(ServerPlayer player) {
		float top = player.getBbHeight() + 0.35f;
		Scene scene = Scene.on(player).budget(SceneVfx.Kind.COSMETIC, 2);
		ItemDisplayElement ring = scene.add(Displays.fullBright(Displays.item(Fx.stack("halo", Rite.GOLD), Xf.at(0, top, 0).rotX(90).scale(1.0f))));
		ItemDisplayElement glow = scene.add(Displays.fullBright(Displays.item(Fx.stack("orb_soft", Rite.PALE), Xf.at(0, top + 0.02, 0).rotX(90).scale(0.8f))));
		scene.every(2, () -> {
			scene.tween(ring, Xf.at(0, top + 0.03 * Math.sin(scene.age() / 6.0), 0).rotY(scene.age() * 6f).rotX(90).scale(1.0f), 2);
			scene.tween(glow, Xf.at(0, top + 0.02 + 0.03 * Math.sin(scene.age() / 6.0), 0).rotX(90).scale((float) (0.75 + 0.1 * Math.sin(scene.age() / 5.0))), 2);
		});
		return scene.start();
	}

	/** A red indicator over the head that blinks slowly, and faster the more sickness the wearer carries. */
	private static Scene light(ServerPlayer player) {
		float top = player.getBbHeight() + 0.4f;
		Scene scene = Scene.on(player).budget(SceneVfx.Kind.COSMETIC, 1);
		ItemDisplayElement lamp = scene.add(Displays.billboard(Displays.fullBright(Displays.item(Fx.stack("orb_core", Rite.RED), Xf.at(0, top, 0).scale(0.4f))),
			Display.BillboardConstraints.CENTER));
		scene.every(4, () -> {
			int period = Math.max(2, 8 - 2 * Lancet.sicknesses(player).size());
			boolean on = (scene.age() / 4) % period < Math.max(1, period / 2);
			scene.tween(lamp, Xf.at(0, top, 0).scale(on ? 0.5f : 0.15f), 2);
		});
		return scene.start();
	}
}
