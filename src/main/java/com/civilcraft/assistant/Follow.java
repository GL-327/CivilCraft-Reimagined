package com.civilcraft.assistant;

import com.civilcraft.assistant.Puppet.Frames;
import com.civilcraft.core.config.Config;

/**
 * What follows her when she moves. Her bust, her hair and her skirt are not fixed to her: each trails after her on a
 * {@link Spring}, is left behind when she starts, carries on when she stops and settles after a swing or two. So a hop sends
 * her bust down as she goes up, up as she comes down and down again as she lands, and her hair and skirt lift at the top of
 * it. Standing still she breathes, and the air stirs the ends of her hair. Nothing here is drawn: each spring only says which
 * of the frames {@code tools/mica.py} drew is the one to show.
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

	private final Spring bust = new Spring(1.3, 0.30);
	private final Spring hairSide = new Spring(1.2, 0.22);
	private final Spring hairLift = new Spring(1.3, 0.30);
	private final Spring skirtSide = new Spring(1.6, 0.30);
	private final Spring skirtLift = new Spring(1.5, 0.35);
	private final Spring air = new Spring(1.1, 0.42);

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
		double lifted = Math.max(0, air.pull(Math.max(0, Math.min(1, draught))));
		double breath = -BREATH / 2 * (1 - Math.cos(2 * Math.PI * tick / BREATH_TICKS));
		double breeze = BREEZE * Math.sin(2 * Math.PI * tick / BREEZE_TICKS);
		double chest = bust.follow(2 * y) * BUST_GIVE + breath;
		double swing = hairSide.follow(2 * (x + head)) * HAIR_GIVE + breeze;
		double toss = hairLift.follow(2 * y) * HAIR_TOSS - lifted * HAIR_DRAUGHT;
		double sweep = skirtSide.follow(2 * x) * SKIRT_GIVE;
		double billow = skirtLift.follow(2 * y) * SKIRT_TOSS - lifted * SKIRT_DRAUGHT;
		return new Frames(bustFrame(chest), backFrame(swing, toss), frontFrame(swing, toss), skirtFrame(sweep, billow, Config.get().assistantSkirtLift), legs);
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

	/** Forgets where she was, so the next tick starts from rest. For when she appears somewhere new. */
	void still() {
		bust.still();
		hairSide.still();
		hairLift.still();
		skirtSide.still();
		skirtLift.still();
		air.still();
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
		String frame = skirtFrame(side, down);
		return !lift && lifted(frame) ? "up" : frame;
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
