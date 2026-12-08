package com.civilcraft.drius;

/** Tells when a wearer who has had no mission for a while is due one reminder. Times are server ticks. */
final class Nudge {
	private long idleSince = -1;
	private boolean sent;
	private long lastSent = Long.MIN_VALUE / 2;

	/** True once per idle spell, at most one per {@code gap} ticks. A mission resets the spell. */
	boolean due(boolean onMission, long now, long gap) {
		if (onMission) {
			idleSince = -1;
			sent = false;
			return false;
		}
		if (idleSince < 0) {
			idleSince = now;
		}
		if (sent || now - idleSince < gap || now - lastSent < gap) {
			return false;
		}
		sent = true;
		lastSent = now;
		return true;
	}
}
