package com.civilcraft.skills;

import com.civilcraft.stats.StatMap;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.ToDoubleFunction;
import org.jspecify.annotations.Nullable;

/** One player's skill XP, perk choices and the small counters some perks keep. Saved with the profile. */
public final class SkillData {
	public Map<String, Double> xp = new HashMap<>();
	/** "mining:20" to the id of the perk chosen at that milestone. */
	public Map<String, String> perks = new HashMap<>();
	/** Raw items waiting to reach 160 for an auto-compacting perk, by the id of the compacted item. */
	public Map<String, Integer> pockets = new HashMap<>();
	/** Epoch day each potion type was last brewed, for the daily double XP. */
	public Map<String, Long> brewedOn = new HashMap<>();
	/** Epoch day of the last free respec; 0 if never. */
	public long freeRespecDay;
	/** The highest level of each skill that level-up rewards were paid for, so a level lost in a team split and earned again pays nothing twice. */
	public Map<String, Integer> rewarded = new HashMap<>();
	/** The sole active Skill Tree Ability chosen across all skills (pick one only). */
	public @Nullable String chosenAbility;

	private transient int @Nullable [] levels;
	private transient @Nullable List<Perk> chosen;
	private transient @Nullable Set<Perk> chosenSet;
	private transient @Nullable StatMap levelStats;
	/** The XP the player's teammates earned, skill by skill; {@link Skills} sets it whenever the data is fetched. */
	private transient @Nullable ToDoubleFunction<Skill> shared;

	/** XP with the team's added in: what levels are worked out from. */
	public double xp(Skill skill) {
		return own(skill) + (shared == null ? 0 : shared.applyAsDouble(skill));
	}

	/** Only the XP this player earned. */
	public double own(Skill skill) {
		return xp.getOrDefault(skill.id, 0.0);
	}

	void share(@Nullable ToDoubleFunction<Skill> mates) {
		shared = mates;
	}

	/** Drops what was worked out from the XP, after a teammate gained some or the team changed. */
	void forget() {
		levels = null;
		levelStats = null;
		chosen = null;
		chosenSet = null;
	}

	public int level(Skill skill) {
		if (levels == null) {
			levels = new int[Skill.values().length];
			for (Skill each : Skill.values()) {
				levels[each.ordinal()] = SkillMath.levelFor(xp(each));
			}
		}
		return levels[skill.ordinal()];
	}

	public int totalLevels() {
		int total = 0;
		for (Skill skill : Skill.values()) {
			total += level(skill);
		}
		return total;
	}

	/** Adds XP and returns the level before the gain, so the caller can see how many levels it was worth. */
	public int addXp(Skill skill, double amount) {
		int before = level(skill);
		xp.merge(skill.id, amount, Double::sum);
		levels = null;
		levelStats = null;
		return before;
	}

	/** Puts the skill exactly at the start of a level. */
	public void setLevel(Skill skill, int level) {
		xp.put(skill.id, Math.max(0, SkillMath.total(level) - (shared == null ? 0 : shared.applyAsDouble(skill))));
		levels = null;
		levelStats = null;
		// A level taken away takes its perk with it.
		chosen = null;
		chosenSet = null;
	}

	/** What the levels alone give, all skills together. Treat as read-only. */
	public StatMap levelStats() {
		if (levelStats == null) {
			StatMap stats = new StatMap();
			for (Skill skill : Skill.values()) {
				stats.addAll(skill.perLevel.copy().scale(level(skill)));
			}
			levelStats = stats;
		}
		return levelStats;
	}

	public boolean has(Perk perk) {
		chosen();
		return chosenSet.contains(perk);
	}

	/** Every perk this player has chosen, in the order of the catalog. */
	public List<Perk> chosen() {
		if (chosen == null) {
			List<Perk> list = new ArrayList<>();
			for (Perk perk : Perk.all()) {
				if (perk.id.equals(perks.get(key(perk.skill, perk.level))) && level(perk.skill) >= perk.level) {
					list.add(perk);
				}
			}
			chosen = list;
			chosenSet = new HashSet<>(list);
		}
		return chosen;
	}

	public @Nullable Perk chosenAt(Skill skill, int level) {
		for (Perk perk : chosen()) {
			if (perk.skill == skill && perk.level == level) {
				return perk;
			}
		}
		return null;
	}

	public boolean canChoose(Perk perk) {
		return level(perk.skill) >= perk.level && !perks.containsKey(key(perk.skill, perk.level));
	}

	/** Picks the perk for its milestone; false if the level is too low or the milestone already has a pick. */
	public boolean choose(Perk perk) {
		if (!canChoose(perk)) {
			return false;
		}
		perks.put(key(perk.skill, perk.level), perk.id);
		chosen = null;
		return true;
	}

	/** Epoch day the current season began; a free respec taken before it is available again. Installed by the season system. */
	public static long seasonStartDay;

	public boolean freeRespecAvailable(long today, int intervalDays) {
		return freeRespecDay == 0 || freeRespecDay < seasonStartDay || today - freeRespecDay >= intervalDays;
	}

	/** The player's sole chosen Skill Tree Ability, or null if none chosen or level no longer reached. */
	public @Nullable SkillAbility chosenAbility() {
		SkillAbility ability = SkillAbility.byId(chosenAbility);
		return ability != null && level(ability.skill) >= ability.unlockLevel ? ability : null;
	}

	/** Whether this Skill Tree Ability can be chosen (only ONE allowed across the entire skill tree). */
	public boolean canChooseAbility(SkillAbility ability) {
		return level(ability.skill) >= ability.unlockLevel && chosenAbility() == null;
	}

	/** Picks the player's sole Skill Tree Ability; false if level is too low or another ability is already picked. */
	public boolean chooseAbility(SkillAbility ability) {
		if (!canChooseAbility(ability)) {
			return false;
		}
		chosenAbility = ability.id;
		return true;
	}

	/** Clears every pick of a skill. A free one starts the waiting time until the next free one. */
	public void respec(Skill skill, boolean free, long today) {
		perks.keySet().removeIf(key -> key.startsWith(skill.id + ":"));
		SkillAbility current = SkillAbility.byId(chosenAbility);
		if (current != null && current.skill == skill) {
			chosenAbility = null;
		}
		chosen = null;
		if (free) {
			freeRespecDay = today;
		}
	}

	/** Resets the caches after the fields were replaced from outside, for example by an admin command. */
	public void invalidate() {
		levels = null;
		chosen = null;
		levelStats = null;
	}

	static String key(Skill skill, int level) {
		return skill.id + ":" + level;
	}
}
