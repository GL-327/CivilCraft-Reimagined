package com.civilcraft.world.structure;

import com.civilcraft.mobs.Loot;
import com.civilcraft.world.capitol.Capitol;
import java.util.List;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.Container;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;

/** Placing the prebuilt structures, putting them back and keeping them apart. */
public class StructureSitesTest {
	/** Far enough from the Capitol that nothing about it gets in the way. */
	private static final int AWAY = 4000;

	@GameTest
	public void everySpecLoadsWithNoUnknownBlock(GameTestHelper helper) {
		for (Sites.Site site : Sites.all()) {
			StructureSpec spec = StructureSpec.load(site.id());
			helper.assertTrue(spec != null, site.id() + " did not load");
			helper.assertTrue(!spec.cells().isEmpty(), site.id() + " has no blocks");
			helper.assertTrue(!spec.loot().isEmpty(), site.id() + " has no container");
		}
		for (String id : SiteLoot.itemIds()) {
			helper.assertTrue(Loot.resolve(id, 1) != null, "Site loot names " + id + " and nothing has that id");
		}
		helper.succeed();
	}

	@GameTest(maxTicks = 400)
	public void aSiteIsPlacedFilledAndPutBack(GameTestHelper helper) {
		ServerLevel level = helper.getLevel();
		StructureSpec spec = StructureSpec.load("rebuild_floor");
		BlockPos centre = away(0);
		pad(level, centre, 24);
		// Entities can only be added once the chunks have settled, so the rest waits a few ticks.
		helper.runAfterDelay(10, () -> {
			int rotation = 1;
			Placer.Check check = Placer.check(level, spec, rotation, centre.getX(), centre.getZ(), false);
			helper.assertTrue(check.plan() != null, "Flat ground was refused: " + check.refusal());
			Placer.Plan plan = check.plan();
			AABB box = new AABB(plan.x() - 1, 0, plan.z() - 1, plan.x() + plan.width() + 1, 200, plan.z() + plan.depth() + 1);
			int before = hash(level, plan.x() - 1, plan.z() - 1, plan.width() + 2, plan.depth() + 2, plan.base() - 8, plan.base() + spec.sizeY() + 2);

			PlacedSite site = Placer.place(plan, true, null);
			StructureSpec.Cell wall = spec.cells().stream().filter(cell -> cell.y() >= 1).findFirst().orElseThrow();
			int[] at = Placer.turn(spec, rotation, wall.x(), wall.z());
			BlockState there = level.getBlockState(new BlockPos(plan.x() + at[0], plan.base() + wall.y(), plan.z() + at[1]));
			helper.assertTrue(there.is(wall.state().getBlock()), "The block at " + wall + " is " + there);
			helper.assertTrue(site.containers.size() == spec.loot().size(), "Made " + site.containers.size() + " containers");
			for (long packed : site.containers) {
				BlockEntity entity = level.getBlockEntity(BlockPos.of(packed));
				helper.assertTrue(entity instanceof Container container && !container.isEmpty(), "A container at " + BlockPos.of(packed) + " is empty");
			}
			List<ArmorStand> stands = level.getEntitiesOfClass(ArmorStand.class, box, stand -> stand.entityTags().contains(Placer.TAG));
			helper.assertTrue(stands.size() == spec.stands().size(), "Found " + stands.size() + " stands for " + spec.stands().size());
			helper.assertTrue(stands.stream().allMatch(stand -> stand.isPermanentlyInvulnerable() && !stand.getItemBySlot(net.minecraft.world.entity.EquipmentSlot.CHEST).isEmpty()),
				"A stand can be hurt or wears nothing");
			helper.assertTrue(Structures.sites().contains(site), "The site was not recorded");
			helper.assertTrue(hash(level, plan.x() - 1, plan.z() - 1, plan.width() + 2, plan.depth() + 2, plan.base() - 8, plan.base() + spec.sizeY() + 2) != before,
				"Placing changed nothing");

			Placer.restore(level, site, true);
			helper.assertTrue(hash(level, plan.x() - 1, plan.z() - 1, plan.width() + 2, plan.depth() + 2, plan.base() - 8, plan.base() + spec.sizeY() + 2) == before,
				"The ground was not put back as it was");
			helper.assertTrue(level.getEntitiesOfClass(ArmorStand.class, box, stand -> stand.entityTags().contains(Placer.TAG)).isEmpty(), "A stand was left behind");
			helper.assertTrue(!Structures.sites().contains(site), "The record was left behind");
			helper.succeed();
		});
	}

	@GameTest(maxTicks = 400)
	public void aSecondSiteTooCloseIsRefused(GameTestHelper helper) {
		ServerLevel level = helper.getLevel();
		StructureSpec spec = StructureSpec.load("survey_station");
		BlockPos first = away(1);
		BlockPos near = first.offset(120, 0, 0);
		BlockPos far = first.offset(400, 0, 0);
		pad(level, first, 14);
		pad(level, near, 14);
		pad(level, far, 14);
		Placer.Check one = Placer.check(level, spec, 0, first.getX(), first.getZ(), false);
		helper.assertTrue(one.plan() != null, "Flat ground was refused: " + one.refusal());
		PlacedSite site = Placer.place(one.plan(), true, null);
		Placer.Check second = Placer.check(level, spec, 0, near.getX(), near.getZ(), false);
		helper.assertTrue(second.plan() == null && second.refusal().contains("within 300"), "A site 120 blocks away was allowed: " + second.refusal());
		Placer.Check third = Placer.check(level, spec, 0, far.getX(), far.getZ(), false);
		helper.assertTrue(third.plan() != null, "A site 400 blocks away was refused: " + third.refusal());
		Placer.restore(level, site, true);
		helper.succeed();
	}

	private static BlockPos away(int lane) {
		BlockPos capitol = Capitol.center();
		return new BlockPos(capitol.getX() + AWAY, 61, capitol.getZ() + AWAY + lane * 2000);
	}

	/** Loads the chunks round {@code centre} and makes the ground there flat: stone to y 60 and air above. */
	private static void pad(ServerLevel level, BlockPos centre, int half) {
		for (int x = centre.getX() - half; x <= centre.getX() + half; x++) {
			for (int z = centre.getZ() - half; z <= centre.getZ() + half; z++) {
				level.setChunkForced(x >> 4, z >> 4, true);
				level.getChunk(x >> 4, z >> 4);
				for (int y = 50; y <= 120; y++) {
					level.setBlock(new BlockPos(x, y, z), y <= 60 ? Blocks.STONE.defaultBlockState() : Blocks.AIR.defaultBlockState(), Block.UPDATE_CLIENTS);
				}
			}
		}
	}

	private static int hash(ServerLevel level, int x, int z, int width, int depth, int minY, int maxY) {
		int hash = 17;
		for (int y = minY; y <= maxY; y++) {
			for (int dz = 0; dz < depth; dz++) {
				for (int dx = 0; dx < width; dx++) {
					hash = hash * 31 + level.getBlockState(new BlockPos(x + dx, y, z + dz)).hashCode();
				}
			}
		}
		return hash;
	}
}
