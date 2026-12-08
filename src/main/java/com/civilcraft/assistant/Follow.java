package com.civilcraft.assistant;

import com.civilcraft.assistant.Puppet.Frames;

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
	static final double BUST_GIVE = 0.6;
	static final double HAIR_GIVE = 0.42;
	static final double HAIR_TOSS = 0.6;
	static final double SKIRT_GIVE = 0.45;
	static final double SKIRT_TOSS = 0.6;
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

	/**
	 * One tick. {@code x} and {@code y} are where her upper body is, in GUI pixels right and down of her place, {@code head}
	 * her head's own nudge to the side and {@code legs} the frame her legs are in. Returns the frame of every part.
	 */
	Frames step(double x, double y, double head, long tick, String legs) {
		double breath = -BREATH / 2 * (1 - Math.cos(2 * Math.PI * tick / BREATH_TICKS));
		double breeze = BREEZE * Math.sin(2 * Math.PI * tick / BREEZE_TICKS);
		double chest = bust.follow(2 * y) * BUST_GIVE + breath;
		double swing = hairSide.follow(2 * (x + head)) * HAIR_GIVE + breeze;
		double toss = hairLift.follow(2 * y) * HAIR_TOSS;
		double sweep = skirtSide.follow(2 * x) * SKIRT_GIVE;
		double billow = skirtLift.follow(2 * y) * SKIRT_TOSS;
		return new Frames(bustFrame(chest), backFrame(swing, toss), frontFrame(swing, toss), skirtFrame(sweep, billow), legs);
	}

	/** She has turned round: her hair and her skirt are swung to one side by it, and come back by themselves. */
	void kick(double side) {
		hairSide.shove(side);
		skirtSide.shove(side * 0.6);
	}

	/** Forgets where she was, so the next tick starts from rest. For when she appears somewhere new. */
	void still() {
		bust.still();
		hairSide.still();
		hairLift.still();
		skirtSide.still();
		skirtLift.still();
	}

	/** Her bust: lifted by a breath or by coming down, at rest, or left a pixel or two below by going up or by landing. */
	static String bustFrame(double down) {
		if (down < -0.5) {
			return "up";
		}
		if (down < 0.6) {
			return Frames.AT_REST;
		}
		return down < 1.5 ? "d1" : "d2";
	}

	/**
	 * Her long hair behind her: thrown up or pressed down when that is the stronger pull, else swung to one side.
	 * {@code down} is how far below its place it is, so a toss upwards is a negative number.
	 */
	static String backFrame(double side, double down) {
		if (down < -1.0 && -down > Math.abs(side)) {
			return "up";
		}
		if (down > 1.0 && down > Math.abs(side)) {
			return "down";
		}
		if (side < -1.6) {
			return "l2";
		}
		if (side < -0.5) {
			return "l1";
		}
		if (side > 1.6) {
			return "r2";
		}
		return side > 0.5 ? "r1" : Frames.AT_REST;
	}

	/** The locks beside her face are shorter, so they move less: only a real swing or a real toss shows on them. */
	static String frontFrame(double side, double down) {
		if (down < -1.2) {
			return "up";
		}
		if (side < -1.0) {
			return "l1";
		}
		return side > 1.0 ? "r1" : Frames.AT_REST;
	}

	static String skirtFrame(double side, double down) {
		if (down < -0.9 && -down > Math.abs(side)) {
			return "up";
		}
		if (side < -0.6) {
			return "l1";
		}
		return side > 0.6 ? "r1" : Frames.AT_REST;
	}
}
