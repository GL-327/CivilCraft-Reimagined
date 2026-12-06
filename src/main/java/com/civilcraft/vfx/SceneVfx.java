package com.civilcraft.vfx;

import java.util.ArrayList;
import java.util.List;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerChunkEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLevelEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;

/** Entry point and registry for every live {@link Scene}. */
public final class SceneVfx {
	/** Over budget, numbers go first, then other cosmetics; gameplay-critical visuals are only capped far higher. */
	public enum Kind {
		NUMBER(0.5),
		COSMETIC(1.0),
		ESSENTIAL(2.0);

		private final double share;

		Kind(double share) {
			this.share = share;
		}
	}

	public static final int ELEMENT_BUDGET = 3000;

	private static final List<Scene> LIVE = new ArrayList<>();
	private static MinecraftServer server;
	private static boolean accepting;
	private static long tick;
	private static int elements;

	private SceneVfx() {
	}

	public static void init() {
		ServerLifecycleEvents.SERVER_STARTING.register(s -> {
			reset();
			server = s;
			accepting = true;
		});
		ServerLifecycleEvents.SERVER_STOPPING.register(s -> stopAll());
		ServerLifecycleEvents.SERVER_STOPPED.register(s -> reset());
		ServerTickEvents.END_SERVER_TICK.register(SceneVfx::tick);
		ServerLevelEvents.UNLOAD.register((s, level) -> endIn(level));
		ServerChunkEvents.CHUNK_LOAD.register((level, chunk, generated) -> WorldProps.chunkLoaded(level, chunk.getPos()));
		ServerPlayConnectionEvents.DISCONNECT.register((handler, s) -> Companion.remove(handler.getPlayer()));
		CommandRegistrationCallback.EVENT.register((dispatcher, context, selection) -> VfxCommand.register(dispatcher));
	}

	public static int liveScenes() {
		return LIVE.size();
	}

	public static int liveElements() {
		return elements;
	}

	static MinecraftServer server() {
		return server;
	}

	static boolean admits(Kind kind, int wanted) {
		return elements + wanted <= ELEMENT_BUDGET * kind.share;
	}

	static void elementsChanged(int delta) {
		elements += delta;
	}

	static boolean register(Scene scene) {
		if (!accepting) {
			return false;
		}
		scene.bornTick = tick;
		LIVE.add(scene);
		return true;
	}

	private static void tick(MinecraftServer s) {
		tick++;
		WorldProps.tick();
		Companion.tickAll(s);
		// Indexed on purpose: steps may start new scenes while we iterate.
		for (int i = 0, n = LIVE.size(); i < n; i++) {
			Scene scene = LIVE.get(i);
			if (scene.bornTick != tick) {
				scene.tick();
			}
		}
		LIVE.removeIf(Scene::isEnded);
	}

	private static void endIn(ServerLevel level) {
		for (Scene scene : new ArrayList<>(LIVE)) {
			if (scene.level() == level) {
				scene.end();
			}
		}
		LIVE.removeIf(Scene::isEnded);
	}

	private static void stopAll() {
		accepting = false;
		for (Scene scene : new ArrayList<>(LIVE)) {
			scene.end();
		}
		LIVE.clear();
	}

	/** Integrated servers reuse the JVM, so nothing may survive from one world to the next. */
	private static void reset() {
		stopAll();
		server = null;
		tick = 0;
		elements = 0;
		Telegraph.reset();
		DamageNumbers.reset();
		WorldProps.reset();
		Companion.reset();
	}
}
