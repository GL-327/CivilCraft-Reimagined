package com.civilcraft.world.copies;

import com.civilcraft.core.Tasks;
import com.civilcraft.core.text.Sys;
import com.civilcraft.vfx.Scene;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import net.minecraft.server.level.ServerPlayer;
import org.jspecify.annotations.Nullable;

/** One team on the Way Out: who is in it, where it is going and what is in the case. {@link Runs} moves it along. */
final class RunTrip {
	static final int STEPS = 4;

	final Set<UUID> team = new LinkedHashSet<>();
	final List<Copy> steps;
	final Map<String, Integer> items = new LinkedHashMap<>();
	long coins;
	int step = -1;
	/** The tick the step ends on, whether or not anybody is ready. */
	long closes;
	/** Set once the step's boss is down and the team is choosing. */
	boolean cleared;
	@Nullable Scene prop;

	RunTrip(List<Copy> steps) {
		this.steps = steps;
	}

	/** Up to four of the copies a team has open, shallowest first, spread down to the deepest of them. */
	static <T> List<T> route(List<T> open) {
		if (open.size() <= STEPS) {
			return List.copyOf(open);
		}
		List<T> route = new ArrayList<>();
		for (int i = 1; i <= STEPS; i++) {
			route.add(open.get((int) Math.round((open.size() - 1) * i / (double) STEPS)));
		}
		return route;
	}

	Copy copy() {
		return steps.get(step);
	}

	boolean last() {
		return step == steps.size() - 1;
	}

	List<ServerPlayer> players() {
		List<ServerPlayer> here = new ArrayList<>();
		for (UUID id : team) {
			ServerPlayer player = Tasks.server().getPlayerList().getPlayer(id);
			if (player != null) {
				here.add(player);
			}
		}
		return here;
	}

	void say(String line) {
		players().forEach(player -> Sys.say(player, line));
	}

	int samples() {
		return items.values().stream().mapToInt(Integer::intValue).sum();
	}

	/** Takes a share of the case out of it and says what that share was. */
	Map<String, Integer> split(double part) {
		Map<String, Integer> share = new LinkedHashMap<>();
		items.forEach((id, count) -> share.put(id, (int) (count * part)));
		items.replaceAll((id, count) -> count - share.get(id));
		coins -= Math.round(coins * part);
		share.values().removeIf(count -> count <= 0);
		return share;
	}
}
