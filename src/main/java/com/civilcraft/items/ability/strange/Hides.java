package com.civilcraft.items.ability.strange;

import static com.civilcraft.stats.Stat.CRIT_CHANCE;
import static com.civilcraft.stats.Stat.DEFENSE;
import static com.civilcraft.stats.Stat.SPEED;

import com.civilcraft.core.Tasks;
import com.civilcraft.items.ability.gather.Buffs;
import com.civilcraft.items.ability.slayer.Gear;
import com.civilcraft.items.ability.slayer.PlayerState;
import com.civilcraft.stats.StatMap;
import com.civilcraft.vfx.Fx;
import com.civilcraft.vfx.Scene;
import com.civilcraft.vfx.Sfx;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;

/**
 * The two armour sets. Wrongpelt wears the pattern of a different animal every few seconds and takes on what that animal is good
 * at. Doorback shuts the door in its shell when things go badly. Both keep an aura running while all four pieces are worn and stop
 * it the moment one comes off.
 */
public final class Hides {
	public static final String WRONGPELT = "wrongpelt";
	public static final String DOORBACK = "doorback";

	static final int PATTERN_SECONDS = 8;
	static final double STRIPES = 35;
	static final double NET = 70;
	static final double SPOTS = 22;
	static final double SHUT_BELOW = 0.35;
	static final double SHUT_DEFENSE = 350;
	static final double SHUT_SPEED = -30;
	static final int SHUT_TICKS = 80;
	static final int SHUT_COOLDOWN = 600;
	private static final String PATTERN = "wrongpelt_pattern";
	private static final String SHUT = "doorback_shut";
	private static final String[] NAMES = {"stripes", "plates", "spots"};
	private static final int[] TINT = {Strange.RUST, Strange.AMBER, Strange.MOSS};

	private static final PlayerState<List<Scene>> AURAS = PlayerState.of(ArrayList::new, scenes -> scenes.forEach(Scene::stop));
	private static final PlayerState<int[]> BEAT = PlayerState.of(() -> new int[1]);
	private static final PlayerState<long[]> LAST_SHUT = PlayerState.of(() -> new long[] {-SHUT_COOLDOWN});

	private Hides() {
	}

	/** The stats a pattern gives: Speed for stripes, Defense for plates and Crit Chance for spots. */
	public static StatMap pattern(int index) {
		return switch (Math.floorMod(index, 3)) {
			case 0 -> StatMap.of(SPEED, STRIPES);
			case 1 -> StatMap.of(DEFENSE, NET);
			default -> StatMap.of(CRIT_CHANCE, SPOTS);
		};
	}

	/** Once a second while all four pieces of Wrongpelt are worn. */
	public static void wrongpelt(ServerPlayer player) {
		aura(player, WRONGPELT, Strange.RUST, "bite_arc", "claw_marks");
		int[] beat = BEAT.get(player);
		int phase = (beat[0]++ / PATTERN_SECONDS) % 3;
		Buffs.give(player, PATTERN, pattern(phase), 40);
		if ((beat[0] - 1) % PATTERN_SECONDS == 0) {
			ServerLevel level = player.level();
			Strange.tell(player, "Pattern: " + NAMES[phase]);
			Fx.afterimage(player, TINT[phase], 16);
			Fx.burst(level, Strange.chest(player), 1.1, TINT[phase], 6, 16, "claw_marks");
			Sfx.play(level, player.position(), SoundEvents.WOOL.placeSound().orElseThrow().value(), 0.8f, 0.7f + 0.2f * phase);
		}
	}

	/** Once a second while all four pieces of Doorback are worn. */
	public static void doorback(ServerPlayer player) {
		aura(player, DOORBACK, Strange.MOSS, "hex_cell", "fleck");
		long[] last = LAST_SHUT.get(player);
		long now = Tasks.tick();
		if (player.getHealth() >= player.getMaxHealth() * SHUT_BELOW || now - last[0] < SHUT_COOLDOWN) {
			return;
		}
		last[0] = now;
		Buffs.give(player, SHUT, StatMap.of(DEFENSE, SHUT_DEFENSE, SPEED, SHUT_SPEED), SHUT_TICKS);
		ServerLevel level = player.level();
		Strange.tell(player, "The door shuts");
		Fx.dome(level, player.position(), 2.4, Strange.MOSS, SHUT_TICKS / 2);
		Fx.ring(level, player.position(), 2.4, Strange.AMBER, 16, "ring_double");
		Fx.burst(level, Strange.chest(player), 1.4, Strange.AMBER, 8, 18, "fleck");
		Sfx.play(level, player.position(), SoundEvents.IRON_DOOR_CLOSE, 1.2f, 0.6f);
	}

	/** Starts the set's aura if it is not running. Each scene ends itself once the set is off. */
	private static void aura(ServerPlayer player, String set, int colour, String first, String second) {
		List<Scene> scenes = AURAS.get(player);
		if (!scenes.isEmpty() && scenes.stream().noneMatch(Scene::isEnded)) {
			return;
		}
		scenes.forEach(Scene::stop);
		scenes.clear();
		scenes.add(Fx.aura(player, colour, 0, first));
		scenes.add(Fx.aura(player, Strange.BONE, 0, second));
		scenes.get(0).every(20, () -> {
			if (Gear.setForm(player, set) == 0) {
				scenes.forEach(Scene::stop);
			}
		});
	}
}
