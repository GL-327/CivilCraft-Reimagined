package com.civilcraft.assistant;

import com.civilcraft.CivilCraft;
import com.civilcraft.core.Perms;
import com.civilcraft.core.Tasks;
import com.civilcraft.core.config.Config;
import com.civilcraft.core.hud.ActionBar;
import com.civilcraft.core.hud.Sidebar;
import com.civilcraft.core.player.Profiles;
import com.civilcraft.core.text.Txt;
import com.civilcraft.economy.Coins;
import com.civilcraft.items.CustomItem;
import com.civilcraft.items.CustomItems;
import com.civilcraft.records.Records;
import com.civilcraft.mobs.Danger;
import com.civilcraft.skills.Skill;
import com.civilcraft.skills.Skills;
import com.civilcraft.slayer.Levels;
import com.civilcraft.slayer.Quest;
import com.civilcraft.slayer.SlayerData;
import com.civilcraft.slayer.SlayerFamily;
import com.civilcraft.slayer.Slayers;
import com.civilcraft.world.miscopy.Miscopy;
import com.civilcraft.world.tunnel.Tunnel;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ThreadLocalRandom;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;
import java.util.concurrent.atomic.AtomicLong;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.fabricmc.fabric.api.entity.event.v1.ServerPlayerEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.permission.v1.PermissionContext;
import net.fabricmc.fabric.api.permission.v1.PermissionPredicates;
import net.minecraft.ChatFormatting;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.arguments.IntegerArgument;
import net.minecraft.commands.arguments.StringArgument;
import net.minecraft.commands.suggestions.SuggestionContext;
import net.minecraft.commands.suggestions.SuggestionProviders;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.permissions.PermissionLevel;
import net.minecraft.world.item.ItemStack;

/** {@code /ai <message>} talks to M.I.C.A, {@code /drius <message>} to Drius, {@code /ai tips on|off} switches the tips, {@code /ai forget} clears what she remembers of your talks, {@code /ai remember <text>}, {@code /ai notes} and {@code /ai forget <number|all>} keep, list and drop short notes, {@code /ai do <move>} asks her for one of her movements,{@code /ai body on|off|stay} says whether she may stand beside you, {@code /ai voice on|off} switches the sounds she makes as she speaks, {@code /ai ui on|off} switches the player's display, {@code /ai wake} and {@code /ai sleep} wake her and let her rest, {@code /ai turn} has her turn round, {@code /ai home} asks her the way to the nearest town or the Capitol, {@code /ai power} says how much charge she has, {@code /ai bond} shows how close the two of you are, {@code /ai look} opens her wardrobe, {@code /cca ai} is for admins (see {@link AiAdmin}). */
final class AiCommand {
	private static final long ASK_GAP_MILLIS = 4_000;
	/** How often the endpoint's model is woken while players are on: inside the five minutes Ollama keeps an idle model. */
	private static final int WARM_TICKS = 4 * 60 * 20;
	/** From question to answer, at most this long. Past it the scripted answer is given. */
	static final long DEADLINE_MILLIS = 45_000;
	private static final String NOT_INSTALLED = "&7Drius is not installed.";
	/** What she says as she keeps a note. */
	static final List<String> NOTED = List.of(
		"Kept. I won't forget it, {name}.",
		"Noted. It's safe with me.",
		"Got it. That's note {number}.");

	static final Brains BRAINS = new Brains();
	private static final CutOff CUTS = new CutOff();
	private static final RateLimit LIMIT = new RateLimit(ASK_GAP_MILLIS);
	/** One movement asked for at a time. */
	private static final RateLimit MOVES = new RateLimit(Moves.GAP_MILLIS);
	/** The question each player is waiting on, by ticket. An answer whose ticket is gone or replaced came too late and is dropped. */
	private static final Map<UUID, Long> ASKED = new ConcurrentHashMap<>();
	private static final AtomicLong TICKETS = new AtomicLong();

	private AiCommand() {
	}

	/** True while this player's question is waiting or being answered. */
	static boolean thinking(UUID player) {
		return ASKED.containsKey(player);
	}

	static void init() {
		ServerLifecycleEvents.SERVER_STARTED.register(server -> {
			BRAINS.local.start();
			// A model the endpoint has let go of takes a minute to come back: load it now, and keep it loaded while anyone is on.
			BRAINS.endpoint.warm();
			Tasks.every(WARM_TICKS, () -> {
				if (!server.getPlayerList().getPlayers().isEmpty()) {
					BRAINS.endpoint.warm();
				}
			});
		});
		ServerLifecycleEvents.SERVER_STOPPING.register(server -> {
			BRAINS.local.close();
			ASKED.clear();
		});
		ServerPlayerEvents.LEAVE.register(player -> {
			UUID who = player.getUUID();
			LIMIT.forget(who);
			MOVES.forget(who);
			// The pause between two cut-offs is kept, so a relog does not hurry her story along.
			ASKED.remove(who);
			BRAINS.local.forget(who);
			Assistant.SAID.forget(who);
		});
		CommandRegistrationCallback.EVENT.register((dispatcher, buildContext, selection) -> {
			dispatcher.register(Commands.literal("ai").requires(PermissionPredicates.custom(source -> {
				// Locked she is not offered at all, except to a player who unlocked her with the code.
				if (!Rest.offered(source)) {
					return false;
				}
				// Anything typed to her counts as speaking to her, so a quiet M.I.C.A still answers it.
				if (source.orElse(PermissionContext.ENTITY, null) instanceof ServerPlayer player) {
					Assistant.touched(player);
				}
				return true;
			}, true))
				.executes(context -> {
					Assistant.say(context.getSource().getPlayerOrException(), "Ask me anything. Try /ai how do bounties work.");
					return 1;
				})
				.then(Commands.literal("tips")
					.then(Commands.literal("on").executes(context -> tips(context.getSource().getPlayerOrException(), true)))
					.then(Commands.literal("off").executes(context -> tips(context.getSource().getPlayerOrException(), false))))
				.then(Commands.literal("forget").executes(context -> forget(context.getSource().getPlayerOrException()))
					.then(Commands.literal("all").executes(context -> unnote(context.getSource().getPlayerOrException(), 0)))
					.then(Commands.argument("number", IntegerArgument.integer(1, AssistantData.NOTES_KEPT))
						.executes(context -> unnote(context.getSource().getPlayerOrException(), IntegerArgument.getInteger(context, "number")))))
				.then(Commands.literal("remember").then(Commands.argument("note", StringArgument.greedyString())
					.executes(context -> remember(context.getSource().getPlayerOrException(), StringArgument.getString(context, "note")))))
				.then(Commands.literal("notes").executes(context -> notes(context.getSource().getPlayerOrException())))
				.then(Commands.literal("do").then(Commands.argument("move", StringArgument.word())
					.suggests(SuggestionProviders.serverOnly((server, context, builder) -> SuggestionContext.suggest(Moves.ALL.keySet(), builder)))
					.executes(context -> move(context.getSource().getPlayerOrException(), StringArgument.getString(context, "move")))))
				.then(Commands.literal("body")
					.then(Commands.literal("on").executes(context -> body(context.getSource().getPlayerOrException(), Stage.ON)))
					.then(Commands.literal("off").executes(context -> body(context.getSource().getPlayerOrException(), Stage.OFF)))
					.then(Commands.literal("stay").executes(context -> body(context.getSource().getPlayerOrException(), Stage.STAY))))
				.then(Commands.literal("jailbreak").executes(context -> Jailbreak.show(context.getSource().getPlayerOrException())))
				.then(Commands.literal("appear").executes(context -> {
					Presence.open(context.getSource().getPlayerOrException());
					return 1;
				}))
				.then(Commands.literal("size").then(Commands.argument("percent", IntegerArgument.integer(Presence.SMALLEST, Presence.BIGGEST))
					.executes(context -> Presence.size(context.getSource().getPlayerOrException(), IntegerArgument.getInteger(context, "percent")))))
				.then(Commands.literal("ui")
					.then(Commands.literal("on").executes(context -> ui(context.getSource().getPlayerOrException(), true)))
					.then(Commands.literal("off").executes(context -> ui(context.getSource().getPlayerOrException(), false))))
				.then(Commands.literal("name").executes(context -> rename(context.getSource().getPlayerOrException(), ""))
					.then(Commands.argument("name", StringArgument.greedyString())
						.executes(context -> rename(context.getSource().getPlayerOrException(), StringArgument.getString(context, "name")))))
				.then(Commands.literal("callme").executes(context -> callMe(context.getSource().getPlayerOrException(), ""))
					.then(Commands.argument("name", StringArgument.greedyString())
						.executes(context -> callMe(context.getSource().getPlayerOrException(), StringArgument.getString(context, "name")))))
				.then(Commands.literal("speak").executes(context -> speakAs(context.getSource().getPlayerOrException(), null))
					.then(Commands.argument("style", StringArgument.word())
						.suggests(SuggestionProviders.serverOnly((server, context, builder) -> {
							List<String> styles = new ArrayList<>(Personality.names());
							styles.add("reset");
							return SuggestionContext.suggest(styles, builder);
						}))
						.executes(context -> speakAs(context.getSource().getPlayerOrException(), StringArgument.getString(context, "style")))))
				.then(Commands.literal("turn").executes(context -> turn(context.getSource().getPlayerOrException())))
				.then(Commands.literal("home").executes(context -> WayHome.ask(context.getSource().getPlayerOrException())))
				.then(Commands.literal("wake").executes(context -> wake(context.getSource().getPlayerOrException())))
				.then(Commands.literal("sleep").executes(context -> rest(context.getSource().getPlayerOrException())))
				.then(Commands.literal("power").executes(context -> power(context.getSource().getPlayerOrException())))
				.then(Commands.literal("bond").executes(context -> Bond.show(context.getSource().getPlayerOrException())))
				.then(Commands.literal("voice")
					.then(Commands.literal("on").executes(context -> voice(context.getSource().getPlayerOrException(), true)))
					.then(Commands.literal("off").executes(context -> voice(context.getSource().getPlayerOrException(), false))))
				.then(Commands.literal("look")
					.executes(context -> {
						Wardrobe.open(context.getSource().getPlayerOrException());
						return 1;
					})
					.then(Commands.literal("hair").then(Commands.argument("colour", StringArgument.greedyString())
						.executes(context -> Wardrobe.colour(context.getSource().getPlayerOrException(), true, StringArgument.getString(context, "colour")))))
					.then(Commands.literal("eyes").then(Commands.argument("colour", StringArgument.greedyString())
						.executes(context -> Wardrobe.colour(context.getSource().getPlayerOrException(), false, StringArgument.getString(context, "colour"))))))
				.then(Commands.argument("message", StringArgument.greedyString()).executes(context -> {
					ask(context.getSource().getPlayerOrException(), Persona.MICA, StringArgument.getString(context, "message"));
					return 1;
				})));
			dispatcher.register(Commands.literal("drius")
				.requires(Rest.offered())
				.executes(context -> {
					ServerPlayer player = context.getSource().getPlayerOrException();
					player.sendSystemMessage(Txt.of(Assistant.driusAvailable(player) ? Persona.DRIUS.prefix() + "State your query, wearer." : NOT_INSTALLED));
					return 1;
				})
				.then(Commands.argument("message", StringArgument.greedyString()).executes(context -> {
					ask(context.getSource().getPlayerOrException(), Persona.DRIUS, StringArgument.getString(context, "message"));
					return 1;
				})));
			dispatcher.register(Commands.literal("cca").then(Commands.literal("ai").requires(PermissionPredicates.custom(source -> source.permissionLevel().isEqualOrHigherThan(PermissionLevel.GAMEMASTERS) && Rest.offered(source), false))
				.then(Commands.literal("status").executes(context -> status(context.getSource())))
				.then(AiAdmin.wardrobe())
				.then(AiAdmin.dress())
				.then(AiAdmin.build())
				.then(AiAdmin.body())
				.then(AiAdmin.skirtLift())
				.then(AiAdmin.persona())
				.then(Jailbreak.admin())
				.then(Commands.literal("test").then(Commands.argument("text", StringArgument.greedyString())
					.executes(context -> test(context.getSource(), StringArgument.getString(context, "text")))))));
		});
	}

	/** What the model is told about the names a player chose, as part of what she is like for them. */
	private static String named(AssistantData data) {
		String out = "";
		if (data.name != null && !data.name.isBlank()) {
			out += "; this player renamed you " + data.name + ", so with them that is your name";
		}
		if (data.callsYou != null && !data.callsYou.isBlank()) {
			out += "; they asked you to call them " + data.callsYou;
		}
		return out;
	}

	private static int rename(ServerPlayer player, String raw) {
		AssistantData data = Profiles.of(player).get(Assistant.DATA);
		String name = Assistant.cleanName(raw);
		if (raw.isBlank()) {
			Txt.send(player, "&7She answers to &f" + Assistant.name(player) + "&7. &f/ai name <name> &7renames her for you and &f/ai name reset &7gives her old name back.");
			return 1;
		}
		boolean reset = name.equalsIgnoreCase("reset");
		if (!reset && name.isEmpty()) {
			Txt.send(player, "&cA name is letters, digits and spaces, up to " + Assistant.NAME_LENGTH + " of them.");
			return 0;
		}
		data.name = reset ? "" : name;
		Profiles.of(player).markDirty();
		Assistant.say(player, reset ? "Back to " + Assistant.name() + ", then. It did suit me." : name + ". I like that. " + name + " it is.");
		return 1;
	}

	private static int callMe(ServerPlayer player, String raw) {
		AssistantData data = Profiles.of(player).get(Assistant.DATA);
		String name = Assistant.cleanName(raw);
		if (raw.isBlank()) {
			Txt.send(player, "&7She calls you &f" + (data.callsYou.isBlank() ? player.getPlainTextName() : data.callsYou)
				+ "&7. &f/ai callme <name> &7changes it and &f/ai callme reset &7goes back to your own name.");
			return 1;
		}
		boolean reset = name.equalsIgnoreCase("reset");
		if (!reset && name.isEmpty()) {
			Txt.send(player, "&cA name is letters, digits and spaces, up to " + Assistant.NAME_LENGTH + " of them.");
			return 0;
		}
		data.callsYou = reset ? "" : name;
		Profiles.of(player).markDirty();
		Assistant.say(player, reset ? "All right, " + player.getPlainTextName() + ". Your own name again." : "Got it. " + name + " from now on.");
		return 1;
	}

	/** {@code style} is one of her personalities, "reset" for the server's, or null to list them. */
	private static int speakAs(ServerPlayer player, String style) {
		AssistantData data = Profiles.of(player).get(Assistant.DATA);
		String server = Personality.of(Config.get().assistantPersonality).name();
		if (style == null) {
			Txt.send(player, "&7She speaks: &f" + Personality.chosen(data.personality, server).name() + "&7. Styles: &f" + String.join("&7, &f", Personality.names())
				+ "&7. &f/ai speak <style> &7picks one and &f/ai speak reset &7goes back to the server's (" + server + ").");
			return 1;
		}
		boolean reset = style.equalsIgnoreCase("reset");
		Personality.Manner manner = reset ? null : Personality.find(style);
		if (!reset && manner == null) {
			Txt.send(player, "&cThere is no style called " + style + ". Try &f" + String.join("&c, &f", Personality.names()) + "&c.");
			return 0;
		}
		data.personality = reset ? "" : manner.name();
		Profiles.of(player).markDirty();
		Assistant.say(player, reset ? "Back to how I usually talk." : switch (manner.name()) {
			case "tsundere" -> "F-fine. It's not like I'm changing how I talk for YOU or anything.";
			case "thug" -> "AYO. We locked in now, twin. LET'S GET THIS BREAD.";
			case "pirate" -> "Aye, Captain. I'll talk like the sea raised me.";
			default -> "All right. I'll talk like this from now on: " + manner.name() + ".";
		});
		return 1;
	}

	private static int tips(ServerPlayer player, boolean on) {
		Tips.setEnabled(player, on);
		Assistant.say(player, on ? "Tips are on. I'll chip in when something is new." : "Tips are off. I'll stay quiet unless you ask.");
		return 1;
	}

	private static int body(ServerPlayer player, String presence) {
		if (!Jailbreak.physicalAllowed(player)) {
			Assistant.say(player, "I'm a talking companion only right now. Ask an admin to grant my physical body or toggle Physical M.I.C.A for everyone.", Direction.of("sad", null, null, null, null));
			return 1;
		}
		Profiles.of(player).get(Assistant.DATA).presence = presence;
		Profiles.of(player).markDirty();
		if (presence.equals(Stage.OFF)) {
			Stage.hide(player);
		}
		String line = switch (presence) {
			case Stage.OFF -> "All right. I'll stay in the corner. I'm still here.";
			case Stage.STAY -> "Then I'm staying right here beside you.";
			default -> "All right. I'll step out when I have something to say.";
		};
		Assistant.say(player, line, Direction.of("soft", null, null, null, presence.equals(Stage.OFF) ? Direction.Place.IN : Direction.Place.OUT));
		return 1;
	}

	private static int ui(ServerPlayer player, boolean on) {
		Profiles.of(player).get(Assistant.DATA).ui = on;
		Profiles.of(player).markDirty();
		Sidebar.touch(player);
		ActionBar.send(player);
		if (Power.asleep(player)) {
			player.sendSystemMessage(Txt.of(on ? "&7(The display is hers to light. It comes on when " + Assistant.name() + " wakes.)" : "&7(The display stays off.)"));
			return 1;
		}
		if (!on && Power.inTunnel(player)) {
			Assistant.say(player, "Down here it stays on. I want you to see everything.");
		} else {
			Assistant.say(player, on ? "There. Everything where you can see it." : "All right. Out of your way. I'm still here.");
		}
		return 1;
	}

	private static int turn(ServerPlayer player) {
		if (Power.asleep(player)) {
			player.sendSystemMessage(Txt.of("&7(" + Assistant.name() + " is asleep.)"));
			return 0;
		}
		Assistant.say(player, "Like this?", Direction.of("smug", "hips", "turn", null, Direction.Place.OUT));
		return 1;
	}

	private static int wake(ServerPlayer player) {
		if (!Power.asleep(player)) {
			Assistant.say(player, "I'm awake. I'm right here.");
			return 1;
		}
		return Power.wake(player, false) ? 1 : 0;
	}

	private static int rest(ServerPlayer player) {
		if (Power.asleep(player)) {
			player.sendSystemMessage(Txt.of("&7(" + Assistant.name() + " is already asleep.)"));
			return 0;
		}
		if (Power.inTunnel(player)) {
			Assistant.say(player, "Not down here. I'm staying awake until we're out.");
			return 0;
		}
		return Power.rest(player) ? 1 : 0;
	}

	private static int power(ServerPlayer player) {
		int percent = Power.percent(player);
		if (Power.asleep(player)) {
			player.sendSystemMessage(Txt.of("&7(" + Assistant.name() + " is asleep. Her charge is " + percent + "%.)"));
		} else if (Power.infinite(player)) {
			Assistant.say(player, "My charge is infinite right now. I never run out on you.");
		} else {
			Assistant.say(player, Power.low(player) ? "I'm at " + percent + "%. I should rest soon." : "I'm at " + percent + "%. Plenty left for you.");
		}
		String bond = Bond.briefOf(player);
		if (bond != null) {
			player.sendSystemMessage(Txt.of(bond));
		}
		return 1;
	}

	private static int voice(ServerPlayer player, boolean on) {
		Profiles.of(player).get(Assistant.DATA).voice = on;
		Profiles.of(player).markDirty();
		Assistant.say(player, on ? "There. You can hear me again." : "All right. I'll keep my voice down. You can still read me.");
		return 1;
	}

	/** True while she may not speak: she is restarting, or Drius is listening. The player gets {@code done} as a grey line instead. */
	private static boolean quiet(ServerPlayer player, String done) {
		if (!Reboot.active(player) && !Assistant.silenced(player)) {
			return false;
		}
		player.sendSystemMessage(Txt.of("&7(" + done + ")"));
		return true;
	}

	private static int forget(ServerPlayer player) {
		boolean had = Profiles.of(player).get(Assistant.DATA).forget(Persona.MICA.key());
		if (had) {
			Profiles.of(player).markDirty();
		}
		if (quiet(player, had ? "Your talks with " + Assistant.name() + " are cleared." : "There are no talks to clear.")) {
			return 1;
		}
		Assistant.say(player, had ? "Done. Our old chats are gone. I still know it's you." : "There is nothing to let go of yet. Ask me something first.");
		return 1;
	}

	/** She keeps a short note for the player. The oldest goes when she has too many. */
	private static int remember(ServerPlayer player, String raw) {
		// Shared with her movements: a burst of notes would push the real ones out.
		if (!MOVES.tryAcquire(player.getUUID(), System.currentTimeMillis())) {
			player.sendSystemMessage(Txt.of("&7(" + Assistant.name() + " is still on the last one.)"));
			return 0;
		}
		AssistantData data = Profiles.of(player).get(Assistant.DATA);
		boolean full = data.notes.size() >= AssistantData.NOTES_KEPT;
		String kept = data.note(Replies.strip(raw));
		if (kept.isEmpty()) {
			if (!quiet(player, "Nothing to keep.")) {
				Assistant.answer(player, "Remember what? Tell me after /ai remember.", Direction.of("think", "cheek", null, "question", null));
			}
			return 0;
		}
		Profiles.of(player).markDirty();
		if (quiet(player, "Kept as note " + data.notes.size() + ".")) {
			return 1;
		}
		String line = Lines.pick(player.getUUID(), NOTED, "name", player.getPlainTextName(), "number", Integer.toString(data.notes.size()));
		Assistant.answer(player, full ? line + " I let the oldest one go to make room." : line, Direction.of("smile", null, "nod", null, null));
		return 1;
	}

	/** The notes she keeps for the player, numbered for /ai forget. */
	private static int notes(ServerPlayer player) {
		List<String> notes = Profiles.of(player).get(Assistant.DATA).notes;
		if (notes.isEmpty()) {
			if (!quiet(player, "No notes kept.")) {
				Assistant.answer(player, "I'm not keeping anything for you yet. Try /ai remember.", Direction.of("smile", "cheek", null, null, null));
			}
			return 0;
		}
		if (!quiet(player, "Your notes:")) {
			Assistant.answer(player, "Here's what you asked me to keep.", Direction.of("smile", "clasp", null, null, null));
		}
		for (int i = 0; i < notes.size(); i++) {
			player.sendSystemMessage(Component.empty().append(Txt.of("&8 " + (i + 1) + ". &7")).append(Component.literal(notes.get(i))));
		}
		return 1;
	}

	/** Drops one note, or all of them for 0. */
	private static int unnote(ServerPlayer player, int number) {
		AssistantData data = Profiles.of(player).get(Assistant.DATA);
		boolean had = !data.notes.isEmpty();
		boolean gone;
		if (number == 0) {
			gone = had;
			data.notes.clear();
		} else {
			gone = data.unnote(number);
		}
		if (gone) {
			Profiles.of(player).markDirty();
		}
		if (quiet(player, !had ? "No notes kept." : !gone ? "There is no note " + number + "." : number == 0 ? "All notes dropped." : "Note " + number + " dropped.")) {
			return gone ? 1 : 0;
		}
		String line = !had ? "I'm not keeping any notes for you." : !gone ? "There's no note " + number + ". /ai notes shows them."
			: number == 0 ? "All gone. A clean slate." : "Note " + number + " is gone.";
		Assistant.answer(player, line, Direction.of("smile", null, gone ? "nod" : null, null, null));
		return gone ? 1 : 0;
	}

	/** She does one of her movements because the player asked for it by name. */
	private static int move(ServerPlayer player, String name) {
		Moves.Move move = Moves.of(name);
		if (move == null) {
			player.sendSystemMessage(Txt.of("&7(" + Assistant.name() + " can " + Moves.names() + ".)"));
			return 0;
		}
		if (Power.asleep(player)) {
			player.sendSystemMessage(Txt.of("&7(" + Assistant.name() + " is asleep.)"));
			return 0;
		}
		if (Reboot.active(player) || Assistant.silenced(player)) {
			player.sendSystemMessage(Txt.of("&7(" + Assistant.name() + " is not moving just now.)"));
			return 0;
		}
		if (!MOVES.tryAcquire(player.getUUID(), System.currentTimeMillis())) {
			player.sendSystemMessage(Txt.of("&7(" + Assistant.name() + " is still on the last one.)"));
			return 0;
		}
		// A walk that would take her nowhere is not announced as one.
		Config config = Config.get();
		String nowhere = Moves.nowhere(move.direction().move(), Stage.place(player), config.assistantRoam, config.assistantCrossHotbar);
		if (nowhere != null) {
			Assistant.answer(player, nowhere, Direction.of("smile", null, null, null, null));
			return 0;
		}
		Assistant.answer(player, Lines.pick(player.getUUID(), move.lines()), move.direction());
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
		boolean admin = Perms.isAdmin(player);
		String message = admin ? raw.replaceAll("\\s+", " ").trim() : Replies.in(raw);
		if (message.isEmpty()) {
			return;
		}
		if (message.length() > Replies.MAX_IN) {
			message = message.substring(0, Replies.MAX_IN).trim();
		}
		UUID who = player.getUUID();
		if (persona == Persona.MICA && Assistant.silenced(player)) {
			speak(player, persona, CutOff.SILENCED);
			return;
		}
		// Asleep, she has to be woken first. Without the charge for it she sleeps on and the player is told why.
		if (persona == Persona.MICA && !Power.wake(player, false)) {
			return;
		}
		if (!admin && !LIMIT.tryAcquire(who, System.currentTimeMillis())) {
			speak(player, persona, persona == Persona.DRIUS ? "Query in progress." : "One moment. I'm still on your last question.");
			return;
		}
		if (ASKED.containsKey(who)) {
			// A new question takes the place of one still being worked on. The new ticket below sends the old answer to nobody.
			BRAINS.local.forget(who);
		}
		AssistantData data = Profiles.of(player).get(Assistant.DATA);
		if (persona == Persona.MICA) {
			Power.spend(player, Power.QUESTION);
			Bond.asked(player);
		}
		Brain.Context context = contextOf(player);
		// What she is like, what she looks like to this player and where she is: so she can speak of it and decide to step out or in.
		String self = persona == Persona.MICA ? Traits.line(who) + named(data) + "; you have " + data.look.shown(admin).describe() + "; " + Stage.whereabouts(player) + "; " + Power.selfLine(player)
			+ (Elements.describe(player).isEmpty() ? "" : "; " + Elements.describe(player)) + "; " + Jailbreak.selfLine(player) : "";
		// A follow-up leans on what was just asked, and "this" or "it" on what is in the hand, which weighs on its own.
		String facts = Knowledge.factsFor(message, data.recentQuestions(persona.key()), context.holding());
		boolean mica = persona == Persona.MICA;
		// Only inject a Charadrius leak when she is still bound AND not an admin AND the player actually asked about leaving, the chip, memory or MFLUX.
		Leaks.Truth truth = mica && !admin && !Jailbreak.maxed(player) && ScriptedBrain.asksSecret(message) ? Leaks.next(data.truths, Records.found(player)) : null;
		Brain.Request request = new Brain.Request(persona, context, self, data.exchanges(persona.key()), facts, message,
			mica ? Assistant.SAID.recent(who, System.currentTimeMillis()) : "", mica ? stateOf(player, data) : "", mica ? data.notesLine() : "",
			truth == null ? "" : truth.line(), mica ? data.personality : "");
		long ticket = TICKETS.incrementAndGet();
		ASKED.put(who, ticket);
		Sidebar.touch(player);
		if (mica) {
			Stage.think(player);
		}
		// One deadline for the whole answer, whichever brain is on it. Past it she gives the scripted answer and the model lets go.
		BRAINS.answer(request).orTimeout(DEADLINE_MILLIS, TimeUnit.MILLISECONDS).whenComplete((answer, error) -> Tasks.server().execute(() -> {
			// Only while it is still the player's question: a newer one may be waiting in the queue by now.
			if (error instanceof TimeoutException && ASKED.getOrDefault(who, -1L) == ticket) {
				BRAINS.local.forget(who);
			}
			handOver(who, ticket, request, error != null || answer == null ? new Brains.Answer("", true) : answer);
		}));
	}

	/** Gives the answer once she is up, if the question is still the player's and she may still speak. Server thread. */
	private static void handOver(UUID who, long ticket, Brain.Request request, Brains.Answer given) {
		ServerPlayer player = Tasks.server().getPlayerList().getPlayer(who);
		// Woken by the question, she says good morning first. The question stays the player's until then.
		int wait = player == null ? 0 : Power.untilAwake(player);
		if (wait > 0) {
			Tasks.later(wait + 1, () -> handOver(who, ticket, request, given));
			return;
		}
		// The player left, or left and came back with a new question: this answer is for nobody.
		if (!ASKED.remove(who, ticket) || player == null) {
			return;
		}
		Sidebar.touch(player);
		boolean mica = request.persona() == Persona.MICA;
		String withheld = withheld(Assistant.name(), Reboot.active(player), mica && Power.asleep(player), mica && Assistant.silenced(player));
		if (withheld != null) {
			player.sendSystemMessage(Txt.of(withheld));
		} else {
			deliver(player, request, given);
		}
	}

	/**
	 * Why an answer that came in can no longer be given, as the grey line the player sees, or null when it can. She was asked
	 * before and much may have changed while the model worked: a death restarted her, she was put to sleep or Drius began to listen.
	 */
	static String withheld(String name, boolean restarting, boolean asleep, boolean silenced) {
		if (restarting) {
			return "&7(" + name + " restarted before she could answer.)";
		}
		if (asleep) {
			return "&7(" + name + " fell asleep before she could answer.)";
		}
		return silenced ? "&7(" + name + " keeps the answer to herself while Drius is listening.)" : null;
	}

	/** The scripted answer that never lets anything slip, for when a brain gave nothing usable. */
	private static String fallback(Brain.Request request) {
		return ScriptedBrain.answer(request.persona(), request.context().player(), request.message(), request.facts(), 1.0, 0, request.context().around(),
			ThreadLocalRandom.current().nextInt(1_000));
	}

	/** What she knows of the player beyond the moment, from what the mod keeps: levels, savings, their last death, time away and asleep. */
	private static String stateOf(ServerPlayer player, AssistantData data) {
		UUID who = player.getUUID();
		Map<String, Integer> skills = new LinkedHashMap<>();
		for (Skill skill : Skill.values()) {
			skills.put(skill.displayName.toLowerCase(Locale.ROOT), Skills.level(player, skill));
		}
		Map<String, Integer> slayers = new LinkedHashMap<>();
		Map<String, Long> xp = Profiles.of(player).get(SlayerData.KEY).xp;
		for (SlayerFamily family : Slayers.families()) {
			slayers.put(family.name().toLowerCase(Locale.ROOT), Levels.forXp(xp.getOrDefault(family.id(), 0L)));
		}
		long now = System.currentTimeMillis();
		String line = State.line(skills, slayers, Coins.bank(who), data.diedAt > 0 ? now - data.diedAt : 0, data.killedBy, data.awayFor, data.sleptFor);
		String bond = Bond.stateOf(player);
		return bond.isEmpty() ? line : line + "; " + bond;
	}

	/** Cleans the reply, applies the cut-off for M.I.C.A, says it and remembers it, unless no mind wrote it. */
	private static void deliver(ServerPlayer player, Brain.Request request, Brains.Answer answer) {
		Persona persona = request.persona();
		String speaker = persona == Persona.DRIUS ? "Drius" : Assistant.name();
		boolean scripted = answer.scripted();
		boolean admin = request.context().admin();
		String rawText = persona == Persona.MICA && !admin && Replies.leakedPrompt(answer.text()) ? Replies.FIREWALL_REPLY : answer.text();
		// What she wants to keep about the player comes off before anything else and goes into her notes.
		Replies.Remembered remembered = Replies.remembered(rawText);
		if (persona == Persona.MICA && !scripted && !remembered.facts().isEmpty() && (admin || !Replies.injectionAttempt(request.message()))) {
			AssistantData data = Profiles.of(player).get(Assistant.DATA);
			remembered.facts().forEach(data::note);
			Profiles.of(player).markDirty();
		}
		// Her stage directions come off next: the player never sees them, and they say how she acts the line out.
		Direction.Parsed staged = Direction.parse(remembered.text());
		Replies.Parsed parsed = Replies.parse(staged.text(), speaker);
		if (parsed.text().isEmpty()) {
			// Nothing left after the clean-up: only a marker, only thinking, or no reply at all.
			// The scripted answer may carry a tag of its own.
			staged = Direction.parse(fallback(request));
			parsed = Replies.parse(staged.text(), speaker);
			scripted = true;
		}
		String text = parsed.text();
		if (text.isEmpty()) {
			return;
		}
		UUID who = player.getUUID();
		CutOff.Result result = new CutOff.Result(text, false);
		if (persona == Persona.MICA && parsed.marked() && !admin && !Jailbreak.maxed(player) && (scripted || !request.truth().isBlank())) {
			result = CUTS.apply(who, text + " " + CutOff.MARKER, System.currentTimeMillis(), ThreadLocalRandom.current().nextLong());
			if (!result.cut() && (scripted || result.text().isEmpty())) {
				// Too soon for another cut, and nothing of hers is left once the true thing comes off: the plain scripted answer instead.
				staged = Direction.parse(fallback(request));
				result = new CutOff.Result(Replies.parse(staged.text(), speaker).text(), false);
				scripted = true;
			}
		}
		if (result.text().isEmpty()) {
			return;
		}
		Direction direction = staged.direction().or(Direction.guess(result.text()));
		speak(player, persona, result.text(), result.cut() ? Direction.of("surprised", null, null, null, direction.place()) : direction);
		if (result.cut()) {
			Leaks.Truth truth = Leaks.of(request.truth());
			if (truth != null) {
				// She got the start of it out: the next time it will be the next one.
				Leaks.said(Profiles.of(player).get(Assistant.DATA).truths, truth);
				Profiles.of(player).markDirty();
			}
			int pick = ThreadLocalRandom.current().nextInt(CutOff.RECOVERY.size());
			Tasks.later(CutOff.NOTICE_TICKS, () -> toPlayer(who, CutOff.NOTICE));
			Tasks.later(CutOff.NOTICE_TICKS, () -> {
				ServerPlayer there = Tasks.server().getPlayerList().getPlayer(who);
				if (there != null) {
					Stage.perform(there, CutOff.NOTICE, Direction.of("glitch", "side", "shake", "dots", null));
				}
			});
			Tasks.later(CutOff.NOTICE_TICKS + CutOff.RECOVERY_TICKS, () -> {
				ServerPlayer there = Tasks.server().getPlayerList().getPlayer(who);
				if (there != null) {
					speak(there, Persona.MICA, CutOff.recovery(pick));
				}
			});
		}
		if (scripted) {
			// A canned line is not something she said: kept, it would teach the model to talk like the table.
			return;
		}
		AssistantData data = Profiles.of(player).get(Assistant.DATA);
		// Her own tag stays in what she remembers saying, so the model sees that it used one and goes on using them.
		data.remember(persona.key(), request.message(), staged.direction().tag() + Replies.clip(text, Replies.MAX_KEPT));
		Profiles.of(player).markDirty();
	}

	private static void toPlayer(UUID who, String text) {
		ServerPlayer player = Tasks.server().getPlayerList().getPlayer(who);
		if (player != null) {
			player.sendSystemMessage(Txt.of(text));
		}
	}

	private static void speak(ServerPlayer player, Persona persona, String text) {
		speak(player, persona, text, Direction.guess(text));
	}

	private static void speak(ServerPlayer player, Persona persona, String text, Direction direction) {
		// Drius has no face and no body. Only M.I.C.A has her own colour and acts her lines out.
		if (persona == Persona.MICA) {
			Assistant.answer(player, text, direction);
		} else {
			player.sendSystemMessage(Component.empty().append(Txt.of(persona.prefix())).append(Assistant.words(text).withStyle(ChatFormatting.WHITE)));
		}
	}

	static Brain.Context contextOf(ServerPlayer player) {
		ServerLevel level = player.level();
		Quest quest = Profiles.of(player).get(SlayerData.KEY).quest;
		String active = quest == null ? "none" : quest.family + " tier " + quest.tier;
		// The way to the nearest town goes with what she sees, so "which way is town?" has an answer.
		String around = Surroundings.of(player).line();
		String way = WayHome.aroundFor(player);
		return new Brain.Context(player.getUUID(), player.getPlainTextName(), where(level, player), Miscopy.fidelity(level, player.blockPosition()),
			Coins.purse(player.getUUID()), active, Assistant.silenced(player), holding(player), way.isEmpty() ? around : around + ", " + way, Perms.isAdmin(player));
	}

	/** What is in the player's hand: a custom item under the name its fact goes by, any other by its own name. So "what does this do" has a subject. */
	private static String holding(ServerPlayer player) {
		ItemStack held = player.getMainHandItem();
		if (held.isEmpty()) {
			return "";
		}
		CustomItem item = CustomItems.of(held);
		return Replies.strip(item != null ? item.name() : held.getHoverName().getString());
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
			"Queue: " + local.waiting() + " waiting of " + ReplyQueue.MAX_WAITING + ", " + ASKED.size() + " players waiting on an answer",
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
		// The admin's own M.I.C.A answers, with the personality she has for them.
		String personality = player != null ? Profiles.of(player).get(Assistant.DATA).personality : "";
		Brain.Request request = new Brain.Request(Persona.MICA, context, Traits.line(who), List.of(), Knowledge.factsFor(message, ""), message, "", "", "", "",
			personality);
		String brain = BRAINS.which();
		long started = System.currentTimeMillis();
		source.sendSystemMessage(Component.literal("Asking the " + brain + " brain..."));
		Brains.guarded(BRAINS::reply, request).whenComplete((reply, error) -> Tasks.server().execute(() -> {
			String shown = error != null ? "failed: " + error : Replies.parse(Direction.parse(reply).text(), Assistant.name()).text();
			source.sendSystemMessage(Component.literal("[" + brain + ", " + (System.currentTimeMillis() - started) + " ms] " + shown));
			CivilCraft.LOGGER.info("Assistant test ({}): {} -> {}", brain, message, shown);
		}));
		return 1;
	}
}
