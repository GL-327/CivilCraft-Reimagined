package com.civilcraft.world.protect;

import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Arrays;
import net.minecraft.SharedConstants;
import net.minecraft.server.Bootstrap;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

/** Loading a target class makes Mixin apply ours; a wrong method name or signature fails right here, not on a server. */
class ProtectionMixinsTest {
	@BeforeAll
	static void bootstrap() {
		SharedConstants.tryDetectVersion();
		Bootstrap.bootStrap();
	}

	private static void assertApplied(String target, String handler) throws ClassNotFoundException {
		Class<?> type = Class.forName(target);
		assertTrue(Arrays.stream(type.getDeclaredMethods()).anyMatch(m -> m.getName().contains(handler)),
			handler + " was not merged into " + target);
	}

	@Test
	void explosionsSparedBlocksHook() throws ClassNotFoundException {
		assertApplied("net.minecraft.world.level.ServerExplosion", "civilcraft$spareProtectedBlocks");
	}

	@Test
	void pistonRefusalHook() throws ClassNotFoundException {
		assertApplied("net.minecraft.world.level.block.piston.PistonStructureResolver", "civilcraft$refuseProtectedBlocks");
	}

	@Test
	void naturalSpawnHook() throws ClassNotFoundException {
		assertApplied("net.minecraft.world.level.NaturalSpawner", "civilcraft$spareProtectedGround");
	}
}
