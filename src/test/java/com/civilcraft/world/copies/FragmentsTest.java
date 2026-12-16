package com.civilcraft.world.copies;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.civilcraft.items.CustomItem;
import com.civilcraft.items.CustomItems;
import com.civilcraft.items.ItemKind;
import com.civilcraft.items.Tooltips;
import com.civilcraft.items.TestItems;
import com.civilcraft.items.Trigger;
import com.civilcraft.items.content.ItemContent;
import java.util.HashSet;
import java.util.Set;
import net.minecraft.world.item.ItemStack;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

class FragmentsTest {
	@BeforeAll
	static void load() {
		TestItems.bootstrap();
		TestItems.reset();
		ItemContent.registerAll();
	}

	@AfterAll
	static void clear() {
		TestItems.reset();
	}

	@Test
	void theFragmentIsOneStackableItemWithASpendAbility() {
		CustomItem item = CustomItems.get(Fragments.ID);
		assertEquals(ItemKind.CONSUMABLE, item.kind());
		assertNotNull(item.look().model());
		assertEquals(1, item.abilities().size());
		assertEquals(Trigger.RIGHT_CLICK, item.abilities().getFirst().trigger());
	}

	@Test
	void everyCopyHasItsOwnNamedFragment() {
		Set<String> names = new HashSet<>();
		for (Copy copy : Copies.all()) {
			String name = Fragments.nameOf(copy.name);
			assertTrue(name.endsWith(" Fragment") && !name.startsWith("The "), name);
			assertTrue(names.add(name), "two copies share " + name);
			ItemStack stack = Fragments.stack(copy, 1);
			assertEquals(copy, Fragments.copyOf(stack), copy.number);
			assertEquals(name, Tooltips.name(stack).getString(), copy.number);
		}
		assertTrue(names.size() >= 30);
		assertEquals("Saltglass Fragment", Fragments.nameOf("Saltglass"));
		assertEquals("Faller Fragment", Fragments.nameOf("The Faller"));
	}

	@Test
	void fragmentsStackPerCopyAndWithNothingElse() {
		Copy saltglass = Copies.byNumber("16");
		Copy twin = Copies.byNumber("2");
		Copy between = Copies.byNumber("103.5");
		assertNotNull(saltglass);
		assertNotNull(between);
		assertTrue(ItemStack.isSameItemSameComponents(Fragments.stack(saltglass, 1), Fragments.stack(saltglass, 5)));
		assertFalse(ItemStack.isSameItemSameComponents(Fragments.stack(saltglass, 1), Fragments.stack(twin, 1)));
		assertFalse(ItemStack.isSameItemSameComponents(Fragments.stack(between, 1), Fragments.stack(twin, 1)));
		assertNull(Fragments.copyOf(CustomItems.stack(Fragments.ID, 1)));
		assertNull(Fragments.copyOf(CustomItems.stack("pet_tick_mouse", 1)));
	}
}
