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
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.network.chat.Style;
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
		final int kind;
		final Function<ServerPlayer, Component> text;

		Line(int order, int id, int kind, Function<ServerPlayer, Component> text) {
			this.order = order;
			this.id = id;
			this.kind = kind;
			this.text = text;
		}
	}

	private record Sent(Component text, int score) {
	}

	/**
	 * Where each group starts. World and season sit above 17 (the season heads it), the player's file and money from 18,
	 * research from 29, the team from 32 and the assistant's own lines from 88.
	 */
	public static final int GAP_YOU = 17;
	public static final int GAP_RESEARCH = 28;
	public static final int GAP_TEAM = 31;
	public static final int GAP_STATUS = 87;

	private static final String OBJECTIVE = "civilcraft";
	private static final int TOP_SCORE = 1000;
	/** The most lines a client draws. With more, the lines that matter least go first. */
	static final int MAX_LINES = 15;
	static final int CORE = 0;
	static final int DETAIL = 1;
	static final int GAP = 2;
	static final int HEADING = 3;
	/** The widest a line may be, in characters a player sees, the indent under a heading included. */
	public static final int WIDTH = 28;
	/** What gives way when the sidebar is still full once the gaps are gone, first to last. */
	private static final int[] GIVES_WAY = {DETAIL, HEADING, CORE};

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
		// The gaps that part the groups. The groups' own lines and headings are added by the features they belong to.
		addGap(GAP_YOU);
		addGap(GAP_RESEARCH);
		addGap(GAP_TEAM);
		addGap(GAP_STATUS);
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
		add(order, CORE, line);
	}

	/** A line that adds to another, such as what the next research still needs. It gives way when the sidebar is full. */
	public static void addDetail(int order, Function<ServerPlayer, Component> line) {
		add(order, DETAIL, line);
	}

	/** An empty line that parts two groups of lines. It shows only with lines on both sides of it and gives way first. */
	public static void addGap(int order) {
		add(order, GAP, player -> Component.empty());
	}

	/**
	 * The top line of a group, such as the season or the research count. It is drawn bold and the lines under it are set in
	 * by one space, so each group reads as a block. It gives way after the details and before the plain lines.
	 */
	public static void addHeading(int order, Function<ServerPlayer, Component> line) {
		add(order, HEADING, line);
	}

	private static void add(int order, int kind, Function<ServerPlayer, Component> line) {
		LINES.add(new Line(order, LINES.size(), kind, line));
		LINES.sort(Comparator.comparingInt((Line l) -> l.order).thenComparingInt(l -> l.id));
	}

	/**
	 * Which of the lines that have something to say are shown, top to bottom. A gap needs a line above it since the
	 * last gap and a line below it. Past {@code max} lines every gap goes, then the details, then the headings, then the
	 * rest, each from the bottom up.
	 */
	static boolean[] fit(int[] kinds, boolean[] present, int max) {
		boolean[] keep = present.clone();
		boolean above = false;
		for (int i = 0; i < keep.length; i++) {
			if (keep[i] && kinds[i] == GAP) {
				keep[i] = above;
				above = false;
			} else if (keep[i]) {
				above = true;
			}
		}
		boolean below = false;
		int count = 0;
		for (int i = keep.length - 1; i >= 0; i--) {
			if (keep[i] && kinds[i] == GAP) {
				keep[i] = below;
			} else if (keep[i]) {
				below = true;
			}
			count += keep[i] ? 1 : 0;
		}
		// The gaps go together, since a sidebar spaced in one place and not in the next looks uneven.
		if (count > max) {
			for (int i = 0; i < keep.length; i++) {
				if (keep[i] && kinds[i] == GAP) {
					keep[i] = false;
					count--;
				}
			}
		}
		for (int k = 0; k < GIVES_WAY.length && count > max; k++) {
			int kind = GIVES_WAY[k];
			for (int i = keep.length - 1; i >= 0 && count > max; i--) {
				if (keep[i] && kinds[i] == kind) {
					keep[i] = false;
					count--;
				}
			}
		}
		return keep;
	}

	/** Cuts a line to at most {@code max} visible characters, keeping its colours and ending in a dot when something was cut. */
	static Component clip(Component text, int max) {
		if (text.getString().length() <= max) {
			return text;
		}
		MutableComponent out = Component.empty();
		int[] room = {max - 1};
		text.visit((style, piece) -> {
			if (room[0] > 0 && !piece.isEmpty()) {
				String part = piece.length() > room[0] ? piece.substring(0, room[0]) : piece;
				out.append(Component.literal(part).withStyle(style));
				room[0] -= part.length();
			}
			return Optional.empty();
		}, true, Style.EMPTY);
		return out.append(Component.literal("."));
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
		Component[] texts = new Component[LINES.size()];
		int[] kinds = new int[LINES.size()];
		boolean[] present = new boolean[LINES.size()];
		for (int rank = 0; rank < LINES.size(); rank++) {
			texts[rank] = LINES.get(rank).text.apply(player);
			kinds[rank] = LINES.get(rank).kind;
			present[rank] = texts[rank] != null;
		}
		boolean[] keep = fit(kinds, present, MAX_LINES);
		for (int rank = 0; rank < LINES.size(); rank++) {
			Line line = LINES.get(rank);
			Component text = keep[rank] ? clip(indent(line.kind, texts[rank]), WIDTH) : null;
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

	/** Lines under a heading are set in by one space. Headings and gaps are not. */
	static Component indent(int kind, Component text) {
		return kind == CORE || kind == DETAIL ? Component.literal(" ").append(text) : text;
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
