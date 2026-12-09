package com.civilcraft.assistant;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;
import java.util.UUID;

/**
 * The small habits that make each player's M.I.C.A her own. Picked from the player's id, so they never change. None of them
 * promises a memory she does not have: she keeps no tally, so no quirk may need one, or the model would make the number up.
 */
final class Traits {
	static final List<String> ALL = List.of(
		"hums when it is quiet",
		"stops whatever she is saying to watch a sunset with you",
		"teases you about getting lost",
		"is bad at jokes and tells them anyway",
		"worries when you skip a meal",
		"gives every cow a name and forgets them",
		"gets very excited about new recipes",
		"is proud of how far you walk without complaining",
		"sulks for one sentence when you ignore her advice",
		"loves rain and says so",
		"talks to the torches when you are away",
		"is sure the moon is following you",
		"says good morning at any hour",
		"gets breathless with pride after a good fight",
		"calls your pickaxe a little hero",
		"gets shy when you thank her",
		"insists on a dance after every boss",
		"hates caves and says it is only the echo",
		"holds a grudge against anything that hurts you",
		"cheers a little too loudly for your wins",
		"pretends not to know the way so you will explain",
		"keeps a tiny garden in her head",
		"asks if you slept well, always",
		"pretends she can taste the food you eat");

	static final int COUNT = 3;

	private Traits() {
	}

	/** Three different quirks, the same three every time for the same player. */
	static List<String> of(UUID player) {
		Random random = new Random(player.getMostSignificantBits() * 31 + player.getLeastSignificantBits());
		List<String> pool = new ArrayList<>(ALL);
		List<String> picked = new ArrayList<>();
		for (int i = 0; i < COUNT; i++) {
			picked.add(pool.remove(random.nextInt(pool.size())));
		}
		return picked;
	}

	/** The YOU line: "hums when it is quiet; keeps count of ...". */
	static String line(UUID player) {
		return String.join("; ", of(player));
	}
}
