package com.civilcraft.assistant;

import com.civilcraft.CivilCraft;
import com.civilcraft.core.Tasks;
import com.civilcraft.core.player.Profiles;
import com.civilcraft.core.text.Txt;
import com.civilcraft.mobs.Danger;
import com.civilcraft.economy.Coins;
import com.civilcraft.slayer.Quest;
import com.civilcraft.slayer.SlayerData;
import com.civilcraft.world.miscopy.Miscopy;
import com.civilcraft.world.tunnel.Tunnel;
import com.mojang.brigadier.arguments.StringArgumentType;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.fabricmc.fabric.api.entity.event.v1.ServerPlayerEvents;
import net.minecraft.commands.Commands;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;

/** {@code /ai <message>} asks the assistant something; {@code /ai tips on|off} switches the tips. */
final class AiCommand {
	private static final int HISTORY = 6;
	private static final long ASK_GAP_MILLIS = 4_000;

	private static final Map<UUID, Deque<Brain.Exchange>> HISTORIES = new HashMap<>();
	private static final RateLimit LIMIT = new RateLimit(ASK_GAP_MILLIS);
	private static Brain brain;

	private AiCommand() {
	}

	static void init() {
		ServerPlayerEvents.LEAVE.register(player -> {
			HISTORIES.remove(player.getUUID());
			LIMIT.forget(player.getUUID());
		});
		CommandRegistrationCallback.EVENT.register((dispatcher, buildContext, selection) -> dispatcher.register(Commands.literal("ai")
			.executes(context -> {
				Assistant.say(context.getSource().getPlayerOrException(), "Ask me anything. Try /ai how do slayers work.");
				return 1;
			})
			.then(Commands.literal("tips")
				.then(Commands.literal("on").executes(context -> tips(context.getSource().getPlayerOrException(), true)))
				.then(Commands.literal("off").executes(context -> tips(context.getSource().getPlayerOrException(), false))))
			.then(Commands.argument("message", StringArgumentType.greedyString()).executes(context -> {
				ask(context.getSource().getPlayerOrException(), StringArgumentType.getString(context, "message"));
				return 1;
			}))));
	}

	private static int tips(ServerPlayer player, boolean on) {
		Tips.setEnabled(player, on);
		Assistant.say(player, on ? "Tips are on. I'll chip in when something is new." : "Tips are off. I'll stay quiet unless you ask.");
		return 1;
	}

	private static synchronized Brain brain() {
		if (brain == null) {
			String key = System.getenv("ANTHROPIC_API_KEY");
			Brain chosen = new ScriptedBrain();
			if (key != null && !key.isBlank()) {
				try {
					chosen = new ClaudeBrain();
				} catch (Throwable error) {
					CivilCraft.LOGGER.warn("The assistant could not start its model client, using the scripted answers: {}", error.toString());
				}
			}
			brain = chosen;
		}
		return brain;
	}

	private static void ask(ServerPlayer player, String raw) {
		if (Reboot.active(player)) {
			player.sendSystemMessage(Txt.of("&7(" + Assistant.name() + " is restarting)"));
			return;
		}
		String message = Replies.in(raw);
		if (message.isEmpty()) {
			return;
		}
		if (!LIMIT.tryAcquire(player.getUUID(), System.currentTimeMillis())) {
			Assistant.say(player, "One moment. I'm still on your last question.");
			return;
		}
		UUID who = player.getUUID();
		Brain.Context context = contextOf(player);
		List<Brain.Exchange> history = new ArrayList<>(HISTORIES.getOrDefault(who, new ArrayDeque<>()));
		brain().reply(context, history, message).whenComplete((reply, error) -> Tasks.server().execute(() -> {
			String text = Replies.out(error != null || reply == null ? ScriptedBrain.answer(context.player(), message) : reply);
			ServerPlayer back = Tasks.server().getPlayerList().getPlayer(who);
			if (back == null || text.isEmpty()) {
				return;
			}
			Assistant.say(back, text);
			Deque<Brain.Exchange> kept = HISTORIES.computeIfAbsent(who, id -> new ArrayDeque<>());
			kept.addLast(new Brain.Exchange(message, text));
			while (kept.size() > HISTORY) {
				kept.removeFirst();
			}
		}));
	}

	private static Brain.Context contextOf(ServerPlayer player) {
		ServerLevel level = player.level();
		Quest quest = Profiles.of(player).get(SlayerData.KEY).quest;
		String active = quest == null ? "none" : quest.family + " tier " + quest.tier;
		return new Brain.Context(player.getPlainTextName(), Danger.ring(Danger.distance(level, player.blockPosition())).name(),
			Miscopy.fidelity(level, player.blockPosition()), Coins.purse(player.getUUID()), active, Tunnel.isCopy(level));
	}
}
