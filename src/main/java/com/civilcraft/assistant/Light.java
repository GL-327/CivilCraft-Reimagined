package com.civilcraft.assistant;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.LightLayer;

/**
 * The light on her while she stands beside a player. She is drawn on their screen, but she is meant to be standing where they
 * stand, so she takes the light of that place: dim and cold at night and in the dark, warm by a flame, blue under water. The
 * client tints her pictures with one colour, and this is that colour.
 */
final class Light {
	/** Even in the pitch dark she can still be made out. She is in their eye, after all. */
	static final double FLOOR = 0.42;
	/** Colours move in steps of this, so a flicker of the light does not send her again. It divides 255, so daylight is white. */
	static final int STEP = 15;
	static final int FULL = 15;

	private Light() {
	}

	/** The colour of the light at the player's eyes. White in full daylight. */
	static int at(ServerPlayer player) {
		ServerLevel level = player.level();
		BlockPos eyes = BlockPos.containing(player.getEyePosition());
		return shade(level.getBrightness(LightLayer.BLOCK, eyes), sky(level, eyes), level.getSkyDarken(), player.isUnderWater());
	}

	/** How bright it is at the player's eyes, from 0 in the dark to 15 in the sun. */
	static int level(ServerPlayer player) {
		ServerLevel level = player.level();
		BlockPos eyes = BlockPos.containing(player.getEyePosition());
		return Math.clamp(Math.max(level.getBrightness(LightLayer.BLOCK, eyes), sky(level, eyes) - level.getSkyDarken()), 0, FULL);
	}

	private static int sky(ServerLevel level, BlockPos pos) {
		return level.dimensionType().hasSkyLight() ? level.getBrightness(LightLayer.SKY, pos) : 0;
	}

	/**
	 * The colour for these light levels. {@code block} is the light of flames and lamps, {@code sky} the light the sky could give
	 * here and {@code darken} how much of that the hour and the weather take away.
	 */
	static int shade(int block, int sky, int darken, boolean underwater) {
		double fromSky = Math.clamp((sky - darken) / (double) FULL, 0, 1);
		double fromFlame = Math.clamp(block / (double) FULL, 0, 1);
		double lit = Math.max(fromSky, fromFlame);
		double bright = FLOOR + (1 - FLOOR) * Math.pow(lit, 0.7);
		// A flame is warm. The dark, and what the moon gives, is cold.
		double warm = Math.max(0, fromFlame - fromSky) * 0.8;
		double cold = 1 - lit;
		double red = bright * (1 - 0.18 * cold);
		double green = bright * (1 - 0.10 * cold) * (1 - 0.07 * warm);
		double blue = bright * (1 - 0.24 * warm);
		if (underwater) {
			red *= 0.72;
			green *= 0.90;
		}
		return step(red) << 16 | step(green) << 8 | step(blue);
	}

	private static int step(double share) {
		return Math.clamp(Math.round(share * 255 / STEP) * STEP, 0, 255);
	}
}
