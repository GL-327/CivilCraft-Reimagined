package com.civilcraft.politics;

import com.civilcraft.core.gui.Icon;
import com.civilcraft.core.gui.PagedMenu;
import eu.pb4.sgui.api.ClickType;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import java.util.function.Consumer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.Items;
import org.jspecify.annotations.Nullable;

/** Pick online players from a list: one click chooses (single), or clicks toggle a selection and a button confirms (multi). */
final class PlayerPicker extends PagedMenu<ServerPlayer> {
	private final List<ServerPlayer> options;
	private final @Nullable Set<UUID> picked;
	private final Consumer<ServerPlayer> onPick;
	private final @Nullable Icon actionIcon;
	private final @Nullable Runnable action;

	private PlayerPicker(ServerPlayer player, String title, List<ServerPlayer> options, @Nullable Set<UUID> picked,
		Consumer<ServerPlayer> onPick, @Nullable Icon actionIcon, @Nullable Runnable action) {
		super(player, title, 5);
		this.options = options;
		this.picked = picked;
		this.onPick = onPick;
		this.actionIcon = actionIcon;
		this.action = action;
	}

	static void choose(ServerPlayer player, String title, List<ServerPlayer> options, Consumer<ServerPlayer> onPick) {
		new PlayerPicker(player, title, options, null, onPick, null, null).open();
	}

	/** {@code picked} is filled as the player toggles names; {@code action} is the button that goes ahead with it. */
	static void select(ServerPlayer player, String title, List<ServerPlayer> options, Set<UUID> picked, Icon actionIcon, Runnable action) {
		new PlayerPicker(player, title, options, picked, p -> {
		}, actionIcon, action).open();
	}

	@Override
	protected List<ServerPlayer> entries() {
		return options;
	}

	@Override
	protected Icon icon(ServerPlayer entry) {
		boolean on = picked != null && picked.contains(entry.getUUID());
		Icon icon = Icon.of(Items.PLAYER_HEAD).name("&f" + entry.getPlainTextName());
		String title = Government.title(entry.getUUID());
		icon.lore(title == null ? "&7Click to choose" : "&6" + title);
		return on ? icon.glint().lore("&aSelected") : icon;
	}

	@Override
	protected void clicked(ServerPlayer entry, ClickType click) {
		if (picked == null) {
			onPick.accept(entry);
			return;
		}
		if (!picked.remove(entry.getUUID())) {
			picked.add(entry.getUUID());
		}
		refresh();
	}

	@Override
	protected void draw() {
		super.draw();
		if (actionIcon != null && action != null) {
			set((getHeight() - 1) * 9 + 6, actionIcon, action);
		}
	}
}
