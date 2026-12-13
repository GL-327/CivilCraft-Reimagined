package com.civilcraft.items;

import com.civilcraft.CivilCraft;
import com.civilcraft.core.Tester;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.BiConsumer;
import java.util.function.BiPredicate;
import java.util.function.Function;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.minecraft.server.level.ServerPlayer;
import org.jspecify.annotations.Nullable;

/**
 * Named recipe requirements plus an optional global research tree rule. Content declares
 * {@code .gate("collection", "iron:3")} without knowing the feature behind it; the feature registers
 * a provider in its own initialiser. A gate nobody provides counts as locked.
 */
public final class Gates {
	private record Provider(BiPredicate<ServerPlayer, String> check, Function<String, String> describe) {
	}

	private record GlobalRule(BiPredicate<ServerPlayer, Recipe> check, Function<Recipe, @Nullable String> describe) {
	}

	private static final Map<String, Provider> PROVIDERS = new HashMap<>();
	private static @Nullable GlobalRule globalRule;
	private static @Nullable BiConsumer<ServerPlayer, Recipe> researchOpener;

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

	/** Registers a global recipe gate rule (used by the Research Tree). */
	public static void globalRule(BiPredicate<ServerPlayer, Recipe> check, Function<Recipe, @Nullable String> describe) {
		globalRule = new GlobalRule(check, describe);
	}

	/** Registers a callback to open the Research Tree focused on the node that unlocks a recipe. */
	public static void setResearchOpener(BiConsumer<ServerPlayer, Recipe> opener) {
		researchOpener = opener;
	}

	/** Opens the Research Tree focused on the node that unlocks {@code recipe}, if available. */
	public static boolean openResearchFor(ServerPlayer player, Recipe recipe) {
		if (researchOpener == null) {
			return false;
		}
		researchOpener.accept(player, recipe);
		return true;
	}

	public static boolean open(ServerPlayer player, Recipe.Gate gate) {
		if (Tester.isActive(player)) {
			return true;
		}
		Provider provider = PROVIDERS.get(gate.type());
		return provider != null && provider.check.test(player, gate.arg());
	}

	/** True when the player passes the global research rule and every declared gate of the recipe. */
	public static boolean open(ServerPlayer player, Recipe recipe) {
		if (Tester.isActive(player)) {
			return true;
		}
		if (globalRule != null && !globalRule.check.test(player, recipe)) {
			return false;
		}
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

	/** Human-readable requirement lines (green check if met, red cross if missing), including Research Tree nodes. */
	public static List<String> requirementLines(ServerPlayer player, Recipe recipe) {
		List<String> lines = new ArrayList<>();
		if (globalRule != null) {
			String desc = globalRule.describe.apply(recipe);
			if (desc != null && !desc.isEmpty()) {
				boolean ok = Tester.isActive(player) || globalRule.check.test(player, recipe);
				lines.add((ok ? "&a✔ " : "&c✘ ") + desc);
			}
		}
		for (Recipe.Gate gate : recipe.gates()) {
			lines.add((open(player, gate) ? "&a✔ " : "&c✘ ") + describe(gate));
		}
		return lines;
	}

	/** True when the recipe has any declared gate or Research Tree requirement. */
	public static boolean hasRequirements(Recipe recipe) {
		if (!recipe.gates().isEmpty()) {
			return true;
		}
		return globalRule != null && globalRule.describe.apply(recipe) != null;
	}

	/** First unmet requirement description for this recipe, or null if unlocked. */
	public static @Nullable String firstFailure(ServerPlayer player, Recipe recipe) {
		if (Tester.isActive(player)) {
			return null;
		}
		if (globalRule != null && !globalRule.check.test(player, recipe)) {
			String desc = globalRule.describe.apply(recipe);
			if (desc != null) {
				return desc;
			}
		}
		for (Recipe.Gate gate : recipe.gates()) {
			if (!open(player, gate)) {
				return describe(gate);
			}
		}
		return null;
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

	/** Clears the providers and global rule; for tests. */
	static void reset() {
		PROVIDERS.clear();
		globalRule = null;
		researchOpener = null;
	}
}
