package com.civilcraft.world.boss;

import com.civilcraft.CivilCraft;
import com.civilcraft.core.Perms;
import com.civilcraft.core.Tasks;
import com.civilcraft.core.config.Config;
import com.civilcraft.core.data.JsonStore;
import com.civilcraft.core.hud.Sidebar;
import com.civilcraft.core.text.Sys;
import com.civilcraft.core.text.Txt;
import com.civilcraft.mobs.Danger;
import com.civilcraft.mobs.boss.BossFight;
import com.civilcraft.vfx.Beam;
import com.civilcraft.world.hunt.Hunt;
import com.civilcraft.world.station.NoticeBoard;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import com.mojang.brigadier.exceptions.SimpleCommandExceptionType;
import java.time.ZoneId;
import java.time.ZonedDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Random;
import java.util.UUID;
import java.util.function.LongSupplier;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.arguments.StringArgument;
import net.minecraft.commands.suggestions.SuggestionContext;
import net.minecraft.commands.suggestions.SuggestionProviders;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerBossEvent;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.BossEvent;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/**
 * The scheduled world bosses: two events a day, the three bosses in turn. Five minutes ahead a sky beam rises at a
 * public spot and the coordinates go out; the boss appears when the countdown ends and a player is there to meet
 * it, and leaves after ten minutes. Everything is decided from the wall clock and one persisted slot number, so a
 * restart carries on the countdown and a long outage skips what it missed.
 */
public final class WorldEvents {
	/** The event being prepared or fought. Public fields: it is saved as JSON. */
	public static class Active {
		public long ordinal;
		public String boss = "";
		public int x;
		public int z;
		public long start;
		public boolean fighting;
		public int announced = Integer.MAX_VALUE;
	}

	static class State {
		long handled;
		Active active;
		String lastBoss = "";
		String lastResult = "";
		long lastAt;
	}

	public static LongSupplier clock = System::currentTimeMillis;
	public static ZoneId zone = ZoneId.systemDefault();

	private static final JsonStore<State> STORE = JsonStore.open("world_events.json", State.class, State::new);
	private static final DateTimeFormatter CLOCK = DateTimeFormatter.ofPattern("HH:mm");
	private static final long MINUTE = 60_000L;
	private static final int TICK_PERIOD = 20;
	private static final int BEACON_CHECK_TICKS = 100;
	private static final int PRESENCE_RADIUS = 64;
	private static final int SPAWN_SEED = 0x5EED;
	private static final int SIDEBAR_ORDER = 8;
	private static final int BOARD_ORDER = 25;

	private static final ServerBossEvent BAR = new ServerBossEvent(UUID.randomUUID(), Component.empty(), BossEvent.BossBarColor.YELLOW, BossEvent.BossBarOverlay.PROGRESS);
	private static Schedule schedule;
	private static WorldBossFight fight;
	private static Beam beacon;
	private static boolean seen;

	/** Active world boss coordinates and name if an event is live, or null. */
	public static @Nullable Active currentActive() {
		return STORE.get().active;
	}

	private WorldEvents() {
	}

	public static void init() {
		WorldBosses.init();
		ServerLifecycleEvents.SERVER_STARTED.register(server -> {
			schedule = Schedule.daily(zone, Config.get().worldBossTimes);
			fight = null;
			beacon = null;
			seen = false;
			Tasks.every(TICK_PERIOD, WorldEvents::tick);
			Tasks.every(BEACON_CHECK_TICKS, WorldEvents::beacon);
		});
		ServerLifecycleEvents.SERVER_STOPPING.register(server -> {
			BAR.removeAllPlayers();
			if (beacon != null) {
				beacon.stop();
			}
			beacon = null;
		});
		BossFight.ENDED.register((ended, defeated) -> {
			if (ended == fight) {
				finish(defeated);
			}
		});
		NoticeBoard.addLine(BOARD_ORDER, WorldEvents::boardLine);
		Sidebar.addLine(SIDEBAR_ORDER, WorldEvents::sidebarLine);
		CommandRegistrationCallback.EVENT.register((dispatcher, context, selection) -> dispatcher.register(Commands.literal("cca")
			.then(Commands.literal("event").requires(Perms.admin())
				.then(Commands.literal("boss")
					.then(Commands.argument("id", StringArgument.word())
						.suggests(SuggestionProviders.serverOnly((server, c, b) -> SuggestionContext.suggest(WorldBosses.ALL.stream().map(WorldBosses.Def::id).toList(), b)))
						.executes(WorldEvents::adminBoss)))
				.then(Commands.literal("hunt").executes(c -> {
					ServerPlayer player = c.getSource().getPlayerOrException();
					String problem = Hunt.startAt(player.level(), player.position());
					c.getSource().sendSuccess(() -> Component.literal(problem == null ? "The Great Hunt has begun around you." : problem), true);
					return problem == null ? 1 : 0;
				}))
				.then(Commands.literal("list").executes(WorldEvents::list))
				.then(Commands.literal("stop").executes(WorldEvents::stop)))));
	}

	/** The next slot and its boss, for the board and the list command. */
	public static Schedule.Slot upcoming() {
		State state = STORE.get();
		long now = clock.getAsLong();
		return schedule().next(now, state.handled, lateMillis());
	}

	private static Schedule schedule() {
		if (schedule == null) {
			schedule = Schedule.daily(zone, Config.get().worldBossTimes);
		}
		return schedule;
	}

	private static long leadMillis() {
		return Config.get().worldBossCountdownMinutes * MINUTE;
	}

	private static long lateMillis() {
		return Config.get().eventLateStartMinutes * MINUTE;
	}

	// The clock.

	private static void tick() {
		State state = STORE.get();
		long now = clock.getAsLong();
		if (state.active == null) {
			Schedule.Step step = schedule().step(now, state.handled, leadMillis(), lateMillis());
			if (step.stage() != Schedule.Stage.IDLE) {
				prepare(state, step.slot());
			}
		}
		if (state.active != null) {
			advance(state, state.active, now);
		} else {
			BAR.removeAllPlayers();
		}
	}

	/** Picks the boss of the slot and its spot, and announces it. A world with no room for a spot skips the slot. */
	private static void prepare(State state, Schedule.Slot slot) {
		ServerLevel level = Tasks.server().overworld();
		WorldBosses.Def def = WorldBosses.rotation(slot.ordinal());
		Random random = new Random(slot.ordinal() * 31 + SPAWN_SEED);
		EventSites.Spot spot = EventSites.choose(level, random, def.band(), def.high(), Config.get().worldBossMinClaimDistance);
		if (spot == null) {
			CivilCraft.LOGGER.warn("No spot for {} in its ring, skipping the slot", def.name());
			state.handled = slot.ordinal();
			STORE.markDirty();
			return;
		}
		Active active = new Active();
		active.ordinal = slot.ordinal();
		active.boss = def.id();
		active.x = spot.x();
		active.z = spot.z();
		active.start = slot.start();
		state.active = active;
		seen = true;
		STORE.markDirty();
	}

	private static void advance(State state, Active active, long now) {
		WorldBosses.Def def = WorldBosses.byId(active.boss);
		if (def == null || (!seen && !active.fighting && now > active.start + lateMillis()) || (!seen && active.fighting)) {
			// Left over from before a restart: the countdown it was part of is gone.
			seen = true;
			end(state, def == null ? active.boss : def.name(), "missed");
			return;
		}
		seen = true;
		if (active.fighting) {
			BAR.removeAllPlayers();
			return;
		}
		announce(active, def, now);
		showBar(active, def, now);
		if (now >= active.start) {
			arrive(state, active, def, now);
		}
	}

	private static void announce(Active active, WorldBosses.Def def, long now) {
		long minutesLeft = Math.max(0, (active.start - now + MINUTE - 1) / MINUTE);
		int rung = Schedule.rungDue(List.of(Config.get().worldBossCountdownMinutes, 1), minutesLeft, active.announced);
		if (rung < 0) {
			return;
		}
		active.announced = rung;
		STORE.markDirty();
		ServerLevel level = Tasks.server().overworld();
		BlockPos spawn = level.getRespawnData().globalPos().pos();
		int dx = active.x - spawn.getX(), dz = active.z - spawn.getZ();
		String where = "X " + Txt.num(active.x) + ", Z " + Txt.num(active.z) + " &7(" + Txt.num(Math.hypot(dx, dz)) + " blocks "
			+ EventSites.compass(dx, dz) + " of spawn, " + Danger.ring(Math.hypot(dx, dz)).name() + ")";
		Sys.broadcast("Large anomaly at " + active.x + ", " + active.z + ". Everyone who can, head over.");
		Txt.broadcast("&6&l" + def.name() + " &ewill rise in &f" + (rung <= 1 ? "1 minute" : rung + " minutes") + " &eat &f" + where);
	}

	private static void showBar(Active active, WorldBosses.Def def, long now) {
		long left = active.start - now;
		BAR.setName(Txt.of(left > 0
			? "&6" + def.name() + " &7rises in &f" + Txt.time(left / 1000) + " &7at &f" + Txt.num(active.x) + ", " + Txt.num(active.z)
			: "&6" + def.name() + " &7has risen at &f" + Txt.num(active.x) + ", " + Txt.num(active.z) + " &7- reach the beacon"));
		BAR.setProgress((float) Math.clamp((double) left / leadMillis(), 0, 1));
		List<ServerPlayer> online = Tasks.server().getPlayerList().getPlayers();
		for (ServerPlayer viewer : List.copyOf(BAR.getPlayers())) {
			if (!online.contains(viewer)) {
				BAR.removePlayer(viewer);
			}
		}
		for (ServerPlayer player : online) {
			BAR.addPlayer(player);
		}
	}

	/** Once the countdown is over the boss rises as soon as a player has loaded the spot; nobody coming in ten minutes cancels it. */
	private static void arrive(State state, Active active, WorldBosses.Def def, long now) {
		ServerLevel level = Tasks.server().overworld();
		Vec3 ground = EventSites.ground(level, active.x, active.z);
		if (ground != null) {
			int near = playersNear(level, ground);
			if (near > 0) {
				WorldBossFight raised = def.factory().create(level, ground, near);
				String why = raised.launch();
				if (why != null) {
					Txt.broadcast("&7" + def.name() + " cannot rise there. " + why);
					end(state, def.name(), "skipped");
					return;
				}
				fight = raised;
				active.fighting = true;
				STORE.markDirty();
				BAR.removeAllPlayers();
				if (beacon != null) {
					beacon.stop();
					beacon = null;
				}
				Txt.broadcast("&c&l" + def.name() + " has risen. &7" + near + " fighters at the beacon");
				com.civilcraft.core.guide.Cues.nearby(level, ground, 400, def.name(), 60);
				return;
			}
		}
		if (now > active.start + Config.get().worldBossDespawnMinutes * MINUTE) {
			Txt.broadcast("&7No one came for " + def.name() + ". The beacon fades.");
			end(state, def.name(), "unchallenged");
		}
	}

	static int playersNear(ServerLevel level, Vec3 at) {
		int near = 0;
		for (ServerPlayer player : level.players()) {
			if (player.isAlive() && !player.isSpectator() && !player.isCreative() && Math.hypot(player.getX() - at.x, player.getZ() - at.z) <= PRESENCE_RADIUS) {
				near++;
			}
		}
		return near;
	}

	private static void finish(boolean defeated) {
		State state = STORE.get();
		Active active = state.active;
		fight = null;
		if (active != null) {
			WorldBosses.Def def = WorldBosses.byId(active.boss);
			end(state, def == null ? active.boss : def.name(), defeated ? "defeated" : "escaped");
			if (defeated) {
				Sys.broadcast("Anomaly dispersed.");
			}
		}
	}

	private static void end(State state, String bossName, String result) {
		Active active = state.active;
		if (active != null) {
			state.handled = Math.max(state.handled, active.ordinal);
		}
		state.active = null;
		state.lastBoss = bossName;
		state.lastResult = result;
		state.lastAt = clock.getAsLong();
		STORE.markDirty();
		BAR.removeAllPlayers();
		if (beacon != null) {
			beacon.stop();
			beacon = null;
		}
	}

	/** Puts the sky beam up at the spot as soon as its chunk is loaded; it is redone if it ever ends. */
	private static void beacon() {
		State state = STORE.get();
		Active active = state.active;
		if (active == null || active.fighting || (beacon != null && !beacon.scene().isEnded())) {
			return;
		}
		WorldBosses.Def def = WorldBosses.byId(active.boss);
		Vec3 ground = def == null ? null : EventSites.ground(Tasks.server().overworld(), active.x, active.z);
		if (ground == null) {
			return;
		}
		long ticks = Math.max(200, (active.start - clock.getAsLong()) / 50 + Config.get().worldBossDespawnMinutes * 1200L);
		beacon = Beam.sky(Tasks.server().overworld(), ground, (int) Math.min(ticks, 40_000), def.colour());
	}

	// What players see.

	private static Component boardLine() {
		State state = STORE.get();
		Active active = state.active;
		if (active != null) {
			WorldBosses.Def def = WorldBosses.byId(active.boss);
			String name = def == null ? active.boss : def.name();
			if (active.fighting) {
				return Txt.of("&7Boss &c" + name + " &7is being fought at &f" + Txt.num(active.x) + ", " + Txt.num(active.z));
			}
			long left = (active.start - clock.getAsLong()) / 1000;
			return Txt.of(left > 0
				? "&7Boss &6" + name + " &7rises in &f" + Txt.time(left) + " &7at &f" + Txt.num(active.x) + ", " + Txt.num(active.z)
				: "&7Boss &6" + name + " &7waits at &f" + Txt.num(active.x) + ", " + Txt.num(active.z));
		}
		Schedule.Slot next = upcoming();
		WorldBosses.Def def = WorldBosses.rotation(next.ordinal());
		String last = state.lastBoss.isEmpty() ? "" : " &8(last: " + state.lastBoss + " " + state.lastResult + ")";
		return Txt.of("&7Next boss &f" + def.name() + " &7at &f" + ZonedDateTime.ofInstant(java.time.Instant.ofEpochMilli(next.start()), zone).format(CLOCK) + last);
	}

	private static @Nullable Component sidebarLine(ServerPlayer player) {
		Active active = STORE.get().active;
		if (active == null) {
			return null;
		}
		WorldBosses.Def def = WorldBosses.byId(active.boss);
		if (def == null) {
			return null;
		}
		if (active.fighting) {
			return fight == null ? null : Txt.of("&c" + shortName(def.name()) + " &f" + Math.round(fight.healthFraction() * 100) + "%");
		}
		long left = (active.start - clock.getAsLong()) / 1000;
		double distance = Math.hypot(active.x - player.getX(), active.z - player.getZ());
		return Txt.of("&6" + shortName(def.name()) + " &f" + (left > 0 ? Txt.time(left) : "now") + " &7" + EventSites.compass(active.x - player.getX(), active.z - player.getZ())
			+ " " + Txt.compact(distance));
	}

	private static String shortName(String name) {
		return name.startsWith("The ") ? name.substring(4) : name;
	}

	// Admin.

	private static int adminBoss(CommandContext<CommandSourceStack> c) throws CommandSyntaxException {
		WorldBosses.Def def = WorldBosses.byId(StringArgument.getString(c, "id"));
		if (def == null) {
			throw new SimpleCommandExceptionType(Component.literal("No such boss. Try " + WorldBosses.ALL.stream().map(WorldBosses.Def::id).toList())).create();
		}
		ServerPlayer player = c.getSource().getPlayerOrException();
		ServerLevel level = player.level();
		Vec3 ahead = player.position().add(player.getLookAngle().multiply(1, 0, 1).normalize().scale(10));
		Vec3 ground = EventSites.ground(level, (int) Math.floor(ahead.x), (int) Math.floor(ahead.z));
		Vec3 spot = ground != null && Math.abs(ground.y - player.getY()) < 8 ? ground : player.position();
		String why = def.factory().create(level, spot, Math.max(1, playersNear(level, spot))).launch();
		if (why != null) {
			throw new SimpleCommandExceptionType(Component.literal(def.name() + " cannot rise there. " + why)).create();
		}
		c.getSource().sendSuccess(() -> Component.literal(def.name() + " rises."), true);
		return 1;
	}

	private static int list(CommandContext<CommandSourceStack> c) {
		State state = STORE.get();
		CommandSourceStack source = c.getSource();
		Schedule.Slot slot = upcoming();
		for (int i = 0; i < 4; i++) {
			Schedule.Slot next = schedule().slot(slot.ordinal() + i);
			WorldBosses.Def def = WorldBosses.rotation(next.ordinal());
			String when = ZonedDateTime.ofInstant(java.time.Instant.ofEpochMilli(next.start()), zone).format(DateTimeFormatter.ofPattern("EEE HH:mm"));
			source.sendSystemMessage(Component.literal(when + "  " + def.name()));
		}
		Active active = state.active;
		source.sendSystemMessage(Component.literal(active == null ? "No boss event is running." : "Running: " + active.boss + " at " + active.x + ", " + active.z
			+ (active.fighting ? " (fighting)" : " (countdown)")));
		long fights = BossFight.active().stream().filter(f -> f instanceof WorldBossFight).count();
		source.sendSystemMessage(Component.literal(fights + " world boss fight(s) live. " + Hunt.status()));
		return 1;
	}

	private static int stop(CommandContext<CommandSourceStack> c) {
		int count = 0;
		for (BossFight live : BossFight.active()) {
			if (live instanceof WorldBossFight) {
				live.stop("&7The fight was called off.");
				count++;
			}
		}
		State state = STORE.get();
		if (state.active != null) {
			WorldBosses.Def def = WorldBosses.byId(state.active.boss);
			end(state, def == null ? state.active.boss : def.name(), "called off");
			fight = null;
			count++;
		}
		boolean hunt = Hunt.stop();
		int total = count + (hunt ? 1 : 0);
		c.getSource().sendSuccess(() -> Component.literal("Stopped " + total + " event(s)."), true);
		return total;
	}
}
