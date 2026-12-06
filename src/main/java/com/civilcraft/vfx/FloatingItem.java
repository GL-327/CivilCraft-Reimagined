package com.civilcraft.vfx;

import eu.pb4.polymer.virtualentity.api.elements.ItemDisplayElement;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;

/** An item that hovers, bobs and spins above a station. */
public final class FloatingItem {
	/** {@code spinTicks} is one full turn; keyframes go out every {@code period} ticks, which is all the traffic an idle one costs. */
	public record Options(double height, double bob, float scale, int spinTicks, int period) {
		public static final Options DEFAULT = new Options(0.6, 0.1, 0.7f, 120, 10);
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
		});
		f.scene.start();
		return f;
	}

	public void setItem(ItemStack stack) {
		this.stack = stack;
		element.setItem(stack);
		scene.touch();
	}

	/** Brief outline glow and a pop in size, for the moment something completes. */
	public void flash(int colour) {
		Displays.glow(element, colour);
		pop = 1.5f;
		scene.tween(element, pose(), 2);
		int now = scene.age();
		scene.at(now + 3, () -> {
			pop = 1f;
			scene.tween(element, pose(), 4);
		});
		scene.at(now + 8, () -> element.setGlowing(false));
	}

	/** A small shell of copies of the item flying outward, with sparkles and a chime. */
	public void burst() {
		Vec3 at = pos.add(0, options.height(), 0);
		Burst.sphere(level, at, 1.1, stack, new Burst.Options(14, 4, 1, 5, 0.22f));
		Sfx.burst(level, at, ParticleTypes.END_ROD, 16, 0.12);
		Sfx.play(level, at, SoundEvents.AMETHYST_BLOCK_CHIME, 1f, 1.4f);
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
