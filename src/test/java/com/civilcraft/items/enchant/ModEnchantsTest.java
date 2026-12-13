package com.civilcraft.items.enchant;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.civilcraft.items.ItemKind;
import com.civilcraft.items.TestItems;
import com.civilcraft.items.content.ItemContent;
import com.civilcraft.items.enchant.Enchant.Origin;
import com.civilcraft.items.enchant.Enchants.Outcome;
import com.civilcraft.stats.Stat;
import com.civilcraft.stats.StatMap;
import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.EnumSet;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeSet;
import java.util.stream.Collectors;
import java.util.stream.Stream;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class ModEnchantsTest {
	private static final Path DATA = Path.of("src/main/resources/data");
	/** Names that belong to another game's enchants; none of ours may use them. */
	private static final Set<String> TAKEN = Set.of("life steal", "critical", "first strike", "giant killer", "execute", "cleave", "telekinesis",
		"experience", "ender slayer", "vampirism", "syphon", "venomous", "lethality", "dragon hunter", "snipe", "aiming", "infinite quiver",
		"growth", "rejuvenate", "big brain", "replenish", "harvesting", "cultivating", "green thumb", "sugar rush", "true protection",
		"counter-strike", "strong mana", "ferocious mana", "hardened mana", "mana vampire", "thunderlord", "thunderbolt", "cubism", "luck",
		"scavenger", "prosecute", "smoldering", "titan killer", "triple-strike", "overload", "chance", "duplex", "rend", "fatal tempo",
		"ultimate wise", "wisdom", "bank", "combo", "chimera", "soul eater", "one for all", "swarm", "last stand", "legion",
		"no pain no gain", "refrigerate", "inferno", "dedication", "delicate", "pristine", "smelting touch", "ice cold", "corruption",
		"charm", "sunder", "lapidary", "paleontologist", "pesterminator", "absorb", "divine gift", "quantum", "reflection", "respite",
		"tabasco", "toxophilite", "transylvanian", "rainbow", "expertise", "piscary", "prosperity", "blast", "gravity", "cayenne",
		"vicious", "magnet", "spiked hook", "angler", "caster", "frail", "compact", "champion", "smarty pants", "turbo", "flash");

	@BeforeAll
	static void bootstrap() {
		TestItems.bootstrap();
	}

	@BeforeEach
	void clean() {
		TestItems.reset();
		ItemContent.registerAll();
	}

	@Test
	void thereAreManyAndEverySourceHasItsOwn() {
		assertTrue(Enchants.registry().size() >= 30);
		for (Origin origin : List.of(Origin.TABLE, Origin.TRADE, Origin.FISHING, Origin.BOOK)) {
			assertTrue(Enchants.from(origin).size() >= 6, origin.name());
		}
		assertEquals(18, Enchants.custom().size());
	}

	@Test
	void everyRowIsCompleteAndPlain() {
		for (Enchant enchant : Enchants.registry()) {
			String id = enchant.id();
			assertEquals(enchant.max(), enchant.values().length, id);
			assertTrue(enchant.extra() == null || enchant.extra().length == enchant.max(), id);
			assertFalse(enchant.applies().isEmpty(), id);
			assertFalse(TAKEN.contains(enchant.name().toLowerCase()), id);
			for (String text : List.of(enchant.name(), enchant.text(), enchant.origin().where)) {
				assertFalse(text.isEmpty(), id);
				assertFalse(text.contains("—") || text.contains("–"), id);
				assertFalse(text.contains(", and ") || text.toLowerCase().contains("it's not"), id + ": " + text);
			}
			// Only the book enchants are on the Librarian's shelf; the rest come from their own source.
			assertEquals(enchant.origin() == Origin.BOOK, enchant.shopMax() > 0, id);
		}
	}

	@Test
	void theDataMatchesTheCatalog() throws IOException {
		for (Enchant enchant : Enchants.registry()) {
			JsonObject json = read(DATA.resolve("civilcraft/enchantment/" + enchant.id() + ".json"));
			assertEquals(enchant.max(), json.get("max_level").getAsInt(), enchant.id());
			assertEquals(enchant.name(), json.get("description").getAsString(), enchant.id());
			Set<String> exclusive = new TreeSet<>();
			if (json.has("exclusive_set")) {
				json.getAsJsonArray("exclusive_set").forEach(element -> exclusive.add(element.getAsString()));
			}
			Set<String> expected = new TreeSet<>();
			for (String conflict : enchant.conflicts()) {
				Enchant other = Enchants.get(conflict);
				if (other != null && !other.custom()) {
					expected.add(other.namespace() + ":" + conflict);
				}
			}
			assertEquals(expected, exclusive, enchant.id());
		}
	}

	@Test
	void eachSourceDrawsFromItsOwnPool() throws IOException {
		assertEquals(ids(Origin.TABLE), values("minecraft/tags/enchantment/in_enchanting_table.json"));
		assertEquals(ids(Origin.TRADE), values("minecraft/tags/enchantment/tradeable.json"));
		assertEquals(ids(Origin.FISHING), values("civilcraft/tags/enchantment/fishing_treasure.json"));
		Set<String> traded = new HashSet<>();
		try (Stream<Path> files = Files.list(DATA.resolve("civilcraft/tags/enchantment/trade"))) {
			for (Path file : files.toList()) {
				String profession = file.getFileName().toString().replace(".json", "");
				traded.addAll(values("civilcraft/tags/enchantment/trade/" + profession + ".json"));
				JsonObject trade = read(DATA.resolve("civilcraft/villager_trade/" + profession + "/enchanted_book.json"));
				assertEquals("#civilcraft:trade/" + profession, trade.getAsJsonArray("given_item_modifier").get(0).getAsJsonObject().get("options").getAsString());
				assertTrue(values("minecraft/tags/villager_trade/" + profession + "/level_3.json").contains("civilcraft:" + profession + "/enchanted_book"));
			}
		}
		assertEquals(ids(Origin.TRADE), traded);
		// Nothing of ours sits in the shared vanilla pools that would carry it to every source.
		for (String shared : List.of("non_treasure", "on_random_loot", "treasure", "on_traded_equipment", "on_mob_spawn_equipment")) {
			assertFalse(Files.exists(DATA.resolve("minecraft/tags/enchantment/" + shared + ".json")), shared);
		}
	}

	@Test
	void conflictsHoldBothWays() {
		Set<ItemKind> sword = EnumSet.of(ItemKind.SWORD);
		assertEquals(Outcome.CONFLICT, Enchants.plan(sword, Map.of("sharpness", 5), "serrated", 1).outcome());
		assertEquals(Outcome.CONFLICT, Enchants.plan(sword, Map.of("serrated", 2), "sharpness", 1).outcome());
		assertEquals(Outcome.CONFLICT, Enchants.plan(EnumSet.of(ItemKind.BOOTS), Map.of("wayfarer", 1), "fleetfoot", 1).outcome());
		assertEquals(Outcome.OK, Enchants.plan(sword, Map.of("serrated", 2), "honed", 3).outcome());
		assertEquals(Outcome.WRONG_ITEM, Enchants.plan(EnumSet.of(ItemKind.HELMET), Map.of(), "serrated", 1).outcome());
	}

	@Test
	void booksNeverCarryALevelPastTheMaximum() {
		// A book or Lectern never goes past vanilla, even onto an item the table already lifted.
		Set<ItemKind> sword = EnumSet.of(ItemKind.SWORD);
		assertEquals(Outcome.UNKNOWN, Enchants.plan(sword, Map.of(), "sharpness", 6).outcome());
		assertEquals(Outcome.NOT_BETTER, Enchants.plan(sword, Map.of("sharpness", 7), "sharpness", 5).outcome());
		assertEquals(5, Enchants.plan(sword, Map.of("sharpness", 4), "sharpness", 4).level());
		assertEquals(Outcome.NOT_BETTER, Enchants.plan(sword, Map.of("sharpness", 5), "sharpness", 5).outcome());
		assertNotNull(EnchantBooks.resolve("enchant_book:fidelity:5"));
		assertEquals(null, EnchantBooks.resolve("enchant_book:sharpness:6"));
		assertEquals(0, Enchants.combined("serrated", 1));
	}

	@Test
	void theNumbersMatchTheirText() {
		assertEquals("+12% damage to the kind of mob your current bounty is on", Enchants.get("warrant").describe(3));
		assertEquals("+15% melee damage and the cut bleeds for 3% of the hit each second for 3 s", Enchants.get("serrated").describe(5));
		assertEquals("hits restore 2.5% of your max mana, once a second", Enchants.get("conduit").describe(5));

		StatMap hoe = ModEnchants.stats(EnumSet.of(ItemKind.HOE), Map.of("rootdeep", 5, "fieldhand", 3));
		assertEquals(58, hoe.get(Stat.FARMING_FORTUNE), 1e-9);
		assertEquals(9, hoe.get(Stat.SPEED), 1e-9);
		StatMap axe = ModEnchants.stats(EnumSet.of(ItemKind.TOOL_AXE, ItemKind.AXE), Map.of("rootdeep", 3, "heft", 4));
		assertEquals(24, axe.get(Stat.FORAGING_FORTUNE), 1e-9);
		assertEquals(24, axe.get(Stat.STRENGTH), 1e-9);
		StatMap armour = ModEnchants.stats(EnumSet.of(ItemKind.CHESTPLATE), Map.of("bulwark", 4, "vigor", 5));
		assertEquals(20, armour.get(Stat.DEFENSE), 1e-9);
		assertEquals(40, armour.get(Stat.HEALTH), 1e-9);
		StatMap rod = ModEnchants.stats(EnumSet.of(ItemKind.FISHING_ROD), Map.of("tidecaller", 3));
		assertEquals(24, rod.get(Stat.FISHING_SPEED), 1e-9);
		assertEquals(3, rod.get(Stat.SEA_CREATURE_CHANCE), 1e-9);
		assertEquals(0, ModEnchants.stats(EnumSet.of(ItemKind.SWORD), Map.of("sharpness", 10)).get(Stat.DAMAGE), 1e-9);

		Map<String, Integer> boots = Map.of("wayfarer", 3, "kelpweave", 2);
		assertEquals(0, ModEnchants.situational(boots, false, false).get(Stat.SPEED), 1e-9);
		assertEquals(18, ModEnchants.situational(boots, true, false).get(Stat.SPEED), 1e-9);
		assertEquals(16, ModEnchants.situational(boots, false, true).get(Stat.DEFENSE), 1e-9);

		assertEquals(0, ModEnchants.fidelity(5, 0), 1e-9);
		assertEquals(15, ModEnchants.fidelity(5, 50), 1e-9);
		assertEquals(20, ModEnchants.fidelity(5, 100), 1e-9);
		assertEquals(20, ModEnchants.fidelity(5, 124), 1e-9);
		assertEquals(0, ModEnchants.fidelity(0, 100), 1e-9);
	}

	@Test
	void vanillaNumbersKeepScalingPastTheMaximum() {
		assertEquals(50, VanillaEnchants.sharpness(10), 1e-9);
		assertEquals(120, VanillaEnchants.specialist(10), 1e-9);
		assertEquals(50, VanillaEnchants.power(10), 1e-9);
		assertEquals(88, VanillaEnchants.protection(8, 100), 1e-9);
		assertEquals(80, VanillaEnchants.featherFalling(8), 1e-9);
		StatMap pick = VanillaEnchants.stats(EnumSet.of(ItemKind.PICKAXE), Map.of("efficiency", 10, "fortune", 6), 0);
		assertEquals(120, pick.get(Stat.MINING_SPEED), 1e-9);
		assertEquals(48, pick.get(Stat.MINING_FORTUNE), 1e-9);
		assertEquals(24, VanillaEnchants.stats(EnumSet.of(ItemKind.SWORD), Map.of("looting", 6), 0).get(Stat.MAGIC_FIND), 1e-9);
	}

	private static Set<String> ids(Origin origin) {
		return Enchants.from(origin).stream().map(enchant -> "civilcraft:" + enchant.id()).collect(Collectors.toCollection(TreeSet::new));
	}

	private static Set<String> values(String file) throws IOException {
		JsonArray values = read(DATA.resolve(file)).getAsJsonArray("values");
		Set<String> out = new TreeSet<>();
		for (JsonElement value : values) {
			out.add(value.getAsString());
		}
		return out;
	}

	private static JsonObject read(Path file) throws IOException {
		return JsonParser.parseString(Files.readString(file)).getAsJsonObject();
	}
}
