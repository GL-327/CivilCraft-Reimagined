package com.civilcraft.test;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.TreeMap;

import com.civilcraft.economy.Coins;
import com.civilcraft.economy.Ledger;
import com.civilcraft.economy.Reason;
import com.civilcraft.items.CustomItems;
import com.civilcraft.items.ItemData;
import com.civilcraft.mobs.boss.BossFight;
import com.civilcraft.mobs.boss.Move;
import com.civilcraft.skills.Skill;
import com.civilcraft.skills.Skills;
import com.civilcraft.slayer.Gear;
import com.civilcraft.slayer.Quests;
import com.civilcraft.slayer.SlayerFamily;
import com.civilcraft.slayer.SlayerTier;
import com.civilcraft.slayer.Slayers;
import com.civilcraft.stats.Mana;
import com.civilcraft.stats.PlayerStats;
import com.civilcraft.stats.Stat;
import com.civilcraft.stats.StatMap;
import com.civilcraft.stats.Vitals;
import com.civilcraft.stats.damage.DamageEvents;
import com.civilcraft.stats.damage.Hit;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestServerContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.core.BlockPos;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.Vec3;

/**
 * Fights every slayer boss and tier, plus the reference boss, with {@link SurvivalBot} in survival mode on normal
 * terrain, in the gear the fight is matched to, and prints one result line per fight. Run with {@code -Ptests=survival}.
 * Put fight names (one per line, e.g. {@code zombie:1}, {@code spider:2:trade}, {@code brute}, add {@code :rough}) in
 * {@code build/survival-fights.txt} to run only those.
 */
public class SurvivalCombatTest implements FabricClientGameTest {
	private static final int TIME_LIMIT_TICKS = 280 * 20;
	private static final String[] PIECES = {"_helmet", "_chestplate", "_leggings", "_boots"};
	private static final String[] ARMOR_ENCHANTS = {"aegis_pulse", "brambleguard", "second_wind", "quickstep"};
	private static final EquipmentSlot[] SLOTS = {EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET};
	private static final Map<String, String> SETS = Map.of("zombie", "gravecaller", "spider", "broodsilk", "skeleton", "ossuary",
		"slime", "bogmantle", "enderman", "nullweave", "piglin", "warplate", "warden", "echoplate");
	private static final Map<String, String> WEAPONS = Map.of("zombie", "grave_cleaver", "spider", "brood_fang", 
		"enderman", "rift_katana", "piglin", "warlord_halberd", "warden", "deepsworn_glaive");
	private static final Map<String, Integer> SET_TIER = Map.of("zombie", 2, "spider", 2, "skeleton", 2, "slime", 2,
		"enderman", 3, "piglin", 3, "warden", 4);

	/** What the damage hooks and the per-tick watcher collect during one fight. */
	private static final class Tally {
		BossFight fight;
		final Map<String, Double> taken = new TreeMap<>();
		double dealt;
		double biggestHit;
		double lowestHp = 1;
		int hits;
		int addHits;
		int deaths;
		int teleports;
		int bossWallTicks;
		int playerWallTicks;
		int farTicks;
		Vec3 lastBoss;
	}

	private record Fight(String name, String family, int tier, boolean dodges, boolean rough) {
	}

	private static volatile Tally tally;

	/** Stands in for reforges, enchants and relics, which do not exist yet: tops HP, Defense and Strength up to the tier row the boss is tuned for. */
	private static volatile StatMap topUp = StatMap.of();

	@Override
	public void runTest(ClientGameTestContext context) {
		if (!TestClient.selected("survival")) return;
		TestClient.quiet(context);

		try (TestSingleplayerContext world = context.worldBuilder().setUseConsistentSettings(false)
			.adjustSettings(settings -> settings.setSeed("civilcraft-bot")).create()) {
			TestServerContext server = world.getServer();
			world.getConnection().waitForChunksRender();
			for (String rule : List.of("spawn_mobs false", "advance_time false", "advance_weather false", "immediate_respawn true", "keep_inventory true")) {
				server.runCommand("gamerule " + rule);
			}
			server.runCommand("time set noon");
			server.runCommand("weather clear");
			server.runOnServer(SurvivalCombatTest::listen);
			System.out.println("[survival] generator " + server.computeOnServer(s -> s.overworld().getChunkSource().getGenerator().getClass().getSimpleName()));

			List<Fight> fights = server.computeOnServer(this::plan);
			System.out.println("[survival] fights: " + fights.stream().map(Fight::name).toList());
			Map<Boolean, Vec3> sites = new LinkedHashMap<>();
			for (Fight fight : fights) {
				Vec3 site = sites.get(fight.rough());
				if (site == null) {
					site = server.computeOnServer(s -> findSite(s, fight.rough()));
					sites.put(fight.rough(), site);
					System.out.println("[survival] " + (fight.rough() ? "rough" : "clearing") + " site " + site);
				}
				try {
					run(context, world, server, fight, site);
				} catch (RuntimeException e) {
					System.out.println("[survival] " + fight.name() + " ERROR " + e);
					e.printStackTrace(System.out);
				}
			}
		}
	}

	private List<Fight> plan(MinecraftServer server) {
		List<Fight> all = new ArrayList<>();
		all.add(new Fight("brute", "brute", 1, true, false));
		for (SlayerFamily family : Slayers.families()) {
			for (SlayerTier tier : family.tiers()) {
				all.add(new Fight(family.id() + ":" + tier.number(), family.id(), tier.number(), true, false));
			}
		}
		Path file = Path.of("..", "..", "survival-fights.txt");
		if (!Files.exists(file)) {
			return all;
		}
		List<Fight> wanted = new ArrayList<>();
		try {
			for (String line : Files.readAllLines(file)) {
				String[] part = line.trim().toLowerCase(Locale.ROOT).split(":");
				if (part[0].isEmpty()) continue;
				boolean trade = line.contains("trade");
				boolean rough = line.contains("rough");
				int tier = part.length > 1 && Character.isDigit(part[1].charAt(0)) ? Integer.parseInt(part[1]) : 1;
				wanted.add(new Fight(line.trim(), part[0], tier, !trade, rough));
			}
		} catch (java.io.IOException e) {
			throw new IllegalStateException(e);
		}
		return wanted;
	}

	private static void listen(MinecraftServer server) {
		PlayerStats.addSource((player, out) -> out.addAll(topUp));
		DamageEvents.PLAYER_KILLED.register((victim, killer, cause) -> {
			Tally t = tally;
			if (t != null) {
				t.deaths++;
			}
		});
		DamageEvents.AFTER_HIT.register((victim, attacker, amount, crit, kind) -> {
			Tally t = tally;
			if (t == null || t.fight == null) return;
			if (victim instanceof ServerPlayer player) {
				String source;
				if (kind == Hit.Kind.ENVIRONMENT || kind == Hit.Kind.TRUE) {
					source = "dot";
				} else if (attacker == t.fight.boss()) {
					Move move = t.fight.casting();
					source = move == null ? "basic" : move.name();
				} else {
					source = "adds";
				}
				if (!source.equals("basic")) {
					System.out.println(String.format("[hit] %s %.0f dist=%.1f bot=%s", source, amount, Math.hypot(player.getX() - t.fight.boss().getX(), player.getZ() - t.fight.boss().getZ()), SurvivalBot.state));
				}
				t.taken.merge(source, amount, Double::sum);
				double max = Vitals.maxHp(player);
				t.biggestHit = Math.max(t.biggestHit, amount / max);
				t.lowestHp = Math.min(t.lowestHp, Vitals.hp(player) / max);
			} else if (victim == t.fight.boss() && attacker instanceof ServerPlayer) {
				t.dealt += amount;
				t.hits++;
			} else if (attacker instanceof ServerPlayer) {
				t.addHits++;
			}
		});
		ServerTickEvents.END_SERVER_TICK.register(s -> {
			Tally t = tally;
			if (t == null || t.fight == null || s.getPlayerList().getPlayers().isEmpty()) return;
			ServerPlayer player = s.getPlayerList().getPlayers().getFirst();
			var boss = t.fight.boss();
			if (boss.noPhysics) return;
			Vec3 at = boss.position();
			if (t.lastBoss != null && Math.hypot(at.x - t.lastBoss.x, at.z - t.lastBoss.z) > 3) {
				t.teleports++;
			}
			t.lastBoss = at;
			if (boss.isInWall()) {
				if (t.bossWallTicks++ % 100 == 0) {
					System.out.println("[survival] boss in wall: eye block " + boss.level().getBlockState(BlockPos.containing(boss.getEyePosition())).getBlock());
				}
			}
			if (player.isAlive() && player.isInWall()) t.playerWallTicks++;
			if (player.isAlive() && Math.hypot(at.x - player.getX(), at.z - player.getZ()) > 10 && t.fight.casting() == null) t.farTicks++;
		});
	}

	private void run(ClientGameTestContext context, TestSingleplayerContext world, TestServerContext server, Fight fight, Vec3 site) {
		boolean brute = commandFor(fight) != null;
		server.runCommand("gamemode survival @a");
		server.runCommand(String.format(Locale.ROOT, "tp @a %.1f %.1f %.1f 0 8", site.x, site.y, site.z));
		context.waitTicks(20);
		String weapon = server.computeOnServer(s -> prepare(s, fight, site, brute));
		context.waitTicks(30);
		world.getConnection().waitForChunksRender();
		context.waitTicks(20);
		String stats = server.computeOnServer(s -> {
			ServerPlayer p = player(s);
			p.setHealth(p.getMaxHealth());
			Mana.restore(p, 1000);
			var all = PlayerStats.of(p);
			return String.format("dmg %.0f hp %.0f def %.0f str %.0f cc %.0f cd %.0f weapon %s topUp +%.0f/+%.0f/+%.0f", all.get(Stat.DAMAGE), Vitals.maxHp(p), all.get(Stat.DEFENSE), all.get(Stat.STRENGTH),
				all.get(Stat.CRIT_CHANCE), all.get(Stat.CRIT_DAMAGE), weapon, topUp.get(Stat.HEALTH), topUp.get(Stat.DEFENSE), topUp.get(Stat.STRENGTH));
		});

		Tally t = new Tally();
		long[] before = server.computeOnServer(s -> snapshot(player(s), fight));
		SurvivalBot bot = new SurvivalBot(context, server, fight.dodges(), "brood_fang".equals(weapon) ? weapon : "");
		String command = commandFor(fight);
		boolean started = command != null || server.computeOnServer(s -> begin(s, fight));
		if (command != null) {
			server.runCommand("execute as @a at @s run " + command);
		}
		if (!started) {
			System.out.println("[survival] " + fight.name() + " could not start");
			return;
		}
		BossFight boss = null;
		// A rift fights its waves first: the bot brawls with whatever comes until the guardian rises.
		int patience = fight.family().equals("rift") ? 4_000 : 600;
		for (int i = 0; i < patience && boss == null; i++) {
			if (!fight.family().equals("rift") || !bot.brawl()) {
				context.waitTick();
			}
			if (fight.family().equals("rift") && i % 600 == 0) {
				System.out.println("[survival] rift waiting: " + server.computeOnServer(s -> com.civilcraft.world.rift.Rifts.active().stream().map(r -> r.age() + "s done=" + r.done()).toList() + " mobs near " + player(s).level().getEntitiesOfClass(net.minecraft.world.entity.Mob.class, player(s).getBoundingBox().inflate(30)).size()));
			}
			boss = server.computeOnServer(s -> BossFight.active().isEmpty() ? null : BossFight.active().getFirst());
		}
		if (boss == null) {
			System.out.println("[survival] " + fight.name() + " no boss rose");
			return;
		}
		BossFight rose = boss;
		t.fight = rose;
		tally = t;
		int ticks = 0;
		int shot = 0;
		while (ticks < TIME_LIMIT_TICKS && bot.step(rose)) {
			ticks++;
			if (ticks == 400 || ticks == 1100) {
				context.takeScreenshot("survival-" + fight.name().replace(':', '-') + "-" + (++shot));
			}
		}
		bot.release();
		ticks -= 60;

		Tally done = t;
		boolean bossDead = server.computeOnServer(s -> rose.boss().isDeadOrDying() || rose.boss().isRemoved() && rose.boss().getHealth() <= 0);
		boolean playerAlive = t.deaths == 0;
		context.waitTicks(30);
		String drops = server.computeOnServer(s -> drops(s, site));
		for (int i = 0; i < 200 && bossDead && bot.collect(); i++) {
			// walking over the drops picks them up
		}
		bot.release();
		context.waitTicks(10);
		long[] after = server.computeOnServer(s -> snapshot(player(s), fight));
		tally = null;

		String winner = bossDead ? "PLAYER" : playerAlive ? "NOBODY(timeout/failed)" : "BOSS";
		StringBuilder line = new StringBuilder("[survival] ").append(fight.name()).append(fight.dodges() ? " dodge" : " trade")
			.append(" [").append(stats).append("] winner=").append(winner)
			.append(String.format(" ttk=%.1fs", ticks / 20.0));
		line.append(" taken={");
		double total = 0;
		for (var e : done.taken.entrySet()) {
			line.append(e.getKey()).append('=').append(Math.round(e.getValue())).append(' ');
			total += e.getValue();
		}
		line.append("} total=").append(Math.round(total))
			.append(String.format(" biggestHit=%.0f%% lowestHp=%.0f%%", done.biggestHit * 100, done.lowestHp * 100))
			.append(String.format(" dealt=%.0f/%.0f avgHit=%.0f", done.dealt, Vitals.maxHp(rose.boss()), done.dealt / Math.max(1, done.hits)))
			.append(" hits=").append(done.hits).append("+").append(done.addHits).append("adds").append(" swings=").append(bot.swings).append(" missed=").append(Math.max(0, bot.swings - done.hits - done.addHits))
			.append(" lunges=").append(bot.lunges).append(" dodged=").append(bot.dodged).append(" apples=").append(bot.ateApples)
			.append(" bossTeleports=").append(done.teleports).append(" bossWall=").append(done.bossWallTicks).append(" playerWall=").append(done.playerWallTicks)
			.append(" bossFar=").append(done.farTicks / 20).append('s')
			.append(" deaths=").append(done.deaths)
			.append(" drops=[").append(drops).append(']')
			.append(" slayerXp=+").append(after[0] - before[0])
			.append(" combatXp=+").append(after[1] - before[1])
			.append(" coins=+").append(after[2] - before[2])
			.append(" ledger=+").append(after[3] - before[3]);
		System.out.println(line);
		context.takeScreenshot("survival-" + fight.name().replace(':', '-') + "-end");
		server.runCommand("cca boss stop");
		context.waitTicks(80);
	}

	/** The admin command that starts a fight that is not a slayer quest, or null. */
	private static String commandFor(Fight fight) {
		return switch (fight.family()) {
			case "brute" -> "cca boss test";
			case "world" -> "cca event boss stone_colossus";
			case "rift" -> "cca rift open thornwild 2";
			default -> null;
		};
	}

	private static ServerPlayer player(MinecraftServer server) {
		return server.getPlayerList().getPlayers().getFirst();
	}

	/** Slayer XP, Combat XP (x100 to keep fractions), purse and the ledger's slayer rewards. */
	private static long[] snapshot(ServerPlayer player, Fight fight) {
		SlayerFamily family = Slayers.family(fight.family());
		long slayerXp = family == null ? 0 : Slayers.xp(player.getUUID(), family.mobs());
		return new long[] {slayerXp, Math.round(Skills.xp(player, Skill.COMBAT)), Coins.purse(player.getUUID()), Ledger.created(Reason.SLAYER_REWARD, 1)};
	}

	/** Gear, food, full health, standing on the site; returns the weapon id. */
	private String prepare(MinecraftServer server, Fight fight, Vec3 site, boolean brute) {
		ServerPlayer player = player(server);
		ServerLevel level = player.level();
		for (BossFight active : BossFight.active()) {
			active.stop("");
		}
		player.removeAllEffects();
		player.getInventory().clearContent();
		player.getFoodData().setFoodLevel(20);

		Gear row = fight.family().equals("brute") ? Gear.G1 : fight.family().equals("world") ? Gear.G3 : brute ? Gear.G2 : tierGear(fight);
		int need = row.label.charAt(1) - '0';
		Skills.setLevel(player, Skill.COMBAT, 10 * need);
		String family = brute ? "zombie" : fight.family();
		String set = "wildstalker";
		String weapon = "feral_blade";
		boolean ascended = false;
		if (need >= 2) {
			int own = SET_TIER.getOrDefault(family, 2);
			String useFamily = need < own ? "zombie" : family;
			set = SETS.get(useFamily);
			ascended = need > SET_TIER.getOrDefault(useFamily, 2);
			weapon = WEAPONS.getOrDefault(useFamily, "grave_cleaver");
		}
		for (int i = 0; i < PIECES.length; i++) {
			ItemStack piece = CustomItems.stack(set + PIECES[i], 1);
			ItemData.setReforge(piece, "sturdy");
			ItemData.setEnchant(piece, ARMOR_ENCHANTS[i], 2);
			if (ascended) ItemData.setUpgraded(piece, true);
			player.setItemSlot(SLOTS[i], piece);
		}
		ItemStack sword = CustomItems.stack(weapon, 1);
		ItemData.setReforge(sword, "brutal");
		ItemData.setEnchant(sword, "giants_bane", 3);
		ItemData.setEnchant(sword, "leeching", 2);
		if (ascended) ItemData.setUpgraded(sword, true);
		player.getInventory().setItem(0, sword);
		player.getInventory().setItem(1, new ItemStack(Items.GOLDEN_APPLE, 3));
		topUp = StatMap.of();
		PlayerStats.invalidate(player);
		StatMap bare = PlayerStats.of(player).copy();
		// The row's average hit is what the boss tuning assumes; reforges, enchants, relics and pets that do not exist for the bot make up the difference.
		double average = switch (row) {
			case G1 -> 200;
			case G1_PLUS -> 280;
			case G2 -> 600;
			case G2_PLUS -> 800;
			case G3 -> 1_900;
			case G3_PLUS -> 2_500;
			case G4 -> 5_700;
		};
		double crit = 1 + Math.min(100, bare.get(Stat.CRIT_CHANCE)) / 100 * bare.get(Stat.CRIT_DAMAGE) / 100;
		// Measured hits land at about 75% of the formula (swing cooldown, boss defense), so aim a third higher.
		double strength = (average * 1.33 / ((5 + bare.get(Stat.DAMAGE)) * crit) - 1) * 100;
		topUp = StatMap.of(Stat.HEALTH, Math.max(0, row.hp - bare.get(Stat.HEALTH)), Stat.DEFENSE, Math.max(0, row.defense - bare.get(Stat.DEFENSE)),
			Stat.STRENGTH, Math.max(0, strength - bare.get(Stat.STRENGTH)));
		PlayerStats.invalidate(player);
		SlayerFamily slayer = Slayers.family(fight.family());
		if (slayer != null) {
			for (SlayerFamily each : Slayers.families()) {
				Slayers.setLevel(player.getUUID(), each, 3);
			}
			Coins.give(player.getUUID(), 100_000, Reason.ADMIN, "survival bot");
		}
		for (ItemEntity item : level.getEntitiesOfClass(ItemEntity.class, player.getBoundingBox().inflate(60))) {
			item.discard();
		}
		return weapon;
	}

	private static Gear tierGear(Fight fight) {
		SlayerFamily family = Slayers.family(fight.family());
		SlayerTier tier = family == null ? null : family.tier(fight.tier());
		return tier == null ? Gear.G1 : tier.gear();
	}

	private boolean begin(MinecraftServer server, Fight fight) {
		ServerPlayer player = player(server);
		SlayerFamily family = Slayers.family(fight.family());
		SlayerTier tier = family == null ? null : family.tier(fight.tier());
		if (tier == null) return false;
		String denied = Quests.start(player, family, tier);
		if (denied != null) {
			System.out.println("[survival] quest refused: " + denied);
			return false;
		}
		return Quests.fill(player);
	}

	private String drops(MinecraftServer server, Vec3 site) {
		ServerPlayer player = player(server);
		Map<String, Integer> counts = new TreeMap<>();
		for (ItemEntity item : player.level().getEntitiesOfClass(ItemEntity.class, player.getBoundingBox().inflate(40, 20, 40))) {
			ItemStack stack = item.getItem();
			String id = CustomItems.idOf(stack);
			counts.merge(id != null ? id : stack.getItem().toString(), stack.getCount(), Integer::sum);
		}
		return counts.toString();
	}

	/**
	 * The flattest open ground (a clearing) or the roughest dry slope (rough) among a few spots outside the Capitol,
	 * judged by sampling heights across a 32 block square.
	 */
	private Vec3 findSite(MinecraftServer server, boolean rough) {
		ServerLevel level = server.overworld();
		Vec3 best = null;
		double bestScore = Double.MAX_VALUE;
		for (int i = 0; i < 24; i++) {
			double angle = Math.PI * 2 * i / 24 * 5;
			int ring = 480 + 40 * (i / 6);
			int x = (int) (Math.cos(angle) * ring);
			int z = (int) (Math.sin(angle) * ring);
			int low = Integer.MAX_VALUE, high = Integer.MIN_VALUE, trees = 0, wet = 0;
			for (int dx = -16; dx <= 16; dx += 16) {
				for (int dz = -16; dz <= 16; dz += 16) {
					// Height lookups see nothing in a chunk that is not generated yet.
					level.getChunk((x + dx) >> 4, (z + dz) >> 4);
				}
			}
			for (int dx = -16; dx <= 16; dx += 8) {
				for (int dz = -16; dz <= 16; dz += 8) {
					int floor = level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x + dx, z + dz);
					int top = level.getHeight(Heightmap.Types.MOTION_BLOCKING, x + dx, z + dz);
					if (!level.getBlockState(new BlockPos(x + dx, floor - 1, z + dz)).getFluidState().isEmpty()) {
						wet++;
					}
					low = Math.min(low, floor);
					high = Math.max(high, floor);
					if (top > floor) trees++;
				}
			}
			int range = high - low;
			double score = wet * 20 + (rough ? Math.abs(range - 7) * 3 : range * 3 + trees);
						if (score < bestScore) {
				bestScore = score;
				best = new Vec3(x + 0.5, level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x, z) + 1, z + 0.5);
			}
		}
		return best;
	}
}
