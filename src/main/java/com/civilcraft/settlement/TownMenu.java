package com.civilcraft.settlement;

import com.civilcraft.core.Tasks;
import com.civilcraft.core.config.Config;
import com.civilcraft.core.gui.Confirm;
import com.civilcraft.core.gui.Icon;
import com.civilcraft.core.gui.Layout;
import com.civilcraft.core.gui.MainMenu;
import com.civilcraft.core.gui.Menu;
import com.civilcraft.core.gui.PlayerPicker;
import com.civilcraft.core.gui.TextInput;
import com.civilcraft.core.text.Txt;
import com.civilcraft.items.CustomItems;
import com.civilcraft.settlement.caravan.CaravanMenu;
import com.civilcraft.settlement.war.WarMenu;
import com.civilcraft.settlement.war.Wars;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.item.Items;
import org.jspecify.annotations.Nullable;

/** The town menu: the overview, with a door to everything else. Visitors see the same page without the buttons. */
final class TownMenu extends Menu {
	private static final int REFRESH_TICKS = 40;

	private final Settlement settlement;
	private final Role role;

	private TownMenu(ServerPlayer player, Settlement settlement) {
		super(player, "&8" + settlement.name, 5);
		this.settlement = settlement;
		this.role = settlement.role(player.getUUID());
		autoRefresh(REFRESH_TICKS);
	}

	static void init() {
		MainMenu.add(40, Icon.of(Items.BANNER.white()).name("&6Town").lore("&7Your settlement: members, appeal,", "&7citizens and treasury."), TownMenu::openOwn);
	}

	/** The player's own settlement, or their invitations when they have none. */
	static void openOwn(ServerPlayer player) {
		Settlement own = Settlements.of(player.getUUID());
		if (own != null) {
			open(player, own);
		} else {
			MembersMenu.openInvites(player);
		}
	}

	static void open(ServerPlayer player, Settlement settlement) {
		new TownMenu(player, settlement).open();
	}

	@Override
	protected void draw() {
		set(4, Icon.of(Items.BANNER.pick(DyeColor.byName(settlement.color, DyeColor.WHITE))).name("&l" + ClaimRules.coloured(settlement))
			.lore(overview()).glint());
		if (role == null) {
			visitor();
			return;
		}
		// First row: the town itself. Second: its works. Third: what you can do here.
		boolean steward = role.atLeast(Role.STEWARD);
		int[] town = Layout.row(1, 5);
		int[] works = Layout.row(2, 1 + (role == Role.MAYOR ? 1 : 0) + (steward ? 2 : 0));
		int[] acts = Layout.row(3, 2 + (settlement.canInvite(player.getUUID()) ? 1 : 0) + (role == Role.MAYOR ? 1 : 0));
		int work = 0;
		set(town[0], appealIcon(), () -> AppealMenu.open(player, settlement));
		set(town[1], Icon.of(Items.VILLAGER_SPAWN_EGG).name("&eCitizens")
			.lore("&7" + settlement.citizens.size() + " of " + Tiers.of(settlement.tier).citizens() + " homes with a job",
				"&8A bed and a workstation in a counted room", "&8make a citizen.", "", "&aClick to see them"), () -> CitizensMenu.open(player, settlement));
		set(town[2], goodsIcon());
		set(town[3], treasuryIcon(), click -> {
			if (click.isRight) {
				askAmount("&8Withdraw", amount -> {
					String problem = Settlements.withdraw(settlement, player, amount);
					afterMoney(problem, "&7Withdrew &6" + Txt.num(amount) + "&7.");
				});
			} else {
				askAmount("&8Deposit", amount -> {
					String problem = Settlements.deposit(settlement, player, amount);
					afterMoney(problem, "&7Paid &6" + Txt.num(amount) + " &7into the treasury.");
				});
			}
		});
		set(town[4], Icon.of(Items.PLAYER_HEAD).name("&eMembers").lore("&7" + settlement.members.size() + " of " + Config.get().settlementMaxMembers, "", "&aClick to see them"),
			() -> MembersMenu.open(player, settlement));
		if (role == Role.MAYOR) {
			set(works[work++], Icon.of(Items.COMPARATOR).name("&eSettings").lore("&7Name colour and who may invite"), () -> SettingsMenu.open(player, settlement));
		}
		if (steward) {
			set(works[work++], Icon.of(Items.LECTERN).name("&eStations").lore("&7Place the settlement's own stations."), () -> StationsMenu.open(player, settlement));
		}
		if (steward) {
			if (settlement.tier >= 2) {
				set(works[work++], Icon.of(Items.LLAMA_SPAWN_EGG).name("&eCaravan").lore("&7Send Trade Goods to market by llama train.", "", "&aClick to open"),
					() -> CaravanMenu.open(player, settlement));
			} else {
				set(works[work++], Icon.of(Items.BARRIER).name("&7Caravan").lore("&8Unlocks at Hamlet."));
			}
		}
		set(works[work], Icon.of(Items.NETHERITE_SWORD).name("&cWar").lore(warLore()), () -> WarMenu.open(player, settlement));
		int act = 0;
		set(acts[act++], Icon.of(Items.SPYGLASS).name("&eShow border").lore("&7A ring of light along the claim edge."), () -> {
			close();
			ClaimRules.showBorder(player, settlement);
		});
		if (settlement.canInvite(player.getUUID())) {
			set(acts[act++], Icon.of(Items.WRITABLE_BOOK).name("&aInvite a player").lore("&7Pick an online player from a list."), () ->
				openInvitePicker(player, settlement, () -> open(player, settlement)));
		}
		if (role == Role.MAYOR) {
			set(acts[act++], Icon.of(Items.LODESTONE).name("&eRelocate Cornerstone &a(Free)")
				.lore("&7Pick up your Cornerstone and place it", "&7somewhere new for free.", "&8Members, tier and treasury stay intact.",
					settlement.relocating ? "&eAlready picked up: place your Cornerstone!" : "&aClick to pick up"), () -> {
				String problem = Settlements.beginRelocate(settlement, player);
				Txt.send(player, problem != null ? "&c" + problem : "&aCornerstone picked up! Place it at your new site for free.");
				close();
			});
			set(acts[act], Icon.of(Items.TNT).name("&cDisband").lore("&7End the settlement for good."), () -> Cornerstone.askToDisband(player, settlement));
		} else {
			set(acts[act], Icon.of(Items.OAK_DOOR).name("&cLeave").lore("&7Leave " + settlement.name + "."), () ->
				Confirm.ask(player, "&4Leave " + settlement.name + "?", Icon.of(Items.OAK_DOOR).name("&cLeave " + settlement.name), () -> {
					String problem = TownActions.leave(settlement, player);
					if (problem != null) {
						Txt.send(player, "&c" + problem);
					}
				}));
		}
	}

	/** Searchable picker listing every online player who does not already belong to a settlement. */
	static void openInvitePicker(ServerPlayer actor, Settlement settlement, Runnable onBack) {
		List<ServerPlayer> eligible = Tasks.server().getPlayerList().getPlayers().stream()
			.filter(other -> !other.getUUID().equals(actor.getUUID()) && Settlements.of(other.getUUID()) == null)
			.toList();
		PlayerPicker.choose(actor, "&8Invite to " + settlement.name, eligible,
			other -> List.of("&7Click to invite &f" + other.getPlainTextName(), "&7to &f" + settlement.name + "&7."),
			chosen -> {
				String problem = TownActions.invite(settlement, actor, chosen.getPlainTextName());
				if (problem != null) {
					Txt.send(actor, "&c" + problem);
				} else {
					Txt.send(actor, "&aInvited &f" + chosen.getPlainTextName() + " &ato &f" + settlement.name + "&a.");
				}
				onBack.run();
			}, onBack);
	}

	private List<String> warLore() {
		String status = Wars.status(settlement);
		return List.of(status != null ? status : "&7At peace.", "", "&aClick to open");
	}

	private void visitor() {
		int[] slots = Layout.row(2, Settlements.invited(settlement, player.getUUID()) ? 2 : 1);
		set(slots[0], Icon.of(Items.NETHERITE_SWORD).name("&cWar").lore(warLore()), () -> WarMenu.open(player, settlement));
		if (Settlements.invited(settlement, player.getUUID())) {
			set(slots[1], Icon.of(Items.DYE.lime()).name("&aJoin " + settlement.name).lore("&7You have been invited."), () -> {
				String problem = TownActions.join(settlement, player);
				if (problem != null) {
					Txt.send(player, "&c" + problem);
				}
				open(player, settlement);
			});
		}
	}

	private List<String> overview() {
		Tiers.Tier tier = settlement.tierInfo();
		List<String> lines = new ArrayList<>();
		lines.add("&7" + tier.name() + " &8" + Txt.roman(tier.level()) + " &8| &7claim radius &f" + tier.radius());
		lines.add("&7Mayor &f" + Settlements.nameOf(settlement.mayor()));
		lines.add("&7Members &f" + settlement.members.size());
		lines.add("&7Citizens &f" + settlement.citizens.size() + "&8/&f" + tier.citizens());
		return lines;
	}

	private Icon appealIcon() {
		int total = settlement.appeal == null ? 0 : settlement.appeal.total();
		List<String> lines = new ArrayList<>();
		lines.add("&7Appeal &f" + Txt.num(total));
		if (settlement.tier < Tiers.MAX) {
			Tiers.Tier next = Tiers.of(settlement.tier + 1);
			lines.add("&7Next: &f" + next.name() + " &7at &f" + Txt.num(next.appeal()));
			int filled = (int) Math.round(Math.min(1, total / (double) next.appeal()) * 20);
			lines.add("&a" + "|".repeat(filled) + "&8" + "|".repeat(20 - filled));
		} else {
			lines.add("&6The highest tier.");
		}
		lines.add(Scanner.progress(settlement));
		lines.add("");
		lines.add("&aClick for the breakdown");
		return Icon.of(Items.EMERALD).name("&eAppeal").lore(lines);
	}

	private Icon goodsIcon() {
		int tier = settlement.tier;
		int weavers = Perks.total(settlement, Job.WEAVER);
		double day = Citizens.dailyOutput(tier, settlement.citizens.size(), weavers);
		Icon icon = CustomItems.find("trade_goods") != null ? Icon.of(CustomItems.stack("trade_goods", 1)) : Icon.of(Items.BUNDLE);
		return icon.name("&eTrade Goods").lore(
			"&7Stored &f" + Txt.num(settlement.goods()) + " &8/ &f" + Txt.num((long) (Citizens.STORE_DAYS * day)),
			"&7Per day &f" + Txt.num(day) + (settlement.producing() ? "" : " &c(stopped, upkeep unpaid)"),
			"&8Made on days a member spends " + Upkeep.PRODUCTION_MINUTES + "+ minutes",
			"&8inside the claim. A caravan turns them into coins.");
	}

	private Icon treasuryIcon() {
		long balance = Settlements.treasury(settlement).balance();
		long due = Upkeep.due(settlement);
		List<String> lines = new ArrayList<>();
		lines.add("&7Balance &6" + Txt.num(balance));
		lines.add("&7Due at midnight &6" + Txt.num(due) + " &8(" + Txt.num(Tiers.of(settlement.tier).upkeep()) + " upkeep + " + Txt.num(Upkeep.landTax(settlement.tier)) + " land tax)");
		lines.add(settlement.unpaidDays > 0 ? "&cUnpaid for " + settlement.unpaidDays + " days. " + Settlements.penalty(settlement)
			: "&7Covers &f" + (due == 0 ? 0 : balance / due) + " &7day" + (balance / Math.max(1, due) == 1 ? "" : "s"));
		lines.add("");
		lines.add("&aLeft click: deposit");
		if (role != null && role.atLeast(Role.STEWARD)) {
			lines.add("&aRight click: withdraw");
		}
		return Icon.of(Items.GOLD_INGOT).name("&eTreasury").lore(lines);
	}

	private void askAmount(String title, java.util.function.LongConsumer onAmount) {
		TextInput.askAmount(player, title, "1000", onAmount::accept);
	}

	private void afterMoney(@Nullable String problem, String done) {
		Txt.send(player, problem != null ? "&c" + problem : done);
		open(player, settlement);
	}
}
