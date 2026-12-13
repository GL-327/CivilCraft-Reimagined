package com.civilcraft.core.gui;

import eu.pb4.sgui.api.ClickType;
import java.util.List;
import java.util.function.Consumer;
import java.util.function.Function;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.Items;
import org.jspecify.annotations.Nullable;

/** Searchable online-player picker GUI usable by settlements, parties and other social features. */
public final class PlayerPicker extends PagedMenu<ServerPlayer> {
	private final List<ServerPlayer> options;
	private final Function<ServerPlayer, List<String>> lore;
	private final Consumer<ServerPlayer> onPick;
	private final @Nullable Runnable onBack;

	private PlayerPicker(ServerPlayer player, String title, List<ServerPlayer> options, Function<ServerPlayer, List<String>> lore,
		Consumer<ServerPlayer> onPick, @Nullable Runnable onBack) {
		super(player, title);
		this.options = options;
		this.lore = lore;
		this.onPick = onPick;
		this.onBack = onBack;
	}

	public static void choose(ServerPlayer player, String title, List<ServerPlayer> options, Function<ServerPlayer, List<String>> lore,
		Consumer<ServerPlayer> onPick, @Nullable Runnable onBack) {
		new PlayerPicker(player, title, options, lore, onPick, onBack).open();
	}

	@Override
	protected boolean searchable() {
		return true;
	}

	@Override
	protected String searchText(ServerPlayer entry) {
		return entry.getPlainTextName();
	}

	@Override
	protected List<ServerPlayer> entries() {
		return options;
	}

	@Override
	protected Icon icon(ServerPlayer entry) {
		return Icon.of(Items.PLAYER_HEAD).name("&f" + entry.getPlainTextName()).lore(lore.apply(entry));
	}

	@Override
	protected void clicked(ServerPlayer entry, ClickType click) {
		onPick.accept(entry);
	}

	@Override
	protected void draw() {
		super.draw();
		if (onBack != null) {
			set(45, Icon.of(Items.ARROW).name("&7Back"), onBack);
		}
		if (options.isEmpty()) {
			set(22, Icon.of(Items.BARRIER).name("&7No eligible players online").lore("&8Players who are online and not in a", "&8settlement will appear here."));
		}
	}
}
