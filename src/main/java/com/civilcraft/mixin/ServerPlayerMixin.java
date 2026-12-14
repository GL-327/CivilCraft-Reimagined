package com.civilcraft.mixin;

import com.civilcraft.items.DropChime;
import com.civilcraft.stats.damage.Damage;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Prediction;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Vanilla only checks the pvp rule for melee and arrows; this covers every player-caused hit (tridents, abilities,
 * potions, fireworks) and adds our own rules such as safe zones.
 */
@Mixin(ServerPlayer.class)
abstract class ServerPlayerMixin {
	@Inject(method = "hurtServer", at = @At("HEAD"), cancellable = true)
	private void civilcraft$pvp(ServerLevel level, DamageSource source, float damage, CallbackInfoReturnable<Boolean> cir) {
		ServerPlayer self = (ServerPlayer) (Object) this;
		if (source.getEntity() instanceof ServerPlayer attacker && attacker != self && !Damage.pvpAllowed(attacker, self)) {
			cir.setReturnValue(false);
		}
	}

	/** Tells items that ring when dropped about a stack the player has just thrown. A player who died is not throwing anything. */
	@Inject(method = "drop(Lnet/minecraft/world/item/ItemStack;ZLnet/minecraft/util/Prediction;)Lnet/minecraft/world/entity/item/ItemEntity;", at = @At("RETURN"))
	private void civilcraft$dropped(ItemStack stack, boolean randomly, Prediction prediction, CallbackInfoReturnable<ItemEntity> cir) {
		ServerPlayer self = (ServerPlayer) (Object) this;
		if (cir.getReturnValue() != null && self.isAlive()) {
			DropChime.dropped(self, stack, cir.getReturnValue());
		}
	}
}
