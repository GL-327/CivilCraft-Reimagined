package com.civilcraft.assistant;

import com.civilcraft.assistant.Conditions.Now;
import com.civilcraft.assistant.Conditions.Reading;
import com.civilcraft.core.Tasks;
import com.civilcraft.core.config.Config;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ThreadLocalRandom;
import net.fabricmc.fabric.api.entity.event.v1.ServerPlayerEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerEntityEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LightningBolt;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LightLayer;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.phys.Vec3;

/**
 * She feels what her player is in. About once a second each player is looked at, cheaply and only the player itself, and what
 * {@link Conditions} makes of it moves her hair and skirt, tints her, draws an effect over her, sets how she holds herself and
 * now and then has her say something. A blast and a lightning strike close by come in as they happen. Everything here is behind
 * {@code assistantElements}, and her lines about it behind {@code assistantElementLines} as well.
 */
public final class Elements {
	/** What she can have a word about. */
	enum Kind {
		BURNING, BLAST, SHOCKED, UNDERWATER, FROZEN, DRAUGHT, SICK, DARK, WET, HOT, FLOATING, WIND, SOOTY
	}

	/** How often each player is looked at. */
	static final int READ_TICKS = 20;
	/** At most one word about each kind in this long, and a quiet spell after any of them. */
	static final long GAP_TICKS = 10 * 60 * 20;
	static final long MOMENT_GAP_TICKS = 3 * 60 * 20;
	static final long QUIET_TICKS = 45 * 20;
	/** The chance at each look that she says something about a lasting thing once its pause is over. */
	static final double ODDS = 0.2;
	/** A fall this strong is worth a word once they land. */
	static final double FALL_REMARK = 0.5;
	/** Lightning this close startles her, in blocks. */
	static final double LIGHTNING_RANGE = 16;
	/** Faster than this between two looks is a teleport, not a ride. */
	static final double TELEPORT_SPEED = 80;
	/** Rising faster than this in water is a bubble column. */
	static final double BUBBLE_RISE = 4;
	/** The light of a flame this bright at their feet means a fire close by. */
	static final int FLAME_LIGHT = 15;
	/** Hotter than this, and dry, is a desert. */
	static final float HOT_BIOME = 1.5f;

	static final Map<Kind, List<String>> LINES = Map.ofEntries(
		Map.entry(Kind.BURNING, List.of(
			"{name}! You're on fire! Water, now!",
			"Hot, hot, hot! Put it out, {name}, please!",
			"We are burning, {name}. Roll, jump in something, anything!")),
		Map.entry(Kind.BLAST, List.of(
			"Ow. My ears. Are you in one piece, {name}?",
			"That was far too close. I've got soot in places I didn't know I had.",
			"Warn me next time something goes bang, {name}.")),
		Map.entry(Kind.SHOCKED, List.of(
			"That lightning nearly had us! My hair is standing on end.",
			"Eek! That was right next to us, {name}. Indoors. Now.",
			"I felt that one in my teeth. Let's not stand out here.")),
		Map.entry(Kind.UNDERWATER, List.of(
			"Mind your breath down here, {name}. I'm counting.",
			"Blub. I mean, keep an eye on your air, please.",
			"It's pretty down here. Don't stay too long, {name}.")),
		Map.entry(Kind.FROZEN, List.of(
			"I c-can't feel my fingers, {name}. Somewhere warm, please?",
			"So cold. Find us a fire before I turn into an icicle.",
			"Brr. If I freeze solid, it's your fault, {name}.")),
		Map.entry(Kind.DRAUGHT, List.of(
			"{name}! Warn me before you jump off something that high!",
			"My heart is still up there somewhere. Don't do that again.",
			"That was a long way down. You could at least scream for both of us.")),
		Map.entry(Kind.SICK, List.of(
			"You don't look well, {name}. Neither do I, now. Milk, maybe?",
			"Ugh. Everything is spinning. Is it you or is it me?",
			"Something is wrong with you, {name}. Please sit this out.")),
		Map.entry(Kind.DARK, List.of(
			"I can't see a thing, {name}. Hold still till it passes.",
			"Everything went dark. You're still there, aren't you?",
			"Don't move too fast, {name}. I can't see either.")),
		Map.entry(Kind.WET, List.of(
			"I'm soaked through, {name}. You owe me a towel.",
			"Look at my hair. Just look at it. Dripping.",
			"Wet again. I'll smell like a puddle all day, {name}.")),
		Map.entry(Kind.HOT, List.of(
			"It's so hot, {name}. I'm melting a little.",
			"Can we find some shade? I'm wilting.",
			"Phew. If I start to steam, that's on you.")),
		Map.entry(Kind.FLOATING, List.of(
			"Whoa. Which way is down, {name}?",
			"We're floating! This is either fun or terrible.",
			"My feet don't touch anything. I don't like it. Mostly.")),
		Map.entry(Kind.WIND, List.of(
			"The wind! My hair will be a mess for a week.",
			"Wheee! Faster, {name}. No, slower. No, faster!",
			"Hold on to something. I'm holding on to you.")),
		Map.entry(Kind.SOOTY, List.of(
			"I'm covered in soot, {name}. A bath, please. Soon.",
			"Look at me. Grey to the knees. Thanks for that.",
			"Soot everywhere. I hope you're pleased with yourself.")));

	/** How she holds herself for a moment: a movement, a face, her arms and a sign, or null for each to leave as it is. */
	record Act(Motion motion, String face, String arms, String sign, boolean urgent) {
	}

	private static final Map<UUID, Now> NOW = new HashMap<>();
	private static final Map<UUID, Vec3> WHERE = new HashMap<>();
	private static final Map<UUID, Boolean> IN_WATER = new HashMap<>();
	private static final Map<UUID, Double> PEAK = new HashMap<>();
	private static final Map<UUID, EnumMap<Kind, Long>> LAST = new HashMap<>();

	private Elements() {
	}

	static void init() {
		ServerLifecycleEvents.SERVER_STARTED.register(server -> Tasks.every(READ_TICKS, Elements::read));
		// A lightning bolt comes into the world as an entity: that is the moment it strikes.
		ServerEntityEvents.ENTITY_LOAD.register((entity, level) -> {
			if (entity instanceof LightningBolt bolt && !bolt.isRemoved()) {
				lightning(level, bolt.position());
			}
		});
		ServerPlayerEvents.LEAVE.register(player -> {
			UUID who = player.getUUID();
			NOW.remove(who);
			WHERE.remove(who);
			IN_WATER.remove(who);
			PEAK.remove(who);
		});
		// The pauses are kept until the server stops, so a relog does not bring a line straight back.
		ServerLifecycleEvents.SERVER_STOPPED.register(server -> {
			NOW.clear();
			WHERE.clear();
			IN_WATER.clear();
			PEAK.clear();
			LAST.clear();
		});
	}

	static boolean enabled() {
		return Config.get().assistantElements;
	}

	/** How she is beside this player now, or nothing at all with the feature switched off. */
	static Now now(ServerPlayer player) {
		return enabled() ? NOW.getOrDefault(player.getUUID(), Now.NONE) : Now.NONE;
	}

	/** How she is, in words for the model, or nothing. */
	static String describe(ServerPlayer player) {
		return Conditions.describe(now(player));
	}

	/**
	 * How strongly air comes up under her this tick: a heavy fall or a steep dive on wings. Read on the player alone, every tick,
	 * by her stage. A heavy fall is remembered for a word once they land.
	 */
	static double draught(ServerPlayer player) {
		double draught = Conditions.draught(player.fallDistance, player.isFallFlying(), player.getXRot());
		if (draught > 0 && enabled()) {
			PEAK.merge(player.getUUID(), draught, Math::max);
		}
		return draught;
	}

	/** An explosion went off: everyone near enough to it is caught by it. Called from the explosion itself. */
	public static void blast(ServerLevel level, Vec3 centre, float radius) {
		if (!enabled()) {
			return;
		}
		for (ServerPlayer player : level.players()) {
			double strength = Conditions.blastStrength(player.position().distanceTo(centre), radius);
			if (strength <= 0 || player.isSpectator()) {
				continue;
			}
			Now was = NOW.getOrDefault(player.getUUID(), Now.NONE);
			Now now = Conditions.blasted(was, strength);
			NOW.put(player.getUUID(), now);
			// Her hair and her skirt are thrown away from it.
			boolean right = player.getX() >= centre.x;
			Stage.blast(player, strength, right ? 1 : -1);
			react(player, was, now, Tasks.tick());
			remarkNow(player, Kind.BLAST);
		}
	}

	private static void lightning(ServerLevel level, Vec3 at) {
		if (!enabled()) {
			return;
		}
		for (ServerPlayer player : level.players()) {
			if (player.isSpectator() || player.position().distanceTo(at) > LIGHTNING_RANGE) {
				continue;
			}
			Now was = NOW.getOrDefault(player.getUUID(), Now.NONE);
			Now now = Conditions.struck(was);
			NOW.put(player.getUUID(), now);
			react(player, was, now, Tasks.tick());
			remarkNow(player, Kind.SHOCKED);
		}
	}

	private static void read() {
		if (!enabled()) {
			return;
		}
		long now = Tasks.tick();
		double seconds = READ_TICKS / 20.0;
		for (ServerPlayer player : Tasks.server().getPlayerList().getPlayers()) {
			UUID who = player.getUUID();
			if (player.isSpectator() || !player.isAlive()) {
				NOW.remove(who);
				WHERE.remove(who);
				continue;
			}
			Vec3 here = player.position();
			Vec3 before = WHERE.put(who, here);
			double speed = 0;
			double rise = 0;
			if (before != null) {
				speed = here.distanceTo(before) / seconds;
				rise = (here.y - before.y) / seconds;
				if (speed > TELEPORT_SPEED) {
					speed = 0;
					rise = 0;
				}
			}
			Now was = NOW.getOrDefault(who, Now.NONE);
			Now next = Conditions.step(was, reading(player, speed, rise), seconds);
			NOW.put(who, next);
			boolean wasIn = IN_WATER.getOrDefault(who, false);
			boolean in = player.isInWater();
			IN_WATER.put(who, in);
			Act act = act(was, next, wasIn && !in, now);
			if (act != null) {
				Stage.react(player, act);
			}
			Double peak = player.onGround() || player.isInWater() ? PEAK.remove(who) : null;
			remark(player, was, next, peak != null && peak >= FALL_REMARK, now);
		}
	}

	/** One look at the player: their own state and effects, the biome and the light where they stand. */
	private static Reading reading(ServerPlayer player, double speed, double rise) {
		ServerLevel level = player.level();
		BlockPos feet = player.blockPosition();
		BlockPos eyes = BlockPos.containing(player.getEyePosition());
		boolean sky = level.dimensionType().hasSkyLight() && level.canSeeSky(eyes);
		Biome biome = level.getBiome(feet).value();
		long time = Math.floorMod(level.getOverworldClockTime(), 24_000L);
		boolean noon = time >= 4_000 && time <= 8_000;
		boolean hotNoon = sky && noon && !level.isRaining() && !biome.hasPrecipitation() && biome.getBaseTemperature() >= HOT_BIOME;
		boolean snowy = sky && biome.coldEnoughToSnow(feet, level.getSeaLevel());
		boolean nearFlame = level.getBrightness(LightLayer.BLOCK, feet) >= FLAME_LIGHT;
		boolean storm = sky && level.isThundering();
		boolean powder = player.isInPowderSnow && player.getTicksFrozen() > 0 || player.isFullyFrozen();
		return new Reading(player.isInWater(), player.isUnderWater(), Weather.rainedOn(player), player.isOnFire(), player.isInLava(), powder, snowy,
			level.dimension() == Level.NETHER, hotNoon, nearFlame, player.isFallFlying(), speed, player.isSprinting(), player.getVehicle() != null, storm,
			player.hasEffect(MobEffects.LEVITATION), player.hasEffect(MobEffects.SLOW_FALLING) && !player.onGround(),
			player.isInWater() && rise >= BUBBLE_RISE,
			player.hasEffect(MobEffects.POISON) || player.hasEffect(MobEffects.NAUSEA) || player.hasEffect(MobEffects.HUNGER),
			player.hasEffect(MobEffects.WITHER), player.hasEffect(MobEffects.BLINDNESS) || player.hasEffect(MobEffects.DARKNESS));
	}

	/**
	 * How she holds herself after a look: a start at a blast or a strike, panic while burning, a shake as she comes out of the
	 * water, a shiver every few seconds when frozen or soaked, and a droop now and then in the heat. Null for nothing new.
	 */
	static Act act(Now was, Now now, boolean outOfWater, long tick) {
		long second = Math.floorDiv(tick, 20L);
		if (now.blast() > was.blast() || now.shock() > was.shock()) {
			return new Act(Motion.JUMP, "surprised", "guard", "exclaim", true);
		}
		if (now.burning()) {
			return second % 2 == 0 ? new Act(Motion.TREMBLE, "surprised", "guard", "sweat", true) : null;
		}
		if (outOfWater && now.soaked()) {
			return new Act(Motion.SHAKE, "sad", "cold", null, false);
		}
		if ((now.frozen() || now.soaked() && !now.underwater()) && second % 4 == 0) {
			return new Act(Motion.TREMBLE, "worried", "cold", null, false);
		}
		if (now.hot() && second % 15 == 0) {
			return new Act(Motion.DROOP, "sad", "heat", "sweat", false);
		}
		return null;
	}

	private static void react(ServerPlayer player, Now was, Now now, long tick) {
		Act act = act(was, now, false, tick);
		if (act != null) {
			Stage.react(player, act);
		}
	}

	/** True while a kind of thing holds for her. */
	static boolean holds(Kind kind, Now now) {
		return switch (kind) {
			case BURNING -> now.burning();
			case BLAST -> now.blast() > 0;
			case SHOCKED -> now.shocked();
			case UNDERWATER -> now.underwater();
			case FROZEN -> now.frozen();
			case DRAUGHT -> false;
			case SICK -> now.sick();
			case DARK -> now.dark();
			case WET -> now.soaked() && !now.underwater();
			case HOT -> now.hot();
			case FLOATING -> now.floating();
			case WIND -> now.wind() >= 0.5;
			case SOOTY -> now.sooty() && !now.burning() && now.blast() <= 0;
		};
	}

	/** The pause after a word about this kind of thing. */
	static long gap(Kind kind) {
		return kind == Kind.BLAST || kind == Kind.SHOCKED || kind == Kind.DRAUGHT ? MOMENT_GAP_TICKS : GAP_TICKS;
	}

	/**
	 * What she should have a word about after a look, or null. {@code fell} is true when they just landed from a heavy fall. A
	 * fall and burning are said at once; anything else that holds only now and then, never inside the quiet after another word.
	 */
	static Kind remark(Now now, boolean fell, long tick, Map<Kind, Long> last, double roll) {
		for (Long at : last.values()) {
			if (!Worry.rested(tick, at, QUIET_TICKS)) {
				return null;
			}
		}
		if (fell && Worry.rested(tick, last.get(Kind.DRAUGHT), gap(Kind.DRAUGHT))) {
			return Kind.DRAUGHT;
		}
		for (Kind kind : Kind.values()) {
			if (kind == Kind.DRAUGHT || !holds(kind, now) || !Worry.rested(tick, last.get(kind), gap(kind))) {
				continue;
			}
			return kind == Kind.BURNING || roll < ODDS ? kind : null;
		}
		return null;
	}

	/** True when she may say something by herself to this player now. */
	private static boolean may(ServerPlayer player) {
		return Config.get().assistantElementLines && Tips.enabled(player) && !Power.asleep(player) && !Reboot.active(player) && !Assistant.silenced(player);
	}

	private static void remark(ServerPlayer player, Now was, Now now, boolean fell, long tick) {
		if (!may(player)) {
			return;
		}
		EnumMap<Kind, Long> last = LAST.computeIfAbsent(player.getUUID(), id -> new EnumMap<>(Kind.class));
		Kind kind = remark(now, fell, tick, last, ThreadLocalRandom.current().nextDouble());
		if (kind != null) {
			say(player, kind, last, tick);
		}
	}

	/** A word about something that just happened, a blast or a strike, unless its pause is not over. */
	private static void remarkNow(ServerPlayer player, Kind kind) {
		if (!may(player)) {
			return;
		}
		long tick = Tasks.tick();
		EnumMap<Kind, Long> last = LAST.computeIfAbsent(player.getUUID(), id -> new EnumMap<>(Kind.class));
		if (Worry.rested(tick, last.get(kind), gap(kind))) {
			say(player, kind, last, tick);
		}
	}

	private static void say(ServerPlayer player, Kind kind, Map<Kind, Long> last, long tick) {
		last.put(kind, tick);
		Assistant.say(player, line(player.getUUID(), kind, player.getPlainTextName()), direction(kind));
	}

	/** One of her lines about this, filled in, never the one this player heard last from it. */
	static String line(UUID player, Kind kind, String name) {
		return Lines.pick(player, LINES.get(kind), "name", name);
	}

	/** How she says it: in a fright for the sudden things, worried for the bad ones and teasing for the rest. */
	static Direction direction(Kind kind) {
		return switch (kind) {
			case BURNING, BLAST, SHOCKED, DRAUGHT -> Direction.of("surprised", "guard", null, "exclaim", Direction.Place.OUT);
			case FROZEN -> Direction.of("worried", "cold", null, "sweat", null);
			case SICK, DARK, UNDERWATER -> Direction.of("worried", "chest", null, "sweat", null);
			case HOT -> Direction.of("sad", "heat", null, "sweat", null);
			case WET -> Direction.of("sad", "rain", null, null, null);
			case SOOTY -> Direction.of("sad", "hips", null, null, null);
			case FLOATING, WIND -> Direction.of("laugh", "cheer", null, null, null);
		};
	}
}
