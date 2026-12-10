package com.civilcraft.items.ability.wreckage;

import com.civilcraft.core.hud.ActionBar;
import com.civilcraft.core.text.Txt;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

/** Colours and small helpers the tunnel wreckage gear shares. */
final class Hue {
	static final int HAZARD = 0xFFC21A;
	static final int ORANGE = 0xFF7A1E;
	static final int RIM = 0x8CF2FF;
	static final int VIOLET = 0xC9A4FF;
	static final int FROST = 0xBFEFFF;
	static final int STEEL = 0xC4CCD6;
	static final int WHITE = 0xF4F8FF;
	static final int RED = 0xFF4A3C;

	private Hue() {
	}

	static Vec3 chest(Entity entity) {
		return entity.position().add(0, entity.getBbHeight() * 0.6, 0);
	}

	static void tell(ServerPlayer player, String text) {
		ActionBar.flash(player, Txt.of(text), 40);
	}

	/** Where the player's look ray first meets a block within {@code range}, or the end of the ray. */
	static Vec3 aim(ServerPlayer player, double range) {
		Vec3 eye = player.getEyePosition();
		Vec3 end = eye.add(player.getLookAngle().scale(range));
		BlockHitResult hit = player.level().clip(new ClipContext(eye, end, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, player));
		return hit.getType() == HitResult.Type.MISS ? end : hit.getLocation();
	}

	/** The first solid top within {@code depth} blocks under a point, else the point itself. */
	static Vec3 ground(ServerPlayer player, Vec3 from, double depth) {
		BlockHitResult down = player.level().clip(new ClipContext(from, from.add(0, -depth, 0), ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, player));
		return down.getType() == HitResult.Type.MISS ? from : down.getLocation();
	}

	/** A tint darkened by {@code k}: displays have no opacity, so a darker tint is how a sprite fades. */
	static int dim(int rgb, double k) {
		int r = (int) (((rgb >> 16) & 0xFF) * k);
		int g = (int) (((rgb >> 8) & 0xFF) * k);
		int b = (int) ((rgb & 0xFF) * k);
		return r << 16 | g << 8 | b;
	}
}
