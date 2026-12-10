package com.civilcraft.world.tunnel.run;

import com.civilcraft.vfx.Displays;
import com.civilcraft.vfx.Scene;
import com.civilcraft.vfx.Sfx;
import com.civilcraft.vfx.Xf;
import eu.pb4.polymer.virtualentity.api.elements.BlockDisplayElement;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;

/** The look of a tunnel: the same torn pane, leaning crying obsidian and ground glyph the rifts have, at any size. */
public final class Gateway {
	public static final int OPEN_COLOUR = 0x8FD8FF;
	static final int SHUT_COLOUR = 0x3A2A55;

	private Gateway() {
	}

	/** Builds the tunnel on {@code host}, standing on the host's anchor. The pane comes back so its colour can change. */
	public static BlockDisplayElement build(Scene host, int colour, float size) {
		BlockDisplayElement pane = host.add(Displays.fullBright(Displays.block(Displays.glass(colour), Xf.at(0, 0, 0).scale(4.2f * size, 7f * size, 0.3f * size).centered().move(0, 3.6 * size, 0))));
		for (int i = 0; i < 4; i++) {
			float lean = (i - 1.5f) * 9;
			host.add(Displays.fullBright(Displays.block(Blocks.CRYING_OBSIDIAN.defaultBlockState(),
				Xf.at(0, 0, 0).scale(0.4f * size, (8f - i) * size, 0.4f * size).rotZ(lean).centered().move((i - 1.5) * 1.6 * size, 3.8 * size, 0))));
		}
		host.add(Displays.fullBright(Displays.block(Displays.concrete(colour), Xf.at(0, 0, 0).scale(10f * size, 0.05f, 10f * size).centered().move(0, 0.03, 0))));
		host.add(Displays.fullBright(Displays.block(Blocks.OBSIDIAN.defaultBlockState(), Xf.at(0, 0, 0).scale(10.6f * size, 0.04f, 10.6f * size).centered().move(0, 0.01, 0))));
		Vec3 at = host.pos();
		host.every(20, () -> {
			Sfx.circle(host.level(), at.add(0, 0.2, 0), 5 * size, ParticleTypes.PORTAL, 24);
			Sfx.burst(host.level(), at.add(0, 4 * size, 0), ParticleTypes.REVERSE_PORTAL, 8, 0.3);
		});
		return pane;
	}
}
