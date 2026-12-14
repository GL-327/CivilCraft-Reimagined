package com.civilcraft.mobs.look;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.civilcraft.items.TestItems;
import com.civilcraft.mobs.MobType;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import net.minecraft.core.component.DataComponents;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.ItemAttributeModifiers;
import net.minecraft.world.item.equipment.Equippable;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

class MobLookTest {
	@BeforeAll
	static void bootstrap() throws Exception {
		TestItems.bootstrap();
		var warm = Class.forName("com.civilcraft.mobs.SpawnCommand").getDeclaredMethod("warmMobTypes");
		warm.setAccessible(true);
		warm.invoke(null);
		for (String name : new String[] {"com.civilcraft.world.miscopy.Miscopies", "com.civilcraft.world.nether.NetherMobs", "com.civilcraft.world.end.EndMobs",
			"com.civilcraft.world.boss.Highwater", "com.civilcraft.world.boss.SecondSun", "com.civilcraft.world.boss.Benchmark"}) {
			try {
				Class.forName(name, true, MobLookTest.class.getClassLoader());
			} catch (Throwable ignored) {
				// A class that needs a running server is skipped; the types it would define are covered where they load.
			}
		}
	}

	@Test
	void everyCustomMobHasALookOrKeepsTheVanillaOneOnPurpose() {
		assertTrue(MobType.all().size() >= 100, "the mob types did not load: " + MobType.all().size());
		List<String> problems = new ArrayList<>();
		for (MobType type : MobType.all()) {
			Look look = MobLook.of(type);
			String reason = MobLook.keepsVanilla(type);
			if (look == null && reason == null) {
				problems.add(type.id() + " has no look and no reason to go without");
			}
			if (look != null && reason != null) {
				problems.add(type.id() + " has a look and also says it goes without");
			}
			if (reason != null && reason.isBlank()) {
				problems.add(type.id() + " keeps the vanilla look without a reason");
			}
		}
		assertTrue(problems.isEmpty(), String.join("\n", problems));
	}

	@Test
	void everyLookHasItsArt() {
		List<String> missing = new ArrayList<>();
		for (Map.Entry<String, Look> entry : MobLook.all().entrySet()) {
			Look look = entry.getValue();
			assertTrue(look.suit() != null || look.wolf() != null || look.shell() != null, entry.getKey() + " wears nothing");
			if (look.head()) {
				assertNotNull(look.suit(), entry.getKey() + " has a head model without a suit");
			}
			for (String file : look.files()) {
				if (MobLookTest.class.getResource("/assets/civilcraft/" + file) == null) {
					missing.add(entry.getKey() + ": " + file);
				}
			}
		}
		assertTrue(missing.isEmpty(), String.join("\n", missing));
	}

	@Test
	void looksNameOnlyTypesThatExist() {
		List<String> stale = new ArrayList<>();
		for (String key : MobLook.all().keySet()) {
			if (!key.endsWith("*") && MobType.byId(key) == null) {
				stale.add(key);
			}
		}
		// Bandit captains are defined when the crisis starts, so their prefix is not checked here.
		assertTrue(stale.isEmpty(), String.join("\n", stale));
	}

	@Test
	void wornPiecesGiveNothingAndCannotBeTaken() {
		for (EquipmentSlot slot : new EquipmentSlot[] {EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET, EquipmentSlot.BODY}) {
			ItemStack piece = LookItems.worn(slot, "kept_light");
			Equippable equippable = piece.get(DataComponents.EQUIPPABLE);
			assertNotNull(equippable);
			assertEquals(slot, equippable.slot());
			assertFalse(equippable.damageOnHurt());
			assertFalse(equippable.swappable());
			assertFalse(equippable.dispensable());
			assertFalse(equippable.equipOnInteract());
			assertFalse(equippable.canBeSheared());
			assertEquals(ItemAttributeModifiers.EMPTY, piece.get(DataComponents.ATTRIBUTE_MODIFIERS));
			assertEquals(0, piece.getMaxDamage());
			assertTrue(LookItems.isLook(piece));
			assertEquals(Items.PAPER, piece.getItem());
		}
		ItemStack head = LookItems.headModel("kept_light");
		assertNull(head.get(DataComponents.EQUIPPABLE), "a head model must not be an equippable asset or the client draws armour instead");
		assertTrue(LookItems.isLook(head));
		assertFalse(LookItems.isLook(new ItemStack(Items.PAPER)));
	}
}
