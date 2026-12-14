package com.civilcraft.mobs.look;

import com.civilcraft.vfx.Displays;
import com.civilcraft.vfx.Scene;
import com.civilcraft.vfx.SceneVfx;
import com.civilcraft.vfx.Xf;
import eu.pb4.polymer.virtualentity.api.elements.ItemDisplayElement;
import java.util.HashMap;
import java.util.Map;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.monster.cubemob.AbstractCubeMob;
import net.minecraft.world.item.ItemDisplayContext;

/**
 * One item display that rides on a mob and turns with its body: horns, plates, a crown, a lamp. The model is built with the mob's
 * feet at the middle of its floor, forward along +Z. It costs one display element and a yaw check every two ticks, and it is
 * packets only, so nothing is saved with the world.
 */
final class LookShell {
	private static final int PERIOD = 2;
	private static final float TURN_THRESHOLD = 3;
	private static final Map<Mob, LookShell> ACTIVE = new HashMap<>();

	private final Mob mob;
	private final Scene scene;
	private final ItemDisplayElement element;
	private final double base;
	private final double zoom;
	private final int size;
	private double scale;
	private final double lift;
	private float lastYaw = Float.NaN;

	private LookShell(Mob mob, Look look) {
		this.mob = mob;
		this.base = mob.getAttributeValue(Attributes.SCALE) * look.zoom();
		this.size = look.size();
		this.zoom = look.zoom();
		this.scale = sized();
		this.lift = look.lift();
		this.scene = Scene.on(mob).budget(SceneVfx.Kind.COSMETIC, 1);
		this.element = scene.add(Displays.item(LookItems.shell(look.shell()), Xf.identity().scale(0.01f), ItemDisplayContext.FIXED));
	}

	static void attach(Mob mob, Look look) {
		release(mob);
		LookShell shell = new LookShell(mob, look);
		ACTIVE.put(mob, shell);
		shell.place(mob.yBodyRot, 0);
		shell.scene.every(PERIOD, () -> {
			if (mob.isRemoved()) {
				release(mob);
			} else if (Math.abs(Mth.wrapDegrees(mob.yBodyRot - shell.lastYaw)) > TURN_THRESHOLD || shell.sized() != shell.scale) {
				shell.scale = shell.sized();
				shell.place(mob.yBodyRot, PERIOD);
			}
		});
		shell.scene.start();
	}

	static void release(Mob mob) {
		LookShell shell = ACTIVE.remove(mob);
		if (shell != null) {
			shell.scene.stop();
		}
	}

	static void clear() {
		ACTIVE.values().forEach(shell -> shell.scene.stop());
		ACTIVE.clear();
	}

	static int count() {
		return ACTIVE.size();
	}

	/** The shell's scale now: the mob's own, and for a slime the size it has against the size the shell was drawn for. */
	private double sized() {
		return size > 0 && mob instanceof AbstractCubeMob slime ? base * slime.getSize() / size : base;
	}

	private void place(float yaw, int ticks) {
		lastYaw = yaw;
		// A model's middle sits on the display's origin, so lift it by half its height to put its floor under the mob's feet.
		Xf xf = Xf.at(0, (0.5 + lift) * scale, 0).rotY(-yaw).scale((float) scale);
		if (ticks > 0) {
			scene.tween(element, xf, ticks);
		} else {
			element.setTransformation(xf.build());
		}
	}
}
