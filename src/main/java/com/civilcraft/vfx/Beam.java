package com.civilcraft.vfx;

import eu.pb4.polymer.virtualentity.api.elements.BlockDisplayElement;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.phys.Vec3;

/** A white-hot filament inside a coloured core, wrapped in a translucent halo. */
public final class Beam {
	/** {@code thickness} is the core width in blocks; {@code ticks} is the lifetime of a one-shot beam. */
	public record Options(int colour, float thickness, int ticks, boolean particles) {
		public static final Options DEFAULT = new Options(0xFF5533, 0.35f, 10, true);

		public Options withColour(int c) {
			return new Options(c, thickness, ticks, particles);
		}
	}

	private static final int AIM_TICKS = 3;
	private static final float HALO = 2.8f;
	private static final float HOT = 0.45f;

	private final Scene scene;
	private final Vec3 anchor;
	private final BlockDisplayElement core;
	private final BlockDisplayElement halo;
	private final BlockDisplayElement hot;
	private final float thickness;
	private Vec3 from;
	private Vec3 to;

	private Beam(ServerLevel level, Vec3 from, Vec3 to, Options o, float thin) {
		this.anchor = from;
		this.from = from;
		this.to = to;
		this.thickness = o.thickness();
		this.scene = Scene.at(level, from).budget(SceneVfx.Kind.COSMETIC, 3);
		this.core = scene.add(Displays.fullBright(Displays.block(Displays.concrete(o.colour()), pose(from, to, thin))));
		this.halo = scene.add(Displays.fullBright(Displays.block(Displays.glass(o.colour()), pose(from, to, thin * HALO))));
		this.hot = scene.add(Displays.fullBright(Displays.block(Displays.concrete(0xFFFFFF), pose(from, to, thin * HOT))));
	}

	/** One-shot beam: thin at first, flares, then fades. */
	public static Beam fire(ServerLevel level, Vec3 from, Vec3 to, Options options) {
		Beam b = new Beam(level, from, to, options, 0.04f);
		float viewRange = Math.max(4f, (float) Math.ceil(from.distanceTo(to) / 16.0) + 4f);
		b.core.setViewRange(viewRange);
		b.halo.setViewRange(viewRange);
		b.hot.setViewRange(viewRange);
		int ticks = Math.max(6, options.ticks());
		b.scene.at(1, () -> b.size(options.thickness() * 1.6f, 2));
		b.scene.at(3, () -> b.size(options.thickness(), 2));
		b.scene.at(ticks - 3, () -> b.size(0.02f, 3));
		b.scene.lifetime(ticks);
		if (options.particles() && !b.scene.isSkipped()) {
			b.scene.at(1, () -> {
				Sfx.line(level, from, to, ParticleTypes.END_ROD, 1.2);
				Sfx.burst(level, from, ParticleTypes.END_ROD, 6, 0.12);
				Sfx.burst(level, to, ParticleTypes.END_ROD, 10, 0.2);
			});
		}
		Sfx.play(level, from, SoundEvents.BEACON_ACTIVATE, 0.6f, 1.6f);
		Sfx.play(level, from, SoundEvents.FIREWORK_ROCKET_BLAST, 0.5f, 0.8f);
		b.scene.start();
		return b;
	}

	/** Open-ended beam for channels; re-aim it with {@link #aim} and end it with {@link #stop}. */
	public static Beam sustain(ServerLevel level, Vec3 from, Vec3 to, Options options) {
		Beam b = new Beam(level, from, to, options, 0.04f);
		b.core.setViewRange(16f);
		b.halo.setViewRange(16f);
		b.hot.setViewRange(16f);
		b.scene.at(1, () -> b.size(options.thickness(), 2));
		if (options.particles()) {
			b.scene.every(6, () -> Sfx.line(level, b.from, b.to, ParticleTypes.END_ROD, Math.max(2.5, b.from.distanceTo(b.to) / 36.0)));
		}
		b.scene.start();
		return b;
	}

	/** Tall event beacon that pulses until {@code ticks} are up. */
	public static Beam sky(ServerLevel level, Vec3 pos, int ticks, int colour) {
		Vec3 top = pos.add(0, 320, 0);
		Options o = new Options(colour, 1.4f, ticks, false);
		Beam b = new Beam(level, pos, top, o, 0.1f);
		b.core.setViewRange(32);
		b.halo.setViewRange(32);
		b.hot.setViewRange(32);
		b.scene.at(1, () -> b.size(o.thickness(), 10));
		boolean[] wide = {false};
		b.scene.every(30, () -> {
			wide[0] = !wide[0];
			b.size(o.thickness() * (wide[0] ? 1.25f : 1f), 30);
		});
		b.scene.every(20, () -> Sfx.circle(level, pos.add(0, 0.2, 0), 2.5, ParticleTypes.END_ROD, 12));
		Sfx.play(level, pos, SoundEvents.BEACON_ACTIVATE, 2f, 0.7f);
		b.scene.lifetime(ticks).start();
		return b;
	}

	/** Moves the beam to the new end points, gliding over a few ticks. */
	public void aim(Vec3 newFrom, Vec3 newTo) {
		if (newFrom.equals(from) && newTo.equals(to)) {
			return;
		}
		from = newFrom;
		to = newTo;
		size(thickness, AIM_TICKS);
	}

	public void stop() {
		size(0.02f, 3);
		scene.at(scene.age() + 3, scene::stop);
		scene.touch();
	}

	public Scene scene() {
		return scene;
	}

	private void size(float width, int ticks) {
		scene.tween(core, pose(from, to, width), ticks);
		scene.tween(halo, pose(from, to, width * HALO), ticks);
		scene.tween(hot, pose(from, to, width * HOT), ticks);
	}

	/** Cube stretched along +Z and aimed at the target; the pivot puts its start face on {@code from}. */
	private Xf pose(Vec3 a, Vec3 b, float width) {
		Vec3 d = b.subtract(a);
		return Xf.at(a.subtract(anchor)).aim(d.x, d.y, d.z).scale(width, width, (float) d.length()).pivot(0.5f, 0.5f, 0);
	}
}
