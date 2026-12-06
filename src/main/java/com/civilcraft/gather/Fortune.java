package com.civilcraft.gather;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.ItemStack;

/** Fortune stats multiply drops by {@code 1 + fortune/100}; the fractional part of the result is rolled. */
public final class Fortune {
	private Fortune() {
	}

	/** {@code roll} is a uniform number in [0, 1): 150 fortune on 3 items is 7 for rolls below 0.5 and 8 above. */
	public static int scale(int count, double percent, double roll) {
		double scaled = count * (1 + percent / 100);
		int whole = (int) scaled;
		return roll < scaled - whole ? whole + 1 : whole;
	}

	/** Rewrites every stack of {@code drops} in place, splitting any that outgrow their stack size. */
	public static void apply(List<ItemStack> drops, double percent, RandomSource random) {
		if (percent <= 0) {
			return;
		}
		List<ItemStack> scaled = new ArrayList<>(drops.size());
		for (ItemStack stack : drops) {
			int count = scale(stack.getCount(), percent, random.nextDouble());
			int max = Math.max(1, stack.getMaxStackSize());
			while (count > 0) {
				scaled.add(stack.copyWithCount(Math.min(count, max)));
				count -= max;
			}
		}
		drops.clear();
		drops.addAll(scaled);
	}

	/** Doubles every drop, e.g. a "chance to drop twice" perk. */
	public static void twice(List<ItemStack> drops, RandomSource random) {
		apply(drops, 100, random);
	}
}
