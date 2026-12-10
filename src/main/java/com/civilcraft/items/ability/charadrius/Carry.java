package com.civilcraft.items.ability.charadrius;

import com.civilcraft.core.Tasks;
import com.civilcraft.items.AbilityUse;
import com.civilcraft.items.ability.slayer.Gear;
import com.civilcraft.items.ability.slayer.PlayerState;
import com.civilcraft.stats.damage.Damage;
import com.civilcraft.stats.damage.Hit;
import com.civilcraft.vfx.Fx;
import com.civilcraft.vfx.Sfx;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;

/**
 * Sunward Blade: it keeps a share of every hit you take. Using it carries what it kept up to the sun and brings it down on one
 * enemy as damage that ignores defense. Nothing kept for 25 seconds is lost.
 */
public final class Carry {
	public static final String BLADE = "sunward_blade";

	static final double SHARE = 0.5;
	static final double MOST_HITS = 8;
	static final double RELEASE = 1.5;
	static final double RETURN = 0.2;
	static final long KEEP = 25 * 20;
	static final double REACH = 30;
	private static final double LEAST = 0.25;
	private static final int PILLAR = 16;
	private static final int FALL = 12;

	/** The amount kept and the tick it was last added to. */
	private static final PlayerState<double[]> POOL = PlayerState.of(() -> new double[2]);

	private Carry() {
	}

	/** What the blade holds after taking {@code share} of a hit. It cannot hold more than {@code MOST_HITS} of your weapon hits. */
	public static double kept(double held, double taken, double weaponHit) {
		return Math.min(MOST_HITS * weaponHit, held + taken * SHARE);
	}

	/** Damage the sun sends down for what was kept. */
	public static double sent(double held) {
		return held * RELEASE;
	}

	/** On being hit: keeps a share. It costs nothing and never fires on its own. */
	public static boolean keep(AbilityUse use) {
		ServerPlayer player = use.player();
		double[] pool = POOL.get(player);
		if (Tasks.tick() - (long) pool[1] > KEEP) {
			pool[0] = 0;
		}
		pool[0] = kept(pool[0], use.context().amount(), Damage.meleeBase(player));
		pool[1] = Tasks.tick();
		return false;
	}

	public static double held(ServerPlayer player) {
		double[] pool = POOL.get(player);
		return Tasks.tick() - (long) pool[1] > KEEP ? 0 : pool[0];
	}

	public static boolean carryUp(AbilityUse use) {
		ServerPlayer player = use.player();
		double held = held(player);
		if (held < LEAST * Damage.meleeBase(player)) {
			Rite.tell(player, "&cThe blade has kept nothing");
			return false;
		}
		LivingEntity target = Gear.aimedEnemy(player, REACH);
		if (target == null) {
			target = Gear.nearestEnemy(player, player.position(), 20);
		}
		if (target == null) {
			Rite.tell(player, "&cNothing to bring it down on");
			return false;
		}
		LivingEntity victim = target;
		double sent = sent(held);
		POOL.get(player)[0] = 0;
		ServerLevel level = player.level();
		Vec3 stored = victim.position();

		// Wind-up: what the blade kept rises off you as a column of light.
		Fx.pillar(level, player.position(), 9, 0.7, Rite.PALE, PILLAR + 8);
		Fx.burst(level, Rite.chest(player), 1.0, Rite.WHITE, 12, 22, "feather");
		Sfx.risingChime(level, player.position(), 4, 3, 0.8f);

		// Strike: a comet of it comes down on the one you chose.
		Tasks.later(PILLAR, () -> Fx.comet(level, victim.isAlive() ? victim.position() : stored, 14, Rite.GOLD, FALL));
		Tasks.later(PILLAR + FALL, () -> {
			Vec3 at = victim.isAlive() ? victim.position() : stored;
			if (victim.isAlive() && !player.isRemoved()) {
				Damage.deal(victim, player, Hit.trueDamage(sent).ignoringIFrames());
				Damage.heal(player, sent * RETURN);
			}
			Sfx.play(level, at, SoundEvents.LIGHTNING_BOLT_THUNDER, 0.8f, 1.6f);
			// Aftermath: a ring spreads and the feathers it shook loose come down.
			Fx.ring(level, at, 3.5, Rite.GOLD, 18, "ring_double");
			Fx.burst(level, at.add(0, 1, 0), 2.2, Rite.WHITE, 14, 26, "feather");
		});
		return true;
	}
}
