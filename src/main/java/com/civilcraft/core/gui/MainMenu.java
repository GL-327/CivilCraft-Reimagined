package com.civilcraft.core.gui;

import com.civilcraft.assistant.Assistant;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.function.Consumer;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.minecraft.commands.Commands;
import net.minecraft.server.level.ServerPlayer;

/** The {@code /cc} hub. Each feature adds its own entry with {@link #add}. */
public final class MainMenu extends Menu {
	private record Entry(int order, Icon icon, Consumer<ServerPlayer> open) {
	}

	private static final int PER_ROW = 7;
	private static final int MAX_CONTENT_ROWS = 4;
	private static final List<Entry> ENTRIES = new ArrayList<>();

	private final List<Entry> entries;

	private MainMenu(ServerPlayer player, List<Entry> entries) {
		super(player, "&8" + Assistant.name(), Math.clamp((entries.size() + PER_ROW - 1) / PER_ROW, 1, MAX_CONTENT_ROWS) + 2);
		this.entries = entries;
	}

	public static void init() {
		CommandRegistrationCallback.EVENT.register((dispatcher, buildContext, selection) ->
			dispatcher.register(Commands.literal("cc").executes(context -> {
				open(context.getSource().getPlayerOrException());
				return 1;
			})));
	}

	/** Lower orders come first. */
	public static void add(int order, Icon icon, Consumer<ServerPlayer> open) {
		ENTRIES.add(new Entry(order, icon, open));
	}

	public static void open(ServerPlayer player) {
		List<Entry> sorted = ENTRIES.stream().sorted(Comparator.comparingInt(Entry::order)).toList();
		new MainMenu(player, sorted).open();
	}

	@Override
	protected void draw() {
		border(Icon.filler());
		for (int i = 0; i < entries.size() && i < PER_ROW * MAX_CONTENT_ROWS; i++) {
			Entry entry = entries.get(i);
			set((1 + i / PER_ROW) * 9 + 1 + i % PER_ROW, entry.icon, () -> entry.open.accept(player));
		}
		closeButton((getHeight() - 1) * 9 + 4);
	}
}
