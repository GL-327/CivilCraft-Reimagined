package com.civilcraft.vfx;

import eu.pb4.polymer.virtualentity.api.elements.BlockDisplayElement;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

/** A tumbling mass with a trail that lands on a spot. */
public final class Meteor {
	/** {@code lateral} is how far sideways the mass starts, so it arrives on a slant. */
	public record Options(int ticks, double height, double lateral, float size, BlockState block, int colour) {
		public static final Options DEFAULT = new Options(28, 45, 14, 2.4f, Blocks.MAGMA_BLOCK.defaultBlockState(), 0xFF7A1A);
	}

	private Meteor() {
	}

	/**
	 * {@code onImpact} runs on the landing tick even when the visual was skipped for budget reasons, so it is
	 * safe to hang gameplay (damage, spawns) on it.
	 */
	public static Scene fall(ServerLevel level, Vec3 target, Options o, Runnable onImpact) {
		Scene scene = Scene.at(level, target).budget(SceneVfx.Kind.COSMETIC, 2);
		double heading = level.getRandom().nextDouble() * Math.PI * 2;
		Vec3 start = new Vec3(Math.cos(heading) * o.lateral(), o.height(), Math.sin(heading) * o.lateral());
		Vec3 back = start.normalize();
		float size = o.size();
		float tail = (float) Math.min(o.height() * 0.5, 10 + size * 2);

		BlockDisplayElement mass = scene.add(Displays.fullBright(Displays.block(o.block(), Xf.at(start).scale(size).centered())));
		BlockDisplayElement streak = scene.add(Displays.fullBright(Displays.block(Displays.glass(o.colour()),
			Xf.at(start).aim(back.x, back.y, back.z).scale(size * 0.8f, size * 0.8f, tail).pivot(0.5f, 0.5f, 0))));

		int fall = Math.max(4, o.ticks());
		scene.at(1, () -> {
			scene.tween(mass, Xf.at(0, size / 2, 0).scale(size).centered().rotX(120).rotY(140), fall);
			scene.tween(streak, Xf.at(0, size / 2, 0).aim(back.x, back.y, back.z).scale(size * 0.8f, size * 0.8f, tail).pivot(0.5f, 0.5f, 0), fall);
			Sfx.play(level, target.add(start.scale(0.5)), SoundEvents.BLAZE_SHOOT, 2f, 0.5f);
		});
		scene.every(2, () -> {
			double p = Geo.clamp01((scene.age() - 1.0) / fall);
			Vec3 at = target.add(start.scale(1 - p));
			level.sendParticles(ParticleTypes.FLAME, at.x, at.y, at.z, 5, size * 0.3, size * 0.3, size * 0.3, 0.02);
			level.sendParticles(ParticleTypes.LARGE_SMOKE, at.x, at.y, at.z, 2, size * 0.3, size * 0.3, size * 0.3, 0.02);
		});
		scene.at(1 + fall, () -> {
			scene.remove(mass);
			scene.remove(streak);
			Sfx.burst(level, target.add(0, 0.5, 0), ParticleTypes.EXPLOSION, 3, 0);
			Sfx.burst(level, target.add(0, 0.3, 0), ParticleTypes.LAVA, 12, 0.4);
			Sfx.impactStack(level, target, size / 2);
			onImpact.run();
		});
		return scene.lifetime(fall + 3).start();
	}
}
