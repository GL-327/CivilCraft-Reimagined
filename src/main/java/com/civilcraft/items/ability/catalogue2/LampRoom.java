package com.civilcraft.items.ability.catalogue2;

import com.civilcraft.items.ability.catalogue.Cat;
import com.civilcraft.items.ability.slayer.Gear;
import com.civilcraft.items.ability.slayer.PlayerState;
import com.civilcraft.vfx.Displays;
import com.civilcraft.vfx.Fx;
import com.civilcraft.vfx.Scene;
import com.civilcraft.vfx.SceneVfx;
import com.civilcraft.vfx.Sfx;
import com.civilcraft.vfx.Xf;
import eu.pb4.polymer.virtualentity.api.elements.ItemDisplayElement;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.Display;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;

/**
 * N-58-LR, the Lamp Room suit: the top of a lighthouse at the size of a person. The lens keeps turning. A star orbits the wearer and a
 * lamp burns over the head for as long as all four pieces are on, and every third second the beam comes round once.
 */
public final class LampRoom {
	public static final String SET = "lamp_room";

	static final int SWEEP_EVERY = 3;
	static final double SWEEP_RANGE = 14;
	static final int MOST_LIT = 6;
	static final int LIT_PERCENT = 12;
	static final int LIT_TICKS = 80;
	private static final int AMBER = 0xFFC93C;
	private static final int WHITE = 0xFFF6D0;

	private static final PlayerState<List<Scene>> SCENES = PlayerState.of(ArrayList::new, scenes -> scenes.forEach(Scene::stop));
	private static final PlayerState<int[]> BEAT = PlayerState.of(() -> new int[1]);

	private LampRoom() {
	}

	/** Once a second while all four pieces are worn. */
	public static void passive(ServerPlayer player) {
		aura(player);
		int[] beat = BEAT.get(player);
		if (++beat[0] % SWEEP_EVERY != 0) {
			return;
		}
		ServerLevel level = player.level();
		List<LivingEntity> near = new ArrayList<>(Cat.foes(player, player.position(), SWEEP_RANGE));
		near.sort(Comparator.comparingDouble(e -> e.distanceToSqr(player)));
		Vec3 lamp = player.position().add(0, player.getBbHeight() + 0.3, 0);
		Fx.ring(level, player.position(), SWEEP_RANGE, AMBER, 18, "ring_clean");
		Sfx.play(level, player.position(), SoundEvents.AMETHYST_BLOCK_RESONATE, 0.6f, 1.6f);
		for (LivingEntity enemy : near.subList(0, Math.min(MOST_LIT, near.size()))) {
			Cat.mark(enemy, LIT_PERCENT, LIT_TICKS);
			Fx.beam(level, lamp, Shelf.chest(enemy), AMBER, 8);
			Shelf.flash(level, Shelf.chest(enemy).add(0, 0.5, 0), "star4", WHITE, 1.3, 14);
		}
	}

	/** Starts the suit's scenes if they are not running. Each one ends itself once the set is off. */
	private static void aura(ServerPlayer player) {
		List<Scene> scenes = SCENES.get(player);
		if (!scenes.isEmpty() && scenes.stream().noneMatch(Scene::isEnded)) {
			return;
		}
		scenes.forEach(Scene::stop);
		scenes.clear();
		scenes.add(Fx.aura(player, AMBER, 0, "star4"));
		scenes.add(lamp(player));
		for (Scene scene : scenes) {
			scene.every(20, () -> {
				if (Gear.setForm(player, SET) == 0) {
					scenes.forEach(Scene::stop);
				}
			});
		}
	}

	/** A small lamp above the head with a fan of light that turns slowly in it. */
	private static Scene lamp(ServerPlayer player) {
		float top = player.getBbHeight() + 0.45f;
		Scene scene = Scene.on(player).budget(SceneVfx.Kind.COSMETIC, 2);
		ItemDisplayElement glow = scene.add(Displays.billboard(Displays.fullBright(Displays.item(Fx.stack("orb_core", AMBER), Xf.at(0, top, 0).scale(0.5f))),
			Display.BillboardConstraints.CENTER));
		ItemDisplayElement fan = scene.add(Displays.billboard(Displays.fullBright(Displays.item(Fx.stack("lens_fan", WHITE), Xf.at(0, top + 0.5, 0).scale(1.2f))),
			Display.BillboardConstraints.VERTICAL));
		scene.every(2, () -> {
			double turn = scene.age() * 0.18;
			scene.tween(glow, Xf.at(0, top, 0).scale((float) (0.45 + 0.08 * Math.sin(scene.age() / 4.0))), 2);
			scene.tween(fan, Xf.at(Math.sin(turn) * 0.12, top + 0.5, 0).scale((float) (1.0 + 0.25 * Math.cos(turn))), 2);
		});
		return scene.start();
	}
}
