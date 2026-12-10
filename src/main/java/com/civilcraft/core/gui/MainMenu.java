package com.civilcraft.core.gui;

import com.civilcraft.assistant.Assistant;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.function.Consumer;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.minecraft.commands.Commands;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.Items;

/** The {@code /cc} hub. Each feature adds its own entry with {@link #add}. */
public final class MainMenu extends Menu {
	private record Entry(int order, Icon icon, Consumer<ServerPlayer> open) {
	}

	private static final int PAGE = 4 * Layout.PER_ROW;
	private static final List<Entry> ENTRIES = new ArrayList<>();

	private final List<Entry> entries;
	private int page;

	private MainMenu(ServerPlayer player, List<Entry> entries) {
		super(player, "&8" + Assistant.hubTitle(player), Layout.rows(Math.min(entries.size(), PAGE)) + 2);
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
		int from = page * PAGE;
		int[] slots = Layout.grid(1, Math.min(entries.size() - from, PAGE));
		for (int i = 0; i < slots.length; i++) {
			Entry entry = entries.get(from + i);
			set(slots[i], entry.icon, () -> entry.open.accept(player));
		}
		// More features than one screen holds: the bottom bar turns the page.
		if (page > 0) {
			set(bottom(2), Icon.of(Items.ARROW).name("&ePrevious page"), () -> turn(-1));
		}
		if (from + PAGE < entries.size()) {
			set(bottom(6), Icon.of(Items.ARROW).name("&eNext page"), () -> turn(1));
		}
	}

	private void turn(int delta) {
		page += delta;
		refresh();
	}
}
