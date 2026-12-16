package com.civilcraft.items.pet;

import com.civilcraft.core.Ids;
import com.civilcraft.core.Tasks;
import com.civilcraft.economy.Coins;
import com.civilcraft.economy.Reason;
import com.civilcraft.gather.Gathering;
import com.civilcraft.items.ability.slayer.PlayerState;
import com.civilcraft.items.enchant.Targets;
import com.civilcraft.items.pet.Pets.Active;
import com.civilcraft.mobs.Danger;
import com.civilcraft.mobs.Loot;
import com.civilcraft.mobs.MobTiers;
import com.civilcraft.mobs.Mobs;
import com.civilcraft.skills.Skill;
import com.civilcraft.stats.Mana;
import com.civilcraft.stats.PlayerStats;
import com.civilcraft.stats.Stat;
import com.civilcraft.stats.StatMap;
import com.civilcraft.stats.damage.DamageEvents;
import com.civilcraft.stats.damage.Hit;
import com.civilcraft.stats.damage.Strike;
import com.civilcraft.vfx.Sfx;
import java.util.HashSet;
import java.util.Set;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.BoneMealItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.BonemealableBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

/**
 * What the active pet does at levels 25, 50 and 100. Combat and gathering perks are listeners; the ones that belong to systems
 * not built yet (glimmers, Fell, caravans, sea creatures) are the named queries below, which those systems call.
 */
public final class PetPerks {
	private static final Identifier STONE_SKIN = Ids.of("pet_stone_skin");
	private static final int PACK_BITE_EVERY = 10;
	private static final int BUSY_WINGS_EVERY = 500;
	private static final long SHOULDER_GUARD_COOLDOWN = 10 * 20;
	private static final int SNOUT_RANGE = 6;
	private static final int SCENT_RANGE = 16;

	/** The pup's hit counter. */
	private static final PlayerState<int[]> HITS = PlayerState.of(() -> new int[1]);
	/** Mobs the mantis has already struck once. */
	private static final PlayerState<Set<UUID>> STRUCK = PlayerState.of(HashSet::new);
	/** The golem's next free projectile absorb. */
	private static final PlayerState<long[]> GUARD = PlayerState.of(() -> new long[1]);
	/** Whether it was day at the last look, for the bee's daytime fortune. */
	private static final PlayerState<boolean[]> DAY = PlayerState.of(() -> new boolean[1]);
	private static final Set<UUID> SCENTED = new HashSet<>();

	private PetPerks() {
	}

	static void init() {
		DamageEvents.BEFORE_HIT.register(PetPerks::strike);
		DamageEvents.MOB_KILLED.register((killer, mob, profile, shares) -> {
			if (killer != null && profile.tier() > 0 && Pets.has(killer, "pet_omen_raven", 50)) {
				long bonus = Math.round(MobTiers.coins(profile.level(), profile.tier()) * 0.05);
				if (bonus > 0) {
					Coins.give(killer.getUUID(), bonus, Reason.MOB_KILL, "Carrion");
				}
			}
			if (killer != null && profile.tier() > 0) {
				double percent = PetBoons.against(Pets.active(killer), Boon.Kind.COINS_VS, profile.family(), profile.typeId());
				long bonus = Math.round(MobTiers.coins(profile.level(), profile.tier()) * percent / 100);
				if (bonus > 0) {
					Coins.give(killer.getUUID(), bonus, Reason.MOB_KILL, "Pet");
				}
			}
		});
		Loot.addKillMagicFind((killer, mob) -> PetBoons.against(Pets.active(killer), Boon.Kind.FIND_VS, mob));
		Gathering.HARVEST.register(PetPerks::harvest);
	}

	/** Stats the active pet adds beyond its table. */
	static void stats(ServerPlayer player, Active active, StatMap out) {
		if (active.pet().id().equals("pet_bramble_mantis") && active.level() >= 50) {
			out.add(Stat.ATTACK_SPEED, 10);
		}
		if (active.pet().id().equals("pet_hivekeeper_bee") && active.level() >= 100 && player.level().isBrightOutside()) {
			out.add(Stat.FARMING_FORTUNE, 15);
		}
	}

	/** Extra percent of the XP in {@code skill} that the active pet's perk adds on top of what the player earns. */
	static double xpBonusPercent(Active active, Skill skill) {
		int level = active.level();
		return PetBoons.skillXp(active, skill) + switch (active.pet().id()) {
			case "pet_burrow_mole" -> skill == Skill.MINING && level >= 100 ? 8 : 0;
			case "pet_hivekeeper_bee" -> skill == Skill.FARMING && level >= 25 ? 5 : 0;
			case "pet_barkwise_owl" -> skill == Skill.FORAGING && level >= 100 ? 8 : 0;
			case "pet_rivertail_otter" -> skill == Skill.FISHING && level >= 100 ? 8 : 0;
			default -> 0;
		};
	}

	/** What an ability's mana cost is multiplied by: the Lantern Wisp's Spark takes 5% off. */
	public static double manaCostFactor(ServerPlayer player) {
		return Pets.has(player, "pet_lantern_wisp", 50) ? 0.95 : 1;
	}

	/** What every new cooldown of an item ability is multiplied by: the time pets make them shorter. */
	public static double cooldownFactor(ServerPlayer player) {
		return PetBoons.cooldownFactor(Pets.active(player));
	}

	/** Extra seconds Glimmers and Sonar pulses last with the Burrow Mole's Soft Paws; the mining pulse system adds this. */
	public static int glimmerExtraSeconds(ServerPlayer player) {
		return Pets.has(player, "pet_burrow_mole", 50) ? 2 : 0;
	}

	/** Extra logs the Fell ability breaks with the Barkwise Owl's Talon Strip; the Fell ability adds this. */
	public static int fellExtraLogs(ServerPlayer player) {
		return Pets.has(player, "pet_barkwise_owl", 50) ? 4 : 0;
	}

	/** Ticks earlier the bite warning comes with Keen Whiskers; the fishing system subtracts this from its warning delay. */
	public static int biteWarningLeadTicks(ServerPlayer player) {
		return Pets.has(player, "pet_rivertail_otter", 25) ? 10 : 0;
	}

	/** Percent more damage to sea creatures with Playful; the sea creature fights add this to the strike. */
	public static double seaCreatureDamagePercent(ServerPlayer player) {
		return Pets.has(player, "pet_rivertail_otter", 50) ? 5 : 0;
	}

	/** Percent more damage to lava creatures with Basking. */
	public static double lavaCreatureDamagePercent(ServerPlayer player) {
		return Pets.has(player, "pet_ember_newt", 50) ? 10 : 0;
	}

	/** The Ember Newt's Sea Creature Chance, which counts only when lava fishing. */
	public static int lavaSeaCreatureChance(ServerPlayer player) {
		Active active = Pets.active(player);
		if (active == null || !active.pet().id().equals("pet_ember_newt")) {
			return 0;
		}
		return active.pet().stats()[0].at(active.level());
	}

	/** Percent more rare drop chance from bosses with Ill Omen; the boss loot rolls multiply their rare chances by this. */
	public static double bossRareChancePercent(ServerPlayer player) {
		return Pets.has(player, "pet_omen_raven", 100) ? 5 : 0;
	}

	/** Call when a rare drop lands for a player: the Omen Raven's Glint Eye caws. */
	public static void onRareDrop(ServerPlayer player) {
		if (Pets.has(player, "pet_omen_raven", 25) && player.level() instanceof ServerLevel level) {
			Sfx.play(level, player.position(), SoundEvents.PARROT_IMITATE_RAVAGER, 0.6f, 1.5f);
			Pets.ping(player);
		}
	}

	/** Percent less ambush damage the owner's caravan carts take with Steady. */
	public static double caravanAmbushReductionPercent(ServerPlayer player) {
		return Pets.has(player, "pet_caravan_tortoise", 25) ? 10 : 0;
	}

	/** Trade Goods capacity added per cart with Packbeast. */
	public static int caravanCartCapacityBonus(ServerPlayer player) {
		return Pets.has(player, "pet_caravan_tortoise", 50) ? 1 : 0;
	}

	/** Percent more caravan payout with Old Roads. */
	public static double caravanPayoutPercent(ServerPlayer player) {
		return Pets.has(player, "pet_caravan_tortoise", 100) ? 5 : 0;
	}

	/** Call when a caravan the player escorts delivers Trade Goods: the Caravan Tortoise earns 10 XP for each. */
	public static void onTradeGoodsDelivered(ServerPlayer player, int goods) {
		if (Pets.has(player, "pet_caravan_tortoise", 1)) {
			Pets.addXp(player, (double) PetMath.XP_PER_TRADE_GOOD * goods);
		}
	}

	private static void strike(Strike strike) {
		ServerPlayer player = strike.player();
		if (player != null) {
			Active active = Pets.active(player);
			if (active != null && (strike.kind() == Hit.Kind.MELEE || strike.kind() == Hit.Kind.RANGED)) {
				attack(strike, player, active);
			}
		}
		if (strike.victim() instanceof ServerPlayer wearer) {
			Active active = Pets.active(wearer);
			if (active != null) {
				defend(strike, wearer, active);
			}
		}
	}

	private static void attack(Strike strike, ServerPlayer player, Active active) {
		int level = active.level();
		LivingEntity victim = strike.victim();
		double more = PetBoons.against(active, Boon.Kind.DAMAGE_VS, victim);
		if (more > 0) {
			strike.addPercent(more);
		}
		switch (active.pet().id()) {
			case "pet_ashen_pup" -> {
				if (strike.kind() == Hit.Kind.MELEE) {
					if (level >= 50 && ++HITS.get(player)[0] % PACK_BITE_EVERY == 0) {
						strike.addPercent(30);
						Pets.ping(player);
					}
					if (level >= 100) {
						strike.addPercent(5);
					}
				}
			}
			case "pet_bramble_mantis" -> {
				if (level >= 25 && !(victim instanceof ServerPlayer)) {
					Set<UUID> struck = STRUCK.get(player);
					if (struck.size() > 64) {
						struck.clear();
					}
					if (struck.add(victim.getUUID())) {
						strike.addPercent(10);
						Pets.ping(player);
					}
				}
				if (level >= 100 && strike.crit() && behind(player, victim)) {
					strike.addPercent(10);
				}
			}
			case "pet_cinder_drakeling" -> {
				if (level >= 50 && victim.isOnFire()) {
					strike.addPercent(10);
				}
				if (level >= 100 && Targets.boss(victim)) {
					strike.addPercent(5);
				}
			}
			default -> {
			}
		}
	}

	/** Whether the attacker stands in the half of the world the victim is turned away from. */
	static boolean behind(LivingEntity attacker, LivingEntity victim) {
		Vec3 toAttacker = attacker.position().subtract(victim.position()).multiply(1, 0, 1);
		return toAttacker.lengthSqr() > 0 && victim.getLookAngle().multiply(1, 0, 1).dot(toAttacker.normalize()) < -0.3;
	}

	private static void defend(Strike strike, ServerPlayer wearer, Active active) {
		DamageSource source = strike.source();
		int level = active.level();
		String id = active.pet().id();
		if (strike.attacker() instanceof LivingEntity mob && !(mob instanceof ServerPlayer)) {
			double less = PetBoons.against(active, Boon.Kind.DEFENSE_VS, mob);
			if (less > 0) {
				strike.multiply(1 - less / 100);
			}
		}
		if (source != null && source.is(DamageTypes.ON_FIRE) && level >= 25 && (id.equals("pet_ember_newt") || id.equals("pet_cinder_drakeling"))) {
			strike.multiply(0);
		}
		if (source != null && source.is(DamageTypes.LAVA) && level >= 100 && id.equals("pet_ember_newt")) {
			strike.multiply(0.8);
		}
		if (id.equals("pet_pebble_golem")) {
			if (level >= 50 && source != null && source.is(DamageTypeTags.IS_PROJECTILE) && GUARD.get(wearer)[0] <= Tasks.tick()) {
				GUARD.get(wearer)[0] = Tasks.tick() + SHOULDER_GUARD_COOLDOWN;
				strike.multiply(0);
				Pets.ping(wearer);
			}
			if (level >= 100) {
				strike.multiply(0.95);
			}
		}
	}

	private static void harvest(Gathering.Harvest harvest) {
		ServerPlayer player = harvest.player();
		if (!(player.level() instanceof ServerLevel level)) {
			return;
		}
		Active active = Pets.active(player);
		if (active != null) {
			switch (active.pet().id()) {
				case "pet_hivekeeper_bee" -> busyWings(player, level, harvest, active);
				case "pet_barkwise_owl" -> {
					if (active.level() >= 25 && harvest.kind() == Gathering.Kind.FORAGING) {
						player.addEffect(new MobEffectInstance(MobEffects.NIGHT_VISION, 20 * 20, 0, true, false));
					}
				}
				default -> {
				}
			}
		}
	}

	/** Every 500th crop, a bone meal pulse over the 3x3 around the broken one. */
	private static void busyWings(ServerPlayer player, ServerLevel level, Gathering.Harvest harvest, Active active) {
		if (active.level() < 50 || harvest.kind() != Gathering.Kind.FARMING) {
			return;
		}
		Pets.Data data = Pets.data(player);
		data.crops++;
		if (data.crops % BUSY_WINGS_EVERY != 0) {
			return;
		}
		ItemStack meal = new ItemStack(Items.BONE_MEAL);
		for (int dx = -1; dx <= 1; dx++) {
			for (int dz = -1; dz <= 1; dz++) {
				BlockPos pos = harvest.pos().offset(dx, 0, dz);
				if (level.getBlockState(pos).getBlock() instanceof BonemealableBlock) {
					BoneMealItem.growCrop(meal, level, pos);
				}
			}
		}
		Pets.ping(player);
	}

	private static boolean isOre(BlockState state) {
		String path = BuiltInRegistries.BLOCK.getKey(state.getBlock()).getPath();
		return path.endsWith("_ore") || path.equals("ancient_debris");
	}

	/** Once a second for a player, whether or not a pet is out: the effects that need upkeep. */
	static void maintain(ServerPlayer player, Active active) {
		boolean golem = active != null && active.pet().id().equals("pet_pebble_golem") && active.level() >= 25;
		AttributeInstance resistance = player.getAttribute(Attributes.KNOCKBACK_RESISTANCE);
		if (resistance != null && golem != resistance.hasModifier(STONE_SKIN)) {
			if (golem) {
				resistance.addOrUpdateTransientModifier(new AttributeModifier(STONE_SKIN, 0.05, AttributeModifier.Operation.ADD_VALUE));
			} else {
				resistance.removeModifier(STONE_SKIN);
			}
		}
		if (active == null || !(player.level() instanceof ServerLevel level)) {
			return;
		}
		String id = active.pet().id();
		int pet = active.level();
		if (active.pet().boons().length > 0) {
			PetBoons.loseTrack(player, level, active);
		}
		if (id.equals("pet_lantern_wisp") && pet >= 100 && Mana.current(player) < Mana.max(player)) {
			// Mana regenerates 2% of the maximum per second; the perk adds a tenth of that.
			Mana.restore(player, Mana.max(player) * 0.02 * 0.10);
		}
		if (id.equals("pet_burrow_mole") && pet >= 25) {
			snout(player, level);
		}
		if (id.equals("pet_ashen_pup") && pet >= 25) {
			scent(player, level);
		}
		if (id.equals("pet_hivekeeper_bee") && pet >= 100) {
			boolean[] day = DAY.get(player);
			if (day[0] != level.isBrightOutside()) {
				day[0] = level.isBrightOutside();
				PlayerStats.invalidate(player);
			}
		}
	}

	/** A trail of sparks from the mole toward the nearest ore within 6 blocks. */
	private static void snout(ServerPlayer player, ServerLevel level) {
		BlockPos centre = player.blockPosition();
		BlockPos best = null;
		double bestDistance = Double.MAX_VALUE;
		for (BlockPos pos : BlockPos.betweenClosed(centre.offset(-SNOUT_RANGE, -SNOUT_RANGE, -SNOUT_RANGE), centre.offset(SNOUT_RANGE, SNOUT_RANGE, SNOUT_RANGE))) {
			if (level.hasChunk(pos.getX() >> 4, pos.getZ() >> 4) && pos.distSqr(centre) < bestDistance && isOre(level.getBlockState(pos))) {
				best = pos.immutable();
				bestDistance = pos.distSqr(centre);
			}
		}
		if (best != null) {
			Vec3 from = player.position().add(0, 1.8, 0);
			Vec3 to = Vec3.atCenterOf(best);
			Vec3 toward = to.subtract(from);
			Sfx.line(level, from, from.add(toward.normalize().scale(Math.min(2.5, toward.length()))), ParticleTypes.END_ROD, 0.5);
		}
	}

	/** Tiered mobs within 16 blocks glow for 5 seconds the first time the pup sniffs them out. */
	private static void scent(ServerPlayer player, ServerLevel level) {
		if (SCENTED.size() > 256) {
			SCENTED.clear();
		}
		for (LivingEntity mob : level.getEntitiesOfClass(LivingEntity.class, player.getBoundingBox().inflate(SCENT_RANGE),
			e -> Mobs.isTyped(e) && Mobs.profile(e).tier() > 0 && e.distanceTo(player) <= SCENT_RANGE)) {
			if (SCENTED.add(mob.getUUID())) {
				mob.addEffect(new MobEffectInstance(MobEffects.GLOWING, 100, 0, false, false));
			}
		}
	}
}
