package com.civilcraft.items.ability.catalogue2;

import com.civilcraft.items.AbilityUse;
import com.civilcraft.items.ability.catalogue.Cat;
import com.civilcraft.items.ability.slayer.Gear;
import com.civilcraft.stats.damage.Damage;
import com.civilcraft.vfx.Fx;
import com.civilcraft.vfx.Sfx;
import com.civilcraft.vfx.Telegraph;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;

/** Falling Timber: a pine at the instant it goes over. It has been going over for decades and lands where you tell it. */
public final class FallingTimber {
	public static final String ID = "n_46_ft";

	static final double REACH = 22;
	static final double HOP_RANGE = 7;
	static final int HOPS = 6;
	static final int WINDUP = 12;
	static final int GAP = 3;
	static final double FIRST_HITS = 5;
	static final double FADE = 0.8;
	static final double SLAM_HITS = 2.5;
	static final double SLAM_RADIUS = 4;
	private static final int WOOD = 0xB07A3E;
	private static final int LEAF = 0x5CC85A;
	private static final int PALE = 0xE8D8A0;

	private FallingTimber() {
	}

	/** Weapon hits the splinter that has jumped {@code hops} times deals. */
	public static double hopHits(int hops) {
		return FIRST_HITS * Math.pow(FADE, hops);
	}

	public static boolean land(AbilityUse use) {
		ServerPlayer player = use.player();
		ServerLevel level = use.level();
		LivingEntity first = Gear.aimedEnemy(player, REACH);
		if (first == null) {
			first = Gear.nearestEnemy(player, Cat.aim(player, REACH), 6);
		}
		if (first == null) {
			Shelf.tell(player, "&7Nothing in sight to fell");
			return false;
		}
		LivingEntity target = first;
		// Wind-up: the crown leans over the target and the trunk creaks.
		Vec3 at = target.position();
		Telegraph.circle(level, at, 2.4, WINDUP, WOOD);
		Fx.pillar(level, at, 7, 0.9, LEAF, WINDUP + 2);
		Fx.comet(level, at, 14, WOOD, WINDUP);
		Fx.aura(player, LEAF, WINDUP + 6, "fleck");
		Sfx.play(level, player.position(), SoundEvents.WOOD.breakSound().orElseThrow().value(), 1.3f, 0.5f);
		Cat.later(player, WINDUP, () -> {
			if (!target.isAlive()) {
				Fx.burst(level, at, 2.5, LEAF, 8, 14, "fleck");
				return;
			}
			// Strike: the trunk lands and the first splinter is thrown.
			Damage.deal(target, player, Shelf.hit(player, FIRST_HITS).knockback(0.2));
			Fx.impact(level, target.position(), 1.9, WOOD);
			Fx.crack(level, target.position(), 3.2, WOOD, 40);
			Sfx.play(level, target.position(), SoundEvents.ANVIL_LAND, 1.0f, 0.6f);
			List<LivingEntity> seen = new ArrayList<>();
			seen.add(target);
			hop(player, level, target, seen, 1);
		});
		return true;
	}

	/** Follow-through: a splinter jumps to the nearest enemy it has not touched. */
	private static void hop(ServerPlayer player, ServerLevel level, LivingEntity from, List<LivingEntity> seen, int number) {
		Cat.later(player, GAP, () -> {
			LivingEntity next = null;
			double best = Double.MAX_VALUE;
			for (LivingEntity enemy : Cat.foes(player, from.position(), HOP_RANGE)) {
				double distance = enemy.distanceToSqr(from);
				if (!seen.contains(enemy) && distance < best) {
					best = distance;
					next = enemy;
				}
			}
			if (number > HOPS || next == null) {
				slam(player, level, from.position());
				return;
			}
			seen.add(next);
			Fx.beam(level, Shelf.chest(from), Shelf.chest(next), WOOD, 6);
			Fx.burst(level, Shelf.chest(next), 1.2, PALE, 6, 12, "shard");
			Fx.slash(level, Shelf.chest(next), Cat.yawOf(Shelf.chest(next).subtract(Shelf.chest(from))), 20 * number, 3.0, LEAF, 8, "slash_jagged");
			Sfx.play(level, next.position(), SoundEvents.WOOD.hitSound().orElseThrow().value(), 1.2f, 0.7f + 0.1f * number);
			Damage.deal(next, player, Shelf.hit(player, hopHits(number)).knockback(0.1));
			hop(player, level, next, seen, number + 1);
		});
	}

	/** Aftermath: where the last splinter landed the rest of the tree comes down. */
	private static void slam(ServerPlayer player, ServerLevel level, Vec3 at) {
		Fx.impact(level, at, 2.2, LEAF);
		Fx.ring(level, at, SLAM_RADIUS + 1.5, WOOD, 16, "ring_cracked");
		Fx.burst(level, at.add(0, 1, 0), 3.0, LEAF, 14, 18, "fleck");
		Sfx.play(level, at, SoundEvents.WOOD.breakSound().orElseThrow().value(), 1.6f, 0.5f);
		for (LivingEntity enemy : Damage.area(level, at, SLAM_RADIUS, player, Shelf.hit(player, SLAM_HITS).knockback(0.4), Gear.enemies(player))) {
			Cat.hold(enemy, 20);
		}
	}
}
