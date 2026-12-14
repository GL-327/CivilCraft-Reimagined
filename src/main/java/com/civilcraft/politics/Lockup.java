package com.civilcraft.politics;

import com.civilcraft.core.Tasks;
import com.civilcraft.core.hud.ActionBar;
import com.civilcraft.core.text.Txt;
import com.civilcraft.world.capitol.Capitol;
import java.util.ArrayList;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.levelgen.Heightmap;
import org.jspecify.annotations.Nullable;

/** Keeps jailed players in the holding area and exiled players out of the Capitol; sentences end on their own clock. */
final class Lockup {
	/** How far from the holding spot a jailed player may wander. */
	static final double CELL_RADIUS = 4;
	private static final int EXILE_MARGIN = 6;

	private Lockup() {
	}

	static void tick(long now) {
		State s = Government.state();
		MinecraftServer server = Tasks.server();
		for (Map.Entry<UUID, Long> entry : new ArrayList<>(s.jailed.entrySet())) {
			ServerPlayer player = server.getPlayerList().getPlayer(entry.getKey());
			if (entry.getValue() <= now) {
				s.jailed.remove(entry.getKey());
				Government.save();
				if (player != null) {
					Txt.send(player, "&aYour sentence is served. You are free.");
					toCapitol(player);
				}
			} else if (player != null) {
				hold(player, s.jail, entry.getValue() - now);
			}
		}
		for (Map.Entry<UUID, Long> entry : new ArrayList<>(s.exiled.entrySet())) {
			ServerPlayer player = server.getPlayerList().getPlayer(entry.getKey());
			if (entry.getValue() <= now) {
				s.exiled.remove(entry.getKey());
				Government.save();
				if (player != null) {
					Txt.send(player, "&aYour exile has ended.");
				}
			} else if (player != null && !s.jailed.containsKey(player.getUUID()) && Capitol.contains(player.level(), player.blockPosition())) {
				pushOut(player);
				Txt.send(player, "&cYou are exiled from the Capitol for " + Txt.time((entry.getValue() - now) / 1000) + ".");
			}
		}
	}

	/** With no holding area set by an admin, the middle of the Capitol serves, so a Judge can always jail someone. */
	static void ensureHolding() {
		State s = Government.state();
		if (s.jail != null) {
			return;
		}
		ServerLevel level = Tasks.server().overworld();
		BlockPos centre = Capitol.center();
		s.jail = new BlockPos(centre.getX(), level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, centre.getX(), centre.getZ()), centre.getZ());
		Government.save();
	}

	/** A new sentence takes effect at once for an online player. */
	static void jailNow(ServerPlayer player) {
		State s = Government.state();
		Long until = s.jailed.get(player.getUUID());
		if (until != null && s.jail != null) {
			teleport(player, Tasks.server().overworld(), s.jail.getX() + 0.5, s.jail.getY(), s.jail.getZ() + 0.5);
		}
	}

	/** A pardon takes effect at once for someone online. */
	static void freed(UUID id) {
		ServerPlayer player = Tasks.server().getPlayerList().getPlayer(id);
		if (player != null) {
			Txt.send(player, "&aYou have been pardoned.");
			if (Capitol.contains(player.level(), player.blockPosition()) || player.level() != Tasks.server().overworld()) {
				toCapitol(player);
			}
		}
	}

	private static void hold(ServerPlayer player, @Nullable BlockPos jail, long leftMs) {
		ActionBar.flash(player, Txt.of("&cJailed &7for &f" + Txt.time(leftMs / 1000)), 30);
		if (jail == null) {
			return;
		}
		ServerLevel overworld = Tasks.server().overworld();
		double dx = player.getX() - (jail.getX() + 0.5);
		double dz = player.getZ() - (jail.getZ() + 0.5);
		boolean outside = dx * dx + dz * dz > CELL_RADIUS * CELL_RADIUS || Math.abs(player.getY() - jail.getY()) > CELL_RADIUS;
		if (player.level() != overworld || outside) {
			teleport(player, overworld, jail.getX() + 0.5, jail.getY(), jail.getZ() + 0.5);
		}
	}

	private static void toCapitol(ServerPlayer player) {
		ServerLevel level = Tasks.server().overworld();
		BlockPos centre = Capitol.center();
		teleport(player, level, centre.getX() + 0.5, level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, centre.getX(), centre.getZ()), centre.getZ() + 0.5);
	}

	/** Moves an exiled player to just outside the Capitol, on the side they stand on. */
	private static void pushOut(ServerPlayer player) {
		ServerLevel level = Tasks.server().overworld();
		BlockPos centre = Capitol.center();
		double dx = player.getX() - centre.getX();
		double dz = player.getZ() - centre.getZ();
		if (dx == 0 && dz == 0) {
			dx = 1;
		}
		double length = Math.sqrt(dx * dx + dz * dz);
		double reach = Capitol.radius() + EXILE_MARGIN;
		int x = (int) Math.floor(centre.getX() + dx / length * reach);
		int z = (int) Math.floor(centre.getZ() + dz / length * reach);
		teleport(player, level, x + 0.5, level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x, z), z + 0.5);
	}

	private static void teleport(ServerPlayer player, ServerLevel level, double x, double y, double z) {
		player.teleportTo(level, x, y, z, Set.of(), player.getYRot(), player.getXRot(), true);
	}
}
