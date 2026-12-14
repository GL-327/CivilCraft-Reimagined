package com.civilcraft.world.nemesis;

import com.civilcraft.bestiary.Bestiary;
import com.civilcraft.core.Perms;
import com.civilcraft.core.Tasks;
import com.civilcraft.core.config.Config;
import com.civilcraft.core.data.JsonStore;
import com.civilcraft.core.player.Profiles;
import com.civilcraft.core.text.Sys;
import com.civilcraft.core.text.Txt;
import com.civilcraft.economy.Coins;
import com.civilcraft.economy.Reason;
import com.civilcraft.gather.Gathering;
import com.civilcraft.items.relic.Relics;
import com.civilcraft.mobs.Family;
import com.civilcraft.mobs.Loot;
import com.civilcraft.mobs.MobProfile;
import com.civilcraft.mobs.MobTiers;
import com.civilcraft.mobs.MobType;
import com.civilcraft.mobs.Mobs;
import com.civilcraft.mobs.Motes;
import com.civilcraft.records.Records;
import com.civilcraft.skills.Skill;
import com.civilcraft.skills.Skills;
import com.civilcraft.skills.XpTable;
import com.civilcraft.slayer.Kit;
import com.civilcraft.slayer.Slayers;
import com.civilcraft.stats.PlayerStats;
import com.civilcraft.stats.Stat;
import com.civilcraft.stats.Vitals;
import com.civilcraft.stats.damage.Damage;
import com.civilcraft.stats.damage.DamageEvents;
import com.civilcraft.stats.damage.Hit;
import com.civilcraft.vfx.Sfx;
import com.civilcraft.vfx.Telegraph;
import com.civilcraft.world.boss.EventSites;
import com.civilcraft.world.capitol.Capitol;
import com.civilcraft.world.hunt.Hunt;
import com.civilcraft.settlement.Settlements;
import java.util.ArrayList;
import java.util.EnumSet;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ThreadLocalRandom;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents;
import net.fabricmc.fabric.api.entity.event.v1.ServerPlayerEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerEntityEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.minecraft.commands.Commands;
import net.minecraft.commands.arguments.EntityArgument;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.projectile.arrow.AbstractArrow;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/**
 * A hostile mob that kills a player becomes that player's Nemesis. The mob itself is retired on the spot; its record
 * (name, traits, rank, the stats it had) lives in the victim's profile, and it comes back to hunt them, with an
 * entrance, a few minutes after each death and then every twenty minutes while they play. It is not a chunk-bound
 * entity: it is rebuilt from the record each time and sent away when nobody is near it.
 */
public final class Nemeses {
	public static class Entry {
		public String owner;
		public String id;
		public int rank;
		public long created;
	}

	public static class Index {
		public List<Entry> entries = new ArrayList<>();
	}

	/** A Nemesis in the world right now. */
	private record Live(Mob mob, Grudge grudge, UUID owner, long since) {
	}

	private static final JsonStore<Index> STORE = JsonStore.open("nemeses.json", Index.class, Index::new);
	private static final String PREFIX = "nemesis_";
	private static final double[] HP = {3, 5, 8, 12, 18};
	private static final double[] DAMAGE = {1.3, 1.5, 1.8, 2.1, 2.5};
	private static final int ENTRANCE_TICKS = 40;
	private static final int RETREAT_SECONDS = 180;
	private static final long ENGAGEMENT_TICKS = 1_200;
	private static final Set<EntityType<?>> NEVER = Set.of(EntityTypes.CREEPER, EntityTypes.WITHER, EntityTypes.ENDER_DRAGON, EntityTypes.WARDEN);

	private record Engagement(UUID mob, boolean low, boolean hazard, long tick) {
		Engagement withHazard() {
			return new Engagement(mob, low, true, tick);
		}
	}

	private static final Map<UUID, Engagement> ENGAGED = new HashMap<>();
	private static final Map<String, Live> LIVE = new HashMap<>();
	private static final Map<String, Integer> UNSEEN = new HashMap<>();
	private static final java.util.Set<UUID> FIRST_HIT = new java.util.HashSet<>();

	private Nemeses() {
	}

	public static double hpMultiplier(int rank) {
		return HP[Math.clamp(rank, 1, 5) - 1];
	}

	public static double damageMultiplier(int rank) {
		return DAMAGE[Math.clamp(rank, 1, 5) - 1];
	}

	public static boolean isNemesis(LivingEntity entity) {
		return isNemesisProfile(Mobs.profile(entity));
	}

	private static boolean isNemesisProfile(MobProfile profile) {
		return profile.typeId() != null && profile.typeId().startsWith(PREFIX);
	}

	public static void init() {
		Relics.setNemesisCheck(Nemeses::isNemesis);
		Bestiary.setNemesis(Nemeses::isNemesis);
		DamageEvents.PLAYER_KILLED.register(Nemeses::onPlayerKilled);
		DamageEvents.MOB_KILLED.register(Nemeses::onNemesisKilled);
		DamageEvents.AFTER_HIT.register(Nemeses::afterHit);
		DamageEvents.BEFORE_HIT.register(Nemeses::beforeHit);
		ServerLivingEntityEvents.ALLOW_DAMAGE.register((entity, source, amount) -> {
			if (entity instanceof ServerPlayer player && ENGAGED.containsKey(player.getUUID())
				&& (source.is(DamageTypeTags.IS_FALL) || source.is(DamageTypeTags.IS_FIRE))) {
				ENGAGED.computeIfPresent(player.getUUID(), (id, e) -> e.withHazard());
			}
			return true;
		});
		ServerLivingEntityEvents.ALLOW_DEATH.register(Nemeses::survivesOnce);
		ServerPlayerEvents.LEAVE.register(player -> ENGAGED.remove(player.getUUID()));
		ServerEntityEvents.ENTITY_LOAD.register((entity, level) -> {
			if (entity instanceof AbstractArrow arrow && arrow.getOwner() instanceof Mob owner && has(owner, Trait.MARKSMAN)) {
				arrow.setDeltaMovement(arrow.getDeltaMovement().scale(1.22));
			}
		});
		ServerLifecycleEvents.SERVER_STARTED.register(server -> {
			LIVE.clear();
			ENGAGED.clear();
			Tasks.every(100, Nemeses::huntTick);
			Tasks.every(20, Nemeses::watchTick);
		});
		ServerLifecycleEvents.SERVER_STOPPING.register(server -> {
			for (String id : List.copyOf(LIVE.keySet())) {
				retire(id);
			}
		});
		CommandRegistrationCallback.EVENT.register((dispatcher, context, selection) -> dispatcher.register(Commands.literal("cca")
			.then(Commands.literal("nemesis").requires(Perms.admin())
				.then(Commands.literal("give").then(Commands.argument("player", EntityArgument.player()).executes(c -> {
					ServerPlayer target = EntityArgument.getPlayer(c, "player");
					Grudge grudge = fresh(target, ThreadLocalRandom.current());
					grudge.nextHuntAt = 0;
					c.getSource().sendSuccess(() -> Component.literal(grudge.name + " now hunts " + target.getGameProfile().name() + "."), true);
					return 1;
				})))
				.then(Commands.literal("clear").then(Commands.argument("player", EntityArgument.player()).executes(c -> {
					ServerPlayer target = EntityArgument.getPlayer(c, "player");
					NemesisData data = Profiles.of(target).get(NemesisData.KEY);
					int count = data.grudges.size();
					for (Grudge grudge : List.copyOf(data.grudges)) {
						remove(target.getUUID(), grudge);
					}
					c.getSource().sendSuccess(() -> Component.literal("Cleared " + count + " Nemesis record(s)."), true);
					return count;
				}))))));
	}

	/** The Nemeses on the server, for the sidebar and notice boards. */
	public static int count() {
		return STORE.get().entries.size();
	}

	// Death: creating and ranking up.

	private static void onPlayerKilled(ServerPlayer victim, @Nullable LivingEntity killer, DamageSource cause) {
		Engagement engagement = ENGAGED.remove(victim.getUUID());
		if (!(killer instanceof Mob mob) || !(mob instanceof Enemy) || NEVER.contains(mob.getType())) {
			return;
		}
		MobProfile profile = Mobs.profile(mob);
		if (isNemesisProfile(profile)) {
			rankUp(profile.typeId().substring(PREFIX.length()), victim, causeOf(victim, cause, engagement));
		} else if (profile.typeId() == null) {
			become(victim, mob, profile, causeOf(victim, cause, engagement));
		}
	}

	private static Trait.Cause causeOf(ServerPlayer victim, DamageSource source, @Nullable Engagement engagement) {
		ServerLevel level = victim.level();
		int others = 0;
		for (ServerPlayer player : level.players()) {
			if (player != victim && player.distanceToSqr(victim) <= 32 * 32) {
				others++;
			}
		}
		boolean valid = engagement != null && Tasks.tick() - engagement.tick() < ENGAGEMENT_TICKS;
		return new Trait.Cause(source.is(DamageTypes.MOB_ATTACK), source.is(DamageTypeTags.IS_PROJECTILE),
			valid && engagement.hazard(), valid && engagement.low(), victim.isInWater(), level.isDarkOutside(), others >= 2,
			source.is(DamageTypeTags.IS_EXPLOSION), source.is(DamageTypeTags.IS_FIRE),
			!Profiles.of(victim).get(NemesisData.KEY).grudges.isEmpty());
	}

	private static void become(ServerPlayer victim, Mob mob, MobProfile profile, Trait.Cause cause) {
		var random = ThreadLocalRandom.current();
		Trait trait = Trait.choose(cause, EnumSet.noneOf(Trait.class), random);
		Grudge grudge = new Grudge();
		grudge.id = Long.toString(random.nextLong() & 0xFFFFFFFFFFL, 36);
		grudge.entity = BuiltInRegistries.ENTITY_TYPE.getKey(mob.getType()).toString();
		grudge.family = profile.family().name();
		grudge.tier = profile.tier();
		grudge.level = profile.level();
		grudge.baseHp = profile.maxHp();
		grudge.baseDamage = Mobs.attackDamage(mob, (float) mob.getAttributeValue(Attributes.ATTACK_DAMAGE), false);
		grudge.traits.add(trait.name());
		grudge.name = Trait.name(random, trait);
		grudge.created = System.currentTimeMillis();
		grudge.nextHuntAt = grudge.created + Config.get().nemesisFirstHuntMinutes * 60_000L;
		grudge.ox = (int) mob.getX();
		grudge.oz = (int) mob.getZ();
		add(victim.getUUID(), grudge);
		if (mob.level() instanceof ServerLevel level) {
			Sfx.burst(level, mob.position().add(0, 1, 0), ParticleTypes.SOUL_FIRE_FLAME, 40, 0.1);
			Sfx.play(level, mob.position(), SoundEvents.WITHER_AMBIENT, 1.5f, 0.6f);
		}
		mob.discard();
		Sys.broadcast(grudge.name + " has taken something from " + victim.getGameProfile().name() + ". It will be back.");
		retireOverCap();
	}

	private static void rankUp(String id, ServerPlayer latestVictim, Trait.Cause cause) {
		Live live = LIVE.get(id);
		if (live == null) {
			return;
		}
		Grudge grudge = live.grudge();
		grudge.rank = Math.min(5, grudge.rank + 1);
		if (grudge.traits.size() < Trait.countFor(grudge.rank)) {
			Set<Trait> have = EnumSet.noneOf(Trait.class);
			grudge.traits.forEach(t -> have.add(Trait.valueOf(t)));
			Trait next = Trait.choose(cause, have, ThreadLocalRandom.current());
			if (next == Trait.USURPER || next != null) {
				grudge.traits.add(next.name());
			}
		}
		grudge.nextHuntAt = System.currentTimeMillis() + Config.get().nemesisHuntMinutes * 60_000L;
		Profiles.of(live.owner()).markDirty();
		syncIndex(live.owner(), grudge);
		Sys.broadcast(grudge.name + " has taken something more from " + latestVictim.getGameProfile().name() + ". Rank " + Txt.roman(grudge.rank) + ". It will be back.");
		retire(id);
	}

	private static Grudge fresh(ServerPlayer player, java.util.random.RandomGenerator random) {
		EntityType<?>[] bodies = {EntityTypes.ZOMBIE, EntityTypes.SKELETON, EntityTypes.SPIDER, EntityTypes.HUSK};
		EntityType<?> body = bodies[random.nextInt(bodies.length)];
		Trait trait = Trait.values()[random.nextInt(Trait.values().length)];
		Grudge grudge = new Grudge();
		grudge.id = Long.toString(random.nextLong() & 0xFFFFFFFFFFL, 36);
		grudge.entity = BuiltInRegistries.ENTITY_TYPE.getKey(body).toString();
		grudge.family = Family.of(body).name();
		grudge.level = 15;
		grudge.baseHp = 1_500;
		grudge.baseDamage = 150;
		grudge.traits.add(trait.name());
		grudge.name = Trait.name(random, trait);
		grudge.created = System.currentTimeMillis();
		grudge.ox = player.getBlockX();
		grudge.oz = player.getBlockZ();
		add(player.getUUID(), grudge);
		return grudge;
	}

	// Records.

	private static void add(UUID owner, Grudge grudge) {
		Profiles.of(owner).get(NemesisData.KEY).grudges.add(grudge);
		Profiles.of(owner).markDirty();
		Entry entry = new Entry();
		entry.owner = owner.toString();
		entry.id = grudge.id;
		entry.rank = grudge.rank;
		entry.created = grudge.created;
		STORE.get().entries.add(entry);
		STORE.markDirty();
	}

	private static void remove(UUID owner, Grudge grudge) {
		retire(grudge.id);
		Profiles.of(owner).get(NemesisData.KEY).grudges.remove(grudge);
		Profiles.of(owner).markDirty();
		STORE.get().entries.removeIf(e -> e.id.equals(grudge.id));
		STORE.markDirty();
	}

	private static void syncIndex(UUID owner, Grudge grudge) {
		for (Entry entry : STORE.get().entries) {
			if (entry.id.equals(grudge.id)) {
				entry.rank = grudge.rank;
			}
		}
		STORE.markDirty();
	}

	/** At most {@code nemesisCap} Nemeses: the oldest rank-I one retires when another appears. */
	private static void retireOverCap() {
		List<Entry> entries = STORE.get().entries;
		while (entries.size() > Config.get().nemesisCap) {
			Entry oldest = entries.stream().filter(e -> e.rank == 1).min(java.util.Comparator.comparingLong(e -> e.created)).orElse(null);
			if (oldest == null) {
				return;
			}
			UUID owner = UUID.fromString(oldest.owner);
			Grudge grudge = Profiles.of(owner).get(NemesisData.KEY).grudges.stream().filter(g -> g.id.equals(oldest.id)).findFirst().orElse(null);
			if (grudge != null) {
				remove(owner, grudge);
			} else {
				entries.remove(oldest);
			}
		}
	}

	// Hunting.

	private static void huntTick() {
		long now = System.currentTimeMillis();
		for (ServerPlayer player : Tasks.server().getPlayerList().getPlayers()) {
			if (player.level().dimension() != Level.OVERWORLD || player.isSpectator() || player.isCreative()) {
				continue;
			}
			for (Grudge grudge : List.copyOf(Profiles.of(player).get(NemesisData.KEY).grudges)) {
				if (now >= grudge.nextHuntAt && !LIVE.containsKey(grudge.id) && safeToHunt(player)) {
					enter(player, grudge);
				}
			}
		}
	}

	private static boolean safeToHunt(ServerPlayer player) {
		ServerLevel level = player.level();
		return Settlements.at(level, player.blockPosition()) == null
			&& Math.hypot(player.getX() - Capitol.center().getX(), player.getZ() - Capitol.center().getZ()) > Capitol.radius() + 16;
	}

	/** The entrance: a dark ring on the ground near the player, then the Nemesis steps out of it. */
	private static void enter(ServerPlayer player, Grudge grudge) {
		ServerLevel level = player.level();
		var random = level.getRandom();
		Vec3 spot = null;
		for (int i = 0; i < 8 && spot == null; i++) {
			double angle = random.nextDouble() * Math.PI * 2;
			double reach = 24 + random.nextDouble() * 12;
			spot = EventSites.ground(level, (int) (player.getX() + Math.cos(angle) * reach), (int) (player.getZ() + Math.sin(angle) * reach));
		}
		if (spot == null) {
			return;
		}
		grudge.nextHuntAt = System.currentTimeMillis() + Config.get().nemesisHuntMinutes * 60_000L;
		Profiles.of(player).markDirty();
		Vec3 at = spot;
		LIVE.put(grudge.id, new Live(null, grudge, player.getUUID(), Tasks.tick()));
		Txt.title(player, "&4&l" + grudge.name, "&7Your Nemesis, rank " + Txt.roman(grudge.rank), 5, 50, 15);
		Sfx.play(level, at, SoundEvents.WITHER_SPAWN, 1.5f, 1.4f);
		Telegraph ring = Telegraph.circle(level, at, 3, ENTRANCE_TICKS, 0x8B0000);
		ring.onFire(() -> {
			if (!LIVE.containsKey(grudge.id)) {
				return;
			}
			if (player.hasDisconnected()) {
				// The owner left during the entrance. There is nobody to fight, so it does not come.
				LIVE.remove(grudge.id);
				return;
			}
			Mob mob = build(grudge, level, at);
			if (mob == null) {
				LIVE.remove(grudge.id);
				return;
			}
			LIVE.put(grudge.id, new Live(mob, grudge, player.getUUID(), Tasks.tick()));
			Sfx.burst(level, at.add(0, 1, 0), ParticleTypes.LARGE_SMOKE, 60, 0.2);
			mob.setTarget(player);
			UNSEEN.remove(grudge.id);
		});
	}

	/** Builds the mob from its record; Warband adds three lackeys at half HP. */
	private static @Nullable Mob build(Grudge grudge, ServerLevel level, Vec3 at) {
		EntityType<?> body = BuiltInRegistries.ENTITY_TYPE.getValue(Identifier.parse(grudge.entity));
		if (!(body.create(level, net.minecraft.world.entity.EntitySpawnReason.EVENT) instanceof Mob sample)) {
			return null;
		}
		sample.discard();
		@SuppressWarnings("unchecked")
		EntityType<? extends Mob> mobType = (EntityType<? extends Mob>) body;
		String id = PREFIX + grudge.id;
		MobType type = MobType.byId(id);
		if (type == null) {
			// Hooks are added once. A grudge is built again every time it comes back, and the type is kept.
			type = MobType.define(id, mobType).every(10, Nemeses::traitTick).motes(Motes.DARK_RED);
		}
		boolean fast = grudge.traits.contains(Trait.OPPORTUNIST.name());
		type.name(grudge.name).family(Family.valueOf(grudge.family)).level(grudge.level).hp(grudge.baseHp * hpMultiplier(grudge.rank))
			.damage(grudge.baseDamage * damageMultiplier(grudge.rank) / MobTiers.tier(grudge.tier).damage()).speed(fast ? 1.3 : 1);
		Mob mob = Mobs.spawn(type, level, at, "nemesis:" + grudge.id);
		Mobs.apply(mob, new MobProfile(id, Family.valueOf(grudge.family), grudge.level, grudge.tier, grudge.baseHp * hpMultiplier(grudge.rank),
			grudge.baseDamage * damageMultiplier(grudge.rank) / MobTiers.tier(grudge.tier).damage(), 0), type);
		if (grudge.traits.contains(Trait.RIPTIDE.name())) {
			var swim = mob.getAttribute(Attributes.WATER_MOVEMENT_EFFICIENCY);
			if (swim != null) {
				swim.setBaseValue(1);
			}
		}
		if (grudge.traits.contains(Trait.WARBAND.name())) {
			for (int i = 0; i < 3; i++) {
				Mob lackey = Mobs.spawn(lackeyType(mobType), level, at.add(level.getRandom().nextDouble() * 4 - 2, 0, level.getRandom().nextDouble() * 4 - 2), "nemesis:" + grudge.id);
				double hp = MobTiers.maxHp(lackey.getMaxHealth() / 5, grudge.level, Math.max(0, grudge.tier - 2)) * 0.5;
				Mobs.apply(lackey, new MobProfile(lackeyType(mobType).id(), Family.valueOf(grudge.family), grudge.level, Math.max(0, grudge.tier - 2), hp, 0, 0), lackeyType(mobType));
				lackey.setTarget(level.getNearestPlayer(lackey, 48));
			}
		}
		return mob;
	}

	private static MobType lackeyType(EntityType<? extends Mob> body) {
		String id = "nemesis_lackey_" + BuiltInRegistries.ENTITY_TYPE.getKey(body).getPath();
		MobType type = MobType.byId(id);
		return type != null ? type : MobType.define(id, body).name("Lackey");
	}

	/** Once a second: a Nemesis nobody is near for three minutes, or whose owner left, goes away until its next hunt. */
	private static void watchTick() {
		for (var entry : List.copyOf(LIVE.entrySet())) {
			Live live = entry.getValue();
			Mob mob = live.mob();
			if (mob == null) {
				continue;
			}
			boolean gone = mob.isRemoved() || !mob.isAlive();
			boolean lonely = mob.level().getNearestPlayer(mob, 128) == null;
			if (gone || (lonely && UNSEEN.merge(entry.getKey(), 1, Integer::sum) > RETREAT_SECONDS)) {
				retire(entry.getKey());
			} else if (!lonely) {
				UNSEEN.remove(entry.getKey());
			}
		}
	}

	private static void retire(String id) {
		Live live = LIVE.remove(id);
		UNSEEN.remove(id);
		Mobs.endOwner("nemesis:" + id);
		if (live != null && live.mob() != null) {
			FIRST_HIT.remove(live.mob().getUUID());
			SPENT.remove(live.mob().getUUID());
			live.mob().discard();
		}
	}

	// Traits in play.

	private static boolean has(LivingEntity mob, Trait trait) {
		Live live = liveOf(mob);
		return live != null && live.grudge().traits.contains(trait.name());
	}

	private static @Nullable Live liveOf(LivingEntity entity) {
		MobProfile profile = Mobs.profile(entity);
		return isNemesisProfile(profile) ? LIVE.get(profile.typeId().substring(PREFIX.length())) : null;
	}

	private static void traitTick(Mob mob) {
		Live live = liveOf(mob);
		if (live == null || !(mob.level() instanceof ServerLevel level)) {
			return;
		}
		Grudge grudge = live.grudge();
		double hp = Vitals.hp(mob);
		double max = Vitals.maxHp(mob);
		boolean night = level.isDarkOutside();
		long second = mob.tickCount / 20;
		boolean tickOfSecond = mob.tickCount % 20 < 10;
		LivingEntity target = mob.getTarget();
		if (grudge.traits.contains(Trait.STALKER.name())) {
			boolean far = target == null || target.distanceToSqr(mob) > 16 * 16;
			if (far) {
				mob.addEffect(new MobEffectInstance(MobEffects.INVISIBILITY, 30, 0, false, false));
			}
		}
		if (grudge.traits.contains(Trait.MARKSMAN.name()) && target != null && target.distanceToSqr(mob) < 8 * 8) {
			Vec3 away = mob.position().subtract(target.position()).normalize().scale(6).add(mob.position());
			mob.getNavigation().moveTo(away.x, away.y, away.z, 1.1);
		}
		if (!tickOfSecond) {
			return;
		}
		if (grudge.traits.contains(Trait.NIGHTBORN.name()) && night) {
			Damage.heal(mob, max * 0.02);
		}
		if (grudge.rank >= 5 && target == null) {
			Damage.heal(mob, max * 0.01);
		}
		if (grudge.traits.contains(Trait.ASHEN.name())) {
			mob.clearFire();
			Sfx.circle(level, mob.position().add(0, 0.3, 0), 3, ParticleTypes.FLAME, 16);
			for (ServerPlayer player : level.players()) {
				if (player.distanceToSqr(mob) <= 9) {
					Damage.deal(player, mob, Hit.mob(share(player, 5)).knockback(0).ignoringIFrames());
				}
			}
		}
		if (grudge.traits.contains(Trait.VOLATILE.name()) && hp < max * 0.1 && !FIRST_HIT.contains(mob.getUUID())) {
			FIRST_HIT.add(mob.getUUID());
			Vec3 at = mob.position();
			Telegraph fuse = Telegraph.circle(level, at, 5, 30, 0xFF3322);
			fuse.onFire(() -> {
				Sfx.burst(level, at.add(0, 1, 0), ParticleTypes.EXPLOSION, 6, 0.3);
				for (ServerPlayer player : level.players()) {
					if (fuse.contains(player.position())) {
						Damage.deal(player, mob, Hit.mob(share(player, 45)).knockback(0));
					}
				}
			});
		}
	}

	/** Raw damage that takes {@code percent} of this player's own max HP after their defense. */
	private static double share(ServerPlayer player, double percent) {
		return percent * Vitals.maxHp(player) * (1 + PlayerStats.get(player, Stat.DEFENSE) / 100) / 100;
	}

	private static void beforeHit(com.civilcraft.stats.damage.Strike strike) {
		LivingEntity victim = strike.victim();
		if (strike.kind() == Hit.Kind.ENVIRONMENT && isNemesis(victim)) {
			strike.multiply(0);
			return;
		}
		if (!(strike.attacker() instanceof Mob mob) || !(victim instanceof ServerPlayer)) {
			return;
		}
		Live live = liveOf(mob);
		if (live == null) {
			return;
		}
		List<String> traits = live.grudge().traits;
		if (traits.contains(Trait.BRUTE.name())) {
			strike.multiply(1.3);
		}
		if (traits.contains(Trait.NIGHTBORN.name()) && mob.level().isDarkOutside()) {
			strike.multiply(1.25);
		}
		if (traits.contains(Trait.STALKER.name()) && mob.isInvisible()) {
			strike.multiply(1.5);
			mob.removeEffect(MobEffects.INVISIBILITY);
		}
	}

	private static void afterHit(LivingEntity victim, @Nullable Entity attacker, double amount, boolean crit, Hit.Kind kind) {
		if (!(victim instanceof ServerPlayer player) || !(attacker instanceof Mob mob) || !(mob instanceof Enemy)) {
			return;
		}
		ENGAGED.merge(player.getUUID(), new Engagement(mob.getUUID(), (Vitals.hp(player) + amount) / Vitals.maxHp(player) < 0.3, false, Tasks.tick()),
			(old, now) -> old.mob().equals(now.mob()) && Tasks.tick() - old.tick() < ENGAGEMENT_TICKS ? old : now);
		Live live = liveOf(mob);
		if (live == null) {
			return;
		}
		List<String> traits = live.grudge().traits;
		if (traits.contains(Trait.BRUTE.name())) {
			Damage.knockback(player, mob.position(), Kit.blocks(4));
		}
		if (traits.contains(Trait.OPPORTUNIST.name())) {
			Damage.knockback(player, mob.position().add(ledge(player).scale(-1)), 0.8);
		}
		if (traits.contains(Trait.RIPTIDE.name()) && (player.isInWater() || mob.isInWater())) {
			player.setDeltaMovement(player.getDeltaMovement().add(0, -0.9, 0));
			player.needsSync = true;
		}
	}

	/** The way to the nearest drop of three blocks or more around a player, or away from nothing in particular. */
	private static Vec3 ledge(ServerPlayer player) {
		ServerLevel level = player.level();
		Vec3 best = Vec3.ZERO;
		double bestDepth = 0;
		for (int i = 0; i < 8; i++) {
			Vec3 dir = new Vec3(Math.cos(Math.PI / 4 * i), 0, Math.sin(Math.PI / 4 * i));
			net.minecraft.core.BlockPos probe = net.minecraft.core.BlockPos.containing(player.position().add(dir.scale(3)));
			int depth = 0;
			while (depth < 8 && level.getBlockState(probe.below(depth + 1)).isAir()) {
				depth++;
			}
			if (depth >= 3 && depth > bestDepth) {
				bestDepth = depth;
				best = dir;
			}
		}
		return best;
	}

	/** Volatile survives its first death with 30% HP. */
	private static boolean survivesOnce(LivingEntity entity, DamageSource source, float amount) {
		if (entity instanceof Mob mob && has(mob, Trait.VOLATILE) && FIRST_HIT.contains(mob.getUUID()) && !SPENT.contains(mob.getUUID())) {
			SPENT.add(mob.getUUID());
			mob.setHealth(mob.getMaxHealth() * 0.3f);
			return false;
		}
		return true;
	}

	private static final java.util.Set<UUID> SPENT = new java.util.HashSet<>();

	// Rewards.

	private static void onNemesisKilled(@Nullable ServerPlayer killer, LivingEntity mob, MobProfile profile, Map<UUID, Double> shares) {
		if (!isNemesisProfile(profile)) {
			return;
		}
		String id = profile.typeId().substring(PREFIX.length());
		Live live = LIVE.get(id);
		if (live == null) {
			return;
		}
		Grudge grudge = live.grudge();
		int rank = grudge.rank;
		FIRST_HIT.remove(mob.getUUID());
		SPENT.remove(mob.getUUID());
		shares.forEach((player, share) -> {
			ServerPlayer winner = Tasks.server().getPlayerList().getPlayer(player);
			if (winner == null || share < 0.1) {
				return;
			}
			boolean vengeance = winner.getUUID().equals(live.owner()) && killer != null && killer.getUUID().equals(player);
			pay(winner, rank, share, vengeance);
			Records.nemesisKill(winner);
		});
		Hunt.nemesisKilled(rank, shares);
		Sys.broadcast(grudge.name + " dispersed. Rank " + Txt.roman(rank) + ".");
		remove(live.owner(), grudge);
	}

	private static void pay(ServerPlayer player, int rank, double share, boolean vengeance) {
		double mf = 1 + PlayerStats.get(player, Stat.MAGIC_FIND) / 100;
		var random = ThreadLocalRandom.current();
		give(player, "nemesis_sigil", rank * (vengeance ? 2 : 1));
		long coins = Math.round(5_000.0 * rank * rank * share);
		Coins.give(player.getUUID(), coins, Reason.MOB_KILL, "Nemesis");
		Skills.addXp(player, Skill.COMBAT, XpTable.nemesis(rank));
		if (rank >= 3 && random.nextDouble() < 0.05 * mf) {
			give(player, "pet_omen_raven", 1);
		}
		if (rank >= 3 && random.nextDouble() < 0.10 * mf) {
			give(player, Slayers.book("grudgekeeper", 3), 1);
		}
		if (rank >= 4 && random.nextDouble() < 0.08 * mf) {
			give(player, Slayers.book("executioner", 5), 1);
		}
		Txt.send(player, (vengeance ? "&cVengeance! " : "&6") + "Nemesis slain: &7" + Txt.num(coins) + " coins");
	}

	private static void give(ServerPlayer player, String item, int count) {
		ItemStack stack = Loot.resolve(item, count);
		if (stack != null) {
			Gathering.give(player, stack);
		}
	}
}
