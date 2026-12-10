package com.civilcraft.items.ability.catalogue;

import com.civilcraft.core.Tasks;
import com.civilcraft.items.AbilityUse;
import com.civilcraft.items.ability.BowShots;
import com.civilcraft.items.ability.slayer.Gear;
import com.civilcraft.items.ability.slayer.PlayerState;
import com.civilcraft.stats.damage.Damage;
import com.civilcraft.stats.damage.Hit;
import com.civilcraft.vfx.Fx;
import com.civilcraft.vfx.Sfx;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.projectile.arrow.AbstractArrow;
import net.minecraft.world.phys.Vec3;

/** N-03-LB "Held Bolt": full draws hang where they are until the window closes, then every arrow flies at once. */
public final class HeldBolt {
	public static final String ID = "n_03_lb";

	static final int WINDOW = 100;
	static final int MAX_ARROWS = 6;
	static final int HANG_AFTER = 2;
	static final double CLAP_HITS = 1.4;
	static final double CLAP_RADIUS = 4;
	private static final double FULL_SPEED = 3.0;
	private static final int BLUE = 0x9AD6FF;
	private static final int WHITE = 0xF4FBFF;

	private static final class Hang {
		long until;
		boolean open;
		final List<AbstractArrow> arrows = new ArrayList<>();
	}

	private static final PlayerState<Hang> HANGS = PlayerState.of(Hang::new, hang -> {
		hang.open = false;
		hang.arrows.forEach(Entity::discard);
		hang.arrows.clear();
	});
	private static boolean ready;

	private HeldBolt() {
	}

	/** Weapon hits the closing thunderclap deals for each arrow that was hanging. */
	public static double clapHits(int arrows) {
		return CLAP_HITS * arrows;
	}

	public static void init() {
		if (ready) {
			return;
		}
		ready = true;
		BowShots.init();
		BowShots.FULL_DRAW.register((shooter, arrow) -> {
			Hang hang = HANGS.peek(shooter.getUUID());
			if (hang == null || !hang.open || hang.arrows.size() >= MAX_ARROWS || Gear.weaponForm(shooter, ID) == 0) {
				return;
			}
			hang.arrows.add(arrow);
			arrow.pickup = AbstractArrow.Pickup.DISALLOWED;
			Tasks.later(HANG_AFTER, () -> freeze(shooter, hang, arrow));
		});
	}

	private static void freeze(ServerPlayer owner, Hang hang, AbstractArrow arrow) {
		if (!hang.open || arrow.isRemoved()) {
			hang.arrows.remove(arrow);
			return;
		}
		arrow.setNoGravity(true);
		arrow.setDeltaMovement(Vec3.ZERO);
		arrow.needsSync = true;
		ServerLevel level = owner.level();
		Fx.orb(level, arrow.position(), 0.5, BLUE, Math.max(6, (int) (hang.until - Tasks.tick())));
		Fx.burst(level, arrow.position(), 0.8, WHITE, 5, 6, "spark");
		Sfx.play(level, arrow.position(), SoundEvents.AMETHYST_BLOCK_CHIME, 0.9f, 1.0f + 0.12f * hang.arrows.size());
	}

	public static boolean hold(AbilityUse use) {
		ServerPlayer player = use.player();
		Hang hang = HANGS.get(player);
		if (hang.open) {
			return false;
		}
		ServerLevel level = use.level();
		hang.open = true;
		hang.until = Tasks.tick() + WINDOW;
		Vec3 hand = player.getEyePosition().add(player.getLookAngle().scale(1.2));
		Fx.bolt(level, hand.add(0, 14, 0), hand, WHITE, 8);
		Fx.orb(level, hand, 0.8, BLUE, 12);
		Fx.circle(level, player.position(), 2.6, BLUE, 16);
		Sfx.play(level, player.position(), SoundEvents.LIGHTNING_BOLT_THUNDER, 0.7f, 1.8f);
		Tasks.Handle[] poll = new Tasks.Handle[1];
		poll[0] = Tasks.every(5, () -> {
			boolean over = Tasks.tick() >= hang.until || hang.arrows.size() >= MAX_ARROWS && hang.arrows.stream().noneMatch(a -> a.getDeltaMovement().lengthSqr() > 0.01);
			if (!Cat.on(player) || !hang.open) {
				poll[0].cancel();
			} else if (over) {
				poll[0].cancel();
				release(player, hang);
			}
		});
		return true;
	}

	private static void release(ServerPlayer player, Hang hang) {
		ServerLevel level = player.level();
		hang.open = false;
		List<AbstractArrow> flying = new ArrayList<>(hang.arrows);
		hang.arrows.clear();
		flying.removeIf(Entity::isRemoved);
		if (flying.isEmpty()) {
			return;
		}
		Vec3 target = Cat.aim(player, 40).add(0, 0.8, 0);
		Fx.circle(level, target.subtract(0, 0.8, 0), CLAP_RADIUS, BLUE, 12);
		for (AbstractArrow arrow : flying) {
			Vec3 toward = target.subtract(arrow.position());
			if (toward.lengthSqr() < 1e-4) {
				continue;
			}
			Fx.bolt(level, arrow.position(), arrow.position().add(toward.normalize().scale(Math.min(8, toward.length()))), WHITE, 6);
			arrow.setNoGravity(false);
			arrow.setDeltaMovement(toward.normalize().scale(FULL_SPEED));
			arrow.needsSync = true;
		}
		Sfx.play(level, player.position(), SoundEvents.LIGHTNING_BOLT_THUNDER, 1.2f, 1.1f);
		int count = flying.size();
		Vec3 ground = target.subtract(0, 0.8, 0);
		Cat.later(player, 12, () -> {
			Fx.bolt(level, ground.add(0, 16, 0), ground, WHITE, 8);
			Fx.impact(level, ground, 1.2 + 0.25 * count, BLUE);
			Damage.area(level, ground, CLAP_RADIUS, player, Hit.ranged(Damage.meleeBase(player) * clapHits(count)).knockback(0.4), Gear.enemies(player));
			Sfx.play(level, ground, SoundEvents.LIGHTNING_BOLT_IMPACT, 1.4f, 1.0f);
		});
		Cat.later(player, 18, () -> Fx.ring(level, ground, CLAP_RADIUS + 1.5, BLUE, 12, "ring_double"));
	}
}
