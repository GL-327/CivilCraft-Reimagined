package com.civilcraft.vfx;

import eu.pb4.polymer.virtualentity.api.elements.DisplayElement;
import java.util.ArrayList;
import java.util.List;
import java.util.function.IntFunction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

/** Items or blocks circling an entity (charging, auras, set bonuses). */
public final class Orbit {
	private static final int KEYFRAMES_PER_TURN = 12;

	private Orbit() {
	}

	/** {@code lifetime <= 0} keeps the orbit until the returned scene is stopped or the entity goes away. */
	public static Scene items(Entity entity, List<ItemStack> items, double radius, int ticksPerTurn, int lifetime) {
		return run(entity, items.size(), radius, ticksPerTurn, lifetime,
			i -> Displays.fullBright(Displays.item(items.get(i), Xf.identity().scale(0.65f))));
	}

	public static Scene blocks(Entity entity, List<BlockState> blocks, double radius, int ticksPerTurn, int lifetime) {
		return run(entity, blocks.size(), radius, ticksPerTurn, lifetime,
			i -> Displays.fullBright(Displays.block(blocks.get(i), Xf.identity().scale(0.5f).centered())));
	}

	private static Scene run(Entity entity, int count, double radius, int ticksPerTurn, int lifetime, IntFunction<DisplayElement> make) {
		ServerLevel level = (ServerLevel) entity.level();
		Scene scene = Scene.on(entity).budget(SceneVfx.Kind.COSMETIC, count);
		if (lifetime > 0) {
			scene.lifetime(lifetime);
		}
		int period = Math.max(2, ticksPerTurn / KEYFRAMES_PER_TURN);
		float step = 360f * period / ticksPerTurn;
		double height = entity.getBbHeight() * 0.55;
		List<DisplayElement> elements = new ArrayList<>(count);
		for (int i = 0; i < count; i++) {
			DisplayElement e = make.apply(i);
			// The element is carried along by overridePos every keyframe (smoothed by the teleport duration)
			// instead of by a move packet per tick; the orbit itself is encoded in the transformation.
			e.setOverridePos(entity.position().add(0, height, 0));
			e.setTeleportDuration(period);
			elements.add(scene.add(e));
		}
		int[] frame = {0};
		scene.every(period, () -> {
			frame[0]++;
			Vec3 centre = entity.position().add(0, entity.getBbHeight() * 0.55, 0);
			for (int i = 0; i < count; i++) {
				float angle = 360f * i / count + frame[0] * step;
				double rad = Math.toRadians(angle);
				DisplayElement e = elements.get(i);
				e.setOverridePos(centre);
				boolean item = e instanceof eu.pb4.polymer.virtualentity.api.elements.ItemDisplayElement;
				Xf xf = Xf.at(Math.cos(rad) * radius, 0, Math.sin(rad) * radius).rotY(-angle).scale(item ? 0.65f : 0.5f);
				scene.tween(e, item ? xf : xf.centered(), period);
				if (item) {
					level.sendParticles(ParticleTypes.END_ROD, centre.x + Math.cos(rad) * radius, centre.y, centre.z + Math.sin(rad) * radius, 1, 0.08, 0.08, 0.08, 0);
				}
			}
		});
		return scene.start();
	}
}
