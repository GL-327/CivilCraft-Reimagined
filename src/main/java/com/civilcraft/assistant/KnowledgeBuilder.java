package com.civilcraft.assistant;

import com.civilcraft.CivilCraft;
import com.civilcraft.assistant.Facts.Fact;
import com.civilcraft.core.config.Config;
import com.civilcraft.economy.bank.BankTier;
import com.civilcraft.items.Ability;
import com.civilcraft.items.CustomItem;
import com.civilcraft.items.CustomItems;
import com.civilcraft.items.Recipe;
import com.civilcraft.items.Recipes;
import com.civilcraft.items.Source;
import com.civilcraft.mixin.CommandBoxAccessor;
import com.civilcraft.mobs.Danger;
import com.civilcraft.politics.PartyPerk;
import com.civilcraft.politics.Perk;
import com.civilcraft.politics.crisis.CrisisType;
import com.civilcraft.settlement.Job;
import com.civilcraft.settlement.Tiers;
import com.civilcraft.skills.Skill;
import com.civilcraft.slayer.SlayerFamily;
import com.civilcraft.slayer.SlayerTier;
import com.civilcraft.slayer.Slayers;
import com.civilcraft.world.boss.WorldBosses;
import com.civilcraft.world.copies.Copies;
import com.civilcraft.world.copies.Copy;
import com.civilcraft.world.season.Season;
import com.civilcraft.world.station.StationType;
import com.civilcraft.world.station.StationTypes;
import com.mojang.brigadier.tree.CommandNode;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;
import net.minecraft.server.MinecraftServer;

/** Turns the registries into plain sentences. Everything here reads the real definitions, so a changed number changes the answer. */
final class KnowledgeBuilder {
	private static final int MAX_FACT = 420;

	private static final Map<String, String> COMMANDS = Map.ofEntries(
		Map.entry("cc", "opens the main menu"),
		Map.entry("ai", "asks {name} anything about the server; /ai tips on or off switches her tips and /ai forget clears what she remembers of your chats; /ai body on, off or stay says whether she may stand beside you; /ai voice on or off switches the small sounds she makes as she talks; /ai ui on or off switches your display; /ai wake wakes her and /ai sleep lets her rest; /ai power says how much charge she has; /ai turn has her turn round; /ai look opens her wardrobe"),
		Map.entry("bal", "shows your coins"),
		Map.entry("baltop", "lists the richest players"),
		Map.entry("pay", "sends coins to another player"),
		Map.entry("sell", "sells the items in your hand to a Shopkeeper, standing close to one"),
		Map.entry("withdraw", "takes coins out of your bank account, standing close to a Banker"),
		Map.entry("bank", "opens your bank account and its tier"),
		Map.entry("craft", "opens the crafting grid for custom items"),
		Map.entry("recipe", "searches the recipes of custom items"),
		Map.entry("customitems", "browses every custom item"),
		Map.entry("skills", "shows your skills and their perks"),
		Map.entry("collections", "shows your collections"),
		Map.entry("bestiary", "shows the mobs you have hunted"),
		Map.entry("bounty", "shows the bounty board: the seven specimens, your levels and any pay you are owed"),
		Map.entry("pets", "lists your pets"),
		Map.entry("relics", "opens your relic bag"),
		Map.entry("records", "opens the paperwork you have found"),
		Map.entry("gov", "shows who holds office and what the government is doing"),
		Map.entry("vote", "casts your vote in an election"),
		Map.entry("party", "starts or joins a political party"),
		Map.entry("town", "manages your settlement"),
		Map.entry("caravan", "sends and follows trade caravans"),
		Map.entry("war", "opens the war menu of your settlement"),
		Map.entry("hunt", "shows the next world boss or Great Hunt"),
		Map.entry("stocks", "opens the stock exchange"),
		Map.entry("bid", "places a bid at the Underground Auction"),
		Map.entry("underground", "shows the Underground Auction"),
		Map.entry("miscopy", "shows the fidelity of the ground you stand on"));

	private static final Map<String, String> STATIONS = Map.ofEntries(
		Map.entry("workbench", "crafts custom items; it opens the crafting grid"),
		Map.entry("runic_altar", "crafts runic gear and upgrades items in place"),
		Map.entry("reforge_anvil", "reforges a weapon or armour for a new bonus"),
		Map.entry("enchanting_lectern", "enchants items"),
		Map.entry("librarian", "sells enchanted books"),
		Map.entry("relic_curator", "sells more room for your relic bag"),
		Map.entry("notice_board", "posts the work on offer"),
		Map.entry("tunnel_gate", "starts a transfer down through four of the copies your team has open"),
		Map.entry("auction_master", "lists and buys items at the auction house"),
		Map.entry("underground_auctioneer", "runs the Underground Auction"),
		Map.entry("bazaar_clerk", "buys and sells materials through orders"),
		Map.entry("stock_broker", "trades stocks"),
		Map.entry("crypto_broker", "trades crypto"),
		Map.entry("ticker_board", "shows the market prices"),
		Map.entry("capitol_monument", "shows the Capitol's record"),
		Map.entry("election_podium", "where candidates stand and votes are cast"),
		Map.entry("caravan_factor", "sends caravans of Trade Goods"),
		Map.entry("settlement_cornerstone", "founds a settlement"),
		Map.entry("huntmaster", "runs the Great Hunt"));

	private KnowledgeBuilder() {
	}

	static List<Fact> build(MinecraftServer server) {
		List<Fact> out = new ArrayList<>();
		items(out);
		slayers(out);
		skills(out);
		stations(out);
		commands(server, out);
		world(out);
		society(out);
		economy(out);
		out.removeIf(fact -> fact.text().isBlank());
		return out;
	}

	private static Fact fact(String title, String text) {
		String flat = Replies.strip(text);
		return new Fact(Replies.strip(title), flat.length() > MAX_FACT ? flat.substring(0, MAX_FACT).trim() : flat);
	}

	private static void items(List<Fact> out) {
		for (CustomItem item : CustomItems.all()) {
			try {
				List<String> stats = new ArrayList<>();
				item.stats().forEach((stat, value) -> stats.add(stat.format(value) + " " + stat.displayName().toLowerCase(Locale.ROOT)));
				List<String> abilities = new ArrayList<>();
				for (Ability ability : item.abilities()) {
					abilities.add(ability.name() + ", on " + ability.trigger().label().toLowerCase(Locale.ROOT) + (ability.mana() > 0 ? " for " + ability.mana() + " mana" : "")
						+ ": " + ability.description());
				}
				List<String> recipes = new ArrayList<>();
				for (Recipe recipe : Recipes.byResult(item.id())) {
					recipes.add(recipeText(recipe));
				}
				out.add(fact(item.name(), itemText(item.rarity().displayName(), item.kind().footer(), stats, abilities, comesFrom(item.source()), recipes)));
			} catch (RuntimeException error) {
				CivilCraft.LOGGER.debug("Skipped {} in the assistant's index: {}", item.id(), error.toString());
			}
		}
	}

	/**
	 * An item's fact as she would tell it: what it is, what it gives, what it does, where it comes from and how it is made. Plain
	 * sentences, not tooltip lines, so a model can say it back in its own words.
	 */
	static String itemText(String rarity, String kind, List<String> stats, List<String> abilities, String from, List<String> recipes) {
		StringBuilder text = new StringBuilder(capital(Surroundings.counted((rarity + " " + kind).toLowerCase(Locale.ROOT).strip(), 1))).append('.');
		if (!stats.isEmpty()) {
			text.append(" It gives ").append(Surroundings.listed(stats)).append('.');
		}
		for (String ability : abilities) {
			text.append(" Ability ").append(ability.strip());
			if (!ability.strip().matches(".*[.!?]$")) {
				text.append('.');
			}
		}
		if (!from.isEmpty()) {
			text.append(' ').append(from).append('.');
		}
		for (String recipe : recipes) {
			text.append(' ').append(recipe).append('.');
		}
		return text.toString();
	}

	private static String capital(String text) {
		return text.isEmpty() ? text : Character.toUpperCase(text.charAt(0)) + text.substring(1);
	}

	/** Where an item comes from, as a sentence without its full stop. */
	static String comesFrom(Source source) {
		return switch (source) {
			case CRAFTED -> "It is crafted";
			case MOB_DROP -> "It drops from mobs";
			case SLAYER -> "It comes from bounty specimens";
			case BOSS -> "It drops from bosses";
			case FISHING -> "It is fished up";
			case SHOP -> "It is sold in shops";
			case AUCTION -> "It turns up at auction";
			case EVENT -> "It comes from events";
		};
	}

	private static String recipeText(Recipe recipe) {
		String from = recipe.ingredients().stream().collect(Collectors.groupingBy(i -> i.id(), java.util.LinkedHashMap::new, Collectors.summingInt(Recipe.Ingredient::count)))
			.entrySet().stream().map(e -> e.getValue() + " " + nameOf(e.getKey())).collect(Collectors.joining(", "));
		String gates = recipe.gates().stream().map(g -> g.type() + " " + g.arg()).collect(Collectors.joining(", "));
		return (recipe.isUpgrade() ? "Upgrade at the " : "Made at the ") + recipe.station().displayName() + " from " + from
			+ (gates.isEmpty() ? "" : ", needs " + gates);
	}

	private static String nameOf(String id) {
		CustomItem custom = CustomItems.find(id);
		return custom != null ? custom.name() : id.replace("minecraft:", "").replace('_', ' ');
	}

	private static void slayers(List<Fact> out) {
		out.add(fact("Bounties", "Bounties are containment contracts on the seven specimens. Sign one at a Bounty Altar and pay the fee, then kill that kind of mob near you to charge it. Once charged, stand on open ground and the specimen comes. Pay waits on the board until you collect it. /bounty shows the board. Tier 2 needs bounty level " + SlayerFamily.TIER_TWO_LEVEL + " in that family."));
		for (SlayerFamily family : Slayers.families()) {
			StringBuilder text = new StringBuilder(family.designation() + ", the " + family.name() + " bounty, filed as " + family.boss() + ".");
			for (SlayerTier tier : family.tiers()) {
				text.append(" Tier ").append(tier.number()).append(": fee ").append(tier.fee()).append(" coins, ").append(tier.kills()).append(" kills to charge.");
			}
			String combat = family.denial(1, 0, id -> 99);
			String slayer = family.denial(1, 99, id -> 0);
			if (combat != null) {
				text.append(' ').append(combat).append('.');
			}
			if (slayer != null) {
				text.append(' ').append(slayer).append('.');
			}
			out.add(fact(family.name() + " bounty", text.toString()));
		}
	}

	private static void skills(List<Fact> out) {
		for (Skill skill : Skill.values()) {
			out.add(fact(skill.displayName + " skill", "Levels go up to 50. XP comes from: " + String.join("; ", skill.sources) + "."));
		}
		for (com.civilcraft.skills.Perk perk : com.civilcraft.skills.Perk.all()) {
			out.add(fact(perk.name, perk.skill.displayName + " perk, level " + perk.level + ": " + perk.text));
		}
	}

	private static void stations(List<Fact> out) {
		for (StationType type : StationTypes.all()) {
			String what = STATIONS.get(type.id());
			out.add(fact(type.name(), "A station you walk up to and use (" + type.prompt() + ")" + (what == null ? "." : ": it " + what + ".")));
		}
	}

	private static void commands(MinecraftServer server, List<Fact> out) {
		Object box = server.getCommands().suggestionBox();
		Set<String> real = ((CommandBoxAccessor) box).civilcraft$dispatcher().getRoot().getChildren().stream().map(CommandNode::getName).collect(Collectors.toSet());
		COMMANDS.forEach((name, about) -> {
			if (real.contains(name)) {
				out.add(fact("/" + name, "The /" + name + " command " + about.replace("{name}", Config.get().assistantName) + "."));
			}
		});
	}

	private static void world(List<Fact> out) {
		out.add(fact("Odd finds", "Tiered creatures out past the Capitol Lands sometimes carry an ordinary thing that is slightly off: a Seedless Apple, a Cold Candle, "
			+ "a Thirteen-Hour Clock, a Faceless Portrait. The further out, the stranger the find. They are safe to keep and the site stores buy them with /sell."));
		StringBuilder rings = new StringBuilder();
		for (Danger.Ring ring : Danger.RINGS) {
			rings.append(ring.name()).append(" starts ").append((int) ring.from()).append(" blocks from spawn, fidelity ").append(Danger.fidelity(ring.from()))
				.append("%, mobs that form with nobody near are level ").append(ring.minLevel()).append(" to ").append(ring.maxLevel()).append(". ");
		}
		out.add(fact("Danger rings and fidelity", "Fidelity is how close the ground is to the original, 100% at the Capitol and falling with distance, and mobs get stronger and stranger. What forms near someone follows that person's file level, usually one to three times it. " + rings));
		for (Season season : Season.values()) {
			out.add(fact(season.title + " season", season.title + " raises " + season.stat.name().toLowerCase(Locale.ROOT).replace('_', ' ') + " by " + (int) season.fortune
				+ " for everyone, and favours " + season.activity.displayName + ". Seasons last " + Config.get().seasonLengthDays + " days."));
		}
		for (WorldBosses.Def boss : WorldBosses.ALL) {
			out.add(fact(boss.name(), "A world boss. It rises at " + String.join(" or ", Config.get().worldBossTimes) + " server time, rotating with the other two, announced "
				+ Config.get().worldBossCountdownMinutes + " minutes ahead with a beacon. Up to " + Config.get().worldBossMaxParticipants + " fighters share the rewards. /hunt shows the next one."));
		}
		out.add(fact("Great Hunt", "A weekly hunt on " + Config.get().greatHuntStart + " that lasts " + Config.get().greatHuntMinutes + " minutes; /hunt shows it."));
		out.add(fact("Tunnels in the wild", "A tunnel opens every " + Config.get().riftIntervalMinutes + " minutes, " + Config.get().riftMinDistance + " to " + Config.get().riftMaxDistance
			+ " blocks out, marked by a purple beam. It stays open " + Config.get().riftOpenMinutes + " minutes. A group can seal it before it festers for a reward."));
		out.add(fact("The Way Out", "At the Capitol. Sign on for " + Config.get().transferFee + " coins. Up to four go through four of the copies the team has open and fight what holds each of them, with "
			+ Config.get().tunnelWindowMinutes + " minutes for each. After each fight they take the sample case home or carry on down with it."));
		out.add(fact("Broken tunnels and the copies", "Broken tunnels stand in the wild. The first is between 620 and 960 blocks from the Capitol. Mend one with 32 iron ingots, 24 redstone and 12 raw Kerrite and it leads to copy 2 for everybody. "
			+ "The server world is copy 1. " + (Copies.all().size() - 1) + " copies can be visited, down to copy 124. To go on down, find the boss's place in a copy, beat the boss and mend the tunnel there with that copy's ore. "
			+ "One piece of a copy's ore in any tunnel goes straight back to that copy once it is open to you."));
		out.add(fact("Being noticed in a copy", "The sidebar says Unseen, Watched, Hunted or Found. It rises with time, digging and killing and falls beside a tunnel. Hunted sends that copy's hunter. At Found its boss comes to you."));
		out.add(fact("Dying in a copy", "You wake at home in what you were wearing. Your pack stays where you fell for an hour and only you can pick it up. Ground in a copy that nobody visits for a week goes back to how it was, except near a tunnel."));
		for (Copy copy : Copies.all()) {
			if (!copy.uncounted()) {
				out.add(fact("Copy " + copy.number + " " + copy.name, "Fidelity " + copy.fidelity + " percent. Mobs near level " + copy.mobLevel() + ". Its ores are " + String.join(", ", copy.ores().stream().map(Copy.Ore::name).toList())
					+ ". Things found there: " + String.join(", ", copy.sites().stream().map(Copy.Site::name).toList()) + "."));
			}
		}
		if (!Config.get().assistantTitle.isBlank()) {
			out.add(fact(Config.get().assistantName, assistantText(Config.get().assistantName, Config.get().assistantTitle)));
		}
		out.add(fact(DRIUS_TITLE, DRIUS_TEXT));
		if (Config.get().assistantPower) {
			out.add(fact("Her charge", Config.get().assistantName + " runs on a charge. It fills by itself and being used spends it: standing beside you most, "
				+ "your display a little and each question a little. When it is gone she lies down and sleeps until you wake her with /ai wake. "
				+ "/ai sleep lets her rest, which fills her twice as fast. /ai power says how much she has."));
		}
		out.add(fact("The display", "The sidebar and the line over the hotbar are off until you switch them on with /ai ui on, and /ai ui off puts them "
			+ "away again. In a copy the whole display is always on and " + Config.get().assistantName + " is always beside you."));
		out.add(fact("Death", "Dying is reatomisation: your body turns to smoke and builds itself again, and " + Config.get().assistantName
			+ " restarts. Outside the Capitol safe zone you lose 25% of your purse at File Level 1 to 25, 50% at Level 26 to 50 and 75% above Level 50 (dropped as a temporary Credit Note). "
			+ "Your Normal Bank Account cuts that death tax to 17.5%, 25% or 37.5%, and Locked Savings loses 0%."));
		out.add(fact("Tutorial", "New players get a skippable guided tutorial from " + Config.get().assistantName
			+ " with instant scripted answers and a 1,000-coin starter stipend. Use /tutorial, /tutorial next, /tutorial skip or /tutorial replay."));
	}

	/** What she is, as she may tell it: what her name stands for and what she was built to do. */
	static String assistantText(String name, String title) {
		return name + " is short for " + title + ". She is the assistant in your chip. She was built to help you and to keep you safe at all costs. "
			+ "She sees what is around you and she speaks up when something is wrong.";
	}

	/** "Drius" alone is no word a question is matched on, so the title says what he is. */
	static final String DRIUS_TITLE = "Drius, the suit intelligence";
	static final String DRIUS_TEXT = "Drius is the intelligence in the Drius helm. His name is short for Directive Response & Intelligence Unit Software. "
		+ "While the helm is worn, /drius talks to him. He helps on a mission and locks the suit if you break protocol.";

	private static void society(List<Fact> out) {
		Config c = Config.get();
		out.add(fact("Elections", "A Chair, a Vice Chair and a Judge are elected every " + c.electionCycleDays + " days: nominations run " + c.electionNominationHours + " hours, voting " + c.electionVotingHours
			+ " hours. /vote casts a ballot, /gov shows who holds office. The Chair runs taxes, government perks and incident responses."));
		for (Perk perk : Perk.values()) {
			out.add(fact(perk.label, "Government perk, upkeep " + perk.upkeep + " coins: " + perk.description + "."));
		}
		for (PartyPerk perk : PartyPerk.values()) {
			out.add(fact(perk.label, "Party perk: " + perk.description + ". /party starts or joins a party."));
		}
		for (CrisisType crisis : CrisisType.values()) {
			out.add(fact(crisis.title, "An incident lasting " + crisis.hours + " hours. " + crisis.about + " The Chair can pay for a response."));
		}
		for (Tiers.Tier tier : Tiers.ALL) {
			out.add(fact(tier.name() + " settlement", "Settlement tier " + tier.level() + " needs " + tier.appeal() + " appeal, up to " + tier.citizens() + " citizens, upkeep " + tier.upkeep()
				+ " coins. Unlocks: " + tier.unlocks() + "."));
		}
		out.add(fact("Settlements", "A group founds one with a Cornerstone for " + c.settlementFoundingFee + " coins at least " + c.settlementMinSpawnDistance
			+ " blocks from spawn. Build it up for appeal and tiers; citizens make Trade Goods and caravans carry them to the Capitol. /town, /caravan and /war manage it."));
		for (Job job : Job.values()) {
			out.add(fact(job.label + " citizen", "A citizen job tied to a " + job.block.replace("minecraft:", "").replace('_', ' ') + " in the claim: " + job.perkText(job.perCitizen) + " per citizen, up to " + job.perkText(job.cap) + "."));
		}
		out.add(fact("Sieges and wars", "A settlement is besieged by mobs now and then, about one in " + c.siegeOneInDays + " days, at " + c.siegeHour
			+ ":00. Settlements can also declare war on each other. /war opens the war menu."));
	}

	private static void economy(List<Fact> out) {
		Config c = Config.get();
		out.add(fact("Coins and purse", "Your coins sit in the purse on the sidebar. /bal shows them, /pay sends them, /sell turns plain items into coins from anywhere and /shop opens the site stores. Starting purse " + c.startingPurse + "."));
		StringBuilder tiers = new StringBuilder();
		for (BankTier tier : BankTier.values()) {
			tiers.append(tier.label).append(" holds ").append(tier.depositCap).append(" (").append(tier.requirement).append("). ");
		}
		out.add(fact("The bank", "Open /bank or visit a Banker for your Normal Account (cuts death tax to 17.5%, 25% or 37.5% up to your tier cap), "
			+ "your 6-hour Locked Savings vault (0% death tax, interest starting at 0.1% per 6h and rising with Credit Score), "
			+ "your Credit Score (300 to 850) and up to 3 Loans at 25%, 50% and 75% interest. Tiers: " + tiers));
		out.add(fact("Credit score and loans", "Credit Score runs from 300 to 850 (starts at 500 Fair). Raise it by levelling skills, staying alive without dying, "
			+ "earning coins in gameplay, holding Locked Savings and repaying loans on time. You can take up to 3 concurrent loans at 25%, 50% and 75% interest "
			+ "within Credit Score and File Level limits, repayable within 48 hours via /bank or /bank repay."));
		out.add(fact("Bazaar", "The Bazaar Clerk trades materials with buy and sell orders, filled at the best price. A small fill fee applies, lower with the Trade Accord perk."));
		out.add(fact("Stock exchange", "The Stock Broker and /stocks trade company shares, the Crypto Broker trades crypto and the Ticker Board shows prices. Market Panic widens the spreads."));
		out.add(fact("Auctions", "The Auction Master lists items for up to " + c.auctionMaxListings + " listings; the listing fee is " + c.auctionListingFeeBps / 100.0
			+ " percent and the house keeps " + c.auctionSaleFeeBps / 100.0 + " percent. The Underground Auction opens " + String.join(" and ", c.undergroundSchedule) + " for " + c.undergroundMinutes
			+ " minutes; stand near the stage and use /bid."));
	}
}
