package com.civilcraft.world.boss;

import com.civilcraft.core.text.Sys;
import com.civilcraft.items.ability.sun.Sun;
import com.civilcraft.items.ability.survey.Survey;
import com.civilcraft.items.ability.tide.Tide;
import com.civilcraft.mobs.Danger;
import com.civilcraft.politics.PartyPerk;
import com.civilcraft.politics.Parties;
import com.civilcraft.stats.damage.Strike;
import com.civilcraft.world.structure.Arenas;
import java.util.List;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/** The world bosses, in the order they take turns. */
public final class WorldBosses {
	@FunctionalInterface
	public interface Factory {
		WorldBossFight create(ServerLevel level, Vec3 centre, int participants);
	}

	/** {@code high} bosses look for hills and mountains; {@code band} is the distance from world spawn they appear at. */
	public record Def(String id, String name, int colour, EventSites.Band band, boolean high, Factory factory) {
	}

	public static final List<Def> ALL = List.of(
		new Def("stone_colossus", "The Stone Colossus", 0x8C8478, EventSites.Band.RING_II, false, StoneColossus::new),
		new Def("gale_tyrant", "The Gale Tyrant", 0xCFF3FF, EventSites.Band.RING_II_III, true, GaleTyrant::new),
		new Def("ashen_wyrm", "The Ashen Wyrm", 0xFF5A1F, EventSites.Band.RING_III, false, AshenWyrm::new),
		new Def("benchmark", "The Benchmark", 0xE0A526, EventSites.Band.RING_II, false, Benchmark::new),
		new Def("highwater", "Highwater", 0x3A8DDE, EventSites.Band.RING_II_III, false, Highwater::new),
		new Def("second_sun", "The Second Sun", 0xF5D142, EventSites.Band.RING_III, false, SecondSun::new));

	private WorldBosses() {
	}

	public static void init() {
		WorldBossFight.hook();
		Arenas.init();
		BossHub.init();
		Calls.register(Survey.BENCH_STONE_CALL, WorldBosses::callBenchmark);
		Highwater.hook();
		Calls.register(Tide.BELL_CALL, WorldBosses::callHighwater);
		Calls.register(Sun.NOON_GLASS_CALL, WorldBosses::callSecondSun);
	}

	/**
	 * The Bench Stone: the Benchmark rises where the player stands, if that is the overworld in Ring II or beyond and its ground
	 * can be had. Anyone within 64 blocks counts as a fighter.
	 */
	private static boolean callBenchmark(ServerPlayer player) {
		ServerLevel level = player.level();
		if (level.dimension() != Level.OVERWORLD || Danger.ring(Danger.distance(level, player.blockPosition())).index() < 2) {
			Sys.say(player, "The stone will not sit here. Try Ring II or beyond.");
			return false;
		}
		Vec3 spot = new Vec3(player.getX(), player.getY(), player.getZ());
		String why = new Benchmark(level, spot, Math.max(1, WorldEvents.playersNear(level, spot))).launch();
		if (why != null) {
			Sys.say(player, why);
			return false;
		}
		return true;
	}

	/**
	 * The Tide Bell: Highwater rises where the player stands, if that is the overworld in Ring II or beyond and the Dry Harbour
	 * fits. Anyone within 64 blocks counts as a fighter.
	 */
	private static boolean callHighwater(ServerPlayer player) {
		ServerLevel level = player.level();
		if (level.dimension() != Level.OVERWORLD || Danger.ring(Danger.distance(level, player.blockPosition())).index() < 2) {
			Sys.say(player, "The bell will not carry here. Try Ring II or beyond.");
			return false;
		}
		Vec3 spot = new Vec3(player.getX(), player.getY(), player.getZ());
		String why = new Highwater(level, spot, Math.max(1, WorldEvents.playersNear(level, spot))).launch();
		if (why != null) {
			Sys.say(player, why);
			return false;
		}
		return true;
	}

	/**
	 * The Noon Glass: the Second Sun rises over the player, if that is the overworld in Ring III or beyond and the Sundial Court
	 * fits. Anyone within 64 blocks counts as a fighter.
	 */
	private static boolean callSecondSun(ServerPlayer player) {
		ServerLevel level = player.level();
		if (level.dimension() != Level.OVERWORLD || Danger.ring(Danger.distance(level, player.blockPosition())).index() < 3) {
			Sys.say(player, "The glass shows nothing here. Try Ring III or beyond.");
			return false;
		}
		Vec3 spot = new Vec3(player.getX(), player.getY(), player.getZ());
		String why = new SecondSun(level, spot, Math.max(1, WorldEvents.playersNear(level, spot))).launch();
		if (why != null) {
			Sys.say(player, why);
			return false;
		}
		return true;
	}

	public static @Nullable Def byId(String id) {
		return ALL.stream().filter(def -> def.id().equals(id)).findFirst().orElse(null);
	}

	/** The boss of slot {@code ordinal}: each one comes round every {@code ALL.size()} slots. */
	public static Def rotation(long ordinal) {
		return ALL.get((int) Math.floorMod(ordinal, (long) ALL.size()));
	}

	/** Wardens' Lodge members hit bosses harder. */
	public static void lodge(Strike strike) {
		ServerPlayer player = strike.player();
		if (player != null) {
			strike.addPercent(Parties.percent(player.getUUID(), PartyPerk.WARDENS_LODGE));
		}
	}
}
