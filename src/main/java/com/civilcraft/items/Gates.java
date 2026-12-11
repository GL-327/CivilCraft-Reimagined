package com.civilcraft.items;

import com.civilcraft.CivilCraft;
import com.civilcraft.core.Tester;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.Map;
import java.util.Set;
import java.util.function.BiPredicate;
import java.util.function.Function;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.minecraft.server.level.ServerPlayer;

/**
 * Named recipe requirements. Content declares {@code .gate("collection", "iron:3")} without knowing the feature behind
 * it; the feature registers a provider in its own initialiser. A gate nobody provides counts as locked.
 */
public final class Gates {
	private record Provider(BiPredicate<ServerPlayer, String> check, Function<String, String> describe) {
	}

	private static final Map<String, Provider> PROVIDERS = new HashMap<>();

	private Gates() {
	}

	static void init() {
		ServerLifecycleEvents.SERVER_STARTED.register(server -> {
			Set<String> missing = missingProviders();
			if (!missing.isEmpty()) {
				CivilCraft.LOGGER.warn("Recipes use gates nobody provides yet, so they stay locked: {}", missing);
			}
		});
	}

	/** {@code describe} turns the argument into the text shown to a player who fails the check: "Requires Iron Collection III". */
	public static void provider(String type, BiPredicate<ServerPlayer, String> check, Function<String, String> describe) {
		if (PROVIDERS.putIfAbsent(type, new Provider(check, describe)) != null) {
			throw new IllegalStateException("Gate '" + type + "' already has a provider");
		}
	}

	public static boolean open(ServerPlayer player, Recipe.Gate gate) {
		if (Tester.isActive(player)) {
			return true;
		}
		Provider provider = PROVIDERS.get(gate.type());
		return provider != null && provider.check.test(player, gate.arg());
	}

	/** True when the player passes every gate of the recipe. */
	public static boolean open(ServerPlayer player, Recipe recipe) {
		for (Recipe.Gate gate : recipe.gates()) {
			if (!open(player, gate)) {
				return false;
			}
		}
		return true;
	}

	public static String describe(Recipe.Gate gate) {
		Provider provider = PROVIDERS.get(gate.type());
		return provider == null ? "Locked: nothing provides '" + gate.type() + "' yet" : provider.describe.apply(gate.arg());
	}

	static Set<String> missingProviders() {
		Set<String> missing = new LinkedHashSet<>();
		for (Recipe recipe : Recipes.all()) {
			for (Recipe.Gate gate : recipe.gates()) {
				if (!PROVIDERS.containsKey(gate.type())) {
					missing.add(gate.type());
				}
			}
		}
		return missing;
	}

	/** Clears the providers; for tests. */
	static void reset() {
		PROVIDERS.clear();
	}
}
