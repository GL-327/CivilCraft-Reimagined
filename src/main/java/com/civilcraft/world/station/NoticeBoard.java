package com.civilcraft.world.station;

import com.civilcraft.core.Tasks;
import com.civilcraft.core.text.Txt;
import com.civilcraft.vfx.Billboard;
import java.time.ZonedDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.function.Supplier;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.block.Blocks;

/**
 * A board in the world that features write onto: tax rates, election state, events. Add a line with
 * {@link #addLine}; every board in the world shows all lines, lowest order first, and refreshes every few seconds.
 */
public final class NoticeBoard {
	private static final int REFRESH_TICKS = 100;
	private static final DateTimeFormatter CLOCK = DateTimeFormatter.ofPattern("HH:mm z");

	private record Line(int order, Supplier<Component> text) {
	}

	private static final List<Line> LINES = new ArrayList<>();

	static {
		addLine(0, () -> Txt.of("&7Server time &f" + ZonedDateTime.now().format(CLOCK)));
		addLine(1, () -> {
			var players = Tasks.server().getPlayerList();
			return Txt.of("&7Online &f" + players.getPlayerCount() + "&8/&f" + players.getMaxPlayers());
		});
	}

	private NoticeBoard() {
	}

	/** Lines with the same order keep the order they were added in. The supplier runs on the server thread. */
	public static void addLine(int order, Supplier<Component> text) {
		LINES.add(new Line(order, text));
		LINES.sort(Comparator.comparingInt(Line::order));
	}

	static List<Component> lines() {
		List<Component> out = new ArrayList<>(LINES.size() + 1);
		out.add(Txt.of("&6&lNotice Board"));
		out.add(Txt.of("&8Site Notices"));
		for (Line line : LINES) {
			out.add(line.text().get());
		}
		return out;
	}

	static void register() {
		StationTypes.register(StationType.of("notice_board", "&6Notice Board")
			.block(Blocks.LECTERN)
			.prompt("Read")
			.dress((host, station) -> {
				Billboard board = Dressing.label(host, 1.3, lines()).background(0x66000000);
				host.every(REFRESH_TICKS, () -> board.setLines(lines()));
			})
			.onUse((player, station) -> read(player)));
	}

	private static void read(ServerPlayer player) {
		for (Component line : lines()) {
			player.sendSystemMessage(line);
		}
	}
}
