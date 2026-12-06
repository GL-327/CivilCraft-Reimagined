package com.civilcraft.skills;

import com.civilcraft.stats.Stat;
import com.civilcraft.stats.StatMap;
import net.minecraft.server.level.ServerPlayer;

/** The stats skill levels and stat perks add to a player. */
final class SkillStats {
	private SkillStats() {
	}

	static void contribute(ServerPlayer player, StatMap out) {
		SkillData data = Skills.data(player);
		out.addAll(data.levelStats());
		for (Perk perk : data.chosen()) {
			Stat stat = perk.stat();
			if (stat == null) {
				continue;
			}
			double factor = perk.when().factor(player, perk, data.level(perk.skill));
			if (factor != 0) {
				// A percent perk is taken of the total so far, so it counts whatever gear was added before this source ran.
				out.add(stat, perk.percentOfStat() ? out.get(stat) * perk.value() / 100 * factor : perk.value() * factor);
			}
		}
	}
}
