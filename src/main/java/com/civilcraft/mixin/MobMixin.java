package com.civilcraft.mixin;

import com.civilcraft.mobs.Mobs;
import com.civilcraft.mobs.boss.BossFight;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.ConversionParams;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(Mob.class)
abstract class MobMixin {
	/** A boss's basic attack runs on the fight's own cooldown; its vanilla AI only chases. */
	@Inject(method = "doHurtTarget", at = @At("HEAD"), cancellable = true)
	private void civilcraft$bossMelee(ServerLevel level, Entity target, CallbackInfoReturnable<Boolean> cir) {
		if (BossFight.of((Mob) (Object) this) != null) {
			cir.setReturnValue(false);
		}
	}

	/** Daylight does not set a custom mob on fire. Most are no more undead than the body they borrow, and some are props that stand in one. */
	@Inject(method = "isSunBurnTick", at = @At("HEAD"), cancellable = true)
	private void civilcraft$noSunburn(CallbackInfoReturnable<Boolean> cir) {
		if (Mobs.isTyped((Mob) (Object) this)) {
			cir.setReturnValue(false);
		}
	}

	/** A custom mob stays what it is: no zombie boss drowning into a drowned halfway through its fight. */
	@Inject(method = "convertTo(Lnet/minecraft/world/entity/EntityType;Lnet/minecraft/world/entity/ConversionParams;Lnet/minecraft/world/entity/EntitySpawnReason;Lnet/minecraft/world/entity/ConversionParams$AfterConversion;)Lnet/minecraft/world/entity/Mob;",
		at = @At("HEAD"), cancellable = true)
	private <T extends Mob> void civilcraft$keepCustomMobs(EntityType<T> type, ConversionParams params, EntitySpawnReason reason,
		ConversionParams.AfterConversion<T> after, CallbackInfoReturnable<T> cir) {
		if (Mobs.isTyped((Mob) (Object) this)) {
			cir.setReturnValue(null);
		}
	}
}
