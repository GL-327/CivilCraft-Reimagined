package com.civilcraft.core.gui;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.Items;

/** A yes/no menu. Cancel returns to the menu it was opened from, if any. */
public final class Confirm extends Menu {
	private final Icon summary;
	private final Runnable onYes;

	private Confirm(ServerPlayer player, String title, Icon summary, Runnable onYes) {
		super(player, title, 3);
		this.summary = summary;
		this.onYes = onYes;
	}

	public static void ask(ServerPlayer player, String title, Icon summaryIcon, Runnable onYes) {
		new Confirm(player, title, summaryIcon, onYes).open();
	}

	@Override
	protected boolean cornerButtons() {
		return false;
	}

	@Override
	protected void draw() {
		set(4, summary);
		set(11, Icon.of(Items.CONCRETE.lime()).name("&a&lConfirm"), () -> {
			close();
			onYes.run();
		});
		set(15, Icon.of(Items.CONCRETE.red()).name("&c&lCancel"), () -> back());
	}
}
