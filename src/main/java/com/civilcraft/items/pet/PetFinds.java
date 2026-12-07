package com.civilcraft.items.pet;

import com.civilcraft.gather.Gathering;
import com.civilcraft.mobs.Danger;
import com.civilcraft.skills.XpTable;
import com.civilcraft.stats.PlayerStats;
import com.civilcraft.stats.Stat;
import java.util.function.BooleanSupplier;
import net.fabricmc.fabric.api.tag.convention.v2.ConventionalBlockTags;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.BlockTags;

/** The three pets that turn up while gathering: a very rare roll on each log, ore and ripe crop. */
public final class PetFinds {
	private static final int OWL_ODDS = 20_000;
	private static final int MOLE_ODDS = 40_000;
	private static final int BEE_ODDS = 60_000;
	// Ores near spawn are picked clean by everyone; the mole lives further out.
	private static final int MOLE_MIN_RING = 2;

	private static BooleanSupplier beeSeason = () -> false;

	private PetFinds() {
	}

	static void init() {
		Gathering.HARVEST.register(PetFinds::harvest);
	}

	/** The bee only swarms in one season; the season code says when. */
	public static void setBeeSeason(BooleanSupplier season) {
		beeSeason = season;
	}

	private static void harvest(Gathering.Harvest harvest) {
		ServerPlayer player = harvest.player();
		if (!(player.level() instanceof ServerLevel level)) {
			return;
		}
		switch (harvest.kind()) {
			case FORAGING -> {
				if (harvest.state().is(BlockTags.LOGS)) {
					roll(player, "pet_barkwise_owl", OWL_ODDS, 0);
				}
			}
			case MINING -> {
				if (harvest.state().is(ConventionalBlockTags.ORES) && Danger.ring(Danger.distance(level, harvest.pos())).index() >= MOLE_MIN_RING) {
					roll(player, "pet_burrow_mole", MOLE_ODDS, PlayerStats.get(player, Stat.MAGIC_FIND));
				}
			}
			case FARMING -> {
				// Only ripe crops give Farming XP, which keeps replanted seedlings out of the roll.
				if (beeSeason.getAsBoolean() && XpTable.harvest(harvest.kind(), harvest.state()) > 0) {
					roll(player, "pet_hivekeeper_bee", BEE_ODDS, 0);
				}
			}
		}
	}

	private static void roll(ServerPlayer player, String pet, int odds, double magicFind) {
		if (player.getRandom().nextDouble() < chance(odds, magicFind)) {
			Pets.give(player, pet);
		}
	}

	static double chance(int odds, double magicFind) {
		return (1 + magicFind / 100) / odds;
	}
}
