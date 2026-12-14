package com.civilcraft.politics.crisis;

import com.civilcraft.core.Perms;
import com.civilcraft.core.Tasks;
import com.civilcraft.core.data.JsonStore;
import com.civilcraft.core.gui.Icon;
import com.civilcraft.core.hud.Sidebar;
import com.civilcraft.core.text.Txt;
import com.civilcraft.economy.MarketMakerService;
import com.civilcraft.economy.Reason;
import com.civilcraft.economy.Treasury;
import com.civilcraft.economy.stocks.Stocks;
import com.civilcraft.politics.ActLog;
import com.civilcraft.politics.Government;
import com.civilcraft.politics.crisis.CrisisType.Response;
import com.civilcraft.records.Records;
import com.civilcraft.settlement.Settlement;
import com.civilcraft.settlement.Settlements;
import com.civilcraft.settlement.caravan.Caravans;
import com.civilcraft.settlement.siege.Sieges;
import com.civilcraft.world.rift.Rifts;
import com.civilcraft.world.season.Seasons;
import com.civilcraft.world.station.NoticeBoard;
import java.util.UUID;
import java.util.concurrent.ThreadLocalRandom;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.fabricmc.fabric.api.entity.event.v1.ServerPlayerEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.arguments.IntegerArgument;
import net.minecraft.commands.arguments.StringArgument;
import net.minecraft.commands.suggestions.SuggestionProviders;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.Items;
import org.jspecify.annotations.Nullable;

/**
 * The government crises: starts them from the daily rolls and the world's events, tells everyone, takes the Chair's
 * answer and hands the effects to {@link WorldEffects}. The rules themselves are in {@link CrisisEngine}.
 */
public final class Crises {
	private static final JsonStore<CrisisState> STORE = JsonStore.open("crisis.json", CrisisState.class, CrisisState::new);
	private static final int EVENT_CHECK_SECONDS = 60;

	private static @Nullable CrisisEngine engine;
	private static @Nullable Effects current;
	private static int seconds;

	private Crises() {
	}

	public static void init() {
		Bandits.register();
		CropEffects.init();
		WorldEffects.init();
		Bandits.init();
		Government.setPetitionBonus(() -> engine != null && engine.petitionBonus(System.currentTimeMillis()) ? 10 : 0);
		NoticeBoard.addLine(15, () -> {
			CrisisType type = active();
			if (type == null) {
				return Component.empty();
			}
			return Txt.of("&7Crisis " + type.colour + type.title + " &8- " + status());
		});
		Sidebar.addLine(4, player -> {
			CrisisType type = active();
			return type == null ? null : Txt.of(type.colour + type.title + " &f" + Txt.time(engine.remaining(System.currentTimeMillis()) / 1000));
		});
		ServerPlayerEvents.JOIN.register(Crises::joined);
		ServerLifecycleEvents.SERVER_STARTED.register(server -> {
			engine = new CrisisEngine(STORE.get(), ThreadLocalRandom.current());
			seconds = 0;
			WorldEffects.apply();
			Tasks.every(20, Crises::tick);
		});
		ServerLifecycleEvents.SERVER_STOPPED.register(server -> {
			engine = null;
			current = null;
			WorldEffects.reset();
			Bandits.reset();
			CropEffects.reset();
		});
		CommandRegistrationCallback.EVENT.register((dispatcher, context, selection) -> dispatcher.register(Commands.literal("cca")
			.then(Commands.literal("crisis").requires(Perms.admin())
				.then(Commands.literal("start").then(Commands.argument("id", StringArgument.word())
					.suggests(SuggestionProviders.serverOnly((server, c, b) -> {
						for (CrisisType type : CrisisType.values()) {
							b.suggest(type.id());
						}
						return b.buildFuture();
					}))
					.executes(c -> adminStart(c.getSource(), StringArgument.getString(c, "id")))))
				.then(Commands.literal("respond").then(Commands.argument("index", IntegerArgument.integer(1, 3))
					.executes(c -> adminRespond(c.getSource(), IntegerArgument.getInteger(c, "index")))))
				.then(Commands.literal("end").executes(c -> adminEnd(c.getSource())))
				.then(Commands.literal("list").executes(c -> list(c.getSource()))))));
	}

	/** The running crisis, or null. */
	public static @Nullable CrisisType active() {
		return engine == null ? null : engine.active();
	}

	static @Nullable CrisisEngine engine() {
		return engine;
	}

	static @Nullable Effects current() {
		return current;
	}

	static void setCurrent(@Nullable Effects effects) {
		current = effects;
	}

	static CrisisState state() {
		return STORE.get();
	}

	static void save() {
		STORE.markDirty();
	}

	/** The line for the notice board and the menu: time left, and who is expected to act. */
	static String status() {
		long now = System.currentTimeMillis();
		String left = Txt.time(engine.remaining(now) / 1000) + " left";
		if (engine.undecided()) {
			return left + ", the Chair has " + Txt.time(engine.decisionLeft(now) / 1000) + " to answer";
		}
		CrisisType type = engine.active();
		return left + ", " + type.responses.get(engine.state().response).name();
	}

	/** The door in the government menu. */
	public static Icon icon() {
		CrisisType type = active();
		if (type == null) {
			return Icon.of(Items.BELL).name("&6Crises").lore("&7The nation is calm");
		}
		return Icon.of(Items.BELL).name(type.colour + type.title).lore("&7" + status(), "&eClick to see the responses").glint();
	}

	/** The choice, from the Chair or the Dictator. Null when it was made, otherwise why not. */
	public static @Nullable String respond(UUID actor, int index) {
		UUID ruler = Government.ruler();
		if (ruler == null || !ruler.equals(actor)) {
			return "Only the Chair or the Dictator chooses the response.";
		}
		return choose(index, Government.nameOf(actor));
	}

	private static @Nullable String choose(int index, String who) {
		CrisisEngine e = engine;
		if (e == null) {
			return "No crisis is under way.";
		}
		long now = System.currentTimeMillis();
		String problem = e.responseProblem(index, now);
		if (problem != null) {
			return problem;
		}
		CrisisType type = e.active();
		Response response = type.responses.get(index);
		Effects effects = Effects.of(type, index);
		Treasury treasury = Treasury.national();
		if (treasury.balance() < response.cost()) {
			return "The Treasury cannot cover " + Txt.num(response.cost()) + ".";
		}
		long spent = response.cost();
		if (effects.treasuryBuy > 0) {
			spent = Stocks.buyForTreasury(effects.treasuryBuy);
			if (spent == 0) {
				return "The brokers cannot sell any more shares today.";
			}
		} else if (spent > 0 && !treasury.take(spent, Reason.UPKEEP, type.title + ": " + response.name())) {
			return "The Treasury cannot cover " + Txt.num(spent) + ".";
		}
		e.choose(index, now);
		save();
		ActLog.announce(who + " answered the " + type.title + " with " + response.name()
			+ (spent > 0 ? ", paying " + Txt.num(spent) + " from the Treasury." : ", at no cost."));
		afterResponse(effects);
		return null;
	}

	/** What happens once, the moment a response takes hold. */
	private static void afterResponse(Effects effects) {
		if (effects.stockSymbol != null) {
			MarketMakerService.shock(effects.stockSymbol, effects.stockPercent);
		}
		if (effects.rain) {
			// A full day of rain, counted in ticks.
			Tasks.server().setWeatherParameters(0, 24 * 60 * 60 * 20, true, false);
		}
		WorldEffects.apply();
		Bandits.refresh();
	}

	private static void tick() {
		CrisisEngine e = engine;
		if (e == null) {
			return;
		}
		long now = System.currentTimeMillis();
		switch (e.tick(now)) {
			case DEFAULTED -> {
				save();
				CrisisType type = e.active();
				ActLog.announce("No response selected. Default applied.");
				afterResponse(Effects.of(type, type.doNothing()));
			}
			case ENDED -> ended(e.ended(), e.followUp());
			case NONE -> {
			}
		}
		if (e.active() == null) {
			CrisisType type = e.rollDaily(now, Seasons.current());
			if (type != null) {
				started(type);
			}
		}
		if (seconds++ % EVENT_CHECK_SECONDS == 0) {
			minute(e, now);
		}
		WorldEffects.tick(seconds);
		Bandits.tick(seconds);
		CropEffects.tick(seconds);
	}

	private static void minute(CrisisEngine e, long now) {
		long cbt = MarketMakerService.stocks() == null ? 0 : (long) MarketMakerService.stocks().ticker("CBT").price;
		e.sampleCbt(now, cbt);
		if (e.active() == null) {
			CrisisType type = e.checkEvents(now, new CrisisEngine.World(Rifts.festeredSince(24), Caravans.ambushesLastDay(),
				Treasury.national().balance(), cbt));
			if (type != null) {
				started(type);
			}
		}
		save();
	}

	/** Tells everyone, sets the world going and does what only a start needs. */
	private static void started(CrisisType type) {
		save();
		int incident = ++engine.state().incident;
		ActLog.announce("Incident " + incident + " opened: " + type.title + ". The Chair has 24 hours to select a response.");
		ActLog.log(type.about);
		for (ServerPlayer player : Tasks.server().getPlayerList().getPlayers()) {
			Txt.title(player, type.colour + "&l" + type.title, "&7Incident " + engine.state().incident, 10, 80, 20);
		}
		if (type == CrisisType.NIGHT_OF_THE_RESTLESS) {
			for (Settlement settlement : Settlements.all()) {
				if (settlement.tier >= 2) {
					Sieges.force(settlement);
				}
			}
		}
		if (type == CrisisType.BANDIT_KINGS) {
			Bandits.plan(engine.state());
		}
		WorldEffects.apply();
		Bandits.refresh();
		UUID ruler = Government.ruler();
		ServerPlayer chair = ruler == null ? null : Tasks.server().getPlayerList().getPlayer(ruler);
		if (chair != null) {
			Txt.send(chair, "&6A crisis needs your answer. Open /gov and choose a response within 24 hours.");
		}
	}

	private static void ended(@Nullable CrisisType type, @Nullable CrisisType followUp) {
		save();
		if (type != null) {
			ActLog.announce("Incident " + engine.state().incident + " closed.");
			Records.crisisEnd();
		}
		Bandits.end();
		WorldEffects.apply();
		if (followUp != null) {
			started(followUp);
		}
	}

	private static void joined(ServerPlayer player) {
		CrisisType type = active();
		if (type == null) {
			return;
		}
		Tasks.later(60, () -> {
			Txt.send(player, "&7Incident " + engine.state().incident + " " + type.colour + type.title + "&7: " + status() + ".");
			if (engine != null && engine.undecided() && player.getUUID().equals(Government.ruler())) {
				Txt.send(player, "&6The nation waits for your answer. Open /gov.");
			}
		});
	}

	private static int adminStart(CommandSourceStack source, String id) {
		CrisisType type = CrisisType.byId(id);
		if (type == null || engine == null) {
			source.sendFailure(Component.literal("Unknown crisis. Try /cca crisis list."));
			return 0;
		}
		if (!engine.force(type, System.currentTimeMillis())) {
			source.sendFailure(Component.literal("A crisis is already under way."));
			return 0;
		}
		started(type);
		source.sendSuccess(() -> Component.literal("The " + type.title + " has begun."), true);
		return 1;
	}

	private static int adminRespond(CommandSourceStack source, int index) {
		String problem = choose(index - 1, "An admin");
		if (problem != null) {
			source.sendFailure(Component.literal(problem));
			return 0;
		}
		source.sendSuccess(() -> Component.literal("Response " + index + " chosen."), true);
		return 1;
	}

	private static int adminEnd(CommandSourceStack source) {
		if (engine == null || engine.active() == null) {
			source.sendFailure(Component.literal("No crisis is under way."));
			return 0;
		}
		engine.end(System.currentTimeMillis());
		ended(engine.ended(), engine.followUp());
		source.sendSuccess(() -> Component.literal("The crisis is over."), true);
		return 1;
	}

	private static int list(CommandSourceStack source) {
		for (CrisisType type : CrisisType.values()) {
			boolean running = type == active();
			source.sendSystemMessage(Component.literal(type.id() + ": " + type.title + ", " + type.hours + " h" + (running ? " (running, " + status() + ")" : "")));
		}
		return 1;
	}
}
