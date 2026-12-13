package com.civilcraft.core.hud;

import com.civilcraft.assistant.Assistant;
import com.civilcraft.core.Tasks;
import com.civilcraft.core.player.Profiles;
import com.civilcraft.core.player.ProfileKey;
import com.civilcraft.core.text.Txt;
import com.mojang.brigadier.CommandDispatcher;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.function.Function;
import java.util.function.Predicate;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.fabricmc.fabric.api.entity.event.v1.ServerPlayerEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.numbers.BlankFormat;
import net.minecraft.network.protocol.game.ClientboundResetScorePacket;
import net.minecraft.network.protocol.game.ClientboundSetDisplayObjectivePacket;
import net.minecraft.network.protocol.game.ClientboundSetObjectivePacket;
import net.minecraft.network.protocol.game.ClientboundSetScorePacket;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.scores.DisplaySlot;
import net.minecraft.world.scores.Objective;
import net.minecraft.world.scores.Scoreboard;
import net.minecraft.world.scores.criteria.ObjectiveCriteria;

/**
 * A per-player sidebar sent as packets only. The objective lives in a private scoreboard, so nothing
 * is ever written to the world's scoreboard and other plugins' sidebars are left alone.
 */
public final class Sidebar {
	public static class Prefs {
		public boolean enabled = true;
		/** Whether the sidebar says how far off the player's next research is. */
		public boolean research = true;
	}

	private static final ProfileKey<Prefs> PREFS = ProfileKey.of("sidebar", Prefs.class, Prefs::new);

	private static final class Line {
		final int order;
		final int id;
		final Function<ServerPlayer, Component> text;

		Line(int order, int id, Function<ServerPlayer, Component> text) {
			this.order = order;
			this.id = id;
			this.text = text;
		}
	}

	private record Sent(Component text, int score) {
	}

	private static final String OBJECTIVE = "civilcraft";
	private static final int TOP_SCORE = 1000;

	/** Built when it is sent, because the title is each player's own: her portrait in their colours and with the face she has now. */
	private static Objective objective(ServerPlayer player) {
		return new Objective(new Scoreboard(), OBJECTIVE, ObjectiveCriteria.DUMMY, Assistant.title(player), ObjectiveCriteria.RenderType.INTEGER, false,
			BlankFormat.INSTANCE);
	}

	/** Sends the title again, for when what it shows has changed. Nothing happens for a player whose sidebar is off. */
	public static void retitle(ServerPlayer player) {
		if (SHOWN.containsKey(player.getUUID())) {
			player.connection.send(new ClientboundSetObjectivePacket(objective(player), ClientboundSetObjectivePacket.METHOD_CHANGE));
		}
	}

	private static final List<Line> LINES = new ArrayList<>();
	private static volatile Predicate<ServerPlayer> gate = player -> true;
	// What each player's client currently shows, keyed by line id, so only changes are sent.
	private static final Map<UUID, Map<Integer, Sent>> SHOWN = new HashMap<>();

	private Sidebar() {
	}

	public static void init() {
		ServerLifecycleEvents.SERVER_STARTED.register(server -> Tasks.every(20, Sidebar::refresh));
		ServerPlayerEvents.LEAVE.register(player -> SHOWN.remove(player.getUUID()));
		ServerLifecycleEvents.SERVER_STOPPED.register(server -> SHOWN.clear());
		CommandRegistrationCallback.EVENT.register((dispatcher, buildContext, selection) -> registerCommand(dispatcher));
	}

	/** Lets one feature say when a player's sidebar may show at all. While it says no, the sidebar is taken away. */
	public static void setGate(Predicate<ServerPlayer> shown) {
		gate = shown;
	}

	/** Lower orders sit higher. The function returns null to hide the line for that player. */
	public static void addLine(int order, Function<ServerPlayer, Component> line) {
		LINES.add(new Line(order, LINES.size(), line));
		LINES.sort(Comparator.comparingInt((Line l) -> l.order).thenComparingInt(l -> l.id));
	}

	private static void refresh() {
		for (ServerPlayer player : Tasks.server().getPlayerList().getPlayers()) {
			update(player);
		}
	}

	/** Sends this player's changed lines now instead of at the next refresh. */
	public static void touch(ServerPlayer player) {
		update(player);
	}

	private static void update(ServerPlayer player) {
		boolean enabled = Profiles.of(player).get(PREFS).enabled && gate.test(player);
		Map<Integer, Sent> shown = SHOWN.get(player.getUUID());
		if (!enabled) {
			if (shown != null) {
				SHOWN.remove(player.getUUID());
				player.connection.send(new ClientboundSetObjectivePacket(objective(player), ClientboundSetObjectivePacket.METHOD_REMOVE));
			}
			return;
		}
		if (shown == null) {
			shown = new HashMap<>();
			SHOWN.put(player.getUUID(), shown);
			Objective sent = objective(player);
			player.connection.send(new ClientboundSetObjectivePacket(sent, ClientboundSetObjectivePacket.METHOD_ADD));
			player.connection.send(new ClientboundSetDisplayObjectivePacket(DisplaySlot.SIDEBAR, sent));
		}
		for (int rank = 0; rank < LINES.size(); rank++) {
			Line line = LINES.get(rank);
			Component text = line.text.apply(player);
			Sent before = shown.get(line.id);
			if (text == null) {
				if (before != null) {
					shown.remove(line.id);
					player.connection.send(new ClientboundResetScorePacket(owner(line), OBJECTIVE));
				}
				continue;
			}
			Sent now = new Sent(text, TOP_SCORE - rank);
			if (!now.equals(before)) {
				shown.put(line.id, now);
				player.connection.send(new ClientboundSetScorePacket(owner(line), OBJECTIVE, now.score, Optional.of(text), Optional.of(BlankFormat.INSTANCE)));
			}
		}
	}

	/** Score owners are never shown (the display text replaces them) but must be unique per line. */
	private static String owner(Line line) {
		return "line" + line.id;
	}

	public static boolean enabled(ServerPlayer player) {
		return Profiles.of(player).get(PREFS).enabled;
	}

	public static boolean showsResearch(ServerPlayer player) {
		return Profiles.of(player).get(PREFS).research;
	}

	/** Flips the research line on or off for this player and returns the new state. */
	public static boolean toggleResearch(ServerPlayer player) {
		Prefs prefs = Profiles.of(player).get(PREFS);
		prefs.research = !prefs.research;
		Profiles.of(player).markDirty();
		update(player);
		return prefs.research;
	}

	/** Flips the sidebar on or off for this player and returns the new state. */
	public static boolean toggle(ServerPlayer player) {
		Prefs prefs = Profiles.of(player).get(PREFS);
		prefs.enabled = !prefs.enabled;
		Profiles.of(player).markDirty();
		update(player);
		return prefs.enabled;
	}

	private static void registerCommand(CommandDispatcher<CommandSourceStack> dispatcher) {
		dispatcher.register(Commands.literal("cc")
			.then(Commands.literal("sidebar").executes(context -> {
				ServerPlayer player = context.getSource().getPlayerOrException();
				Txt.actionBar(player, toggle(player) ? "&aSidebar on" : "&7Sidebar off");
				return 1;
			})));
	}
}
