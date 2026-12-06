package com.civilcraft.settlement.scan;

import java.util.ArrayList;
import java.util.Collection;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;

/**
 * A settlement's appeal worked out from what its chunks last reported: room scores plus the public bonus.
 * This is where the checks that need the whole settlement live: copies of one room, and furniture shared by two rooms.
 */
public record Appeal(int roomScore, int roads, int farms, int pens, int bell, int light, int masonPercent, int total,
		List<Counted> rooms, List<Spot> homes, List<Spot> sites, Map<String, Integer> rejects, int roomsFound) {
	/** A room that counts, with its score and a note when it was cut down. */
	public record Counted(Room room, int score, String note) {
	}

	public static final int MAX_ROOMS = 60;
	public static final int BASE = 10;
	public static final int PER_TYPE = 2;
	public static final int MAX_TYPES = 12;
	public static final int BED = 8;
	public static final int MAX_BEDS = 2;
	public static final int WORKSTATION = 6;
	public static final int MAX_WORKSTATIONS = 3;
	public static final int CHEST = 2;
	public static final int MAX_CHESTS = 2;
	public static final int MAX_DECOR = 6;
	public static final int ROAD_BLOCKS_PER_POINT = 20;
	public static final int MAX_ROADS = 50;
	public static final int FARM_CROPS_PER_PLOT = 30;
	public static final int PER_PLOT = 5;
	public static final int MAX_FARMS = 50;
	public static final int PER_PEN = 10;
	public static final int MAX_PENS = 30;
	public static final int BELL_SCORE = 10;
	public static final int LIGHT_SCORE = 60;
	/** Rooms of the same shape and palette past this many count half. */
	public static final int FULL_COPIES = 3;
	/** Copies are rooms whose palettes differ by at most this many block types. */
	private static final int COPY_PALETTE_DIFFERENCE = 2;
	private static final String BARREL = "minecraft:barrel";

	public static Appeal compute(Collection<ChunkResult> chunks, Claim claim, int masonPercent) {
		// The same room comes back from every chunk it crosses; the key tells them apart from two similar rooms.
		Map<Long, Room> found = new TreeMap<>();
		Set<Long> pens = new HashSet<>();
		Map<String, Integer> rejects = new TreeMap<>();
		int roads = 0;
		int crops = 0;
		int lit = 0;
		int columns = 0;
		boolean bell = false;
		for (ChunkResult chunk : chunks) {
			chunk.rooms.forEach(room -> found.putIfAbsent(room.key(), room));
			pens.addAll(chunk.pens);
			chunk.rejects.forEach((reason, count) -> rejects.merge(reason, count, Integer::sum));
			roads += chunk.roads;
			crops += chunk.crops;
			lit += chunk.lit;
			columns += chunk.columns;
			bell |= chunk.bell;
		}

		List<Room> inside = found.values().stream().filter(room -> within(room, claim)).toList();
		List<Counted> counted = score(inside);
		int roomScore = counted.stream().mapToInt(Counted::score).sum();

		List<Spot> homes = new ArrayList<>();
		List<Spot> sites = new ArrayList<>();
		for (Counted entry : counted) {
			homes.addAll(entry.room().beds());
			sites.addAll(entry.room().workstations());
			entry.room().containers().stream().filter(spot -> spot.block().equals(BARREL)).forEach(sites::add);
		}
		homes.sort(Comparator.comparingLong(Spot::pos));
		sites.sort(Comparator.comparingLong(Spot::pos));

		int roadScore = Math.min(MAX_ROADS, roads / ROAD_BLOCKS_PER_POINT);
		int farmScore = Math.min(MAX_FARMS, crops / FARM_CROPS_PER_PLOT * PER_PLOT);
		int penScore = Math.min(MAX_PENS, pens.size() * PER_PEN);
		int bellScore = bell ? BELL_SCORE : 0;
		int lightScore = columns == 0 ? 0 : (int) (LIGHT_SCORE * (double) lit / columns);
		int base = roomScore + roadScore + farmScore + penScore + bellScore + lightScore;
		int total = (int) Math.round(base * (1 + masonPercent / 100.0));
		return new Appeal(roomScore, roadScore, farmScore, penScore, bellScore, lightScore, masonPercent, total,
			counted, homes, sites, rejects, found.size());
	}

	/** Every room's score before the cuts for copies and depth, from what it holds. */
	public static int rawScore(Room room, List<Spot> beds, List<Spot> workstations, List<Spot> containers, List<Spot> decor) {
		long kinds = workstations.stream().map(Spot::block).distinct().count();
		return BASE + PER_TYPE * Math.min(MAX_TYPES, room.types())
			+ BED * Math.min(MAX_BEDS, beds.size())
			+ WORKSTATION * (int) Math.min(MAX_WORKSTATIONS, kinds)
			+ CHEST * Math.min(MAX_CHESTS, containers.size())
			+ Math.min(MAX_DECOR, decor.size());
	}

	/** Rooms only count whole inside the claim; one reaching over the edge belongs partly to the neighbour. */
	private static boolean within(Room room, Claim claim) {
		return claim.contains(room.minX() - 1, room.minZ() - 1) && claim.contains(room.minX() - 1, room.maxZ() + 1)
			&& claim.contains(room.maxX() + 1, room.minZ() - 1) && claim.contains(room.maxX() + 1, room.maxZ() + 1);
	}

	private static List<Counted> score(List<Room> rooms) {
		// Furniture goes to the first room (by key) that touches it. Defeats a chest or table in a shared wall paying twice,
		// and a row of rooms all leaning on the same few beds.
		Set<Long> claimed = new HashSet<>();
		Map<String, List<Room>> shapes = new HashMap<>();
		List<Counted> counted = new ArrayList<>();
		for (Room room : rooms) {
			List<Spot> beds = unclaimed(room.beds(), claimed);
			List<Spot> workstations = unclaimed(room.workstations(), claimed);
			List<Spot> containers = unclaimed(room.containers(), claimed);
			List<Spot> decor = unclaimed(room.decor(), claimed);
			double score = rawScore(room, beds, workstations, containers, decor);
			String note = "";
			// Defeats copy and paste: the same room stamped out again and again is one room's worth of work.
			if (copiesBefore(room, shapes) >= FULL_COPIES) {
				score /= 2;
				note = "copy";
			}
			// Defeats cheap rooms in the dark under the ground, where space is free to dig.
			if (room.centreY() < 0) {
				score /= 2;
				note = note.isEmpty() ? "deep" : note + ", deep";
			}
			counted.add(new Counted(new Room(room.key(), room.minX(), room.minY(), room.minZ(), room.maxX(), room.maxY(), room.maxZ(),
				room.volume(), room.centreY(), room.types(), room.palette(), beds, workstations, containers, decor), (int) Math.round(score), note));
		}
		counted.sort(Comparator.comparingInt(Counted::score).reversed().thenComparingLong(entry -> entry.room().key()));
		return counted.size() > MAX_ROOMS ? List.copyOf(counted.subList(0, MAX_ROOMS)) : counted;
	}

	private static List<Spot> unclaimed(List<Spot> spots, Set<Long> claimed) {
		List<Spot> mine = new ArrayList<>();
		for (Spot spot : spots) {
			if (claimed.add(spot.pos())) {
				mine.add(spot);
			}
		}
		return mine;
	}

	/** How many rooms already seen look like this one; the room is remembered for the next. */
	private static int copiesBefore(Room room, Map<String, List<Room>> shapes) {
		List<Room> same = shapes.computeIfAbsent(room.shape(), shape -> new ArrayList<>());
		long copies = same.stream().filter(other -> similar(room.palette(), other.palette())).count();
		same.add(room);
		return (int) copies;
	}

	private static boolean similar(String a, String b) {
		Set<String> left = types(a);
		Set<String> right = types(b);
		Set<String> difference = new HashSet<>(left);
		difference.addAll(right);
		Set<String> common = new HashSet<>(left);
		common.retainAll(right);
		difference.removeAll(common);
		return difference.size() <= COPY_PALETTE_DIFFERENCE;
	}

	private static Set<String> types(String palette) {
		return palette.isEmpty() ? Set.of() : Set.of(palette.split("\\|"));
	}
}
