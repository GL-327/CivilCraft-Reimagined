package com.civilcraft.items.ability.strange;

import com.civilcraft.core.hud.ActionBar;
import com.civilcraft.core.text.Txt;
import com.civilcraft.items.Rarity;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;

/** Colours and small helpers the strange game gear shares. */
final class Strange {
	static final int BONE = 0xF2E8CF;
	static final int TEAL = 0x5FE6D2;
	static final int ICE = 0xAEE8FF;
	static final int VIOLET = 0xB690FF;
	static final int AMBER = 0xFFB45A;
	static final int RUST = 0xD2703E;
	static final int MOSS = 0xA9C86A;

	private Strange() {
	}

	static Vec3 chest(Entity entity) {
		return entity.position().add(0, entity.getBbHeight() * 0.6, 0);
	}

	static boolean live(ServerPlayer player) {
		return player.isAlive() && !player.hasDisconnected();
	}

	/** A short line on the action bar in the colour of the gear's rarity. */
	static void tell(ServerPlayer player, String text) {
		ActionBar.flash(player, Txt.of(String.format("&#%06x%s", Rarity.MYTHIC.color(), text)), 40);
	}

	/** The yaw that faces from one point to another, in Minecraft's convention. */
	static float yawTo(Vec3 from, Vec3 to) {
		return (float) Math.toDegrees(Math.atan2(-(to.x - from.x), to.z - from.z));
	}

	static int dim(int rgb, double k) {
		int r = (int) (((rgb >> 16) & 255) * k);
		int g = (int) (((rgb >> 8) & 255) * k);
		int b = (int) ((rgb & 255) * k);
		return (r << 16) | (g << 8) | b;
	}
}
