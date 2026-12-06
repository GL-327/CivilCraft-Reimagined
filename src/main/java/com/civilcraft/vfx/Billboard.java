package com.civilcraft.vfx;

import eu.pb4.polymer.virtualentity.api.elements.TextDisplayElement;
import java.util.List;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Display;
import net.minecraft.world.phys.Vec3;

/** A multi-line text board; the text stands on {@code pos} and faces the way an entity with that yaw would. */
public final class Billboard {
	private static final float DEFAULT_SCALE = 2.5f;

	private final Scene scene;
	private final TextDisplayElement text;

	private Billboard(Scene scene, TextDisplayElement text) {
		this.scene = scene;
		this.text = text;
	}

	public static Billboard create(ServerLevel level, Vec3 pos, float yaw, List<Component> lines) {
		Scene scene = Scene.at(level, pos).budget(SceneVfx.Kind.ESSENTIAL, 1);
		// Scaled so the letters are readable from 5 to 8 blocks, on a dark plate that holds up against sky and snow.
		TextDisplayElement text = Displays.fullBright(Displays.text(join(lines), Xf.identity().scale(DEFAULT_SCALE)));
		text.setBackground(0xC0101018);
		text.setShadow(true);
		text.setYaw(yaw);
		text.setViewRange(0.8f);
		scene.add(text);
		scene.start();
		return new Billboard(scene, text);
	}

	public Billboard setLines(List<Component> lines) {
		text.setText(join(lines));
		scene.touch();
		return this;
	}

	/** ARGB; alpha 0 removes the backing. */
	public Billboard background(int argb) {
		text.setBackground(argb);
		scene.touch();
		return this;
	}

	/** True turns the board to face each viewer; false keeps the fixed yaw. */
	public Billboard facesViewer(boolean value) {
		Displays.billboard(text, value ? Display.BillboardConstraints.VERTICAL : Display.BillboardConstraints.FIXED);
		scene.touch();
		return this;
	}

	public Billboard scale(float scale) {
		text.setTransformation(Xf.identity().scale(scale).build());
		scene.touch();
		return this;
	}

	public void stop() {
		scene.stop();
	}

	public Scene scene() {
		return scene;
	}

	private static Component join(List<Component> lines) {
		MutableComponent out = Component.empty();
		for (int i = 0; i < lines.size(); i++) {
			if (i > 0) {
				out.append("\n");
			}
			out.append(lines.get(i));
		}
		return out;
	}
}
