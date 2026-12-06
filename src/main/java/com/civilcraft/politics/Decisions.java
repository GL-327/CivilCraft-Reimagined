package com.civilcraft.politics;

import static com.civilcraft.politics.Government.DAY;

import com.civilcraft.politics.State.Decision;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/** The Chair's recent acts, kept for a day so the Vice Chair can veto one. */
final class Decisions {
	private Decisions() {
	}

	static Decision add(Decision.Kind kind, UUID by, String text, long now) {
		State s = Government.state();
		Decision decision = new Decision();
		decision.id = Government.newId();
		decision.kind = kind;
		decision.by = by;
		decision.time = now;
		decision.text = text;
		s.decisions.add(decision);
		Government.save();
		return decision;
	}

	static void prune(long now) {
		if (Government.state().decisions.removeIf(d -> now - d.time > DAY)) {
			Government.save();
		}
	}

	/** Chair decisions from the last 24 hours that nobody has vetoed yet. */
	static List<Decision> vetoable(long now) {
		List<Decision> out = new ArrayList<>();
		for (Decision decision : Government.state().decisions) {
			if (!decision.vetoed && now - decision.time <= DAY && Government.isChair(decision.by)) {
				out.add(decision);
			}
		}
		return out;
	}
}
