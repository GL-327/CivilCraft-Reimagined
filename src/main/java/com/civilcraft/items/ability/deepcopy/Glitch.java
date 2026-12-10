package com.civilcraft.items.ability.deepcopy;

import com.civilcraft.vfx.Displays;
import com.civilcraft.vfx.Fx;
import com.civilcraft.vfx.Scene;
import com.civilcraft.vfx.SceneVfx;
import com.civilcraft.vfx.Xf;
import eu.pb4.polymer.virtualentity.api.elements.ItemDisplayElement;
import java.util.List;
import java.util.function.Predicate;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/**
 * The look of a failing scan, shared by every deep copy item: blocks that flicker on and off, a grid that sweeps the ground and a slab
 * of broken blocks standing a hand away from its own echo. Everything is a packet-only scene with a lifetime, so nothing is left behind.
 */
public final class Glitch {
	public static final int CYAN = 0x5FF3FF;
	public static final int MAGENTA = 0xFF4FD8;
	public static final int LIME = 0xC8FF5A;
	public static final int PALE = 0xF2FAFF;

	private static final float FIGURE_WIDTH = 1.5f;

	private Glitch() {
	}

	public static int dim(int rgb, double k) {
		int r = (int) (((rgb >> 16) & 0xFF) * k);
		int g = (int) (((rgb >> 8) & 0xFF) * k);
		int b = (int) ((rgb & 0xFF) * k);
		return r << 16 | g << 8 | b;
	}

	public static int lighten(int rgb, double k) {
		int r = (rgb >> 16) & 0xFF;
		int g = (rgb >> 8) & 0xFF;
		int b = rgb & 0xFF;
		return (int) (r + (255 - r) * k) << 16 | (int) (g + (255 - g) * k) << 8 | (int) (b + (255 - b) * k);
	}

	private static ItemDisplayElement piece(Scene scene, String sprite, int rgb, Xf xf) {
		return scene.add(Displays.fullBright(Displays.item(Fx.stack(sprite, rgb), xf)));
	}

	/** A dome and a column of glitch blocks that stutter in and out for {@code ticks}, the column only on every other frame. */
	public static Scene blocks(ServerLevel level, Vec3 pos, double radius, int rgb, int ticks) {
		int t = Math.max(6, ticks);
		float d = (float) (radius * 2);
		Scene scene = Scene.at(level, pos).budget(SceneVfx.Kind.COSMETIC, 2);
		ItemDisplayElement dome = piece(scene, "dome_glitch_blocks", rgb, hemi(d * 0.3f, 0));
		ItemDisplayElement column = piece(scene, "tube8_glitch_blocks", lighten(rgb, 0.4), shaft(0, d * 0.05f, d * 0.05f));
		scene.at(1, () -> {
			scene.tween(dome, hemi(d, 40), 2);
			scene.tween(column, shaft(0, d * 0.45f, d * 1.1f), 2);
		});
		scene.every(2, () -> {
			int frame = scene.age() / 2;
			boolean odd = frame % 2 == 1;
			dome.setItem(Fx.stack("dome_glitch_blocks", odd ? lighten(rgb, 0.5) : rgb));
			scene.tween(dome, hemi(d * (odd ? 0.92f : 1.0f), 40 + frame * 53), 1);
			scene.tween(column, odd ? shaft(frame * 31, d * 0.05f, d * 0.05f) : shaft(frame * 31, d * 0.45f, d * 1.1f), 1);
		});
		scene.at(Math.max(2, t - 3), () -> {
			scene.tween(dome, hemi(d * 0.2f, 200), 3);
			scene.tween(column, shaft(0, d * 0.05f, d * 0.05f), 3);
		});
		return scene.lifetime(t + 1).start();
	}

	/** A scanline grid lying on the ground, {@code length} along {@code yaw} and {@code width} across, drawn twice with the second copy sliding. */
	public static Scene scan(ServerLevel level, Vec3 centre, float yaw, double length, double width, int rgb, int ticks) {
		int t = Math.max(6, ticks);
		float w = (float) width;
		float l = (float) length;
		Scene scene = Scene.at(level, centre).budget(SceneVfx.Kind.COSMETIC, 2);
		ItemDisplayElement grid = piece(scene, "scanline_grid", rgb, lane(yaw, w * 0.2f, l, 0.06, 0));
		ItemDisplayElement sweep = piece(scene, "scanline_grid", lighten(rgb, 0.55), lane(yaw, w, l * 0.1f, 0.09, -l / 2));
		scene.at(1, () -> {
			scene.tween(grid, lane(yaw, w, l, 0.06, 0), 3);
			scene.tween(sweep, lane(yaw, w * 1.05f, l * 0.1f, 0.09, l / 2), Math.max(2, t - 4));
		});
		scene.every(2, () -> {
			boolean odd = scene.age() / 2 % 2 == 1;
			grid.setItem(Fx.stack("scanline_grid", odd ? dim(rgb, 0.55) : rgb));
		});
		scene.at(Math.max(2, t - 3), () -> {
			scene.tween(grid, lane(yaw, w * 0.1f, l, 0.06, 0), 3);
			scene.tween(sweep, lane(yaw, w * 0.1f, l * 0.02f, 0.09, l / 2), 3);
		});
		return scene.lifetime(t + 1).start();
	}

	/** A standing slab of broken blocks and a second one a hand away that jumps between two offsets, as a bad scan doubles an edge. */
	public static Scene echo(ServerLevel level, Vec3 pos, float yaw, double height, int rgb, int ticks) {
		int t = Math.max(6, ticks);
		float h = (float) Math.max(1.0, height) * 1.05f;
		Scene scene = Scene.at(level, pos).budget(SceneVfx.Kind.COSMETIC, 2);
		int soft = dim(rgb, 0.6);
		ItemDisplayElement body = piece(scene, "cross_glitch_blocks", rgb, slab(yaw, h, 0, 0, 0.1f));
		ItemDisplayElement twin = piece(scene, "cross_glitch_blocks", soft, slab(yaw, h, 0.28, 0.1, 0.1f));
		scene.at(1, () -> {
			scene.tween(body, slab(yaw, h, 0, 0, 1f), 2);
			scene.tween(twin, slab(yaw, h, 0.28, 0.1, 1f), 2);
		});
		scene.every(2, () -> {
			int frame = scene.age() / 2;
			boolean far = frame % 3 == 0;
			scene.tween(twin, slab(yaw, h, far ? -0.3 : 0.28, far ? -0.12 : 0.1, frame % 4 == 3 ? 0.02f : 1f), 1);
			scene.tween(body, slab(yaw, h, 0, 0, frame % 5 == 4 ? 0.02f : 1f), 1);
		});
		scene.at(Math.max(2, t - 6), () -> {
			body.setItem(Fx.stack("cross_glitch_blocks", dim(rgb, 0.5)));
			twin.setItem(Fx.stack("cross_glitch_blocks", dim(rgb, 0.3)));
		});
		scene.at(Math.max(3, t - 3), () -> {
			scene.tween(body, slab(yaw, h, 0, 0, 0.05f), 3);
			scene.tween(twin, slab(yaw, h, 0.5, 0.2, 0.05f), 3);
		});
		return scene.lifetime(t + 1).start();
	}

	/** How far the player can go along {@code dir} in half block steps before something solid is in the way. */
	public static Vec3 reach(ServerPlayer player, Vec3 dir, double max) {
		ServerLevel level = player.level();
		Vec3 start = player.position();
		Vec3 end = start;
		for (double d = 0.5; d <= max; d += 0.5) {
			Vec3 offset = dir.scale(d);
			if (!level.noCollision(player, player.getBoundingBox().move(offset))) {
				break;
			}
			end = start.add(offset);
		}
		return end;
	}

	/** Living entities standing in a strip that starts {@code from} blocks along {@code dir} from {@code origin} and runs to {@code to}. */
	public static List<LivingEntity> strip(ServerLevel level, Vec3 origin, Vec3 dir, double from, double to, double halfWidth, Predicate<LivingEntity> who) {
		Vec3 middle = origin.add(dir.scale((from + to) / 2));
		double reach = Math.max(to - from, halfWidth * 2) / 2 + halfWidth + 1;
		Vec3 side = new Vec3(-dir.z, 0, dir.x);
		return level.getEntitiesOfClass(LivingEntity.class, AABB.ofSize(middle, reach * 2, 6, reach * 2), e -> {
			if (!e.isAlive() || !who.test(e)) {
				return false;
			}
			Vec3 rel = e.position().subtract(origin);
			double along = rel.x * dir.x + rel.z * dir.z;
			double across = rel.x * side.x + rel.z * side.z;
			return along >= from && along <= to && Math.abs(across) <= halfWidth && Math.abs(e.getY() - origin.y) <= 3;
		});
	}

	/** A point {@code along} blocks from {@code origin} in direction {@code dir}, a little above the ground. */
	public static Vec3 at(Vec3 origin, Vec3 dir, double along, double up) {
		return origin.add(dir.x * along, up, dir.z * along);
	}

	private static Xf hemi(float diameter, float spin) {
		return Xf.at(0, diameter / 4, 0).rotY(spin).scale(diameter, diameter / 2, diameter);
	}

	private static Xf shaft(float spin, float width, float height) {
		return Xf.at(0, height / 2, 0).rotY(spin).scale(width, height, width);
	}

	/** Flat on the ground, {@code width} across and {@code length} along {@code yaw}, shifted {@code slide} along it. */
	private static Xf lane(float yaw, float width, float length, double lift, double slide) {
		double dx = -Math.sin(Math.toRadians(yaw)) * slide;
		double dz = Math.cos(Math.toRadians(yaw)) * slide;
		return Xf.at(dx, lift, dz).rotY(-yaw).rotX(90).scale(width, length, 1);
	}

	private static Xf slab(float yaw, float height, double sideways, double back, float size) {
		double cos = Math.cos(Math.toRadians(yaw));
		double sin = Math.sin(Math.toRadians(yaw));
		return Xf.at(cos * sideways - sin * back, height * 0.5, sin * sideways + cos * back).rotY(-yaw).scale(FIGURE_WIDTH * size, height * size, FIGURE_WIDTH * size);
	}
}
