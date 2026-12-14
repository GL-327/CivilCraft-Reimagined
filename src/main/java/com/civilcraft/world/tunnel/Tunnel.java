package com.civilcraft.world.tunnel;

import com.civilcraft.CivilCraft;
import com.civilcraft.world.protect.Protection;
import com.civilcraft.world.tunnel.device.TunnelDevice;
import com.civilcraft.world.protect.Protection.Verdict;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Comparator;
import java.util.stream.Stream;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.player.UseEntityCallback;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.level.storage.LevelResource;

/**
 * The copies, {@code civilcraft:copy_1} to {@code copy_124}, are worlds opened while someone is in them (see {@link CopyWorlds}).
 * Run copies of the Capitol are built into them on request. Nothing in a copy is kept: they are wiped each time the server starts.
 */
public final class Tunnel {
	public static final int DEPTHS = Depth.COUNT;

	private Tunnel() {
	}

	public static void init() {
		// A copy is open ground, except where a run's copy of the Capitol stands.
		Protection.addRule(query -> isCopy(query.level()) && Copies.inPlot(query.level(), query.pos()) ? switch (query.action()) {
			case BREAK, PLACE, CONTAINER -> Verdict.deny("&cNothing here can be changed.");
			case PVP -> Verdict.PASS;
			case EXPLOSION, SPAWN, MACHINE -> Verdict.DENY;
		} : Verdict.PASS);
		// The stations in a copy are bodies and nothing else: a villager prop must not open a trade or take a hit.
		UseEntityCallback.EVENT.register((player, level, hand, entity, hit) -> entity.entityTags().contains(Copies.PROP_TAG) ? InteractionResult.FAIL : InteractionResult.PASS);
		ServerLifecycleEvents.SERVER_STARTING.register(server -> {
			Copies.reset();
			for (int depth = 1; depth <= DEPTHS; depth++) {
				wipe(server.getWorldPath(LevelResource.ROOT).resolve("dimensions").resolve(CivilCraft.MOD_ID).resolve("copy_" + depth));
			}
		});
		ServerLifecycleEvents.SERVER_STOPPED.register(server -> Copies.reset());
		TunnelCommand.init();
		CopyWorlds.init();
		CopyMobs.init();
		CopySpawns.init();
		Anomalies.init();
		TunnelDevice.init();
	}

	public static boolean isCopy(ServerLevel level) {
		return level.dimension().identifier().getNamespace().equals(CivilCraft.MOD_ID) && level.dimension().identifier().getPath().startsWith("copy_");
	}

	/** Which copy this level is, from 1 to {@link #DEPTHS}, or 0 when it is not a copy. */
	public static int copyNumber(ServerLevel level) {
		if (!isCopy(level)) {
			return 0;
		}
		try {
			int copy = Integer.parseInt(level.dimension().identifier().getPath().substring("copy_".length()));
			return copy >= 1 && copy <= DEPTHS ? copy : 0;
		} catch (NumberFormatException error) {
			return 0;
		}
	}

	/** Runs before any level is loaded, so the files are not in use. */
	private static void wipe(Path folder) {
		if (!Files.exists(folder)) {
			return;
		}
		try (Stream<Path> files = Files.walk(folder)) {
			for (Path path : files.sorted(Comparator.reverseOrder()).toList()) {
				Files.delete(path);
			}
		} catch (IOException error) {
			CivilCraft.LOGGER.warn("Could not clear {}", folder, error);
		}
	}
}
