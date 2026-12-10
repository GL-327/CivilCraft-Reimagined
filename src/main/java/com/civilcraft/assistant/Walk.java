package com.civilcraft.assistant;

import com.civilcraft.assistant.Motion.View;
import com.civilcraft.assistant.StageSheet.Parts;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * Her walking from one place to another along the bottom of the screen, a tick at a time. She goes at the pace of her drawn walk:
 * one whole cycle of it carries her as far as its stride, so her feet do not slide. Each tick says where she is, which picture
 * her legs are in, how her near arm swings, whether she is up on the passing step, and which way she faces. Pure: it knows
 * nothing of the game, so it can be tested.
 */
final class Walk {
	/** One whole walk cycle takes about this many ticks, however many pictures it is drawn in. */
	static final double CYCLE_TICKS = 16.0;
	/** Her near arm swung forward, half way, at her side, half way back and back. */
	static final String SWING_F = "swing_f";
	static final String SWING_FH = "swing_fh";
	static final String SIDE = "side";
	static final String SWING_BH = "swing_bh";
	static final String SWING_B = "swing_b";

	/**
	 * How she walks in one set of pictures: the pictures of her legs in order, how far one cycle of them carries her, whether her
	 * near leg is forward in the first, whether her arm swings in pictures of its own and whether it has the half way ones.
	 */
	record Gait(List<String> legs, int stride, boolean nearFirst, boolean arms, boolean halves) {
		/** How long each picture of her legs is shown. */
		int frameTicks() {
			return Math.max(1, (int) Math.round(CYCLE_TICKS / legs.size()));
		}

		/** How long one whole cycle takes. */
		int cycleTicks() {
			return frameTicks() * legs.size();
		}

		/** How she walks in this set, or null when nobody has drawn her walking in it. */
		static Gait of(Parts parts) {
			List<String> legs = new ArrayList<>();
			while (parts.has("legs", "thigh_highs@walk" + (legs.size() + 1))) {
				legs.add("walk" + (legs.size() + 1));
			}
			if (legs.size() < 2) {
				return null;
			}
			Map<String, Integer> arm = parts.parts.getOrDefault("arm", Map.of());
			boolean arms = arm.keySet().stream().anyMatch(form -> form.endsWith("/" + SWING_F));
			boolean halves = arm.keySet().stream().anyMatch(form -> form.endsWith("/" + SWING_FH));
			return new Gait(List.copyOf(legs), parts.stride, parts.nearFirst, arms, halves);
		}
	}

	/**
	 * For when she has not been drawn from the side: she walks facing us on the steps she strolls with, and her arms stay as they
	 * are. Her feet slide a little that way, which from the front hardly shows.
	 */
	static final Gait FRONT = new Gait(List.of("step_lh", "step_l", "step_lh", Puppet.Frames.AT_REST, "step_rh", "step_r", "step_rh",
		Puppet.Frames.AT_REST), 32, true, false, false);

	/**
	 * Where she is at one tick: GUI pixels right of her usual spot, the picture of her legs, the picture of her near arm or null
	 * to leave her arms as they are, how far up she is (-1 on the passing step), and which way she faces.
	 */
	record At(int x, String legs, String arms, int rise, View view) {
	}

	private final int from;
	private final int to;
	private final Gait gait;
	private final int ticks;
	/** 1 walks; more runs, the same pictures shown faster over the same ground. */
	private final double speed;

	Walk(int from, int to, Gait gait) {
		this(from, to, gait, 1);
	}

	Walk(int from, int to, Gait gait, double speed) {
		this.from = from;
		this.to = to;
		this.gait = gait;
		this.speed = Math.max(0.1, speed);
		this.ticks = (int) Math.ceil(Math.abs(to - from) * (double) gait.cycleTicks() / gait.stride() / this.speed);
	}

	/** True when she is running, not walking. */
	boolean running() {
		return speed > 1;
	}

	int from() {
		return from;
	}

	int to() {
		return to;
	}

	Gait gait() {
		return gait;
	}

	/** How long the whole walk takes. */
	int ticks() {
		return ticks;
	}

	/** True once she has arrived. */
	boolean over(long ticksIn) {
		return ticksIn >= ticks;
	}

	/** Which way she faces while she walks there. */
	View view() {
		return to < from ? View.LEFT : to > from ? View.RIGHT : View.FRONT;
	}

	/** Where she is this many ticks in. Once she has arrived she stands on her target facing us. */
	At at(long ticksIn) {
		if (over(ticksIn)) {
			return new At(to, Puppet.Frames.AT_REST, null, 0, View.FRONT);
		}
		long tick = Math.round(Math.max(0, ticksIn) * speed);
		int covered = (int) Math.min(Math.abs(to - from), Math.round(tick * (double) gait.stride() / gait.cycleTicks()));
		int frame = (int) (tick / gait.frameTicks() % gait.legs().size());
		return new At(from + Integer.signum(to - from) * covered, gait.legs().get(frame), gait.arms() ? arm(gait, frame) : null, rise(gait, frame), view());
	}

	/**
	 * How far up she is in this picture of the walk. She is lowest as a foot comes down, at the first picture and at the one half
	 * way through, and highest half way between those, on the passing step.
	 */
	static int rise(Gait gait, int frame) {
		int half = gait.legs().size() / 2;
		double between = Math.sin(Math.PI * Math.floorMod(frame, half) / half);
		return between > 0.75 ? -1 : 0;
	}

	/**
	 * Her near arm in this picture of the walk. It swings against her near leg: all the way back as that leg comes down in front,
	 * all the way forward as the other one does, and at her side half way between.
	 */
	static String arm(Gait gait, int frame) {
		double phase = (double) frame / gait.legs().size() + (gait.nearFirst() ? 0 : 0.5);
		double forward = -Math.cos(2 * Math.PI * phase);
		if (gait.halves()) {
			if (forward > 0.75) {
				return SWING_F;
			}
			if (forward > 0.25) {
				return SWING_FH;
			}
			if (forward >= -0.25) {
				return SIDE;
			}
			return forward >= -0.75 ? SWING_BH : SWING_B;
		}
		return forward > 0.5 ? SWING_F : forward < -0.5 ? SWING_B : SIDE;
	}
}
