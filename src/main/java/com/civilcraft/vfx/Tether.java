package com.civilcraft.vfx;

import eu.pb4.polymer.virtualentity.api.elements.BlockDisplayElement;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.Direction;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.phys.Vec3;

/** A chain or cord of segments between two moving entities, until stopped. */
public final class Tether {
	/** {@code segment} must be a block that looks right stretched along Z; {@code sag} is the droop in blocks at the middle. */
	public record Options(BlockState segment, float thickness, double sag, int updateTicks) {
		public static final Options CHAIN = new Options(
			Blocks.IRON_CHAIN.defaultBlockState().setValue(BlockStateProperties.AXIS, Direction.Axis.Z), 1f, 0.5, 3);

		public static Options cord(int rgb) {
			return new Options(Displays.concrete(rgb), 0.07f, 0.35, 3);
		}
	}

	private static final double SEGMENT = 0.9;
	private static final int MAX_SEGMENTS = 24;
	private static final double REANCHOR = 40;

	private final Entity a;
	private final Entity b;
	private final Options options;
	private Scene scene;
	private final List<BlockDisplayElement> segments = new ArrayList<>();
	private Vec3 anchor;
	private Vec3 lastA = Vec3.ZERO;
	private Vec3 lastB = Vec3.ZERO;
	private boolean stopped;

	private Tether(Entity a, Entity b, Options options) {
		this.a = a;
		this.b = b;
		this.options = options;
	}

	public static Tether link(Entity a, Entity b, Options options) {
		Tether t = new Tether(a, b, options);
		t.rebuild();
		return t;
	}

	public void stop() {
		stopped = true;
		scene.stop();
	}

	public Scene scene() {
		return scene;
	}

	private static Vec3 hold(Entity e) {
		return e.position().add(0, e.getBbHeight() * 0.6, 0);
	}

	/**
	 * Segments are pinned where they spawned and move only by transformation, so a walking owner costs no
	 * follow packets; once either end is far from that spawn point the whole cord is rebuilt around the owner.
	 */
	private void rebuild() {
		if (scene != null) {
			scene.stop();
		}
		segments.clear();
		anchor = a.position();
		Vec3 pa = hold(a);
		Vec3 pb = hold(b);
		int count = Math.max(3, Math.min(MAX_SEGMENTS, (int) Math.ceil(pa.distanceTo(pb) / SEGMENT)));
		scene = Scene.on(a).budget(SceneVfx.Kind.COSMETIC, count);
		for (int i = 0; i < count; i++) {
			BlockDisplayElement e = Displays.block(options.segment(), segmentPose(pa, pb, i, count));
			e.setOverridePos(anchor);
			e.setSendPositionUpdates(false);
			segments.add(scene.add(Displays.fullBright(e)));
		}
		lastA = pa;
		lastB = pb;
		scene.every(options.updateTicks(), this::update);
		scene.start();
	}

	private void update() {
		if (stopped) {
			return;
		}
		if (a.isRemoved() || b.isRemoved() || a.level() != b.level()) {
			stop();
			return;
		}
		Vec3 pa = hold(a);
		Vec3 pb = hold(b);
		if (pa.distanceToSqr(anchor) > REANCHOR * REANCHOR || pb.distanceToSqr(anchor) > REANCHOR * REANCHOR) {
			rebuild();
			return;
		}
		if (pa.distanceToSqr(lastA) < 0.0016 && pb.distanceToSqr(lastB) < 0.0016) {
			return;
		}
		lastA = pa;
		lastB = pb;
		int n = segments.size();
		for (int i = 0; i < n; i++) {
			scene.tween(segments.get(i), segmentPose(pa, pb, i, n), options.updateTicks() + 1);
		}
	}

	private Vec3 point(Vec3 pa, Vec3 pb, int i, int n) {
		double t = (double) i / n;
		return pa.lerp(pb, t).subtract(0, options.sag() * 4 * t * (1 - t), 0);
	}

	private Xf segmentPose(Vec3 pa, Vec3 pb, int i, int n) {
		Vec3 p0 = point(pa, pb, i, n);
		Vec3 d = point(pa, pb, i + 1, n).subtract(p0);
		float th = options.thickness();
		return Xf.at(p0.subtract(anchor)).aim(d.x, d.y, d.z).scale(th, th, (float) d.length() * 1.04f).pivot(0.5f, 0.5f, 0);
	}
}
