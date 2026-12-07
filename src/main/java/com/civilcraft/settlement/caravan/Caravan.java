package com.civilcraft.settlement.caravan;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.Level;

/** One llama train, saved as is. The llamas themselves only exist while somebody leads the train, see {@link Trains}. */
public final class Caravan {
	/** The destination of a train bound for Morrow at the Capitol market. */
	public static final String FACTOR = "factor";

	public UUID owner;
	public String ownerName;
	/** The settlement the goods came from; its Cartographers raise the payout. */
	public String origin;
	/** {@link #FACTOR} or a settlement id. */
	public String destination;
	public ResourceKey<Level> dimension;
	public double startX;
	public double startZ;
	public int goods;
	/** Llamas still alive, whether or not they are standing in the world right now. */
	public int llamas;
	/** Where the train stands, or waited when its leaders left. */
	public double x;
	public double y;
	public double z;
	public double walked;
	/** Fraction of full health of each llama, kept while the train is not in the world. */
	public List<Double> health = new ArrayList<>();
	/** People outside the origin settlement who agreed to escort. */
	public Set<UUID> escorts = new LinkedHashSet<>();
	public long startedAt;
}
