package com.civilcraft.items.enchant;

import com.civilcraft.core.Ids;
import com.civilcraft.core.Tasks;
import com.civilcraft.fishing.SeaCreatures;
import com.civilcraft.gather.Fishing;
import com.civilcraft.gather.Gathering;
import com.civilcraft.items.CustomItems;
import com.civilcraft.items.ItemKind;
import com.civilcraft.items.ItemStats;
import com.civilcraft.items.ability.slayer.PlayerState;
import com.civilcraft.mobs.MobProfile;
import com.civilcraft.mobs.Mobs;
import com.civilcraft.mobs.RareRolls;
import com.civilcraft.slayer.Quest;
import com.civilcraft.slayer.SlayerFamily;
import com.civilcraft.slayer.Slayers;
import com.civilcraft.stats.Mana;
import com.civilcraft.stats.PlayerStats;
import com.civilcraft.stats.Stat;
import com.civilcraft.stats.StatMap;
import com.civilcraft.stats.Vitals;
import com.civilcraft.stats.damage.Damage;
import com.civilcraft.stats.damage.DamageEvents;
import com.civilcraft.stats.damage.Hit;
import com.civilcraft.stats.damage.Strike;
import com.civilcraft.vfx.DamageNumbers;
import com.civilcraft.world.tunnel.Tunnel;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.loot.v3.LootTableEvents;
import net.fabricmc.fabric.api.tag.convention.v2.ConventionalBlockTags;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.Registries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.TagKey;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.level.storage.loot.BuiltInLootTables;
import net.minecraft.world.level.storage.loot.entries.LootItem;
import net.minecraft.world.level.storage.loot.functions.EnchantRandomlyFunction;
import org.jspecify.annotations.Nullable;

/**
 * The effects of the registry enchants (table, trade, fishing and book ones). Stat enchants feed the stat sources, the rest
 * hook the damage pipeline, kills, gathering and fishing. The numbers come from the catalog rows in {@link Enchants}.
 */
public final class ModEnchants {
	private static final EquipmentSlot[] ARMOR = {EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET};
	/** Fishing treasure books are drawn from this tag, which holds the fishing only enchants. */
	public static final TagKey<Enchantment> FISHING_TREASURE = TagKey.create(Registries.ENCHANTMENT, Ids.of("fishing_treasure"));
	private static final int BLEED_TICKS = 60;
	private static final double FAR_SHOT = 15;
	private static final int CONDUIT_TICKS = 20;

	private record Bleed(ServerPlayer owner, LivingEntity target, double perSecond, long until) {
	}

	private static final Map<UUID, Bleed> BLEEDS = new HashMap<>();
	/** The tick each player's Conduit last restored mana. */
	private static final PlayerState<long[]> CONDUIT = PlayerState.of(() -> new long[] {Long.MIN_VALUE / 2});

	private ModEnchants() {
	}

	static void init() {
		ItemStats.addModifier((stack, item, out) -> out.addAll(stats(Set.of(item.kind()), StackEnchants.of(stack))));
		PlayerStats.addSource(ModEnchants::playerStats);
		DamageEvents.BEFORE_HIT.register(ModEnchants::strike);
		DamageEvents.AFTER_HIT.register(ModEnchants::hit);
		DamageEvents.MOB_KILLED.register((killer, mob, profile, shares) -> killed(killer, mob, profile));
		Gathering.addFortune(harvest -> harvest.kind() == Gathering.Kind.MINING && harvest.state().is(ConventionalBlockTags.ORES)
			? value("prospector", StackEnchants.level(harvest.tool(), "prospector")) : 0);
		Fishing.CATCH.register(ModEnchants::caught);
		LootTableEvents.MODIFY.register((key, table, source, registries) -> {
			if (key.equals(BuiltInLootTables.FISHING_TREASURE)) {
				var options = registries.lookupOrThrow(Registries.ENCHANTMENT).getOrThrow(FISHING_TREASURE);
				table.modifyPools(pool -> pool.add(LootItem.lootTableItem(Items.BOOK).apply(EnchantRandomlyFunction.randomEnchantment().withOptions(options))));
			}
		});
		ServerLifecycleEvents.SERVER_STARTED.register(server -> Tasks.every(20, ModEnchants::bleedTick));
		ServerLifecycleEvents.SERVER_STOPPED.register(server -> BLEEDS.clear());
	}

	/** The catalog number for an enchant at a level, 0 when the level is 0. */
	static double value(String id, int level) {
		return level <= 0 ? 0 : Enchants.get(id).value(level);
	}

	static double extra(String id, int level) {
		return level <= 0 ? 0 : Enchants.get(id).extra(level);
	}

	/** The stats these enchants give a stack wherever it counts: a held weapon or tool, worn armour. */
	public static StatMap stats(Set<ItemKind> kinds, Map<String, Integer> levels) {
		StatMap out = new StatMap();
		add(out, Stat.DEFENSE, levels, "bulwark");
		add(out, Stat.SPEED, levels, "fleetfoot");
		add(out, Stat.HEALTH, levels, "vigor");
		add(out, Stat.CRIT_DAMAGE, levels, "honed");
		add(out, Stat.CRIT_CHANCE, levels, "sure_hand");
		add(out, Stat.MINING_FORTUNE, levels, "quarryman");
		add(out, Stat.MAGIC_FIND, levels, "rummage");
		add(out, Stat.INTELLIGENCE, levels, "scholars_mark");
		add(out, Stat.STRENGTH, levels, "heft");
		add(out, Stat.ABILITY_DAMAGE, levels, "overcharge");
		add(out, Stat.FEROCITY, levels, "echo_edge");
		add(out, Stat.FISHING_SPEED, levels, "tidecaller");
		out.add(Stat.SEA_CREATURE_CHANCE, extra("tidecaller", levels.getOrDefault("tidecaller", 0)));
		add(out, Stat.FARMING_FORTUNE, levels, "fieldhand");
		out.add(Stat.SPEED, extra("fieldhand", levels.getOrDefault("fieldhand", 0)));
		add(out, Stat.SEA_CREATURE_CHANCE, levels, "pearl_diver");
		out.add(Stat.MAGIC_FIND, extra("pearl_diver", levels.getOrDefault("pearl_diver", 0)));
		int root = levels.getOrDefault("rootdeep", 0);
		if (root > 0 && (kinds.contains(ItemKind.HOE) || kinds.contains(ItemKind.TOOL_AXE))) {
			out.add(kinds.contains(ItemKind.HOE) ? Stat.FARMING_FORTUNE : Stat.FORAGING_FORTUNE, value("rootdeep", root));
		}
		return out;
	}

	/** The stats that only hold in a place: Wayfarer and Thick File in a copy, Kelpweave in water. */
	public static StatMap situational(Map<String, Integer> levels, boolean inCopy, boolean inWater) {
		StatMap out = new StatMap();
		if (inCopy) {
			add(out, Stat.SPEED, levels, "wayfarer");
			add(out, Stat.MAGIC_FIND, levels, "thick_file");
		}
		if (inWater) {
			add(out, Stat.DEFENSE, levels, "kelpweave");
		}
		return out;
	}

	/** Fidelity's bonus: the base percent in any copy, growing to double it by copy 100. Nothing outside the copies. */
	public static double fidelity(int level, int copy) {
		return copy <= 0 ? 0 : value("fidelity", level) * (1 + Math.min(copy, 100) / 100.0);
	}

	private static void add(StatMap out, Stat stat, Map<String, Integer> levels, String id) {
		out.add(stat, value(id, levels.getOrDefault(id, 0)));
	}

	/** Vanilla gear has no stat row, so its enchants count here; every worn or held stack adds its situational stats. */
	private static void playerStats(ServerPlayer player, StatMap out) {
		boolean inCopy = Tunnel.isCopy(player.level());
		boolean inWater = player.isInWater();
		ItemStack held = player.getMainHandItem();
		Set<ItemKind> heldKinds = StackEnchants.kinds(held);
		if (!heldKinds.isEmpty() && heldKinds.stream().noneMatch(ItemKind::isArmor)) {
			Map<String, Integer> levels = StackEnchants.of(held);
			if (CustomItems.of(held) == null) {
				out.addAll(stats(heldKinds, levels));
			}
			out.addAll(situational(levels, inCopy, inWater));
		}
		for (EquipmentSlot slot : ARMOR) {
			ItemStack piece = player.getItemBySlot(slot);
			if (piece.isEmpty()) {
				continue;
			}
			Map<String, Integer> levels = StackEnchants.of(piece);
			if (CustomItems.of(piece) == null) {
				out.addAll(stats(StackEnchants.kinds(piece), levels));
			}
			out.addAll(situational(levels, inCopy, inWater));
		}
	}

	private static void strike(Strike strike) {
		ServerPlayer player = strike.player();
		LivingEntity victim = strike.victim();
		if (player != null && (strike.kind() == Hit.Kind.MELEE || strike.kind() == Hit.Kind.RANGED)) {
			strike.addPercent(attack(player, player.getMainHandItem(), victim, strike.kind() == Hit.Kind.RANGED, strike.crit()));
		}
		if (victim instanceof ServerPlayer target) {
			double percent = 0;
			if (Vitals.hp(target) < 0.5 * Vitals.maxHp(target)) {
				percent += value("steadfast", StackEnchants.level(target.getItemBySlot(EquipmentSlot.LEGS), "steadfast"));
			}
			if (seaCreature(strike.attacker())) {
				percent += value("shellback", StackEnchants.level(target.getItemBySlot(EquipmentSlot.CHEST), "shellback"));
			}
			if (percent > 0) {
				strike.multiply(VanillaEnchants.reduced(percent));
			}
		}
	}

	private static double attack(ServerPlayer player, ItemStack weapon, LivingEntity victim, boolean ranged, boolean crit) {
		Map<String, Integer> levels = StackEnchants.of(weapon);
		if (levels.isEmpty()) {
			return 0;
		}
		double percent = 0;
		if (ranged) {
			int draw = levels.getOrDefault("steady_draw", 0);
			percent += value("steady_draw", draw) + (crit ? extra("steady_draw", draw) : 0);
			percent += victim.isInWater() ? value("tidebound", levels.getOrDefault("tidebound", 0)) : 0;
			percent += player.distanceTo(victim) > FAR_SHOT ? value("long_shot", levels.getOrDefault("long_shot", 0)) : 0;
		} else {
			percent += value("serrated", levels.getOrDefault("serrated", 0));
			percent += player.isInWaterOrRain() ? value("undertow", levels.getOrDefault("undertow", 0)) : 0;
		}
		percent += bountyTarget(player, victim) ? value("warrant", levels.getOrDefault("warrant", 0)) : 0;
		percent += seaCreature(victim) ? value("deep_cast", levels.getOrDefault("deep_cast", 0)) : 0;
		percent += Targets.boss(victim) ? value("hunters_tally", levels.getOrDefault("hunters_tally", 0)) : 0;
		percent += fidelity(levels.getOrDefault("fidelity", 0), Tunnel.copyNumber(player.level()));
		return percent;
	}

	private static boolean bountyTarget(ServerPlayer player, LivingEntity victim) {
		Quest quest = Slayers.quest(player);
		SlayerFamily family = quest == null ? null : Slayers.family(quest.family);
		MobProfile profile = family == null ? null : Mobs.storedProfile(victim);
		return profile != null && profile.family() == family.mobs();
	}

	private static boolean seaCreature(@Nullable Entity entity) {
		MobProfile profile = entity instanceof LivingEntity living ? Mobs.storedProfile(living) : null;
		return profile != null && SeaCreatures.isCreature(profile.typeId());
	}

	private static void hit(LivingEntity victim, Entity attacker, double amount, boolean crit, Hit.Kind kind) {
		if (!(attacker instanceof ServerPlayer player) || victim instanceof Player || kind != Hit.Kind.MELEE && kind != Hit.Kind.RANGED) {
			return;
		}
		ItemStack weapon = player.getMainHandItem();
		int serrated = kind == Hit.Kind.MELEE ? StackEnchants.level(weapon, "serrated") : 0;
		if (serrated > 0 && amount > 0) {
			if (BLEEDS.size() > 256) {
				BLEEDS.values().removeIf(bleed -> !bleed.target().isAlive() || Tasks.tick() > bleed.until());
			}
			BLEEDS.put(victim.getUUID(), new Bleed(player, victim, amount * extra("serrated", serrated) / 100, Tasks.tick() + BLEED_TICKS));
		}
		int conduit = StackEnchants.level(weapon, "conduit");
		long[] last = conduit > 0 ? CONDUIT.get(player) : null;
		if (last != null && Tasks.tick() - last[0] >= CONDUIT_TICKS) {
			last[0] = Tasks.tick();
			Mana.restore(player, Mana.max(player) * value("conduit", conduit) / 100);
		}
	}

	private static void bleedTick() {
		if (BLEEDS.isEmpty()) {
			return;
		}
		List<Bleed> due = new ArrayList<>();
		for (Iterator<Bleed> it = BLEEDS.values().iterator(); it.hasNext(); ) {
			Bleed bleed = it.next();
			if (!bleed.target().isAlive() || Tasks.tick() > bleed.until() || !bleed.owner().isAlive()) {
				it.remove();
			} else {
				due.add(bleed);
			}
		}
		// Dealt after the walk, since a kill can reach back into the map.
		for (Bleed bleed : due) {
			LivingEntity target = bleed.target();
			if (target.level() instanceof ServerLevel level) {
				level.sendParticles(ParticleTypes.DAMAGE_INDICATOR, target.getX(), target.getY() + target.getBbHeight() / 2, target.getZ(), 3, 0.2, 0.2, 0.2, 0.05);
			}
			Damage.deal(target, bleed.owner(), Hit.trueDamage(bleed.perSecond()).ignoringIFrames().style(DamageNumbers.Style.HURT));
		}
	}

	private static void killed(@Nullable ServerPlayer killer, LivingEntity mob, MobProfile profile) {
		if (killer == null) {
			return;
		}
		double mana = value("wellspring", StackEnchants.level(killer.getItemBySlot(EquipmentSlot.HEAD), "wellspring"))
			+ value("wellspring", StackEnchants.level(killer.getItemBySlot(EquipmentSlot.CHEST), "wellspring"));
		if (mana > 0) {
			Mana.restore(killer, Mana.max(killer) * mana / 100);
		}
		int rummage = StackEnchants.level(killer.getMainHandItem(), "rummage");
		if (rummage > 0 && killer.getRandom().nextDouble() * 100 < extra("rummage", rummage)) {
			RareRolls.roll(killer, mob, profile);
		}
	}

	private static void caught(Fishing.Catch fish) {
		int level = StackEnchants.level(ToolEnchants.rod(fish.player()), "sunken_luck");
		// Treasure never doubles, so a book or a rod from the sea stays one of a kind.
		if (level > 0 && !fish.treasure() && !fish.loot().isEmpty() && fish.player().getRandom().nextDouble() * 100 < value("sunken_luck", level)) {
			List<ItemStack> again = new ArrayList<>();
			for (ItemStack stack : fish.loot()) {
				// Only what stacks comes up twice: fish and junk, never a book, a rod or a bow.
				if (stack.isStackable()) {
					again.add(stack.copy());
				}
			}
			fish.loot().addAll(again);
		}
	}
}
