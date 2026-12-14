package com.civilcraft.world.structure;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import org.jspecify.annotations.Nullable;

/** Which structure may appear where, and what players call it. A spec file that is not listed here is never placed. */
public final class Sites {
	/** Blocks from the Capitol where Ring I starts. */
	public static final int RING_I = 400;
	/** Blocks from the Capitol where Ring II starts. */
	public static final int RING_II = 1500;

	/**
	 * One kind of site. {@code overworldFrom} is the least distance from the Capitol in the overworld, or -1 when it never
	 * stands there. {@code copies} says whether an open copy world may have it.
	 */
	public record Site(String id, String name, int overworldFrom, boolean copies) {
	}

	private static final Map<String, Site> ALL = new LinkedHashMap<>();

	static {
		add("fallen_ring_segment", "Fallen Ring Segment", RING_I, false);
		add("closure_post", "Closure Post", RING_I, false);
		add("survey_station", "Survey Station", RING_I, false);
		add("containment_annex", "Containment Annex", RING_I, false);
		add("rebuild_floor", "Rebuild Floor", RING_I, false);
		add("last_position", "Last Position", RING_II, true);
		add("inland_lighthouse", "Inland Lighthouse", RING_II, true);
		add("bridge_over_nothing", "Bridge Over Nothing", RING_II, true);
		add("standing_well", "Standing Well", RING_II, true);
		add("doubled_barn", "Doubled Barn", RING_II, true);
		add("stair_to_nowhere", "Stair to Nowhere", RING_II, true);
		add("worn_patch", "Worn Patch", -1, true);
	}

	private Sites() {
	}

	private static void add(String id, String name, int overworldFrom, boolean copies) {
		ALL.put(id, new Site(id, name, overworldFrom, copies));
	}

	public static List<Site> all() {
		return List.copyOf(ALL.values());
	}

	public static @Nullable Site get(String id) {
		return ALL.get(id);
	}

	/** The folk name for players, or the id if the spec is not a known site. */
	public static String name(String id) {
		Site site = ALL.get(id);
		return site == null ? id : site.name();
	}

	/** The sites that may stand {@code distance} blocks from the Capitol in the overworld, or in a copy world. */
	public static List<Site> allowed(boolean copy, double distance) {
		List<Site> out = new ArrayList<>();
		for (Site site : ALL.values()) {
			if (copy ? site.copies() : site.overworldFrom() >= 0 && distance >= site.overworldFrom()) {
				out.add(site);
			}
		}
		return out;
	}
}
