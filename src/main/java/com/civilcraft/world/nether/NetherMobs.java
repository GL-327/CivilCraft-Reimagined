package com.civilcraft.world.nether;

import com.civilcraft.core.Tasks;
import com.civilcraft.core.config.Config;
import com.civilcraft.core.text.Txt;
import com.civilcraft.level.PlayerLevels;
import com.civilcraft.mobs.Loot;
import com.civilcraft.mobs.MobProfile;
import com.civilcraft.mobs.MobTiers;
import com.civilcraft.mobs.MobType;
import com.civilcraft.mobs.Mobs;
import com.civilcraft.mobs.SpawnLevel;
import com.civilcraft.mobs.WildDrops;
import com.civilcraft.stats.Mana;
import com.civilcraft.stats.damage.Damage;
import com.civilcraft.stats.damage.DamageEvents;
import com.civilcraft.stats.damage.Hit;
import com.civilcraft.vfx.Meteor;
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
import net.minecraft.util.RandomSource;
import net.minecraft.world.BossEvent;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.scores.TeamColor;
import org.jspecify.annotations.Nullable;

/**
 * What lives in the Nether. Every hostile mob that spawns there is a good deal stronger than the same mob above, and
 * about one in eight is marked: it glows, it has a name and it has one thing it does that the plain kind does not.
 * Each of those marks the ground before it lands, the same way the hazards do. All of them drop what the nether gear
 * is made from, and the Stoker, which only comes when it is called, drops the rest.
 */
public final class NetherMobs {
	/** A nether mob's level against the level it would have had above ground. */
	static final double LEVEL_FACTOR = 1.5;
	static final int LEVEL_BONUS = 3;
	static final double MARKED_CHANCE = 0.12;
	private static final double MARKED_HP = 2.5;
	private static final double STOKER_HP = 14;
	private static final int STOKER_HELPERS = 3;
	private static final String STOKER_OWNER = "stoker:";

	private static final Map<EntityType<?>, MobType> MARKED = new HashMap<>();
	private static final MobType KILN_BLAZE = marked("nether_kiln_blaze", "Kiln Blaze", EntityTypes.BLAZE, TeamColor.GOLD, "kiln_scale", 80, NetherMobs::flare);
	private static final MobType STOKER = MobType.define("nether_stoker", EntityTypes.BLAZE).name("The Stoker").scale(2.2).glow(TeamColor.RED)
		.drops(Loot.of(Loot.drop("kiln_heart", 1, 2, 1.0), Loot.drop("furnace_core", 4, 8, 1.0), Loot.drop("kiln_scale", 12, 24, 1.0), Loot.drop("soul_ash", 8, 16, 1.0)))
		.xp(400)
		.every(10, NetherMobs::stokerBar).every(20, NetherMobs::stokerAura).every(90, NetherMobs::rake).every(170, NetherMobs::caveIn)
		.every(240, NetherMobs::stoke);

	static {
		marked("nether_ash_marshal", "Ash Marshal", EntityTypes.WITHER_SKELETON, TeamColor.DARK_GRAY, "soul_ash", 60, NetherMobs::lunge);
		marked("nether_slag_heart", "Slag Heart", EntityTypes.MAGMA_CUBE, TeamColor.RED, "kiln_scale", 50, NetherMobs::slam);
		marked("nether_razorback", "Razorback", EntityTypes.HOGLIN, TeamColor.DARK_RED, "razor_tusk", 70, NetherMobs::charge);
		marked("nether_pyre_ghast", "Pyre Ghast", EntityTypes.GHAST, TeamColor.GOLD, "soul_ash", 110, NetherMobs::barrage);
		marked("nether_warp_stalker", "Warp Stalker", EntityTypes.ENDERMAN, TeamColor.DARK_AQUA, "warp_filament", 70, NetherMobs::stalk);
		marked("nether_soul_archer", "Soul Archer", EntityTypes.SKELETON, TeamColor.AQUA, "soul_ash", 60, NetherMobs::snare);
		marked("nether_enforcer", "Bastion Enforcer", EntityTypes.PIGLIN_BRUTE, TeamColor.YELLOW, "razor_tusk", 100, NetherMobs::rally);
	}

	/** A Stoker that is out, the bar over it and the owner key its helpers share. */
	private record Fight(Mob mob, ServerBossEvent bar, String owner) {
	}

	private static final Map<UUID, Fight> FIGHTS = new HashMap<>();

	private NetherMobs() {
	}

	static void init() {
		Mobs.onWildRolled(NetherMobs::rolled);
		DamageEvents.MOB_KILLED.register(NetherMobs::killed);
		ServerLifecycleEvents.SERVER_STARTED.register(server -> Tasks.every(100, NetherMobs::tidy));
		ServerLifecycleEvents.SERVER_STOPPED.register(server -> FIGHTS.clear());
	}

	private static MobType marked(String id, String name, EntityType<? extends Mob> entity, TeamColor glow, String drop, int period, Consumer<Mob> move) {
		MobType type = MobType.define(id, entity).name(name).glow(glow).xp(40)
			.drops(Loot.of(Loot.drop(drop, 2, 5, 1.0), Loot.drop("furnace_core", 1, 2, 0.7), Loot.drop("ember_cinder", 1, 3, 0.6)))
			.every(period, move);
		MARKED.put(entity, type);
		return type;
	}

	/** The level a mob has in the Nether, from the level it rolled. */
	static int netherLevel(int rolled) {
		return Math.clamp((int) Math.round(rolled * LEVEL_FACTOR) + LEVEL_BONUS, 1, SpawnLevel.MAX_LEVEL);
	}

	/** Runs when a wild mob has just been given its level: in the Nether it is given a higher one, and now and then a mark. */
	private static void rolled(Mob mob, ServerLevel level) {
		MobProfile old = Mobs.storedProfile(mob);
		if (level.dimension() != Level.NETHER || !Config.get().netherChallenge || old == null || old.typeId() != null) {
			return;
		}
		int mobLevel = netherLevel(old.level());
		MobType type = mob.getRandom().nextDouble() < MARKED_CHANCE ? MARKED.get(mob.getType()) : null;
		double hp = MobTiers.maxHp(Mobs.baseVanillaHealth(mob), mobLevel, old.tier()) * (type == null ? 1 : MARKED_HP);
		Mobs.apply(mob, new MobProfile(type == null ? null : type.id(), old.family(), mobLevel, old.tier(), hp, 0, 0), type);
	}

	/** Plain nether mobs drop the batch's materials too, by what they are. The marked ones and the Stoker have their own tables. */
	private static void killed(@Nullable ServerPlayer killer, LivingEntity mob, MobProfile profile, Map<UUID, Double> shares) {
		if (profile.typeId() != null && profile.typeId().equals(STOKER.id())) {
			Fight fight = FIGHTS.remove(mob.getUUID());
			if (fight != null) {
				fight.bar.removeAllPlayers();
				Mobs.endOwner(fight.owner);
			}
			return;
		}
		if (killer == null || profile.typeId() != null || !(mob.level() instanceof ServerLevel level) || level.dimension() != Level.NETHER) {
			return;
		}
		EntityType<?> type = mob.getType();
		String drop = type == EntityTypes.BLAZE || type == EntityTypes.MAGMA_CUBE ? "kiln_scale"
			: type == EntityTypes.WITHER_SKELETON || type == EntityTypes.SKELETON || type == EntityTypes.GHAST ? "soul_ash"
			: type == EntityTypes.ENDERMAN ? "warp_filament"
			: type == EntityTypes.HOGLIN || type == EntityTypes.ZOGLIN || type == EntityTypes.PIGLIN || type == EntityTypes.PIGLIN_BRUTE
				|| type == EntityTypes.ZOMBIFIED_PIGLIN ? "razor_tusk" : null;
		if (drop == null) {
			return;
		}
		int most = Math.max(1, WildDrops.countScale(profile.level(), profile.tier()));
		Loot.dynamic(Loot.scaled(drop, 1, most, 0.4), Loot.rare("furnace_core", Math.min(0.3, 0.03 + profile.tier() * 0.05)))
			.dropAt(level, mob.position(), killer, 0);
	}

	// What the marked ones do

	private static @Nullable ServerPlayer prey(Mob mob, double range) {
		return mob.getTarget() instanceof ServerPlayer player && Nether.exposed(player) && player.distanceToSqr(mob) <= range * range ? player : null;
	}

	/** What one blow of this mob is worth, in HP before Defense. */
	private static double blow(Mob mob, double factor) {
		return Mobs.attackDamage(mob, 5f, false) * factor;
	}

	/** Marks a circle, and when the mark runs out hits every exposed player still in it. A mob that died meanwhile hits nobody. */
	private static void scorch(Mob mob, Vec3 at, double radius, int ticks, int colour, double factor, Runnable show, Consumer<ServerPlayer> also) {
		ServerLevel level = (ServerLevel) mob.level();
		Telegraph.circle(level, at, radius, ticks, colour).onFire(() -> {
			if (!mob.isAlive()) {
				return;
			}
			show.run();
			for (ServerPlayer hit : level.players()) {
				if (Nether.exposed(hit) && hit.position().distanceToSqr(at) <= radius * radius) {
					Damage.deal(hit, mob, Hit.mob(blow(mob, factor)));
					also.accept(hit);
				}
			}
		});
	}

	/** Kiln Blaze: the ground under its target flares. */
	private static void flare(Mob mob) {
		ServerPlayer prey = prey(mob, 16);
		if (prey == null) {
			return;
		}
		ServerLevel level = (ServerLevel) mob.level();
		Vec3 at = prey.position();
		scorch(mob, at, 3, 25, 0xFF8A2A, 1.6, () -> {
			Sfx.burst(level, at.add(0, 0.3, 0), ParticleTypes.FLAME, 30, 0.3);
			Sfx.play(level, at, SoundEvents.BLAZE_SHOOT, 0.8f, 0.7f);
		}, hit -> {
			hit.igniteForSeconds(4);
			Heat.add(hit, 8);
		});
	}

	/** Ash Marshal: marks a line to its target, then is at the end of it. */
	private static void lunge(Mob mob) {
		ServerPlayer prey = prey(mob, 12);
		if (prey == null || prey.distanceToSqr(mob) < 16) {
			return;
		}
		ServerLevel level = (ServerLevel) mob.level();
		Vec3 dir = prey.position().subtract(mob.position()).multiply(1, 0, 1).normalize();
		Telegraph.line(level, mob.position(), prey.position(), 1.6, 12, 0x6A6A72).onFire(() -> {
			if (!mob.isAlive()) {
				return;
			}
			mob.setDeltaMovement(dir.x * 1.3, 0.35, dir.z * 1.3);
			Sfx.play(level, mob.position(), SoundEvents.WITHER_SHOOT, 0.5f, 1.4f);
			Tasks.later(8, () -> {
				if (mob.isAlive() && Nether.exposed(prey) && prey.distanceToSqr(mob) <= 9) {
					Damage.deal(prey, mob, Hit.mob(blow(mob, 1.5)));
					prey.addEffect(new MobEffectInstance(MobEffects.WITHER, 100, 1));
				}
			});
		});
	}

	/** Slag Heart: a ring of heat rolls out from where it sits and throws whoever is in it. */
	private static void slam(Mob mob) {
		if (prey(mob, 7) == null) {
			return;
		}
		ServerLevel level = (ServerLevel) mob.level();
		Vec3 at = mob.position();
		scorch(mob, at, 4, 16, 0xE0480E, 1.3, () -> {
			Shockwave.ring(level, at, 4, Shockwave.Options.DEFAULT);
			Sfx.play(level, at, SoundEvents.GENERIC_EXPLODE.value(), 0.7f, 0.8f);
		}, hit -> {
			hit.setDeltaMovement(hit.getDeltaMovement().add(0, 0.7, 0));
			hit.connection.send(new ClientboundSetEntityMotionPacket(hit));
			hit.igniteForSeconds(2);
		});
	}

	/** Razorback: marks a lane and runs it. */
	private static void charge(Mob mob) {
		ServerPlayer prey = prey(mob, 12);
		if (prey == null || prey.distanceToSqr(mob) < 16) {
			return;
		}
		ServerLevel level = (ServerLevel) mob.level();
		Vec3 from = mob.position();
		Vec3 dir = prey.position().subtract(from).multiply(1, 0, 1).normalize();
		Telegraph lane = Telegraph.line(level, from, prey.position().add(dir.scale(3)), 2.2, 16, 0xB03A3A);
		lane.onFire(() -> {
			if (!mob.isAlive()) {
				return;
			}
			mob.setDeltaMovement(dir.x * 1.5, 0.2, dir.z * 1.5);
			Sfx.play(level, from, SoundEvents.HOGLIN_ANGRY, 1f, 0.8f);
			for (ServerPlayer hit : level.players()) {
				if (Nether.exposed(hit) && lane.contains(hit.position())) {
					Damage.deal(hit, mob, Hit.mob(blow(mob, 1.8)));
					Damage.knockback(hit, from, 1.2);
				}
			}
		});
	}

	/** Pyre Ghast: three burning lumps come down round its target. */
	private static void barrage(Mob mob) {
		ServerPlayer prey = prey(mob, 48);
		if (prey != null) {
			embers(mob, prey.position(), 3, 3, 1.4);
		}
	}

	private static void embers(Mob mob, Vec3 centre, int count, double spread, double factor) {
		ServerLevel level = (ServerLevel) mob.level();
		RandomSource random = mob.getRandom();
		for (int i = 0; i < count; i++) {
			Vec3 spot = i == 0 ? centre : centre.add(random.nextDouble() * spread * 2 - spread, 0, random.nextDouble() * spread * 2 - spread);
			Tasks.later(i * 6, () -> {
				Telegraph.circle(level, spot, 2.5, 28, 0xFF8A2A);
				Meteor.fall(level, spot, new Meteor.Options(28, 20, 6, 1.2f, Blocks.MAGMA_BLOCK.defaultBlockState(), 0xFF7A1A), () -> {
					Sfx.burst(level, spot.add(0, 0.4, 0), ParticleTypes.FLAME, 20, 0.25);
					Sfx.play(level, spot, SoundEvents.GENERIC_EXPLODE.value(), 0.7f, 1.0f);
					if (!mob.isAlive()) {
						return;
					}
					for (ServerPlayer hit : level.players()) {
						if (Nether.exposed(hit) && hit.position().distanceToSqr(spot) <= 2.5 * 2.5) {
							Damage.deal(hit, mob, Hit.mob(blow(mob, factor)));
							hit.igniteForSeconds(3);
						}
					}
				});
			});
		}
	}

	/** Warp Stalker: it is behind you, and for a moment you cannot see. */
	private static void stalk(Mob mob) {
		ServerPlayer prey = prey(mob, 24);
		if (prey == null) {
			return;
		}
		ServerLevel level = (ServerLevel) mob.level();
		Vec3 look = prey.getLookAngle();
		Vec3 behind = prey.position().subtract(look.x * 2, 0, look.z * 2);
		BlockPos spot = BlockPos.containing(behind);
		if (!level.getBlockState(spot).isAir() || !level.getBlockState(spot.above()).isAir() || !level.getBlockState(spot.above(2)).isAir()) {
			return;
		}
		Sfx.burst(level, mob.position().add(0, 1.5, 0), ParticleTypes.PORTAL, 20, 0.4);
		mob.teleportTo(behind.x, behind.y, behind.z);
		prey.addEffect(new MobEffectInstance(MobEffects.DARKNESS, 60, 0));
		Sfx.play(level, behind, SoundEvents.ENDERMAN_TELEPORT, 0.9f, 0.6f);
	}

	/** Soul Archer: a snare under its target that holds them and drinks their mana. */
	private static void snare(Mob mob) {
		ServerPlayer prey = prey(mob, 18);
		if (prey == null) {
			return;
		}
		ServerLevel level = (ServerLevel) mob.level();
		Vec3 at = prey.position();
		scorch(mob, at, 2.5, 20, 0x5CE0F0, 1.0, () -> Sfx.sphere(level, at.add(0, 0.8, 0), 2.2, ParticleTypes.SOUL, 30), hit -> {
			hit.addEffect(new MobEffectInstance(MobEffects.SLOWNESS, 60, 3));
			Mana.spend(hit, Mana.current(hit) / 4);
		});
	}

	/** Bastion Enforcer: every piglin in earshot gets faster and harder to hurt. */
	private static void rally(Mob mob) {
		if (prey(mob, 14) == null) {
			return;
		}
		ServerLevel level = (ServerLevel) mob.level();
		for (Mob near : level.getEntitiesOfClass(Mob.class, mob.getBoundingBox().inflate(12),
			other -> other.getType() == EntityTypes.PIGLIN || other.getType() == EntityTypes.PIGLIN_BRUTE)) {
			near.addEffect(new MobEffectInstance(MobEffects.SPEED, 120, 1));
			near.addEffect(new MobEffectInstance(MobEffects.RESISTANCE, 120, 0));
			Sfx.burst(level, near.position().add(0, 1.8, 0), ParticleTypes.ANGRY_VILLAGER, 3, 0.1);
		}
		Sfx.play(level, mob.position(), SoundEvents.PIGLIN_BRUTE_ANGRY, 1f, 0.7f);
	}

	// The Stoker

	/**
	 * Calls the Stoker to a player in the Nether, a few blocks in front of them. Its level is twice theirs and never under 20.
	 * False, with a word on the action bar, when it cannot come.
	 */
	public static boolean summon(ServerPlayer player) {
		if (!Nether.in(player)) {
			Txt.actionBar(player, "&cIt only answers down in the heat.");
			return false;
		}
		String owner = STOKER_OWNER + player.getUUID();
		if (!Mobs.ownedBy(owner).isEmpty()) {
			Txt.actionBar(player, "&cIt has already come for you.");
			return false;
		}
		ServerLevel level = player.level();
		Vec3 look = player.getLookAngle().multiply(1, 0, 1).normalize();
		Vec3 at = player.position().add(look.scale(6)).add(0, 2, 0);
		int mobLevel = Math.clamp(PlayerLevels.level(player) * 2, 20, SpawnLevel.MAX_LEVEL);
		Mob mob = Mobs.spawn(STOKER, level, at, owner);
		double hp = MobTiers.maxHp(Mobs.baseVanillaHealth(mob), mobLevel, 0) * STOKER_HP * Config.get().bossHealthMultiplier;
		Mobs.apply(mob, new MobProfile(STOKER.id(), Mobs.profile(mob).family(), mobLevel, 0, hp, 0, 0), STOKER);
		mob.setPersistenceRequired();
		mob.setTarget(player);
		FIGHTS.put(mob.getUUID(), new Fight(mob,
			new ServerBossEvent(UUID.randomUUID(), Txt.of("&c&lThe Stoker"), BossEvent.BossBarColor.RED, BossEvent.BossBarOverlay.NOTCHED_10), owner));
		Sfx.sphere(level, at, 2.5, ParticleTypes.FLAME, 80);
		Sfx.play(level, at, SoundEvents.BLAZE_SHOOT, 1.2f, 0.4f);
		for (ServerPlayer near : level.players()) {
			if (near.distanceToSqr(mob) < 64 * 64) {
				Txt.send(near, "&c&lThe Stoker &7has come to see who called. &8(Lv " + mobLevel + ")");
			}
		}
		return true;
	}

	private static @Nullable Fight fight(Mob mob) {
		return FIGHTS.get(mob.getUUID());
	}

	private static void stokerBar(Mob mob) {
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

	/** Standing near it is standing near a furnace. */
	private static void stokerAura(Mob mob) {
		for (ServerPlayer player : ((ServerLevel) mob.level()).players()) {
			if (player.distanceToSqr(mob) < 10 * 10) {
				Heat.add(player, 3);
			}
		}
	}

	private static @Nullable ServerPlayer nearest(Mob mob, double range) {
		ServerPlayer best = null;
		for (ServerPlayer player : ((ServerLevel) mob.level()).players()) {
			if (Nether.exposed(player) && player.distanceToSqr(mob) <= range * range && (best == null || player.distanceToSqr(mob) < best.distanceToSqr(mob))) {
				best = player;
			}
		}
		return best;
	}

	/** Three lanes of fire fanned toward the nearest player. Five once it is under two fifths of its health. */
	private static void rake(Mob mob) {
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
			Telegraph lane = Telegraph.line(level, start, start.add(turned.scale(16)), 2, 22, 0xFF6A1E);
			lane.onFire(() -> {
				if (!mob.isAlive()) {
					return;
				}
				Sfx.line(level, start.add(0, 0.3, 0), start.add(turned.scale(16)).add(0, 0.3, 0), ParticleTypes.FLAME, 0.5);
				for (ServerPlayer hit : level.players()) {
					if (Nether.exposed(hit) && lane.contains(hit.position())) {
						Damage.deal(hit, mob, Hit.mob(blow(mob, 1.8)));
						hit.igniteForSeconds(4);
					}
				}
			});
		}
		Sfx.play(level, from, SoundEvents.BLAZE_SHOOT, 1.2f, 0.5f);
	}

	/** The roof comes down on everyone in reach. */
	private static void caveIn(Mob mob) {
		for (ServerPlayer player : ((ServerLevel) mob.level()).players()) {
			if (Nether.exposed(player) && player.distanceToSqr(mob) < 30 * 30) {
				embers(mob, player.position(), 2, 3.5, 1.6);
			}
		}
	}

	/** Lights two Kiln Blazes, unless three or more are still burning. */
	private static void stoke(Mob mob) {
		Fight fight = fight(mob);
		if (fight == null || Mobs.ownedBy(fight.owner).size() > STOKER_HELPERS) {
			return;
		}
		ServerLevel level = (ServerLevel) mob.level();
		MobProfile own = Mobs.profile(mob);
		int helperLevel = Math.max(1, own.level() - 5);
		for (int i = 0; i < 2; i++) {
			Vec3 at = mob.position().add(i == 0 ? 2.5 : -2.5, 0.5, 0);
			Mob helper = Mobs.spawn(KILN_BLAZE, level, at, fight.owner);
			Mobs.apply(helper, new MobProfile(KILN_BLAZE.id(), Mobs.profile(helper).family(), helperLevel, 0,
				MobTiers.maxHp(Mobs.baseVanillaHealth(helper), helperLevel, 0), 0, 0), KILN_BLAZE);
			helper.setTarget(mob.getTarget());
			Sfx.burst(level, at.add(0, 0.5, 0), ParticleTypes.FLAME, 20, 0.2);
		}
		Sfx.play(level, mob.position(), SoundEvents.FIRECHARGE_USE, 1f, 0.5f);
	}

	/** Takes down the bar of a Stoker that is gone without having been killed: unloaded, or removed by an admin. */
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
