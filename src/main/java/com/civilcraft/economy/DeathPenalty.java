package com.civilcraft.economy;

import com.civilcraft.assistant.Reboot;
import com.civilcraft.core.Tasks;
import com.civilcraft.core.config.Config;
import com.civilcraft.core.text.Txt;
import com.civilcraft.economy.bank.CreditSystem;
import com.civilcraft.level.PlayerLevels;
import com.civilcraft.politics.Perk;
import com.civilcraft.politics.Perks;
import com.civilcraft.stats.damage.DamageEvents;
import com.civilcraft.world.capitol.Capitol;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.function.ToIntFunction;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.Vec3;

/**
 * Level-scaled death coin tax outside the Capitol safe zone, for deaths at another player's hand. A death to the world is
 * {@link com.civilcraft.core.death.DeathChoice}'s instead:
 * <ul>
 *   <li>Purse: 25% at File Level 1 to 25, 50% at Level 26 to 50 and 75% above Level 50 (dropped as a temporary Death Credit Note).</li>
 *   <li>Normal Bank Account: cuts the tax down to 17.5% (Lv 1 to 25), 25% (Lv 26 to 50) and 37.5% (Lv 51+).</li>
 *   <li>Locked Savings Account: 0% tax (100% protected from death).</li>
 * </ul>
 */
public final class DeathPenalty {
	/** Basis points (10,000 = 100%) for exact half-percent precision without floating-point drift. */
	public static final int BPS_SCALE = 10_000;
	public static final int PURSE_LOW_BPS = 2_500;     // 25.0% (Lv 1..25)
	public static final int PURSE_MID_BPS = 5_000;     // 50.0% (Lv 26..50)
	public static final int PURSE_HIGH_BPS = 7_500;    // 75.0% (Lv 51+)
	public static final int BANK_LOW_BPS = 1_750;      // 17.5% (Lv 1..25)
	public static final int BANK_MID_BPS = 2_500;      // 25.0% (Lv 26..50)
	public static final int BANK_HIGH_BPS = 3_750;     // 37.5% (Lv 51+)

	private static final List<ToIntFunction<ServerPlayer>> REDUCTIONS = new ArrayList<>();
	private static volatile ToIntFunction<ServerPlayer> levelSource = PlayerLevels::level;

	static {
		addReduction(player -> Perks.isActive(Perk.PUBLIC_HEALERS) ? 5 : 0);
	}

	private DeathPenalty() {
	}

	public static void init() {
		DamageEvents.PLAYER_KILLED.register((victim, killer, cause) -> {
			boolean byPlayer = killer instanceof ServerPlayer by && by != victim || com.civilcraft.core.death.DeathChoice.byPlayer(victim);
			if (byPlayer) {
				onDeath(victim, true);
			} else {
				// A death to the world costs no coin tax: the player chooses on waking (DeathChoice).
				CreditSystem.onDeath(victim, 0, false);
			}
		});
	}

	/** Percentage points taken off the purse share for a player, such as a relic or government perk. */
	public static void addReduction(ToIntFunction<ServerPlayer> points) {
		REDUCTIONS.add(points);
	}

	/** Allows tests to override the File Level lookup. */
	public static void setLevelSource(ToIntFunction<ServerPlayer> source) {
		levelSource = source;
	}

	/** Base purse death tax in basis points for a File Level (25% / 50% / 75%). */
	public static int basePurseBps(int level) {
		if (level <= 25) {
			return PURSE_LOW_BPS;
		}
		if (level <= 50) {
			return PURSE_MID_BPS;
		}
		return PURSE_HIGH_BPS;
	}

	/** Base Normal Bank Account death tax in basis points for a File Level (17.5% / 25% / 37.5%). */
	public static int baseBankBps(int level) {
		if (level <= 25) {
			return BANK_LOW_BPS;
		}
		if (level <= 50) {
			return BANK_MID_BPS;
		}
		return BANK_HIGH_BPS;
	}

	/** Total percentage-point reductions active for this player. */
	public static int reductionPoints(ServerPlayer player) {
		int total = 0;
		for (ToIntFunction<ServerPlayer> reduction : REDUCTIONS) {
			total += Math.max(0, reduction.applyAsInt(player));
		}
		return total;
	}

	/** Effective purse death tax in basis points for this player. */
	public static int purseBps(ServerPlayer player) {
		int level = levelSource.applyAsInt(player);
		return Math.max(0, basePurseBps(level) - reductionPoints(player) * 100);
	}

	/** Effective Normal Bank Account death tax in basis points for this player (always 0% for Locked Savings). */
	public static int bankBps(ServerPlayer player) {
		int level = levelSource.applyAsInt(player);
		return Math.max(0, baseBankBps(level) - reductionPoints(player) * 50);
	}

	/** Whole-percent purse death tax for this player. */
	public static int percent(ServerPlayer player) {
		return purseBps(player) / 100;
	}

	/** Rounded down, so a tiny purse loses nothing. */
	public static long share(long purse, int percent) {
		return purse * percent / 100;
	}

	/** Exact basis-point share rounded down (10,000 bps = 100%). */
	public static long shareBps(long balance, int bps) {
		return balance <= 0 || bps <= 0 ? 0 : balance * bps / BPS_SCALE;
	}

	/** Formats basis points cleanly, e.g. 1750 -> "17.5%", 2500 -> "25%". */
	public static String formatBps(int bps) {
		if (bps % 100 == 0) {
			return (bps / 100) + "%";
		}
		return String.format(java.util.Locale.ROOT, "%.1f%%", bps / 100.0);
	}

	private static void onDeath(ServerPlayer victim, boolean byPlayer) {
		ServerLevel level = victim.level();
		if (Capitol.contains(level, victim.blockPosition())) {
			return;
		}
		UUID id = victim.getUUID();
		int fileLevel = levelSource.applyAsInt(victim);
		int pBps = purseBps(victim);
		int bBps = bankBps(victim);

		long purseLoss = shareBps(Coins.purse(id), pBps);
		long bankBefore = Coins.bank(id);
		long bankLoss = shareBps(bankBefore, bBps);
		long savingsSafe = Coins.savings(id);

		// 1. Purse loss drops as a recoverable temporary Death Credit Note.
		long purseDropped = 0;
		if (purseLoss > 0) {
			long expires = System.currentTimeMillis() + Config.get().deathNoteMinutes * 60_000L;
			String noteId = CreditNotes.issue(id, victim.getPlainTextName(), purseLoss, Reason.DEATH, "death purse tax", expires);
			if (noteId != null) {
				purseDropped = purseLoss;
				Vec3 at = victim.position();
				if (at.y < level.getMinY()) {
					level = Tasks.server().overworld();
					BlockPos centre = Capitol.center();
					at = new Vec3(centre.getX() + 0.5, level.getHeight(Heightmap.Types.MOTION_BLOCKING, centre.getX(), centre.getZ()) + 1, centre.getZ() + 0.5);
				}
				CreditNotes.drop(level, at, noteId);
			}
		}

		// 2. Normal Bank Account loss is halved relative to the purse tax and deducted cleanly into the Ledger sink.
		long bankDeducted = 0;
		if (bankLoss > 0 && Coins.takeBank(id, bankLoss, Reason.DEATH, "death bank tax (Lv " + fileLevel + ")")) {
			bankDeducted = bankLoss;
		}

		long totalLost = purseDropped + bankDeducted;
		if (totalLost > 0) {
			Reboot.docked(id, totalLost);
			Txt.send(victim, "&c&lDeath Coin Tax &8(File Level " + fileLevel + ")");
			if (purseDropped > 0) {
				Txt.send(victim, "&c  Purse (" + formatBps(pBps) + "): &6-" + Txt.num(purseDropped)
					+ " &7(dropped as a Credit Note for " + Config.get().deathNoteMinutes + "m)");
			}
			if (bankDeducted > 0) {
				long wouldHaveLost = shareBps(bankBefore, pBps);
				long saved = Math.max(0, wouldHaveLost - bankDeducted);
				Txt.send(victim, "&e  Normal Bank (" + formatBps(bBps) + "): &6-" + Txt.num(bankDeducted)
					+ (saved > 0 ? " &7(bank saved &a" + Txt.num(saved) + "&7)" : ""));
			}
			if (savingsSafe > 0) {
				Txt.send(victim, "&a  Locked Savings (0%): &6" + Txt.num(savingsSafe) + " &7completely protected!");
			}
		}
		CreditSystem.onDeath(victim, purseDropped, byPlayer);
	}
}
