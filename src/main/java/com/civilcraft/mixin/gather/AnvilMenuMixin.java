package com.civilcraft.mixin.gather;

import com.civilcraft.gather.Enchanting;
import com.civilcraft.skills.PotionPerks;
import net.minecraft.core.component.DataComponents;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Container;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AnvilMenu;
import net.minecraft.world.inventory.DataSlot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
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
