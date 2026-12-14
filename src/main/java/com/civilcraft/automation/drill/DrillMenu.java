package com.civilcraft.automation.drill;

import com.civilcraft.core.gui.Icon;
import com.civilcraft.core.gui.Menu;
import com.civilcraft.core.text.Txt;
import com.civilcraft.core.Tasks;
import com.civilcraft.items.CustomItems;
import com.civilcraft.gather.Gathering;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Container;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

/**
 * The one menu of a Laser Drill: the beam slot, two fuel slots, the store and the buttons, with a line that says why the drill
 * is stopped. The slots are real slots on the drill's own record, so nothing is held by the menu.
 */
final class DrillMenu extends Menu {
	private static final int BEAM_SLOT = 10;
	private static final int FUEL_FIRST = 12;
	private static final int STATUS = 14;
	private static final int POWER = 15;
	private static final int STONE = 16;
	private static final int OUT_FIRST = 18;

	private final LaserDrills.Rec rec;
	private final Container view;

	DrillMenu(ServerPlayer player, LaserDrills.Rec rec) {
		super(player, "&8Laser Drill", 6);
		this.rec = rec;
		this.view = new HoldContainer(rec);
	}

	@Override
	protected void draw() {
		set(9, Icon.of(Items.BLAZE_ROD).name("&eBeam").lore("&7One HPEBM goes in the slot beside this.", "&7Its mark sets speed, reach, the width", "&7of the tunnel and the hardest rock it cuts.",
			"&7It comes back out when you take it."));
		setSlot(BEAM_SLOT, new BeamSlot(view));
		set(11, Icon.of(Items.COAL).name("&eFuel").lore(fuelLore()));
		for (int i = 0; i < HoldContainer.FUEL_SLOTS; i++) {
			setSlot(FUEL_FIRST + i, new FuelSlot(view, HoldContainer.FUEL + i));
		}
		for (int i = 0; i < LaserDrills.OUT_SLOTS; i++) {
			setSlot(OUT_FIRST + i, new OutSlot(view, HoldContainer.OUT + i));
		}
		set(bottom(4), Icon.of(Items.HOPPER).name("&eTake everything").lore("&7Moves the whole store to your pack."), this::takeAll);
		drawLive();
	}

	/** The parts that change while the menu is open. */
	private void drawLive() {
		DrillMark mark = DrillMark.of(Stacks.idOf(rec.beam));
		Stop stop = rec.stop();
		List<String> lore = new ArrayList<>();
		lore.add(stop.text);
		if (mark != null) {
			lore.add("");
			lore.add("&7Mark &f" + mark.mark() + " &8| &7Rate &f" + Txt.num(mark.rate()) + " &7work a second");
			lore.add("&7Tunnel &f" + mark.width() + " wide, " + mark.height() + " high, " + mark.reach() + " long");
			lore.add("&7Done &f" + rec.depth + "&7 of &f" + mark.reach() + "&7 slices");
			lore.add("&7Hardest rock &f" + new String[] {"any", "stone tools", "iron tools", "diamond tools"}[Math.min(3, mark.tier())]);
			int cap = Power.capacity(mark);
			lore.add("&7Emitter charge &f" + Math.round(100.0 * Math.min(rec.power.charge, cap) / cap) + "%");
			lore.add(rec.power.burn > 0 ? "&7Fuel burning &f" + Txt.time(rec.power.burn / 20) : "&7No fuel burning");
		}
		set(STATUS, Icon.of(stop.running() ? Items.EMERALD : Items.REDSTONE).name("&bStatus").lore(lore));
		set(POWER, Icon.of(rec.on ? Items.REDSTONE_TORCH : Items.LEVER).name(rec.on ? "&aSwitched on" : "&cSwitched off")
			.lore("&7Click to switch it " + (rec.on ? "off" : "on") + "."), () -> {
			rec.on = !rec.on;
			LaserDrills.changed();
			drawLive();
		});
		set(STONE, Icon.of(rec.keepStone ? Items.COBBLESTONE : Items.GRAVEL).name(rec.keepStone ? "&aKeeping stone" : "&7Throwing stone away")
			.lore("&7Only ore is kept when this is off.", "&7Click to change."), () -> {
			rec.keepStone = !rec.keepStone;
			LaserDrills.changed();
			drawLive();
		});
	}

	private static List<String> fuelLore() {
		List<String> lore = new ArrayList<>();
		lore.add("&7Fuel keeps the drill running past the");
		lore.add("&7emitter's own short burst.");
		for (String id : DrillFuel.ids()) {
			ItemStack stack = CustomItems.resolve(id, 1);
			lore.add("&8- &f" + stack.getHoverName().getString() + " &7burns &f" + Txt.time(DrillFuel.burnTicks(id) / 20));
		}
		return lore;
	}

	private void takeAll() {
		int moved = 0;
		for (int slot = 0; slot < rec.out.size(); slot++) {
			String key = rec.out.key(slot);
			int count = rec.out.take(slot, Integer.MAX_VALUE);
			if (key != null && count > 0) {
				Gathering.give(player, Stacks.of(key, count));
				moved += count;
			}
		}
		LaserDrills.changed();
		Txt.actionBar(player, moved == 0 ? "&7The store is empty." : "&aTook " + moved + " items.");
	}

	@Override
	public void onTick() {
		super.onTick();
		if (Tasks.tick() % 10 == 0) {
			drawLive();
		}
	}

	/** Only an HPEBM goes in, one at a time. */
	private static final class BeamSlot extends Slot {
		BeamSlot(Container container) {
			super(container, HoldContainer.BEAM, 0, 0, Slot.Section.CONTAINER);
		}

		@Override
		public boolean mayPlace(ItemStack stack) {
			return DrillMark.of(CustomItems.idOf(stack)) != null;
		}

		@Override
		public int getMaxStackSize() {
			return 1;
		}
	}

	private static final class FuelSlot extends Slot {
		FuelSlot(Container container, int index) {
			super(container, index, 0, 0, Slot.Section.CONTAINER);
		}

		@Override
		public boolean mayPlace(ItemStack stack) {
			return DrillFuel.burnTicks(CustomItems.idOf(stack)) > 0;
		}
	}

	/** The store is taken from, never put into. */
	private static final class OutSlot extends Slot {
		OutSlot(Container container, int index) {
			super(container, index, 0, 0, Slot.Section.CONTAINER);
		}

		@Override
		public boolean mayPlace(ItemStack stack) {
			return false;
		}
	}
}
