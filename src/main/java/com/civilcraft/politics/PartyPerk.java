package com.civilcraft.politics;

import com.civilcraft.stats.Stat;
import org.jspecify.annotations.Nullable;

/**
 * What a party gives its members, doubled while one of them is Chair. {@code stat} is a flat stat bonus;
 * {@code percent} is the second effect (a damage or XP percentage, or points off the sales tax).
 */
public enum PartyPerk {
	DIGGERS_GUILD("Diggers' Guild", "+5 Mining Fortune", Stat.MINING_FORTUNE, 5, 0),
	FARMERS_LEAGUE("Farmers' League", "+5 Farming Fortune", Stat.FARMING_FORTUNE, 5, 0),
	WARDENS_LODGE("Wardens' Lodge", "+3% damage to bosses", null, 0, 3),
	MERCHANTS_UNION("Merchants' Union", "Sales tax -0.5 points", null, 0, 0.5),
	PATHFINDERS("Pathfinders", "+5 Speed, member caravans pay +5%", Stat.SPEED, 5, 5),
	LANTERN_SOCIETY("Lantern Society", "+10 Intelligence, +5% Alchemy and Enchanting XP", Stat.INTELLIGENCE, 10, 5),
	IRON_PACT("Iron Pact", "+10 Defense, +5% damage during war siege windows", Stat.DEFENSE, 10, 5);

	public static final long UPKEEP = 20_000;

	public final String label;
	public final String description;
	final @Nullable Stat stat;
	final double statAmount;
	final double percent;

	PartyPerk(String label, String description, @Nullable Stat stat, double statAmount, double percent) {
		this.label = label;
		this.description = description;
		this.stat = stat;
		this.statAmount = statAmount;
		this.percent = percent;
	}
}
