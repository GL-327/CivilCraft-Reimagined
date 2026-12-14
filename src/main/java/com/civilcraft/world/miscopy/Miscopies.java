package com.civilcraft.world.miscopy;

import com.civilcraft.core.Tasks;
import com.civilcraft.core.config.Config;
import com.civilcraft.mobs.Danger;
import com.civilcraft.mobs.Family;
import com.civilcraft.mobs.Loot;
import com.civilcraft.mobs.MobProfile;
import com.civilcraft.mobs.MobTiers;
import com.civilcraft.mobs.MobType;
import com.civilcraft.mobs.Mobs;
import com.civilcraft.mobs.Motes;
import com.civilcraft.mobs.SpawnLevel;
import com.civilcraft.slayer.Body;
import com.civilcraft.stats.damage.Damage;
import com.civilcraft.stats.damage.DamageEvents;
import com.civilcraft.stats.damage.Hit;
import com.civilcraft.vfx.Displays;
import com.civilcraft.vfx.Sfx;
import com.civilcraft.vfx.Telegraph;
import com.civilcraft.world.capitol.Capitol;
import com.civilcraft.world.tunnel.Depth;
import com.civilcraft.world.tunnel.Tunnel;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.WeakHashMap;
import java.util.function.Consumer;
import net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.BiomeTags;
import net.minecraft.util.ARGB;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.monster.cubemob.Slime;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.DyedItemColor;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/**
 * The creatures that came through the copy wrong, eight of them, each made from a vanilla mob and each with one thing it does.
 * They turn up in place of an ordinary wild hostile mob, by ring, and stand guard at the structures that go with them (see
 * {@code Guards}). Level and health come from the wild roll, so none of them is a tier of its own. Kills count for the
 * animal each is made from: none is a bestiary family.
 */
public final class Miscopies {
	public static final String LEVELLER = "leveller";
	public static final String PLUMB = "plumb";
	public static final String TIDEWALKER = "tidewalker";
	public static final String TWO_SHADOW = "two_shadow";
	/** The second husk of a Two-Shadow. It is not rolled in the wild: it comes with its owner. */
	public static final String SHADOW = "two_shadow_shadow";
	public static final String KEPT_LIGHT = "kept_light";
	public static final String STACKED = "stacked";
	public static final String BELLWETHER = "bellwether";
	public static final String GREYBACK = "greyback";

	/** The first copy where the Stacked turn up. */
	static final int STACKED_FROM = 10;
	private static final String SPLIT_TAG = "cc_split";
	private static final String RISEN_TAG = "cc_risen";
	private static final String SHADOWED_TAG = "cc_shadowed";
	private static final String SHADOW_OF = "cc_shadow_of:";
	private static final String SHADOW_IS = "cc_shadow_is:";
	private static final int LEVELLER_SIZE = 3;
	private static final double SPLIT_SHARE = 0.2;
	private static final int PLUMB_COOLDOWN = 160;

	private static final MobType LEVELLER_TYPE = MobType.define(LEVELLER, EntityTypes.SLIME).name("Leveller").motes(Motes.GREEN)
		.drops(Loot.of(Loot.drop("peg_brass", 1, 3, 1.0)))
		.xp(12)
		.every(2, Miscopies::land)
		.goal(9, mob -> dressed(mob, Miscopies::dressLeveller));
	private static final MobType PLUMB_TYPE = MobType.define(PLUMB, EntityTypes.SPIDER).name("Plumb").motes(Motes.GOLD)
		.drops(Loot.of(Loot.drop("plumb_line", 1, 2, 1.0)))
		.xp(12)
		.every(20, Miscopies::plumbDrop);
	private static final MobType TIDEWALKER_TYPE = MobType.define(TIDEWALKER, EntityTypes.DROWNED).name("Tidewalker").motes(Motes.DARK_AQUA)
		.drops(Loot.of(Loot.drop("slack_water", 1, 2, 1.0), Loot.drop("wrack_line", 1, 2, 0.7)))
		.xp(14)
		.every(10, Miscopies::inTheWater)
		.every(100, Miscopies::throwWater)
		.goal(9, mob -> dressed(mob, Miscopies::dressTidewalker));
	private static final MobType TWO_SHADOW_TYPE = MobType.define(TWO_SHADOW, EntityTypes.HUSK).name("Two-Shadow").motes(Motes.DARK_PURPLE)
		.drops(Loot.of(Loot.scaled("second_shadow", 1, 1, 0.1)))
		.xp(14)
		.goal(9, mob -> dressed(mob, owner -> Tasks.later(2, () -> shade(owner))));
	private static final MobType SHADOW_TYPE = MobType.define(SHADOW, EntityTypes.HUSK).name("Shadow").motes(Motes.DARK_GRAY)
		.drops(Loot.of(Loot.drop("second_shadow", 1, 1, 1.0)))
		.every(40, Miscopies::followOwner);
	private static final MobType KEPT_LIGHT_TYPE = MobType.define(KEPT_LIGHT, EntityTypes.SKELETON).name("Kept Light").motes(Motes.YELLOW)
		.drops(Loot.of(Loot.drop("smoked_glass", 1, 2, 1.0)))
		.xp(12)
		.every(5, Miscopies::glare)
		.goal(9, mob -> dressed(mob, Miscopies::dressKeptLight));
	private static final MobType STACKED_TYPE = MobType.define(STACKED, EntityTypes.ZOMBIE).name("Stacked").motes(Motes.LIGHT_PURPLE)
		.drops(Loot.of(Loot.rare("stuck_pixel", 0.04), Loot.rare("torn_facet", 0.02)))
		.xp(16)
		.every(2, Miscopies::watchSplit);
	private static final MobType BELLWETHER_TYPE = MobType.define(BELLWETHER, EntityTypes.GOAT).name("Bellwether").motes(Motes.RED)
		.drops(Loot.of(Loot.drop("cracked_bell", 1, 1, 0.5)))
		.xp(12)
		.every(60, Miscopies::ring);
	private static final MobType GREYBACK_TYPE = MobType.define(GREYBACK, EntityTypes.WOLF).name("Greyback").motes(Motes.DARK_GRAY)
		.drops(Loot.of(Loot.drop("memory_ash", 1, 3, 1.0)))
		.xp(14)
		.goal(2, mob -> new NearestAttackableTargetGoal<>(mob, Player.class, true));

	/** The kinds that stand in for a rolled hostile mob. The shadow is not one of them. */
	private static final List<MobType> WILD = List.of(LEVELLER_TYPE, PLUMB_TYPE, TIDEWALKER_TYPE, TWO_SHADOW_TYPE, KEPT_LIGHT_TYPE, STACKED_TYPE, BELLWETHER_TYPE, GREYBACK_TYPE);

	private static final Map<Mob, Boolean> AIRBORNE = new WeakHashMap<>();
	private static final Map<Mob, Long> NEXT_DROP = new WeakHashMap<>();
	private static final Map<Mob, Float> HEALTH = new WeakHashMap<>();
	private static final Map<Mob, Integer> LOST = new WeakHashMap<>();

	private Miscopies() {
	}

	public static void init() {
		Mobs.onWildRolled(Miscopies::rolled);
		// A Greyback that would have died gets up once instead.
		ServerLivingEntityEvents.ALLOW_DEATH.register((entity, source, amount) -> !(entity instanceof Mob mob && is(mob, GREYBACK_TYPE) && rise(mob)));
		DamageEvents.MOB_KILLED.register((killer, mob, profile, shares) -> {
			if (TWO_SHADOW.equals(profile.typeId())) {
				loseShadow(mob);
			}
		});
	}

	/** The types, for tests and for the guard table. */
	public static List<MobType> types() {
		List<MobType> all = new ArrayList<>(WILD);
		all.add(SHADOW_TYPE);
		return all;
	}

	public static @Nullable MobType type(String id) {
		return types().stream().filter(type -> type.id().equals(id)).findFirst().orElse(null);
	}

	/** Whether this is one of the miscopied creatures, shadow included. */
	public static boolean is(@Nullable Entity entity) {
		return entity instanceof Mob mob && types().stream().anyMatch(type -> is(mob, type));
	}

	private static boolean is(Mob mob, MobType type) {
		MobProfile profile = Mobs.storedProfile(mob);
		return profile != null && type.id().equals(profile.typeId());
	}

	// ------------------------------------------------------------------ where they turn up

	/** After the wild roll: now and then the mob that was rolled is one of these instead. */
	private static void rolled(Mob mob, ServerLevel level) {
		MobProfile old = Mobs.storedProfile(mob);
		EntitySpawnReason reason = mob.spawnReason();
		if (old == null || old.typeId() != null || !(mob instanceof Enemy) || reason != EntitySpawnReason.NATURAL && reason != EntitySpawnReason.CHUNK_GENERATION
			|| mob.isPassenger() || !mob.getPassengers().isEmpty() || mob.getRandom().nextDouble() >= Config.get().miscopyMobChance) {
			return;
		}
		List<MobType> fits = fitting(mob, level);
		if (fits.isEmpty()) {
			return;
		}
		become(mob, fits.get(mob.getRandom().nextInt(fits.size())), level, old);
	}

	/** Which of the kinds suit this spot. Kept in one place so the table in the design note and the code say the same. */
	static List<MobType> fitting(Mob mob, ServerLevel level) {
		List<MobType> out = new ArrayList<>(4);
		int copy = Tunnel.copyNumber(level);
		if (copy >= STACKED_FROM && !Depth.heaven(copy)) {
			out.add(STACKED_TYPE);
		}
		if (level.dimension() != Level.OVERWORLD) {
			return out;
		}
		BlockPos pos = mob.blockPosition();
		BlockPos capitol = Capitol.center();
		int ring = Danger.ring(Math.hypot(pos.getX() - capitol.getX(), pos.getZ() - capitol.getZ())).index();
		if (ring >= 4) {
			out.add(STACKED_TYPE);
		}
		if (ring < 2) {
			return out;
		}
		if (mob.isInWater() || nearWater(level, pos) || level.isRainingAt(pos)) {
			out.add(TIDEWALKER_TYPE);
		}
		if (mob.isInWater() || !level.canSeeSky(pos)) {
			return out;
		}
		boolean night = night(level);
		if (level.getBlockState(pos.below()).is(Blocks.GRASS_BLOCK)) {
			out.add(LEVELLER_TYPE);
		}
		if (night) {
			out.add(PLUMB_TYPE);
			out.add(KEPT_LIGHT_TYPE);
			if (level.getBiome(pos).is(BiomeTags.IS_FOREST)) {
				out.add(GREYBACK_TYPE);
			}
		} else if (ring >= 3) {
			out.add(TWO_SHADOW_TYPE);
		}
		if (level.getBiome(pos).is(BiomeTags.IS_HILL)) {
			out.add(BELLWETHER_TYPE);
		}
		return out;
	}

	private static boolean night(ServerLevel level) {
		long time = Math.floorMod(level.getOverworldClockTime(), 24_000L);
		return time >= 13_000 && time < 23_000;
	}

	/** A few samples round the spot, not a scan: water within eight blocks, level with the feet or a block below. */
	private static boolean nearWater(ServerLevel level, BlockPos pos) {
		for (int reach = 3; reach <= 8; reach += 5) {
			for (int step = 0; step < 8; step++) {
				double angle = step * Math.PI / 4;
				BlockPos at = pos.offset((int) Math.round(Math.cos(angle) * reach), 0, (int) Math.round(Math.sin(angle) * reach));
				if (!level.getFluidState(at).isEmpty() || !level.getFluidState(at.below()).isEmpty()) {
					return true;
				}
			}
		}
		return false;
	}

	/** The rolled mob turns into {@code type}: in place if it is the same animal, otherwise by a new one a tick later. */
	private static void become(Mob old, MobType type, ServerLevel level, MobProfile rolled) {
		if (old.getType() == type.entityType()) {
			prepare(old, type);
			Mobs.apply(old, new MobProfile(type.id(), rolled.family(), rolled.level(), rolled.tier(), healthFor(old, rolled.level(), rolled.tier()), 0, 0), type);
			return;
		}
		Tasks.later(1, () -> {
			if (old.isRemoved() || !(old.level() instanceof ServerLevel here)) {
				return;
			}
			Mob fresh = create(type, here, old.position(), EntitySpawnReason.NATURAL, rolled.level(), rolled.tier());
			if (fresh != null) {
				old.discard();
			}
		});
	}

	private static double healthFor(Mob mob, int level, int tier) {
		return MobTiers.maxHp(Mobs.baseVanillaHealth(mob), level, tier);
	}

	/** What a mob needs before its profile is set: the size of a Leveller, a bow for the Kept Light. */
	private static void prepare(Mob mob, MobType type) {
		if (mob instanceof Slime slime) {
			slime.setSize(LEVELLER_SIZE, false);
		}
	}

	/** Creates, outfits and adds one of the kinds. Null if the world would not take it. */
	private static @Nullable Mob create(MobType type, ServerLevel level, Vec3 pos, EntitySpawnReason reason, int mobLevel, int tier) {
		Mob mob = type.entityType().create(level, reason);
		if (mob == null) {
			return null;
		}
		mob.snapTo(pos.x, pos.y, pos.z, level.getRandom().nextFloat() * 360, 0);
		mob.finalizeSpawn(level, level.getCurrentDifficultyAt(mob.blockPosition()), reason, null);
		prepare(mob, type);
		Family family = Family.of(type.entityType());
		Mobs.apply(mob, new MobProfile(type.id(), family, mobLevel, tier, healthFor(mob, mobLevel, tier), 0, 0), type);
		return level.addFreshEntity(mob) ? mob : null;
	}

	/** One of the kinds at a structure, at the level the ground there would give a wild mob. They stay until they are dealt with. */
	public static @Nullable Mob guard(String id, ServerLevel level, Vec3 pos) {
		MobType type = type(id);
		if (type == null) {
			return null;
		}
		BlockPos at = BlockPos.containing(pos);
		double distance = Danger.distance(level, at);
		int copy = Tunnel.copyNumber(level);
		double place = copy > 0 ? Depth.mobLevel(copy) : Danger.baseLevel(distance);
		int mobLevel = SpawnLevel.wild(place, Mobs.playerTarget(level, pos), distance / Danger.RINGS.getLast().from(), 0, level.getRandom());
		Mob mob = create(type, level, pos, EntitySpawnReason.EVENT, mobLevel, Danger.tier(distance, 1, level.getRandom()));
		if (mob != null) {
			mob.setPersistenceRequired();
		}
		return mob;
	}

	// ------------------------------------------------------------------ looks

	private static Goal dressed(Mob mob, Consumer<Mob> dress) {
		dress.accept(mob);
		return new Goal() {
			@Override
			public boolean canUse() {
				return false;
			}
		};
	}

	private static void hide(Mob mob) {
		mob.addEffect(new MobEffectInstance(MobEffects.INVISIBILITY, MobEffectInstance.INFINITE_DURATION, 0, false, false, false));
	}

	/** A cube of turf where the slime is. The slime itself is not seen. */
	private static void dressLeveller(Mob mob) {
		hide(mob);
		float edge = (mob instanceof Slime slime ? slime.getSize() : LEVELLER_SIZE) * 0.5f + 0.1f;
		Body body = Body.on(mob).block(Blocks.GRASS_BLOCK.defaultBlockState(), 0, edge / 2, 0, edge, edge, edge);
		body.start();
	}

	/** A shell of blue glass round the drowned. */
	private static void dressTidewalker(Mob mob) {
		Body.on(mob).block(Displays.glass(0x3F6FD0), 0, 1.0, 0, 1.3f, 2.2f, 1.3f).start();
	}

	private static void dressKeptLight(Mob mob) {
		if (mob.getItemBySlot(EquipmentSlot.HEAD).isEmpty()) {
			mob.setItemSlot(EquipmentSlot.HEAD, new ItemStack(Items.LANTERN));
			mob.setDropChance(EquipmentSlot.HEAD, 0);
		}
	}

	// ------------------------------------------------------------------ what they do

	/** Leveller: the tick it comes down, whoever is within 3 blocks is slowed and loses their sprint. */
	private static void land(Mob mob) {
		boolean up = !mob.onGround();
		Boolean was = AIRBORNE.put(mob, up);
		if (up || !Boolean.TRUE.equals(was) || !(mob.level() instanceof ServerLevel level)) {
			return;
		}
		boolean hit = false;
		for (ServerPlayer player : level.players()) {
			if (player.isAlive() && !player.isSpectator() && player.distanceToSqr(mob) <= 9) {
				player.addEffect(new MobEffectInstance(MobEffects.SLOWNESS, 50, 1, false, false));
				player.setSprinting(false);
				hit = true;
			}
		}
		if (hit) {
			Sfx.burst(level, mob.position().add(0, 0.2, 0), ParticleTypes.CLOUD, 12, 0.08);
			Sfx.play(level, mob.position(), SoundEvents.SLIME_SQUISH, 0.8f, 0.6f);
		}
	}

	/** Plumb: the landing spot is marked, it goes straight up and then comes straight down on it. */
	private static void plumbDrop(Mob mob) {
		if (!(mob.getTarget() instanceof ServerPlayer prey) || !mob.onGround() || !(mob.level() instanceof ServerLevel level)) {
			return;
		}
		double distance = prey.distanceToSqr(mob);
		long now = Tasks.tick();
		if (distance > 18 * 18 || distance < 25 || NEXT_DROP.getOrDefault(mob, 0L) > now) {
			return;
		}
		NEXT_DROP.put(mob, now + PLUMB_COOLDOWN);
		Vec3 spot = prey.position();
		mob.setDeltaMovement(0, 1.6, 0);
		Telegraph.circle(level, spot, 2.5, 24, 0xD9A441).onFire(() -> {
			if (!mob.isAlive()) {
				return;
			}
			mob.teleportTo(spot.x, spot.y + 9, spot.z);
			mob.setDeltaMovement(0, -2.2, 0);
			Tasks.later(7, () -> {
				if (!mob.isAlive()) {
					return;
				}
				mob.teleportTo(spot.x, spot.y, spot.z);
				mob.resetFallDistance();
				Sfx.burst(level, spot.add(0, 0.2, 0), ParticleTypes.CRIT, 14, 0.3);
				Sfx.play(level, spot, SoundEvents.ANVIL_LAND, 0.6f, 1.4f);
				for (ServerPlayer hit : level.players()) {
					if (hit.isAlive() && hit.position().distanceToSqr(spot) <= 2.5 * 2.5) {
						Damage.deal(hit, mob, Hit.mob(Mobs.attackDamage(mob, 5f, false) * 1.6));
					}
				}
			});
		});
	}

	/** Tidewalker: its water slows whoever stands in it and puts out fire. */
	private static void inTheWater(Mob mob) {
		if (!(mob.level() instanceof ServerLevel level)) {
			return;
		}
		level.sendParticles(ParticleTypes.FALLING_WATER, mob.getX(), mob.getY() + 1.2, mob.getZ(), 6, 0.6, 0.6, 0.6, 0);
		for (ServerPlayer player : level.players()) {
			if (player.isAlive() && !player.isSpectator() && player.distanceToSqr(mob) <= 9) {
				player.addEffect(new MobEffectInstance(MobEffects.SLOWNESS, 30, 1, false, false));
				player.clearFire();
			}
		}
	}

	/** Tidewalker: now and then the water goes outward and takes anyone close with it. */
	private static void throwWater(Mob mob) {
		if (!(mob.level() instanceof ServerLevel level) || !(mob.getTarget() instanceof ServerPlayer)) {
			return;
		}
		boolean any = false;
		for (ServerPlayer player : level.players()) {
			if (player.isAlive() && !player.isSpectator() && player.distanceToSqr(mob) <= 25) {
				Damage.knockback(player, mob.position(), 1.4);
				any = true;
			}
		}
		if (any) {
			Sfx.burst(level, mob.position().add(0, 1, 0), ParticleTypes.SPLASH, 40, 0.4);
			Sfx.play(level, mob.position(), SoundEvents.PLAYER_SPLASH, 0.8f, 0.7f);
		}
	}

	/** Two-Shadow: its shadow gets up, silent and black, and fights beside it. */
	private static void shade(Mob owner) {
		if (!owner.isAlive() || owner.entityTags().contains(SHADOWED_TAG) || !(owner.level() instanceof ServerLevel level)) {
			return;
		}
		owner.addTag(SHADOWED_TAG);
		MobProfile old = Mobs.profile(owner);
		Mob shadow = SHADOW_TYPE.entityType().create(level, EntitySpawnReason.EVENT);
		if (shadow == null) {
			return;
		}
		Vec3 side = owner.position().add(owner.getLookAngle().multiply(1, 0, 1).normalize().yRot((float) (Math.PI / 2)).scale(1.2));
		shadow.snapTo(side.x, side.y, side.z, owner.getYRot(), 0);
		shadow.setSilent(true);
		EquipmentSlot[] slots = {EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET};
		ItemStack[] leather = {new ItemStack(Items.LEATHER_HELMET), new ItemStack(Items.LEATHER_CHESTPLATE), new ItemStack(Items.LEATHER_LEGGINGS), new ItemStack(Items.LEATHER_BOOTS)};
		for (int i = 0; i < slots.length; i++) {
			leather[i].set(DataComponents.DYED_COLOR, new DyedItemColor(ARGB.opaque(0x0A0A0C)));
			shadow.setItemSlot(slots[i], leather[i]);
			shadow.setDropChance(slots[i], 0);
		}
		shadow.addTag(SHADOW_OF + owner.getUUID());
		owner.addTag(SHADOW_IS + shadow.getUUID());
		Mobs.apply(shadow, new MobProfile(SHADOW, old.family(), old.level(), old.tier(), old.maxHp() * 0.6, 0, 0), SHADOW_TYPE);
		level.addFreshEntity(shadow);
	}

	/** A shadow whose owner is gone for good goes with it. Checked every two seconds. */
	private static void followOwner(Mob shadow) {
		UUID owner = linked(shadow, SHADOW_OF);
		if (owner == null || !(shadow.level() instanceof ServerLevel level)) {
			return;
		}
		Entity found = level.getEntity(owner);
		if (found != null && found.isAlive()) {
			LOST.remove(shadow);
			return;
		}
		// An owner in a chunk that has not loaded yet is not gone.
		if (LOST.merge(shadow, 1, Integer::sum) >= 3) {
			shadow.discard();
		}
	}

	/** The Two-Shadow fell. Its shadow, if it is still there, goes with it and leaves nothing. */
	private static void loseShadow(LivingEntity owner) {
		UUID shadow = linked(owner, SHADOW_IS);
		if (shadow != null && owner.level() instanceof ServerLevel level && level.getEntity(shadow) instanceof Mob found && found.isAlive()) {
			found.discard();
		}
	}

	private static @Nullable UUID linked(Entity entity, String prefix) {
		for (String tag : entity.entityTags()) {
			if (tag.startsWith(prefix)) {
				try {
					return UUID.fromString(tag.substring(prefix.length()));
				} catch (IllegalArgumentException e) {
					return null;
				}
			}
		}
		return null;
	}

	/** Kept Light: look straight at it and you are blinded for 3s. */
	private static void glare(Mob mob) {
		if (!(mob.level() instanceof ServerLevel level)) {
			return;
		}
		Vec3 eye = mob.getEyePosition();
		for (ServerPlayer player : level.players()) {
			if (!player.isAlive() || player.isSpectator() || player.distanceToSqr(mob) > 22 * 22 || player.hasEffect(MobEffects.BLINDNESS)) {
				continue;
			}
			Vec3 to = eye.subtract(player.getEyePosition()).normalize();
			if (player.getLookAngle().dot(to) >= 0.97 && player.hasLineOfSight(mob)) {
				player.addEffect(new MobEffectInstance(MobEffects.BLINDNESS, 60, 0, false, false));
				Sfx.burst(level, eye, ParticleTypes.END_ROD, 10, 0.1);
				Sfx.play(level, mob.position(), SoundEvents.AMETHYST_BLOCK_RESONATE, 0.8f, 1.8f);
			}
		}
	}

	/** Stacked: a hit that takes a fifth of its health or more splits it. */
	private static void watchSplit(Mob mob) {
		float now = mob.getHealth();
		Float before = HEALTH.put(mob, now);
		if (before != null && before - now >= mob.getMaxHealth() * SPLIT_SHARE) {
			split(mob);
		}
	}

	/** Comes apart into two, each with half of what was left. A piece does not come apart again. */
	public static boolean split(Mob mob) {
		if (!mob.isAlive() || mob.entityTags().contains(SPLIT_TAG) || !(mob.level() instanceof ServerLevel level)) {
			return false;
		}
		float half = mob.getHealth() / 2;
		Mob twin = mob.getType().create(level, EntitySpawnReason.EVENT) instanceof Mob made ? made : null;
		if (twin == null || half <= 0) {
			return false;
		}
		Vec3 at = mob.position().add(mob.getLookAngle().multiply(1, 0, 1).normalize().yRot((float) (Math.PI / 2)).scale(0.9));
		twin.snapTo(at.x, at.y, at.z, mob.getYRot(), 0);
		Mobs.apply(twin, Mobs.profile(mob), STACKED_TYPE);
		for (Mob piece : List.of(mob, twin)) {
			piece.addTag(SPLIT_TAG);
			piece.getAttribute(Attributes.SCALE).setBaseValue(0.85);
			piece.setHealth(half);
		}
		level.addFreshEntity(twin);
		HEALTH.put(mob, half);
		Sfx.burst(level, mob.position().add(0, 1, 0), ParticleTypes.POOF, 14, 0.1);
		Sfx.play(level, mob.position(), SoundEvents.ZOMBIE_VILLAGER_CONVERTED, 0.5f, 1.6f);
		return true;
	}

	/** Bellwether: every hostile thing within 12 blocks is faster and stronger for 6s. Only rings while someone is near. */
	private static void ring(Mob mob) {
		if (!(mob.level() instanceof ServerLevel level) || level.getNearestPlayer(mob, 32) == null) {
			return;
		}
		List<Mob> flock = level.getEntitiesOfClass(Mob.class, new AABB(mob.blockPosition()).inflate(12), other -> other != mob && other instanceof Enemy && other.isAlive());
		for (Mob other : flock) {
			other.addEffect(new MobEffectInstance(MobEffects.SPEED, 120, 0, false, true));
			other.addEffect(new MobEffectInstance(MobEffects.STRENGTH, 120, 0, false, true));
		}
		Sfx.play(level, mob.position(), SoundEvents.BELL_BLOCK, 1.2f, 0.9f);
		Sfx.burst(level, mob.position().add(0, 1.2, 0), ParticleTypes.NOTE, 4, 0.5);
	}

	/** Greyback: the first time it would fall it stands up again at half health, in a puff of ash. False if it has already. */
	public static boolean rise(Mob mob) {
		if (mob.entityTags().contains(RISEN_TAG) || !(mob.level() instanceof ServerLevel level)) {
			return false;
		}
		mob.addTag(RISEN_TAG);
		mob.removeAllEffects();
		mob.clearFire();
		mob.setHealth(mob.getMaxHealth() / 2);
		Sfx.burst(level, mob.position().add(0, 0.6, 0), ParticleTypes.ASH, 60, 0.15);
		Sfx.burst(level, mob.position().add(0, 0.6, 0), ParticleTypes.LARGE_SMOKE, 10, 0.05);
		Sfx.play(level, mob.position(), SoundEvents.CAMPFIRE_CRACKLE, 1f, 0.6f);
		return true;
	}

	/** The entity type a kind is made from, for the guard table and tests. */
	public static EntityType<? extends Mob> base(String id) {
		MobType type = type(id);
		return type == null ? EntityTypes.ZOMBIE : type.entityType();
	}
}
