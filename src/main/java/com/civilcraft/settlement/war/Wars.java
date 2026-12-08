package com.civilcraft.settlement.war;

import com.civilcraft.core.Tasks;
import com.civilcraft.core.config.Config;
import com.civilcraft.core.data.JsonStore;
import com.civilcraft.core.text.Sys;
import com.civilcraft.core.text.Txt;
import com.civilcraft.economy.DeathPenalty;
import com.civilcraft.economy.Reason;
import com.civilcraft.politics.Government;
import com.civilcraft.settlement.Role;
import com.civilcraft.settlement.Settlement;
import com.civilcraft.settlement.Settlements;
import com.civilcraft.world.protect.Protection;
import com.civilcraft.world.protect.Protection.Action;
import com.civilcraft.world.protect.Protection.Query;
import com.civilcraft.world.protect.Protection.Verdict;
import java.time.Instant;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/**
 * Wars between settlements: declared at the Town Board, 48 hours of preparation, then two one-hour siege windows
 * in the defender's claim. All the numbers live in {@link WarRules}; this class holds the saved wars, runs the
 * clock once a second and applies the result to the two settlements.
 */
public final class Wars {
	static final class State {
		List<War> wars = new ArrayList<>();
	}

	public enum Outcome {
		ATTACKERS, DEFENDERS, CANCELLED
	}

	static final ZoneId ZONE = ZoneId.systemDefault();
	private static final DateTimeFormatter WHEN = DateTimeFormatter.ofPattern("EEE HH:mm");
	private static final JsonStore<State> STORE = JsonStore.open("wars.json", State.class, State::new);
	/** Wars whose window was open on the last check, so opening and closing is announced once. */
	private static final Set<String> OPEN = new HashSet<>();

	private Wars() {
	}

	public static void init() {
		// Asked before the claim's own rule, which refuses all fighting inside a claim.
		Protection.addRule(-50, Wars::pvpRule);
		DeathPenalty.addReduction(player -> fighting(player) ? Config.get().deathPercent - Config.get().warDeathPercent : 0);
		WarCommand.init();
		ServerLifecycleEvents.SERVER_STARTED.register(server -> Tasks.every(20, Wars::tick));
		ServerLifecycleEvents.SERVER_STOPPED.register(server -> {
			OPEN.clear();
			WarBars.clear();
		});
	}

	public static List<War> all() {
		return List.copyOf(STORE.get().wars);
	}

	public static @Nullable War of(Settlement settlement) {
		for (War war : STORE.get().wars) {
			if (war.involves(settlement.id)) {
				return war;
			}
		}
		return null;
	}

	public static @Nullable War byId(String id) {
		for (War war : STORE.get().wars) {
			if (war.id.equals(id)) {
				return war;
			}
		}
		return null;
	}

	public static Side side(War war, ServerPlayer player) {
		Settlement own = Settlements.of(player.getUUID());
		return war.side(player.getUUID(), own == null ? null : own.id);
	}

	public static boolean windowOpen(War war) {
		return WarRules.openWindow(war.windows, System.currentTimeMillis()) >= 0;
	}

	/** The war whose siege window is open over this spot, which must lie in the defender's claim. */
	private static @Nullable War openWarAt(ServerLevel level, BlockPos pos) {
		for (War war : STORE.get().wars) {
			Settlement defender = Settlements.byId(war.defender);
			if (defender != null && windowOpen(war) && defender.dimension.equals(level.dimension()) && defender.claim().contains(pos.getX(), pos.getZ())) {
				return war;
			}
		}
		return null;
	}

	private static Verdict pvpRule(Query query) {
		if (query.action() != Action.PVP || query.player() == null || query.victim() == null) {
			return Verdict.PASS;
		}
		War war = openWarAt(query.level(), query.victim().blockPosition());
		if (war == null || openWarAt(query.level(), query.player().blockPosition()) != war) {
			return Verdict.PASS;
		}
		Side attacker = side(war, query.player());
		Side victim = side(war, query.victim());
		return attacker != Side.NONE && victim != Side.NONE && attacker != victim ? Verdict.ALLOW : Verdict.PASS;
	}

	/** Whether this player is a fighter standing in the claim of a siege that is open right now. */
	private static boolean fighting(ServerPlayer player) {
		War war = openWarAt(player.level(), player.blockPosition());
		return war != null && side(war, player) != Side.NONE;
	}

	// Declaring and the choices that follow

	/** Null when the war was declared, otherwise what to tell the player. */
	public static @Nullable String declare(ServerPlayer player, Settlement attacker, Settlement defender) {
		if (attacker.role(player.getUUID()) != Role.MAYOR) {
			return "Only the Mayor declares war.";
		}
		long now = System.currentTimeMillis();
		String problem = WarRules.declareProblem(attacker.tier, defender.tier, of(attacker) != null, of(defender) != null,
			attacker.declareAfter, defender.shieldUntil, Settlements.treasury(attacker).balance(), now);
		if (problem == null && attacker == defender) {
			problem = "Pick another settlement.";
		}
		if (problem != null) {
			return problem;
		}
		long cost = WarRules.cost(attacker.tier);
		if (!Settlements.treasury(attacker).take(cost, Reason.WAR, "War on " + defender.name)) {
			return "The treasury cannot pay " + Txt.num(cost) + ".";
		}
		open(attacker, defender, cost, now);
		return null;
	}

	/** An admin's war: no cost and no eligibility checks, only the one-war-at-a-time rule. */
	public static @Nullable String declareFree(Settlement attacker, Settlement defender) {
		if (attacker == defender) {
			return "Pick two different settlements.";
		}
		if (of(attacker) != null || of(defender) != null) {
			return "One of them is already at war.";
		}
		open(attacker, defender, 0, System.currentTimeMillis());
		return null;
	}

	private static void open(Settlement attacker, Settlement defender, long cost, long now) {
		War war = new War();
		war.id = UUID.randomUUID().toString().substring(0, 8);
		war.attacker = attacker.id;
		war.defender = defender.id;
		war.declaredAt = now;
		war.prepEnd = now + WarRules.PREPARATION;
		war.windows = WarRules.defaultWindows(now, ZONE);
		war.cost = cost;
		STORE.get().wars.add(war);
		STORE.markDirty();
		Sys.broadcast("Dispute filed between outstations " + attacker.name + " and " + defender.name + ".");
		Settlements.tell(defender, "&cWar! " + attacker.name + " attacks in 48 hours. Choose your two siege windows at the Town Board; "
			+ "the default is " + format(war.windows[0]) + " and " + format(war.windows[1]) + ".");
	}

	public static @Nullable String setWindows(ServerPlayer player, War war, long first, long second) {
		Settlement defender = Settlements.byId(war.defender);
		Role role = defender == null ? null : defender.role(player.getUUID());
		if (role == null || !role.atLeast(Role.STEWARD)) {
			return "Only the defending Mayor and stewards choose the windows.";
		}
		long now = System.currentTimeMillis();
		if (WarRules.windowsLocked(war.windows, now)) {
			return "The windows are locked an hour before the first one.";
		}
		String problem = WarRules.windowsProblem(first, second, war.declaredAt, now, ZONE);
		if (problem != null) {
			return problem;
		}
		war.windows = new long[] {Math.min(first, second), Math.max(first, second)};
		STORE.markDirty();
		Settlement attacker = Settlements.byId(war.attacker);
		if (attacker != null) {
			Settlements.tell(attacker, "&c" + defender.name + " set the siege windows: " + format(war.windows[0]) + " and " + format(war.windows[1]) + ".");
		}
		return null;
	}

	public static @Nullable String markUnjust(ServerPlayer judge, War war) {
		if (!Government.isJudge(judge.getUUID())) {
			return "Only the Judge can rule on a declaration.";
		}
		long now = System.currentTimeMillis();
		if (!WarRules.maySayUnjust(war.declaredAt, now)) {
			return "A declaration can only be marked within 12 hours.";
		}
		if (war.unjust) {
			return "Already marked unjust.";
		}
		war.unjust = true;
		war.unjustAt = now;
		STORE.markDirty();
		Settlement attacker = Settlements.byId(war.attacker);
		if (attacker != null) {
			Settlements.tell(attacker, "&cThe Judge ruled your declaration unjust. Pay " + Txt.num(war.cost) + " again at the Town Board within 12 hours or the war is cancelled, with no refund.");
		}
		Txt.broadcast("&eThe Judge ruled the war on " + nameOf(war.defender) + " unjust.");
		return null;
	}

	public static @Nullable String payUnjust(ServerPlayer player, War war) {
		Settlement attacker = Settlements.byId(war.attacker);
		if (attacker == null || attacker.role(player.getUUID()) != Role.MAYOR) {
			return "Only the attacking Mayor pays.";
		}
		if (!war.unjust || war.unjustPaid) {
			return "There is nothing to pay.";
		}
		if (!Settlements.treasury(attacker).take(war.cost, Reason.WAR, "Unjust war on " + nameOf(war.defender))) {
			return "The treasury cannot pay " + Txt.num(war.cost) + ".";
		}
		war.unjustPaid = true;
		STORE.markDirty();
		Settlements.tell(attacker, "&7The war goes on.");
		return null;
	}

	/** Joins a side as an ally: a steward pledges the whole settlement, anyone else only themselves. */
	public static @Nullable String join(ServerPlayer player, War war, Side side) {
		if (System.currentTimeMillis() >= Math.min(war.windows[0], war.windows[1])) {
			return "Allies must join before the first window opens.";
		}
		Settlement own = Settlements.of(player.getUUID());
		if (own != null && war.involves(own.id)) {
			return "Your settlement is already in this war.";
		}
		boolean pledgesTown = own != null && own.role(player.getUUID()).atLeast(Role.STEWARD);
		String token = pledgesTown ? War.settlementToken(own.id) : War.playerToken(player.getUUID());
		if (war.attackerAllies.contains(token) || war.defenderAllies.contains(token)) {
			return "You already joined this war.";
		}
		if (war.allies(side).size() >= WarRules.MAX_ALLIES) {
			return "That side already has " + WarRules.MAX_ALLIES + " allies.";
		}
		war.allies(side).add(token);
		STORE.markDirty();
		String who = pledgesTown ? own.name : player.getPlainTextName();
		Settlement ally = Settlements.byId(side == Side.ATTACKER ? war.attacker : war.defender);
		if (ally != null) {
			Settlements.tell(ally, "&6" + who + " joins your side in the war.");
		}
		return null;
	}

	// The clock

	private static void tick() {
		long now = System.currentTimeMillis();
		for (War war : List.copyOf(STORE.get().wars)) {
			Settlement attacker = Settlements.byId(war.attacker);
			Settlement defender = Settlements.byId(war.defender);
			if (attacker == null || defender == null) {
				finish(war, Outcome.CANCELLED);
			} else if (WarRules.unjustExpired(war.unjust, war.unjustPaid, war.unjustAt, now)) {
				Txt.broadcast("&eThe war on " + defender.name + " was cancelled: the declaration was ruled unjust and not paid again.");
				finish(war, Outcome.CANCELLED);
			} else if (WarRules.openWindow(war.windows, now) >= 0) {
				siege(war, attacker, defender, now);
			} else {
				if (OPEN.remove(war.id)) {
					WarBars.hide(war);
					tellFighters(war, "&7The siege window has closed.");
				}
				if (now >= WarRules.lastEnd(war.windows)) {
					finish(war, WarRules.won(war.held) ? Outcome.ATTACKERS : Outcome.DEFENDERS);
				}
			}
		}
	}

	private static void siege(War war, Settlement attacker, Settlement defender, long now) {
		if (OPEN.add(war.id)) {
			tellFighters(war, "&c&lThe siege window is open! &7Attackers must hold the Cornerstone of " + defender.name + " for 10 minutes in total.");
		}
		ServerLevel level = Tasks.server().getLevel(defender.dimension);
		if (level == null) {
			return;
		}
		Vec3 stone = Vec3.atCenterOf(defender.center);
		boolean attackerAtStone = false;
		boolean defenderNear = false;
		List<ServerPlayer> fighters = new ArrayList<>();
		for (ServerPlayer player : Tasks.server().getPlayerList().getPlayers()) {
			Side side = side(war, player);
			if (side == Side.NONE) {
				continue;
			}
			fighters.add(player);
			if (!player.isAlive() || player.isSpectator() || player.level() != level) {
				continue;
			}
			double distance = player.position().distanceToSqr(stone);
			if (side == Side.ATTACKER && distance <= WarRules.HOLD_RADIUS * WarRules.HOLD_RADIUS) {
				attackerAtStone = true;
			} else if (side == Side.DEFENDER && distance <= WarRules.DEFENDER_RADIUS * WarRules.DEFENDER_RADIUS) {
				defenderNear = true;
			}
		}
		int before = war.held;
		war.held = WarRules.advance(war.held, attackerAtStone, defenderNear);
		if (war.held != before) {
			STORE.markDirty();
		}
		int window = WarRules.openWindow(war.windows, now);
		long left = window < 0 ? 0 : (war.windows[window] + WarRules.WINDOW_LENGTH - now) / 1000;
		String state = attackerAtStone && defenderNear ? " &e(paused: defenders near)" : "";
		WarBars.show(war, "&c" + attacker.name + " &7vs &9" + defender.name + " &8| &7hold &f" + clock(war.held) + "&8/&f" + clock(WarRules.HOLD_SECONDS)
			+ " &8| &7closes in &f" + Txt.time(left) + state, war.held / (float) WarRules.HOLD_SECONDS, fighters);
		if (WarRules.won(war.held)) {
			finish(war, Outcome.ATTACKERS);
		}
	}

	/** Ends a war and applies what it was worth. Also what the admin command calls. */
	public static void finish(War war, Outcome outcome) {
		STORE.get().wars.remove(war);
		STORE.markDirty();
		OPEN.remove(war.id);
		WarBars.hide(war);
		long now = System.currentTimeMillis();
		Settlement attacker = Settlements.byId(war.attacker);
		Settlement defender = Settlements.byId(war.defender);
		if (attacker != null) {
			attacker.declareAfter = now + WarRules.ATTACKER_COOLDOWN;
		}
		if (defender != null) {
			defender.shieldUntil = Math.max(defender.shieldUntil, now + WarRules.DEFENDER_COOLDOWN);
		}
		if (attacker != null && defender != null) {
			if (outcome == Outcome.ATTACKERS) {
				plunder(attacker, defender);
			} else if (outcome == Outcome.DEFENDERS) {
				fortify(attacker, defender, now);
			}
		}
		Settlements.changed();
	}

	private static void plunder(Settlement attacker, Settlement defender) {
		long coins = WarRules.plunderCoins(Settlements.treasury(defender).balance());
		// The notice below reports what really moved, so a transfer that fails counts as nothing.
		if (coins > 0 && !Settlements.treasury(defender).transferTo(Settlements.treasury(attacker), coins, Reason.SETTLEMENT, "Plunder of " + defender.name)) {
			coins = 0;
		}
		int goods = WarRules.plunderGoods(defender.goods());
		if (goods > 0 && Settlements.takeGoods(defender, goods)) {
			Settlements.addGoods(attacker, goods);
		} else {
			goods = 0;
		}
		Sys.broadcast("Dispute settled: " + attacker.name + " holds the Cornerstone of " + defender.name + ". Plunder: " + Txt.num(coins) + " coins and " + goods + " Trade Goods.");
		Settlements.tell(defender, "&cYour settlement was plundered. Its claim and blocks are untouched.");
	}

	private static void fortify(Settlement attacker, Settlement defender, long now) {
		defender.fortifiedUntil = now + WarRules.FORTIFIED;
		defender.appealModPercent = WarRules.APPEAL_BONUS_PERCENT;
		defender.appealModUntil = now + WarRules.APPEAL_BONUS;
		defender.appeal = null;
		Sys.broadcast("Dispute closed: " + defender.name + " held against " + attacker.name + ". Outstation fortified for 14 days.");
	}

	private static void tellFighters(War war, String message) {
		for (ServerPlayer player : Tasks.server().getPlayerList().getPlayers()) {
			if (side(war, player) != Side.NONE) {
				Txt.send(player, message);
			}
		}
	}

	// What the Town Board shows

	public static @Nullable String status(Settlement settlement) {
		long now = System.currentTimeMillis();
		War war = of(settlement);
		if (war == null) {
			return now < settlement.fortifiedUntil ? "&9Fortified &7for " + Txt.time((settlement.fortifiedUntil - now) / 1000) : null;
		}
		String other = nameOf(war.attacker.equals(settlement.id) ? war.defender : war.attacker);
		String role = war.attacker.equals(settlement.id) ? "attacking " : "defending against ";
		if (war.unjust && !war.unjustPaid) {
			return "&c&lWar: ruled unjust &7- the attacker must pay again";
		}
		if (windowOpen(war)) {
			return "&c&lSiege open &7" + role + "&f" + other + " &8| &7held &f" + clock(war.held) + "&8/&f" + clock(WarRules.HOLD_SECONDS);
		}
		if (now < war.prepEnd) {
			return "&c&lWar &7" + role + "&f" + other + "&7: preparing, " + Txt.time((war.prepEnd - now) / 1000) + " left";
		}
		long next = Long.MAX_VALUE;
		for (long start : war.windows) {
			if (start > now && start < next) {
				next = start;
			}
		}
		return next == Long.MAX_VALUE ? "&c&lWar &7with &f" + other + "&7: settling"
			: "&c&lWar &7with &f" + other + "&7: next siege " + format(next) + " (" + Txt.time((next - now) / 1000) + ")";
	}

	static String nameOf(String settlementId) {
		Settlement settlement = Settlements.byId(settlementId);
		return settlement == null ? "a lost settlement" : settlement.name;
	}

	static String format(long millis) {
		return WHEN.format(Instant.ofEpochMilli(millis).atZone(ZONE));
	}

	static String clock(int seconds) {
		return String.format("%d:%02d", seconds / 60, seconds % 60);
	}
}
