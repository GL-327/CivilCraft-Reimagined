package com.civilcraft.social;

import com.civilcraft.core.Tasks;
import com.civilcraft.core.data.JsonStore;
import com.civilcraft.core.gui.Icon;
import com.civilcraft.core.gui.MainMenu;
import com.civilcraft.core.gui.Menu;
import com.civilcraft.core.gui.PlayerPicker;
import com.civilcraft.core.hud.Sidebar;
import com.civilcraft.core.text.Txt;
import com.civilcraft.research.Research;
import com.civilcraft.skills.Skill;
import com.civilcraft.skills.Skills;
import com.civilcraft.stats.damage.Damage;
import com.mojang.brigadier.CommandDispatcher;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.fabricmc.fabric.api.entity.event.v1.ServerPlayerEvents;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.arguments.EntityArgument;
import net.minecraft.core.component.DataComponents;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.ResolvableProfile;
import org.jspecify.annotations.Nullable;

/**
 * Small teams of people who play together. A team costs nothing. Its members cannot hurt one another, each gets a
 * quarter of the skill XP any other member earns while both are online, and they share one research tree: what one
 * of them researches, all of them have. A shared tree costs more to push on, {@link #COST_PER_MEMBER} more for
 * every member past the first.
 *
 * <p>Joining gives a player everything the team has researched and the team everything they have. Leaving takes
 * nothing away. So that this cannot be used to hand a whole tree round the server, someone who left a team waits
 * {@link #REJOIN_DAYS} days before joining another and a team that lost a member waits as long before it takes a new one.
 */
public final class Teams {
	public static final int MAX_MEMBERS = 4;
	/** The share of a member's skill XP every other member online gets. */
	public static final double XP_SHARE = 0.25;
	/** How much more research costs for each member past the first. */
	public static final double COST_PER_MEMBER = 0.15;
	public static final int REJOIN_DAYS = 3;
	private static final long INVITE_MILLIS = 120_000;

	public static final class Team {
		public String id = "";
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

	private static final JsonStore<Data> STORE = JsonStore.open("teams.json", Data.class, Data::new);
	private static final Map<UUID, Invite> INVITES = new HashMap<>();

	private Teams() {
	}

	public static void init() {
		Damage.restrictPvp((attacker, victim) -> !together(attacker.getUUID(), victim.getUUID()));
		Skills.onGain(Teams::shareXp);
		Research.setTeam(Teams::members, player -> costFactor(size(player)));
		ServerPlayerEvents.LEAVE.register(player -> INVITES.remove(player.getUUID()));
		MainMenu.add(43, Icon.of(Items.SHIELD).name("&bTeam &7(/team)").lore("&7Play together: no friendly fire,", "&7shared XP and one research tree"), Teams::open);
		MainMenu.addSummary(Teams::sidebar);
		Sidebar.addLine(31, player -> {
			String line = sidebar(player);
			return line == null ? null : Txt.of(line);
		});
		CommandRegistrationCallback.EVENT.register((dispatcher, context, selection) -> register(dispatcher));
	}

	private static void register(CommandDispatcher<CommandSourceStack> dispatcher) {
		dispatcher.register(Commands.literal("team")
			.executes(c -> {
				open(c.getSource().getPlayerOrException());
				return 1;
			})
			.then(Commands.literal("create").executes(c -> create(c.getSource().getPlayerOrException()) != null ? 1 : 0))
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

	/** A quarter of what one member earns goes to every other member who is online. What they get is not shared on again. */
	private static void shareXp(ServerPlayer player, Skill skill, double amount) {
		Team team = of(player.getUUID());
		if (team == null) {
			return;
		}
		for (UUID id : team.members) {
			ServerPlayer mate = id.equals(player.getUUID()) ? null : Tasks.server().getPlayerList().getPlayer(id);
			if (mate != null) {
				Skills.giveXp(mate, skill, amount * XP_SHARE);
			}
		}
	}

	public static @Nullable Team create(ServerPlayer player) {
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
		team.leader = player.getUUID();
		team.members.add(player.getUUID());
		STORE.get().teams.put(team.id, team);
		STORE.markDirty();
		Txt.send(player, "&aTeam started. &7Invite up to " + (MAX_MEMBERS - 1) + " others with &f/team invite <player>&7.");
		return team;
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
		Txt.send(target, "&b" + player.getPlainTextName() + " &7asks you to join their team: no friendly fire, a share of each other's XP and one research tree, "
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
		// One tree from here on: everyone has what anyone had.
		Research.link(team.members);
		tell(team, "&b" + player.getPlainTextName() + " &7joined the team. Your research is one tree now, and it costs &f"
			+ Math.round((costFactor(team.members.size()) - 1) * 100) + "% &7more to push on.");
		return true;
	}

	public static boolean leave(ServerPlayer player) {
		Team team = of(player.getUUID());
		if (team == null) {
			Txt.send(player, "&cYou are not in a team.");
			return false;
		}
		remove(team, player.getUUID());
		Txt.send(player, "&7You left the team. What you researched together stays yours.");
		tell(team, "&b" + player.getPlainTextName() + " &7left the team.");
		return true;
	}

	private static boolean kick(ServerPlayer player, ServerPlayer target) {
		Team team = of(player.getUUID());
		if (team == null || !team.leader.equals(player.getUUID()) || target == player || !team.members.contains(target.getUUID())) {
			Txt.send(player, "&cYou can only remove someone from a team you started.");
			return false;
		}
		remove(team, target.getUUID());
		Txt.send(target, "&7You were removed from the team. What you researched together stays yours.");
		tell(team, "&b" + target.getPlainTextName() + " &7was removed from the team.");
		return true;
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
		int online = 0;
		for (UUID id : team.members) {
			online += Tasks.server().getPlayerList().getPlayer(id) != null ? 1 : 0;
		}
		return "&bTeam &f" + online + "&7/&f" + team.members.size() + " &7online";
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
			set(4, Icon.of(Items.SHIELD).name("&bTeam").lore(
				"&7Members cannot hurt one another.",
				"&7Each gets &f" + Math.round(XP_SHARE * 100) + "% &7of the skill XP the",
				"&7others earn while both are online.",
				"&7Research is one tree for all of you.",
				"",
				team == null ? "&8You are not in a team." : "&7Research costs &f+" + Math.round((costFactor(size) - 1) * 100) + "% &7with " + size + " of you.",
				"&8Leaving keeps what you researched."));
			if (team != null) {
				for (int i = 0; i < team.members.size(); i++) {
					UUID id = team.members.get(i);
					ServerPlayer online = Tasks.server().getPlayerList().getPlayer(id);
					ItemStack head = new ItemStack(Items.PLAYER_HEAD);
					if (online != null) {
						head.set(DataComponents.PROFILE, ResolvableProfile.createResolved(online.getGameProfile()));
					}
					boolean leads = id.equals(team.leader);
					boolean mayKick = online != null && online != player && team.leader.equals(player.getUUID());
					Icon icon = Icon.of(head).name((online != null ? "&f" + online.getPlainTextName() : "&8Away") + (leads ? " &e(leader)" : ""))
						.lore(online != null ? "&aOnline" : "&7Offline", mayKick ? "&cClick to remove from the team" : "");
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
			if (team != null) {
				set(16, Icon.of(Items.OAK_DOOR).name("&cLeave the team").lore("&7You keep what was researched.", "&7You cannot join another for " + REJOIN_DAYS + " days."), () -> {
					leave(player);
					refresh();
				});
			}
		}
	}
}
