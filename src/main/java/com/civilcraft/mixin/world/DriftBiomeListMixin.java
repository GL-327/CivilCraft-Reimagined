package com.civilcraft.mixin.world;

import com.civilcraft.world.drift.DriftBiomes;
import java.util.stream.Stream;
import net.minecraft.core.Holder;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.biome.MultiNoiseBiomeSource;
import net.minecraft.world.level.biome.MultiNoiseBiomeSourceParameterLists;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * The overworld's list of biomes it can hold gains the drift biomes. The generator only grows and decorates what is on
 * that list, so without this a drift patch in the server world would come out bare.
 */
@Mixin(MultiNoiseBiomeSource.class)
public abstract class DriftBiomeListMixin {
	@Inject(method = "collectPossibleBiomes", at = @At("RETURN"), cancellable = true)
	private void civilcraft$addDriftBiomes(CallbackInfoReturnable<Stream<Holder<Biome>>> cir) {
		if (!DriftBiomes.holders().isEmpty() && ((MultiNoiseBiomeSource) (Object) this).stable(MultiNoiseBiomeSourceParameterLists.OVERWORLD)) {
			cir.setReturnValue(Stream.concat(cir.getReturnValue(), DriftBiomes.holders().stream()));
		}
	}
}
