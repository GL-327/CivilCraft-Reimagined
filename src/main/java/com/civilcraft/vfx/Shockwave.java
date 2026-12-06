package com.civilcraft.vfx;

import eu.pb4.polymer.virtualentity.api.elements.BlockDisplayElement;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

/** Expanding ring of the real ground blocks under it, jumping, tilting outward and settling. */
public final class Shockwave {
	/** {@code jump} is the peak lift in blocks; {@code waveGap} the ticks between concentric waves. */
	public record Options(int waves, double jump, int waveGap, double spacing) {
		public static final Options DEFAULT = new Options(3, 0.8, 3, 1.15);
	}

	private static final int MAX_PER_WAVE = 96;

	/** Positions are relative to the scene origin, which is where the elements themselves sit. */
	private record Piece(BlockDisplayElement element, double x, double y, double z, double dirX, double dirZ) {
	}

	private Shockwave() {
	}

	public static Scene ring(ServerLevel level, Vec3 center, double radius, Options options) {
		Scene scene = Scene.at(level, center).budget(SceneVfx.Kind.COSMETIC, options.waves() * 40);
		RandomSource random = level.getRandom();
		BlockPos.MutableBlockPos scratch = new BlockPos.MutableBlockPos();
		int waves = Math.max(1, options.waves());
		int span = 0;

		for (int w = 0; w < waves && !scene.isSkipped(); w++) {
			double r = radius * (w + 1) / waves;
			int delay = w * options.waveGap();
			span = delay + 14;
			List<Piece> pieces = sample(level, scene, center, r, Math.max(options.spacing(), 2 * Math.PI * r / MAX_PER_WAVE), scratch);
			double lift = options.jump() * (1 - 0.2 * w);
			// Pieces appear at rest exactly over the real blocks, then the tweens begin a tick later.
			scene.at(delay, () -> {
				for (int i = 0; i < pieces.size(); i += 4) {
					Piece dust = pieces.get(i);
					level.sendParticles(ParticleTypes.CLOUD, center.x + dust.x(), center.y + dust.y() + 1.1, center.z + dust.z(), 1, 0.2, 0.05, 0.2, 0.02);
				}
				for (int i = 0; i < pieces.size(); i += 3) {
					Piece p = pieces.get(i);
					level.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, p.element().getBlockState()), center.x + p.x(), center.y + p.y() + 1.0, center.z + p.z(), 3, 0.3, 0.1, 0.3, 0.05);
				}
			});
			scene.at(delay + 1, () -> {
				for (Piece p : pieces) {
					double h = lift * (0.7 + random.nextDouble() * 0.6);
					float tilt = 14 + random.nextFloat() * 14;
					scene.tween(p.element(), pose(p.x(), p.y(), p.z(), p.dirX(), p.dirZ(), h, tilt), 3);
				}
			});
			scene.at(delay + 5, () -> {
				for (Piece p : pieces) {
					scene.tween(p.element(), pose(p.x(), p.y(), p.z(), p.dirX(), p.dirZ(), 0, 0), 4);
				}
			});
			scene.at(delay + 11, () -> {
				for (Piece p : pieces) {
					scene.remove(p.element());
				}
			});
		}
		if (!scene.isSkipped()) {
			Sfx.impactStack(level, center, (float) Math.min(2.0, radius / 6));
		}
		return scene.lifetime(span + 1).start();
	}

	private static List<Piece> sample(ServerLevel level, Scene scene, Vec3 center, double r, double spacing, BlockPos.MutableBlockPos scratch) {
		int count = Geo.ringCount(r, spacing);
		List<Piece> pieces = new ArrayList<>(count);
		for (int i = 0; i < count; i++) {
			double a = Geo.ringAngle(i, count);
			double dx = Math.cos(a), dz = Math.sin(a);
			double x = center.x + dx * r, z = center.z + dz * r;
			// Search a few blocks around the centre height so slopes and ledges still find their ground.
			BlockPos pos = Terrain.solid(level, x, z, center.y, 2, 4, scratch);
			if (pos == null) {
				continue;
			}
			BlockState state = level.getBlockState(pos);
			if (!state.isCollisionShapeFullBlock(level, pos) || state.hasBlockEntity()) {
				continue;
			}
			// Slightly oversized so the copy hides the real block's faces instead of z-fighting with them.
			double bx = pos.getX() + 0.5 - center.x, by = pos.getY() - center.y, bz = pos.getZ() + 0.5 - center.z;
			BlockDisplayElement e = scene.add(Displays.block(state, pose(bx, by, bz, dx, dz, 0, 0)));
			pieces.add(new Piece(e, bx, by, bz, dx, dz));
		}
		return pieces;
	}

	private static Xf pose(double x, double y, double z, double dirX, double dirZ, double lift, float tiltDegrees) {
		Xf xf = Xf.at(x, y + lift + 0.5, z).scale(1.02f).centered();
		// Yaw so local +X points outward, then lean about Z so the outer edge rises.
		xf.rotY((float) Math.toDegrees(Math.atan2(-dirZ, dirX)));
		return xf.rotZ(tiltDegrees);
	}
}
