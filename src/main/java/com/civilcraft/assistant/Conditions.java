package com.civilcraft.assistant;

import com.civilcraft.assistant.StageSheet.Parts;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * What the world around her player does to her: wet, under water, burning, sooty, frozen, hot, in the wind, floating, caught by a
 * blast or a lightning strike, sick or in the dark. A reading of the player goes in about once a second, and what comes out is how
 * strongly each of these holds. Some build and fade over time: she gets wet over a few seconds and dries over about a minute, and
 * soot stays on her for a while after a fire. Pure: it knows nothing of the game, so it can be tested.
 * <p>
 * Nothing here ever changes what she wears or shows more of her. Wet is drops and a darker tone, burnt is soot.
 */
final class Conditions {
	/** What one look at the player found. Speeds are in blocks a second. */
	record Reading(boolean inWater, boolean underwater, boolean rainedOn, boolean onFire, boolean inLava, boolean powderSnow, boolean snowyOpen,
		boolean nether, boolean hotNoon, boolean nearFlame, boolean gliding, double speed, boolean sprinting, boolean riding, boolean storm,
		boolean levitating, boolean slowFalling, boolean risingInWater, boolean poisoned, boolean withered, boolean dark) {
		/** Nothing at all: dry land, still air, nobody sick. */
		static final Reading NONE = new Reading(false, false, false, false, false, false, false, false, false, false, false, 0, false, false, false,
			false, false, false, false, false, false);
	}

	/**
	 * How she is now. {@code wet}, {@code soot}, {@code wind} and {@code blast} are from 0 to 1; {@code chill} is the seconds she has
	 * stood out in the snow, {@code shock} the seconds of a lightning start that are left and {@code drying} true while heat dries her.
	 */
	record Now(double wet, boolean underwater, boolean burning, double soot, boolean frozen, double chill, boolean hot, double wind,
		boolean floating, double blast, double shock, boolean sick, boolean withered, boolean dark, boolean drying) {
		static final Now NONE = new Now(0, false, false, 0, false, 0, false, 0, false, 0, 0, false, false, false, false);

		/** Soaked through: she shivers. */
		boolean soaked() {
			return wet >= SOAKED;
		}

		boolean shocked() {
			return shock > 0;
		}

		boolean sooty() {
			return soot >= SOOTY;
		}

		/** Hair and skirt drifting up as if under water. */
		double drift() {
			return underwater || floating ? 1 : 0;
		}
	}

	/** Seconds to get wet through in water and in the rain. */
	static final double WET_IN_WATER_SECONDS = 2;
	static final double WET_IN_RAIN_SECONDS = 5;
	/** Seconds to dry from soaked, and how many times faster by a fire, in the Nether or in a hot dry place under the sun. */
	static final double DRY_SECONDS = 60;
	static final double DRY_HOT = 4;
	/** Wet from this much on she is soaked, and below this she counts as dry. */
	static final double SOAKED = 0.7;
	static final double DAMP = 0.15;
	/** Seconds for soot to come on in a fire, to fade by itself, and how many times faster water washes it off. */
	static final double SOOT_ON_SECONDS = 2;
	static final double SOOT_SECONDS = 90;
	static final double SOOT_WASH = 6;
	/** Soot a blast leaves on her, and from how much she counts as sooty. */
	static final double BLAST_SOOT = 0.6;
	static final double SOOTY = 0.1;
	/** Seconds out in the snow before she is frozen, and how many times faster it wears off once she is out of it. */
	static final double CHILL_SECONDS = 120;
	static final double WARM_UP = 3;
	/** A blast throws her for this long, and a lightning strike startles her for this long. */
	static final double BLAST_SECONDS = 1.5;
	static final double SHOCK_SECONDS = 3;
	/** How strong the wind is for each thing that makes it. */
	static final double WIND_SPRINT = 0.35;
	static final double WIND_STORM = 0.6;
	static final double WIND_GLIDE = 0.55;
	/** A ride or a glide this fast, in blocks a second, is a full wind. */
	static final double WIND_FULL_SPEED = 30;
	static final double RIDE_FULL_SPEED = 10;
	/** A ride slower than this makes no wind. */
	static final double RIDE_LEAST_SPEED = 4;
	/** Air comes up under her once her player has fallen this far, and is at its strongest from this far. */
	static final double DRAUGHT_FROM = 10;
	static final double DRAUGHT_FULL = 28;
	/** Gliding with the head down this steeply, in degrees, is a dive, and from this steep it is a full draught. */
	static final double DIVE_FROM = 50;
	static final double DIVE_FULL = 80;

	/** Colours move in steps of this, so a small change does not send her again. */
	static final int STEP = 15;
	/** The tints, each at its strongest. */
	static final int WET_TINT = 0xC8D2EB;
	static final int FIRE_TINT = 0xFFD2A5;
	static final int FIRE_FLICKER = 0xFFBE87;
	static final int SOOT_TINT = 0x87827D;
	static final int FROST_TINT = 0xC3DCFF;
	static final int SICK_TINT = 0xC3EBAF;
	static final int WITHER_TINT = 0xAAAAAA;
	static final int DARK_TINT = 0x828291;
	static final int FLICKER_TICKS = 3;

	/** The effects that can be drawn over her, in the order they win when more than one would. */
	static final List<String> FORMS = List.of("fire", "sparks", "bubbles", "smoke", "frost", "steam", "wet", "wind");
	/** Each frame of an effect lasts this many ticks. */
	static final int FX_FRAME_TICKS = 3;
	/** The part of the effect set its pictures are in. */
	static final String FX = "fx";
	/** Wind from this strength on shows as streaks of air. */
	static final double WIND_SHOWN = 0.3;

	private Conditions() {
	}

	/** How she is {@code seconds} after she was {@code was}, given what the player is in now. */
	static Now step(Now was, Reading in, double seconds) {
		double t = Math.max(0, seconds);
		boolean burning = in.onFire() || in.inLava();
		boolean heat = in.nether() || in.hotNoon() || in.nearFlame() || burning;
		// Wet: it builds in the water and the rain and dries slowly, much faster in heat. Lava and fire dry her at once.
		double wet = was.wet();
		if (in.inLava()) {
			wet = 0;
		} else if (in.underwater()) {
			wet = 1;
		} else if (in.inWater()) {
			wet = Math.min(1, wet + t / WET_IN_WATER_SECONDS);
		} else if (in.rainedOn()) {
			wet = Math.min(1, wet + t / WET_IN_RAIN_SECONDS);
		} else {
			wet = Math.max(0, wet - t / DRY_SECONDS * (heat ? DRY_HOT : 1) * (burning ? 3 : 1));
		}
		boolean drying = heat && wet > 0 && !in.inWater() && !in.rainedOn();
		// Soot: on in a fire, off slowly by itself and quickly in water.
		double soot = was.soot();
		if (burning) {
			soot = Math.min(1, soot + t / SOOT_ON_SECONDS);
		} else {
			soot = Math.max(0, soot - t / SOOT_SECONDS * (in.inWater() || in.rainedOn() ? SOOT_WASH : 1));
		}
		// Frozen in powder snow at once, or after a long time out in a snowy place with nothing to warm her.
		double chill = was.chill();
		if (in.snowyOpen() && !heat) {
			chill = Math.min(CHILL_SECONDS, chill + t);
		} else {
			chill = Math.max(0, chill - t * WARM_UP);
		}
		boolean frozen = !burning && (in.powderSnow() || chill >= CHILL_SECONDS);
		boolean hot = in.nether() || in.hotNoon();
		double wind = in.underwater() ? 0 : wind(in);
		boolean floating = in.levitating() || in.slowFalling() || in.risingInWater();
		double blast = Math.max(0, was.blast() - t / BLAST_SECONDS);
		double shock = Math.max(0, was.shock() - t);
		return new Now(wet, in.underwater(), burning, soot, frozen, chill, hot, wind, floating, blast, shock, in.poisoned() || in.withered(),
			in.withered(), in.dark(), drying);
	}

	/** How strong the wind on her is: the strongest of a glide, a fast ride, a sprint and a storm out in the open. */
	static double wind(Reading in) {
		double wind = 0;
		if (in.gliding()) {
			wind = Math.max(wind, WIND_GLIDE + (1 - WIND_GLIDE) * Math.clamp(in.speed() / WIND_FULL_SPEED, 0, 1));
		}
		if (in.riding() && in.speed() >= RIDE_LEAST_SPEED) {
			wind = Math.max(wind, Math.clamp(in.speed() / RIDE_FULL_SPEED, 0, 0.8));
		}
		if (in.sprinting()) {
			wind = Math.max(wind, WIND_SPRINT);
		}
		if (in.storm()) {
			wind = Math.max(wind, WIND_STORM);
		}
		return wind;
	}

	/** A blast close to her: it throws her hair and skirt for a moment and leaves soot. {@code strength} is from 0 to 1. */
	static Now blasted(Now was, double strength) {
		double s = Math.clamp(strength, 0, 1);
		return new Now(was.wet(), was.underwater(), was.burning(), Math.max(was.soot(), BLAST_SOOT * s), was.frozen(), was.chill(), was.hot(),
			was.wind(), was.floating(), Math.max(was.blast(), s), was.shock(), was.sick(), was.withered(), was.dark(), was.drying());
	}

	/** A lightning strike close by: a start, and sparks round her for a moment. */
	static Now struck(Now was) {
		return new Now(was.wet(), was.underwater(), was.burning(), was.soot(), was.frozen(), was.chill(), was.hot(), was.wind(), was.floating(),
			was.blast(), SHOCK_SECONDS, was.sick(), was.withered(), was.dark(), was.drying());
	}

	/** How hard a blast this far off with this radius catches her: all of it at the centre, nothing from twice its radius away. */
	static double blastStrength(double distance, double radius) {
		double reach = Math.max(1, 2 * radius);
		return Math.clamp(1 - distance / reach, 0, 1);
	}

	/**
	 * How strongly air comes up under her: after her player has fallen far (nothing before {@code DRAUGHT_FROM} blocks, all of it
	 * from {@code DRAUGHT_FULL}), or in a steep dive on wings. {@code pitch} is how far down they look, in degrees.
	 */
	static double draught(double fallen, boolean gliding, double pitch) {
		double fall = Math.clamp((fallen - DRAUGHT_FROM) / (DRAUGHT_FULL - DRAUGHT_FROM), 0.0, 1.0);
		double dive = gliding ? Math.clamp((pitch - DIVE_FROM) / (DIVE_FULL - DIVE_FROM), 0.0, 1.0) : 0;
		return Math.max(fall, dive);
	}

	/** The colour every part of her upper body is tinted with on top of the light, this tick. White when nothing holds. */
	static int tint(Now now, long tick) {
		int out = Puppet.WHITE;
		if (now.wet() > 0) {
			out = Puppet.times(out, toward(WET_TINT, now.wet()));
		}
		if (now.burning()) {
			out = Puppet.times(out, Math.floorMod(tick / FLICKER_TICKS, 2L) == 0 ? FIRE_TINT : FIRE_FLICKER);
		}
		if (now.frozen()) {
			out = Puppet.times(out, FROST_TINT);
		}
		if (now.sick()) {
			out = Puppet.times(out, now.withered() ? WITHER_TINT : SICK_TINT);
		}
		if (now.dark()) {
			out = Puppet.times(out, DARK_TINT);
		}
		return step(out);
	}

	/** The same for her lower half, where soot settles. */
	static int lowerTint(Now now, long tick) {
		return step(Puppet.times(tint(now, tick), toward(SOOT_TINT, now.soot())));
	}

	/** The colour {@code share} of the way from white to this one. */
	static int toward(int rgb, double share) {
		double s = Math.clamp(share, 0, 1);
		int r = (int) Math.round(255 - (255 - (rgb >> 16 & 0xFF)) * s);
		int g = (int) Math.round(255 - (255 - (rgb >> 8 & 0xFF)) * s);
		int b = (int) Math.round(255 - (255 - (rgb & 0xFF)) * s);
		return r << 16 | g << 8 | b;
	}

	/** The colour with each channel on a step of {@code STEP}. */
	static int step(int rgb) {
		return channel(rgb >> 16) << 16 | channel(rgb >> 8) << 8 | channel(rgb);
	}

	private static int channel(int value) {
		return Math.clamp(Math.round((value & 0xFF) / (float) STEP) * STEP, 0, 255);
	}

	/** The colour the light of the place and the tint make together. */
	static int lit(int light, int tint) {
		return Puppet.times(light, tint);
	}

	/** Every effect that would show on her now, the one that wins first. */
	static List<String> forms(Now now) {
		List<String> out = new ArrayList<>();
		if (now.burning()) {
			out.add("fire");
		}
		if (now.shocked()) {
			out.add("sparks");
		}
		if (now.underwater()) {
			out.add("bubbles");
		}
		if (now.blast() > 0) {
			out.add("smoke");
		}
		if (now.frozen()) {
			out.add("frost");
		}
		if (now.drying() && now.wet() >= DAMP || now.hot() && now.wet() < DAMP) {
			out.add("steam");
		}
		if (now.wet() >= DAMP) {
			out.add("wet");
		}
		if (now.sooty() && !out.contains("smoke")) {
			out.add("smoke");
		}
		if (now.wind() >= WIND_SHOWN) {
			out.add("wind");
		}
		out.sort((a, b) -> Integer.compare(FORMS.indexOf(a), FORMS.indexOf(b)));
		return out;
	}

	/** The effect drawn over her now: the first of the effects that hold that has been drawn, or null. */
	static String form(Now now, Parts fx) {
		for (String form : forms(now)) {
			if (frames(fx, form) > 0) {
				return form;
			}
		}
		return null;
	}

	/** How many frames of this effect were drawn: {@code form@1} and on, as far as they go without a gap. */
	static int frames(Parts fx, String form) {
		if (fx == null || form == null) {
			return 0;
		}
		Map<String, Integer> forms = fx.parts.get(FX);
		if (forms == null) {
			return 0;
		}
		int count = 0;
		while (forms.containsKey(form + "@" + (count + 1))) {
			count++;
		}
		return count;
	}

	/** The picture of this effect to show this tick, shown in order a few ticks each and looped, or null when none was drawn. */
	static String frame(Parts fx, String form, long tick) {
		int count = frames(fx, form);
		if (count == 0) {
			return null;
		}
		return form + "@" + (Math.floorMod(tick / FX_FRAME_TICKS, (long) count) + 1);
	}

	/** How she is, in a few words for the model, or nothing when nothing holds. */
	static String describe(Now now) {
		List<String> out = new ArrayList<>();
		if (now.burning()) {
			out.add("on fire");
		}
		if (now.underwater()) {
			out.add("under water");
		} else if (now.soaked()) {
			out.add("soaked");
		} else if (now.wet() >= DAMP) {
			out.add(now.drying() ? "drying off" : "damp");
		}
		if (!now.burning() && now.sooty()) {
			out.add("sooty");
		}
		if (now.frozen()) {
			out.add("frozen");
		}
		if (now.hot() && !now.burning()) {
			out.add("too hot");
		}
		if (now.wind() >= WIND_SHOWN) {
			out.add("blown about by the wind");
		}
		if (now.floating()) {
			out.add("floating");
		}
		if (now.blast() > 0) {
			out.add("shaken by a blast");
		}
		if (now.shocked()) {
			out.add("startled by lightning");
		}
		if (now.sick()) {
			out.add(now.withered() ? "withering" : "feeling sick");
		}
		if (now.dark()) {
			out.add("unable to see");
		}
		return out.isEmpty() ? "" : "you feel it with them: " + String.join(", ", out);
	}
}
