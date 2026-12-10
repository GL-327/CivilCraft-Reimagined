package com.civilcraft.drius;

import com.civilcraft.assistant.Rest;

import com.civilcraft.core.Tasks;
import com.civilcraft.core.config.Config;
import com.civilcraft.core.text.Txt;
import com.civilcraft.items.CustomItem;
import com.civilcraft.items.CustomItems;
import com.civilcraft.items.Sets;
import com.civilcraft.items.content.DivisionGear;
import com.civilcraft.settlement.war.Side;
import com.civilcraft.settlement.war.War;
import com.civilcraft.settlement.war.Wars;
import com.civilcraft.stats.damage.DamageEvents;
import com.civilcraft.items.ArmorSet;
import com.civilcraft.world.tunnel.Copies.Handle;
import com.civilcraft.world.tunnel.Tunnel;
import java.util.Collection;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import net.fabricmc.fabric.api.entity.event.v1.ServerPlayerEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.player.PlayerBlockBreakEvents;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EquipmentSlot;
import org.jspecify.annotations.Nullable;

/**
 * The second assistant, riding in the Drius helm. He helps while the wearer is on a mission and locks the suit
 * when the wearer goes against protocol. Other code asks {@link #active} and the hooks below.
 */
public final class Drius {
	private static final int PERIOD = 5;
	private static final int ASSIST_PERIODS = 4;
	private static final double MISSION_DAMAGE = 1.15;
	private static final double MISSION_TAKEN = 0.85;

	/** What the server keeps for each current wearer. */
	private static final class Wearer {
		final Nudge nudge = new Nudge();
		final Discipline discipline = new Discipline();
		final Assist assist = new Assist();
		@Nullable Mission mission;
		Mission label;
		long since;
		int passes;
	}

	private static final Map<UUID, Wearer> WEARERS = new HashMap<>();

	private Drius() {
	}

	public static void init() {
		Fallen.init();
		ServerLifecycleEvents.SERVER_STARTED.register(server -> Tasks.every(PERIOD, Drius::tick));
		ServerLifecycleEvents.SERVER_STOPPED.register(server -> WEARERS.clear());
		ServerPlayerEvents.LEAVE.register(player -> WEARERS.remove(player.getUUID()));
		DamageEvents.AFTER_HIT.register((victim, attacker, amount, crit, kind) -> {
			if (attacker instanceof ServerPlayer hitter && victim instanceof ServerPlayer target && hitter != target && !warring(hitter, target)) {
				breach(hitter, Breach.STRIKE_PLAYER);
			}
		});
		DamageEvents.BEFORE_HIT.register(strike -> {
			if (strike.player() != null && assisted(strike.player())) {
				strike.multiply(MISSION_DAMAGE);
			}
			if (strike.victim() instanceof ServerPlayer victim && assisted(victim)) {
				strike.multiply(MISSION_TAKEN);
			}
		});
		PlayerBlockBreakEvents.BEFORE.register((level, player, pos, state, entity) -> !(player instanceof ServerPlayer wearer) || !locked(wearer));
	}

	/** True while the player wears the Drius helm or a Division 13 helmet that can carry him. */
	public static boolean active(ServerPlayer player) {
		CustomItem helm = CustomItems.of(player.getItemBySlot(EquipmentSlot.HEAD));
		return helm != null && DivisionGear.carriesDrius(helm.id());
	}

	/** He speaks in one voice and calls the player wearer. */
	public static void say(ServerPlayer player, String text) {
		if (!Rest.awake(player)) {
			return;
		}
		player.sendSystemMessage(Txt.of("&9Drius &8» &7" + text));
	}

	/** Pieces of the Division Plate worn, the Drius helm counting as the helmet. */
	static int plate(ServerPlayer player) {
		ArmorSet set = Sets.find(DivisionGear.SET);
		return set == null ? 0 : Sets.worn(player, set) + (active(player) ? 1 : 0);
	}

	/** The Mission assist set bonus: the whole plate on, on a mission. */
	private static boolean assisted(ServerPlayer player) {
		return plate(player) == 4 && Missions.current(player) != null;
	}

	/** Whether the suit is locked. Item abilities, mining and quick movement are off. */
	public static boolean locked(ServerPlayer player) {
		Wearer wearer = WEARERS.get(player.getUUID());
		return wearer != null && wearer.discipline.locked(Tasks.tick());
	}

	/** Called once a tunnel copy is ready. */
	public static void copyReady(Handle copy) {
		Fallen.copyReady(copy);
	}

	// Protocol

	public static void abandoned(ServerPlayer player) {
		breach(player, Breach.ABANDON);
	}

	/** The leader and members of a coup that has just started. */
	public static void coup(Collection<UUID> conspirators) {
		if (WEARERS.isEmpty()) {
			return;
		}
		for (UUID id : conspirators) {
			ServerPlayer player = Tasks.server().getPlayerList().getPlayer(id);
			if (player != null) {
				breach(player, Breach.COUP);
			}
		}
	}

	public static void monument(ServerPlayer player) {
		if (com.civilcraft.items.ability.gather.FarmAbilities.isNight(player.level().getOverworldClockTime())) {
			breach(player, Breach.MONUMENT);
		}
	}

	/** True when a hidden record must stay closed. */
	public static boolean restrictsRecord(ServerPlayer player) {
		return breach(player, Breach.RECORD);
	}

	/** Answers a breach by a wearer. Returns whether Drius was there to answer. */
	private static boolean breach(ServerPlayer player, Breach breach) {
		Wearer wearer = WEARERS.get(player.getUUID());
		if (wearer == null) {
			return false;
		}
		Discipline.Response response = wearer.discipline.breach(breach, Tasks.tick(), Config.get().driusLockSeconds * 20L);
		say(player, breach.warning());
		if (response == Discipline.Response.LOCKED) {
			say(player, "Suit locked. Protocol.");
		}
		return true;
	}

	/** Fighters on opposite sides of a war whose window is open are allowed to strike each other. */
	private static boolean warring(ServerPlayer a, ServerPlayer b) {
		for (War war : Wars.all()) {
			Side sideA = Wars.side(war, a);
			Side sideB = Wars.side(war, b);
			if (Wars.windowOpen(war) && sideA != Side.NONE && sideB != Side.NONE && sideA != sideB) {
				return true;
			}
		}
		return false;
	}

	// The wearer's tick

	private static void tick() {
		long now = Tasks.tick();
		for (ServerPlayer player : Tasks.server().getPlayerList().getPlayers()) {
			boolean wears = active(player);
			Wearer wearer = WEARERS.get(player.getUUID());
			if (!wears) {
				if (wearer != null) {
					wearer.assist.clear(player);
					WEARERS.remove(player.getUUID());
				}
				continue;
			}
			if (wearer == null) {
				wearer = new Wearer();
				WEARERS.put(player.getUUID(), wearer);
				say(player, "Unit online. Wearer registered. Legacy implant. Compatibility partial.");
			}
			follow(player, wearer, now);
		}
	}

	private static void follow(ServerPlayer player, Wearer wearer, long now) {
		Mission mission = Missions.current(player);
		if (mission != null && wearer.mission == null) {
			wearer.label = mission;
			wearer.since = now;
		} else if (mission == null && wearer.mission != null) {
			say(player, Missions.debrief(wearer.label, (now - wearer.since) / 20));
		}
		wearer.mission = mission;
		if (wearer.nudge.due(mission != null, now, Config.get().driusNudgeMinutes * 1200L)) {
			say(player, "No active mission. Report to the Containment Desk.");
		}
		if (wearer.discipline.locked(now)) {
			player.addEffect(new MobEffectInstance(MobEffects.SLOWNESS, PERIOD * 3, 3, true, false));
			player.addEffect(new MobEffectInstance(MobEffects.MINING_FATIGUE, PERIOD * 3, 3, true, false));
		}
		if (mission != null) {
			wearer.assist.warnBoss(player);
			if (wearer.passes++ % ASSIST_PERIODS == 0) {
				wearer.assist.glow(player, mission == Mission.RUN || Tunnel.isCopy(player.level()));
			}
		} else {
			wearer.assist.clear(player);
		}
	}
}
