package com.civilcraft.items.ability.thirteen;

import static com.civilcraft.stats.Stat.ATTACK_SPEED;
import static com.civilcraft.stats.Stat.FEROCITY;
import static com.civilcraft.stats.Stat.SPEED;

import com.civilcraft.core.Tasks;
import com.civilcraft.core.hud.ActionBar;
import com.civilcraft.core.text.Txt;
import com.civilcraft.items.AbilityUse;
import com.civilcraft.items.ability.gather.Buffs;
import com.civilcraft.items.ability.slayer.Gear;
import com.civilcraft.stats.StatMap;
import com.civilcraft.stats.Vitals;
import com.civilcraft.stats.damage.Damage;
import com.civilcraft.stats.damage.Hit;
import com.civilcraft.vfx.Fx;
import com.civilcraft.vfx.Scene;
import com.civilcraft.vfx.Sfx;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.phys.Vec3;

/** Redline Cutter: speed bought with health, and a bill at the end. */
public final class Redline {
	public static final String CUTTER = "redline_cutter";

	static final int LIFE = 160;
	static final int PERIOD = 10;
	static final double COST = 0.025;
	static final double FLOOR = 0.25;
	static final int BURNOUT_PERCENT = 40;
	static final int BURNOUT_TICKS = 60;
	private static final int RED = 0xFF4A2A;

	private Redline() {
	}

	/** Whether paying {@code cost} of max health still leaves the wearer above the floor. */
	public static boolean affordable(double hp, double max, double cost) {
		return hp - cost > max * FLOOR;
	}

	public static boolean overclock(AbilityUse use) {
		ServerPlayer player = use.player();
		ServerLevel level = player.level();
		if (Buffs.has(player, "redline")) {
			return false;
		}
		if (!affordable(Vitals.hp(player), Vitals.maxHp(player), Vitals.maxHp(player) * COST)) {
			ActionBar.flash(player, Txt.of("&cToo hurt to run hot"), 20);
			return false;
		}
		Vec3 feet = player.position();
		// Wind-up: the floor cracks, a column of heat goes up and the blade shrieks.
		Fx.ring(level, feet, 2.2, RED, 14, "ring_cracked");
		Fx.pillar(level, feet, 2.6, 0.6, RED, 14);
		Sfx.play(level, feet, SoundEvents.BEACON_ACTIVATE, 0.8f, 0.6f);
		Buffs.give(player, "redline", StatMap.of(SPEED, 70, ATTACK_SPEED, 50, FEROCITY, 40), LIFE);
		// Strike: afterimages and a trail follow you while the cost is paid in health.
		Scene trail = Fx.trail(player, RED, LIFE, "ember");
		int[] ticks = {0};
		Tasks.Handle[] pulse = new Tasks.Handle[1];
		pulse[0] = Tasks.every(PERIOD, () -> {
			ticks[0] += PERIOD;
			double max = Vitals.maxHp(player);
			if (!player.isAlive() || ticks[0] > LIFE || !affordable(Vitals.hp(player), max, max * COST)) {
				pulse[0].cancel();
				trail.stop();
				burnout(player, ticks[0] <= LIFE);
				return;
			}
			Damage.deal(player, null, Hit.trueDamage(max * COST).ignoringIFrames());
			if (ticks[0] % 30 == 0) {
				Fx.afterimage(player, RED, 10);
			}
		});
		return true;
	}

	/** Aftermath: the heat comes off all at once. */
	private static void burnout(ServerPlayer player, boolean early) {
		if (!player.isAlive()) {
			return;
		}
		ServerLevel level = player.level();
		if (early) {
			Buffs.give(player, "redline", StatMap.of(), 1);
		}
		Gear.slow(player, BURNOUT_PERCENT, BURNOUT_TICKS);
		Fx.burst(level, player.position().add(0, 1, 0), 1.8, RED, 14, 16, "ember");
		Fx.shards(level, player.position(), 1.4, RED, 8, 16);
		Fx.ring(level, player.position(), 2.0, RED, 12, "ring_clean");
		Sfx.play(level, player.position(), SoundEvents.GENERIC_EXPLODE.value(), 0.5f, 1.6f);
		ActionBar.flash(player, Txt.of("&cBurnout"), 40);
	}
}
