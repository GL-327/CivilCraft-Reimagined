package com.civilcraft.items.ability.catalogue2;

import com.civilcraft.core.Tasks;
import com.civilcraft.items.AbilityUse;
import com.civilcraft.items.ability.catalogue.Cat;
import com.civilcraft.items.ability.slayer.Gear;
import com.civilcraft.stats.damage.Damage;
import com.civilcraft.stats.damage.DamageEvents;
import com.civilcraft.stats.damage.Hit;
import com.civilcraft.vfx.Fx;
import com.civilcraft.vfx.Sfx;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;

/** Long Thread: a needle that came through trailing a thread far longer than it should be. The thread ties enemies into one body. */
public final class LongThread {
	public static final String ID = "n_43_th";

	static final double REACH = 24;
	static final double SPREAD = 10;
	static final int MOST = 4;
	static final int DRAW = 10;
	static final int TIED = 100;
	static final double CENTRE_HITS = 5;
	static final double RING_HITS = 4;
	static final double SHARED = 0.3;
	private static final int THREAD = 0xE0405A;
	private static final int GOLD = 0xFFD890;

	private static final class Knot {
		final ServerPlayer owner;
		final List<LivingEntity> members;
		final long until;

		Knot(ServerPlayer owner, List<LivingEntity> members, long until) {
			this.owner = owner;
			this.members = members;
			this.until = until;
		}
	}

	private static final List<Knot> KNOTS = new ArrayList<>();
	private static boolean sharing;
	private static boolean ready;

	private LongThread() {
	}

	/** The part of a hit the rest of the knot feels. */
	public static double shared(double amount) {
		return amount * SHARED;
	}

	public static void init() {
		if (ready) {
			return;
		}
		ready = true;
		DamageEvents.AFTER_HIT.register((victim, attacker, amount, crit, kind) -> {
			if (sharing || amount <= 0) {
				return;
			}
			KNOTS.removeIf(knot -> Tasks.tick() >= knot.until);
			for (Knot knot : KNOTS) {
				if (!knot.members.contains(victim)) {
					continue;
				}
				sharing = true;
				try {
					for (LivingEntity other : knot.members) {
						if (other != victim && other.isAlive()) {
							Damage.deal(other, knot.owner, Hit.trueDamage(shared(amount)).ignoringIFrames().knockback(0));
							Fx.burst(knot.owner.level(), Shelf.chest(other), 0.7, THREAD, 3, 8, "stitch_knot");
						}
					}
				} finally {
					sharing = false;
				}
			}
		});
		ServerLifecycleEvents.SERVER_STOPPED.register(server -> KNOTS.clear());
	}

	public static boolean draw(AbilityUse use) {
		ServerPlayer player = use.player();
		ServerLevel level = use.level();
		LivingEntity centre = Gear.aimedEnemy(player, REACH);
		if (centre == null) {
			centre = Gear.nearestEnemy(player, Cat.aim(player, REACH), 8);
		}
		if (centre == null) {
			Shelf.tell(player, "&7Nothing in sight to tie");
			return false;
		}
		LivingEntity middle = centre;
		List<LivingEntity> others = new ArrayList<>(Cat.foes(player, middle.position(), SPREAD));
		others.remove(middle);
		others.sort(Comparator.comparingDouble(e -> e.distanceToSqr(middle)));
		if (others.isEmpty()) {
			Shelf.tell(player, "&7There is nothing near it to tie to it");
			return false;
		}
		List<LivingEntity> ring = new ArrayList<>(others.subList(0, Math.min(MOST, others.size())));
		Vec3 hand = player.getEyePosition().add(player.getLookAngle().scale(0.8)).add(0, -0.3, 0);

		// Wind-up: the thread goes out from the needle to each of them in turn and a stitch lands on each.
		Sfx.play(level, hand, SoundEvents.UI_LOOM_TAKE_RESULT, 1.2f, 0.6f);
		Fx.circle(level, middle.position(), 2.2, THREAD, DRAW + 14);
		for (int i = 0; i < ring.size(); i++) {
			LivingEntity target = ring.get(i);
			Cat.later(player, 2 * i, () -> {
				Fx.beam(level, hand, Shelf.chest(target), THREAD, 8);
				Shelf.flash(level, Shelf.chest(target), "stitch_knot", THREAD, 1.1, 16);
			});
		}

		// Pull: the thread draws tight and drags them in to the middle one.
		int from = 2 * ring.size() + 2;
		for (int t = 0; t < DRAW; t++) {
			int tick = t;
			Cat.later(player, from + t, () -> {
				for (LivingEntity member : ring) {
					if (!member.isAlive() || !middle.isAlive()) {
						continue;
					}
					Vec3 toward = middle.position().subtract(member.position());
					if (toward.horizontalDistance() > 1.3) {
						Vec3 pull = new Vec3(toward.x, 0, toward.z).normalize().scale(Math.min(0.85, toward.horizontalDistance() * 0.3));
						Shelf.shove(member, new Vec3(pull.x, 0.08, pull.z));
					}
					if (tick % 3 == 0) {
						Fx.beam(level, Shelf.chest(member), Shelf.chest(middle), THREAD, 4);
					}
				}
			});
		}

		// Cinch: the knot closes. The middle one takes the most and all of them are held.
		Cat.later(player, from + DRAW + 2, () -> cinch(player, level, middle, ring));
		return true;
	}

	private static void cinch(ServerPlayer player, ServerLevel level, LivingEntity middle, List<LivingEntity> ring) {
		List<LivingEntity> all = new ArrayList<>();
		all.add(middle);
		all.addAll(ring);
		all.removeIf(e -> !e.isAlive());
		Fx.impact(level, middle.position(), 1.5, THREAD);
		Fx.ring(level, middle.position(), 3.4, GOLD, 14, "ring_dotted");
		Shelf.flash(level, Shelf.chest(middle).add(0, 0.8, 0), "stitch_knot", GOLD, 2.2, 22);
		Sfx.play(level, middle.position(), SoundEvents.ANVIL.placeSound().orElseThrow().value(), 0.8f, 1.8f);
		for (LivingEntity enemy : all) {
			Damage.deal(enemy, player, Shelf.hit(player, enemy == middle ? CENTRE_HITS : RING_HITS).knockback(0));
			Cat.hold(enemy, 30);
		}
		KNOTS.add(new Knot(player, all, Tasks.tick() + TIED));

		// Aftermath: each one wears the thread for a while and the knot is cut loose when it ends.
		for (LivingEntity enemy : all) {
			Fx.aura(enemy, THREAD, TIED, "stitch_knot");
		}
		for (int t = 10; t < TIED; t += 10) {
			Cat.later(player, t, () -> {
				for (LivingEntity member : all) {
					if (member.isAlive() && member != middle && middle.isAlive()) {
						Fx.beam(level, Shelf.chest(member), Shelf.chest(middle), THREAD, 10);
					}
				}
			});
		}
		Cat.later(player, TIED, () -> {
			for (LivingEntity member : all) {
				Fx.burst(level, Shelf.chest(member), 1.4, GOLD, 6, 14, "shard");
			}
			Sfx.play(level, middle.position(), SoundEvents.SHEEP_SHEAR, 1.0f, 1.2f);
		});
	}
}
