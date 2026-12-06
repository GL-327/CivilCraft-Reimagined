package com.civilcraft.settlement;

import com.civilcraft.settlement.scan.Cells;
import com.civilcraft.settlement.scan.Spot;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;

/** Who lives in a settlement and what they make. Plain logic: the scan finds the beds and workstations, this pairs them. */
public final class Citizens {
	/** How far a citizen will walk from bed to workstation, in blocks. */
	public static final double REACH = 24;
	/** Trade Goods pile up for this many days at most. */
	public static final int STORE_DAYS = 7;

	private static final List<String> NAMES = List.of(
		"Ada", "Bram", "Cora", "Dunstan", "Edda", "Fenn", "Gwen", "Hale", "Isolde", "Jory", "Kestrel", "Lark", "Maren", "Nils",
		"Orla", "Pike", "Quill", "Rowan", "Sable", "Tamsin", "Ulf", "Vera", "Wren", "Yarrow", "Zeke", "Alder", "Briar", "Cai",
		"Dara", "Elm", "Flint", "Greta", "Hob", "Iris", "Jasper", "Kit", "Linnea", "Moss", "Nell", "Oswin");

	private Citizens() {
	}

	/**
	 * Keeps citizens whose bed still stands, gives them a new workstation if theirs is gone, and moves in new ones for
	 * beds that have none, up to {@code cap}. A citizen needs both a bed and a workstation within reach of it.
	 */
	public static List<Citizen> pair(List<Citizen> existing, List<Spot> homes, List<Spot> sites, int cap, Random random) {
		Set<Long> beds = homes.stream().map(Spot::pos).collect(Collectors.toSet());
		Map<Long, Spot> siteAt = sites.stream().filter(site -> Job.at(site.block()) != null)
			.collect(Collectors.toMap(Spot::pos, site -> site, (a, b) -> a));
		Set<Long> workTaken = new HashSet<>();
		Set<Long> bedTaken = new HashSet<>();
		List<Citizen> kept = new ArrayList<>();

		for (Citizen citizen : existing) {
			Spot site = siteAt.get(citizen.work);
			if (beds.contains(citizen.home) && site != null && Job.at(site.block()) == citizen.job && workTaken.add(site.pos())) {
				kept.add(citizen);
				bedTaken.add(citizen.home);
			}
		}
		for (Citizen citizen : existing) {
			if (kept.contains(citizen) || !beds.contains(citizen.home) || !bedTaken.add(citizen.home)) {
				continue;
			}
			Spot site = nearestFree(citizen.home, siteAt.values(), workTaken);
			if (site != null) {
				citizen.work = site.pos();
				citizen.job = Job.at(site.block());
				workTaken.add(site.pos());
				kept.add(citizen);
			} else {
				bedTaken.remove(citizen.home);
			}
		}
		List<Citizen> paired = new ArrayList<>(kept.size() > cap ? kept.subList(0, cap) : kept);
		for (Spot home : homes) {
			if (paired.size() >= cap) {
				break;
			}
			if (bedTaken.contains(home.pos())) {
				continue;
			}
			Spot site = nearestFree(home.pos(), siteAt.values(), workTaken);
			if (site != null) {
				workTaken.add(site.pos());
				paired.add(moveIn(home.pos(), site, random));
			}
		}
		return paired;
	}

	/** Trade Goods one day's work brings in: every citizen, with the Weavers' bonus. */
	public static double dailyOutput(int tier, int citizens, int weaverPercent) {
		return citizens * Tiers.goodsPerCitizen(tier) * (1 + weaverPercent / 100.0);
	}

	/** The stockpile after one more day of work; it never grows past a week's worth, and is never cut down to it. */
	public static double produce(double stock, int tier, int citizens, int weaverPercent) {
		double day = dailyOutput(tier, citizens, weaverPercent);
		return Math.max(stock, Math.min(STORE_DAYS * day, stock + day));
	}

	public static long count(List<Citizen> citizens, Job job) {
		return citizens.stream().filter(citizen -> citizen.job == job).count();
	}

	private static Citizen moveIn(long home, Spot site, Random random) {
		Citizen citizen = new Citizen();
		citizen.id = new UUID(random.nextLong(), random.nextLong());
		citizen.name = NAMES.get(random.nextInt(NAMES.size()));
		citizen.home = home;
		citizen.work = site.pos();
		citizen.job = Job.at(site.block());
		return citizen;
	}

	private static Spot nearestFree(long home, Iterable<Spot> sites, Set<Long> taken) {
		Spot best = null;
		double bestDistance = Double.MAX_VALUE;
		for (Spot site : sites) {
			if (taken.contains(site.pos())) {
				continue;
			}
			double dx = Cells.x(site.pos()) - Cells.x(home);
			double dy = Cells.y(site.pos()) - Cells.y(home);
			double dz = Cells.z(site.pos()) - Cells.z(home);
			double distance = dx * dx + dy * dy + dz * dz;
			if (distance <= REACH * REACH && (distance < bestDistance || distance == bestDistance && site.pos() < best.pos())) {
				best = site;
				bestDistance = distance;
			}
		}
		return best;
	}
}
