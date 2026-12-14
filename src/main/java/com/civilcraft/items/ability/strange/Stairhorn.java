package com.civilcraft.items.ability.strange;

import com.civilcraft.core.Tasks;
import com.civilcraft.items.AbilityUse;
import com.civilcraft.items.ability.BowShots;
import com.civilcraft.items.ability.slayer.Gear;
import com.civilcraft.stats.damage.Damage;
import com.civilcraft.stats.damage.Hit;
import com.civilcraft.vfx.Displays;
import com.civilcraft.vfx.Fx;
import com.civilcraft.vfx.Scene;
import com.civilcraft.vfx.SceneVfx;
import com.civilcraft.vfx.Sfx;
import com.civilcraft.vfx.Xf;
import java.util.HashSet;
import java.util.Set;
import java.util.UUID;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.Display;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.phys.Vec3;

/**
 * Stairhorn Bow: antlers that grew as a staircase, and arrows that stop on the step before they land. A fully drawn arrow holds
 * its target in one frame. The frame lets go all at once, and takes the ones standing next to it a frame forward too.
 */
public final class Stairhorn {
	public static final String BOW = "stairhorn_bow";

	static final int HOLD = 50;
	static final double RELEASE = 1.6;
	static final double NEIGHBOUR = 0.6;
	static final double NEAR = 5;
	static final int SKIP = 20;
	private static final Set<UUID> HELD = new HashSet<>();
	private static boolean ready;

	private Stairhorn() {
	}

	public static void init() {
		BowShots.init();
		if (!ready) {
			ready = true;
			ServerLifecycleEvents.SERVER_STOPPED.register(server -> HELD.clear());
		}
	}

	public static boolean hold(AbilityUse use) {
		ServerPlayer player = use.player();
		LivingEntity target = use.context().target();
		if (target == null || !BowShots.lastShotWasFull(player) || HELD.contains(target.getUUID())) {
			return false;
		}
		ServerLevel level = player.level();
		double base = Damage.meleeBase(player);
		boolean still = !Gear.resistsControl(target);
		HELD.add(target.getUUID());

		// Wind-up: a viewfinder snaps shut round the target, bigger than it and closing in.
		float size = Math.max(1.6f, target.getBbHeight() * 1.5f);
		Scene frame = Scene.on(target).budget(SceneVfx.Kind.COSMETIC, 2);
		float mid = target.getBbHeight() * 0.55f;
		var corners = frame.add(Displays.billboard(Displays.fullBright(Displays.item(Fx.stack("frame_corners", Strange.ICE), Xf.at(0, mid, 0).scale(size * 1.9f))),
			Display.BillboardConstraints.CENTER));
		var tick = frame.add(Displays.billboard(Displays.fullBright(Displays.item(Fx.stack("echo_ring", Strange.TEAL), Xf.at(0, mid, 0).scale(size * 0.5f))),
			Display.BillboardConstraints.CENTER));
		frame.at(1, () -> frame.tween(corners, Xf.at(0, mid, 0).scale(size), 4));
		frame.every(10, () -> {
			frame.tween(tick, Xf.at(0, mid, 0).scale(size * (0.35f + 0.05f * (frame.age() / 10))), 2);
			Sfx.play(level, target.position(), SoundEvents.NOTE_BLOCK_HAT.value(), 0.5f, 1.2f + 0.1f * (frame.age() / 10));
		});
		frame.lifetime(HOLD).start();
		Fx.afterimage(target, Strange.ICE, 20);
		Sfx.play(level, target.position(), SoundEvents.AMETHYST_BLOCK_CHIME, 1.2f, 0.7f);

		// Strike: the target stays exactly where the frame found it.
		Tasks.Handle hold = Tasks.every(1, () -> {
			if (still && target.isAlive()) {
				if (target instanceof Mob mob) {
					mob.getNavigation().stop();
				}
				target.setDeltaMovement(0, Math.min(0, target.getDeltaMovement().y), 0);
				target.needsSync = true;
			}
		});
		if (still) {
			Gear.slow(target, 105, HOLD + 10);
		}
		Tasks.Handle chips = Tasks.every(12, () -> {
			if (target.isAlive()) {
				Fx.burst(level, Strange.chest(target), 0.7, Strange.ICE, 3, 12, "snowflake");
			}
		});

		// Follow-through and aftermath: the frame lets go, and a frame goes by for everything close.
		Tasks.later(HOLD, () -> {
			hold.cancel();
			chips.cancel();
			HELD.remove(target.getUUID());
			Vec3 at = target.isAlive() ? target.position() : frame.pos();
			if (Strange.live(player)) {
				if (target.isAlive()) {
					Damage.deal(target, player, Hit.ranged(base * RELEASE).knockback(0.3).ignoringIFrames());
				}
				for (LivingEntity near : Gear.nearby(level, at, NEAR, Gear.enemies(player))) {
					if (near != target) {
						Damage.deal(near, player, Hit.ranged(base * NEIGHBOUR).knockback(0).ignoringIFrames());
						Gear.slow(near, 105, SKIP);
						Fx.burst(level, Strange.chest(near), 0.8, Strange.ICE, 4, 12, "shard");
					}
				}
			}
			Fx.impact(level, at, 1.1, Strange.ICE);
			Fx.ring(level, at, NEAR, Strange.ICE, 16, "ring_cracked");
			Fx.shards(level, at, 1.8, Strange.ICE, 12, 16);
			Fx.burst(level, at.add(0, 1, 0), 2.2, Strange.TEAL, 8, 18, "frame_corners");
			Sfx.play(level, at, SoundEvents.GLASS.breakSound().orElseThrow().value(), 1.4f, 0.8f);
		});
		return true;
	}
}
