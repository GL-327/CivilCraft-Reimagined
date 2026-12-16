package com.civilcraft.items.pet;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.civilcraft.items.CustomItem;
import com.civilcraft.items.CustomItems;
import com.civilcraft.items.ItemKind;
import com.civilcraft.items.Recipe;
import com.civilcraft.items.Recipes;
import com.civilcraft.items.Station;
import com.civilcraft.items.TestItems;
import com.civilcraft.items.content.ItemContent;
import com.civilcraft.mobs.Family;
import com.civilcraft.mobs.MobType;
import com.civilcraft.skills.Skill;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

class PetKennelTest {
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

	private static List<Pet> made() {
		return PetTable.all().stream().filter(Pet::drawn).toList();
	}

	@Test
	void thereAreThirtyOrMoreNewPetsWithUniqueIds() {
		assertTrue(made().size() >= 30, "only " + made().size());
		Set<String> ids = new HashSet<>();
		Set<String> names = new HashSet<>();
		for (Pet pet : PetTable.all()) {
			assertTrue(ids.add(pet.id()), "two pets share " + pet.id());
			assertTrue(names.add(pet.name()), "two pets are called " + pet.name());
			assertTrue(pet.id().startsWith("pet_"), pet.id());
		}
	}

	@Test
	void everyPetHasAnAltarRecipeOfItsOwn() {
		Set<String> kits = new HashSet<>();
		for (Pet pet : PetTable.all()) {
			List<Recipe> recipes = Recipes.byResult(pet.id());
			assertEquals(1, recipes.size(), pet.id() + " needs exactly one recipe");
			Recipe recipe = recipes.getFirst();
			assertEquals(Station.ALTAR, recipe.station(), pet.id());
			assertTrue(recipe.ingredients().size() >= 4, pet.id() + " should cost something");
			for (Recipe.Ingredient ingredient : recipe.ingredients()) {
				assertTrue(CustomItems.exists(ingredient.id()), pet.id() + " needs unknown " + ingredient.id());
			}
			Set<String> ids = new HashSet<>();
			recipe.ingredients().forEach(i -> ids.add(i.id()));
			assertTrue(kits.add(String.join(",", ids.stream().sorted().toList())), pet.id() + " costs the same as another pet");
		}
	}

	@Test
	void everyNewPetIsAnItemWithAnIconAndPerksThatReadOutOfItsBoons() {
		for (Pet pet : made()) {
			CustomItem item = CustomItems.get(pet.id());
			assertEquals(ItemKind.PET, item.kind());
			assertNotNull(item.look().model(), pet.id() + " needs an icon from tools/flat_pets.py");
			assertEquals(3, pet.perks().length, pet.id());
			assertEquals(3, pet.boons().length, pet.id());
			for (int i = 0; i < 3; i++) {
				assertEquals(pet.boons()[i].text(), pet.perks()[i].text(), pet.id());
				assertFalse(pet.perks()[i].text().contains("\u2014"), pet.id());
				assertFalse(pet.perks()[i].text().matches(".*, (and|or) .*"), pet.id());
			}
		}
	}

	@Test
	void boonsStayInsideTheirCapsAtLevelOneHundred() {
		for (Pet pet : made()) {
			for (Boon.Kind kind : Boon.Kind.values()) {
				if (kind == Boon.Kind.SKILL_XP) {
					for (Skill skill : Skill.values()) {
						double sum = pet.boons(100, kind).stream().filter(b -> b.skill() == skill).mapToDouble(Boon::value).sum();
						assertTrue(sum <= Boon.MAX_XP, pet.id() + " " + skill);
					}
					continue;
				}
				double sum = pet.boons(100, kind).stream().mapToDouble(Boon::value).sum();
				assertTrue(sum <= PetBoons.cap(kind, Double.MAX_VALUE), pet.id() + " " + kind + " adds " + sum);
				assertEquals(PetBoons.cap(kind, sum), sum, 1e-9, pet.id() + " " + kind + " is cut by its cap");
			}
		}
	}

	@Test
	void theCooldownPetsAddUpToAFewPercent() {
		int pets = 0;
		for (Pet pet : made()) {
			double percent = pet.boons(100, Boon.Kind.COOLDOWN).stream().mapToDouble(Boon::value).sum();
			if (percent > 0) {
				pets++;
				assertTrue(percent >= 2 && percent <= 5, pet.id() + " " + percent);
			}
			assertEquals(0, pet.boons(24, Boon.Kind.COOLDOWN).size(), "nothing before level 25");
		}
		assertTrue(pets >= 5, "only " + pets + " cooldown pets");
	}

	@Test
	void everyMobBoonPointsAtMobsThatExist() {
		Set<Family> seen = new HashSet<>();
		for (Pet pet : made()) {
			for (Boon boon : pet.boons()) {
				if (!boon.prefix().isEmpty()) {
					assertTrue(MobType.all().stream().anyMatch(type -> type.id().startsWith(boon.prefix())), pet.id() + " names no creature " + boon.prefix());
				} else if (boon.family() != null) {
					seen.add(boon.family());
				}
			}
		}
		assertTrue(seen.containsAll(List.of(Family.ZOMBIE, Family.SPIDER, Family.SKELETON, Family.SLIME, Family.ENDERMAN, Family.PIGLIN, Family.WARDEN)), seen.toString());
	}

	@Test
	void aBoonMatchesByPrefixOrFamily() {
		Boon prefixed = Boon.damage(5, "twin_", "x");
		assertTrue(prefixed.matches(Family.ZOMBIE, "twin_footman"));
		assertFalse(prefixed.matches(Family.ZOMBIE, "left_hander"));
		assertFalse(prefixed.matches(Family.ZOMBIE, null));
		Boon family = Boon.damage(5, Family.SPIDER, "x");
		assertTrue(family.matches(Family.SPIDER, null));
		assertFalse(family.matches(Family.ZOMBIE, "spider_like"));
		assertTrue(Boon.coins(3, (Family) null, "mobs").matches(Family.OTHER, null));
	}
}
