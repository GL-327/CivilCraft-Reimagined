package com.civilcraft.automation.drill;

import org.jspecify.annotations.Nullable;

/**
 * The extraction rigs MFLUX's contractors left behind. They burn the same fuel and take the same nodes; they differ in the shape
 * they cut and in their beam.
 * <ul>
 * <li>The Laser Drill bores a straight tunnel the way it faces and takes the ore in the tunnel's walls as well. It is the
 * contractors' best and it cuts twice as fast as anything else on the same beam, with Fortune I built in.</li>
 * <li>The Laser Quarrier opens a square pit in front of it, one layer at a time, straight down.</li>
 * <li>The Seam Siphon cuts nothing but ore. It reads a cube of rock around it and draws every ore out, leaving plain rock in
 * its place, so the ground stays whole. It works slower than the others.</li>
 * <li>The Scrap Drill and Scrap Quarrier are what the crews built from spare parts before they were issued HPEBMs: a small
 * emitter is soldered in, so they need no beam, and they are slow, short and narrow and stop at hard rock.</li>
 * </ul>
 */
public enum Rig {
	TUNNEL("laser_drill", "Laser Drill", Shape.TUNNEL, 2.0, 1, Nodes.SLOTS, null),
	PIT("laser_quarrier", "Laser Quarrier", Shape.PIT, 1.0, 0, Nodes.SLOTS, null),
	SEAM("seam_siphon", "Seam Siphon", Shape.SEAM, 0.6, 0, Nodes.SLOTS, null),
	SCRAP_DRILL("scrap_drill", "Scrap Drill", Shape.TUNNEL, 1.0, 0, 1, new DrillMark("scrap_drill", 0, 3, 16, 1, 2, 1, 600)),
	SCRAP_QUARRIER("scrap_quarrier", "Scrap Quarrier", Shape.PIT, 1.0, 0, 1, new DrillMark("scrap_quarrier", 0, 3, 10, 1, 1, 1, 600));

	/** How a rig's cells sit in the world. */
	public enum Shape {
		TUNNEL, PIT, SEAM
	}

	public final String item;
	public final String title;
	public final Shape shape;
	public final double rateFactor;
	/** Fortune levels the rig gives on its own, added to a Fortune node. */
	public final int innateFortune;
	public final int nodeSlots;
	/** The emitter soldered into a scrap rig, or null when the rig needs an HPEBM. */
	public final @Nullable DrillMark builtIn;

	Rig(String item, String title, Shape shape, double rateFactor, int innateFortune, int nodeSlots, @Nullable DrillMark builtIn) {
		this.item = item;
		this.title = title;
		this.shape = shape;
		this.rateFactor = rateFactor;
		this.innateFortune = innateFortune;
		this.nodeSlots = nodeSlots;
		this.builtIn = builtIn;
	}

	public static Rig of(@Nullable String name) {
		for (Rig rig : values()) {
			if (rig.name().equals(name)) {
				return rig;
			}
		}
		return TUNNEL;
	}

	public static @Nullable Rig byItem(@Nullable String item) {
		for (Rig rig : values()) {
			if (rig.item.equals(item)) {
				return rig;
			}
		}
		return null;
	}

	/** The beam the rig runs on: its own for a scrap rig, else the HPEBM in the mount, or null. */
	public @Nullable DrillMark mark(@Nullable String beamId) {
		return builtIn != null ? builtIn : DrillMark.of(beamId);
	}

	public boolean takesBeam() {
		return builtIn == null;
	}

	/** The shape this rig cuts with this beam and these nodes. */
	public Bore bore(DrillMark mark, Nodes.Effect fx) {
		int grow = 2 * fx.breadth();
		return switch (shape) {
			case TUNNEL -> new Bore(mark.width() + grow, mark.height() + grow, scaled(mark.reach(), fx));
			case PIT -> {
				int side = mark.width() + 2 + grow;
				yield new Bore(side, side, scaled(mark.reach(), fx));
			}
			case SEAM -> {
				int side = 2 * radius(mark, fx) + 1;
				yield new Bore(side, side, side);
			}
		};
	}

	/** How far the Siphon reads round itself. */
	public static int radius(DrillMark mark, Nodes.Effect fx) {
		return Math.min(40, (int) Math.round((4 + mark.mark() * 3) * fx.rangeFactor()) + fx.breadth());
	}

	private static int scaled(int reach, Nodes.Effect fx) {
		return (int) Math.round(reach * fx.rangeFactor());
	}

	/** Where a cell of the bore is, for a rig at ({@code ox}, {@code oy}, {@code oz}) facing ({@code fx}, {@code fz}). */
	public int[] place(int fx, int fz, int ox, int oy, int oz, Bore bore, Bore.Offset cell) {
		return switch (shape) {
			case TUNNEL -> Bore.place(fx, fz, ox, oy, oz, cell);
			// Depth runs down, layer by layer; the square starts one block in front of the rig.
			case PIT -> Bore.place(fx, fz, ox, oy, oz, new Bore.Offset(1 + cell.up(), cell.across(), 1 - cell.depth()));
			case SEAM -> {
				int r = bore.reach() / 2;
				yield Bore.place(fx, fz, ox, oy, oz, new Bore.Offset(cell.depth() - 1 - r, cell.across(), cell.up() - r));
			}
		};
	}

	/** Whether ore in the walls round each slice is taken too. The Siphon already reads every block. */
	public boolean takesWalls() {
		return shape != Shape.SEAM;
	}

	/** Whether only ore is cut, and anything else is passed over instead of stopping the rig. */
	public boolean oreOnly() {
		return shape == Shape.SEAM;
	}
}
