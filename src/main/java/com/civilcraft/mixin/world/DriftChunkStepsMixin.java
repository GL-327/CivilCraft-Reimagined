package com.civilcraft.mixin.world;

import com.civilcraft.CivilCraft;
import com.civilcraft.world.drift.MainDrift;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import java.util.Set;
import java.util.concurrent.CompletableFuture;
import net.minecraft.core.Holder;
import net.minecraft.server.level.GenerationChunkHolder;
import net.minecraft.server.level.WorldGenRegion;
import net.minecraft.util.StaticCache2D;
import net.minecraft.world.level.StructureManager;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.chunk.ChunkAccess;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.chunk.status.ChunkStatusTasks;
import net.minecraft.world.level.chunk.status.ChunkStep;
import net.minecraft.world.level.chunk.status.WorldGenContext;
import net.minecraft.world.level.levelgen.RandomState;
import net.minecraft.world.level.levelgen.blending.Blender;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * The server world's drift, hooked into the two steps that make a new chunk: biomes once they are in, and the ground once
 * it is built but before its heightmaps are worked out. These steps only ever run for a chunk being made for the first time.
 */
@Mixin(ChunkStatusTasks.class)
public abstract class DriftChunkStepsMixin {
	@WrapOperation(method = "buildTerrain", at = @At(value = "INVOKE",
		target = "Lnet/minecraft/world/level/chunk/ChunkGenerator;buildTerrain(Lnet/minecraft/world/level/chunk/ChunkAccess;Lnet/minecraft/world/level/levelgen/blending/Blender;Lnet/minecraft/world/level/levelgen/RandomState;Lnet/minecraft/world/level/StructureManager;Lnet/minecraft/server/level/WorldGenRegion;Ljava/util/Set;)Ljava/util/concurrent/CompletableFuture;"))
	private static CompletableFuture<ChunkAccess> civilcraft$driftGround(ChunkGenerator generator, ChunkAccess chunk, Blender blender, RandomState random,
		StructureManager structures, WorldGenRegion region, Set<Holder<Biome>> biomes, Operation<CompletableFuture<ChunkAccess>> original,
		WorldGenContext context) {
		return original.call(generator, chunk, blender, random, structures, region, biomes).thenApply(built -> {
			try {
				MainDrift.terrain(context.level(), region, built);
			} catch (RuntimeException e) {
				CivilCraft.LOGGER.error("Drift failed on chunk {}; it keeps its original ground", built.getPos(), e);
			}
			return built;
		});
	}

	@Inject(method = "upscaleBiomes", at = @At("RETURN"), cancellable = true)
	private static void civilcraft$driftBiomes(WorldGenContext context, ChunkStep step, StaticCache2D<GenerationChunkHolder> chunks, ChunkAccess chunk,
		CallbackInfoReturnable<CompletableFuture<ChunkAccess>> cir) {
		cir.setReturnValue(cir.getReturnValue().thenApply(done -> {
			try {
				MainDrift.biomes(context.level(), done);
			} catch (RuntimeException e) {
				CivilCraft.LOGGER.error("Drift biomes failed on chunk {}; it keeps its original biomes", done.getPos(), e);
			}
			return done;
		}));
	}
}
