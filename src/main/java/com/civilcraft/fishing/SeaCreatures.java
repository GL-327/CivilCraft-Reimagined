package com.civilcraft.fishing;

import com.civilcraft.mobs.Family;
import com.civilcraft.mobs.Loot;
import com.civilcraft.mobs.Loot.Drop;
import com.civilcraft.mobs.MobType;
import com.civilcraft.skills.Perk;
import com.civilcraft.skills.Perks;
import com.civilcraft.slayer.Gear;
import com.civilcraft.slayer.MoveSpec;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.function.ToDoubleFunction;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.Mob;
import org.jspecify.annotations.Nullable;

/** The sea and lava creature tables: what a catch can turn into at a given Fishing level, and how likely each one is. */
public final class SeaCreatures {
	private static final double PET_CHANCE = 0.005;

	private static final List<Creature> ALL = new ArrayList<>();
	private static final Set<String> IDS = new HashSet<>();
	private static SeasonWeight season = (player, creature) -> 1;

	/** How much a season (or anything else) scales one creature's weight for a player; 1 is neutral. */
	@FunctionalInterface
	public interface SeasonWeight {
		double of(ServerPlayer player, Creature creature);
	}

	static {
		sea("brine_crawler", "Brine Crawler", EntityTypes.SILVERFISH, 1.5, 1, 40, 400, Gear.G1, 10, null, false, 100,
			scales(1, 2));
		sea("kelp_strangler", "Kelp Strangler", EntityTypes.DROWNED, 1, 3, 30, 1_200, Gear.G1, 10, null, false, 150,
			scales(1, 3), Loot.drop("minecraft:kelp", 4, 8, 1));
		sea("reef_snapper", "Reef Snapper", EntityTypes.GUARDIAN, 1.2, 6, 22, 3_000, Gear.G1, 11, null, false, 250,
			scales(2, 3));
		sea("saltspine_eel", "Saltspine Eel", EntityTypes.GUARDIAN, 1.6, 10, 16, 7_000, Gear.G1_PLUS, 11, null, false, 400,
			scales(2, 4), Loot.scaled("enchanted_cod", 1, 1, 0.10));
		sea("tidal_wraith", "Tidal Wraith", EntityTypes.VEX, 2, 15, 10, 15_000, Gear.G2, 12, new MoveSpec("Undertow Pull", 24, 20, 12), false, 650,
			scales(3, 5));
		sea("drowned_leviathan", "Drowned Leviathan", EntityTypes.DROWNED, 3, 20, 4, 60_000, Gear.G2, 12, new MoveSpec("Capsize Wave", 30, 45, 12), true, 2_000,
			scales(4, 6), Loot.scaled("abyssal_ink", 1, 1, 0.15), Loot.rare("enchant_book:treasure_lure:3", 0.03));
		sea("deepmaw", "Deepmaw", EntityTypes.ELDER_GUARDIAN, 1.5, 28, 2, 140_000, Gear.G3, 12, new MoveSpec("Maw Lunge", 24, 50, 14), true, 4_000,
			scales(5, 6), Loot.scaled("abyssal_ink", 1, 1, 0.30));
		sea("hullbreaker", "Hullbreaker", EntityTypes.ELDER_GUARDIAN, 2.5, 35, 1, 300_000, Gear.G3_PLUS, 12, new MoveSpec("Keel Crush", 30, 55, 14), true, 8_000,
			scales(6, 6), Loot.scaled("abyssal_ink", 1, 2, 0.60));

		lava("ember_grub", "Ember Grub", EntityTypes.MAGMA_CUBE, 2, 15, 40, 6_000, Gear.G2, 10, null, false, 400,
			magma(1, 2));
		lava("slagjaw", "Slagjaw", EntityTypes.STRIDER, 1.6, 18, 28, 14_000, Gear.G2, 11, null, false, 600,
			magma(1, 3));
		lava("molten_wisp", "Molten Wisp", EntityTypes.BLAZE, 1.4, 22, 18, 30_000, Gear.G2_PLUS, 11, null, false, 900,
			magma(2, 4));
		lava("cinderback", "Cinderback", EntityTypes.HOGLIN, 1.8, 26, 8, 70_000, Gear.G2_PLUS, 12, new MoveSpec("Ash Plume", 24, 40, 12), true, 2_000,
			magma(3, 5), Loot.scaled("molten_fin", 1, 1, 0.15));
		lava("pyre_serpent", "Pyre Serpent", EntityTypes.MAGMA_CUBE, 3, 32, 4, 160_000, Gear.G3, 12, new MoveSpec("Coil Lash", 30, 45, 12), true, 4_500,
			magma(4, 6), Loot.scaled("molten_fin", 1, 1, 0.30));
		lava("slag_titan", "Slag Titan", EntityTypes.IRON_GOLEM, 2.5, 40, 2, 350_000, Gear.G3_PLUS, 12, new MoveSpec("Magma Fall", 20, 40, 16), true, 9_000,
			magma(5, 6), Loot.scaled("molten_fin", 1, 2, 0.60));
	}

	private SeaCreatures() {
	}

	private static Drop scales(int min, int max) {
		return Loot.drop("brine_scale", min, max, 1);
	}

	private static Drop magma(int min, int max) {
		return Loot.drop("magma_scale", min, max, 1);
	}

	private static void sea(String id, String name, EntityType<? extends Mob> base, double scale, int level, int weight, double hp, Gear matched,
		int hitPercent, @Nullable MoveSpec signature, boolean rare, int xp, Drop... drops) {
		add(id, name, base, scale, false, level, weight, hp, matched, hitPercent, signature, rare, xp, "pet_rivertail_otter", drops);
	}

	private static void lava(String id, String name, EntityType<? extends Mob> base, double scale, int level, int weight, double hp, Gear matched,
		int hitPercent, @Nullable MoveSpec signature, boolean rare, int xp, Drop... drops) {
		add(id, name, base, scale, true, level, weight, hp, matched, hitPercent, signature, rare, xp, "pet_ember_newt", drops);
	}

	private static void add(String id, String name, EntityType<? extends Mob> base, double scale, boolean lava, int level, int weight, double hp,
		Gear matched, int hitPercent, @Nullable MoveSpec signature, boolean rare, int xp, String pet, Drop[] drops) {
		MobType type = MobType.define(id, base).name(name).family(lava ? Family.NETHER : Family.AQUATIC).level(level).hp(hp)
			.damage(matched.raw(hitPercent)).scale(scale);
		if (base == EntityTypes.STRIDER) {
			// Striders have no attack of their own, so this one walks up and bites.
			type.every(30, Angler::bite);
		}
		List<Drop> all = new ArrayList<>(List.of(drops));
		all.add(Loot.rare(pet, PET_CHANCE));
		ALL.add(new Creature(type, lava, level, weight, rare, matched, signature, Loot.of(all.toArray(Drop[]::new)), xp));
		IDS.add(id);
	}

	public static List<Creature> all() {
		return List.copyOf(ALL);
	}

	public static boolean isCreature(@Nullable String mobTypeId) {
		return mobTypeId != null && IDS.contains(mobTypeId);
	}

	public static Creature byId(String id) {
		return ALL.stream().filter(c -> c.id().equals(id)).findFirst().orElseThrow();
	}

	public static void setSeasonWeight(SeasonWeight source) {
		season = source;
	}

	/** The creatures a fisher of this Fishing level can hook from water or from lava. */
	public static List<Creature> available(int fishingLevel, boolean lava) {
		return ALL.stream().filter(c -> c.lava() == lava && c.minLevel() <= fishingLevel).toList();
	}

	/** Catalog weight, +10% for rare creatures with the matching lore perk, times the season's say. */
	public static double weight(ServerPlayer player, Creature creature) {
		double weight = creature.weight();
		Perk lore = creature.lava() ? Perk.MAGMA_LORE : Perk.LEVIATHAN_LORE;
		if (creature.rare() && Perks.has(player, lore)) {
			weight *= 1 + Perks.value(player, lore) / 100;
		}
		return weight * Math.max(0, season.of(player, creature));
	}

	/** The creature a roll between 0 and 1 lands on, by weight; null when nothing can be hooked. */
	public static @Nullable Creature pick(List<Creature> options, ToDoubleFunction<Creature> weight, double roll) {
		double total = 0;
		for (Creature creature : options) {
			total += weight.applyAsDouble(creature);
		}
		double target = roll * total;
		for (Creature creature : options) {
			target -= weight.applyAsDouble(creature);
			if (target < 0) {
				return creature;
			}
		}
		return options.isEmpty() ? null : options.get(options.size() - 1);
	}
}
