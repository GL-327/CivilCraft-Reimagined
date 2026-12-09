package com.civilcraft.core.admin;

import com.civilcraft.core.Tasks;
import com.civilcraft.core.gui.Icon;
import com.civilcraft.core.gui.Layout;
import com.civilcraft.core.gui.Menu;
import java.util.List;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.Items;
import org.jspecify.annotations.Nullable;

/**
 * A screen of buttons, set out like the player hub: centred rows of up to five and pages when there are more than
 * twenty. The middle of the top bar can carry a heading.
 */
class Board extends Menu {
	record Button(Icon icon, Runnable onClick) {
	}

	/** Buttons on one page. */
	private static final int PAGE = 4 * Layout.PER_ROW;
	/** The middle of the top bar. */
	private static final int HEADING = 4;
	/**
	 * The second half of a double click lands on whatever screen the first half put up, because a chest keeps the
	 * cursor where it was. A click this many ticks or fewer after a screen is drawn is taken for that second half and dropped.
	 */
	static final int SETTLE = 6;

	private final @Nullable Icon heading;
	private final List<Button> buttons;
	private int page;
	private long drawn;

	Board(ServerPlayer player, String title, @Nullable Icon heading, List<Button> buttons) {
		super(player, title, Layout.rows(Math.min(buttons.size(), PAGE)) + 2);
		this.heading = heading;
		this.buttons = List.copyOf(buttons);
	}

	/** What the middle of the top bar shows, or null to leave it bare. */
	protected @Nullable Icon heading() {
		return heading;
	}

	@Override
	protected void draw() {
		drawn = Tasks.tick();
		int from = page * PAGE;
		int[] slots = Layout.grid(1, Math.min(buttons.size() - from, PAGE));
		for (int i = 0; i < slots.length; i++) {
			Button button = buttons.get(from + i);
			set(slots[i], button.icon(), () -> click(button));
		}
		if (buttons.isEmpty()) {
			set(Layout.row(1, 1)[0], Icon.of(Items.COBWEB).name("&7Nothing here"));
		}
		Icon top = heading();
		if (top != null) {
			set(HEADING, top);
		}
		// More buttons than one screen holds: the bottom bar turns the page.
		if (page > 0) {
			set(bottom(2), Icon.of(Items.ARROW).name("&ePrevious page"), () -> turn(-1));
		}
		if (from + PAGE < buttons.size()) {
			set(bottom(6), Icon.of(Items.ARROW).name("&eNext page"), () -> turn(1));
		}
	}

	private void click(Button button) {
		if (Tasks.tick() - drawn > SETTLE) {
			button.onClick().run();
		}
	}

	private void turn(int delta) {
		page += delta;
		refresh();
	}
}
