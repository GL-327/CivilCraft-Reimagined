package com.civilcraft.world.end;

import com.civilcraft.core.Tasks;
import com.civilcraft.core.config.Config;
import com.civilcraft.core.text.Txt;
import com.civilcraft.economy.Coins;
import com.civilcraft.economy.Reason;
import com.civilcraft.items.pet.PetPerks;
import com.civilcraft.mobs.Loot;
import com.civilcraft.mobs.MobProfile;
import com.civilcraft.mobs.Mobs;
import com.civilcraft.records.Records;
import com.civilcraft.skills.Skill;
import com.civilcraft.skills.Skills;
import com.civilcraft.skills.XpTable;
import com.civilcraft.stats.PlayerStats;
import com.civilcraft.stats.Stat;
import com.civilcraft.stats.Vitals;
import com.civilcraft.stats.damage.Damage;
import com.civilcraft.stats.damage.DamageEvents;
import com.civilcraft.stats.damage.Hit;
import com.civilcraft.vfx.Beam;
import com.civilcraft.vfx.Meteor;
import com.civilcraft.vfx.Sfx;
import com.civilcraft.vfx.Shockwave;
import com.civilcraft.vfx.Telegraph;
import com.civilcraft.world.boss.Rewards;
import com.civilcraft.world.end.DragonRules.Phase;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerBossEvent;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.BossEvent;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.boss.enderdragon.EndCrystal;
import net.minecraft.world.entity.boss.enderdragon.EnderDragon;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.dimension.end.EnderDragonFight;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/**
 * The dragon fight, rebuilt on top of the vanilla dragon. The vanilla dragon keeps flying, perching and breathing, so the exit
 * portal, the egg, the gateways and respawning it with four crystals all work as they did. This adds what a fight needs: phases
 * at health marks, a move for each phase that is marked before it lands, the crystals and the pillars made part of it, a
 * crowd that makes it tougher and quicker, and rewards by what each player did.
 *
 * <p>A dragon is picked up whenever one is found in the End, at whatever health it has, and the phase is read from that health
 * and nothing is stored, so a dragon that is already alive when the mod loads or the server restarts carries on.
 */
public final class DragonFight {
	private static final int STEP = 10;
	private static final int PILLARS = 10;
	private static final double PILLAR_RADIUS = 42;
	private static final double SHARD_SHARE = 0.35;
	private static final double LINE_SHARE = 0.25;
	private static final double LANCE_SHARE = 0.45;
	private static final double PULSE_SHARE = 0.30;
	private static final String TAG = "civilcraft.plug";

	private static final Map<UUID, Live> LIVE = new HashMap<>();

	/** One dragon being fought. */
	private static final class Live {
		final EnderDragon dragon;
		final String owner;
		final Map<String, Integer> due = new HashMap<>();
		final Map<UUID, Integer> actions = new HashMap<>();
		final Map<UUID, Vec3> crystals = new HashMap<>();
		final Set<String> told = new HashSet<>();
		Phase phase = Phase.PERCH;
		int counted = 1;
		int age;
		int phaseAge;
		boolean redrawn;

		Live(EnderDragon dragon) {
			this.dragon = dragon;
			this.owner = "dragon:" + dragon.getUUID();
		}
	}

	private DragonFight() {
	}

	static void init() {
		ServerLifecycleEvents.SERVER_STARTED.register(server -> Tasks.every(STEP, DragonFight::tick));
		ServerLifecycleEvents.SERVER_STOPPED.register(server -> LIVE.clear());
		DamageEvents.MOB_KILLED.register(DragonFight::killed);
	}

	/** Whether this player is inside a running dragon fight. */
	static boolean fighting(ServerPlayer player) {
		for (Live live : LIVE.values()) {
			if (live.dragon.level() == player.level() && near(live, player, DragonRules.COUNT_RADIUS)) {
				return true;
			}
		}
		return false;
	}

	// Finding the dragon and keeping up with it

	private static void tick() {
		if (!End.enabled()) {
			return;
		}
		ServerLevel level = Tasks.server().getLevel(Level.END);
		if (level == null) {
			LIVE.clear();
			return;
		}
		for (EnderDragon dragon : level.getEntitiesOfClass(EnderDragon.class, new AABB(-600, -64, -600, 600, 400, 600))) {
			if (dragon.isAlive() && !LIVE.containsKey(dragon.getUUID())) {
				LIVE.put(dragon.getUUID(), take(dragon));
			}
		}
		for (Live live : new ArrayList<>(LIVE.values())) {
			if (live.dragon.isRemoved()) {
				release(live);
			} else if (live.dragon.isAlive()) {
				step(live, level);
			}
		}
	}

	private static Live take(EnderDragon dragon) {
		Live live = new Live(dragon);
		MobProfile profile = Mobs.profile(dragon);
		boolean fresh = !dragon.entityTags().contains(TAG);
		dragon.addTag(TAG);
		live.counted = Math.clamp(count(live, (ServerLevel) dragon.level()), 1, Config.get().worldBossMaxParticipants);
		if (fresh || profile.level() < DragonRules.DRAGON_LEVEL) {
			Mobs.apply(dragon, new MobProfile(null, profile.family(), DragonRules.DRAGON_LEVEL, 0, hp(live.counted), 0, 0), null);
		}
		live.phase = DragonRules.phaseFor(fraction(dragon));
		live.redrawn = fraction(dragon) <= DragonRules.REDRAW_AT;
		Mobs.alias(dragon, live.phase.bar);
		return live;
	}

	private static void release(Live live) {
		LIVE.remove(live.dragon.getUUID());
		Mobs.endOwner(live.owner);
	}

	private static double hp(int fighters) {
		return DragonRules.hp(Math.min(fighters, Config.get().worldBossMaxParticipants)) * Config.get().bossHealthMultiplier;
	}

	private static double fraction(LivingEntity dragon) {
		return Math.clamp(dragon.getHealth() / dragon.getMaxHealth(), 0f, 1f);
	}

	private static boolean near(Live live, ServerPlayer player, double radius) {
		BlockPos origin = live.dragon.getFightOrigin();
		return Math.hypot(player.getX() - origin.getX(), player.getZ() - origin.getZ()) <= radius;
	}

	private static List<ServerPlayer> present(Live live, ServerLevel level) {
		List<ServerPlayer> out = new ArrayList<>();
		for (ServerPlayer player : level.players()) {
			if (End.exposed(player) && near(live, player, DragonRules.COUNT_RADIUS)) {
				out.add(player);
			}
		}
		return out;
	}

	private static int count(Live live, ServerLevel level) {
		return present(live, level).size();
	}

	private static void step(Live live, ServerLevel level) {
		live.age += STEP;
		live.phaseAge += STEP;
		List<ServerPlayer> players = present(live, level);
		int cap = Config.get().worldBossMaxParticipants;
		if (live.age % 300 == 0 && Math.min(players.size(), cap) > live.counted) {
			live.counted = Math.min(players.size(), cap);
			Mobs.setMaxHp(live.dragon, hp(live.counted));
			for (ServerPlayer player : players) {
				Txt.actionBar(player, "&dThe Plug grows stronger: " + live.counted + " fighters");
			}
		}
		Phase now = DragonRules.next(live.phase, fraction(live.dragon));
		if (now != live.phase) {
			live.phase = now;
			live.phaseAge = 0;
			enter(live, level, players);
		}
		crystals(live, level, players);
		if (players.isEmpty()) {
			return;
		}
		double pace = DragonRules.cadence(live.counted, live.phase);
		Phase phase = live.phase;
		if (due(live, "shard", 140, pace)) {
			shardfall(live, level, players);
		}
		if (!live.crystals.isEmpty() && due(live, "line", 200, pace)) {
			anchorLines(live, level, players);
		}
		if (phase.ordinal() >= Phase.LOW_PASS.ordinal() && due(live, "lance", 220, pace)) {
			breathLance(live, level, players);
		}
		if (phase.ordinal() >= Phase.LOW_PASS.ordinal() && due(live, "hatch", 400, pace)) {
			hatch(live, level, players);
		}
		if (phase.ordinal() >= Phase.MENDING.ordinal() && due(live, "pulse", phase == Phase.UNMAKING ? 260 : 400, pace)) {
			pulse(live, level);
		}
		if (!live.redrawn && fraction(live.dragon) <= DragonRules.REDRAW_AT) {
			live.redrawn = true;
			redraw(live, level);
		}
		if (phase == Phase.UNMAKING) {
			edge(live, level, players);
		}
	}

	/** True once the wait for a move is over, and starts the next wait. */
	private static boolean due(Live live, String key, int ticks, double pace) {
		int at = live.due.getOrDefault(key, live.age + ticks / 2);
		if (live.age < at) {
			live.due.putIfAbsent(key, at);
			return false;
		}
		live.due.put(key, live.age + (int) Math.max(40, ticks * pace));
		return true;
	}

	private static void tell(Live live, ServerLevel level, String move, String text) {
		if (live.told.add(move)) {
			for (ServerPlayer player : present(live, level)) {
				Txt.send(player, text);
			}
		}
	}

	// Phases

	private static void enter(Live live, ServerLevel level, List<ServerPlayer> players) {
		Phase phase = live.phase;
		BossEvent.BossBarColor colour = switch (phase) {
			case PERCH -> BossEvent.BossBarColor.PURPLE;
			case LOW_PASS -> BossEvent.BossBarColor.RED;
			case MENDING -> BossEvent.BossBarColor.BLUE;
			case UNMAKING -> BossEvent.BossBarColor.WHITE;
		};
		ServerBossEvent bar = vanillaBar(live.dragon);
		if (bar != null) {
			bar.setColor(colour);
		}
		// The vanilla fight copies the dragon's own name onto the bar all the time, so the phase goes into the name.
		Mobs.alias(live.dragon, phase.bar);
		String sub = switch (phase) {
			case PERCH -> "";
			case LOW_PASS -> "It stops perching and starts to hunt";
			case MENDING -> "The anchors are drawn again";
			case UNMAKING -> "The ground is coming apart";
		};
		for (ServerPlayer player : players) {
			Txt.title(player, "&d" + phase.title(), "&7" + sub, 10, 50, 20);
			Sfx.playTo(player, SoundEvents.ENDER_DRAGON_GROWL, 1.2f, 0.7f);
		}
		if (phase == Phase.MENDING) {
			redraw(live, level);
		}
	}

	/** The vanilla boss bar of the dragon, so the bar the players already look at carries the phase. */
	private static @Nullable ServerBossEvent vanillaBar(EnderDragon dragon) {
		try {
			EnderDragonFight fight = dragon.getDragonFight();
			if (fight == null) {
				return null;
			}
			java.lang.reflect.Field field = EnderDragonFight.class.getDeclaredField("dragonEvent");
			field.setAccessible(true);
			return (ServerBossEvent) field.get(fight);
		} catch (ReflectiveOperationException | RuntimeException e) {
			return null;
		}
	}

	// Crystals

	/** Keeps track of the crystals, and gives credit to the nearest fighter when one goes. */
	private static void crystals(Live live, ServerLevel level, List<ServerPlayer> players) {
		Set<UUID> seen = new HashSet<>();
		for (EndCrystal crystal : level.getEntitiesOfClass(EndCrystal.class, new AABB(-120, 0, -120, 120, 330, 120))) {
			seen.add(crystal.getUUID());
			live.crystals.put(crystal.getUUID(), crystal.position());
		}
		List<UUID> gone = new ArrayList<>();
		for (UUID id : live.crystals.keySet()) {
			if (!seen.contains(id)) {
				gone.add(id);
			}
		}
		for (UUID id : gone) {
			Vec3 at = live.crystals.remove(id);
			ServerPlayer best = null;
			for (ServerPlayer player : players) {
				if (player.position().distanceToSqr(at) < 24 * 24 && (best == null || player.position().distanceToSqr(at) < best.position().distanceToSqr(at))) {
					best = player;
				}
			}
			if (best != null) {
				live.actions.merge(best.getUUID(), 1, Integer::sum);
				Txt.actionBar(best, "&a+1 anchor broken");
			}
		}
	}

	/** Draws three crystals again on pillars that have none, the way the lid mends itself. */
	private static void redraw(Live live, ServerLevel level) {
		BlockPos origin = live.dragon.getFightOrigin();
		List<Integer> order = new ArrayList<>();
		for (int i = 0; i < PILLARS; i++) {
			order.add(i);
		}
		java.util.Collections.shuffle(order, new java.util.Random(level.getRandom().nextLong()));
		int placed = 0;
		for (int index : order) {
			if (placed >= DragonRules.REDRAWN) {
				break;
			}
			int x = origin.getX() + (int) (PILLAR_RADIUS * Math.cos(2 * (-Math.PI + (Math.PI / PILLARS) * index)));
			int z = origin.getZ() + (int) (PILLAR_RADIUS * Math.sin(2 * (-Math.PI + (Math.PI / PILLARS) * index)));
			int y = level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x, z);
			Vec3 spot = new Vec3(x + 0.5, y, z + 0.5);
			if (y < 40 || !level.getEntitiesOfClass(EndCrystal.class, new AABB(spot, spot).inflate(1.5)).isEmpty()) {
				continue;
			}
			EndCrystal crystal = new EndCrystal(level, spot.x, spot.y, spot.z);
			crystal.setShowBottom(false);
			level.addFreshEntity(crystal);
			Sfx.burst(level, spot.add(0, 1, 0), ParticleTypes.END_ROD, 30, 0.3);
			Sfx.play(level, spot, SoundEvents.END_PORTAL_SPAWN, 0.6f, 1.6f);
			placed++;
		}
		if (placed > 0) {
			tell(live, level, "redraw", "&bThe anchors are drawn again. &7Each live one mends the dragon. Break them.");
		}
	}

	// Moves, every one marked before it lands

	private static double share(ServerPlayer player, double share) {
		return Vitals.maxHp(player) * share * Config.get().bossDamageMultiplier;
	}

	private static ServerPlayer pick(List<ServerPlayer> players, int index) {
		return players.get(index % players.size());
	}

	/** Shardfall: a shard comes down on each marked circle, after a mark that stays long enough to walk out of. */
	private static void shardfall(Live live, ServerLevel level, List<ServerPlayer> players) {
		tell(live, level, "shard", "&dShardfall. &7A ring on the ground marks where each shard comes down. Walk out of it.");
		int shards = DragonRules.shards(live.counted, live.phase);
		for (int i = 0; i < shards; i++) {
			ServerPlayer target = pick(players, i);
			Vec3 spot = target.position().add(level.getRandom().nextDouble() * 4 - 2, 0, level.getRandom().nextDouble() * 4 - 2);
			Tasks.later(i * 6, () -> {
				if (!live.dragon.isAlive()) {
					return;
				}
				Telegraph.circle(level, spot, 3, 34, 0xB060FF);
				Meteor.fall(level, spot, new Meteor.Options(34, 30, 6, 2f, Blocks.PURPUR_BLOCK.defaultBlockState(), 0xB060FF), () -> {
					Sfx.burst(level, spot.add(0, 0.4, 0), ParticleTypes.PORTAL, 40, 0.4);
					Sfx.play(level, spot, SoundEvents.GENERIC_EXPLODE.value(), 0.8f, 1.3f);
					hitWithin(live, level, spot, 3, SHARD_SHARE, 6);
				});
			});
		}
	}

	private static void hitWithin(Live live, ServerLevel level, Vec3 at, double radius, double share, double thinning) {
		if (!live.dragon.isAlive()) {
			return;
		}
		for (ServerPlayer hit : level.players()) {
			if (End.exposed(hit) && hit.position().distanceToSqr(at) <= radius * radius) {
				Damage.deal(hit, live.dragon, Hit.mob(share(hit, share)));
				Thinning.add(hit, thinning);
			}
		}
	}

	/** Anchor lines: every crystal still standing marks a line to the nearest fighter, then fires it. */
	private static void anchorLines(Live live, ServerLevel level, List<ServerPlayer> players) {
		tell(live, level, "line", "&bAnchor lines. &7Every crystal still standing marks a line to you. Break them or step aside.");
		for (Map.Entry<UUID, Vec3> entry : live.crystals.entrySet()) {
			Vec3 from = entry.getValue().add(0, 0.5, 0);
			ServerPlayer target = null;
			for (ServerPlayer player : players) {
				if (target == null || player.position().distanceToSqr(from) < target.position().distanceToSqr(from)) {
					target = player;
				}
			}
			if (target == null || target.position().distanceToSqr(from) > 70 * 70) {
				continue;
			}
			Vec3 to = target.position();
			Telegraph lane = Telegraph.line(level, from.with(net.minecraft.core.Direction.Axis.Y, to.y), to.add(to.subtract(from).multiply(1, 0, 1).normalize().scale(6)), 1.6, 30, 0xFF66FF);
			UUID id = entry.getKey();
			lane.onFire(() -> {
				if (!live.dragon.isAlive() || !live.crystals.containsKey(id)) {
					return;
				}
				Beam.fire(level, from, to, new Beam.Options(0xFF66FF, 0.3f, 8, true));
				Sfx.play(level, from, SoundEvents.ENDER_DRAGON_SHOOT, 0.5f, 1.4f);
				for (ServerPlayer hit : level.players()) {
					if (End.exposed(hit) && lane.contains(hit.position())) {
						Damage.deal(hit, live.dragon, Hit.mob(share(hit, LINE_SHARE)));
					}
				}
			});
		}
	}

	/** Breath Lance: a long lane from under the dragon to a fighter, marked for two seconds, then a beam down it. */
	private static void breathLance(Live live, ServerLevel level, List<ServerPlayer> players) {
		tell(live, level, "lance", "&cBreath lance. &7A long lane is marked from under the dragon. Leave the lane before it fires.");
		ServerPlayer target = pick(players, live.age / 40);
		Vec3 head = live.dragon.head.position();
		Vec3 from = new Vec3(head.x, target.getY(), head.z);
		Vec3 dir = target.position().subtract(from).multiply(1, 0, 1);
		if (dir.lengthSqr() < 1) {
			return;
		}
		Vec3 end = from.add(dir.normalize().scale(Math.max(24, dir.length() + 8)));
		Telegraph lane = Telegraph.line(level, from, end, 4, 40, 0xFF4488);
		lane.onFire(() -> {
			if (!live.dragon.isAlive()) {
				return;
			}
			Beam.fire(level, live.dragon.head.position(), end, new Beam.Options(0xFF4488, 0.7f, 12, true));
			Sfx.play(level, live.dragon.position(), SoundEvents.ENDER_DRAGON_SHOOT, 1.2f, 0.7f);
			for (ServerPlayer hit : level.players()) {
				if (End.exposed(hit) && lane.contains(hit.position())) {
					Damage.deal(hit, live.dragon, Hit.mob(share(hit, LANCE_SHARE)));
					Thinning.add(hit, 8);
				}
			}
		});
	}

	/** Hatch: Gapwalkers come in from the rim, up to the limit for the crowd. */
	private static void hatch(Live live, ServerLevel level, List<ServerPlayer> players) {
		int missing = DragonRules.addsWanted(live.counted, live.phase) - Mobs.ownedBy(live.owner).size();
		if (missing <= 0) {
			return;
		}
		tell(live, level, "hatch", "&5Hatch. &7Gapwalkers step in from the rim. They mark the ground before they land on it.");
		BlockPos origin = live.dragon.getFightOrigin();
		for (int i = 0; i < Math.min(2, missing); i++) {
			double angle = level.getRandom().nextDouble() * Math.PI * 2;
			int x = origin.getX() + (int) (Math.cos(angle) * 38);
			int z = origin.getZ() + (int) (Math.sin(angle) * 38);
			int y = level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x, z);
			Mob walker = EndMobs.gapwalker(level, new Vec3(x + 0.5, y, z + 0.5), live.owner, Math.max(1, DragonRules.DRAGON_LEVEL - 40));
			walker.setTarget(pick(players, i));
			Sfx.burst(level, walker.position().add(0, 1, 0), ParticleTypes.PORTAL, 20, 0.3);
		}
	}

	/** Hollow Pulse: three bands of ground are marked one after another, and each hurts whoever is standing on it as it passes. Jump it. */
	private static void pulse(Live live, ServerLevel level) {
		tell(live, level, "pulse", "&bHollow pulse. &7Bands of ground are marked and run out from the portal. Be in the air when yours passes.");
		BlockPos origin = live.dragon.getFightOrigin();
		Vec3 centre = new Vec3(origin.getX() + 0.5, level.getHeight(Heightmap.Types.MOTION_BLOCKING, origin.getX(), origin.getZ()), origin.getZ() + 0.5);
		double[][] bands = {{4, 18}, {18, 32}, {32, 46}};
		for (int i = 0; i < bands.length; i++) {
			double inner = bands[i][0];
			double outer = bands[i][1];
			Tasks.later(i * 14, () -> {
				if (!live.dragon.isAlive()) {
					return;
				}
				Telegraph.ring(level, centre, inner, outer, 22, 0x66DDFF).onFire(() -> {
					Shockwave.ring(level, centre, (inner + outer) / 2, Shockwave.Options.DEFAULT);
					Sfx.play(level, centre, SoundEvents.ENDER_DRAGON_FLAP, 1f, 0.5f);
					for (ServerPlayer hit : level.players()) {
						double distance = Math.hypot(hit.getX() - centre.x, hit.getZ() - centre.z);
						if (End.exposed(hit) && hit.onGround() && distance >= inner && distance <= outer) {
							Damage.deal(hit, live.dragon, Hit.mob(share(hit, PULSE_SHARE)));
							Thinning.add(hit, 20);
						}
					}
				});
			});
		}
	}

	/** The unmaking: outside a radius that shrinks, thinning builds fast, and the edge is drawn now and then. */
	private static void edge(Live live, ServerLevel level, List<ServerPlayer> players) {
		double radius = DragonRules.edge(live.phaseAge / 20);
		BlockPos origin = live.dragon.getFightOrigin();
		tell(live, level, "edge", "&fThe island is closing. &7Outside the ring that is marked, thinning builds fast. The ring gets smaller.");
		for (ServerPlayer player : players) {
			if (Math.hypot(player.getX() - origin.getX(), player.getZ() - origin.getZ()) > radius) {
				Thinning.add(player, 1.5);
			}
		}
		if (live.phaseAge % 200 == 0) {
			Vec3 centre = new Vec3(origin.getX() + 0.5, level.getHeight(Heightmap.Types.MOTION_BLOCKING, origin.getX(), origin.getZ()), origin.getZ() + 0.5);
			Telegraph.ring(level, centre, radius, radius + 4, 60, 0xFFFFFF);
		}
	}

	// The end of it

	private static void killed(@Nullable ServerPlayer killer, LivingEntity mob, MobProfile profile, Map<UUID, Double> shares) {
		if (!(mob instanceof EnderDragon dragon) || !End.enabled() || !(dragon.level() instanceof ServerLevel level)) {
			return;
		}
		Live live = LIVE.get(dragon.getUUID());
		Map<UUID, Integer> actions = live == null ? Map.of() : live.actions;
		Map<UUID, Integer> tiers = Rewards.tiers(shares, actions);
		Vec3 where = dragon.position();
		for (Map.Entry<UUID, Integer> entry : tiers.entrySet()) {
			ServerPlayer player = level.getServer().getPlayerList().getPlayer(entry.getKey());
			if (player != null && player.level() == level) {
				pay(player, entry.getValue(), level, where);
			}
		}
		for (ServerPlayer player : level.players()) {
			Txt.title(player, "&dTHE LID IS OFF", "&7The Plug is down. It will be built again.", 10, 80, 30);
		}
		if (live != null) {
			release(live);
		}
	}

	private static void pay(ServerPlayer player, int tier, ServerLevel level, Vec3 where) {
		double magicFind = PlayerStats.get(player, Stat.MAGIC_FIND);
		Rewards.Outcome outcome = Rewards.roll(DragonRules.TABLE, tier, magicFind, PetPerks.bossRareChancePercent(player), player.getRandom()::nextDouble);
		List<Loot.Drop> drops = new ArrayList<>();
		outcome.items().forEach((item, count) -> drops.add(item.equals(DragonRules.TABLE.trophy()) ? Loot.drop(item, count, count, 1) : Loot.rare(item, 1)));
		if (!drops.isEmpty()) {
			Loot.of(drops.toArray(Loot.Drop[]::new)).dropFor(player, level, where, 1, 1);
			if (drops.stream().anyMatch(Loot.Drop::rare)) {
				PetPerks.onRareDrop(player);
			}
		}
		Coins.give(player.getUUID(), outcome.coins(), Reason.MOB_KILL, "The Plug");
		double xp = XpTable.worldBoss(tier);
		Skills.addXp(player, Skill.COMBAT, xp);
		Records.worldBoss(player, "ender_dragon");
		Txt.send(player, "&6Tier " + tier + " reward &7- &e" + Txt.num(outcome.coins()) + " coins&7, &b" + Txt.num(xp) + " Combat XP");
	}
}
