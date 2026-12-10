package com.civilcraft.slayer;

import com.civilcraft.core.config.Config;
import com.civilcraft.mobs.boss.BossFight;
import com.civilcraft.mobs.boss.Move;
import com.civilcraft.vfx.Arena;
import com.civilcraft.vfx.Displays;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.UUID;
import java.util.function.Function;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/**
 * The shared half of every slayer boss: the ritual arena, the climb out of the ground, the time limit, the rule that
 * the quest owner must stay near, and loot that is rolled for the quest owner alone. A family's boss extends this,
 * builds its moves from {@link MoveSpec} rows and dresses the boss in {@link #dress}.
 */
public abstract class SlayerFight extends BossFight {
	public static final double ARENA_RADIUS = 16;
	private static final int EMERGE_TICKS = 60;
	private static final int ARENA_LINGER_TICKS = 60;
	private static final double T2_CADENCE = 0.85;
	private static final float PILLAR_HEIGHT = 6;

	private final SlayerTier tier;
	private final Map<Move, Double> built = new LinkedHashMap<>();
	private @Nullable UUID hunter;
	private int colour = 0xFFFFFF;
	private int ticks;
	private int awayTicks;

	protected SlayerFight(SlayerTier tier, ServerLevel level, Vec3 centre) {
		super(tier.boss(), level, centre, ARENA_RADIUS);
		this.tier = tier;
		emerge(EMERGE_TICKS);
		arenaLingers(ARENA_LINGER_TICKS);
		arenaStyle(this::ritualStyle);
	}

	/** Tints the arena and the boss bar for the family and names the player the fight is for. Call before {@code start()}. */
	public final SlayerFight ritual(SlayerFamily family, @Nullable UUID owner) {
		this.colour = family.colour();
		this.hunter = owner;
		barColour(family.barColour());
		return this;
	}

	public final SlayerTier tier() {
		return tier;
	}

	public final @Nullable UUID hunter() {
		return hunter;
	}

	/** Every move built with {@link #build}, with the raw damage it was given, in the order built. */
	public final Map<Move, Double> builtMoves() {
		return built;
	}

	/** Raw damage (before defense) for {@code percent} of the matched player's HP. */
	protected final double pct(double percent) {
		return tier.gear().raw(percent);
	}

	/** Builds a move from its table row: {@code make} gets the row's raw damage for this tier's matched gear. */
	protected final Move build(MoveSpec spec, Function<Double, Move> make) {
		double raw = spec.raw(tier.gear());
		Move move = spec.tune(make.apply(raw));
		built.put(move, raw);
		return move;
	}

	/** {@link #build} and add the move to the ones the boss picks from. */
	protected final Move use(MoveSpec spec, Function<Double, Move> make) {
		Move move = build(spec, make);
		move(move);
		return move;
	}

	/** Puts the boss's body displays on it once it has been spawned. */
	protected abstract void dress();

	@Override
	protected final void onStart() {
		int limit = Config.get().slayerTimeLimitSeconds * 20;
		after(limit, () -> stop("&7Time is up. " + tier.boss().name() + " went to ground and the contract is void."));
		dress();
	}

	@Override
	protected final void onTick() {
		if (++ticks % 20 != 0 || hunter == null) {
			return;
		}
		ServerPlayer owner = level.getServer().getPlayerList().getPlayer(hunter);
		boolean away = owner == null || owner.level() != level || Math.hypot(owner.getX() - centre.x, owner.getZ() - centre.z) > Config.get().slayerAwayBlocks;
		awayTicks = away ? awayTicks + 20 : 0;
		if (awayTicks >= Config.get().slayerAwaySeconds * 20) {
			stop("&7The contract holder left. " + tier.boss().name() + " went to ground.");
		}
	}

	@Override
	protected final double cadenceScale(int participants) {
		return tier.number() >= 2 ? T2_CADENCE : 1;
	}

	/** Only the quest owner is rolled for; helpers get their share of bounty XP instead. */
	@Override
	protected final void distributeLoot(Map<UUID, Double> shares, Vec3 at) {
		ServerPlayer owner = hunter == null ? null : level.getServer().getPlayerList().getPlayer(hunter);
		if (owner != null && owner.level() == level) {
			tier.loot().dropFor(owner, level, at, 1, 1);
		}
	}

	/** Pillars of the terrain the ritual stands on, runes in the family colour. */
	private Arena.Options ritualStyle() {
		BlockPos floor = BlockPos.containing(centre).below();
		BlockState ground = level.getBlockState(floor);
		BlockState pillar = ground.isCollisionShapeFullBlock(level, floor) ? ground : Blocks.DEEPSLATE.defaultBlockState();
		return new Arena.Options(pillar, Displays.concrete(colour), PILLAR_HEIGHT);
	}
}
