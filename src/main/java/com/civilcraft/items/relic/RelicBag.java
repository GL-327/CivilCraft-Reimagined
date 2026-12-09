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

/** The relic bag: a saved list of relic ids per player and the menu to put relics in and take them out. */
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
			super(player, "&8Relic Bag");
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
				new Tab<>(Icon.of(Items.ECHO_SHARD).name("&dIn the bag &7(" + data.relics.size() + "/" + data.slots + ")")
					.lore("&7Click a relic to take it out"), Cell::inBag),
				new Tab<>(Icon.of(Items.CHEST).name("&eIn your inventory &7(" + carried().size() + ")")
					.lore("&7Click a relic to put it in the bag"), cell -> !cell.inBag()));
		}

		@Override
		protected Icon icon(Cell cell) {
			if (!cell.inBag()) {
				return Icon.of(player.getInventory().getItem(cell.index())).lore("&eClick to put in the bag");
			}
			String id = Profiles.of(player).get(KEY).relics.get(cell.index());
			CustomItem relic = CustomItems.find(id);
			if (relic == null) {
				// A relic this version no longer has. Drawing it would crash the bag, so show what it was.
				return Icon.of(Items.BARRIER).name("&cUnknown relic").lore("&7" + id + " no longer exists.", "&eClick to clear the slot");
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
		protected String emptyText() {
			return "&7No relics here";
		}

		@Override
		protected void draw() {
			super.draw();
			Data data = Profiles.of(player).get(KEY);
			set(4, Icon.of(Items.PAPER).name("&6Relic Bag &7(" + data.relics.size() + "/" + data.slots + ")")
				.lore("&7Each relic counts once, whatever", "&7is in the bag.", "&7More slots: the Relic Curator at the Capitol."));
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
			Profile profile = Profiles.of(player);
			Data data = profile.get(KEY);
			ItemStack stack = player.getInventory().getItem(inventorySlot);
			CustomItem item = CustomItems.of(stack);
			if (item == null || item.kind() != ItemKind.RELIC) {
				refresh();
				return;
			}
			if (data.relics.size() >= data.slots) {
				Txt.actionBar(player, "&cThe bag is full");
			} else {
				stack.shrink(1);
				data.relics.add(item.id());
				Records.relicEquipped(player);
				changed(profile);
			}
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

		/** Clears a slot that holds a relic the game no longer knows. */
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
		MainMenu.add(23, Icon.of(Items.ECHO_SHARD).name("&dRelic Bag").lore("&7Charms and amulets that", "&7work from your bag"), RelicBag::open);
		CommandRegistrationCallback.EVENT.register((dispatcher, context, selection) ->
			dispatcher.register(Commands.literal("relics").executes(c -> {
				open(c.getSource().getPlayerOrException());
				return 1;
			})));
		RelicCurator.init();
	}

	public static void open(ServerPlayer player) {
		new BagMenu(player).open();
	}

	public static int slots(ServerPlayer player) {
		return Profiles.of(player).get(KEY).slots;
	}

	/** Grows the bag to the given step's size; the curator checks the requirements and takes the coins first. */
	static void growTo(ServerPlayer player, int slots) {
		Profile profile = Profiles.of(player);
		profile.get(KEY).slots = slots;
		profile.markDirty();
	}
}
