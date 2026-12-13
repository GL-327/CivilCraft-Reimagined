package com.civilcraft.mixin;

import com.civilcraft.core.anticheat.OreVeil;
import net.minecraft.network.protocol.game.ClientboundLevelChunkPacketData;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.chunk.LevelChunkSection;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

/**
 * A chunk packet reads the chunk's sections twice: once to size its buffer and once to fill it. Both reads are handed
 * the sections with buried ore swapped for rock ({@link OreVeil}), so the two always agree.
 */
@Mixin(ClientboundLevelChunkPacketData.class)
abstract class ChunkPacketDataMixin {
	@Redirect(method = "calculateChunkSize",
		at = @At(value = "INVOKE", target = "Lnet/minecraft/world/level/chunk/LevelChunk;getSections()[Lnet/minecraft/world/level/chunk/LevelChunkSection;"))
	private static LevelChunkSection[] civilcraft$veilForSize(LevelChunk chunk) {
		return OreVeil.veiled(chunk, true);
	}

	@Redirect(method = "extractChunkData",
		at = @At(value = "INVOKE", target = "Lnet/minecraft/world/level/chunk/LevelChunk;getSections()[Lnet/minecraft/world/level/chunk/LevelChunkSection;"))
	private static LevelChunkSection[] civilcraft$veilForData(LevelChunk chunk) {
		return OreVeil.veiled(chunk, false);
	}
}
