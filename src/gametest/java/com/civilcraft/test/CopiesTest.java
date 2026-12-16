package com.civilcraft.test;

import com.civilcraft.mobs.boss.BossFight;
import com.civilcraft.world.copies.Copies;
import com.civilcraft.world.copies.Copy;
import com.civilcraft.world.copies.CopySites;
import com.civilcraft.world.copies.CopyWorlds;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestServerContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.server.level.ServerLevel;

/**
 * Walks into the copies and checks and photographs each: the land from the ground and from above, the nearest structure, what
 * lives there and the boss in its place. Run with {@code -Ptests=copies}; the environment variable {@code CC_COPIES} picks some
 * of them by number, with commas.
 */
public class CopiesTest implements FabricClientGameTest {
	@Override
	public void runTest(ClientGameTestContext context) {
		if (!TestClient.selected("copies")) return;
		TestClient.quiet(context);
		String chosen = System.getenv("CC_COPIES");
		Set<String> wanted = chosen == null || chosen.isBlank() ? null : Set.of(chosen.split(","));
		List<String> failures = new ArrayList<>();

		try (TestSingleplayerContext world = context.worldBuilder().setUseConsistentSettings(false)
			.adjustSettings(settings -> settings.setSeed("civilcraft-bot")).create()) {
			TestServerContext server = world.getServer();
			world.getConnection().waitForChunksRender();
			for (String rule : new String[] {"spawn_mobs false", "advance_time false", "advance_weather false"}) {
				server.runCommand("gamerule " + rule);
			}
			server.runCommand("time set noon");
			for (Copy copy : Copies.all()) {
				if (wanted == null || wanted.contains(copy.number)) {
					try {
						visit(context, world, server, copy, failures);
					} catch (RuntimeException | AssertionError error) {
						failures.add(copy.number + ": " + error);
					}
				}
			}
		}
		if (!failures.isEmpty()) {
			throw new AssertionError(String.join("\n", failures));
		}
	}

	private static void visit(ClientGameTestContext context, TestSingleplayerContext world, TestServerContext server, Copy copy, List<String> failures) {
		String name = "copy-" + copy.number.replace('.', '_');
		server.runCommand("gamemode spectator @a");
		long start = System.nanoTime();
		server.runCommand("execute as @a run cca copy go \"" + copy.number + "\"");
		context.waitTicks(60);
		world.getConnection().waitForChunksRender();
		double seconds = (System.nanoTime() - start) / 1e9;
		context.takeScreenshot(name + "-1-arrival");
		String report = server.computeOnServer(s -> measure(copy, failures));
		System.out.printf(Locale.ROOT, "[copies] %s %s loaded in %.1f s, %s%n", copy.number, copy.name, seconds, report);
		server.runCommand("execute as @a at @s run tp @s ~ ~45 ~-60 20 30");
		context.waitTicks(40);
		world.getConnection().waitForChunksRender();
		context.takeScreenshot(name + "-2-above");
		int[] site = server.computeOnServer(s -> {
			CopySites sites = CopyWorlds.sites(copy);
			return sites.near(sites.arrival().getX(), sites.arrival().getZ(), 900).stream().filter(each -> each != sites.bossPlace())
				.map(each -> new int[] {each.middleX(), each.y(), each.middleZ(), Math.max(each.width(), each.depth()), each.spec().sizeY()}).findFirst().orElse(null);
		});
		if (site == null) {
			if (!copy.sites().isEmpty()) {
				failures.add(copy.number + ": no structure within 900 blocks of the tunnel");
			}
		} else {
			look(context, world, server, copy, site);
			context.takeScreenshot(name + "-3-site");
		}
		int[] lair = server.computeOnServer(s -> {
			CopySites.Placed place = CopyWorlds.sites(copy).bossPlace();
			return place == null ? null : new int[] {place.middleX(), place.y(), place.middleZ(), Math.max(place.width(), place.depth()), place.spec().sizeY()};
		});
		if (lair != null) {
			look(context, world, server, copy, lair);
			context.takeScreenshot(name + "-4-lair");
			server.runCommand("execute as @a run cca copy boss \"" + copy.number + "\"");
			server.runCommand("gamemode survival @a");
			server.runCommand("effect give @a minecraft:resistance 3000 4 true");
			context.waitTicks(200);
			server.runCommand("gamemode spectator @a");
			server.runCommand("execute as @a at @s run tp @s ~ ~5 ~-12 0 22");
			context.waitTicks(10);
			context.takeScreenshot(name + "-5-boss");
			boolean fighting = server.computeOnServer(s -> !BossFight.active().isEmpty());
			if (!fighting) {
				failures.add(copy.number + ": nothing woke in the boss's place");
			}
			server.runCommand("cca boss stop");
		}
		server.runCommand("execute as @a run cca copy go \"" + copy.number + "\"");
		context.waitTicks(10);
		server.runCommand("execute as @a at @s run tp @s ~40 ~ ~40");
		server.runCommand("gamerule spawn_mobs true");
		// The owner tests in creative, so something has to be living here for somebody in creative too.
		server.runCommand("gamemode creative @a");
		context.waitTicks(160);
		int seen = server.computeOnServer(s -> {
			int locals = 0;
			for (net.minecraft.world.entity.Entity each : CopyWorlds.level(copy).getAllEntities()) {
				locals += each.entityTags().contains("cc_copy_local") ? 1 : 0;
			}
			return locals;
		});
		System.out.println("[copies] " + copy.number + " shows " + seen + " of its own to somebody in creative");
		if (!copy.locals().isEmpty() && seen == 0) {
			failures.add(copy.number + ": nothing of its own came near somebody in creative");
		}
		server.runCommand("gamemode survival @a");
		context.waitTicks(160);
		server.runCommand("execute as @a run cca copy hunt");
		context.waitTicks(40);
		int[] living = server.computeOnServer(s -> {
			ServerLevel level = CopyWorlds.level(copy);
			int locals = 0, hunters = 0;
			for (net.minecraft.world.entity.Entity each : level.getAllEntities()) {
				locals += each.entityTags().contains("cc_copy_local") ? 1 : 0;
				hunters += each.entityTags().contains("cc_copy_hunter") ? 1 : 0;
			}
			return new int[] {locals - hunters, hunters};
		});
		System.out.println("[copies] " + copy.number + " has " + living[0] + " of its own near and " + living[1] + " hunting");
		if (!copy.locals().isEmpty() && living[0] == 0) {
			failures.add(copy.number + ": nothing of its own came near in ten seconds");
		}
		if (copy.hunter() != null && living[1] == 0) {
			failures.add(copy.number + ": its hunter did not come");
		}
		server.runCommand("gamemode spectator @a");
		server.runCommand("execute as @a at @s run tp @s ~ ~9 ~-16 0 28");
		context.waitTicks(10);
		context.takeScreenshot(name + "-6-locals");
		server.runCommand("gamerule spawn_mobs false");
		server.runCommand("kill @e[type=!minecraft:player]");
	}

	private static void look(ClientGameTestContext context, TestSingleplayerContext world, TestServerContext server, Copy copy, int[] at) {
		int back = (int) (at[3] * 0.8) + 8;
		server.runCommand(String.format(Locale.ROOT, "execute in civilcraft:%s run tp @a %d %d %d %d %d", copy.path(), at[0] - back, at[1] + at[4] / 2 + back * 2 / 3, at[2] - back, -45, 32));
		context.waitTicks(40);
		world.getConnection().waitForChunksRender();
	}

	/** Counts what there is round the way in and notes what is missing. */
	private static String measure(Copy copy, List<String> failures) {
		ServerLevel level = CopyWorlds.level(copy);
		CopySites sites = CopyWorlds.sites(copy);
		BlockPos at = sites.arrival();
		Set<String> biomes = new HashSet<>();
		for (int dx = -600; dx <= 600; dx += 60) {
			for (int dz = -600; dz <= 600; dz += 60) {
				if (dx * dx + dz * dz <= 600 * 600) {
					biomes.add(level.getChunkSource().getGenerator().getBiomeSource().createUncachedResolver(level.getChunkSource().randomState())
						.getNoiseBiome(at.getX() + dx >> 2, at.getY() >> 2, at.getZ() + dz >> 2).getRegisteredName());
				}
			}
		}
		Map<String, Integer> ores = new HashMap<>();
		Map<String, Integer> blocks = new HashMap<>();
		BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
		for (int x = at.getX() - 40; x < at.getX() + 40; x++) {
			for (int z = at.getZ() - 40; z < at.getZ() + 40; z++) {
				for (int y = level.getMinY(); y <= level.getMaxY(); y++) {
					String block = BuiltInRegistries.BLOCK.getKey(level.getBlockState(pos.set(x, y, z)).getBlock()).getPath();
					if (block.equals("air")) {
						continue;
					}
					blocks.merge(block, 1, Integer::sum);
					if (block.endsWith("_ore")) {
						ores.merge(block, 1, Integer::sum);
					}
				}
			}
		}
		if (biomes.size() < 3) {
			failures.add(copy.number + ": only " + biomes + " within 600 blocks of the tunnel");
		}
		for (Copy.Ore ore : copy.ores()) {
			if (!ores.containsKey(ore.blockId())) {
				failures.add(copy.number + ": no " + ore.blockId() + " near the tunnel");
			}
		}
		ores.keySet().removeIf(id -> copy.ores().stream().noneMatch(ore -> ore.blockId().equals(id)));
		List<String> common = blocks.entrySet().stream().sorted((a, b) -> b.getValue() - a.getValue()).limit(7).map(e -> e.getKey() + " " + e.getValue()).toList();
		return biomes.size() + " biomes " + biomes + ", ore " + ores + ", mostly " + common + ", tunnel at " + at.toShortString();
	}
}
