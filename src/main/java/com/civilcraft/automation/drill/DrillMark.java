package com.civilcraft.automation.drill;

import java.util.LinkedHashMap;
import java.util.Map;
import org.jspecify.annotations.Nullable;

/**
 * What the HPEBM in the mount lets the Laser Drill do. Every number a mark changes is in this table: how fast it cuts, how far it
 * bores, how wide and tall the tunnel is, the hardest ore it can cut and how long the emitter's own charge lasts without fuel.
 *
 * @param rate work done each second; a block costs {@link #work} of it, so stone is 1 and a hard ore is more
 * @param tier the hardest tool tier it can cut: 1 stone, 2 iron, 3 diamond, 4 anything a pickaxe can take
 * @param burstSeconds how long the emitter alone can run before it is spent
 */
public record DrillMark(String beamId, int mark, double rate, int reach, int width, int height, int tier, int burstSeconds) {
	private static final Map<String, DrillMark> MARKS = new LinkedHashMap<>();

	static {
		add(new DrillMark("hpebm_mk1", 1, 16, 32, 3, 3, 1, 180));
		add(new DrillMark("hpebm_mk2", 2, 26, 48, 5, 3, 2, 300));
		add(new DrillMark("hpebm_mk3", 3, 40, 72, 5, 5, 3, 480));
		add(new DrillMark("hpebm_mk4", 4, 64, 110, 7, 5, 3, 720));
		add(new DrillMark("hpebm_mk5", 5, 96, 160, 7, 7, 4, 1200));
		add(new DrillMark("ultra_overclocked_hpebm", 6, 160, 256, 9, 9, 4, 2400));
	}

	private static void add(DrillMark mark) {
		MARKS.put(mark.beamId, mark);
	}

	/** The mark of a beam item, or null for anything that is not an HPEBM. */
	public static @Nullable DrillMark of(@Nullable String itemId) {
		return itemId == null ? null : MARKS.get(itemId);
	}

	public static Iterable<DrillMark> all() {
		return MARKS.values();
	}

	/** Work a block costs to cut, from its hardness: 1 for anything soft, up to 10 for the hardest. */
	public static double work(float hardness) {
		return Math.clamp(hardness / 1.5, 1, 10);
	}

	/** Whether the beam can cut a block that asks for a tool of {@code needed}. */
	public boolean canCut(int needed) {
		return needed <= tier;
	}
}
