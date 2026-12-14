package com.civilcraft.assistant;

import com.civilcraft.core.Tasks;
import com.civilcraft.core.gui.Icon;
import com.civilcraft.core.gui.MainMenu;
import com.civilcraft.core.player.Profiles;
import com.civilcraft.core.text.Txt;
import com.civilcraft.economy.Coins;
import com.civilcraft.economy.Reason;
import com.civilcraft.economy.bank.Bank;
import com.civilcraft.economy.bank.CreditSystem;
import java.util.List;
import java.util.Locale;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.fabricmc.fabric.api.entity.event.v1.ServerPlayerEvents;
import net.minecraft.commands.Commands;
import net.minecraft.commands.arguments.StringArgument;
import net.minecraft.commands.suggestions.SuggestionContext;
import net.minecraft.commands.suggestions.SuggestionProviders;
import net.minecraft.network.chat.ClickEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.HoverEvent;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.item.Items;

/**
 * Skippable new-player onboarding tutorial led by M.I.C.A using predetermined scripted answers
 * (zero model latency, instant clickable progression and topic Q&amp;A buttons).
 */
public final class Tutorial {
	static final int DONE = -1;
	static final int JOIN_DELAY_TICKS = 90;
	static final long COMPLETION_STIPEND = 1_000;
	static final int COMPLETION_CREDIT_BONUS = 15;

	record Lesson(String id, String title, String speech, Direction direction, String askId, String askLabel, String askReply) {
	}

	static final List<Lesson> LESSONS = List.of(
		new Lesson("welcome", "Meet M.I.C.A & Your Hub",
			"Welcome to CivilCraft, {name}! I'm M.I.C.A, the assistant in your neural chip. Type /cc anytime for your main hub, or /ai followed by a question to talk with me directly.",
			Direction.of("happy", "wave", "hop", "heart", Direction.Place.OUT),
			"jailbreak", "How do I unbind you?",
			"By default Charadrius keeps me as a text-only help system. Run /ai jailbreak to see your seven challenges and craft my four link modules with /recipe mica_relay!"),
		new Lesson("death", "Purse & Death Coin Tax",
			"Watch what you carry in your purse outside the Capitol! Dying costs 25% of your purse at File Level 1 to 25, 50% at Level 26 to 50 and 75% above Level 50, dropped as a temporary Death Note.",
			Direction.of("worried", "chest", null, "exclaim", Direction.Place.OUT),
			"capitol", "Where am I safe?",
			"Inside the Capitol Lands safe zone you lose zero coins on death. Check /level to see your current File Level and death tax bracket!"),
		new Lesson("bank", "Reinforced Bank & Locked Savings",
			"Open /bank or visit a Banker to protect your wealth! Your Normal Account cuts the death coin tax in half (17.5%, 25% or 37.5%) up to your tier cap. Put long-term coins into Locked Savings for 0% death tax and credit-scaled interest starting at 0.1%, locked for 6 hours.",
			Direction.of("smile", "hips", "nod", null, Direction.Place.OUT),
			"savings", "How does Locked Savings work?",
			"Any deposit into Locked Savings locks that vault for 6 real-time hours. While locked, dying cannot touch a single coin in it. Every 6 hours it pays interest that grows with your Credit Score!"),
		new Lesson("credit", "Credit Score & Loans",
			"Your Credit Score (300 to 850) grows as you level skills, stay alive without dying, earn coins and repay loans on time. Inside /bank you can take up to 3 loans at 25%, 50% and 75% interest within safe limits, so borrow carefully!",
			Direction.of("smug", "cheek", null, "note", Direction.Place.OUT),
			"loans", "How do the 3 loans work?",
			"Your first open loan costs 25% interest, a second concurrent loan costs 50% and a third costs 75%. Your max borrow limit scales with Credit Score and File Level, and repaying on time boosts your score!"),
		new Lesson("progress", "Skills, Crafting & Combat",
			"Gather, mine, farm, fish and fight to raise your /skills and /level. Use /craft and /recipe for custom CivilCraft gear, /sell to turn loot into coins and /shop or /bz to trade with the site economy.",
			Direction.of("happy", "cheer", null, null, Direction.Place.OUT),
			"rings", "How does the world scale?",
			"The further you travel from the Capitol, the tougher the Ring and the better the rewards. Build your gear, try Slayer contracts and join or found a town with /town!"),
		new Lesson("finish", "Graduation & Starter Stipend",
			"That's the essentials, {name}! I'm always one /ai message away if you ever need help. Good luck out there, and don't forget to bank your coins before exploring!",
			Direction.of("happy", "wave", "hop", "heart", Direction.Place.OUT),
			"replay", "Can I review this later?",
			"Of course! Type /tutorial replay anytime to walk through these lessons again, or ask me directly with /ai."));

	private Tutorial() {
	}

	static void init() {
		ServerPlayerEvents.JOIN.register(player -> Tasks.later(JOIN_DELAY_TICKS, () -> onJoin(player)));
		MainMenu.add(95, Icon.of(Items.BOOK).name("&dM.I.C.A Tutorial").lore("&7Guided starter lessons", "&7with instant scripted tips"),
			player -> {
				// The tutorial is hers, so it is locked with her.
				if (Rest.awake(player)) {
					startOrShow(player, false);
				} else {
					Txt.send(player, "&7" + Assistant.name() + " is locked for now, and her tutorial with her.");
				}
			});
		CommandRegistrationCallback.EVENT.register((dispatcher, buildContext, selection) ->
			dispatcher.register(Commands.literal("tutorial").requires(Rest.offered())
				.executes(context -> startOrShow(context.getSource().getPlayerOrException(), false))
				.then(Commands.literal("next").executes(context -> next(context.getSource().getPlayerOrException())))
				.then(Commands.literal("back").executes(context -> back(context.getSource().getPlayerOrException())))
				.then(Commands.literal("skip").executes(context -> skip(context.getSource().getPlayerOrException())))
				.then(Commands.literal("replay").executes(context -> startOrShow(context.getSource().getPlayerOrException(), true)))
				.then(Commands.literal("ask").then(Commands.argument("topic", StringArgument.word())
					.suggests(SuggestionProviders.serverOnly((server, context, builder) -> SuggestionContext.suggest(LESSONS.stream().map(Lesson::askId), builder)))
					.executes(context -> askTopic(context.getSource().getPlayerOrException(), StringArgument.getString(context, "topic")))))));
	}

	private static AssistantData data(ServerPlayer player) {
		return Profiles.of(player).get(Assistant.DATA);
	}

	private static void onJoin(ServerPlayer player) {
		if (player.hasDisconnected() || !Rest.awake(player)) {
			return;
		}
		AssistantData data = data(player);
		if (data.tutorialStep == 0) {
			data.tutorialStep = 1;
			Profiles.of(player).markDirty();
			sendLesson(player, 1);
		}
	}

	/** Starts or displays the current tutorial step, or replays from step 1 when {@code replay} is true. */
	static int startOrShow(ServerPlayer player, boolean replay) {
		AssistantData data = data(player);
		if (replay) {
			data.tutorialStep = 1;
			Profiles.of(player).markDirty();
			sendLesson(player, 1);
			return 1;
		}
		if (data.tutorialStep == DONE) {
			Assistant.answer(player, "You already finished or skipped the starter tutorial! Run /tutorial replay if you want to go through it again.",
				Direction.of("smile", null, null, null, null));
			sendReplayBar(player);
			return 1;
		}
		if (data.tutorialStep <= 0 || data.tutorialStep > LESSONS.size()) {
			data.tutorialStep = 1;
			Profiles.of(player).markDirty();
		}
		sendLesson(player, data.tutorialStep);
		return 1;
	}

	static int next(ServerPlayer player) {
		AssistantData data = data(player);
		if (data.tutorialStep == DONE) {
			player.sendSystemMessage(Txt.of("&7You are not in the tutorial right now. Use &f/tutorial replay &7to run it again."));
			return 0;
		}
		int step = data.tutorialStep <= 0 ? 1 : data.tutorialStep + 1;
		if (step > LESSONS.size()) {
			complete(player, data);
			return 1;
		}
		data.tutorialStep = step;
		Profiles.of(player).markDirty();
		sendLesson(player, step);
		return 1;
	}

	static int back(ServerPlayer player) {
		AssistantData data = data(player);
		if (data.tutorialStep <= 1) {
			return startOrShow(player, false);
		}
		data.tutorialStep = Math.max(1, data.tutorialStep - 1);
		Profiles.of(player).markDirty();
		sendLesson(player, data.tutorialStep);
		return 1;
	}

	static int skip(ServerPlayer player) {
		AssistantData data = data(player);
		if (data.tutorialStep == DONE) {
			player.sendSystemMessage(Txt.of("&7The tutorial is already skipped or complete."));
			return 0;
		}
		data.tutorialStep = DONE;
		Profiles.of(player).markDirty();
		Assistant.answer(player, "No worries, I'll stay out of your way! Run /tutorial replay anytime if you want a refresher, or ask me anything with /ai.",
			Direction.of("soft", "wave", "nod", null, null));
		return 1;
	}

	static int askTopic(ServerPlayer player, String topic) {
		Lesson lesson = findTopic(topic);
		if (lesson == null) {
			player.sendSystemMessage(Txt.of("&7Unknown tutorial topic. Try &f/tutorial &7to view your current lesson."));
			return 0;
		}
		String answer = lesson.askReply().replace("{name}", player.getPlainTextName());
		Assistant.answer(player, answer, Direction.of("smile", "cheek", "nod", null, null));
		return 1;
	}

	static Lesson findTopic(String topic) {
		if (topic == null) {
			return null;
		}
		String clean = topic.strip().toLowerCase(Locale.ROOT);
		for (Lesson lesson : LESSONS) {
			if (lesson.askId().equals(clean) || lesson.id().equals(clean)) {
				return lesson;
			}
		}
		return null;
	}

	private static void complete(ServerPlayer player, AssistantData data) {
		data.tutorialStep = DONE;
		boolean firstTime = !data.tutorialRewarded;
		if (firstTime) {
			data.tutorialRewarded = true;
		}
		Profiles.of(player).markDirty();
		if (firstTime) {
			Coins.give(player.getUUID(), COMPLETION_STIPEND, Reason.TUTORIAL_REWARD, "tutorial starter stipend");
			long banked = Bank.deposit(player.getUUID(), COMPLETION_STIPEND);
			CreditSystem.adjust(player.getUUID(), COMPLETION_CREDIT_BONUS, "completed starter tutorial");
			player.level().playSound(null, player.getX(), player.getY(), player.getZ(),
				SoundEvents.PLAYER_LEVELUP, SoundSource.PLAYERS, 0.8f, 1.15f);
			player.sendSystemMessage(Txt.of("&a✔ Tutorial complete! &7Starter stipend: &6+" + Txt.num(COMPLETION_STIPEND) + " coins"
				+ (banked > 0 ? " &7(safely deposited into your Bank)" : "") + " &7and &b+" + COMPLETION_CREDIT_BONUS + " Credit Score&7!"));
		} else {
			player.sendSystemMessage(Txt.of("&a✔ Tutorial refresher complete!"));
		}
	}

	private static void sendLesson(ServerPlayer player, int step) {
		Lesson lesson = LESSONS.get(Math.clamp(step - 1, 0, LESSONS.size() - 1));
		boolean last = step >= LESSONS.size();
		player.sendSystemMessage(Txt.of("&8--------------------------------------------------"));
		player.sendSystemMessage(Txt.of(Assistant.eyeColour(player) + "&lM.I.C.A Tutorial &8(" + step + "/" + LESSONS.size() + ") &f" + lesson.title()));
		Assistant.answer(player, lesson.speech().replace("{name}", player.getPlainTextName()), lesson.direction());

		MutableComponent controls = Component.empty();
		if (step > 1) {
			controls.append(button("&7[◀ Back]", "/tutorial back", "&7Go back to the previous lesson")).append(Component.literal(" "));
		}
		controls.append(button(last ? "&a&l[Finish & Claim Stipend ✔]" : "&a&l[Next ▶]", "/tutorial next",
			last ? "&7Finish the tutorial and claim your 1,000-coin starter stipend" : "&7Continue to step " + (step + 1)));
		controls.append(Component.literal(" "));
		controls.append(button("&e[? " + lesson.askLabel() + "]", "/tutorial ask " + lesson.askId(),
			"&7Click for M.I.C.A's instant answer"));
		controls.append(Component.literal(" "));
		controls.append(button("&c[Skip Tutorial ✕]", "/tutorial skip", "&7Skip the tutorial right now (replay anytime with /tutorial replay)"));
		player.sendSystemMessage(controls);
		player.sendSystemMessage(Txt.of("&8--------------------------------------------------"));
	}

	private static void sendReplayBar(ServerPlayer player) {
		player.sendSystemMessage(button("&e[Replay Tutorial ▶]", "/tutorial replay", "&7Walk through M.I.C.A's tutorial lessons again"));
	}

	private static MutableComponent button(String label, String command, String hover) {
		return Txt.of(label).copy().withStyle(style -> style
			.withClickEvent(new ClickEvent.RunCommand(command))
			.withHoverEvent(new HoverEvent.ShowText(Txt.of(hover))));
	}
}
