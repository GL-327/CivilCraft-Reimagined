package com.civilcraft.items.ability.care;

import static com.civilcraft.stats.Stat.SPEED;

import com.civilcraft.items.ability.gather.Buffs;
import com.civilcraft.items.ability.slayer.Gear;
import com.civilcraft.items.ability.slayer.PlayerState;
import com.civilcraft.stats.StatMap;
import com.civilcraft.stats.Vitals;
import com.civilcraft.stats.damage.Damage;
import com.civilcraft.vfx.Fx;
import com.civilcraft.vfx.Scene;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.server.level.ServerPlayer;

/** The two armour sets. Each keeps an aura running while all four pieces are worn and stops it the moment one comes off. */
public final class Wardrobe {
	public static final String RIBBONWRAP = "ribbonwrap";
	public static final String POSTMARK = "postmark";

	static final double WARM_BELOW = 0.6;
	static final double WARM_HEAL = 0.02;
	static final int DELIVER_EVERY = 8;
	static final int DELIVER_TICKS = 60;
	static final double DELIVER_SPEED = 25;

	private static final PlayerState<List<Scene>> AURAS = PlayerState.of(ArrayList::new, scenes -> scenes.forEach(Scene::stop));
	private static final PlayerState<int[]> BEAT = PlayerState.of(() -> new int[1]);

	private Wardrobe() {
	}

	/** Once a second while all four pieces of Ribbonwrap are worn. */
	public static void ribbonwrap(ServerPlayer player) {
		aura(player, RIBBONWRAP, Care.PINK, "care_curl");
		if (player.getHealth() < player.getMaxHealth() * WARM_BELOW) {
			Damage.heal(player, Vitals.maxHp(player) * WARM_HEAL);
			Fx.burst(player.level(), Care.chest(player), 0.8, Care.ROSE, 3, 16, "mote");
		}
	}

	/** Once a second while all four pieces of Postmark are worn. */
	public static void postmark(ServerPlayer player) {
		aura(player, POSTMARK, Care.GOLD, "sigil");
		int[] beat = BEAT.get(player);
		if (++beat[0] % DELIVER_EVERY == 0) {
			Buffs.give(player, "postmark_run", StatMap.of(SPEED, DELIVER_SPEED), DELIVER_TICKS);
			Fx.afterimage(player, Care.CREAM, 20);
			Fx.ring(player.level(), player.position(), 1.6, Care.GOLD, 14, "care_lace");
		}
	}

	private static void aura(ServerPlayer player, String set, int colour, String sprite) {
		List<Scene> scenes = AURAS.get(player);
		if (!scenes.isEmpty() && scenes.stream().noneMatch(Scene::isEnded)) {
			return;
		}
		scenes.forEach(Scene::stop);
		scenes.clear();
		scenes.add(Fx.aura(player, colour, 0, sprite));
		scenes.add(Fx.aura(player, Care.CREAM, 0, "star4"));
		scenes.get(0).every(20, () -> {
			if (Gear.setForm(player, set) == 0) {
				scenes.forEach(Scene::stop);
			}
		});
	}
}
