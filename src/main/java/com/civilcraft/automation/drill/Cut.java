package com.civilcraft.automation.drill;

import org.jspecify.annotations.Nullable;

/** The decision for one cell of the bore, from plain facts about it. */
public final class Cut {
	/** What is known about a cell before the drill touches it. */
	public record Cell(boolean inWorld, boolean loaded, boolean air, boolean liquidHere, boolean liquidBeside, boolean blocked,
		boolean unbreakable, boolean allowed, int tierNeeded) {
	}

	/** Either a stop, or whether there is anything to cut. A cell of air is simply passed. */
	public record Verdict(@Nullable Stop stop, boolean cut) {
		static final Verdict SKIP = new Verdict(null, false);
		static final Verdict CUT = new Verdict(null, true);

		static Verdict stop(Stop stop) {
			return new Verdict(stop, false);
		}
	}

	private Cut() {
	}

	/** Checks run from the surest to the least: the edge of the world, loading, water, then what is in the cell and who may break it. */
	public static Verdict judge(Cell cell, DrillMark mark) {
		if (!cell.inWorld()) {
			return Verdict.stop(Stop.VOID);
		}
		if (!cell.loaded()) {
			return Verdict.stop(Stop.UNLOADED);
		}
		if (cell.liquidHere()) {
			return Verdict.stop(Stop.LIQUID);
		}
		if (cell.air()) {
			return Verdict.SKIP;
		}
		if (cell.liquidBeside()) {
			return Verdict.stop(Stop.LIQUID);
		}
		if (cell.blocked()) {
			return Verdict.stop(Stop.BLOCKED);
		}
		if (cell.unbreakable()) {
			return Verdict.stop(Stop.UNBREAKABLE);
		}
		if (!cell.allowed()) {
			return Verdict.stop(Stop.PROTECTED);
		}
		if (!mark.canCut(cell.tierNeeded())) {
			return Verdict.stop(Stop.TOO_HARD);
		}
		return Verdict.CUT;
	}
}
