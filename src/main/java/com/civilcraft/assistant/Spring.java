package com.civilcraft.assistant;

/**
 * A weight that trails after a point on a spring, stepped once a tick. It is what makes the soft parts of her move like soft
 * things: when the point moves the weight is left behind, then swings after it, past it, and settles. How fast it swings and
 * how soon it settles are fixed when it is made.
 */
final class Spring {
	private static final double TICKS_A_SECOND = 20.0;

	private final double stiffness;
	private final double drag;
	private double at;
	private double speed;
	private boolean placed;

	/**
	 * @param hertz how many times a second it would swing if nothing slowed it
	 * @param damping how quickly it settles: 0 never, 1 without swinging at all
	 */
	Spring(double hertz, double damping) {
		double turn = 2 * Math.PI * hertz / TICKS_A_SECOND;
		this.stiffness = turn * turn;
		this.drag = 2 * damping * turn;
	}

	/**
	 * One tick of following a point that is now at {@code target}. Returns how far the weight is from it: behind it while it
	 * moves away, past it on the swing back, nothing once it has settled. The first call puts the weight on the point.
	 */
	double follow(double target) {
		if (!placed) {
			at = target;
			speed = 0;
			placed = true;
		}
		speed += stiffness * (target - at) - drag * speed;
		at += speed;
		return at - target;
	}

	/**
	 * One tick of being drawn towards {@code target}. Returns where the weight is now: on its way there, past it on the swing, on
	 * it once it has settled. For something that is held somewhere, like cloth in a draught, and not trailing after a point.
	 */
	double pull(double target) {
		if (!placed) {
			at = 0;
			speed = 0;
			placed = true;
		}
		speed += stiffness * (target - at) - drag * speed;
		at += speed;
		return at;
	}

	/** A shove: the weight is sent off at this speed on top of its own. For something that swings it round, like a turn. */
	void shove(double by) {
		if (placed) {
			speed += by;
		}
	}

	/** Lets go of the weight, so the next call puts it on the point again. */
	void still() {
		placed = false;
		speed = 0;
	}
}
