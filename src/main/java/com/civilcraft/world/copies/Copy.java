package com.civilcraft.world.copies;

import com.civilcraft.mobs.MobType;
import com.civilcraft.world.copies.land.Ground;
import com.civilcraft.world.copies.land.Land;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/**
 * One copy people can go to. Each has a file of its own that says what its ground is, what grows and lives there, what can be
 * dug and made and what waits at its way down. Everything a copy registers is registered once, as the game starts, in
 * {@link #content}; its ground is made later, when the world seed is known.
 */
public abstract class Copy {
	/** A block of rock that holds something. {@code veins} is for each chunk and a fraction is a chance of one more. */
	public record Ore(String id, String name, int minY, int maxY, double veins, int size, int tier) {
		public String rawId() {
			return "raw_" + id;
		}

		public String pureId() {
			return "pure_" + id;
		}

		public String blockId() {
			return id + "_ore";
		}
	}

	/** Something that stands in this copy again and again. {@code weight} is how often it is picked over the others. */
	public record Site(String spec, String name, double weight, int sink, List<String> guards) {
	}

	/** A creature of this copy and how often it is picked. */
	public record Local(MobType type, int weight) {
	}

	/** Its number as it is written: {@code 2}, or {@code 103.5}. */
	public final String number;
	public final String name;
	/** In percent. Below zero the copy has stopped forgetting and started making things up. */
	public final int fidelity;
	/** The colour of its name, its gateway and its boss bar. */
	public final int colour;

	private final List<Ore> ores = new ArrayList<>();
	private final List<Site> sites = new ArrayList<>();
	private final List<Local> locals = new ArrayList<>();
	private @Nullable MobType hunter;
	private int index = -1;

	protected Copy(String number, String name, int fidelity, int colour) {
		this.number = number;
		this.name = name;
		this.fidelity = fidelity;
		this.colour = colour;
	}

	/** Blocks, ores, gear and creatures. Called once, before any world is loaded. */
	protected abstract void content(Kit kit);

	public abstract Land land(long seed, Ground original);

	/** Its biomes in the order {@link Land#biome} counts them. Each is {@code worldgen/biome/copies/<number>/<name>.json}. */
	public abstract List<String> biomes();

	/** The fight that holds its way down, or null where nothing means harm. */
	public abstract @Nullable CopyBoss boss(ServerLevel level, Vec3 centre, int participants);

	/** A folder of biomes that stand in for the original world's, each under the same name, or nothing when the original's own are kept. */
	public String twins() {
		return "";
	}

	/** The structure the boss lives in, or nothing when there is no boss. Its zone {@code boss} is where the fight starts and {@code tunnel} where the way down is. */
	public abstract String bossPlace();

	/** One line for someone who walks in for the first time. */
	public abstract String arrival();

	/** Blocks that ore can form in. */
	public abstract List<String> rock();

	/** Whether the original world's own villages and mines stand here too. */
	public boolean originalStructures() {
		return false;
	}

	/** Whether the original world is read the wrong way round. */
	public boolean mirrored() {
		return false;
	}

	/** How many times faster than the original the copy runs through the original's biomes. */
	public int biomePace() {
		return 1;
	}

	/** Blocks between the middles of two structures, about. */
	public int siteSpacing() {
		return 240;
	}

	/** Whether structures may hang over nothing here and need no ground under them. */
	public boolean floats() {
		return false;
	}

	/** Moves the height a structure would stand at, for a copy whose ground comes in steps. */
	public int level(int y) {
		return y;
	}

	/**
	 * How many times the copy made the boss's place. The copying took the place that holds the way down more than once, with the
	 * same thing to wake in each. One where the place can only stand in one spot.
	 */
	public int bossRooms() {
		return 4;
	}

	/** How deep the boss's place is dug in. */
	public int bossSink() {
		return 0;
	}

	/** Anything the place does to whoever is in it, once a second for each person there. */
	public void breathe(net.minecraft.server.level.ServerPlayer player, ServerLevel level) {
	}

	final void ore(Ore ore) {
		ores.add(ore);
	}

	protected final void site(String spec, String siteName, double weight, String... guards) {
		sites.add(new Site(spec, siteName, weight, 0, List.of(guards)));
	}

	/** A site dug {@code sink} blocks into the ground. */
	protected final void sunk(String spec, String siteName, double weight, int sink, String... guards) {
		sites.add(new Site(spec, siteName, weight, sink, List.of(guards)));
	}

	protected final void local(MobType type, int weight) {
		locals.add(new Local(type, weight));
	}

	/** What comes after somebody who has stayed too long. */
	protected final void hunter(MobType type) {
		hunter = type;
	}

	public final List<Ore> ores() {
		return ores;
	}

	public final List<Site> sites() {
		return sites;
	}

	public final List<Local> locals() {
		return locals;
	}

	public final @Nullable MobType hunter() {
		return hunter;
	}

	/** {@code copy_2} or {@code copy_103_5}: the world's name. */
	public final String path() {
		return "copy_" + number.replace('.', '_');
	}

	private String part = "";

	final void part(String id) {
		part = id;
	}

	/** What its boss leaves. */
	public final String part() {
		return part;
	}

	final void index(int at) {
		index = at;
	}

	/** Where it comes in the order people reach them, from 0. */
	public final int index() {
		return index;
	}

	/**
	 * Every copy there will be, in order. How strong one is goes by its place in this list and not by how many are built yet, so
	 * adding a deep copy changes nothing about the ones above it.
	 */
	private static final List<String> PLANNED = List.of("2", "3", "4", "5", "6", "8", "10", "12", "13", "16", "19", "23", "27", "31", "35", "40", "46", "52", "57", "63", "68", "74",
		"79", "85", "91", "100", "103", "103.5", "104", "112", "118", "124");

	/** 0 at the first copy people reach and 1 at the last. */
	public final double depth() {
		int place = PLANNED.indexOf(number);
		if (place < 0) {
			throw new IllegalStateException("Copy " + number + " is not in the plan");
		}
		return place / (double) (PLANNED.size() - 1);
	}

	/** Whether the plan has anything below this one. */
	public final boolean last() {
		return number.equals(PLANNED.getLast());
	}

	/** The level of what lives here. */
	public final int mobLevel() {
		return (int) Math.round(8 + 72 * Math.pow(depth(), 0.95));
	}

	/** How much stronger what is made here is than gear of the middle of the game. */
	public final double power() {
		return 0.34 * Math.pow(3.3 / 0.34, depth());
	}

	/** The gear tier what is made here asks a skill for. */
	public final int tier() {
		return Math.min(5, 1 + (int) Math.round(4 * depth()));
	}

	public final boolean uncounted() {
		return number.contains(".");
	}

	/** Its colour as text is coloured. */
	public final String tint() {
		return "&#" + String.format("%06X", colour);
	}

	public final String title() {
		return "Copy " + number + ", " + name;
	}

	/** Where people come out, once the world is open. */
	public @Nullable BlockPos arrivalHint() {
		return null;
	}
}
