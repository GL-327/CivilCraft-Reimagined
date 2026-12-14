package com.civilcraft.settlement.siege;

import com.civilcraft.core.Tasks;
import com.civilcraft.core.config.Config;
import com.civilcraft.core.data.JsonStore;
import com.civilcraft.core.text.Sys;
import com.civilcraft.core.text.Txt;
import com.civilcraft.economy.Reason;
import com.civilcraft.gather.Gathering;
import com.civilcraft.items.CustomItems;
import com.civilcraft.mobs.Danger;
import com.civilcraft.mobs.Mobs;
import com.civilcraft.mobs.boss.Moves;
import com.civilcraft.settlement.Settlement;
import com.civilcraft.settlement.Settlements;
import com.civilcraft.stats.Vitals;
import com.civilcraft.stats.damage.Damage;
import com.civilcraft.stats.damage.Hit;
import com.civilcraft.vfx.Sfx;
import com.civilcraft.vfx.Telegraph;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.UUID;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/**
 * Monster sieges. Each night at 21:00 a settlement of Hamlet size or more has a one in fourteen chance of being attacked,
 * if two of its members are online. Waves spawn on the claim edge and path to the Cornerstone; ten that get there and
 * the siege is lost. The rules and the tables are in {@link SiegeRules}; this class runs the clock and the monsters.
 */
public final class Sieges {
	static final class State {
		long rollDay;
		/** Settlements whose siege was postponed or forced and comes without a roll at the next nightly check. */
		List<String> carried = new ArrayList<>();
	}

	private static final JsonStore<State> STORE = JsonStore.open("sieges.json", State.class, State::new);
	private static final Random RANDOM = new Random();
	private static final List<EntityType<? extends Mob>> WAVE_MOBS = List.of(
		EntityTypes.ZOMBIE, EntityTypes.ZOMBIE, EntityTypes.SKELETON, EntityTypes.SPIDER, EntityTypes.VINDICATOR, EntityTypes.PILLAGER);
	private static final int SPAWNS_PER_SECOND = 6;
	private static final int[] EDGE_INSETS = {2, 10, 18, 26};
	/** Past this the attackers withdraw: whoever is left is dropped and the siege is judged on what happened. */
	private static final int TIME_LIMIT_SECONDS = 25 * 60;
	private static final double AROUND_CLAIM = 16;
	private static final int STOMP_EVERY_SECONDS = 8;
	private static final double STOMP_RANGE = 6;
	private static final double STOMP_RADIUS = 4;
	private static final int STOMP_TICKS = 24;
	private static final double STOMP_SHARE = 0.4;
	private static final long DAY_MS = 24 * 60 * 60 * 1000L;

	private static final Map<String, Siege> ACTIVE = new HashMap<>();
	private static double rewardMultiplier = 1;

	private Sieges() {
	}

	public static void init() {
		SiegeMobs.register();
		SiegeCommand.init();
		ServerLifecycleEvents.SERVER_STARTED.register(server -> Tasks.every(20, Sieges::tick));
		// A siege cut off by a restart is owed, not forgotten.
		ServerLifecycleEvents.SERVER_STOPPING.register(server -> {
			for (String id : ACTIVE.keySet()) {
				if (!STORE.get().carried.contains(id)) {
					STORE.get().carried.add(id);
				}
			}
			STORE.markDirty();
		});
		ServerLifecycleEvents.SERVER_STOPPED.register(server -> ACTIVE.clear());
	}

	/** Scales the bank and Feral Essence rewards of every siege; Night of the Restless raises it. */
	public static void setRewardMultiplier(double multiplier) {
		rewardMultiplier = Math.max(0, multiplier);
	}

	/** Makes the settlement's next nightly check a siege without rolling for it, still only with two members online. */
	public static void force(Settlement settlement) {
		if (!STORE.get().carried.contains(settlement.id)) {
			STORE.get().carried.add(settlement.id);
			STORE.markDirty();
		}
	}

	/**
	 * True when this settlement is owed a siege at tonight's check: it was postponed or forced, so it comes without a roll as long as
	 * two of its members are online, and tonight's check has not run yet.
	 */
	public static boolean owedTonight(Settlement settlement) {
		State state = STORE.get();
		return state.carried.contains(settlement.id) && state.rollDay != LocalDateTime.now().toLocalDate().toEpochDay()
			&& settlement.tier >= SiegeRules.MIN_TIER && !ACTIVE.containsKey(settlement.id);
	}

	public static boolean isActive(Settlement settlement) {
		return ACTIVE.containsKey(settlement.id);
	}

	public static @Nullable String status(Settlement settlement) {
		Siege siege = ACTIVE.get(settlement.id);
		if (siege == null) {
			return null;
		}
		return "&6&lSiege! &7wave &f" + Math.max(1, siege.wave) + "&8/&f" + siege.table.waves() + " &8| &7breached &f" + siege.breaches + "&8/&f" + SiegeRules.FAIL_AT;
	}

	/** Null when the siege began, otherwise why not. Admins and the nightly roll both come here. */
	public static @Nullable String start(Settlement settlement) {
		if (ACTIVE.containsKey(settlement.id)) {
			return "A siege is already under way.";
		}
		SiegeRules.Table table = SiegeRules.table(settlement.tier);
		if (table == null) {
			return "Sieges come to Hamlets and bigger.";
		}
		ServerLevel level = Tasks.server().getLevel(settlement.dimension);
		if (level == null) {
			return "That dimension is not loaded.";
		}
		Siege siege = new Siege(settlement.id, table, RANDOM.nextDouble() * Math.PI * 2);
		ACTIVE.put(settlement.id, siege);
		Settlements.notice(settlement, "Containment failure at outstation " + settlement.name + ".");
		Settlements.tell(settlement, "&c&lA siege! &7Monsters gather at the edge of the claim and march on the Cornerstone. Hold them back: ten that reach it and the night is lost.");
		for (ServerPlayer player : Tasks.server().getPlayerList().getPlayers()) {
			if (settlement.isMember(player.getUUID())) {
				Txt.title(player, "&cSiege!", "&7Defend " + settlement.name, 10, 60, 20);
			}
		}
		return null;
	}

	private static void tick() {
		nightly();
		for (Siege siege : List.copyOf(ACTIVE.values())) {
			run(siege);
		}
	}

	private static void nightly() {
		LocalDateTime now = LocalDateTime.now();
		long today = now.toLocalDate().toEpochDay();
		State state = STORE.get();
		if (now.getHour() < Config.get().siegeHour || state.rollDay == today) {
			return;
		}
		state.rollDay = today;
		STORE.markDirty();
		for (Settlement settlement : Settlements.all()) {
			if (settlement.tier < SiegeRules.MIN_TIER || ACTIVE.containsKey(settlement.id)) {
				continue;
			}
			boolean carried = state.carried.contains(settlement.id);
			SiegeRules.Roll roll = SiegeRules.nightly(RANDOM.nextDouble(), Config.get().siegeOneInDays, carried, onlineMembers(settlement));
			if (roll == SiegeRules.Roll.START && start(settlement) == null) {
				state.carried.remove(settlement.id);
			} else if (roll == SiegeRules.Roll.POSTPONE && !carried) {
				state.carried.add(settlement.id);
			}
		}
	}

	private static int onlineMembers(Settlement settlement) {
		int count = 0;
		for (ServerPlayer player : Tasks.server().getPlayerList().getPlayers()) {
			if (settlement.isMember(player.getUUID())) {
				count++;
			}
		}
		return count;
	}

	private static void run(Siege siege) {
		Settlement settlement = Settlements.byId(siege.settlementId);
		ServerLevel level = settlement == null ? null : Tasks.server().getLevel(settlement.dimension);
		if (settlement == null || level == null) {
			end(siege);
			return;
		}
		siege.seconds++;
		siege.waveSeconds++;
		Vec3 stone = Vec3.atCenterOf(settlement.center);
		List<ServerPlayer> viewers = viewers(siege, settlement, level);
		if (siege.toSpawn > 0) {
			spawnBatch(siege, settlement, level);
		}
		List<Mob> alive = Mobs.ownedBy(siege.owner).stream().filter(Mob::isAlive).toList();
		// An attacker that left with its chunk was not beaten. It counts as having got through, or walking away would win the siege.
		for (Mob mob : siege.seen) {
			if (mob.getRemovalReason() != null && !mob.getRemovalReason().shouldDestroy()) {
				siege.breaches += siege.bosses.contains(mob.getUUID()) ? SiegeRules.FAIL_AT : 1;
			}
		}
		siege.seen = alive;
		int regular = 0;
		for (Mob mob : alive) {
			if (!siege.bosses.contains(mob.getUUID())) {
				regular++;
			}
			if (SiegeRules.reached(mob.getX() - stone.x, mob.getY() - stone.y, mob.getZ() - stone.z)) {
				breach(siege, mob);
			} else {
				steer(mob, stone, siege);
			}
		}
		stomp(siege, level, alive);
		if (SiegeRules.lost(siege.breaches)) {
			lose(siege, settlement);
			return;
		}
		boolean bossAlive = alive.stream().anyMatch(mob -> siege.bosses.contains(mob.getUUID()));
		if (siege.seconds >= TIME_LIMIT_SECONDS) {
			boolean spawnedAll = siege.wave == siege.table.waves() && siege.toSpawn == 0 && (siege.finaleSpawned || siege.table.finale() == SiegeRules.Finale.NONE);
			if (spawnedAll && !bossAlive) {
				win(siege, settlement);
			} else {
				lose(siege, settlement);
			}
			return;
		}
		advance(siege, settlement, level, alive, regular, bossAlive);
		// The last kill may have ended it just now, and the bar with it.
		if (ACTIVE.get(siege.settlementId) == siege && (siege.wave > 0 || siege.finaleSpawned)) {
			showBar(siege, settlement, viewers);
		}
	}

	private static void advance(Siege siege, Settlement settlement, ServerLevel level, List<Mob> alive, int regular, boolean bossAlive) {
		if (siege.wave == 0) {
			startWave(siege, 1);
		} else if (siege.toSpawn == 0 && siege.wave < siege.table.waves() && SiegeRules.nextWaveReady(regular, siege.table.perWave(), siege.waveSeconds)) {
			startWave(siege, siege.wave + 1);
		} else if (siege.toSpawn == 0 && siege.wave == siege.table.waves() && regular == 0) {
			if (siege.table.finale() != SiegeRules.Finale.NONE && !siege.finaleSpawned) {
				spawnFinale(siege, settlement, level);
			} else if (!bossAlive) {
				win(siege, settlement);
			}
		}
	}

	private static void startWave(Siege siege, int wave) {
		siege.wave = wave;
		siege.waveSeconds = 0;
		siege.toSpawn = siege.table.perWave();
	}

	/** Members who are online, and everyone standing in or near the claim, see the bar; members who show up are counted as defenders. */
	private static List<ServerPlayer> viewers(Siege siege, Settlement settlement, ServerLevel level) {
		List<ServerPlayer> viewers = new ArrayList<>();
		double radius = settlement.claim().radius() + AROUND_CLAIM;
		for (ServerPlayer player : Tasks.server().getPlayerList().getPlayers()) {
			boolean near = player.level() == level && Math.abs(player.getX() - settlement.center.getX()) <= radius && Math.abs(player.getZ() - settlement.center.getZ()) <= radius;
			if (near || settlement.isMember(player.getUUID())) {
				viewers.add(player);
			}
			if (near && settlement.isMember(player.getUUID())) {
				siege.defenders.add(player.getUUID());
			}
		}
		return viewers;
	}

	private static void showBar(Siege siege, Settlement settlement, List<ServerPlayer> viewers) {
		String waves = siege.finaleSpawned ? "finale" : "wave &f" + siege.wave + "&8/&f" + siege.table.waves();
		siege.bar.setName(Txt.of("&6Siege of " + settlement.name + " &8| &7" + waves + " &8| &cbreached &f" + siege.breaches + "&8/&f" + SiegeRules.FAIL_AT));
		siege.bar.setProgress(Math.clamp(1 - siege.breaches / (float) SiegeRules.FAIL_AT, 0f, 1f));
		for (ServerPlayer player : List.copyOf(siege.bar.getPlayers())) {
			if (!viewers.contains(player)) {
				siege.bar.removePlayer(player);
			}
		}
		viewers.forEach(siege.bar::addPlayer);
	}

	private static void spawnBatch(Siege siege, Settlement settlement, ServerLevel level) {
		int level0 = mobLevel(level, settlement);
		for (int i = 0; i < SPAWNS_PER_SECOND && siege.toSpawn > 0; i++) {
			Vec3 spot = spawnSpot(level, settlement, siege, siege.nextPoint++ % SiegeRules.SPAWN_POINTS);
			if (spot == null) {
				continue;
			}
			int tier = SiegeRules.mobTier(siege.table, siege.wave, RANDOM.nextDouble());
			Mobs.spawnTiered(WAVE_MOBS.get(RANDOM.nextInt(WAVE_MOBS.size())), level, spot, level0, tier, siege.owner);
			siege.toSpawn--;
		}
	}

	private static void spawnFinale(Siege siege, Settlement settlement, ServerLevel level) {
		Vec3 spot = spawnSpot(level, settlement, siege, 0);
		if (spot == null) {
			return;
		}
		int mobLevel = mobLevel(level, settlement);
		SiegeRules.Table table = siege.table;
		Mob lead = switch (table.finale()) {
			case CAPTAIN -> SiegeMobs.captain(level, spot, mobLevel, table.finaleTier(), siege.owner);
			default -> SiegeMobs.warlord(level, spot, mobLevel, table.finaleTier(), siege.owner);
		};
		siege.bosses.add(lead.getUUID());
		String name = table.finale() == SiegeRules.Finale.CAPTAIN ? "The Siege Captain" : "The Warlord";
		if (table.finale() == SiegeRules.Finale.WARLORD_AND_RAM) {
			Vec3 ramSpot = spawnSpot(level, settlement, siege, 1);
			Mob ram = SiegeMobs.ram(level, ramSpot == null ? spot : ramSpot, mobLevel, siege.owner);
			siege.bosses.add(ram.getUUID());
			siege.ram = ram.getUUID();
			name = "The Warlord and a Battering Ram";
		}
		siege.finaleSpawned = true;
		Settlements.tell(settlement, "&4&l" + name + " &cmarch" + (table.finale() == SiegeRules.Finale.WARLORD_AND_RAM ? "" : "es") + " on the Cornerstone!");
	}

	private static int mobLevel(ServerLevel level, Settlement settlement) {
		return Danger.level(Danger.distance(level, settlement.center), level.getRandom());
	}

	/** A spot on the claim edge, or null while that edge is not loaded: a siege never loads chunks. */
	private static @Nullable Vec3 spawnSpot(ServerLevel level, Settlement settlement, Siege siege, int point) {
		for (int inset : EDGE_INSETS) {
			if (inset >= settlement.claim().radius()) {
				break;
			}
			double[] edge = SiegeRules.edgePoint(settlement.center.getX() + 0.5, settlement.center.getZ() + 0.5, settlement.claim().radius(), siege.baseAngle, point, inset);
			BlockPos column = BlockPos.containing(edge[0], settlement.center.getY(), edge[1]);
			if (!level.hasChunkAt(column)) {
				continue;
			}
			int y = level.getHeight(Heightmap.Types.MOTION_BLOCKING, column.getX(), column.getZ());
			BlockPos feet = new BlockPos(column.getX(), y, column.getZ());
			if (level.getFluidState(feet).isEmpty() && level.getFluidState(feet.below()).isEmpty()) {
				return new Vec3(edge[0], y, edge[1]);
			}
		}
		return null;
	}

	/** Monsters with nobody to chase walk to the Cornerstone; the ram never looks at anything else. */
	private static void steer(Mob mob, Vec3 stone, Siege siege) {
		boolean ram = mob.getUUID().equals(siege.ram);
		if (ram) {
			mob.setTarget(null);
		}
		if ((ram || mob.getTarget() == null) && mob.getNavigation().isDone()) {
			mob.getNavigation().moveTo(stone.x, stone.y, stone.z, 1.0);
		}
	}

	private static void breach(Siege siege, Mob mob) {
		boolean ram = mob.getUUID().equals(siege.ram);
		if (siege.bosses.contains(mob.getUUID())) {
			// A boss that reaches the stone keeps fighting there; it only counts once. The ram counts for all that is left.
			if (siege.counted.add(mob.getUUID())) {
				siege.breaches += ram ? SiegeRules.FAIL_AT : 1;
			}
			return;
		}
		siege.breaches++;
		mob.discard();
	}

	private static void stomp(Siege siege, ServerLevel level, List<Mob> alive) {
		if (siege.ram == null || siege.seconds < siege.nextStomp) {
			return;
		}
		for (Mob ram : alive) {
			if (!ram.getUUID().equals(siege.ram)) {
				continue;
			}
			boolean someoneNear = level.players().stream().anyMatch(player -> player.isAlive() && !player.isSpectator() && player.distanceToSqr(ram) <= STOMP_RANGE * STOMP_RANGE);
			if (!someoneNear) {
				return;
			}
			siege.nextStomp = siege.seconds + STOMP_EVERY_SECONDS;
			Sfx.play(level, ram.position(), SoundEvents.RAVAGER_ROAR, 3f, 0.6f);
			Telegraph circle = Telegraph.circle(level, ram.position(), STOMP_RADIUS, STOMP_TICKS, Moves.RED);
			circle.onFire(() -> {
				if (!ram.isAlive()) {
					return;
				}
				for (ServerPlayer player : level.players()) {
					if (circle.contains(player.position())) {
						Damage.deal(player, ram, Hit.mob(Vitals.maxHp(player) * STOMP_SHARE));
					}
				}
			});
			return;
		}
	}

	// How it ends

	private static void win(Siege siege, Settlement settlement) {
		SiegeRules.Table table = siege.table;
		long bank = SiegeRules.bankReward(table, rewardMultiplier);
		int essence = SiegeRules.essenceReward(table, rewardMultiplier);
		Settlements.treasury(settlement).give(bank, Reason.SIEGE, "Siege held");
		if (table.goods() > 0) {
			Settlements.addGoods(settlement, table.goods());
		}
		int paid = 0;
		for (UUID id : siege.defenders) {
			ServerPlayer player = Tasks.server().getPlayerList().getPlayer(id);
			if (player == null) {
				continue;
			}
			for (int left = essence; left > 0; left -= 64) {
				ItemStack stack = CustomItems.stack("feral_essence", Math.min(64, left));
				Gathering.give(player, stack);
			}
			Txt.send(player, "&aThe siege is broken! You receive &f" + essence + " &aFeral Essence.");
			paid++;
		}
		Sys.broadcast("Containment restored at outstation " + settlement.name + ". Treasury credited: " + Txt.num(bank) + " coins.");
		Settlements.tell(settlement, "&7" + paid + " defender" + (paid == 1 ? "" : "s") + " shared the spoils" + (table.goods() > 0 ? ", and " + table.goods() + " Trade Goods went to the Town Board." : "."));
		end(siege);
	}

	private static void lose(Siege siege, Settlement settlement) {
		long now = System.currentTimeMillis();
		settlement.haltedUntil = now + SiegeRules.FAIL_PRODUCTION_DAYS * DAY_MS;
		settlement.appealModPercent = SiegeRules.FAIL_APPEAL_PERCENT;
		settlement.appealModUntil = now + SiegeRules.FAIL_APPEAL_DAYS * DAY_MS;
		settlement.appeal = null;
		long loss = SiegeRules.failureLoss(Settlements.treasury(settlement).balance());
		if (loss > 0) {
			Settlements.treasury(settlement).take(loss, Reason.SIEGE, "Siege lost");
		}
		Settlements.changed();
		Sys.broadcast("Outstation " + settlement.name + " suspended after containment failure.");
		Settlements.tell(settlement, "&cThe siege is lost: the citizens stop working for " + SiegeRules.FAIL_PRODUCTION_DAYS + " days, the treasury loses "
			+ Txt.num(loss) + " coins and appeal drops 10% for " + SiegeRules.FAIL_APPEAL_DAYS + " days.");
		end(siege);
	}

	private static void end(Siege siege) {
		ACTIVE.remove(siege.settlementId);
		Mobs.endOwner(siege.owner);
		siege.bar.removeAllPlayers();
	}
}
