package com.civilcraft.world.tunnel;

import com.civilcraft.CivilCraft;
import com.civilcraft.core.Perms;
import com.civilcraft.core.Tasks;
import com.civilcraft.core.hud.ActionBar;
import com.civilcraft.core.text.Txt;
import com.civilcraft.mobs.Loot;
import com.civilcraft.world.boss.EventSites;
import com.civilcraft.world.copies.Copies;
import com.civilcraft.world.protect.Protection;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ThreadLocalRandom;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.fabricmc.fabric.api.entity.event.v1.ServerPlayerEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.minecraft.commands.Commands;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Difficulty;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.gamerules.GameRules;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/**
 * What a copy does on its own while people are in it. A thin spot shows now and then, a good way off from
 * someone, at most one to a copy (see {@link ThinSpot}). Copy 103.5 means no harm, so it lets small gifts fall instead (see
 * {@link Gift}). Both end the moment their copy closes, everyone leaves it or the server stops.
 */
final class Anomalies {
	static final int PERIOD = 20;
	static final double HINT_RANGE = 128;
	static final int NEAREST = 60;
	static final int FURTHEST = 100;
	/** Thin spots keep this far from the tunnel at the point of entry. */
	static final int TUNNEL_CLEARANCE = 64;
	/** And this far from anyone when they show, so nobody walks into one by accident. */
	static final int PERSONAL_SPACE = 24;
	static final int COOLDOWN = 20 * 120;
	static final int FIRST_MIN = 20 * 60;
	static final int FIRST_MAX = 20 * 150;
	/** Chance each second, once a copy may have one: about two and a half minutes on average. */
	static final double CHANCE = 1 / 150.0;
	static final int GIFT_FIRST_MIN = 20 * 60;
	static final int GIFT_FIRST_MAX = 20 * 120;
	static final int GIFT_MIN = 20 * 60 * 3;
	static final int GIFT_MAX = 20 * 60 * 6;

	private static final Map<Integer, ThinSpot> ACTIVE = new HashMap<>();
	private static final Map<Integer, Long> NEXT = new HashMap<>();
	private static final Map<UUID, Long> NEXT_GIFT = new HashMap<>();
	private static final List<Gift> GIFTS = new ArrayList<>();

	private Anomalies() {
	}

	static void init() {
		ServerLifecycleEvents.SERVER_STARTED.register(server -> {
			Tasks.every(PERIOD, Anomalies::tick);
			Tasks.every(5, Anomalies::quick);
		});
		ServerLifecycleEvents.SERVER_STOPPING.register(server -> clear());
		ServerLifecycleEvents.SERVER_STOPPED.register(server -> clear());
		ServerPlayerEvents.LEAVE.register(player -> NEXT_GIFT.remove(player.getUUID()));
		CommandRegistrationCallback.EVENT.register((dispatcher, context, selection) -> dispatcher.register(Commands.literal("cca")
			.then(Commands.literal("thinspot").requires(Perms.admin()).executes(c -> {
				ServerPlayer player = c.getSource().getPlayerOrException();
				return forceSpot(player) ? 1 : 0;
			}))
			.then(Commands.literal("gift").requires(Perms.admin()).executes(c -> {
				ServerPlayer player = c.getSource().getPlayerOrException();
				if (Tunnel.copyNumber(player.level()) != Depth.HEAVEN) {
					Txt.send(player, "&cGifts only fall in copy 103.5.");
					return 0;
				}
				gift(player);
				return 1;
			}))));
	}

	/** Every spot and gift goes, with everything they made. */
	private static void clear() {
		ACTIVE.values().forEach(ThinSpot::stop);
		ACTIVE.clear();
		NEXT.clear();
		GIFTS.forEach(Gift::stop);
		GIFTS.clear();
		NEXT_GIFT.clear();
	}

	private static void quick() {
		for (ThinSpot spot : ACTIVE.values()) {
			spot.quickTick();
		}
	}

	private static void tick() {
		long now = Tasks.tick();
		for (Iterator<Map.Entry<Integer, ThinSpot>> it = ACTIVE.entrySet().iterator(); it.hasNext(); ) {
			Map.Entry<Integer, ThinSpot> entry = it.next();
			ThinSpot spot = entry.getValue();
			int copy = entry.getKey();
			if (!spot.done() && (!open(copy) || spot.level().players().isEmpty())) {
				// The copy closed or everyone left it: the spot goes with it.
				spot.stop();
			}
			if (!spot.done()) {
				spot.tick();
			}
			if (spot.done()) {
				it.remove();
				NEXT.put(copy, now + COOLDOWN);
			}
		}
		if (!open(Depth.HEAVEN)) {
			GIFTS.forEach(Gift::stop);
		}
		GIFTS.removeIf(Gift::done);
		NEXT.keySet().removeIf(copy -> !open(copy));

		Map<Integer, List<ServerPlayer>> byCopy = new HashMap<>();
		for (ServerPlayer player : Tasks.server().getPlayerList().getPlayers()) {
			int copy = Tunnel.copyNumber(player.level());
			if (copy > 0 && !player.isSpectator()) {
				byCopy.computeIfAbsent(copy, key -> new ArrayList<>()).add(player);
			}
		}
		ThreadLocalRandom random = ThreadLocalRandom.current();
		for (Map.Entry<Integer, List<ServerPlayer>> entry : byCopy.entrySet()) {
			int copy = entry.getKey();
			List<ServerPlayer> players = entry.getValue();
			if (Depth.heaven(copy)) {
				gifts(players, now);
				continue;
			}
			ThinSpot spot = ACTIVE.get(copy);
			if (spot != null) {
				hint(spot, players);
				continue;
			}
			Long next = NEXT.get(copy);
			if (next == null) {
				NEXT.put(copy, now + random.nextInt(FIRST_MIN, FIRST_MAX));
			} else if (now >= next && random.nextDouble() < CHANCE) {
				place(copy, players.get(random.nextInt(players.size())), players);
			}
		}
	}

	/** Whether the copy of this number is loaded. */
	private static boolean open(int number) {
		return com.civilcraft.world.copies.CopyWorlds.loaded().stream().anyMatch(copy -> number == Depth.HEAVEN ? copy.uncounted() : copy.number.equals(String.valueOf(number)));
	}

	private static void hint(ThinSpot spot, List<ServerPlayer> players) {
		for (ServerPlayer player : players) {
			String hint = spot.hint(player, HINT_RANGE);
			if (hint != null) {
				ActionBar.flash(player, Txt.of(hint), PERIOD + 10);
			}
		}
	}

	/** Tries a few places a good way off from {@code anchor}. True when a spot was placed. */
	private static boolean place(int copy, ServerPlayer anchor, List<ServerPlayer> everyone) {
		ServerLevel level = anchor.level();
		if (level.getDifficulty() == Difficulty.PEACEFUL || !level.getGameRules().get(GameRules.SPAWN_MOBS)) {
			// Nothing could come up through it, so the cache would be free.
			return false;
		}
		ThreadLocalRandom random = ThreadLocalRandom.current();
		for (int tries = 0; tries < 10; tries++) {
			double angle = random.nextDouble(Math.PI * 2);
			double distance = random.nextDouble(NEAREST, FURTHEST);
			int x = (int) Math.floor(anchor.getX() + Math.cos(angle) * distance);
			int z = (int) Math.floor(anchor.getZ() + Math.sin(angle) * distance);
			Vec3 centre = site(level, x, z, everyone);
			if (centre != null) {
				ThinSpot spot = new ThinSpot(level, copy, centre);
				spot.mark();
				ACTIVE.put(copy, spot);
				CivilCraft.LOGGER.debug("A thin spot showed in copy {} at {}", copy, BlockPos.containing(centre).toShortString());
				return true;
			}
		}
		return false;
	}

	/** The middle of a thin spot at ({@code x}, {@code z}), or null when the ground there will not do. */
	static @Nullable Vec3 site(ServerLevel level, int x, int z, List<ServerPlayer> everyone) {
		if (!level.hasChunkAt(x, z)) {
			return null;
		}
		BlockPos tunnel = com.civilcraft.world.copies.CopyWorlds.sites(Copies.of(level)).arrival();
		if (Math.hypot(x - tunnel.getX(), z - tunnel.getZ()) < TUNNEL_CLEARANCE) {
			return null;
		}
		Vec3 ground = EventSites.ground(level, x, z);
		if (ground == null) {
			return null;
		}
		Vec3 centre = new Vec3(Math.floor(ground.x) + 0.5, ground.y, Math.floor(ground.z) + 0.5);
		// The whole ring it fights in must be open ground: no claim, no run plot, nothing that refuses a blast or a spawn.
		for (int i = 0; i <= 8; i++) {
			double reach = i == 0 ? 0 : ThinSpot.ARENA;
			double a = Math.PI / 4 * i;
			BlockPos at = BlockPos.containing(centre.x + Math.cos(a) * reach, centre.y, centre.z + Math.sin(a) * reach);
			if (!level.hasChunkAt(at.getX(), at.getZ()) || !level.getWorldBorder().isWithinBounds(at)
				|| !Protection.allowsSpawn(level, at) || !Protection.allowsExplosion(level, at)) {
				return null;
			}
		}
		for (ServerPlayer player : everyone) {
			if (player.position().distanceToSqr(centre) < PERSONAL_SPACE * PERSONAL_SPACE) {
				return null;
			}
		}
		return centre;
	}

	private static boolean forceSpot(ServerPlayer player) {
		int copy = Tunnel.copyNumber(player.level());
		if (copy < 1 || Depth.heaven(copy)) {
			Txt.send(player, "&cThin spots only show in the copies.");
			return false;
		}
		ThinSpot old = ACTIVE.remove(copy);
		if (old != null) {
			old.stop();
		}
		if (!place(copy, player, List.of(player))) {
			Txt.send(player, "&cNo open ground for one nearby. Try somewhere else.");
			return false;
		}
		Txt.send(player, "&7A thin spot showed in copy " + copy + ".");
		return true;
	}

	// ------------------------------------------------------------------ copy 103.5

	private static void gifts(List<ServerPlayer> players, long now) {
		ThreadLocalRandom random = ThreadLocalRandom.current();
		for (ServerPlayer player : players) {
			Long next = NEXT_GIFT.get(player.getUUID());
			if (next == null) {
				NEXT_GIFT.put(player.getUUID(), now + random.nextInt(GIFT_FIRST_MIN, GIFT_FIRST_MAX));
			} else if (now >= next) {
				NEXT_GIFT.put(player.getUUID(), now + random.nextInt(GIFT_MIN, GIFT_MAX));
				if (player.isAlive()) {
					gift(player);
				}
			}
		}
	}

	private static void gift(ServerPlayer player) {
		ServerLevel level = player.level();
		ThreadLocalRandom random = ThreadLocalRandom.current();
		double angle = random.nextDouble(Math.PI * 2), distance = random.nextDouble(2.5, 6);
		Vec3 ground = EventSites.ground(level, (int) Math.floor(player.getX() + Math.cos(angle) * distance),
			(int) Math.floor(player.getZ() + Math.sin(angle) * distance));
		if (ground == null || Math.abs(ground.y - player.getY()) > 6) {
			ground = player.position();
		}
		AnomalyLoot.Find find = AnomalyLoot.gift(random);
		ItemStack stack = Loot.resolve(find.item(), find.count());
		if (stack == null || stack.isEmpty()) {
			CivilCraft.LOGGER.warn("Copy 103.5 gift {} does not exist", find.item());
			return;
		}
		Gift gift = new Gift(level, player, ground, stack);
		gift.start();
		GIFTS.add(gift);
		ActionBar.flash(player, Txt.of("&dSomething is drifting down to you."), 60);
	}
}
