package com.civilcraft.core.anticheat;

import com.civilcraft.CivilCraft;
import com.civilcraft.core.Perms;
import com.civilcraft.core.Tasks;
import com.civilcraft.core.Tester;
import com.civilcraft.core.config.Config;
import com.civilcraft.core.text.Txt;
import com.civilcraft.gather.Gathering;
import java.util.ArrayDeque;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.fabricmc.fabric.api.entity.event.v1.ServerPlayerEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.player.AttackEntityCallback;
import net.fabricmc.fabric.api.event.player.PlayerBlockBreakEvents;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.arguments.EntityArgument;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;

/**
 * Watches for what a modified client does and a real one cannot, and tells the admins who are online. Three things are also
 * stopped as they happen: a swing or a block broken past what a hand can do is refused. Nobody is kicked or banned by it;
 * that stays an admin's call, with {@code /cca anticheat} to see who tripped what.
 *
 * <p>Movement is left to the game's own checks apart from hovering, because dashes, grapples, wings and Speed in the
 * hundreds all look like speed hacks to a rule that does not know the items.
 *
 * <p>X-ray is caught by counting, not by hiding ore: of the natural stone and ore a player mines, the share that is
 * diamond, emerald or ancient debris. Tunnelling finds a few in a hundred. Someone who walks from one to the next
 * finds far more, and that is what the alert reports. Hiding ore from the client would mean rewriting every chunk
 * that is sent, which this does not do.
 */
public final class AntiCheat {
	public enum Check {
		CLICKS("autoclicker"), NUKER("nuker"), XRAY("x-ray"), HOVER("flight");

		public final String label;

		Check(String label) {
			this.label = label;
		}
	}

	/** More swings than this in a second are refused. Nobody clicks this fast by hand. */
	static final int MAX_CLICKS = 22;
	/** A client breaks one block a tick at most, so this many in one tick or this many in a second is a nuker. */
	static final int MAX_BREAKS_PER_TICK = 4;
	static final int MAX_BREAKS_PER_SECOND = 30;
	/** X-ray: looked at once a player has mined this many natural blocks and found this many rare ores among them. */
	static final int XRAY_SAMPLE = 150;
	static final int XRAY_FINDS = 12;
	static final double XRAY_SHARE = 0.12;
	/** The counts are halved this often, so an old lucky cave does not follow a player around. */
	private static final int XRAY_DECAY_TICKS = 20 * 60 * 20;
	/** Seconds in the air without coming down, with nothing that explains it. */
	static final int HOVER_SECONDS = 6;
	private static final long ALERT_GAP_TICKS = 20 * 60;

	private static final class Watch {
		final ArrayDeque<Long> clicks = new ArrayDeque<>();
		final ArrayDeque<Long> breaks = new ArrayDeque<>();
		long breakTick;
		int breaksThisTick;
		double mined;
		double rare;
		int hover;
		double lastY;
		final Map<Check, Integer> flags = new EnumMap<>(Check.class);
		final Map<Check, Long> alerted = new EnumMap<>(Check.class);
	}

	private static final Map<UUID, Watch> WATCHED = new HashMap<>();

	private AntiCheat() {
	}

	public static void init() {
		AttackEntityCallback.EVENT.register((player, level, hand, entity, hit) ->
			player instanceof ServerPlayer sp && watched(sp) && !swing(sp) ? InteractionResult.FAIL : InteractionResult.PASS);
		PlayerBlockBreakEvents.BEFORE.register((level, player, pos, state, blockEntity) ->
			!(player instanceof ServerPlayer sp) || !watched(sp) || mayBreak(sp));
		Gathering.HARVEST.register(harvest -> {
			if (harvest.kind() == Gathering.Kind.MINING && watched(harvest.player())) {
				mined(harvest.player(), harvest.state().getBlock());
			}
		});
		ServerLifecycleEvents.SERVER_STARTED.register(server -> {
			WATCHED.clear();
			Tasks.every(20, AntiCheat::everySecond);
			Tasks.every(XRAY_DECAY_TICKS, () -> WATCHED.values().forEach(watch -> {
				watch.mined /= 2;
				watch.rare /= 2;
			}));
		});
		ServerPlayerEvents.LEAVE.register(player -> WATCHED.remove(player.getUUID()));
		CommandRegistrationCallback.EVENT.register((dispatcher, context, selection) -> dispatcher.register(Commands.literal("cca")
			.then(Commands.literal("anticheat").requires(Perms.admin())
				.executes(c -> report(c.getSource()))
				.then(Commands.literal("reset").then(Commands.argument("player", EntityArgument.player()).executes(c -> {
					ServerPlayer target = EntityArgument.getPlayer(c, "player");
					WATCHED.remove(target.getUUID());
					c.getSource().sendSuccess(() -> Txt.of("&7Cleared what was held against &f" + target.getPlainTextName() + "&7."), true);
					return 1;
				}))))));
	}

	/** Creative and spectator players, and admins in tester mode, do things survival hands cannot. */
	private static boolean watched(ServerPlayer player) {
		return Config.get().antiCheat && !player.isCreative() && !player.isSpectator() && !Tester.isActive(player);
	}

	private static Watch watch(ServerPlayer player) {
		return WATCHED.computeIfAbsent(player.getUUID(), id -> new Watch());
	}

	/** Counts a swing; false when it is one too many for the last second. */
	private static boolean swing(ServerPlayer player) {
		Watch watch = watch(player);
		int count = inLastSecond(watch.clicks);
		if (count > MAX_CLICKS) {
			flag(player, Check.CLICKS, count + " swings in a second");
			return false;
		}
		return true;
	}

	/** Counts a block the client asked to break; false when no hand breaks that many. */
	private static boolean mayBreak(ServerPlayer player) {
		Watch watch = watch(player);
		long now = Tasks.tick();
		if (watch.breakTick != now) {
			watch.breakTick = now;
			watch.breaksThisTick = 0;
		}
		watch.breaksThisTick++;
		int second = inLastSecond(watch.breaks);
		if (watch.breaksThisTick > MAX_BREAKS_PER_TICK || second > MAX_BREAKS_PER_SECOND) {
			flag(player, Check.NUKER, watch.breaksThisTick > MAX_BREAKS_PER_TICK ? watch.breaksThisTick + " blocks in one tick" : second + " blocks in a second");
			return false;
		}
		return true;
	}

	/** Adds now to the times and returns how many of them fall in the last second. */
	private static int inLastSecond(ArrayDeque<Long> times) {
		long now = Tasks.tick();
		times.addLast(now);
		while (!times.isEmpty() && now - times.peekFirst() >= 20) {
			times.removeFirst();
		}
		return times.size();
	}

	private static void mined(ServerPlayer player, Block block) {
		Watch watch = watch(player);
		watch.mined++;
		if (rare(block)) {
			watch.rare++;
		}
		if (suspicious(watch.mined, watch.rare)) {
			flag(player, Check.XRAY, (int) watch.rare + " rare ores in " + (int) watch.mined + " blocks mined (" + Math.round(100 * watch.rare / watch.mined) + "%)");
		}
	}

	static boolean rare(Block block) {
		return block == Blocks.DIAMOND_ORE || block == Blocks.DEEPSLATE_DIAMOND_ORE || block == Blocks.EMERALD_ORE || block == Blocks.DEEPSLATE_EMERALD_ORE
			|| block == Blocks.ANCIENT_DEBRIS;
	}

	/** Whether this many rare ores among this many mined blocks is more than tunnelling finds. */
	static boolean suspicious(double mined, double rare) {
		return mined >= XRAY_SAMPLE && rare >= XRAY_FINDS && rare / mined > XRAY_SHARE;
	}

	private static void everySecond() {
		for (ServerPlayer player : Tasks.server().getPlayerList().getPlayers()) {
			if (!watched(player)) {
				continue;
			}
			Watch watch = watch(player);
			boolean explained = player.onGround() || player.isInWater() || player.isInLava() || player.onClimbable() || player.isFallFlying() || player.isPassenger()
				|| player.getAbilities().mayfly || player.hasEffect(MobEffects.LEVITATION) || player.hasEffect(MobEffects.SLOW_FALLING) || !player.isAlive();
			// Coming down at all is falling, however slowly an item makes it.
			if (explained || player.getY() < watch.lastY - 0.5) {
				watch.hover = 0;
			} else if (++watch.hover >= HOVER_SECONDS) {
				flag(player, Check.HOVER, watch.hover + " seconds in the air without coming down");
				watch.hover = 0;
			}
			watch.lastY = player.getY();
		}
	}

	private static void flag(ServerPlayer player, Check check, String what) {
		Watch watch = watch(player);
		int times = watch.flags.merge(check, 1, Integer::sum);
		Long last = watch.alerted.get(check);
		if (last != null && Tasks.tick() - last < ALERT_GAP_TICKS) {
			return;
		}
		watch.alerted.put(check, Tasks.tick());
		CivilCraft.LOGGER.warn("Anti-cheat: {} tripped {} ({} times): {}", player.getPlainTextName(), check.label, times, what);
		for (ServerPlayer admin : Tasks.server().getPlayerList().getPlayers()) {
			if (Perms.isAdmin(admin)) {
				Txt.send(admin, "&c[Anti-cheat] &f" + player.getPlainTextName() + " &7tripped &f" + check.label + " &8(x" + times + ")&7: " + what + ".");
			}
		}
	}

	private static int report(CommandSourceStack source) {
		boolean any = false;
		for (ServerPlayer player : source.getServer().getPlayerList().getPlayers()) {
			Watch watch = WATCHED.get(player.getUUID());
			if (watch == null || watch.flags.isEmpty()) {
				continue;
			}
			any = true;
			StringBuilder line = new StringBuilder("&f" + player.getPlainTextName() + "&7:");
			watch.flags.forEach((check, times) -> line.append(" &f").append(check.label).append(" &8x").append(times));
			if (watch.mined >= 1) {
				line.append(" &8| &7rare ores &f").append((int) watch.rare).append("&7/&f").append((int) watch.mined);
			}
			source.sendSuccess(() -> Txt.of(line.toString()), false);
		}
		if (!any) {
			source.sendSuccess(() -> Txt.of(Config.get().antiCheat ? "&7Nobody online has tripped a check." : "&7The anti-cheat is switched off (antiCheat in the config)."), false);
		}
		return 1;
	}
}
