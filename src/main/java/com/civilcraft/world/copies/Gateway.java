package com.civilcraft.world.copies;

import com.civilcraft.vfx.Displays;
import com.civilcraft.vfx.Scene;
import com.civilcraft.vfx.Sfx;
import com.civilcraft.vfx.Terrain;
import com.civilcraft.vfx.Xf;
import eu.pb4.polymer.virtualentity.api.elements.BlockDisplayElement;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;

/**
 * The look of a tunnel or rift: a torn glowing pane, leaning crying-obsidian spires rooted directly into terrain
 * and a terrain-conforming stone/obsidian plinth ring (never a floating flat slab).
 */
public final class Gateway {
	public static final int OPEN_COLOUR = 0x8FD8FF;
	static final int SHUT_COLOUR = 0x3A2A55;

	private Gateway() {
	}

	/** Builds the gateway on {@code host}, grounded cleanly into the terrain around the host's anchor. */
	public static BlockDisplayElement build(Scene host, int colour, float size) {
		return build(host, colour, size, true);
	}

	/** A dead one is dark, still and has no light in it. */
	public static BlockDisplayElement build(Scene host, int colour, float size, boolean alive) {
		ServerLevel level = host.level();
		Vec3 at = host.pos();
		BlockPos.MutableBlockPos scratch = new BlockPos.MutableBlockPos();

		BlockDisplayElement pane = host.add(Displays.fullBright(Displays.block(Displays.glass(colour),
			Xf.at(0, 0, 0).scale(3.8f * size, 6.8f * size, 0.28f * size).pivot(0.5f, 0, 0.5f).move(0, -0.35 * size, 0))));

		// Four jagged crying-obsidian spires anchored at each spire's own terrain surface so none float on slopes.
		for (int i = 0; i < 4; i++) {
			double ox = (i - 1.5) * 1.55 * size;
			double oz = (i % 2 == 0 ? 0.35 : -0.35) * size;
			double dy = groundOffset(level, at, ox, oz, scratch);
			float height = (6.5f - i * 0.65f) * size;
			float lean = (i - 1.5f) * 8.5f;
			host.add(Displays.fullBright(Displays.block(Blocks.CRYING_OBSIDIAN.defaultBlockState(),
				Xf.at(0, 0, 0).scale(0.42f * size, height, 0.42f * size).rotZ(lean).pivot(0.5f, 0, 0.5f).move(ox, dy - 0.55 * size, oz))));
		}

		// Compact ground-embedded central hearth plus 10 terrain-hugging obsidian/accent boundary stones.
		host.add(Displays.fullBright(Displays.block(Blocks.OBSIDIAN.defaultBlockState(),
			Xf.at(0, 0, 0).scale(2.8f * size, 0.45f, 2.8f * size).pivot(0.5f, 0, 0.5f).move(0, -0.32, 0))));
		host.add(Displays.fullBright(Displays.block(Displays.concrete(colour),
			Xf.at(0, 0, 0).scale(2.2f * size, 0.46f, 2.2f * size).pivot(0.5f, 0, 0.5f).move(0, -0.30, 0))));

		int stones = 10;
		double radius = 3.4 * size;
		for (int i = 0; i < stones; i++) {
			double angle = Math.PI * 2 * i / stones;
			double ox = Math.cos(angle) * radius;
			double oz = Math.sin(angle) * radius;
			double dy = groundOffset(level, at, ox, oz, scratch);
			var block = i % 2 == 0 ? Blocks.OBSIDIAN.defaultBlockState() : Displays.concrete(colour);
			host.add(Displays.fullBright(Displays.block(block,
				Xf.at(0, 0, 0).scale(0.85f * size, 0.42f, 0.85f * size).rotY((float) Math.toDegrees(-angle)).pivot(0.5f, 0, 0.5f)
					.move(ox, dy - 0.28, oz))));
		}

		if (!alive) {
			return pane;
		}
		host.every(20, () -> {
			Sfx.circle(level, at.add(0, 0.25, 0), 3.6 * size, ParticleTypes.PORTAL, 20);
			Sfx.burst(level, at.add(0, 3.6 * size, 0), ParticleTypes.REVERSE_PORTAL, 8, 0.3);
		});
		return pane;
	}

	private static double groundOffset(ServerLevel level, Vec3 anchor, double ox, double oz, BlockPos.MutableBlockPos scratch) {
		double y = Terrain.surface(level, anchor.x + ox, anchor.z + oz, anchor.y, 4, 5, scratch);
		return Double.isNaN(y) ? 0 : Math.clamp(y - anchor.y, -3.5, 3.5);
	}
}
