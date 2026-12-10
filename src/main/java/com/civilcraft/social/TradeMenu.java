package com.civilcraft.social;

import com.civilcraft.core.Tasks;
import com.civilcraft.core.gui.Icon;
import com.civilcraft.core.gui.Menu;
import com.civilcraft.core.text.Txt;
import com.civilcraft.economy.Coins;
import eu.pb4.sgui.api.ClickType;
import eu.pb4.sgui.api.elements.GuiElement;
import eu.pb4.sgui.api.elements.SimpleGuiElement;
import java.util.List;
import net.minecraft.core.component.DataComponents;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.inventory.ContainerInput;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.ResolvableProfile;
import org.jspecify.annotations.Nullable;

/**
 * One person's view of a trade: their half on the left, the other half on the right. Every click is handled here and nothing
 * is ever picked up: the player inventory is locked, a click on one of your stacks puts the whole stack in, and a click on
 * one of your goods takes it back. Clicks closer together than {@link #CLICK_GAP} ticks are ignored.
 */
final class TradeMenu extends Menu {
	static final int CLICK_GAP = 3;
	private static final int SIZE = 54;
	private static final long[] STEPS = {1, 10, 100, 1_000, 10_000, 100_000, 1_000_000};
	private static final List<String> STEP_NAMES = List.of("1", "10", "100", "1k", "10k", "100k", "1m");
	private static final int MY_COINS = 39;
	private static final int THEIR_COINS = 41;
	private static final int CALL_OFF = 45;
	private static final int MY_SIGN = 47;
	private static final int STATUS = 49;
	private static final int THEIR_SIGN = 51;
	private static final int HELP = 53;

	private final Trades.Live live;
	private final int side;
	private int step = 3;
	private long lastClick = Long.MIN_VALUE / 2;
	private boolean ending;

	TradeMenu(ServerPlayer player, Trades.Live live, int side) {
		super(player, "&8Trading with " + live.names[1 - side], 6);
		this.live = live;
		this.side = side;
		// Every click in the player's own inventory comes to this menu instead of moving anything.
		setLockPlayerInventory(true);
	}

	/** Closes the menu without calling the trade off, for when the trade has already ended. */
	void end() {
		ending = true;
		if (isOpen()) {
			close();
		}
	}

	@Override
	protected boolean framed() {
		return false;
	}

	@Override
	protected void draw() {
		Deal deal = live.deal;
		int other = 1 - side;
		fill(Icon.filler());
		for (int row = 1; row <= 4; row++) {
			set(row * 9 + 4, Icon.of(Items.STAINED_GLASS_PANE.black()).name("&r"));
		}
		set(0, head(getPlayer(), "&fYou", deal.signed(side)));
		ServerPlayer them = Tasks.server().getPlayerList().getPlayer(deal.player(other));
		set(8, head(them, "&f" + live.names[other], deal.signed(other)));
		for (int i = 0; i < Deal.SLOTS; i++) {
			int mine = goodsSlot(i, false), theirs = goodsSlot(i, true);
			ItemStack own = deal.shown(side, i);
			if (own.isEmpty()) {
				clearSlot(mine);
				leaveEmpty(mine);
			} else {
				int index = i;
				setSlot(mine, new SimpleGuiElement(own, (slot, type, action, gui) -> Trades.withdraw(getPlayer(), live, side, index)));
			}
			ItemStack shown = deal.shown(other, i);
			if (shown.isEmpty()) {
				clearSlot(theirs);
				leaveEmpty(theirs);
			} else {
				setSlot(theirs, new SimpleGuiElement(shown, GuiElement.EMPTY_CALLBACK));
			}
		}
		drawCoins(deal, other);
		drawSigns(deal, other);
	}

	private void drawCoins(Deal deal, int other) {
		long mine = deal.coins(side);
		long purse = Coins.purse(getPlayer().getUUID());
		long by = STEPS[step];
		cycle(36, Icon.of(Items.COMPARATOR), "Step", STEP_NAMES, step, chosen -> {
			step = chosen;
			refresh();
		});
		set(37, Icon.of(Items.CONCRETE.lime()).name("&aAdd " + Txt.num(by)).lore("&7Puts more of your coins in."),
			() -> Trades.setCoins(getPlayer(), live, side, Math.addExact(mine, by)));
		set(38, Icon.of(Items.CONCRETE.red()).name("&cTake off " + Txt.num(by)).lore("&7Takes some of your coins back out."),
			() -> Trades.setCoins(getPlayer(), live, side, Math.max(0, mine - by)));
		set(MY_COINS, coinIcon(mine).name("&6Your coins: " + Txt.num(mine))
			.lore("&7In your purse: &6" + Txt.num(purse), "", "&eShift click: put in all you hold", "&eRight click: take them all out"),
			type -> {
				if (type.shift) {
					Trades.setCoins(getPlayer(), live, side, purse);
				} else if (type.isRight) {
					Trades.setCoins(getPlayer(), live, side, 0);
				}
			});
		set(THEIR_COINS, coinIcon(deal.coins(other)).name("&6" + live.names[other] + "'s coins: " + Txt.num(deal.coins(other)))
			.lore("&7What " + live.names[other] + " puts in."));
	}

	private void drawSigns(Deal deal, int other) {
		set(CALL_OFF, Icon.of(Items.BARRIER).name("&cCall it off").lore("&7Everything goes back to its owner."), () -> {
			ServerPlayer player = getPlayer();
			if (Trades.of(player.getUUID()) == live) {
				Trades.cancel(player);
			}
		});
		Icon mySign = deal.signed(side)
			? Icon.of(Items.WRITABLE_BOOK).name("&aYou signed").lore("&7Click to take your name off.").glint()
			: Icon.of(Items.FEATHER).name("&eSign").lore("&7Sign when both halves look right.", "&7Any change takes both names off.");
		set(MY_SIGN, mySign, () -> Trades.sign(getPlayer(), live, side));
		int left = deal.countdown();
		Icon status = left > 0
			? Icon.of(Items.CLOCK).name("&aBooking in " + Math.max(1, (left + 19) / 20)).lore("&7Change anything to stop it.").count((left + 19) / 20).glint()
			: Icon.of(Items.CLOCK).name("&7Waiting for both to sign")
				.lore("&7When both sign, the trade books", "&7itself 3 seconds later.");
		set(STATUS, status);
		set(THEIR_SIGN, deal.signed(other)
			? Icon.of(Items.WRITABLE_BOOK).name("&a" + live.names[other] + " signed").glint()
			: Icon.of(Items.PAPER).name("&7" + live.names[other] + " has not signed"));
		set(HELP, Icon.of(Items.BOOK).name("&eHow trading works").lore(
			"&7Click a stack in your inventory to put it in.",
			"&7Click one of your goods to take it back.",
			"&7Both of you sign. Three seconds later",
			"&7everything changes hands at once.",
			"&7Close this menu to call it off."));
	}

	/** Slot of goods index {@code i}: four across and three down, on the left for your half and the right for theirs. */
	static int goodsSlot(int i, boolean theirs) {
		return (1 + i / 4) * 9 + (theirs ? 5 : 0) + i % 4;
	}

	/** Goods index of a menu slot in your half, or -1. */
	static int goodsIndex(int slot) {
		int row = slot / 9, column = slot % 9;
		return row >= 1 && row <= 3 && column <= 3 ? (row - 1) * 4 + column : -1;
	}

	/** Inventory slot of a menu index past the chest: the main rows first, then the hotbar. -1 when it is not one. */
	static int inventorySlot(int index, int size) {
		int relative = index - size;
		if (relative < 0 || relative >= 36) {
			return -1;
		}
		return relative < 27 ? relative + 9 : relative - 27;
	}

	private static Icon coinIcon(long coins) {
		return Icon.of(coins >= 100_000 ? Items.GOLD_BLOCK : coins > 0 ? Items.GOLD_INGOT : Items.GOLD_NUGGET);
	}

	private static Icon head(@Nullable ServerPlayer player, String name, boolean signed) {
		ItemStack stack = new ItemStack(Items.PLAYER_HEAD);
		if (player != null) {
			stack.set(DataComponents.PROFILE, ResolvableProfile.createResolved(player.getGameProfile()));
		}
		return Icon.of(stack).name(name).lore(signed ? "&aSigned" : "&7Not signed yet");
	}

	@Override
	public boolean click(int index, ClickType type, ContainerInput action) {
		// Only plain clicks do anything. Drags, double clicks, number keys and drops are ignored outright.
		if (type.isDragging || type.numKey || type.isMiddle || type == ClickType.MOUSE_DOUBLE_CLICK || type == ClickType.DROP
			|| type == ClickType.CTRL_DROP || type == ClickType.MOUSE_LEFT_OUTSIDE || type == ClickType.MOUSE_RIGHT_OUTSIDE
			|| type == ClickType.UNKNOWN || !(type.isLeft || type.isRight)) {
			return true;
		}
		long now = Tasks.tick();
		if (now - lastClick < CLICK_GAP || Trades.of(getPlayer().getUUID()) != live || !live.deal.live()) {
			return true;
		}
		lastClick = now;
		return super.click(index, type, action);
	}

	@Override
	public boolean onClick(int index, ClickType type, ContainerInput action, @Nullable GuiElement element) {
		int inventory = inventorySlot(index, SIZE);
		if (inventory >= 0) {
			Trades.offer(getPlayer(), live, side, inventory);
		}
		return true;
	}

	@Override
	public void onRemoved() {
		if (!ending) {
			Trades.menuGone(live, getPlayer());
		}
	}
}
