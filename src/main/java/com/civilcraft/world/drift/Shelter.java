package com.civilcraft.world.drift;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.server.level.WorldGenRegion;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.chunk.ChunkAccess;
import net.minecraft.world.level.chunk.status.ChunkStatus;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.levelgen.structure.StructurePiece;
import net.minecraft.world.level.levelgen.structure.StructureStart;

/**
 * Keeps the ground still under and around buildings. Structures pick their height from the original ground before the
 * faults are laid on, so a village or a ruin would float or sink if the ground moved under it. Each column gets a weight:
 * 0 within {@link #NEAR} blocks of a piece near the surface, rising smoothly to 1 at {@link #FAR}.
 */
public final class Shelter {
	static final int NEAR = 6;
	static final int FAR = 24;
	/** Starts this many chunks away are checked: as far as a village can reach from where it starts. */
	private static final int REACH = 8;
	/** Pieces whose top is this far below sea level are underground (mineshafts, strongholds) and do not hold the ground. */
	private static final int BURIED = 24;

	private Shelter() {
	}

	/** Weights for the 256 columns of a chunk, x fastest, or null when nothing is near and every column is free. */
	public static double[] weights(WorldGenRegion region, ChunkPos pos, int sea) {
		if (region == null) {
			return null;
		}
		List<BoundingBox> near = new ArrayList<>();
		int minX = pos.getMinBlockX() - FAR, maxX = pos.getMaxBlockX() + FAR;
		int minZ = pos.getMinBlockZ() - FAR, maxZ = pos.getMaxBlockZ() + FAR;
		for (int cx = pos.x() - REACH; cx <= pos.x() + REACH; cx++) {
			for (int cz = pos.z() - REACH; cz <= pos.z() + REACH; cz++) {
				ChunkAccess chunk = region.hasChunk(cx, cz) ? region.getChunk(cx, cz, ChunkStatus.STRUCTURE_STARTS, false) : null;
				if (chunk == null) {
					continue;
				}
				for (StructureStart start : chunk.getAllStarts().values()) {
					if (start.getPieces().isEmpty()) {
						continue;
					}
					BoundingBox all = start.getBoundingBox();
					if (all.maxX() < minX || all.minX() > maxX || all.maxZ() < minZ || all.minZ() > maxZ) {
						continue;
					}
					for (StructurePiece piece : start.getPieces()) {
						BoundingBox box = piece.getBoundingBox();
						if (box.maxY() >= sea - BURIED && box.maxX() >= minX && box.minX() <= maxX && box.maxZ() >= minZ && box.minZ() <= maxZ) {
							near.add(box);
						}
					}
				}
			}
		}
		if (near.isEmpty()) {
			return null;
		}
		double[] weights = new double[256];
		for (int lz = 0; lz < 16; lz++) {
			for (int lx = 0; lx < 16; lx++) {
				int x = pos.getMinBlockX() + lx, z = pos.getMinBlockZ() + lz;
				double closest = Double.MAX_VALUE;
				for (BoundingBox box : near) {
					double dx = Math.max(0, Math.max(box.minX() - x, x - box.maxX()));
					double dz = Math.max(0, Math.max(box.minZ() - z, z - box.maxZ()));
					closest = Math.min(closest, Math.sqrt(dx * dx + dz * dz));
				}
				weights[lz * 16 + lx] = Drift.smoothstep(NEAR, FAR, closest);
			}
		}
		return weights;
	}
}
