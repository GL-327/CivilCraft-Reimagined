package com.civilcraft.items.ability.directorate;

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
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;

/** Colours and small effects the top floor gear shares. */
final class Dais {
	static final int GOLD = 0xFFD866;
	static final int RED = 0xE5483A;
	static final int GREEN = 0x4FD18C;
	static final int PAPER = 0xF4ECD2;
	static final int INK = 0x9DB4D8;

	private Dais() {
	}

	static Vec3 chest(Entity entity) {
		return entity.position().add(0, entity.getBbHeight() * 0.6, 0);
	}

	static void tell(ServerPlayer player, String text) {
		ActionBar.flash(player, Txt.of(text), 40);
	}

	/** A flat sprite lying on the ground that grows from {@code from} to {@code to} blocks across and turns slowly. */
	static Scene flat(ServerLevel level, Vec3 pos, String sprite, int rgb, float from, float to, int grow, int ticks, float spin) {
		Scene scene = Scene.at(level, pos).budget(SceneVfx.Kind.COSMETIC, 1);
		return lay(scene, sprite, rgb, from, to, grow, ticks, spin);
	}

	/** The same, riding an entity so it follows its feet. */
	static Scene flatOn(Entity entity, String sprite, int rgb, float from, float to, int grow, int ticks, float spin) {
		Scene scene = Scene.on(entity).budget(SceneVfx.Kind.COSMETIC, 1);
		return lay(scene, sprite, rgb, from, to, grow, ticks, spin);
	}

	private static Scene lay(Scene scene, String sprite, int rgb, float from, float to, int grow, int ticks, float spin) {
		ItemDisplayElement el = scene.add(Displays.fullBright(Displays.item(Fx.stack(sprite, rgb), Xf.at(0, 0.07, 0).rotX(90).scale(from))));
		scene.at(1, () -> scene.tween(el, Xf.at(0, 0.07, 0).rotX(90).scale(to), grow));
		if (spin != 0) {
			scene.every(2, () -> scene.tween(el, Xf.at(0, 0.07, 0).rotY(scene.age() * spin).rotX(90).scale(to), 2));
		}
		if (ticks > 0) {
			scene.lifetime(ticks);
		}
		return scene.start();
	}
}
