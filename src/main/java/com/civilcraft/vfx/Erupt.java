package com.civilcraft.vfx;

import eu.pb4.polymer.virtualentity.api.elements.BlockDisplayElement;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

/** Spikes or pillars thrust out of the ground, hold, and retract. */
public final class Erupt {
	/** {@code stagger} spreads the thrusts outward from the centre over that many ticks. */
	public record Options(float height, float width, int hold, int stagger) {
		public static final Options DEFAULT = new Options(4.2f, 1.6f, 16, 12);
	}

	/** Coordinates are relative to the scene origin. */
	private record Spike(BlockDisplayElement element, double x, double y, double z, float yaw, float leanX, float leanZ, float width, float height, double dist) {
		Xf pose(float heightScale) {
			// Base sits a little under the surface so the spike never floats on uneven ground.
			return Xf.at(x, y - 0.25, z).rotY(yaw).rotX(leanX).rotZ(leanZ).scale(width, heightScale, width).pivot(0.5f, 0, 0.5f);
		}
	}

	private Erupt() {
	}

	public static Scene spikes(ServerLevel level, Vec3 center, double radius, int count, BlockState state, Options options) {
		Scene scene = Scene.at(level, center).budget(SceneVfx.Kind.COSMETIC, count);
		RandomSource random = level.getRandom();
		BlockPos.MutableBlockPos scratch = new BlockPos.MutableBlockPos();
		List<Spike> spikes = new ArrayList<>(count);
		for (int i = 0; i < count && !scene.isSkipped(); i++) {
			double a = random.nextDouble() * Math.PI * 2;
			double d = Math.sqrt(random.nextDouble()) * radius;
			double x = center.x + Math.cos(a) * d, z = center.z + Math.sin(a) * d;
			double surface = Terrain.surface(level, x, z, center.y, 3, 6, scratch);
			if (Double.isNaN(surface)) {
				continue;
			}
			double y = surface - center.y;
			x -= center.x;
			z -= center.z;
			float w = options.width() * (0.75f + random.nextFloat() * 0.5f);
			float h = options.height() * (0.7f + random.nextFloat() * 0.6f);
			float yaw = random.nextFloat() * 360;
			float leanX = (random.nextFloat() - 0.5f) * 24;
			float leanZ = (random.nextFloat() - 0.5f) * 24;
			Spike s = new Spike(null, x, y, z, yaw, leanX, leanZ, w, h, d);
			spikes.add(new Spike(scene.add(Displays.block(state, s.pose(0.02f))), x, y, z, yaw, leanX, leanZ, w, h, d));
		}
		spikes.sort(Comparator.comparingDouble(Spike::dist));

		int end = 0;
		for (Spike s : spikes) {
			int delay = 1 + (int) Math.round(radius <= 0 ? 0 : s.dist() / radius * options.stagger());
			float h = s.height();
			scene.at(delay, () -> {
				scene.tween(s.element(), s.pose(h * 1.15f), 2);
				double wx = center.x + s.x(), wy = center.y + s.y(), wz = center.z + s.z();
				level.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, level.getBlockState(BlockPos.containing(wx, wy - 0.5, wz))), wx, wy + 0.1, wz, 6, 0.4, 0.1, 0.4, 0.1);
			});
			scene.at(delay + 2, () -> scene.tween(s.element(), s.pose(h), 2));
			scene.at(delay + 3 + options.hold(), () -> scene.tween(s.element(), s.pose(0.02f), 6));
			end = Math.max(end, delay + options.hold() + 11);
		}
		if (!spikes.isEmpty()) {
			Sfx.play(level, center, SoundEvents.STONE.breakSound().orElseThrow().value(), 1.2f, 0.6f);
			scene.at(1, () -> Sfx.play(level, center, SoundEvents.GENERIC_EXPLODE.value(), 0.8f, 0.7f));
			scene.at(1 + options.stagger() / 2, () -> Sfx.play(level, center, SoundEvents.POINTED_DRIPSTONE_LAND, 1.2f, 0.6f));
		}
		return scene.lifetime(end + 1).start();
	}
}
