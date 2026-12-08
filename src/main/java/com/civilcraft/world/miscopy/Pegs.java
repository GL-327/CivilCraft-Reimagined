package com.civilcraft.world.miscopy;

import com.civilcraft.core.text.Txt;
import com.civilcraft.settlement.Settlements;
import com.civilcraft.vfx.Displays;
import com.civilcraft.vfx.Scene;
import com.civilcraft.vfx.SceneVfx;
import com.civilcraft.vfx.WorldProps;
import com.civilcraft.vfx.Xf;
import com.civilcraft.world.capitol.Capitol;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Display;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.Vec3;

/** Old MFLUX survey pegs at fixed distances from the Capitol. Props are rebuilt whenever their chunk loads. */
final class Pegs {
	private static final String KEY = "miscopy_peg";

	private Pegs() {
	}

	static void register(ServerLevel level) {
		BlockPos centre = Capitol.center();
		for (MiscopyRules.Peg peg : MiscopyRules.pegs(centre.getX(), centre.getZ())) {
			WorldProps.put(level, new BlockPos(peg.x(), level.getMinY(), peg.z()), KEY, () -> build(level, peg));
		}
	}

	private static Scene build(ServerLevel level, MiscopyRules.Peg peg) {
		LevelChunk chunk = level.getChunkSource().getChunkNow(peg.x() >> 4, peg.z() >> 4);
		int ground = chunk == null ? level.getMinY() : chunk.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, peg.x() & 15, peg.z() & 15);
		BlockPos at = new BlockPos(peg.x(), ground, peg.z());
		Scene scene = Scene.at(level, Vec3.atBottomCenterOf(at));
		if (Settlements.at(level, at) != null) {
			return scene.start();
		}
		scene.budget(SceneVfx.Kind.ESSENTIAL, 2);
		scene.add(Displays.skyLit(Displays.block(Blocks.IRON_BARS.defaultBlockState(), Xf.at(-0.5, 0, -0.5).scale(1, 3, 1))));
		scene.add(Displays.billboard(Displays.text(Txt.of(peg.labelTop() + "\n" + peg.labelBottom()), Xf.at(0, 3.1, 0).scale(0.6f)), Display.BillboardConstraints.CENTER));
		return scene.start();
	}
}
