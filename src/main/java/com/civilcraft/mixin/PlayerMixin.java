package com.civilcraft.mixin;

import com.civilcraft.stats.damage.Damage;
import com.llamalad7.mixinextras.sugar.Share;
import com.llamalad7.mixinextras.sugar.ref.LocalRef;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Captures the swing for the length of {@code Player.attack}. The attack strength has to be read at the head:
 * {@code attack} calls {@code onAttack()}, which resets the cooldown before the target is hurt. The target tells
 * the primary hit apart from vanilla's sweep hits, which reuse the same damage source.
 */
@Mixin(Player.class)
abstract class PlayerMixin {
	@Inject(method = "attack", at = @At("HEAD"))
	private void civilcraft$beginSwing(Entity target, CallbackInfo ci, @Share("swing") LocalRef<Damage.Swing> previous) {
		Player self = (Player) (Object) this;
		if (!self.level().isClientSide()) {
			previous.set(Damage.beginSwing(self, target));
		}
	}

	@Inject(method = "attack", at = @At("RETURN"))
	private void civilcraft$endSwing(Entity target, CallbackInfo ci, @Share("swing") LocalRef<Damage.Swing> previous) {
		if (!((Player) (Object) this).level().isClientSide()) {
			Damage.endSwing(previous.get());
		}
	}
}
