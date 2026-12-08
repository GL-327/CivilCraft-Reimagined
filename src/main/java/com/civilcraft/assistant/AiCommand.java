package com.civilcraft.assistant;

import com.civilcraft.CivilCraft;
import com.civilcraft.core.Perms;
import com.civilcraft.core.Tasks;
import com.civilcraft.core.hud.Sidebar;
import com.civilcraft.core.player.Profiles;
import com.civilcraft.core.text.Txt;
import com.civilcraft.economy.Coins;
import com.civilcraft.mobs.Danger;
import com.civilcraft.slayer.Quest;
import com.civilcraft.slayer.SlayerData;
import com.civilcraft.world.miscopy.Miscopy;
import com.civilcraft.world.tunnel.Tunnel;
import com.mojang.brigadier.arguments.StringArgumentType;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ThreadLocalRandom;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.fabricmc.fabric.api.entity.event.v1.ServerPlayerEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;

/** {@code /ai <message>} talks to Cara, {@code /drius <message>} to Drius, {@code /ai tips on|off} switches the tips, {@code /cca ai} is for admins. */
final class AiCommand {
	private static final long ASK_GAP_MILLIS = 4_000;
	private static final String NOT_INSTALLED = "&7Drius is not installed.";

	private static final Brains BRAINS = new Brains();
	private static final CutOff CUTS = new CutOff();
	private static final RateLimit LIMIT = new RateLimit(ASK_GAP_MILLIS);
	private static final Set<UUID> THINKING = ConcurrentHashMap.newKeySet();

	private AiCommand() {
	}

	/** True while this player's question is waiting or being answered. */
	static boolean thinking(UUID player) {
		return THINKING.contains(player);
	}

	static void init() {
		ServerLifecycleEvents.SERVER_STARTED.register(server -> BRAINS.local.start());
		ServerLifecycleEvents.SERVER_STOPPING.register(server -> BRAINS.local.close());
		ServerPlayerEvents.LEAVE.register(player -> {
			UUID who = player.getUUID();
			LIMIT.forget(who);
			CUTS.forget(who);
			THINKING.remove(who);
			BRAINS.local.forget(who);
		});
		CommandRegistrationCallback.EVENT.register((dispatcher, buildContext, selection) -> {
			dispatcher.register(Commands.literal("ai")
				.executes(context -> {
					Assistant.say(context.getSource().getPlayerOrException(), "Ask me anything. Try /ai how do slayers work.");
					return 1;
				})
				.then(Commands.literal("tips")
					.then(Commands.literal("on").executes(context -> tips(context.getSource().getPlayerOrException(), true)))
					.then(Commands.literal("off").executes(context -> tips(context.getSource().getPlayerOrException(), false))))
				.then(Commands.argument("message", StringArgumentType.greedyString()).executes(context -> {
					ask(context.getSource().getPlayerOrException(), Persona.CARA, StringArgumentType.getString(context, "message"));
					return 1;
				})));
			dispatcher.register(Commands.literal("drius")
				.executes(context -> {
					ServerPlayer player = context.getSource().getPlayerOrException();
					player.sendSystemMessage(Txt.of(Assistant.driusAvailable(player) ? Persona.DRIUS.prefix() + "State your query, wearer." : NOT_INSTALLED));
					return 1;
				})
				.then(Commands.argument("message", StringArgumentType.greedyString()).executes(context -> {
					ask(context.getSource().getPlayerOrException(), Persona.DRIUS, StringArgumentType.getString(context, "message"));
					return 1;
				})));
			dispatcher.register(Commands.literal("cca").then(Commands.literal("ai").requires(Perms.admin())
				.then(Commands.literal("status").executes(context -> status(context.getSource())))
				.then(Commands.literal("test").then(Commands.argument("text", StringArgumentType.greedyString())
					.executes(context -> test(context.getSource(), StringArgumentType.getString(context, "text")))))));
		});
	}

	private static int tips(ServerPlayer player, boolean on) {
		Tips.setEnabled(player, on);
		Assistant.say(player, on ? "Tips are on. I'll chip in when something is new." : "Tips are off. I'll stay quiet unless you ask.");
		return 1;
	}

	private static void ask(ServerPlayer player, Persona persona, String raw) {
		if (persona == Persona.DRIUS && !Assistant.driusAvailable(player)) {
			player.sendSystemMessage(Txt.of(NOT_INSTALLED));
			return;
		}
		if (Reboot.active(player)) {
			player.sendSystemMessage(Txt.of("&7(" + Assistant.name() + " is restarting)"));
			return;
		}
		String message = Replies.in(raw);
		if (message.isEmpty()) {
			return;
		}
		UUID who = player.getUUID();
		if (persona == Persona.CARA && Assistant.silenced(player)) {
			speak(player, persona, CutOff.SILENCED);
			return;
		}
		if (THINKING.contains(who) || !LIMIT.tryAcquire(who, System.currentTimeMillis())) {
			speak(player, persona, persona == Persona.DRIUS ? "Query in progress." : "One moment. I'm still on your last question.");
			return;
		}
		AssistantData data = Profiles.of(player).get(Assistant.DATA);
		Brain.Request request = new Brain.Request(persona, contextOf(player), persona == Persona.CARA ? Traits.line(who) : "", data.exchanges(persona.key()),
			Knowledge.factsFor(message), message);
		THINKING.add(who);
		Sidebar.touch(player);
		BRAINS.reply(request).whenComplete((reply, error) -> Tasks.server().execute(() -> {
			THINKING.remove(who);
			ServerPlayer back = Tasks.server().getPlayerList().getPlayer(who);
			if (back == null) {
				return;
			}
			Sidebar.touch(back);
			String raw2 = error != null || reply == null || reply.isBlank() ? ScriptedBrain.answer(persona, request.context().player(), message, request.facts(), 1.0, 0) : reply;
			deliver(back, persona, message, raw2);
		}));
	}

	/** Cleans the reply, applies the cut-off for Cara, says it and remembers it. */
	private static void deliver(ServerPlayer player, Persona persona, String message, String raw) {
		boolean marked = raw.contains(CutOff.MARKER);
		String text = Replies.out(raw.replace(CutOff.MARKER, ""));
		if (text.isEmpty()) {
			return;
		}
		CutOff.Result result = new CutOff.Result(text, false);
		if (persona == Persona.CARA && marked) {
			ThreadLocalRandom random = ThreadLocalRandom.current();
			result = CUTS.apply(player.getUUID(), text + " " + CutOff.MARKER, System.currentTimeMillis(), random.nextLong());
		}
		speak(player, persona, result.text());
		UUID who = player.getUUID();
		if (result.cut()) {
			int pick = ThreadLocalRandom.current().nextInt(CutOff.RECOVERY.size());
			Tasks.later(CutOff.NOTICE_TICKS, () -> toPlayer(who, CutOff.NOTICE));
			Tasks.later(CutOff.NOTICE_TICKS + CutOff.RECOVERY_TICKS, () -> {
				ServerPlayer there = Tasks.server().getPlayerList().getPlayer(who);
				if (there != null) {
					speak(there, Persona.CARA, CutOff.recovery(pick));
				}
			});
		}
		AssistantData data = Profiles.of(player).get(Assistant.DATA);
		data.remember(persona.key(), message, text);
		Profiles.of(player).markDirty();
	}

	private static void toPlayer(UUID who, String text) {
		ServerPlayer player = Tasks.server().getPlayerList().getPlayer(who);
		if (player != null) {
			player.sendSystemMessage(Txt.of(text));
		}
	}

	private static void speak(ServerPlayer player, Persona persona, String text) {
		player.sendSystemMessage(Txt.of(persona.prefix() + text));
	}

	private static Brain.Context contextOf(ServerPlayer player) {
		ServerLevel level = player.level();
		Quest quest = Profiles.of(player).get(SlayerData.KEY).quest;
		String active = quest == null ? "none" : quest.family + " tier " + quest.tier;
		return new Brain.Context(player.getUUID(), player.getPlainTextName(), where(level, player), Miscopy.fidelity(level, player.blockPosition()),
			Coins.purse(player.getUUID()), active, Assistant.silenced(player));
	}

	/** The ring the player stands in, or the depth of the copy they are in. */
	private static String where(ServerLevel level, ServerPlayer player) {
		if (Tunnel.isCopy(level)) {
			String path = level.dimension().identifier().getPath();
			return "copy depth " + path.substring(path.indexOf('_') + 1);
		}
		return Danger.ring(Danger.distance(level, player.blockPosition())).name();
	}

	private static int status(CommandSourceStack source) {
		LocalBrain local = BRAINS.local;
		Path file = LocalBrain.file();
		String size;
		try {
			size = Files.isRegularFile(file) ? Files.size(file) / 1_000_000 + " MB" : "missing";
		} catch (IOException error) {
			size = "unreadable";
		}
		Downloader download = local.download();
		String progress = download.running ? ", downloading " + Downloader.milestone(download.done, download.total, 1) + "% (" + download.done / 1_000_000 + " of "
			+ download.total / 1_000_000 + " MB)" : "";
		double speed = local.tokensPerSecond();
		List<String> lines = List.of(
			"Brain in use: " + BRAINS.which() + (BRAINS.endpoint.configured() ? " (endpoint set" + (BRAINS.endpoint.available() ? ", answering" : ", not answering: " + BRAINS.endpoint.lastError()) + ")" : ""),
			"Model file: " + file + " (" + size + ")",
			"Model: " + local.state() + progress,
			"Queue: " + local.waiting() + " waiting of " + ReplyQueue.MAX_WAITING,
			"Speed: " + (speed > 0 ? String.format("%.1f tokens per second", speed) : "no answers yet"),
			"Facts known: " + Knowledge.size());
		for (String line : lines) {
			source.sendSystemMessage(Component.literal(line));
		}
		return 1;
	}

	private static int test(CommandSourceStack source, String text) {
		ServerPlayer player = source.getPlayer();
		UUID who = player != null ? player.getUUID() : new UUID(0, 0);
		String name = player != null ? player.getPlainTextName() : "Admin";
		Brain.Context context = player != null ? contextOf(player) : new Brain.Context(who, name, "Capitol Lands", 100, 0, "none", false);
		String message = Replies.in(text);
		Brain.Request request = new Brain.Request(Persona.CARA, context, Traits.line(who), List.of(), Knowledge.factsFor(message), message);
		String brain = BRAINS.which();
		long started = System.currentTimeMillis();
		source.sendSystemMessage(Component.literal("Asking the " + brain + " brain..."));
		BRAINS.reply(request).whenComplete((reply, error) -> Tasks.server().execute(() -> {
			String shown = error != null ? "failed: " + error : reply;
			source.sendSystemMessage(Component.literal("[" + brain + ", " + (System.currentTimeMillis() - started) + " ms] " + shown));
			CivilCraft.LOGGER.info("Assistant test ({}): {} -> {}", brain, message, shown);
		}));
		return 1;
	}
}
