package com.civilcraft.assistant;

import com.civilcraft.core.Tasks;
import com.civilcraft.core.config.Config;
import com.civilcraft.core.player.Profiles;
import com.civilcraft.core.text.Txt;
import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.HashMap;
import java.util.HexFormat;
import java.util.Map;
import java.util.UUID;
import java.util.function.Predicate;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.fabricmc.fabric.api.entity.event.v1.ServerPlayerEvents;
import net.fabricmc.fabric.api.permission.v1.PermissionContext;
import net.fabricmc.fabric.api.permission.v1.PermissionContextOwner;
import net.fabricmc.fabric.api.permission.v1.PermissionPredicates;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.arguments.EntityArgument;
import net.minecraft.commands.arguments.StringArgument;
import net.minecraft.server.level.ServerPlayer;

/**
 * M.I.C.A and Drius behind a code lock. While {@link Config#assistantResting} is true they are off for every player,
 * admins included, until the code is given: {@code /mica <code>} unlocks her for whoever typed it and
 * {@code /mica <code> <player> on|off} for somebody else. {@code /mica lock} puts her back. Being an admin opens nothing.
 */
public final class Rest {
	/** SHA-256 of the salt and the code, so the code is not written down here. */
	private static final String CODE_HASH = "f21ae5df37cdb8b72d6af68183b1772af284af856e4a2b2357224e7b80c6ddf6";
	private static final String SALT = "civilcraft-mica:";
	/** Wrong codes one player may give before they have to wait, so the code cannot be found by trying them all. */
	static final int TRIES = 5;
	private static final long WAIT_TICKS = 10 * 60 * 20;

	private record Tries(int wrong, long until) {
	}

	private static final Map<UUID, Tries> TRIED = new HashMap<>();

	private Rest() {
	}

	/** True when M.I.C.A is active for this player: server-wide when not resting, or unlocked for them with the code. */
	/** For {@code .requires}: the console, and a player she is awake for. A command of hers is not offered to anyone else at all. */
	public static <T extends PermissionContextOwner> Predicate<T> offered() {
		return PermissionPredicates.custom(Rest::offered, true);
	}

	static boolean offered(PermissionContext context) {
		return !(context.orElse(PermissionContext.ENTITY, null) instanceof ServerPlayer player) || awake(player);
	}

	public static boolean awake(ServerPlayer player) {
		return !Config.get().assistantResting || Profiles.of(player).get(Assistant.DATA).unlocked;
	}

	static boolean matches(String code) {
		try {
			byte[] hash = MessageDigest.getInstance("SHA-256").digest((SALT + code.strip()).getBytes(StandardCharsets.UTF_8));
			return MessageDigest.isEqual(hash, HexFormat.of().parseHex(CODE_HASH));
		} catch (NoSuchAlgorithmException e) {
			return false;
		}
	}

	static void init() {
		CommandRegistrationCallback.EVENT.register((dispatcher, buildContext, selection) -> {
			register(dispatcher, "mica");
			register(dispatcher, "MICA");
		});
		// If a player already had M.I.C.A unlocked before a restart, bring up the local AI automatically when they join.
		ServerPlayerEvents.JOIN.register(player -> {
			if (awake(player)) {
				AiCommand.BRAINS.local.startNow();
			}
		});
	}

	private static void register(CommandDispatcher<CommandSourceStack> dispatcher, String name) {
		dispatcher.register(Commands.literal(name)
			.executes(context -> status(context.getSource()))
			.then(Commands.literal("lock").executes(context -> set(context.getSource(), context.getSource().getPlayerOrException(), false)))
			.then(Commands.argument("code", StringArgument.word())
				.executes(context -> withCode(context.getSource(), StringArgument.getString(context, "code"), null, true))
				.then(Commands.argument("player", EntityArgument.player())
					.executes(context -> withCode(context.getSource(), StringArgument.getString(context, "code"), EntityArgument.getPlayer(context, "player"), true))
					.then(Commands.literal("on")
						.executes(context -> withCode(context.getSource(), StringArgument.getString(context, "code"), EntityArgument.getPlayer(context, "player"), true)))
					.then(Commands.literal("off")
						.executes(context -> withCode(context.getSource(), StringArgument.getString(context, "code"), EntityArgument.getPlayer(context, "player"), false))))));
	}

	private static int status(CommandSourceStack source) {
		ServerPlayer player = source.getPlayer();
		if (!Config.get().assistantResting) {
			source.sendSuccess(() -> Txt.of("&7" + Assistant.name() + " is active for everyone on this server."), false);
		} else if (player != null && awake(player)) {
			source.sendSuccess(() -> Txt.of("&7" + Assistant.name() + " is &aunlocked &7for you. &f/mica lock &7puts her back."), false);
		} else {
			source.sendSuccess(() -> Txt.of("&7" + Assistant.name() + " is &clocked&7. She opens with her code: &f/mica <code>"), false);
		}
		return 1;
	}

	private static int withCode(CommandSourceStack source, String code, ServerPlayer target, boolean on) throws CommandSyntaxException {
		ServerPlayer typed = source.getPlayer();
		UUID who = typed == null ? null : typed.getUUID();
		Tries tries = who == null ? null : TRIED.get(who);
		if (tries != null && tries.wrong >= TRIES && Tasks.tick() < tries.until) {
			source.sendFailure(Txt.of("&cToo many wrong codes. Try again in " + Math.max(1, (tries.until - Tasks.tick()) / 1200) + " min."));
			return 0;
		}
		if (!matches(code)) {
			if (who != null) {
				int wrong = tries == null || tries.wrong >= TRIES ? 1 : tries.wrong + 1;
				TRIED.put(who, new Tries(wrong, Tasks.tick() + WAIT_TICKS));
			}
			source.sendFailure(Txt.of("&cThat is not her code."));
			return 0;
		}
		if (who != null) {
			TRIED.remove(who);
		}
		return set(source, target != null ? target : source.getPlayerOrException(), on);
	}

	private static int set(CommandSourceStack source, ServerPlayer target, boolean next) {
		if (!Config.get().assistantResting) {
			source.sendSuccess(() -> Txt.of("&7" + Assistant.name() + " is already active for everyone on this server (assistantResting is false)."), false);
			return 1;
		}
		AssistantData data = Profiles.of(target).get(Assistant.DATA);
		data.unlocked = next;
		Profiles.of(target).markDirty();
		// /ai is only offered to players she is awake for, so the client needs the refreshed command tree.
		Tasks.server().getCommands().sendCommands(target);
		boolean self = source.getEntity() == target;
		String who = target.getPlainTextName();
		if (next) {
			AiCommand.BRAINS.local.startNow();
			if (self) {
				source.sendSuccess(() -> Txt.of("&a" + Assistant.name() + " &7is now &aunlocked &7for you. &f/mica lock &7puts her back."), false);
			} else {
				source.sendSuccess(() -> Txt.of("&a" + Assistant.name() + " &7is now &aunlocked &7for &f" + who + "&7."), false);
				target.sendSystemMessage(Txt.of("&d" + Assistant.name() + " &7has been unlocked for you. Use &f/ai <question> &7anytime or let her guide you passively."));
			}
			Assistant.say(target, "I'm awake, " + who + ". I'll keep an eye out for you and call out anything dangerous nearby.",
				Direction.of("happy", "wave", "hop", "note", Direction.Place.OUT));
		} else {
			if (self) {
				source.sendSuccess(() -> Txt.of("&7" + Assistant.name() + " is now &clocked &7for you."), false);
			} else {
				source.sendSuccess(() -> Txt.of("&7" + Assistant.name() + " is now &clocked &7for &f" + who + "&7."), false);
				target.sendSystemMessage(Txt.of("&7" + Assistant.name() + " has been locked again for you."));
			}
		}
		return 1;
	}
}
