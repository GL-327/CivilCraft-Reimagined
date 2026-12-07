package com.civilcraft.settlement.caravan;

import com.civilcraft.core.Tasks;
import com.civilcraft.core.config.Config;
import com.civilcraft.core.text.Txt;
import com.civilcraft.items.CustomItems;
import com.civilcraft.items.pet.PetPerks;
import com.civilcraft.mobs.Danger;
import com.civilcraft.mobs.MobTiers;
import com.civilcraft.mobs.Mobs;
import com.civilcraft.politics.Perk;
import com.civilcraft.politics.Perks;
import com.civilcraft.stats.Vitals;
import com.civilcraft.vfx.Sfx;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/**
 * The llamas and bandits of the caravans that are on the road. A train only exists in the world while its owner or an
 * escort is near it; when they all leave it is taken down where it stands, and put back when one of them returns.
 * Llamas path after whoever leads (no teleporting), so a river or a cliff is the leader's problem to solve.
 */
final class Trains {
	static final int PERIOD = 10;
	private static final double LEAD_RANGE = 48;
	private static final double RESPAWN_RANGE = 16;
	/** Nobody near for this long and the train is taken down. */
	private static final int IDLE_TICKS = 1200;
	private static final double HEAD_GAP = 3;
	private static final double LINE_GAP = 2.2;
	private static final double GOLEM_GAP = 6;
	private static final double SPEED = 1.3;
	/** A llama that moved further than this between two checks was pushed or pulled, not walked: it does not count as travel. */
	private static final double MAX_STEP = 16;
	private static final double AMBUSH_AHEAD = 20;
	private static final double AMBUSH_SPREAD = 6;
	private static final double BANDIT_LEASH = 96;
	private static final double BANDIT_SIGHT = 24;
	private static final int SAVE_BEATS = 10;
	private static final int GOLEMS = 2;

	private static final class Live {
		final String key;
		final String banditKey;
		final List<UUID> llamas = new ArrayList<>();
		final List<UUID> golems = new ArrayList<>();
		int idle;
		int beat;
		boolean hasLast;
		double lastX;
		double lastZ;
		double dirX;
		double dirZ = 1;

		Live(UUID owner) {
			// A new key every time the train goes up, so mobs left in unloaded chunks by the last one are still discarded when they load.
			this.key = "caravan:" + owner + ":" + Tasks.tick();
			this.banditKey = "bandits:" + owner + ":" + Tasks.tick();
		}
	}

	private static final Map<UUID, Live> LIVE = new HashMap<>();
	private static final Map<UUID, Caravan> BY_LLAMA = new HashMap<>();

	private Trains() {
	}

	static void clear() {
		LIVE.clear();
		BY_LLAMA.clear();
	}

	static boolean isOut(Caravan caravan) {
		return LIVE.containsKey(caravan.owner);
	}

	static boolean isLlama(Entity entity) {
		return BY_LLAMA.containsKey(entity.getUUID());
	}

	/** How many of the train's llamas stand within {@code range} of the point. */
	static int near(Caravan caravan, ServerLevel level, Vec3 point, double range) {
		Live live = LIVE.get(caravan.owner);
		if (live == null) {
			return 0;
		}
		int count = 0;
		for (UUID id : live.llamas) {
			if (level.getEntity(id) instanceof Mob llama && llama.isAlive() && llama.position().distanceToSqr(point) <= range * range) {
				count++;
			}
		}
		return count;
	}

	/** Puts the train in the world at its saved spot, its llamas as healthy as they were when it was taken down. */
	static void spawn(Caravan caravan, ServerLevel level, ServerPlayer leader) {
		Live live = new Live(caravan.owner);
		Vec3 at = new Vec3(caravan.x, caravan.y, caravan.z);
		// A steadier train is modelled as tougher llamas: 10% less damage taken is the same as HP / 0.9.
		double hp = CaravanRules.llamaHp(Vitals.maxHp(leader)) / (1 - PetPerks.caravanAmbushReductionPercent(leader) / 100);
		for (int i = 0; i < caravan.llamas; i++) {
			Mob llama = Mobs.spawnTiered(EntityTypes.LLAMA, level, beside(at, i), 1, 0, live.key);
			Mobs.setMaxHp(llama, hp);
			double fraction = i < caravan.health.size() ? caravan.health.get(i) : 1;
			llama.setHealth((float) Math.max(1, llama.getMaxHealth() * fraction));
			live.llamas.add(llama.getUUID());
			BY_LLAMA.put(llama.getUUID(), caravan);
		}
		LIVE.put(caravan.owner, live);
		if (Caravans.golemEscorts()) {
			spawnGolems(live, level, at);
		}
	}

	/** Takes the train out of the world; it keeps waiting where its head last stood. */
	static void release(Caravan caravan) {
		Live live = LIVE.remove(caravan.owner);
		if (live == null) {
			return;
		}
		live.llamas.forEach(BY_LLAMA::remove);
		Mobs.endOwner(live.key);
		Mobs.endOwner(live.banditKey);
	}

	static void onDeath(LivingEntity entity) {
		Caravan caravan = BY_LLAMA.remove(entity.getUUID());
		if (caravan == null || !(entity.level() instanceof ServerLevel level)) {
			return;
		}
		Live live = LIVE.get(caravan.owner);
		if (live != null) {
			live.llamas.remove(entity.getUUID());
		}
		int dropped = CaravanRules.goodsOnDeath(caravan.goods, caravan.llamas);
		caravan.goods -= dropped;
		caravan.llamas--;
		if (dropped > 0) {
			entity.spawnAtLocation(level, CustomItems.stack("trade_goods", dropped));
		}
		Caravans.llamaLost(caravan, dropped);
	}

	static void tick() {
		for (Caravan caravan : Caravans.all()) {
			ServerLevel level = Tasks.server().getLevel(caravan.dimension);
			if (level == null) {
				continue;
			}
			Live live = LIVE.get(caravan.owner);
			if (live == null) {
				waiting(caravan, level);
			} else {
				running(caravan, live, level);
			}
		}
	}

	private static void waiting(Caravan caravan, ServerLevel level) {
		Vec3 spot = new Vec3(caravan.x, caravan.y, caravan.z);
		for (ServerPlayer player : level.players()) {
			if (Caravans.leads(caravan, player) && player.position().distanceToSqr(spot) <= RESPAWN_RANGE * RESPAWN_RANGE) {
				spawn(caravan, level, player);
				Txt.actionBar(player, "&6The caravan is on its way again.");
				return;
			}
		}
	}

	private static void running(Caravan caravan, Live live, ServerLevel level) {
		List<Mob> llamas = alive(level, live.llamas);
		if (llamas.isEmpty()) {
			if ((live.idle += PERIOD) >= IDLE_TICKS) {
				release(caravan);
			}
			return;
		}
		Mob head = llamas.getFirst();
		caravan.x = head.getX();
		caravan.y = head.getY();
		caravan.z = head.getZ();
		caravan.health.clear();
		for (Mob llama : llamas) {
			caravan.health.add((double) (llama.getHealth() / llama.getMaxHealth()));
		}
		ServerPlayer leader = leaderOf(caravan, level, head);
		if (leader == null) {
			if ((live.idle += PERIOD) >= IDLE_TICKS) {
				release(caravan);
				Caravans.tellOwner(caravan, "&7Your caravan stopped at &f" + (int) caravan.x + " " + (int) caravan.y + " " + (int) caravan.z + "&7 and waits for you.");
			}
			return;
		}
		live.idle = 0;
		follow(llamas, leader, HEAD_GAP, LINE_GAP);
		syncGolems(live, level, head);
		follow(alive(level, live.golems), leader, GOLEM_GAP, GOLEM_GAP);
		advance(caravan, live, level, head, leader);
		hunt(live, level, llamas, leader);
		if (++live.beat % SAVE_BEATS == 0) {
			Caravans.changed();
		}
	}

	private static List<Mob> alive(ServerLevel level, List<UUID> ids) {
		List<Mob> mobs = new ArrayList<>(ids.size());
		for (UUID id : ids) {
			if (level.getEntity(id) instanceof Mob mob && mob.isAlive()) {
				mobs.add(mob);
			}
		}
		return mobs;
	}

	/** The owner when they are near the train, otherwise the nearest escort. */
	private static @Nullable ServerPlayer leaderOf(Caravan caravan, ServerLevel level, Mob head) {
		ServerPlayer best = null;
		double bestDistance = LEAD_RANGE * LEAD_RANGE;
		for (ServerPlayer player : level.players()) {
			if (player.isSpectator() || !Caravans.leads(caravan, player)) {
				continue;
			}
			double distance = player.distanceToSqr(head);
			if (player.getUUID().equals(caravan.owner) && distance <= LEAD_RANGE * LEAD_RANGE) {
				return player;
			}
			if (distance < bestDistance) {
				best = player;
				bestDistance = distance;
			}
		}
		return best;
	}

	private static void follow(List<Mob> mobs, Entity leader, double headGap, double lineGap) {
		Entity ahead = leader;
		double gap = headGap;
		for (Mob mob : mobs) {
			if (mob.distanceToSqr(ahead) > gap * gap) {
				mob.getNavigation().moveTo(ahead, SPEED);
			} else {
				mob.getNavigation().stop();
			}
			ahead = mob;
			gap = lineGap;
		}
	}

	private static void advance(Caravan caravan, Live live, ServerLevel level, Mob head, ServerPlayer leader) {
		if (live.hasLast) {
			double dx = head.getX() - live.lastX;
			double dz = head.getZ() - live.lastZ;
			double step = Math.hypot(dx, dz);
			if (step > 0.05 && step < MAX_STEP) {
				live.dirX = dx / step;
				live.dirZ = dz / step;
				double before = caravan.walked;
				caravan.walked += step;
				for (int i = CaravanRules.rollsBetween(before, caravan.walked); i > 0; i--) {
					ambush(caravan, live, level, head, leader);
				}
			}
		}
		live.hasLast = true;
		live.lastX = head.getX();
		live.lastZ = head.getZ();
	}

	private static void ambush(Caravan caravan, Live live, ServerLevel level, Mob head, ServerPlayer leader) {
		double chance = CaravanRules.ambushChance(Config.get().caravanAmbushChance, Perks.multiplier(Perk.SAFE_ROADS), Caravans.ambushMultiplier());
		RandomSource random = level.getRandom();
		if (random.nextDouble() >= chance) {
			return;
		}
		int count = CaravanRules.banditCount(random.nextDouble());
		int spawned = 0;
		for (int i = 0; i < count; i++) {
			double across = (random.nextDouble() * 2 - 1) * AMBUSH_SPREAD;
			double along = AMBUSH_AHEAD + random.nextDouble() * 4;
			double x = head.getX() + live.dirX * along - live.dirZ * across;
			double z = head.getZ() + live.dirZ * along + live.dirX * across;
			BlockPos column = BlockPos.containing(x, head.getY(), z);
			if (!level.hasChunkAt(column)) {
				continue;
			}
			int y = level.getHeight(Heightmap.Types.MOTION_BLOCKING, column.getX(), column.getZ());
			BlockPos feet = new BlockPos(column.getX(), y, column.getZ());
			if (!level.getFluidState(feet.below()).isEmpty() || !level.getFluidState(feet).isEmpty()) {
				continue;
			}
			double distance = Danger.distance(level, feet);
			int tier = Math.max(1, Danger.tier(distance, MobTiers.MAX, random));
			EntityType<? extends Mob> type = random.nextBoolean() ? EntityTypes.PILLAGER : EntityTypes.VINDICATOR;
			Mobs.spawnTiered(type, level, new Vec3(x, y, z), Danger.level(distance, random), tier, live.banditKey);
			spawned++;
		}
		if (spawned == 0) {
			return;
		}
		Caravans.ambushed();
		Vec3 ahead = new Vec3(head.getX() + live.dirX * AMBUSH_AHEAD, head.getY(), head.getZ() + live.dirZ * AMBUSH_AHEAD);
		Sfx.play(level, ahead, SoundEvents.RAID_HORN.value(), 6f, 1f);
		Txt.title(leader, "&cBandits ahead!", "&7Guard your llamas", 5, 40, 10);
		Caravans.tellOwner(caravan, "&cBandits are waiting on the road to " + Caravans.destinationName(caravan) + ".");
	}

	/** Bandits go for the llamas when they are close, and for whoever leads otherwise; ones left far behind are dropped. */
	private static void hunt(Live live, ServerLevel level, List<Mob> llamas, ServerPlayer leader) {
		Mob head = llamas.getFirst();
		for (Mob bandit : Mobs.ownedBy(live.banditKey)) {
			if (!bandit.isAlive()) {
				continue;
			}
			if (bandit.distanceToSqr(head) > BANDIT_LEASH * BANDIT_LEASH) {
				bandit.discard();
				continue;
			}
			if (bandit.getTarget() != null && bandit.getTarget().isAlive()) {
				continue;
			}
			LivingEntity prey = leader;
			double best = Double.MAX_VALUE;
			for (Mob llama : llamas) {
				double distance = bandit.distanceToSqr(llama);
				if (distance < best && distance < BANDIT_SIGHT * BANDIT_SIGHT) {
					best = distance;
					prey = llama;
				}
			}
			bandit.setTarget(prey);
		}
	}

	private static void syncGolems(Live live, ServerLevel level, Mob head) {
		if (Caravans.golemEscorts() && live.golems.isEmpty()) {
			spawnGolems(live, level, head.position());
		} else if (!Caravans.golemEscorts() && !live.golems.isEmpty()) {
			for (Mob golem : alive(level, live.golems)) {
				golem.discard();
			}
			live.golems.clear();
		}
	}

	private static void spawnGolems(Live live, ServerLevel level, Vec3 at) {
		for (int i = 0; i < GOLEMS; i++) {
			Mob golem = Mobs.spawnTiered(EntityTypes.IRON_GOLEM, level, beside(at, i + 6), 1, 0, live.key);
			live.golems.add(golem.getUUID());
		}
	}

	private static Vec3 beside(Vec3 at, int index) {
		double side = (index % 2 == 0 ? 1 : -1) * ((index + 1) / 2) * 1.6;
		return at.add(side, 0, (index % 3) * 0.8);
	}
}
