package com.civilcraft.world.tunnel;

import com.civilcraft.CivilCraft;
import com.civilcraft.world.protect.Protection;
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
 * The four copy dimensions, {@code civilcraft:copy_1} to {@code copy_4}, are empty worlds defined by data files. Copies of the
 * Capitol are built into them on request and nothing in them is kept: they are wiped each time the server starts.
 */
public final class Tunnel {
	public static final int DEPTHS = 4;

	private Tunnel() {
	}

	public static void init() {
		Protection.addRule(query -> isCopy(query.level()) ? switch (query.action()) {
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
	}

	public static boolean isCopy(ServerLevel level) {
		return level.dimension().identifier().getNamespace().equals(CivilCraft.MOD_ID) && level.dimension().identifier().getPath().startsWith("copy_");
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
