package com.civilcraft.assistant;

import com.civilcraft.CivilCraft;
import com.civilcraft.assistant.Facts.Fact;
import com.civilcraft.core.config.Config;
import com.civilcraft.politics.Government;
import com.civilcraft.politics.crisis.Crises;
import com.civilcraft.politics.crisis.CrisisType;
import com.civilcraft.world.season.Season;
import com.civilcraft.world.season.Seasons;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;

/** What the assistants know about the mod. The index is built once, when the server has started, from the real registries and the config. */
final class Knowledge {
	private static volatile List<Fact> index = List.of();

	private Knowledge() {
	}

	static void init() {
		ServerLifecycleEvents.SERVER_STARTED.register(server -> {
			try {
				index = KnowledgeBuilder.build(server);
				CivilCraft.LOGGER.info("The assistant knows {} facts about the mod", index.size());
			} catch (Throwable error) {
				CivilCraft.LOGGER.warn("The assistant could not index the mod, answers will be thinner: {}", error.toString());
			}
		});
		ServerLifecycleEvents.SERVER_STOPPED.register(server -> index = List.of());
	}

	static int size() {
		return index.size();
	}

	/** The facts that fit this question, plus the live state when it is asked about. */
	static String factsFor(String question) {
		String picked = Facts.pick(index, question, Facts.BUDGET);
		String live = live(question);
		return live.isEmpty() ? picked : picked.isEmpty() ? live : picked + "\n" + live;
	}

	/** The world as it is right now: season, Chair, open incident. One fact, short. */
	private static String live(String question) {
		StringBuilder out = new StringBuilder();
		try {
			Season season = Seasons.current();
			if (season != null) {
				out.append(season.title).append(" has ").append(Seasons.daysLeft()).append(" days left. ");
			}
			UUID chair = Government.chair();
			out.append(chair == null ? "There is no Chair at the moment. " : "The Chair is " + Government.nameOf(chair) + ". ");
			CrisisType crisis = Crises.active();
			if (crisis != null) {
				out.append("Open incident: ").append(crisis.title).append(". ");
			}
			out.append("World bosses at ").append(String.join(" and ", Config.get().worldBossTimes)).append(" server time. ");
		} catch (RuntimeException notReady) {
			return "";
		}
		return "Right now: " + out.toString().trim();
	}

	static List<Fact> copyOf() {
		return new ArrayList<>(index);
	}
}
