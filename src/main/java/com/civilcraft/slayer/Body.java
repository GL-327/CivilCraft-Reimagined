package com.civilcraft.slayer;

import com.civilcraft.vfx.Displays;
import com.civilcraft.vfx.Scene;
import com.civilcraft.vfx.SceneVfx;
import com.civilcraft.vfx.Xf;
import eu.pb4.polymer.virtualentity.api.elements.DisplayElement;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Display geometry worn by a boss: a shield, an egg sac, a crown. Parts are placed in the boss's own frame (right, up,
 * forward, in blocks) and turned with its body, so they ride on it without collision.
 */
public final class Body {
	private static final int PERIOD = 2;
	private static final float TURN_THRESHOLD = 3;

	private record Part(DisplayElement element, double right, double up, double forward, float width, float height, float depth, float spin) {
	}

	private final Mob boss;
	private final Scene scene;
	private final List<Part> parts = new ArrayList<>();
	private float lastYaw = Float.NaN;

	private Body(Mob boss) {
		this.boss = boss;
		this.scene = Scene.on(boss).budget(SceneVfx.Kind.ESSENTIAL, 12);
	}

	public static Body on(Mob boss) {
		return new Body(boss);
	}

	/** A block box centred {@code right}, {@code up}, {@code forward} blocks from the boss's feet. */
	public Body block(BlockState state, double right, double up, double forward, float width, float height, float depth) {
		return block(state, right, up, forward, width, height, depth, 0);
	}

	public Body block(BlockState state, double right, double up, double forward, float width, float height, float depth, float spin) {
		DisplayElement element = Displays.block(state, Xf.identity().scale(0.01f));
		parts.add(new Part(scene.add(element), right, up, forward, width, height, depth, spin));
		return this;
	}

	public void start() {
		place(boss.yBodyRot, 0);
		scene.every(PERIOD, () -> {
			if (Math.abs(Mth.wrapDegrees(boss.yBodyRot - lastYaw)) > TURN_THRESHOLD) {
				place(boss.yBodyRot, PERIOD);
			}
		});
		scene.start();
	}

	public void stop() {
		scene.stop();
	}

	private void place(float yaw, int ticks) {
		lastYaw = yaw;
		double angle = Math.toRadians(yaw);
		double sin = Math.sin(angle), cos = Math.cos(angle);
		for (Part p : parts) {
			// The entity's forward is (-sin, cos) on the ground and its right is (-cos, -sin).
			double x = p.right() * -cos + p.forward() * -sin;
			double z = p.right() * -sin + p.forward() * cos;
			Xf xf = Xf.at(x, p.up(), z).rotY(-yaw + p.spin()).scale(p.width(), p.height(), p.depth()).centered();
			if (ticks > 0) {
				scene.tween(p.element(), xf, ticks);
			} else {
				p.element().setTransformation(xf.build());
			}
		}
	}
}
