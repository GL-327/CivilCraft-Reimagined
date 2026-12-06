package com.civilcraft.politics;

import com.civilcraft.core.Tasks;
import com.civilcraft.core.text.Txt;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.scores.PlayerTeam;
import net.minecraft.world.scores.Scoreboard;

/**
 * Office titles and party tags in front of names, in chat, the tab list and above heads. Vanilla puts a team prefix
 * in all three, so each titled player gets a team of their own. The teams are removed on shutdown so they never
 * stay in the world's scoreboard.
 */
final class Titles {
	private static final String TEAM_PREFIX = "ccgov_";
	private static final Map<UUID, String> APPLIED = new HashMap<>();

	private Titles() {
	}

	/** Once a second: brings every online player's prefix up to date, touching the scoreboard only when it changed. */
	static void refresh() {
		MinecraftServer server = Tasks.server();
		Scoreboard board = server.getScoreboard();
		for (ServerPlayer player : server.getPlayerList().getPlayers()) {
			String want = prefix(player.getUUID());
			if (!want.equals(APPLIED.getOrDefault(player.getUUID(), ""))) {
				apply(board, player, want);
			}
		}
	}

	static String prefix(UUID id) {
		String title = Government.title(id);
		String tag = Parties.tag(id);
		return (title == null ? "" : "&6" + title + " ") + (tag.isEmpty() ? "" : tag + " ");
	}

	private static void apply(Scoreboard board, ServerPlayer player, String prefix) {
		String name = teamName(player.getUUID());
		PlayerTeam team = board.getPlayerTeam(name);
		if (prefix.isEmpty()) {
			if (team != null) {
				board.removePlayerTeam(team);
			}
			APPLIED.remove(player.getUUID());
			return;
		}
		if (team == null) {
			team = board.addPlayerTeam(name);
			board.addPlayerToTeam(player.getScoreboardName(), team);
		}
		team.setPlayerPrefix(Txt.of(prefix));
		APPLIED.put(player.getUUID(), prefix);
	}

	static void left(ServerPlayer player) {
		APPLIED.remove(player.getUUID());
		Scoreboard board = Tasks.server().getScoreboard();
		PlayerTeam team = board.getPlayerTeam(teamName(player.getUUID()));
		if (team != null) {
			board.removePlayerTeam(team);
		}
	}

	/** Teams left behind by a crash are dropped; on shutdown all of ours are. */
	static void clearAll(MinecraftServer server) {
		Scoreboard board = server.getScoreboard();
		List<PlayerTeam> ours = board.getPlayerTeams().stream().filter(team -> team.getName().startsWith(TEAM_PREFIX)).toList();
		ours.forEach(board::removePlayerTeam);
		APPLIED.clear();
	}

	private static String teamName(UUID id) {
		return TEAM_PREFIX + id.toString().substring(0, 8);
	}
}
