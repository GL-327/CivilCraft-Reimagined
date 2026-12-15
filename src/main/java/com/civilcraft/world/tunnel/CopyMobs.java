package com.civilcraft.world.tunnel;

import com.civilcraft.core.Ids;
import com.civilcraft.core.Tasks;
import com.civilcraft.mobs.Danger;
import com.civilcraft.mobs.Loot;
import com.civilcraft.mobs.MobProfile;
import com.civilcraft.mobs.MobTiers;
import com.civilcraft.mobs.Mobs;
import com.civilcraft.mobs.SpawnLevel;
import com.civilcraft.stats.damage.DamageEvents;
import com.civilcraft.world.capitol.Capitol;
import java.util.ArrayList;
import java.util.EnumSet;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerEntityEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.RandomSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.monster.illager.AbstractIllager;
import net.minecraft.world.entity.monster.skeleton.AbstractSkeleton;
import net.minecraft.world.entity.monster.zombie.Zombie;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.levelgen.Heightmap;
import org.jspecify.annotations.Nullable;

/**
 * Wild mobs in the copies. Their level and tier come from the copy's depth instead of the danger rings, and they come
 * through stranger the deeper they are: wrong sizes, wrong heads, a rider that does not belong, a body that skips frames.
 */
public final class CopyMobs {
	private static final String ODD_TAG = "cc_odd";
	private static final String STUTTER_TAG = "cc_odd_stutter";
	private static final String BLINK_TAG = "cc_odd_blink";
	private static final String ECHO_TAG = "cc_odd_echo";
	private static final String ECHOED_TAG = "cc_echoed";
	// Marks for the traits a trophy needs. Stutter and blink already have theirs.
	private static final String SIZE_TAG = "cc_odd_size";
	private static final String HEAD_TAG = "cc_odd_head";
	private static final String RIDER_TAG = "cc_odd_rider";
	private static final double CLIMB = 0.45;
	/** How far below and above the depth's own level the players near a spawn can move it. */
	private static final int BELOW = 4;
	private static final int ABOVE = 12;
	private static final int RESTLESS_PERIOD = 10;
	private static final double AWAKE_RANGE = 32;
	private static final List<Item> HEADS = List.of(Items.CARVED_PUMPKIN, Items.OAK_LEAVES, Items.SPONGE, Items.DIRT, Items.GLASS,
		Items.SKELETON_SKULL, Items.CREEPER_HEAD, Items.ZOMBIE_HEAD, Items.HAY_BLOCK, Items.CHEST, Items.BELL);
	private static final List<Item> HELD = List.of(Items.COD, Items.POPPY, Items.BOOK, Items.CLOCK, Items.COMPASS, Items.LANTERN, Items.BUCKET,
		Items.BREAD, Items.FEATHER, Items.STICK, Items.TORCH, Items.SPYGLASS);
	private static final List<EntityType<?>> RIDERS = List.of(EntityTypes.CHICKEN, EntityTypes.RABBIT, EntityTypes.SILVERFISH, EntityTypes.FROG, EntityTypes.BAT);
	private static final Set<Mob> RESTLESS = new HashSet<>();

	/** Ordinary monsters that turn up where they do not belong, from the shallowest copy they appear in. */
	private record Kind(EntityType<? extends Monster> type, int from, int weight) {
	}

	private static final List<Kind> KINDS = List.of(
		new Kind(EntityTypes.ZOMBIE, 1, 10), new Kind(EntityTypes.SKELETON, 1, 8), new Kind(EntityTypes.SPIDER, 1, 7),
		new Kind(EntityTypes.CREEPER, 1, 5), new Kind(EntityTypes.HUSK, 15, 5), new Kind(EntityTypes.STRAY, 20, 5),
		new Kind(EntityTypes.CAVE_SPIDER, 25, 4), new Kind(EntityTypes.WITCH, 30, 3), new Kind(EntityTypes.ENDERMAN, 35, 3),
		new Kind(EntityTypes.BOGGED, 45, 4), new Kind(EntityTypes.PILLAGER, 55, 3), new Kind(EntityTypes.VINDICATOR, 70, 2));

	private CopyMobs() {
	}

	/** One of the monsters that can stray into a copy of this depth. */
	public static EntityType<? extends Monster> pick(int copy, RandomSource random) {
		List<Kind> here = KINDS.stream().filter(kind -> copy >= kind.from).toList();
		int roll = random.nextInt(here.stream().mapToInt(Kind::weight).sum());
		for (Kind kind : here) {
			if ((roll -= kind.weight) < 0) {
				return kind.type;
			}
		}
		return EntityTypes.ZOMBIE;
	}

	static void init() {
		Mobs.onWildRolled(CopyMobs::rolled);
		ServerEntityEvents.ENTITY_LOAD.register(CopyMobs::loaded);
		ServerEntityEvents.ENTITY_UNLOAD.register((entity, level) -> {
			if (entity instanceof Mob mob) {
				RESTLESS.remove(mob);
			}
		});
		ServerLivingEntityEvents.AFTER_DEATH.register((entity, source) -> died(entity));
		DamageEvents.MOB_KILLED.register((killer, mob, profile, shares) -> trophies(killer, mob, profile));
		// Loot.of lists the ids so the start-up check reports a trophy nothing provides.
		Loot.of(CopyDrops.ALL.stream().map(band -> Loot.rare(band.item(), band.deep())).toArray(Loot.Drop[]::new));
		ServerLifecycleEvents.SERVER_STARTED.register(server -> Tasks.every(RESTLESS_PERIOD, CopyMobs::tick));
		ServerLifecycleEvents.SERVER_STOPPED.register(server -> RESTLESS.clear());
	}

	private static double distance(Entity entity) {
		BlockPos centre = Capitol.center();
		return Math.hypot(entity.getX() - centre.getX(), entity.getZ() - centre.getZ());
	}

	/** Runs after the danger rings gave the mob a profile; in a copy the depth decides instead. */
	private static void rolled(Mob mob, ServerLevel level) {
		int copy = Tunnel.copyNumber(level);
		MobProfile old = Mobs.storedProfile(mob);
		if (copy == 0 || Depth.heaven(copy) || old == null) {
			return;
		}
		double distance = distance(mob);
		double wear = Depth.wear(copy, distance);
		RandomSource random = mob.getRandom();
		double place = Depth.mobLevel(copy) + 6 * Math.min(1, distance / 8_000);
		int lowest = Math.max(1, (int) Math.round(place) - BELOW), highest = Math.min(250, (int) Math.round(place) + ABOVE);
		int mobLevel = SpawnLevel.pick(place, lowest, highest, Mobs.playerTarget(level, mob.position()), random);
		EntitySpawnReason reason = mob.spawnReason();
		int cap = reason == EntitySpawnReason.SPAWNER || reason == EntitySpawnReason.TRIAL_SPAWNER || reason == EntitySpawnReason.EVENT ? 1 : MobTiers.MAX;
		int tier = 0;
		if (random.nextDouble() < Depth.tierChance(wear) + Danger.tierBonus()) {
			int ceiling = Math.min(cap, Depth.maxTier(wear, MobTiers.MAX));
			tier = 1;
			while (tier < ceiling && random.nextDouble() < CLIMB) {
				tier++;
			}
		}
		double vanilla = old.maxHp() / (5 * MobTiers.levelScale(old.level()) * MobTiers.tier(old.tier()).hp());
		Mobs.apply(mob, new MobProfile(null, old.family(), mobLevel, tier, MobTiers.maxHp(vanilla, mobLevel, tier), 0, 0), null);
		miscopy(mob, wear);
	}

	private static void loaded(Entity entity, ServerLevel level) {
		if (!(entity instanceof Mob mob)) {
			return;
		}
		Set<String> tags = mob.entityTags();
		if (tags.contains(STUTTER_TAG) || tags.contains(BLINK_TAG)) {
			// A mob saved mid-stutter must not stay frozen.
			mob.setNoAi(false);
			RESTLESS.add(mob);
			return;
		}
		int copy = Tunnel.copyNumber(level);
		EntitySpawnReason reason = mob.spawnReason();
		if (copy > 0 && !Depth.heaven(copy) && mob instanceof Animal && !mob.isLoadedFromDisk() && !tags.contains(ODD_TAG)
			&& (reason == EntitySpawnReason.NATURAL || reason == EntitySpawnReason.CHUNK_GENERATION)) {
			miscopy(mob, Depth.wear(copy, distance(mob)));
		}
	}

	private static void miscopy(Mob mob, double wear) {
		if (!mob.addTag(ODD_TAG)) {
			return;
		}
		long hash = Depth.mix(mob.getUUID().getMostSignificantBits() ^ Depth.mix(mob.getUUID().getLeastSignificantBits()));
		int traits = Depth.traits(hash, wear);
		RandomSource random = mob.getRandom();
		double unit = Depth.unit(Depth.mix(hash + 99));
		if (has(traits, Depth.Trait.SIZE)) {
			double spread = Depth.sizeSpread(wear);
			base(mob, Attributes.SCALE, Math.max(0.2, 1 + spread * (unit * 2 - 1)));
			mob.addTag(SIZE_TAG);
		}
		if (has(traits, Depth.Trait.HELD) && mob.getItemBySlot(EquipmentSlot.OFFHAND).isEmpty()) {
			// Something from the original world got copied into its hand along with it.
			mob.setItemSlot(EquipmentSlot.OFFHAND, new ItemStack(HELD.get(random.nextInt(HELD.size()))));
			mob.setDropChance(EquipmentSlot.OFFHAND, 0);
		}
		if (has(traits, Depth.Trait.BABY)) {
			// Copied small. It still hits as hard as its level says.
			mob.setBaby(true);
		}
		if (has(traits, Depth.Trait.SILENT)) {
			mob.setSilent(true);
		}
		if (has(traits, Depth.Trait.PACE)) {
			AttributeInstance speed = mob.getAttribute(Attributes.MOVEMENT_SPEED);
			if (speed != null) {
				speed.addOrReplacePermanentModifier(new AttributeModifier(Ids.of("copy_pace"), unit < 0.5 ? -0.35 : 0.3 + 0.4 * wear, AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL));
			}
		}
		if (has(traits, Depth.Trait.HEAD) && wearsHeads(mob)) {
			mob.setItemSlot(EquipmentSlot.HEAD, new ItemStack(HEADS.get(random.nextInt(HEADS.size()))));
			mob.setDropChance(EquipmentSlot.HEAD, 0);
			mob.addTag(HEAD_TAG);
		}
		if (has(traits, Depth.Trait.SPRING)) {
			base(mob, Attributes.JUMP_STRENGTH, 0.42 * (1.6 + wear));
			base(mob, Attributes.STEP_HEIGHT, 1.5 + wear);
			base(mob, Attributes.SAFE_FALL_DISTANCE, 12);
		}
		if (has(traits, Depth.Trait.FLOAT)) {
			base(mob, Attributes.GRAVITY, 0.08 * (0.25 + 0.35 * unit));
			base(mob, Attributes.SAFE_FALL_DISTANCE, 64);
		}
		if (has(traits, Depth.Trait.STUTTER)) {
			mob.addTag(STUTTER_TAG);
			RESTLESS.add(mob);
		}
		if (has(traits, Depth.Trait.RIDER) && mob.getPassengers().isEmpty() && mob.level() instanceof ServerLevel level) {
			Entity rider = RIDERS.get(random.nextInt(RIDERS.size())).create(level, EntitySpawnReason.JOCKEY);
			if (rider != null) {
				rider.snapTo(mob.getX(), mob.getY(), mob.getZ(), mob.getYRot(), 0);
				rider.addTag(ODD_TAG);
				if (level.addFreshEntity(rider)) {
					rider.startRiding(mob, true, false);
					mob.addTag(RIDER_TAG);
				}
			}
		}
		if (has(traits, Depth.Trait.BLINK)) {
			mob.addTag(BLINK_TAG);
			RESTLESS.add(mob);
		}
		if (has(traits, Depth.Trait.ECHO) && !mob.entityTags().contains(ECHOED_TAG)) {
			mob.addTag(ECHO_TAG);
		}
		if (has(traits, Depth.Trait.HOLLOW) && wearsHeads(mob)) {
			// Only the outline came through: the body is missing and what it wears floats where it should be.
			if (mob.getItemBySlot(EquipmentSlot.HEAD).isEmpty()) {
				mob.setItemSlot(EquipmentSlot.HEAD, new ItemStack(Items.LEATHER_HELMET));
				mob.setDropChance(EquipmentSlot.HEAD, 0);
			}
			mob.addEffect(new MobEffectInstance(MobEffects.INVISIBILITY, MobEffectInstance.INFINITE_DURATION, 0, false, false));
		}
		if (has(traits, Depth.Trait.BURNING)) {
			mob.addEffect(new MobEffectInstance(MobEffects.FIRE_RESISTANCE, MobEffectInstance.INFINITE_DURATION, 0, false, false));
			mob.setRemainingFireTicks(Integer.MAX_VALUE / 2);
		}
	}

	private static boolean has(int traits, Depth.Trait trait) {
		return (traits & 1 << trait.ordinal()) != 0;
	}

	private static boolean wearsHeads(Mob mob) {
		return mob instanceof Zombie || mob instanceof AbstractSkeleton || mob instanceof AbstractIllager;
	}

	private static void base(LivingEntity mob, net.minecraft.core.Holder<net.minecraft.world.entity.ai.attributes.Attribute> attribute, double value) {
		AttributeInstance instance = mob.getAttribute(attribute);
		if (instance != null) {
			instance.setBaseValue(value);
		}
	}

	/** Trophies cut from the odd ones. Only in a copy, only from wild mobs and only when a player gets the kill. */
	private static void trophies(@Nullable ServerPlayer killer, LivingEntity entity, MobProfile profile) {
		if (killer == null || profile.typeId() != null || !(entity.level() instanceof ServerLevel level)) {
			return;
		}
		int copy = Tunnel.copyNumber(level);
		if (copy == 0) {
			return;
		}
		Set<String> tags = entity.entityTags();
		Set<CopyDrops.Need> has = EnumSet.noneOf(CopyDrops.Need.class);
		addIf(has, tags, SIZE_TAG, CopyDrops.Need.WRONG_SIZE);
		addIf(has, tags, STUTTER_TAG, CopyDrops.Need.FROZEN_FRAME);
		addIf(has, tags, RIDER_TAG, CopyDrops.Need.FOREIGN_RIDER);
		addIf(has, tags, BLINK_TAG, CopyDrops.Need.SHORT_BLINK);
		addIf(has, tags, HEAD_TAG, CopyDrops.Need.BLOCK_HEAD);
		if (profile.tier() >= 1) {
			has.add(CopyDrops.Need.TIERED);
		}
		List<Loot.Drop> drops = new ArrayList<>();
		for (CopyDrops.Band band : CopyDrops.ALL) {
			double chance = CopyDrops.chance(band, copy, has);
			if (chance > 0) {
				drops.add(band.announced() ? Loot.rare(band.item(), chance) : Loot.scaled(band.item(), 1, 1, chance));
			}
		}
		if (!drops.isEmpty()) {
			Loot.of(drops.toArray(Loot.Drop[]::new)).dropAt(level, entity.position(), killer, Loot.killMagicFind(killer, entity));
		}
	}

	private static void addIf(Set<CopyDrops.Need> has, Set<String> tags, String tag, CopyDrops.Need need) {
		if (tags.contains(tag)) {
			has.add(need);
		}
	}

	/** A copy of a copy: what dies comes back once, smaller and a little weaker. */
	private static void died(LivingEntity entity) {
		if (!(entity instanceof Mob mob) || !mob.entityTags().contains(ECHO_TAG) || !(mob.level() instanceof ServerLevel level)) {
			return;
		}
		MobProfile profile = Mobs.storedProfile(mob);
		Entity made = mob.getType().create(level, EntitySpawnReason.EVENT);
		if (!(made instanceof Mob echo) || profile == null) {
			return;
		}
		echo.snapTo(mob.getX(), mob.getY(), mob.getZ(), mob.getYRot(), 0);
		echo.addTag(ECHOED_TAG);
		echo.addTag(ODD_TAG);
		AttributeInstance scale = mob.getAttribute(Attributes.SCALE);
		base(echo, Attributes.SCALE, (scale == null ? 1 : scale.getBaseValue()) * 0.7);
		Mobs.apply(echo, new MobProfile(null, profile.family(), Math.max(1, profile.level() - 3), 0, profile.maxHp() * 0.4, 0, 0), null);
		level.addFreshEntity(echo);
		level.sendParticles(ParticleTypes.REVERSE_PORTAL, mob.getX(), mob.getY() + 0.5, mob.getZ(), 30, 0.4, 0.6, 0.4, 0.02);
	}

	private static void tick() {
		if (RESTLESS.isEmpty()) {
			return;
		}
		for (Mob mob : new ArrayList<>(RESTLESS)) {
			if (!mob.isAlive() || !(mob.level() instanceof ServerLevel level) || level.getNearestPlayer(mob, AWAKE_RANGE) == null) {
				continue;
			}
			Set<String> tags = mob.entityTags();
			if (tags.contains(STUTTER_TAG)) {
				// The copy drops frames: one beat in twelve the body just stops where it is.
				int beat = (mob.tickCount + (mob.getId() & 0xff)) / RESTLESS_PERIOD % 12;
				mob.setNoAi(beat == 0);
			}
			if (tags.contains(BLINK_TAG) && mob.getRandom().nextFloat() < 0.04f) {
				blink(level, mob);
			}
		}
	}

	private static void blink(ServerLevel level, Mob mob) {
		RandomSource random = mob.getRandom();
		int x = (int) Math.floor(mob.getX()) + random.nextInt(13) - 6;
		int z = (int) Math.floor(mob.getZ()) + random.nextInt(13) - 6;
		int y = level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x, z);
		if (Math.abs(y - mob.getY()) > 6) {
			return;
		}
		level.sendParticles(ParticleTypes.PORTAL, mob.getX(), mob.getY() + 1, mob.getZ(), 16, 0.3, 0.6, 0.3, 0.1);
		mob.teleportTo(x + 0.5, y, z + 0.5);
	}
}
