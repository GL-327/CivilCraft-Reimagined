package com.civilcraft.mobs.look;

import com.civilcraft.core.Ids;
import net.minecraft.core.component.DataComponents;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.item.component.ItemAttributeModifiers;
import net.minecraft.world.item.equipment.EquipmentAsset;
import net.minecraft.world.item.equipment.EquipmentAssets;
import net.minecraft.world.item.equipment.Equippable;

/**
 * The stacks a looked mob wears. Each is paper, which has no armour value and cannot be damaged, so it adds nothing to the
 * wearer's defence. The equippable component is what makes the client draw the worn sheets, and it refuses every way a player
 * could take the piece off or swap it.
 */
final class LookItems {
	static final String MARK = "cc_mob_look";

	private LookItems() {
	}

	/** A piece drawn from an equipment asset: {@code mob/<name>} names {@code equipment/mob/<name>.json}. */
	static ItemStack worn(EquipmentSlot slot, String asset) {
		ItemStack stack = base();
		ResourceKey<EquipmentAsset> key = ResourceKey.create(EquipmentAssets.ROOT_ID, Ids.of("mob/" + asset));
		stack.set(DataComponents.EQUIPPABLE, Equippable.builder(slot).setAsset(key).setDamageOnHurt(false).setDispensable(false)
			.setSwappable(false).setEquipOnInteract(false).setCanBeSheared(false).noEquidSound().build());
		return stack;
	}

	/** A head that the client draws as a model. It has no equippable asset, which is what makes the client use the model. */
	static ItemStack headModel(String name) {
		ItemStack stack = base();
		stack.set(DataComponents.ITEM_MODEL, Ids.of("mob/" + name + "_head"));
		return stack;
	}

	/** The item a shell display shows. */
	static ItemStack shell(String name) {
		ItemStack stack = new ItemStack(Items.PAPER);
		stack.set(DataComponents.ITEM_MODEL, Ids.of("mob/" + name + "_shell"));
		return stack;
	}

	static boolean isLook(ItemStack stack) {
		CustomData data = stack.get(DataComponents.CUSTOM_DATA);
		return data != null && data.copyTag().getBooleanOr(MARK, false);
	}

	private static ItemStack base() {
		ItemStack stack = new ItemStack(Items.PAPER);
		CompoundTag tag = new CompoundTag();
		tag.putBoolean(MARK, true);
		stack.set(DataComponents.CUSTOM_DATA, CustomData.of(tag));
		stack.set(DataComponents.ATTRIBUTE_MODIFIERS, ItemAttributeModifiers.EMPTY);
		return stack;
	}
}
