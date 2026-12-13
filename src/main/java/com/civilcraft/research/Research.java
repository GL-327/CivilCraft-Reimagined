package com.civilcraft.research;

import com.civilcraft.core.Perms;
import com.civilcraft.core.Tester;
import com.civilcraft.core.gui.Icon;
import com.civilcraft.core.gui.MainMenu;
import com.civilcraft.core.player.ProfileKey;
import com.civilcraft.core.player.Profiles;
import com.civilcraft.core.text.Txt;
import com.civilcraft.economy.Coins;
import com.civilcraft.economy.Reason;
import com.civilcraft.items.CustomItem;
import com.civilcraft.items.CustomItems;
import com.civilcraft.items.Gates;
import com.civilcraft.items.Recipe;
import com.civilcraft.items.TableCrafting;
import com.civilcraft.skills.Skills;
import com.civilcraft.stats.PlayerStats;
import com.civilcraft.stats.StatMap;
import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.StringArgumentType;
import java.util.List;
import java.util.Set;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.SharedSuggestionProvider;
import net.minecraft.commands.arguments.EntityArgument;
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
 * and provides {@code /research} ({@code /rt}, {@code /tech}) and {@code /cca research}.
 */
public final class Research {
	static final ProfileKey<ResearchData> DATA = ProfileKey.of("research", ResearchData.class, ResearchData::new);

	private Research() {
	}

	public static void init() {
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
		MainMenu.add(15, Icon.of(Items.BEACON).name("&bResearch Tree &8(/research)")
			.lore("&7Unlock custom recipes across the", "&7Foundation Spine & 6 Branches!", "&7Earn permanent Mastery stats."),
			ResearchMenu::open);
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
		String target = CustomItems.canonical(itemId);
		int total = 0;
		Inventory inv = player.getInventory();
		for (int i = 0; i < inv.getContainerSize(); i++) {
			ItemStack stack = inv.getItem(i);
			if (!stack.isEmpty() && CustomItems.idOf(stack).equals(target)) {
				total += stack.getCount();
			}
		}
		return total;
	}

	public static boolean reqMet(ServerPlayer player, ResearchNode.Req req) {
		if (countItem(player, req.itemId()) >= req.count()) {
			return true;
		}
		return req.altItemId() != null && countItem(player, req.altItemId()) >= req.count();
	}

	public static boolean canResearch(ServerPlayer player, ResearchNode node) {
		if (unlocked(player, node.id()) || !parentsMet(player, node)) {
			return false;
		}
		if (node.coins() > 0 && Coins.purse(player.getUUID()) < node.coins()) {
			return false;
		}
		for (ResearchNode.Req req : node.requirements()) {
			if (!reqMet(player, req)) {
				return false;
			}
		}
		return true;
	}

	/** Attempts to unlock {@code node}, consuming non-scanned materials and coins while keeping scanned gear intact. */
	public static boolean unlock(ServerPlayer player, ResearchNode node) {
		if (unlocked(player, node.id())) {
			Txt.actionBar(player, "&7Already researched " + node.name() + ".");
			return false;
		}
		if (!parentsMet(player, node)) {
			Txt.actionBar(player, "&cUnlock prerequisite node(s) first!");
			return false;
		}
		if (node.coins() > 0 && Coins.purse(player.getUUID()) < node.coins()) {
			Txt.actionBar(player, "&cNeed " + Txt.num(node.coins()) + " coins in your purse!");
			return false;
		}
		for (ResearchNode.Req req : node.requirements()) {
			if (!reqMet(player, req)) {
				Txt.actionBar(player, "&cMissing " + displayItem(req.itemId())
					+ (req.altItemId() != null ? " or " + displayItem(req.altItemId()) : "") + "!");
				return false;
			}
		}
		// Deduct coins and ONLY non-scanned materials (scanned previous-tier gear stays in the player's inventory!).
		if (node.coins() > 0 && !Coins.take(player.getUUID(), node.coins(), Reason.SHOP_PURCHASE, "Research: " + node.name())) {
			Txt.actionBar(player, "&cCould not pay research coins.");
			return false;
		}
		for (ResearchNode.Req req : node.requirements()) {
			if (req.scanned()) {
				continue;
			}
			String pick = countItem(player, req.itemId()) >= req.count() ? req.itemId() : req.altItemId();
			if (pick != null) {
				consumeItems(player, pick, req.count());
			}
		}
		data(player).unlocked.add(node.id());
		Profiles.of(player).markDirty();
		TableCrafting.syncRecipeBook(player);
		List<CustomItem> newlyUnlocked = ResearchTree.unlocksFor(node.id());

		player.level().playSound(null, player.blockPosition(), SoundEvents.UI_TOAST_CHALLENGE_COMPLETE, SoundSource.PLAYERS, 0.85f, 1.15f);
		Txt.send(player, "");
		Txt.send(player, "&b&lRESEARCH COMPLETE! " + node.branch().color + "&l" + node.name()
			+ " &8[" + node.branch().title + "]");
		Txt.send(player, "&7Mastery Bonus: &a+" + formatNumber(node.bonusAmount()) + " " + node.bonusStat().displayName() + " &8(Permanent)");
		Txt.send(player, "&7Unlocked &f" + newlyUnlocked.size() + " &7custom recipes: &e" + node.unlocksSummary());
		if (node.id().equals("branch_nexus")) {
			Txt.send(player, "&d&lNEW BRANCHES OPENED! &7Open &f/research &7to specialize in Mining, Combat, Farming, Arcana, Fishing or Exploration!");
		}
		Txt.send(player, "");
		return true;
	}

	static void consumeItems(ServerPlayer player, String itemId, int amount) {
		String target = CustomItems.canonical(itemId);
		int left = amount;
		Inventory inv = player.getInventory();
		for (int i = 0; i < inv.getContainerSize() && left > 0; i++) {
			ItemStack stack = inv.getItem(i);
			if (!stack.isEmpty() && CustomItems.idOf(stack).equals(target)) {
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
		for (String alias : new String[] {"research", "rt", "tech"}) {
			dispatcher.register(Commands.literal(alias).executes(ctx -> {
				ResearchMenu.open(ctx.getSource().getPlayerOrException());
				return 1;
			}));
		}
		dispatcher.register(Commands.literal("cca").requires(Perms.admin())
			.then(Commands.literal("research")
				.then(Commands.literal("unlock")
					.then(Commands.argument("player", EntityArgument.player())
						.then(Commands.argument("node", StringArgumentType.word())
							.suggests((ctx, builder) -> {
								List<String> ids = new java.util.ArrayList<>();
								ids.add("all");
								ResearchTree.all().forEach(n -> ids.add(n.id()));
								return SharedSuggestionProvider.suggest(ids, builder);
							})
							.executes(ctx -> adminUnlock(ctx.getSource(), EntityArgument.getPlayer(ctx, "player"),
								StringArgumentType.getString(ctx, "node"))))))
				.then(Commands.literal("reset")
					.then(Commands.argument("player", EntityArgument.player())
						.executes(ctx -> adminReset(ctx.getSource(), EntityArgument.getPlayer(ctx, "player")))))));
	}

	private static int adminUnlock(CommandSourceStack source, ServerPlayer target, String nodeId) {
		ResearchData d = data(target);
		if ("all".equalsIgnoreCase(nodeId)) {
			ResearchTree.all().forEach(n -> d.unlocked.add(n.id()));
			ResearchPerks.all().forEach(perk -> d.perks.add(perk.id()));
			PlayerStats.invalidate(target);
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
		Profiles.of(target).markDirty();
		TableCrafting.syncRecipeBook(target);
		source.sendSuccess(() -> Txt.of("&eReset Research Tree for &f" + target.getPlainTextName() + "&e."), true);
		return 1;
	}
}
