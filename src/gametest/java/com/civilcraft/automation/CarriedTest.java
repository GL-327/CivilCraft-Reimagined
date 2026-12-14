package com.civilcraft.automation;

import com.civilcraft.items.CustomItems;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.item.ItemStack;

/** What was paid into a minion or a spawner is still in the item it becomes when it is picked up. */
public class CarriedTest {
	@GameTest
	public void aPickedUpMachineKeepsItsTierAndFuel(GameTestHelper helper) {
		String id = Minions.Kind.values()[0].itemId;
		ItemStack upgraded = Carried.item(id, 4, 90_000);
		helper.assertTrue(id.equals(CustomItems.idOf(upgraded)), "It came back as " + CustomItems.idOf(upgraded));
		helper.assertTrue(Carried.tier(upgraded, Minions.MAX_TIER) == 4, "The tier is " + Carried.tier(upgraded, Minions.MAX_TIER));
		helper.assertTrue(Carried.fuelMs(upgraded) == 90_000, "The fuel is " + Carried.fuelMs(upgraded));
		ItemStack fresh = Carried.item(id, 1, -5);
		helper.assertTrue(ItemStack.isSameItemSameComponents(fresh, CustomItems.stack(id, 1)), "A plain one no longer stacks with new ones");
		helper.assertTrue(Carried.tier(fresh, Minions.MAX_TIER) == 1, "A new one is tier " + Carried.tier(fresh, Minions.MAX_TIER));
		helper.succeed();
	}
}
