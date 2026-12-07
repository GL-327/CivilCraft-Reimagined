package com.civilcraft.items.ability.chase;

import com.civilcraft.core.Tasks;
import com.civilcraft.items.AbilityUse;
import com.civilcraft.items.ability.signature.Beams;
import com.civilcraft.items.ability.slayer.Gear;
import com.civilcraft.stats.damage.Damage;
import com.civilcraft.stats.damage.Hit;
import com.civilcraft.vfx.Burst;
import com.civilcraft.vfx.Displays;
import com.civilcraft.vfx.Scene;
import com.civilcraft.vfx.SceneVfx;
import com.civilcraft.vfx.Sfx;
import com.civilcraft.vfx.Xf;
import eu.pb4.polymer.virtualentity.api.elements.BlockDisplayElement;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.Vec3;

/** The Ultra Overclocked HPEBM's Singularity: a slow orb that drags enemies in, then collapses. */
public final class Singularity {
	public static final String ID = "ultra_overclocked_hpebm";

	private static final double TRAVEL = 12;
	private static final int TRAVEL_TICKS = 40;
	private static final double PULL_RADIUS = 8;
	private static final int PULL_PERIOD = 4;
	private static final double COLLAPSE_TICKS_OF_DAMAGE = 60;
	private static final int COLLAPSE_TICKS = 6;
	private static final int MAGENTA = 0xFF4DFF;

	private Singularity() {
	}

	/** Base ability damage of the collapse: 60 beam ticks of the staff. */
	public static double collapseDamage() {
		return COLLAPSE_TICKS_OF_DAMAGE * Beams.SPECS.get(ID).tick();
	}

	public static boolean fire(AbilityUse use) {
		ServerPlayer player = use.player();
		ServerLevel level = player.level();
		Vec3 start = player.getEyePosition().add(player.getLookAngle().scale(1.2));
		Vec3 far = start.add(player.getLookAngle().scale(TRAVEL));
		Vec3 end = level.clip(new ClipContext(start, far, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, player)).getLocation();
		double damage = collapseDamage();
		Scene scene = Scene.at(level, start).budget(SceneVfx.Kind.COSMETIC, 2);
		BlockDisplayElement core = scene.add(Displays.fullBright(Displays.block(Displays.concrete(0x0A0A0F), Xf.at(0, 0, 0).scale(0.7f).centered())));
		BlockDisplayElement shell = scene.add(Displays.fullBright(Displays.block(Displays.glass(MAGENTA), Xf.at(0, 0, 0).scale(1.4f).centered())));
		Vec3 trip = end.subtract(start);
		scene.at(1, () -> {
			scene.tween(core, Xf.at(trip).scale(1.0f).centered().rotY(360).rotX(360), TRAVEL_TICKS);
			scene.tween(shell, Xf.at(trip).scale(3.6f).centered().rotY(-360), TRAVEL_TICKS);
		});
		Tasks.Handle pull = Tasks.every(PULL_PERIOD, () -> {
			Vec3 at = start.add(trip.scale(Math.min(1, scene.age() / (double) TRAVEL_TICKS)));
			for (LivingEntity enemy : Gear.nearby(level, at, PULL_RADIUS, Gear.enemies(player))) {
				if (!Gear.resistsControl(enemy)) {
					Vec3 toward = at.subtract(enemy.position());
					enemy.setDeltaMovement(toward.normalize().scale(Math.min(0.9, 0.25 + toward.length() * 0.08)));
					enemy.syncVelocity = true;
				}
			}
			Sfx.burst(level, at, ParticleTypes.PORTAL, 10, 0.8);
		});
		scene.at(TRAVEL_TICKS, () -> {
			pull.cancel();
			scene.tween(core, Xf.at(trip).scale(0.2f).centered(), COLLAPSE_TICKS);
			scene.tween(shell, Xf.at(trip).scale(0.4f).centered(), COLLAPSE_TICKS);
		});
		scene.at(TRAVEL_TICKS + COLLAPSE_TICKS, () -> {
			Burst.sphere(level, end, 4, Displays.concrete(0x0A0A0F), Burst.Options.DEFAULT);
			Sfx.play(level, end, SoundEvents.GENERIC_EXPLODE.value(), 1.4f, 0.5f);
			if (player.isAlive()) {
				Damage.area(level, end, PULL_RADIUS, player, Hit.ability(damage, 1.0).ignoringIFrames().knockback(0), Gear.enemies(player));
			}
		});
		scene.lifetime(TRAVEL_TICKS + COLLAPSE_TICKS + 2).start();
		Sfx.play(level, start, SoundEvents.WARDEN_SONIC_CHARGE, 1.2f, 0.7f);
		return true;
	}
}
