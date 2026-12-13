package com.civilcraft.items.relic;

import com.civilcraft.core.gui.Icon;
import com.civilcraft.core.gui.MainMenu;
import com.civilcraft.core.gui.PagedMenu;
import com.civilcraft.core.player.Profile;
import com.civilcraft.core.player.ProfileKey;
import com.civilcraft.core.player.Profiles;
import com.civilcraft.core.text.Txt;
import com.civilcraft.items.CustomItem;
import com.civilcraft.items.CustomItems;
import com.civilcraft.items.ItemKind;
import com.civilcraft.items.station.StationItems;
import com.civilcraft.records.Records;
import com.civilcraft.stats.PlayerStats;
import eu.pb4.sgui.api.ClickType;
import java.util.ArrayList;
import java.util.List;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.minecraft.commands.Commands;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

/**
 * The Accessory / Relic Bag: stores talismans, charms and relics so all their stats and passives work
 * without taking up inventory slots. Supports {@code /bag}, {@code /accessories}, {@code /talismans},
 * {@code /relics}, right-clicking a relic in hand, bottom-inventory quick deposit and direct slot expansion.
 */
public final class RelicBag {
	public static final class Data {
		public int slots = Slots.START;
		public List<String> relics = new ArrayList<>();
	}

	static final ProfileKey<Data> KEY = ProfileKey.of("relics", Data.class, Data::new);

	/** One relic in the list: a place in the bag, or an inventory slot holding a relic that could go in. */
	private record Cell(boolean inBag, int index) {
	}

	private static final class BagMenu extends PagedMenu<Cell> {
		BagMenu(ServerPlayer player) {
			super(player, "&8Accessory / Relic Bag");
			// Clicks on the player's own inventory only reach onClick while it is locked. Without this a talisman clicked there never went in.
			setLockPlayerInventory(true);
		}

		@Override
		protected List<Cell> entries() {
			List<Cell> cells = new ArrayList<>();
			Data data = Profiles.of(player).get(KEY);
			for (int i = 0; i < data.relics.size(); i++) {
				cells.add(new Cell(true, i));
			}
			for (int slot : carried()) {
				cells.add(new Cell(false, slot));
			}
			return cells;
		}

		@Override
		protected List<Tab<Cell>> tabs() {
			Data data = Profiles.of(player).get(KEY);
			return List.of(
				new Tab<>(Icon.of(Items.ECHO_SHARD).name("&dEquipped Accessories &7(" + data.relics.size() + "/" + data.slots + ")")
					.lore("&7Active charms & talismans.", "&eClick one to take it out."), Cell::inBag),
				new Tab<>(Icon.of(Items.CHEST).name("&eIn your inventory &7(" + carried().size() + ")")
					.lore("&7Click any charm or talisman to equip it", "&7(or click directly in your inventory below!)"), cell -> !cell.inBag()));
		}

		@Override
		protected Icon icon(Cell cell) {
			if (!cell.inBag()) {
				return Icon.of(player.getInventory().getItem(cell.index())).lore("&aClick to put in Accessory Bag");
			}
			String id = Profiles.of(player).get(KEY).relics.get(cell.index());
			CustomItem relic = CustomItems.find(id);
			if (relic == null) {
				return Icon.of(Items.BARRIER).name("&cUnknown accessory").lore("&7" + id + " no longer exists.", "&eClick to clear the slot");
			}
			return Icon.of(CustomItems.stack(relic.id(), 1)).lore("&eClick to take out");
		}

		@Override
		protected void clicked(Cell cell, ClickType click) {
			List<String> relics = Profiles.of(player).get(KEY).relics;
			if (!cell.inBag()) {
				put(cell.index());
			} else if (cell.index() < relics.size() && CustomItems.find(relics.get(cell.index())) == null) {
				discard(cell.index());
			} else {
				take(cell.index());
			}
		}

		@Override
		public boolean onClick(int index, ClickType type, net.minecraft.world.inventory.ContainerInput action, eu.pb4.sgui.api.elements.GuiElement element) {
			if (index >= getSize()) {
				// Bottom player inventory click: deposit a relic/talisman straight into the Accessory Bag!
				int rel = index - getSize();
				int invSlot = rel < 27 ? rel + 9 : rel - 27;
				if (invSlot >= 0 && invSlot < 36) {
					CustomItem item = CustomItems.of(player.getInventory().getItem(invSlot));
					if (item != null && item.kind() == ItemKind.RELIC) {
						put(invSlot);
						return true;
					}
				}
			}
			return super.onClick(index, type, action, element);
		}

		@Override
		protected String emptyText() {
			return "&7No accessories here yet";
		}

		@Override
		protected void draw() {
			super.draw();
			Data data = Profiles.of(player).get(KEY);
			set(4, Icon.of(Items.BUNDLE).name("&dAccessory / Relic Bag &7(" + data.relics.size() + "/" + data.slots + ")")
				.lore("&7Every unique talisman, charm and relic", "&7inside this bag gives its full stats!",
					"&7Click any talisman in your inventory", "&7below to deposit it straight in."));
			Slots.Step next = Slots.next(data.slots);
			if (next != null) {
				set(6, Icon.of(Items.EMERALD).name("&aExpand Bag Slots &7(-> " + next.slots() + ")")
					.lore("&7Cost: &6" + Txt.num(next.cost()) + " coins", "&7Click to open Slot Upgrades"),
					() -> RelicCurator.open(player));
			}
		}

		/** Inventory slots holding relics. */
		private List<Integer> carried() {
			List<Integer> slots = new ArrayList<>();
			for (int i = 0; i < player.getInventory().getContainerSize(); i++) {
				CustomItem item = CustomItems.of(player.getInventory().getItem(i));
				if (item != null && item.kind() == ItemKind.RELIC) {
					slots.add(i);
				}
			}
			return slots;
		}

		private void put(int inventorySlot) {
			quickDeposit(player, inventorySlot);
			refresh();
		}

		private void take(int index) {
			Profile profile = Profiles.of(player);
			Data data = profile.get(KEY);
			if (index < data.relics.size()) {
				StationItems.give(player, CustomItems.stack(data.relics.remove(index), 1));
				changed(profile);
			}
			refresh();
		}

		private void discard(int index) {
			Profile profile = Profiles.of(player);
			Data data = profile.get(KEY);
			if (index < data.relics.size() && CustomItems.find(data.relics.get(index)) == null) {
				data.relics.remove(index);
				changed(profile);
			}
			refresh();
		}

		private void changed(Profile profile) {
			profile.markDirty();
			PlayerStats.invalidate(player);
		}
	}

	private RelicBag() {
	}

	static void init() {
		MainMenu.add(14, Icon.of(Items.BUNDLE).name("&dAccessory / Relic Bag &7(/bag)")
			.lore("&7Store talismans, charms and relics", "&7for passive stats and perks!"), RelicBag::open);
		CommandRegistrationCallback.EVENT.register((dispatcher, context, selection) -> {
			for (String cmd : new String[] {"relics", "relic", "bag", "accessories", "accessory", "talismans", "talisman"}) {
				dispatcher.register(Commands.literal(cmd).executes(c -> {
					open(c.getSource().getPlayerOrException());
					return 1;
				}));
			}
		});
		RelicCurator.init();
	}

	public static void open(ServerPlayer player) {
		new BagMenu(player).open();
	}

	/** Deposits a relic from an inventory slot directly into the Accessory Bag; returns true on success. */
	public static boolean quickDeposit(ServerPlayer player, int inventorySlot) {
		Profile profile = Profiles.of(player);
		Data data = profile.get(KEY);
		ItemStack stack = player.getInventory().getItem(inventorySlot);
		CustomItem item = CustomItems.of(stack);
		if (item == null || item.kind() != ItemKind.RELIC) {
			return false;
		}
		if (data.relics.size() >= data.slots) {
			Txt.actionBar(player, "&cAccessory Bag is full (" + data.relics.size() + "/" + data.slots + ")! Expand slots inside /bag.");
			return false;
		}
		stack.shrink(1);
		data.relics.add(item.id());
		Records.relicEquipped(player);
		profile.markDirty();
		PlayerStats.invalidate(player);
		Txt.actionBar(player, "&dEquipped &f" + item.name() + " &din Accessory Bag (" + data.relics.size() + "/" + data.slots + ")");
		return true;
	}

	public static int slots(ServerPlayer player) {
		return Profiles.of(player).get(KEY).slots;
	}

	static void growTo(ServerPlayer player, int slots) {
		Profile profile = Profiles.of(player);
		profile.get(KEY).slots = slots;
		profile.markDirty();
	}
}
