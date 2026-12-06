package com.civilcraft.test;

import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.minecraft.sounds.SoundSource;

/** Shared setup for client tests. */
public final class TestClient {
	private TestClient() {
	}

	/** The framework only mutes music. Tests run while someone is using the machine, so mute everything and cap the frame rate. */
	public static void quiet(ClientGameTestContext context) {
		context.runOnClient(client -> {
			client.options.getSoundSourceOptionInstance(SoundSource.MASTER).set(0.0);
			client.options.framerateLimit().set(30);
		});
	}
}
