package com.civilcraft.world.copies;

import com.civilcraft.core.Tester;
import com.civilcraft.items.Abilities;
import com.civilcraft.items.AbilityContext;
import com.civilcraft.items.CustomItem;
import com.civilcraft.items.CustomItems;
import com.civilcraft.items.ItemKind;
import com.civilcraft.items.Trigger;
import com.civilcraft.items.relic.RelicBag;
import com.civilcraft.items.relic.Relics;
import com.civilcraft.mobs.MobType;
import com.civilcraft.mobs.Mobs;
import com.civilcraft.mobs.boss.BossFight;
import com.civilcraft.mobs.boss.Move;
import com.civilcraft.stats.Mana;
import com.civilcraft.stats.Vitals;
import com.civilcraft.stats.damage.Damage;
import com.civilcraft.stats.damage.Hit;
import com.civilcraft.test.TestClient;
import java.io.IOException;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.function.Consumer;
import java.util.function.Function;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestServerContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.fabricmc.fabric.api.event.player.AttackBlockCallback;
import net.fabricmc.fabric.api.event.player.AttackEntityCallback;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.core.LogEvent;
import org.apache.logging.log4j.core.LoggerContext;
import org.apache.logging.log4j.core.appender.AbstractAppender;
import org.apache.logging.log4j.core.config.Property;

/**
 * Plays the fights and the gear of the copies the way nobody has yet, and prints a line for each thing that is wrong. For each copy
 * it goes through its gear (armour worn and taken off, weapons used every way, tools on the copy's own ground and ores, rods, food,
 * charms), spawns its creatures and hunter, and then fights its boss through every phase with every move cast by hand and the health
 * taken down by real damage. A log appender catches every error the game logs and every exception with com.civilcraft in its stack.
 * Run with {@code -Ptests=copyfight}; {@code CC_COPIES} picks copies by number, with commas. Results are saved to
 * {@code build-copies/copyfight.txt} copy by copy.
 */
public class CopiesFightTest implements FabricClientGameTest {
	private static final String TAG = "[copyfight] ";
	private static final String OWNER = "copyfight";
	private static final int HALF_MINUTE = 600;
	private static final int BOSS_TICKS = 2400;

	/** Something the game logged while a copy was being played. */
	private record Caught(String copy, String doing, String level, String logger, String message, String frame) {
	}

	private final List<Caught> caught = new CopyOnWriteArrayList<>();
	private volatile String copyNow = "-";
	private volatile String doing = "setup";

	private ClientGameTestContext context;
	private TestSingleplayerContext world;
	private TestServerContext server;
	private Path report;
	private int total;
	private final List<String> bugs = new ArrayList<>();
	private int used;

	@Override
	public void runTest(ClientGameTestContext given) {
		if (!TestClient.selected("copyfight")) return;
		context = given;
		TestClient.quiet(context);
		report = reportFile();
		try {
			Files.createDirectories(report.getParent());
			if (System.getenv("CC_APPEND") == null) {
				Files.writeString(report, "", StandardOpenOption.CREATE, StandardOpenOption.TRUNCATE_EXISTING);
			}
		} catch (IOException error) {
			System.out.println(TAG + "cannot write " + report + ": " + error);
		}
		Catcher catcher = new Catcher();
		catcher.start();
		LoggerContext logs = (LoggerContext) LogManager.getContext(false);
		logs.getConfiguration().getRootLogger().addAppender(catcher, null, null);
		logs.updateLoggers();

		String chosen = System.getenv("CC_COPIES");
		Set<String> wanted = chosen == null || chosen.isBlank() ? null : Set.of(chosen.split(","));
		try (TestSingleplayerContext made = context.worldBuilder().setUseConsistentSettings(false).adjustSettings(settings -> settings.setSeed("civilcraft-bot")).create()) {
			world = made;
			server = made.getServer();
			world.getConnection().waitForChunksRender();
			for (String line : new String[] {"gamerule advance_time false", "gamerule advance_weather false", "gamerule immediate_respawn true", "gamerule keep_inventory true",
				"gamerule spawn_mobs false", "time set noon"}) {
				server.runCommand(line);
			}
			for (Copy copy : Copies.all()) {
				if (wanted != null && !wanted.contains(copy.number)) {
					continue;
				}
				visit(copy);
			}
		} finally {
			logs.getConfiguration().getRootLogger().removeAppender(catcher.getName());
			logs.updateLoggers();
			catcher.stop();
		}
		System.out.println(TAG + "done, " + total + " bugs");
		save(TAG + "done, " + total + " bugs");
		if (total > 0) {
			throw new AssertionError(total + " bugs found in the copies, see build-copies/copyfight.txt");
		}
	}

	// ---- the log

	private final class Catcher extends AbstractAppender {
		Catcher() {
			super("copyfight", null, null, true, Property.EMPTY_ARRAY);
		}

		@Override
		public void append(LogEvent event) {
			String text = event.getMessage() == null ? "" : event.getMessage().getFormattedMessage();
			if (text.contains("Can't keep up")) {
				java.util.regex.Matcher running = java.util.regex.Pattern.compile("Running (\\d+)\\s*ms").matcher(text);
				if (running.find() && Long.parseLong(running.group(1)) > 1000) {
					String line = TAG + "STALL copy " + copyNow + ": during " + doing + ": " + running.group(1) + " ms";
					System.out.println(line);
					save(line);
				}
				return;
			}
			Throwable thrown = event.getThrown();
			String frame = thrown == null ? null : firstFrame(thrown);
			boolean error = event.getLevel().isMoreSpecificThan(org.apache.logging.log4j.Level.ERROR);
			boolean ours = frame != null && !frame.startsWith("no ");
			if (!error && !ours) {
				return;
			}
			if (frame == null || frame.startsWith("no ")) {
				frame = "no exception";
				for (StackTraceElement each : Thread.currentThread().getStackTrace()) {
					if (each.getClassName().startsWith("com.civilcraft") && !each.getClassName().contains("CopiesFightTest")) {
						frame = each.toString();
						break;
					}
				}
			}
			String message = event.getMessage() == null ? "" : event.getMessage().getFormattedMessage();
			if (thrown != null) {
				message += " [" + thrown + "]";
			}
			caught.add(new Caught(copyNow, doing, event.getLevel().name(), event.getLoggerName(), message, frame));
		}
	}

	private static String firstFrame(Throwable error) {
		int depth = 0;
		for (Throwable each = error; each != null && depth < 12; each = each.getCause(), depth++) {
			for (StackTraceElement frame : each.getStackTrace()) {
				if (frame.getClassName().startsWith("com.civilcraft") && !frame.getClassName().contains("CopiesFightTest")) {
					return frame.toString();
				}
			}
		}
		return "no com.civilcraft frame";
	}

	// ---- reporting

	private static Path reportFile() {
		Path dir = Path.of(System.getProperty("user.dir")).toAbsolutePath();
		for (Path up = dir; up != null; up = up.getParent()) {
			if (up.getFileName() != null && up.getFileName().toString().equals("build-copies")) {
				return up.resolve("copyfight.txt");
			}
			if (Files.isDirectory(up.resolve("build-copies"))) {
				return up.resolve("build-copies").resolve("copyfight.txt");
			}
		}
		return dir.resolve("build-copies").resolve("copyfight.txt");
	}

	private void save(String line) {
		try {
			Files.writeString(report, line + System.lineSeparator(), StandardOpenOption.CREATE, StandardOpenOption.APPEND);
		} catch (IOException error) {
			System.out.println(TAG + "cannot save: " + error);
		}
	}

	private void bug(String what) {
		String line = TAG + "BUG copy " + copyNow + ": " + what;
		System.out.println(line);
		bugs.add(line);
		save(line);
	}

	private void bug(String what, Throwable error) {
		bug(what + " threw " + error + " at " + firstFrame(error));
	}

	/** Runs one thing. Whatever goes wrong in it is a bug found and the next thing goes on. */
	private void step(String what, Runnable action) {
		doing = what;
		try {
			action.run();
		} catch (Throwable error) {
			bug(what, error);
		}
	}

	private void drain() {
		Map<String, Integer> counts = new LinkedHashMap<>();
		Map<String, Caught> first = new LinkedHashMap<>();
		for (Caught each : caught) {
			String key = each.logger + "|" + each.message + "|" + each.frame + "|" + each.doing;
			counts.merge(key, 1, Integer::sum);
			first.putIfAbsent(key, each);
		}
		caught.clear();
		first.forEach((key, each) -> {
			String shortMessage = each.message.length() > 300 ? each.message.substring(0, 300) + "..." : each.message;
			bug("log " + each.level + " during " + each.doing + " (x" + counts.get(key) + ") from " + each.logger + ": " + shortMessage.replace('\n', ' ') + " | first frame " + each.frame);
		});
	}

	// ---- the server and the clock

	private <T> T on(Function<ServerPlayer, T> ask) {
		return server.computeOnServer(s -> ask.apply(s.getPlayerList().getPlayers().getFirst()));
	}

	private void run(Consumer<ServerPlayer> act) {
		on(player -> {
			act.accept(player);
			return null;
		});
	}

	private void wait(int ticks) {
		used += ticks;
		context.waitTicks(ticks);
	}

	private void visit(Copy copy) {
		long start = System.nanoTime();
		copyNow = copy.number;
		used = 0;
		bugs.clear();
		caught.clear();
		doing = "arrival";
		System.out.println(TAG + "copy " + copy.number + " " + copy.name + " begins");
		try {
			step("arrival", () -> arrive(copy));
			step("armour", () -> armour(copy));
			step("weapons", () -> weapons(copy));
			step("tools", () -> tools(copy));
			step("rods", () -> rods(copy));
			step("food and odd things", () -> consumables(copy));
			step("charms", () -> charms(copy));
			step("creatures", () -> creatures(copy));
			step("boss", () -> boss(copy));
		} finally {
			doing = "after";
			step("clean up", () -> {
				server.runCommand("kill @e[type=!minecraft:player]");
				run(player -> {
					Tester.set(player.getUUID(), false);
				});
			});
			drain();
			String seconds = String.format(Locale.ROOT, "%.0f s, %d ticks of waiting", (System.nanoTime() - start) / 1e9, used);
			String verdict = bugs.isEmpty() ? TAG + "copy " + copy.number + " ok (" + seconds + ")" : TAG + "copy " + copy.number + " " + bugs.size() + " problems (" + seconds + ")";
			total += bugs.size();
			System.out.println(verdict);
			save(verdict);
		}
	}

	private Snap clean;

	/** Waits until the player stands in the copy, which is opened on another thread, and says how long it took. */
	private void waitIn(Copy copy) {
		for (int ticks = 0; ticks <= 600; ticks += 5) {
			if (on(player -> player.isAlive() && Copies.of(player.level()) == copy)) {
				String line = TAG + "copy " + copy.number + " reached after " + ticks + " ticks";
				System.out.println(line);
				save(line);
				return;
			}
			wait(5);
		}
		bug("the player was not in the copy 600 ticks after going there");
	}

	/** A reading once nothing is changing any more, taken to be the player as they are with nothing worn and no buffs. */
	private Snap settled() {
		Snap last = on(CopiesFightTest::snap);
		for (int tries = 0; tries < 15; tries++) {
			wait(20);
			Snap now = on(CopiesFightTest::snap);
			if (differences(last, now, true).isEmpty() && last.effects.equals(now.effects)) {
				return now;
			}
			last = now;
		}
		return last;
	}

	/** Waits for timed buffs to run out and returns what still differs from the clean reading. */
	private List<String> settle(Snap target, int maxTicks) {
		List<String> left = differences(target, on(CopiesFightTest::snap), true);
		for (int waited = 0; waited < maxTicks && !left.isEmpty(); waited += 20) {
			wait(20);
			left = differences(target, on(CopiesFightTest::snap), true);
		}
		return left;
	}

	private void arrive(Copy copy) {
		server.runCommand("gamemode survival @a");
		server.runCommand("effect clear @a");
		server.runCommand("effect give @a minecraft:resistance infinite 4 true");
		server.runCommand("effect give @a minecraft:regeneration infinite 4 true");
		server.runCommand("execute as @a run cca copy go \"" + copy.number + "\"");
		waitIn(copy);
		world.getConnection().waitForChunksRender();
		run(player -> Tester.set(player.getUUID(), true));
		wait(20);
		clean = settled();
	}

	/** Back in the copy, at full health, with nothing left from the last thing. */
	private void tidy(Copy copy, BlockPos base) {
		if (!on(player -> player.isAlive() && Copies.of(player.level()) == copy)) {
			bug("the player is dead or out of the copy before the next step, sending them back");
			server.runCommand("execute as @a run cca copy go \"" + copy.number + "\"");
			waitIn(copy);
			server.runCommand("effect give @a minecraft:resistance infinite 4 true");
			server.runCommand("effect give @a minecraft:regeneration infinite 4 true");
			run(player -> Tester.set(player.getUUID(), true));
		}
		run(player -> {
			player.setShiftKeyDown(false);
			player.closeContainer();
			player.stopUsingItem();
			Damage.heal(player, 1e9);
			Mana.restore(player, 1e9);
			if (base != null && player.position().distanceTo(Vec3.atBottomCenterOf(base)) > 8 && Copies.of(player.level()) == copy) {
				player.teleportTo((ServerLevel) player.level(), base.getX() + 0.5, base.getY(), base.getZ() + 0.5, Set.of(), player.getYRot(), 0, true);
			}
			Mobs.endOwner(OWNER);
		});
	}

	private BlockPos here() {
		return on(Player::blockPosition);
	}

	private static List<CustomItem> items(Copy copy, java.util.function.Predicate<CustomItem> which) {
		List<CustomItem> out = new ArrayList<>();
		for (Kit.Entry entry : Kit.entries()) {
			if (entry.copy() == copy) {
				CustomItem item = CustomItems.find(entry.id());
				if (item != null && which.test(item)) {
					out.add(item);
				}
			}
		}
		return out;
	}

	private void missing(Copy copy) {
		for (Kit.Entry entry : Kit.entries()) {
			if (entry.copy() == copy && CustomItems.find(entry.id()) == null) {
				bug("Kit registered " + entry.id() + " but there is no item by that id");
			}
		}
	}

	// ---- armour

	private record Snap(Map<String, Double> numbers, Map<String, Integer> effects, GameType mode, boolean flying, boolean mayfly, boolean noGravity, boolean invulnerable, Map<String, Set<String>> modifiers) {
	}

	private static Snap snap(ServerPlayer player) {
		Map<String, Double> numbers = new LinkedHashMap<>();
		for (Holder.Reference<Attribute> holder : BuiltInRegistries.ATTRIBUTE.listElements().toList()) {
			AttributeInstance instance = player.getAttribute(holder);
			if (instance != null) {
				numbers.put(holder.key().identifier().toString(), instance.getValue());
			}
		}
		numbers.put("civilcraft:max_hp", Vitals.maxHp(player));
		numbers.put("civilcraft:max_mana", Mana.max(player));
		Map<String, Set<String>> modifiers = new HashMap<>();
		for (Holder.Reference<Attribute> holder : BuiltInRegistries.ATTRIBUTE.listElements().toList()) {
			AttributeInstance instance = player.getAttribute(holder);
			if (instance != null && !instance.getModifiers().isEmpty()) {
				Set<String> ids = new java.util.TreeSet<>();
				instance.getModifiers().forEach(modifier -> ids.add(modifier.id().toString()));
				modifiers.put(holder.key().identifier().toString(), ids);
			}
		}
		Map<String, Integer> effects = new HashMap<>();
		for (MobEffectInstance effect : player.getActiveEffects()) {
			if (!effect.getEffect().is(MobEffects.RESISTANCE) && !effect.getEffect().is(MobEffects.REGENERATION)) {
				effects.put(effect.getEffect().getRegisteredName(), effect.isInfiniteDuration() ? -1 : effect.getDuration());
			}
		}
		return new Snap(numbers, effects, player.gameMode.getGameModeForPlayer(), player.getAbilities().flying, player.getAbilities().mayfly, player.isNoGravity(), player.isInvulnerable(), modifiers);
	}

	private static List<String> differences(Snap before, Snap after, boolean effectsToo) {
		List<String> out = new ArrayList<>();
		before.numbers.forEach((key, value) -> {
			Double now = after.numbers.get(key);
			if (now == null || Math.abs(now - value) > 1e-6 * Math.max(1, Math.abs(value))) {
				out.add(key + " " + value + " -> " + now);
			}
		});
		after.modifiers.forEach((attribute, ids) -> {
			Set<String> extra = new java.util.TreeSet<>(ids);
			extra.removeAll(before.modifiers.getOrDefault(attribute, Set.of()));
			if (!extra.isEmpty()) {
				out.add("modifier ids left on " + attribute + ": " + extra);
			}
		});
		if (before.mode != after.mode) {
			out.add("game mode " + before.mode + " -> " + after.mode);
		}
		if (before.flying != after.flying || before.mayfly != after.mayfly) {
			out.add("flight " + before.mayfly + "/" + before.flying + " -> " + after.mayfly + "/" + after.flying);
		}
		if (before.noGravity != after.noGravity) {
			out.add("no gravity " + before.noGravity + " -> " + after.noGravity);
		}
		if (before.invulnerable != after.invulnerable) {
			out.add("invulnerable " + before.invulnerable + " -> " + after.invulnerable);
		}
		if (effectsToo) {
			after.effects.forEach((name, ticks) -> {
				if (!before.effects.containsKey(name) && (ticks < 0 || ticks > 200)) {
					out.add("effect " + name + " left for " + (ticks < 0 ? "ever" : ticks + " ticks"));
				}
			});
		}
		return out;
	}

	/** A dummy to be hit by and to hit: stands still, cannot die of anything small. */
	private Mob dummy(ServerPlayer player, double ahead) {
		Vec3 look = player.getLookAngle().multiply(1, 0, 1);
		look = look.lengthSqr() < 1e-4 ? new Vec3(0, 0, 1) : look.normalize();
		Vec3 at = player.position().add(look.scale(ahead));
		Mob mob = Mobs.spawnTiered(net.minecraft.world.entity.EntityTypes.ZOMBIE, (ServerLevel) player.level(), at, 10, 1, OWNER);
		mob.setNoAi(true);
		Mobs.setMaxHp(mob, 1e8);
		mob.setHealth(mob.getMaxHealth());
		mob.setPersistenceRequired();
		return mob;
	}

	private void armour(Copy copy) {
		missing(copy);
		Map<String, List<CustomItem>> sets = new LinkedHashMap<>();
		for (CustomItem item : items(copy, each -> each.kind().isArmor())) {
			sets.computeIfAbsent(item.set() == null ? "(no set) " + item.id() : item.set(), key -> new ArrayList<>()).add(item);
		}
		if (sets.isEmpty()) {
			bug("the kit has no armour");
		}
		BlockPos base = here();
		for (Map.Entry<String, List<CustomItem>> set : sets.entrySet()) {
			step("armour set " + set.getKey(), () -> {
				tidy(copy, base);
				List<CustomItem> pieces = set.getValue();
				if (pieces.size() != 4) {
					bug("set " + set.getKey() + " has " + pieces.size() + " pieces");
				}
				wait(5);
				Snap before = on(CopiesFightTest::snap);
				run(player -> {
					for (CustomItem piece : pieces) {
						player.setItemSlot(piece.kind().slot(), CustomItems.resolve(piece.id(), 1));
					}
				});
				wait(60);
				Snap worn = on(CopiesFightTest::snap);
				if (worn.numbers.get("civilcraft:max_hp") <= before.numbers.get("civilcraft:max_hp") + 1e-6 && worn.numbers.getOrDefault("minecraft:max_health", 0.0) <= before.numbers.getOrDefault("minecraft:max_health", 0.0) + 1e-6) {
					bug("the whole set " + set.getKey() + " gives no health");
				}
				step("armour set " + set.getKey() + " hit by a mob", () -> run(player -> {
					Mob mob = dummy(player, 2);
					Damage.deal(player, mob, Hit.mob(Vitals.maxHp(player) * 0.1));
					Abilities.fire(player, Trigger.ON_DAMAGED, AbilityContext.entity(mob, 50));
					Abilities.fire(player, Trigger.ON_HIT, AbilityContext.entity(mob, 50));
					Abilities.fire(player, Trigger.PASSIVE, AbilityContext.NONE);
				}));
				wait(20);
				step("armour set " + set.getKey() + " kill", () -> run(player -> {
					Mob mob = dummy(player, 2.5);
					Mobs.setMaxHp(mob, 100);
					mob.setHealth(100);
					Damage.deal(mob, player, Hit.trueDamage(1e9).ignoringIFrames());
				}));
				wait(10);
				run(player -> {
					for (CustomItem piece : pieces) {
						player.setItemSlot(piece.kind().slot(), ItemStack.EMPTY);
					}
					Mobs.endOwner(OWNER);
				});
				List<String> left = settle(clean, 300);
				if (!left.isEmpty()) {
					bug("after taking off set " + set.getKey() + " these are not as they were: " + String.join("; ", left));
				}
			});
		}
		run(player -> {
			for (EquipmentSlot slot : new EquipmentSlot[] {EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET}) {
				player.setItemSlot(slot, ItemStack.EMPTY);
			}
		});
	}

	// ---- weapons and tools

	private InteractionResult click(ServerPlayer player, boolean onBlock) {
		ItemStack held = player.getMainHandItem();
		ServerLevel level = (ServerLevel) player.level();
		if (onBlock) {
			BlockPos below = player.blockPosition().below();
			return player.gameMode.useItemOn(player, level, held, InteractionHand.MAIN_HAND, new BlockHitResult(Vec3.atCenterOf(below).add(0, 0.5, 0), Direction.UP, below, false));
		}
		return player.gameMode.useItem(player, level, held, InteractionHand.MAIN_HAND);
	}

	private void hold(CustomItem item) {
		run(player -> {
			player.setItemSlot(EquipmentSlot.MAINHAND, CustomItems.resolve(item.id(), 1));
			player.getInventory().setSelectedSlot(player.getInventory().getSelectedSlot());
		});
	}

	private boolean declares(CustomItem item, Trigger trigger) {
		return item.abilities().stream().anyMatch(each -> each.trigger() == trigger);
	}

	/** Every way a click or a blow reaches an item, one after another with the cooldowns off. */
	private void useEveryWay(Copy copy, CustomItem item, BlockPos base) {
		tidy(copy, base);
		hold(item);
		wait(2);
		String id = item.id();
		step(id + " hit a mob", () -> {
			double[] hp = on(player -> {
				Mob mob = dummy(player, 2.5);
				double before = Vitals.hp(mob);
				AttackEntityCallback.EVENT.invoker().interact(player, player.level(), InteractionHand.MAIN_HAND, mob, null);
				Damage.deal(mob, player, Hit.melee(Damage.meleeBase(player)).ignoringIFrames());
				return new double[] {before, Vitals.hp(mob)};
			});
			if (hp[1] >= hp[0]) {
				bug(id + " did no damage to a mob (" + hp[0] + " -> " + hp[1] + ")");
			}
		});
		wait(12);
		step(id + " right click in the air", () -> {
			InteractionResult result = on(player -> click(player, false));
			if (declares(item, Trigger.RIGHT_CLICK) && !result.consumesAction()) {
				bug(id + " right click did nothing, the result was " + result);
			}
			if (item.kind() == ItemKind.BOW) {
				run(ServerPlayer::releaseUsingItem);
			}
		});
		wait(12);
		step(id + " right click on a block", () -> {
			run(player -> click(player, true));
			if (item.kind() == ItemKind.BOW) {
				run(ServerPlayer::releaseUsingItem);
			}
		});
		wait(12);
		step(id + " sneak and right click", () -> {
			InteractionResult result = on(player -> {
				player.setShiftKeyDown(true);
				InteractionResult use = click(player, false);
				player.setShiftKeyDown(false);
				return use;
			});
			if (declares(item, Trigger.SNEAK_RIGHT_CLICK) && !result.consumesAction()) {
				bug(id + " sneak right click did nothing, the result was " + result);
			}
			if (item.kind() == ItemKind.BOW) {
				run(ServerPlayer::releaseUsingItem);
			}
		});
		wait(12);
		step(id + " left click in the air", () -> {
			boolean fired = on(player -> Abilities.fire(player, Trigger.LEFT_CLICK, AbilityContext.NONE));
			if (declares(item, Trigger.LEFT_CLICK) && !fired) {
				bug(id + " has a left click ability that did not fire in the air");
			}
			run(player -> AttackBlockCallback.EVENT.invoker().interact(player, player.level(), InteractionHand.MAIN_HAND, player.blockPosition().below(), Direction.UP));
		});
		wait(12);
		step(id + " kill a mob", () -> {
			boolean dead = on(player -> {
				Mob mob = dummy(player, 2.5);
				Mobs.setMaxHp(mob, 100);
				mob.setHealth(100);
				Damage.deal(mob, player, Hit.trueDamage(1e9).ignoringIFrames());
				return !mob.isAlive();
			});
			if (!dead) {
				bug(id + " could not kill a mob of 100 health");
			}
		});
		wait(15);
		step(id + " passive", () -> run(player -> Abilities.fire(player, Trigger.PASSIVE, AbilityContext.NONE)));
	}

	private void weapons(Copy copy) {
		List<CustomItem> weapons = items(copy, each -> each.kind().isWeapon());
		if (weapons.isEmpty()) {
			bug("the kit has no weapon");
		}
		BlockPos base = here();
		for (CustomItem weapon : weapons) {
			step("weapon " + weapon.id(), () -> useEveryWay(copy, weapon, base));
		}
	}

	private void tools(Copy copy) {
		BlockPos base = here();
		List<CustomItem> tools = items(copy, each -> each.kind().isTool() && each.kind() != ItemKind.FISHING_ROD);
		CustomItem pick = tools.stream().filter(each -> each.kind() == ItemKind.PICKAXE).findFirst().orElse(null);
		if (pick == null) {
			bug("the kit has no pickaxe, the vanilla diamond one breaks the ground instead");
		}
		step("breaking the ground", () -> {
			tidy(copy, base);
			run(player -> player.setItemSlot(EquipmentSlot.MAINHAND, pick == null ? new ItemStack(Items.DIAMOND_PICKAXE) : CustomItems.resolve(pick.id(), 1)));
			for (Kit.Entry entry : Kit.entries()) {
				if (entry.copy() == copy && CopyBlocks.isGround(entry.id())) {
					step("breaking " + entry.id(), () -> breakOne(copy, "cc:" + entry.id(), entry.id()));
				}
			}
			for (Copy.Ore ore : copy.ores()) {
				step("breaking " + ore.blockId(), () -> breakOne(copy, "cc:" + ore.blockId(), ore.rawId()));
			}
		});
		for (CustomItem tool : tools) {
			step("tool " + tool.id(), () -> useEveryWay(copy, tool, base));
		}
	}

	/** Puts a block in front of the player, breaks it the way a click does and looks for what dropped. */
	private void breakOne(Copy copy, String blockId, String expected) {
		boolean[] result = on(player -> {
			ServerLevel level = (ServerLevel) player.level();
			BlockPos at = player.blockPosition().relative(player.getDirection(), 2);
			BlockState old = level.getBlockState(at);
			level.setBlockAndUpdate(at, Blk.of(blockId));
			boolean broke = player.gameMode.destroyBlock(at);
			boolean found = false;
			for (ItemEntity each : level.getEntitiesOfClass(ItemEntity.class, new AABB(at).inflate(5))) {
				found |= expected.equals(CustomItems.idOf(each.getItem()));
				each.discard();
			}
			level.setBlockAndUpdate(at, old);
			return new boolean[] {broke, found};
		});
		if (!result[0]) {
			bug(blockId + " would not break for the player");
		} else if (!result[1]) {
			bug(blockId + " broke and did not drop " + expected);
		}
		wait(2);
	}

	private void rods(Copy copy) {
		BlockPos base = here();
		for (CustomItem rod : items(copy, each -> each.kind() == ItemKind.FISHING_ROD)) {
			step("rod " + rod.id(), () -> {
				tidy(copy, base);
				hold(rod);
				wait(2);
				InteractionResult cast = on(player -> click(player, false));
				wait(20);
				boolean hooked = on(player -> player.fishing != null);
				if (!hooked && !declares(rod, Trigger.RIGHT_CLICK)) {
					bug(rod.id() + " cast no line (" + cast + ")");
				}
				run(player -> click(player, false));
				wait(15);
				if (on(player -> player.fishing != null)) {
					bug(rod.id() + " still has a line out after it was reeled in");
				}
				useEveryWay(copy, rod, base);
			});
		}
	}

	private void consumables(Copy copy) {
		BlockPos base = here();
		for (CustomItem item : items(copy, each -> each.kind() == ItemKind.CONSUMABLE)) {
			step("consumable " + item.id(), () -> {
				tidy(copy, base);
				run(player -> player.setItemSlot(EquipmentSlot.MAINHAND, CustomItems.resolve(item.id(), 3)));
				wait(2);
				int[] counts = on(player -> {
					int before = player.getMainHandItem().getCount();
					InteractionResult result = click(player, false);
					return new int[] {before, player.getMainHandItem().getCount(), result.consumesAction() ? 1 : 0};
				});
				if (counts[2] == 0) {
					bug(item.id() + " does nothing when it is used");
				}
				wait(25);
				run(player -> {
					player.setItemSlot(EquipmentSlot.MAINHAND, CustomItems.resolve(item.id(), 3));
					player.setShiftKeyDown(true);
					click(player, true);
					player.setShiftKeyDown(false);
				});
				wait(10);
				Snap now = on(CopiesFightTest::snap);
				if (now.mode != GameType.SURVIVAL) {
					bug(item.id() + " left the player in " + now.mode);
				}
			});
		}
	}

	private void charms(Copy copy) {
		BlockPos base = here();
		List<CustomItem> charms = items(copy, each -> each.kind() == ItemKind.RELIC);
		for (CustomItem charm : charms) {
			step("charm " + charm.id(), () -> {
				tidy(copy, base);
				run(player -> player.setItemSlot(EquipmentSlot.MAINHAND, CustomItems.resolve(charm.id(), 1)));
				wait(2);
				run(player -> click(player, false));
				run(player -> player.closeContainer());
				wait(5);
				boolean worn = on(player -> {
					player.setItemSlot(EquipmentSlot.MAINHAND, ItemStack.EMPTY);
					player.getInventory().add(CustomItems.resolve(charm.id(), 1));
					for (int slot = 0; slot < player.getInventory().getContainerSize(); slot++) {
						if (charm.id().equals(CustomItems.idOf(player.getInventory().getItem(slot)))) {
							RelicBag.quickDeposit(player, slot);
							break;
						}
					}
					return Relics.has(player, charm.id());
				});
				if (!worn) {
					bug(charm.id() + " could not be carried in the relic bag");
				}
				run(player -> Kit.tickCharms(player));
				wait(25);
				run(player -> {
					Kit.tickCharms(player);
					Abilities.fire(player, Trigger.PASSIVE, AbilityContext.NONE);
				});
				wait(10);
			});
		}
		step("charms taken out", () -> {
			run(player -> {
				try {
					Field key = RelicBag.class.getDeclaredField("KEY");
					key.setAccessible(true);
					@SuppressWarnings({"unchecked", "rawtypes"})
					RelicBag.Data data = (RelicBag.Data) com.civilcraft.core.player.Profiles.of(player).get((com.civilcraft.core.player.ProfileKey) key.get(null));
					data.relics.clear();
					com.civilcraft.stats.PlayerStats.invalidate(player);
				} catch (ReflectiveOperationException error) {
					throw new IllegalStateException(error);
				}
			});
			List<String> left = settle(clean, 300);
			if (!left.isEmpty()) {
				bug("after the charms were taken out these are not as they were: " + String.join("; ", left));
			}
		});
	}

	// ---- creatures

	private void creatures(Copy copy) {
		BlockPos base = here();
		tidy(copy, base);
		List<MobType> types = new ArrayList<>();
		copy.locals().forEach(local -> types.add(local.type()));
		if (copy.hunter() != null) {
			types.add(copy.hunter());
		}
		if (types.isEmpty()) {
			return;
		}
		List<UUID> spawned = new ArrayList<>();
		step("spawning its creatures", () -> run(player -> {
			ServerLevel level = (ServerLevel) player.level();
			int at = 0;
			for (MobType type : types) {
				double angle = Math.PI * 2 * at++ / types.size();
				int x = (int) (player.getX() + Math.cos(angle) * 6), z = (int) (player.getZ() + Math.sin(angle) * 6);
				BlockPos stand = Packs.standable(level, x, player.getBlockY(), z);
				Vec3 where = stand == null ? player.position().add(Math.cos(angle) * 5, 1, Math.sin(angle) * 5) : Vec3.atBottomCenterOf(stand);
				try {
					Mob mob = Packs.spawn(copy, type, level, where, 2, 1.0);
					mob.setPersistenceRequired();
					mob.setTarget(player);
					spawned.add(mob.getUUID());
				} catch (RuntimeException error) {
					bug("spawning " + type.id() + " threw " + error + " at " + firstFrame(error));
				}
			}
			if (copy.hunter() != null) {
				Notice.hunt(player, level, copy, 1);
			}
		}));
		wait(100);
		step("creatures after five seconds", () -> run(player -> {
			ServerLevel level = (ServerLevel) player.level();
			for (UUID id : spawned) {
				Entity mob = level.getEntity(id);
				if (mob == null || !mob.isAlive()) {
					bug("a creature of the copy was gone within five seconds (" + id + ")");
				} else {
					mob.discard();
				}
			}
			for (Mob each : level.getEntitiesOfClass(Mob.class, player.getBoundingBox().inflate(60), mob -> mob.entityTags().contains(Packs.HUNTER_TAG))) {
				each.discard();
			}
		}));
		wait(5);
	}

	// ---- the boss

	private static final Method CAST;
	private static final Field PHASES;
	private static final Field MOVE_PHASE;

	static {
		try {
			CAST = BossFight.class.getDeclaredMethod("cast", Move.class, LivingEntity.class);
			CAST.setAccessible(true);
			PHASES = BossFight.class.getDeclaredField("phases");
			PHASES.setAccessible(true);
			MOVE_PHASE = Move.class.getDeclaredField("phase");
			MOVE_PHASE.setAccessible(true);
		} catch (ReflectiveOperationException error) {
			throw new IllegalStateException("BossFight changed, this test has to follow: " + error, error);
		}
	}

	private int phaseCount(BossFight fight) throws ReflectiveOperationException {
		return ((List<?>) PHASES.get(fight)).size() + 1;
	}

	private void boss(Copy copy) {
		CopySites.Placed place = on(player -> CopyWorlds.sites(copy).bossPlace());
		if (place == null) {
			if (copy.boss(CopyWorlds.level(copy), Vec3.ZERO, 1) != null) {
				bug("the copy has a boss and no place for it");
			}
			return;
		}
		BlockPos lair = on(player -> place.zone("boss"));
		BlockPos tunnel = on(player -> place.zone("tunnel"));
		Copy next = Copies.after(copy);
		int fromTick = used;
		tidy(copy, null);
		run(player -> player.teleportTo(CopyWorlds.level(copy), lair.getX() + 6.5, lair.getY() + 1, lair.getZ() + 0.5, Set.of(), 90, 0, true));
		wait(40);
		world.getConnection().waitForChunksRender();
		Snap before = clean;
		ServerLevel level = CopyWorlds.level(copy);
		Set<UUID> known = new HashSet<>();
		run(player -> {
			for (Entity each : level.getEntitiesOfClass(Entity.class, new AABB(Vec3.atCenterOf(lair), Vec3.atCenterOf(lair)).inflate(80), e -> !(e instanceof Player))) {
				known.add(each.getUUID());
			}
		});
		BlockState[] blocksBefore = blocksAround(level, lair);
		int partBefore = on(player -> Cost.count(player, copy.part()));

		// It wakes when somebody walks up to it.
		BossFight[] fight = new BossFight[1];
		for (int waited = 0; waited < 200 && fight[0] == null; waited += 10) {
			wait(10);
			fight[0] = on(player -> BossPlaces.fight(copy));
			run(player -> {
				Damage.heal(player, 1e9);
			});
		}
		if (fight[0] == null) {
			bug("the boss did not wake within ten seconds of somebody standing 6 blocks from its floor, waking it by hand");
			fight[0] = on(player -> BossPlaces.start(copy, level, Vec3.atBottomCenterOf(lair)));
		}
		if (fight[0] == null) {
			bug("the boss could not be started at all");
			return;
		}
		wait(80);
		BossFight live = fight[0];
		if (!on(player -> live.boss().isAlive() && live.boss().level() == level)) {
			bug("the boss is not alive in its place after it woke");
			return;
		}
		photograph(copy, live);
		tidy2(copy, lair);

		int phases;
		try {
			phases = phaseCount(live);
		} catch (ReflectiveOperationException error) {
			bug("could not read the phases", error);
			phases = 1;
		}
		int seen = 1;
		boolean ended = false;
		castPhase:
		for (int guard = 0; guard < phases + 2 && !ended; guard++) {
			int phase = on(player -> live.phase());
			seen = Math.max(seen, phase);
			step("boss moves of phase " + phase, () -> castAll(copy, live, phase));
			wait(70);
			if (!on(player -> BossPlaces.fight(copy) == live)) {
				ended = true;
				break;
			}
			// Real damage, a little at a time, until the next phase begins or it falls.
			double mult = 1;
			int dry = 0;
			for (int hit = 0; hit < 160; hit++) {
				if (used - fromTick > BOSS_TICKS) {
					bug("the fight with the boss was still going after " + (used - fromTick) + " ticks, stopping it");
					run(player -> live.stop("&7test"));
					break castPhase;
				}
				final double amount = mult;
				double[] state = on(player -> {
					if (BossPlaces.fight(copy) != live) {
						return new double[] {-1, 0, 0};
					}
					Mob boss = live.boss();
					double hp = boss.getHealth();
					Damage.heal(player, 1e9);
					Damage.deal(boss, player, Hit.trueDamage(Vitals.maxHp(boss) * 0.03 * amount).ignoringIFrames());
					return new double[] {hp, boss.getHealth(), live.phase()};
				});
				wait(6);
				if (state[0] < 0) {
					ended = true;
					break;
				}
				double mult2 = mult;
				double dropped = state[0] - on(player -> BossPlaces.fight(copy) == live ? (double) live.boss().getHealth() : 0);
				if (dropped <= 0 && on(player -> BossPlaces.fight(copy) == live)) {
					dry++;
					if (dry == 4) {
						bug("the boss took no damage from four real hits in phase " + phase + " (health " + state[0] + ")");
					}
					if (dry >= 12) {
						bug("giving up on hurting the boss in phase " + phase);
						run(player -> live.stop("&7test"));
						break castPhase;
					}
				} else {
					dry = 0;
					double max = on(player -> (double) live.boss().getMaxHealth());
					if (dropped < max * 0.003 && mult < 64) {
						mult *= 2;
					}
				}
				if (on(player -> BossPlaces.fight(copy) == live && live.phase() > phase)) {
					break;
				}
			}
			if (ended) {
				break;
			}
		}
		if (!ended) {
			ended = waitForEnd(copy, live);
		}
		step("after the boss", () -> afterBoss(copy, next, lair, tunnel, before, known, blocksBefore, partBefore, level));
	}

	private static void hideHud(net.minecraft.client.Minecraft client, boolean hidden) {
		if (client.gui.hud.isHidden() != hidden) {
			client.gui.hud.toggle();
		}
	}

	private boolean waitForEnd(Copy copy, BossFight live) {
		for (int waited = 0; waited < 300; waited += 10) {
			if (on(player -> BossPlaces.fight(copy) != live)) {
				return true;
			}
			wait(10);
			run(player -> Damage.deal(live.boss(), player, Hit.trueDamage(Vitals.maxHp(live.boss())).ignoringIFrames()));
		}
		bug("the boss fight did not end within 15 seconds of the boss having no health left");
		return false;
	}

	private void tidy2(Copy copy, BlockPos lair) {
		run(player -> {
			Damage.heal(player, 1e9);
			if (!player.isAlive()) {
				return;
			}
			player.setGameMode(GameType.SURVIVAL);
			player.teleportTo(CopyWorlds.level(copy), lair.getX() + 6.5, lair.getY() + 1, lair.getZ() + 0.5, Set.of(), 90, 0, true);
		});
	}

	private void photograph(Copy copy, BossFight live) {
		step("boss picture", () -> {
			Vec3 at = on(player -> live.boss().position());
			run(player -> {
				player.setGameMode(GameType.SPECTATOR);
				player.teleportTo(CopyWorlds.level(copy), at.x - 14, at.y, at.z, Set.of(), -90, 0, true);
			});
			context.runOnClient(client -> hideHud(client, true));
			wait(25);
			world.getConnection().waitForChunksRender();
			context.takeScreenshot("copy-" + copy.number.replace('.', '_') + "-boss-close");
			context.runOnClient(client -> hideHud(client, false));
			run(player -> player.setGameMode(GameType.SURVIVAL));
		});
	}

	/** Casts every move that can be used in this phase, a few ticks apart, and then gives them time to land. */
	private void castAll(Copy copy, BossFight live, int phase) {
		for (Move move : live.moves()) {
			int from;
			try {
				from = MOVE_PHASE.getInt(move);
			} catch (ReflectiveOperationException error) {
				from = 1;
			}
			if (from > phase) {
				continue;
			}
			String name = move.name();
			step("boss move " + name + " in phase " + phase, () -> {
				run(player -> {
					if (BossPlaces.fight(copy) != live) {
						return;
					}
					Damage.heal(player, 1e9);
					try {
						CAST.invoke(live, move, player);
					} catch (java.lang.reflect.InvocationTargetException error) {
						throw new IllegalStateException("move " + name + " threw " + error.getCause(), error.getCause());
					} catch (IllegalAccessException error) {
						throw new IllegalStateException(error);
					}
				});
				wait(8);
			});
			if (!on(player -> player.isAlive() && Copies.of(player.level()) == copy)) {
				bug("the player died to boss move " + name + " in phase " + phase + " despite resistance and regeneration");
				server.runCommand("effect give @a minecraft:resistance infinite 4 true");
				server.runCommand("effect give @a minecraft:regeneration infinite 4 true");
				CopySites.Placed place = on(player -> CopyWorlds.sites(copy).bossPlace());
				BlockPos lair = on(player -> place.zone("boss"));
				run(player -> Tester.set(player.getUUID(), true));
				tidy2(copy, lair);
			}
		}
	}

	/** Reads the blocks round the lair a few columns a tick, so the server thread is never held for long. */
	private BlockState[] blocksAround(ServerLevel level, BlockPos lair) {
		BlockState[] out = new BlockState[61 * 61 * 37];
		for (int from = -30; from <= 30; from += 6) {
			int start = from, end = Math.min(30, from + 5);
			run(player -> {
				BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
				for (int x = start; x <= end; x++) {
					for (int z = -30; z <= 30; z++) {
						boolean loaded = level.hasChunkAt(pos.set(lair.getX() + x, lair.getY(), lair.getZ() + z));
						for (int y = -6; y <= 30; y++) {
							out[((x + 30) * 61 + (z + 30)) * 37 + y + 6] = loaded ? level.getBlockState(pos.set(lair.getX() + x, lair.getY() + y, lair.getZ() + z)) : null;
						}
					}
				}
			});
			wait(1);
		}
		return out;
	}

	private static boolean ground(BlockState state) {
		return state.is(net.minecraft.tags.BlockTags.DIRT) || state.is(net.minecraft.world.level.block.Blocks.FARMLAND);
	}

	/** What the game itself changes with time: plants, snow, ice, leaves and fluids. */
	private static boolean soft(BlockState state) {
		return !ground(state) && !state.isAir() && (state.is(net.minecraft.world.level.block.Blocks.SNOW) || state.is(net.minecraft.tags.BlockTags.ICE) || state.is(net.minecraft.tags.BlockTags.LEAVES)
			|| !state.getFluidState().isEmpty() || state.getBlock() instanceof net.minecraft.world.level.block.BonemealableBlock || state.is(net.minecraft.tags.BlockTags.REPLACEABLE));
	}

	private static boolean byTime(BlockState a, BlockState b) {
		boolean aTime = ground(a) || soft(a), bTime = ground(b) || soft(b);
		return aTime && bTime || a.isAir() && soft(b) || b.isAir() && soft(a);
	}

	private static String name(BlockState state) {
		return BuiltInRegistries.BLOCK.getKey(state.getBlock()).getPath();
	}

	private void afterBoss(Copy copy, Copy next, BlockPos lair, BlockPos tunnel, Snap before, Set<UUID> known, BlockState[] blocksBefore, int partBefore, ServerLevel level) {
		wait(100);
		if (on(player -> BossPlaces.fight(copy) != null)) {
			bug("the fight is still running 5 seconds after it should have ended");
		}
		if (on(player -> BossFight.active().stream().anyMatch(each -> each instanceof CopyBoss boss && boss.copy() == copy))) {
			bug("a fight of this copy is still listed as active");
		}
		boolean won = on(player -> CopyLog.hasBeaten(player, copy));
		if (!won) {
			bug("the win was not written down for the player");
		}
		if (next != null) {
			if (!on(player -> CopyLog.isOpen(player, next))) {
				bug("beating the boss did not open copy " + next.number);
			}
			if (copy.number.equals("103") && !next.number.equals("104")) {
				bug("after copy 103 comes copy " + next.number + " and not 104");
			}
		} else if (!copy.last() && !copy.uncounted()) {
			bug("there is no copy after this one though it is not the last of the plan");
		}
		if (copy.last() && next != null) {
			bug("the last copy has a copy after it: " + next.number);
		}
		for (int waited = 0; waited < 100 && on(player -> Cost.count(player, copy.part()) <= partBefore && level.getEntitiesOfClass(ItemEntity.class, new AABB(lair).inflate(70),
			item -> copy.part().equals(CustomItems.idOf(item.getItem()))).isEmpty()); waited += 10) {
			wait(10);
		}
		if (on(player -> Cost.count(player, copy.part()) <= partBefore && level.getEntitiesOfClass(ItemEntity.class, new AABB(lair).inflate(70),
			item -> copy.part().equals(CustomItems.idOf(item.getItem()))).isEmpty())) {
			bug("the boss left no " + copy.part() + " behind");
		}
		// Whatever it called, drew or built must be gone.
		List<String> left = on(player -> {
			List<String> out = new ArrayList<>();
			Map<String, Integer> kinds = new LinkedHashMap<>();
			for (Entity each : level.getEntitiesOfClass(Entity.class, new AABB(lair).inflate(80), e -> !(e instanceof Player) && !(e instanceof ItemEntity)
				&& !(e instanceof net.minecraft.world.entity.ExperienceOrb) && !known.contains(e.getUUID()))) {
				boolean helper = each instanceof net.minecraft.world.entity.Display || each instanceof net.minecraft.world.entity.Interaction || each instanceof net.minecraft.world.entity.Marker
					|| each instanceof Mob mob && !mob.entityTags().contains(Packs.TAG) && !mob.entityTags().contains(Packs.HUNTER_TAG);
				if (helper && each.isAlive()) {
					kinds.merge(BuiltInRegistries.ENTITY_TYPE.getKey(each.getType()).toString(), 1, Integer::sum);
				}
			}
			kinds.forEach((kind, count) -> out.add(count + " " + kind));
			return out;
		});
		if (!left.isEmpty()) {
			bug("the boss left these behind: " + String.join(", ", left));
		}
		BlockState[] blocksAfter = blocksAround(level, lair);
		int changed = 0;
		Map<String, Integer> kinds = new HashMap<>();
		Map<String, String> firsts = new HashMap<>();
		for (int x = -30; x <= 30; x++) {
			for (int z = -30; z <= 30; z++) {
				boolean aroundTunnel = Math.abs(lair.getX() + x - tunnel.getX()) <= 8 && Math.abs(lair.getZ() + z - tunnel.getZ()) <= 8;
				for (int y = -6; y <= 30; y++) {
					int at = ((x + 30) * 61 + (z + 30)) * 37 + y + 6;
					BlockState was = blocksBefore[at], now = blocksAfter[at];
					if (!aroundTunnel && was != null && now != null && was != now && !byTime(was, now)) {
						String key = name(was) + " -> " + name(now);
						changed++;
						kinds.merge(key, 1, Integer::sum);
						firsts.putIfAbsent(key, new BlockPos(lair.getX() + x, lair.getY() + y, lair.getZ() + z).toShortString());
					}
				}
			}
		}
		if (changed > 0) {
			String top = kinds.entrySet().stream().sorted((a, b) -> b.getValue() - a.getValue()).limit(3).map(e -> e.getKey() + " x" + e.getValue() + " (first at " + firsts.get(e.getKey()) + ")")
				.collect(java.util.stream.Collectors.joining("; "));
			bug(changed + " blocks round the boss's place are not as they were before the fight, leaving out what time changes. Commonest: " + top);
		}
		List<String> stuck = settle(before, 600);
		if (!stuck.isEmpty()) {
			bug("after the fight the player is left with: " + String.join("; ", stuck));
		}
	}
}
