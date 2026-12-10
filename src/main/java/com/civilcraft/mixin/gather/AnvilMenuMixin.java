package com.civilcraft.mixin.gather;

import com.civilcraft.gather.Enchanting;
import com.civilcraft.items.enchant.LevelCaps;
import com.civilcraft.skills.PotionPerks;
import it.unimi.dsi.fastutil.objects.Object2IntMap;
import java.util.Objects;
import net.minecraft.core.Holder;
import net.minecraft.core.component.DataComponents;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Container;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AnvilMenu;
import net.minecraft.world.inventory.DataSlot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.ItemEnchantments;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(AnvilMenu.class)
abstract class AnvilMenuMixin {
	@Shadow
	@Final
	private DataSlot cost;

	/**
	 * Vanilla caps every combined level at the maximum, which would cut a table level past it back down. The base item keeps
	 * such a level as it is; it never rises, and a sacrifice or book never carries one over. A result that would then change
	 * nothing is taken away so no levels are spent on it.
	 */
	@Inject(method = "createResult", at = @At("TAIL"))
	private void civilcraft$keepOverMax(CallbackInfo ci) {
		ItemCombinerAccessor menu = (ItemCombinerAccessor) this;
		ItemStack left = menu.civilcraft$inputSlots().getItem(0);
		ItemStack right = menu.civilcraft$inputSlots().getItem(1);
		ItemStack result = menu.civilcraft$resultSlots().getItem(0);
		ItemEnchantments base = left.getOrDefault(DataComponents.ENCHANTMENTS, ItemEnchantments.EMPTY);
		if (result.isEmpty() || right.isEmpty() || base.isEmpty()) {
			return;
		}
		ItemEnchantments added = right.getOrDefault(right.is(Items.ENCHANTED_BOOK) ? DataComponents.STORED_ENCHANTMENTS : DataComponents.ENCHANTMENTS,
			ItemEnchantments.EMPTY);
		ItemEnchantments.Mutable fixed = new ItemEnchantments.Mutable(result.getOrDefault(DataComponents.ENCHANTMENTS, ItemEnchantments.EMPTY));
		boolean changed = false;
		for (Object2IntMap.Entry<Holder<Enchantment>> entry : base.entrySet()) {
			int max = entry.getKey().value().getMaxLevel();
			int keep = LevelCaps.anvil(entry.getIntValue(), added.getLevel(entry.getKey()), max);
			if (entry.getIntValue() > max && fixed.getLevel(entry.getKey()) != keep) {
				fixed.set(entry.getKey(), keep);
				changed = true;
			}
		}
		if (!changed) {
			return;
		}
		ItemEnchantments now = fixed.toImmutable();
		result.set(DataComponents.ENCHANTMENTS, now);
		if (now.equals(base) && result.getDamageValue() == left.getDamageValue() && Objects.equals(result.get(DataComponents.CUSTOM_NAME), left.get(DataComponents.CUSTOM_NAME))) {
			menu.civilcraft$resultSlots().setItem(0, ItemStack.EMPTY);
			cost.set(0);
		}
	}

	@Inject(method = "createResult", at = @At("TAIL"))
	private void civilcraft$bookCost(CallbackInfo ci) {
		Container inputSlots = ((ItemCombinerAccessor) this).civilcraft$inputSlots();
		if (((ItemCombinerAccessor) this).civilcraft$player() instanceof ServerPlayer serverPlayer && cost.get() > 0
			&& inputSlots.getItem(0).is(Items.ENCHANTED_BOOK) && inputSlots.getItem(1).is(Items.ENCHANTED_BOOK)) {
			cost.set(PotionPerks.bookCombineCost(serverPlayer, cost.get()));
		}
	}

	/** Read before vanilla empties the slot. */
	@Inject(method = "onTake", at = @At("HEAD"))
	private void civilcraft$bookApplied(Player taker, ItemStack carried, CallbackInfo ci) {
		ItemStack book = ((ItemCombinerAccessor) this).civilcraft$inputSlots().getItem(1);
		if (taker instanceof ServerPlayer serverPlayer && book.is(Items.ENCHANTED_BOOK)) {
			int levels = 0;
			ItemEnchantments stored = book.getOrDefault(DataComponents.STORED_ENCHANTMENTS, ItemEnchantments.EMPTY);
			for (var entry : stored.entrySet()) {
				levels += entry.getIntValue();
			}
			if (levels > 0) {
				Enchanting.BOOK_APPLIED.invoker().applied(serverPlayer, levels);
			}
		}
	}
}
