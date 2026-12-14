package com.civilcraft.settlement;

import com.civilcraft.core.Perms;
import com.civilcraft.core.gui.TextInput;
import com.civilcraft.core.text.Txt;
import com.civilcraft.world.station.StationType;
import com.civilcraft.world.station.StationTypes;
import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import com.mojang.brigadier.exceptions.SimpleCommandExceptionType;
import java.util.Comparator;
import java.util.UUID;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.arguments.IntegerArgument;
import net.minecraft.commands.arguments.StringArgument;
import net.minecraft.commands.suggestions.SuggestionContext;
import net.minecraft.commands.suggestions.SuggestionProviders;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;

/** {@code /town} for players and {@code /cca settlement} for admins. */
final class TownCommand {
	private TownCommand() {
	}

	static void init() {
		CommandRegistrationCallback.EVENT.register((dispatcher, context, selection) -> {
			registerTown(dispatcher);
			registerClaim(dispatcher);
			registerAdmin(dispatcher);
		});
	}

	private static void registerClaim(CommandDispatcher<CommandSourceStack> dispatcher) {
		dispatcher.register(Commands.literal("claim").executes(context -> {
			ServerPlayer sp = player(context);
			Settlement own = Settlements.of(sp.getUUID());
			if (own != null) {
				if (own.relocating) {
					Txt.send(sp, "&eYour Cornerstone for &f" + own.name + " &eis picked up. Right-click the ground with it to move your claim for free!");
				} else {
					Txt.send(sp, "&aYou already belong to " + ClaimRules.coloured(own) + " &7(" + own.tierInfo().name() + ", radius &f" + own.claim().radius() + "&7).");
					Txt.send(sp, "&7Use &f/town &7to manage members, relocate your Cornerstone for free or show borders.");
					ClaimRules.showBorder(sp, own);
				}
				return 1;
			}
			long stonePrice = com.civilcraft.core.config.Config.get().settlementCornerstonePrice;
			long foundFee = com.civilcraft.core.config.Config.get().settlementFoundingFee;
			Txt.send(sp, "&6&lHow to Claim Land:");
			Txt.send(sp, "&71. Buy a &6Settlement Cornerstone &7in &f/shop &7(Stations) for &6" + Txt.num(stonePrice) + " coins&7.");
			Txt.send(sp, "&72. Travel at least &f" + com.civilcraft.core.config.Config.get().settlementMinSpawnDistance + " blocks &7from the Capitol and right-click the ground with it.");
			Txt.send(sp, "&73. Founding costs &6" + Txt.num(foundFee) + " coins&7. Afterward you can pick it up and move it for &afree&7!");
			return 1;
		}));
	}

	private static void registerTown(CommandDispatcher<CommandSourceStack> dispatcher) {
		dispatcher.register(Commands.literal("town")
			.executes(context -> {
				TownMenu.openOwn(context.getSource().getPlayerOrException());
				return 1;
			})
			.then(Commands.literal("info").executes(context -> info(context.getSource().getPlayerOrException(), own(context.getSource().getPlayerOrException())))
				.then(Commands.argument("name", StringArgument.greedyString()).suggests(settlementNames())
					.executes(context -> info(context.getSource().getPlayerOrException(), named(StringArgument.getString(context, "name"))))))
			.then(Commands.literal("invite").then(Commands.argument("player", StringArgument.word())
				.suggests(SuggestionProviders.serverOnly((server, context, builder) -> SuggestionContext.suggest(server.getPlayerList().getPlayerNamesArray(), builder)))
				.executes(context -> done(context, TownActions.invite(own(player(context)), player(context), StringArgument.getString(context, "player"))))))
			.then(Commands.literal("join").then(Commands.argument("name", StringArgument.greedyString()).suggests(settlementNames())
				.executes(context -> done(context, TownActions.join(named(StringArgument.getString(context, "name")), player(context))))))
			.then(Commands.literal("leave").executes(context -> done(context, TownActions.leave(own(player(context)), player(context)))))
			.then(Commands.literal("kick").then(member((context, target) -> TownActions.kick(own(player(context)), player(context), target))))
			.then(Commands.literal("promote").then(member((context, target) -> TownActions.setSteward(own(player(context)), player(context), target, true))))
			.then(Commands.literal("demote").then(member((context, target) -> TownActions.setSteward(own(player(context)), player(context), target, false))))
			.then(Commands.literal("transfer").then(member((context, target) -> TownActions.transfer(own(player(context)), player(context), target))))
			.then(Commands.literal("deposit").then(amount((context, coins) -> Settlements.deposit(own(player(context)), player(context), coins))))
			.then(Commands.literal("withdraw").then(amount((context, coins) -> Settlements.withdraw(own(player(context)), player(context), coins))))
			.then(Commands.literal("border").executes(context -> {
				ClaimRules.showBorder(player(context), own(player(context)));
				return 1;
			}))
			.then(Commands.literal("relocate").executes(context -> done(context, Settlements.beginRelocate(own(player(context)), player(context)))))
			.then(Commands.literal("rename").then(Commands.argument("name", StringArgument.greedyString())
				.executes(context -> done(context, Settlements.rename(own(player(context)), player(context), StringArgument.getString(context, "name"))))))
			.then(Commands.literal("place").then(Commands.argument("station", StringArgument.word())
				.suggests(SuggestionProviders.serverOnly((server, context, builder) -> SuggestionContext.suggest(StationTypes.all().stream()
					.filter(StationType::settlementsMayPlace).map(StationType::id), builder)))
				.executes(context -> {
					StationType type = StationTypes.get(StringArgument.getString(context, "station"));
					if (type == null) {
						throw failure("Unknown station.");
					}
					int placed = done(context, TownBoard.place(player(context), own(player(context)), type));
					Txt.send(player(context), "&aPlaced: &f" + com.civilcraft.core.text.Txt.of(type.name()).getString() + "&a.");
					return placed;
				})))
			.then(Commands.literal("disband").executes(context -> {
				Settlement settlement = own(player(context));
				if (settlement.role(player(context).getUUID()) != Role.MAYOR) {
					throw failure("Only the Mayor can disband the settlement.");
				}
				Cornerstone.askToDisband(player(context), settlement);
				return 1;
			})));
	}

	private static void registerAdmin(CommandDispatcher<CommandSourceStack> dispatcher) {
		dispatcher.register(Commands.literal("cca")
			.then(Commands.literal("settlement").requires(Perms.admin())
				.then(Commands.literal("list").executes(context -> {
					for (Settlement settlement : Settlements.all().stream().sorted(Comparator.comparing(s -> s.name)).toList()) {
						say(context, settlement.name + ": " + settlement.tierInfo().name() + ", " + settlement.members.size() + " members, appeal "
							+ (settlement.appeal == null ? "?" : settlement.appeal.total()) + ", " + settlement.citizens.size() + " citizens");
					}
					say(context, Settlements.all().size() + " settlements");
					return Settlements.all().size();
				}))
				.then(adminCommand("info", (context, settlement) -> {
					say(context, settlement.name + " (" + settlement.id + ") at " + settlement.center.toShortString() + " " + settlement.dimension.identifier());
					say(context, "Tier " + settlement.tier + " " + settlement.tierInfo().name() + ", radius " + settlement.claim().radius() + ", unpaid days " + settlement.unpaidDays
						+ ", failed scans " + settlement.failedScans);
					say(context, "Treasury " + Settlements.treasury(settlement).balance() + ", due " + Upkeep.due(settlement) + ", goods " + settlement.goods());
					say(context, "Appeal " + (settlement.appeal == null ? "?" : settlement.appeal.total()) + ", scan: " + Scanner.progress(settlement).replaceAll("&.", ""));
					settlement.members.forEach((id, member) -> say(context, "  " + member.role.label + " " + Settlements.nameOf(id)));
				}))
				.then(adminCommand("rescan", (context, settlement) -> {
					Scanner.rescan(settlement, null);
					say(context, "Rescanning " + settlement.name + ".");
				}))
				.then(adminCommand("delete", (context, settlement) -> {
					Settlements.dissolve(settlement, null, 0, "was deleted by an admin.");
					say(context, "Deleted.");
				}))
				.then(Commands.literal("settier").then(Commands.argument("name", StringArgument.string()).suggests(settlementNames())
					.then(Commands.argument("tier", IntegerArgument.integer(1, Tiers.MAX)).executes(context -> {
						Settlement settlement = named(StringArgument.getString(context, "name"));
						settlement.tier = IntegerArgument.getInteger(context, "tier");
						settlement.failedScans = 0;
						Scanner.tierChanged(settlement);
						say(context, settlement.name + " is now " + settlement.tierInfo().name() + ".");
						return 1;
					}))))));
	}

	private static LiteralArgumentBuilder<CommandSourceStack> adminCommand(String literal, AdminAction action) {
		return Commands.literal(literal).then(Commands.argument("name", StringArgument.greedyString()).suggests(settlementNames()).executes(context -> {
			action.run(context, named(StringArgument.getString(context, "name")));
			return 1;
		}));
	}

	private interface AdminAction {
		void run(CommandContext<CommandSourceStack> context, Settlement settlement) throws CommandSyntaxException;
	}

	private interface MemberAction {
		String run(CommandContext<CommandSourceStack> context, UUID target) throws CommandSyntaxException;
	}

	private interface AmountAction {
		String run(CommandContext<CommandSourceStack> context, long coins) throws CommandSyntaxException;
	}

	private static com.mojang.brigadier.builder.RequiredArgumentBuilder<CommandSourceStack, String> member(MemberAction action) {
		return Commands.argument("member", StringArgument.word())
			.suggests(SuggestionProviders.serverOnly((server, context, builder) -> {
				Settlement mine = context.getSource().entity() == null ? null : Settlements.of(context.getSource().entity().getUUID());
				return SuggestionContext.suggest(mine == null ? java.util.List.<String>of()
					: mine.members.keySet().stream().map(Settlements::nameOf).toList(), builder);
			}))
			.executes(context -> {
				Settlement settlement = own(player(context));
				String name = StringArgument.getString(context, "member");
				UUID target = settlement.members.keySet().stream().filter(id -> Settlements.nameOf(id).equalsIgnoreCase(name)).findFirst()
					.orElseThrow(() -> failure(name + " is not a member."));
				return done(context, action.run(context, target));
			});
	}

	private static com.mojang.brigadier.builder.RequiredArgumentBuilder<CommandSourceStack, String> amount(AmountAction action) {
		return Commands.argument("amount", StringArgument.word()).executes(context -> {
			var parsed = TextInput.parseAmount(StringArgument.getString(context, "amount"));
			if (parsed.isEmpty()) {
				throw failure("Enter an amount like 1500, 1.5k or 2m.");
			}
			return done(context, action.run(context, parsed.getAsLong()));
		});
	}

	private static com.mojang.brigadier.suggestion.SuggestionProvider<CommandSourceStack> settlementNames() {
		return SuggestionProviders.serverOnly((server, context, builder) -> SuggestionContext.suggest(Settlements.all().stream().map(s -> s.name).toList(), builder));
	}

	private static int info(ServerPlayer player, Settlement settlement) {
		Tiers.Tier tier = settlement.tierInfo();
		Txt.send(player, ClaimRules.coloured(settlement) + " &8| &7" + tier.name() + " &8| &7appeal &f" + (settlement.appeal == null ? 0 : settlement.appeal.total()));
		Txt.send(player, "&7Mayor &f" + Settlements.nameOf(settlement.mayor()) + " &8| &7members &f" + settlement.members.size()
			+ " &8| &7citizens &f" + settlement.citizens.size() + "&8/&f" + tier.citizens());
		return 1;
	}

	private static int done(CommandContext<CommandSourceStack> context, String problem) throws CommandSyntaxException {
		if (problem != null) {
			throw failure(problem);
		}
		return 1;
	}

	private static ServerPlayer player(CommandContext<CommandSourceStack> context) throws CommandSyntaxException {
		return context.getSource().getPlayerOrException();
	}

	private static Settlement own(ServerPlayer player) throws CommandSyntaxException {
		Settlement settlement = Settlements.of(player.getUUID());
		if (settlement == null) {
			throw failure("You do not belong to a settlement.");
		}
		return settlement;
	}

	private static Settlement named(String name) throws CommandSyntaxException {
		Settlement settlement = Settlements.byName(name);
		if (settlement == null) {
			throw failure("No settlement called " + name + ".");
		}
		return settlement;
	}

	private static void say(CommandContext<CommandSourceStack> context, String text) {
		context.getSource().sendSuccess(() -> Component.literal(text), false);
	}

	private static CommandSyntaxException failure(String message) {
		return new SimpleCommandExceptionType(Component.literal(message)).create();
	}
}
