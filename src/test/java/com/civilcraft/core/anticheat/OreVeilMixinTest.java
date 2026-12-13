package com.civilcraft.core.anticheat;

import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Arrays;
import net.minecraft.SharedConstants;
import net.minecraft.server.Bootstrap;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

/** Loading the chunk packet class makes Mixin apply ours; a wrong method name or signature fails right here, not when the first player joins. */
class OreVeilMixinTest {
	@BeforeAll
	static void bootstrap() {
		SharedConstants.tryDetectVersion();
		Bootstrap.bootStrap();
	}

	@Test
	void bothReadsOfAChunkPacketAreVeiled() throws ClassNotFoundException {
		Class<?> type = Class.forName("net.minecraft.network.protocol.game.ClientboundLevelChunkPacketData");
		for (String handler : new String[] {"civilcraft$veilForSize", "civilcraft$veilForData"}) {
			assertTrue(Arrays.stream(type.getDeclaredMethods()).anyMatch(m -> m.getName().contains(handler)), handler + " was not merged into the chunk packet");
		}
	}
}