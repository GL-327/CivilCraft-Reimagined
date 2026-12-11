package com.civilcraft.assistant;

import com.civilcraft.assistant.Puppet.Frames;
import com.civilcraft.core.config.Config;
import java.util.SplittableRandom;
import java.util.random.RandomGenerator;

/**
 * What follows her when she moves. Her bust, her hair and her skirt are not fixed to her: each trails after her on a
 * {@link Spring}, is left behind when she starts, carries on when she stops and settles after a swing or two. So a hop sends
 * her bust down as she goes up, up as she comes down and down again as she lands, and her hair and skirt lift at the top of
 * it. Standing still she breathes, and the air stirs the ends of her hair. Nothing here is drawn: each spring only says which
 * of the frames {@code tools/mica.py} drew is the one to show.
 * <p>
 * Only air coming up from under her lifts her skirt all the way, and never for long: a moment after it lifts she holds it down
 * herself, and she lets go a second after the draught is over.
 * <p>
 * Everything is in pixels of her picture, two to a GUI pixel, with right and down as the positive directions.
 */
final class Follow {
	/** How much of the distance a part trails by is shown. All of it would be too much: she is soft, not loose. */
	static final double BUST_GIVE = 0.72;
	static final double HAIR_GIVE = 0.42;
	static final double HAIR_TOSS = 0.6;
	static final double SKIRT_GIVE = 0.45;
	static final double SKIRT_TOSS = 0.6;
	/** How far a full draught from below carries her skirt and her hair up, in the pixels their frames are picked by. */
	static final double SKIRT_DRAUGHT = 8.6;
	static final double HAIR_DRAUGHT = 2.4;
	/** A turn throws her skirt out a little as well as round. */
	static final double TURN_LIFT = 0.07;
	static final int BREATH_TICKS = 72;
	static final int BREEZE_TICKS = 137;
	/** How far a breath lifts her bust at its fullest, and how far the air carries the ends of her hair either way. */
	static final double BREATH = 0.9;
	static final double BREEZE = 0.75;
	/** Soaked, her hair and her skirt keep this share of their swing and their lift. */
	static final double WET_KEEP = 0.4;
	/** Under water or floating, how far up her hair and her skirt drift, how far they sway and how slowly. */
	static final double DRIFT_HAIR = 1.9;
	static final double DRIFT_SKIRT = 1.8;
	static final double DRIFT_SWAY = 1.2;
	static final int DRIFT_TICKS = 96;
	/** In a full wind, how far her hair and her skirt stream to one side, and the flutter on top of it. */
	static final double WIND_HAIR = 2.3;
	static final double WIND_SKIRT = 2.6;
	static final double FLUTTER = 0.55;
	static final int FLUTTER_TICKS = 6;

	private final Spring bust = new Spring(1.3, 0.30);
	private final Spring hairSide = new Spring(1.2, 0.22);
	private final Spring hairLift = new Spring(1.3, 0.30);
	private final Spring skirtSide = new Spring(1.6, 0.30);
	private final Spring skirtLift = new Spring(1.5, 0.35);
	/** Puffs of air, a turn and a blast: they lift her skirt no higher than a hop does. */
	private final Spring air = new Spring(1.1, 0.42);
	/** Air coming up from under her in a fall: the only thing that lifts her skirt past that. */
	private final Spring draught = new Spring(1.1, 0.42);
	/** She holds her skirt down this many ticks after it lifts, picked afresh each time; sooner once it is past the third lift. */
	static final int REACT_FROM = 6;
	static final int REACT_TO = 14;
	static final int REACT_HIGH = 3;
	/** She lets go once there has been no draught for this long. */
	static final int LET_GO_TICKS = 20;
	/** Her skirt is never past the third lift for longer than this in one draught. */
	static final int BARED_MOST = 20;
	/** How long she looks surprised once she holds her skirt, before she looks shy. */
	static final int SURPRISE_TICKS = 8;
	/** Held down, her skirt goes through these frames over and over: pressed, with a little flutter. */
	private static final String[] HELD = {"down", "down", "down", "down", "down", "downh", "downh", "rest", "downh", "down", "down", "downh"};

	private final RandomGenerator random;
	/** Ticks her skirt has been lifted, when she will catch it, whether she holds it, for how long and how long the air has been still. */
	private int liftedFor;
	private int reactAt;
	private boolean holding;
	private int heldFor;
	private int stillFor;
	/** What the world around her player does to her, from 0 to 1, and which way the wind comes from. */
	private double wet;
	private double drift;
	private double wind;
	private double windSide = 1;

	Follow() {
		this(new SplittableRandom());
	}

	/** With the dice that pick how soon she catches her skirt, so a test can fix them. */
	Follow(RandomGenerator random) {
		this.random = random;
	}

	/** True while she holds her skirt down. */
	boolean holding() {
		return holding;
	}

	/** How long she has held it, in ticks. */
	int heldFor() {
		return heldFor;
	}

	/**
	 * What the world does to her for now: {@code wet} makes her hair and skirt heavy, {@code drift} lets them float up and sway
	 * slowly, {@code wind} streams them to one side, right when {@code side} is positive. Each is from 0 to 1.
	 */
	void feel(double wet, double drift, double wind, double side) {
		this.wet = Math.clamp(wet, 0, 1);
		this.drift = Math.clamp(drift, 0, 1);
		this.wind = Math.clamp(wind, 0, 1);
		this.windSide = side < 0 ? -1 : 1;
	}

	/**
	 * One tick. {@code x} and {@code y} are where her upper body is, in GUI pixels right and down of her place, {@code head}
	 * her head's own nudge to the side and {@code legs} the frame her legs are in. Returns the frame of every part.
	 */
	Frames step(double x, double y, double head, long tick, String legs) {
		return step(x, y, head, tick, legs, 0);
	}

	/**
	 * The same with air coming up from under her: {@code draught} is nothing in still air and one in a wind that lifts her skirt
	 * all the way. It takes hold and lets go on a spring of its own, so her skirt rises, flutters at the top and falls back.
	 */
	Frames step(double x, double y, double head, long tick, String legs, double draught) {
		return step(x, y, head, tick, legs, draught, Config.get().assistantSkirtLift);
	}

	Frames step(double x, double y, double head, long tick, String legs, double draught, boolean allowLift) {
		double puffed = Math.max(0, air.pull(0));
		double drawn = Math.max(0, this.draught.pull(Math.clamp(draught, 0, 1)));
		// Wet cloth and wet hair are heavy: they swing and lift far less.
		double keep = 1 - (1 - WET_KEEP) * wet;
		double breath = -BREATH / 2 * (1 - Math.cos(2 * Math.PI * tick / BREATH_TICKS));
		double breeze = BREEZE * Math.sin(2 * Math.PI * tick / BREEZE_TICKS);
		double sway = drift * DRIFT_SWAY * Math.sin(2 * Math.PI * tick / DRIFT_TICKS);
		double stream = wind * windSide * (1 + FLUTTER * Math.sin(2 * Math.PI * tick / FLUTTER_TICKS));
		double lifted = (puffed + drawn) * keep;
		double chest = bust.follow(2 * y) * BUST_GIVE + breath;
		double swing = (hairSide.follow(2 * (x + head)) * HAIR_GIVE + breeze) * keep + sway + stream * WIND_HAIR;
		double toss = hairLift.follow(2 * y) * HAIR_TOSS * keep - lifted * HAIR_DRAUGHT - drift * DRIFT_HAIR;
		double sweep = skirtSide.follow(2 * x) * SKIRT_GIVE * keep + sway * 0.6 + stream * WIND_SKIRT;
		double billow = skirtLift.follow(2 * y) * SKIRT_TOSS * keep - lifted * SKIRT_DRAUGHT - drift * DRIFT_SKIRT;
		// Only the draught itself may take her skirt past the lift of a hop, and no further than it would take it alone.
		int reach = liftStep(-drawn * keep * SKIRT_DRAUGHT);
		String skirt = hold(skirtFrame(sweep, billow, allowLift, reach), draught > STILL_AIR || reach > 0);
		return new Frames(bustFrame(chest), backFrame(swing, toss), frontFrame(swing, toss), skirt, legs);
	}

	/** Air weaker than this is no draught. */
	static final double STILL_AIR = 0.02;

	/**
	 * Her skirt with her hands on it. Lifted, she catches it a moment later, sooner when it goes high, and from then on it is held
	 * down whatever the air does; she lets go once the air has been still a while. {@code air} is true while a draught goes on.
	 */
	String hold(String skirt, boolean air) {
		stillFor = air ? 0 : stillFor + 1;
		if (holding) {
			heldFor++;
			if (stillFor >= LET_GO_TICKS) {
				holding = false;
				heldFor = 0;
				liftedFor = 0;
				return skirt;
			}
			return HELD[heldFor % HELD.length];
		}
		if (!lifted(skirt)) {
			liftedFor = 0;
			return skirt;
		}
		if (liftedFor == 0) {
			reactAt = REACT_FROM + random.nextInt(REACT_TO - REACT_FROM + 1);
		}
		liftedFor++;
		if (skirt.charAt(4) - '0' > REACT_HIGH) {
			// High up she is quicker about it.
			reactAt = Math.min(reactAt, liftedFor + 2);
		}
		if (liftedFor >= reactAt) {
			holding = true;
			heldFor = 0;
			return HELD[0];
		}
		return skirt;
	}

	/** A blast: her hair and her skirt are thrown out to one side and up for a moment, right being positive. */
	void blast(double strength, double side) {
		double s = Math.clamp(strength, 0, 1);
		hairSide.shove(side * 3 * s);
		skirtSide.shove(side * 2 * s);
		hairLift.shove(-2.5 * s);
		air.shove(0.3 * s);
	}

	/** She has turned round: her hair and her skirt are swung to one side by it, and come back by themselves. */
	void kick(double side) {
		hairSide.shove(side);
		skirtSide.shove(side * 0.6);
		air.shove(TURN_LIFT);
	}

	/** A puff of air from below: her skirt and her hair go up with it and come down by themselves. */
	void gust(double strength) {
		air.shove(strength);
	}

	/** Wind: a puff that lifts her skirt and her hair a little and swings them to one side, right being positive. */
	void gust(double strength, double side) {
		air.shove(strength);
		hairSide.shove(side);
		skirtSide.shove(side * 0.5);
	}

	/** A foot comes down: everything that hangs on her bounces once, harder the faster she goes. */
	void footfall(double strength) {
		bust.shove(strength);
		hairLift.shove(strength * 0.6);
		skirtLift.shove(strength * 0.5);
	}

	/** The player turns their view or moves while she stands with them: what hangs on her streams the other way, right being positive. */
	void carried(double side, double lift) {
		hairSide.shove(side);
		skirtSide.shove(side * 0.6);
		air.shove(lift);
	}

	/** Forgets where she was, so the next tick starts from rest. For when she appears somewhere new. */
	void still() {
		bust.still();
		hairSide.still();
		hairLift.still();
		skirtSide.still();
		skirtLift.still();
		air.still();
		draught.still();
		holding = false;
		heldFor = 0;
		liftedFor = 0;
		stillFor = 0;
	}

	/**
	 * Her bust: lifted by a breath or by coming down, at rest, or left a pixel or two below by going up or by landing. It has a
	 * picture for every half pixel of that, so a breath is three pictures and not one.
	 */
	static String bustFrame(double down) {
		if (down < -0.75) {
			return "up";
		}
		if (down < -0.25) {
			return "uph";
		}
		if (down < 0.3) {
			return Frames.AT_REST;
		}
		if (down < 0.7) {
			return "d0h";
		}
		if (down < 1.1) {
			return "d1";
		}
		return down < 1.5 ? "d1h" : "d2";
	}

	/**
	 * Her long hair behind her: thrown up or pressed down when that is the stronger pull, else swung to one side.
	 * {@code down} is how far below its place it is, so a toss upwards is a negative number.
	 */
	static String backFrame(double side, double down) {
		if (down < -1.0 && -down > Math.abs(side)) {
			return down < -1.7 ? "up" : "uph";
		}
		if (down > 1.0 && down > Math.abs(side)) {
			return down > 1.7 ? "down" : "downh";
		}
		return swung(side, 0.55, 4);
	}

	/** A swing to one side as the name of its picture: "l" or "r" and how many steps of this size it is, up to the most there are. */
	static String swung(double side, double step, int most) {
		int steps = (int) Math.min(most, Math.round(Math.abs(side) / step));
		return steps == 0 ? Frames.AT_REST : (side < 0 ? "l" : "r") + steps;
	}

	/** The locks beside her face are shorter, so they move less: only a real swing or a real toss shows on them. */
	static String frontFrame(double side, double down) {
		if (down < -1.2) {
			return down < -2.0 ? "up" : "uph";
		}
		return swung(side, 2.0, 2);
	}

	/**
	 * Her skirt: swung to one side, pressed down as she lands, or lifted. A hop lifts it a little; air from below lifts it in
	 * five more steps, until it stands up from her waist.
	 */
	static String skirtFrame(double side, double down) {
		if (down < -0.9 && -down > Math.abs(side)) {
			for (int step = LIFTS.length; step > 0; step--) {
				if (down < LIFTS[step - 1]) {
					return "lift" + step;
				}
			}
			return down < -1.6 ? "up" : "uph";
		}
		if (down > 1.0 && down > Math.abs(side)) {
			return down > 1.7 ? "down" : "downh";
		}
		return swung(side, 0.9, 3);
	}

	/** The same, and with {@code lift} off a draught takes her skirt no higher than the small lift of a hop. */
	static String skirtFrame(double side, double down, boolean lift) {
		return skirtFrame(side, down, lift, LIFTS.length);
	}

	/**
	 * The same, with her skirt lifted at most to the lift {@code reach}: what the draught alone would lift it to. With no draught
	 * that is 0, and then nothing takes it higher than the small lift of a hop, however hard she hops or turns.
	 */
	static String skirtFrame(double side, double down, boolean lift, int reach) {
		String frame = skirtFrame(side, down);
		if (!lifted(frame)) {
			return frame;
		}
		int most = lift ? Math.clamp(reach, 0, LIFTS.length) : 0;
		int step = frame.charAt(4) - '0';
		return step <= most ? frame : most == 0 ? "up" : "lift" + most;
	}

	/** The lift a skirt this far up is in: 0 below the first, up to 5. */
	static int liftStep(double down) {
		for (int step = LIFTS.length; step > 0; step--) {
			if (down < LIFTS[step - 1]) {
				return step;
			}
		}
		return 0;
	}

	/** How far up her skirt has to be for each picture of it lifting. */
	private static final double[] LIFTS = {-2.6, -3.7, -4.9, -6.2, -7.5};

	/** True for a picture of her skirt in which it no longer covers her seat. */
	static boolean bared(String skirt) {
		return skirt.startsWith("lift") && skirt.charAt(4) >= '3';
	}

	static boolean lifted(String skirt) {
		return skirt.startsWith("lift");
	}
}
