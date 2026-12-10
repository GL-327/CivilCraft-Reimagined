package com.civilcraft.slayer;

import com.civilcraft.core.Tasks;
import com.civilcraft.core.config.Config;
import com.civilcraft.core.player.Profiles;
import com.civilcraft.core.text.Txt;
import com.civilcraft.drius.Drius;
import com.civilcraft.economy.Coins;
import com.civilcraft.economy.Reason;
import com.civilcraft.mobs.Danger;
import com.civilcraft.mobs.Family;
import com.civilcraft.mobs.Loot;
import com.civilcraft.mobs.MobProfile;
import com.civilcraft.politics.Perk;
import com.civilcraft.politics.Perks;
import com.civilcraft.stats.damage.DamageEvents;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import net.fabricmc.fabric.api.entity.event.v1.ServerPlayerEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.minecraft.server.level.ServerBossEvent;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.BossEvent;
import net.minecraft.world.entity.LivingEntity;
import org.jspecify.annotations.Nullable;

/** Signing a bounty contract, charging it by kills, the charge bar and the pay. The fight itself is {@link Rituals}. */
public final class Quests {
	/** Charge multiplier by danger ring: calm lands and ring I, then II, III and the frontier. */
	private static final double[] RING_CHARGE = {1, 1, 1.25, 1.6, 2};
	private static final double CREDIT_SHARE = 0.5;
	private static final int RESUME_DELAY_TICKS = 60;

	private static final Map<UUID, ServerBossEvent> BARS = new HashMap<>();

	private Quests() {
	}

	static void init() {
		DamageEvents.MOB_KILLED.register(Quests::onKill);
		ServerPlayerEvents.JOIN.register(Quests::onJoin);
		ServerPlayerEvents.LEAVE.register(player -> {
			ServerBossEvent bar = BARS.remove(player.getUUID());
			if (bar != null) {
				bar.removeAllPlayers();
			}
		});
		ServerLifecycleEvents.SERVER_STARTING.register(server -> BARS.clear());
	}

	public static double ringCharge(int ring) {
		return RING_CHARGE[Math.clamp(ring, 0, RING_CHARGE.length - 1)];
	}

	/** What a contract costs today: the tier's fee, less the Bounty Subsidy when the government runs it. */
	public static long fee(SlayerTier tier) {
		return Math.round(tier.fee() * Perks.multiplier(Perk.SLAYER_SUBSIDY));
	}

	/** Everything {@code tier} of {@code family} asks of this player, each marked as met or not. */
	static List<SlayerFamily.Condition> conditions(ServerPlayer player, SlayerFamily family, int tier) {
		return family.conditions(tier, Slayers.combatLevel(player), id -> Slayers.level(player.getUUID(), mobsOf(id)));
	}

	/** Why this player may not sign {@code tier} of {@code family} yet, or null when they may. */
	static @Nullable String denial(ServerPlayer player, SlayerFamily family, int tier) {
		return family.denial(tier, Slayers.combatLevel(player), id -> Slayers.level(player.getUUID(), mobsOf(id)));
	}

	/**
	 * Takes the fee and starts the contract. Returns why it could not, or null when it started. The open contract is
	 * checked before the fee is taken, so a repeated request can never pay twice.
	 */
	public static @Nullable String start(ServerPlayer player, SlayerFamily family, SlayerTier tier) {
		SlayerData data = Profiles.of(player).get(SlayerData.KEY);
		if (data.quest != null) {
			return "You already hold a contract. Close it or drop it at a Bounty Altar first.";
		}
		String denial = denial(player, family, tier.number());
		if (denial != null) {
			return denial;
		}
		if (!Coins.take(player.getUUID(), fee(tier), Reason.SLAYER_FEE, family.designation() + " contract " + Txt.roman(tier.number()))) {
			return "The fee is " + Txt.num(fee(tier)) + " coins and your purse is short.";
		}
		open(player.getUUID(), family, tier);
		refreshBar(player);
		return null;
	}

	/** Records a freshly paid quest in the player's profile. */
	static void open(UUID owner, SlayerFamily family, SlayerTier tier) {
		Profiles.of(owner).get(SlayerData.KEY).quest = new Quest(family.id(), tier.number(), tier.kills());
		Profiles.of(owner).markDirty();
	}

	/** Drops the quest with no refund. Not allowed while its boss is up. */
	public static boolean abandon(ServerPlayer player) {
		SlayerData data = Profiles.of(player).get(SlayerData.KEY);
		if (data.quest == null || data.quest.fighting) {
			return false;
		}
		data.quest = null;
		Profiles.of(player).markDirty();
		Drius.abandoned(player);
		Rituals.cancel(player.getUUID());
		refreshBar(player);
		return true;
	}

	/** Holds the pay for a won contract until the owner collects it from the board. */
	static void book(UUID owner, SlayerFamily family, SlayerTier tier) {
		owed(Profiles.of(owner).get(SlayerData.KEY)).add(new SlayerData.Payout(family.id(), tier.number(), tier.xp(), tier.coins()));
		Profiles.of(owner).markDirty();
	}

	/** The pay the player has not collected yet, oldest first. */
	public static List<SlayerData.Payout> unclaimed(ServerPlayer player) {
		return List.copyOf(owed(Profiles.of(player).get(SlayerData.KEY)));
	}

	/**
	 * Pays out every closed contract the player has not collected and returns how many there were. The list is emptied
	 * before anything is paid, so a second click finds nothing to pay twice.
	 */
	public static int claim(ServerPlayer player) {
		SlayerData data = Profiles.of(player).get(SlayerData.KEY);
		List<SlayerData.Payout> owed = List.copyOf(owed(data));
		if (owed.isEmpty()) {
			return 0;
		}
		data.unclaimed.clear();
		Profiles.of(player).markDirty();
		long coins = 0;
		long xp = 0;
		for (SlayerData.Payout payout : owed) {
			SlayerFamily family = Slayers.family(payout.family);
			if (family != null) {
				Slayers.addXp(player.getUUID(), family, payout.xp);
				xp += payout.xp;
			}
			String label = (family == null ? payout.family : family.designation()) + " contract " + Txt.roman(payout.tier);
			Coins.give(player.getUUID(), payout.coins, Reason.SLAYER_REWARD, label);
			coins += payout.coins;
		}
		Txt.send(player, "&7Collected &e" + Txt.num(coins) + " coins &7and &f" + Txt.num(xp) + " bounty XP &7for "
			+ owed.size() + (owed.size() == 1 ? " contract." : " contracts."));
		return owed.size();
	}

	private static List<SlayerData.Payout> owed(SlayerData data) {
		if (data.unclaimed == null) {
			data.unclaimed = new ArrayList<>();
		}
		return data.unclaimed;
	}

	/** Ends the quest after its fight, won or lost; the fee is not refunded either way. */
	static void finish(UUID owner) {
		Profiles.of(owner).get(SlayerData.KEY).quest = null;
		Profiles.of(owner).markDirty();
	}

	/** Fills the current quest, as if the kills had been made. Returns false without a charging quest. */
	public static boolean fill(ServerPlayer player) {
		Quest quest = Slayers.quest(player);
		if (quest == null || !quest.isCharging()) {
			return false;
		}
		quest.fill();
		Profiles.of(player).markDirty();
		refreshBar(player);
		Rituals.begin(player);
		return true;
	}

	/** Shows, updates or removes the charge bar to match the player's quest. */
	static void refreshBar(ServerPlayer player) {
		Quest quest = Slayers.quest(player);
		SlayerFamily family = quest == null ? null : Slayers.family(quest.family);
		if (quest == null || family == null || quest.fighting) {
			ServerBossEvent old = BARS.remove(player.getUUID());
			if (old != null) {
				old.removeAllPlayers();
			}
			return;
		}
		ServerBossEvent bar = BARS.computeIfAbsent(player.getUUID(), id -> {
			ServerBossEvent created = new ServerBossEvent(UUID.randomUUID(), Txt.of(""), family.barColour(), BossEvent.BossBarOverlay.NOTCHED_10);
			created.addPlayer(player);
			return created;
		});
		bar.setColor(family.barColour());
		bar.setProgress((float) quest.progress());
		bar.setName(Txt.of(SlayerText.colour(family) + family.designation() + " &7" + family.name() + " bounty " + Txt.roman(quest.tier) + " &8| "
			+ (quest.isFull() ? "&fCharged, find open ground" : "&f" + Txt.num(Math.floor(quest.charge)) + "&7/&f" + Txt.num(quest.needed))));
	}

	private static void onJoin(ServerPlayer player) {
		Quest quest = Slayers.quest(player);
		if (quest == null) {
			return;
		}
		if (quest.fighting && !Rituals.isFighting(player.getUUID())) {
			quest.restore();
			Profiles.of(player).markDirty();
		}
		refreshBar(player);
		if (quest.isFull() && !quest.fighting) {
			Tasks.later(RESUME_DELAY_TICKS, () -> Rituals.begin(player));
		}
	}

	private static void onKill(@Nullable ServerPlayer killer, LivingEntity mob, MobProfile profile, Map<UUID, Double> shares) {
		// Bosses and their summons are typed; only wild mobs ever charge a quest.
		if (profile.typeId() != null) {
			return;
		}
		ServerPlayer player = killer != null ? killer : creditedTo(mob, shares);
		if (player == null || !(mob.level() instanceof ServerLevel level) || mob.level() != player.level()) {
			return;
		}
		Quest quest = Slayers.quest(player);
		if (quest == null || !quest.isCharging() || mob.distanceTo(player) > Config.get().slayerChargeRadius) {
			return;
		}
		SlayerFamily family = Slayers.family(quest.family);
		SlayerFamily.Kill kill = family == null ? null : family.kill(mob, profile);
		if (kill == null) {
			return;
		}
		int ring = Danger.ring(Danger.distance(level, mob.blockPosition())).index();
		quest.add(kill.charge() * ringCharge(ring));
		Profiles.of(player).markDirty();
		refreshBar(player);
		if (kill.commonChance() > 0 && !family.common().isEmpty()) {
			Loot.of(Loot.rare(family.common(), kill.commonChance())).dropAt(level, mob.position(), player);
		}
		if (quest.isFull()) {
			Rituals.begin(player);
		}
	}

	/** A kill by a pet, a trap or the environment still counts for a player who did most of the damage. */
	private static @Nullable ServerPlayer creditedTo(LivingEntity mob, Map<UUID, Double> shares) {
		for (Map.Entry<UUID, Double> entry : shares.entrySet()) {
			if (entry.getValue() >= CREDIT_SHARE) {
				return mob.level().getServer().getPlayerList().getPlayer(entry.getKey());
			}
		}
		return null;
	}

	private static Family mobsOf(String id) {
		SlayerFamily family = Slayers.family(id);
		return family == null ? Family.OTHER : family.mobs();
	}
}
