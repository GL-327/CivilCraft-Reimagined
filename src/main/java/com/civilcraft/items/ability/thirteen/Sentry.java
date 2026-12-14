package com.civilcraft.items.ability.thirteen;

import com.civilcraft.core.Tasks;
import com.civilcraft.core.hud.ActionBar;
import com.civilcraft.core.text.Txt;
import com.civilcraft.items.AbilityUse;
import com.civilcraft.items.ability.slayer.Gear;
import com.civilcraft.items.ability.slayer.PlayerState;
import com.civilcraft.stats.damage.Damage;
import com.civilcraft.stats.damage.Hit;
import com.civilcraft.vfx.Fx;
import com.civilcraft.vfx.Scene;
import com.civilcraft.vfx.Sfx;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.Vec3;

/** Emplacement Spade: a sentry dug in where you aim. It fights from there until it runs out, then goes up. */
public final class Sentry {
	public static final String SPADE = "emplacement_spade";

	static final double REACH = 8;
	static final double RANGE = 16;
	static final double SHOT = 0.35;
	static final double BLAST = 3;
	static final double BLAST_RADIUS = 4;
	static final int DIG = 16;
	static final int LIFE = 200;
	static final int RATE = 5;
	private static final int AMBER = 0xFFB02E;

	private static final class Post {
		final List<Scene> scenes = new ArrayList<>();
		final List<Tasks.Handle> tasks = new ArrayList<>();

		void close() {
			scenes.forEach(Scene::stop);
			tasks.forEach(Tasks.Handle::cancel);
		}
	}

	private static final PlayerState<Post> POSTS = PlayerState.of(Post::new, Post::close);

	private Sentry() {
	}

	/** Shots fired over a sentry's life. */
	public static int shots() {
		return (LIFE - DIG) / RATE;
	}

	public static boolean deploy(AbilityUse use) {
		ServerPlayer player = use.player();
		ServerLevel level = player.level();
		Vec3 eye = player.getEyePosition();
		Vec3 spot = level.clip(new ClipContext(eye, eye.add(player.getLookAngle().scale(REACH)), ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, player)).getLocation();
		POSTS.remove(player.getUUID());
		Post post = POSTS.get(player);
		double base = Damage.meleeBase(player);
		Vec3 head = spot.add(0, 1.1, 0);

		// Wind-up: the ground opens, dust and sparks fly while the post digs itself in.
		post.scenes.add(Fx.circle(level, spot, 1.8, AMBER, LIFE));
		Fx.burst(level, spot.add(0, 0.2, 0), 1.4, AMBER, 12, DIG, "shard");
		Sfx.play(level, spot, SoundEvents.ANVIL_LAND, 0.9f, 0.5f);
		post.tasks.add(Tasks.later(DIG, () -> {
			// Strike: it stands up and starts firing.
			Fx.pillar(level, spot, 1.6, 0.5, AMBER, 12);
			Fx.impact(level, spot, 0.5, AMBER);
			post.scenes.add(Fx.orb(level, head, 0.28, AMBER, LIFE - DIG));
			Sfx.play(level, spot, SoundEvents.BEACON_ACTIVATE, 0.8f, 1.6f);
			post.tasks.add(Tasks.every(RATE, () -> fire(player, level, spot, head, base)));
		}));
		post.tasks.add(Tasks.later(LIFE, () -> {
			// Aftermath: it overheats and goes up.
			post.close();
			if (POSTS.peek(player.getUUID()) == post) {
				POSTS.remove(player.getUUID());
			}
			Fx.impact(level, spot.add(0, 0.5, 0), 1.6, AMBER);
			Fx.ring(level, spot, BLAST_RADIUS, AMBER, 14, "ring_cracked");
			Fx.burst(level, spot.add(0, 1, 0), 2.5, AMBER, 16, 14, "ember");
			Sfx.play(level, spot, SoundEvents.GENERIC_EXPLODE.value(), 0.9f, 1.1f);
			Damage.area(level, spot, BLAST_RADIUS, player, Hit.ranged(base * BLAST).knockback(0.6), Gear.enemies(player));
		}));
		ActionBar.flash(player, Txt.of("&6Sentry digging in"), 30);
		return true;
	}

	private static void fire(ServerPlayer owner, ServerLevel level, Vec3 spot, Vec3 head, double base) {
		if (!owner.isAlive() || owner.level() != level) {
			return;
		}
		LivingEntity target = Gear.nearestEnemy(owner, spot, RANGE);
		if (target == null) {
			return;
		}
		Vec3 at = target.position().add(0, target.getBbHeight() * 0.6, 0);
		Damage.deal(target, owner, Hit.ranged(base * SHOT).ignoringIFrames());
		Fx.beam(level, head, at, AMBER, 3);
		Fx.burst(level, head, 0.4, AMBER, 3, 4, "spark");
		Sfx.play(level, head, SoundEvents.DISPENSER_LAUNCH.value(), 0.5f, 1.8f);
	}
}
