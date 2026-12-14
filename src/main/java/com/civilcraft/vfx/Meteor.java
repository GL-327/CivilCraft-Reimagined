package com.civilcraft.vfx;

import eu.pb4.polymer.virtualentity.api.elements.BlockDisplayElement;
import net.minecraft.core.particles.ColorParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

/** A tumbling mass trailing a tapering flame that lands on a spot with a flash, a shockwave and flying debris. */
public final class Meteor {
	/** {@code lateral} is how far sideways the mass starts, so it arrives on a slant. */
	public record Options(int ticks, double height, double lateral, float size, BlockState block, int colour) {
		public static final Options DEFAULT = new Options(28, 45, 14, 3f, Blocks.MAGMA_BLOCK.defaultBlockState(), 0xFF7A1A);
	}

	/** Nested translucent flame boxes: wide and short near the mass, thin and long behind it, so the overlap glows. */
	private static final float[] FLAME_WIDTH = {1.0f, 0.75f, 0.5f, 0.3f};
	private static final float[] FLAME_LENGTH = {0.4f, 0.6f, 0.85f, 1.0f};
	private static final int TAIL = FLAME_WIDTH.length + 1;

	private Meteor() {
	}

	/**
	 * {@code onImpact} runs on the landing tick even when the visual was skipped for budget reasons, so it is
	 * safe to hang gameplay (damage, spawns) on it.
	 */
	public static Scene fall(ServerLevel level, Vec3 target, Options o, Runnable onImpact) {
		Scene scene = Scene.at(level, target).budget(SceneVfx.Kind.COSMETIC, TAIL + 2);
		double heading = level.getRandom().nextDouble() * Math.PI * 2;
		Vec3 start = new Vec3(Math.cos(heading) * o.lateral(), o.height(), Math.sin(heading) * o.lateral());
		Vec3 back = start.normalize();
		float size = o.size();
		float tail = (float) Math.min(o.height() * 0.6, 12 + size * 3);

		BlockDisplayElement mass = scene.add(Displays.fullBright(Displays.block(o.block(), Xf.at(start).scale(size).centered())));
		BlockDisplayElement[] flame = new BlockDisplayElement[TAIL];
		for (int i = 0; i < TAIL; i++) {
			BlockState state = i < FLAME_WIDTH.length ? Displays.glass(o.colour()) : Displays.concrete(0xFFF0A0);
			flame[i] = scene.add(Displays.fullBright(Displays.block(state, flamePose(start, back, size, tail, i))));
		}

		int fall = Math.max(4, o.ticks());
		scene.at(1, () -> {
			scene.tween(mass, Xf.at(0, size / 2, 0).scale(size).centered().rotX(120).rotY(140), fall);
			for (int i = 0; i < TAIL; i++) {
				scene.tween(flame[i], flamePose(Vec3.ZERO, back, size, tail, i).move(0, size / 2, 0), fall);
			}
			Sfx.play(level, target.add(start.scale(0.5)), SoundEvents.BLAZE_SHOOT.value(), 2f, 0.5f);
			Sfx.play(level, target.add(start.scale(0.5)), SoundEvents.FIRECHARGE_USE, 2f, 0.6f);
		});
		scene.every(2, () -> {
			double p = Geo.clamp01((scene.age() - 1.0) / fall);
			Vec3 at = target.add(start.scale(1 - p));
			level.sendParticles(ParticleTypes.FLAME, at.x, at.y, at.z, 6, size * 0.35, size * 0.35, size * 0.35, 0.03);
			level.sendParticles(ParticleTypes.LARGE_SMOKE, at.x, at.y, at.z, 2, size * 0.35, size * 0.35, size * 0.35, 0.02);
			Vec3 behind = at.add(back.scale(tail * 0.5));
			level.sendParticles(ParticleTypes.LAVA, behind.x, behind.y, behind.z, 2, size * 0.3, size * 0.3, size * 0.3, 0);
		});
		scene.at(1 + fall, () -> {
			scene.remove(mass);
			for (BlockDisplayElement e : flame) {
				scene.remove(e);
			}
			impact(level, target, size, o);
			onImpact.run();
		});
		return scene.lifetime(fall + 3).start();
	}

	/** The last box is the thin hot core; all of them start at the mass and point back along the trail. */
	private static Xf flamePose(Vec3 at, Vec3 back, float size, float tail, int i) {
		boolean core = i == FLAME_WIDTH.length;
		float width = size * (core ? 0.16f : 0.9f * FLAME_WIDTH[i]);
		float length = tail * (core ? 0.8f : FLAME_LENGTH[i]);
		return Xf.at(at).aim(back.x, back.y, back.z).scale(width, width, length).pivot(0.5f, 0.5f, 0);
	}

	private static void impact(ServerLevel level, Vec3 target, float size, Options o) {
		Vec3 flash = target.add(0, 0.6, 0);
		level.sendParticles(ColorParticleOption.create(ParticleTypes.FLASH, o.colour()), flash.x, flash.y, flash.z, 1, 0, 0, 0, 0);
		Sfx.burst(level, flash, ParticleTypes.EXPLOSION, 3, 0);
		Sfx.burst(level, flash, ParticleTypes.LAVA, 24, 0.5);
		Sfx.burst(level, flash, ParticleTypes.FLAME, 40, 0.25);
		Sfx.burst(level, flash.add(0, 0.5, 0), ParticleTypes.LARGE_SMOKE, 16, 0.12);
		Shockwave.ring(level, target, size * 2.4, new Shockwave.Options(3, 0.7, 2, 1.0));
		Burst.sphere(level, flash, size * 1.6, o.block(), new Burst.Options(10, 4, 1, 10, size * 0.22f));
		Sfx.impactStack(level, target, size / 2);
	}
}
