package com.civilcraft.world.end;

import com.civilcraft.core.Tasks;
import com.civilcraft.core.config.Config;
import com.civilcraft.core.text.Txt;
import com.civilcraft.level.PlayerLevels;
import com.civilcraft.mobs.Loot;
import com.civilcraft.mobs.MobProfile;
import com.civilcraft.mobs.MobTiers;
import com.civilcraft.mobs.MobType;
import com.civilcraft.mobs.Mobs;
import com.civilcraft.mobs.Motes;
import com.civilcraft.mobs.SpawnLevel;
import com.civilcraft.mobs.WildDrops;
import com.civilcraft.stats.Mana;
import com.civilcraft.stats.damage.Damage;
import com.civilcraft.stats.damage.DamageEvents;
import com.civilcraft.stats.damage.Hit;
import com.civilcraft.vfx.Sfx;
import com.civilcraft.vfx.Shockwave;
import com.civilcraft.vfx.Telegraph;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import java.util.function.Consumer;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.protocol.game.ClientboundSetEntityMotionPacket;
import net.minecraft.server.level.ServerBossEvent;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.BossEvent;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/**
 * What lives in the End. Every hostile mob that spawns there is stronger than the same mob above, and about one in eight is
 * marked: it sheds motes, it has a name and it has one thing it does that the plain kind does not, always marked first.
 * They drop what the End gear is made from. The Voidwright only comes when it is called and drops the rest.
 */
public final class EndMobs {
	static final double LEVEL_FACTOR = 1.7;
	static final int LEVEL_BONUS = 6;
	static final double MARKED_CHANCE = 0.12;
	private static final double MARKED_HP = 2.5;
	private static final double WRIGHT_HP = 16;
	private static final int WRIGHT_HELPERS = 3;
	private static final String WRIGHT_OWNER = "voidwright:";

	private static final Map<EntityType<?>, MobType> MARKED = new HashMap<>();
	private static final MobType GAPWALKER = marked("end_gapwalker", "Gapwalker", EntityTypes.ENDERMAN, Motes.DARK_AQUA, "hollow_shard", 70, EndMobs::stepThrough);
	private static final MobType VOIDWRIGHT = MobType.define("end_voidwright", EntityTypes.ENDERMAN).name("The Voidwright").scale(2.4).motes(Motes.RED)
		.drops(Loot.of(Loot.drop("wrights_nail", 1, 2, 1.0), Loot.drop("hollow_shard", 14, 26, 1.0), Loot.drop("anchor_bolt", 6, 12, 1.0),
			Loot.drop("seam_glass", 2, 4, 1.0)))
		.xp(500)
		.every(10, EndMobs::wrightBar).every(80, EndMobs::rift).every(150, EndMobs::tether).every(210, EndMobs::sunder).every(260, EndMobs::raise);

	static {
		marked("end_lampbearer", "Lampbearer", EntityTypes.SHULKER, Motes.YELLOW, "anchor_bolt", 100, EndMobs::lamp);
		marked("end_threadmite", "Threadmite", EntityTypes.ENDERMITE, Motes.DARK_PURPLE, "hollow_shard", 60, EndMobs::unpick);
	}

	private record Fight(Mob mob, ServerBossEvent bar, String owner) {
	}

	private static final Map<UUID, Fight> FIGHTS = new HashMap<>();

	private EndMobs() {
	}

	static void init() {
		Mobs.onWildRolled(EndMobs::rolled);
		DamageEvents.MOB_KILLED.register(EndMobs::killed);
		ServerLifecycleEvents.SERVER_STARTED.register(server -> Tasks.every(100, EndMobs::tidy));
		ServerLifecycleEvents.SERVER_STOPPED.register(server -> FIGHTS.clear());
	}

	private static MobType marked(String id, String name, EntityType<? extends Mob> entity, int motes, String drop, int period, Consumer<Mob> move) {
		MobType type = MobType.define(id, entity).name(name).motes(motes).xp(60)
			.drops(Loot.of(Loot.drop(drop, 2, 5, 1.0), Loot.drop("anchor_bolt", 1, 2, 0.5), Loot.drop("chorus_pith", 1, 3, 0.6)))
			.every(period, move);
		MARKED.put(entity, type);
		return type;
	}

	/** The level a mob has in the End, from the level it rolled. */
	static int endLevel(int rolled) {
		return Math.clamp((int) Math.round(rolled * LEVEL_FACTOR) + LEVEL_BONUS, 1, SpawnLevel.MAX_LEVEL);
	}

	private static void rolled(Mob mob, ServerLevel level) {
		MobProfile old = Mobs.storedProfile(mob);
		if (level.dimension() != Level.END || !End.enabled() || old == null || old.typeId() != null || mob.getType() == EntityTypes.ENDER_DRAGON) {
			return;
		}
		int mobLevel = endLevel(old.level());
		MobType type = mob.getRandom().nextDouble() < MARKED_CHANCE ? MARKED.get(mob.getType()) : null;
		double hp = MobTiers.maxHp(Mobs.baseVanillaHealth(mob), mobLevel, old.tier()) * (type == null ? 1 : MARKED_HP);
		Mobs.apply(mob, new MobProfile(type == null ? null : type.id(), old.family(), mobLevel, old.tier(), hp, 0, 0), type);
	}

	/** A Gapwalker for the dragon fight to put out, owned by {@code owner} so it goes when the fight does. */
	static Mob gapwalker(ServerLevel level, Vec3 at, String owner, int mobLevel) {
		Mob mob = Mobs.spawn(GAPWALKER, level, at, owner);
		Mobs.apply(mob, new MobProfile(GAPWALKER.id(), Mobs.profile(mob).family(), mobLevel, 0, MobTiers.maxHp(Mobs.baseVanillaHealth(mob), mobLevel, 0), 0, 0), GAPWALKER);
		return mob;
	}

	private static void killed(@Nullable ServerPlayer killer, LivingEntity mob, MobProfile profile, Map<UUID, Double> shares) {
		if (profile.typeId() != null && profile.typeId().equals(VOIDWRIGHT.id())) {
			Fight fight = FIGHTS.remove(mob.getUUID());
			if (fight != null) {
				fight.bar.removeAllPlayers();
				Mobs.endOwner(fight.owner);
			}
			return;
		}
		if (killer == null || profile.typeId() != null || !(mob.level() instanceof ServerLevel level) || level.dimension() != Level.END || !End.enabled()) {
			return;
		}
		EntityType<?> type = mob.getType();
		String drop = type == EntityTypes.ENDERMAN || type == EntityTypes.ENDERMITE ? "hollow_shard" : type == EntityTypes.SHULKER ? "anchor_bolt" : null;
		if (drop == null) {
			return;
		}
		int most = Math.max(1, WildDrops.countScale(profile.level(), profile.tier()));
		Loot.dynamic(Loot.scaled(drop, 1, most, 0.4), Loot.rare("seam_glass", Math.min(0.3, 0.03 + profile.tier() * 0.05)))
			.dropAt(level, mob.position(), killer, 0);
	}

	// What the marked ones do

	private static @Nullable ServerPlayer prey(Mob mob, double range) {
		return mob.getTarget() instanceof ServerPlayer player && End.exposed(player) && player.distanceToSqr(mob) <= range * range ? player : null;
	}

	private static double blow(Mob mob, double factor) {
		return Mobs.attackDamage(mob, 5f, false) * factor;
	}

	/** Marks a circle, and when the mark runs out hits every exposed player still in it. A mob that died meanwhile hits nobody. */
	private static void mark(Mob mob, Vec3 at, double radius, int ticks, int colour, double factor, Runnable show, Consumer<ServerPlayer> also) {
		ServerLevel level = (ServerLevel) mob.level();
		Telegraph.circle(level, at, radius, ticks, colour).onFire(() -> {
			if (!mob.isAlive()) {
				return;
			}
			show.run();
			for (ServerPlayer hit : level.players()) {
				if (End.exposed(hit) && hit.position().distanceToSqr(at) <= radius * radius) {
					Damage.deal(hit, mob, Hit.mob(blow(mob, factor)));
					also.accept(hit);
				}
			}
		});
	}

	/** Gapwalker: marks a gap under its target and steps into it. */
	private static void stepThrough(Mob mob) {
		ServerPlayer prey = prey(mob, 22);
		if (prey == null) {
			return;
		}
		ServerLevel level = (ServerLevel) mob.level();
		Vec3 at = prey.position();
		mark(mob, at, 2.5, 26, 0x8A4AD0, 1.6, () -> {
			BlockPos spot = BlockPos.containing(at);
			if (level.getBlockState(spot).isAir() && level.getBlockState(spot.above()).isAir()) {
				Sfx.burst(level, mob.position().add(0, 1.5, 0), ParticleTypes.PORTAL, 20, 0.4);
				mob.teleportTo(at.x, at.y, at.z);
			}
			Sfx.burst(level, at.add(0, 0.5, 0), ParticleTypes.REVERSE_PORTAL, 24, 0.3);
			Sfx.play(level, at, SoundEvents.ENDERMAN_TELEPORT, 0.9f, 0.7f);
		}, hit -> Thinning.add(hit, 10));
	}

	/** Lampbearer: a lamp is laid and everything near it is drawn in. */
	private static void lamp(Mob mob) {
		ServerPlayer prey = prey(mob, 18);
		if (prey == null) {
			return;
		}
		ServerLevel level = (ServerLevel) mob.level();
		Vec3 centre = mob.position();
		mark(mob, centre, 5, 30, 0xE0C040, 1.2, () -> {
			Sfx.sphere(level, centre.add(0, 1, 0), 4, ParticleTypes.END_ROD, 40);
			Sfx.play(level, centre, SoundEvents.SHULKER_SHOOT, 0.9f, 0.6f);
		}, hit -> {
			Vec3 in = centre.subtract(hit.position()).multiply(1, 0, 1);
			if (in.lengthSqr() > 1e-4) {
				Vec3 dir = in.normalize();
				hit.setDeltaMovement(hit.getDeltaMovement().add(dir.x * 1.1, 0.25, dir.z * 1.1));
				hit.connection.send(new ClientboundSetEntityMotionPacket(hit));
			}
			hit.addEffect(new MobEffectInstance(MobEffects.SLOWNESS, 60, 1));
			Thinning.add(hit, 8);
		});
	}

	/** Threadmite: unpicks the ground under its target, slowing it and drawing off a third of its mana. */
	private static void unpick(Mob mob) {
		ServerPlayer prey = prey(mob, 14);
		if (prey == null) {
			return;
		}
		ServerLevel level = (ServerLevel) mob.level();
		Vec3 at = prey.position();
		mark(mob, at, 2, 18, 0xB070F0, 1.0, () -> Sfx.sphere(level, at.add(0, 0.8, 0), 1.8, ParticleTypes.PORTAL, 24), hit -> {
			hit.addEffect(new MobEffectInstance(MobEffects.SLOWNESS, 60, 2));
			Mana.spend(hit, Mana.current(hit) / 3);
		});
	}

	// The Voidwright

	/**
	 * Calls the Voidwright to a player in the End, a few blocks in front of them. Its level is twice theirs and never under 30.
	 * False, with a word on the action bar, when it cannot come.
	 */
	public static boolean summon(ServerPlayer player) {
		if (!End.in(player)) {
			Txt.actionBar(player, "&cIt only answers out in the unpoured.");
			return false;
		}
		String owner = WRIGHT_OWNER + player.getUUID();
		if (!Mobs.ownedBy(owner).isEmpty()) {
			Txt.actionBar(player, "&cIt has already come for you.");
			return false;
		}
		ServerLevel level = player.level();
		Vec3 look = player.getLookAngle().multiply(1, 0, 1).normalize();
		Vec3 at = player.position().add(look.scale(7)).add(0, 1, 0);
		int mobLevel = Math.clamp(PlayerLevels.level(player) * 2, 30, SpawnLevel.MAX_LEVEL);
		Mob mob = Mobs.spawn(VOIDWRIGHT, level, at, owner);
		double hp = MobTiers.maxHp(Mobs.baseVanillaHealth(mob), mobLevel, 0) * WRIGHT_HP * Config.get().bossHealthMultiplier;
		Mobs.apply(mob, new MobProfile(VOIDWRIGHT.id(), Mobs.profile(mob).family(), mobLevel, 0, hp, 0, 0), VOIDWRIGHT);
		mob.setPersistenceRequired();
		mob.setTarget(player);
		FIGHTS.put(mob.getUUID(), new Fight(mob,
			new ServerBossEvent(UUID.randomUUID(), Txt.of("&5&lThe Voidwright"), BossEvent.BossBarColor.PURPLE, BossEvent.BossBarOverlay.NOTCHED_10), owner));
		Sfx.sphere(level, at, 2.5, ParticleTypes.PORTAL, 80);
		Sfx.play(level, at, SoundEvents.ENDERMAN_SCREAM, 1.2f, 0.4f);
		for (ServerPlayer near : level.players()) {
			if (near.distanceToSqr(mob) < 64 * 64) {
				Txt.send(near, "&5&lThe Voidwright &7has come to see who called. &8(Lv " + mobLevel + ")");
			}
		}
		return true;
	}

	private static @Nullable Fight fight(Mob mob) {
		return FIGHTS.get(mob.getUUID());
	}

	private static void wrightBar(Mob mob) {
		Fight fight = fight(mob);
		if (fight == null) {
			return;
		}
		fight.bar.setProgress(Math.clamp(mob.getHealth() / mob.getMaxHealth(), 0f, 1f));
		for (ServerPlayer player : ((ServerLevel) mob.level()).players()) {
			if (player.distanceToSqr(mob) < 48 * 48) {
				fight.bar.addPlayer(player);
			} else {
				fight.bar.removePlayer(player);
			}
		}
	}

	private static @Nullable ServerPlayer nearest(Mob mob, double range) {
		ServerPlayer best = null;
		for (ServerPlayer player : ((ServerLevel) mob.level()).players()) {
			if (End.exposed(player) && player.distanceToSqr(mob) <= range * range && (best == null || player.distanceToSqr(mob) < best.distanceToSqr(mob))) {
				best = player;
			}
		}
		return best;
	}

	/** Rift: a ring of ground comes apart under each player in reach. */
	private static void rift(Mob mob) {
		for (ServerPlayer player : ((ServerLevel) mob.level()).players()) {
			if (End.exposed(player) && player.distanceToSqr(mob) < 30 * 30) {
				ServerLevel level = (ServerLevel) mob.level();
				Vec3 at = player.position();
				mark(mob, at, 3, 28, 0xB060FF, 1.6, () -> {
					Shockwave.ring(level, at, 3, Shockwave.Options.DEFAULT);
					Sfx.play(level, at, SoundEvents.GENERIC_EXPLODE.value(), 0.7f, 1.3f);
				}, hit -> Thinning.add(hit, 8));
			}
		}
	}

	/** Tether: a line to its target, then the target is dragged along it. */
	private static void tether(Mob mob) {
		ServerPlayer prey = nearest(mob, 28);
		if (prey == null) {
			return;
		}
		ServerLevel level = (ServerLevel) mob.level();
		Vec3 from = mob.position();
		Telegraph lane = Telegraph.line(level, from, prey.position(), 1.8, 22, 0xD070E0);
		lane.onFire(() -> {
			if (!mob.isAlive()) {
				return;
			}
			Sfx.line(level, from.add(0, 1.5, 0), prey.position().add(0, 1, 0), ParticleTypes.PORTAL, 0.5);
			for (ServerPlayer hit : level.players()) {
				if (End.exposed(hit) && lane.contains(hit.position())) {
					Damage.deal(hit, mob, Hit.mob(blow(mob, 1.4)));
					Vec3 in = from.subtract(hit.position()).multiply(1, 0, 1).normalize();
					hit.setDeltaMovement(hit.getDeltaMovement().add(in.x * 1.5, 0.3, in.z * 1.5));
					hit.connection.send(new ClientboundSetEntityMotionPacket(hit));
				}
			}
			Sfx.play(level, from, SoundEvents.ENDERMAN_STARE, 1f, 0.6f);
		});
	}

	/** Sunder: three lanes fanned toward the nearest player, five once it is under two fifths of its health. */
	private static void sunder(Mob mob) {
		ServerPlayer prey = nearest(mob, 30);
		if (prey == null) {
			return;
		}
		ServerLevel level = (ServerLevel) mob.level();
		Vec3 from = mob.position();
		Vec3 dir = prey.position().subtract(from).multiply(1, 0, 1).normalize();
		int lanes = mob.getHealth() < mob.getMaxHealth() * 0.4f ? 5 : 3;
		for (int i = 0; i < lanes; i++) {
			Vec3 turned = dir.yRot((float) Math.toRadians((i - (lanes - 1) / 2.0) * 22));
			Vec3 start = new Vec3(from.x, prey.getY(), from.z);
			Telegraph lane = Telegraph.line(level, start, start.add(turned.scale(16)), 2, 24, 0x9A5AFF);
			lane.onFire(() -> {
				if (!mob.isAlive()) {
					return;
				}
				Sfx.line(level, start.add(0, 0.3, 0), start.add(turned.scale(16)).add(0, 0.3, 0), ParticleTypes.REVERSE_PORTAL, 0.5);
				for (ServerPlayer hit : level.players()) {
					if (End.exposed(hit) && lane.contains(hit.position())) {
						Damage.deal(hit, mob, Hit.mob(blow(mob, 1.8)));
						Thinning.add(hit, 8);
					}
				}
			});
		}
		Sfx.play(level, from, SoundEvents.ENDERMAN_SCREAM, 1f, 0.5f);
	}

	/** Raise: two Gapwalkers are built at its side, unless three or more are still about. */
	private static void raise(Mob mob) {
		Fight fight = fight(mob);
		if (fight == null || Mobs.ownedBy(fight.owner).size() > WRIGHT_HELPERS) {
			return;
		}
		ServerLevel level = (ServerLevel) mob.level();
		int helperLevel = Math.max(1, Mobs.profile(mob).level() - 5);
		for (int i = 0; i < 2; i++) {
			Vec3 at = mob.position().add(i == 0 ? 2.5 : -2.5, 0.5, 0);
			Mob helper = gapwalker(level, at, fight.owner, helperLevel);
			helper.setTarget(mob.getTarget());
			Sfx.burst(level, at.add(0, 0.5, 0), ParticleTypes.PORTAL, 20, 0.2);
		}
		Sfx.play(level, mob.position(), SoundEvents.ENDERMAN_TELEPORT, 1f, 0.5f);
	}

	private static void tidy() {
		FIGHTS.values().removeIf(fight -> {
			if (fight.mob.isAlive() && !fight.mob.isRemoved()) {
				return false;
			}
			fight.bar.removeAllPlayers();
			Mobs.endOwner(fight.owner);
			return true;
		});
	}

}
