package com.civilcraft.settlement;

import com.civilcraft.CivilCraft;
import com.civilcraft.core.Tasks;
import com.civilcraft.core.config.Config;
import com.civilcraft.core.text.Sys;
import com.civilcraft.core.text.Txt;
import com.civilcraft.items.pet.Pets;
import com.civilcraft.settlement.scan.Appeal;
import com.civilcraft.settlement.scan.Cells;
import com.civilcraft.settlement.scan.ChunkResult;
import com.civilcraft.settlement.scan.Survey;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.player.ItemEvents;
import net.fabricmc.fabric.api.event.player.PlayerBlockBreakEvents;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.core.component.DataComponents;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ArmorStandItem;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.BoneMealItem;
import net.minecraft.world.item.BucketItem;
import net.minecraft.world.item.FireChargeItem;
import net.minecraft.world.item.FlintAndSteelItem;
import net.minecraft.world.item.HangingEntityItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import org.jspecify.annotations.Nullable;

/**
 * Runs the appeal scans in the background: one chunk of one claim at a time, a few thousand block reads per tick, only in
 * chunks that are already loaded. What each chunk found is saved with the settlement, so a restart picks up where it was.
 */
final class Scanner {
	private static final int COLUMNS = 256;
	/** Building makes a chunk dirty over and over; it is rescanned once things have been quiet this long. */
	private static final int QUIET_TICKS = 400;
	private static final int RETRY_TICKS = 600;
	private static final int IDLE_TICKS = 20;
	private static final int TORTOISE_TIER = 4;

	private static final class Running {
		final Settlement settlement;
		final long chunk;
		final ServerLevel level;
		final WorldGrid grid;
		final Survey survey;
		int column;
		/** A block in the chunk changed while it was being read. */
		boolean dirty;

		Running(Settlement settlement, long chunk, ServerLevel level) {
			this.settlement = settlement;
			this.chunk = chunk;
			this.level = level;
			this.grid = new WorldGrid(level);
			this.survey = new Survey(grid, settlement.claim());
		}
	}

	private static final Map<String, Map<Long, Long>> HOLDS = new HashMap<>();
	private static @Nullable Running running;
	private static long idleUntil;
	private static int turn;

	private Scanner() {
	}

	static void init() {
		ServerLifecycleEvents.SERVER_STARTED.register(server -> {
			running = null;
			idleUntil = 0;
			Tasks.every(1, Scanner::tick);
		});
		ServerLifecycleEvents.SERVER_STOPPED.register(server -> {
			running = null;
			HOLDS.clear();
		});
		PlayerBlockBreakEvents.AFTER.register((level, player, pos, state, blockEntity) -> {
			if (level instanceof ServerLevel serverLevel) {
				edited(serverLevel, pos);
			}
		});
		ItemEvents.USE_ON.register(context -> {
			if (context.getLevel() instanceof ServerLevel level && changesBlocks(context.getItemInHand())) {
				edited(level, context.getClickedPos());
				edited(level, context.getClickedPos().relative(context.getClickedFace()));
			}
			return null;
		});
		ItemEvents.USE.register((level, player, hand) -> {
			if (level instanceof ServerLevel serverLevel && player.getItemInHand(hand).getItem() instanceof BucketItem
				&& player.pick(player.blockInteractionRange(), 1f, true) instanceof BlockHitResult hit && hit.getType() == HitResult.Type.BLOCK) {
				edited(serverLevel, hit.getBlockPos());
				edited(serverLevel, hit.getBlockPos().relative(hit.getDirection()));
			}
			return null;
		});
	}

	/** Items that put blocks, fluids or hanging things into the world, or reshape blocks. Opening a door or a chest changes nothing. */
	private static boolean changesBlocks(ItemStack stack) {
		Item item = stack.getItem();
		return item instanceof BlockItem || item instanceof BucketItem || item instanceof HangingEntityItem || item instanceof ArmorStandItem
			|| item instanceof BoneMealItem || item instanceof FlintAndSteelItem || item instanceof FireChargeItem || stack.has(DataComponents.BLOCK_TRANSFORMER);
	}

	/** A block changed: the chunk it is in, and every chunk that remembers a room it could be part of, will be looked at again. */
	static void edited(ServerLevel level, BlockPos pos) {
		Settlement settlement = Settlements.at(level, pos);
		if (settlement == null) {
			return;
		}
		// A wall block on the edge of a chunk can close a room whose inside lies entirely in the next one.
		for (int dx = -1; dx <= 1; dx++) {
			for (int dz = -1; dz <= 1; dz++) {
				int nearX = pos.getX() + dx;
				int nearZ = pos.getZ() + dz;
				int chunkX = nearX >> 4;
				int chunkZ = nearZ >> 4;
				if (settlement.claim().touches(chunkX, chunkZ)) {
					hold(settlement, Cells.chunk(chunkX, chunkZ));
				}
			}
		}
		for (Map.Entry<Long, ChunkResult> entry : settlement.scan.chunks.entrySet()) {
			if (entry.getValue().rooms.stream().anyMatch(room -> room.touches(pos.getX(), pos.getY(), pos.getZ()))) {
				hold(settlement, entry.getKey());
			}
		}
	}

	/** Starts a fresh look at the whole claim. Old results stay in use until each chunk is replaced. */
	static void queueFull(Settlement settlement) {
		settlement.scan.pending.clear();
		settlement.scan.pending.addAll(settlement.claim().chunks());
		settlement.scan.full = true;
		settlement.scan.fullStartedAt = System.currentTimeMillis();
		Settlements.changed();
	}

	/** Picks up after a restart: every chunk of the claim has a result or is waiting for one. */
	static void resume(Settlement settlement) {
		cover(settlement);
		settlement.appeal = null;
		rescore(settlement, false);
	}

	/** The claim grew or shrank: scan the new ground, forget the old. */
	static void tierChanged(Settlement settlement) {
		cover(settlement);
		List<Long> inside = settlement.claim().chunks();
		settlement.scan.chunks.keySet().removeIf(chunk -> !inside.contains(chunk));
		settlement.scan.pending.removeIf(chunk -> !inside.contains(chunk));
		rescore(settlement, true);
	}

	/** The settlement stands somewhere else now: what was counted on the old ground no longer counts, and the new claim is read in full. */
	static void moved(Settlement settlement) {
		List<Long> inside = settlement.claim().chunks();
		settlement.scan.chunks.keySet().removeIf(chunk -> !inside.contains(chunk));
		settlement.scan.pending.removeIf(chunk -> !inside.contains(chunk));
		queueFull(settlement);
	}

	static void forget(Settlement settlement) {
		HOLDS.remove(settlement.id);
		if (running != null && running.settlement == settlement) {
			running = null;
		}
	}

	/** Worked-out appeal, tier and citizens from the chunk results, and the announcements when something changed. */
	static void rescored(Settlement settlement) {
		rescore(settlement, true);
	}

	private static void rescore(Settlement settlement, boolean announce) {
		int masons = Settlements.masonPercent(settlement);
		Appeal appeal = Appeal.compute(settlement.scan.chunks.values(), settlement.claim(), masons);
		List<Citizen> citizens = Citizens.pair(settlement.citizens, appeal.homes(), appeal.sites(), Tiers.of(settlement.tier).citizens(), Settlements.random());
		int before = settlement.citizens.size();
		settlement.citizens = citizens;
		if (Settlements.masonPercent(settlement) != masons) {
			appeal = Appeal.compute(settlement.scan.chunks.values(), settlement.claim(), Settlements.masonPercent(settlement));
		}
		settlement.appeal = appeal;
		// Cheap when nothing changed: it only compares where each citizen is placed with where they should be.
		CitizenBodies.sync(settlement);
		if (announce && citizens.size() > before) {
			Settlements.tell(settlement, "&aA new citizen has moved in. &7" + citizens.size() + " of " + Tiers.of(settlement.tier).citizens() + ".");
		}

		int target = Tiers.forAppeal(appeal.total());
		// Unpaid upkeep ties the tier down, or a bad week would be undone by the next scan.
		if (target > settlement.tier && settlement.unpaidDays == 0) {
			settlement.tier = target;
			settlement.failedScans = 0;
			cover(settlement);
			if (announce) {
				Sys.broadcast("Outstation reclassified: " + settlement.name + ", " + Tiers.of(target).name() + ".");
				Settlements.tell(settlement, "&7Unlocked: &f" + Tiers.of(target).unlocks());
			}
		}
		giveTortoise(settlement);
		Settlements.changed();
	}

	// Runs after every scan rather than only on the tier-up, so a mayor who was offline then still gets it.
	private static void giveTortoise(Settlement settlement) {
		ServerPlayer mayor = settlement.tier >= TORTOISE_TIER && !settlement.tortoiseGiven ? Tasks.server().getPlayerList().getPlayer(settlement.mayor()) : null;
		if (mayor != null) {
			settlement.tortoiseGiven = true;
			Pets.give(mayor, "pet_caravan_tortoise");
			Settlements.tell(settlement, "&6A Caravan Tortoise has wandered into town and taken to the mayor.");
		}
	}

	private static void cover(Settlement settlement) {
		Map<Long, ChunkResult> have = settlement.scan.chunks;
		for (long chunk : settlement.claim().chunks()) {
			if (!have.containsKey(chunk) && !settlement.scan.pending.contains(chunk)) {
				settlement.scan.pending.add(chunk);
			}
		}
	}

	private static void hold(Settlement settlement, long chunk) {
		HOLDS.computeIfAbsent(settlement.id, id -> new HashMap<>()).put(chunk, Tasks.tick() + QUIET_TICKS);
		if (running != null && running.settlement == settlement && running.chunk == chunk) {
			running.dirty = true;
		}
		if (!settlement.scan.pending.contains(chunk)) {
			settlement.scan.pending.add(chunk);
			Settlements.changed();
		}
	}

	private static void tick() {
		if (running == null) {
			if (Tasks.tick() < idleUntil) {
				return;
			}
			running = next();
			if (running == null) {
				idleUntil = Tasks.tick() + IDLE_TICKS;
				return;
			}
		}
		Running job = running;
		job.grid.refresh();
		int x0 = Cells.chunkX(job.chunk) << 4;
		int z0 = Cells.chunkZ(job.chunk) << 4;
		int budget = Config.get().settlementScanBlocksPerTick;
		try {
			while (budget > 0 && job.column < COLUMNS && !job.survey.incomplete()) {
				int before = job.survey.reads();
				job.survey.column(x0 + job.column % 16, z0 + job.column / 16);
				budget -= Math.max(1, job.survey.reads() - before);
				job.column++;
			}
		} catch (RuntimeException e) {
			// A chunk that cannot be read must not stall every other claim: log it and go on to the next.
			CivilCraft.LOGGER.error("Scan of chunk {} for {} failed", job.chunk, job.settlement.name, e);
			retryLater(job);
			return;
		}
		if (job.survey.incomplete()) {
			retryLater(job);
		} else if (job.column >= COLUMNS) {
			finish(job, x0 >> 4, z0 >> 4);
		}
	}

	private static void finish(Running job, int chunkX, int chunkZ) {
		ChunkResult result = job.survey.finish(chunkX, chunkZ);
		if (job.survey.incomplete()) {
			retryLater(job);
			return;
		}
		running = null;
		Settlement settlement = job.settlement;
		settlement.scan.chunks.put(job.chunk, result);
		if (!job.dirty) {
			settlement.scan.pending.remove(job.chunk);
		}
		if (settlement.scan.full && settlement.scan.pending.isEmpty()) {
			settlement.scan.full = false;
			settlement.scan.fullFinishedAt = System.currentTimeMillis();
		}
		rescore(settlement, true);
	}

	/** Something around the chunk was not loaded, so the result would be wrong: go to the back of the line. */
	private static void retryLater(Running job) {
		running = null;
		List<Long> pending = job.settlement.scan.pending;
		pending.remove(job.chunk);
		pending.add(job.chunk);
		HOLDS.computeIfAbsent(job.settlement.id, id -> new HashMap<>()).put(job.chunk, Tasks.tick() + RETRY_TICKS);
	}

	/** The next loaded chunk that is due, taking settlements in turn so a big claim does not starve a small one. */
	private static @Nullable Running next() {
		List<Settlement> all = Settlements.all();
		for (int i = 0; i < all.size(); i++) {
			Settlement settlement = all.get(Math.floorMod(turn + i, all.size()));
			ServerLevel level = Tasks.server().getLevel(settlement.dimension);
			if (level == null) {
				continue;
			}
			Map<Long, Long> holds = HOLDS.getOrDefault(settlement.id, Map.of());
			for (long chunk : settlement.scan.pending) {
				boolean due = holds.getOrDefault(chunk, 0L) <= Tasks.tick();
				if (due && level.getChunkSource().getChunkNow(Cells.chunkX(chunk), Cells.chunkZ(chunk)) != null) {
					turn = Math.floorMod(turn + i + 1, all.size());
					return new Running(settlement, chunk, level);
				}
			}
		}
		return null;
	}

	/** Players sent here from the menu: how the scan is doing. */
	static String progress(Settlement settlement) {
		Scan scan = settlement.scan;
		if (scan.pending.isEmpty()) {
			return "&7Scan up to date";
		}
		return "&7Scanning: &f" + scan.pending.size() + " chunks left";
	}

	static void rescan(Settlement settlement, @Nullable ServerPlayer by) {
		queueFull(settlement);
		if (by != null) {
			Txt.send(by, "&7Rescanning " + settlement.name + ".");
		}
	}
}
