package com.civilcraft.items.ability.catalogue;

import com.civilcraft.core.Tasks;
import com.civilcraft.items.ability.slayer.Gear;
import com.civilcraft.items.ability.slayer.PlayerState;
import com.civilcraft.items.relic.Relics;
import com.civilcraft.stats.damage.Damage;
import com.civilcraft.stats.damage.DamageEvents;
import com.civilcraft.stats.damage.Hit;
import com.civilcraft.vfx.Fx;
import com.civilcraft.vfx.Sfx;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.phys.Vec3;

/** N-29-SH "Early Shadow" (relic): the shadow of a kill falls an hour ahead of it, so it is already waiting where the enemy died. */
public final class EarlyShadow {
	public static final String ID = "n_29_sh";

	static final double RADIUS = 5;
	static final double HITS = 2.5;
	static final int DELAY = 24;
	static final int COOLDOWN = 160;
	private static final int VIOLET = 0x8E6BFF;
	private static final int DARK = 0x4A32B8;
	private static final PlayerState<long[]> READY = PlayerState.of(() -> new long[1]);
	private static boolean ready;

	private EarlyShadow() {
	}

	public static void init() {
		if (ready) {
			return;
		}
		ready = true;
		DamageEvents.MOB_KILLED.register((killer, mob, profile, shares) -> {
			if (killer == null || !Relics.has(killer, ID)) {
				return;
			}
			long[] until = READY.get(killer);
			if (Tasks.tick() < until[0]) {
				return;
			}
			until[0] = Tasks.tick() + COOLDOWN;
			fall(killer, mob.position());
		});
	}

	private static void fall(ServerPlayer player, Vec3 spot) {
		ServerLevel level = player.level();
		Fx.circle(level, spot, RADIUS, DARK, DELAY);
		Fx.burst(level, spot.add(0, 0.5, 0), 2.0, VIOLET, 10, 14, "wisp");
		Sfx.play(level, spot, SoundEvents.SCULK_SHRIEKER_SHRIEK, 0.5f, 1.8f);
		Cat.later(player, DELAY / 2, () -> {
			Fx.pillar(level, spot, 3.2, 1.0, VIOLET, 12);
			Fx.shards(level, spot, RADIUS * 0.6, DARK, 8, 12);
		});
		Cat.later(player, DELAY, () -> {
			Damage.area(level, spot, RADIUS, player, Hit.melee(Damage.meleeBase(player) * HITS).knockback(0.3), Gear.enemies(player));
			Fx.impact(level, spot, 1.2, VIOLET);
			Sfx.play(level, spot, SoundEvents.WARDEN_SONIC_BOOM, 0.6f, 1.6f);
		});
	}
}
