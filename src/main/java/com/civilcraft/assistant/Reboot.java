package com.civilcraft.assistant;

import com.civilcraft.core.Tasks;
import com.civilcraft.core.hud.Sidebar;
import com.civilcraft.core.player.Profiles;
import com.civilcraft.core.text.Txt;
import com.civilcraft.mobs.Mobs;
import com.civilcraft.stats.damage.DamageEvents;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ThreadLocalRandom;
import net.fabricmc.fabric.api.entity.event.v1.ServerPlayerEvents;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;

/** Death is reatomisation: the body turns to smoke and the assistant restarts in the new copy of the player's head. */
public final class Reboot {
	static final int TICKS = 120;
	static final int LINE_GAP_TICKS = 20;
	static final double GLITCH_CHANCE = 0.02;
	static final String NORMAL = "There you are. All back together.";
	static final String[] GLITCHES = {
		"Termination order 5 of 5: FAULT. Retry scheduled. ...Sorry, that was nothing.",
		"Good morning. This is your first day.",
		"That's odd. You were not supposed to come back."
	};

	private static final Map<UUID, Long> STARTED = new HashMap<>();
	private static final Map<UUID, Long> DOCKED = new HashMap<>();

	private Reboot() {
	}

	static void init() {
		DamageEvents.PLAYER_KILLED.register((victim, killer, cause) -> {
			smoke(victim.level(), victim.position());
			died(victim, killer, cause);
		});
		// Coming back out of the End is a respawn too, but nobody died: she only restarts after a death.
		ServerPlayerEvents.AFTER_RESPAWN.register((old, player, alive) -> {
			if (restartsOnRespawn(alive)) {
				begin(player, false);
			}
		});
		ServerPlayerEvents.LEAVE.register(player -> {
			STARTED.remove(player.getUUID());
			DOCKED.remove(player.getUUID());
		});
	}

	/** True when a respawn is a death's: {@code alive} is true for a player brought back out of the End, who never died. */
	static boolean restartsOnRespawn(boolean alive) {
		return !alive;
	}

	/** Remembers when the player died and what killed them, so she can speak of it later. */
	private static void died(ServerPlayer victim, LivingEntity killer, DamageSource cause) {
		AssistantData data = Profiles.of(victim).get(Assistant.DATA);
		data.diedAt = System.currentTimeMillis();
		if (killer instanceof ServerPlayer other && other != victim) {
			data.killedBy = other.getPlainTextName();
			data.grudge = other.getPlainTextName();
			data.grudgePlayer = true;
		} else {
			boolean creature = killer != null && killer != victim;
			data.killedBy = State.cause(creature ? Mobs.plainName(killer) : "", cause.getMsgId());
			// A creature is held against its kind. A fall or the water is nobody to hold it against.
			data.grudge = creature ? Surroundings.plain(Mobs.plainName(killer)) : "";
			data.grudgePlayer = false;
		}
		Profiles.of(victim).markDirty();
	}

	/** Remembers what the death penalty took, for the line the assistant says after the restart. */
	public static void docked(UUID player, long amount) {
		DOCKED.put(player, amount);
	}

	public static boolean active(ServerPlayer player) {
		Long started = STARTED.get(player.getUUID());
		return started != null && Tasks.tick() - started < TICKS;
	}

	/** Percent of the restart done, 0 to 100. */
	static int percent(long elapsedTicks) {
		return (int) Math.clamp(elapsedTicks * 100 / TICKS, 0, 100);
	}

	static String statusText(ServerPlayer player) {
		Long started = STARTED.get(player.getUUID());
		if (started == null || Tasks.tick() - started >= TICKS) {
			return "&a● &7online";
		}
		return "&e◌ &7rebooting " + percent(Tasks.tick() - started) + "%";
	}

	/** The second line of the restart: nearly always the calm one, now and then a glitch. */
	static String middleLine(double roll, int pick) {
		return roll < GLITCH_CHANCE ? GLITCHES[Math.floorMod(pick, GLITCHES.length)] : NORMAL;
	}

	/** A burst of smoke and ash where the body was. Packets only. */
	public static void smoke(ServerLevel level, Vec3 at) {
		level.sendParticles(ParticleTypes.LARGE_SMOKE, at.x, at.y + 1, at.z, 40, 0.35, 0.6, 0.35, 0.03);
		level.sendParticles(ParticleTypes.ASH, at.x, at.y + 1, at.z, 60, 0.5, 0.7, 0.5, 0.02);
	}

	/** Starts the restart: the status line counts up and the assistant talks, a second apart. {@code smoke} is for deaths that never respawn. */
	public static void begin(ServerPlayer player, boolean smoke) {
		UUID who = player.getUUID();
		Stage.hide(player);
		if (smoke) {
			smoke(player.level(), player.position());
		}
		long docked = DOCKED.getOrDefault(who, 0L);
		DOCKED.remove(who);
		STARTED.put(who, Tasks.tick());
		Bond.restart(player);
		ThreadLocalRandom random = ThreadLocalRandom.current();
		String middle = middleLine(random.nextDouble(), random.nextInt(GLITCHES.length));
		Tasks.Handle refresh = Tasks.every(10, () -> touch(who));
		Tasks.later(LINE_GAP_TICKS, () -> speak(who, "..."));
		Tasks.later(2 * LINE_GAP_TICKS, () -> speak(who, middle));
		if (docked > 0) {
			Tasks.later(3 * LINE_GAP_TICKS, () -> speak(who, "Pay docked: " + Txt.num(docked) + ". Sorry. Rules."));
		}
		Tasks.later(TICKS + 1, () -> {
			refresh.cancel();
			touch(who);
		});
		// Once she is back she says what did it, and from then on she watches for it.
		Tasks.later(TICKS + Grudges.BACK_DELAY_TICKS, () -> Grudges.back(who));
	}

	private static void speak(UUID who, String text) {
		ServerPlayer player = Tasks.server().getPlayerList().getPlayer(who);
		if (player != null) {
			Assistant.say(player, text);
		}
	}

	private static void touch(UUID who) {
		ServerPlayer player = Tasks.server().getPlayerList().getPlayer(who);
		if (player != null) {
			Sidebar.touch(player);
		}
	}
}
