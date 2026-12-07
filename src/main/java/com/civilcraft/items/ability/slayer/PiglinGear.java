package com.civilcraft.items.ability.slayer;

import com.civilcraft.core.Tasks;
import com.civilcraft.economy.Coins;
import com.civilcraft.economy.Reason;
import com.civilcraft.items.AbilityUse;
import com.civilcraft.mobs.MobTiers;
import com.civilcraft.stats.PlayerStats;
import com.civilcraft.stats.Stat;
import com.civilcraft.stats.damage.Damage;
import com.civilcraft.stats.damage.DamageEvents;
import com.civilcraft.stats.damage.Hit;
import com.civilcraft.vfx.Meteor;
import com.civilcraft.vfx.Orbit;
import com.civilcraft.vfx.Scene;
import com.civilcraft.vfx.Telegraph;
import java.util.Collections;
import java.util.List;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/** Gilded Warplate and Warlord's Halberd. */
public final class PiglinGear {
	public static final String SET = "warplate";

	static final int MAX_STACKS = 5;
	static final double FEROCITY_PER_STACK = 3;
	private static final int STACK_TICKS = 300;
	private static final int GOLD = 0xFFC800;
	private static final int TRIBUTE_TICKS = 100;
	private static final double TRIBUTE_STEP = 2;
	private static final double TRIBUTE_MAX = 10;

	private static final class Hoard {
		int stacks;
		long until;
		@Nullable Scene orbit;
		double tribute;
		long tributeUntil;

		void release() {
			stacks = 0;
			if (orbit != null) {
				orbit.stop();
				orbit = null;
			}
		}
	}

	private static final PlayerState<Hoard> HOARDS = PlayerState.of(Hoard::new, Hoard::release);

	private PiglinGear() {
	}

	public static void init() {
		PlayerStats.addSource((player, out) -> {
			Hoard hoard = HOARDS.peek(player.getUUID());
			if (hoard != null && hoard.stacks > 0) {
				out.add(Stat.FEROCITY, ferocity(hoard.stacks));
			}
		});
		DamageEvents.MOB_KILLED.register((killer, mob, profile, shares) -> {
			if (killer == null || Gear.setForm(killer, SET) == 0) {
				return;
			}
			if (profile.tier() > 0) {
				long coins = MobTiers.coins(profile.level(), profile.tier());
				Coins.give(killer.getUUID(), coins / 10, Reason.MOB_KILL, "Gilded Fury");
			}
			addStacks(killer, 1);
		});
		DamageEvents.BEFORE_HIT.register(strike -> {
			ServerPlayer player = strike.player();
			Hoard hoard = player == null ? null : HOARDS.peek(player.getUUID());
			if (hoard != null && hoard.tribute > 0 && Tasks.tick() < hoard.tributeUntil) {
				strike.addPercent(hoard.tribute);
			}
		});
		DamageEvents.AFTER_HIT.register((victim, attacker, amount, crit, kind) -> {
			if (attacker instanceof ServerPlayer player && (kind == Hit.Kind.MELEE || kind == Hit.Kind.RANGED) && Gear.setForm(player, SET) == 2) {
				Hoard hoard = HOARDS.peek(player.getUUID());
				if (hoard != null && hoard.stacks >= MAX_STACKS) {
					tithe(player, hoard, victim, amount);
				}
			}
		});
	}

	static double ferocity(int stacks) {
		return FEROCITY_PER_STACK * Math.min(stacks, MAX_STACKS);
	}

	private static void addStacks(ServerPlayer player, int count) {
		Hoard hoard = HOARDS.get(player);
		hoard.stacks = Math.min(MAX_STACKS, hoard.stacks + count);
		long until = Tasks.tick() + STACK_TICKS;
		hoard.until = until;
		PlayerStats.invalidate(player);
		showNuggets(player, hoard);
		Tasks.later(STACK_TICKS, () -> {
			if (hoard.until == until && hoard.stacks > 0) {
				hoard.release();
				PlayerStats.invalidate(player);
			}
		});
	}

	private static void showNuggets(ServerPlayer player, Hoard hoard) {
		if (hoard.orbit != null) {
			hoard.orbit.stop();
		}
		List<ItemStack> nuggets = Collections.nCopies(hoard.stacks, new ItemStack(Items.GOLD_NUGGET));
		hoard.orbit = Orbit.items(player, nuggets, 0.9, 50, STACK_TICKS);
	}

	/** A gold meteor lands on the target after a short ground circle for triple the hit, and the hoard is spent. */
	private static void tithe(ServerPlayer player, Hoard hoard, LivingEntity victim, double amount) {
		hoard.release();
		PlayerStats.invalidate(player);
		ServerLevel level = player.level();
		Vec3 at = victim.position();
		int fall = 16;
		Telegraph.circle(level, at, 3, fall, GOLD);
		Meteor.fall(level, at, new Meteor.Options(fall, 30, 8, 2.2f, Blocks.GOLD_BLOCK.defaultBlockState(), GOLD), () -> {
			if (player.isAlive()) {
				Damage.area(level, at, 3, player, Hit.trueDamage(amount * 3).knockback(0.5), Gear.enemies(player));
			}
		});
	}

	public static boolean sweepOfTribute(AbilityUse use) {
		ServerPlayer player = use.player();
		boolean up = Gear.upgraded(use);
		double radius = up ? 5 : 4;
		Gear.slash(player, GOLD, radius, 270);
		List<LivingEntity> hit = Gear.coneHit(player, radius, 135, up ? 2 : 1.5, 3, null);
		if (Gear.setForm(player, SET) > 0) {
			if (!hit.isEmpty()) {
				addStacks(player, hit.size());
			}
		} else if (!hit.isEmpty()) {
			Hoard hoard = HOARDS.get(player);
			hoard.tribute = tribute(Tasks.tick() < hoard.tributeUntil ? hoard.tribute : 0, hit.size());
			hoard.tributeUntil = Tasks.tick() + TRIBUTE_TICKS;
		}
		return true;
	}

	/** +2% damage per enemy hit, up to +10%. */
	static double tribute(double current, int enemiesHit) {
		return Math.min(TRIBUTE_MAX, current + TRIBUTE_STEP * enemiesHit);
	}
}
