package com.civilcraft.items.ability.reatom;

import com.civilcraft.core.hud.ActionBar;
import com.civilcraft.core.text.Txt;
import com.civilcraft.vfx.Fx;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/** Colours and small effects the reatomised gear shares. */
final class Smoke {
	static final int SMOKE = 0xC9C3BA;
	static final int ASH = 0x8E8780;
	static final int EMBER = 0xFF8A3D;
	static final int GLOW = 0xFFB45E;
	static final int CLEAN = 0xF4F1EA;

	private Smoke() {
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

	/** A cloud of smoke with embers in it. */
	static void puff(ServerLevel level, Vec3 pos, double radius, int count) {
		Fx.burst(level, pos, radius, SMOKE, count, 18, "smoke_puff");
		Fx.burst(level, pos, radius * 0.8, EMBER, Math.max(2, count / 3), 22, "ember");
	}

	/** The body finishing itself: a clean ring on the ground and shards of white rising out of it. */
	static void rebuilt(ServerLevel level, Vec3 pos) {
		Fx.ring(level, pos, 2.0, CLEAN, 14, "ring_clean");
		Fx.shards(level, pos, 0.9, CLEAN, 8, 18);
		Fx.pillar(level, pos, 3, 0.5, GLOW, 12);
	}

	/**
	 * How far the player can travel along {@code dir} from where they stand, up to {@code reach} blocks, without ending inside
	 * a block. Returns the last free spot.
	 */
	static Vec3 slide(ServerLevel level, ServerPlayer player, Vec3 dir, double reach) {
		Vec3 start = player.position();
		Vec3 last = start;
		for (double step = 0.5; step <= reach; step += 0.5) {
			Vec3 spot = start.add(dir.scale(step));
			AABB box = player.getBoundingBox().move(spot.subtract(start));
			if (!level.noCollision(box)) {
				break;
			}
			last = spot;
		}
		return last;
	}
}
