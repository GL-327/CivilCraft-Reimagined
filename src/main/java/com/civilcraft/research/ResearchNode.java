package com.civilcraft.research;

import com.civilcraft.stats.Stat;
import java.util.List;
import net.minecraft.world.item.Item;
import org.jspecify.annotations.Nullable;

/**
 * One schematic node in the Research Tree. Nodes require parent node(s), materials/coins, and frequently
 * scan an item crafted from the previous node (without destroying your gear!) so progression chains naturally.
 */
public record ResearchNode(
	String id,
	String name,
	ResearchBranch branch,
	int tier,
	Item icon,
	String tagline,
	List<String> parents,
	List<Req> requirements,
	long coins,
	Stat bonusStat,
	double bonusAmount,
	String unlocksSummary) {

	/** Researching costs no coins. The figures in the tree stay as written, and every place that charges or shows a price sees none. */
	public ResearchNode {
		coins = 0;
	}

	/**
	 * One item requirement to unlock a node.
	 * When {@code scanned} is true, the item is verified in your inventory and KEPT (schematic scan).
	 * When {@code altItemId} is non-null, carrying/supplying either {@code itemId} or {@code altItemId} satisfies it.
	 */
	public record Req(String itemId, int count, boolean scanned, @Nullable String altItemId) {
		public static Req consume(String itemId, int count) {
			return new Req(itemId, count, false, null);
		}

		public static Req scan(String itemId) {
			return new Req(itemId, 1, true, null);
		}

		public static Req scanEither(String itemId, String altItemId) {
			return new Req(itemId, 1, true, altItemId);
		}
	}
}
