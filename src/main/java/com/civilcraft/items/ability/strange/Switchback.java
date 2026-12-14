package com.civilcraft.items.ability.strange;

import com.civilcraft.core.Tasks;
import com.civilcraft.items.AbilityUse;
import com.civilcraft.items.ability.slayer.Gear;
import com.civilcraft.stats.damage.Damage;
import com.civilcraft.stats.damage.Hit;
import com.civilcraft.vfx.Displays;
import com.civilcraft.vfx.Fx;
import com.civilcraft.vfx.Scene;
import com.civilcraft.vfx.SceneVfx;
import com.civilcraft.vfx.Sfx;
import com.civilcraft.vfx.Xf;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.phys.Vec3;

/**
 * Switchback Net: strung with gut and bone toggles, and the weights are all the same feather. It is thrown over the enemy you look
 * at and the one nearest to it. They trade places, are tangled together for a few seconds and drawn in on a cord, and the net
 * closes on both.
 */
public final class Switchback {
	public static final String NET = "switchback_net";

	static final double RANGE = 16;
	static final double PAIR = 10;
	static final int TANGLE = 80;
	static final int TUG_EVERY = 20;
	static final double TUG = 0.3;
	static final double CLOSE = 1.2;
	static final int SLOW = 60;
	private static final int THROW = 8;

	private Switchback() {
	}

	public static boolean cast(AbilityUse use) {
		ServerPlayer player = use.player();
		LivingEntity first = Gear.aimedEnemy(player, RANGE);
		if (first == null) {
			Strange.tell(player, "Nothing to net");
			return false;
		}
		LivingEntity second = null;
		double best = Double.MAX_VALUE;
		for (LivingEntity other : Gear.nearby(player.level(), first.position(), PAIR, Gear.enemies(player))) {
			double d = other.distanceToSqr(first);
			if (other != first && d < best) {
				second = other;
				best = d;
			}
		}
		if (second == null) {
			Strange.tell(player, "It needs a second enemy");
			return false;
		}
		LivingEntity a = first;
		LivingEntity b = second;
		ServerLevel level = player.level();
		double base = Damage.meleeBase(player);
		Vec3 tip = player.getEyePosition().add(player.getLookAngle().scale(1.2));
		Vec3 mid = a.position().add(b.position()).scale(0.5);

		// Wind-up: the net leaves the rod spinning flat and opens as it goes over the pair.
		Scene net = Scene.at(level, tip).budget(SceneVfx.Kind.COSMETIC, 1);
		float spread = (float) Math.max(3.0, a.position().distanceTo(b.position()) + 2.5);
		var cloth = net.add(Displays.fullBright(Displays.item(Fx.stack("net_knot", Strange.BONE), Xf.at(0, 0, 0).rotX(90).scale(0.5f))));
		net.at(1, () -> net.tween(cloth, Xf.at(mid.subtract(tip).add(0, 2.2, 0)).rotY(180).rotX(90).scale(spread), THROW));
		net.at(THROW + 1, () -> net.tween(cloth, Xf.at(mid.subtract(tip).add(0, 0.15, 0)).rotY(260).rotX(90).scale(spread), 6));
		net.at(THROW + 8 + TANGLE - 12, () -> net.tween(cloth, Xf.at(mid.subtract(tip).add(0, 0.15, 0)).rotY(300).rotX(90).scale(spread * 0.55f), 12));
		net.lifetime(THROW + 8 + TANGLE + 2).start();
		Sfx.play(level, tip, SoundEvents.WOOL.placeSound().orElseThrow().value(), 1.2f, 0.6f);
		Fx.beam(level, tip, mid.add(0, 1, 0), Strange.BONE, 6);

		// Strike: they land in each other's places.
		Tasks.later(THROW + 2, () -> {
			if (!a.isAlive() || !b.isAlive()) {
				return;
			}
			boolean loose = !Gear.resistsControl(a) && !Gear.resistsControl(b);
			Vec3 pa = a.position();
			Vec3 pb = b.position();
			if (loose) {
				Fx.afterimage(a, Strange.BONE, 14);
				Fx.afterimage(b, Strange.BONE, 14);
				a.teleportTo(pb.x, pb.y, pb.z);
				b.teleportTo(pa.x, pa.y, pa.z);
				for (LivingEntity e : new LivingEntity[] {a, b}) {
					if (e instanceof Mob mob) {
						mob.getNavigation().stop();
					}
				}
				Fx.beam(level, pa.add(0, 1, 0), pb.add(0, 1, 0), Strange.AMBER, 8);
			}
			Fx.burst(level, pa.add(0, 1, 0), 1.2, Strange.BONE, 6, 14, "net_knot");
			Fx.burst(level, pb.add(0, 1, 0), 1.2, Strange.BONE, 6, 14, "net_knot");
			Sfx.play(level, mid, SoundEvents.ENDERMAN_TELEPORT, 1.0f, 1.3f);
		});

		// Follow-through: the cord between them tightens every second and each pull stings.
		Tasks.Handle cord = Tasks.every(4, () -> {
			if (a.isAlive() && b.isAlive()) {
				Fx.beam(level, Strange.chest(a), Strange.chest(b), Strange.AMBER, 5);
			}
		});
		Tasks.Handle tug = Tasks.every(TUG_EVERY, () -> {
			if (!a.isAlive() || !b.isAlive()) {
				return;
			}
			Gear.slow(a, SLOW, TUG_EVERY + 10);
			Gear.slow(b, SLOW, TUG_EVERY + 10);
			draw(a, b);
			draw(b, a);
			if (Strange.live(player)) {
				Damage.deal(a, player, Hit.ability(base * TUG, 0).ignoringIFrames());
				Damage.deal(b, player, Hit.ability(base * TUG, 0).ignoringIFrames());
			}
			Fx.burst(level, a.position().add(b.position()).scale(0.5).add(0, 1, 0), 0.7, Strange.AMBER, 3, 10, "net_knot");
			Sfx.play(level, a.position(), SoundEvents.WOOL.hitSound().orElseThrow().value(), 0.8f, 0.8f);
		});

		// Aftermath: the net closes and the two are dragged together.
		Tasks.later(THROW + 8 + TANGLE, () -> {
			cord.cancel();
			tug.cancel();
			Vec3 at = a.isAlive() && b.isAlive() ? a.position().add(b.position()).scale(0.5) : mid;
			if (a.isAlive() && b.isAlive()) {
				draw(a, b);
				draw(b, a);
			}
			if (Strange.live(player)) {
				for (LivingEntity e : new LivingEntity[] {a, b}) {
					if (e.isAlive()) {
						Damage.deal(e, player, Hit.ability(base * CLOSE, 0).ignoringIFrames());
					}
				}
			}
			Fx.impact(level, at, 0.9, Strange.AMBER);
			Fx.ring(level, at, 2.4, Strange.BONE, 14, "net_knot");
			Fx.burst(level, at.add(0, 1, 0), 1.6, Strange.BONE, 8, 18, "net_knot");
			Sfx.play(level, at, SoundEvents.CHAIN.breakSound().orElseThrow().value(), 1.2f, 0.8f);
		});
		return true;
	}

	/** Pulls one enemy toward the other, unless it cannot be moved. */
	private static void draw(LivingEntity who, LivingEntity toward) {
		if (Gear.resistsControl(who)) {
			return;
		}
		Vec3 pull = toward.position().subtract(who.position()).multiply(1, 0, 1);
		if (pull.lengthSqr() < 0.25) {
			return;
		}
		Vec3 push = pull.normalize().scale(Math.min(0.6, pull.length() * 0.15));
		who.setDeltaMovement(push.x, Math.max(0.1, who.getDeltaMovement().y), push.z);
		who.needsSync = true;
	}
}
