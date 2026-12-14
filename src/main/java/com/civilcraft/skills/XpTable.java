package com.civilcraft.skills;

import com.civilcraft.gather.GatherBlocks;
import com.civilcraft.gather.Gathering;
import com.civilcraft.mobs.Family;
import java.util.Map;
import net.fabricmc.fabric.api.tag.convention.v2.ConventionalBlockTags;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.monster.cubemob.AbstractCubeMob;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;

/** The XP values of the catalog: what each block, mob and boss is worth. */
public final class XpTable {
	private static final Map<Block, Integer> MINING = Map.ofEntries(
		Map.entry(Blocks.STONE, 3), Map.entry(Blocks.GRANITE, 3), Map.entry(Blocks.DIORITE, 3), Map.entry(Blocks.ANDESITE, 3),
		Map.entry(Blocks.DEEPSLATE, 4), Map.entry(Blocks.TUFF, 4), Map.entry(Blocks.NETHERRACK, 1),
		Map.entry(Blocks.NETHER_QUARTZ_ORE, 12), Map.entry(Blocks.NETHER_GOLD_ORE, 10), Map.entry(Blocks.ANCIENT_DEBRIS, 150),
		Map.entry(Blocks.OBSIDIAN, 20), Map.entry(Blocks.AMETHYST_CLUSTER, 6));

	private static final Map<Block, Integer> FARMING = Map.ofEntries(
		Map.entry(Blocks.WHEAT, 4), Map.entry(Blocks.CARROTS, 3), Map.entry(Blocks.POTATOES, 3), Map.entry(Blocks.BEETROOTS, 4),
		Map.entry(Blocks.NETHER_WART, 5), Map.entry(Blocks.PUMPKIN, 6), Map.entry(Blocks.MELON, 5), Map.entry(Blocks.SUGAR_CANE, 2),
		Map.entry(Blocks.COCOA, 4), Map.entry(Blocks.SWEET_BERRY_BUSH, 2), Map.entry(Blocks.CACTUS, 2));

	private static final Map<EntityType<?>, Integer> MOBS = Map.ofEntries(
		Map.entry(EntityTypes.ZOMBIE, 12), Map.entry(EntityTypes.HUSK, 12), Map.entry(EntityTypes.DROWNED, 12),
		Map.entry(EntityTypes.SKELETON, 12), Map.entry(EntityTypes.STRAY, 12), Map.entry(EntityTypes.BOGGED, 12),
		Map.entry(EntityTypes.SPIDER, 10), Map.entry(EntityTypes.CAVE_SPIDER, 8), Map.entry(EntityTypes.CREEPER, 15),
		Map.entry(EntityTypes.ENDERMAN, 30), Map.entry(EntityTypes.WITCH, 20), Map.entry(EntityTypes.PILLAGER, 15),
		Map.entry(EntityTypes.VINDICATOR, 15), Map.entry(EntityTypes.EVOKER, 40), Map.entry(EntityTypes.RAVAGER, 80),
		Map.entry(EntityTypes.PIGLIN, 15), Map.entry(EntityTypes.PIGLIN_BRUTE, 40), Map.entry(EntityTypes.HOGLIN, 25),
		Map.entry(EntityTypes.BLAZE, 25), Map.entry(EntityTypes.GHAST, 30), Map.entry(EntityTypes.WITHER_SKELETON, 35),
		Map.entry(EntityTypes.GUARDIAN, 20), Map.entry(EntityTypes.PHANTOM, 15), Map.entry(EntityTypes.WARDEN, 500));

	private static final int OTHER_HOSTILE = 10;
	private static final int OTHER_PASSIVE = 5;
	private static final Map<EntityType<?>, Integer> PASSIVE_MOBS = Map.ofEntries(
		Map.entry(EntityTypes.CHICKEN, 4), Map.entry(EntityTypes.RABBIT, 4), Map.entry(EntityTypes.BAT, 3),
		Map.entry(EntityTypes.COD, 3), Map.entry(EntityTypes.SALMON, 3), Map.entry(EntityTypes.PUFFERFISH, 4),
		Map.entry(EntityTypes.TROPICAL_FISH, 3), Map.entry(EntityTypes.SQUID, 4), Map.entry(EntityTypes.GLOW_SQUID, 5),
		Map.entry(EntityTypes.PIG, 6), Map.entry(EntityTypes.SHEEP, 6), Map.entry(EntityTypes.COW, 7),
		Map.entry(EntityTypes.MOOSHROOM, 8), Map.entry(EntityTypes.GOAT, 7), Map.entry(EntityTypes.HORSE, 8),
		Map.entry(EntityTypes.DONKEY, 7), Map.entry(EntityTypes.MULE, 7), Map.entry(EntityTypes.LLAMA, 7),
		Map.entry(EntityTypes.CAMEL, 8), Map.entry(EntityTypes.WOLF, 8), Map.entry(EntityTypes.FOX, 5),
		Map.entry(EntityTypes.BEE, 4), Map.entry(EntityTypes.TURTLE, 6), Map.entry(EntityTypes.PANDA, 9),
		Map.entry(EntityTypes.POLAR_BEAR, 14), Map.entry(EntityTypes.IRON_GOLEM, 35), Map.entry(EntityTypes.SNOW_GOLEM, 6),
		Map.entry(EntityTypes.DOLPHIN, 7), Map.entry(EntityTypes.STRIDER, 8), Map.entry(EntityTypes.VILLAGER, 4));
	private static final Map<Family, Integer> SLAYER = Map.of(
		Family.ZOMBIE, 2_000, Family.SPIDER, 2_500, Family.SKELETON, 3_000, Family.SLIME, 3_500,
		Family.ENDERMAN, 6_000, Family.PIGLIN, 8_000, Family.WARDEN, 15_000);
	private static final double[] WORLD_BOSS_PARTICIPATION = {1.0, 0.7, 0.4};

	private XpTable() {
	}

	/** XP of one harvested block, 0 for a farmable that pays nothing (kelp). */
	public static int harvest(Gathering.Kind kind, BlockState state) {
		return switch (kind) {
			case MINING -> mining(state);
			case FARMING -> FARMING.getOrDefault(state.getBlock(), 0);
			case FORAGING -> forage(state);
		};
	}

	private static int mining(BlockState state) {
		Integer fixed = MINING.get(state.getBlock());
		if (fixed != null) {
			return fixed;
		}
		if (state.is(ConventionalBlockTags.COAL_ORES)) {
			return 10;
		}
		if (state.is(ConventionalBlockTags.COPPER_ORES)) {
			return 8;
		}
		if (state.is(ConventionalBlockTags.IRON_ORES)) {
			return 15;
		}
		if (state.is(ConventionalBlockTags.GOLD_ORES)) {
			return 20;
		}
		if (state.is(ConventionalBlockTags.REDSTONE_ORES)) {
			return 12;
		}
		if (state.is(ConventionalBlockTags.LAPIS_ORES)) {
			return 15;
		}
		if (state.is(ConventionalBlockTags.DIAMOND_ORES)) {
			return 60;
		}
		return state.is(ConventionalBlockTags.EMERALD_ORES) ? 80 : 0;
	}

	private static int forage(BlockState state) {
		return switch (GatherBlocks.woodType(state)) {
			case "crimson", "warped" -> 10;
			case "spruce", "dark_oak", "jungle", "mangrove" -> 9;
			default -> 8;
		};
	}

	/** Combat XP of a kill before level, tier and ring multipliers; includes passive and neutral mobs. */
	public static int mobKill(LivingEntity mob) {
		if (mob instanceof AbstractCubeMob slime) {
			return switch (slime.getSize()) {
				case 1 -> 2;
				case 2 -> 6;
				default -> 12;
			};
		}
		Integer fixed = MOBS.get(mob.getType());
		if (fixed != null) {
			return fixed;
		}
		if (mob instanceof Enemy) {
			return OTHER_HOSTILE;
		}
		Integer passive = PASSIVE_MOBS.get(mob.getType());
		if (passive != null) {
			return passive;
		}
		return mob.getType() == EntityTypes.ARMOR_STAND || mob.getType() == EntityTypes.PLAYER ? 0 : OTHER_PASSIVE;
	}

	/** Mob level bonus: level 1 pays x1.0, scaling up by +8% per level above 1. */
	public static double levelMultiplier(int level) {
		return level <= 1 ? 1.0 : 1.0 + (level - 1) * 0.08;
	}

	/** Mob tiers pay x1.5 (Enhanced) up to x6 (Eternal). */
	public static double tierMultiplier(int tier) {
		return tier <= 0 ? 1 : 1 + tier * 0.5;
	}

	/** Danger rings: the calm lands and ring I pay x1, then x1.25, x1.5 and x2 on the frontier. */
	public static double ringMultiplier(int ring) {
		return switch (ring) {
			case 2 -> 1.25;
			case 3 -> 1.5;
			case 4 -> 2;
			default -> 1;
		};
	}

	/** Mobs from spawners and mob farms pay a tenth. */
	public static final double FARMED_MOB_SHARE = 0.1;

	/** Combat XP for killing a slayer boss; tier 2 pays four times tier 1. For the slayer feature to hand out. */
	public static double slayerBoss(Family family, int tier) {
		return SLAYER.getOrDefault(family, 0) * (tier >= 2 ? 4 : 1);
	}

	/** {@code participationTier} is 1 to 3 as in the world boss reward tiers. */
	public static double worldBoss(int participationTier) {
		return 15_000 * WORLD_BOSS_PARTICIPATION[Math.clamp(participationTier, 1, 3) - 1];
	}

	public static double riftGuardian(int riftTier) {
		return 400.0 * riftTier;
	}

	public static double nemesis(int rank) {
		return 1_000.0 * rank;
	}
}
