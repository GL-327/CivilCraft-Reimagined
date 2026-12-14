package com.civilcraft.world.boss;

import com.civilcraft.core.Tasks;
import com.civilcraft.mobs.MobType;
import com.civilcraft.world.structure.Arenas;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/**
 * A world boss fought on ground of its own. The arena spec is placed centred on the fight when it launches, with the ground
 * it covers saved, and put back once the fight is over and the loot has had {@link #LINGER_TICKS} to be picked up. A subclass
 * gives the spec id and dresses its boss in {@link #dressArena()}, where {@link #arena()} reads the placed ground in world
 * coordinates (anchors, zones, plots) with the turn already applied.
 *
 * <p>Start it with {@link #launch()}: it answers with one plain line when the ground cannot be had, and nothing has started.
 */
public abstract class ArenaFight extends WorldBossFight {
	/** The arena stays up this long after the fight ends. */
	public static final int LINGER_TICKS = 600;
	private static final int LIFT_REACH = 24;

	private final String specId;
	private int turns = -1;
	private Arenas.@Nullable Arena arena;

	protected ArenaFight(MobType type, Rewards.Table table, int colour, String specId, ServerLevel level, Vec3 centre, int participants) {
		super(type, table, colour, level, centre, participants);
		this.specId = specId;
		withoutArena();
	}

	/** Fixes the turn of the arena, in quarter turns. Without it the turn is rolled when the arena goes up. */
	public final ArenaFight turned(int quarterTurns) {
		this.turns = quarterTurns & 3;
		return this;
	}

	/** Why the ground is not to be had, or null. Nothing is placed. */
	public final @Nullable String refusal() {
		return arena != null ? null : Arenas.refusal(level, specId, BlockPos.containing(centre).getX(), BlockPos.containing(centre).getZ());
	}

	@Override
	public @Nullable String launch() {
		String why = raise();
		if (why != null) {
			return why;
		}
		start();
		return null;
	}

	/** The placed ground. Only there once the fight has launched. */
	protected final Arenas.Arena arena() {
		if (arena == null) {
			throw new IllegalStateException("The arena is not placed yet");
		}
		return arena;
	}

	/** Called once the arena is down and the fight has started: dress the boss, move it to its place, set up the ground. */
	protected abstract void dressArena();

	@Override
	protected final void dress() {
		if (arena == null) {
			String why = raise();
			if (why != null) {
				stop("&7" + why);
				return;
			}
		}
		onCleanup(() -> {
			Arenas.Arena placed = arena;
			if (placed != null) {
				Tasks.later(LINGER_TICKS, () -> Arenas.restore(placed, false));
			}
		});
		dressArena();
	}

	private @Nullable String raise() {
		if (arena != null) {
			return null;
		}
		BlockPos at = BlockPos.containing(centre);
		int turn = turns >= 0 ? turns : level.getRandom().nextInt(4);
		Arenas.Result result = Arenas.place(level, specId, turn, at.getX(), at.getZ());
		if (result.arena() == null) {
			return result.refusal();
		}
		arena = result.arena();
		liftPlayers();
		return null;
	}

	/** Anyone the new blocks closed in is set on the nearest cell above that they can stand in. */
	private void liftPlayers() {
		AABB over = arena().footprint();
		for (ServerPlayer player : level.players()) {
			if (!over.intersects(player.getBoundingBox()) || level.noCollision(player)) {
				continue;
			}
			double floor = Math.floor(player.getY());
			for (int up = 0; up <= LIFT_REACH; up++) {
				AABB box = player.getBoundingBox().move(0, floor + up - player.getY(), 0);
				if (level.noCollision(player, box) && !level.noCollision(player, box.move(0, -0.2, 0))) {
					player.teleportTo(player.getX(), floor + up, player.getZ());
					player.resetFallDistance();
					break;
				}
			}
		}
	}
}
