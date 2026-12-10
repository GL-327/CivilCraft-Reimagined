package com.civilcraft.items.ability.thirteen;

import com.civilcraft.core.Tasks;
import com.civilcraft.core.hud.ActionBar;
import com.civilcraft.core.text.Txt;
import com.civilcraft.items.AbilityUse;
import com.civilcraft.items.ability.slayer.Gear;
import com.civilcraft.items.ability.slayer.PlayerState;
import com.civilcraft.stats.damage.DamageEvents;
import com.civilcraft.vfx.Fx;
import com.civilcraft.vfx.Scene;
import com.civilcraft.vfx.Sfx;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerEntityEvents;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.projectile.arrow.AbstractArrow;
import net.minecraft.world.phys.Vec3;

/** Tagline Bow: tag one enemy and your next arrows bend toward it. */
public final class TagRound {
	public static final String BOW = "tagline_bow";

	static final double REACH = 40;
	static final int ARROWS = 6;
	static final int LIFE = 240;
	static final double BONUS = 1.25;
	private static final int FOLLOW = 60;
	private static final double TURN = 0.35;
	private static final int MAGENTA = 0xFF5DD0;

	private static final class Tag {
		LivingEntity target;
		int arrows = ARROWS;
		long until;
		Scene eye;
	}

	private static final PlayerState<Tag> TAGS = PlayerState.of(Tag::new, tag -> {
		if (tag.eye != null) {
			tag.eye.stop();
		}
	});
	private static boolean ready;

	private TagRound() {
	}

	/** The arrow direction after turning toward the target: a third of the way, at the same speed. */
	public static Vec3 steer(Vec3 velocity, Vec3 toTarget) {
		if (toTarget.lengthSqr() < 1e-6 || velocity.lengthSqr() < 1e-6) {
			return velocity;
		}
		return velocity.normalize().scale(1 - TURN).add(toTarget.normalize().scale(TURN)).normalize().scale(velocity.length());
	}

	public static void init() {
		if (ready) {
			return;
		}
		ready = true;
		DamageEvents.BEFORE_HIT.register(strike -> {
			ServerPlayer shooter = strike.player();
			if (shooter != null) {
				Tag tag = TAGS.peek(shooter.getUUID());
				if (tag != null && tag.target == strike.victim() && Tasks.tick() < tag.until) {
					strike.multiply(BONUS);
				}
			}
		});
		ServerEntityEvents.ENTITY_LOAD.register((entity, level) -> {
			if (!(entity instanceof AbstractArrow arrow) || arrow.isLoadedFromDisk() || !(arrow.getOwner() instanceof ServerPlayer shooter)) {
				return;
			}
			Tag tag = TAGS.peek(shooter.getUUID());
			if (tag == null || tag.target == null || !tag.target.isAlive() || Tasks.tick() >= tag.until || tag.arrows <= 0) {
				return;
			}
			tag.arrows--;
			follow(arrow, tag.target);
		});
	}

	private static void follow(AbstractArrow arrow, LivingEntity target) {
		Fx.trail(arrow, MAGENTA, FOLLOW);
		Tasks.Handle[] self = new Tasks.Handle[1];
		int[] age = {0};
		self[0] = Tasks.every(1, () -> {
			if (arrow.isRemoved() || !target.isAlive() || ++age[0] > FOLLOW || arrow.getDeltaMovement().lengthSqr() < 0.01) {
				self[0].cancel();
				return;
			}
			Vec3 aim = target.position().add(0, target.getBbHeight() * 0.5, 0).subtract(arrow.position());
			arrow.setDeltaMovement(steer(arrow.getDeltaMovement(), aim));
			arrow.needsSync = true;
		});
	}

	public static boolean tag(AbilityUse use) {
		ServerPlayer player = use.player();
		ServerLevel level = player.level();
		LivingEntity target = Gear.aimedEnemy(player, REACH);
		if (target == null) {
			ActionBar.flash(player, Txt.of("&cNothing to tag"), 20);
			return false;
		}
		TAGS.remove(player.getUUID());
		Tag tag = TAGS.get(player);
		tag.target = target;
		tag.until = Tasks.tick() + LIFE;
		Vec3 at = target.position().add(0, target.getBbHeight() * 0.6, 0);
		Vec3 hand = player.getEyePosition().add(player.getLookAngle().scale(0.8));

		// Wind-up: a thin line paints the target and a double ring closes on it.
		Fx.beam(level, hand, at, MAGENTA, 6);
		Fx.ring(level, target.position(), 2.4, MAGENTA, 8, "ring_double");
		Sfx.play(level, player.position(), SoundEvents.BEACON_ACTIVATE, 0.5f, 2.0f);
		Tasks.later(4, () -> {
			// Strike: the dart lands.
			Fx.bolt(level, hand, target.position().add(0, target.getBbHeight() * 0.6, 0), MAGENTA, 6);
			Fx.burst(level, target.position().add(0, target.getBbHeight() * 0.6, 0), 1.0, MAGENTA, 8, 10, "star4");
			Sfx.play(level, target.position(), SoundEvents.ARROW_HIT_PLAYER, 0.8f, 1.6f);
			// Aftermath: a sigil circles it until the tag runs out.
			if (TAGS.peek(player.getUUID()) == tag && target.isAlive()) {
				tag.eye = Fx.aura(target, MAGENTA, LIFE, "sigil");
			}
		});
		Tasks.later(LIFE, () -> {
			if (TAGS.peek(player.getUUID()) == tag) {
				TAGS.remove(player.getUUID());
			}
		});
		return true;
	}
}
