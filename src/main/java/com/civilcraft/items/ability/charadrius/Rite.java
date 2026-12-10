package com.civilcraft.items.ability.charadrius;

import com.civilcraft.core.hud.ActionBar;
import com.civilcraft.core.text.Txt;
import com.civilcraft.vfx.Displays;
import com.civilcraft.vfx.Fx;
import com.civilcraft.vfx.Scene;
import com.civilcraft.vfx.SceneVfx;
import com.civilcraft.vfx.Xf;
import eu.pb4.polymer.virtualentity.api.elements.ItemDisplayElement;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Display;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;

/** Colours and small effects the Charadrius gear shares. */
final class Rite {
	static final int WHITE = 0xF6F2E6;
	static final int GOLD = 0xFFD866;
	static final int PALE = 0xFFF1B8;
	static final int SICK = 0xB6E36A;
	static final int SOOT = 0x9A8878;
	static final int RED = 0xFF4A3C;

	private Rite() {
	}

	static Vec3 chest(Entity entity) {
		return entity.position().add(0, entity.getBbHeight() * 0.6, 0);
	}

	static void tell(ServerPlayer player, String text) {
		ActionBar.flash(player, Txt.of(text), 40);
	}

	/** A tint darkened by {@code k}: displays have no opacity, so a darker tint is how a sprite fades. */
	static int dim(int rgb, double k) {
		int r = (int) (((rgb >> 16) & 0xFF) * k);
		int g = (int) (((rgb >> 8) & 0xFF) * k);
		int b = (int) ((rgb & 0xFF) * k);
		return r << 16 | g << 8 | b;
	}

	/** A sigil that opens at {@code pos}, holds for a while and closes. It always faces the viewer. */
	static Scene sigil(ServerLevel level, Vec3 pos, int rgb, int ticks) {
		Scene scene = Scene.at(level, pos).budget(SceneVfx.Kind.COSMETIC, 1);
		ItemDisplayElement mark = scene.add(Displays.billboard(Displays.fullBright(Displays.item(Fx.stack("sigil", rgb), Xf.identity().scale(0.1f))),
			Display.BillboardConstraints.CENTER));
		scene.at(1, () -> scene.tween(mark, Xf.identity().scale(1.6f), 8));
		scene.at(Math.max(3, ticks - 6), () -> scene.tween(mark, Xf.identity().scale(0.05f), 6));
		return scene.lifetime(ticks).start();
	}
}
