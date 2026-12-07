package com.civilcraft.items.relic;

import com.civilcraft.core.Tasks;
import com.civilcraft.core.player.Profiles;
import com.civilcraft.economy.DeathPenalty;
import com.civilcraft.items.CustomItem;
import com.civilcraft.items.CustomItems;
import com.civilcraft.items.ItemKind;
import com.civilcraft.items.Look;
import com.civilcraft.items.Rarity;
import com.civilcraft.items.Recipe;
import com.civilcraft.items.Source;
import com.civilcraft.items.content.Costs;
import com.civilcraft.skills.Skill;
import com.civilcraft.slayer.SlayerFamily;
import com.civilcraft.slayer.Slayers;
import com.civilcraft.stats.PlayerStats;
import com.civilcraft.stats.Stat;
import com.civilcraft.stats.StatMap;
import java.util.Collection;
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.Set;
import java.util.function.Function;
import java.util.function.Predicate;
import java.util.function.Supplier;
import java.util.function.ToIntFunction;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/**
 * The relic items and what a bag of them does. A bag counts each relic id once; stats come through a stat source, the triggered
 * effects are in {@link RelicEffects}. Systems that do not exist yet plug into the small setters below.
 */
public final class Relics {
	/** The season in play: the stat its favoured fortune adds to and the skill whose XP it boosts. */
	public record Season(Stat favouredFortune, Skill activity) {
	}

	private static final Set<String> UNDERGROUND = new HashSet<>();

	private static ToIntFunction<ServerPlayer> collectionTiers = player -> Integer.MAX_VALUE;
	private static Supplier<@Nullable Season> season = () -> null;
	private static Function<ServerPlayer, @Nullable Vec3> incursionLocator = player -> null;
	private static Predicate<LivingEntity> nemesis = mob -> false;

	private Relics() {
	}

	/** Declares the 30 relic items; called from the item content list. */
	public static void register() {
		for (Relic relic : RelicTable.all()) {
			Look look = Look.of(relic.look());
			if (relic.tint() >= 0) {
				look = look.tint(relic.tint());
			}
			if (relic.rarity().ordinal() >= Rarity.EPIC.ordinal()) {
				look = look.glint();
			}
			CustomItem item = CustomItem.of(relic.id(), relic.name(), ItemKind.RELIC, relic.rarity())
				.look(look)
				.stats(relic.stats())
				.stack(1)
				.source(relic.cost().length == 0 ? Source.EVENT : Source.CRAFTED);
			if (!relic.effect().isEmpty()) {
				item.lore("&7" + relic.effect());
			}
			item.register();
			if (relic.cost().length > 0) {
				Recipe recipe = Costs.of(Recipe.shapeless(relic.id(), 1), relic.cost());
				if (relic.station() != null) {
					recipe.station(relic.station());
				}
				recipe.gate(relic.gateType(), relic.gateArg()).register();
			}
		}
	}

	public static void init() {
		PlayerStats.addSource((player, out) -> {
			out.addAll(stats(Profiles.of(player).get(RelicBag.KEY).relics));
			if (UNDERGROUND.contains(player.getStringUUID())) {
				out.add(Stat.MINING_FORTUNE, 10);
			}
			Season current = season.get();
			if (current != null && has(player, "almanac_of_seasons")) {
				out.add(current.favouredFortune(), 15);
			}
		});
		DeathPenalty.addReduction(player -> has(player, "coin_clip") ? 5 : 0);
		RelicEffects.init();
		RelicBag.init();
		ServerLifecycleEvents.SERVER_STARTED.register(server -> Tasks.every(20, Relics::depthCheck));
		ServerLifecycleEvents.SERVER_STOPPED.register(server -> UNDERGROUND.clear());
	}

	/** The Miner's Lantern's fortune counts only below Y 0, so the cached stats are refreshed when a carrier crosses it. */
	private static void depthCheck() {
		for (ServerPlayer player : Tasks.server().getPlayerList().getPlayers()) {
			boolean below = player.getY() < 0 && has(player, "miners_lantern");
			if (below ? UNDERGROUND.add(player.getStringUUID()) : UNDERGROUND.remove(player.getStringUUID())) {
				PlayerStats.invalidate(player);
			}
		}
	}

	/** The relic ids in the player's bag, each once. */
	public static Set<String> worn(ServerPlayer player) {
		return unique(Profiles.of(player).get(RelicBag.KEY).relics);
	}

	/** Duplicates of one relic count once, so a bag can hold a spare without doubling it. */
	public static Set<String> unique(Collection<String> ids) {
		return new LinkedHashSet<>(ids);
	}

	/** The always-on stats of a bag's contents, each relic id counted once. */
	public static StatMap stats(Collection<String> ids) {
		StatMap total = new StatMap();
		for (String id : unique(ids)) {
			CustomItem item = CustomItems.find(id);
			if (item != null) {
				total.addAll(item.stats());
			}
		}
		return total;
	}

	public static boolean has(ServerPlayer player, String id) {
		return Profiles.of(player).get(RelicBag.KEY).relics.contains(id);
	}

	/** Extra percent of incursion close rewards (Rift Lodestar); the incursion system multiplies its payout by this. */
	public static double incursionRewardPercent(ServerPlayer player) {
		return has(player, "rift_lodestar") ? 10 : 0;
	}

	/** Extra percent of Great Hunt points (Hunter's Band); the hunt system adds this when it scores a kill. */
	public static double greatHuntPercent(ServerPlayer player) {
		return has(player, "hunters_band") ? 5 : 0;
	}

	/** Extra percent of XP in the current season's activity (Almanac of Seasons); skill XP callers add this. */
	public static double seasonXpPercent(ServerPlayer player, Skill skill) {
		Season current = season.get();
		return current != null && current.activity() == skill && has(player, "almanac_of_seasons") ? 5 : 0;
	}

	/** Whether the Miner's Lantern should be floating beside this player: carried, and below Y 0. */
	public static boolean lanternShown(ServerPlayer player) {
		return UNDERGROUND.contains(player.getStringUUID());
	}

	/** The sum of collection tiers across all collections; the collection system installs its own count. */
	public static void setCollectionTiers(ToIntFunction<ServerPlayer> source) {
		collectionTiers = source;
	}

	/** The current season, or null when none is running; the season system installs it. */
	public static void setSeason(Supplier<@Nullable Season> source) {
		season = source;
	}

	/** Where the nearest active incursion is for a player, or null; the incursion system installs it. */
	public static void setIncursionLocator(Function<ServerPlayer, @Nullable Vec3> source) {
		incursionLocator = source;
	}

	/** Whether a mob is a Nemesis; the Nemesis system installs it. */
	public static void setNemesisCheck(Predicate<LivingEntity> check) {
		nemesis = check;
	}

	static int collectionTiers(ServerPlayer player) {
		return collectionTiers.applyAsInt(player);
	}

	static @Nullable Vec3 incursion(ServerPlayer player) {
		return incursionLocator.apply(player);
	}

	public static boolean isNemesis(LivingEntity mob) {
		return nemesis.test(mob);
	}

	static int bestSlayerLevel(ServerPlayer player) {
		int best = 0;
		for (SlayerFamily family : Slayers.families()) {
			best = Math.max(best, Slayers.level(player, family.mobs()));
		}
		return best;
	}
}
