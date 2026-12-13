package com.civilcraft.core.hud;

import com.civilcraft.core.Tasks;
import com.civilcraft.core.config.Config;
import com.civilcraft.core.text.Txt;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.function.Function;
import net.fabricmc.fabric.api.entity.event.v1.ServerPlayerEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.network.protocol.game.ClientboundTabListPacket;
import net.minecraft.server.level.ServerPlayer;

/**
 * What a player sees around the list of players while they hold Tab. It is each player's own: blocks above the
 * list and blocks below it, which the features add the way they add lines to the {@link Sidebar}. It is sent once a
 * second and only when it has changed.
 */
public final class TabMenu {
	private record Block(int order, int id, Function<ServerPlayer, List<String>> lines) {
	}

	private record Sent(Component header, Component footer) {
	}

	private static final List<Block> HEADER = new ArrayList<>();
	private static final List<Block> FOOTER = new ArrayList<>();
	private static final Map<UUID, Sent> SHOWN = new HashMap<>();

	private TabMenu() {
	}

	public static void init() {
		ServerLifecycleEvents.SERVER_STARTED.register(server -> Tasks.every(20, TabMenu::refresh));
		ServerPlayerEvents.LEAVE.register(player -> SHOWN.remove(player.getUUID()));
		ServerLifecycleEvents.SERVER_STOPPED.register(server -> SHOWN.clear());
	}

	/** Adds a block above the list of players. Lower orders sit higher. A null or empty list leaves the block out. */
	public static void addHeader(int order, Function<ServerPlayer, List<String>> lines) {
		add(HEADER, order, lines);
	}

	/** Adds a block below the list of players. */
	public static void addFooter(int order, Function<ServerPlayer, List<String>> lines) {
		add(FOOTER, order, lines);
	}

	private static void add(List<Block> blocks, int order, Function<ServerPlayer, List<String>> lines) {
		blocks.add(new Block(order, blocks.size(), lines));
		blocks.sort(Comparator.comparingInt(Block::order).thenComparingInt(Block::id));
	}

	/** Entries joined {@code perLine} to a line with a wide space between, so a long list reads as columns. */
	public static List<String> columns(List<String> entries, int perLine) {
		List<String> lines = new ArrayList<>();
		for (int i = 0; i < entries.size(); i += perLine) {
			lines.add(String.join("   ", entries.subList(i, Math.min(entries.size(), i + perLine))));
		}
		return lines;
	}

	private static void refresh() {
		for (ServerPlayer player : Tasks.server().getPlayerList().getPlayers()) {
			update(player);
		}
	}

	private static void update(ServerPlayer player) {
		if (!Config.get().tabMenu) {
			if (SHOWN.remove(player.getUUID()) != null) {
				player.connection.send(new ClientboundTabListPacket(Component.empty(), Component.empty()));
			}
			return;
		}
		Sent now = new Sent(build(HEADER, player), build(FOOTER, player));
		if (!now.equals(SHOWN.put(player.getUUID(), now))) {
			player.connection.send(new ClientboundTabListPacket(now.header, now.footer));
		}
	}

	/** The blocks one under another with an empty line between them. */
	private static Component build(List<Block> blocks, ServerPlayer player) {
		MutableComponent out = Component.empty();
		boolean any = false;
		for (Block block : blocks) {
			List<String> lines = block.lines.apply(player);
			if (lines == null || lines.isEmpty()) {
				continue;
			}
			if (any) {
				out.append("\n\n");
			}
			for (int i = 0; i < lines.size(); i++) {
				if (i > 0) {
					out.append("\n");
				}
				out.append(Txt.of(lines.get(i)));
			}
			any = true;
		}
		return out;
	}
}
