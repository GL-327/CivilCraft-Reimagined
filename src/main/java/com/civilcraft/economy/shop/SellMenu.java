package com.civilcraft.economy.shop;

import com.civilcraft.core.gui.Icon;
import com.civilcraft.core.gui.Menu;
import com.civilcraft.core.text.Txt;
import com.civilcraft.economy.Coins;
import com.civilcraft.politics.Taxes;
import eu.pb4.sgui.api.ClickType;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Prediction;
import net.minecraft.world.Container;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

/**
 * {@code /sell}: a crate to put goods in, with a live total and a button that sells them. Whatever is still in the
 * crate when the menu closes, for any reason, goes back to the player.
 */
final class SellMenu extends Menu {
	private static final int FIRST = 9;
	private static final int SIZE = 36;

	private final SimpleContainer crate = new SimpleContainer(SIZE) {
		@Override
		public void setChanged() {
			super.setChanged();
			if (!closed) {
				drawButton();
			}
		}
	};
	private boolean closed;
	private int lastClick = -100;

	private SellMenu(ServerPlayer player) {
		super(player, "&8Hand in goods", 6);
	}

	static void open(ServerPlayer player) {
		new SellMenu(player).open();
	}

	@Override
	protected void draw() {
		for (int i = 0; i < SIZE; i++) {
			setSlot(FIRST + i, new CrateSlot(crate, i));
		}
		set(4, Icon.of(Items.BARREL).name("&6Hand in goods").lore("&7Put in what you want to sell.", "&7The total updates as you go.",
			"&7Anything left here comes back to you.", "", "&8Plain items only: nothing renamed,", "&8enchanted, worn or holding items."));
		set(bottom(2), Icon.of(Items.CLOCK).name("&eRecent sales").lore("&7Take back something you sold"), () -> RecentSalesMenu.open(player));
		set(bottom(6), Icon.of(Items.CHEST).name("&eAdd from your pack")
			.lore("&7Moves everything the stores buy", "&7out of your pack into the crate.", "&8Click: leave the hotbar alone", "&8Shift click: hotbar too"), this::fill);
		drawButton();
	}

	private void drawButton() {
		List<Selling.Line> lines = Selling.quote(player.getUUID(), crate, Selling.plan(crate, 0, SIZE, null, Integer.MAX_VALUE));
		if (lines.isEmpty()) {
			set(bottom(4), Icon.of(Items.HOPPER).name("&7Nothing to hand in yet").lore("&8Put goods in the crate above."));
			return;
		}
		long gross = Selling.total(lines);
		List<String> lore = new ArrayList<>(Selling.summary(lines, 8));
		lore.add("");
		lore.add("&7Total &6" + Txt.num(gross) + " &8(less " + Txt.num(Taxes.amount(player.getUUID(), gross, Taxes.Kind.SHOP_SELL)) + " tax)");
		lore.add("&7Purse &6" + Txt.num(Coins.purse(player.getUUID())));
		lore.add("");
		lore.add("&eClick to sell");
		set(bottom(4), Icon.of(Items.EMERALD).name("&aSell for &6" + Txt.num(gross) + " &acoins").lore(lore), this::sellAll);
	}

	private boolean settle() {
		if (closed || player.tickCount - lastClick < 2) {
			return false;
		}
		lastClick = player.tickCount;
		return true;
	}

	private void sellAll() {
		if (!settle()) {
			return;
		}
		Selling.report(player, Selling.sell(player, crate, Selling.plan(crate, 0, SIZE, null, Integer.MAX_VALUE)));
		drawButton();
	}

	/** Moves sellable stacks from the pack into the crate. Each one leaves its slot before it goes in, and what does not fit goes back. */
	private void fill(ClickType click) {
		if (!settle()) {
			return;
		}
		Inventory inventory = player.getInventory();
		int moved = 0;
		for (int slot = click.shift ? 0 : Selling.HOTBAR; slot < Inventory.INVENTORY_SIZE; slot++) {
			if (Selling.sellableId(inventory.getItem(slot)) == null) {
				continue;
			}
			ItemStack taken = inventory.removeItemNoUpdate(slot);
			ItemStack rest = crate.addItem(taken);
			moved += taken.getCount() - rest.getCount();
			if (!rest.isEmpty()) {
				inventory.setItem(slot, rest);
			}
		}
		inventory.setChanged();
		if (moved == 0) {
			Selling.fail(player, "Nothing in your pack the stores buy, or the crate is full.");
		}
		drawButton();
	}

	@Override
	public void onOpen() {
		// Back from Recent sales opens this menu again; the crate was emptied when it closed.
		closed = false;
		super.onOpen();
	}

	@Override
	public void onRemoved() {
		// Runs on every way out, including disconnects and the player dying, and may run more than once.
		closed = true;
		for (int i = 0; i < crate.getContainerSize(); i++) {
			ItemStack left = crate.removeItemNoUpdate(i);
			if (left.isEmpty()) {
				continue;
			}
			boolean gone = player.hasDisconnected() || player.isRemoved() && player.getRemovalReason() != Entity.RemovalReason.CHANGED_DIMENSION;
			if (gone) {
				player.drop(left, false, Prediction.SERVER_ONLY);
			} else {
				player.getInventory().placeItemBackInInventory(left, Prediction.SERVER_ONLY);
			}
		}
	}

	/** A crate slot only takes what the stores would buy. */
	private static final class CrateSlot extends Slot {
		CrateSlot(Container container, int index) {
			super(container, index, 0, 0, Slot.Section.CONTAINER);
		}

		@Override
		public boolean mayPlace(ItemStack stack) {
			return Selling.sellableId(stack) != null;
		}
	}
}
