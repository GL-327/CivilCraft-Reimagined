package com.civilcraft.world.station;

import com.civilcraft.CivilCraft;
import com.civilcraft.core.Perms;
import com.civilcraft.core.Tasks;
import com.civilcraft.core.hud.ActionBar;
import com.civilcraft.core.text.Txt;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import net.fabricmc.fabric.api.entity.event.v1.ServerPlayerEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.player.PlayerBlockBreakEvents;
import net.fabricmc.fabric.api.event.player.UseBlockCallback;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/** Clicks, pick-up and the "Right-click: ..." hint. */
final class Interaction {
	/** The client sends one interaction per hand and a second one for the box and block together. */
	private static final int DEBOUNCE_TICKS = 4;
	private static final int PROMPT_PERIOD = 5;
	private static final int PROMPT_TICKS = 12;
	private static final double PROMPT_RANGE = 4.5;
	private static final double PROMPT_RADIUS = 0.9;

	private record Shown(UUID station, long until) {
	}

	private static final Map<UUID, Long> LAST_USE = new HashMap<>();
	private static final Map<UUID, Shown> SHOWN = new HashMap<>();

	private Interaction() {
	}

	static void init() {
		UseBlockCallback.EVENT.register((player, level, hand, hit) -> {
			if (!(player instanceof ServerPlayer sp) || !(level instanceof ServerLevel sl)) {
				return InteractionResult.PASS;
			}
			Station station = Stations.at(sl, hit.getBlockPos());
			if (station == null || station.type() == null) {
				return InteractionResult.PASS;
			}
			// Sneaking with something in hand is how you build up against a station.
			if (sp.isSecondaryUseActive() && !sp.getMainHandItem().isEmpty()) {
				return InteractionResult.PASS;
			}
			if (hand == InteractionHand.MAIN_HAND) {
				use(sp, station);
			}
			return InteractionResult.SUCCESS;
		});

		PlayerBlockBreakEvents.BEFORE.register((level, player, pos, state, blockEntity) -> {
			if (!(player instanceof ServerPlayer sp) || !(level instanceof ServerLevel sl)) {
				return true;
			}
			Station station = Stations.at(sl, pos);
			if (station == null) {
				return true;
			}
			if (sp.isShiftKeyDown() && mayPickUp(sp, station)) {
				// Not inside the event: it must not change the world, and the block must not drop its vanilla item.
				Tasks.later(1, () -> {
					// A player who left in that tick would lose the station: it comes off the ground and its item goes nowhere.
					if (!sp.hasDisconnected()) {
						Stations.pickUp(sp, station);
					}
				});
			} else {
				ActionBar.flash(sp, Txt.of(mayPickUp(sp, station) ? "&7Sneak + break to pick up" : "&cThat is part of a station."), 30);
			}
			return false;
		});

		ServerLifecycleEvents.SERVER_STARTED.register(server -> Tasks.every(PROMPT_PERIOD, Interaction::prompts));
		ServerPlayerEvents.LEAVE.register(player -> {
			LAST_USE.remove(player.getUUID());
			SHOWN.remove(player.getUUID());
		});
		ServerLifecycleEvents.SERVER_STOPPED.register(server -> {
			LAST_USE.clear();
			SHOWN.clear();
		});
	}

	/** A click on a display or an NPC. Sneak + hit picks the station up, like sneak + break does for a block. */
	static void click(ServerPlayer player, Station station, boolean attack) {
		if (!attack) {
			use(player, station);
		} else if (player.isShiftKeyDown() && mayPickUp(player, station)) {
			Stations.pickUp(player, station);
		}
	}

	static void use(ServerPlayer player, Station station) {
		StationType type = station.type();
		long now = Tasks.tick();
		Long last = LAST_USE.get(player.getUUID());
		if (type == null || last != null && now - last < DEBOUNCE_TICKS) {
			return;
		}
		LAST_USE.put(player.getUUID(), now);
		try {
			type.use().accept(player, station);
		} catch (RuntimeException e) {
			// An exception here would reach the packet handler and kick the player.
			CivilCraft.LOGGER.error("Station {} failed for {}", station.type, player.getGameProfile().name(), e);
			Txt.actionBar(player, "&cSomething went wrong.");
		}
	}

	static boolean mayPickUp(ServerPlayer player, Station station) {
		return Perms.isAdmin(player) || station.owner != null && station.owner.equals(player.getUUID());
	}

	private static void prompts() {
		for (ServerPlayer player : Tasks.server().getPlayerList().getPlayers()) {
			Station target = lookedAt(player);
			if (target == null) {
				continue;
			}
			long now = Tasks.tick();
			Shown shown = SHOWN.get(player.getUUID());
			// Resent just before it lapses so the default action bar line never gets a turn in between.
			if (shown == null || !shown.station.equals(target.id) || shown.until - now <= PROMPT_PERIOD) {
				StationType type = target.type();
				ActionBar.flash(player, Txt.of(type.name() + " &8| &7Right-click: &f" + type.prompt()), PROMPT_TICKS);
				SHOWN.put(player.getUUID(), new Shown(target.id, now + PROMPT_TICKS));
			}
		}
	}

	/** The station the player is aiming at, close by. Aim is checked against a thin column, not a block hit. */
	private static @Nullable Station lookedAt(ServerPlayer player) {
		Vec3 eye = player.getEyePosition();
		Vec3 look = player.getLookAngle();
		Station best = null;
		double bestAlong = PROMPT_RANGE;
		for (Station station : Stations.in(player.level())) {
			StationType type = station.type();
			if (type == null) {
				continue;
			}
			Vec3 centre = station.anchor().add(0, type.isNpc() ? 0.9 : 0.3, 0);
			Vec3 to = centre.subtract(eye);
			double along = to.dot(look);
			if (along > 0 && along < bestAlong && to.lengthSqr() - along * along <= PROMPT_RADIUS * PROMPT_RADIUS) {
				best = station;
				bestAlong = along;
			}
		}
		return best;
	}
}
