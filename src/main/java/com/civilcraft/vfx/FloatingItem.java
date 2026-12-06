package com.civilcraft.vfx;

import eu.pb4.polymer.virtualentity.api.elements.ItemDisplayElement;
import net.minecraft.core.particles.ColorParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;

/** An item that hovers, bobs and spins above a station. */
public final class FloatingItem {
	/** {@code spinTicks} is one full turn; keyframes go out every {@code period} ticks, which is all the traffic an idle one costs. */
	public record Options(double height, double bob, float scale, int spinTicks, int period) {
		public static final Options DEFAULT = new Options(1.0, 0.12, 1.4f, 100, 10);
	}

	private static final int BOB_TICKS = 60;

	private final Scene scene;
	private final ServerLevel level;
	private final Vec3 pos;
	private final Options options;
	private final ItemDisplayElement element;
	private int frame;
	private float pop = 1f;
	private ItemStack stack;

	private FloatingItem(ServerLevel level, Vec3 pos, ItemStack stack, Options options) {
		this.level = level;
		this.pos = pos;
		this.stack = stack;
		this.options = options;
		this.scene = Scene.at(level, pos).budget(SceneVfx.Kind.ESSENTIAL, 1);
		this.element = scene.add(Displays.fullBright(Displays.item(stack, pose())));
	}

	public static FloatingItem levitate(ServerLevel level, Vec3 pos, ItemStack stack, Options options) {
		FloatingItem f = new FloatingItem(level, pos, stack, options);
		f.scene.every(options.period(), () -> {
			f.frame++;
			f.scene.tween(f.element, f.pose(), options.period());
			// Motes drifting off the item at each keyframe are the whole idle shimmer, so a resting one stays cheap.
			Vec3 at = pos.add(0, options.height(), 0);
			double r = 0.5 * options.scale();
			level.sendParticles(ParticleTypes.END_ROD, at.x, at.y, at.z, 2, r, r * 0.9, r, 0.01);
			level.sendParticles(ParticleTypes.GLOW, at.x, at.y, at.z, 2, r * 0.8, r * 0.8, r * 0.8, 0.02);
		});
		f.scene.start();
		return f;
	}

	public void setItem(ItemStack stack) {
		this.stack = stack;
		element.setItem(stack);
		scene.touch();
	}

	/** Outline glow, a pop in size and a column of light, for the moment something completes. */
	public void flash(int colour) {
		Displays.glow(element, colour);
		pop = 1.7f;
		scene.tween(element, pose(), 2);
		int now = scene.age();
		scene.at(now + 4, () -> {
			pop = 1f;
			scene.tween(element, pose(), 5);
		});
		scene.at(now + 10, () -> element.setGlowing(false));
		Vec3 at = pos.add(0, options.height(), 0);
		Beam.fire(level, at.add(0, -0.4, 0), at.add(0, 7, 0), new Beam.Options(colour, 0.45f, 10, false));
		level.sendParticles(ColorParticleOption.create(ParticleTypes.FLASH, colour), at.x, at.y, at.z, 1, 0, 0, 0, 0);
		Sfx.circle(level, at.add(0, -0.3, 0), 1.6, ParticleTypes.END_ROD, 24);
	}

	/** A wide shell of copies of the item flying outward, with sparkles and a chime. */
	public void burst() {
		Vec3 at = pos.add(0, options.height(), 0);
		Burst.sphere(level, at, 2.4, stack, new Burst.Options(18, 4, 2, 6, 0.55f));
		Sfx.burst(level, at, ParticleTypes.END_ROD, 40, 0.3);
		Sfx.play(level, at, SoundEvents.AMETHYST_BLOCK_CHIME, 1.2f, 1.4f);
		Sfx.play(level, at, SoundEvents.AMETHYST_BLOCK_RESONATE, 1f, 1.1f);
	}

	public void stop() {
		scene.stop();
	}

	public Scene scene() {
		return scene;
	}

	private Xf pose() {
		double t = frame * options.period();
		double y = options.height() + Math.sin(t * 2 * Math.PI / BOB_TICKS) * options.bob();
		float angle = (float) (360.0 * t / options.spinTicks());
		return Xf.at(0, y, 0).rotY(angle).scale(options.scale() * pop);
	}
}
