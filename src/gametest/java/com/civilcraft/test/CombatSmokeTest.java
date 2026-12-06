package com.civilcraft.test;

import java.util.List;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicReference;

import com.civilcraft.items.CustomItems;
import com.civilcraft.stats.Vitals;
import com.civilcraft.stats.damage.DamageEvents;
import com.mojang.blaze3d.platform.InputConstants;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestServerContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.monster.zombie.Husk;

/**
 * The first thing to check after touching the damage code: a survival player with a custom sword hits a
 * husk with real left clicks until it dies, then stands in front of the reference boss for a while.
 * Run with {@code -Ptests=combat}.
 */
public class CombatSmokeTest implements FabricClientGameTest {
	@Override
	public void runTest(ClientGameTestContext context) {
		if (!TestClient.selected("combat")) return;
		TestClient.quiet(context);

		try (TestSingleplayerContext world = context.worldBuilder().create()) {
			TestServerContext server = world.getServer();
			world.getConnection().waitForChunksRender();
			server.runCommand("time set noon");
			server.runCommand("gamemode survival @a");
			server.runCommand("tp @a 0 -60 0 0 8");

			AtomicInteger kills = new AtomicInteger();
			server.runOnServer(s -> {
				ServerPlayer player = s.getPlayerList().getPlayers().getFirst();
				player.getInventory().setItem(0, CustomItems.stack("ironclad_blade", 1));
				DamageEvents.MOB_KILLED.register((killer, mob, profile, shares) -> {
					if (killer != null) kills.incrementAndGet();
				});
			});
			server.runCommand("execute at @a run summon husk ~ ~ ~2.2 {NoAI:1b,PersistenceRequired:1b}");
			context.waitTicks(20);

			double before = huskHp(server);
			context.getInput().pressMouse(InputConstants.MOUSE_BUTTON_LEFT);
			context.waitTicks(3);
			context.takeScreenshot("combat-first-hit");
			double after = huskHp(server);

			if (!(after < before)) {
				throw new AssertionError("A sword hit did not lower the husk's HP (" + before + " -> " + after + ")");
			}

			for (int swing = 0; swing < 12 && kills.get() == 0; swing++) {
				context.waitTicks(14);
				context.getInput().pressMouse(InputConstants.MOUSE_BUTTON_LEFT);
			}

			context.waitTicks(10);
			context.takeScreenshot("combat-husk-dead");

			if (kills.get() == 0) {
				throw new AssertionError("The husk survived 13 sword hits, or its death raised no kill event (HP now " + huskHp(server) + ")");
			}

			// The reference boss: stand still in front of it and watch telegraphs, hits and the HUD.
			server.runCommand("execute as @a at @s run cca boss test");

			for (int shot = 1; shot <= 8; shot++) {
				context.waitTicks(25);
				context.takeScreenshot("combat-boss-" + shot);
			}

			AtomicReference<Double> playerHp = new AtomicReference<>(0.0);
			server.runOnServer(s -> {
				ServerPlayer player = s.getPlayerList().getPlayers().getFirst();
				playerHp.set(player.isAlive() ? Vitals.hp(player) : 0.0);
			});
			System.out.println("[combat] player HP after standing in the boss fight for 10 s: " + playerHp.get());
		}
	}

	private static double huskHp(TestServerContext server) {
		AtomicReference<Double> hp = new AtomicReference<>(-1.0);
		server.runOnServer(s -> {
			ServerPlayer player = s.getPlayerList().getPlayers().getFirst();
			List<Husk> husks = player.level().getEntitiesOfClass(Husk.class, player.getBoundingBox().inflate(8));
			hp.set(husks.isEmpty() ? 0.0 : Vitals.hp(husks.getFirst()));
		});
		return hp.get();
	}
}
