package com.civilcraft.settlement;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.civilcraft.settlement.scan.Cell;
import com.civilcraft.settlement.scan.Feature;
import com.civilcraft.settlement.scan.Kind;
import net.minecraft.SharedConstants;
import net.minecraft.server.Bootstrap;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BedPart;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

class BlockClassesTest {
	@BeforeAll
	static void boot() {
		SharedConstants.tryDetectVersion();
		Bootstrap.bootStrap();
	}

	private static Cell of(BlockState state) {
		return BlockClasses.of(state);
	}

	@Test
	void wallsAreSolidAndAirIsAir() {
		assertEquals(Kind.SOLID, of(Blocks.STONE.defaultBlockState()).kind());
		assertEquals(Kind.SOLID, of(Blocks.OAK_PLANKS.defaultBlockState()).kind());
		assertEquals(Kind.SOLID, of(Blocks.GLASS.defaultBlockState()).kind());
		assertEquals(Kind.SOLID, of(Blocks.OAK_SLAB.defaultBlockState()).kind());
		assertEquals(Kind.SOLID, of(Blocks.OAK_STAIRS.defaultBlockState()).kind());
		assertEquals(Kind.AIR, of(Blocks.AIR.defaultBlockState()).kind());
		assertEquals(Kind.AIR, of(Blocks.CAVE_AIR.defaultBlockState()).kind());
		assertEquals("minecraft:stone", of(Blocks.STONE.defaultBlockState()).block());
	}

	@Test
	void doorsTrapdoorsAndGatesAreWalkableWalls() {
		assertEquals(Kind.PASSAGE, of(Blocks.OAK_DOOR.defaultBlockState()).kind());
		assertEquals(Kind.PASSAGE, of(Blocks.OAK_TRAPDOOR.defaultBlockState()).kind());
		assertEquals(Kind.PASSAGE, of(Blocks.OAK_FENCE_GATE.defaultBlockState()).kind());
		assertEquals(Kind.PASSAGE, of(Blocks.IRON_DOOR.defaultBlockState()).kind());
	}

	@Test
	void fencesAreNoWall() {
		assertEquals(Kind.FENCE, of(Blocks.OAK_FENCE.defaultBlockState()).kind());
		assertEquals(Kind.FENCE, of(Blocks.COBBLESTONE_WALL.defaultBlockState()).kind());
	}

	@Test
	void waterIsFluid() {
		assertEquals(Kind.FLUID, of(Blocks.WATER.defaultBlockState()).kind());
		assertEquals(Kind.FLUID, of(Blocks.LAVA.defaultBlockState()).kind());
	}

	@Test
	void plantsAndTorchesAreOpen() {
		assertEquals(Kind.OPEN, of(Blocks.TORCH.defaultBlockState()).kind());
		assertEquals(Kind.OPEN, of(Blocks.SHORT_GRASS.defaultBlockState()).kind());
		assertEquals(Kind.OPEN, of(Blocks.OAK_SIGN.defaultBlockState()).kind());
	}

	@Test
	void onlyTheHeadOfABedCountsAsABed() {
		BlockState head = Blocks.BED.red().defaultBlockState().setValue(BlockStateProperties.BED_PART, BedPart.HEAD);
		BlockState foot = Blocks.BED.red().defaultBlockState().setValue(BlockStateProperties.BED_PART, BedPart.FOOT);
		assertEquals(Feature.BED, of(head).feature());
		assertEquals(Feature.NONE, of(foot).feature());
		assertEquals(Kind.OPEN, of(head).kind());
		assertTrue(of(foot).supports());
	}

	@Test
	void workstationsAndContainersAreSolidFurniture() {
		assertEquals(Feature.WORKSTATION, of(Blocks.CRAFTING_TABLE.defaultBlockState()).feature());
		assertEquals(Feature.WORKSTATION, of(Blocks.SMITHING_TABLE.defaultBlockState()).feature());
		assertEquals(Feature.WORKSTATION, of(Blocks.COMPOSTER.defaultBlockState()).feature());
		assertEquals(Feature.WORKSTATION, of(Blocks.LECTERN.defaultBlockState()).feature());
		assertEquals(Feature.WORKSTATION, of(Blocks.GRINDSTONE.defaultBlockState()).feature());
		assertEquals(Kind.SOLID, of(Blocks.STONECUTTER.defaultBlockState()).kind());
		assertEquals(Feature.CONTAINER, of(Blocks.CHEST.defaultBlockState()).feature());
		assertEquals(Feature.CONTAINER, of(Blocks.BARREL.defaultBlockState()).feature());
		assertEquals(Kind.SOLID, of(Blocks.CHEST.defaultBlockState()).kind());
	}

	@Test
	void everyJobBlockIsAWorkstationOrABarrel() {
		for (Job job : Job.values()) {
			String block = job.block;
			Feature feature = of(net.minecraft.core.registries.BuiltInRegistries.BLOCK.getValue(net.minecraft.resources.Identifier.parse(block)).defaultBlockState()).feature();
			assertTrue(feature == Feature.WORKSTATION || block.equals("minecraft:barrel"), block + " is " + feature);
		}
	}

	@Test
	void decorationsAreRecognised() {
		assertEquals(Feature.DECORATION, of(Blocks.CARPET.red().defaultBlockState()).feature());
		assertEquals(Feature.DECORATION, of(Blocks.LANTERN.defaultBlockState()).feature());
		assertEquals(Feature.DECORATION, of(Blocks.CANDLE.defaultBlockState()).feature());
		assertEquals(Feature.DECORATION, of(Blocks.BANNER.red().defaultBlockState()).feature());
		assertEquals(Feature.DECORATION, of(Blocks.FLOWER_POT.defaultBlockState()).feature());
		assertEquals(Feature.DECORATION, of(Blocks.BOOKSHELF.defaultBlockState()).feature());
		assertTrue(of(Blocks.CARPET.red().defaultBlockState()).supports());
		assertFalse(of(Blocks.LANTERN.defaultBlockState()).supports());
	}

	@Test
	void growingCropsMarkTheirFarmland() {
		assertEquals(Feature.CROP, of(Blocks.WHEAT.defaultBlockState()).feature());
		assertEquals(Feature.CROP, of(Blocks.CARROTS.defaultBlockState()).feature());
		assertEquals("minecraft:farmland", of(Blocks.FARMLAND.defaultBlockState()).block());
		assertEquals(Kind.SOLID, of(Blocks.FARMLAND.defaultBlockState()).kind());
		assertEquals("minecraft:dirt_path", of(Blocks.DIRT_PATH.defaultBlockState()).block());
	}
}
