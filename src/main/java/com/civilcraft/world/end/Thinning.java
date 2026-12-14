package com.civilcraft.world.end;

import com.civilcraft.core.Tasks;
import com.civilcraft.core.hud.ActionBar;
import com.civilcraft.core.hud.Sidebar;
import com.civilcraft.core.text.Txt;
import com.civilcraft.items.ability.gather.Buffs;
import com.civilcraft.items.relic.Relics;
import com.civilcraft.stats.Stat;
import com.civilcraft.stats.StatMap;
import com.civilcraft.stats.Vitals;
import com.civilcraft.stats.damage.Damage;
import com.civilcraft.stats.damage.Hit;
import com.civilcraft.vfx.Sfx;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import net.fabricmc.fabric.api.entity.event.v1.ServerPlayerEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.Blocks;

/**
 * Thinning is how loosely the copy holds a body in the End, from 0 to 100. It builds for as long as a player stays, faster
 * the further they are from the main island and over open void, and it comes down beside an End Rod, with a Tether Flask and
 * with gear. At 40 Defense and Intelligence fall away. At 70 the player skips: every few seconds they are put a few blocks
 * to one side. At 100 the body comes apart, a share of its health a second.
 */
public final class Thinning {
	public static final double MAX = 100;
	static final double DULL = 40;
	static final double SKIPPING = 70;
	static final double OVER_VOID = 0.6;
	static final double BY_ROD = 4;
	static final double WARDED = 2;
	static final double OUTSIDE = 5;
	private static final int REACH = 4;
	private static final int VOID_DEPTH = 12;
	private static final int SKIP_SECONDS = 6;
	private static final double UNMAKING_SHARE = 0.04;

	private static final Map<UUID, Double> LEVEL = new HashMap<>();
	private static final Map<UUID, Long> TETHERED = new HashMap<>();
	private static final Set<UUID> TOLD = new HashSet<>();
	private static final Map<UUID, Integer> SKIPS = new HashMap<>();

	private Thinning() {
	}

	static void init() {
		Sidebar.addLine(61, player -> End.in(player) && End.enabled() && End.exposed(player)
			? Txt.of("&dThinning ").copy().append(Txt.bar(of(player) / MAX, 12, colour(of(player)), 0x2A2038)).append(Txt.of(" &f" + (int) of(player) + "%"))
			: null);
		ServerPlayerEvents.LEAVE.register(player -> forget(player.getUUID()));
		// Whoever reatomises comes back whole.
		ServerPlayerEvents.AFTER_RESPAWN.register((old, player, alive) -> LEVEL.remove(player.getUUID()));
		ServerLifecycleEvents.SERVER_STOPPED.register(server -> {
			LEVEL.clear();
			TETHERED.clear();
			TOLD.clear();
			SKIPS.clear();
		});
	}

	private static void forget(UUID id) {
		LEVEL.remove(id);
		TETHERED.remove(id);
		TOLD.remove(id);
		SKIPS.remove(id);
	}

	public static double of(ServerPlayer player) {
		return LEVEL.getOrDefault(player.getUUID(), 0.0);
	}

	/** Adds thinning from something that is not the ground: a pulse, a lamp, a mite. What the player wears still counts. */
	public static void add(ServerPlayer player, double amount) {
		if (End.enabled() && End.exposed(player)) {
			LEVEL.merge(player.getUUID(), amount * (1 - ward(player)), (a, b) -> Math.min(MAX, a + b));
		}
	}

	/** Takes thinning off at once and halves what the player gains for {@code ticks}. */
	public static void tether(ServerPlayer player, double amount, int ticks) {
		LEVEL.computeIfPresent(player.getUUID(), (id, value) -> Math.max(0, value - amount));
		TETHERED.put(player.getUUID(), Tasks.tick() + ticks);
	}

	/** The share thinning is kept off by gear, 0 to 1. A full Plugwarden keeps all of it off. */
	public static double ward(ServerPlayer player) {
		int plug = End.pieces(player, End.PLUGWARDEN);
		if (plug >= 4) {
			return 1;
		}
		return Math.min(0.9, wardOf(plug, End.pieces(player, End.CHORUSGROWN), End.pieces(player, End.VOIDCALLER), Relics.has(player, End.TETHER)));
	}

	/** The rule on its own, for tests. */
	static double wardOf(int plugwarden, int chorusgrown, int voidcaller, boolean tetherLine) {
		return 0.15 * plugwarden + 0.08 * chorusgrown + 0.08 * voidcaller + (tetherLine ? 0.3 : 0);
	}

	/** Thinning gained in one second. */
	static double gain(End.Zone zone, boolean overVoid, boolean tethered, double ward) {
		double gain = zone.thinning + (overVoid ? OVER_VOID : 0);
		if (tethered) {
			gain /= 2;
		}
		return gain * (1 - Math.clamp(ward, 0, 1));
	}

	static void tick(ServerPlayer player) {
		UUID id = player.getUUID();
		double before = of(player);
		if (!End.in(player) || !End.enabled() || !End.exposed(player)) {
			if (before > 0 || Buffs.has(player, "thinning_dull")) {
				set(player, before - OUTSIDE, before);
			}
			return;
		}
		ServerLevel level = player.level();
		BlockPos feet = player.blockPosition();
		boolean rod = false;
		BlockPos.MutableBlockPos at = new BlockPos.MutableBlockPos();
		for (int x = -REACH; x <= REACH && !rod; x++) {
			for (int z = -REACH; z <= REACH && !rod; z++) {
				for (int y = -1; y <= 2; y++) {
					at.set(feet.getX() + x, feet.getY() + y, feet.getZ() + z);
					if (level.getBlockState(at).is(Blocks.END_ROD)) {
						rod = true;
						break;
					}
				}
			}
		}
		double ward = ward(player);
		Long tethered = TETHERED.get(id);
		double change = rod ? -BY_ROD : ward >= 1 ? -WARDED
			: gain(End.zone(level, feet), overVoid(level, feet), tethered != null && tethered > Tasks.tick(), ward);
		if (TOLD.add(id)) {
			Txt.send(player, "&dThinning. &7The copy holds you loosely out here, worse the further you are from the main island and over open void. "
				+ "An End Rod lit beside you anchors you, and so do a Tether Flask and the gear made from what lives here. It is on your sidebar.");
		}
		set(player, before + change, before);
		if (of(player) >= SKIPPING && of(player) < MAX && (SKIPS.merge(id, 1, Integer::sum) % SKIP_SECONDS) == 0) {
			skip(player, level);
		}
	}

	private static boolean overVoid(ServerLevel level, BlockPos feet) {
		for (int i = 1; i <= VOID_DEPTH; i++) {
			if (!level.getBlockState(feet.below(i)).isAir()) {
				return false;
			}
		}
		return true;
	}

	/** Puts the player a few blocks to one side, on ground, if there is any. */
	private static void skip(ServerPlayer player, ServerLevel level) {
		RandomSource random = player.getRandom();
		for (int tries = 0; tries < 6; tries++) {
			double angle = random.nextDouble() * Math.PI * 2;
			double reach = 2 + random.nextDouble() * 2;
			BlockPos spot = BlockPos.containing(player.getX() + Math.cos(angle) * reach, player.getY(), player.getZ() + Math.sin(angle) * reach);
			if (level.getBlockState(spot).isAir() && level.getBlockState(spot.above()).isAir() && !level.getBlockState(spot.below()).isAir()) {
				Sfx.burst(level, player.position().add(0, 1, 0), ParticleTypes.REVERSE_PORTAL, 16, 0.3);
				player.teleportTo(spot.getX() + 0.5, spot.getY(), spot.getZ() + 0.5);
				player.resetFallDistance();
				Sfx.play(level, player.position(), SoundEvents.ENDERMAN_TELEPORT, 0.5f, 1.6f);
				return;
			}
		}
	}

	private static void set(ServerPlayer player, double wanted, double before) {
		double value = Math.clamp(wanted, 0, MAX);
		if (value <= 0) {
			LEVEL.remove(player.getUUID());
		} else {
			LEVEL.put(player.getUUID(), value);
		}
		Buffs.set(player, "thinning_dull", value >= DULL, StatMap.of(Stat.DEFENSE, -100, Stat.INTELLIGENCE, -100), null);
		if (value >= DULL && before < DULL) {
			ActionBar.flash(player, Txt.of("&dYou are thinning. Your guard and your focus are slipping."), 60);
		}
		if (value >= SKIPPING && before < SKIPPING) {
			ActionBar.flash(player, Txt.of("&5You are skipping. Anchor yourself or leave."), 60);
		}
		if (value >= MAX) {
			Damage.deal(player, null, Hit.trueDamage(Vitals.maxHp(player) * UNMAKING_SHARE).ignoringIFrames());
		}
	}

	private static int colour(double value) {
		return value >= SKIPPING ? 0xAA2AFF : value >= DULL ? 0xD060FF : 0xE6A8FF;
	}
}
