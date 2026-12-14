package com.civilcraft.core.guide;

import com.civilcraft.research.Research;
import com.civilcraft.research.ResearchNode;
import com.civilcraft.world.boss.WorldBosses;
import com.civilcraft.world.boss.WorldEvents;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Function;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.Level;

/** What the sidebar suggests next. Providers are asked in the order they were added and the first answer wins. */
public final class Hints {
	private static final List<Function<ServerPlayer, String>> PROVIDERS = new ArrayList<>();

	private Hints() {
	}

	static void init() {
		add(Guide::nextStep);
		add(player -> {
			ResearchNode node = Research.recommended(player);
			return node != null && Research.canResearch(player, node) ? "research " + node.name() : null;
		});
		add(player -> {
			WorldEvents.Active active = WorldEvents.currentActive();
			if (active == null || player.level().dimension() != Level.OVERWORLD) {
				return null;
			}
			WorldBosses.Def def = WorldBosses.byId(active.boss);
			long distance = Math.round(Math.hypot(active.x - player.getX(), active.z - player.getZ()));
			return (def == null ? "event" : def.name()) + " " + distance + "m";
		});
	}

	/** A provider returns null when it has nothing to say. */
	public static void add(Function<ServerPlayer, String> provider) {
		PROVIDERS.add(provider);
	}

	/** The first suggestion any provider has for this player, or null. */
	public static String next(ServerPlayer player) {
		for (Function<ServerPlayer, String> provider : PROVIDERS) {
			String hint = provider.apply(player);
			if (hint != null) {
				return hint;
			}
		}
		return null;
	}
}
