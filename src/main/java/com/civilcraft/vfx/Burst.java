package com.civilcraft.vfx;

import eu.pb4.polymer.virtualentity.api.elements.DisplayElement;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Function;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

/** A shell of small pieces that expands to the radius and, optionally, collapses again. */
public final class Burst {
	public record Options(int count, int expand, int hold, int collapse, float size) {
		public static final Options DEFAULT = new Options(28, 6, 2, 6, 0.4f);
	}

	private Burst() {
	}

	public static Scene sphere(ServerLevel level, Vec3 center, double radius, BlockState state, Options o) {
		return shell(level, center, radius, o, xf -> Displays.block(state, xf.centered()));
	}

	public static Scene sphere(ServerLevel level, Vec3 center, double radius, ItemStack stack, Options o) {
		return shell(level, center, radius, o, xf -> Displays.item(stack, xf));
	}

	private static Scene shell(ServerLevel level, Vec3 center, double radius, Options o, Function<Xf, DisplayElement> make) {
		Scene scene = Scene.at(level, center).budget(SceneVfx.Kind.COSMETIC, o.count());
		var random = level.getRandom();
		List<DisplayElement> pieces = new ArrayList<>(o.count());
		List<double[]> dirs = new ArrayList<>(o.count());
		for (int i = 0; i < o.count() && !scene.isSkipped(); i++) {
			pieces.add(scene.add(Displays.fullBright(make.apply(Xf.identity().scale(0.01f)))));
			dirs.add(Geo.spherePoint(i, o.count()));
		}
		float[] spin = new float[pieces.size()];
		for (int i = 0; i < spin.length; i++) {
			spin[i] = random.nextFloat() * 160;
		}
		boolean items = !pieces.isEmpty() && pieces.get(0) instanceof eu.pb4.polymer.virtualentity.api.elements.ItemDisplayElement;
		scene.at(1, () -> place(scene, pieces, dirs, spin, radius, o.size(), items, o.expand()));
		int back = 1 + o.expand() + o.hold();
		scene.at(back, () -> place(scene, pieces, dirs, spin, 0, 0.01f, items, o.collapse()));
		return scene.lifetime(back + o.collapse() + 1).start();
	}

	private static void place(Scene scene, List<DisplayElement> pieces, List<double[]> dirs, float[] spin, double r, float size, boolean items, int ticks) {
		for (int i = 0; i < pieces.size(); i++) {
			double[] d = dirs.get(i);
			Xf xf = Xf.at(d[0] * r, d[1] * r, d[2] * r).rotY(r > 0 ? spin[i] : 0).scale(size);
			scene.tween(pieces.get(i), items ? xf : xf.centered(), ticks);
		}
	}
}
