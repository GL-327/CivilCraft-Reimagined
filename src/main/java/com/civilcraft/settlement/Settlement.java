package com.civilcraft.settlement;

import com.civilcraft.settlement.scan.Appeal;
import com.civilcraft.settlement.scan.Claim;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.Level;
import org.jspecify.annotations.Nullable;

/**
 * One settlement, saved as is. Everything that changes it goes through {@link Settlements}, which saves; the rules for who
 * may do what to whom live here, so they can be tested without a server.
 */
public final class Settlement {
	/** Everyone who holds this role. */
	public List<UUID> holding(Role role) {
		return members.entrySet().stream().filter(entry -> entry.getValue().role == role).map(Map.Entry::getKey).toList();
	}

	public static final class Member {
		public Role role = Role.MEMBER;
		public long joined;
		/** The day (epoch day) of the stewards' last withdrawal and how much they took that day. */
		public long withdrawDay;
		public long withdrawn;
	}

	public String id;
	public String name;
	/** A dye colour name: the banner and the name colour. */
	public String color = "white";
	public ResourceKey<Level> dimension;
	public BlockPos center;
	public long foundedAt;
	public Map<UUID, Member> members = new LinkedHashMap<>();
	public Invites invites = Invites.STEWARDS;
	public int tier = 1;
	public int unpaidDays;
	public int failedScans;
	/** The epoch day the daily upkeep last ran for. */
	public long lastDay;
	public double goods;
	public List<Citizen> citizens = new ArrayList<>();
	public Scan scan = new Scan();
	public long activityDay;
	/** Minutes each member spent inside the claim today, in the server's own timezone. */
	public Map<UUID, Integer> minutes = new HashMap<>();

	/** A failed siege stops production until this time (epoch millis). */
	public long haltedUntil;
	/** An appeal modifier from a war win or a failed siege: this percent until the time (epoch millis). */
	public int appealModPercent;
	public long appealModUntil;
	/** Fortified, or fresh out of a war: nobody may declare on the settlement before this time. */
	public long shieldUntil;
	public long fortifiedUntil;
	/** The Caravan Tortoise a town earns at tier 4 is handed out once, to the mayor. */
	public boolean tortoiseGiven;
	/** Nobody may declare a war from this settlement before this time. */
	public long declareAfter;

	/** True while the Mayor has picked up the Cornerstone to move it for free to a new site. */
	public boolean relocating;
	/** The latest worked-out appeal; null until the first scan result is in. Not saved. */
	public transient Appeal appeal;
	private transient Claim cachedClaim;
	private transient int cachedTier = -1;
	private transient BlockPos cachedCenter;

	public String treasuryId() {
		return "settlement:" + id;
	}

	public Claim claim() {
		if (cachedClaim == null || cachedTier != tier || cachedCenter != center) {
			cachedCenter = center;
			cachedTier = tier;
			cachedClaim = new Claim(center.getX(), center.getZ(), Tiers.of(tier).radius());
		}
		return cachedClaim;
	}

	public Tiers.Tier tierInfo() {
		return Tiers.of(tier);
	}

	public @Nullable Role role(UUID player) {
		Member member = members.get(player);
		return member == null ? null : member.role;
	}

	public boolean isMember(UUID player) {
		return members.containsKey(player);
	}

	public UUID mayor() {
		return members.entrySet().stream().filter(entry -> entry.getValue().role == Role.MAYOR).map(Map.Entry::getKey).findFirst().orElseThrow();
	}

	public boolean canInvite(UUID player) {
		Role role = role(player);
		return role != null && role.atLeast(invites.least);
	}

	/** Null when it worked, else what to tell the player. */
	public @Nullable String join(UUID player, int maxMembers, long now) {
		if (members.containsKey(player)) {
			return "Already a member.";
		}
		if (members.size() >= maxMembers) {
			return name + " is full (" + maxMembers + " members).";
		}
		Member member = new Member();
		member.joined = now;
		members.put(player, member);
		return null;
	}

	public @Nullable String leave(UUID player) {
		Role role = role(player);
		if (role == null) {
			return "Not a member.";
		}
		if (role == Role.MAYOR) {
			return "The Mayor must hand over the settlement or disband it first.";
		}
		members.remove(player);
		return null;
	}

	/** The Mayor removes anyone; a steward removes members. */
	public @Nullable String kick(UUID by, UUID target) {
		Role actor = role(by);
		Role victim = role(target);
		if (actor == null || victim == null) {
			return "Not a member.";
		}
		if (by.equals(target)) {
			return "Use leave instead.";
		}
		if (!actor.atLeast(Role.STEWARD) || !actor.atLeast(victim) || actor == victim) {
			return "You can only remove people below your own rank.";
		}
		members.remove(target);
		return null;
	}

	/** Member to steward, or steward back to member. Only the Mayor changes ranks. */
	public @Nullable String setSteward(UUID by, UUID target, boolean steward) {
		if (role(by) != Role.MAYOR) {
			return "Only the Mayor changes ranks.";
		}
		Role current = role(target);
		if (current == null) {
			return "Not a member.";
		}
		if (current == Role.MAYOR) {
			return "The Mayor cannot be demoted; hand over the settlement instead.";
		}
		members.get(target).role = steward ? Role.STEWARD : Role.MEMBER;
		return null;
	}

	/** The Mayor passes the settlement to another member and becomes a steward. */
	public @Nullable String transfer(UUID by, UUID target) {
		if (role(by) != Role.MAYOR) {
			return "Only the Mayor can hand over the settlement.";
		}
		if (!members.containsKey(target) || by.equals(target)) {
			return "Pick another member.";
		}
		members.get(by).role = Role.STEWARD;
		members.get(target).role = Role.MAYOR;
		return null;
	}

	/** Whether the claim lets anyone open containers and doors: not paying upkeep for a few days leaves the door open. */
	public boolean weakened() {
		return unpaidDays >= 3;
	}

	public boolean producing() {
		return unpaidDays < 1 && System.currentTimeMillis() >= haltedUntil;
	}

	public int goods() {
		return (int) goods;
	}
}
