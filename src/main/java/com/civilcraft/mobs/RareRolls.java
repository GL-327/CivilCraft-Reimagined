package com.civilcraft.mobs;

import com.civilcraft.items.enchant.Enchants;
import com.civilcraft.slayer.Slayers;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ThreadLocalRandom;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.biome.Biomes;
import org.jspecify.annotations.Nullable;

/**
 * Rare materials on top of the Feral Essence a tiered kill already pays: Feral Hearts, the family's common and
 * uncommon material and a level I shop enchant book, by tier. Chances are multiplied by Magic Find when dropped.
 */
public final class RareRolls {
	/** Chances from the catalog, indexed by tier (1 to 10); 0 means "never at this tier". */
	record Row(double heart, double common, double uncommon, double book) {
		static final Row NONE = new Row(0, 0, 0, 0);
	}

	private static final Row[] ROWS = {
		Row.NONE, Row.NONE, Row.NONE, Row.NONE,
		new Row(0, 0.05, 0, 0),
		new Row(0, 0.08, 0, 0.01),
		new Row(0.01, 0.12, 0, 0.015),
		new Row(0.025, 0.18, 0.02, 0.02),
		new Row(0.05, 0.25, 0.04, 0.03),
		new Row(0.10, 0.35, 0.06, 0.04),
		new Row(0.25, 0.50, 0.10, 0.06)
	};

	/** An item a content class wants tiered mobs to carry. */
	private record Find(String item, int minTier, @Nullable Family family, double chance) {
	}

	private static final Map<String, Find> FINDS = new LinkedHashMap<>();

	private RareRolls() {
	}

	/**
	 * Puts an item on tiered mobs without editing this table: mobs of {@code family} (any family when null) from
	 * {@code minTier} up roll it at {@code chance} a kill, before Magic Find. Only tier 4 and above roll at all.
	 */
	public static void find(String item, int minTier, @Nullable Family family, double chance) {
		FINDS.put(item + ":" + family, new Find(item, minTier, family, chance));
	}

	public static void init() {
		com.civilcraft.stats.damage.DamageEvents.MOB_KILLED.register((killer, mob, profile, shares) -> roll(killer, mob, profile));
	}

	/** Rolls a tiered mob's rare drops for its killer; false for a mob that has none. Rummage calls it a second time. */
	public static boolean roll(@Nullable ServerPlayer killer, LivingEntity mob, MobProfile profile) {
		if (killer == null || profile.tier() < 4 || profile.typeId() != null || !(mob.level() instanceof ServerLevel level)) {
			return false;
		}
		boolean deepDark = level.getBiome(mob.blockPosition()).is(Biomes.DEEP_DARK);
		table(profile.tier(), profile.family(), deepDark).dropAt(level, mob.position(), killer, Loot.killMagicFind(killer, mob));
		return true;
	}

	public static Row row(int tier) {
		return ROWS[Math.clamp(tier, 0, 10)];
	}

	/** The family's {common, uncommon} material ids; null for families that roll Feral Essence instead. */
	public static String[] materials(Family family, boolean deepDark) {
		if (deepDark || family == Family.WARDEN) {
			return new String[] {"deep_residue", "sculk_tendon"};
		}
		return switch (family) {
			case ZOMBIE -> new String[] {"grave_silt", "rot_tusk"};
			case SPIDER -> new String[] {"brood_silk", "venom_gland"};
			case SKELETON -> new String[] {"marrow_shard", "marshal_insignia"};
			case SLIME -> new String[] {"mire_gel", "bog_pearl"};
			case ENDERMAN -> new String[] {"null_dust", "phase_lens"};
			case PIGLIN -> new String[] {"gilt_scrap", "warlord_seal"};
			default -> null;
		};
	}

	static Loot table(int tier, Family family, boolean deepDark) {
		Row row = row(tier);
		List<Loot.Drop> drops = new ArrayList<>();
		if (row.heart() > 0) {
			drops.add(Loot.rare("feral_heart", row.heart()));
		}
		String[] materials = materials(family, deepDark);
		if (materials == null) {
			drops.add(Loot.scaled("feral_essence", 1, 3, row.common()));
		} else {
			drops.add(Loot.scaled(materials[0], 1, 3, row.common()));
			if (row.uncommon() > 0) {
				drops.add(Loot.rare(materials[1], row.uncommon()));
			}
		}
		if (row.book() > 0) {
			List<String> ids = Enchants.all().stream().filter(e -> e.shopMax() >= 1).map(e -> e.id()).toList();
			drops.add(Loot.rare(Slayers.book(ids.get(ThreadLocalRandom.current().nextInt(ids.size())), 1), row.book()));
		}
		// Now and then one of them carries something ordinary that came through wrong.
		String curio = com.civilcraft.items.content.Curios.forTier(tier, ThreadLocalRandom.current().nextDouble());
		if (curio != null) {
			drops.add(Loot.rare(curio, com.civilcraft.items.content.Curios.chance(tier)));
		}
		for (Find find : FINDS.values()) {
			if (tier >= find.minTier() && (find.family() == null || find.family() == family)) {
				drops.add(Loot.rare(find.item(), find.chance()));
			}
		}
		return Loot.dynamic(drops.toArray(Loot.Drop[]::new));
	}
}
