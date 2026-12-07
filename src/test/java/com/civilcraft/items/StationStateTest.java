package com.civilcraft.items;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.civilcraft.items.reforge.Reforges;
import com.civilcraft.items.station.AltarState;
import com.civilcraft.items.station.AnvilState;
import com.civilcraft.items.station.StationItems;
import com.civilcraft.stats.StatMap;
import java.util.List;
import java.util.UUID;
import net.minecraft.core.RegistryAccess;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class StationStateTest {
	private static final UUID ALICE = UUID.randomUUID();
	private static final UUID BOB = UUID.randomUUID();

	private Recipe ascend;
	private Recipe relic;

	@BeforeAll
	static void bootstrap() {
		TestItems.bootstrap();
		StationItems.registries = () -> RegistryAccess.EMPTY;
	}

	@BeforeEach
	void declare() {
		TestItems.reset();
		CustomItem.of("test_ingot", "Test Ingot", ItemKind.MATERIAL, Rarity.UNCOMMON).look(Look.of(Items.COAL)).register();
		CustomItem.of("test_core", "Test Core", ItemKind.MATERIAL, Rarity.RARE).look(Look.of(Items.COAL)).register();
		CustomItem.of("test_relic", "Test Relic", ItemKind.MATERIAL, Rarity.EPIC).look(Look.of(Items.COAL)).register();
		CustomItem.of("test_blade", "Test Blade", ItemKind.SWORD, Rarity.RARE).look(Look.of(Items.IRON_SWORD))
			.upgraded("Ascended", StatMap.of()).register();
		ascend = Recipe.upgrade("test_blade").with("test_ingot", 32, 2).with("test_core", 1).register();
		relic = Recipe.shapeless("test_relic", 1).with("test_core", 1).with("test_ingot", 16, 2).station(Station.ALTAR).register();
		Recipe.shapeless("test_relic", 1).with("test_core", 3).register();
	}

	private static ItemStack stack(String id, int count) {
		return CustomItems.stack(id, count);
	}

	private static ItemStack battleWornBlade() {
		ItemStack blade = stack("test_blade", 1);
		ItemData.setReforge(blade, "keen");
		ItemData.setEnchant(blade, "sharpness", 3);
		ItemData.addKills(blade, 42);
		return blade;
	}

	@Test
	void theItemInHandPicksTheRecipesItCanStart() {
		assertEquals(List.of(ascend), AltarState.candidates(stack("test_blade", 1)));
		assertEquals(List.of(relic), AltarState.candidates(stack("test_core", 1)));
		assertEquals(List.of(relic), AltarState.candidates(stack("test_ingot", 16)));
		assertTrue(AltarState.candidates(stack("test_ingot", 15)).isEmpty());
		assertTrue(AltarState.candidates(stack("test_relic", 1)).isEmpty());
		assertTrue(AltarState.candidates(new ItemStack(Items.DIAMOND)).isEmpty());
	}

	@Test
	void anAlreadyUpgradedItemCannotStartTheUpgradeAgain() {
		ItemStack blade = stack("test_blade", 1);
		ItemData.setUpgraded(blade, true);
		assertTrue(AltarState.candidates(blade).isEmpty());
	}

	@Test
	void upgradeKeepsReforgeEnchantsAndCountersAndOnlySetsTheFlag() {
		AltarState altar = new AltarState();
		ItemStack blade = battleWornBlade();
		assertTrue(altar.begin(ALICE, ascend, blade, 1));
		assertTrue(blade.isEmpty());
		assertEquals(List.of("32x test_ingot", "32x test_ingot", "1x test_core").size(), altar.remaining().size());
		assertFalse(altar.ready());

		ItemStack ingots = stack("test_ingot", 64);
		assertEquals(AltarState.Add.PLACED, altar.add(ingots, 2));
		assertEquals(32, ingots.getCount());
		assertEquals(AltarState.Add.PLACED, altar.add(ingots, 3));
		assertEquals(AltarState.Add.NOT_NEEDED, altar.add(ingots, 4));
		ItemStack core = stack("test_core", 2);
		assertEquals(AltarState.Add.PLACED, altar.add(core, 5));
		assertEquals(1, core.getCount());
		assertTrue(altar.ready());

		altar.finish(6);
		assertTrue(altar.hasResult());
		ItemStack result = altar.takeResult();
		assertEquals("test_blade", CustomItems.idOf(result));
		ItemData data = ItemData.of(result);
		assertTrue(data.upgraded());
		assertEquals("keen", data.reforge());
		assertEquals(3, data.enchant("sharpness"));
		assertEquals(42, data.kills());
		assertTrue(altar.idle());
		assertTrue(altar.cancel().isEmpty());
	}

	@Test
	void aPlainRecipeUsesTheHeldIngredientAsTheCentre() {
		AltarState altar = new AltarState();
		ItemStack cores = stack("test_core", 5);
		assertTrue(altar.begin(ALICE, relic, cores, 1));
		assertEquals(4, cores.getCount());
		assertEquals(2, altar.remaining().size());
		ItemStack ingots = stack("test_ingot", 40);
		assertEquals(AltarState.Add.PLACED, altar.add(ingots, 2));
		assertEquals(AltarState.Add.PLACED, altar.add(ingots, 3));
		assertEquals(8, ingots.getCount());
		assertTrue(altar.ready());
		altar.finish(4);
		ItemStack result = altar.takeResult();
		assertEquals("test_relic", CustomItems.idOf(result));
		assertEquals(1, result.getCount());
	}

	@Test
	void tooSmallAStackIsRefusedAndStrangersAreNotNeeded() {
		AltarState altar = new AltarState();
		assertTrue(altar.begin(ALICE, ascend, stack("test_blade", 1), 1));
		ItemStack few = stack("test_ingot", 10);
		assertEquals(AltarState.Add.TOO_FEW, altar.add(few, 2));
		assertEquals(32, altar.shortBy(few));
		assertEquals(10, few.getCount());
		assertEquals(AltarState.Add.NOT_NEEDED, altar.add(new ItemStack(Items.DIAMOND), 3));
		assertEquals(AltarState.Add.NOT_NEEDED, altar.add(stack("test_relic", 1), 3));
	}

	@Test
	void aSecondPlayerCannotTakeOverASession() {
		AltarState altar = new AltarState();
		assertTrue(altar.begin(ALICE, ascend, stack("test_blade", 1), 1));
		ItemStack other = stack("test_blade", 1);
		assertFalse(altar.begin(BOB, ascend, other, 2));
		assertEquals(1, other.getCount());
		assertEquals(ALICE, altar.owner());
	}

	@Test
	void cancelReturnsEverythingExactlyOnce() {
		AltarState altar = new AltarState();
		altar.begin(ALICE, ascend, battleWornBlade(), 1);
		altar.add(stack("test_ingot", 32), 2);
		altar.add(stack("test_core", 1), 3);
		List<ItemStack> back = altar.cancel();
		assertEquals(3, back.size());
		assertEquals(32, back.stream().filter(s -> CustomItems.idOf(s).equals("test_ingot")).mapToInt(ItemStack::getCount).sum());
		assertEquals("keen", ItemData.of(back.stream().filter(s -> CustomItems.idOf(s).equals("test_blade")).findFirst().orElseThrow()).reforge());
		assertTrue(altar.idle());
		assertTrue(altar.cancel().isEmpty());
	}

	@Test
	void cancelAfterTheRitualReturnsTheResult() {
		AltarState altar = new AltarState();
		altar.begin(ALICE, ascend, stack("test_blade", 1), 1);
		altar.add(stack("test_ingot", 32), 2);
		altar.add(stack("test_ingot", 32), 3);
		altar.add(stack("test_core", 1), 4);
		altar.finish(5);
		List<ItemStack> back = altar.cancel();
		assertEquals(1, back.size());
		assertTrue(ItemData.of(back.getFirst()).upgraded());
	}

	@Test
	void finishNeedsEveryIngredient() {
		AltarState altar = new AltarState();
		altar.begin(ALICE, ascend, stack("test_blade", 1), 1);
		assertThrows(IllegalStateException.class, () -> altar.finish(2));
	}

	@Test
	void midCraftStateSurvivesASaveAndLoad() {
		AltarState altar = new AltarState();
		altar.begin(ALICE, ascend, battleWornBlade(), 10);
		altar.add(stack("test_ingot", 32), 20);

		AltarState loaded = AltarState.fromJson(altar.toJson());
		assertEquals(ALICE, loaded.owner());
		assertEquals(ascend, loaded.recipe());
		assertEquals(20, loaded.touched());
		assertEquals("keen", ItemData.of(loaded.centre()).reforge());
		assertEquals(32, loaded.pedestal(0).getCount());
		assertTrue(loaded.pedestal(1).isEmpty());
		assertEquals(2, loaded.remaining().size());
		assertEquals(altar.toJson(), loaded.toJson());

		loaded.add(stack("test_ingot", 32), 30);
		loaded.add(stack("test_core", 1), 31);
		assertTrue(loaded.ready());
		loaded.finish(32);
		AltarState done = AltarState.fromJson(loaded.toJson());
		assertTrue(done.hasResult());
		assertTrue(ItemData.of(done.takeResult()).upgraded());
	}

	@Test
	void anEmptyAltarSavesAndLoadsAsIdle() {
		assertTrue(AltarState.fromJson(null).idle());
		assertTrue(AltarState.fromJson("").idle());
		assertTrue(AltarState.fromJson(new AltarState().toJson()).idle());
	}

	@Test
	void recipesGetStableKeysEvenWhenTwoMakeTheSameItem() {
		List<Recipe> altarRecipes = Recipes.all().stream().filter(r -> r.station() == Station.ALTAR).toList();
		assertEquals(2, altarRecipes.size());
		for (Recipe recipe : altarRecipes) {
			assertEquals(recipe, AltarState.recipeOf(AltarState.keyOf(recipe)));
		}
		assertNull(AltarState.recipeOf("gone#0"));
		assertNull(AltarState.recipeOf(null));
		assertNotNull(AltarState.recipeOf(AltarState.keyOf(relic)));
	}

	@Test
	void anvilHoldsOneItemForOneOwner() {
		AnvilState anvil = new AnvilState();
		ItemStack blade = battleWornBlade();
		ItemStack second = stack("test_blade", 1);
		assertTrue(anvil.place(ALICE, blade, 1));
		assertTrue(blade.isEmpty());
		assertFalse(anvil.place(BOB, second, 2));
		assertEquals(1, second.getCount());
		assertEquals(ALICE, anvil.owner());
		assertFalse(anvil.idle());
	}

	@Test
	void anvilRerollsKeepEverythingElseAndHandsTheItemBack() {
		AnvilState anvil = new AnvilState();
		anvil.place(ALICE, battleWornBlade(), 1);
		anvil.apply(Reforges.find("brutal"), 2);
		ItemStack back = anvil.take();
		assertEquals("brutal", ItemData.of(back).reforge());
		assertEquals(42, ItemData.of(back).kills());
		assertEquals(3, ItemData.of(back).enchant("sharpness"));
		assertTrue(anvil.idle());
		assertTrue(anvil.item().isEmpty());
		assertTrue(anvil.take().isEmpty());
		assertThrows(IllegalStateException.class, () -> anvil.apply(Reforges.find("keen"), 3));
	}

	@Test
	void anvilStateSurvivesASaveAndLoad() {
		AnvilState anvil = new AnvilState();
		anvil.place(ALICE, battleWornBlade(), 5);
		anvil.apply(Reforges.find("savage"), 6);
		AnvilState loaded = AnvilState.fromJson(anvil.toJson());
		assertEquals(ALICE, loaded.owner());
		assertEquals(6, loaded.touched());
		assertEquals("savage", ItemData.of(loaded.item()).reforge());
		assertEquals(42, ItemData.of(loaded.item()).kills());
		assertTrue(AnvilState.fromJson("").idle());
		assertTrue(AnvilState.fromJson(new AnvilState().toJson()).idle());
	}
}
