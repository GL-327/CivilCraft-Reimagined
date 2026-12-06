package com.civilcraft.vfx;

import eu.pb4.polymer.virtualentity.api.elements.BlockDisplayElement;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.phys.Vec3;

/**
 * Ground warning marker. A translucent zone shows the footprint, an opaque fill spreads from the origin as the
 * countdown runs out, then the whole shape flashes and {@link #onFire} callbacks run. Damage code should use
 * {@link #contains}, which is the exact footprint the marker was drawn from.
 */
public final class Telegraph {
	private static final Map<ServerLevel, List<Telegraph>> ACTIVE = new HashMap<>();
	private static final int MAX_CELLS = 200;
	private static final double SEARCH_UP = 6;
	private static final double SEARCH_DOWN = 10;

	/** One strip of ground marker, relative to the scene origin; {@code reveal} is the tick its fill appears. */
	private record Cell(double x, double y, double z, float yawDegrees, float length, float width, int reveal) {
		Xf xf(float thickness) {
			return Xf.at(x, y, z).rotY(yawDegrees).scale(length, thickness, width).pivot(0.5f, 0, 0.5f);
		}
	}

	private final ServerLevel level;
	private final Shape shape;
	private final double yMin;
	private final double yMax;
	private final int ticks;
	private final Scene scene;
	private final List<Runnable> fireHooks = new ArrayList<>(2);
	private boolean fired;
	private boolean cancelled;

	private Telegraph(ServerLevel level, Shape shape, double yMin, double yMax, int ticks) {
		this.level = level;
		this.shape = shape;
		this.yMin = yMin - 3;
		this.yMax = yMax + 4;
		this.ticks = Math.max(1, ticks);
		this.scene = Scene.at(level, new Vec3(centreX(shape), (yMin + yMax) / 2, centreZ(shape)));
	}

	public static Telegraph circle(ServerLevel level, Vec3 center, double radius, int ticks, int colour) {
		Telegraph t = new Telegraph(level, new Shape.Circle(center.x, center.z, radius), center.y, center.y, ticks);
		t.build(colour, center, new double[] {1, 0}, radius, 0, radius, Geo.CIRCLE, center.y);
		return t;
	}

	public static Telegraph ring(ServerLevel level, Vec3 center, double innerRadius, double outerRadius, int ticks, int colour) {
		Telegraph t = new Telegraph(level, new Shape.Ring(center.x, center.z, innerRadius, outerRadius), center.y, center.y, ticks);
		t.build(colour, center, new double[] {1, 0}, outerRadius, innerRadius, outerRadius, Geo.RING, center.y);
		return t;
	}

	public static Telegraph line(ServerLevel level, Vec3 from, Vec3 to, double width, int ticks, int colour) {
		Shape.Line line = new Shape.Line(from.x, from.z, to.x, to.z, width);
		Telegraph t = new Telegraph(level, line, Math.min(from.y, to.y), Math.max(from.y, to.y), ticks);
		double len = line.length();
		double[] dir = len < 1e-6 ? new double[] {0, 1} : new double[] {(to.x - from.x) / len, (to.z - from.z) / len};
		t.build(colour, from, dir, width / 2, 0, len, Geo.LINE, to.y);
		return t;
	}

	/** {@code direction} is read horizontally; {@code angleDegrees} is the full opening, at most 180. */
	public static Telegraph cone(ServerLevel level, Vec3 origin, Vec3 direction, double angleDegrees, double length, int ticks, int colour) {
		Shape.Cone cone = Shape.cone(origin.x, origin.z, direction.x, direction.z, angleDegrees, length);
		Telegraph t = new Telegraph(level, cone, origin.y, origin.y, ticks);
		double across = cone.halfAngle() >= Math.PI / 2 - 1e-9 ? length : length * Math.sin(cone.halfAngle());
		t.build(colour, origin, new double[] {cone.dirX(), cone.dirZ()}, across, 0, length, Geo.CONE, origin.y);
		return t;
	}

	/** Telegraphs that have not fired or been cancelled yet. */
	public static List<Telegraph> active(ServerLevel level) {
		List<Telegraph> list = ACTIVE.get(level);
		return list == null ? List.of() : Collections.unmodifiableList(list);
	}

	static void reset() {
		ACTIVE.clear();
	}

	public boolean contains(Vec3 p) {
		return p.y >= yMin && p.y <= yMax && shape.contains(p.x, p.z);
	}

	public int ticksLeft() {
		return fired || cancelled ? 0 : Math.max(0, ticks - scene.age());
	}

	public Shape shape() {
		return shape;
	}

	public Scene scene() {
		return scene;
	}

	public Telegraph onFire(Runnable action) {
		fireHooks.add(action);
		return this;
	}

	public void cancel() {
		cancelled = true;
		scene.stop();
	}

	/** {@code kind} is one of the {@link Geo} shape constants; {@code uMax} is the half width across the axis. */
	private void build(int colour, Vec3 origin, double[] axis, double uMax, double from, double to, int kind, double endY) {
		List<Cell> found = null;
		double spacing = Math.max(1, Math.max(uMax, to) / 8);
		for (int attempt = 0; attempt < 4; attempt++) {
			found = rasterize(origin, axis, uMax, kind, spacing, from, to, endY);
			if (found.size() <= MAX_CELLS) {
				break;
			}
			spacing *= 1.4;
		}
		List<Cell> cells = found;
		cells.sort(Comparator.comparingInt(Cell::reveal));

		scene.budget(SceneVfx.Kind.ESSENTIAL, cells.size() * 2).lifetime(ticks + 8);
		List<BlockDisplayElement> fills = new ArrayList<>(cells.size());
		for (Cell c : cells) {
			Displays.fullBright(scene.add(Displays.block(Displays.glass(colour), c.xf(0.06f))));
			Xf hidden = c.xf(0.1f).scale(0.001f, 0.001f, 0.001f);
			fills.add(Displays.fullBright(scene.add(Displays.block(Displays.concrete(colour), hidden))));
		}

		int[] next = {0};
		scene.every(2, () -> {
			while (next[0] < cells.size() && cells.get(next[0]).reveal() <= scene.age()) {
				scene.tween(fills.get(next[0]), cells.get(next[0]).xf(0.1f), 3);
				next[0]++;
			}
		});
		scene.at(ticks, () -> {
			fired = true;
			unregister();
			for (int i = 0; i < fills.size(); i++) {
				fills.get(i).setBlockState(Displays.concrete(0xFFFFFF));
				scene.tween(fills.get(i), cells.get(i).xf(0.45f), 2);
			}
			for (Runnable hook : fireHooks) {
				try {
					hook.run();
				} catch (RuntimeException e) {
					com.civilcraft.CivilCraft.LOGGER.error("Telegraph hook failed", e);
				}
			}
		});
		scene.at(ticks + 2, () -> {
			for (int i = 0; i < fills.size(); i++) {
				fills.get(i).setBlockState(Displays.concrete(colour));
				scene.tween(fills.get(i), cells.get(i).xf(0.3f), 2);
			}
		});
		scene.at(ticks + 4, () -> {
			for (int i = 0; i < fills.size(); i++) {
				scene.tween(fills.get(i), cells.get(i).xf(0.01f), 3);
			}
		});
		scene.onEnd(this::unregister);
		ACTIVE.computeIfAbsent(level, k -> new ArrayList<>()).add(this);
		scene.start();
	}

	private void unregister() {
		List<Telegraph> list = ACTIVE.get(level);
		if (list != null) {
			list.remove(this);
		}
	}

	/**
	 * Cuts the shape into strips along its own axis. Each strip is clipped analytically per shape so edges are
	 * exact, and long strips are split so every piece hugs the ground under it.
	 */
	private List<Cell> rasterize(Vec3 origin, double[] axis, double uMax, int kind, double spacing, double from, double to, double endY) {
		List<Cell> cells = new ArrayList<>();
		BlockPos.MutableBlockPos scratch = new BlockPos.MutableBlockPos();
		double ax = axis[0], az = axis[1];
		double nx = -az, nz = ax;
		float yaw = (float) Math.toDegrees(Math.atan2(-az, ax));
		int rows = Math.max(1, (int) Math.ceil(2 * uMax / spacing));
		double rowWidth = 2 * uMax / rows;
		double segMax = Math.max(4, spacing * 3);
		double span = Math.max(1e-6, to - from);
		double half = shape instanceof Shape.Cone cone ? cone.halfAngle() : 0;
		for (int r = 0; r < rows; r++) {
			double u = -uMax + (r + 0.5) * rowWidth;
			double[][] ranges = Geo.rowRanges(kind, u, uMax, from, to, half);
			for (double[] range : ranges) {
				int pieces = Geo.pieces(range[0], range[1], segMax);
				double step = (range[1] - range[0]) / pieces;
				for (int p = 0; p < pieces; p++) {
					double t0 = range[0] + p * step;
					double tm = t0 + step / 2;
					double cx = origin.x + ax * t0 + nx * u;
					double cz = origin.z + az * t0 + nz * u;
					double mx = origin.x + ax * tm + nx * u;
					double mz = origin.z + az * tm + nz * u;
					double ex = origin.x + ax * (t0 + step) + nx * u;
					double ez = origin.z + az * (t0 + step) + nz * u;
					double refY = kind == Geo.LINE ? Geo.lerp(origin.y, endY, tm / span) : origin.y;
					double y = Math.max(ground(mx, mz, refY, scratch), Math.max(ground(cx, cz, refY, scratch), ground(ex, ez, refY, scratch)));
					if (Double.isNaN(y)) {
						continue;
					}
					double dist = Math.hypot(mx - origin.x, mz - origin.z);
					double frac = kind == Geo.LINE ? tm / span : kind == Geo.RING ? (dist - from) / (to - from) : dist / to;
					int reveal = ticks < 8 ? 1 : (int) Math.round(2 + Geo.clamp01(frac) * (ticks - 6));
					// Centre of the strip, not its start: the block's pivot is its middle.
					Vec3 base = scene.pos();
					cells.add(new Cell(mx - base.x, y + 0.03 - base.y, mz - base.z, yaw, (float) step, (float) rowWidth, reveal));
				}
			}
		}
		return cells;
	}

	private double ground(double x, double z, double refY, BlockPos.MutableBlockPos scratch) {
		return Terrain.surface(level, x, z, refY, (int) SEARCH_UP, (int) SEARCH_DOWN, scratch);
	}

	private static double centreX(Shape s) {
		return switch (s) {
			case Shape.Circle c -> c.x();
			case Shape.Ring r -> r.x();
			case Shape.Line l -> (l.fromX() + l.toX()) / 2;
			case Shape.Cone c -> c.x();
		};
	}

	private static double centreZ(Shape s) {
		return switch (s) {
			case Shape.Circle c -> c.z();
			case Shape.Ring r -> r.z();
			case Shape.Line l -> (l.fromZ() + l.toZ()) / 2;
			case Shape.Cone c -> c.z();
		};
	}
}
