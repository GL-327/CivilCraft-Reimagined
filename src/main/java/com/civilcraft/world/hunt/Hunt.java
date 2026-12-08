package com.civilcraft.world.hunt;

import com.civilcraft.CivilCraft;
import com.civilcraft.core.Tasks;
import com.civilcraft.core.config.Config;
import com.civilcraft.core.data.JsonStore;
import com.civilcraft.core.gui.Icon;
import com.civilcraft.core.gui.MainMenu;
import com.civilcraft.core.hud.Sidebar;
import com.civilcraft.core.player.Profiles;
import com.civilcraft.core.text.Txt;
import com.civilcraft.economy.Coins;
import com.civilcraft.economy.Reason;
import com.civilcraft.gather.Gathering;
import com.civilcraft.items.CustomItems;
import com.civilcraft.items.relic.Relics;
import com.civilcraft.mobs.Danger;
import com.civilcraft.mobs.MobProfile;
import com.civilcraft.mobs.boss.BossFight;
import com.civilcraft.stats.damage.Damage;
import com.civilcraft.stats.damage.DamageEvents;
import com.civilcraft.vfx.Beam;
import com.civilcraft.world.boss.EventSites;
import com.civilcraft.world.boss.Schedule;
import com.civilcraft.world.boss.WorldBosses;
import com.civilcraft.world.station.Dressing;
import com.civilcraft.world.station.NoticeBoard;
import com.civilcraft.world.station.StationType;
import com.civilcraft.world.station.StationTypes;
import com.mojang.brigadier.CommandDispatcher;
import java.time.Instant;
import java.time.ZoneId;
import java.time.ZonedDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.UUID;
import java.util.function.LongSupplier;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.fabricmc.fabric.api.entity.event.v1.ServerPlayerEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.npc.villager.VillagerProfession;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/**
 * The Great Hunt: every Saturday evening, for ninety minutes, tiered mobs spawn more often, five Quarry beasts roam the
 * rings with sky beams over them, and everyone scores points. Clues sharpen as the hunt goes on. The best hunters
 * win Hunter's Marks and coins when it ends.
 */
public final class Hunt {
	/** One Quarry of the running hunt. Public fields: it is saved as JSON. */
	public static class Q {
		public String id = "";
		public int x;
		public int z;
		public int ring;
		public boolean killed;
		public String killer = "";
	}

	public static class Run {
		public long ordinal;
		public long start;
		public long end;
		public boolean admin;
		public int clue = -1;
		public List<Q> quarries = new ArrayList<>();
		public Map<UUID, Double> points = new HashMap<>();
		public Map<UUID, String> names = new HashMap<>();
	}

	public static class Row {
		public UUID id;
		public String name = "";
		public double points;
		public int rank;
	}

	public static class Result {
		public long ended;
		public boolean rewarded;
		public List<Row> rows = new ArrayList<>();
	}

	static class State {
		long handled;
		int announced = Integer.MAX_VALUE;
		Run run;
		Result last;
		/** Hunter's Marks owed to players who were offline when the hunt ended. */
		Map<UUID, Integer> owed = new HashMap<>();
	}

	public static final String TOKEN = "hunt_token";
	public static LongSupplier clock = System::currentTimeMillis;
	public static ZoneId zone = ZoneId.systemDefault();

	public static final StationType HUNTMASTER = StationType.of("huntmaster", "&6Huntmaster")
		.npc(VillagerProfession.FLETCHER)
		.prompt("Trade")
		.dress((host, station) -> Dressing.label(host, 2.6, List.of(Txt.of("&6&lHuntmaster"), Txt.of("&8Field Survey"))))
		.onUse((player, station) -> HuntMenu.openShop(player, true));

	private static final JsonStore<State> STORE = JsonStore.open("great_hunt.json", State.class, State::new);
	private static final long MINUTE = 60_000L;
	private static final int CLUE_MINUTES = 12;
	private static final int SEED = 0x4A07;
	private static final int PRESENCE_RADIUS = 64;
	private static final int ADMIN_RING_STEP = 6;
	private static final int ADMIN_SPREAD = 30;
	private static final int SPAWN_CHECK_TICKS = 20;
	private static final int BEACON_CHECK_TICKS = 100;
	private static final DateTimeFormatter WHEN = DateTimeFormatter.ofPattern("EEE HH:mm");

	private static final Map<String, Quarry.Fight> FIGHTS = new HashMap<>();
	private static final Map<String, Beam> BEACONS = new HashMap<>();
	private static Schedule schedule;

	private Hunt() {
	}

	public static void init() {
		StationTypes.register(HUNTMASTER);
		ServerLifecycleEvents.SERVER_STARTED.register(server -> {
			schedule = Schedule.weekly(zone, Config.get().greatHuntStart);
			FIGHTS.clear();
			BEACONS.clear();
			Danger.setTierBonus(0);
			Run run = STORE.get().run;
			if (run != null) {
				Danger.setTierBonus(HuntScoring.TIER_CHANCE_BONUS);
			}
			Tasks.every(SPAWN_CHECK_TICKS, Hunt::tick);
			Tasks.every(BEACON_CHECK_TICKS, Hunt::beacons);
		});
		ServerLifecycleEvents.SERVER_STOPPING.register(server -> {
			Danger.setTierBonus(0);
			BEACONS.values().forEach(Beam::stop);
			BEACONS.clear();
		});
		ServerPlayerEvents.JOIN.register(player -> Tasks.later(100, () -> {
			// Handing the marks to a player who has already left again would lose them. They stay owed until the next join.
			if (!player.hasDisconnected()) {
				deliverOwed(player);
			}
		}));
		DamageEvents.MOB_KILLED.register((killer, mob, profile, shares) -> killed(mob, profile, shares));
		DamageEvents.BEFORE_HIT.register(strike -> {
			if (BossFight.of(strike.victim()) instanceof Quarry.Fight) {
				WorldBosses.lodge(strike);
			}
		});
		BossFight.ENDED.register(Hunt::quarryEnded);
		NoticeBoard.addLine(30, Hunt::statusLine);
		for (int rank = 1; rank <= 3; rank++) {
			int shown = rank;
			NoticeBoard.addLine(30 + rank, () -> rankLine(shown));
		}
		Sidebar.addLine(9, Hunt::sidebarLine);
		MainMenu.add(42, Icon.of(Items.CROSSBOW).name("&6The Great Hunt").lore("&7Quarry, points and the weekly board"), HuntMenu::open);
		CommandRegistrationCallback.EVENT.register((dispatcher, context, selection) -> register(dispatcher));
	}

	private static void register(CommandDispatcher<CommandSourceStack> dispatcher) {
		dispatcher.register(Commands.literal("hunt").executes(c -> {
			HuntMenu.open(c.getSource().getPlayerOrException());
			return 1;
		}));
	}

	private static Schedule schedule() {
		if (schedule == null) {
			schedule = Schedule.weekly(zone, Config.get().greatHuntStart);
		}
		return schedule;
	}

	private static long leadMillis() {
		return Config.get().greatHuntAnnounceMinutes.stream().mapToLong(Integer::longValue).max().orElse(60) * MINUTE;
	}

	private static long lateMillis() {
		return Config.get().greatHuntMinutes / 3 * MINUTE;
	}

	// The running hunt, for menus and boards.

	public static @Nullable Run run() {
		return STORE.get().run;
	}

	public static boolean live() {
		return STORE.get().run != null;
	}

	public static @Nullable Result last() {
		return STORE.get().last;
	}

	public static Schedule.Slot next() {
		return schedule().next(clock.getAsLong(), STORE.get().handled, lateMillis());
	}

	public static String nextAt() {
		return ZonedDateTime.ofInstant(Instant.ofEpochMilli(next().start()), zone).format(WHEN);
	}

	public static long secondsLeft() {
		Run run = run();
		return run == null ? 0 : Math.max(0, (run.end - clock.getAsLong()) / 1000);
	}

	public static double points(UUID player) {
		Run run = run();
		return run == null ? 0 : run.points.getOrDefault(player, 0.0);
	}

	/** The live standing, or the last finished hunt's. */
	public static List<Row> board() {
		Run run = run();
		if (run != null) {
			List<Row> rows = new ArrayList<>();
			for (HuntScoring.Place place : HuntScoring.ranking(run.points)) {
				Row row = new Row();
				row.id = place.player();
				row.name = run.names.getOrDefault(place.player(), "?");
				row.points = place.points();
				row.rank = place.rank();
				rows.add(row);
			}
			return rows;
		}
		Result last = last();
		return last == null ? List.of() : last.rows;
	}

	public static String status() {
		Run run = run();
		return run == null ? "No Great Hunt is running." : "Great Hunt: " + Txt.time(secondsLeft()) + " left, " + run.quarries.stream().filter(q -> q.killed).count() + "/" + run.quarries.size() + " Quarry down.";
	}

	// The clock.

	private static void tick() {
		State state = STORE.get();
		long now = clock.getAsLong();
		Run run = state.run;
		if (run == null) {
			Schedule.Step step = schedule().step(now, state.handled, leadMillis(), lateMillis());
			if (step.stage() == Schedule.Stage.START) {
				begin(step.slot().ordinal(), step.slot().start(), false, null);
			} else if (step.stage() == Schedule.Stage.COUNTDOWN) {
				announce(state, step.slot(), now);
			}
			return;
		}
		if (now >= run.end) {
			finish(true);
			return;
		}
		clues(run, now);
		for (Q q : run.quarries) {
			if (!q.killed && !FIGHTS.containsKey(q.id)) {
				tryRaise(q);
			}
		}
	}

	private static void announce(State state, Schedule.Slot slot, long now) {
		long minutesLeft = Math.max(0, (slot.start() - now + MINUTE - 1) / MINUTE);
		int rung = Schedule.rungDue(Config.get().greatHuntAnnounceMinutes, minutesLeft, state.announced);
		if (rung < 0) {
			return;
		}
		state.announced = rung;
		STORE.markDirty();
		String in = rung >= 1440 ? "24 hours" : rung >= 60 ? rung / 60 + " hour" + (rung >= 120 ? "s" : "") : rung + " minutes";
		Txt.broadcast("&6&lThe Great Hunt &ebegins in &f" + in + "&e. Tiered mobs grow common and five Quarry beasts roam the rings. &7/hunt");
	}

	/** Starts a hunt at once (an admin's, around {@code around}) or at its slot. Null on success, else why not. */
	private static @Nullable String begin(long ordinal, long start, boolean admin, @Nullable Vec3 around) {
		State state = STORE.get();
		ServerLevel level = Tasks.server().overworld();
		Run run = new Run();
		run.ordinal = ordinal;
		run.start = start;
		run.end = start + Config.get().greatHuntMinutes * MINUTE;
		run.admin = admin;
		Random random = new Random(ordinal * 17 + SEED);
		int index = 0;
		for (Quarry.Def def : Quarry.ALL) {
			int ring = def.ring() == 0 ? 1 + random.nextInt(4) : def.ring();
			EventSites.Spot spot;
			if (around != null) {
				double angle = Math.PI * 2 * index / Quarry.ALL.size();
				double distance = ADMIN_SPREAD + index * ADMIN_RING_STEP;
				spot = new EventSites.Spot((int) Math.round(around.x + Math.cos(angle) * distance), (int) Math.round(around.z + Math.sin(angle) * distance));
			} else {
				spot = EventSites.choose(level, random, band(ring), false, Config.get().worldBossMinClaimDistance);
			}
			index++;
			if (spot == null) {
				CivilCraft.LOGGER.warn("No spot for {} in ring {}", def.name(), ring);
				continue;
			}
			Q q = new Q();
			q.id = def.id();
			q.x = spot.x();
			q.z = spot.z();
			q.ring = ring;
			run.quarries.add(q);
		}
		if (run.quarries.isEmpty()) {
			state.handled = Math.max(state.handled, ordinal);
			STORE.markDirty();
			return "There is no room for the Quarry.";
		}
		state.run = run;
		state.announced = Integer.MAX_VALUE;
		STORE.markDirty();
		Danger.setTierBonus(HuntScoring.TIER_CHANCE_BONUS);
		Txt.broadcast("&6&lThe Great Hunt has begun. &eFive Quarry beasts roam the rings and tiered mobs are far more common. &7/hunt for clues and the board");
		clues(run, clock.getAsLong());
		return null;
	}

	/** An admin's hunt around {@code around}: no rewards, so it can be run for tests. */
	public static @Nullable String startAt(ServerLevel level, Vec3 around) {
		if (live()) {
			return "A Great Hunt is already running.";
		}
		return begin(-1, clock.getAsLong(), true, around);
	}

	/** Ends the running hunt without rewards. False when none is running. */
	public static boolean stop() {
		if (!live()) {
			return false;
		}
		finish(false);
		return true;
	}

	private static EventSites.Band band(int ring) {
		return switch (ring) {
			case 1 -> EventSites.Band.RING_I;
			case 2 -> EventSites.Band.RING_II;
			case 3 -> EventSites.Band.RING_III;
			default -> EventSites.Band.RING_IV;
		};
	}

	// Clues.

	/** The clue for a Quarry at the given stage, as the menu and the broadcasts show it. */
	public static String clueFor(Q q, int stage) {
		ServerLevel level = Tasks.server().overworld();
		var spawn = level.getRespawnData().globalPos().pos();
		int dx = q.x - spawn.getX(), dz = q.z - spawn.getZ();
		return HuntScoring.clue(stage, Danger.ring(Math.hypot(dx, dz)).name(), dx, dz, EventSites.compass(dx, dz), q.x, q.z);
	}

	private static void clues(Run run, long now) {
		int stage = (int) Math.min(HuntScoring.LAST_CLUE, Math.max(0, (now - run.start) / (CLUE_MINUTES * MINUTE)));
		if (stage <= run.clue) {
			return;
		}
		run.clue = stage;
		STORE.markDirty();
		for (Q q : run.quarries) {
			Quarry.Def def = Quarry.byId(q.id);
			if (!q.killed && def != null) {
				Txt.broadcast("&6Hunt clue &8- &f" + def.name() + " &7is " + clueFor(q, stage));
			}
		}
	}

	// Quarry.

	private static void tryRaise(Q q) {
		Quarry.Def def = Quarry.byId(q.id);
		ServerLevel level = Tasks.server().overworld();
		Vec3 ground = def == null ? null : EventSites.ground(level, q.x, q.z);
		if (ground == null) {
			return;
		}
		boolean someoneNear = false;
		for (ServerPlayer player : level.players()) {
			if (player.isAlive() && !player.isSpectator() && Math.hypot(player.getX() - ground.x, player.getZ() - ground.z) <= PRESENCE_RADIUS) {
				someoneNear = true;
				break;
			}
		}
		if (!someoneNear) {
			return;
		}
		Quarry.Fight fight = new Quarry.Fight(def, q.ring, level, ground);
		fight.start();
		FIGHTS.put(q.id, fight);
		Txt.broadcast("&c" + def.name() + " &7has been found near &fX " + q.x + ", Z " + q.z);
	}

	private static void beacons() {
		Run run = STORE.get().run;
		if (run == null) {
			return;
		}
		ServerLevel level = Tasks.server().overworld();
		for (Q q : run.quarries) {
			Beam beam = BEACONS.get(q.id);
			if (q.killed || (beam != null && !beam.scene().isEnded())) {
				continue;
			}
			Vec3 ground = EventSites.ground(level, q.x, q.z);
			if (ground != null) {
				BEACONS.put(q.id, Beam.sky(level, ground, (int) Math.max(200, (run.end - clock.getAsLong()) / 50), colour(q.id)));
			}
		}
	}

	private static int colour(String id) {
		return switch (id) {
			case "thunderhoof" -> 0xE0C060;
			case "bramblemaw" -> 0x5FB85A;
			case "gloomstag" -> 0x5A4A8A;
			case "ashback_boar" -> 0xFF5A1F;
			default -> 0x9FD8FF;
		};
	}

	private static void quarryEnded(BossFight ended, boolean defeated) {
		if (!(ended instanceof Quarry.Fight fight)) {
			return;
		}
		String id = fight.def().id();
		FIGHTS.remove(id, fight);
		Run run = STORE.get().run;
		if (!defeated || run == null) {
			return;
		}
		for (Q q : run.quarries) {
			if (q.id.equals(id)) {
				q.killed = true;
				Beam beam = BEACONS.remove(id);
				if (beam != null) {
					beam.stop();
				}
			}
		}
		Map<UUID, Double> shares = Damage.shares(fight.boss());
		HuntScoring.split(fight.def().points(), shares).forEach((player, cut) -> addPoints(run, player, cut));
		UUID top = shares.entrySet().stream().max(Map.Entry.comparingByValue()).map(Map.Entry::getKey).orElse(null);
		String name = top == null ? "?" : run.names.getOrDefault(top, "?");
		for (Q q : run.quarries) {
			if (q.id.equals(id)) {
				q.killer = name;
			}
		}
		STORE.markDirty();
		Txt.broadcast("&6&l" + fight.def().name() + " &7was slain. Most damage by &e" + name + " &7(" + Txt.num(fight.def().points()) + " points shared)");
	}

	// Points.

	private static void killed(LivingEntity mob, MobProfile profile, Map<UUID, Double> shares) {
		Run run = STORE.get().run;
		if (run == null || profile.typeId() != null || profile.tier() <= 0 || !(mob.level() instanceof ServerLevel level)) {
			return;
		}
		if (mob instanceof Mob living && (living.spawnReason() == EntitySpawnReason.SPAWNER || living.spawnReason() == EntitySpawnReason.TRIAL_SPAWNER)) {
			return;
		}
		int ring = Danger.ring(Danger.distance(level, mob.blockPosition())).index();
		double points = HuntScoring.tieredKill(profile.tier(), ring);
		if (points > 0) {
			HuntScoring.split(points, shares).forEach((player, cut) -> addPoints(run, player, cut));
			STORE.markDirty();
		}
	}

	/** For the Nemesis feature to call when a Nemesis falls: 300 points a rank, split by damage share. */
	public static void nemesisKilled(int rank, Map<UUID, Double> shares) {
		share(HuntScoring.nemesis(rank), shares);
	}

	/** For the rift feature to call when a rift guardian falls: 100 points a rift tier, split by damage share. */
	public static void riftGuardianKilled(int riftTier, Map<UUID, Double> shares) {
		share(HuntScoring.riftGuardian(riftTier), shares);
	}

	private static void share(double points, Map<UUID, Double> shares) {
		Run run = STORE.get().run;
		if (run != null) {
			HuntScoring.split(points, shares).forEach((player, cut) -> addPoints(run, player, cut));
			STORE.markDirty();
		}
	}

	private static void addPoints(Run run, UUID id, double points) {
		ServerPlayer player = Tasks.server().getPlayerList().getPlayer(id);
		double earned = player == null ? points : HuntScoring.withRelic(points, Relics.greatHuntPercent(player));
		run.points.merge(id, earned, Double::sum);
		if (player != null) {
			run.names.put(id, player.getPlainTextName());
			if (earned >= 1) {
				Txt.actionBar(player, "&6+" + Txt.num(Math.round(earned)) + " hunt points");
			}
		}
	}

	// The end.

	private static void finish(boolean rewarded) {
		State state = STORE.get();
		Run run = state.run;
		if (run == null) {
			return;
		}
		boolean pays = rewarded && !run.admin;
		for (Quarry.Fight fight : List.copyOf(FIGHTS.values())) {
			fight.stop("&7The hunt is over. " + fight.def().name() + " slips away.");
		}
		FIGHTS.clear();
		BEACONS.values().forEach(Beam::stop);
		BEACONS.clear();
		Danger.setTierBonus(0);
		Result result = new Result();
		result.ended = clock.getAsLong();
		result.rewarded = pays;
		List<HuntScoring.Place> ranking = HuntScoring.ranking(run.points);
		for (HuntScoring.Place place : ranking) {
			if (result.rows.size() < 10) {
				Row row = new Row();
				row.id = place.player();
				row.name = run.names.getOrDefault(place.player(), Profiles.of(place.player()).name());
				row.points = place.points();
				row.rank = place.rank();
				result.rows.add(row);
			}
			if (pays) {
				reward(state, place);
			}
		}
		state.last = result;
		state.handled = Math.max(state.handled, run.ordinal);
		state.run = null;
		STORE.markDirty();
		Txt.broadcast("&6&lThe Great Hunt is over" + (ranking.isEmpty() ? " &7- no one scored" : ""));
		for (int i = 0; i < Math.min(3, result.rows.size()); i++) {
			Row row = result.rows.get(i);
			Txt.broadcast("&e#" + row.rank + " &f" + row.name + " &7- " + Txt.num(Math.round(row.points)) + " points");
		}
	}

	private static void reward(State state, HuntScoring.Place place) {
		int tokens = HuntScoring.tokens(place.rank(), place.points());
		long coins = HuntScoring.coins(place.rank(), place.points());
		if (coins > 0) {
			Coins.give(place.player(), coins, Reason.MOB_KILL, "Great Hunt");
		}
		ServerPlayer player = Tasks.server().getPlayerList().getPlayer(place.player());
		if (tokens > 0) {
			if (player != null) {
				giveTokens(player, tokens);
			} else {
				state.owed.merge(place.player(), tokens, Integer::sum);
			}
		}
		if (player != null && (tokens > 0 || coins > 0)) {
			Txt.send(player, "&6Great Hunt #" + place.rank() + " &7- &b" + tokens + " Hunter's Marks" + (coins > 0 ? "&7, &e" + Txt.num(coins) + " coins" : ""));
		}
	}

	private static void deliverOwed(ServerPlayer player) {
		Integer owed = STORE.get().owed.remove(player.getUUID());
		if (owed != null && owed > 0) {
			STORE.markDirty();
			giveTokens(player, owed);
			Txt.send(player, "&6The Huntmaster sends you &b" + owed + " Hunter's Marks &6from the last hunt.");
		}
	}

	static void giveTokens(ServerPlayer player, int count) {
		ItemStack stack = CustomItems.stack(TOKEN, count);
		Gathering.give(player, stack);
	}

	/** Hunter's Marks in the player's inventory. */
	static int countTokens(ServerPlayer player) {
		int total = 0;
		for (ItemStack stack : player.getInventory()) {
			if (TOKEN.equals(CustomItems.idOf(stack))) {
				total += stack.getCount();
			}
		}
		return total;
	}

	/** Takes {@code count} Hunter's Marks; false, and nothing taken, when the player has fewer. */
	static boolean takeTokens(ServerPlayer player, int count) {
		if (countTokens(player) < count) {
			return false;
		}
		int left = count;
		for (ItemStack stack : player.getInventory()) {
			if (left > 0 && TOKEN.equals(CustomItems.idOf(stack))) {
				int taken = Math.min(left, stack.getCount());
				stack.shrink(taken);
				left -= taken;
			}
		}
		return true;
	}

	// What players see.

	private static Component statusLine() {
		Run run = run();
		if (run != null) {
			return Txt.of("&7Great Hunt &6LIVE &f" + Txt.time(secondsLeft()) + " &7- &f" + run.quarries.stream().filter(q -> q.killed).count() + "&7/&f" + run.quarries.size() + " &7Quarry down");
		}
		Result last = last();
		return Txt.of("&7Great Hunt &f" + nextAt() + (last == null ? "" : " &8(last board below)"));
	}

	private static Component rankLine(int rank) {
		List<Row> rows = board();
		if (rows.size() < rank) {
			return Txt.of("&8#" + rank + " -");
		}
		Row row = rows.get(rank - 1);
		return Txt.of("&e#" + rank + " &f" + row.name + " &7" + Txt.num(Math.round(row.points)));
	}

	private static @Nullable Component sidebarLine(ServerPlayer player) {
		Run run = run();
		if (run == null) {
			return null;
		}
		int rank = 0;
		for (Row row : board()) {
			if (row.id.equals(player.getUUID())) {
				rank = row.rank;
			}
		}
		return Txt.of("&6Hunt &f" + Txt.time(secondsLeft()) + " &7" + Txt.num(Math.round(points(player.getUUID()))) + " pts" + (rank > 0 ? " #" + rank : ""));
	}
}
