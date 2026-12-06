package com.civilcraft.mobs;

import static org.junit.jupiter.api.Assertions.assertEquals;

import com.google.gson.JsonElement;
import com.mojang.serialization.JsonOps;
import net.minecraft.SharedConstants;
import net.minecraft.server.Bootstrap;
import net.minecraft.world.entity.EntityTypes;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

class MobProfileTest {
	@BeforeAll
	static void bootstrap() {
		SharedConstants.tryDetectVersion();
		Bootstrap.bootStrap();
	}

	@Test
	void survivesASaveWithAndWithoutAType() {
		for (MobProfile profile : new MobProfile[] {
			new MobProfile("grave_ghoul", Family.ZOMBIE, 12, 0, 2_400, 90, 40),
			new MobProfile(null, Family.SPIDER, 33, 6, 51_000, 0, 0)}) {
			JsonElement json = MobProfile.CODEC.encodeStart(JsonOps.INSTANCE, profile).getOrThrow();
			assertEquals(profile, MobProfile.CODEC.parse(JsonOps.INSTANCE, json).getOrThrow());
		}
	}

	@Test
	void vanillaHostilesMapToTheirFamily() {
		assertEquals(Family.ZOMBIE, Family.of(EntityTypes.HUSK));
		assertEquals(Family.SPIDER, Family.of(EntityTypes.CAVE_SPIDER));
		assertEquals(Family.SKELETON, Family.of(EntityTypes.WITHER_SKELETON));
		assertEquals(Family.SLIME, Family.of(EntityTypes.MAGMA_CUBE));
		assertEquals(Family.ENDERMAN, Family.of(EntityTypes.ENDERMITE));
		assertEquals(Family.PIGLIN, Family.of(EntityTypes.ZOMBIFIED_PIGLIN));
		assertEquals(Family.WARDEN, Family.of(EntityTypes.WARDEN));
		assertEquals(Family.ILLAGER, Family.of(EntityTypes.WITCH));
		assertEquals(Family.OTHER, Family.of(EntityTypes.PIG));
	}
}
