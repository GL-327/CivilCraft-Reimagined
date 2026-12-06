package com.civilcraft.mixin.gather;

import com.civilcraft.skills.PotionPerks;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.entity.projectile.throwableitemprojectile.ThrownSplashPotion;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.HitResult;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Constant;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyConstant;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Vanilla reaches 4 blocks sideways, with the effect fading to nothing at that distance. The constants below are that
 * radius (box width, box depth, squared reach, fade); they all grow together with the Splash Mastery perk.
 */
@Mixin(ThrownSplashPotion.class)
abstract class SplashPotionMixin {
	@ModifyConstant(method = "onHitAsPotion", constant = @Constant(doubleValue = 4.0, ordinal = 0))
	private double civilcraft$boxX(double radius) {
		return radius + PotionPerks.splashBonus(((Projectile) (Object) this).getOwner());
	}

	@ModifyConstant(method = "onHitAsPotion", constant = @Constant(doubleValue = 4.0, ordinal = 1))
	private double civilcraft$boxZ(double radius) {
		return radius + PotionPerks.splashBonus(((Projectile) (Object) this).getOwner());
	}

	@ModifyConstant(method = "onHitAsPotion", constant = @Constant(doubleValue = 16.0))
	private double civilcraft$reachSquared(double squared) {
		double reach = 4 + PotionPerks.splashBonus(((Projectile) (Object) this).getOwner());
		return reach * reach;
	}

	@ModifyConstant(method = "onHitAsPotion", constant = @Constant(doubleValue = 4.0, ordinal = 2))
	private double civilcraft$fade(double radius) {
		return radius + PotionPerks.splashBonus(((Projectile) (Object) this).getOwner());
	}

	@Inject(method = "onHitAsPotion", at = @At("TAIL"))
	private void civilcraft$volatile(ServerLevel level, ItemStack potion, HitResult hit, CallbackInfo ci) {
		PotionPerks.splashed(((Projectile) (Object) this).getOwner(), level, hit.getLocation());
	}
}
