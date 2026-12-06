package com.civilcraft.skills;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.civilcraft.gather.GatherBlocks;
import com.civilcraft.gather.Gathering.Kind;
import com.civilcraft.mobs.Family;
import net.minecraft.SharedConstants;
import net.minecraft.server.Bootstrap;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.CropBlock;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

class XpTableTest {
	@BeforeAll
	static void bootstrap() {
		SharedConstants.tryDetectVersion();
		Bootstrap.bootStrap();
	}

	@Test
	void blocksPayTheirCatalogValue() {
		assertEquals(3, XpTable.harvest(Kind.MINING, Blocks.STONE.defaultBlockState()));
		assertEquals(4, XpTable.harvest(Kind.MINING, Blocks.DEEPSLATE.defaultBlockState()));
		assertEquals(1, XpTable.harvest(Kind.MINING, Blocks.NETHERRACK.defaultBlockState()));
		assertEquals(150, XpTable.harvest(Kind.MINING, Blocks.ANCIENT_DEBRIS.defaultBlockState()));
		assertEquals(20, XpTable.harvest(Kind.MINING, Blocks.OBSIDIAN.defaultBlockState()));
		assertEquals(4, XpTable.harvest(Kind.FARMING, Blocks.WHEAT.defaultBlockState()));
		assertEquals(6, XpTable.harvest(Kind.FARMING, Blocks.PUMPKIN.defaultBlockState()));
		assertEquals(5, XpTable.harvest(Kind.FARMING, Blocks.MELON.defaultBlockState()));
		assertEquals(0, XpTable.harvest(Kind.FARMING, Blocks.KELP.defaultBlockState()));
	}

	@Test
	void tierAndRingMultipliers() {
		assertEquals(1, XpTable.tierMultiplier(0));
		assertEquals(1.5, XpTable.tierMultiplier(1));
		assertEquals(3.5, XpTable.tierMultiplier(5));
		assertEquals(6, XpTable.tierMultiplier(10));
		assertEquals(1, XpTable.ringMultiplier(0));
		assertEquals(1, XpTable.ringMultiplier(1));
		assertEquals(1.25, XpTable.ringMultiplier(2));
		assertEquals(1.5, XpTable.ringMultiplier(3));
		assertEquals(2, XpTable.ringMultiplier(4));
	}

	@Test
	void flatBossRewards() {
		assertEquals(2_000, XpTable.slayerBoss(Family.ZOMBIE, 1));
		assertEquals(8_000, XpTable.slayerBoss(Family.ZOMBIE, 2));
		assertEquals(60_000, XpTable.slayerBoss(Family.WARDEN, 2));
		assertEquals(15_000, XpTable.worldBoss(1));
		assertEquals(10_500, XpTable.worldBoss(2), 1e-9);
		assertEquals(6_000, XpTable.worldBoss(3), 1e-9);
		assertEquals(1_200, XpTable.riftGuardian(3));
		assertEquals(3_000, XpTable.nemesis(3));
	}

	@Test
	void blocksAreClassifiedByTheirKind() {
		assertEquals(Kind.MINING, GatherBlocks.kindOf(Blocks.STONE.defaultBlockState()));
		assertEquals(Kind.FARMING, GatherBlocks.kindOf(Blocks.SUGAR_CANE.defaultBlockState()));
		assertEquals(Kind.FARMING, GatherBlocks.kindOf(Blocks.WHEAT.defaultBlockState()));
		assertEquals(Kind.MINING, GatherBlocks.kindOf(Blocks.ANCIENT_DEBRIS.defaultBlockState()));
	}

	@Test
	void cropsCountOnlyWhenFullyGrown() {
		var young = Blocks.WHEAT.defaultBlockState();
		var grown = young.setValue(CropBlock.AGE, 7);
		assertFalse(GatherBlocks.mature(young));
		assertTrue(GatherBlocks.mature(grown));
		assertFalse(GatherBlocks.mature(Blocks.NETHER_WART.defaultBlockState()));
		assertTrue(GatherBlocks.mature(Blocks.PUMPKIN.defaultBlockState()));
	}

	@Test
	void placementTrackingSkipsCropsThatArePlantedOnPurpose() {
		assertTrue(GatherBlocks.tracksPlacement(Blocks.STONE.defaultBlockState()));
		assertTrue(GatherBlocks.tracksPlacement(Blocks.PUMPKIN.defaultBlockState()));
		assertFalse(GatherBlocks.tracksPlacement(Blocks.WHEAT.defaultBlockState()));
		assertFalse(GatherBlocks.tracksPlacement(Blocks.NETHER_WART.defaultBlockState()));
	}

	@Test
	void brewingXpFollowsTheCatalogAndDoublesOncePerKindPerDay() {
		SkillData data = new SkillData();
		assertEquals(40, XpSources.brewXp(data, "awkward", XpSources.Form.DRINK, 100), "first of the day pays double");
		assertEquals(20, XpSources.brewXp(data, "awkward", XpSources.Form.DRINK, 100));
		assertEquals(40, XpSources.brewXp(data, "awkward", XpSources.Form.DRINK, 101), "a new day");
		assertEquals(120, XpSources.brewXp(data, "swiftness", XpSources.Form.DRINK, 100));
		assertEquals(60, XpSources.brewXp(data, "swiftness", XpSources.Form.DRINK, 100));
		assertEquals(180, XpSources.brewXp(data, "strong_swiftness", XpSources.Form.DRINK, 100));
		assertEquals(180, XpSources.brewXp(data, "long_swiftness", XpSources.Form.DRINK, 100));
		assertEquals(180, XpSources.brewXp(data, "swiftness", XpSources.Form.SPLASH, 100), "(60 + 30) x2, a separate kind");
		assertEquals(90, XpSources.brewXp(data, "swiftness", XpSources.Form.SPLASH, 100));
	}
}
