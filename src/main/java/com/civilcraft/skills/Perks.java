package com.civilcraft.skills;

import com.civilcraft.core.Tasks;
import com.civilcraft.core.config.Config;
import com.civilcraft.core.player.Profiles;
import com.civilcraft.economy.Coins;
import com.civilcraft.economy.Reason;
import com.civilcraft.stats.PlayerStats;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import net.fabricmc.fabric.api.entity.event.v1.ServerPlayerEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.minecraft.server.level.ServerPlayer;

/**
 * Perk choices and the queries other features use to honour them. A feature that has not been built yet reads its
 * perk with {@link #has} or {@link #value}; everything else is applied here in the package.
 */
public final class Perks {
	public enum Pick {
		DONE, LEVEL_TOO_LOW, ALREADY_CHOSEN
	}

	private static final Map<UUID, Map<Perk, Long>> BUFFS = new HashMap<>();
	private static final Map<UUID, Long> LAST_DAMAGED = new HashMap<>();

	private Perks() {
	}

	static void init() {
		CombatPerks.init();
		GatherPerks.init();
		BodyPerks.init();
		PotionPerks.init();
		ServerPlayerEvents.LEAVE.register(player -> {
			BUFFS.remove(player.getUUID());
			LAST_DAMAGED.remove(player.getUUID());
		});
		ServerLifecycleEvents.SERVER_STOPPED.register(server -> {
			BUFFS.clear();
			LAST_DAMAGED.clear();
		});
	}

	public static boolean has(ServerPlayer player, Perk perk) {
		return Skills.data(player).has(perk);
	}

	/** Works for offline players too, for rewards and prices computed while someone is away. */
	public static boolean has(UUID player, Perk perk) {
		return Profiles.of(player).get(Skills.DATA).has(perk);
	}

	/** The perk's number (a percent, a point count or seconds, as its text says) if the player chose it, otherwise 0. */
	public static double value(ServerPlayer player, Perk perk) {
		return has(player, perk) ? perk.value() : 0;
	}

	public static double value(UUID player, Perk perk) {
		return has(player, perk) ? perk.value() : 0;
	}

	public static Pick choose(ServerPlayer player, Perk perk) {
		SkillData data = Skills.data(player);
		if (data.level(perk.skill) < perk.level) {
			return Pick.LEVEL_TOO_LOW;
		}
		if (!data.choose(perk)) {
			return Pick.ALREADY_CHOSEN;
		}
		Profiles.of(player).markDirty();
		PlayerStats.invalidate(player);
		return Pick.DONE;
	}

	/** Coins a respec of this skill costs right now; 0 while the free one is available. */
	public static long respecCost(ServerPlayer player) {
		return Skills.data(player).freeRespecAvailable(today(), Config.get().skillFreeRespecDays) ? 0 : Config.get().skillRespecCost;
	}

	/** Clears the skill's picks for the price of {@link #respecCost}. False if the player cannot pay. */
	public static boolean respec(ServerPlayer player, Skill skill) {
		SkillData data = Skills.data(player);
		long cost = respecCost(player);
		// A trainer's fee is a service bought, so it leaves the economy like any other purchase.
		if (cost > 0 && !Coins.take(player.getUUID(), cost, Reason.SHOP_PURCHASE, "Respec " + skill.displayName)) {
			return false;
		}
		data.respec(skill, cost == 0, today());
		Profiles.of(player).markDirty();
		PlayerStats.invalidate(player);
		return true;
	}

	/** Skill-wide XP bonus in percent from every chosen perk of the skill whose condition holds. */
	static double xpBonus(ServerPlayer player, Skill skill) {
		SkillData data = Skills.data(player);
		double percent = 0;
		for (Perk perk : data.chosen()) {
			When when = perk.xpWhen();
			if (perk.skill == skill && when != null && when.factor(player, perk, data.level(skill)) != 0) {
				percent += perk.value();
			}
		}
		return percent;
	}

	static void startBuff(ServerPlayer player, Perk perk) {
		if (has(player, perk)) {
			BUFFS.computeIfAbsent(player.getUUID(), id -> new HashMap<>()).put(perk, Tasks.tick() + perk.buffSeconds() * 20L);
			PlayerStats.invalidate(player);
		}
	}

	static boolean buffActive(ServerPlayer player, Perk perk) {
		Map<Perk, Long> buffs = BUFFS.get(player.getUUID());
		Long until = buffs == null ? null : buffs.get(perk);
		return until != null && until > Tasks.tick();
	}

	static void damaged(ServerPlayer player) {
		LAST_DAMAGED.put(player.getUUID(), Tasks.tick());
	}

	/** The tick the player last took damage; a player who has not been hurt this session counts as rested. */
	static long lastDamaged(ServerPlayer player) {
		return LAST_DAMAGED.getOrDefault(player.getUUID(), Long.MIN_VALUE / 2);
	}

	static long today() {
		return LocalDate.now(ZoneOffset.UTC).toEpochDay();
	}
}
