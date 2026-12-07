package com.civilcraft.politics.crisis;

import com.civilcraft.core.Tasks;
import com.civilcraft.core.text.Txt;
import com.civilcraft.economy.Reason;
import com.civilcraft.economy.Treasury;
import com.civilcraft.mobs.Danger;
import com.civilcraft.mobs.Family;
import com.civilcraft.mobs.Loot;
import com.civilcraft.mobs.MobProfile;
import com.civilcraft.mobs.MobTiers;
import com.civilcraft.mobs.MobType;
import com.civilcraft.mobs.Mobs;
import com.civilcraft.politics.ActLog;
import com.civilcraft.politics.crisis.CrisisState.Captain;
import com.civilcraft.settlement.Settlement;
import com.civilcraft.settlement.Settlements;
import com.civilcraft.stats.damage.DamageEvents;
import com.civilcraft.vfx.Displays;
import com.civilcraft.vfx.Scene;
import com.civilcraft.vfx.SceneVfx;
import com.civilcraft.vfx.Xf;
import com.civilcraft.world.boss.EventSites;
import com.civilcraft.world.capitol.Capitol;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ThreadLocalRandom;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/** The three Bandit Captains of the Bandit Kings crisis: placed on the busiest roads, roaming them, marked and paid for when the Bounty Board is up. */
final class Bandits {
	private static final String OWNER = "crisis:bandit_kings";
	private static final String[] NAMES = {"Gallow Jack", "Black Marrow", "Rook Dunmere"};
	private static final int CAPTAINS = 3;
	private static final int CHAMPION = 5;
	private static final double VINDICATOR_HEALTH = 24;
	private static final int SPAWN_SECONDS = 10;
	private static final int BEAM_COLOUR = 0xFF3322;

	private static final List<MobType> TYPES = new ArrayList<>();
	private static final Map<String, Mob> LIVE = new HashMap<>();
	private static final Map<String, Scene> BEAMS = new HashMap<>();

	private Bandits() {
	}

	/** Defines the captain types; they must exist before a world does. */
	static void register() {
		for (int i = 0; i < NAMES.length; i++) {
			TYPES.add(MobType.define("bandit_captain_" + (i + 1), EntityTypes.VINDICATOR).name(NAMES[i] + ", Bandit Captain").family(Family.ILLAGER)
				.equip(EquipmentSlot.MAINHAND, "minecraft:iron_axe")
				.drops(Loot.of(Loot.drop("minecraft:emerald", 6, 14, 1.0), Loot.drop("feral_essence", 15, 30, 1.0))));
		}
	}

	static void init() {
		DamageEvents.MOB_KILLED.register((killer, mob, profile, shares) -> {
			if (profile.typeId() != null && profile.typeId().startsWith("bandit_captain_")) {
				killed(mob.getUUID(), profile.typeId(), killer != null ? killer.getUUID() : topShare(shares));
			}
		});
	}

	private static @Nullable UUID topShare(Map<UUID, Double> shares) {
		return shares.entrySet().stream().max(Map.Entry.comparingByValue()).map(Map.Entry::getKey).orElse(null);
	}

	/** Picks a road for each captain: from the Capitol to one of the settlements with the most members, or an open bearing when there are fewer. */
	static void plan(CrisisState state) {
		List<Settlement> busiest = new ArrayList<>(Settlements.all().stream().filter(s -> s.dimension.equals(Level.OVERWORLD)).toList());
		busiest.sort(Comparator.comparingInt((Settlement s) -> s.members.size()).reversed());
		BlockPos capitol = Capitol.center();
		state.captains.clear();
		for (int i = 0; i < CAPTAINS; i++) {
			Captain captain = new Captain();
			captain.name = NAMES[i];
			captain.fromX = capitol.getX();
			captain.fromZ = capitol.getZ();
			if (i < busiest.size()) {
				captain.toX = busiest.get(i).center.getX();
				captain.toZ = busiest.get(i).center.getZ();
			} else {
				double angle = Math.PI * 2 * i / CAPTAINS + 0.5;
				captain.toX = capitol.getX() + (int) (Math.cos(angle) * 700);
				captain.toZ = capitol.getZ() + (int) (Math.sin(angle) * 700);
			}
			state.captains.add(captain);
		}
		Crises.save();
	}

	/** Keeps the captains in the world and moving, and their beams on while the Bounty Board is up. */
	static void tick(int second) {
		CrisisEngine engine = Crises.engine();
		if (engine == null || engine.active() != CrisisType.BANDIT_KINGS || second % SPAWN_SECONDS != 0) {
			return;
		}
		ServerLevel level = Tasks.server().overworld();
		for (Captain captain : engine.state().captains) {
			if (captain.dead) {
				continue;
			}
			Mob mob = LIVE.get(captain.name);
			if (mob == null || mob.isRemoved()) {
				spawn(level, captain);
			} else if (mob.getTarget() == null && mob.getNavigation().isDone()) {
				roam(level, captain, mob);
			}
		}
		refresh();
	}

	private static Vec3 onRoad(Captain captain, double t) {
		return new Vec3(captain.fromX + (captain.toX - captain.fromX) * t, 0, captain.fromZ + (captain.toZ - captain.fromZ) * t);
	}

	/** Only where the chunk is already loaded: nothing here pulls chunks in. */
	private static void spawn(ServerLevel level, Captain captain) {
		Vec3 spot = onRoad(captain, LIVE.containsKey(captain.name) ? ThreadLocalRandom.current().nextDouble(0.2, 0.8) : 0.5);
		Vec3 ground = EventSites.ground(level, (int) spot.x, (int) spot.z);
		if (ground == null) {
			return;
		}
		MobType type = TYPES.get(Math.max(0, List.of(NAMES).indexOf(captain.name)));
		int mobLevel = Danger.level(Danger.distance(level, BlockPos.containing(ground)), level.getRandom());
		Mob mob = Mobs.spawn(type, level, ground, OWNER);
		Mobs.apply(mob, new MobProfile(type.id(), Family.ILLAGER, mobLevel, CHAMPION, MobTiers.maxHp(VINDICATOR_HEALTH, mobLevel, CHAMPION), 0, 0), type);
		LIVE.put(captain.name, mob);
	}

	private static void roam(ServerLevel level, Captain captain, Mob mob) {
		Vec3 goal = onRoad(captain, ThreadLocalRandom.current().nextDouble(0.15, 0.85));
		BlockPos pos = BlockPos.containing(goal.x, mob.getY(), goal.z);
		if (level.isLoaded(pos)) {
			Vec3 ground = EventSites.ground(level, pos.getX(), pos.getZ());
			if (ground != null) {
				mob.getNavigation().moveTo(ground.x, ground.y, ground.z, 1.0);
			}
		}
	}

	/** Puts a sky beam on every living captain while the bounty stands, and takes it off otherwise. */
	static void refresh() {
		Effects effects = Crises.current();
		boolean marked = effects != null && effects.bounty;
		BEAMS.entrySet().removeIf(entry -> {
			Mob mob = LIVE.get(entry.getKey());
			if (!marked || mob == null || mob.isRemoved()) {
				entry.getValue().stop();
				return true;
			}
			return false;
		});
		if (!marked) {
			return;
		}
		for (Map.Entry<String, Mob> entry : LIVE.entrySet()) {
			Mob mob = entry.getValue();
			if (!mob.isRemoved() && !BEAMS.containsKey(entry.getKey())) {
				Scene scene = Scene.on(mob).budget(SceneVfx.Kind.COSMETIC, 1);
				var core = Displays.glow(Displays.block(Displays.concrete(BEAM_COLOUR), Xf.at(-0.15, 0, -0.15).scale(0.3f, 300f, 0.3f)), BEAM_COLOUR);
				scene.add(Displays.viewRange(Displays.fullBright(core), 32f));
				BEAMS.put(entry.getKey(), scene.start());
			}
		}
	}

	private static void killed(UUID mob, String typeId, @Nullable UUID killer) {
		CrisisEngine engine = Crises.engine();
		if (engine == null || engine.active() != CrisisType.BANDIT_KINGS) {
			return;
		}
		int index = Integer.parseInt(typeId.substring(typeId.lastIndexOf('_') + 1)) - 1;
		if (index >= engine.state().captains.size()) {
			return;
		}
		Captain captain = engine.state().captains.get(index);
		captain.dead = true;
		LIVE.remove(captain.name);
		Scene beam = BEAMS.remove(captain.name);
		if (beam != null) {
			beam.stop();
		}
		Effects effects = Crises.current();
		long pay = effects != null && effects.bounty && killer != null ? CrisisEngine.bounty(engine.state().bountyPaid) : 0;
		pay = Math.min(pay, Treasury.national().balance());
		if (pay > 0 && Treasury.national().payTo(killer, pay, Reason.POLITICS, "Bounty on " + captain.name)) {
			engine.state().bountyPaid += pay;
			ServerPlayer player = Tasks.server().getPlayerList().getPlayer(killer);
			ActLog.log("The Bounty Board paid " + Txt.num(pay) + " for " + captain.name + ".");
			if (player != null) {
				Txt.send(player, "&6The Bounty Board pays you &e" + Txt.num(pay) + " &6for " + captain.name + ".");
			}
		}
		Crises.save();
	}

	/** Removes every captain from the world; the crisis is over or the server is stopping. */
	static void reset() {
		LIVE.clear();
		BEAMS.values().forEach(Scene::stop);
		BEAMS.clear();
	}

	static void end() {
		Mobs.endOwner(OWNER);
		reset();
	}
}
