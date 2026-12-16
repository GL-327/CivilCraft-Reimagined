package com.civilcraft.world.copies;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.civilcraft.core.config.Config;
import com.civilcraft.items.ItemKind;
import java.util.List;
import java.util.Set;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

/** The switch that opens every copy to everyone, and the commands that go with it for testing. */
class TestingSwitchesTest {
	private static List<Copy> all;

	@BeforeAll
	static void register() throws ReflectiveOperationException {
		var method = AllCopies.class.getDeclaredMethod("every");
		method.setAccessible(true);
		Copies.reset();
		for (Object copy : (List<?>) method.invoke(null)) {
			Copies.add((Copy) copy);
		}
		all = Copies.all();
	}

	@Test
	void theSwitchIsOffUntilSomebodyTurnsItOn() {
		assertFalse(new Config().copiesOpenToAll);
	}

	@Test
	void whileItIsOnEveryCopyIsOpenAndWithoutItOnlyWhatWasEarnedIs() {
		Copy first = all.getFirst(), third = all.get(2), last = all.getLast();
		Set<String> record = Set.of(all.get(1).number);
		assertTrue(CopyLog.isOpen(first, record, false), "the first is open to anyone");
		assertFalse(CopyLog.isOpen(third, record, false));
		assertTrue(CopyLog.isOpen(all.get(1), record, false));
		for (Copy copy : all) {
			assertTrue(CopyLog.isOpen(copy, Set.of(), true), copy.number + " is open to all while the switch is on");
		}
		assertTrue(CopyLog.isOpen(last, Set.of(), true));
		assertFalse(CopyLog.isOpen(last, record, false), "switching it off gives back only the record");
	}

	@Test
	void theNextCopyIsTheNextOnTheListAndCopyTwoFromAnywhereElse() {
		Copy two = Copies.byNumber("2");
		assertNotNull(two);
		assertEquals(two, CopiesCommand.after(null, all, two));
		assertEquals(all.get(1), CopiesCommand.after(all.getFirst(), all, two));
		assertNull(CopiesCommand.after(all.getLast(), all, two), "past the last there is nothing");
		
	}

	@Test
	void aKitIsWhatIsWornHeldOrEatenAndSixteenOfWhatStacks() {
		assertFalse(CopiesCommand.carried(ItemKind.MATERIAL));
		for (ItemKind kind : List.of(ItemKind.SWORD, ItemKind.HELMET, ItemKind.PICKAXE, ItemKind.RELIC, ItemKind.CONSUMABLE)) {
			assertTrue(CopiesCommand.carried(kind), kind + " goes in a kit");
		}
		assertEquals(16, CopiesCommand.kitCount(64));
		assertEquals(1, CopiesCommand.kitCount(1));
	}
}
