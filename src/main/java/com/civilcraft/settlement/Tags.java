package com.civilcraft.settlement;

import com.civilcraft.core.Tasks;
import com.civilcraft.core.text.DyeRgb;
import com.civilcraft.core.text.Txt;
import com.civilcraft.mobs.PlayerPlates;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.scores.PlayerTeam;
import net.minecraft.world.scores.Scoreboard;

/**
 * The settlement tag in front of members' names, in chat, over their heads and in the player list. It is a scoreboard team
 * prefix, which is how vanilla shows such things without any client help. A player already in another team is left alone.
 */
final class Tags {
	private static final String TEAM_PREFIX = "cc_s_";
	private static final int TAG_LETTERS = 4;

	private Tags() {
	}

	static void init() {
		ServerPlayConnectionEvents.JOIN.register((handler, sender, server) -> Tasks.later(1, () -> refresh(handler.getPlayer())));
	}

	static void refreshAll() {
		Scoreboard board = Tasks.server().getScoreboard();
		for (PlayerTeam team : board.getPlayerTeams().stream().filter(t -> t.getName().startsWith(TEAM_PREFIX)).toList()) {
			if (Settlements.byId(team.getName().substring(TEAM_PREFIX.length())) == null) {
				board.removePlayerTeam(team);
			}
		}
		Tasks.server().getPlayerList().getPlayers().forEach(Tags::refresh);
	}

	static void refresh(ServerPlayer player) {
		Scoreboard board = Tasks.server().getScoreboard();
		PlayerTeam current = board.getPlayersTeam(player.getScoreboardName());
		if (current != null && !current.getName().startsWith(TEAM_PREFIX) && !current.getName().equals(PlayerPlates.TEAM)) {
			return;
		}
		Settlement settlement = Settlements.of(player.getUUID());
		String wanted = settlement == null ? null : TEAM_PREFIX + settlement.id;
		if (current != null && !current.getName().equals(wanted)) {
			board.removePlayerFromTeam(player.getScoreboardName(), current);
		}
		if (settlement == null) {
			return;
		}
		PlayerTeam team = board.getPlayerTeam(wanted);
		if (team == null) {
			team = board.addPlayerTeam(wanted);
		}
		team.setPlayerPrefix(Txt.of(String.format("&#%06x[%s] &r", DyeRgb.text(DyeColor.byName(settlement.color, DyeColor.WHITE)) & 0xFFFFFF, tag(settlement))));
		if (current == null || !current.getName().equals(wanted)) {
			board.addPlayerToTeam(player.getScoreboardName(), team);
		}
	}

	static String tag(Settlement settlement) {
		String letters = settlement.name.replaceAll("[^A-Za-z0-9]", "").toUpperCase();
		return letters.substring(0, Math.min(TAG_LETTERS, letters.length()));
	}
}
