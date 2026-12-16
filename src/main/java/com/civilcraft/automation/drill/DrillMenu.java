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
 * The one menu of every rig: the node slots, the beam slot, two fuel slots, the store and the buttons, with a line that says why
 * the rig is stopped. Its owner's team uses it as the owner does. The slots are real slots on the drill's own record, so nothing is held by the menu.
 */
final class DrillMenu extends Menu {
	private static final int BEAM_SLOT = 10;
	private static final int FUEL_FIRST = 12;
	private static final int STATUS = 14;
	private static final int POWER = 15;
	private static final int STONE = 16;
	private static final int OUT_FIRST = 18;
	private static final int NODE_FIRST = 1;

	private final LaserDrills.Rec rec;
	private final Container view;

	DrillMenu(ServerPlayer player, LaserDrills.Rec rec) {
		super(player, "&8" + rec.rig().title, 6);
		this.rec = rec;
		this.view = new HoldContainer(rec);
	}

	@Override
	protected void draw() {
		Rig rig = rec.rig();
		if (rig.takesBeam()) {
			set(9, Icon.of(Items.BLAZE_ROD).name("&eBeam").lore("&7One HPEBM goes in the slot beside this.", "&7Its mark sets speed, reach, the size",
				"&7of the cut and the hardest rock it cuts.", "&7It comes back out when you take it."));
			setSlot(BEAM_SLOT, new BeamSlot(view));
		} else {
			set(9, Icon.of(Items.COPPER_INGOT).name("&eBeam").lore("&7A small emitter is soldered in.", "&7It needs no HPEBM, only fuel."));
			set(BEAM_SLOT, Icon.of(Items.TRIPWIRE_HOOK).name("&7Built-in emitter").lore("&7Slow, short and narrow.", "&7It stops at hard rock."));
		}
		set(0, Icon.of(Items.CRAFTER).name("&eNodes").lore(nodeLore(rig)));
		for (int i = 0; i < Nodes.SLOTS; i++) {
			if (i < rig.nodeSlots) {
				setSlot(NODE_FIRST + i, new NodeSlot(view, HoldContainer.NODE + i));
			} else {
				set(NODE_FIRST + i, Icon.of(Items.IRON_BARS).name("&8No socket").lore("&7This rig has " + rig.nodeSlots + " node socket"
					+ (rig.nodeSlots == 1 ? "." : "s.")));
			}
		}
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
		Rig rig = rec.rig();
		DrillMark mark = rec.mark();
		Stop stop = rec.stop();
		List<String> lore = new ArrayList<>();
		lore.add(stop.text);
		if (mark != null) {
			Nodes.Effect fx = rec.fx();
			Bore bore = rig.bore(mark, fx);
			double rate = mark.rate() * rig.rateFactor * fx.rateFactor();
			lore.add("");
			lore.add((rig.takesBeam() ? "&7Mark &f" + mark.mark() + " &8| " : "") + "&7Rate &f" + Txt.num(Math.round(rate)) + " &7work a second");
			lore.add(switch (rig.shape) {
				case TUNNEL -> "&7Tunnel &f" + bore.width() + " wide, " + bore.height() + " high, " + bore.reach() + " long";
				case PIT -> "&7Pit &f" + bore.width() + " by " + bore.width() + ", " + bore.reach() + " layers deep";
				case SEAM -> "&7Reads &f" + bore.reach() / 2 + " blocks &7round itself for ore";
			});
			lore.add("&7Done &f" + rec.depth + "&7 of &f" + bore.reach() + (rig.oreOnly() ? "&7 layers of the cube" : rig.shape == Rig.Shape.PIT ? "&7 layers" : "&7 slices"));
			lore.add("&7Hardest rock &f" + new String[] {"any", "stone tools", "iron tools", "diamond tools", "anything"}[Math.min(4, mark.tier())]);
			int fortune = fx.silk() ? 0 : fx.fortuneLevel() + rig.innateFortune;
			if (fortune > 0 || fx.silk() || fx.smelts() || fx.doubling() > 0 || fx.insight()) {
				lore.add("&7Ore &f" + String.join(", ", effects(fx, fortune)));
			}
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

	private static List<String> effects(Nodes.Effect fx, int fortune) {
		List<String> out = new ArrayList<>();
		if (fx.silk()) {
			out.add("lifted whole");
		}
		if (fortune > 0) {
			out.add("Fortune " + fortune);
		}
		if (fx.smelts()) {
			out.add("smelted");
		}
		if (fx.doubling() > 0) {
			out.add(Math.round(fx.doublingChance() * 100) + "% doubled");
		}
		if (fx.insight()) {
			out.add("Mining XP");
		}
		return out;
	}

	private static List<String> nodeLore(Rig rig) {
		List<String> lore = new ArrayList<>();
		lore.add("&7Nodes tune the rig. It has &f" + rig.nodeSlots + "&7 socket" + (rig.nodeSlots == 1 ? "." : "s."));
		if (rig.innateFortune > 0) {
			lore.add("&7It has Fortune " + rig.innateFortune + " of its own.");
		}
		for (Nodes.Node node : Nodes.all()) {
			lore.add("&8- &f" + node.name() + " &7" + node.does() + (node.most() > 1 ? " &8(up to " + node.most() + ")" : ""));
		}
		return lore;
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

	/** A node goes in one to a socket. */
	private static final class NodeSlot extends Slot {
		NodeSlot(Container container, int index) {
			super(container, index, 0, 0, Slot.Section.CONTAINER);
		}

		@Override
		public boolean mayPlace(ItemStack stack) {
			return Nodes.of(CustomItems.idOf(stack)) != null;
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
