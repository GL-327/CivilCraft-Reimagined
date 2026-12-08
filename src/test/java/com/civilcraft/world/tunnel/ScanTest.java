package com.civilcraft.world.tunnel;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import java.util.SplittableRandom;
import org.junit.jupiter.api.Test;

class ScanTest {
	private static void fill(Scan scan, int x0, int y0, int z0, int x1, int y1, int z1, String id) {
		for (int y = y0; y <= y1; y++) {
			for (int z = z0; z <= z1; z++) {
				for (int x = x0; x <= x1; x++) {
					scan.set(x, y, z, id);
				}
			}
		}
	}

	/** Ground, a house with windows and a fence, trees, a pond, a sand patch and a few things that must never survive. */
	private static Scan village() {
		Scan scan = new Scan(64, 40, 64);
		fill(scan, 0, 0, 0, 63, 3, 63, "minecraft:stone");
		fill(scan, 0, 4, 0, 63, 5, 63, "minecraft:dirt");
		fill(scan, 0, 6, 0, 63, 6, 63, "minecraft:grass_block");
		fill(scan, 8, 7, 8, 19, 13, 17, "minecraft:spruce_planks");
		fill(scan, 9, 8, 9, 18, 12, 16, "minecraft:air");
		fill(scan, 8, 9, 12, 8, 10, 14, "minecraft:glass_pane");
		fill(scan, 7, 14, 7, 20, 14, 18, "minecraft:dark_oak_slab");
		fill(scan, 8, 7, 8, 8, 13, 8, "minecraft:stripped_oak_log");
		fill(scan, 30, 7, 8, 40, 7, 8, "minecraft:oak_fence");
		fill(scan, 40, 7, 30, 42, 14, 32, "minecraft:birch_log");
		fill(scan, 38, 14, 28, 44, 18, 34, "minecraft:birch_leaves");
		fill(scan, 50, 7, 50, 52, 12, 52, "minecraft:jungle_log");
		fill(scan, 47, 12, 47, 55, 16, 55, "minecraft:oak_leaves");
		fill(scan, 20, 6, 40, 34, 6, 54, "minecraft:water");
		fill(scan, 40, 6, 8, 52, 6, 20, "minecraft:red_sand");
		fill(scan, 24, 7, 24, 33, 12, 30, "minecraft:red_terracotta");
		fill(scan, 10, 7, 30, 18, 12, 38, "minecraft:blue_concrete");
		fill(scan, 20, 7, 20, 24, 10, 22, "minecraft:white_wool");
		fill(scan, 28, 7, 40, 33, 12, 44, "minecraft:gray_wool");
		fill(scan, 4, 7, 4, 6, 9, 6, "minecraft:snow_block");
		fill(scan, 56, 7, 4, 60, 10, 8, "minecraft:lava");
		scan.set(10, 7, 10, "minecraft:chest");
		scan.set(11, 7, 10, "minecraft:diamond_ore");
		scan.set(12, 7, 10, "minecraft:red_bed");
		scan.set(13, 7, 10, "minecraft:spawner");
		scan.set(14, 7, 10, "minecraft:gold_block");
		scan.set(15, 7, 10, "minecraft:oak_sign");
		scan.set(30, 7, 10, "minecraft:poppy");
		return scan;
	}

	private static final List<String> NEVER = List.of("chest", "ore", "bed", "spawner", "gold_block", "sign", "barrel", "furnace");

	@Test
	void palettePassMergesVariantsAndRemovesStoredThings() {
		assertEquals("minecraft:oak_planks", Palette.at("minecraft:spruce_planks", 1));
		assertEquals("minecraft:oak_planks", Palette.at("minecraft:crimson_stairs", 1));
		assertEquals("minecraft:stone", Palette.at("minecraft:stone_bricks", 1));
		assertEquals("minecraft:stone", Palette.at("minecraft:mossy_cobblestone_wall", 1));
		assertEquals("minecraft:oak_log", Palette.at("minecraft:stripped_cherry_log", 1));
		assertEquals("minecraft:oak_leaves", Palette.at("minecraft:azalea_leaves", 1));
		assertEquals("minecraft:glass", Palette.at("minecraft:cyan_stained_glass_pane", 1));
		assertEquals("minecraft:air", Palette.at("minecraft:torch", 1));
		assertEquals("minecraft:air", Palette.at("minecraft:short_grass", 1));
		assertEquals("minecraft:snow_block", Palette.at("minecraft:snow_block", 1));
		for (String block : List.of("chest", "ender_chest", "barrel", "furnace", "red_bed", "diamond_ore", "deepslate_gold_ore", "spawner",
			"trial_spawner", "diamond_block", "gold_block", "netherite_block", "oak_sign", "white_banner", "shulker_box", "purple_shulker_box",
			"hopper", "dispenser", "enchanting_table", "ancient_debris", "beacon", "lectern", "brewing_stand")) {
			for (int depth = 1; depth <= 4; depth++) {
				String made = Palette.at("minecraft:" + block, depth);
				assertTrue(made.equals("minecraft:oak_planks") || made.equals("minecraft:stone") || made.equals("minecraft:deepslate"), block + " became " + made);
			}
		}
	}

	@Test
	void everyDepthEndsInTheSameSmallSetOfBlocks() {
		java.util.Set<String> blocks = new java.util.HashSet<>();
		for (String id : List.of("grass_block", "dirt", "stone", "deepslate", "sandstone", "oak_planks", "oak_log", "oak_leaves", "glass",
			"water", "lava", "red_wool", "blue_wool", "white_wool", "gray_wool", "snow_block", "bricks", "magma_block", "yellow_wool")) {
			blocks.add(Palette.at("minecraft:" + id, 4));
		}
		assertEquals(java.util.Set.of("minecraft:grass_block", "minecraft:dirt", "minecraft:stone", "minecraft:oak_planks", "minecraft:water"), blocks);
	}

	@Test
	void resolutionTurnsEachCellIntoItsMostCommonBlock() {
		Scan scan = new Scan(4, 4, 4);
		fill(scan, 0, 0, 0, 1, 1, 1, "minecraft:stone");
		scan.set(0, 0, 0, "minecraft:dirt");
		// Three of eight cells are filled with stone and five are air: air wins and the cell is empty.
		fill(scan, 2, 0, 0, 3, 0, 0, "minecraft:stone");
		scan.set(2, 1, 0, "minecraft:stone");
		Scan out = Degrade.pass(scan, 1, 1);
		// Depth 1 cells are two wide, so the first cell is stone, filled whole; the second cell is mostly air.
		assertEquals("minecraft:stone", out.get(0, 0, 0));
		assertEquals("minecraft:stone", out.get(1, 1, 1));
		assertEquals("minecraft:air", out.get(2, 0, 0));
	}

	@Test
	void thinThingsVanishAtOnce() {
		Scan scan = new Scan(16, 8, 16);
		fill(scan, 0, 0, 0, 15, 2, 15, "minecraft:stone");
		fill(scan, 4, 3, 4, 4, 7, 4, "minecraft:stone");
		fill(scan, 8, 3, 8, 12, 3, 8, "minecraft:stone");
		Scan out = Degrade.pass(scan, 1, 7);
		assertEquals(0, out.thin());
		assertTrue(scan.thin() > 0);
	}

	@Test
	void airMajorityCellsAreEmptyAndBigThingsStay() {
		Scan scan = new Scan(12, 12, 12);
		fill(scan, 0, 0, 0, 11, 5, 11, "minecraft:stone");
		Scan out = Degrade.pass(scan, 2, 3);
		int ground = 0;
		for (int x = 0; x < 12; x++) {
			if (!out.isAir(x, 0, 5)) {
				ground++;
			}
		}
		assertTrue(ground >= 9);
		assertTrue(out.isAir(5, 11, 5) || out.solid() < scan.solid() * 1.3);
	}

	@Test
	void bleedSpreadsASurfaceOntoANeighbouringColumn() {
		int turned = 0;
		for (long seed = 0; seed < 20 && turned == 0; seed++) {
			Scan scan = new Scan(30, 30, 30);
			fill(scan, 0, 0, 0, 29, 5, 29, "minecraft:grass_block");
			fill(scan, 10, 6, 10, 19, 20, 19, "minecraft:oak_log");
			Scan out = Degrade.pass(scan, 4, seed);
			for (int y = 7; y < 21; y++) {
				if (out.get(15, y, 15).equals("minecraft:oak_planks") || out.get(15, y, 15).equals("minecraft:grass_block")) {
					turned += out.get(15, y, 15).equals("minecraft:grass_block") ? 1 : 0;
				}
			}
		}
		assertTrue(turned > 0, "A tree never turned into grass in 20 tries");
	}

	@Test
	void dropoutAndFloatersChangeSomethingButStayInTheBox() {
		Scan scan = new Scan(60, 40, 60);
		fill(scan, 0, 0, 0, 59, 10, 59, "minecraft:stone");
		Scan out = Degrade.pass(scan, 4, 99);
		int missing = 0;
		for (int x = 0; x < 60; x++) {
			for (int z = 0; z < 60; z++) {
				if (out.isAir(x, 2, z)) {
					missing++;
				}
			}
		}
		assertTrue(missing > 0);
		boolean floating = false;
		for (int y = 14; y < 40 && !floating; y++) {
			for (int z = 0; z < 60 && !floating; z++) {
				for (int x = 0; x < 60; x++) {
					floating |= !out.isAir(x, y, z);
				}
			}
		}
		assertTrue(floating, "Nothing floats above the ground");
	}

	@Test
	void driftLeansATallPillar() {
		Scan scan = new Scan(40, 60, 40);
		fill(scan, 16, 0, 16, 23, 59, 23, "minecraft:stone");
		boolean leaned = false;
		for (long seed = 0; seed < 10 && !leaned; seed++) {
			Scan out = Degrade.pass(scan, 4, seed);
			int lowest = -1;
			int highest = -1;
			for (int x = 0; x < 40; x++) {
				if (!out.isAir(x, 2, 20) && lowest < 0) {
					lowest = x;
				}
				if (!out.isAir(x, 55, 20) && highest < 0) {
					highest = x;
				}
			}
			leaned = lowest != highest;
		}
		assertTrue(leaned);
	}

	@Test
	void echoRepeatsPartOfTheBoxFromDepthThree() {
		Scan scan = new Scan(80, 40, 80);
		fill(scan, 0, 0, 0, 79, 3, 79, "minecraft:stone");
		fill(scan, 10, 4, 10, 30, 25, 30, "minecraft:oak_planks");
		int before = Degrade.pass(scan, 2, 4).solid();
		Scan three = Degrade.pass(scan, 3, 4);
		assertNotEquals(before, three.solid());
		assertTrue(Degrade.pass(scan, 3, 4).solid() == three.solid());
	}

	@Test
	void sameSeedGivesTheSameCopy() {
		Scan a = village().degradeTo(3, 42);
		Scan b = village().degradeTo(3, 42);
		assertTrue(java.util.Arrays.equals(a.cells, b.cells));
		assertFalse(java.util.Arrays.equals(a.cells, village().degradeTo(3, 43).cells));
	}

	@Test
	void eachDepthHasFewerKindsOfBlockAndNoMoreThinThings() {
		Scan scan = village();
		int kinds = scan.distinct();
		int thin = scan.thin();
		for (int depth = 1; depth <= 4; depth++) {
			scan = scan.degrade(depth, 11 + depth);
			assertTrue(scan.distinct() < kinds, "Depth " + depth + " has " + scan.distinct() + " kinds, depth before " + kinds);
			assertTrue(scan.thin() <= thin, "Depth " + depth + " has " + scan.thin() + " thin blocks, depth before " + thin);
			kinds = scan.distinct();
			thin = scan.thin();
		}
		assertTrue(kinds <= 5);
	}

	@Test
	void nothingWithStoredDataSurvivesAnyDepth() {
		Scan scan = village();
		for (int depth = 1; depth <= 4; depth++) {
			scan = scan.degrade(depth, 3);
			for (String id : scan.palette) {
				for (String never : NEVER) {
					assertFalse(id.contains(never), id + " survived depth " + depth);
				}
			}
		}
	}

	@Test
	void labelsLoseTheirOrderButKeepTheirLetters() {
		SplittableRandom random = new SplittableRandom(8);
		String label = "Banker";
		String last = label;
		for (int i = 0; i < 4; i++) {
			last = Degrade.shuffle(last, random);
		}
		assertNotEquals(label, last);
		char[] a = label.toCharArray();
		char[] b = last.toCharArray();
		java.util.Arrays.sort(a);
		java.util.Arrays.sort(b);
		assertTrue(java.util.Arrays.equals(a, b));
	}

	@Test
	void aLawnStaysGreenOnTopAtEveryDepth() {
		Scan scan = new Scan(60, 30, 60);
		fill(scan, 0, 0, 0, 59, 9, 59, "minecraft:dirt");
		fill(scan, 0, 10, 0, 59, 10, 59, "minecraft:grass_block");
		for (int depth = 1; depth <= 4; depth++) {
			Scan out = Degrade.pass(scan, depth, 21);
			int grass = 0;
			int columns = 0;
			for (int z = 0; z < 60; z++) {
				for (int x = 0; x < 60; x++) {
					int y = 29;
					while (y > 0 && out.isAir(x, y, z)) {
						y--;
					}
					columns++;
					grass += out.get(x, y, z).equals("minecraft:grass_block") ? 1 : 0;
				}
			}
			assertTrue(grass > columns * 0.7, "Depth " + depth + " kept grass on only " + grass + " of " + columns + " columns");
		}
	}
}
