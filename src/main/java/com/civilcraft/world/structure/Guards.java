package com.civilcraft.world.structure;

import com.civilcraft.core.Tasks;
import com.civilcraft.world.miscopy.Miscopies;
import java.util.Map;
import java.util.concurrent.ThreadLocalRandom;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.Vec3;

/**
 * What stands guard at a site. The first time a player comes within {@link #RANGE} blocks of a placed site its guards are
 * made, once, and the site is marked so they are not made again. A site somebody had already opened gets none.
 */
final class Guards {
	static final int RANGE = 24;
	private static final int PERIOD = 40;
	/** The kinds of {@link Miscopies}, by site. A site that is not listed has nobody on it. */
	private static final Map<String, String[]> POSTED = Map.of(
		"survey_station", new String[] {Miscopies.LEVELLER, Miscopies.LEVELLER, Miscopies.PLUMB},
		"standing_well", new String[] {Miscopies.TIDEWALKER, Miscopies.TIDEWALKER},
		"bridge_over_nothing", new String[] {Miscopies.TWO_SHADOW},
		"inland_lighthouse", new String[] {Miscopies.KEPT_LIGHT, Miscopies.KEPT_LIGHT},
		"doubled_barn", new String[] {Miscopies.STACKED, Miscopies.BELLWETHER},
		"rebuild_floor", new String[] {Miscopies.GREYBACK, Miscopies.GREYBACK});

	private Guards() {
	}

	static void init() {
		ServerLifecycleEvents.SERVER_STARTED.register(server -> Tasks.every(PERIOD, Guards::tick));
	}

	/** The kinds posted at a spec, or none. */
	static String[] at(String spec) {
		return POSTED.getOrDefault(spec, new String[0]);
	}

	private static void tick() {
		for (PlacedSite site : Structures.sites()) {
			String[] guards = at(site.spec);
			if (site.guarded || guards.length == 0) {
				continue;
			}
			ServerLevel level = Structures.levelOf(site);
			if (level == null || !someoneNear(level, site)) {
				continue;
			}
			site.guarded = true;
			Structures.save();
			if (!site.opened) {
				post(level, site, guards);
			}
		}
	}

	private static boolean someoneNear(ServerLevel level, PlacedSite site) {
		for (ServerPlayer player : level.players()) {
			if (player.isAlive() && !player.isSpectator() && Math.hypot(player.getX() - site.centreX(), player.getZ() - site.centreZ()) <= RANGE
				&& player.getY() >= site.minY - RANGE && player.getY() <= site.maxY + RANGE) {
				return true;
			}
		}
		return false;
	}

	/** Spreads the guards round the footprint, just outside it, on whatever ground is there. */
	static void post(ServerLevel level, PlacedSite site, String[] guards) {
		double reach = Math.max(site.width, site.depth) / 2.0 + 3;
		double start = ThreadLocalRandom.current().nextDouble(Math.PI * 2);
		for (int i = 0; i < guards.length; i++) {
			double angle = start + i * Math.PI * 2 / guards.length;
			int x = (int) Math.floor(site.centreX() + Math.cos(angle) * reach);
			int z = (int) Math.floor(site.centreZ() + Math.sin(angle) * reach);
			BlockPos ground = new BlockPos(x, level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x, z), z);
			Miscopies.guard(guards[i], level, Vec3.atBottomCenterOf(ground));
		}
	}
}
