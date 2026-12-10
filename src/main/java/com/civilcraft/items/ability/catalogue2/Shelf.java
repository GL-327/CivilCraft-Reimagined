package com.civilcraft.items.ability.catalogue2;

import com.civilcraft.core.hud.ActionBar;
import com.civilcraft.core.text.Txt;
import com.civilcraft.items.ability.catalogue.Cat;
import com.civilcraft.items.ability.slayer.Gear;
import com.civilcraft.stats.damage.Damage;
import com.civilcraft.stats.damage.Hit;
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
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;

/** What the second shelf of the catalogue shares: a hit in weapon damage, a push that bosses shrug off and a sprite that opens and closes. */
final class Shelf {
	private Shelf() {
	}

	/** A melee hit for {@code hits} times what one swing of the held weapon does. */
	static Hit hit(ServerPlayer player, double hits) {
		return Hit.melee(Damage.meleeBase(player) * hits);
	}

	static Vec3 chest(Entity entity) {
		return entity.position().add(0, entity.getBbHeight() * 0.6, 0);
	}

	static void tell(ServerPlayer player, String text) {
		ActionBar.flash(player, Txt.of(text), 40);
	}

	/** Sets the velocity of something that can be controlled. Our own bosses stay where they are. */
	static void shove(LivingEntity target, Vec3 velocity) {
		if (!Gear.resistsControl(target)) {
			target.setDeltaMovement(velocity);
			target.needsSync = true;
		}
	}

	/** A sprite that always faces the viewer, opens over a third of its life and shrinks away at the end. */
	static Scene flash(ServerLevel level, Vec3 pos, String sprite, int rgb, double size, int ticks) {
		Scene scene = Scene.at(level, pos).budget(SceneVfx.Kind.COSMETIC, 1);
		ItemDisplayElement element = scene.add(Displays.billboard(Displays.fullBright(Displays.item(Fx.stack(sprite, rgb), Xf.identity().scale((float) (size * 0.2)))),
			Display.BillboardConstraints.CENTER));
		scene.at(1, () -> scene.tween(element, Xf.identity().scale((float) size), Math.max(2, ticks / 3)));
		scene.at(Math.max(3, ticks - 4), () -> scene.tween(element, Xf.identity().scale(0.05f), 4));
		return scene.lifetime(ticks).start();
	}

	static boolean on(ServerPlayer player) {
		return Cat.on(player);
	}
}
