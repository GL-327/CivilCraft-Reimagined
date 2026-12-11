package com.civilcraft.items.enchant;

import com.civilcraft.core.text.Txt;
import com.civilcraft.items.ItemData;
import com.civilcraft.items.ItemKind;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.Set;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

/**
 * The enchanting table also gives CivilCraft's own enchants. After every enchant at the table there is a chance, the cost over a
 * hundred (30% at level 30, 90% at 90), of one custom enchant on top that fits the item and nothing on it conflicts with. The
 * deeper the table, the higher its level. Books stay vanilla: their custom enchants come from the Librarian and bounties.
 */
public final class TableCustoms {
	private static final Random RANDOM = new Random();

	private TableCustoms() {
	}

	public static void roll(ServerPlayer player, ItemStack stack, int cost) {
		if (stack.isEmpty() || cost <= 0 || stack.is(Items.ENCHANTED_BOOK) || stack.is(Items.BOOK)) {
			return;
		}
		if (RANDOM.nextDouble() >= Math.min(0.9, cost / 100.0)) {
			return;
		}
		Set<ItemKind> kinds = StackEnchants.kinds(stack);
		String id = pick(kinds, StackEnchants.of(stack), Math.min(cost, LevelCaps.MAX_COST), RANDOM);
		if (id != null) {
			Enchant enchant = Enchants.get(id);
			int level = levelFor(enchant.max(), Math.min(cost, LevelCaps.MAX_COST), RANDOM);
			Enchants.Plan plan = Enchants.plan(kinds, StackEnchants.of(stack), id, level);
			if (plan.ok()) {
				ItemData.setEnchant(stack, id, plan.level());
				Txt.actionBar(player, "&dThe table added " + Enchants.label(id, plan.level()));
			}
		}
	}

	/** A custom or table enchant that fits these kinds and goes on alongside what is there, or null. */
	static String pick(Set<ItemKind> kinds, Map<String, Integer> present, int cost, Random random) {
		List<Enchant> pool = new ArrayList<>();
		for (Enchant enchant : Enchants.all()) {
			boolean ours = enchant.origin() == Enchant.Origin.TABLE || enchant.origin() == Enchant.Origin.CUSTOM;
			if (ours && !present.containsKey(enchant.id()) && Enchants.plan(kinds, present, enchant.id(), 1).ok()) {
				pool.add(enchant);
			}
		}
		if (pool.isEmpty()) {
			return null;
		}
		Collections.shuffle(pool, random);
		return pool.get(0).id();
	}

	/** Level I at cost 1 up to the maximum at cost 90, give or take one. */
	static int levelFor(int max, int cost, Random random) {
		int level = 1 + (max - 1) * cost / LevelCaps.MAX_COST - random.nextInt(2);
		return Math.clamp(level, 1, max);
	}
}
