package com.civilcraft.mobs;

import com.civilcraft.CivilCraft;
import com.civilcraft.core.Ids;
import com.civilcraft.core.text.Txt;
import com.civilcraft.economy.Coins;
import com.civilcraft.economy.Reason;
import com.civilcraft.level.PlayerLevels;
import com.civilcraft.mixin.MobAccessor;
import com.civilcraft.stats.Vitals;
import com.civilcraft.mobs.look.MobLook;
import com.civilcraft.stats.damage.CombatMath;
import com.civilcraft.stats.damage.Damage;
import com.civilcraft.stats.damage.DamageEvents;
import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.WeakHashMap;
import java.util.concurrent.ThreadLocalRandom;
import java.util.function.BiConsumer;
import net.fabricmc.fabric.api.attachment.v1.AttachmentRegistry;
import net.fabricmc.fabric.api.attachment.v1.AttachmentType;
import net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerEntityEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.event.player.UseEntityCallback;
import net.minecraft.ChatFormatting;
import net.minecraft.core.Holder;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.ExperienceOrb;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.scores.PlayerTeam;
import net.minecraft.world.scores.Scoreboard;
import net.minecraft.world.scores.TeamColor;
import org.jspecify.annotations.Nullable;

/**
 * Custom mobs, wild mob levels and tiers, name plates and mob loot. A mob is "ours" once it carries a
 * {@link MobProfile}; the profile is saved with the entity, so a tiered wild mob keeps it across restarts.
 *
 * <p>Transient mobs (bosses, summons, rift waves) belong to an owner key. They are discarded when the owner ends
 * ({@link #endOwner}), when the server stops, and if they are ever loaded again after either.
 */
public final class Mobs {
	private record Owner(long session, String key) {
		static final Codec<Owner> CODEC = RecordCodecBuilder.create(i -> i.group(
			Codec.LONG.fieldOf("session").forGetter(Owner::session),
			Codec.STRING.fieldOf("key").forGetter(Owner::key)
		).apply(i, Owner::new));
	}

	// Copied on conversion too, so a tiered zombie that drowns keeps its tier as a drowned.
	private static final AttachmentType<MobProfile> PROFILE = AttachmentRegistry.create(Ids.of("mob_profile"),
		builder -> builder.persistent(MobProfile.CODEC).copyOnDeath());
	private static final AttachmentType<Owner> OWNER = AttachmentRegistry.create(Ids.of("mob_owner"),
		builder -> builder.persistent(Owner.CODEC));

	/** A name that replaces the type's in the name plate. Not saved: these are mobs that never outlive a session. */
	private static final AttachmentType<String> ALIAS = AttachmentRegistry.create(Ids.of("mob_alias"));
	/** Player-applied vanilla Name Tag text, persisted across saves and conversions so it stays inside the health plate. */
	private static final AttachmentType<String> TAG_NAME = AttachmentRegistry.create(Ids.of("mob_tag_name"),
		builder -> builder.persistent(Codec.STRING).copyOnDeath());

	private static final Identifier SPEED_ID = Ids.of("mob_speed");
	/** Teams an older build put outlined mobs in. Nothing joins them now and they are dropped when the server starts. */
	private static final String OLD_GLOW_TEAM = "cc_glow_";
	/** The teams outlined mobs are in, one for each colour. Not the old name: those teams are dropped at start. */
	private static final String OUTLINE_TEAM = "cc_outline_";
	private static final int MOTE_PERIOD = 10;
	private static final String TAG = "civilcraft";

	private static final Set<String> ACTIVE_OWNERS = new HashSet<>();
	private static final List<BiConsumer<Mob, ServerLevel>> WILD_HOOKS = new ArrayList<>();
	private static final Map<String, List<Mob>> TRANSIENT = new HashMap<>();
	private static final Map<Mob, MobType> TICKING = new HashMap<>();
	private static final List<Mob> TICK_BUFFER = new ArrayList<>();
	/** Mobs that shed a few coloured motes so they read as out of the ordinary, and the colour of each. Weak, so a mob that is never added is not kept. */
	private static final Map<Mob, Integer> MOTES = new WeakHashMap<>();
	private static final Set<String> MISSING_EQUIPMENT = new HashSet<>();
	private static long session;

	private Mobs() {
	}

	public static void init() {
		ServerLifecycleEvents.SERVER_STARTING.register(server -> {
			session = ThreadLocalRandom.current().nextLong();
			ACTIVE_OWNERS.clear();
			TRANSIENT.clear();
			TICKING.clear();
			MOTES.clear();
			MobLook.reset();
		});
		ServerLifecycleEvents.SERVER_STARTED.register(server -> {
			Loot.reportUnresolved();
			dropOldGlowTeams(server.getScoreboard());
		});
		ServerLifecycleEvents.SERVER_STOPPING.register(server -> {
			for (String owner : new ArrayList<>(TRANSIENT.keySet())) {
				endOwner(owner);
			}
		});
		ServerEntityEvents.ALLOW_LOAD.register((entity, level, reason, fromDisk) -> !isLeftBehind(entity));
		ServerEntityEvents.ENTITY_LOAD.register(Mobs::onLoad);
		ServerEntityEvents.ENTITY_UNLOAD.register(Mobs::onUnload);
		ServerTickEvents.END_SERVER_TICK.register(server -> runTickHooks());
		ServerLivingEntityEvents.AFTER_DEATH.register(Mobs::onDeath);
		UseEntityCallback.EVENT.register(Mobs::onUseNameTag);
		// A tiered zombie that drowns stays tiered; the new mob was already loaded, so its health and motes are set here.
		ServerLivingEntityEvents.MOB_CONVERSION.register((previous, converted, params) -> {
			String tag = previous.getAttached(TAG_NAME);
			if (tag != null) {
				converted.setAttached(TAG_NAME, tag);
			}
			MobProfile profile = previous.getAttached(PROFILE);
			if (profile != null) {
				apply(converted, profile, null);
			}
		});
	}

	/** Spawns a lasting custom mob. */
	public static Mob spawn(MobType type, ServerLevel level, Vec3 pos) {
		return spawn(type, level, pos, null);
	}

	/**
	 * Spawns a transient mob that belongs to {@code owner} (for example {@code "boss:<uuid>"}). It never despawns on
	 * its own and is removed by {@link #endOwner}, on shutdown, or if it is ever loaded once the owner is gone.
	 */
	public static Mob spawn(MobType type, ServerLevel level, Vec3 pos, @Nullable String owner) {
		Mob mob = type.entityType().create(level, EntitySpawnReason.EVENT);
		if (mob == null) {
			throw new IllegalStateException("Cannot create " + type.entityType() + " for " + type.id());
		}
		mob.snapTo(pos.x, pos.y, pos.z, level.getRandom().nextFloat() * 360, 0);
		type.equipment().forEach((slot, itemId) -> equip(mob, slot, itemId));
		setBase(mob, Attributes.SCALE, type.scale());
		mob.addTag(TAG);
		mob.addTag(TAG + "." + type.id());
		if (owner != null) {
			ACTIVE_OWNERS.add(owner);
			mob.setAttached(OWNER, new Owner(session, owner));
			mob.setPersistenceRequired();
		}
		apply(mob, type.profile(), type);
		level.addFreshEntity(mob);
		return mob;
	}

	/** Spawns a custom CivilCraft mob with optional level, tier, HP, damage and scale overrides (admin {@code /spawnCC}). */
	public static Mob spawnConfigured(MobType type, ServerLevel level, Vec3 pos, int mobLevel, int tier,
		double maxHp, double damage, double scale) {
		Mob mob = type.entityType().create(level, EntitySpawnReason.COMMAND);
		if (mob == null) {
			throw new IllegalStateException("Cannot create " + type.entityType() + " for " + type.id());
		}
		mob.snapTo(pos.x, pos.y, pos.z, level.getRandom().nextFloat() * 360, 0);
		type.equipment().forEach((slot, itemId) -> equip(mob, slot, itemId));
		setBase(mob, Attributes.SCALE, Math.clamp(scale, 0.2, 8.0));
		mob.addTag(TAG);
		mob.addTag(TAG + "." + type.id());
		apply(mob, new MobProfile(type.id(), type.family(), mobLevel, Math.clamp(tier, 0, MobTiers.MAX), maxHp, damage, type.defense()), type);
		level.addFreshEntity(mob);
		return mob;
	}

	/** Spawns any vanilla mob with a custom CivilCraft level, tier, HP, damage and scale (admin {@code /spawnCC}). */
	public static Mob spawnConfiguredVanilla(EntityType<? extends Mob> entityType, ServerLevel level, Vec3 pos, int mobLevel, int tier,
		double maxHp, double damage, double scale) {
		Mob mob = entityType.create(level, EntitySpawnReason.COMMAND);
		if (mob == null) {
			throw new IllegalStateException("Cannot create " + entityType);
		}
		mob.snapTo(pos.x, pos.y, pos.z, level.getRandom().nextFloat() * 360, 0);
		mob.finalizeSpawn(level, level.getCurrentDifficultyAt(mob.blockPosition()), EntitySpawnReason.COMMAND, null);
		if (scale != 1.0) {
			setBase(mob, Attributes.SCALE, Math.clamp(scale, 0.2, 8.0));
		}
		mob.addTag(TAG);
		int clampedTier = Math.clamp(tier, 0, MobTiers.MAX);
		double finalHp = maxHp > 0 ? maxHp : MobTiers.maxHp(baseVanillaHealth(mob), mobLevel, clampedTier);
		apply(mob, new MobProfile(null, Family.of(entityType), mobLevel, clampedTier, finalHp, Math.max(0, damage), 0), null);
		level.addFreshEntity(mob);
		return mob;
	}

	/** A vanilla mob rolled at a fixed level and tier, owned like {@link #spawn(MobType, ServerLevel, Vec3, String)}: bandits, siege waves. */
	public static Mob spawnTiered(EntityType<? extends Mob> entityType, ServerLevel level, Vec3 pos, int mobLevel, int tier, String owner) {
		Mob mob = entityType.create(level, EntitySpawnReason.EVENT);
		if (mob == null) {
			throw new IllegalStateException("Cannot create " + entityType);
		}
		mob.snapTo(pos.x, pos.y, pos.z, level.getRandom().nextFloat() * 360, 0);
		// Without this a pillager has no crossbow and a vindicator no axe.
		mob.finalizeSpawn(level, level.getCurrentDifficultyAt(mob.blockPosition()), EntitySpawnReason.EVENT, null);
		mob.addTag(TAG);
		ACTIVE_OWNERS.add(owner);
		mob.setAttached(OWNER, new Owner(session, owner));
		mob.setPersistenceRequired();
		apply(mob, new MobProfile(null, Family.of(entityType), mobLevel, tier, MobTiers.maxHp(baseVanillaHealth(mob), mobLevel, tier), 0, 0), null);
		level.addFreshEntity(mob);
		return mob;
	}

	/** Discards every loaded mob of {@code owner}; any of its mobs still in unloaded chunks are dropped when they load. */
	public static void endOwner(String owner) {
		ACTIVE_OWNERS.remove(owner);
		List<Mob> mobs = TRANSIENT.remove(owner);
		if (mobs != null) {
			for (Mob mob : new ArrayList<>(mobs)) {
				mob.discard();
			}
		}
	}

	/** Whether one of the mod's systems put this mob in the world and keeps track of it: a caravan's beasts, a boss, a wave. */
	public static boolean isOwned(Entity entity) {
		return entity.getAttached(OWNER) != null;
	}

	/** The owner's mobs that are loaded right now, for counting summons. */
	public static List<Mob> ownedBy(String owner) {
		List<Mob> mobs = TRANSIENT.get(owner);
		return mobs == null ? List.of() : List.copyOf(mobs);
	}

	/** The stored profile, or a default for a mob that never got one (level 1, tier 0, vanilla max health x5). */
	public static MobProfile profile(LivingEntity entity) {
		MobProfile stored = entity.getAttached(PROFILE);
		if (stored != null) {
			return stored;
		}
		return new MobProfile(null, Family.of(entity.getType()), 1, 0, entity.getMaxHealth() * CombatMath.HP_PER_VANILLA, 0, 0);
	}

	public static @Nullable MobProfile storedProfile(LivingEntity entity) {
		return entity.getAttached(PROFILE);
	}

	public static boolean isTyped(Entity entity) {
		MobProfile profile = entity.getAttached(PROFILE);
		return profile != null && profile.typeId() != null;
	}

	public static double maxHp(LivingEntity entity) {
		MobProfile stored = entity.getAttached(PROFILE);
		return stored != null ? stored.maxHp() : entity.getMaxHealth() * CombatMath.HP_PER_VANILLA;
	}

	/** Changes max HP and keeps the current fraction, as vanilla health is the truth and HP only a view of it. */
	public static void setMaxHp(LivingEntity entity, double maxHp) {
		entity.setAttached(PROFILE, profile(entity).withMaxHp(maxHp));
		refreshName(entity);
	}

	/** HP an attack from {@code mob} deals before defense; {@code vanilla} is what vanilla would have dealt. */
	public static double attackDamage(LivingEntity mob, float vanilla, boolean explosion) {
		double base = vanilla * CombatMath.HP_PER_VANILLA * (explosion ? 1.0 : baseDamageFactor(mob.getType()));
		MobProfile profile = mob.getAttached(PROFILE);
		if (profile == null) {
			return base;
		}
		if (profile.damage() > 0 && !explosion) {
			return profile.damage() * MobTiers.tier(profile.tier()).damage();
		}
		return base * MobTiers.damageScale(profile.level(), profile.tier());
	}

	/**
	 * Effective base vanilla health for a mob: honours every mob's true vanilla max health (Silverfish 8, Spider 16,
	 * Enderman 40, Ravager 100, Warden 500, Slimes by size) and differentiates the mobs vanilla lumped together at 20.
	 */
	public static double baseVanillaHealth(Mob mob) {
		double vanilla = mob.getMaxHealth();
		EntityType<?> type = mob.getType();
		if (type == EntityTypes.SKELETON || type == EntityTypes.STRAY || type == EntityTypes.PHANTOM) {
			return 16;
		}
		if (type == EntityTypes.CREEPER) {
			return 18;
		}
		if (type == EntityTypes.DROWNED || type == EntityTypes.PIGLIN) {
			return 22;
		}
		if (type == EntityTypes.HUSK || type == EntityTypes.BLAZE) {
			return 26;
		}
		if (type == EntityTypes.WITHER_SKELETON || type == EntityTypes.BREEZE) {
			return 30;
		}
		return vanilla;
	}

	/** Defense mitigation (armor pierce 0..0.65) on mob attacks: piercing/magic/heavy mobs & high-tier foes bypass part of Defense. */
	public static double defensePierce(LivingEntity mob, DamageSource source) {
		EntityType<?> type = mob.getType();
		double pierce = 0;
		if (source.is(net.minecraft.tags.DamageTypeTags.IS_EXPLOSION) || type == EntityTypes.CREEPER) {
			pierce = 0.25;
		} else if (type == EntityTypes.WARDEN) {
			pierce = 0.50;
		} else if (type == EntityTypes.VINDICATOR || type == EntityTypes.PIGLIN_BRUTE || type == EntityTypes.RAVAGER) {
			pierce = 0.30;
		} else if (type == EntityTypes.WITHER_SKELETON || type == EntityTypes.BLAZE || type == EntityTypes.WITCH
			|| type == EntityTypes.EVOKER || type == EntityTypes.GUARDIAN || type == EntityTypes.ELDER_GUARDIAN
			|| type == EntityTypes.ENDERMAN || type == EntityTypes.SHULKER || type == EntityTypes.BREEZE) {
			pierce = 0.25;
		} else if (type == EntityTypes.SKELETON || type == EntityTypes.STRAY || type == EntityTypes.BOGGED
			|| type == EntityTypes.PILLAGER || type == EntityTypes.SPIDER || type == EntityTypes.CAVE_SPIDER
			|| type == EntityTypes.DROWNED || type == EntityTypes.PHANTOM) {
			pierce = 0.15;
		}
		MobProfile profile = mob.getAttached(PROFILE);
		if (profile != null) {
			pierce += profile.tier() * 0.03 + Math.max(0, profile.level() - 15) * 0.004;
		}
		return Math.min(0.65, pierce);
	}

	/** Subtle base-mob damage multiplier so tougher variants (Husk, Drowned, Wither Skeleton) hit harder than basic zombies. */
	public static double baseDamageFactor(EntityType<?> type) {
		if (type == EntityTypes.SPIDER) {
			return 0.85;
		}
		if (type == EntityTypes.CAVE_SPIDER) {
			return 0.9;
		}
		if (type == EntityTypes.DROWNED || type == EntityTypes.STRAY || type == EntityTypes.BOGGED) {
			return 1.15;
		}
		if (type == EntityTypes.HUSK || type == EntityTypes.BLAZE) {
			return 1.2;
		}
		if (type == EntityTypes.WITHER_SKELETON) {
			return 1.25;
		}
		return 1.0;
	}

	/** Gives a mob a profile: health, speed, name plate and motes. Health is refilled. */
	public static void apply(Mob mob, MobProfile profile, @Nullable MobType type) {
		mob.setAttached(PROFILE, profile);
		// A higher vanilla max only buys float precision and keeps vanilla heals small; HP is a ratio either way.
		setBase(mob, Attributes.MAX_HEALTH, Math.clamp(profile.maxHp() / CombatMath.HP_PER_VANILLA, 1, 1024));
		mob.setHealth(mob.getMaxHealth());
		double speed = (type != null ? type.speed() : 1) * MobTiers.tier(profile.tier()).speed();
		AttributeInstance movement = mob.getAttribute(Attributes.MOVEMENT_SPEED);
		if (movement != null && speed != 1) {
			movement.addOrReplacePermanentModifier(new AttributeModifier(SPEED_ID, speed - 1, AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL));
		}
		// An outline shows through walls, so only a type that asks for one has it. Motes mark the rest worth marking.
		outline(mob, type);
		trackMotes(mob, profile);
		mob.setCustomNameVisible(false);
		refreshName(mob);
	}

	/** Whether this mob has a name plate to show: every mob with a level does. {@link Nameplates} decides who sees it. */
	public static boolean wantsPlate(Entity entity) {
		return entity.getAttached(PROFILE) != null && !(entity instanceof Player);
	}

	/** Shows {@code name} on the name plate in place of the mob's type name. */
	public static void alias(LivingEntity entity, String name) {
		entity.setAttached(ALIAS, name);
		refreshName(entity);
	}

	/** Normal vanilla Name Tags are stored persistently and rendered inside the mob health plate instead of overwriting it. */
	private static InteractionResult onUseNameTag(Player player, Level world, InteractionHand hand, Entity entity, @Nullable EntityHitResult hit) {
		if (!(player instanceof ServerPlayer sp) || !(world instanceof ServerLevel) || !(entity instanceof Mob mob) || !mob.isAlive() || sp.isSpectator()) {
			return InteractionResult.PASS;
		}
		ItemStack stack = sp.getItemInHand(hand);
		if (!stack.is(Items.NAME_TAG) || !stack.has(DataComponents.CUSTOM_NAME) || com.civilcraft.items.CustomItems.of(stack) != null) {
			return InteractionResult.PASS;
		}
		String tagText = stack.getHoverName().getString().strip();
		if (tagText.isEmpty()) {
			return InteractionResult.PASS;
		}
		mob.setAttached(TAG_NAME, tagText);
		mob.setPersistenceRequired();
		if (mob.getAttached(PROFILE) == null) {
			apply(mob, new MobProfile(null, Family.of(mob.getType()), 1, 0, MobTiers.maxHp(baseVanillaHealth(mob), 1, 0), 0, 0), null);
		} else {
			refreshName(mob);
		}
		Nameplates.showNow(mob);
		if (!sp.isCreative()) {
			stack.shrink(1);
		}
		return InteractionResult.SUCCESS;
	}

	/** What the mob is called without its level, tier or health: its name tag, alias, custom type or vanilla type. */
	public static String plainName(LivingEntity entity) {
		String tag = entity.getAttached(TAG_NAME);
		if (tag != null) {
			return tag;
		}
		String alias = entity.getAttached(ALIAS);
		if (alias != null) {
			return alias;
		}
		MobProfile profile = entity.getAttached(PROFILE);
		MobType type = profile == null ? null : MobType.byId(profile.typeId());
		return type != null ? type.name() : entity.getType().getDescription().getString();
	}

	/** {@code [Lv 12] Vicious Zombie ❤ 240/240}. Preserves normal Name Tags inside the health plate and skips redundant packets. */
	public static void refreshName(LivingEntity entity) {
		MobProfile profile = entity.getAttached(PROFILE);
		if (profile == null || entity instanceof Player) {
			return;
		}
		// Both numbers are rounded up, so a mob saved with a fraction for its most still reads 275/275 when it is full.
		double hp = entity.isAlive() ? Math.ceil(Vitals.hp(entity)) : 0;
		MutableComponent name = Txt.of("&8[&7Lv " + profile.level() + "&8] ").copy();
		MobTiers.Tier tier = MobTiers.tier(profile.tier());
		if (profile.tier() > 0) {
			name.append(Txt.of(tier.colour() + tier.name() + " "));
		}
		MobType type = MobType.byId(profile.typeId());
		String tag = entity.getAttached(TAG_NAME);
		String alias = entity.getAttached(ALIAS);
		if (tag != null) {
			name.append(net.minecraft.network.chat.Component.literal(tag).withStyle(ChatFormatting.WHITE));
		} else if (alias != null) {
			name.append(Txt.of("&f" + alias));
		} else if (type != null) {
			name.append(Txt.of("&f" + type.name()));
		} else {
			name.append(entity.getType().getDescription().copy().withStyle(ChatFormatting.WHITE));
		}
		name.append(Txt.of(" &#d9576b❤ &f" + Txt.compact(hp) + "&7/&f" + Txt.compact(Math.ceil(profile.maxHp()))));
		net.minecraft.network.chat.Component existing = entity.getCustomName();
		if (existing != null && existing.getString().equals(name.getString())) {
			return;
		}
		entity.setCustomName(name);
	}

	private static boolean isLeftBehind(Entity entity) {
		Owner owner = entity.getAttached(OWNER);
		return owner != null && (owner.session() != session || !ACTIVE_OWNERS.contains(owner.key()));
	}

	private static void onLoad(Entity entity, ServerLevel level) {
		if (!(entity instanceof Mob mob)) {
			return;
		}
		Owner owner = mob.getAttached(OWNER);
		if (owner != null) {
			TRANSIENT.computeIfAbsent(owner.key(), k -> new ArrayList<>()).add(mob);
		}
		// Preserve any pre-existing vanilla Name Tag so it appears inside the health plate too.
		if (mob.hasCustomName() && mob.getAttached(TAG_NAME) == null) {
			String existingName = mob.getCustomName().getString().strip();
			if (!existingName.isEmpty() && !existingName.startsWith("[Lv ") && !existingName.contains("❤")) {
				mob.setAttached(TAG_NAME, existingName);
			}
		}
		MobProfile profile = mob.getAttached(PROFILE);
		if (profile == null) {
			if (mob instanceof Enemy) {
				if (!mob.isLoadedFromDisk()) {
					rollWild(mob, level);
				} else if (mob.getAttached(TAG_NAME) != null) {
					plain(mob);
				}
			} else if (owner == null) {
				plain(mob);
			}
			profile = mob.getAttached(PROFILE);
			if (profile == null) {
				return;
			}
		} else if (mob.getAttached(TAG_NAME) != null) {
			mob.setCustomNameVisible(false);
			refreshName(mob);
		}
		MobType type = MobType.byId(profile.typeId());
		// An older build saved some mobs with an outline. It comes off as they load unless their type has one.
		outline(mob, type);
		if (type != null) {
			for (MobType.GoalHook hook : type.goals()) {
				((MobAccessor) mob).civilcraft$goals().addGoal(hook.priority(), hook.goal().apply(mob));
			}
			if (!type.ticks().isEmpty()) {
				TICKING.put(mob, type);
			}
		}
		trackMotes(mob, profile);
		// A saved scale is read after the box was made, so a reloaded big or small mob would keep a box of the wrong size on the server.
		mob.refreshDimensions();
		MobLook.dress(mob, type);
	}

	private static void onUnload(Entity entity, ServerLevel level) {
		if (!(entity instanceof Mob mob)) {
			return;
		}
		TICKING.remove(mob);
		MobLook.release(mob);
		Owner owner = mob.getAttached(OWNER);
		if (owner != null) {
			List<Mob> mobs = TRANSIENT.get(owner.key());
			if (mobs != null) {
				mobs.remove(mob);
			}
		}
		MOTES.remove(mob);
	}

	/** Runs after a wild mob has rolled its level and tier on loading, so an event can raise the tier or add company. */
	public static void onWildRolled(BiConsumer<Mob, ServerLevel> hook) {
		WILD_HOOKS.add(hook);
	}

	/** Natural, structure and patrol spawns roll the full ring; spawner and raid mobs at most tier 1; anything else stays vanilla. */
	/**
	 * Animals, villagers, golems and every other mob that never rolls a level still show their health: a plain level 1 plate
	 * with their vanilla health. A name tag's name stays on the plate.
	 */
	private static void plain(Mob mob) {
		boolean tagged = mob.getAttached(TAG_NAME) != null;
		// Skip tagging unnamed ambient creatures (bats, small fish) to prevent entity nameplate & death-log spam.
		if (!tagged && (mob instanceof net.minecraft.world.entity.ambient.AmbientCreature || mob instanceof net.minecraft.world.entity.animal.fish.AbstractFish)) {
			return;
		}
		apply(mob, new MobProfile(null, Family.of(mob.getType()), 1, 0, MobTiers.maxHp(baseVanillaHealth(mob), 1, 0), 0, 0), null);
	}

	private static void rollWild(Mob mob, ServerLevel level) {
		EntitySpawnReason reason = mob.spawnReason();
		if (reason == null) {
			return;
		}
		int cap = switch (reason) {
			case NATURAL, CHUNK_GENERATION, STRUCTURE, PATROL -> MobTiers.MAX;
			case SPAWNER, TRIAL_SPAWNER, EVENT -> 1;
			case SPAWN_ITEM_USE -> 0;
			default -> -1;
		};
		if (cap < 0) {
			return;
		}
		double distance = Danger.distance(level, mob.blockPosition());
		Danger.Ring ring = Danger.ring(distance);
		// The Capitol Lands never roll a rare one; further rings roll it a little more often.
		double rare = ring.index() == 0 ? 0 : 0.03 + ring.tierChance() / 2;
		int mobLevel = SpawnLevel.wild(Danger.baseLevel(distance), playerTarget(level, mob.position()), distance / Danger.RINGS.getLast().from(), rare, mob.getRandom());
		int tier = Danger.tier(distance, cap, mobLevel, mob.getRandom());
		double maxHp = MobTiers.maxHp(baseVanillaHealth(mob), mobLevel, tier);
		apply(mob, new MobProfile(null, Family.of(mob.getType()), mobLevel, tier, maxHp, 0, 0), null);
		for (BiConsumer<Mob, ServerLevel> hook : WILD_HOOKS) {
			hook.accept(mob, level);
		}
	}

	/** What the file levels of the players near {@code pos} ask a spawning mob to be; NaN when nobody is near. */
	public static double playerTarget(ServerLevel level, Vec3 pos) {
		List<SpawnLevel.Near> near = new ArrayList<>();
		for (ServerPlayer player : level.players()) {
			if (player.isSpectator()) {
				continue;
			}
			double distance = player.position().distanceTo(pos);
			if (distance <= SpawnLevel.RADIUS) {
				near.add(new SpawnLevel.Near(PlayerLevels.level(player), distance));
			}
		}
		return SpawnLevel.target(near);
	}

	/** A few specks in each marked mob's colour, sent to whoever is near. Unlike an outline they stop at a wall. */
	private static void shedMotes() {
		for (Map.Entry<Mob, Integer> entry : MOTES.entrySet()) {
			Mob mob = entry.getKey();
			// A mob that was given a profile and never added to a world has not ticked.
			if (mob.tickCount == 0 || mob.tickCount % MOTE_PERIOD != 0 || !mob.isAlive() || mob.isInvisible()
				|| !(mob.level() instanceof ServerLevel level)) {
				continue;
			}
			double spread = mob.getBbWidth() * 0.35;
			double height = mob.getBbHeight();
			level.sendParticles(new DustParticleOptions(entry.getValue(), 0.9f), mob.getX(), mob.getY() + height * 0.6, mob.getZ(),
				2, spread, height * 0.3, spread, 0);
		}
	}

	private static void runTickHooks() {
		shedMotes();
		if (TICKING.isEmpty()) {
			return;
		}
		// A hook may kill or discard a mob, which unloads it from TICKING mid-loop.
		TICK_BUFFER.clear();
		TICK_BUFFER.addAll(TICKING.keySet());
		for (Mob mob : TICK_BUFFER) {
			MobType type = TICKING.get(mob);
			if (type == null || !mob.isAlive()) {
				continue;
			}
			for (MobType.TickHook hook : type.ticks()) {
				if (mob.tickCount % hook.period() == 0) {
					try {
						hook.action().accept(mob);
					} catch (RuntimeException e) {
						CivilCraft.LOGGER.error("Tick hook of {} failed", type.id(), e);
					}
				}
			}
		}
		TICK_BUFFER.clear();
	}

	private static void onDeath(LivingEntity entity, DamageSource source) {
		if (entity instanceof Player || !(entity.level() instanceof ServerLevel level)) {
			return;
		}
		MobProfile profile = profile(entity);
		ServerPlayer killer = source.getEntity() instanceof ServerPlayer direct ? direct
			: entity.getKillCredit() instanceof ServerPlayer credited ? credited : null;
		Map<UUID, Double> shares = Damage.shares(entity);
		try {
			DamageEvents.MOB_KILLED.invoker().killed(killer, entity, profile, shares);
		} catch (RuntimeException e) {
			CivilCraft.LOGGER.error("Mob kill listener failed", e);
		}
		Vec3 pos = entity.position();
		MobType type = MobType.byId(profile.typeId());
		double bestiaryBonus = Loot.killMagicFind(killer, entity);
		if (type != null) {
			type.drops().dropAt(level, pos, killer, bestiaryBonus);
			if (killer != null && type.xp() > 0) {
				ExperienceOrb.award(level, pos, type.xp());
			}
		} else {
			WildDrops.drop(level, entity, profile, killer, bestiaryBonus);
			if (killer != null) {
				int bonusXp = WildDrops.bonusXp(profile.level(), profile.tier());
				if (bonusXp > 0) {
					ExperienceOrb.award(level, pos, bonusXp);
				}
			}
		}
		if (profile.tier() > 0) {
			MobTiers.loot(profile.tier()).dropAt(level, pos, killer, bestiaryBonus);
			if (killer != null) {
				Coins.give(killer.getUUID(), MobTiers.coins(profile.level(), profile.tier()), Reason.MOB_KILL, MobTiers.tier(profile.tier()).name());
			}
		}
	}

	/** The colour of the motes this mob sheds, or -1 for none: its type's, else its tier's from Warlord up. */
	public static int motesOf(MobProfile profile) {
		MobType type = MobType.byId(profile.typeId());
		if (type != null && type.motes() >= 0) {
			return type.motes();
		}
		return MobTiers.tier(profile.tier()).motes();
	}

	private static void trackMotes(Mob mob, MobProfile profile) {
		int colour = motesOf(profile);
		if (colour >= 0) {
			MOTES.put(mob, colour);
		} else {
			MOTES.remove(mob);
		}
	}

	/**
	 * Gives the mob the outline its type asks for, or takes one off. An outline is drawn in the colour of the mob's
	 * team, so an outlined mob joins the team of its colour. The game takes it out again when it dies.
	 */
	private static void outline(Mob mob, @Nullable MobType type) {
		TeamColor colour = type == null ? null : type.outline();
		mob.setGlowingTag(colour != null);
		if (colour == null) {
			return;
		}
		Scoreboard scoreboard = mob.level().getScoreboard();
		String name = OUTLINE_TEAM + colour.getSerializedName();
		PlayerTeam team = scoreboard.getPlayerTeam(name);
		if (team == null) {
			team = scoreboard.addPlayerTeam(name);
			team.setColor(Optional.of(colour));
		}
		if (mob.getTeam() != team) {
			scoreboard.addPlayerToTeam(mob.getScoreboardName(), team);
		}
	}

	private static void dropOldGlowTeams(Scoreboard scoreboard) {
		for (PlayerTeam team : List.copyOf(scoreboard.getPlayerTeams())) {
			if (team.getName().startsWith(OLD_GLOW_TEAM)) {
				scoreboard.removePlayerTeam(team);
			}
		}
	}

	private static void equip(Mob mob, EquipmentSlot slot, String itemId) {
		ItemStack stack = Loot.resolve(itemId, 1);
		if (stack == null) {
			if (MISSING_EQUIPMENT.add(itemId)) {
				CivilCraft.LOGGER.warn("Mob equipment names an unknown item: {}", itemId);
			}
			return;
		}
		mob.setItemSlot(slot, stack);
		mob.setDropChance(slot, 0);
	}

	private static void setBase(LivingEntity entity, Holder<Attribute> attribute, double value) {
		AttributeInstance instance = entity.getAttribute(attribute);
		if (instance != null && instance.getBaseValue() != value) {
			instance.setBaseValue(value);
		}
	}
}
