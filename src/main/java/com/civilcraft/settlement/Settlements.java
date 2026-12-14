package com.civilcraft.settlement;

import com.civilcraft.CivilCraft;
import com.civilcraft.core.Tasks;
import com.civilcraft.core.config.Config;
import com.civilcraft.core.data.JsonStore;
import com.civilcraft.core.player.Profiles;
import com.civilcraft.core.text.Sys;
import com.civilcraft.core.text.Txt;
import com.civilcraft.economy.Coins;
import com.civilcraft.economy.Reason;
import com.civilcraft.economy.Treasury;
import com.civilcraft.items.station.Sessions;
import com.civilcraft.settlement.scan.Appeal;
import com.civilcraft.settlement.scan.Cells;
import com.civilcraft.politics.Succession;
import com.civilcraft.world.station.Station;
import com.civilcraft.world.station.Stations;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.UUID;
import java.util.regex.Pattern;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.Level;
import org.jspecify.annotations.Nullable;

/** Every settlement: saved, looked up by name, member or place, founded and dissolved here. */
public final class Settlements {
	static final class Data {
		List<Settlement> settlements = new ArrayList<>();
	}

	public static final int INVITE_MINUTES = 10;
	private static final Pattern NAME = Pattern.compile("[A-Za-z0-9][A-Za-z0-9 ']{1,14}[A-Za-z0-9]");
	private static final JsonStore<Data> STORE = JsonStore.open("settlements.json", Data.class, Data::new);
	/** Invited player, then settlement id, then when the invitation runs out. */
	private static final Map<UUID, Map<String, Long>> INVITES = new HashMap<>();
	private static final Random RANDOM = new Random();

	private Settlements() {
	}

	public static void init() {
		Cornerstone.register();
		TownBoard.register();
		ClaimRules.init();
		Scanner.init();
		CitizenBodies.init();
		Perks.init();
		Tags.init();
		TownCommand.init();
		TownMenu.init();
		ServerLifecycleEvents.SERVER_STARTED.register(Settlements::start);
		ServerLifecycleEvents.SERVER_STOPPED.register(server -> INVITES.clear());
	}

	public static List<Settlement> all() {
		return List.copyOf(STORE.get().settlements);
	}

	public static @Nullable Settlement byId(@Nullable String id) {
		for (Settlement settlement : STORE.get().settlements) {
			if (settlement.id.equals(id)) {
				return settlement;
			}
		}
		return null;
	}

	public static @Nullable Settlement byName(String name) {
		for (Settlement settlement : STORE.get().settlements) {
			if (settlement.name.equalsIgnoreCase(name.trim())) {
				return settlement;
			}
		}
		return null;
	}

	/** The settlement a player belongs to; a player can be in only one. */
	public static @Nullable Settlement of(UUID player) {
		for (Settlement settlement : STORE.get().settlements) {
			if (settlement.isMember(player)) {
				return settlement;
			}
		}
		return null;
	}

	/** The settlement whose claim covers this place. Claims are far apart, so there is at most one. */
	public static @Nullable Settlement at(ResourceKey<Level> dimension, int x, int z) {
		for (Settlement settlement : STORE.get().settlements) {
			if (!settlement.relocating && settlement.dimension.equals(dimension) && settlement.claim().contains(x, z)) {
				return settlement;
			}
		}
		return null;
	}

	public static @Nullable Settlement at(ServerLevel level, BlockPos pos) {
		return at(level.dimension(), pos.getX(), pos.getZ());
	}

	/** The settlement a station belongs to (a Town Board, a settlement's Reforge Anvil), or null for public stations. */
	public static @Nullable Settlement ofStation(Station station) {
		return byId(station.get(Cornerstone.OWNER_KEY));
	}

	/** Takes Trade Goods out of the stockpile; false and no change when there are fewer. */
	public static boolean takeGoods(Settlement settlement, int amount) {
		if (amount < 0 || settlement.goods() < amount) {
			return false;
		}
		settlement.goods -= amount;
		STORE.markDirty();
		return true;
	}

	/** Puts Trade Goods into the stockpile, past the daily production cap if need be (goods returned from a caravan, plunder). */
	public static void addGoods(Settlement settlement, int amount) {
		settlement.goods += Math.max(0, amount);
		STORE.markDirty();
	}

	public static Treasury treasury(Settlement settlement) {
		return Treasury.account(settlement.treasuryId());
	}

	public static void changed() {
		STORE.markDirty();
	}

	/** Why a Cornerstone cannot go here, or null. Distances are horizontal, in blocks. */
	public static @Nullable String foundingProblem(boolean overworld, double spawnDistance, double nearestSettlement, boolean alreadyMember) {
		Config config = Config.get();
		if (!overworld) {
			return "Settlements can only be founded in the overworld.";
		}
		if (alreadyMember) {
			return "You already belong to a settlement.";
		}
		if (spawnDistance < config.settlementMinSpawnDistance) {
			return "Too close to spawn: at least " + config.settlementMinSpawnDistance + " blocks away.";
		}
		if (nearestSettlement < config.settlementMinSpacing) {
			return "Too close to another settlement: at least " + config.settlementMinSpacing + " blocks apart.";
		}
		return null;
	}

	public static @Nullable String nameProblem(String name) {
		if (!NAME.matcher(name).matches()) {
			return "Names are 3 to 16 letters, digits and spaces.";
		}
		if (byName(name) != null) {
			return "That name is taken.";
		}
		return null;
	}

	/** Distance in blocks to the closest Cornerstone, or infinity. */
	public static double nearestDistance(ResourceKey<Level> dimension, BlockPos pos) {
		return nearestDistanceExcluding(dimension, pos, null);
	}

	public static double nearestDistanceExcluding(ResourceKey<Level> dimension, BlockPos pos, @Nullable String excludeId) {
		double best = Double.POSITIVE_INFINITY;
		for (Settlement settlement : STORE.get().settlements) {
			if (settlement.relocating || settlement.id.equals(excludeId)) {
				continue;
			}
			if (settlement.dimension.equals(dimension)) {
				best = Math.min(best, Math.sqrt(settlement.center.distSqr(new BlockPos(pos.getX(), settlement.center.getY(), pos.getZ()))));
			}
		}
		return best;
	}

	/** Picks up the Cornerstone for FREE so the Mayor can place it elsewhere without losing members, tier, citizens or treasury. */
	public static @Nullable String beginRelocate(Settlement settlement, ServerPlayer mayor) {
		if (settlement.role(mayor.getUUID()) != Role.MAYOR) {
			return "Only the Mayor can move the Cornerstone.";
		}
		if (settlement.relocating) {
			return "Your Cornerstone is already picked up. Right-click to place it at its new spot.";
		}
		ServerLevel level = Tasks.server().getLevel(settlement.dimension);
		if (level != null) {
			for (Station station : Stations.all()) {
				if (settlement.id.equals(station.get(Cornerstone.OWNER_KEY)) && station.type.equals(Cornerstone.type().id())) {
					Sessions.release(station);
					Stations.remove(station);
				}
			}
			Cornerstone.giveBack(level, settlement, mayor);
		}
		settlement.relocating = true;
		STORE.markDirty();
		tell(settlement, "&e" + settlement.name + "'s Cornerstone was picked up for free relocation. Place it anywhere valid to re-establish the claim.");
		return null;
	}

	/** Places an already-owned Cornerstone at its new site for FREE, keeping all progress intact. */
	public static @Nullable String finishRelocate(Settlement settlement, ServerPlayer mayor, ServerLevel level, BlockPos target) {
		if (settlement.role(mayor.getUUID()) != Role.MAYOR || !settlement.relocating) {
			return "You are not relocating a Cornerstone.";
		}
		settlement.dimension = level.dimension();
		settlement.center = target.immutable();
		settlement.relocating = false;
		STORE.markDirty();
		Scanner.moved(settlement);
		Tags.refreshAll();
		return null;
	}

	/** Renames a settlement for the configured rename fee. Mayor only. */
	public static @Nullable String rename(Settlement settlement, ServerPlayer mayor, String rawName) {
		if (settlement.role(mayor.getUUID()) != Role.MAYOR) {
			return "Only the Mayor can rename the settlement.";
		}
		String clean = rawName.trim();
		if (clean.equalsIgnoreCase(settlement.name)) {
			return "That is already the settlement's name.";
		}
		String problem = nameProblem(clean);
		if (problem != null) {
			return problem;
		}
		long fee = Config.get().settlementRenameFee;
		if (fee > 0 && !Coins.take(mayor.getUUID(), fee, Reason.SETTLEMENT, "Renamed settlement to " + clean)) {
			return "Renaming costs " + Txt.num(fee) + " coins in your purse.";
		}
		String oldName = settlement.name;
		settlement.name = clean;
		STORE.markDirty();
		Tags.refreshAll();
		Sys.broadcast("Outstation " + oldName + " is now known as " + clean + ".");
		return null;
	}

	/** Makes the settlement and its first scan. The Cornerstone block is the caller's to place. */
	public static Settlement create(UUID founder, String name, ResourceKey<Level> dimension, BlockPos center, long nowMillis) {
		Settlement settlement = new Settlement();
		settlement.id = UUID.randomUUID().toString().substring(0, 8);
		settlement.name = name.trim();
		settlement.dimension = dimension;
		settlement.center = center.immutable();
		settlement.foundedAt = nowMillis;
		settlement.lastDay = LocalDate.now().toEpochDay();
		settlement.activityDay = settlement.lastDay;
		settlement.color = "white";
		settlement.join(founder, Config.get().settlementMaxMembers, nowMillis);
		settlement.members.get(founder).role = Role.MAYOR;
		STORE.get().settlements.add(settlement);
		STORE.markDirty();
		Scanner.queueFull(settlement);
		return settlement;
	}

	/**
	 * Ends a settlement: whatever its treasury still holds goes to the Mayor, and the stations and citizens leave the world.
	 * The Cornerstone comes back as an item (to {@code cornerstoneTo}, or dropped where the stone stood) unless the settlement
	 * is being refunded {@code refund} coins for it instead.
	 */
	public static void dissolve(Settlement settlement, @Nullable ServerPlayer cornerstoneTo, long refund, String why) {
		Treasury treasury = treasury(settlement);
		UUID mayor = settlement.mayor();
		// A purse at its limit takes what fits. Failing here would empty the treasury and leave the settlement standing.
		long payout = Math.min(treasury.balance(), Coins.MAX_BALANCE - Coins.purse(mayor));
		if (payout > 0) {
			treasury.payTo(mayor, payout, Reason.SETTLEMENT, "Treasury of " + settlement.name + " paid out");
		}
		// What the Mayor's purse has no room for goes to the site, since nobody can open this treasury again.
		long stranded = treasury.balance();
		if (stranded > 0) {
			treasury.transferTo(Treasury.national(), stranded, Reason.SETTLEMENT, "Treasury of " + settlement.name + " left over");
		}
		if (settlement.relocating) {
			// The Mayor has the stone in their pack and keeps it, so there is nothing to buy back.
			refund = 0;
		}
		long refunded = Math.min(refund, Coins.MAX_BALANCE - Coins.purse(mayor));
		if (refunded > 0) {
			Coins.give(mayor, refunded, Reason.SHOP_SALE, "Cornerstone refund");
		}
		ServerLevel level = Tasks.server().getLevel(settlement.dimension);
		if (level != null) {
			for (Station station : Stations.all()) {
				if (settlement.id.equals(station.get(Cornerstone.OWNER_KEY)) && station.dimension.equals(settlement.dimension)) {
					Sessions.release(station);
					Stations.remove(station);
				}
			}
			// One picked up for a move is in the Mayor's pack already.
			if (refund == 0 && !settlement.relocating) {
				Cornerstone.giveBack(level, settlement, cornerstoneTo);
			}
		}
		CitizenBodies.clear(settlement);
		Scanner.forget(settlement);
		STORE.get().settlements.remove(settlement);
		STORE.markDirty();
		Tags.refreshAll();
		Sys.broadcast("Outstation closed: " + settlement.name + ".");
		CivilCraft.LOGGER.info("Settlement {} dissolved: {}", settlement.name, why);
	}

	/** An official notice to the online members. */
	public static void notice(Settlement settlement, String message) {
		for (UUID member : settlement.members.keySet()) {
			ServerPlayer player = Tasks.server().getPlayerList().getPlayer(member);
			if (player != null) {
				Sys.say(player, message);
			}
		}
	}

	public static void tell(Settlement settlement, String message) {
		for (UUID member : settlement.members.keySet()) {
			ServerPlayer player = Tasks.server().getPlayerList().getPlayer(member);
			if (player != null) {
				Txt.send(player, message);
			}
		}
	}

	public static String nameOf(UUID player) {
		return Profiles.of(player).name();
	}

	// Invitations: kept in memory, they are only good for a few minutes.

	public static void invite(Settlement settlement, UUID player) {
		INVITES.computeIfAbsent(player, key -> new HashMap<>()).put(settlement.id, System.currentTimeMillis() + INVITE_MINUTES * 60_000L);
	}

	/** Settlements that have an open invitation for the player. */
	public static List<Settlement> invitesFor(UUID player) {
		Map<String, Long> open = INVITES.get(player);
		List<Settlement> found = new ArrayList<>();
		if (open != null) {
			long now = System.currentTimeMillis();
			open.values().removeIf(until -> until < now);
			open.keySet().forEach(id -> {
				Settlement settlement = byId(id);
				if (settlement != null) {
					found.add(settlement);
				}
			});
		}
		return found;
	}

	public static boolean invited(Settlement settlement, UUID player) {
		return invitesFor(player).contains(settlement);
	}

	public static void clearInvites(UUID player) {
		INVITES.remove(player);
	}

	// Money.

	public static @Nullable String deposit(Settlement settlement, ServerPlayer player, long amount) {
		if (amount <= 0) {
			return "Enter an amount.";
		}
		if (!settlement.isMember(player.getUUID())) {
			return "Only members can pay into the treasury.";
		}
		if (!treasury(settlement).collectFrom(player.getUUID(), amount, Reason.SETTLEMENT, "Deposit to " + settlement.name)) {
			return "You do not have that much in your purse.";
		}
		if (Upkeep.settleOverdue(settlement)) {
			tell(settlement, "&aUpkeep is paid. Work resumes.");
			Scanner.rescored(settlement);
		}
		STORE.markDirty();
		return null;
	}

	/** The Mayor takes any amount; stewards a daily limit. */
	public static @Nullable String withdraw(Settlement settlement, ServerPlayer player, long amount) {
		Role role = settlement.role(player.getUUID());
		if (role == null || !role.atLeast(Role.STEWARD)) {
			return "Only the Mayor and stewards can withdraw.";
		}
		if (amount <= 0) {
			return "Enter an amount.";
		}
		Settlement.Member member = settlement.members.get(player.getUUID());
		long today = LocalDate.now().toEpochDay();
		if (role == Role.STEWARD) {
			long used = member.withdrawDay == today ? member.withdrawn : 0;
			long limit = Config.get().settlementStewardDailyWithdraw;
			if (used + amount > limit) {
				return "Stewards can take " + Txt.num(limit) + " a day; " + Txt.num(Math.max(0, limit - used)) + " left today.";
			}
			member.withdrawDay = today;
			member.withdrawn = used + amount;
		}
		if (!treasury(settlement).payTo(player.getUUID(), amount, Reason.SETTLEMENT, "Withdrawal from " + settlement.name)) {
			if (role == Role.STEWARD) {
				member.withdrawn -= amount;
			}
			return "The treasury does not hold that much.";
		}
		STORE.markDirty();
		return null;
	}

	static Random random() {
		return RANDOM;
	}

	public static BlockPos pos(long packed) {
		return new BlockPos(Cells.x(packed), Cells.y(packed), Cells.z(packed));
	}

	// The daily cycle and start-up.

	private static void start(MinecraftServer server) {
		for (Settlement settlement : STORE.get().settlements) {
			Scanner.resume(settlement);
		}
		Tags.refreshAll();
		ServerPlayConnectionEvents.JOIN.register((handler, sender, joined) -> Tasks.later(60, () -> warn(handler.getPlayer())));
		Tasks.every(200, Settlements::midnightCheck);
		Tasks.every(20 * 60, Settlements::countMinutes);
	}

	private static void midnightCheck() {
		long today = LocalDate.now().toEpochDay();
		for (Settlement settlement : all()) {
			if (settlement.lastDay < today) {
				runDay(settlement, today);
			}
		}
	}

	/** A Mayor nobody has seen for a month hands the settlement to a steward, or to a member when it has none. */
	private static void succeed(Settlement settlement, long now) {
		if (settlement.relocating) {
			return;
		}
		UUID mayor = settlement.mayor();
		UUID heir = Succession.heir(mayor, settlement.holding(Role.STEWARD), settlement.holding(Role.MEMBER), now);
		if (heir == null) {
			return;
		}
		settlement.members.get(mayor).role = Role.MEMBER;
		settlement.members.get(heir).role = Role.MAYOR;
		STORE.markDirty();
		Tags.refreshAll();
		tell(settlement, "&eThe Mayor has not been seen for a month. " + settlement.name + " has a new one: &f" + nameOf(heir) + "&e.");
	}

	static void runDay(Settlement settlement, long today) {
		succeed(settlement, System.currentTimeMillis());
		int tierBefore = settlement.tier;
		Upkeep.Result result = Upkeep.runDay(settlement, today, System.currentTimeMillis());
		STORE.markDirty();
		switch (result.ending()) {
			case LAPSED -> {
				dissolve(settlement, null, Config.get().settlementCornerstonePrice / 2, "lapsed: it never gained a second member.");
				return;
			}
			case UNPAID -> {
				dissolve(settlement, null, 0, "was dissolved after weeks of unpaid upkeep.");
				return;
			}
			default -> {
			}
		}
		if (!result.paid()) {
			tell(settlement, "&cUpkeep of " + Txt.num(Upkeep.due(settlement)) + " could not be paid. " + penalty(settlement));
		} else if (treasury(settlement).balance() < Upkeep.due(settlement)) {
			tell(settlement, "&eThe treasury cannot cover tomorrow's upkeep of " + Txt.num(Upkeep.due(settlement)) + ". Deposit coins at the Cornerstone.");
		}
		if (settlement.tier < tierBefore) {
			tell(settlement, "&cThe settlement dropped to " + Tiers.of(settlement.tier).name() + ".");
			Scanner.tierChanged(settlement);
		}
		// A fresh look at the whole claim every day catches whatever no click reported: explosions, pistons, admins.
		Scanner.queueFull(settlement);
	}

	/** What a member should know about their settlement when they log in. */
	private static void warn(ServerPlayer player) {
		Settlement settlement = of(player.getUUID());
		if (settlement == null || player.hasDisconnected()) {
			return;
		}
		long due = Upkeep.due(settlement);
		long balance = treasury(settlement).balance();
		if (settlement.unpaidDays > 0) {
			Txt.send(player, "&c" + settlement.name + " has not paid upkeep for " + settlement.unpaidDays + " day" + (settlement.unpaidDays == 1 ? "" : "s") + ". " + penalty(settlement));
		} else if (balance < due * 2) {
			Txt.send(player, "&e" + settlement.name + "'s treasury covers " + balance / Math.max(1, due) + " more day" + (balance / Math.max(1, due) == 1 ? "" : "s") + " of upkeep.");
		}
		if (settlement.members.size() < 2) {
			long left = settlement.foundedAt + Config.get().settlementLapseDays * 86_400_000L - System.currentTimeMillis();
			Txt.send(player, "&eInvite a second member within " + Txt.time(Math.max(0, left / 1000)) + " or the claim lapses.");
		}
	}

	static String penalty(Settlement settlement) {
		return switch (settlement.unpaidDays) {
			case 1, 2 -> "Citizens have stopped working.";
			case 3, 4, 5, 6 -> "The claim no longer protects containers and doors.";
			default -> "The settlement will lose a tier every week.";
		};
	}

	private static void countMinutes() {
		for (ServerPlayer player : Tasks.server().getPlayerList().getPlayers()) {
			Settlement settlement = of(player.getUUID());
			if (settlement != null && settlement.dimension.equals(player.level().dimension()) && settlement.claim().contains(player.getBlockX(), player.getBlockZ())) {
				settlement.minutes.merge(player.getUUID(), 1, Integer::sum);
				STORE.markDirty();
			}
		}
	}

	/** Recomputes appeal, tier and citizens from the saved scan. Used by the scanner and after tier changes. */
	static Appeal appealOf(Settlement settlement) {
		if (settlement.appeal == null) {
			settlement.appeal = Appeal.compute(settlement.scan.chunks.values(), settlement.claim(), masonPercent(settlement));
		}
		return settlement.appeal;
	}

	/** What the total appeal is scaled by: masons, and a war win or a failed siege while one is running. */
	static int masonPercent(Settlement settlement) {
		int percent = Job.MASON.total(Citizens.count(settlement.citizens, Job.MASON));
		return System.currentTimeMillis() < settlement.appealModUntil ? percent + settlement.appealModPercent : percent;
	}
}
