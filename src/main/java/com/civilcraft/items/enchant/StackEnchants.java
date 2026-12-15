package com.civilcraft.items.enchant;

import com.civilcraft.items.CustomItem;
import com.civilcraft.items.CustomItems;
import com.civilcraft.items.ItemData;
import com.civilcraft.items.ItemKind;
import it.unimi.dsi.fastutil.objects.Object2IntMap;
import java.util.EnumSet;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;
import net.minecraft.core.Holder;
import net.minecraft.core.component.DataComponents;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.ItemEnchantments;

/** What a stack carries: custom enchants from its data, vanilla ones from the enchantments component, and what kind of gear it is. */
public final class StackEnchants {
	private StackEnchants() {
	}

	/** Id to level for both kinds. Vanilla ids drop their namespace. */
	public static Map<String, Integer> of(ItemStack stack) {
		Map<String, Integer> levels = new TreeMap<>(ItemData.of(stack).enchants());
		ItemEnchantments vanilla = stack.getOrDefault(DataComponents.ENCHANTMENTS, ItemEnchantments.EMPTY);
		for (Object2IntMap.Entry<Holder<Enchantment>> entry : vanilla.entrySet()) {
			entry.getKey().unwrapKey().ifPresent(key -> levels.put(key.identifier().getPath(), entry.getIntValue()));
		}
		return levels;
	}

	/** One enchant's level without building the map; the hit and gather listeners call this a lot. */
	public static int level(ItemStack stack, String id) {
		if (stack.isEmpty()) {
			return 0;
		}
		int dataLevel = ItemData.of(stack).enchant(id);
		Enchant enchant = Enchants.get(id);
		if (enchant != null && enchant.custom()) {
			return dataLevel;
		}
		ItemEnchantments vanilla = stack.get(DataComponents.ENCHANTMENTS);
		if (vanilla != null && !vanilla.isEmpty()) {
			for (Object2IntMap.Entry<Holder<Enchantment>> entry : vanilla.entrySet()) {
				if (entry.getKey().unwrapKey().map(key -> key.identifier().getPath().equals(id)).orElse(false)) {
					return Math.max(dataLevel, entry.getIntValue());
				}
			}
		}
		return dataLevel;
	}

	/** The gear kinds a stack counts as: a custom item's own kind, or one worked out from the vanilla item. Empty for anything else. */
	public static Set<ItemKind> kinds(ItemStack stack) {
		CustomItem custom = CustomItems.of(stack);
		if (custom != null) {
			return EnumSet.of(custom.kind());
		}
		Set<ItemKind> kinds = EnumSet.noneOf(ItemKind.class);
		if (stack.is(ItemTags.SWORDS)) {
			kinds.add(ItemKind.SWORD);
		}
		if (stack.is(ItemTags.SPEARS)) {
			kinds.add(ItemKind.SPEAR);
		}
		CustomItem profile = com.civilcraft.items.VanillaGear.of(stack);
		if (profile != null && profile.kind() == ItemKind.SPEAR) {
			kinds.add(ItemKind.SPEAR);
		}
		if (stack.is(Items.TRIDENT)) {
			kinds.add(ItemKind.SPEAR);
			kinds.add(ItemKind.SWORD);
		}
		if (stack.is(Items.MACE)) {
			kinds.add(ItemKind.SWORD);
			kinds.add(ItemKind.AXE);
			kinds.add(ItemKind.MACE);
		}
		if (stack.is(ItemTags.AXES)) {
			kinds.add(ItemKind.TOOL_AXE);
			kinds.add(ItemKind.AXE);
		}
		if (stack.is(ItemTags.PICKAXES)) {
			kinds.add(ItemKind.PICKAXE);
		}
		if (stack.is(ItemTags.SHOVELS)) {
			kinds.add(ItemKind.SHOVEL);
		}
		if (stack.is(ItemTags.HOES)) {
			kinds.add(ItemKind.HOE);
		}
		if (stack.is(Items.BOW) || stack.is(Items.CROSSBOW)) {
			kinds.add(ItemKind.BOW);
		}
		if (stack.is(Items.FISHING_ROD)) {
			kinds.add(ItemKind.FISHING_ROD);
		}
		if (stack.is(ItemTags.HEAD_ARMOR)) {
			kinds.add(ItemKind.HELMET);
		}
		if (stack.is(ItemTags.CHEST_ARMOR)) {
			kinds.add(ItemKind.CHESTPLATE);
		}
		if (stack.is(ItemTags.LEG_ARMOR)) {
			kinds.add(ItemKind.LEGGINGS);
		}
		if (stack.is(ItemTags.FOOT_ARMOR)) {
			kinds.add(ItemKind.BOOTS);
		}
		return kinds;
	}
}
