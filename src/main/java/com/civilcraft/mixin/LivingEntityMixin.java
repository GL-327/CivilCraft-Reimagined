package com.civilcraft.mixin;

import com.civilcraft.mobs.Mobs;
import com.civilcraft.stats.damage.Damage;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import com.llamalad7.mixinextras.sugar.Share;
import com.llamalad7.mixinextras.sugar.ref.LocalRef;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyVariable;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * The damage pipeline's hooks into {@code LivingEntity.hurtServer}. Subclass overrides (Player's difficulty scaling,
 * ServerPlayer's pvp check, Enderman dodging arrows) all run before they call into here, so by this point vanilla
 * has decided the hit is allowed. The resolved hit is shared between the injectors of one call, which keeps nested
 * hurts (thorns, abilities fired from hit listeners) apart.
 */
@Mixin(LivingEntity.class)
abstract class LivingEntityMixin {
	@Shadow
	protected abstract void hurtArmor(DamageSource source, float damage);

	/**
	 * Rewrites the amount just past the early returns (invulnerable, dead, fire resistance) and before shields,
	 * the helmet reduction and the invulnerability-window comparison, so those all work on the rescaled amount.
	 * Anchored on {@code getUseItem()}, which runs once, right before the amount is first passed on to shield blocking.
	 */
	@ModifyVariable(method = "hurtServer", argsOnly = true,
		at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/LivingEntity;getUseItem()Lnet/minecraft/world/item/ItemStack;"))
	private float civilcraft$resolve(float damage, @Local(argsOnly = true) DamageSource source, @Share("hit") LocalRef<Damage.Resolved> hit) {
		Damage.Resolved resolved = Damage.incoming((LivingEntity) (Object) this, source, damage);
		hit.set(resolved);
		return resolved == null ? damage : resolved.vanilla();
	}

	/** Ability and boss hits are dodged, not blocked: a raised shield would make every telegraph pointless. */
	@WrapOperation(method = "hurtServer",
		at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/LivingEntity;applyItemBlocking(Lnet/minecraft/server/level/ServerLevel;Lnet/minecraft/world/damagesource/DamageSource;F)F"))
	private float civilcraft$shield(LivingEntity self, ServerLevel level, DamageSource source, float damage, Operation<Float> original,
		@Share("hit") LocalRef<Damage.Resolved> hit) {
		Damage.Resolved resolved = hit.get();
		return resolved != null && resolved.direct() ? 0 : original.call(self, level, source, damage);
	}

	/** Both calls: the full hit and the "harder hit inside the invulnerability window" top-up. */
	@WrapOperation(method = "hurtServer",
		at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/LivingEntity;actuallyHurt(Lnet/minecraft/server/level/ServerLevel;Lnet/minecraft/world/damagesource/DamageSource;F)V"))
	private void civilcraft$apply(LivingEntity self, ServerLevel level, DamageSource source, float damage, Operation<Void> original,
		@Share("hit") LocalRef<Damage.Resolved> hit) {
		Damage.Resolved resolved = hit.get();
		float through = Damage.throughBlock(resolved, damage);
		if (through > 0 || damage <= 0) {
			Damage.Applying previous = Damage.beginApply(self, resolved);
			try {
				original.call(self, level, source, through);
			} finally {
				Damage.endApply(previous);
			}
		}
		if (resolved != null) {
			Damage.applied(self, resolved, through);
		}
	}

	/** {@link Damage#deal} pushes the victim itself, with the hit's own strength and away from walls. */
	@WrapOperation(method = "hurtServer",
		at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/LivingEntity;dealDefaultKnockback(Lnet/minecraft/world/damagesource/DamageSource;FZ)V"))
	private void civilcraft$knockback(LivingEntity self, DamageSource source, float damage, boolean blocked, Operation<Void> original,
		@Share("hit") LocalRef<Damage.Resolved> hit) {
		Damage.Resolved resolved = hit.get();
		if (resolved == null || !resolved.direct()) {
			original.call(self, source, damage, blocked);
		}
	}

	/** Defense already covered a resolved hit; the armor still wears down as it would have. */
	@Inject(method = "getDamageAfterArmorAbsorb", at = @At("HEAD"), cancellable = true)
	private void civilcraft$armor(DamageSource source, float damage, CallbackInfoReturnable<Float> cir) {
		if (!Damage.vanillaArmorApplies((LivingEntity) (Object) this)) {
			if (!source.is(DamageTypeTags.BYPASSES_ARMOR)) {
				hurtArmor(source, damage);
			}
			cir.setReturnValue(damage);
		}
	}

	/** Resistance is applied by the pipeline; Protection enchantments only count for environmental damage. */
	@Inject(method = "getDamageAfterMagicAbsorb", at = @At("HEAD"), cancellable = true)
	private void civilcraft$magic(DamageSource source, float damage, CallbackInfoReturnable<Float> cir) {
		if (!Damage.vanillaMagicApplies((LivingEntity) (Object) this)) {
			cir.setReturnValue(damage);
		}
	}

	/** Name plates show HP, so they follow every health change, whatever caused it. */
	@Inject(method = "setHealth", at = @At("TAIL"))
	private void civilcraft$nameplate(float health, CallbackInfo ci) {
		LivingEntity self = (LivingEntity) (Object) this;
		if (!self.level().isClientSide()) {
			Mobs.refreshName(self);
		}
	}

	/** Custom mobs drop their own table and XP only. */
	@Inject(method = "dropAllDeathLoot", at = @At("HEAD"), cancellable = true)
	private void civilcraft$customLoot(ServerLevel level, DamageSource source, CallbackInfo ci) {
		if (Mobs.isTyped((LivingEntity) (Object) this)) {
			ci.cancel();
		}
	}
}
