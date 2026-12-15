package com.civilcraft.research;

import com.civilcraft.core.Perms;
import com.civilcraft.core.Tasks;
import com.civilcraft.core.Tester;
import com.civilcraft.core.gui.Icon;
import com.civilcraft.core.gui.Lore;
import com.civilcraft.core.gui.MainMenu;
import com.civilcraft.core.hud.ResearchLines;
import com.civilcraft.core.hud.Sidebar;
import com.civilcraft.core.hud.TabMenu;
import com.civilcraft.core.player.ProfileKey;
import com.civilcraft.core.player.Profiles;
import com.civilcraft.core.text.Txt;
import com.civilcraft.economy.Coins;
import com.civilcraft.economy.Reason;
import com.civilcraft.items.CustomItem;
import com.civilcraft.items.CustomItems;
import com.civilcraft.items.Equipment;
import com.civilcraft.items.Gates;
import com.civilcraft.items.Recipe;
import com.civilcraft.items.TableCrafting;
import com.civilcraft.skills.Skills;
import com.civilcraft.stats.PlayerStats;
import com.civilcraft.stats.StatMap;
import com.mojang.brigadier.CommandDispatcher;
import java.util.ArrayList;
import java.util.Collection;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.function.Function;
import java.util.function.ToDoubleFunction;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.fabricmc.fabric.api.entity.event.v1.ServerPlayerEvents;
import com.civilcraft.vfx.Sfx;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.arguments.EntityArgument;
import net.minecraft.commands.arguments.StringArgument;
import net.minecraft.commands.suggestions.SuggestionContext;
import net.minecraft.commands.suggestions.SuggestionProviders;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import org.jspecify.annotations.Nullable;

/**
 * The Neural Schematic Research Tree engine: tracks per-player unlocked nodes, gates custom recipes through
 * {@link Gates}, grants permanent Research Mastery stat bonuses, syncs the vanilla recipe book on unlock
 * and provides {@code /research} ({@code /r}, {@code /rt}, {@code /tech}) and {@code /cca research}.
 */
public final class Research {
	static final ProfileKey<ResearchData> DATA = ProfileKey.of("research", ResearchData.class, ResearchData::new);

	/** Who shares a tree with a player, themselves included, and what that makes research cost them. Teams install both. */
	private static Function<UUID, List<UUID>> teamOf = id -> List.of(id);
	private static ToDoubleFunction<UUID> teamCost = id -> 1;

	private Research() {
	}

	public static void setTeam(Function<UUID, List<UUID>> members, ToDoubleFunction<UUID> cost) {
		teamOf = members;
		teamCost = cost;
	}

	/** Everyone who shares this player's tree, the player included. */
	static List<UUID> team(ServerPlayer player) {
		return teamOf.apply(player.getUUID());
	}

	/** What research costs this player against a player alone: more for each other member of their team. */
	public static double costFactor(ServerPlayer player) {
		return teamCost.applyAsDouble(player.getUUID());
	}

	/** How many of a requirement this player has to bring. Something that is only scanned is one whatever the team. */
	public static int need(ServerPlayer player, ResearchNode.Req req) {
		return req.scanned() ? req.count() : (int) Math.ceil(req.count() * costFactor(player));
	}

	public static long coins(ServerPlayer player, ResearchNode node) {
		return Math.round(node.coins() * costFactor(player));
	}

	/** Gives every one of these players every node and side node any of them has. A team's tree is one tree. */
	public static void link(Collection<UUID> players) {
		Set<String> nodes = new LinkedHashSet<>();
		Set<String> perks = new LinkedHashSet<>();
		for (UUID id : players) {
			ResearchData data = Profiles.of(id).get(DATA);
			nodes.addAll(data.unlocked);
			perks.addAll(data.perks);
		}
		for (UUID id : players) {
			ResearchData data = Profiles.of(id).get(DATA);
			if (data.unlocked.addAll(nodes) | data.perks.addAll(perks)) {
				Profiles.of(id).markDirty();
				ServerPlayer online = Tasks.server().getPlayerList().getPlayer(id);
				if (online != null) {
					TableCrafting.syncRecipeBook(online);
					ResearchPerks.syncShop(online);
					PlayerStats.invalidate(online);
					Equipment.retell(online);
					// A teammate may have researched a node this player was handing in towards.
					HandIns.settle(online);
				}
			}
		}
	}

	/** After a player researched something: their team has it too. */
	static void share(ServerPlayer player) {
		List<UUID> team = teamOf.apply(player.getUUID());
		if (team.size() > 1) {
			link(team);
		}
	}

	public static void init() {
		Tally.init();
		Gates.globalRule(Research::isRecipeUnlocked, Research::describeRequirement);
		Gates.setResearchOpener((player, recipe) -> {
			ResearchNode node = ResearchTree.nodeFor(recipe);
			if (node != null) {
				ResearchMenu.openNode(player, node);
			} else {
				ResearchMenu.open(player);
			}
		});
		PlayerStats.addSource(Research::contributeStats);
		Skills.addXpFactor(ResearchPerks::xpFactor);
		ServerPlayerEvents.JOIN.register(ResearchPerks::syncShop);
		ServerPlayerEvents.JOIN.register(HandIns::settle);
		ServerPlayerEvents.JOIN.register(Research::autoResearch);
		ServerLifecycleEvents.SERVER_STARTED.register(server -> Tasks.every(AUTO_EVERY, () -> {
			for (ServerPlayer player : List.copyOf(server.getPlayerList().getPlayers())) {
				autoResearch(player);
			}
		}));
		Sidebar.addGap(29);
		for (int i = 0; i < SIDEBAR_LINES; i++) {
			int index = i;
			if (i == 0) {
				Sidebar.addLine(30, player -> sidebarLine(player, index));
			} else {
				Sidebar.addDetail(30, player -> sidebarLine(player, index));
			}
		}
		TabMenu.addFooter(10, Research::tabLines);
		MainMenu.addSummary(player -> {
			int done = 0;
			for (ResearchNode node : ResearchTree.all()) {
				done += unlocked(player, node.id()) ? 1 : 0;
			}
			return "&7Research &b" + done + "&7/" + ResearchTree.all().size();
		});
		MainMenu.add(15, player -> {
			ResearchNode next = recommended(player);
			boolean ready = next != null && canResearch(player, next);
			List<String> lore = new ArrayList<>();
			lore.add("&7New recipes and bonuses for good");
			lore.add("");
			if (next == null) {
				lore.add("&aThe whole tree is researched");
			} else {
				lore.add((ready ? "&aReady: &f" : "&eNext: &f") + next.name());
				lore.addAll(needs(player, next));
			}
			lore.add("");
			lore.add("&eClick to open");
			Icon icon = Icon.of(Items.BEACON).name("&bResearch Tree &8(/research)").lore(lore);
			return ready ? icon.glint() : icon;
		}, ResearchMenu::open);
		CommandRegistrationCallback.EVENT.register((dispatcher, ctx, sel) -> registerCommands(dispatcher));
	}

	public static ResearchData data(ServerPlayer player) {
		return Profiles.of(player).get(DATA);
	}

	public static boolean unlocked(ServerPlayer player, String nodeId) {
		if (Tester.isActive(player)) {
			return true;
		}
		return data(player).unlocked.contains(nodeId);
	}

	public static boolean parentsMet(ServerPlayer player, ResearchNode node) {
		if (Tester.isActive(player)) {
			return true;
		}
		Set<String> have = data(player).unlocked;
		for (String parent : node.parents()) {
			if (!have.contains(parent)) {
				return false;
			}
		}
		return true;
	}

	public static boolean isRecipeUnlocked(ServerPlayer player, Recipe recipe) {
		if (Tester.isActive(player)) {
			return true;
		}
		ResearchNode node = ResearchTree.nodeFor(recipe);
		return node == null || unlocked(player, node.id());
	}

	public static @Nullable String describeRequirement(Recipe recipe) {
		ResearchNode node = ResearchTree.nodeFor(recipe);
		if (node == null) {
			return null;
		}
		return "Requires Research: " + node.branch().title + " -> " + node.name() + " (/research)";
	}

	private static final int SIDEBAR_LINES = 3;
	private static final int TAB_NODES = 3;

	/** What a node asks for, a line each and ticked when the player has it: earlier nodes not yet done, what it uses up or scans and its coins. */
	public static List<String> needs(ServerPlayer player, ResearchNode node) {
		List<String> lines = new ArrayList<>();
		for (String parentId : node.parents()) {
			ResearchNode parent = ResearchTree.get(parentId);
			if (parent != null && !unlocked(player, parentId)) {
				lines.add(Lore.need(false, parent.name() + " &8researched"));
			}
		}
		for (ResearchNode.Req req : node.requirements()) {
			int need = need(player, req);
			int have = have(player, node, req);
			String label = needItem(req.itemId());
			if (req.altItemId() != null) {
				label = label + " &7or &f" + needItem(req.altItemId());
			}
			lines.add(Lore.need(reqMet(player, node, req), Math.min(have, need) + "&7/" + need + " &f" + label + (req.scanned() ? " &8(kept)" : "")));
		}
		if (node.coins() > 0) {
			lines.add(Lore.need(Coins.purse(player.getUUID()) >= coins(player, node), "&6" + Txt.num(coins(player, node)) + " coins"));
		}
		return lines;
	}

	/** The nodes a player could research next: not done, with every earlier node done. The one the tree recommends comes first. */
	public static List<ResearchNode> upNext(ServerPlayer player) {
		List<ResearchNode> next = new ArrayList<>();
		ResearchNode first = recommended(player);
		if (first != null) {
			next.add(first);
		}
		for (ResearchNode node : ResearchTree.all()) {
			if (node != first && !unlocked(player, node.id()) && parentsMet(player, node)) {
				next.add(node);
			}
		}
		return next;
	}

	/** Below the list of players: the nodes that are next and all that each asks for, two requirements to a line. */
	private static List<String> tabLines(ServerPlayer player) {
		List<ResearchNode> next = upNext(player);
		if (next.isEmpty()) {
			return List.of("&bResearch &7The whole tree is researched");
		}
		List<String> lines = new ArrayList<>();
		lines.add("&bResearch: what to collect next");
		for (int i = 0; i < next.size(); i++) {
			if (i == TAB_NODES) {
				lines.add("&8and " + (next.size() - TAB_NODES) + " more in /research");
				break;
			}
			ResearchNode node = next.get(i);
			if (canResearch(player, node)) {
				lines.add(node.branch().color + node.name() + " &aready to research");
				continue;
			}
			int[] progress = progress(player, node);
			lines.add(node.branch().color + node.name() + " &8" + progress[0] + " of " + progress[1] + " gathered");
			lines.addAll(TabMenu.columns(needs(player, node), 2));
		}
		return lines;
	}

	/** How many of a node's requirements a player meets and how many there are: what it uses up, what it scans and its coins. */
	public static int[] progress(ServerPlayer player, ResearchNode node) {
		int met = 0;
		int total = 0;
		for (ResearchNode.Req req : node.requirements()) {
			total++;
			met += reqMet(player, node, req) ? 1 : 0;
		}
		if (node.coins() > 0) {
			total++;
			met += Coins.purse(player.getUUID()) >= coins(player, node) ? 1 : 0;
		}
		return new int[] {met, total};
	}

	/** One line of the sidebar's research block: the tree's progress, the branch being worked, the next node and what it still lacks. */
	private static @Nullable Component sidebarLine(ServerPlayer player, int index) {
		if (!Sidebar.showsResearch(player)) {
			return null;
		}
		ResearchNode next = recommended(player);
		int done = 0;
		for (ResearchNode node : ResearchTree.all()) {
			done += unlocked(player, node.id()) ? 1 : 0;
		}
		List<String> lines;
		if (next == null) {
			lines = ResearchLines.render(new ResearchLines.State(done, ResearchTree.all().size(), "", "", 0, 0, null, false, List.of()));
		} else {
			int inBranch = 0;
			int doneInBranch = 0;
			for (ResearchNode node : ResearchTree.byBranch(next.branch())) {
				inBranch++;
				doneInBranch += unlocked(player, node.id()) ? 1 : 0;
			}
			boolean ready = canResearch(player, next);
			List<String> missing = new ArrayList<>();
			if (!ready) {
				for (String line : needs(player, next)) {
					if (line.startsWith(Lore.MISSING)) {
						missing.add(line);
					}
				}
			}
			lines = ResearchLines.render(new ResearchLines.State(done, ResearchTree.all().size(), next.branch().title, next.branch().color, doneInBranch,
				inBranch, next.name(), ready, missing));
		}
		return index < lines.size() ? Txt.of(lines.get(index)) : null;
	}

	/** Permanent Mastery stats accumulated from all unlocked Research nodes. */
	public static StatMap masteryStats(ServerPlayer player) {
		StatMap out = new StatMap();
		Set<String> have = data(player).unlocked;
		for (ResearchNode node : ResearchTree.all()) {
			if (have.contains(node.id())) {
				out.add(node.bonusStat(), node.bonusAmount());
			}
		}
		return out;
	}

	private static void contributeStats(ServerPlayer player, StatMap out) {
		out.addAll(masteryStats(player));
		out.addAll(ResearchPerks.stats(player));
	}

	/** Counts how many of {@code itemId} the player carries across their main inventory and worn equipment. */
	public static int countItem(ServerPlayer player, String itemId) {
		int total = 0;
		Inventory inv = player.getInventory();
		for (int i = 0; i < inv.getContainerSize(); i++) {
			ItemStack stack = inv.getItem(i);
			if (!stack.isEmpty() && Wood.matches(itemId, stack)) {
				total += stack.getCount();
			}
		}
		return total;
	}

	/** How many of a need a player's team has come by so far ({@link Tally}). Nothing is taken: the count is the proof. */
	public static int have(ServerPlayer player, ResearchNode node, ResearchNode.Req req) {
		long have = Tally.count(player, req.itemId());
		if (req.altItemId() != null) {
			have = Math.max(have, Tally.count(player, req.altItemId()));
		}
		return (int) Math.min(Integer.MAX_VALUE, have);
	}

	/** Ticks between the sweeps that research whatever has become ready. */
	private static final int AUTO_EVERY = 100;
	private static final Map<String, List<ResearchNode>> ASKED_BY = new HashMap<>();

	/** The nodes that ask for this item, worked out once for each item id. */
	private static List<ResearchNode> askedBy(String itemId) {
		return ASKED_BY.computeIfAbsent(itemId, id -> {
			List<ResearchNode> nodes = new ArrayList<>();
			for (ResearchNode node : ResearchTree.all()) {
				for (ResearchNode.Req req : node.requirements()) {
					if (Wood.matches(req.itemId(), id) || req.altItemId() != null && Wood.matches(req.altItemId(), id)) {
						nodes.add(node);
						break;
					}
				}
			}
			return List.copyOf(nodes);
		});
	}

	/** A player came by some of an item. If that was the last thing a node was waiting for, it is researched there and then. */
	static void gained(ServerPlayer player, String itemId) {
		for (ResearchNode node : askedBy(itemId)) {
			if (canResearch(player, node)) {
				autoResearch(player);
				return;
			}
		}
	}

	/**
	 * Researches every node the player has everything for, coins included, and then whatever that opened in turn. Runs when
	 * something is gathered and every few seconds, so a node the coins or a teammate's pile completed does not wait either.
	 */
	public static void autoResearch(ServerPlayer player) {
		if (Tester.isActive(player) || player.isCreative()) {
			return;
		}
		boolean more = true;
		while (more) {
			more = false;
			for (ResearchNode node : ResearchTree.all()) {
				if (canResearch(player, node) && unlock(player, node, false)) {
					more = true;
				}
			}
		}
	}

	public static boolean reqMet(ServerPlayer player, ResearchNode node, ResearchNode.Req req) {
		return have(player, node, req) >= need(player, req);
	}

	public static boolean canResearch(ServerPlayer player, ResearchNode node) {
		if (unlocked(player, node.id()) || !parentsMet(player, node)) {
			return false;
		}
		if (node.coins() > 0 && Coins.purse(player.getUUID()) < coins(player, node)) {
			return false;
		}
		for (ResearchNode.Req req : node.requirements()) {
			if (!reqMet(player, node, req)) {
				return false;
			}
		}
		return true;
	}

	/** Unlocks {@code node} for the coins it costs, once everything it asks for has been gathered. */
	public static boolean unlock(ServerPlayer player, ResearchNode node) {
		return unlock(player, node, true);
	}

	/** As {@link #unlock(ServerPlayer, ResearchNode)}. Without {@code screen} the complete screen is left out, as it is when a node finishes itself mid-play. */
	private static boolean unlock(ServerPlayer player, ResearchNode node, boolean screen) {
		if (unlocked(player, node.id())) {
			Txt.actionBar(player, "&7Already researched " + node.name() + ".");
			return false;
		}
		if (!parentsMet(player, node)) {
			Txt.actionBar(player, "&cUnlock prerequisite node(s) first!");
			return false;
		}
		if (node.coins() > 0 && Coins.purse(player.getUUID()) < coins(player, node)) {
			Txt.actionBar(player, "&cNeed " + Txt.num(coins(player, node)) + " coins in your purse!");
			return false;
		}
		for (ResearchNode.Req req : node.requirements()) {
			if (!reqMet(player, node, req)) {
				Txt.actionBar(player, "&cMissing " + needItem(req.itemId())
					+ (req.altItemId() != null ? " or " + needItem(req.altItemId()) : "") + "!");
				return false;
			}
		}
		// Only the coins are paid. What the node asked to be gathered has been counted and stays with the player.
		if (node.coins() > 0 && !Coins.take(player.getUUID(), coins(player, node), Reason.SHOP_PURCHASE, "Research: " + node.name())) {
			Txt.actionBar(player, "&cCould not pay research coins.");
			return false;
		}
		data(player).unlocked.add(node.id());
		Profiles.of(player).markDirty();
		PlayerStats.invalidate(player);
		Equipment.retell(player);
		TableCrafting.syncRecipeBook(player);
		share(player);
		// Anything still on file for this node was not needed, so it goes back.
		HandIns.settle(player);
		List<CustomItem> newlyUnlocked = ResearchTree.unlocksFor(node.id());

		Sfx.playTo(player, SoundEvents.UI_TOAST_CHALLENGE_COMPLETE.value(), 0.85f, 1.15f);
		Txt.send(player, "");
		Txt.send(player, "&b&lRESEARCH COMPLETE! " + node.branch().color + "&l" + node.name()
			+ " &8[" + node.branch().title + "]");
		Txt.send(player, "&7Mastery Bonus: &a+" + formatNumber(node.bonusAmount()) + " " + node.bonusStat().displayName() + " &8(Permanent)");
		Txt.send(player, "&7Unlocked &f" + newlyUnlocked.size() + " &7custom recipes: &e" + node.unlocksSummary());
		if (node.id().equals("branch_nexus")) {
			Txt.send(player, "&d&lNEW BRANCHES OPENED! &7Open &f/research &7to pick what to work towards next!");
		}
		Txt.send(player, "");
		// Said three ways, so it is seen whatever the player has open: a title on the HUD, a line in chat for
		// the whole team and a screen of its own in place of any menu.
		Txt.title(player, "&a&lRESEARCH COMPLETE", node.branch().color + node.name() + " &7" + bonusText(node), 5, 70, 20);
		for (UUID member : team(player)) {
			ServerPlayer mate = member.equals(player.getUUID()) ? null : Tasks.server().getPlayerList().getPlayer(member);
			if (mate != null) {
				Sfx.playTo(mate, SoundEvents.UI_TOAST_CHALLENGE_COMPLETE.value(), 0.85f, 1.15f);
				Txt.title(mate, "&a&lRESEARCH COMPLETE", node.branch().color + node.name() + " &7" + bonusText(node), 5, 70, 20);
				Txt.send(mate, "&b&lRESEARCH COMPLETE! &f" + player.getPlainTextName() + " &7researched " + node.branch().color + node.name()
					+ " &7for the team. You all have &a" + bonusText(node) + " &7and its recipes.");
			}
		}
		if (screen) {
			ResearchMenu.celebrate(player, node);
		}
		return true;
	}

	private static String bonusText(ResearchNode node) {
		return "+" + formatNumber(node.bonusAmount()) + " " + node.bonusStat().displayName();
	}

	static void consumeItems(ServerPlayer player, String itemId, int amount) {
		int left = amount;
		Inventory inv = player.getInventory();
		for (int i = 0; i < inv.getContainerSize() && left > 0; i++) {
			ItemStack stack = inv.getItem(i);
			if (!stack.isEmpty() && Wood.matches(itemId, stack)) {
				int take = Math.min(left, stack.getCount());
				stack.shrink(take);
				left -= take;
			}
		}
	}

	/** Finds the best next research node for the player (ready-now first, then closest available). */
	public static @Nullable ResearchNode recommended(ServerPlayer player) {
		ResearchNode fallback = null;
		for (ResearchNode node : ResearchTree.all()) {
			if (unlocked(player, node.id())) {
				continue;
			}
			if (canResearch(player, node)) {
				return node;
			}
			if (fallback == null && parentsMet(player, node)) {
				fallback = node;
			}
		}
		return fallback;
	}

	public static int countReady(ServerPlayer player) {
		int ready = 0;
		for (ResearchNode node : ResearchTree.all()) {
			if (canResearch(player, node)) {
				ready++;
			}
		}
		return ready;
	}

	/** What a need is called: "Any log" for a wood need, otherwise the item's name. */
	public static String needItem(String itemId) {
		String any = Wood.label(itemId);
		return any != null ? any : displayItem(itemId);
	}

	public static String displayItem(String itemId) {
		CustomItem ci = CustomItems.find(itemId);
		if (ci != null) {
			return ci.name();
		}
		ItemStack stack = CustomItems.resolve(itemId, 1);
		return stack.getHoverName().getString();
	}

	static String formatNumber(double value) {
		return value == Math.rint(value) ? Long.toString((long) value) : String.format(java.util.Locale.ROOT, "%.1f", value);
	}

	private static void registerCommands(CommandDispatcher<CommandSourceStack> dispatcher) {
		for (String alias : new String[] {"research", "r", "rt", "tech"}) {
			dispatcher.register(Commands.literal(alias).executes(ctx -> {
				com.civilcraft.core.guide.Guide.used(ctx.getSource().getPlayerOrException(), "research tree");
				ResearchMenu.open(ctx.getSource().getPlayerOrException());
				return 1;
			}));
		}
		dispatcher.register(Commands.literal("cca").requires(Perms.admin())
			.then(Commands.literal("research")
				.then(Commands.literal("unlock")
					.then(Commands.argument("player", EntityArgument.player())
						.then(Commands.argument("node", StringArgument.word())
							.suggests(SuggestionProviders.serverOnly((server, ctx, builder) -> {
								List<String> ids = new java.util.ArrayList<>();
								ids.add("all");
								ResearchTree.all().forEach(n -> ids.add(n.id()));
								return SuggestionContext.suggest(ids, builder);
							}))
							.executes(ctx -> adminUnlock(ctx.getSource(), EntityArgument.getPlayer(ctx, "player"),
								StringArgument.getString(ctx, "node"))))))
				.then(Commands.literal("reset")
					.then(Commands.argument("player", EntityArgument.player())
						.executes(ctx -> adminReset(ctx.getSource(), EntityArgument.getPlayer(ctx, "player")))))
				.then(Commands.literal("skip")
					.executes(ctx -> {
						ResearchMenu.open(ctx.getSource().getPlayerOrException());
						return 1;
					})
					.then(Commands.argument("part", StringArgument.word())
						.suggests(SuggestionProviders.serverOnly((server, ctx, builder) -> {
							List<String> ids = new java.util.ArrayList<>();
							ids.add("all");
							for (ResearchBranch branch : ResearchBranch.values()) {
								ids.add(branch.id);
							}
							ResearchTree.all().forEach(n -> ids.add(n.id()));
							return SuggestionContext.suggest(ids, builder);
						}))
						.executes(ctx -> adminSkip(ctx.getSource(), StringArgument.getString(ctx, "part")))))));
	}

	/** {@code /cca research skip <part>}: the whole tree, one branch path or one node, for the admin who runs it. */
	private static int adminSkip(CommandSourceStack source, String part) throws com.mojang.brigadier.exceptions.CommandSyntaxException {
		ServerPlayer admin = source.getPlayerOrException();
		ResearchNode node = ResearchTree.get(part);
		boolean whole = "all".equalsIgnoreCase(part);
		if (node == null && !whole) {
			for (ResearchBranch branch : ResearchBranch.values()) {
				List<ResearchNode> path = ResearchTree.byBranch(branch);
				if (branch.id.equalsIgnoreCase(part) && !path.isEmpty()) {
					node = path.getLast();
				}
			}
			if (node == null) {
				source.sendFailure(Txt.of("&cNo branch or node called " + part + "."));
				return 0;
			}
		}
		if (!skip(admin, whole ? null : node)) {
			source.sendFailure(Txt.of("&cOnly an admin can skip research."));
			return 0;
		}
		return 1;
	}

	/**
	 * An admin researches a node, and everything before it, with none of what it asks for: no gathering and no coins. With
	 * no node it is the whole tree and every side node. For testing and for setting a server up. Anyone else gets false.
	 */
	public static boolean skip(ServerPlayer admin, @Nullable ResearchNode node) {
		if (!Perms.isAdmin(admin)) {
			return false;
		}
		ResearchData d = data(admin);
		if (node == null) {
			ResearchTree.all().forEach(each -> d.unlocked.add(each.id()));
			ResearchPerks.all().forEach(perk -> d.perks.add(perk.id()));
		} else {
			unlockWithParents(d, node);
		}
		Profiles.of(admin).markDirty();
		PlayerStats.invalidate(admin);
		Equipment.retell(admin);
		TableCrafting.syncRecipeBook(admin);
		ResearchPerks.syncShop(admin);
		share(admin);
		Txt.send(admin, node == null ? "&dAdmin: &7the whole tree is researched, with nothing asked."
			: "&dAdmin: &f" + node.name() + " &7and everything before it is researched, with nothing asked.");
		return true;
	}

	private static int adminUnlock(CommandSourceStack source, ServerPlayer target, String nodeId) {
		ResearchData d = data(target);
		if ("all".equalsIgnoreCase(nodeId)) {
			ResearchTree.all().forEach(n -> d.unlocked.add(n.id()));
			ResearchPerks.all().forEach(perk -> d.perks.add(perk.id()));
			PlayerStats.invalidate(target);
			Equipment.retell(target);
			Profiles.of(target).markDirty();
			TableCrafting.syncRecipeBook(target);
			source.sendSuccess(() -> Txt.of("&aUnlocked all " + d.unlocked.size() + " Research Tree nodes for &f" + target.getPlainTextName() + "&a."), true);
			return 1;
		}
		ResearchNode node = ResearchTree.get(nodeId);
		if (node == null) {
			source.sendFailure(Txt.of("&cUnknown research node: " + nodeId));
			return 0;
		}
		unlockWithParents(d, node);
		Profiles.of(target).markDirty();
		TableCrafting.syncRecipeBook(target);
		source.sendSuccess(() -> Txt.of("&aUnlocked &f" + node.name() + " &a(and prerequisites) for &f" + target.getPlainTextName() + "&a."), true);
		return 1;
	}

	private static void unlockWithParents(ResearchData d, ResearchNode node) {
		for (String p : node.parents()) {
			ResearchNode parent = ResearchTree.get(p);
			if (parent != null) {
				unlockWithParents(d, parent);
			}
		}
		d.unlocked.add(node.id());
	}

	private static int adminReset(CommandSourceStack source, ServerPlayer target) {
		data(target).unlocked.clear();
		data(target).perks.clear();
		PlayerStats.invalidate(target);
		Equipment.retell(target);
		Profiles.of(target).markDirty();
		TableCrafting.syncRecipeBook(target);
		source.sendSuccess(() -> Txt.of("&eReset Research Tree for &f" + target.getPlainTextName() + "&e."), true);
		return 1;
	}
}
