package com.civilcraft.mobs;

import com.civilcraft.core.Tasks;
import com.civilcraft.level.PlayerLevels;
import com.civilcraft.core.text.Txt;
import com.civilcraft.stats.Vitals;
import eu.pb4.polymer.virtualentity.api.ElementHolder;
import eu.pb4.polymer.virtualentity.api.attachment.EntityAttachment;
import eu.pb4.polymer.virtualentity.api.elements.TextDisplayElement;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import net.fabricmc.fabric.api.entity.event.v1.ServerPlayerEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.network.ServerGamePacketListenerImpl;
import net.minecraft.world.entity.Display;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.scores.PlayerTeam;
import net.minecraft.world.scores.Scoreboard;
import net.minecraft.world.scores.Team;

/**
 * A player's name plate, made like a mob's: {@code [Lv 12] Name ❤ 240/300} on one line. The vanilla name tag is turned off
 * for every player and this stands in its place, sent only to players within the Near radius (25 blocks) of the one it
 * belongs to. It follows the same Off setting as mob plates.
 */
public final class PlayerPlates {
	/** The team players are put in when they have none, so their vanilla name tag can be hidden. */
	public static final String TEAM = "cc_np";
	private static final int PERIOD = 5;
	private static final double HEIGHT_ABOVE_HEAD = 0.45;

	private static final class Plate {
		final ElementHolder holder;
		final ServerPlayer owner;
		final TextDisplayElement text;
		final EntityAttachment attachment;
		final Object level;
		String last = "";

		Plate(ServerPlayer owner) {
			this.owner = owner;
			level = owner.level();
			holder = new ElementHolder() {
				@Override
				public boolean startWatching(ServerGamePacketListenerImpl listener) {
					return sees(listener.getPlayer(), owner) && super.startWatching(listener);
				}
			};
			text = new TextDisplayElement(Component.empty());
			text.setBillboardMode(Display.BillboardConstraints.CENTER);
			text.setSeeThrough(true);
			text.setViewRange(range());
			text.setOffset(new Vec3(0, owner.getBbHeight() + HEIGHT_ABOVE_HEAD, 0));
			holder.addElement(text);
			attachment = EntityAttachment.ofTicking(holder, owner);
		}
	}

	private static final Map<UUID, Plate> PLATES = new HashMap<>();

	private PlayerPlates() {
	}

	public static void init() {
		ServerLifecycleEvents.SERVER_STARTED.register(server -> Tasks.every(PERIOD, PlayerPlates::tick));
		ServerLifecycleEvents.SERVER_STOPPED.register(server -> PLATES.clear());
		ServerPlayerEvents.LEAVE.register(PlayerPlates::forget);
		ServerPlayerEvents.AFTER_RESPAWN.register((old, player, alive) -> forget(old));
	}

	/** The client stops drawing a display past its view range, which is a share of 64 blocks, so the limit holds even between ticks. */
	static float range() {
		return (float) NameplateMode.CLOSE.radius() / 64f;
	}

	/** True when {@code viewer} is close enough to see {@code owner}'s plate and has not turned plates off. */
	static boolean sees(ServerPlayer viewer, ServerPlayer owner) {
		return viewer != owner && viewer.level() == owner.level() && !owner.isSpectator() && !owner.isInvisible()
			&& Nameplates.mode(viewer) != NameplateMode.OFF && NameplateMode.CLOSE.shows(viewer.distanceToSqr(owner));
	}

	private static void forget(ServerPlayer player) {
		Plate plate = PLATES.remove(player.getUUID());
		if (plate != null) {
			plate.holder.destroy();
		}
	}

	private static void tick() {
		Scoreboard board = Tasks.server().getScoreboard();
		PlayerTeam shared = board.getPlayerTeam(TEAM);
		if (shared == null) {
			shared = board.addPlayerTeam(TEAM);
		}
		shared.setNameTagVisibility(Team.Visibility.NEVER);
		PLATES.values().removeIf(plate -> {
			if (plate.owner.isRemoved() || plate.attachment.isRemoved() || plate.level != plate.owner.level()) {
				plate.holder.destroy();
				return true;
			}
			return false;
		});
		for (ServerPlayer owner : Tasks.server().getPlayerList().getPlayers()) {
			PlayerTeam team = board.getPlayersTeam(owner.getScoreboardName());
			if (team == null) {
				board.addPlayerToTeam(owner.getScoreboardName(), shared);
				team = shared;
			}
			if (team.getNameTagVisibility() != Team.Visibility.NEVER) {
				team.setNameTagVisibility(Team.Visibility.NEVER);
			}
			Plate plate = PLATES.computeIfAbsent(owner.getUUID(), id -> new Plate(owner));
			Component text = text(owner, team);
			String key = text.getString() + "|" + text.hashCode();
			if (!key.equals(plate.last)) {
				plate.last = key;
				plate.text.setText(text);
				plate.holder.tick();
			}
			for (ServerPlayer viewer : owner.level().players()) {
				if (sees(viewer, owner)) {
					plate.holder.startWatching(viewer);
				} else if (plate.holder.getWatchingPlayers().contains(viewer.connection)) {
					plate.holder.stopWatching(viewer);
				}
			}
		}
	}

	/** Like a mob's plate, with the title or settlement tag the player's team puts before their name. */
	static MutableComponent text(ServerPlayer player, PlayerTeam team) {
		double hp = player.isAlive() ? Math.ceil(Vitals.hp(player)) : 0;
		MutableComponent out = Component.empty();
		out.append(Txt.of("&8[&7Lv " + PlayerLevels.level(player) + "&8] "));
		out.append(team.getPlayerPrefix());
		out.append(Component.literal(player.getGameProfile().name()).withStyle(net.minecraft.ChatFormatting.WHITE));
		out.append(Txt.of(" &#d9576b\u2764 &f" + Txt.compact(hp) + "&7/&f" + Txt.compact(Vitals.maxHp(player))));
		return out;
	}
}
