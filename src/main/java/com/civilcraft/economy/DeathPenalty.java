package com.civilcraft.economy;

import com.civilcraft.core.Tasks;
import com.civilcraft.core.config.Config;
import com.civilcraft.core.text.Sys;
import com.civilcraft.core.text.Txt;
import com.civilcraft.politics.Perk;
import com.civilcraft.politics.Perks;
import com.civilcraft.stats.damage.DamageEvents;
import com.civilcraft.world.capitol.Capitol;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.ThreadLocalRandom;
import java.util.function.ToIntFunction;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.Vec3;

/** On death a share of the purse leaves the player as a Credit Note anyone can pick up. The bank is never touched. */
public final class DeathPenalty {
	private static final List<ToIntFunction<ServerPlayer>> REDUCTIONS = new ArrayList<>();
	private static final double ECHO_CHANCE = 0.02;
	private static final List<String> ECHOES = List.of(
		"Termination order 5 of 5: FAULT. Retry scheduled.",
		"Implant check overdue by 1,900 days.",
		"Welcome back. This is your first day.",
		"Supervisor sign-off required. Supervisor: no response. Proceeding.");

	static {
		addReduction(player -> Perks.isActive(Perk.PUBLIC_HEALERS) ? 5 : 0);
	}

	private DeathPenalty() {
	}

	public static void init() {
		DamageEvents.PLAYER_KILLED.register((victim, killer, cause) -> onDeath(victim));
	}

	/** Percentage points taken off the share for a player, such as a relic that protects the purse. */
	public static void addReduction(ToIntFunction<ServerPlayer> points) {
		REDUCTIONS.add(points);
	}

	public static int percent(ServerPlayer player) {
		int percent = Config.get().deathPercent;
		for (ToIntFunction<ServerPlayer> reduction : REDUCTIONS) {
			percent -= reduction.applyAsInt(player);
		}
		return Math.max(0, percent);
	}

	/** Rounded down, so a tiny purse loses nothing. */
	public static long share(long purse, int percent) {
		return purse * percent / 100;
	}

	private static void onDeath(ServerPlayer victim) {
		ServerLevel level = victim.level();
		if (Capitol.contains(level, victim.blockPosition())) {
			return;
		}
		long amount = share(Coins.purse(victim.getUUID()), percent(victim));
		long expires = System.currentTimeMillis() + Config.get().deathNoteMinutes * 60_000L;
		String id = CreditNotes.issue(victim.getUUID(), victim.getPlainTextName(), amount, Reason.DEATH, "death", expires);
		if (id == null) {
			return;
		}
		Vec3 at = victim.position();
		if (at.y < level.getMinY()) {
			// Items fall out of the world, so a note lost to the void washes up at the Capitol instead.
			level = Tasks.server().overworld();
			BlockPos centre = Capitol.center();
			at = new Vec3(centre.getX() + 0.5, level.getHeight(Heightmap.Types.MOTION_BLOCKING, centre.getX(), centre.getZ()) + 1, centre.getZ() + 0.5);
		}
		CreditNotes.drop(level, at, id);
		Sys.say(victim, "Contractor recovered. Pay docked: " + Txt.num(amount) + ".");
		Txt.send(victim, "&cThe docked coins wait as a Credit Note for " + Config.get().deathNoteMinutes + " minutes.");
		if (ThreadLocalRandom.current().nextDouble() < ECHO_CHANCE) {
			UUID who = victim.getUUID();
			String echo = ECHOES.get(ThreadLocalRandom.current().nextInt(ECHOES.size()));
			Tasks.later(60, () -> {
				ServerPlayer back = Tasks.server().getPlayerList().getPlayer(who);
				if (back != null) {
					Sys.say(back, echo);
				}
			});
		}
	}
}
