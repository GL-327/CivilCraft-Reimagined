package com.civilcraft.items;

import static com.civilcraft.stats.Stat.DAMAGE;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.civilcraft.items.content.ItemContent;
import com.civilcraft.stats.Stat;
import com.civilcraft.stats.StatMap;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class CatalogTest {
	@BeforeAll
	static void bootstrap() {
		TestItems.bootstrap();
	}

	@BeforeEach
	void clean() {
		TestItems.reset();
	}

	private static CustomItem coal(String id) {
		return CustomItem.of(id, "Item " + id, ItemKind.MATERIAL, Rarity.COMMON).look(Look.of(Items.COAL));
	}

	@Test
	void duplicateIdsFailLoudly() {
		coal("test_a").register();
		IllegalStateException error = assertThrows(IllegalStateException.class, () -> coal("test_a").register());
		assertTrue(error.getMessage().contains("test_a"));
	}

	@Test
	void unknownIdsFailLoudly() {
		assertThrows(IllegalArgumentException.class, () -> CustomItems.get("nope"));
		assertThrows(IllegalArgumentException.class, () -> CustomItems.stack("nope", 1));
		assertNull(CustomItems.find("nope"));
		assertThrows(IllegalArgumentException.class, () -> CustomItems.resolve("minecraft:not_an_item", 1));
	}

	@Test
	void lookupsAndResolver() {
		coal("test_a").register();
		ItemStack stack = CustomItems.stack("test_a", 5);
		assertEquals(5, stack.getCount());
		assertEquals("test_a", CustomItems.of(stack).id());
		assertNull(CustomItems.of(new ItemStack(Items.STICK)));
		assertEquals("test_a", CustomItems.idOf(CustomItems.resolve("civilcraft:test_a", 1)));
		assertEquals("minecraft:stick", CustomItems.idOf(CustomItems.resolve("minecraft:stick", 2)));
		assertEquals(2, CustomItems.resolve("minecraft:stick", 2).getCount());
		assertTrue(CustomItems.exists("minecraft:diamond"));
		assertFalse(CustomItems.exists("diamond"));
	}

	@Test
	void declarationsAreChecked() {
		assertThrows(IllegalArgumentException.class, () -> CustomItem.of("Bad Id", "x", ItemKind.MATERIAL, Rarity.COMMON));
		assertThrows(IllegalStateException.class, () -> CustomItem.of("test_nolook", "x", ItemKind.MATERIAL, Rarity.COMMON).register());
		assertThrows(IllegalStateException.class, () -> CustomItem.of("test_helmet", "x", ItemKind.HELMET, Rarity.COMMON).look(Look.of(Items.IRON_HELMET)).register());
		assertThrows(IllegalStateException.class, () -> coal("test_armored").look(Look.of(Items.COAL).armor(ArmorLook.IRON)).register());
		assertThrows(IllegalStateException.class, () -> CustomItem.of("test_sword", "x", ItemKind.SWORD, Rarity.COMMON).look(Look.of(Items.IRON_SWORD)).stack(8).register());
		assertThrows(IllegalStateException.class, () -> coal("test_block").look(Look.of(Items.STONE).tint(0xFF0000)).register());
		assertThrows(IllegalStateException.class, () -> coal("test_model").look(Look.of(Items.COAL).model("does_not_exist")).register());
		assertThrows(IllegalStateException.class, () -> CustomItem.of("test_worn", "x", ItemKind.HELMET, Rarity.COMMON)
			.look(Look.of(Items.IRON_HELMET).armor(ArmorLook.IRON).worn("no_such_set")).register());
		assertThrows(IllegalStateException.class, () -> coal("test_dressed").look(Look.of(Items.COAL).worn("leafwrap")).register());
		assertThrows(IllegalArgumentException.class, () -> coal("test_tier").tier(6));
		assertThrows(IllegalStateException.class, () -> coal("test_noupgrade").upgradedAbility(Ability.of("x", Trigger.PASSIVE, "x", use -> true)));
	}

	@Test
	void setsAreValidated() {
		coal("test_loose").set("ghost").register();
		ArmorSet.of("lonely", "Lonely").bonus(3, "Never reached.", DAMAGE, 1).register();
		CustomItem.of("test_one", "One", ItemKind.HELMET, Rarity.COMMON).look(Look.of(Items.LEATHER_HELMET).armor(ArmorLook.LEATHER)).set("lonely").register();
		List<String> problems = Sets.problems();
		assertTrue(problems.stream().anyMatch(p -> p.contains("ghost")), problems.toString());
		assertTrue(problems.stream().anyMatch(p -> p.contains("lonely") && p.contains("two pieces")), problems.toString());
		assertTrue(problems.stream().anyMatch(p -> p.contains("3-piece")), problems.toString());
	}

	@Test
	void gatesWithoutAProviderAreReportedAndLocked() {
		coal("test_a").register();
		Recipe recipe = Recipe.shapeless("test_a", 1).with("minecraft:stick", 1).gate("collection", "iron:3").register();
		assertEquals(java.util.Set.of("collection"), Gates.missingProviders());
		assertTrue(Gates.describe(recipe.gates().get(0)).contains("collection"));
		Gates.provider("collection", (player, arg) -> true, arg -> "Requires " + arg);
		assertTrue(Gates.missingProviders().isEmpty());
		assertEquals("Requires iron:3", Gates.describe(recipe.gates().get(0)));
		assertThrows(IllegalStateException.class, () -> Gates.provider("collection", (player, arg) -> true, arg -> arg));
	}

	@Test
	void heldAndWornItemsOnlyCountInTheirOwnSlot() {
		CustomItem.of("test_sword", "Sword", ItemKind.SWORD, Rarity.COMMON).look(Look.of(Items.IRON_SWORD)).stats(DAMAGE, 50).register();
		CustomItem.of("test_ore", "Ore", ItemKind.MATERIAL, Rarity.COMMON).look(Look.of(Items.COAL)).stats(DAMAGE, 999).register();
		CustomItem.of("test_hood", "Hood", ItemKind.HELMET, Rarity.COMMON).look(Look.of(Items.LEATHER_HELMET).armor(ArmorLook.LEATHER)).stats(Stat.DEFENSE, 10).register();

		Map<EquipmentSlot, ItemStack> worn = new EnumMap<>(EquipmentSlot.class);
		worn.put(EquipmentSlot.MAINHAND, TestItems.stack("test_sword"));
		worn.put(EquipmentSlot.HEAD, TestItems.stack("test_hood"));
		worn.put(EquipmentSlot.CHEST, TestItems.stack("test_hood"));
		worn.put(EquipmentSlot.OFFHAND, TestItems.stack("test_sword"));
		StatMap out = new StatMap();
		Equipment.contribute(slot -> worn.getOrDefault(slot, ItemStack.EMPTY), out);
		assertEquals(50, out.get(DAMAGE));
		assertEquals(10, out.get(Stat.DEFENSE));

		worn.put(EquipmentSlot.MAINHAND, TestItems.stack("test_ore"));
		out = new StatMap();
		Equipment.contribute(slot -> worn.getOrDefault(slot, ItemStack.EMPTY), out);
		assertEquals(0, out.get(DAMAGE));
	}

	@Test
	void setBonusesAndTheirUpgradedVariantFeedTheStats() {
		for (String suffix : List.of("hood", "robe")) {
			ItemKind kind = suffix.equals("hood") ? ItemKind.HELMET : ItemKind.CHESTPLATE;
			Item base = suffix.equals("hood") ? Items.LEATHER_HELMET : Items.LEATHER_CHESTPLATE;
			CustomItem.of("test_" + suffix, suffix, kind, Rarity.COMMON).look(Look.of(base).armor(ArmorLook.LEATHER))
				.upgraded("Up", new StatMap()).set("test_set").register();
		}
		ArmorSet.of("test_set", "Test Set").bonus(2, "Both.", Stat.STRENGTH, 10).upgradedBonus(2, "Both, up.", Stat.STRENGTH, 25).register();

		ItemStack hood = TestItems.stack("test_hood");
		ItemStack robe = TestItems.stack("test_robe");
		Map<EquipmentSlot, ItemStack> worn = new EnumMap<>(EquipmentSlot.class);
		worn.put(EquipmentSlot.HEAD, hood);
		StatMap out = new StatMap();
		Equipment.contribute(slot -> worn.getOrDefault(slot, ItemStack.EMPTY), out);
		assertEquals(0, out.get(Stat.STRENGTH));

		worn.put(EquipmentSlot.CHEST, robe);
		out = new StatMap();
		Equipment.contribute(slot -> worn.getOrDefault(slot, ItemStack.EMPTY), out);
		assertEquals(10, out.get(Stat.STRENGTH));

		ItemData.setUpgraded(hood, true);
		out = new StatMap();
		Equipment.contribute(slot -> worn.getOrDefault(slot, ItemStack.EMPTY), out);
		assertEquals(10, out.get(Stat.STRENGTH));

		ItemData.setUpgraded(robe, true);
		out = new StatMap();
		Equipment.contribute(slot -> worn.getOrDefault(slot, ItemStack.EMPTY), out);
		assertEquals(25, out.get(Stat.STRENGTH));
	}

	@Test
	void starterContentIsConsistent() {
		ItemContent.registerAll();
		CustomItems.validate();

		CustomItem sword = CustomItems.get("feral_blade");
		assertTrue(sword.stats().get(DAMAGE) >= 60 && sword.stats().get(DAMAGE) <= 90, "G1 sword damage");
		assertFalse(sword.hasUpgrade());
		assertEquals(1, Recipes.byResult("feral_blade").size());

		ArmorSet set = Sets.find("wildstalker");
		assertNotNull(set);
		List<CustomItem> pieces = set.pieces();
		assertEquals(4, pieces.size());
		double health = pieces.stream().mapToDouble(piece -> piece.stats().get(Stat.HEALTH)).sum();
		double defense = pieces.stream().mapToDouble(piece -> piece.stats().get(Stat.DEFENSE)).sum();
		assertEquals(150, health);
		assertEquals(100, defense);
		assertEquals(0.22, pieces.get(0).stats().get(Stat.DEFENSE) / defense, 0.02);
		assertEquals(0.32, pieces.get(1).stats().get(Stat.DEFENSE) / defense, 0.02);
		assertEquals(1, set.bonuses().size());

		CustomItem staff = CustomItems.get("gale_staff");
		assertEquals(Trigger.RIGHT_CLICK, staff.abilities().get(0).trigger());
		assertTrue(staff.abilities().get(0).mana() > 0);
		assertEquals(5 * 32, Recipes.byResult("enchanted_iron").get(0).ingredients().stream().mapToInt(Recipe.Ingredient::count).sum());
		assertFalse(Recipes.all().isEmpty());
	}
}
