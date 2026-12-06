package com.civilcraft.skills;

import com.civilcraft.mobs.boss.BossFight;
import com.civilcraft.core.Tasks;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.BiomeTags;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.level.block.Blocks;

/** The condition under which a stat perk applies; {@link #factor} is how many times its value counts (0 for not at all). */
public enum When {
	ALWAYS, RESTED, BELOW_Y0, BELOW_Y30, RAIN, CLEAR_DAY, CLEAR_WEATHER, NIGHT, ON_FARMLAND, ON_LEAVES, SWIMMING,
	LOW_HP, EFFECT_ACTIVE, LAVA_HOOK, BOSS_FIGHT, IN_FOREST, FOREST_NIGHT, PER_TEN_LEVELS, BUFF;

	/** Seconds without taking damage before the Second Breath perk starts. */
	private static final int REST_TICKS = 5 * 20;

	double factor(ServerPlayer player, Perk perk, int skillLevel) {
		ServerLevel level = player.level();
		return switch (this) {
			case ALWAYS -> 1;
			case RESTED -> Tasks.tick() - Perks.lastDamaged(player) >= REST_TICKS ? 1 : 0;
			case BELOW_Y0 -> player.getY() < 0 ? 1 : 0;
			case BELOW_Y30 -> player.getY() < -30 ? 1 : 0;
			case RAIN -> level.isRainingAt(player.blockPosition()) ? 1 : 0;
			case CLEAR_DAY -> level.isBrightOutside() && !level.isRaining() ? 1 : 0;
			case CLEAR_WEATHER -> !level.isRaining() && !level.isThundering() ? 1 : 0;
			case NIGHT -> level.isDarkOutside() ? 1 : 0;
			case ON_FARMLAND -> level.getBlockState(player.blockPosition().below()).is(Blocks.FARMLAND) ? 1 : 0;
			case ON_LEAVES -> level.getBlockState(player.blockPosition().below()).is(BlockTags.LEAVES) ? 1 : 0;
			case SWIMMING -> player.isInWater() ? 1 : 0;
			// Reads vanilla health directly: the HEALTH stat is what this source is helping to compute.
			case LOW_HP -> player.getHealth() / player.getMaxHealth() < 0.2 ? 1 : 0;
			case EFFECT_ACTIVE -> player.getActiveEffects().isEmpty() ? 0 : 1;
			case LAVA_HOOK -> player.fishing != null && player.fishing.isInLava() ? 1 : 0;
			case BOSS_FIGHT -> inBossFight(player) ? 1 : 0;
			case IN_FOREST -> inForest(player, level) ? 1 : 0;
			case FOREST_NIGHT -> level.isDarkOutside() && inForest(player, level) ? 1 : 0;
			case PER_TEN_LEVELS -> skillLevel / 10;
			case BUFF -> Perks.buffActive(player, perk) ? 1 : 0;
		};
	}

	static boolean inForest(ServerPlayer player, ServerLevel level) {
		BlockPos pos = player.blockPosition();
		return level.getBiome(pos).is(BiomeTags.IS_FOREST);
	}

	private static boolean inBossFight(ServerPlayer player) {
		for (BossFight fight : BossFight.active()) {
			if (fight.present().contains(player)) {
				return true;
			}
		}
		return false;
	}
}
