package com.civilcraft.economy.bank;

import com.civilcraft.core.Tasks;
import com.civilcraft.core.config.Config;
import com.civilcraft.core.data.JsonStore;
import com.civilcraft.core.text.Txt;
import com.civilcraft.economy.Coins;
import com.civilcraft.economy.CreditNotes;
import com.civilcraft.economy.Reason;
import com.civilcraft.economy.Treasury;
import com.civilcraft.politics.Government;
import com.civilcraft.world.station.Dressing;
import com.civilcraft.world.station.NoticeBoard;
import com.civilcraft.world.station.StationType;
import com.civilcraft.world.station.StationTypes;
import com.civilcraft.world.station.Stations;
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
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.npc.villager.VillagerProfession;
import org.jspecify.annotations.Nullable;

/** Bank tiers, deposits, Credit Notes written at a Banker, and the daily interest from the National Treasury. */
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
		StationTypes.register(banker(BANKER));
		StationTypes.register(banker(SETTLEMENT_BANKER).settlements());
		ServerLifecycleEvents.SERVER_STARTED.register(server -> Tasks.every(1200, Bank::interestTick));
		NoticeBoard.addLine(40, Bank::noticeLine);
		CommandRegistrationCallback.EVENT.register((dispatcher, context, selection) -> {
			dispatcher.register(Commands.literal("bank").executes(c -> {
				ServerPlayer player = c.getSource().getPlayerOrException();
				BankTier tier = tier(player.getUUID());
				Txt.send(player, "&6Bank &7(" + tier.label + "): &f" + Txt.num(Coins.bank(player.getUUID())) + " &7of " + Txt.num(tier.depositCap)
					+ " | purse &f" + Txt.num(Coins.purse(player.getUUID())) + " &7| payroll interest on the first " + Txt.num(tier.interestCap)
					+ " at " + percent(Government.bankInterestRate()) + " a week");
				return 1;
			}));
			dispatcher.register(Commands.literal("withdraw").then(Commands.argument("amount", StringArgumentType.word()).executes(c -> {
				ServerPlayer player = c.getSource().getPlayerOrException();
				var amount = com.civilcraft.core.gui.TextInput.parseAmount(StringArgumentType.getString(c, "amount"));
				if (amount.isEmpty() || amount.getAsLong() <= 0) {
					c.getSource().sendFailure(Component.literal("Enter a whole amount such as 1500, 1.5k or 2m."));
					return 0;
				}
				return writeNote(player, amount.getAsLong()) ? 1 : 0;
			})));
		});
	}

	/** Points the tier requirements at the player's best skill level. Until something calls this every player meets them. */
	public static void setSkillLevel(ToIntFunction<ServerPlayer> source) {
		skillLevel = source;
	}

	public static BankTier tier(UUID player) {
		return BankTier.values()[STORE.get().tiers.getOrDefault(player, 0)];
	}

	public static boolean nearBanker(ServerPlayer player) {
		double radius = Config.get().serviceRadius;
		var pos = player.blockPosition();
		return Stations.nearest(player.level(), pos, StationTypes.get(BANKER), radius) != null
			|| Stations.nearest(player.level(), pos, StationTypes.get(SETTLEMENT_BANKER), radius) != null;
	}

	/** Purse to bank, up to the tier's deposit cap. Returns what was deposited. */
	public static long deposit(UUID player, long amount) {
		long room = tier(player).depositCap - Coins.bank(player);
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
			.dress((host, station) -> Dressing.label(host, 2.6, List.of(Txt.of("&6&lBanker"), Txt.of("&8Payroll"))))
			.onUse((player, station) -> new BankMenu(player).open());
	}
}
