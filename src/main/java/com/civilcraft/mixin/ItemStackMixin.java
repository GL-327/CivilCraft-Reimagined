package com.civilcraft.mixin;

import java.util.function.Consumer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import org.jspecify.annotations.Nullable;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Removes durability wear from all base-game items (tools, weapons, armor, shields, elytra, shears, rods, etc.) while
 * leaving {@code isDamageableItem()} intact so Anvil combining of identical enchanted vanilla gear still works.
 */
@Mixin(ItemStack.class)
abstract class ItemStackMixin {
	@Inject(method = "getDamageValue", at = @At("HEAD"), cancellable = true)
	private void civilcraft$noDamageValue(CallbackInfoReturnable<Integer> cir) {
		cir.setReturnValue(0);
	}

	@Inject(method = "isDamaged", at = @At("HEAD"), cancellable = true)
	private void civilcraft$neverDamaged(CallbackInfoReturnable<Boolean> cir) {
		cir.setReturnValue(false);
	}

	@Inject(method = "setDamageValue", at = @At("HEAD"), cancellable = true)
	private void civilcraft$ignoreSetDamage(int value, CallbackInfo ci) {
		ci.cancel();
	}

	@Inject(method = "hurtAndBreak(ILnet/minecraft/server/level/ServerLevel;Lnet/minecraft/server/level/ServerPlayer;Ljava/util/function/Consumer;)V",
		at = @At("HEAD"), cancellable = true)
	private void civilcraft$neverHurtAndBreak(int amount, ServerLevel level, @Nullable ServerPlayer player, Consumer<ItemStack> onBreak, CallbackInfo ci) {
		ci.cancel();
	}

	@Inject(method = "hurtWithoutBreaking", at = @At("HEAD"), cancellable = true)
	private void civilcraft$neverHurtWithoutBreaking(int amount, Player player, CallbackInfo ci) {
		ci.cancel();
	}
}
