package com.civilcraft.economy.bank;

import com.civilcraft.assistant.Assistant;
import com.civilcraft.assistant.Direction;
import com.civilcraft.core.Perms;
import com.civilcraft.core.Tasks;
import com.civilcraft.core.config.Config;
import com.civilcraft.core.data.JsonStore;
import com.civilcraft.core.gui.Icon;
import com.civilcraft.core.gui.MainMenu;
import com.civilcraft.core.gui.TextInput;
import com.civilcraft.core.text.Txt;
import com.civilcraft.economy.Coins;
import com.civilcraft.economy.CreditNotes;
import com.civilcraft.economy.DeathPenalty;
import com.civilcraft.economy.Reason;
import com.civilcraft.economy.Treasury;
import com.civilcraft.level.PlayerLevels;
import com.civilcraft.politics.Government;
import com.civilcraft.records.Records;
import com.civilcraft.world.station.Dressing;
import com.civilcraft.world.station.NoticeBoard;
import com.civilcraft.world.station.StationType;
import com.civilcraft.world.station.StationTypes;
import com.civilcraft.world.station.Stations;
import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.arguments.StringArgumentType;
import java.time.LocalDate;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.function.ToIntFunction;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.minecraft.commands.Commands;
import net.minecraft.commands.arguments.EntityArgument;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.npc.villager.VillagerProfession;
import net.minecraft.world.item.Items;
import org.jspecify.annotations.Nullable;

/**
 * Reinforced banking system: Normal Account (halved death coin tax up to cap), 6-hour Locked Savings (0% death tax,
 * credit-scaled interest starting at 0.1%), Credit Score (300 to 850), 3-slot Loans (25%, 50%, 75%), Credit Notes and Treasury interest.
 */
public final class Bank {
	static class State {
		Map<UUID, Integer> tiers = new HashMap<>();
		/** Everyone who has ever put coins in, so interest can reach offline players. */
		Set<UUID> savers = new HashSet<>();
		long lastInterestDay;
		long shortDay;
		long shortDue;
		long shortPaid;
	}

	private static final JsonStore<State> STORE = JsonStore.open("bank.json", State.class, State::new);
	private static final String BANKER = "banker";
	private static final String SETTLEMENT_BANKER = "settlement_banker";

	private static ToIntFunction<ServerPlayer> skillLevel = player -> Integer.MAX_VALUE;

	private Bank() {
	}

	public static void init() {
		CreditSystem.init();
		StationTypes.register(banker(BANKER));
		StationTypes.register(banker(SETTLEMENT_BANKER).settlements());
		MainMenu.add(25, Icon.of(Items.GOLD_INGOT).name("&6Bank & Credit").lore("&7Normal Account, Locked Savings,", "&7Credit Score & 3-Slot Loans"),
			player -> new BankMenu(player, 0).open());
		ServerLifecycleEvents.SERVER_STARTED.register(server -> Tasks.every(1200, Bank::interestTick));
		NoticeBoard.addLine(40, Bank::noticeLine);
		CommandRegistrationCallback.EVENT.register((dispatcher, context, selection) -> {
			dispatcher.register(Commands.literal("bank")
				.executes(c -> {
					new BankMenu(c.getSource().getPlayerOrException(), 0).open();
					return 1;
				})
				.then(Commands.literal("info").executes(c -> showInfo(c.getSource().getPlayerOrException())))
				.then(Commands.literal("credit").executes(c -> {
					new BankMenu(c.getSource().getPlayerOrException(), 3).open();
					return 1;
				}))
				.then(Commands.literal("savings").executes(c -> {
					new BankMenu(c.getSource().getPlayerOrException(), 1).open();
					return 1;
				}))
				.then(Commands.literal("loans").executes(c -> {
					new BankMenu(c.getSource().getPlayerOrException(), 2).open();
					return 1;
				}))
				.then(Commands.literal("deposit").then(Commands.argument("amount", StringArgumentType.word()).executes(c -> {
					ServerPlayer player = c.getSource().getPlayerOrException();
					long amt = parseOrAll(StringArgumentType.getString(c, "amount"), Coins.purse(player.getUUID()));
					if (amt <= 0) {
						c.getSource().sendFailure(Component.literal("Enter a positive amount such as 1500, 1.5k or all."));
						return 0;
					}
					long moved = deposit(player.getUUID(), amt);
					if (moved > 0) {
						Records.bankDeposit(player);
						Txt.send(player, "&aDeposited &6" + Txt.num(moved) + " &ainto your Normal Bank Account.");
						return 1;
					}
					Txt.send(player, "&cNothing deposited: check your purse and your Normal Account limit (" + Txt.num(normalCap(player.getUUID())) + ").");
					return 0;
				})))
				.then(Commands.literal("withdraw").then(Commands.argument("amount", StringArgumentType.word()).executes(c -> {
					ServerPlayer player = c.getSource().getPlayerOrException();
					long amt = parseOrAll(StringArgumentType.getString(c, "amount"), Coins.bank(player.getUUID()));
					if (amt <= 0 || !Coins.withdraw(player.getUUID(), amt)) {
						Txt.send(player, "&cYour Normal Bank Account holds less than that.");
						return 0;
					}
					Txt.send(player, "&aWithdrew &6" + Txt.num(amt) + " &afrom your Normal Bank Account.");
					return 1;
				})))
				.then(Commands.literal("save").then(Commands.argument("amount", StringArgumentType.word()).executes(c -> {
					ServerPlayer player = c.getSource().getPlayerOrException();
					long amt = parseOrAll(StringArgumentType.getString(c, "amount"), Coins.purse(player.getUUID()));
					var res = CreditSystem.depositSavings(player.getUUID(), amt, false);
					Txt.send(player, (res.ok() ? "&a" : "&c") + res.message());
					return res.ok() ? 1 : 0;
				})))
				.then(Commands.literal("unsave").then(Commands.argument("amount", StringArgumentType.word()).executes(c -> {
					ServerPlayer player = c.getSource().getPlayerOrException();
					long amt = parseOrAll(StringArgumentType.getString(c, "amount"), Coins.savings(player.getUUID()));
					var res = CreditSystem.withdrawSavings(player.getUUID(), amt, false);
					Txt.send(player, (res.ok() ? "&a" : "&c") + res.message());
					return res.ok() ? 1 : 0;
				})))
				.then(Commands.literal("loan").then(Commands.argument("amount", StringArgumentType.word()).executes(c -> {
					ServerPlayer player = c.getSource().getPlayerOrException();
					var parsed = TextInput.parseAmount(StringArgumentType.getString(c, "amount"));
					if (parsed.isEmpty() || parsed.getAsLong() <= 0) {
						c.getSource().sendFailure(Component.literal("Enter a positive loan amount such as 5000 or 25k."));
						return 0;
					}
					int nextSlot = CreditSystem.nextFreeSlot(player.getUUID());
					var res = CreditSystem.takeLoan(player.getUUID(), PlayerLevels.level(player), parsed.getAsLong());
					Txt.send(player, (res.ok() ? "&a" : "&c") + res.message());
					if (res.ok() && nextSlot == 3) {
						Assistant.say(player, "Seventy-five percent interest on a third loan?! Promise me you've got a plan to pay that back, okay?",
							Direction.of("worried", "hips", null, "sweat", null));
					}
					return res.ok() ? 1 : 0;
				})))
				.then(Commands.literal("repay").then(Commands.argument("slot", IntegerArgumentType.integer(1, CreditSystem.MAX_LOANS))
					.executes(c -> repayCommand(c.getSource().getPlayerOrException(), IntegerArgumentType.getInteger(c, "slot"), "all"))
					.then(Commands.argument("amount", StringArgumentType.word())
						.executes(c -> repayCommand(c.getSource().getPlayerOrException(), IntegerArgumentType.getInteger(c, "slot"),
							StringArgumentType.getString(c, "amount")))))));

			dispatcher.register(Commands.literal("withdraw").then(Commands.argument("amount", StringArgumentType.word()).executes(c -> {
				ServerPlayer player = c.getSource().getPlayerOrException();
				var amount = TextInput.parseAmount(StringArgumentType.getString(c, "amount"));
				if (amount.isEmpty() || amount.getAsLong() <= 0) {
					c.getSource().sendFailure(Component.literal("Enter a whole amount such as 1500, 1.5k or 2m."));
					return 0;
				}
				return writeNote(player, amount.getAsLong()) ? 1 : 0;
			})));

			dispatcher.register(Commands.literal("cca").then(Commands.literal("credit").requires(Perms.admin())
				.then(Commands.argument("player", EntityArgument.player())
					.then(Commands.literal("set").then(Commands.argument("score", IntegerArgumentType.integer(CreditSystem.MIN_SCORE, CreditSystem.MAX_SCORE))
						.executes(c -> {
							ServerPlayer target = EntityArgument.getPlayer(c, "player");
							int want = IntegerArgumentType.getInteger(c, "score");
							int cur = CreditSystem.score(target.getUUID());
							CreditSystem.adjust(target.getUUID(), want - cur, "admin adjustment");
							c.getSource().sendSuccess(() -> Txt.of("&7Set " + target.getPlainTextName() + "'s Credit Score to &f" + CreditSystem.score(target.getUUID()) + "&7."), true);
							return 1;
						})))
					.then(Commands.literal("add").then(Commands.argument("delta", IntegerArgumentType.integer(-550, 550))
						.executes(c -> {
							ServerPlayer target = EntityArgument.getPlayer(c, "player");
							int delta = IntegerArgumentType.getInteger(c, "delta");
							int next = CreditSystem.adjust(target.getUUID(), delta, "admin adjustment");
							c.getSource().sendSuccess(() -> Txt.of("&7Adjusted " + target.getPlainTextName() + "'s Credit Score to &f" + next + "&7."), true);
							return 1;
						}))))));
		});
	}

	private static long parseOrAll(String raw, long allValue) {
		if ("all".equalsIgnoreCase(raw)) {
			return allValue;
		}
		var parsed = TextInput.parseAmount(raw);
		return parsed.isPresent() ? parsed.getAsLong() : -1;
	}

	private static int repayCommand(ServerPlayer player, int slot, String rawAmount) {
		UUID id = player.getUUID();
		var loan = CreditSystem.findLoan(CreditSystem.profile(id), slot);
		if (loan == null) {
			Txt.send(player, "&cNo active loan in Slot #" + slot + ".");
			return 0;
		}
		long want = parseOrAll(rawAmount, loan.remaining);
		if (want <= 0) {
			Txt.send(player, "&cEnter a positive amount or all.");
			return 0;
		}
		// Prefer purse; if purse has fewer coins than needed, use Normal Bank if it covers more.
		boolean useBank = Coins.purse(id) < Math.min(want, loan.remaining) && Coins.bank(id) > Coins.purse(id);
		var res = CreditSystem.repayLoan(id, slot, want, useBank);
		Txt.send(player, (res.ok() ? "&a" : "&c") + res.message());
		return res.ok() ? 1 : 0;
	}

	private static int showInfo(ServerPlayer player) {
		UUID id = player.getUUID();
		BankTier tier = tier(id);
		int score = CreditSystem.score(id);
		CreditSystem.Tier ct = CreditSystem.tier(id);
		long lockLeft = CreditSystem.lockRemainingMillis(id);
		Txt.send(player, "&6&lBank Summary &7(" + tier.label + ")");
		Txt.send(player, "&7  Purse: &f" + Txt.num(Coins.purse(id)) + " &8(Death tax: " + DeathPenalty.formatBps(DeathPenalty.purseBps(player)) + ")");
		Txt.send(player, "&7  Normal Bank: &f" + Txt.num(Coins.bank(id)) + " &8/ " + Txt.num(normalCap(id))
			+ " (Death tax: " + DeathPenalty.formatBps(DeathPenalty.bankBps(player)) + ")");
		Txt.send(player, "&7  Locked Savings: &b" + Txt.num(Coins.savings(id)) + " &8/ " + Txt.num(CreditSystem.savingsCap(id, tier))
			+ " (0% death tax, " + CreditSystem.formatRate(CreditSystem.savingsRate(score)) + "/6h, "
			+ (lockLeft > 0 ? "locked " + CreditSystem.formatDuration(lockLeft) : "unlocked") + ")");
		Txt.send(player, "&7  Credit Score: " + ct.colour + score + " " + ct.label
			+ " &8| Active loans: &f" + CreditSystem.profile(id).loans.size() + "/" + CreditSystem.MAX_LOANS
			+ " &8(Debt: &c" + Txt.num(CreditSystem.totalDebt(id)) + "&8)");
		return 1;
	}

	/** Points the tier requirements at the player's best skill level. Until something calls this every player meets them. */
	public static void setSkillLevel(ToIntFunction<ServerPlayer> source) {
		skillLevel = source;
	}

	public static BankTier tier(UUID player) {
		return BankTier.values()[STORE.get().tiers.getOrDefault(player, 0)];
	}

	/** Effective Normal Account cap (tier base cap adjusted gently by Credit Score). */
	public static long normalCap(UUID player) {
		return CreditSystem.normalCap(player, tier(player));
	}

	public static boolean nearBanker(ServerPlayer player) {
		double radius = Config.get().serviceRadius;
		var pos = player.blockPosition();
		return Stations.nearest(player.level(), pos, StationTypes.get(BANKER), radius) != null
			|| Stations.nearest(player.level(), pos, StationTypes.get(SETTLEMENT_BANKER), radius) != null;
	}

	/** Purse to Normal Bank Account, up to the credit-adjusted deposit cap. Returns what was deposited. */
	public static long deposit(UUID player, long amount) {
		long room = normalCap(player) - Coins.bank(player);
		long moved = Math.min(Math.min(amount, Coins.purse(player)), Math.max(0, room));
		if (moved <= 0 || !Coins.deposit(player, moved)) {
			return 0;
		}
		if (STORE.get().savers.add(player)) {
			STORE.markDirty();
		}
		return moved;
	}

	/** Null on success, otherwise what stops the upgrade. */
	public static @Nullable String upgrade(ServerPlayer player) {
		UUID id = player.getUUID();
		BankTier next = tier(id).next();
		if (next == null) {
			return "Your bank is already Sovereign.";
		}
		if (skillLevel.applyAsInt(player) < next.skill) {
			return next.label + " needs: " + next.requirement + ".";
		}
		if (!Coins.take(id, next.upgradeCost, Reason.BANK_UPGRADE, next.label + " bank")) {
			return "You need " + Txt.num(next.upgradeCost) + " coins in your purse.";
		}
		STORE.get().tiers.put(id, next.ordinal());
		STORE.markDirty();
		CreditSystem.adjust(id, 15, "upgraded bank to " + next.label);
		return null;
	}

	/** Purse coins into a Credit Note handed to the player. */
	public static boolean writeNote(ServerPlayer player, long amount) {
		if (!nearBanker(player)) {
			Txt.send(player, "&cStand next to a Banker to write a Credit Note.");
			return false;
		}
		String id = CreditNotes.issue(player.getUUID(), player.getPlainTextName(), amount, Reason.OTHER, "credit note written", 0);
		if (id == null) {
			Txt.send(player, "&cYou only carry &6" + Txt.num(Coins.purse(player.getUUID())) + "&c.");
			return false;
		}
		player.getInventory().placeItemBackInInventory(CreditNotes.stack(id), net.minecraft.util.Prediction.SERVER_ONLY);
		Txt.send(player, "&aWrote a Credit Note for &6" + Txt.num(amount) + "&a.");
		return true;
	}

	/** Pays one day of interest to every saver; returns the total paid. Everyone is scaled alike if the Treasury is short. */
	static long payInterest(long today) {
		State state = STORE.get();
		Map<UUID, Long> due = new LinkedHashMap<>();
		for (UUID saver : state.savers) {
			long owed = Interest.due(Coins.bank(saver), tier(saver).interestCap, Government.bankInterestRate());
			if (owed > 0) {
				due.put(saver, owed);
			}
		}
		long total = due.values().stream().mapToLong(Long::longValue).sum();
		Treasury treasury = Treasury.national();
		long paidTotal = 0;
		for (Map.Entry<UUID, Long> entry : Interest.scale(due, treasury.balance()).entrySet()) {
			long amount = entry.getValue();
			if (amount > 0 && treasury.payTo(entry.getKey(), amount, Reason.BANK_INTEREST, "daily interest")) {
				paidTotal += amount;
				// Credited to the bank; whatever the deposit cap leaves no room for stays in the purse.
				deposit(entry.getKey(), amount);
			}
		}
		state.lastInterestDay = today;
		state.shortDay = paidTotal < total ? today : 0;
		state.shortDue = total;
		state.shortPaid = paidTotal;
		STORE.markDirty();
		return paidTotal;
	}

	private static void interestTick() {
		long today = LocalDate.now().toEpochDay();
		long last = STORE.get().lastInterestDay;
		if (last == 0) {
			STORE.get().lastInterestDay = today;
			STORE.markDirty();
		} else if (today > last) {
			payInterest(today);
		}
	}

	private static Component noticeLine() {
		State state = STORE.get();
		String line = "&7Payroll interest &f" + percent(Government.bankInterestRate()) + " &7a week";
		if (state.shortDay != 0 && LocalDate.now().toEpochDay() - state.shortDay < 2 && state.shortDue > 0) {
			line += " &c(Budget short: " + (state.shortPaid * 100 / state.shortDue) + "% paid)";
		}
		return Txt.of(line);
	}

	private static String percent(double weeklyFraction) {
		return Txt.num(Math.round(weeklyFraction * 10_000) / 100.0) + "%";
	}

	private static StationType banker(String id) {
		return StationType.of(id, "&6Banker")
			.npc(VillagerProfession.CLERIC)
			.prompt("Bank")
			.dress((host, station) -> Dressing.label(host, 2.6, List.of(Txt.of("&6&lBanker"), Txt.of("&8Vault & Credit"))))
			.onUse((player, station) -> new BankMenu(player, 0).open());
	}
}
