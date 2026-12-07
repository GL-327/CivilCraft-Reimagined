package com.civilcraft.world.season;

import com.civilcraft.economy.bazaar.Products;
import com.civilcraft.skills.Skill;
import com.civilcraft.stats.Stat;
import java.util.Set;
import org.jspecify.annotations.Nullable;

/** The four seasons and what each one does; the numbers are the catalog's table. */
public enum Season {
	BLOOMTIDE("Bloomtide", "&a", Stat.FARMING_FORTUNE, 15, Skill.FARMING, 90),
	HIGHSUN("Highsun", "&e", Stat.FISHING_SPEED, 15, Skill.FISHING, 90),
	EMBERFALL("Emberfall", "&6", Stat.FORAGING_FORTUNE, 15, Skill.FORAGING, 120),
	DEEPFROST("Deepfrost", "&b", Stat.MINING_FORTUNE, 15, Skill.MINING, 90);

	private static final Set<String> FISH = Set.of("enchanted_cod", "enchanted_salmon");
	private static final Set<String> SLAYER_COMMONS = Set.of("grave_silt", "brood_silk", "marrow_shard", "mire_gel", "null_dust",
		"gilt_scrap", "deep_residue");

	public final String title;
	public final String colour;
	/** The stat the season raises server-wide, by {@link #fortune}. */
	public final Stat stat;
	public final double fortune;
	public final Skill activity;
	/** How long the Great Hunt of this season's Saturday runs. */
	public final int huntMinutes;

	Season(String title, String colour, Stat stat, double fortune, Skill activity, int huntMinutes) {
		this.title = title;
		this.colour = colour;
		this.stat = stat;
		this.fortune = fortune;
		this.activity = activity;
		this.huntMinutes = huntMinutes;
	}

	public Season next() {
		return values()[(ordinal() + 1) % values().length];
	}

	/** Highsun's creature and fishing bonuses ride on the stats, so a second stat is returned for it. */
	public double extra(Stat wanted) {
		return this == HIGHSUN && wanted == Stat.SEA_CREATURE_CHANCE ? 1 : 0;
	}

	/** Extra points of tiered spawn chance (0.05 = the catalog's "+5"). */
	public double tierBonus() {
		return this == EMBERFALL ? 0.05 : 0;
	}

	/** Multiplier on the Bazaar anchor of {@code productId}; 1 leaves it alone. */
	public double price(String productId) {
		Products.Category category = category(productId);
		return switch (this) {
			case BLOOMTIDE -> category == Products.Category.FARMING ? 0.9 : 1;
			case HIGHSUN -> FISH.contains(productId) ? 0.9 : 1;
			case EMBERFALL -> category == Products.Category.FORAGING ? 0.9 : SLAYER_COMMONS.contains(productId) ? 1.1 : 1;
			case DEEPFROST -> category == Products.Category.MINING ? 0.9 : category == Products.Category.FARMING ? 1.1 : 1;
		};
	}

	/** Crop growth: above 1 means that share of extra growth ticks, below 1 the share skipped (outside a roofed, lit space). */
	public double growth(boolean sheltered, boolean melonOrPumpkin) {
		return switch (this) {
			case BLOOMTIDE -> melonOrPumpkin ? 1 : 1.25;
			case EMBERFALL -> melonOrPumpkin ? 1.25 : 1;
			case DEEPFROST -> sheltered ? 1 : 0.75;
			default -> 1;
		};
	}

	/** Weight of a rift of {@code typeId} (a rift type's id) when the next one picks where to open. */
	public double riftWeight(String typeId) {
		boolean favoured = switch (this) {
			case BLOOMTIDE -> typeId.equals("thornwild");
			case HIGHSUN -> typeId.equals("tidewrack") || typeId.equals("scorchland");
			case EMBERFALL -> typeId.equals("gloomfen");
			case DEEPFROST -> typeId.equals("rimefrost");
		};
		return favoured ? 2 : 1;
	}

	public boolean drainsDesertHunger() {
		return this == HIGHSUN;
	}

	public boolean breedsDouble() {
		return this == BLOOMTIDE;
	}

	public boolean snows() {
		return this == DEEPFROST;
	}

	private static Products.@Nullable Category category(String productId) {
		for (Products.Product product : Products.all()) {
			if (product.id().equals(productId)) {
				return product.category();
			}
		}
		return null;
	}
}
