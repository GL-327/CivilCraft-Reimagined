package com.civilcraft.items.ability.thirteen;

import com.civilcraft.core.Tasks;
import com.civilcraft.core.hud.ActionBar;
import com.civilcraft.core.text.Txt;
import com.civilcraft.items.AbilityUse;
import com.civilcraft.items.ability.slayer.Gear;
import com.civilcraft.stats.damage.Damage;
import com.civilcraft.stats.damage.DamageEvents;
import com.civilcraft.stats.damage.Hit;
import com.civilcraft.vfx.Fx;
import com.civilcraft.vfx.Sfx;
import com.civilcraft.vfx.Tether;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;

/** Splice Knife: two enemies wired together share what happens to them, and the wire snaps on both of them in the end. */
public final class CrossWire {
	public static final String KNIFE = "splice_knife";

	static final double REACH = 16;
	static final double SPAN = 9;
	static final double SHARE = 0.6;
	static final double SNAP = 3;
	static final int LIFE = 160;
	private static final int GREEN = 0x5CFF9A;

	private static final class Wire {
		final ServerPlayer owner;
		final LivingEntity a;
		final LivingEntity b;
		final double base;
		Tether tether;
		Tasks.Handle timer;
		Tasks.Handle watch;

		Wire(ServerPlayer owner, LivingEntity a, LivingEntity b, double base) {
			this.owner = owner;
			this.a = a;
			this.b = b;
			this.base = base;
		}

		LivingEntity other(LivingEntity from) {
			return from == a ? b : a;
		}
	}

	private static final Map<UUID, Wire> BY_ENEMY = new HashMap<>();
	private static final Map<UUID, Wire> BY_OWNER = new HashMap<>();
	private static boolean sharing;
	private static boolean ready;

	private CrossWire() {
	}

	public static void init() {
		if (ready) {
			return;
		}
		ready = true;
		DamageEvents.AFTER_HIT.register((victim, attacker, amount, crit, kind) -> {
			Wire wire = BY_ENEMY.get(victim.getUUID());
			if (wire == null || sharing || attacker == null || amount <= 0) {
				return;
			}
			LivingEntity partner = wire.other(victim);
			if (!partner.isAlive() || !(partner.level() instanceof ServerLevel level)) {
				return;
			}
			sharing = true;
			try {
				Damage.deal(partner, wire.owner, Hit.trueDamage(amount * SHARE).ignoringIFrames());
			} finally {
				sharing = false;
			}
			Fx.bolt(level, mid(victim), mid(partner), GREEN, 4);
		});
	}

	private static Vec3 mid(LivingEntity entity) {
		return entity.position().add(0, entity.getBbHeight() * 0.6, 0);
	}

	public static boolean cast(AbilityUse use) {
		ServerPlayer player = use.player();
		ServerLevel level = player.level();
		LivingEntity first = Gear.aimedEnemy(player, REACH);
		if (first == null) {
			ActionBar.flash(player, Txt.of("&cNothing to wire"), 20);
			return false;
		}
		LivingEntity second = null;
		double best = Double.MAX_VALUE;
		for (LivingEntity near : Gear.nearby(level, first.position(), SPAN, Gear.enemies(player))) {
			double distance = near.distanceToSqr(first);
			if (near != first && distance < best) {
				second = near;
				best = distance;
			}
		}
		if (second == null) {
			ActionBar.flash(player, Txt.of("&cNeeds a second enemy close by"), 20);
			return false;
		}
		unlink(BY_OWNER.get(player.getUUID()), false);
		Wire wire = new Wire(player, first, second, Damage.meleeBase(player));
		BY_OWNER.put(player.getUUID(), wire);
		BY_ENEMY.put(first.getUUID(), wire);
		BY_ENEMY.put(second.getUUID(), wire);
		LivingEntity two = second;

		// Wind-up: a line runs out to the first enemy, then jumps across to the second.
		Vec3 hand = player.getEyePosition().add(player.getLookAngle().scale(0.8));
		Fx.beam(level, hand, mid(first), GREEN, 6);
		Fx.ring(level, first.position(), 1.2, GREEN, 8, "ring_dotted");
		Sfx.play(level, player.position(), SoundEvents.ENDERMAN_TELEPORT, 0.6f, 1.9f);
		Tasks.later(4, () -> {
			// Strike: the wire closes and current runs along it.
			Fx.beam(level, mid(first), mid(two), GREEN, 6);
			Fx.bolt(level, mid(first), mid(two), 0xE8FFF0, 8);
			Fx.ring(level, two.position(), 1.2, GREEN, 8, "ring_dotted");
			Sfx.play(level, first.position(), SoundEvents.BEACON_ACTIVATE, 0.4f, 1.8f);
			if (BY_OWNER.get(player.getUUID()) == wire) {
				wire.tether = Tether.link(first, two, Tether.Options.cord(GREEN));
			}
		});
		wire.timer = Tasks.later(LIFE, () -> unlink(wire, true));
		wire.watch = Tasks.every(10, () -> {
			if (!first.isAlive() || !two.isAlive() || !player.isAlive() || player.isRemoved()) {
				unlink(wire, false);
			}
		});
		return true;
	}

	/** Aftermath: the wire snaps and both enemies still standing are cut for 3x weapon damage. */
	private static void unlink(Wire wire, boolean snap) {
		if (wire == null || BY_OWNER.get(wire.owner.getUUID()) != wire) {
			return;
		}
		BY_OWNER.remove(wire.owner.getUUID());
		BY_ENEMY.remove(wire.a.getUUID(), wire);
		BY_ENEMY.remove(wire.b.getUUID(), wire);
		if (wire.tether != null) {
			wire.tether.stop();
		}
		wire.timer.cancel();
		wire.watch.cancel();
		if (!snap || !(wire.a.level() instanceof ServerLevel level)) {
			return;
		}
		for (LivingEntity end : new LivingEntity[] {wire.a, wire.b}) {
			if (end.isAlive()) {
				Damage.deal(end, wire.owner, Hit.melee(wire.base * SNAP).ignoringIFrames());
				Fx.impact(level, mid(end), 0.8, GREEN);
				Fx.burst(level, mid(end), 1.2, GREEN, 8, 10, "shard");
			}
		}
		Sfx.play(level, wire.a.position(), SoundEvents.ANVIL_LAND, 1.0f, 1.2f);
	}
}
