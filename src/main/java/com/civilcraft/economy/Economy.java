package com.civilcraft.economy;

import com.civilcraft.core.Perms;
import com.civilcraft.core.Tasks;
import com.civilcraft.core.config.Config;
import com.civilcraft.core.gui.Confirm;
import com.civilcraft.core.gui.Icon;
import com.civilcraft.core.gui.TextInput;
import com.civilcraft.core.gui.MainMenu;
import com.civilcraft.core.hud.Sidebar;
import com.civilcraft.core.player.Profiles;
import com.civilcraft.core.text.Txt;
import com.civilcraft.economy.auction.Auctions;
import com.civilcraft.economy.bank.Bank;
import com.civilcraft.economy.bank.CreditSystem;
import com.civilcraft.economy.shop.Shop;
import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import com.mojang.brigadier.exceptions.SimpleCommandExceptionType;
import java.time.Instant;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.OptionalLong;
import java.util.UUID;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.fabricmc.fabric.api.entity.event.v1.ServerPlayerEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.arguments.GameProfileArgument;
import net.minecraft.commands.arguments.IntegerArgument;
import net.minecraft.commands.arguments.StringArgument;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.players.NameAndId;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.storage.LevelResource;

/** Wires the coin system into the server: lifecycle, sidebar lines and the player and admin commands. */
public final class Economy {
	private static final int PAGE_SIZE = 10;
	private static final DateTimeFormatter TIME = DateTimeFormatter.ofPattern("MM-dd HH:mm");
	private static final SimpleCommandExceptionType BAD_AMOUNT = new SimpleCommandExceptionType(
		Component.literal("Enter a whole amount such as 1500, 1.5k or 2m."));

	private static final Map<UUID, Long> LAST_PAY = new HashMap<>();

	private Economy() {
	}

	public static void init() {
		ServerLifecycleEvents.SERVER_STARTING.register(server -> {
			// Core has loaded the stores by now; this listener was registered after its own.
			Ledger.start(server.getWorldPath(LevelResource.ROOT).resolve("civilcraft"));
			Ledger.resync(Coins.sum() + Treasury.sum());
		});
		ServerLifecycleEvents.SERVER_STARTED.register(server -> Tasks.every(100, Ledger::flush));
		ServerLifecycleEvents.SERVER_STOPPING.register(server -> Ledger.stop());
		ServerLifecycleEvents.SERVER_STOPPED.register(server -> LAST_PAY.clear());
		ServerPlayerEvents.JOIN.register(player -> Coins.ensure(player.getUUID()));
		ServerPlayerEvents.LEAVE.register(player -> LAST_PAY.remove(player.getUUID()));

		MarketMakerService.init();
		Sidebar.addLine(20, player -> Txt.of("&6Purse &f" + Txt.num(Coins.purse(player.getUUID()))));
		MainMenu.addSummary(player -> "&7Purse &6" + Txt.num(Coins.purse(player.getUUID())));
		Sidebar.addLine(21, player -> {
			long savings = Coins.savings(player.getUUID());
			if (savings <= 0 && Coins.bank(player.getUUID()) <= 0) {
				// Nothing banked is nothing to say.
				return null;
			}
			return Txt.of("&6Bank &f" + Txt.compact(Coins.bank(player.getUUID()))
				+ (savings > 0 ? " &8\u00b7 &bSaved &f" + Txt.compact(savings) : ""));
		});
		Sidebar.addDetail(22, player -> {
			int score = CreditSystem.score(player.getUUID());
			CreditSystem.Tier tier = CreditSystem.Tier.of(score);
			return Txt.of("&7Credit " + tier.colour + score + " &7" + tier.label);
		});

		CommandRegistrationCallback.EVENT.register((dispatcher, buildContext, selection) -> registerCommands(dispatcher));

		CreditNotes.init();
		DeathPenalty.init();
		com.civilcraft.core.death.DeathChoice.init();
		Bank.init();
		Shop.init();
		Auctions.init();
	}

	private static void registerCommands(CommandDispatcher<CommandSourceStack> dispatcher) {
		dispatcher.register(Commands.literal("bal")
			.executes(context -> balance(context.getSource(), context.getSource().getPlayerOrException().nameAndId()))
			.then(Commands.argument("player", GameProfileArgument.gameProfile())
				.executes(context -> balance(context.getSource(), target(context)))));
		dispatcher.register(Commands.literal("baltop").executes(context -> baltop(context.getSource())));
		dispatcher.register(Commands.literal("pay")
			.then(Commands.argument("player", GameProfileArgument.gameProfile())
				.then(Commands.argument("amount", StringArgument.word())
					.executes(context -> pay(context.getSource().getPlayerOrException(), target(context), amount(context))))));

		dispatcher.register(Commands.literal("cca")
			.then(Commands.literal("coins").requires(Perms.admin())
				.then(adjust("give"))
				.then(adjust("take"))
				.then(adjust("set")))
			.then(Commands.literal("ledger").requires(Perms.admin())
				.then(Commands.argument("player", GameProfileArgument.gameProfile())
					.executes(context -> ledger(context.getSource(), target(context), 1))
					.then(Commands.argument("page", IntegerArgument.integer(1))
						.executes(context -> ledger(context.getSource(), target(context), IntegerArgument.getInteger(context, "page"))))))
			.then(Commands.literal("economy").requires(Perms.admin()).executes(context -> economy(context.getSource()))));
	}

	private static LiteralArgumentBuilder<CommandSourceStack> adjust(String action) {
		return Commands.literal(action)
			.then(Commands.argument("player", GameProfileArgument.gameProfile())
				.then(Commands.argument("amount", StringArgument.word())
					.executes(context -> adjust(context.getSource(), action, target(context), amount(context)))));
	}

	private static int balance(CommandSourceStack source, NameAndId who) {
		if (!Coins.exists(who.id())) {
			source.sendFailure(Component.literal(who.name() + " has no account."));
			return 0;
		}
		int score = CreditSystem.score(who.id());
		CreditSystem.Tier ct = CreditSystem.Tier.of(score);
		source.sendSystemMessage(Txt.of("&6" + who.name() + "&7: purse &f" + Txt.num(Coins.purse(who.id()))
			+ " &7| bank &f" + Txt.num(Coins.bank(who.id()))
			+ " &7| savings &b" + Txt.num(Coins.savings(who.id()))
			+ " &7| credit " + ct.colour + score + " (" + ct.label + ")"));
		return 1;
	}

	private static int baltop(CommandSourceStack source) {
		List<Map.Entry<UUID, Long>> richest = Coins.totals().entrySet().stream()
			.filter(entry -> entry.getValue() > 0)
			.sorted(Map.Entry.<UUID, Long>comparingByValue().reversed())
			.limit(10)
			.toList();
		source.sendSystemMessage(Txt.of("&6Richest players"));
		int rank = 1;
		for (Map.Entry<UUID, Long> entry : richest) {
			source.sendSystemMessage(Txt.of("&7" + rank++ + ". &f" + Profiles.of(entry.getKey()).name() + " &8- &6" + Txt.num(entry.getValue())));
		}
		return richest.size();
	}

	private static int pay(ServerPlayer payer, NameAndId to, long amount) {
		if (to.id().equals(payer.getUUID())) {
			Txt.send(payer, "&cYou cannot pay yourself.");
			return 0;
		}
		if (amount <= 0) {
			Txt.send(payer, "&cEnter an amount above 0.");
			return 0;
		}
		if (!Coins.exists(to.id())) {
			Txt.send(payer, "&c" + to.name() + " has no account.");
			return 0;
		}
		if (amount > Config.get().payConfirmAbove) {
			Confirm.ask(payer, "&8Pay " + to.name(), Icon.of(Items.GOLD_INGOT).name("&6Pay " + Txt.num(amount))
				.lore("&7To &f" + to.name()), () -> send(payer, to, amount));
			return 1;
		}
		return send(payer, to, amount);
	}

	private static int send(ServerPlayer payer, NameAndId to, long amount) {
		long cooldown = Config.get().payCooldownSeconds * 20L;
		Long last = LAST_PAY.get(payer.getUUID());
		if (last != null && Tasks.tick() - last < cooldown) {
			Txt.send(payer, "&cWait a moment before paying again.");
			return 0;
		}
		if (!Coins.transfer(payer.getUUID(), to.id(), amount, Reason.PAY, payer.getPlainTextName() + " to " + to.name())) {
			Txt.send(payer, "&cYou only carry &6" + Txt.num(Coins.purse(payer.getUUID())) + "&c, or " + to.name() + " cannot hold that much.");
			return 0;
		}
		LAST_PAY.put(payer.getUUID(), Tasks.tick());
		Txt.send(payer, "&aPaid &6" + Txt.num(amount) + " &ato &f" + to.name() + "&a.");
		ServerPlayer receiver = Tasks.server().getPlayerList().getPlayer(to.id());
		if (receiver != null) {
			Txt.send(receiver, "&f" + payer.getPlainTextName() + " &apaid you &6" + Txt.num(amount) + "&a.");
		}
		return 1;
	}

	private static int adjust(CommandSourceStack source, String action, NameAndId who, long amount) {
		UUID id = who.id();
		try {
			long purse = Coins.purse(id);
			String note = source.getTextName() + " " + action;
			switch (action) {
				case "give" -> Coins.give(id, amount, Reason.ADMIN, note);
				case "take" -> {
					if (!Coins.take(id, amount, Reason.ADMIN, note)) {
						source.sendFailure(Component.literal(who.name() + " only carries " + Txt.num(purse) + "."));
						return 0;
					}
				}
				default -> {
					if (amount > purse) {
						Coins.give(id, amount - purse, Reason.ADMIN, note);
					} else {
						Coins.take(id, purse - amount, Reason.ADMIN, note);
					}
				}
			}
		} catch (IllegalArgumentException e) {
			source.sendFailure(Component.literal(e.getMessage()));
			return 0;
		}
		source.sendSuccess(() -> Txt.of("&a" + who.name() + " now carries &6" + Txt.num(Coins.purse(id)) + "&a."), true);
		return 1;
	}

	private static int ledger(CommandSourceStack source, NameAndId who, int page) {
		List<Ledger.Entry> entries = Ledger.recent(who.id(), 5000);
		int pages = Math.max(1, (entries.size() + PAGE_SIZE - 1) / PAGE_SIZE);
		int shown = Math.min(page, pages);
		source.sendSystemMessage(Txt.of("&6Ledger of " + who.name() + " &7(page " + shown + "/" + pages + ")"));
		for (int i = (shown - 1) * PAGE_SIZE; i < Math.min(entries.size(), shown * PAGE_SIZE); i++) {
			Ledger.Entry entry = entries.get(i);
			String time = TIME.format(Instant.ofEpochMilli(entry.time()).atZone(ZoneId.systemDefault()));
			source.sendSystemMessage(Txt.of("&8" + time + " &f" + accountName(entry.from()) + " &7-> &f" + accountName(entry.to())
				+ " &6" + Txt.num(entry.amount()) + " &7" + entry.reason() + (entry.note().isEmpty() ? "" : " &8" + entry.note())));
		}
		return entries.size();
	}

	private static int economy(CommandSourceStack source) {
		long treasuries = Treasury.sum();
		source.sendSystemMessage(Txt.of("&6Money supply: &f" + Txt.num(Ledger.supply())
			+ " &7(players " + Txt.num(Coins.sum()) + ", treasuries " + Txt.num(treasuries) + ")"));
		List<String> sources = new ArrayList<>();
		List<String> sinks = new ArrayList<>();
		for (Reason reason : Reason.values()) {
			long created = Ledger.created(reason, 1);
			long destroyed = Ledger.destroyed(reason, 1);
			if (created > 0) {
				sources.add("&a+" + Txt.num(created) + " &7" + reason + " &8(7d " + Txt.compact(Ledger.created(reason, 7)) + ")");
			}
			if (destroyed > 0) {
				sinks.add("&c-" + Txt.num(destroyed) + " &7" + reason + " &8(7d " + Txt.compact(Ledger.destroyed(reason, 7)) + ")");
			}
		}
		source.sendSystemMessage(Txt.of("&6Created today:" + (sources.isEmpty() ? " &7none" : "")));
		sources.forEach(line -> source.sendSystemMessage(Txt.of("  " + line)));
		source.sendSystemMessage(Txt.of("&6Destroyed today:" + (sinks.isEmpty() ? " &7none" : "")));
		sinks.forEach(line -> source.sendSystemMessage(Txt.of("  " + line)));
		return 1;
	}

	private static String accountName(String account) {
		if (account.equals(Ledger.WORLD)) {
			return "world";
		}
		if (account.startsWith("treasury:")) {
			return "Treasury " + account.substring("treasury:".length());
		}
		return Profiles.of(UUID.fromString(account)).name();
	}

	private static NameAndId target(CommandContext<CommandSourceStack> context) throws CommandSyntaxException {
		return GameProfileArgument.getGameProfiles(context, "player").iterator().next();
	}

	private static long amount(CommandContext<CommandSourceStack> context) throws CommandSyntaxException {
		OptionalLong amount = TextInput.parseAmount(StringArgument.getString(context, "amount"));
		if (amount.isEmpty()) {
			throw BAD_AMOUNT.create();
		}
		return amount.getAsLong();
	}
}
