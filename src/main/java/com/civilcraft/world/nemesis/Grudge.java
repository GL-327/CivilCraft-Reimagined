package com.civilcraft.world.nemesis;

import java.util.ArrayList;
import java.util.List;

/**
 * One Nemesis, saved in the profile of the player it killed. The mob itself is rebuilt from this each time it hunts:
 * {@code baseHp} and {@code baseDamage} are what the killing mob had, ranks multiply them.
 */
public class Grudge {
	public String id;
	public String name;
	/** Registry id of the body, e.g. {@code minecraft:zombie}. */
	public String entity;
	public String family;
	public int rank = 1;
	public int tier;
	public int level = 1;
	public double baseHp;
	/** Raw HP per hit of the killing mob (before rank and tier damage). */
	public double baseDamage;
	public List<String> traits = new ArrayList<>();
	public long created;
	public long nextHuntAt;
	public int ox;
	public int oz;
}
