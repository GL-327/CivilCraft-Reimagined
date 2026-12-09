package com.civilcraft.assistant;

import java.util.List;
import java.util.Locale;

/**
 * The movements of her body: a hop, a nod, a laugh that shakes her shoulders, the two skips that carry her in. Each is a list of
 * steps, and a step says where all of her is, where her upper body and her head are and how her legs stand, for some ticks.
 * Her bust, her hair and her skirt are not in here: they follow by themselves (see {@link Follow}), so every movement has its
 * own after-swing without anyone drawing it.
 */
enum Motion {
	/** Standing. She is not still: her breath and her hair go on. */
	IDLE(true, step(40, 0, 0, 0, 0)),
	HOP(false, step(2, -1, 0, 0, 0), step(2, -2, 0, 0, 0), step(2, -3, 0, 0, 0), step(2, -2, 0, 0, 0), step(2, -1, 0, 0, 0), land(2, 0, 1),
		step(2, 0, 0, 0, 0)),
	NOD(false, step(2, 0, 0, 0, 1), step(2, 0, 0, 0, 2), step(2, 0, 0, 0, 1), step(2, 0, 0, 0, 0), step(2, 0, 0, 0, 1), step(2, 0, 0, 0, 2),
		step(2, 0, 0, 0, 1)),
	SHAKE(false, step(2, 0, 0, -1, 0), step(2, 0, 0, 1, 0), step(2, 0, 0, -1, 0), step(2, 0, 0, 1, 0)),
	/** Her weight from one foot to the other and back. */
	SWAY(false, shift(8, 1), step(6, 0, 0, 0, 0), shift(8, -1), step(6, 0, 0, 0, 0), shift(8, 1)),
	BOUNCE(false, step(2, -1, 0, 0, 0), land(2, 0, 1), step(2, -1, 0, 0, 0), land(2, 0, 1)),
	/** Her shoulders going with a laugh. */
	LAUGH(false, step(2, 0, -1, 0, 0), step(2, 0, 0, 0, 0), step(2, 0, -1, 0, 0), step(2, 0, 0, 0, 0), step(2, 0, -1, 0, 0), step(2, 0, 0, 0, 0),
		step(2, 0, -1, 0, 0), step(2, 0, 0, 0, 0)),
	/** A small shiver from side to side, for when she is afraid for someone. */
	TREMBLE(false, shift(2, 1), shift(2, -1), shift(2, 1), shift(2, -1), shift(2, 1), shift(2, -1)),
	/** Her head sinks and she with it a little. */
	DROOP(false, step(6, 0, 0, 0, 1), step(30, 0, 1, 0, 2), step(6, 0, 0, 0, 1)),
	/** She starts: straight up and down again. */
	JUMP(false, step(1, -1, 0, 0, 0), step(2, -3, 0, 0, 0), step(2, -2, 0, 0, 0), step(1, -1, 0, 0, 0), land(2, 0, 1), step(2, 0, 0, 0, 0)),
	/** Her head to one side while she thinks. */
	TILT(false, step(4, 0, 0, 1, 0), step(24, 0, 0, 1, 1), step(4, 0, 0, 1, 0)),
	/** Up on her toes with her arms over her head, and down. */
	STRETCH(false, step(4, -1, 0, 0, 0), step(22, -1, -1, 0, -1), step(4, -1, 0, 0, 0), land(2, 0, 1)),
	/** Her head goes back with a yawn. */
	YAWN(false, step(6, 0, 0, 0, -1), step(16, 0, -1, 0, -1), step(6, 0, 0, 0, -1)),
	/** The beat she takes when her arms change: she dips and comes up, and everything on her answers. */
	DIP(false, step(1, 1, 0, 0, 0), step(1, 0, 1, 0, 0)),
	/** She spins once: up, round through her side, her back and her other side at the top of it, and to the front as she lands. */
	TWIRL(false, step(2, -1, 0, 0, 0), view(2, -2, View.LEFT), view(3, -3, View.BACK), view(2, -2, View.RIGHT), step(2, -1, 0, 0, 0), land(2, 0, 1),
		step(2, 0, 0, 0, 0)),
	/** She turns her back, stands so for a moment, and turns round again. */
	TURN(false, step(2, -1, 0, 0, 0), back(2, -1), back(36, 0), back(2, -1), step(2, -1, 0, 0, 0), land(2, 0, 1)),
	/** A few steps to her side, a moment standing there, and the same steps back. */
	STROLL(false, stroll(12, 30)),
	/** Two skips, one foot and then the other. It carries her in and it carries her out. */
	SKIP(false, foot(2, -1, "step_l"), foot(2, -2, "step_l"), foot(1, -1, "step_l"), land(1, 0, 0), foot(2, -1, "step_r"), foot(2, -2, "step_r"),
		foot(1, -1, "step_r"), land(1, 0, 1));

	/** Which way she faces: towards us, away from us, or towards the left or the right edge of the screen. */
	enum View {
		FRONT, BACK, LEFT, RIGHT
	}

	/**
	 * Where her parts are for some ticks, in GUI pixels: all of her down, her upper body down, her head sideways and down, all
	 * of her sideways, the frame her legs are in, and which way she faces.
	 */
	record Step(int ticks, int all, int upper, int headX, int headY, int x, String legs, View view) {
		Step(int ticks, int all, int upper, int headX, int headY) {
			this(ticks, all, upper, headX, headY, 0, Puppet.Frames.AT_REST, View.FRONT);
		}

		/** True while she has her back to us. */
		boolean turned() {
			return view == View.BACK;
		}
	}

	static final Step STILL = new Step(1, 0, 0, 0, 0);

	private final boolean loops;
	private final List<Step> steps;
	private final int length;

	Motion(boolean loops, Step... steps) {
		this.loops = loops;
		this.steps = List.of(steps);
		this.length = this.steps.stream().mapToInt(Step::ticks).sum();
	}

	private static Step step(int ticks, int all, int upper, int headX, int headY) {
		return new Step(ticks, all, upper, headX, headY);
	}

	/** All of her a pixel or so to one side. */
	private static Step shift(int ticks, int x) {
		return new Step(ticks, 0, 0, 0, 0, x, Puppet.Frames.AT_REST, View.FRONT);
	}

	/** She comes down: her knees take it and so do her thighs. */
	private static Step land(int ticks, int all, int upper) {
		return new Step(ticks, all, upper, 0, 0, 0, "land", View.FRONT);
	}

	/** In the air with one foot lifted. */
	private static Step foot(int ticks, int all, String legs) {
		return new Step(ticks, all, 0, 0, 0, 0, legs, View.FRONT);
	}

	/** Walking: this many pixels out, each foot lifting and coming down in turn, a wait, and back. */
	private static Step[] stroll(int far, int wait) {
		List<Step> steps = new java.util.ArrayList<>();
		for (int leg = 0; leg < 2; leg++) {
			for (int i = 1; i <= far; i++) {
				int x = leg == 0 ? i : far - i;
				String foot = (i - 1) / 4 % 2 == 0 ? "step_l" : "step_r";
				String legs = switch ((i - 1) % 4) {
					case 0, 2 -> foot + "h";
					case 1 -> foot;
					default -> Puppet.Frames.AT_REST;
				};
				steps.add(new Step(2, (i - 1) % 4 == 1 ? -1 : 0, 0, 0, 0, x, legs, View.FRONT));
			}
			if (leg == 0) {
				steps.add(new Step(wait, 0, 0, 0, 0, far, Puppet.Frames.AT_REST, View.FRONT));
			}
		}
		return steps.toArray(new Step[0]);
	}

	/** With her back to us. */
	private static Step back(int ticks, int all) {
		return view(ticks, all, View.BACK);
	}

	/** Facing some other way than towards us. */
	private static Step view(int ticks, int all, View view) {
		return new Step(ticks, all, 0, 0, 0, 0, Puppet.Frames.AT_REST, view);
	}

	/** The movement of this name, or standing for a name she does not know. */
	static Motion of(String name) {
		if (name != null) {
			for (Motion motion : values()) {
				if (motion.name().equals(name.toUpperCase(Locale.ROOT))) {
					return motion;
				}
			}
		}
		return IDLE;
	}

	/** The movement that goes with a face when nobody chose one: a laugh shakes her, a fright makes her jump. */
	static Motion forFace(String face) {
		return switch (face == null ? "" : face) {
			case "laugh" -> LAUGH;
			case "surprised" -> JUMP;
			case "worried" -> TREMBLE;
			case "sad", "sleepy" -> DROOP;
			case "think" -> TILT;
			case "glitch" -> SHAKE;
			default -> IDLE;
		};
	}

	int length() {
		return length;
	}

	/** True once a movement that plays once has played. Standing never ends. */
	boolean over(long ticksIn) {
		return !loops && ticksIn >= length;
	}

	/** Where her parts are this many ticks in. */
	Step at(long ticksIn) {
		long tick = loops ? Math.floorMod(ticksIn, (long) length) : ticksIn;
		for (Step step : steps) {
			if (tick < step.ticks()) {
				return step;
			}
			tick -= step.ticks();
		}
		return STILL;
	}
}
