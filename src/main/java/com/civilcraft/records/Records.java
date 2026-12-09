package com.civilcraft.records;

import com.civilcraft.assistant.Assistant;
import com.civilcraft.CivilCraft;
import com.civilcraft.core.Tasks;
import com.civilcraft.core.gui.Icon;
import com.civilcraft.core.gui.MainMenu;
import com.civilcraft.core.player.Profiles;
import com.civilcraft.core.text.Txt;
import com.civilcraft.gather.Fishing;
import com.civilcraft.gather.Gathering;
import com.civilcraft.items.ability.gather.FarmAbilities;
import com.civilcraft.mobs.Danger;
import com.civilcraft.stats.damage.DamageEvents;
import com.civilcraft.world.station.Station;
import com.civilcraft.world.station.Stations;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.Collections;
import java.util.Locale;
import java.util.Set;
import java.util.concurrent.ThreadLocalRandom;
import net.fabricmc.fabric.api.entity.event.v1.ServerPlayerEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.minecraft.core.Holder;
import net.minecraft.network.protocol.game.ClientboundSoundPacket;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.item.Items;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/**
 * The company paperwork players find. Other features call the source methods below with the player; every
 * method decides by itself whether a page turns up and never gives the same page twice.
 */
public final class Records {
	private static final double SLAYER_CHANCE = 0.35;
	private static final double WORLD_BOSS_CHANCE = 0.5;
	private static final double RIFT_DEEP_CHANCE = 0.5;
	private static final double CRISIS_CHANCE = 0.5;
	private static final double DEATH_CHANCE = 0.01;
	private static final double CORPSE_CHANCE = 0.2;
	private static final int SKILL_ODDS = 300;
	private static final int DEEP_RIFT_TIER = 3;
	private static final int OUTER_RING = 4;
	private static final double MONUMENT_RANGE = 16;
	private static final int SCAN_TICKS = 40;
	private static final String MONUMENT = "capitol_monument";

	private static Catalog catalog = Catalog.EMPTY;

	private Records() {
	}

	public static void init() {
		catalog = load();
		MainMenu.add(40, Icon.of(Items.WRITABLE_BOOK).name("&8Records").lore("&7Paperwork recovered on site"), RecordsMenu::open);
		RecordsCommand.init();
		ServerPlayerEvents.JOIN.register(player -> Tasks.later(100, () -> {
			if (!player.hasDisconnected()) {
				join(player);
			}
		}));
		DamageEvents.PLAYER_KILLED.register((victim, killer, cause) -> death(victim));
		Gathering.HARVEST.register(harvest -> skill(harvest.player(), harvest.kind().name().toLowerCase(Locale.ROOT)));
		Fishing.CATCH.register(fish -> skill(fish.player(), "fishing"));
		ServerLifecycleEvents.SERVER_STARTED.register(server -> Tasks.every(SCAN_TICKS, Records::scan));
	}

	public static Catalog catalog() {
		return catalog;
	}

	/** The ids of the pages this player holds. Read only. */
	public static Set<String> found(ServerPlayer player) {
		return Collections.unmodifiableSet(data(player).found);
	}

	static RecordData data(ServerPlayer player) {
		return Profiles.of(player).get(RecordData.KEY);
	}

	private static Catalog load() {
		try (InputStream in = Records.class.getResourceAsStream("/civilcraft/records.txt")) {
			if (in == null) {
				throw new IllegalStateException("civilcraft/records.txt is missing");
			}
			Catalog loaded = Catalog.parse(new String(in.readAllBytes(), StandardCharsets.UTF_8));
			for (String source : loaded.sources()) {
				if (!knownSource(source)) {
					CivilCraft.LOGGER.warn("records.txt: no finder for source '{}'", source);
				}
			}
			CivilCraft.LOGGER.info("Loaded {} records", loaded.all().size());
			return loaded;
		} catch (IOException e) {
			throw new IllegalStateException("Cannot read civilcraft/records.txt", e);
		}
	}

	static boolean knownSource(String source) {
		return Set.of("join", "rift_close", "rift_deep", "nemesis_kill", "bazaar_trade", "stock_trade", "bank_deposit", "underground_bid", "vote",
			"pet_found", "relic_equipped", "hpebm_fired", "crisis_end", "death_rare", "monument_night", "far_return", "tunnel_end", "corpse").contains(source)
			|| source.matches("ring:[1-4]|slayer:[a-z]+|worldboss:[a-z_]+|skill:(mining|farming|foraging|fishing)|death:[0-9]+|tunnel_depth:[1-4]");
	}

	public static void join(ServerPlayer player) {
		first(player, "join");
	}

	/** The danger ring (1 to 4) the player stands in. */
	public static void ring(ServerPlayer player, int ring) {
		first(player, "ring:" + ring);
	}

	/** The family id is the lower case name, "zombie". Call for the player a slayer boss was beaten for. */
	public static void slayer(ServerPlayer player, String family) {
		roll(player, "slayer:" + family, SLAYER_CHANCE);
	}

	public static void worldBoss(ServerPlayer player, String bossId) {
		roll(player, "worldboss:" + bossId, WORLD_BOSS_CHANCE);
	}

	/** For each player who helped close a rift. */
	public static void riftClosed(ServerPlayer player, int tier) {
		first(player, "rift_close");
		if (tier >= DEEP_RIFT_TIER) {
			roll(player, "rift_deep", RIFT_DEEP_CHANCE);
		}
	}

	public static void nemesisKill(ServerPlayer player) {
		roll(player, "nemesis_kill", 1);
	}

	/** One harvest or catch of mining, farming, foraging or fishing. */
	public static void skill(ServerPlayer player, String skill) {
		if (ThreadLocalRandom.current().nextInt(SKILL_ODDS) == 0) {
			roll(player, "skill:" + skill, 1);
		}
	}

	public static void bazaarTrade(ServerPlayer player) {
		first(player, "bazaar_trade");
	}

	public static void stockTrade(ServerPlayer player) {
		first(player, "stock_trade");
	}

	public static void bankDeposit(ServerPlayer player) {
		first(player, "bank_deposit");
	}

	public static void undergroundBid(ServerPlayer player) {
		first(player, "underground_bid");
	}

	public static void vote(ServerPlayer player) {
		first(player, "vote");
	}

	/** Salvaging a fallen contractor. */
	public static void corpse(ServerPlayer player) {
		roll(player, "corpse", CORPSE_CHANCE);
	}

	public static void petFound(ServerPlayer player) {
		first(player, "pet_found");
	}

	public static void relicEquipped(ServerPlayer player) {
		first(player, "relic_equipped");
	}

	public static void hpebmFired(ServerPlayer player) {
		first(player, "hpebm_fired");
	}

	/** Everyone online gets a chance when a crisis ends. */
	public static void crisisEnd() {
		for (ServerPlayer player : Tasks.server().getPlayerList().getPlayers()) {
			roll(player, "crisis_end", CRISIS_CHANCE);
		}
	}

	/** The n-th death has its own page; any death can also turn up a rare one. */
	public static void death(ServerPlayer player) {
		RecordData data = data(player);
		data.deaths++;
		Profiles.of(player).markDirty();
		roll(player, "death:" + data.deaths, 1);
		roll(player, "death_rare", DEATH_CHANCE);
	}

	/** The first time a contractor arrives in the copy at this depth (1 to 4). */
	public static void tunnelDepth(ServerPlayer player, int depth) {
		first(player, "tunnel_depth:" + depth);
	}

	/** The first time a contractor continues from the deepest copy. */
	public static void tunnelEnd(ServerPlayer player) {
		first(player, "tunnel_end");
	}

	/** Using the Capitol Monument station. */
	public static void monumentUsed(ServerPlayer player) {
		if (FarmAbilities.isNight(player.level().getOverworldClockTime())) {
			roll(player, "monument_night", 1);
		}
	}

	/** Gives this page if the player lacks it. Returns false when they already hold it. */
	public static boolean give(ServerPlayer player, Doc doc) {
		if (!data(player).found.add(doc.id())) {
			return false;
		}
		Profiles.of(player).markDirty();
		Assistant.say(player, "Ooh, paperwork. \"" + doc.title() + "\". I've put it in /records for you.");
		player.connection.send(new ClientboundSoundPacket(Holder.direct(SoundEvents.UI_TOAST_IN), SoundSource.PLAYERS,
			player.getX(), player.getY(), player.getZ(), 0.4F, 1.2F, player.getRandom().nextLong()));
		return true;
	}

	/** A source that pays out once per player, such as the first trade. */
	private static void first(ServerPlayer player, String source) {
		if (!data(player).fired.contains(source) && roll(player, source, 1)) {
			data(player).fired.add(source);
			Profiles.of(player).markDirty();
		}
	}

	private static boolean roll(ServerPlayer player, String source, double chance) {
		ThreadLocalRandom random = ThreadLocalRandom.current();
		if (chance < 1 && random.nextDouble() >= chance) {
			return false;
		}
		Doc doc = catalog.pick(source, data(player).found, random);
		return doc != null && give(player, doc);
	}

	/** Twice a minute for each player: the ring they stand in, and the walk back from the frontier. */
	private static void scan() {
		for (ServerPlayer player : Tasks.server().getPlayerList().getPlayers()) {
			if (!(player.level() instanceof ServerLevel level)) {
				continue;
			}
			int ring = Danger.ring(Danger.distance(level, player.blockPosition())).index();
			if (ring > 0) {
				ring(player, ring);
			}
			RecordData data = data(player);
			if (ring == OUTER_RING && !data.farTrip) {
				data.farTrip = true;
				Profiles.of(player).markDirty();
			} else if (data.farTrip && nearMonument(player)) {
				data.farTrip = false;
				Profiles.of(player).markDirty();
				roll(player, "far_return", 1);
			}
		}
	}

	private static boolean nearMonument(ServerPlayer player) {
		Station monument = findMonument(player);
		return monument != null && player.position().distanceToSqr(Vec3.atCenterOf(monument.pos)) <= MONUMENT_RANGE * MONUMENT_RANGE;
	}

	private static @Nullable Station findMonument(ServerPlayer player) {
		for (Station station : Stations.all()) {
			if (station.type.equals(MONUMENT) && station.dimension == player.level().dimension()) {
				return station;
			}
		}
		return null;
	}
}
