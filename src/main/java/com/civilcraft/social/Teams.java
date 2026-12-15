package com.civilcraft.social;

import com.civilcraft.core.Tasks;
import com.civilcraft.core.data.JsonStore;
import com.civilcraft.core.gui.Icon;
import com.civilcraft.core.gui.MainMenu;
import com.civilcraft.core.gui.Menu;
import com.civilcraft.core.gui.PlayerPicker;
import com.civilcraft.core.gui.TextInput;
import com.civilcraft.core.hud.Sidebar;
import com.civilcraft.core.player.Pool;
import com.civilcraft.core.player.ProfileKey;
import com.civilcraft.core.player.Profiles;
import com.civilcraft.core.text.Txt;
import com.civilcraft.research.Research;
import com.civilcraft.stats.damage.Damage;
import com.civilcraft.world.boss.EventSites;
import com.mojang.brigadier.CommandDispatcher;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.regex.Pattern;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.fabricmc.fabric.api.entity.event.v1.ServerPlayerEvents;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.arguments.EntityArgument;
import net.minecraft.commands.arguments.StringArgument;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.ResolvableProfile;
import org.jspecify.annotations.Nullable;

/**
 * Small teams of people who play together. A team costs nothing. Its members cannot hurt one another and they
 * share their progress: skill XP, the bestiary, collections, weapon and slayer XP, chips and what the Store has opened
 * are added up across the team (see {@link Pool}). They also share one research tree: what one of them researches, all
 * of them have. A shared tree costs more to push on, {@link #COST_PER_MEMBER} more for every member past the first.
 *
 * <p>Each gain is still saved against the player who earned it, so leaving splits the rest back: everyone keeps only
 * what they earned themselves, and both sides are told what went. Research is the exception. Joining gives a player
 * everything the team has researched and the team everything they have, and leaving takes none of it away. So that this cannot be used to hand a whole tree round the server, someone who left a team waits
 * {@link #REJOIN_DAYS} days before joining another and a team that lost a member waits as long before it takes a new one.
 *
 * <p>Members see where the others are, on the sidebar and in the team's menu. Anyone can turn that off for themselves,
 * and then they are not shown to the team and the team is not shown to them.
 */
public final class Teams {
	public static final int MAX_MEMBERS = 4;
	/** How much more research costs for each member past the first. */
	public static final double COST_PER_MEMBER = 0.15;
	public static final int REJOIN_DAYS = 3;
	private static final long INVITE_MILLIS = 120_000;
	public static final int NAME_MIN = 3;
	/** The longest a team's name may be: as long as a player's, so it fits wherever a player's does. */
	public static final int NAME_MAX = 16;
	private static final Pattern NAME = Pattern.compile("[A-Za-z0-9_]+( [A-Za-z0-9_]+)*");
	/** The most of a teammate's name the sidebar shows before their position. */
	private static final int SIDEBAR_NAME = 10;

	public static final class Team {
		public String id = "";
		/** What the team is called. Empty for a team from before teams had names. */
		public String name = "";
		public UUID leader;
		public List<UUID> members = new ArrayList<>();
		/** When a member last left, in milliseconds. A team waits as long as a player does before it takes someone new. */
		public long lostMember;
	}

	static final class Data {
		Map<String, Team> teams = new LinkedHashMap<>();
		/** When each player last left a team, in milliseconds, by their id. */
		Map<String, Long> left = new HashMap<>();
	}

	private record Invite(String team, UUID from, long until) {
	}

	public static class Prefs {
		/** Whether this player's position goes to their team and the team's comes to them. */
		public boolean coords = true;
	}

	private static final ProfileKey<Prefs> PREFS = ProfileKey.of("team", Prefs.class, Prefs::new);

	private static final JsonStore<Data> STORE = JsonStore.open("teams.json", Data.class, Data::new);
	private static final Map<UUID, Invite> INVITES = new HashMap<>();

	private Teams() {
	}

	public static void init() {
		Damage.restrictPvp((attacker, victim) -> !together(attacker.getUUID(), victim.getUUID()));
		Pool.setMembers(Teams::members);
		Research.setTeam(Teams::members, player -> costFactor(size(player)));
		ServerPlayerEvents.LEAVE.register(player -> INVITES.remove(player.getUUID()));
		MainMenu.add(43, Icon.of(Items.SHIELD).name("&bTeam &7(/team)").lore("&7Play together: no friendly fire,", "&7shared progress and research"), Teams::open);
		MainMenu.addSummary(Teams::sidebar);
		Sidebar.addHeading(32, player -> {
			Team team = of(player.getUUID());
			return team == null ? null : Txt.of("&d&l" + label(team) + " &f" + online(team) + "&7/&f" + team.members.size());
		});
		for (int i = 0; i < MAX_MEMBERS - 1; i++) {
			int index = i;
			Sidebar.addDetail(33 + i, player -> whereLine(player, index));
		}
		CommandRegistrationCallback.EVENT.register((dispatcher, context, selection) -> register(dispatcher));
	}

	private static void register(CommandDispatcher<CommandSourceStack> dispatcher) {
		dispatcher.register(Commands.literal("team")
			.executes(c -> {
				open(c.getSource().getPlayerOrException());
				return 1;
			})
			.then(Commands.literal("create")
				.executes(c -> create(c.getSource().getPlayerOrException()) != null ? 1 : 0)
				.then(Commands.argument("name", StringArgument.greedyString())
					.executes(c -> create(c.getSource().getPlayerOrException(), StringArgument.getString(c, "name")) != null ? 1 : 0)))
			.then(Commands.literal("rename").then(Commands.argument("name", StringArgument.greedyString())
				.executes(c -> rename(c.getSource().getPlayerOrException(), StringArgument.getString(c, "name")) ? 1 : 0)))
			.then(Commands.literal("coords").executes(c -> {
				toggleCoords(c.getSource().getPlayerOrException());
				return 1;
			}))
			.then(Commands.literal("invite").then(Commands.argument("player", EntityArgument.player())
				.executes(c -> invite(c.getSource().getPlayerOrException(), EntityArgument.getPlayer(c, "player")) ? 1 : 0)))
			.then(Commands.literal("accept").executes(c -> accept(c.getSource().getPlayerOrException()) ? 1 : 0))
			.then(Commands.literal("leave").executes(c -> leave(c.getSource().getPlayerOrException()) ? 1 : 0))
			.then(Commands.literal("kick").then(Commands.argument("player", EntityArgument.player())
				.executes(c -> kick(c.getSource().getPlayerOrException(), EntityArgument.getPlayer(c, "player")) ? 1 : 0))));
	}

	public static @Nullable Team of(UUID player) {
		for (Team team : STORE.get().teams.values()) {
			if (team.members.contains(player)) {
				return team;
			}
		}
		return null;
	}

	public static boolean together(UUID a, UUID b) {
		Team team = of(a);
		return team != null && !a.equals(b) && team.members.contains(b);
	}

	/** Everyone in the player's team, the player included. Just the player when they have none. */
	public static List<UUID> members(UUID player) {
		Team team = of(player);
		return team == null ? List.of(player) : List.copyOf(team.members);
	}

	public static int size(UUID player) {
		Team team = of(player);
		return team == null ? 1 : team.members.size();
	}

	/** What research costs a team of this many against one player alone. */
	public static double costFactor(int members) {
		return 1 + COST_PER_MEMBER * Math.max(0, members - 1);
	}

	/** A team under the player's own name, for one started by inviting someone. The leader can rename it. */
	public static @Nullable Team create(ServerPlayer player) {
		return create(player, null);
	}

	/** Starts a team called {@code typed}, or after the player when nothing was typed. */
	public static @Nullable Team create(ServerPlayer player, @Nullable String typed) {
		if (of(player.getUUID()) != null) {
			Txt.send(player, "&cYou are in a team already. &f/team leave &cfirst.");
			return null;
		}
		String wait = waitText(player.getUUID());
		if (wait != null) {
			Txt.send(player, "&cYou were in a team that broke up or that you left not long ago. You can be in one again in " + wait + ".");
			return null;
		}
		Team team = new Team();
		team.id = UUID.randomUUID().toString().substring(0, 8);
		if (typed == null) {
			// A team of that name may exist, and nobody typed this one, so it is not worth refusing over.
			team.name = named(player.getPlainTextName()) == null ? player.getPlainTextName() : "Team " + team.id.substring(0, 4);
		} else {
			team.name = tidy(typed);
			String problem = nameProblem(team.name, null);
			if (problem != null) {
				Txt.send(player, "&c" + problem);
				return null;
			}
		}
		team.leader = player.getUUID();
		team.members.add(player.getUUID());
		STORE.get().teams.put(team.id, team);
		STORE.markDirty();
		Txt.send(player, "&aTeam &b" + team.name + " &astarted. &7Invite up to " + (MAX_MEMBERS - 1) + " others with &f/team invite <player>&7."
			+ (typed == null ? " Name it with &f/team rename <name>&7." : ""));
		return team;
	}

	public static boolean rename(ServerPlayer player, String typed) {
		Team team = of(player.getUUID());
		if (team == null || !team.leader.equals(player.getUUID())) {
			Txt.send(player, "&cOnly the one who leads a team can name it.");
			return false;
		}
		String name = tidy(typed);
		String problem = nameProblem(name, team);
		if (problem != null) {
			Txt.send(player, "&c" + problem);
			return false;
		}
		team.name = name;
		STORE.markDirty();
		tell(team, "&7The team is called &b" + name + " &7now.");
		return true;
	}

	/** A typed name with the spaces at its ends gone and each run of spaces inside it made one. */
	static String tidy(String typed) {
		return typed.trim().replaceAll("\\s+", " ");
	}

	/** What is wrong with a name as it would be written, or null when it is one a team can have. */
	static @Nullable String nameProblem(String name) {
		if (name.length() < NAME_MIN || name.length() > NAME_MAX) {
			return "A team's name is " + NAME_MIN + " to " + NAME_MAX + " characters. That one is " + name.length() + ".";
		}
		return NAME.matcher(name).matches() ? null : "A team's name is letters, digits, spaces and underscores.";
	}

	/** The same, and that no other team has the name. {@code renaming} is the team that may keep its own. */
	private static @Nullable String nameProblem(String name, @Nullable Team renaming) {
		String problem = nameProblem(name);
		Team other = problem == null ? named(name) : null;
		return other != null && other != renaming ? "There is a team called " + other.name + " already." : problem;
	}

	private static @Nullable Team named(String name) {
		for (Team team : STORE.get().teams.values()) {
			if (name.equalsIgnoreCase(team.name)) {
				return team;
			}
		}
		return null;
	}

	/** What to call a team. One from before teams had names is just "Team". */
	public static String label(Team team) {
		return team.name == null || team.name.isBlank() ? "Team" : team.name;
	}

	/** Whether this player and their team see where each other are. On unless the player turned it off. */
	public static boolean sharesCoords(ServerPlayer player) {
		return Profiles.of(player).get(PREFS).coords;
	}

	public static boolean toggleCoords(ServerPlayer player) {
		Prefs prefs = Profiles.of(player).get(PREFS);
		prefs.coords = !prefs.coords;
		Profiles.of(player).markDirty();
		Txt.send(player, prefs.coords ? "&7Your team sees where you are and you see where they are."
			: "&7Your team no longer sees where you are and you no longer see where they are.");
		Sidebar.touch(player);
		return prefs.coords;
	}

	/** The teammates this player is shown the position of: those online who share theirs, while the player shares too. */
	public static List<ServerPlayer> located(ServerPlayer player) {
		Team team = of(player.getUUID());
		if (team == null || !sharesCoords(player)) {
			return List.of();
		}
		List<ServerPlayer> out = new ArrayList<>();
		for (UUID id : team.members) {
			ServerPlayer mate = id.equals(player.getUUID()) ? null : Tasks.server().getPlayerList().getPlayer(id);
			if (mate != null && sharesCoords(mate)) {
				out.add(mate);
			}
		}
		return out;
	}

	/** How far and which way a teammate is from the viewer, or the name of their world when it is not the viewer's. */
	static String bearing(ServerPlayer viewer, ServerPlayer mate) {
		if (mate.level() != viewer.level()) {
			return "&8" + mate.level().dimension().identifier().getPath().replace('_', ' ');
		}
		double dx = mate.getX() - viewer.getX();
		double dz = mate.getZ() - viewer.getZ();
		double distance = Math.hypot(dx, dz);
		return distance < 8 ? "&anear you" : "&f" + Txt.compact(Math.round(distance)) + "m &7" + EventSites.compass(dx, dz);
	}

	/** Where a teammate stands, as "120 64 -300", with the name of their world after it when it is not the viewer's. */
	static String where(ServerPlayer viewer, ServerPlayer mate) {
		BlockPos at = mate.blockPosition();
		String place = at.getX() + " " + at.getY() + " " + at.getZ();
		return mate.level() == viewer.level() ? place : place + " &8" + mate.level().dimension().identifier().getPath().replace('_', ' ');
	}

	private static @Nullable Component whereLine(ServerPlayer player, int index) {
		List<ServerPlayer> mates = located(player);
		if (index >= mates.size()) {
			return null;
		}
		ServerPlayer mate = mates.get(index);
		String name = mate.getPlainTextName();
		return Txt.of("&d" + (name.length() > SIDEBAR_NAME ? name.substring(0, SIDEBAR_NAME - 1) + "." : name) + " " + bearing(player, mate));
	}

	public static boolean invite(ServerPlayer player, ServerPlayer target) {
		Team team = of(player.getUUID());
		if (team == null) {
			team = create(player);
			if (team == null) {
				return false;
			}
		}
		if (!team.leader.equals(player.getUUID())) {
			Txt.send(player, "&cOnly the one who started the team can invite.");
			return false;
		}
		if (target == player || of(target.getUUID()) != null) {
			Txt.send(player, "&c" + target.getPlainTextName() + " is in a team already.");
			return false;
		}
		if (team.members.size() >= MAX_MEMBERS) {
			Txt.send(player, "&cA team holds " + MAX_MEMBERS + " at most.");
			return false;
		}
		String teamWait = waitText(team.lostMember);
		if (teamWait != null) {
			Txt.send(player, "&cYour team lost a member not long ago. It can take someone new in " + teamWait + ".");
			return false;
		}
		INVITES.put(target.getUUID(), new Invite(team.id, player.getUUID(), System.currentTimeMillis() + INVITE_MILLIS));
		Txt.send(player, "&7Asked &f" + target.getPlainTextName() + " &7to join. They have two minutes.");
		Txt.send(target, "&b" + player.getPlainTextName() + " &7asks you to join their team &b" + label(team) + "&7: no friendly fire, a share of each other's XP and one research tree, "
			+ "which costs more to push on the bigger the team. &f/team accept &7to join.");
		return true;
	}

	public static boolean accept(ServerPlayer player) {
		Invite invite = INVITES.remove(player.getUUID());
		Team team = invite == null || invite.until < System.currentTimeMillis() ? null : STORE.get().teams.get(invite.team);
		if (team == null) {
			Txt.send(player, "&cNobody has asked you to join a team lately.");
			return false;
		}
		if (of(player.getUUID()) != null || team.members.size() >= MAX_MEMBERS) {
			Txt.send(player, "&cYou cannot join: you are in a team already or that one is full.");
			return false;
		}
		String wait = waitText(player.getUUID());
		if (wait != null) {
			Txt.send(player, "&cYou were in a team that broke up or that you left not long ago. You can join one again in " + wait + ".");
			return false;
		}
		team.members.add(player.getUUID());
		STORE.markDirty();
		Pool.changed(team.members);
		// One tree from here on: everyone has what anyone had.
		Research.link(team.members);
		tell(team, "&b" + player.getPlainTextName() + " &7joined the team. Your progress is added up now and research is one tree. Pushing it on costs &f"
			+ Math.round((costFactor(team.members.size()) - 1) * 100) + "% &7more.");
		return true;
	}

	public static boolean leave(ServerPlayer player) {
		Team team = of(player.getUUID());
		if (team == null) {
			Txt.send(player, "&cYou are not in a team.");
			return false;
		}
		split(team, player.getUUID(), "&7You left the team.", "&b" + player.getPlainTextName() + " &7left the team");
		return true;
	}

	private static boolean kick(ServerPlayer player, ServerPlayer target) {
		Team team = of(player.getUUID());
		if (team == null || !team.leader.equals(player.getUUID()) || target == player || !team.members.contains(target.getUUID())) {
			Txt.send(player, "&cYou can only remove someone from a team you started.");
			return false;
		}
		split(team, target.getUUID(), "&7You were removed from the team.", "&b" + target.getPlainTextName() + " &7was removed from the team");
		return true;
	}

	/**
	 * Takes a member out and tells both sides what went with the other: each keeps only what they earned, research aside.
	 * When the team breaks up with it, whoever was left is split the same way.
	 */
	private static void split(Team team, UUID member, String told, String toldTeam) {
		List<UUID> rest = new ArrayList<>(team.members);
		rest.remove(member);
		Map<String, Long> leaverBefore = Pool.snapshot(member);
		Map<String, Long> restBefore = rest.isEmpty() ? Map.of() : Pool.snapshot(rest.getFirst());
		remove(team, member);
		List<UUID> touched = new ArrayList<>(rest);
		touched.add(member);
		Pool.changed(touched);
		String kept = Pool.changes(leaverBefore, Pool.snapshot(member));
		ServerPlayer leaver = Tasks.server().getPlayerList().getPlayer(member);
		if (leaver != null) {
			Txt.send(leaver, told + " What you researched together stays yours. The rest goes back to what you earned yourself"
				+ (kept.isEmpty() ? "." : ": &f" + kept + "&7."));
		}
		if (rest.isEmpty()) {
			return;
		}
		String went = Pool.changes(restBefore, Pool.snapshot(rest.getFirst()));
		String text = toldTeam + (went.isEmpty() ? "." : ". What they earned went with them: &f" + went + "&7.");
		for (UUID id : rest) {
			ServerPlayer online = Tasks.server().getPlayerList().getPlayer(id);
			if (online != null) {
				Txt.send(online, text);
			}
		}
	}

	/** Takes a member out. The longest standing member leads if the leader went, and a team of one is no team. */
	private static void remove(Team team, UUID member) {
		boolean shared = team.members.size() > 1;
		team.members.remove(member);
		if (shared) {
			// A team of one shared nothing, so leaving it costs no wait.
			STORE.get().left.put(member.toString(), System.currentTimeMillis());
			team.lostMember = System.currentTimeMillis();
		}
		if (team.members.isEmpty() || (shared && team.members.size() <= 1)) {
			// The wait a team has after losing someone would go with it, so whoever is left carries it.
			team.members.forEach(left -> STORE.get().left.put(left.toString(), System.currentTimeMillis()));
			STORE.get().teams.remove(team.id);
		} else if (team.leader.equals(member)) {
			team.leader = team.members.getFirst();
		}
		STORE.markDirty();
	}

	/** How long until this player may be in a team again, as "2 days" or "5 hours", or null when they may now. */
	private static @Nullable String waitText(UUID player) {
		Long left = STORE.get().left.get(player.toString());
		return left == null ? null : waitText(left);
	}

	private static @Nullable String waitText(long left) {
		long remaining = left <= 0 ? 0 : left + REJOIN_DAYS * 86_400_000L - System.currentTimeMillis();
		if (remaining <= 0) {
			return null;
		}
		long hours = Math.max(1, remaining / 3_600_000L);
		return hours >= 48 ? hours / 24 + " days" : hours + " hours";
	}

	private static void tell(Team team, String text) {
		for (UUID id : team.members) {
			ServerPlayer online = Tasks.server().getPlayerList().getPlayer(id);
			if (online != null) {
				Txt.send(online, text);
			}
		}
	}

	/** One line for the sidebar: how many of the team are online, or null without a team. */
	public static @Nullable String sidebar(ServerPlayer player) {
		Team team = of(player.getUUID());
		if (team == null) {
			return null;
		}
		return "&b" + label(team) + " &f" + online(team) + "&7/&f" + team.members.size() + " &7online";
	}

	private static int online(Team team) {
		int online = 0;
		for (UUID id : team.members) {
			online += Tasks.server().getPlayerList().getPlayer(id) != null ? 1 : 0;
		}
		return online;
	}

	public static void open(ServerPlayer player) {
		new TeamMenu(player).open();
	}

	private static final class TeamMenu extends Menu {
		TeamMenu(ServerPlayer player) {
			super(player, "&8Team", 3);
		}

		@Override
		protected void draw() {
			Team team = of(player.getUUID());
			int size = team == null ? 1 : team.members.size();
			boolean leads = team != null && team.leader.equals(player.getUUID());
			Icon about = Icon.of(Items.SHIELD).name("&b" + (team == null ? "Team" : label(team))).lore(
				"&7Members cannot hurt one another.",
				"&7Skills, bestiary, collections, chips",
				"&7and Store finds are added up.",
				"&7Research is one tree for all of you.",
				"",
				team == null ? "&8You are not in a team." : "&7Research costs &f+" + Math.round((costFactor(size) - 1) * 100) + "% &7with " + size + " of you.",
				"&8Leaving keeps what you researched", "&8and what you earned yourself.");
			if (leads) {
				set(4, about.lore("", "&eClick to rename the team"), () -> TextInput.ask(player, "&8Team name", label(team), text -> {
					rename(player, text);
					Teams.open(player);
				}));
			} else {
				set(4, about);
			}
			if (team == null) {
				set(11, Icon.of(Items.NAME_TAG).name("&aStart a team").lore("&7Type a name for it, " + NAME_MIN + " to " + NAME_MAX + " characters.",
					"&8Also /team create <name>"), () -> TextInput.ask(player, "&8Name your team", player.getPlainTextName(), text -> {
						create(player, text);
						Teams.open(player);
					}));
			}
			List<ServerPlayer> located = located(player);
			if (team != null) {
				for (int i = 0; i < team.members.size(); i++) {
					UUID id = team.members.get(i);
					ServerPlayer online = Tasks.server().getPlayerList().getPlayer(id);
					ItemStack head = new ItemStack(Items.PLAYER_HEAD);
					if (online != null) {
						head.set(DataComponents.PROFILE, ResolvableProfile.createResolved(online.getGameProfile()));
					}
					boolean mayKick = online != null && online != player && leads;
					Icon icon = Icon.of(head).name((online != null ? "&f" + online.getPlainTextName() : "&8Away") + (id.equals(team.leader) ? " &e(leader)" : ""))
						.lore(online != null ? "&aOnline" : "&7Offline");
					if (online != null && located.contains(online)) {
						icon.lore("&7At &f" + where(player, online));
					}
					if (mayKick) {
						icon.lore("&cClick to remove from the team");
					}
					if (mayKick) {
						set(10 + i, icon, () -> {
							kick(player, online);
							refresh();
						});
					} else {
						set(10 + i, icon);
					}
				}
			}
			boolean canInvite = (team == null || team.leader.equals(player.getUUID())) && size < MAX_MEMBERS;
			if (canInvite) {
				set(15, Icon.of(Items.WRITABLE_BOOK).name("&aInvite someone").lore("&7Pick a player who is online.", "&8Also /team invite <player>"), () -> {
					List<ServerPlayer> others = new ArrayList<>(Tasks.server().getPlayerList().getPlayers());
					others.removeIf(other -> other == player || of(other.getUUID()) != null);
					PlayerPicker.choose(player, "&8Invite to your team", others, other -> List.of("&eClick to invite"), other -> {
						invite(player, other);
						Teams.open(player);
					}, () -> Teams.open(player));
				});
			}
			boolean coords = sharesCoords(player);
			set(14, Icon.of(Items.COMPASS).name("&eTeam coordinates: " + (coords ? "&aOn" : "&cOff"))
				.lore("&7Your team sees where you are and you", "&7see where they are, on the sidebar", "&7and here. Off hides both.",
					"&8Also /team coords", "", "&eClick to toggle"), () -> {
					toggleCoords(player);
					refresh();
				});
			if (team != null) {
				set(16, Icon.of(Items.OAK_DOOR).name("&cLeave the team").lore("&7You keep what was researched.", "&7You cannot join another for " + REJOIN_DAYS + " days."), () -> {
					leave(player);
					refresh();
				});
			}
		}
	}
}
