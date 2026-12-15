package com.civilcraft.stats.damage;

import com.civilcraft.CivilCraft;
import com.civilcraft.core.Ids;
import com.civilcraft.core.Tasks;
import com.civilcraft.mobs.Mobs;
import com.civilcraft.stats.PlayerStats;
import com.civilcraft.stats.Stat;
import com.civilcraft.stats.StatMap;
import com.civilcraft.stats.Vitals;
import com.civilcraft.vfx.DamageNumbers;
import com.civilcraft.vfx.Slash;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.function.BiPredicate;
import java.util.function.Predicate;
import net.fabricmc.fabric.api.attachment.v1.AttachmentRegistry;
import net.fabricmc.fabric.api.attachment.v1.AttachmentType;
import net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents;
import net.minecraft.core.Holder;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageSources;
import net.minecraft.world.damagesource.DamageType;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.boss.enderdragon.EnderDragonPart;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/**
 * The one damage pipeline. Vanilla health stays the truth; every hit is worked out in HP, shown, and turned back into
 * a vanilla amount scaled to the victim's bar. Vanilla hits are rewritten as they enter {@code LivingEntity.hurtServer}
 * (see LivingEntityMixin); abilities and bosses call {@link #deal}, which resolves once and hands vanilla a finished
 * amount. Vanilla armor, Protection and Resistance are switched off for resolved hits: defense and Resistance are
 * applied here instead.
 */
public final class Damage {
	/** Which of vanilla's own reductions still run on a hit: none for combat, enchantments and effects for hazards. */
	public enum Reductions {
		NONE, MAGIC_ONLY
	}

	/** A hit after resolution. {@code amount} is the HP it takes; {@code vanilla} the same on the victim's health bar. */
	public record Resolved(@Nullable Entity attacker, Hit.Kind kind, double amount, float vanilla, boolean crit,
		DamageNumbers.Style style, Reductions reductions, boolean direct, double ferocityBase, @Nullable Runnable absorbed, double absorbLeft,
		List<Runnable> landed) {
	}

	private record Pending(LivingEntity victim, Resolved resolved) {
	}

	/** The hit vanilla is applying right now, so the armor and enchantment hooks know to stand aside. */
	public record Applying(LivingEntity victim, Reductions reductions) {
	}

	/** The swing {@code Player.attack} or {@code Player.stabAttack} is making, captured before cooldown reset. */
	public record Swing(Player player, Entity target, float strength, boolean spearCharge) {
	}

	private static final int FEROCITY_GAP_TICKS = 4;
	private static final double FEROCITY_REACH = 8;

	/** No attacker and one of these: a share of max HP for players, no defense. */
	private static final Set<ResourceKey<DamageType>> ENVIRONMENTAL = Set.of(
		DamageTypes.IN_FIRE, DamageTypes.CAMPFIRE, DamageTypes.ON_FIRE, DamageTypes.LAVA, DamageTypes.HOT_FLOOR,
		DamageTypes.LIGHTNING_BOLT, DamageTypes.IN_WALL, DamageTypes.CRAMMING, DamageTypes.DROWN, DamageTypes.DRY_OUT,
		DamageTypes.STARVE, DamageTypes.CACTUS, DamageTypes.SWEET_BERRY_BUSH, DamageTypes.FALL, DamageTypes.STALAGMITE,
		DamageTypes.FLY_INTO_WALL, DamageTypes.ENDER_PEARL, DamageTypes.FREEZE, DamageTypes.FALLING_BLOCK,
		DamageTypes.FALLING_ANVIL, DamageTypes.FALLING_STALACTITE, DamageTypes.OUTSIDE_BORDER, DamageTypes.MAGIC,
		DamageTypes.WITHER, DamageTypes.GENERIC);

	private static final AttachmentType<Map<UUID, Double>> SHARES = AttachmentRegistry.create(Ids.of("damage_shares"));

	private static final List<BiPredicate<ServerPlayer, ServerPlayer>> PVP_RULES = new ArrayList<>();

	private static @Nullable Pending pending;
	private static @Nullable Applying applying;
	private static @Nullable Swing swing;
	private static boolean listenerFailed;

	private Damage() {
	}

	public static void init() {
		Shots.init();
		PlayerStats.addSource((player, out) -> out.add(Stat.DEFENSE, CombatMath.armorDefense(
			player.getAttributeValue(Attributes.ARMOR), player.getAttributeValue(Attributes.ARMOR_TOUGHNESS))));
		ServerLivingEntityEvents.AFTER_DEATH.register((entity, source) -> {
			if (entity instanceof ServerPlayer player) {
				DamageEvents.PLAYER_KILLED.invoker().killed(player, player.getKillCredit(), source);
			}
		});
	}

	/** Deals a hit through the pipeline. Returns false if it did not land (invulnerable, blocked by game rules, dead). */
	public static boolean deal(LivingEntity victim, @Nullable Entity attacker, Hit hit) {
		if (!(victim.level() instanceof ServerLevel level) || !victim.isAlive() || hit.amount() <= 0) {
			return false;
		}
		Resolved resolved = resolveDirect(victim, attacker, hit);
		if (resolved.vanilla() <= 0) {
			return false;
		}
		if (hit.ignoresIFrames()) {
			victim.damageCooldownTime = 0;
		}
		Pending previous = pending;
		pending = new Pending(victim, resolved);
		boolean hurt;
		try {
			hurt = victim.hurtServer(level, sourceFor(victim, attacker), resolved.vanilla());
		} finally {
			pending = previous;
		}
		if (hurt && hit.knockback() > 0 && attacker != null) {
			knockback(victim, attacker.position(), hit.knockback());
		}
		return hurt;
	}

	/** Deals {@code hit} to every living entity within {@code radius} of {@code center} that {@code who} accepts; returns those hit. */
	public static List<LivingEntity> area(ServerLevel level, Vec3 center, double radius, @Nullable Entity attacker, Hit hit, Predicate<LivingEntity> who) {
		List<LivingEntity> victims = new ArrayList<>();
		AABB box = AABB.ofSize(center, radius * 2, radius * 2, radius * 2);
		double r2 = radius * radius;
		for (LivingEntity entity : level.getEntitiesOfClass(LivingEntity.class, box, e -> e != attacker && e.isAlive() && who.test(e))) {
			if (entity.getBoundingBox().distanceToSqr(center) <= r2 && deal(entity, attacker, hit)) {
				victims.add(entity);
			}
		}
		return victims;
	}

	public static void heal(LivingEntity entity, double hp) {
		if (hp <= 0 || !entity.isAlive() || !(entity.level() instanceof ServerLevel level)) {
			return;
		}
		double maxHp = Vitals.maxHp(entity);
		float before = entity.getHealth();
		entity.heal((float) CombatMath.toVanilla(hp, maxHp, entity.getMaxHealth()));
		double healed = CombatMath.toHp(entity.getHealth() - before, entity.getMaxHealth(), maxHp);
		if (healed >= 1) {
			DamageNumbers.show(level, numberPos(entity), healed, DamageNumbers.Style.HEAL);
		}
	}

	/** {@code 5 + DAMAGE}, where a vanilla weapon in hand counts as DAMAGE = (attack damage - 1) x 5. */
	public static double meleeBase(ServerPlayer player) {
		return CombatMath.BASE_HIT + PlayerStats.get(player, Stat.DAMAGE)
			+ CombatMath.vanillaWeaponDamage(player.getAttributeValue(Attributes.ATTACK_DAMAGE));
	}

	/** Adds a rule PvP must pass on top of the vanilla {@code pvp} game rule and teams (safe zones, settlements). */
	public static void restrictPvp(BiPredicate<ServerPlayer, ServerPlayer> rule) {
		PVP_RULES.add(rule);
	}

	public static boolean pvpAllowed(ServerPlayer attacker, ServerPlayer victim) {
		if (!attacker.canHarmPlayer(victim)) {
			return false;
		}
		for (BiPredicate<ServerPlayer, ServerPlayer> rule : PVP_RULES) {
			if (!rule.test(attacker, victim)) {
				return false;
			}
		}
		return true;
	}

	/** Each player's fraction of the damage this mob has taken; the values add up to 1. */
	public static Map<UUID, Double> shares(LivingEntity mob) {
		Map<UUID, Double> dealt = mob.getAttached(SHARES);
		return dealt == null ? new HashMap<>() : CombatMath.shares(dealt);
	}

	// Called from PlayerMixin around Player.attack.

	public static @Nullable Swing beginSwing(Player player, Entity target) {
		return beginSwing(player, target, false);
	}

	public static @Nullable Swing beginSwing(Player player, Entity target, boolean spearCharge) {
		Swing previous = swing;
		swing = new Swing(player, target, player.getAttackStrengthScale(0.5f), spearCharge);
		return previous;
	}

	public static void endSwing(@Nullable Swing previous) {
		swing = previous;
	}

	// Called from LivingEntityMixin inside LivingEntity.hurtServer.

	/** Rewrites a hit entering {@code hurtServer}; null leaves it entirely to vanilla. */
	public static @Nullable Resolved incoming(LivingEntity victim, DamageSource source, float vanilla) {
		if (!(victim.level() instanceof ServerLevel)) {
			return null;
		}
		Pending direct = pending;
		if (direct != null && direct.victim() == victim) {
			// Consumed on first sight so a nested hurtServer on the same entity is resolved on its own.
			pending = null;
			return direct.resolved();
		}
		if (source.is(DamageTypeTags.BYPASSES_INVULNERABILITY)) {
			return null;
		}
		Entity attacker = source.getEntity();
		if (attacker == null && isEnvironmental(source)) {
			return environmental(victim, source, vanilla);
		}
		if (attacker instanceof ServerPlayer player) {
			return fromPlayer(victim, player, source, vanilla);
		}
		double base = attacker instanceof LivingEntity mob
			? Mobs.attackDamage(mob, vanilla, source.is(DamageTypeTags.IS_EXPLOSION))
			: vanilla * CombatMath.HP_PER_VANILLA;
		Strike strike = new Strike(victim, attacker, Hit.Kind.MOB, false, base, 1).from(source);
		if (attacker instanceof LivingEntity mob) {
			strike.addDefensePierce(Mobs.defensePierce(mob, source));
		}
		return finish(strike, null, Reductions.NONE, false, 0);
	}

	/** True if vanilla armor should still reduce the hit being applied to {@code entity}. */
	public static boolean vanillaArmorApplies(LivingEntity entity) {
		return applying == null || applying.victim() != entity;
	}

	public static boolean vanillaMagicApplies(LivingEntity entity) {
		return applying == null || applying.victim() != entity || applying.reductions() == Reductions.MAGIC_ONLY;
	}

	public static @Nullable Applying beginApply(LivingEntity victim, @Nullable Resolved resolved) {
		Applying previous = applying;
		applying = resolved == null ? null : new Applying(victim, resolved.reductions());
		return previous;
	}

	public static void endApply(@Nullable Applying previous) {
		applying = previous;
	}

	/**
	 * What of {@code damage} gets through once this hit's block is applied. Called where vanilla is about to hurt the
	 * victim, so a blocked hit that was cancelled, shielded or swallowed by the invulnerability window never gets here.
	 */
	public static float throughBlock(@Nullable Resolved resolved, float damage) {
		if (resolved == null || resolved.absorbed() == null || damage <= 0) {
			return damage;
		}
		try {
			resolved.absorbed().run();
		} catch (RuntimeException e) {
			reportListener(e);
		}
		return (float) (damage * resolved.absorbLeft());
	}

	/** {@code vanillaDealt} is what vanilla passed to {@code actuallyHurt}: less than the hit inside the invulnerability window. */
	public static void applied(LivingEntity victim, Resolved resolved, float vanillaDealt) {
		if (vanillaDealt <= 0 || resolved.vanilla() <= 0 || !(victim.level() instanceof ServerLevel level)) {
			return;
		}
		for (Runnable action : resolved.landed()) {
			try {
				action.run();
			} catch (RuntimeException e) {
				reportListener(e);
			}
		}
		double amount = resolved.amount() * Math.min(1, vanillaDealt / resolved.vanilla());
		if (amount >= 0.5) {
			// Players have no number style of their own; FIRE is the red one.
			DamageNumbers.Style style = victim instanceof Player ? DamageNumbers.Style.HURT : resolved.style();
			DamageNumbers.show(level, numberPos(victim), amount, style);
		}
		if (resolved.attacker() instanceof ServerPlayer player && !(victim instanceof Player)) {
			victim.getAttachedOrCreate(SHARES, HashMap::new).merge(player.getUUID(), amount, Double::sum);
		}
		try {
			DamageEvents.AFTER_HIT.invoker().hit(victim, resolved.attacker(), amount, resolved.crit(), resolved.kind());
		} catch (RuntimeException e) {
			reportListener(e);
		}
		if (resolved.ferocityBase() > 0 && resolved.attacker() instanceof ServerPlayer player) {
			ferocity(player, victim, resolved.ferocityBase());
		}
	}

	private static Resolved fromPlayer(LivingEntity victim, ServerPlayer player, DamageSource source, float vanilla) {
		Entity direct = source.getDirectEntity();
		StatMap stats = PlayerStats.of(player);
		double roll = player.getRandom().nextDouble();
		if (direct == player) {
			Swing current = swing;
			boolean inSwing = current != null && current.player() == player;
			boolean spearCharge = source.is(DamageTypes.SPEAR) && (inSwing && current.spearCharge() || player.isUsingItem());
			// A stab only goes through once the spear is fully charged (its minimum attack charge is 1), so it always counts
			// as a full swing, whatever the cooldown reads by the time the hit lands. Kinetic charges ignore the cooldown too.
			boolean stab = source.is(DamageTypes.SPEAR) && inSwing;
			double scale = spearCharge || stab ? 1.0 : CombatMath.cooldownScale(inSwing ? current.strength() : player.getAttackStrengthScale(0.5f));
			boolean primary = !inSwing || isTarget(current.target(), victim);
			boolean crit = CombatMath.crit(stats.get(Stat.CRIT_CHANCE), roll);
			double base = meleeBase(player);
			if (spearCharge) {
				double baseAttr = Math.max(1.0, player.getAttributeValue(Attributes.ATTACK_DAMAGE));
				base += Math.max(0, vanilla - baseAttr) * CombatMath.HP_PER_VANILLA;
			}
			double factor = CombatMath.physicalFactor(stats.get(Stat.STRENGTH), crit, stats.get(Stat.CRIT_DAMAGE))
				* scale * (primary ? 1 : CombatMath.SWEEP_FRACTION);
			Strike strike = new Strike(victim, player, Hit.Kind.MELEE, crit, base, factor).from(source);
			return finish(strike, null, Reductions.NONE, false, primary && inSwing ? base * scale : 0);
		}
		Shots.Shot shot = Shots.of(direct);
		if (shot != null) {
			boolean crit = CombatMath.crit(shot.critChance(), roll);
			double base = CombatMath.rangedBase(shot.damage(), shot.draw(), vanilla);
			Strike strike = new Strike(victim, player, Hit.Kind.RANGED, crit, base, CombatMath.physicalFactor(shot.strength(), crit, shot.critDamage())).from(source);
			return finish(strike, null, Reductions.NONE, false, 0);
		}
		// Thorns, splash potions, fireworks, TNT the player lit: no stats of theirs apply.
		Hit.Kind kind = direct instanceof Projectile ? Hit.Kind.RANGED : Hit.Kind.ABILITY;
		return finish(new Strike(victim, player, kind, false, vanilla * CombatMath.HP_PER_VANILLA, 1).from(source), null, Reductions.NONE, false, 0);
	}

	private static boolean isTarget(Entity target, LivingEntity victim) {
		return target == victim || target instanceof EnderDragonPart part && part.parentMob == victim;
	}

	private static Resolved environmental(LivingEntity victim, DamageSource source, float vanilla) {
		// Mobs take it as plain HP so a boss does not melt in lava. Players do too for a fall, a crash and lava: a fixed amount that
		// defense never touches, so more health is what dulls it. Everything else costs a player the same share of the bar at any gear level.
		boolean flat = !(victim instanceof Player) || source.is(DamageTypeTags.IS_FALL) || source.is(DamageTypes.FLY_INTO_WALL) || source.is(DamageTypes.LAVA);
		double amount = flat
			? vanilla * CombatMath.HP_PER_VANILLA
			: CombatMath.environmental(vanilla, Vitals.maxHp(victim));
		DamageNumbers.Style style = source.is(DamageTypeTags.IS_FIRE) ? DamageNumbers.Style.FIRE
			: source.is(DamageTypeTags.IS_FREEZING) ? DamageNumbers.Style.FROST
			: source.is(DamageTypes.WITHER) ? DamageNumbers.Style.VOID
			: source.is(DamageTypes.MAGIC) ? DamageNumbers.Style.POISON
			: DamageNumbers.Style.NORMAL;
		return finish(new Strike(victim, null, Hit.Kind.ENVIRONMENT, false, amount, 1).from(source), style, Reductions.MAGIC_ONLY, false, 0);
	}

	private static Resolved resolveDirect(LivingEntity victim, @Nullable Entity attacker, Hit hit) {
		double factor = 1;
		boolean crit = false;
		if (attacker instanceof ServerPlayer player) {
			StatMap stats = PlayerStats.of(player);
			crit = hit.canCrit() && CombatMath.crit(stats.get(Stat.CRIT_CHANCE), player.getRandom().nextDouble());
			double critFactor = crit ? 1 + stats.get(Stat.CRIT_DAMAGE) / 100 : 1;
			if (hit.scales()) {
				factor = switch (hit.kind()) {
					case MELEE, RANGED -> CombatMath.physicalFactor(stats.get(Stat.STRENGTH), crit, stats.get(Stat.CRIT_DAMAGE));
					case ABILITY -> CombatMath.abilityFactor(stats.get(Stat.INTELLIGENCE), hit.scaling(), stats.get(Stat.ABILITY_DAMAGE)) * critFactor;
					default -> critFactor;
				};
			} else {
				factor = critFactor;
			}
		}
		return finish(new Strike(victim, attacker, hit.kind(), crit, hit.amount(), factor), hit.style(), Reductions.NONE, true, 0);
	}

	private static Resolved finish(Strike strike, DamageNumbers.@Nullable Style style, Reductions reductions, boolean direct, double ferocityBase) {
		try {
			DamageEvents.BEFORE_HIT.invoker().modify(strike);
		} catch (RuntimeException e) {
			reportListener(e);
		}
		LivingEntity victim = strike.victim();
		// A block is applied when the hit lands, so vanilla still decides on the full hit whether it would have.
		double amount = strike.unabsorbed();
		Hit.Kind kind = strike.kind();
		if (kind != Hit.Kind.TRUE && kind != Hit.Kind.ENVIRONMENT) {
			double effectiveDefense = defense(victim) * (1 - strike.defensePierce());
			amount = CombatMath.afterDefense(amount, effectiveDefense);
			MobEffectInstance resistance = victim.getEffect(MobEffects.RESISTANCE);
			amount = CombatMath.afterResistance(amount, resistance == null ? -1 : resistance.getAmplifier());
		}
		float vanilla = (float) CombatMath.toVanilla(amount, Vitals.maxHp(victim), victim.getMaxHealth());
		DamageNumbers.Style shown = style != null ? style : styleFor(kind, strike.crit());
		Runnable absorbed = vanilla > 0 ? strike.absorbedBy() : null;
		return new Resolved(strike.attacker(), kind, amount, vanilla, strike.crit(), shown, reductions, direct, ferocityBase, absorbed,
			absorbed == null ? 1 : strike.absorbLeft(), List.copyOf(strike.landed()));
	}

	private static double defense(LivingEntity victim) {
		return victim instanceof ServerPlayer player ? PlayerStats.get(player, Stat.DEFENSE) : Mobs.profile(victim).defense();
	}

	private static DamageNumbers.Style styleFor(Hit.Kind kind, boolean crit) {
		if (crit) {
			return DamageNumbers.Style.CRIT;
		}
		return switch (kind) {
			case ABILITY -> DamageNumbers.Style.ABILITY;
			case TRUE -> DamageNumbers.Style.TRUE;
			default -> DamageNumbers.Style.NORMAL;
		};
	}

	private static boolean isEnvironmental(DamageSource source) {
		if (source.is(DamageTypeTags.IS_FIRE) || source.is(DamageTypeTags.IS_FALL) || source.is(DamageTypeTags.IS_DROWNING)
			|| source.is(DamageTypeTags.IS_FREEZING) || source.is(DamageTypeTags.IS_LIGHTNING)) {
			return true;
		}
		Holder<DamageType> type = source.typeHolder();
		for (ResourceKey<DamageType> key : ENVIRONMENTAL) {
			if (type.is(key)) {
				return true;
			}
		}
		return false;
	}

	private static DamageSource sourceFor(LivingEntity victim, @Nullable Entity attacker) {
		DamageSources sources = victim.damageSources();
		if (attacker instanceof Player player) {
			return sources.playerAttack(player);
		}
		if (attacker instanceof LivingEntity mob) {
			return sources.mobAttack(mob);
		}
		return attacker != null ? sources.indirectMagic(attacker, attacker) : sources.generic();
	}

	/** Knockback away from {@code from}, shortened so it never slams the victim into a wall. */
	public static void knockback(LivingEntity victim, Vec3 from, double strength) {
		double dx = victim.getX() - from.x, dz = victim.getZ() - from.z;
		double length = Math.sqrt(dx * dx + dz * dz);
		if (length < 1e-4) {
			return;
		}
		dx /= length;
		dz /= length;
		double travel = strength * 2.5;
		while (travel > 0.4 && !victim.level().noCollision(victim, victim.getBoundingBox().move(dx * travel, 0.1, dz * travel))) {
			travel /= 2;
		}
		if (travel <= 0.4) {
			return;
		}
		victim.knockback(travel / 2.5, -dx, -dz, victim.damageSources().generic(), 0);
	}

	private static void ferocity(ServerPlayer player, LivingEntity victim, double base) {
		int strikes = CombatMath.ferocityStrikes(PlayerStats.get(player, Stat.FEROCITY), player.getRandom().nextDouble());
		for (int i = 1; i <= strikes; i++) {
			Tasks.later(i * FEROCITY_GAP_TICKS, () -> {
				if (!victim.isAlive() || !player.isAlive() || player.level() != victim.level() || player.distanceTo(victim) > FEROCITY_REACH) {
					return;
				}
				ServerLevel level = (ServerLevel) victim.level();
				Vec3 at = victim.position().add(0, victim.getBbHeight() * 0.6, 0);
				float yaw = player.getRandom().nextFloat() * 360;
				Slash.arc(level, at, yaw, 0, 1.4, 110, player.getMainHandItem(), new Slash.Options(4, 0xFF5555, true));
				deal(victim, player, Hit.melee(base).ignoringIFrames().knockback(0));
			});
		}
	}

	private static Vec3 numberPos(LivingEntity entity) {
		return entity.position().add(0, entity.getBbHeight() * 0.8, 0);
	}

	private static void reportListener(RuntimeException e) {
		// One broken listener must not take every hit in the game down with it; reported once so it cannot flood the log.
		if (!listenerFailed) {
			listenerFailed = true;
			CivilCraft.LOGGER.error("Damage listener failed", e);
		}
	}
}
