package com.civilcraft.world.rift;

import com.civilcraft.bestiary.Bestiary;
import com.civilcraft.core.Perms;
import com.civilcraft.core.Tasks;
import com.civilcraft.core.config.Config;
import com.civilcraft.core.data.JsonStore;
import com.civilcraft.core.text.Sys;
import com.civilcraft.core.hud.Sidebar;
import com.civilcraft.core.hud.ResearchLines;
import com.civilcraft.core.text.Txt;
import com.civilcraft.items.ability.signature.PrismBolt;
import com.civilcraft.items.relic.Relics;
import com.civilcraft.mobs.Danger;
import com.civilcraft.mobs.MobProfile;
import com.civilcraft.mobs.MobTiers;
import com.civilcraft.mobs.Mobs;
import com.civilcraft.mobs.boss.BossFight;
import com.civilcraft.politics.Perk;
import com.civilcraft.politics.Perks;
import com.civilcraft.settlement.Settlements;
import com.civilcraft.stats.damage.DamageEvents;
import com.civilcraft.world.boss.EventSites;
import com.civilcraft.world.capitol.Capitol;
import com.civilcraft.world.tunnel.Tunnel;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.function.DoubleSupplier;
import java.util.function.ToDoubleFunction;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerEntityEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.minecraft.commands.Commands;
import net.minecraft.commands.arguments.IntegerArgument;
import net.minecraft.commands.arguments.StringArgument;
import net.minecraft.commands.suggestions.SuggestionProviders;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/**
 * Biome incursions: every 45 minutes a rift opens 120 to 300 blocks from a random player in ring I or beyond, on loaded
 * ground only, and is announced with its coordinates. See {@link Rift} for what happens inside.
 */
public final class Rifts {
	public static class Fester {
		public int x;
		public int z;
		public long until;
	}

	public static class State {
		public long nextOpenAt;
		public List<Fester> festers = new ArrayList<>();
		/** When each rift festered, newest last, for the last-24-hours count. */
		public List<Long> festerLog = new ArrayList<>();
	}

	static final String TAG = "cc_rift_";
	private static final JsonStore<State> STORE = JsonStore.open("rifts.json", State.class, State::new);
	private static final long DAY_MS = 24 * 3_600_000L;
	private static final int ATTEMPTS = 40;
	private static final int CANDIDATES = 4;
	private static final int MAX_OPEN = 3;
	private static final List<Rift> ACTIVE = new ArrayList<>();
	private static final List<ToDoubleFunction<RiftType>> WEIGHTS = new ArrayList<>();
	private static final List<DoubleSupplier> REWARDS = new ArrayList<>();
	private static int nextId = 1;
	private static int minRing = 1;
	private static int tierBonus;
	private static int intervalOverrideMinutes;

	private static final double NEAR_RIFT = 48;
	private static final int NEAR_RIFT_LOSS = 10;

	/** Active open rift positions and labels for the Minimap. */
	public static List<MapMarker> activeMarkers() {
		List<MapMarker> out = new ArrayList<>();
		for (Rift r : ACTIVE) {
			out.add(new MapMarker(r.type.title + " Rift", r.centre.x, r.centre.z));
		}
		return out;
	}

	public record MapMarker(String label, double x, double z) {
	}

	private Rifts() {
	}

	public static void init() {
		Sidebar.addLine(3, Rifts::fidelityLine);
		Relics.setIncursionLocator(Rifts::nearestTo);
		Bestiary.setRiftSpawn(RiftMobs::isRiftMob);
		PrismBolt.riftMobs(RiftMobs::isRiftMob);
		DamageEvents.AFTER_HIT.register((victim, attacker, amount, crit, kind) -> {
			if (attacker instanceof ServerPlayer player && RiftMobs.isRiftMob(victim)) {
				Rift rift = of(victim);
				if (rift != null) {
					rift.hurt(player.getUUID(), amount);
				}
			}
			if (attacker instanceof Mob mob && "rift_rimebound".equals(Mobs.profile(mob).typeId()) && victim instanceof ServerPlayer) {
				victim.addEffect(new net.minecraft.world.effect.MobEffectInstance(net.minecraft.world.effect.MobEffects.SLOWNESS, 60, 1));
			}
		});
		DamageEvents.MOB_KILLED.register((killer, mob, profile, shares) -> {
			if (RiftMobs.isRiftMob(profile)) {
				Rift rift = of(mob);
				if (rift != null) {
					rift.mobDied(mob);
				}
			}
		});
		BossFight.ENDED.register((fight, defeated) -> {
			for (Rift rift : List.copyOf(ACTIVE)) {
				if (fight.boss().entityTags().contains(TAG + rift.id)) {
					rift.guardianDown(defeated);
				}
			}
		});
		ServerEntityEvents.ENTITY_LOAD.register((entity, level) -> {
			if (entity instanceof Mob mob && mob instanceof Enemy && !mob.isLoadedFromDisk()) {
				strengthen(mob, level);
			}
		});
		ServerLifecycleEvents.SERVER_STARTED.register(server -> {
			ACTIVE.clear();
			long now = System.currentTimeMillis();
			State state = STORE.get();
			state.festers.removeIf(f -> f.until < now);
			state.festerLog.removeIf(t -> t < now - DAY_MS);
			state.nextOpenAt = Math.max(state.nextOpenAt, now + 120_000);
			STORE.markDirty();
			Tasks.every(20, Rifts::tick);
		});
		ServerLifecycleEvents.SERVER_STOPPING.register(server -> {
			for (Rift rift : List.copyOf(ACTIVE)) {
				rift.finish(false, false);
			}
			ACTIVE.clear();
		});
		CommandRegistrationCallback.EVENT.register((dispatcher, context, selection) -> dispatcher.register(Commands.literal("cca")
			.then(Commands.literal("rift").requires(Perms.admin())
				.then(Commands.literal("open")
					.executes(c -> openCommand(c.getSource().getPlayerOrException(), null, 0))
					.then(Commands.argument("type", StringArgument.word())
						.suggests(SuggestionProviders.serverOnly((server, c, b) -> {
							for (RiftType type : RiftType.values()) {
								b.suggest(type.id);
							}
							return b.buildFuture();
						}))
						.executes(c -> openCommand(c.getSource().getPlayerOrException(), StringArgument.getString(c, "type"), 0))
						.then(Commands.argument("tier", IntegerArgument.integer(1, 5))
							.executes(c -> openCommand(c.getSource().getPlayerOrException(), StringArgument.getString(c, "type"),
								IntegerArgument.getInteger(c, "tier"))))))
				.then(Commands.literal("close").executes(c -> {
					int count = ACTIVE.size();
					for (Rift rift : List.copyOf(ACTIVE)) {
						rift.finish(false, false);
					}
					ACTIVE.clear();
					c.getSource().sendSuccess(() -> Component.literal("Closed " + count + " rift(s)."), true);
					return count;
				})))));
	}

	/** Which rift a mob belongs to, or null. */
	private static @Nullable Rift of(net.minecraft.world.entity.Entity entity) {
		for (String tag : entity.entityTags()) {
			if (tag.startsWith(TAG)) {
				int id = Integer.parseInt(tag.substring(TAG.length()));
				for (Rift rift : ACTIVE) {
					if (rift.id == id) {
						return rift;
					}
				}
			}
		}
		return null;
	}

	/** Where each copy's way in is, read once: the sites are fixed for a copy. */
	private static final java.util.Map<String, BlockPos> ARRIVALS = new java.util.concurrent.ConcurrentHashMap<>();

	/** The fidelity shown in a copy {@code distance} blocks from its way in: its own, scaled down the way home's falls. */
	static int copyReading(int fidelity, double distance) {
		return (int) Math.round(fidelity * Danger.fidelity(distance) / 100.0);
	}

	private static Component fidelityLine(ServerPlayer player) {
		// In a copy the line says which one and how true it is: the copy's own fidelity at its way in, falling the further one
		// walks from there as it does at home. Only the reading falls; the copy's ground, ores and creatures keep to its depth.
		int copy = Tunnel.copyNumber(player.level());
		if (copy > 0) {
			com.civilcraft.world.copies.Copy here = com.civilcraft.world.copies.Copies.of(player.level());
			String noticed = com.civilcraft.world.copies.Notice.word(player);
			if (here.uncounted()) {
				return Txt.of("&dCopy 103.5 &8no readings");
			}
			BlockPos way = ARRIVALS.computeIfAbsent(here.number, number -> com.civilcraft.world.copies.CopyWorlds.sites(here).arrival());
			double out = Math.sqrt(Math.pow(player.getX() - way.getX(), 2) + Math.pow(player.getZ() - way.getZ(), 2));
			return Txt.of("&bCopy " + here.number + " &f" + copyReading(here.fidelity, out) + "%" + (noticed.isEmpty() ? "" : " &8| " + noticed));
		}
		// The rings are drawn round the Capitol. The End was never poured, so it has no place among them.
		if (player.level().dimension() == net.minecraft.world.level.Level.END) {
			return null;
		}
		double distance = Danger.distance(player.level(), player.blockPosition());
		int fidelity = Danger.fidelity(distance);
		for (Rift rift : ACTIVE) {
			if (!rift.done() && rift.level == player.level() && rift.centre.distanceToSqr(player.position()) <= NEAR_RIFT * NEAR_RIFT) {
				fidelity = Math.max(0, fidelity - NEAR_RIFT_LOSS);
				break;
			}
		}
		return Txt.of(zoneLine(Danger.ring(distance).name(), fidelity));
	}

	/** Has to fit the sidebar's {@link ResearchLines#MAX_WIDTH} letters with the longest ring name there is. */
	static String zoneLine(String ring, int fidelity) {
		return "&7Fidelity &f" + fidelity + "% &8" + ring.replace(" Lands", "");
	}

	public static List<Rift> active() {
		return List.copyOf(ACTIVE);
	}

	/** Opens a rift of {@code type} (null: by the biome) at {@code tier} (0: by the ring) around {@code at}. */
	public static @Nullable Rift openAt(ServerLevel level, Vec3 at, @Nullable RiftType type, int tier) {
		RiftType chosen = type != null ? type : biomeType(level, BlockPos.containing(at));
		if (chosen == null) {
			chosen = RiftType.THORNWILD;
		}
		int ringTier = tier > 0 ? tier : tierAt(level, BlockPos.containing(at));
		Rift rift = new Rift(nextId++, chosen, RiftTier.of(ringTier), level, at);
		rift.open(Config.get().riftOpenMinutes);
		ACTIVE.add(rift);
		Sys.broadcast("Unscheduled tunnel at " + (int) at.x + ", " + (int) at.z + ". Depth " + Txt.roman(rift.tier.number()) + ".");
		Txt.broadcast("&5A purple beam marks the " + chosen.title + " tunnel. It closes in " + Config.get().riftOpenMinutes + " minutes.");
		return rift;
	}

	/** Rifts that festered within the last {@code hours} hours. */
	public static int festeredSince(int hours) {
		long since = System.currentTimeMillis() - hours * 3_600_000L;
		return (int) STORE.get().festerLog.stream().filter(t -> t >= since).count();
	}

	/** Forces the minutes between rifts (0 restores the configured interval). */
	public static void forceInterval(int minutes) {
		intervalOverrideMinutes = minutes;
		// A shorter interval should show at once, not after the old, longer wait runs out.
		if (minutes > 0) {
			State state = STORE.get();
			state.nextOpenAt = Math.min(state.nextOpenAt, System.currentTimeMillis() + minutes * 60_000L);
			STORE.markDirty();
		}
	}

	/** Raises every new rift by this many tiers (at most V). */
	public static void setTierBonus(int tiers) {
		tierBonus = tiers;
	}

	/** Rifts open only in this ring or beyond: 1 is the default (none in the calm lands), 2 also keeps ring I calm. */
	public static void setMinRing(int ring) {
		minRing = ring;
	}

	/** Multiplies the close rewards by what {@code factor} says, on top of Rift Watch and the Lodestar. */
	public static void addRewardMultiplier(DoubleSupplier factor) {
		REWARDS.add(factor);
	}

	/** How much more a type's biomes are favoured when picking where the next rift opens; seasons use it. */
	public static void addTypeWeight(ToDoubleFunction<RiftType> weight) {
		WEIGHTS.add(weight);
	}

	static double rewardScale(ServerPlayer player) {
		double scale = Perks.multiplier(Perk.RIFT_WATCH) * (1 + Relics.incursionRewardPercent(player) / 100);
		for (DoubleSupplier factor : REWARDS) {
			scale *= factor.getAsDouble();
		}
		return scale;
	}

	static void fester(Rift rift) {
		State state = STORE.get();
		Fester fester = new Fester();
		fester.x = (int) rift.centre.x;
		fester.z = (int) rift.centre.z;
		long now = System.currentTimeMillis();
		fester.until = now + Config.get().riftFesterMinutes * 60_000L;
		// What has run out goes now. Every hostile spawn reads this list, so it must not grow for the whole uptime.
		state.festers.removeIf(old -> old.until < now);
		state.festerLog.removeIf(time -> time < now - DAY_MS);
		state.festers.add(fester);
		state.festerLog.add(now);
		STORE.markDirty();
	}

	public static @Nullable Vec3 nearestTo(ServerPlayer player) {
		Vec3 best = null;
		for (Rift rift : ACTIVE) {
			if (rift.level == player.level() && !rift.done() && (best == null || rift.centre.distanceToSqr(player.position()) < best.distanceToSqr(player.position()))) {
				best = rift.centre;
			}
		}
		return best;
	}

	private static void tick() {
		Config config = Config.get();
		ACTIVE.removeIf(Rift::done);
		for (Rift rift : List.copyOf(ACTIVE)) {
			rift.tick(config.riftOpenMinutes, config.riftActivationRadius);
		}
		State state = STORE.get();
		long now = System.currentTimeMillis();
		if (now < state.nextOpenAt || ACTIVE.size() >= MAX_OPEN) {
			return;
		}
		Rift rift = openRandom();
		int minutes = intervalOverrideMinutes > 0 ? intervalOverrideMinutes : config.riftIntervalMinutes;
		state.nextOpenAt = now + (rift != null ? minutes * 60_000L : 60_000L);
		STORE.markDirty();
	}

	private static @Nullable Rift openRandom() {
		List<ServerPlayer> candidates = new ArrayList<>();
		for (ServerPlayer player : Tasks.server().getPlayerList().getPlayers()) {
			if (player.level().dimension() == Level.OVERWORLD && Danger.ring(Danger.distance(player.level(), player.blockPosition())).index() >= minRing) {
				candidates.add(player);
			}
		}
		if (candidates.isEmpty()) {
			return null;
		}
		ServerPlayer anchor = candidates.get(Tasks.server().overworld().getRandom().nextInt(candidates.size()));
		ServerLevel level = anchor.level();
		Config config = Config.get();
		List<Vec3> spots = new ArrayList<>();
		List<RiftType> types = new ArrayList<>();
		var random = level.getRandom();
		for (int i = 0; i < ATTEMPTS && spots.size() < CANDIDATES; i++) {
			double angle = random.nextDouble() * Math.PI * 2;
			double reach = config.riftMinDistance + random.nextDouble() * (config.riftMaxDistance - config.riftMinDistance);
			Vec3 spot = EventSites.ground(level, (int) (anchor.getX() + Math.cos(angle) * reach), (int) (anchor.getZ() + Math.sin(angle) * reach));
			if (spot == null || !allowed(level, spot)) {
				continue;
			}
			RiftType type = biomeType(level, BlockPos.containing(spot));
			if (type != null) {
				spots.add(spot);
				types.add(type);
			}
		}
		if (spots.isEmpty()) {
			return null;
		}
		double total = 0;
		double[] weights = new double[spots.size()];
		for (int i = 0; i < weights.length; i++) {
			weights[i] = weight(types.get(i));
			total += weights[i];
		}
		double pick = random.nextDouble() * total;
		int chosen = 0;
		while (chosen < weights.length - 1 && pick >= weights[chosen]) {
			pick -= weights[chosen++];
		}
		return openAt(level, spots.get(chosen), types.get(chosen), 0);
	}

	private static double weight(RiftType type) {
		double weight = 1;
		for (ToDoubleFunction<RiftType> source : WEIGHTS) {
			weight *= source.applyAsDouble(type);
		}
		return weight;
	}

	private static boolean allowed(ServerLevel level, Vec3 spot) {
		BlockPos pos = BlockPos.containing(spot);
		if (Danger.ring(Danger.distance(level, pos)).index() < minRing) {
			return false;
		}
		Vec3 capitol = Vec3.atBottomCenterOf(Capitol.center());
		if (Math.hypot(spot.x - capitol.x, spot.z - capitol.z) < Config.get().riftCapitolBuffer) {
			return false;
		}
		return Settlements.at(level, pos) == null && Settlements.nearestDistance(level.dimension(), pos) > 48;
	}

	private static @Nullable RiftType biomeType(ServerLevel level, BlockPos pos) {
		return level.getBiome(pos).unwrapKey().map(key -> RiftType.ofBiome(key.identifier().getPath())).orElse(null);
	}

	private static int tierAt(ServerLevel level, BlockPos pos) {
		int ring = Math.max(1, Danger.ring(Danger.distance(level, pos)).index());
		return Math.min(5, RiftTier.forRing(ring, level.getRandom().nextDouble()) + tierBonus);
	}

	/** New hostile spawns inside a festering rift's reach come one tier higher. */
	private static void strengthen(Mob mob, ServerLevel level) {
		List<Fester> festers = STORE.get().festers;
		if (festers.isEmpty() || level.dimension() != Level.OVERWORLD) {
			return;
		}
		MobProfile profile = Mobs.storedProfile(mob);
		if (profile == null || profile.typeId() != null || profile.tier() >= MobTiers.MAX) {
			return;
		}
		long now = System.currentTimeMillis();
		double reach = Config.get().riftFesterRadius;
		for (Fester fester : festers) {
			if (fester.until > now && Math.hypot(mob.getX() - fester.x, mob.getZ() - fester.z) <= reach) {
				int tier = profile.tier() + 1;
				double hp = profile.maxHp() / MobTiers.tier(profile.tier()).hp() * MobTiers.tier(tier).hp();
				Mobs.apply(mob, new MobProfile(null, profile.family(), profile.level(), tier, hp, profile.damage(), profile.defense()), null);
				return;
			}
		}
	}

	private static int openCommand(ServerPlayer player, @Nullable String typeName, int tier) {
		RiftType type = typeName == null ? null : RiftType.byName(typeName);
		if (typeName != null && type == null) {
			player.sendSystemMessage(Component.literal("Types: " + String.join(", ", java.util.Arrays.stream(RiftType.values()).map(t -> t.id).toList())));
			return 0;
		}
		Vec3 ahead = player.position().add(player.getLookAngle().multiply(1, 0, 1).normalize().scale(14));
		Vec3 spot = EventSites.ground(player.level(), (int) ahead.x, (int) ahead.z);
		if (spot == null) {
			spot = player.position();
		}
		return openAt(player.level(), spot, type, tier) != null ? 1 : 0;
	}
}
