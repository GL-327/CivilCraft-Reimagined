package com.civilcraft.test;

import com.civilcraft.core.config.Config;
import com.civilcraft.economy.Coins;
import com.civilcraft.economy.Reason;
import com.civilcraft.items.CustomItems;
import com.civilcraft.mobs.Mobs;
import com.civilcraft.mobs.boss.BossFight;
import com.civilcraft.skills.Skill;
import com.civilcraft.skills.Skills;
import com.civilcraft.slayer.Quests;
import com.civilcraft.slayer.SlayerFamily;
import com.civilcraft.slayer.Slayers;
import com.civilcraft.stats.Vitals;
import com.civilcraft.stats.damage.Damage;
import com.civilcraft.stats.damage.Hit;
import com.civilcraft.world.end.End;
import com.civilcraft.world.rift.Rifts;
import com.civilcraft.world.station.Station;
import com.civilcraft.world.station.StationTypes;
import com.civilcraft.world.station.Stations;
import com.mojang.blaze3d.platform.InputConstants;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.function.Predicate;
import java.util.regex.Pattern;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestServerContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.fabricmc.fabric.api.client.message.v1.ClientReceiveMessageEvents;
import net.minecraft.commands.arguments.EntityAnchorArgument;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.inventory.ContainerInput;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;

/**
 * Fights played as a survival player: the three arena bosses to the death, one bounty from the board to the pay, the
 * Understudy, a tunnel with its waves and guardian, a Nemesis, a thin spot and a gift, the Transit Device guard, the End
 * hazards and the Voidwright. Run with {@code -Ptests=play-fights}. What works is asserted by printing; what is wrong is
 * printed as {@code [P2 BUG]} lines and collected in build/play/P2-dump.txt, so a run always finishes.
 */
public class PlayFightsTest implements FabricClientGameTest {
	private static final Pattern STRAY = Pattern.compile("&[0-9a-fk-or]|\u00a7|\u2014|\\bnull\\b|%s|\\$\\{|NaN|Infinity|\\{\\}");
	private static final Path OUT = Path.of("C:/Users/Gathe/Desktop/CivilCraft Reimagined/build/play");
	private static final List<String> NOTES = new ArrayList<>();
	private static final List<String> CHAT = new ArrayList<>();
	private static int bugs;

	@Override
	public void runTest(ClientGameTestContext context) {
		if (!TestClient.selected("play-fights")) return;
		TestClient.quiet(context);
		ClientReceiveMessageEvents.GAME.register((message, overlay) -> {
			if (!overlay) {
				synchronized (CHAT) {
					CHAT.add(message.getString());
				}
			}
		});
		long mark = System.nanoTime();
		try (TestSingleplayerContext world = context.worldBuilder().setUseConsistentSettings(false)
			.adjustSettings(settings -> {
				settings.setSeed("civilcraft-bot");
				settings.setAllowCommands(true);
			}).create()) {
			TestServerContext server = world.getServer();
			world.getConnection().waitForChunksRender();
			for (String rule : List.of("spawn_mobs false", "advance_time false", "advance_weather false", "immediate_respawn true", "keep_inventory true")) {
				server.runCommand("gamerule " + rule);
			}
			server.runCommand("time set noon");
			server.runCommand("weather clear");
			server.runCommand("gamemode survival @a");
			note("started");
			for (String boss : List.of("benchmark", "highwater", "second_sun")) {
				step("boss " + boss, () -> arenaBoss(context, world, server, boss));
			}
			// The three arenas alone take four minutes, so a run can ask for just them: -Ptests=play-fights,arenas-only
			if (TestClient.selected("arenas-only")) {
				write();
				return;
			}
			step("bounty", () -> bounty(context, world, server));
			step("rift", () -> rift(context, world, server));
			step("nemesis", () -> nemesis(context, world, server));
			step("copyFights", () -> copyFights(context, world, server));
			step("end", () -> end(context, world, server));
		}
		synchronized (CHAT) {
			for (String line : CHAT) {
				NOTES.add("chat: " + line);
				if (STRAY.matcher(line).find()) {
					bug("stray text in chat: " + line);
				}
			}
		}
		write();
		System.out.println("[P2] done, " + bugs + " bug lines, " + (System.nanoTime() - mark) / 1_000_000_000L + "s");
	}

	// ------------------------------------------------------------------ the three arena bosses

	private void arenaBoss(ClientGameTestContext context, TestSingleplayerContext world, TestServerContext server, String id) {
		server.runCommand("gamemode survival @a");
		server.runCommand("effect give @a minecraft:resistance 99999 4 true");
		boolean up = false;
		int[] before = new int[1];
		BlockPos[] site = new BlockPos[1];
		java.util.Map<BlockPos, net.minecraft.world.level.block.state.BlockState> ground = new java.util.HashMap<>();
		for (int attempt = 0; attempt < 4 && !up; attempt++) {
			server.runCommand("gamemode creative @a");
			server.runCommand("execute as @a at @s run spreadplayers ~" + (attempt == 0 ? 900 : 300) + " ~" + (attempt == 0 ? 0 : 700) + " 0 2 false @s");
			context.waitTicks(60);
			server.runCommand("gamemode survival @a");
			world.getConnection().waitForChunksRender();
			server.runOnServer(s -> pad(player(s), 42));
			context.waitTicks(20);
			site[0] = onServer(server, p -> p.blockPosition());
			before[0] = onServer(server, p -> hash(p.level(), site[0]));
			doGround(server, site, ground);
			int mark = chatMark();
			server.runOnServer(s -> s.getCommands().performPrefixedCommand(player(s).createCommandSourceStack(), "cca event boss " + id));
			context.waitTicks(20);
			up = onServer(server, p -> !BossFight.active().isEmpty());
			if (!up) {
				note(id + " refused at attempt " + attempt + ": " + String.join(" / ", chatSince(mark)));
			}
		}
		if (!up) {
			bug(id + ": cca event boss never started a fight in four tries");
			return;
		}
		context.waitTicks(100);
		int during = onServer(server, p -> hash(p.level(), site[0]));
		expect(during != before[0], id + ": the arena changed the ground while the fight is on");
		long purse = onServer(server, p -> Coins.purse(p.getUUID()));
		int items = onServer(server, p -> countItems(p));
		face(server);
		context.waitTicks(5);
		context.takeScreenshot("p2-" + id + "-start");
		String summary = beat(context, server, "p2-" + id, "", 400, 0.03);
		note(id + " fight: " + summary);
		context.waitTicks(40);
		face(server);
		context.takeScreenshot("p2-" + id + "-loot");
		long coins = onServer(server, p -> Coins.purse(p.getUUID())) - purse;
		int dropped = onServer(server, p -> p.level().getEntitiesOfClass(ItemEntity.class, p.getBoundingBox().inflate(70)).size());
		int gained = onServer(server, p -> countItems(p)) - items;
		note(id + " reward: coins +" + coins + ", item entities on the ground " + dropped + ", items in the bag +" + gained);
		expect(coins > 0, id + ": coins arrived (+" + coins + ")");
		expect(dropped + gained > 0, id + ": loot arrived (on ground " + dropped + ", in bag " + gained + ")");
		expect(onServer(server, p -> BossFight.active().isEmpty()), id + ": the fight is over after the boss died");
		context.waitTicks(450);
		context.takeScreenshot("p2-" + id + "-lingering");
		context.waitTicks(450);
		context.takeScreenshot("p2-" + id + "-after");
		String left = onServer(server, p -> changed(p.level(), site[0], ground));
		expect(left == null, id + ": the ground came back as it was" + (left == null ? "" : ", but " + left));
		server.runCommand("kill @e[type=item]");
	}

	// ------------------------------------------------------------------ bounty and the Understudy

	private void bounty(ClientGameTestContext context, TestSingleplayerContext world, TestServerContext server) {
		fresh(context, world, server, 500, 0);
		server.runCommand("effect give @a minecraft:resistance 99999 4 true");
		server.runCommand("gamemode survival @a");
		String familyId = onServer(server, p -> {
			Skills.setLevel(p, Skill.COMBAT, 40);
			Coins.give(p.getUUID(), 20_000_000L, Reason.ADMIN, "play fights");
			return Slayers.families().iterator().next().id();
		});
		note("bounty family: " + familyId);
		// The board a player opens by command: it must say contracts are signed at an altar.
		server.runCommand("execute as @a run bounty");
		context.waitTicks(12);
		List<String> board = dump(context, "bounty board");
		context.takeScreenshot("p2-bounty-board");
		expect(board.stream().anyMatch(l -> l.contains("Signed at the altar") || l.contains("Bounty Board")), "the /bounty board opens and has a header");
		int family = findSlot(board, ((Object) onServer(server, p -> Slayers.family(familyId).name())).toString());
		if (family >= 0) {
			left(context, family);
			List<String> tiers = dump(context, "tier menu from the board");
			expect(tiers.stream().anyMatch(l -> l.contains("Sign it at a Bounty Altar") || l.contains("Signed at the altar")), "the board's tier menu says to sign at an altar");
		}
		close(context);
		// The altar.
		boolean placed = onServer(server, p -> {
			BlockPos at = p.blockPosition().relative(Direction.EAST, 3);
			ServerLevel level = p.level();
			level.setBlockAndUpdate(at.below(), Blocks.STONE.defaultBlockState());
			level.setBlockAndUpdate(at, Blocks.AIR.defaultBlockState());
			Station station = Stations.place(StationTypes.get("slayer_altar"), level, at, Direction.WEST, p.getUUID());
			return station != null;
		});
		expect(placed, "a Bounty Altar placed");
		context.waitTicks(10);
		long purse = onServer(server, p -> Coins.purse(p.getUUID()));
		openAltar(server);
		context.waitTicks(12);
		List<String> altar = dump(context, "altar");
		context.takeScreenshot("p2-bounty-altar");
		int rows = menuSize(context) / 9;
		int slot = findSlot(altar, onServer(server, p -> Slayers.family(familyId).name()));
		if (slot < 0) {
			bug("the altar menu has no icon for the family " + familyId);
			return;
		}
		hover(context, rows, slot);
		context.takeScreenshot("p2-bounty-family-tooltip");
		left(context, slot);
		List<String> tiers = dump(context, "tier menu at the altar");
		context.takeScreenshot("p2-bounty-tiers");
		int tier = findSlot(tiers, "| Tier I |");
		if (tier < 0) {
			bug("no pickable Tier I icon at the altar: " + tiers);
			return;
		}
		left(context, tier);
		List<String> picked = dump(context, "tier picked");
		context.takeScreenshot("p2-bounty-picked");
		int sign = findSlot(picked, "Sign and pay");
		if (sign < 0) {
			bug("no sign button after picking tier I: " + picked);
			return;
		}
		hover(context, menuSize(context) / 9, sign);
		context.takeScreenshot("p2-bounty-sign-tooltip");
		left(context, sign);
		context.waitTicks(10);
		boolean signed = onServer(server, p -> Slayers.quest(p) != null);
		long paid = purse - onServer(server, p -> Coins.purse(p.getUUID()));
		expect(signed, "the contract is signed");
		long fee = onServer(server, p -> Quests.fee(Slayers.family(familyId).tier(1)));
		expect(paid == fee, "the fee taken is the fee shown (" + paid + " vs " + fee + ")");
		context.takeScreenshot("p2-bounty-signed-bar");
		// Charge it as an admin (killing the wild kind is a long grind), then the specimen should come to open ground.
		server.runCommand("execute as @a run cca bounty charge");
		context.waitTicks(5);
		boolean charged = onServer(server, p -> Slayers.quest(p) != null);
		note("charge ran, quest still held: " + charged);
		long unclaimedBefore = onServer(server, p -> (long) Quests.unclaimed(p).size());
		String summary = beat(context, server, "p2-bounty", "", 400, 0.04);
		note("bounty fight: " + summary);
		context.waitTicks(30);
		long owed = onServer(server, p -> (long) Quests.unclaimed(p).size());
		expect(owed == unclaimedBefore + 1, "a won contract waits as pay on the board (unclaimed " + unclaimedBefore + " then " + owed + ")");
		long purseWon = onServer(server, p -> Coins.purse(p.getUUID()));
		server.runCommand("execute as @a run bounty");
		context.waitTicks(12);
		List<String> pay = dump(context, "board with pay");
		context.takeScreenshot("p2-bounty-pay");
		int collect = findSlot(pay, "Collect your pay");
		if (collect < 0) {
			bug("the board has no Collect your pay button after the win: " + pay);
			return;
		}
		hover(context, menuSize(context) / 9, collect);
		context.takeScreenshot("p2-bounty-collect-tooltip");
		long expected = onServer(server, p -> Slayers.family(familyId).tier(1).coins());
		left(context, collect);
		long got = onServer(server, p -> Coins.purse(p.getUUID())) - purseWon;
		expect(got == expected, "claiming paid the coins listed (" + got + " vs " + expected + ")");
		expect(onServer(server, p -> Quests.unclaimed(p).isEmpty()), "nothing left to collect after the claim");
		context.takeScreenshot("p2-bounty-after-claim");
		close(context);

		// The Understudy from the altar, on a flat clearing (it refuses rough ground).
		server.runOnServer(s -> {
			ServerPlayer p = player(s);
			BlockPos at = p.blockPosition();
			for (int dx = -24; dx <= 24; dx++) {
				for (int dz = -24; dz <= 24; dz++) {
					if (Math.abs(dx - 3) <= 1 && Math.abs(dz) <= 1) continue;
					p.level().setBlockAndUpdate(at.offset(dx, -1, dz), Blocks.STONE.defaultBlockState());
					for (int dy = 0; dy <= 14; dy++) {
						p.level().setBlockAndUpdate(at.offset(dx, dy, dz), Blocks.AIR.defaultBlockState());
					}
				}
			}
		});
		context.waitTicks(20);
		long price = Config.get().understudyPrice;
		long before = onServer(server, p -> Coins.purse(p.getUUID()));
		openAltar(server);
		context.waitTicks(12);
		List<String> menu = dump(context, "altar for the understudy");
		int under = findSlot(menu, "The Understudy");
		if (under < 0) {
			bug("the altar has no Understudy icon");
			return;
		}
		hover(context, menuSize(context) / 9, under);
		context.takeScreenshot("p2-understudy-icon");
		left(context, under);
		List<String> confirm = dump(context, "understudy confirm");
		context.takeScreenshot("p2-understudy-confirm");
		int yes = findSlot(confirm, "Confirm");
		if (yes < 0) {
			bug("no Confirm button in the Understudy question: " + confirm);
			return;
		}
		left(context, yes);
		context.waitTicks(40);
		context.takeScreenshot("p2-understudy-countdown");
		expect(before - onServer(server, p -> Coins.purse(p.getUUID())) == price, "the Understudy price was taken once");
		context.waitTicks(120);
		face(server);
		context.takeScreenshot("p2-understudy-start");
		String under2 = beat(context, server, "p2-understudy", "UnderstudyFight", 400, 0.02);
		note("understudy fight: " + under2);
		context.waitTicks(30);
		context.takeScreenshot("p2-understudy-end");
		server.runCommand("cca boss stop");
	}

	// ------------------------------------------------------------------ a tunnel

	private void rift(ClientGameTestContext context, TestSingleplayerContext world, TestServerContext server) {
		fresh(context, world, server, 0, 500);
		server.runCommand("effect give @a minecraft:resistance 99999 4 true");
		server.runCommand("gamemode survival @a");
		server.runCommand("cca rift close");
		int mark = chatMark();
		long purse = onServer(server, p -> Coins.purse(p.getUUID()));
		int items = onServer(server, p -> countItems(p));
		server.runCommand("execute as @a at @s run cca rift open thornwild 1");
		context.waitTicks(20);
		boolean open = onServer(server, p -> !Rifts.active().isEmpty());
		expect(open, "cca rift open made a tunnel");
		if (!open) {
			return;
		}
		// Walk into it.
		server.runOnServer(s -> {
			ServerPlayer p = player(s);
			Vec3 c = Rifts.active().stream().filter(r -> r.type.id.equals("thornwild")).findFirst().orElse(Rifts.active().getFirst()).centre;
			p.teleportTo(c.x + 2, c.y, c.z);
		});
		context.waitTicks(40);
		face(server);
		context.takeScreenshot("p2-rift-open");
		int waveShots = 0;
		boolean guardian = false;
		int maxWave = 0;
		for (int i = 0; i < 700 && !guardian; i++) {
			context.waitTicks(10);
			int[] state = server.computeOnServer(s -> {
				ServerPlayer p = player(s);
				p.setHealth(p.getMaxHealth());
				int killed = 0;
				for (Mob m : p.level().getEntitiesOfClass(Mob.class, p.getBoundingBox().inflate(60))) {
					boolean tagged = m.entityTags().stream().anyMatch(t -> t.startsWith("cc_rift_"));
					boolean boss = BossFight.of(m) != null;
					if (tagged && !boss && m.isAlive()) {
						Damage.deal(m, p, Hit.trueDamage(1_000_000_000).ignoringIFrames());
						killed++;
					}
				}
				return new int[] {killed, BossFight.active().isEmpty() ? 0 : 1};
			});
			guardian = state[1] == 1;
			maxWave = Math.max(maxWave, state[0]);
			if (state[0] > 0 && waveShots < 2) {
				waveShots++;
				context.takeScreenshot("p2-rift-wave" + waveShots);
			}
		}
		for (String line : chatSince(mark)) {
			note("rift chat: " + line);
		}
		expect(guardian, "the tunnel's waves ended in a guardian");
		if (!guardian) {
			server.runCommand("cca rift close");
			return;
		}
		face(server);
		context.waitTicks(20);
		context.takeScreenshot("p2-rift-guardian");
		String summary = beat(context, server, "p2-rift", "RiftGuardian", 400, 0.04);
		note("rift guardian: " + summary);
		context.waitTicks(40);
		boolean cleared = onServer(server, p -> Rifts.active().stream().filter(r -> r.type.id.equals("thornwild")).allMatch(r -> r.cleared()));
		expect(cleared, "the rift counts as cleared once the guardian is down");
		long coins = onServer(server, p -> Coins.purse(p.getUUID())) - purse;
		int gained = onServer(server, p -> countItems(p)) - items;
		note("rift reward: coins +" + coins + " items +" + gained);
		expect(coins > 0, "rift paid coins (+" + coins + ")");
		expect(gained > 0, "rift gave shards or items (+" + gained + ")");
		context.takeScreenshot("p2-rift-done");
		server.runCommand("cca rift close");
	}

	// ------------------------------------------------------------------ a nemesis

	private void nemesis(ClientGameTestContext context, TestSingleplayerContext world, TestServerContext server) {
		fresh(context, world, server, 500, 0);
		server.runCommand("effect give @a minecraft:resistance 99999 4 true");
		server.runCommand("gamemode survival @a");
		int mark = chatMark();
		server.runCommand("execute as @a run cca nemesis give @s");
		context.waitTicks(10);
		boolean found = false;
		for (int i = 0; i < 60 && !found; i++) {
			context.waitTicks(10);
			found = onServer(server, p -> !nemesisMobs(p).isEmpty());
			if (i == 12) {
				context.takeScreenshot("p2-nemesis-entrance");
			}
		}
		note("nemesis chat: " + String.join(" / ", chatSince(mark)));
		expect(found, "the Nemesis came for the player after cca nemesis give");
		if (!found) {
			server.runCommand("execute as @a run cca nemesis clear @s");
			return;
		}
		server.runOnServer(s -> {
			ServerPlayer p = player(s);
			Mob m = nemesisMobs(p).getFirst();
			p.lookAt(EntityAnchorArgument.Anchor.EYES, m.position().add(0, 1, 0));
		});
		context.waitTicks(20);
		context.takeScreenshot("p2-nemesis-here");
		long purse = onServer(server, p -> Coins.purse(p.getUUID()));
		int mark2 = chatMark();
		for (int i = 0; i < 80; i++) {
			boolean left = server.computeOnServer(s -> {
				ServerPlayer p = player(s);
				p.setHealth(p.getMaxHealth());
				List<Mob> list = nemesisMobs(p);
				for (Mob m : list) {
					Damage.deal(m, p, Hit.trueDamage(Vitals.maxHp(m) * 0.2).ignoringIFrames());
				}
				return !list.isEmpty();
			});
			context.waitTicks(10);
			if (!left) {
				break;
			}
		}
		context.waitTicks(20);
		context.takeScreenshot("p2-nemesis-slain");
		long coins = onServer(server, p -> Coins.purse(p.getUUID())) - purse;
		String slain = String.join(" / ", chatSince(mark2));
		note("nemesis end chat: " + slain + " coins +" + coins);
		expect(slain.contains("Nemesis slain"), "the kill was announced as Nemesis slain");
		expect(coins > 0, "the Nemesis paid coins (+" + coins + ")");
		server.runCommand("execute as @a run cca nemesis clear @s");
	}

	private static List<Mob> nemesisMobs(ServerPlayer p) {
		List<Mob> list = new ArrayList<>();
		for (Mob m : p.level().getEntitiesOfClass(Mob.class, p.getBoundingBox().inflate(90))) {
			String type = Mobs.profile(m).typeId();
			if (m.isAlive() && type != null && type.startsWith("nemesis_")) {
				list.add(m);
			}
		}
		return list;
	}

	// ------------------------------------------------------------------ copies: thin spot, gift, device guard

	private void copyFights(ClientGameTestContext context, TestSingleplayerContext world, TestServerContext server) throws Exception {
		server.runCommand("effect give @a minecraft:resistance 99999 4 true");
		server.runCommand("gamemode survival @a");
		// A thin spot in copy 5 (it will not show with mob spawning off).
		server.runCommand("gamerule spawn_mobs true");
		server.runCommand("execute as @a run cca copy 5");
		context.waitTicks(80);
		world.getConnection().waitForChunksRender();
		int mark = chatMark();
		server.runCommand("execute as @a run cca thinspot");
		context.waitTicks(10);
		Class<?> anomalies = Class.forName("com.civilcraft.world.tunnel.Anomalies");
		Field active = anomalies.getDeclaredField("ACTIVE");
		active.setAccessible(true);
		Object spot = server.computeOnServer(s -> {
			try {
				return ((Map<?, ?>) active.get(null)).get(5);
			} catch (Exception e) {
				throw new IllegalStateException(e);
			}
		});
		note("thinspot chat: " + String.join(" / ", chatSince(mark)));
		expect(spot != null, "cca thinspot made a thin spot in copy 5");
		if (spot != null) {
			Class<?> spotClass = spot.getClass();
			Method centre = spotClass.getDeclaredMethod("centre");
			Method phase = spotClass.getDeclaredMethod("phase");
			Method claim = spotClass.getDeclaredMethod("claim", ServerPlayer.class);
			centre.setAccessible(true);
			phase.setAccessible(true);
			claim.setAccessible(true);
			context.takeScreenshot("p2-thinspot-marked");
			server.runOnServer(s -> {
				try {
					Vec3 c = (Vec3) centre.invoke(spot);
					player(s).teleportTo(c.x, c.y, c.z);
				} catch (Exception e) {
					throw new IllegalStateException(e);
				}
			});
			context.waitTicks(40);
			context.takeScreenshot("p2-thinspot-open");
			String last = "";
			int shots = 0;
			for (int i = 0; i < 400 && !last.equals("CACHE"); i++) {
				context.waitTicks(10);
				last = server.computeOnServer(s -> {
					try {
						ServerPlayer p = player(s);
						p.setHealth(p.getMaxHealth());
						int killed = 0;
						for (Mob m : p.level().getEntitiesOfClass(Mob.class, p.getBoundingBox().inflate(60))) {
							if (m.isAlive() && m.entityTags().contains("cc_thin_spot")) {
								Damage.deal(m, p, Hit.trueDamage(1_000_000_000).ignoringIFrames());
								killed++;
							}
						}
						return killed + ":" + phase.invoke(spot);
					} catch (Exception e) {
						throw new IllegalStateException(e);
					}
				});
				if (last.startsWith("0:") == false && shots < 2) {
					shots++;
					context.takeScreenshot("p2-thinspot-wave" + shots);
				}
				last = last.substring(last.indexOf(':') + 1);
			}
			expect(last.equals("CACHE"), "the thin spot ended in a cache after its waves (phase " + last + ")");
			context.takeScreenshot("p2-thinspot-cache");
			long purse = onServer(server, p -> Coins.purse(p.getUUID()));
			int items = onServer(server, p -> countItems(p));
			int mark2 = chatMark();
			server.runOnServer(s -> {
				try {
					claim.invoke(spot, player(s));
				} catch (Exception e) {
					throw new IllegalStateException(e);
				}
			});
			context.waitTicks(20);
			context.takeScreenshot("p2-thinspot-claimed");
			long coins = onServer(server, p -> Coins.purse(p.getUUID())) - purse;
			note("thinspot cache: coins +" + coins + " items +" + (onServer(server, p -> countItems(p)) - items) + " chat " + String.join(" / ", chatSince(mark2)));
			expect(coins > 0, "the cache paid coins (+" + coins + ")");
		}
		server.runCommand("execute as @a run cca tunnel leave");
		server.runCommand("gamerule spawn_mobs false");
		context.waitTicks(40);

		// A gift in copy 101.
		server.runCommand("execute as @a run cca copy 101");
		context.waitTicks(80);
		world.getConnection().waitForChunksRender();
		int items = onServer(server, p -> countItems(p));
		server.runCommand("execute as @a run cca gift");
		context.waitTicks(30);
		context.takeScreenshot("p2-gift-falling");
		boolean landed = false;
		for (int i = 0; i < 60 && !landed; i++) {
			context.waitTicks(10);
			landed = onServer(server, p -> !p.level().getEntitiesOfClass(ItemEntity.class, p.getBoundingBox().inflate(12)).isEmpty())
				|| onServer(server, p -> countItems(p)) > items;
		}
		context.takeScreenshot("p2-gift-landed");
		expect(landed, "the gift landed as an item near the player");
		server.runOnServer(s -> {
			ServerPlayer p = player(s);
			for (ItemEntity e : p.level().getEntitiesOfClass(ItemEntity.class, p.getBoundingBox().inflate(12))) {
				p.teleportTo(e.getX(), e.getY(), e.getZ());
				break;
			}
		});
		context.waitTicks(30);
		int gift = onServer(server, p -> countItems(p)) - items;
		expect(gift > 0, "the player picked the gift up (+" + gift + ")");
		server.runCommand("execute as @a run cca tunnel leave");
		context.waitTicks(40);

		// The Transit Device guard at copy 25.
		server.runOnServer(s -> {
			ServerPlayer p = player(s);
			p.getInventory().setItem(0, CustomItems.stack("tunnel_device", 1));
			p.getInventory().setSelectedSlot(0);
		});
		server.runCommand("execute as @a run cca copy 25");
		context.waitTicks(80);
		world.getConnection().waitForChunksRender();
		int mark3 = chatMark();
		openDevice(server);
		context.waitTicks(15);
		List<String> menu = dump(context, "transit device at copy 25");
		context.takeScreenshot("p2-device-menu");
		int wake = findSlot(menu, "Wake the guard");
		if (wake < 0) {
			bug("the Transit Device menu in copy 25 has no Wake the guard button: " + menu);
			return;
		}
		hover(context, menuSize(context) / 9, wake);
		context.takeScreenshot("p2-device-wake-tooltip");
		left(context, wake);
		context.waitTicks(40);
		boolean up = onServer(server, p -> !BossFight.active().isEmpty());
		expect(up, "the guard woke from the menu");
		if (up) {
			face(server);
			context.waitTicks(10);
			context.takeScreenshot("p2-device-guard");
			String summary = beat(context, server, "p2-device", "Keeper", 400, 0.04);
			note("device guard: " + summary);
			context.waitTicks(40);
			int guards = onServer(server, p -> guards(p));
			note("device chat: " + String.join(" / ", chatSince(mark3)));
			expect(guards == 1, "beating the guard counted (guards beaten " + guards + ")");
			openDevice(server);
			context.waitTicks(15);
			dump(context, "transit device after the guard");
			context.takeScreenshot("p2-device-after");
			close(context);
		}
		server.runCommand("cca boss stop");
		server.runCommand("execute as @a run cca tunnel leave");
		context.waitTicks(40);
	}

	private static int guards(ServerPlayer p) {
		try {
			Method data = Class.forName("com.civilcraft.world.tunnel.device.Travel").getDeclaredMethod("data", ServerPlayer.class);
			data.setAccessible(true);
			Object d = data.invoke(null, p);
			Field f = d.getClass().getDeclaredField("guards");
			f.setAccessible(true);
			return f.getInt(d);
		} catch (Exception e) {
			throw new IllegalStateException(e);
		}
	}

	private static void openDevice(TestServerContext server) {
		server.runOnServer(s -> {
			try {
				Method open = Class.forName("com.civilcraft.world.tunnel.device.TunnelDevice").getDeclaredMethod("open", ServerPlayer.class);
				open.setAccessible(true);
				open.invoke(null, player(s));
			} catch (Exception e) {
				throw new IllegalStateException(e);
			}
		});
	}

	// ------------------------------------------------------------------ the End

	private void end(ClientGameTestContext context, TestSingleplayerContext world, TestServerContext server) throws Exception {
		server.runCommand("gamemode survival @a");
		server.runCommand("effect clear @a");
		expect(onServer(server, p -> End.enabled()), "the End is enabled");
		// One spot of each zone away from the main island.
		Map<String, int[]> spots = server.computeOnServer(s -> {
			ServerLevel level = s.getLevel(Level.END);
			Map<String, int[]> found = new java.util.LinkedHashMap<>();
			for (int x = 300; x <= 6000 && found.size() < 4; x += 100) {
				for (int z : new int[] {0, 400, -400}) {
					String zone = End.zone(level, new BlockPos(x, 70, z)).name();
					if (!zone.equals("MAIN") && !found.containsKey(zone)) {
						found.put(zone, new int[] {x, z});
					}
				}
			}
			return found;
		});
		note("end zones found: " + spots.keySet());
		Class<?> hazards = Class.forName("com.civilcraft.world.end.EndHazards");
		Field next = hazards.getDeclaredField("NEXT");
		Field told = hazards.getDeclaredField("TOLD");
		next.setAccessible(true);
		told.setAccessible(true);
		for (Map.Entry<String, int[]> entry : spots.entrySet()) {
			int x = entry.getValue()[0];
			int z = entry.getValue()[1];
			server.runOnServer(s -> {
				ServerLevel level = s.getLevel(Level.END);
				for (int dx = -4; dx <= 4; dx++) {
					for (int dz = -4; dz <= 4; dz++) {
						level.getChunk((x + dx) >> 4, (z + dz) >> 4);
						level.setBlockAndUpdate(new BlockPos(x + dx, 63, z + dz), Blocks.END_STONE.defaultBlockState());
						for (int dy = 64; dy <= 68; dy++) {
							level.setBlockAndUpdate(new BlockPos(x + dx, dy, z + dz), Blocks.AIR.defaultBlockState());
						}
					}
				}
			});
			server.runCommand("execute in minecraft:the_end run tp @a " + x + " 64 " + z);
			context.waitTicks(40);
			world.getConnection().waitForChunksRender();
			double[] hp = new double[2];
			int mark = chatMark();
			server.runOnServer(s -> {
				ServerPlayer p = player(s);
				p.setHealth(p.getMaxHealth());
				hp[0] = Vitals.hp(p);
				try {
					((Map<UUID, Long>) next.get(null)).put(p.getUUID(), 0L);
					((Set<String>) told.get(null)).clear();
				} catch (Exception e) {
					throw new IllegalStateException(e);
				}
			});
			context.waitTicks(15);
			context.takeScreenshot("p2-end-" + entry.getKey().toLowerCase() + "-mark");
			context.waitTicks(45);
			hp[1] = onServer(server, p -> Vitals.hp(p));
			String text = String.join(" / ", chatSince(mark));
			note("end " + entry.getKey() + " at " + x + "," + z + ": " + text + " hp " + hp[0] + " to " + hp[1]);
			context.takeScreenshot("p2-end-" + entry.getKey().toLowerCase() + "-after");
			expect(!text.isEmpty(), "End " + entry.getKey() + ": a hazard was announced");
			expect(hp[1] < hp[0], "End " + entry.getKey() + ": standing on the mark cost health (" + hp[0] + " to " + hp[1] + ")");
		}
		// The Voidwright from a Wright's Summons, on the last platform.
		server.runCommand("effect give @a minecraft:resistance 99999 4 true");
		server.runOnServer(s -> {
			ServerPlayer p = player(s);
			p.setHealth(p.getMaxHealth());
			p.getInventory().setItem(0, CustomItems.stack("wrights_summons", 2));
			p.getInventory().setSelectedSlot(0);
			try {
				((Map<UUID, Long>) next.get(null)).remove(p.getUUID());
			} catch (Exception e) {
				throw new IllegalStateException(e);
			}
		});
		context.waitTicks(10);
		int mark = chatMark();
		context.getInput().pressMouse(InputConstants.MOUSE_BUTTON_RIGHT);
		context.waitTicks(30);
		boolean here = onServer(server, p -> !voidwrights(p).isEmpty());
		note("summons chat: " + String.join(" / ", chatSince(mark)));
		expect(here, "Wright's Summons called the Voidwright");
		int left = onServer(server, p -> p.getInventory().getItem(0).getCount());
		expect(left == 1, "the summons used one (" + left + " left of 2)");
		if (!here) {
			return;
		}
		server.runOnServer(s -> {
			ServerPlayer p = player(s);
			p.lookAt(EntityAnchorArgument.Anchor.EYES, voidwrights(p).getFirst().position().add(0, 2, 0));
		});
		context.waitTicks(20);
		context.takeScreenshot("p2-voidwright");
		int items = onServer(server, p -> countItems(p));
		for (int i = 0; i < 100; i++) {
			boolean alive = server.computeOnServer(s -> {
				ServerPlayer p = player(s);
				p.setHealth(p.getMaxHealth());
				List<Mob> list = voidwrights(p);
				for (Mob m : list) {
					Damage.deal(m, p, Hit.trueDamage(Vitals.maxHp(m) * 0.1).ignoringIFrames());
				}
				return !list.isEmpty();
			});
			context.waitTicks(10);
			if (i == 3) {
				context.takeScreenshot("p2-voidwright-fight");
			}
			if (!alive) {
				break;
			}
		}
		context.waitTicks(30);
		context.takeScreenshot("p2-voidwright-down");
		int drops = onServer(server, p -> p.level().getEntitiesOfClass(ItemEntity.class, p.getBoundingBox().inflate(40)).size());
		note("voidwright drops on the ground " + drops + ", bag +" + (onServer(server, p -> countItems(p)) - items));
		expect(onServer(server, p -> voidwrights(p).isEmpty()), "the Voidwright is down");
		expect(drops > 0 || onServer(server, p -> countItems(p)) > items, "the Voidwright dropped something");
	}

	private static List<Mob> voidwrights(ServerPlayer p) {
		List<Mob> list = new ArrayList<>();
		for (Mob m : p.level().getEntitiesOfClass(Mob.class, p.getBoundingBox().inflate(90))) {
			String type = Mobs.profile(m).typeId();
			if (m.isAlive() && "end_voidwright".equals(type)) {
				list.add(m);
			}
		}
		return list;
	}

	// ------------------------------------------------------------------ fight plumbing

	/** Deals {@code perStep} of the boss's health every ten ticks until it is down. Returns what it saw. */
	private String beat(ClientGameTestContext context, TestServerContext server, String label, String hint, int maxSteps, double perStep) {
		boolean seen = false;
		long lastPhase = -1;
		int shots = 0;
		StringBuilder phases = new StringBuilder();
		String name = "";
		int steps = 0;
		long lastHp = 0;
		long max = 0;
		boolean dead = false;
		for (; steps < maxSteps; steps++) {
			long[] st = server.computeOnServer(s -> stepBoss(s, hint, perStep));
			context.waitTicks(10);
			if (st[0] == 0) {
				if (seen) {
					dead = true;
					break;
				}
				if (steps > 80) {
					break;
				}
				continue;
			}
			seen = true;
			lastHp = st[2];
			max = st[3];
			if (st[1] != lastPhase) {
				lastPhase = st[1];
				phases.append("phase ").append(st[1]).append(" (").append(lastName).append(") at step ").append(steps).append(" hp ").append(st[2]).append('/').append(st[3]).append("; ");
				if (shots < 4 && st[1] > 1) {
					shots++;
					context.waitTicks(4);
					context.takeScreenshot(label + "-phase" + st[1]);
				}
			}
			if (st[4] == 0) {
				dead = true;
				break;
			}
		}
		expect(seen, label + ": a boss fight was there to fight");
		expect(dead, label + ": the boss went down (hp " + lastHp + "/" + max + " after " + steps + " steps)");
		return phases + (dead ? "dead after " + steps * 10 + " ticks" : "NOT dead");
	}

	/** One step as the player: heal, face the boss, hit it. State: found, phase, hp, max, alive. */
	private static long[] stepBoss(MinecraftServer s, String hint, double perStep) {
		ServerPlayer p = player(s);
		p.setHealth(p.getMaxHealth());
		for (BossFight f : BossFight.active()) {
			if (hint.isEmpty() || f.getClass().getSimpleName().contains(hint)) {
				Mob b = f.boss();
				double max = Vitals.maxHp(b);
				boolean alive = b.isAlive() && Vitals.hp(b) > 0;
				p.lookAt(EntityAnchorArgument.Anchor.EYES, b.position().add(0, b.getBbHeight() / 2, 0));
				lastName = b.getName().getString();
				if (alive) {
					double base = max * perStep;
					Hit hit = hint.equals("UnderstudyFight")
						? switch (rotate++ % 3) {
							case 0 -> Hit.melee(base);
							case 1 -> Hit.ranged(base);
							default -> Hit.ability(base, 0);
						}
						: Hit.trueDamage(base);
					Damage.deal(b, p, hit.ignoringIFrames());
				}
				return new long[] {1, f.phase(), Math.round(Vitals.hp(b)), Math.round(max), b.isAlive() && Vitals.hp(b) > 0 ? 1 : 0};
			}
		}
		return new long[] {0, 0, 0, 0, 0};
	}

	/** Stops every fight, moves the player to new flat ground far from the last one and puts them back in survival. */
	private void fresh(ClientGameTestContext context, TestSingleplayerContext world, TestServerContext server, int dx, int dz) {
		server.runCommand("cca boss stop");
		server.runCommand("cca event stop");
		server.runCommand("gamemode creative @a");
		server.runCommand("execute as @a at @s run spreadplayers ~" + dx + " ~" + dz + " 0 2 false @s");
		context.waitTicks(60);
		world.getConnection().waitForChunksRender();
		server.runOnServer(s -> pad(player(s), 42));
		context.waitTicks(20);
		server.runCommand("gamemode survival @a");
		server.runCommand("kill @e[type=item]");
	}

	/** Flat dry ground: stone under, air over, so the arena never refuses the site. */
	private static void pad(ServerPlayer p, int half) {
		ServerLevel level = p.level();
		BlockPos c = p.blockPosition();
		int floor = c.getY() - 1;
		for (int x = c.getX() - half; x <= c.getX() + half + 16; x += 16) {
			for (int z = c.getZ() - half; z <= c.getZ() + half + 16; z += 16) {
				level.getChunk(x >> 4, z >> 4);
			}
		}
		BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
		for (int x = c.getX() - half; x <= c.getX() + half; x++) {
			for (int z = c.getZ() - half; z <= c.getZ() + half; z++) {
				for (int y = floor - 10; y <= floor; y++) {
					level.setBlock(pos.set(x, y, z), Blocks.STONE.defaultBlockState(), 2);
				}
				for (int y = floor + 1; y <= floor + 45; y++) {
					level.setBlock(pos.set(x, y, z), Blocks.AIR.defaultBlockState(), 2);
				}
			}
		}
	}

	private static volatile String lastName = "";
	private static int rotate;

	private static void face(TestServerContext server) {
		server.runOnServer(s -> {
			ServerPlayer p = player(s);
			for (BossFight f : BossFight.active()) {
				Mob b = f.boss();
				p.lookAt(EntityAnchorArgument.Anchor.EYES, b.position().add(0, b.getBbHeight() / 2, 0));
				return;
			}
		});
	}

	private static void openAltar(TestServerContext server) {
		server.runOnServer(s -> {
			ServerPlayer p = player(s);
			Station station = Stations.nearest(p.level(), p.blockPosition(), StationTypes.get("slayer_altar"), 10);
			StationTypes.get("slayer_altar").use().accept(p, station);
		});
	}

	/** A hash of the blocks round {@code at}: 50 each way and from 12 under to 30 over. */
	/** The pad the arena stands on, block for block, away from the wild ground round it where water runs and leaves fall by themselves. */
	private static void doGround(TestServerContext server, BlockPos[] site, java.util.Map<BlockPos, net.minecraft.world.level.block.state.BlockState> into) {
		server.runOnServer(s -> {
			into.clear();
			for (BlockPos pos : BlockPos.betweenClosed(site[0].offset(-32, -8, -32), site[0].offset(32, 24, 32))) {
				into.put(pos.immutable(), player(s).level().getBlockState(pos));
			}
		});
	}

	/** How many blocks of the pad are not what they were, with the first few of them, or null when all are. */
	private static String changed(ServerLevel level, BlockPos at, java.util.Map<BlockPos, net.minecraft.world.level.block.state.BlockState> was) {
		List<String> odd = new java.util.ArrayList<>();
		was.forEach((pos, state) -> {
			if (level.getBlockState(pos) != state) {
				odd.add(pos.subtract(at).toShortString() + " was " + state.getBlock().getName().getString() + " and is " + level.getBlockState(pos).getBlock().getName().getString());
			}
		});
		return odd.isEmpty() ? null : odd.size() + " blocks are not: " + odd.subList(0, Math.min(8, odd.size()));
	}

	private static int hash(ServerLevel level, BlockPos at) {
		int hash = 17;
		BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
		for (int y = at.getY() - 12; y <= at.getY() + 30; y++) {
			for (int z = at.getZ() - 50; z <= at.getZ() + 50; z++) {
				for (int x = at.getX() - 50; x <= at.getX() + 50; x++) {
					hash = hash * 31 + level.getBlockState(pos.set(x, y, z)).hashCode();
				}
			}
		}
		return hash;
	}

	private static int countItems(ServerPlayer p) {
		int total = 0;
		for (int i = 0; i < p.getInventory().getContainerSize(); i++) {
			total += p.getInventory().getItem(i).getCount();
		}
		return total;
	}

	// ------------------------------------------------------------------ plumbing

	private interface Part {
		void run() throws Exception;
	}

	private static void step(String name, Part part) {
		try {
			part.run();
		} catch (Throwable t) {
			bug("section " + name + " stopped with " + t);
			StackTraceElement[] trace = t.getStackTrace();
			for (int i = 0; i < Math.min(8, trace.length); i++) {
				NOTES.add("    at " + trace[i]);
			}
		}
		write();
	}

	private static void note(String text) {
		NOTES.add(text);
		System.out.println("[P2] " + text);
	}

	private static void bug(String text) {
		bugs++;
		NOTES.add("BUG " + text);
		System.out.println("[P2 BUG] " + text);
	}

	private static void expect(boolean ok, String text) {
		if (ok) {
			note("ok: " + text);
		} else {
			bug(text);
		}
	}

	private static void write() {
		try {
			Files.createDirectories(OUT);
			Files.write(OUT.resolve("P2-dump.txt"), NOTES, StandardCharsets.UTF_8);
		} catch (Exception e) {
			System.out.println("[P2] could not write the dump: " + e);
		}
	}

	private static int chatMark() {
		synchronized (CHAT) {
			return CHAT.size();
		}
	}

	private static List<String> chatSince(int mark) {
		synchronized (CHAT) {
			return new ArrayList<>(CHAT.subList(Math.min(mark, CHAT.size()), CHAT.size()));
		}
	}

	private static ServerPlayer player(MinecraftServer s) {
		return s.getPlayerList().getPlayers().getFirst();
	}

	private static <T> T onServer(TestServerContext server, java.util.function.Function<ServerPlayer, T> work) {
		return server.computeOnServer(s -> work.apply(player(s)));
	}

	private static void close(ClientGameTestContext context) {
		context.getInput().pressKey(InputConstants.KEY_ESCAPE);
		context.waitTicks(6);
	}

	private static int menuSize(ClientGameTestContext context) {
		return context.computeOnClient(client -> client.player.containerMenu.slots.size() - 36);
	}

	private static List<String> dump(ClientGameTestContext context, String label) {
		List<String> lines = context.computeOnClient(client -> {
			List<String> out = new ArrayList<>();
			if (client.gui.screen() == null) {
				out.add("=== " + label + " | no screen");
				return out;
			}
			int size = client.player.containerMenu.slots.size() - 36;
			out.add("=== " + label + " | title: " + client.gui.screen().getTitle().getString() + " | slots " + size);
			for (int i = 0; i < size; i++) {
				ItemStack stack = client.player.containerMenu.slots.get(i).getItem();
				if (stack.isEmpty()) {
					continue;
				}
				List<Component> tip = stack.getTooltipLines(Item.TooltipContext.of(client.level), client.player, TooltipFlag.NORMAL);
				StringBuilder text = new StringBuilder("[" + i + "] x" + stack.getCount());
				for (Component line : tip) {
					text.append(" | ").append(line.getString());
				}
				out.add(text.toString());
			}
			return out;
		});
		for (String line : lines) {
			NOTES.add(line);
			if (STRAY.matcher(line).find()) {
				bug(label + ": stray text in " + line);
			}
		}
		if (lines.size() <= 1) {
			bug(label + ": the menu is empty or did not open");
		}
		return lines;
	}

	private static int findSlot(List<String> dump, String needle) {
		for (String line : dump) {
			if (line.startsWith("[") && line.contains(needle)) {
				return Integer.parseInt(line.substring(1, line.indexOf(']')));
			}
		}
		return -1;
	}

	private static void hover(ClientGameTestContext context, int rows, int slot) {
		int[] at = context.computeOnClient(client -> {
			int scale = client.getWindow().getGuiScale();
			int left = (client.getWindow().getGuiScaledWidth() - 176) / 2;
			int top = (client.getWindow().getGuiScaledHeight() - (114 + rows * 18)) / 2;
			return new int[] {(left + 8 + slot % 9 * 18 + 8) * scale, (top + 18 + slot / 9 * 18 + 8) * scale};
		});
		context.getInput().setCursorPos(at[0], at[1]);
		context.waitTicks(8);
	}

	private static void left(ClientGameTestContext context, int slot) {
		context.runOnClient(client -> client.gameMode.handleContainerInput(client.player.containerMenu.containerId, slot, 0, ContainerInput.PICKUP, client.player));
		context.waitTicks(10);
	}
}
