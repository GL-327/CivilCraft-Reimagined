package com.civilcraft.core.admin.see;

import com.civilcraft.core.gui.Icon;
import com.civilcraft.core.gui.Menu;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

/**
 * A live view of a player's pack, armour and off hand that the admin can change. Every slot is a slot of the target's
 * own {@link net.minecraft.world.entity.player.Inventory}, so it shows what the player has right now and a change lands
 * on the player at once.
 */
final class InvView extends Menu {
	/** Inventory slots of the armour pieces, head first, and of the off hand. */
	private static final int[] ARMOUR = {39, 38, 37, 36};
	private static final EquipmentSlot[] ARMOUR_SLOT = {EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET};
	private static final int OFFHAND = 40;
	private static final int INFO = 8;

	private final ServerPlayer target;

	private InvView(ServerPlayer admin, ServerPlayer target) {
		super(admin, "&8Pack of " + target.getPlainTextName(), 6);
		this.target = target;
	}

	static void open(ServerPlayer admin, ServerPlayer target) {
		new InvView(admin, target).open();
		SeeViews.watch(target, admin);
	}

	/** Every slot is storage, so the panel is all slots. */
	@Override
	protected boolean framed() {
		return false;
	}

	@Override
	protected void draw() {
		for (int i = 0; i < ARMOUR.length; i++) {
			setSlot(i, new Worn(target, ARMOUR[i], ARMOUR_SLOT[i]));
		}
		setSlot(5, new Worn(target, OFFHAND, EquipmentSlot.OFFHAND));
		set(INFO, Icon.of(Items.PLAYER_HEAD).name("&f" + target.getPlainTextName())
			.lore("&7Top row: head, chest, legs, feet,", "&7then the off hand.", "&7Below: the pack, then the hotbar.", "", "&7Changes land on the player at once."));
		for (int i = 0; i < 27; i++) {
			setSlot(9 + i, new Slot(target.getInventory(), 9 + i, 0, 0, Slot.Section.CONTAINER));
		}
		for (int i = 0; i < 9; i++) {
			setSlot(36 + i, new Slot(target.getInventory(), i, 0, 0, Slot.Section.CONTAINER));
		}
	}

	@Override
	public void onTick() {
		super.onTick();
		if (target.hasDisconnected() || target.isRemoved()) {
			close();
		}
	}

	/** An armour or off hand slot, which takes only what the player could wear there. */
	private static final class Worn extends Slot {
		private final ServerPlayer owner;
		private final EquipmentSlot slot;

		Worn(ServerPlayer owner, int index, EquipmentSlot slot) {
			super(owner.getInventory(), index, 0, 0, Slot.Section.EQUIPMENT);
			this.owner = owner;
			this.slot = slot;
		}

		@Override
		public boolean mayPlace(ItemStack stack) {
			return slot == EquipmentSlot.OFFHAND || owner.isEquippableInSlot(stack, slot);
		}

		@Override
		public int getMaxStackSize() {
			return slot == EquipmentSlot.OFFHAND ? super.getMaxStackSize() : 1;
		}
	}
}
