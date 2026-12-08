package com.civilcraft.items.relic;

import com.civilcraft.core.gui.Icon;
import com.civilcraft.core.gui.MainMenu;
import com.civilcraft.core.gui.Menu;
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

	private static final int COLUMNS = 7;

	private static final class BagMenu extends Menu {
		BagMenu(ServerPlayer player) {
			super(player, "&8Relic Bag", 5);
		}

		@Override
		protected void draw() {
			Data data = Profiles.of(player).get(KEY);
			border(Icon.filler());
			set(4, Icon.of(Items.PAPER).name("&6Relic Bag &7(" + data.relics.size() + "/" + data.slots + ")")
				.lore("&7Each relic counts once, whatever", "&7is in the bag.", "&7More slots: the Relic Curator at the Capitol."));
			for (int i = 0; i < Slots.MAX; i++) {
				int slot = 9 + (i / COLUMNS) * 9 + 1 + i % COLUMNS;
				if (i >= data.slots) {
					set(slot, Icon.of(Items.STAINED_GLASS_PANE.red()).name("&cLocked").lore("&7Buy slots from the Relic Curator."));
				} else if (i < data.relics.size()) {
					CustomItem relic = CustomItems.find(data.relics.get(i));
					int index = i;
					if (relic == null) {
						// A relic this version no longer has. Drawing it would crash the bag, so show what it was.
						set(slot, Icon.of(Items.BARRIER).name("&cUnknown relic").lore("&7" + data.relics.get(i) + " no longer exists.", "&eClick to clear the slot"), () -> discard(index));
					} else {
						set(slot, Icon.of(CustomItems.stack(relic.id(), 1)).lore("&eClick to take out"), () -> take(index));
					}
				} else {
					set(slot, Icon.of(Items.STAINED_GLASS_PANE.gray()).name("&7Empty slot"));
				}
			}
			List<Integer> carried = carried();
			for (int i = 0; i < COLUMNS; i++) {
				int base = 36 + 1 + i;
				if (i < carried.size()) {
					int inventorySlot = carried.get(i);
					set(base, Icon.of(player.getInventory().getItem(inventorySlot)).lore("&eClick to put in the bag"), () -> put(inventorySlot));
				}
			}
			backButton(36);
			closeButton(44);
		}

		/** Inventory slots holding relics, first seven. */
		private List<Integer> carried() {
			List<Integer> slots = new ArrayList<>();
			for (int i = 0; i < player.getInventory().getContainerSize() && slots.size() < COLUMNS; i++) {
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
