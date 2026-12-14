package com.civilcraft.skills;

import com.civilcraft.core.Tasks;
import com.civilcraft.gather.Alchemy;
import com.civilcraft.gather.Breeding;
import com.civilcraft.gather.Enchanting;
import com.civilcraft.gather.Fishing;
import com.civilcraft.gather.Gathering;
import com.civilcraft.core.player.Profiles;
import com.civilcraft.mobs.Danger;
import com.civilcraft.mobs.MobProfile;
import com.civilcraft.stats.damage.DamageEvents;
import java.util.Map;
import java.util.UUID;
import net.minecraft.core.component.DataComponents;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.alchemy.PotionContents;
import org.jspecify.annotations.Nullable;

/** Connects the game's events to skill XP, following the XP table of the catalog. */
public final class XpSources {
	/** Players who did less than a tenth of the damage get nothing for a kill. */
	private static final double MIN_ASSIST_SHARE = 0.1;
	private static final int TABLE_XP_PER_LEVEL = 60;
	private static final int BOOK_XP_PER_LEVEL = 200;
	private static final int DISENCHANT_XP = 20;
	private static final int BREEDING_XP = 15;
	private static final int FISH_XP = 40;
	private static final int TREASURE_XP = 100;

	private XpSources() {
	}

	static void init() {
		DamageEvents.MOB_KILLED.register(XpSources::mobKilled);
		Gathering.HARVEST.register(harvest -> {
			int xp = XpTable.harvest(harvest.kind(), harvest.state());
			if (xp > 0) {
				Skills.addXp(harvest.player(), switch (harvest.kind()) {
					case MINING -> Skill.MINING;
					case FARMING -> Skill.FARMING;
					case FORAGING -> Skill.FORAGING;
				}, xp);
			}
		});
		Fishing.CATCH.register(fish -> Skills.addXp(fish.player(), Skill.FISHING, fish.treasure() ? TREASURE_XP : FISH_XP));
		Alchemy.TAKEN.register((player, potion) -> {
			SkillData data = Skills.data(player);
			double xp = brewXp(data, potion, Perks.today());
			Profiles.of(player).markDirty();
			Skills.addXp(player, Skill.ALCHEMY, xp);
		});
		Enchanting.TABLE.register((player, cost, lapis) -> Skills.addXp(player, Skill.ENCHANTING, TABLE_XP_PER_LEVEL * cost, Perks.value(player, Perk.BOOKWORM)));
		Enchanting.BOOK_APPLIED.register((player, levels) -> Skills.addXp(player, Skill.ENCHANTING, BOOK_XP_PER_LEVEL * levels));
		Enchanting.DISENCHANTED.register(player -> Skills.addXp(player, Skill.ENCHANTING, DISENCHANT_XP));
		Breeding.BRED.register((player, parent) ->
			Skills.addXp(player, Skill.FARMING, BREEDING_XP * (Perks.has(player, Perk.HERDSMAN) ? Perk.HERDSMAN.value() : 1)));
	}

	private static void mobKilled(@Nullable ServerPlayer killer, LivingEntity mob, MobProfile profile, Map<UUID, Double> shares) {
		// Bosses and other custom mobs pay flat amounts through their own features.
		int base = profile.typeId() == null ? XpTable.mobKill(mob) : 0;
		if (base <= 0 || !(mob.level() instanceof ServerLevel level)) {
			return;
		}
		double xp = base * XpTable.levelMultiplier(profile.level())
			* XpTable.tierMultiplier(profile.tier())
			* XpTable.ringMultiplier(Danger.ring(Danger.distance(level, mob.blockPosition())).index());
		if (mob.entityTags().contains("cc_custom_spawner")) {
			xp *= 0.60;
		} else if (farmed(mob, profile)) {
			xp *= XpTable.FARMED_MOB_SHARE;
		}
		if (killer != null) {
			Skills.addXp(killer, Skill.COMBAT, xp);
		}
		for (Map.Entry<UUID, Double> entry : shares.entrySet()) {
			if (entry.getValue() >= MIN_ASSIST_SHARE && (killer == null || !entry.getKey().equals(killer.getUUID()))) {
				ServerPlayer helper = Tasks.server().getPlayerList().getPlayer(entry.getKey());
				if (helper != null) {
					Skills.addXp(helper, Skill.COMBAT, xp * entry.getValue());
				}
			}
		}
	}

	/** Spawner mobs, and mobs that lost over half their health to the world rather than to a fight. */
	public static boolean farmed(LivingEntity mob, MobProfile profile) {
		if (mob instanceof Mob living && (living.spawnReason() == EntitySpawnReason.SPAWNER || living.spawnReason() == EntitySpawnReason.TRIAL_SPAWNER)) {
			return true;
		}
		return CombatPerks.environmentDamage(mob) > profile.maxHp() / 2;
	}

	/** How the potion item is meant to be used: splash and lingering bottles are worth 30 more. */
	enum Form {
		DRINK, SPLASH, LINGERING
	}

	static double brewXp(SkillData data, ItemStack potion, long today) {
		PotionContents contents = potion.getOrDefault(DataComponents.POTION_CONTENTS, PotionContents.EMPTY);
		String type = contents.potion().flatMap(holder -> holder.unwrapKey()).map(key -> key.identifier().getPath()).orElse("custom");
		Item item = potion.getItem();
		return brewXp(data, type, item == Items.SPLASH_POTION ? Form.SPLASH : item == Items.LINGERING_POTION ? Form.LINGERING : Form.DRINK, today);
	}

	/**
	 * Base potions 20, effect potions 60, upgraded (redstone or glowstone) 90, splash and lingering 30 more, and the
	 * first brew of each kind each day pays double.
	 */
	static double brewXp(SkillData data, String type, Form form, long today) {
		double xp;
		if (type.equals("water") || type.equals("awkward") || type.equals("mundane") || type.equals("thick")) {
			xp = 20;
		} else if (type.startsWith("long_") || type.startsWith("strong_")) {
			xp = 90;
		} else {
			xp = 60;
		}
		if (form != Form.DRINK) {
			xp += 30;
		}
		Long last = data.brewedOn.put(type + "/" + form, today);
		return last == null || last != today ? xp * 2 : xp;
	}
}
