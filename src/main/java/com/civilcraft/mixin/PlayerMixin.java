package com.civilcraft.mixin;

import com.civilcraft.stats.damage.Damage;
import com.llamalad7.mixinextras.sugar.Share;
import com.llamalad7.mixinextras.sugar.ref.LocalRef;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Captures the swing for the length of {@code Player.attack} and {@code Player.stabAttack} (spears), and allows
 * eating food even when the hunger bar is pinned full so food can grant its small HP heal.
 */
@Mixin(Player.class)
abstract class PlayerMixin {
	/** In a copy the pack stays at the body, so it is taken out before anything falls. */
	@Inject(method = "dropEquipment", at = @At("HEAD"))
	private void civilcraft$keepPack(net.minecraft.server.level.ServerLevel level, CallbackInfo ci) {
		if ((Object) this instanceof net.minecraft.server.level.ServerPlayer player) {
			if (!com.civilcraft.core.death.DeathChoice.dying(player)) {
				com.civilcraft.world.copies.FallenPacks.dying(player);
			}
		}
	}

	/** Mending gives back health and mana from experience taken in. */
	@Inject(method = "giveExperiencePoints", at = @At("HEAD"))
	private void civilcraft$mend(int points, CallbackInfo ci) {
		if ((Object) this instanceof net.minecraft.server.level.ServerPlayer player) {
			com.civilcraft.items.enchant.Upkeep.experience(player, points);
		}
	}

	@Inject(method = "attack", at = @At("HEAD"))
	private void civilcraft$beginSwing(Entity target, CallbackInfo ci, @Share("swing") LocalRef<Damage.Swing> previous) {
		Player self = (Player) (Object) this;
		if (!self.level().isClientSide()) {
			previous.set(Damage.beginSwing(self, target, false));
			civilcraft$sayIfHeldBack(self);
		}
	}

	@Inject(method = "attack", at = @At("RETURN"))
	private void civilcraft$endSwing(Entity target, CallbackInfo ci, @Share("swing") LocalRef<Damage.Swing> previous) {
		if (!((Player) (Object) this).level().isClientSide()) {
			Damage.endSwing(previous.get());
		}
	}

	@Inject(method = "stabAttack", at = @At("HEAD"))
	private void civilcraft$beginSpearStab(EquipmentSlot slot, Entity target, float baseDamage, boolean dealsDamage,
		boolean dealsKnockback, boolean dismounts, CallbackInfoReturnable<Boolean> cir, @Share("spearSwing") LocalRef<Damage.Swing> previous) {
		Player self = (Player) (Object) this;
		if (!self.level().isClientSide()) {
			boolean charging = self.isUsingItem() && self.getUsedItemHand().asEquipmentSlot() == slot;
			previous.set(Damage.beginSwing(self, target, charging));
			civilcraft$sayIfHeldBack(self);
		}
	}

	@Inject(method = "stabAttack", at = @At("RETURN"))
	private void civilcraft$endSpearStab(EquipmentSlot slot, Entity target, float baseDamage, boolean dealsDamage,
		boolean dealsKnockback, boolean dismounts, CallbackInfoReturnable<Boolean> cir, @Share("spearSwing") LocalRef<Damage.Swing> previous) {
		if (!((Player) (Object) this).level().isClientSide()) {
			Damage.endSwing(previous.get());
		}
	}

	/** A swing or stab with a weapon the player is not cleared for lands as a bare hand. They are told so, or it looks like a bug. */
	@Unique
	private static void civilcraft$sayIfHeldBack(Player self) {
		if (self instanceof net.minecraft.server.level.ServerPlayer player) {
			com.civilcraft.items.gate.Gate.struckWith(player, player.getMainHandItem());
		}
	}

	@Inject(method = "canEat", at = @At("HEAD"), cancellable = true)
	private void civilcraft$alwaysCanEat(boolean canAlwaysEat, CallbackInfoReturnable<Boolean> cir) {
		cir.setReturnValue(true);
	}
}
