package com.civilcraft.world.structure;

import com.civilcraft.core.Tasks;
import com.civilcraft.core.config.Config;
import com.civilcraft.core.data.JsonStore;
import com.civilcraft.core.guide.Cues;
import com.civilcraft.core.text.Sys;
import com.civilcraft.minimap.Minimap;
import com.civilcraft.world.boss.EventSites;
import com.civilcraft.world.capitol.Capitol;
import com.civilcraft.world.tunnel.CopyWorlds;
import com.civilcraft.world.tunnel.Depth;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ThreadLocalRandom;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.player.AttackEntityCallback;
import net.fabricmc.fabric.api.event.player.UseBlockCallback;
import net.fabricmc.fabric.api.event.player.UseEntityCallback;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/**
 * Prebuilt structures that turn up in the wild: in the overworld from Ring I outward and in the open copy worlds. Every
 * 30 seconds each world with players may get one, within a cap and a cooldown. Each placed site is kept with what was
 * there before so it can be put back (see {@link Placer}).
 */
public final class Structures {
	static final class Data {
		List<PlacedSite> sites = new ArrayList<>();
	}

	static final int PERIOD = 20 * 30;
	/** The first site of a world waits 5 to 10 minutes after the server starts. */
	static final int FIRST_MIN = 20 * 60 * 5;
	static final int FIRST_MAX = 20 * 60 * 10;
	static final int TRIES = 12;
	static final int NEAREST = 96;
	static final int FURTHEST = 144;
	static final int CUE_RADIUS = 300;
	static final int CUE_SECONDS = 60;
	/** A site keeps its pin on the minimap until opened or this long. */
	static final int PIN_TICKS = 20 * 60 * 30;
	/** Recycling leaves a site alone while anyone is within this many blocks. */
	static final int RECYCLE_SPACE = 256;

	private static final JsonStore<Data> STORE = JsonStore.open("structure_sites.json", Data.class, Data::new);
	private static final List<Placer.Work> JOBS = new ArrayList<>();
	private static final Map<String, Long> NEXT = new HashMap<>();

	private Structures() {
	}

	public static void init() {
		ServerLifecycleEvents.SERVER_STARTED.register(server -> {
			Tasks.every(PERIOD, Structures::tick);
			Tasks.every(1, Structures::pump);
		});
		ServerLifecycleEvents.SERVER_STOPPED.register(server -> {
			JOBS.clear();
			NEXT.clear();
		});
		UseBlockCallback.EVENT.register((player, level, hand, hit) -> {
			if (player instanceof ServerPlayer && level instanceof ServerLevel server && hand == InteractionHand.MAIN_HAND) {
				opened(server, hit.getBlockPos());
			}
			return InteractionResult.PASS;
		});
		// The stands are scenery: they cannot be hit, moved or stripped.
		AttackEntityCallback.EVENT.register((player, level, hand, entity, hit) ->
			entity.entityTags().contains(Placer.TAG) ? InteractionResult.FAIL : InteractionResult.PASS);
		UseEntityCallback.EVENT.register((player, level, hand, entity, hit) ->
			entity.entityTags().contains(Placer.TAG) ? InteractionResult.FAIL : InteractionResult.PASS);
		Minimap.addMarkers(Structures::markers);
		Guards.init();
		StructureCommand.init();
	}

	// ------------------------------------------------------------------ the record

	/** Every placed site, oldest first. */
	public static List<PlacedSite> sites() {
		return Collections.unmodifiableList(STORE.get().sites);
	}

	static void add(PlacedSite site) {
		STORE.get().sites.add(site);
		STORE.markDirty();
	}

	static void remove(PlacedSite site) {
		STORE.get().sites.remove(site);
		STORE.markDirty();
	}

	static void save() {
		STORE.markDirty();
	}

	static void queue(Placer.Work work) {
		JOBS.add(work);
	}

	private static void pump() {
		if (!JOBS.isEmpty()) {
			JOBS.removeIf(job -> job.step(Placer.BATCH));
		}
	}

	static String key(ServerLevel level) {
		return level.dimension().identifier().toString();
	}

	static @Nullable ServerLevel levelOf(PlacedSite site) {
		return Tasks.server().getLevel(ResourceKey.create(Registries.DIMENSION, Identifier.parse(site.dimension)));
	}

	/** The site nearest to {@code pos} in this level, or null if it has none. */
	public static @Nullable PlacedSite nearest(ServerLevel level, BlockPos pos) {
		PlacedSite best = null;
		double bestDistance = Double.MAX_VALUE;
		for (PlacedSite site : sites()) {
			if (site.dimension.equals(key(level))) {
				double distance = Math.hypot(site.centreX() - pos.getX(), site.centreZ() - pos.getZ());
				if (distance < bestDistance) {
					best = site;
					bestDistance = distance;
				}
			}
		}
		return best;
	}

	private static void opened(ServerLevel level, BlockPos pos) {
		long packed = pos.asLong();
		String key = key(level);
		for (PlacedSite site : sites()) {
			if (!site.opened && site.dimension.equals(key) && site.containers.contains(packed)) {
				site.opened = true;
				STORE.markDirty();
			}
		}
	}

	/** Pins for the minimap: sites in the overworld nobody has opened, after the cue's own pin has run out. */
	private static List<Minimap.Marker> markers() {
		List<Minimap.Marker> markers = new ArrayList<>();
		long now = Tasks.server().overworld().getGameTime();
		String overworld = key(Tasks.server().overworld());
		for (PlacedSite site : sites()) {
			long age = now - site.placedTick;
			if (!site.opened && site.dimension.equals(overworld) && age >= CUE_SECONDS * 20 && age < PIN_TICKS) {
				markers.add(new Minimap.Marker(site.centreX(), site.centreZ(), Sites.name(site.spec)));
			}
		}
		return markers;
	}

	// ------------------------------------------------------------------ the scheduler

	private static void tick() {
		if (!Config.get().structureSites) {
			return;
		}
		sites().stream().filter(Structures::gone).toList().forEach(Structures::remove);
		long now = Tasks.tick();
		List<ServerLevel> worlds = new ArrayList<>();
		worlds.add(Tasks.server().overworld());
		for (int copy : CopyWorlds.openCopies()) {
			if (!Depth.heaven(copy)) {
				worlds.add(CopyWorlds.open(copy));
			}
		}
		for (ServerLevel level : worlds) {
			List<ServerPlayer> players = level.players().stream().filter(player -> player.isAlive() && !player.isSpectator()).toList();
			if (players.isEmpty()) {
				continue;
			}
			String key = key(level);
			Long next = NEXT.get(key);
			if (next == null) {
				NEXT.put(key, now + ThreadLocalRandom.current().nextInt(FIRST_MIN, FIRST_MAX));
				continue;
			}
			if (now < next) {
				continue;
			}
			boolean overworld = !com.civilcraft.world.tunnel.Tunnel.isCopy(level);
			Config config = Config.get();
			int cap = overworld ? config.structureSitesOverworld : config.structureSitesPerCopy;
			if (sites().stream().filter(site -> site.dimension.equals(key)).count() >= cap) {
				if (config.structureRecycle) {
					recycleOldest(level, players);
				}
				continue;
			}
			if (spawn(level, players)) {
				NEXT.put(key, now + config.structureCooldownMinutes * 20L * 60);
			}
		}
	}

	/** A record of a copy world that has closed. Its ground went with it. */
	private static boolean gone(PlacedSite site) {
		String path = Identifier.parse(site.dimension).getPath();
		if (!path.startsWith("copy_")) {
			return false;
		}
		try {
			return !CopyWorlds.isOpen(Integer.parseInt(path.substring("copy_".length())));
		} catch (NumberFormatException e) {
			return false;
		}
	}

	private static void recycleOldest(ServerLevel level, List<ServerPlayer> players) {
		String key = key(level);
		PlacedSite oldest = sites().stream().filter(site -> site.opened && site.dimension.equals(key))
			.filter(site -> players.stream().noneMatch(player -> Math.hypot(player.getX() - site.centreX(), player.getZ() - site.centreZ()) < RECYCLE_SPACE))
			.min(Comparator.comparingLong(site -> site.placedTick)).orElse(null);
		if (oldest != null) {
			Placer.restore(level, oldest, false);
		}
	}

	/** Tries a few places round a random player outside the Capitol. True when a site went up. */
	private static boolean spawn(ServerLevel level, List<ServerPlayer> players) {
		ThreadLocalRandom random = ThreadLocalRandom.current();
		List<ServerPlayer> pool = players.stream().filter(player -> !Capitol.contains(level, player.blockPosition())).toList();
		if (pool.isEmpty()) {
			return false;
		}
		ServerPlayer anchor = pool.get(random.nextInt(pool.size()));
		boolean copy = com.civilcraft.world.tunnel.Tunnel.isCopy(level);
		BlockPos capitol = Capitol.center();
		for (int tries = 0; tries < TRIES; tries++) {
			double angle = random.nextDouble(Math.PI * 2);
			double distance = random.nextDouble(NEAREST, FURTHEST);
			int cx = (int) Math.floor(anchor.getX() + Math.cos(angle) * distance);
			int cz = (int) Math.floor(anchor.getZ() + Math.sin(angle) * distance);
			List<Sites.Site> allowed = Sites.allowed(copy, Math.hypot(cx - capitol.getX(), cz - capitol.getZ()));
			if (allowed.isEmpty()) {
				continue;
			}
			Sites.Site site = allowed.get(random.nextInt(allowed.size()));
			StructureSpec spec = StructureSpec.load(site.id());
			if (spec == null) {
				continue;
			}
			Placer.Check check = Placer.check(level, spec, random.nextInt(4), cx, cz, true);
			if (check.plan() == null) {
				continue;
			}
			Placer.Plan plan = check.plan();
			Placer.place(plan, false, () -> announce(level, site.name(), new Vec3(plan.centreX() + 0.5, plan.base() + 1, plan.centreZ() + 0.5)));
			return true;
		}
		return false;
	}

	/** The cue for people nearby and a dry line with the name, the distance and the way. */
	static void announce(ServerLevel level, String name, Vec3 at) {
		Cues.nearby(level, at, CUE_RADIUS, name, CUE_SECONDS);
		for (ServerPlayer player : level.players()) {
			double dx = at.x - player.getX();
			double dz = at.z - player.getZ();
			double distance = Math.hypot(dx, dz);
			if (distance <= CUE_RADIUS) {
				Sys.say(player, "Site logged: " + name + ". " + Math.round(distance) + " blocks " + EventSites.compass(dx, dz) + ".");
			}
		}
	}
}
