package com.civilcraft.mixin.world;

import com.civilcraft.assistant.Elements;
import com.civilcraft.world.protect.Protection;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.ServerExplosion;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(ServerExplosion.class)
public abstract class ServerExplosionMixin {
	@Shadow
	public abstract ServerLevel level();

	@Shadow
	public abstract Vec3 center();

	@Shadow
	public abstract float radius();

	/** Her assistant feels an explosion close to a player. */
	@Inject(method = "explode", at = @At("HEAD"))
	private void civilcraft$feltByAssistants(CallbackInfoReturnable<Integer> cir) {
		Elements.blast(level(), center(), radius());
	}

	/** The list feeds both block destruction and fire, so protected blocks are spared from either. */
	@Inject(method = "calculateExplodedPositions", at = @At("RETURN"))
	private void civilcraft$spareProtectedBlocks(CallbackInfoReturnable<List<BlockPos>> cir) {
		Protection.sparedFromExplosion(level(), cir.getReturnValue());
	}
}
