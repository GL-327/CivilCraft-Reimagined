package com.civilcraft.world.structure;

import com.civilcraft.mobs.Loot;
import com.civilcraft.mobs.Loot.Drop;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.util.RandomSource;
import net.minecraft.world.Container;
import net.minecraft.world.item.ItemStack;

/**
 * What the chests and barrels of a structure hold. A table is kept for each spec id, and a spec with more than one named
 * table in its markers can add {@code specid/tablename} for the ones that differ. Every item is one that already exists.
 *
 * <p>A chest is worth a few thousand coins on average, about what a shallow tunnel pays. The chance of a part falls
 * as its sell price rises: a part worth tens of thousands is a few in a hundred and one worth hundreds of thousands is
 * one in a hundred or less. The first drop of a table is what a chest gets when nothing else rolls, so it is a cheap one.
 */
public final class SiteLoot {
	private static final Map<String, Loot> TABLES = new HashMap<>();

	static {
		// Wreckage of the ring that held the tunnel open: plating, tape, pipe and the odd rim of light.
		table("fallen_ring_segment",
			drop("hazard_tape", 1, 2, 0.5), drop("minecraft:iron_ingot", 2, 6, 0.7), drop("enchanted_iron", 1, 3, 0.5),
			drop("coolant_line", 1, 1, 0.25), drop("ring_plating", 1, 1, 0.12), drop("aperture_leaf", 1, 1, 0.05), drop("held_light", 1, 1, 0.01));
		// The crew's tidy numbered kit.
		table("closure_post",
			drop("minecraft:paper", 4, 12, 0.7), drop("hazard_tape", 1, 2, 0.5), drop("enchanted_coal", 1, 3, 0.5),
			drop("coolant_line", 1, 1, 0.2), drop("ring_plating", 1, 1, 0.08), drop("crew_tag", 1, 1, 0.01));
		// A desk of field issue and a strongbox of what the samples left.
		table("survey_station",
			drop("minecraft:paper", 4, 12, 0.7), drop("enchanted_iron", 1, 3, 0.4), drop("field_knife", 1, 1, 0.15),
			drop("survey_pole", 1, 1, 0.08), drop("pry_bar", 1, 1, 0.08), drop("plate_cutter", 1, 1, 0.02));
		table("survey_station/survey_strongbox",
			drop("enchanted_redstone", 1, 4, 0.6), drop("core_sample", 1, 1, 0.07), drop("rigging_cable", 1, 1, 0.07),
			drop("tide_dial", 1, 1, 0.05), drop("growth_lens", 1, 1, 0.05), drop("charged_capacitor", 1, 1, 0.01));
		// Held objects, and what held them.
		table("containment_annex",
			drop("enchanted_iron", 1, 4, 0.6), drop("service_tag", 1, 1, 0.2), drop("bus_cabling", 1, 1, 0.03),
			drop("spent_heat_sink", 1, 1, 0.03), drop("reworked_servo", 1, 1, 0.03), drop("charged_capacitor", 1, 1, 0.01));
		// Residue from where people were rebuilt.
		table("rebuild_floor",
			drop("minecraft:glass_bottle", 1, 3, 0.6), drop("memory_ash", 1, 2, 0.5), drop("smoke_glass", 1, 1, 0.2),
			drop("half_limb", 1, 1, 0.15), drop("rebuild_coil", 1, 1, 0.06), drop("clean_print", 1, 1, 0.03));
		// A later Division's issue, left at its post.
		table("last_position",
			drop("minecraft:iron_ingot", 4, 12, 0.7), drop("division_scrap", 1, 4, 0.6), drop("late_issue_plating", 1, 1, 0.06),
			drop("spent_heat_sink", 1, 1, 0.03), drop("division_helmet", 1, 1, 0.02), drop("charged_capacitor", 1, 1, 0.01));
		// Places the copy got slightly wrong.
		table("inland_lighthouse",
			drop("minecraft:lantern", 1, 3, 0.7), drop("rigging_cable", 1, 1, 0.08), drop("tide_dial", 1, 1, 0.06),
			drop("fixing_lens", 1, 1, 0.03));
		table("bridge_over_nothing",
			drop("minecraft:iron_ingot", 3, 9, 0.7), drop("minecraft:gold_ingot", 1, 3, 0.4), drop("enchanted_iron", 1, 3, 0.3),
			drop("plot_marker", 1, 1, 0.2), drop("rigging_cable", 1, 1, 0.07), drop("muster_roll", 1, 1, 0.06));
		table("standing_well",
			drop("minecraft:clay_ball", 4, 16, 0.6), drop("minecraft:bucket", 1, 1, 0.5), drop("specimen_jar", 1, 1, 0.2),
			drop("tide_dial", 1, 1, 0.06), drop("growth_lens", 1, 1, 0.06));
		table("doubled_barn",
			drop("minecraft:wheat", 8, 24, 0.8), drop("minecraft:hay_block", 2, 6, 0.8), drop("enchanted_wheat", 1, 4, 0.4),
			drop("growth_lens", 1, 1, 0.06), drop("tithe_ledger", 1, 1, 0.02));
		table("stair_to_nowhere",
			drop("minecraft:stone_bricks", 8, 24, 0.7), drop("plot_marker", 1, 1, 0.2), drop("cocoon_pin", 1, 1, 0.06),
			drop("fixing_lens", 1, 1, 0.02), drop("tuning_fork", 1, 1, 0.005));
		// Glassy stone from a thin spot that closed.
		table("worn_patch",
			drop("minecraft:glowstone_dust", 2, 8, 0.7), drop("minecraft:quartz", 2, 8, 0.6), drop("memory_ash", 1, 2, 0.4),
			drop("enchanted_diamond", 1, 1, 0.15), drop("tuning_fork", 1, 1, 0.005));
	}

	private SiteLoot() {
	}

	private static Drop drop(String item, int min, int max, double chance) {
		return Loot.drop(item, min, max, chance);
	}

	private static void table(String key, Drop... drops) {
		TABLES.put(key, Loot.of(drops));
	}

	/** Adds the table of a structure written elsewhere, such as in a copy's own file. */
	public static void add(String key, Drop... drops) {
		table(key, drops);
	}

	/** The table for a marker: {@code spec/table} if there is one, else the spec's own, else nothing. */
	public static Loot table(String spec, String table) {
		Loot own = TABLES.get(spec + "/" + table);
		return own != null ? own : TABLES.getOrDefault(spec, Loot.EMPTY);
	}

	/** Every item id used by any table, so a test can check that each one exists. */
	public static List<String> itemIds() {
		List<String> ids = new ArrayList<>();
		for (Loot loot : TABLES.values()) {
			for (Drop drop : loot.drops()) {
				ids.add(drop.item());
			}
		}
		return ids;
	}

	/**
	 * Rolls the table into the empty slots of a container, one stack to a slot, and makes sure it is never left empty.
	 * Returns how many stacks went in.
	 */
	public static int fill(Container container, String spec, String table, RandomSource random) {
		Loot loot = table(spec, table);
		List<ItemStack> stacks = new ArrayList<>();
		for (Loot.Rolled rolled : loot.roll(random, 0, 1)) {
			ItemStack stack = Loot.resolve(rolled.drop().item(), rolled.count());
			if (stack != null && !stack.isEmpty()) {
				stacks.add(stack);
			}
		}
		if (stacks.isEmpty() && !loot.drops().isEmpty()) {
			Drop first = loot.drops().getFirst();
			ItemStack stack = Loot.resolve(first.item(), Math.max(1, first.min()));
			if (stack != null) {
				stacks.add(stack);
			}
		}
		int size = container.getContainerSize();
		List<Integer> free = new ArrayList<>();
		for (int slot = 0; slot < size; slot++) {
			if (container.getItem(slot).isEmpty()) {
				free.add(slot);
			}
		}
		int put = 0;
		for (ItemStack stack : stacks) {
			if (free.isEmpty()) {
				break;
			}
			container.setItem(free.remove(random.nextInt(free.size())), stack);
			put++;
		}
		return put;
	}
}
