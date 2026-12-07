package com.civilcraft.economy.auction;

import com.civilcraft.economy.auction.Underground.Lot;
import com.civilcraft.items.CustomItem;
import com.civilcraft.items.CustomItems;
import com.civilcraft.items.ItemKind;
import com.civilcraft.items.Rarity;
import com.civilcraft.mobs.Loot;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Function;
import java.util.random.RandomGenerator;
import net.minecraft.ChatFormatting;
import net.minecraft.world.item.ItemStack;

/**
 * Where lots come from: three pools by tier with weights and fair values. A session sells four common lots, three
 * rare ones and one headline lot. Entries whose item the game does not provide are never drawn.
 */
final class UndergroundLots {
	/** Makes the stack for one lot, or null when nothing provides it. */
	private record Entry(int weight, long fair, Function<RandomGenerator, ItemStack> make) {
	}

	private static final List<Entry> HEADLINE = List.of(
		item(30, 10_000_000, "runic_keystone", 1),
		item(30, 8_000_000, "wyrmsoul_prism", 1),
		item(13, 25_000_000, "overclock_coil", 1),
		item(13, 25_000_000, "crownwire_filament", 1),
		item(14, 25_000_000, "drowned_lodestone", 1));

	private static final List<Entry> RARE = List.of(
		item(10, 6_000_000, "deepsworn_heartstone", 1),
		item(15, 2_400_000, "riftwalker_heartstone", 2),
		item(15, 3_200_000, "warlord_heartstone", 2),
		item(15, 2_000_000, "refined_diamond", 2),
		item(5, 8_000_000, "pet_cinder_drakeling", 1),
		item(10, 3_000_000, "enchant_book:ember_edge:5", 1),
		item(15, 2_500_000, "enchant_book:giants_bane:5", 1),
		item(15, 2_500_000, "enchant_book:executioner:5", 1));

	private static final List<Entry> COMMON = List.of(
		new Entry(30, 400_000, rng -> {
			String[] heartstones = {"tyrant_heartstone", "weaver_heartstone", "marshal_heartstone", "mire_heartstone"};
			return Loot.resolve(heartstones[rng.nextInt(heartstones.length)], 1);
		}),
		item(15, 360_000, "gale_eye", 4),
		item(15, 360_000, "colossus_heartrock", 4),
		item(10, 300_000, "wyrm_cinder_heart", 1),
		item(10, 300_000, "nemesis_sigil", 4),
		new Entry(10, 500_000, UndergroundLots::randomPet),
		new Entry(10, 600_000, UndergroundLots::randomBook));

	/** Custom enchants and the level one past what the book shop sells. */
	private static final String[][] BOOKS = {
		{"ember_edge", "4"}, {"frostbite", "4"}, {"thunderclap", "3"}, {"executioner", "5"}, {"giants_bane", "5"}, {"leeching", "3"},
		{"crescent", "4"}, {"seeker", "3"}, {"splinter", "4"}, {"snare", "4"}, {"brambleguard", "4"}, {"second_wind", "3"},
		{"quickstep", "4"}, {"aegis_pulse", "3"}, {"grudgekeeper", "3"}, {"smelters_touch", "2"}, {"bumper_crop", "4"}, {"treasure_lure", "3"}};

	private UndergroundLots() {
	}

	private static Entry item(int weight, long fair, String id, int count) {
		return new Entry(weight, fair, rng -> Loot.resolve(id, count));
	}

	private static ItemStack randomPet(RandomGenerator rng) {
		List<CustomItem> pets = new ArrayList<>();
		for (CustomItem item : CustomItems.all()) {
			if (item.kind() == ItemKind.PET && (item.rarity() == Rarity.RARE || item.rarity() == Rarity.EPIC)) {
				pets.add(item);
			}
		}
		return pets.isEmpty() ? null : CustomItems.stack(pets.get(rng.nextInt(pets.size())).id(), 1);
	}

	private static ItemStack randomBook(RandomGenerator rng) {
		String[] pick = BOOKS[rng.nextInt(BOOKS.length)];
		return Loot.resolve("enchant_book:" + pick[0] + ":" + pick[1], 1);
	}

	/** Four common, three rare and one headline lot, in that order; a tier with nothing available contributes fewer. */
	static List<Lot> draw(RandomGenerator rng) {
		List<Lot> lots = new ArrayList<>();
		pick(COMMON, 4, rng, lots);
		pick(RARE, 3, rng, lots);
		pick(HEADLINE, 1, rng, lots);
		return lots;
	}

	private static void pick(List<Entry> pool, int count, RandomGenerator rng, List<Lot> out) {
		List<Entry> entries = new ArrayList<>();
		List<ItemStack> stacks = new ArrayList<>();
		for (Entry entry : pool) {
			ItemStack stack = entry.make().apply(rng);
			if (stack != null && !stack.isEmpty()) {
				entries.add(entry);
				stacks.add(stack);
			}
		}
		for (int n = 0; n < count && !entries.isEmpty(); n++) {
			int total = entries.stream().mapToInt(Entry::weight).sum();
			int roll = rng.nextInt(total);
			int index = 0;
			while (roll >= entries.get(index).weight()) {
				roll -= entries.get(index).weight();
				index++;
			}
			out.add(lot(stacks.get(index), entries.get(index).fair()));
			entries.remove(index);
			stacks.remove(index);
		}
	}

	private static Lot lot(ItemStack stack, long fair) {
		Lot lot = new Lot();
		lot.item = StackCodec.encode(stack);
		lot.count = stack.getCount();
		lot.name = ChatFormatting.stripFormatting(stack.getHoverName().getString()) + (stack.getCount() > 1 ? " x" + stack.getCount() : "");
		lot.fair = fair;
		return lot;
	}
}
