package com.civilcraft.core;

import com.civilcraft.core.text.Txt;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import java.util.function.Consumer;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.fabricmc.fabric.api.entity.event.v1.ServerPlayerEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.arguments.EntityArgument;
import net.minecraft.server.level.ServerPlayer;
import org.jspecify.annotations.Nullable;

/**
 * Toggleable admin {@code /tester} mode: removes all ability cooldowns, removes all mana costs,
 * disables beam heat/overheat lockouts and unlocks recipe gates so admins can test freely forever.
 */
public final class Tester {
	private static final Set<UUID> ACTIVE = new HashSet<>();
	private static final List<Consumer<ServerPlayer>> ENABLE_HOOKS = new ArrayList<>();

	private Tester() {
	}

	public static void init() {
		ServerPlayerEvents.LEAVE.register(player -> ACTIVE.remove(player.getUUID()));
		ServerLifecycleEvents.SERVER_STOPPED.register(server -> ACTIVE.clear());
		CommandRegistrationCallback.EVENT.register((dispatcher, buildContext, selection) ->
			dispatcher.register(Commands.literal("tester")
				.requires(Perms.admin())
				.executes(ctx -> runToggle(ctx.getSource(), ctx.getSource().getPlayerOrException(), null))
				.then(Commands.literal("on").executes(ctx -> runToggle(ctx.getSource(), ctx.getSource().getPlayerOrException(), Boolean.TRUE)))
				.then(Commands.literal("off").executes(ctx -> runToggle(ctx.getSource(), ctx.getSource().getPlayerOrException(), Boolean.FALSE)))
				.then(Commands.argument("player", EntityArgument.player())
					.executes(ctx -> runToggle(ctx.getSource(), EntityArgument.getPlayer(ctx, "player"), null))
					.then(Commands.literal("on").executes(ctx -> runToggle(ctx.getSource(), EntityArgument.getPlayer(ctx, "player"), Boolean.TRUE)))
					.then(Commands.literal("off").executes(ctx -> runToggle(ctx.getSource(), EntityArgument.getPlayer(ctx, "player"), Boolean.FALSE))))));
	}

	/** Registers a callback run immediately whenever a player enables Tester Mode (e.g. clear cooldowns, refill mana). */
	public static void onEnable(Consumer<ServerPlayer> hook) {
		ENABLE_HOOKS.add(hook);
	}

	public static boolean isActive(@Nullable UUID player) {
		return player != null && ACTIVE.contains(player);
	}

	public static boolean isActive(@Nullable ServerPlayer player) {
		return player != null && ACTIVE.contains(player.getUUID());
	}

	/** Sets Tester Mode directly (pure/testable helper). Returns the new active state. */
	public static boolean set(UUID player, boolean active) {
		if (active) {
			ACTIVE.add(player);
		} else {
			ACTIVE.remove(player);
		}
		return active;
	}

	/** Toggles Tester Mode for a player id. Returns the new active state. */
	public static boolean toggle(UUID player) {
		return set(player, !ACTIVE.contains(player));
	}

	/** Clears all active testers; for tests. */
	static void reset() {
		ACTIVE.clear();
	}

	private static int runToggle(CommandSourceStack source, ServerPlayer target, @Nullable Boolean explicit) {
		boolean now = explicit != null ? set(target.getUUID(), explicit) : toggle(target.getUUID());
		if (now) {
			for (Consumer<ServerPlayer> hook : ENABLE_HOOKS) {
				hook.accept(target);
			}
			Txt.send(target, "&d&lTester Mode ENABLED &7- Zero cooldowns, zero mana cost, zero beam heat and unlocked gates. Run &f/tester &7to disable.");
			Txt.actionBar(target, "&d&lTester Mode: ON");
		} else {
			Txt.send(target, "&7Tester Mode &cDISABLED&7. Normal cooldowns, mana, heat and gates restored.");
			Txt.actionBar(target, "&7Tester Mode: OFF");
		}
		if (source.getEntity() != target) {
			source.sendSuccess(() -> Txt.of("&dTester Mode &7for &f" + target.getPlainTextName() + "&7: " + (now ? "&aON" : "&cOFF")), true);
		}
		return 1;
	}
}
