package com.civilcraft.items.reforge;

import com.civilcraft.core.Tasks;
import com.civilcraft.gather.Gathering;
import com.civilcraft.items.CustomItem;
import com.civilcraft.items.CustomItems;
import com.civilcraft.mobs.Family;
import com.civilcraft.mobs.Mobs;
import com.civilcraft.skills.Skill;
import com.civilcraft.skills.Skills;
import com.civilcraft.skills.XpTable;
import com.civilcraft.stats.Vitals;
import com.civilcraft.stats.damage.Damage;
import com.civilcraft.stats.damage.DamageEvents;
import com.civilcraft.stats.damage.Hit;
import com.civilcraft.vfx.Sfx;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import net.fabricmc.fabric.api.entity.event.v1.ServerPlayerEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.minecraft.core.particles.ColorParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.projectile.arrow.AbstractArrow;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;

/** The reforges with a unique effect, each hooked into the combat or gathering event it belongs to. */
public final class ReforgeEffects {
	private static final int ECHO_EVERY = 8;
	private static final int ECHO_DELAY_TICKS = 6;
	private static final double FARSIGHT_BLOCKS = 20;
	private static final double OVERCHARGE_CHANCE = 0.05;
	private static final int BLEED_PULSES = 3;
	private static final EquipmentSlot[] ARMOR = {EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET};

	private static final Map<UUID, Integer> HITS = new HashMap<>();
	/** Players whose latest ability strike crackled; the sparks are shown once the hit has landed, because a strike may still be blocked. */
	private static final Set<UUID> CRACKLED = new HashSet<>();
	// Players whose arrow in flight left a fully drawn bow.
	private static final Set<UUID> CHARGED = new HashSet<>();

	private ReforgeEffects() {
	}

	static void init() {
		DamageEvents.BEFORE_HIT.register(strike -> {
			ServerPlayer player = strike.player();
			if (player == null) {
				return;
			}
			switch (strike.kind()) {
				case ABILITY -> {
					double bonus = value(player.getMainHandItem(), "overcharged");
					if (bonus > 0 && player.getRandom().nextDouble() < OVERCHARGE_CHANCE) {
						strike.addPercent(bonus);
						CRACKLED.add(player.getUUID());
					}
				}
				case RANGED -> {
					if (player.distanceTo(strike.victim()) > FARSIGHT_BLOCKS) {
						strike.addPercent(value(player.getMainHandItem(), "farsight"));
					}
					// Vanilla marks an arrow from a full draw as critical; by now that is the only trace of the draw.
					if (strike.source() != null && strike.source().getDirectEntity() instanceof AbstractArrow arrow && arrow.isCritArrow()) {
						CHARGED.add(player.getUUID());
					} else {
						// A full draw that never landed must not lend its charge to the next ordinary arrow.
						CHARGED.remove(player.getUUID());
					}
				}
				default -> {
				}
			}
			if (strike.kind() != Hit.Kind.TRUE && isSeaOrLava(strike.victim())) {
				strike.addPercent(carried(player, "salted"));
			}
		});
		DamageEvents.AFTER_HIT.register((victim, attacker, amount, crit, kind) -> {
			if (attacker instanceof ServerPlayer player) {
				afterPlayerHit(player, victim, amount, kind);
			} else if (victim instanceof ServerPlayer player && kind == Hit.Kind.MOB && attacker instanceof LivingEntity mob) {
				thorns(player, mob, amount);
			}
		});
		DamageEvents.MOB_KILLED.register((killer, mob, profile, shares) -> {
			if (killer == null) {
				return;
			}
			double percent = value(killer.getMainHandItem(), "hungering");
			if (percent > 0 && killer.level() instanceof ServerLevel level) {
				Damage.heal(killer, Vitals.maxHp(killer) * percent / 100);
				// A red wisp flying from the corpse to the killer.
				Sfx.line(level, mob.position().add(0, mob.getBbHeight() / 2, 0), killer.position().add(0, 1.2, 0),
					ColorParticleOption.create(ParticleTypes.ENTITY_EFFECT, 0xCC2222), 0.4);
			}
		});
		Gathering.HARVEST.register(harvest -> {
			double percent = value(harvest.tool(), "tireless");
			int xp = XpTable.harvest(harvest.kind(), harvest.state());
			if (percent > 0 && xp > 0) {
				Skills.addXp(harvest.player(), switch (harvest.kind()) {
					case MINING -> Skill.MINING;
					case FARMING -> Skill.FARMING;
					case FORAGING -> Skill.FORAGING;
				}, xp * percent / 100);
			}
		});
		ServerPlayerEvents.LEAVE.register(player -> {
			HITS.remove(player.getUUID());
			CRACKLED.remove(player.getUUID());
			CHARGED.remove(player.getUUID());
		});
		ServerLifecycleEvents.SERVER_STOPPED.register(server -> {
			HITS.clear();
			CRACKLED.clear();
			CHARGED.clear();
		});
	}

	private static void afterPlayerHit(ServerPlayer player, LivingEntity victim, double amount, Hit.Kind kind) {
		if (!(player.level() instanceof ServerLevel level)) {
			return;
		}
		switch (kind) {
			case MELEE -> {
				double percent = value(player.getMainHandItem(), "echoing");
				if (percent > 0 && HITS.merge(player.getUUID(), 1, Integer::sum) % ECHO_EVERY == 0) {
					// True damage so the repeat cannot echo itself.
					Tasks.later(ECHO_DELAY_TICKS, () -> {
						if (victim.isAlive()) {
							Vec3 at = victim.position().add(0, victim.getBbHeight() / 2, 0);
							level.sendParticles(ParticleTypes.SWEEP_ATTACK, at.x, at.y, at.z, 1, 0, 0, 0, 0);
							Damage.deal(victim, player, Hit.trueDamage(amount * percent / 100));
						}
					});
				}
			}
			case RANGED -> {
				double barbed = value(player.getMainHandItem(), "barbed");
				if (CHARGED.remove(player.getUUID()) && barbed > 0) {
					bleed(level, player, victim, amount * barbed / 100);
				}
				if (value(player.getMainHandItem(), "heavy") > 0) {
					Damage.knockback(victim, player.position(), 0.5);
				}
				if (value(player.getMainHandItem(), "farsight") > 0 && player.distanceTo(victim) > FARSIGHT_BLOCKS) {
					Sfx.line(level, player.getEyePosition(), victim.position().add(0, victim.getBbHeight() / 2, 0), ParticleTypes.END_ROD, 1.0);
				}
			}
			case ABILITY -> {
				if (CRACKLED.remove(player.getUUID())) {
					Vec3 at = victim.position().add(0, victim.getBbHeight() / 2, 0);
					level.sendParticles(ParticleTypes.ELECTRIC_SPARK, at.x, at.y, at.z, 24, 0.4, 0.4, 0.4, 0.3);
				}
			}
			default -> {
			}
		}
	}

	/** One pulse a second. True damage, so a bleed can neither crit nor start another bleed. */
	private static void bleed(ServerLevel level, ServerPlayer player, LivingEntity victim, double total) {
		for (int pulse = 1; pulse <= BLEED_PULSES; pulse++) {
			Tasks.later(pulse * 20, () -> {
				if (victim.isAlive()) {
					Vec3 at = victim.position().add(0, victim.getBbHeight() / 2, 0);
					level.sendParticles(ParticleTypes.DAMAGE_INDICATOR, at.x, at.y, at.z, 3, 0.2, 0.3, 0.2, 0.05);
					Damage.deal(victim, player, Hit.trueDamage(total / BLEED_PULSES));
				}
			});
		}
	}

	/** Channeled: the share of an ability's mana cost that is left with the staff in hand. */
	public static double manaCostFactor(ServerPlayer player) {
		return 1 - value(player.getMainHandItem(), "channeled") / 100;
	}

	/** Rapid: how many ticks of draw each held tick counts for. */
	public static double drawSpeed(ItemStack bow) {
		return 1 / (1 - value(bow, "rapid") / 100);
	}

	private static void thorns(ServerPlayer wearer, LivingEntity attacker, double taken) {
		double percent = 0;
		for (EquipmentSlot slot : ARMOR) {
			percent += value(wearer.getItemBySlot(slot), "thorned");
		}
		// Projectiles and spells from afar are not "melee attackers".
		if (percent > 0 && attacker.distanceTo(wearer) < 6 && wearer.level() instanceof ServerLevel level) {
			Damage.deal(attacker, wearer, Hit.trueDamage(taken * percent / 100));
			Vec3 at = attacker.position().add(0, attacker.getBbHeight() / 2, 0);
			level.sendParticles(ParticleTypes.COMPOSTER, at.x, at.y, at.z, 10, 0.3, 0.3, 0.3, 0.1);
		}
	}

	private static boolean isSeaOrLava(LivingEntity victim) {
		return victim.isInLava() || Mobs.profile(victim).family() == Family.AQUATIC;
	}

	/** The effect value of a reforge on a stack that carries exactly that reforge, or 0. */
	private static double value(ItemStack stack, String reforgeId) {
		CustomItem item = CustomItems.of(stack);
		Reforge reforge = item == null ? null : Reforges.of(stack);
		if (reforge == null || !reforge.id().equals(reforgeId) || !Reforges.applies(reforge, item.kind())) {
			return 0;
		}
		return reforge.effectValue(item.rarity(item.isUpgraded(stack)));
	}

	/** Fishing rods work from anywhere on the hotbar: the fight with a sea creature happens with a sword in hand. */
	private static double carried(ServerPlayer player, String reforgeId) {
		double best = 0;
		for (int slot = 0; slot < 9; slot++) {
			best = Math.max(best, value(player.getInventory().getItem(slot), reforgeId));
		}
		return best;
	}
}
