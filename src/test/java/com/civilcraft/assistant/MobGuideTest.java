package com.civilcraft.assistant;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.civilcraft.core.config.Config;
import org.junit.jupiter.api.Test;

class MobGuideTest {
	@Test
	void micaIsOffByDefaultUntilAdminEnablesForPlayer() {
		assertTrue(new Config().assistantResting, "M.I.C.A should be locked by default until a player unlocks her with /mica <code>");
	}

	@Test
	void mobGuideCoversManyMobsBeyondCreepers() {
		for (String id : new String[] {"creeper", "skeleton", "spider", "zombie", "enderman", "witch", "blaze", "ghast",
			"vindicator", "evoker", "ravager", "warden", "guardian", "breeze", "phantom", "piglin_brute", "wither_skeleton"}) {
			MobGuide.Entry entry = MobGuide.entry(id);
			assertNotNull(entry, "missing MobGuide entry for " + id);
			assertFalse(entry.firstMeet().isBlank(), id + " needs firstMeet info");
			assertFalse(entry.callouts().isEmpty(), id + " needs callouts");
			assertFalse(entry.firstMeet().contains("\u2014") || entry.firstMeet().contains("\u2013"), id + " uses banned dash");
		}
		assertTrue(MobGuide.entry("warden").priority() > MobGuide.entry("zombie").priority());
		assertTrue(MobGuide.entry("creeper").urgent());
		assertTrue(MobGuide.entry("witch").urgent());
		assertTrue(MobGuide.entry("enderman").urgent());
	}
}
