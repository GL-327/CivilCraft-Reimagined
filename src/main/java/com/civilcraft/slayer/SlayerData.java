package com.civilcraft.slayer;

import com.civilcraft.core.player.ProfileKey;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import org.jspecify.annotations.Nullable;

/** Everything about bounties that is saved per player. The key keeps its old name so saves still load. */
public final class SlayerData {
	public static final ProfileKey<SlayerData> KEY = ProfileKey.of("slayers", SlayerData.class, SlayerData::new);

	/** Cumulative bounty XP by family id. */
	public Map<String, Long> xp = new HashMap<>();
	public @Nullable Quest quest;
	/** Closed contracts whose pay has not been collected from the board yet. */
	public List<Payout> unclaimed = new ArrayList<>();

	long xp(String family) {
		return xp.getOrDefault(family, 0L);
	}

	/** The pay for one closed contract, held until the player collects it. */
	public static final class Payout {
		public String family;
		public int tier;
		public long xp;
		public long coins;

		Payout() {
		}

		Payout(String family, int tier, long xp, long coins) {
			this.family = family;
			this.tier = tier;
			this.xp = xp;
			this.coins = coins;
		}
	}
}
