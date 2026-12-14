package com.civilcraft.items.ability.directorate;

import static com.civilcraft.stats.Stat.DEFENSE;
import static com.civilcraft.stats.Stat.STRENGTH;

import com.civilcraft.core.Tasks;
import com.civilcraft.items.ability.gather.Buffs;
import com.civilcraft.items.ability.slayer.Gear;
import com.civilcraft.items.ability.slayer.PlayerState;
import com.civilcraft.stats.StatMap;
import com.civilcraft.stats.damage.Damage;
import com.civilcraft.stats.damage.DamageEvents;
import com.civilcraft.stats.damage.Hit;
import com.civilcraft.vfx.Displays;
import com.civilcraft.vfx.Fx;
import com.civilcraft.vfx.Scene;
import com.civilcraft.vfx.SceneVfx;
import com.civilcraft.vfx.Sfx;
import com.civilcraft.vfx.Xf;
import eu.pb4.polymer.virtualentity.api.elements.ItemDisplayElement;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.Display;
import net.minecraft.world.entity.LivingEntity;

/**
 * The two sets. The Signatory signs off the first blow that lands on it every ten seconds. The Doorguard holds a door: stand still
 * and it hardens, and then it throws back whatever is at it. Both keep their aura up while the whole set is on.
 */
public final class Frames {
	public static final String SIGNATORY = "signatory";
	public static final String DOORGUARD = "doorguard";

	static final int WAIVE_TICKS = 200;
	static final int STILL_SECONDS = 2;
	static final int PULSE_EVERY = 3;
	static final double PULSE_RANGE = 4.0;
	static final double PULSE_HIT = 0.8;
	private static final String STAND = "doorguard_stand";
	private static final int GUARD_DEFENSE = 160;
	private static final int GUARD_STRENGTH = 60;

	private static final PlayerState<List<Scene>> AURAS = PlayerState.of(ArrayList::new, scenes -> scenes.forEach(Scene::stop));
	private static final PlayerState<double[]> STILL = PlayerState.of(() -> new double[5]);
	private static final Map<UUID, Long> WAIVED = new HashMap<>();
	private static boolean ready;

	private Frames() {
	}

	public static void init() {
		if (ready) {
			return;
		}
		ready = true;
		DamageEvents.BEFORE_HIT.register(strike -> {
			if (!(strike.victim() instanceof ServerPlayer player) || !strike.kind().equals(Hit.Kind.MOB) || !waiverReady(player)) {
				return;
			}
			strike.absorb(0, () -> {
				WAIVED.put(player.getUUID(), Tasks.tick() + WAIVE_TICKS);
				Tasks.later(1, () -> signedOff(player));
			});
		});
		ServerLifecycleEvents.SERVER_STOPPED.register(server -> WAIVED.clear());
	}

	/** Whether the next blow on this player is signed off: the full set is on and ten seconds have passed since the last one. */
	public static boolean waiverReady(ServerPlayer player) {
		return Gear.setForm(player, SIGNATORY) > 0 && WAIVED.getOrDefault(player.getUUID(), 0L) <= Tasks.tick();
	}

	/** Defense and Strength the Doorguard gives for holding still. */
	public static StatMap stood() {
		return StatMap.of(DEFENSE, GUARD_DEFENSE, STRENGTH, GUARD_STRENGTH);
	}

	private static void signedOff(ServerPlayer player) {
		if (player.isRemoved()) {
			return;
		}
		ServerLevel level = player.level();
		Fx.ring(level, player.position(), 2.8, Dais.GOLD, 14, "ring_double");
		Fx.burst(level, Dais.chest(player), 1.2, Dais.RED, 8, 16, "shard");
		Fx.slash(level, Dais.chest(player), player.getYRot(), 0, 2.0, Dais.GOLD, 8, "slash_cross");
		Sfx.play(level, player.position(), SoundEvents.ANVIL.placeSound().orElseThrow().value(), 0.8f, 1.6f);
		Dais.tell(player, "&7Signed off");
	}

	/** Once a second while all four pieces of the Signatory set are worn. */
	public static void signatory(ServerPlayer player) {
		aura(player, SIGNATORY);
	}

	/** Once a second while all four pieces of the Doorguard set are worn. */
	public static void doorguard(ServerPlayer player) {
		aura(player, DOORGUARD);
		double[] still = STILL.get(player);
		boolean held = Math.abs(player.getX() - still[0]) < 0.4 && Math.abs(player.getY() - still[1]) < 0.6 && Math.abs(player.getZ() - still[2]) < 0.4;
		still[0] = player.getX();
		still[1] = player.getY();
		still[2] = player.getZ();
		if (!held) {
			still[3] = 0;
			still[4] = 0;
			return;
		}
		still[3]++;
		if (still[3] < STILL_SECONDS) {
			return;
		}
		Buffs.give(player, STAND, stood(), 30);
		still[4]++;
		if (still[4] % PULSE_EVERY != 0) {
			return;
		}
		ServerLevel level = player.level();
		Fx.ring(level, player.position(), PULSE_RANGE, Dais.RED, 14, "ring_dotted");
		Fx.burst(level, player.position().add(0, 1, 0), PULSE_RANGE * 0.5, Dais.GOLD, 8, 14, "star4");
		Sfx.play(level, player.position(), SoundEvents.ANVIL_LAND, 0.8f, 0.6f);
		double base = Damage.meleeBase(player) * PULSE_HIT;
		for (LivingEntity enemy : Gear.nearby(level, player.position(), PULSE_RANGE, Gear.enemies(player))) {
			Damage.deal(enemy, player, Hit.melee(base).knockback(Gear.resistsControl(enemy) ? 0 : 1.2).ignoringIFrames());
		}
	}

	/** Starts the set's aura if it is not running. Each scene ends itself once the set is off. */
	private static void aura(ServerPlayer player, String set) {
		List<Scene> scenes = AURAS.get(player);
		if (!scenes.isEmpty() && scenes.stream().noneMatch(Scene::isEnded)) {
			return;
		}
		scenes.forEach(Scene::stop);
		scenes.clear();
		if (set.equals(SIGNATORY)) {
			scenes.add(Fx.aura(player, Dais.GOLD, 0, "star4"));
			scenes.add(Dais.flatOn(player, "circle_runes", Dais.GOLD, 0.5f, 2.2f, 10, 0, 2));
			scenes.add(seal(player));
		} else {
			scenes.add(Fx.aura(player, Dais.RED, 0, "hex_cell"));
			scenes.add(Dais.flatOn(player, "circle_sectors", Dais.RED, 0.5f, 1.8f, 10, 0, -3));
			scenes.add(lamp(player));
		}
		for (Scene scene : scenes) {
			scene.every(20, () -> {
				if (Gear.setForm(player, set) == 0) {
					scenes.forEach(Scene::stop);
				}
			});
		}
	}

	/** A red wax seal hanging over the shoulder. It is lit while the next blow is waived and dim while the ink dries. */
	private static Scene seal(ServerPlayer player) {
		Scene scene = Scene.on(player).budget(SceneVfx.Kind.COSMETIC, 2);
		float height = player.getBbHeight() * 0.9f;
		ItemDisplayElement wax = scene.add(Displays.billboard(Displays.fullBright(Displays.item(Fx.stack("orb_core", Dais.RED), Xf.at(0.55, height, 0).scale(0.3f))),
			Display.BillboardConstraints.CENTER));
		ItemDisplayElement ring = scene.add(Displays.billboard(Displays.fullBright(Displays.item(Fx.stack("ring_double", Dais.GOLD), Xf.at(0.55, height, 0).scale(0.5f))),
			Display.BillboardConstraints.CENTER));
		scene.every(4, () -> {
			boolean ready = waiverReady(player);
			double bob = 0.05 * Math.sin(scene.age() / 5.0);
			scene.tween(wax, Xf.at(0.55, height + bob, 0).scale(ready ? 0.36f : 0.14f), 4);
			scene.tween(ring, Xf.at(0.55, height + bob, 0).scale(ready ? 0.6f : 0.2f), 4);
		});
		return scene.start();
	}

	/** A lamp over the head that is red while the guard holds and goes out when it moves. */
	private static Scene lamp(ServerPlayer player) {
		Scene scene = Scene.on(player).budget(SceneVfx.Kind.COSMETIC, 1);
		float top = player.getBbHeight() + 0.45f;
		ItemDisplayElement lamp = scene.add(Displays.billboard(Displays.fullBright(Displays.item(Fx.stack("orb_core", Dais.RED), Xf.at(0, top, 0).scale(0.2f))),
			Display.BillboardConstraints.CENTER));
		scene.every(4, () -> {
			boolean held = STILL.get(player)[3] >= STILL_SECONDS;
			scene.tween(lamp, Xf.at(0, top, 0).scale(held ? (float) (0.45 + 0.08 * Math.sin(scene.age() / 3.0)) : 0.15f), 4);
		});
		return scene.start();
	}
}
