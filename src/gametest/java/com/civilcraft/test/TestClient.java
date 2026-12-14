package com.civilcraft.test;

import java.util.Arrays;

import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.minecraft.sounds.SoundSource;

/** Shared setup for client tests. */
public final class TestClient {
	private TestClient() {
	}

	/**
	 * Whether a test should run. {@code gradlew runClientGameTest -Ptests=vfx,gui} picks tests by name;
	 * without it only the smoke test runs, so a plain run stays quick.
	 */
	public static boolean selected(String name) {
		String wanted = System.getProperty("civilcraft.test", "smoke");
		return wanted.equals("all") || Arrays.asList(wanted.split(",")).contains(name);
	}

	/** The framework only mutes music. Tests run while someone is using the machine, so mute everything and cap the frame rate. */
	public static void quiet(ClientGameTestContext context) {
		// The hub that opens for a first join would take the next click of whatever test is running.
		com.civilcraft.core.guide.Guide.opensByItself(false);
		context.runOnClient(client -> {
			client.options.getSoundSourceOptionInstance(SoundSource.MASTER).set(0.0);
			client.options.framerateLimit().set(30);
		});
	}
}
