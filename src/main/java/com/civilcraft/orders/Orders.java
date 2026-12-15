package com.civilcraft.orders;

import com.civilcraft.bestiary.Bestiary;
import com.civilcraft.bestiary.BestiaryFamily;
import com.civilcraft.core.Tasks;
import com.civilcraft.core.gui.Icon;
import com.civilcraft.core.gui.MainMenu;
import com.civilcraft.core.hud.Sidebar;
import com.civilcraft.core.player.ProfileKey;
import com.civilcraft.core.player.Profiles;
import com.civilcraft.core.text.Txt;
import com.civilcraft.economy.Coins;
import com.civilcraft.economy.Reason;
import com.civilcraft.economy.shop.StoreSales;
import com.civilcraft.gather.Fishing;
import com.civilcraft.gather.Gathering;
import com.civilcraft.items.Crafted;
import com.civilcraft.items.CustomItem;
import com.civilcraft.items.CustomItems;
import com.civilcraft.items.Gates;
import com.civilcraft.items.Recipe;
import com.civilcraft.items.Recipes;
import com.civilcraft.items.Station;
import com.civilcraft.level.PlayerLevels;
import com.civilcraft.skills.Skill;
import com.civilcraft.skills.Skills;
import com.civilcraft.stats.damage.DamageEvents;
import com.civilcraft.vfx.Sfx;
import com.civilcraft.world.tunnel.Tunnel;
import java.time.Clock;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.fabricmc.fabric.api.entity.event.v1.ServerEntityLevelChangeEvents;
import net.fabricmc.fabric.api.entity.event.v1.ServerPlayerEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.minecraft.commands.Commands;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.item.Items;
import org.jspecify.annotations.Nullable;

/**
 * Site work orders: three small jobs a day for each player, fitted to how far along they are. Progress comes from the
 * events the other systems already fire, so nothing is polled. A finished order pays at once and only once. Finishing
 * all three pays a day bonus that grows with the number of full days in a row.
 */
public final class Orders {
	static final String COLOUR = "&#e0a458";
	private static final ProfileKey<OrderBook> BOOK = ProfileKey.of("work_orders", OrderBook.class, OrderBook::new);
	private static final int SIDEBAR_ORDER = 12;
	private static final int HUB_ORDER = 6;
	/** How often online players are checked for a new day, so the change is announced without waiting on them. */
	private static final int CHECK_TICKS = 20 * 10;
	/** Crafting orders only ask for things made from plain materials, and not too many of them. */
	private static final int MAX_MATERIALS = 192;
	private static final int SIDEBAR_NAME = 16;

	/**
	 * Item ids each player has sold toward a sell order since the server started, so those sales cannot be bought back.
	 * The stores forget recent sales on a restart too.
	 */
	private static final Map<UUID, Set<String>> KEPT = new HashMap<>();

	/** The server's own clock and zone. */
	static Clock clock = Clock.systemDefaultZone();

	private Orders() {
	}

	public static void init() {
		Gathering.HARVEST.register(harvest -> {
			String key = OrderTargets.gatherKey(harvest.state());
			if (key != null) {
				progress(harvest.player(), OrderKind.GATHER, key, 1, 0);
			}
		});
		DamageEvents.MOB_KILLED.register((killer, mob, profile, shares) -> {
			if (killer == null) {
				return;
			}
			BestiaryFamily family = Bestiary.familyOf(mob, profile);
			if (family != null) {
				int copy = mob.level() instanceof ServerLevel level ? Tunnel.copyNumber(level) : 0;
				progress(killer, OrderKind.KILL, family.id(), 1, copy);
			}
		});
		Fishing.CATCH.register(fish -> {
			if (fish.lava()) {
				return;
			}
			progress(fish.player(), OrderKind.FISH, "any", 1, 0);
			if (fish.treasure()) {
				progress(fish.player(), OrderKind.FISH, "treasure", 1, 0);
			}
		});
		StoreSales.SOLD.register((player, itemId, count, coins) -> sold(player, itemId, count));
		StoreSales.RETURN_CHECK.register((player, itemId, count) -> refuseReturn(player, itemId));
		ServerLifecycleEvents.SERVER_STOPPED.register(server -> KEPT.clear());
		Crafted.EVENT.register((player, itemId, count) -> progress(player, OrderKind.CRAFT, itemId, count, 0));
		ServerEntityLevelChangeEvents.AFTER_PLAYER_CHANGE_LEVEL.register((player, origin, destination) -> {
			int copy = Tunnel.copyNumber(destination);
			if (copy > 0) {
				reach(player, copy);
			}
		});
		ServerPlayerEvents.JOIN.register(player -> Tasks.later(40, () -> {
			if (!player.hasDisconnected()) {
				book(player);
			}
		}));
		ServerLifecycleEvents.SERVER_STARTED.register(server -> Tasks.every(CHECK_TICKS, Orders::checkDay));
		Sidebar.addLine(SIDEBAR_ORDER, Orders::sidebar);
		MainMenu.add(HUB_ORDER, Icon.of(Items.MAP).name(COLOUR + "Work Orders &7(/orders)").lore("&7Three daily skill-XP work orders", "&7(Mining, Combat, Farming, Craft)"), OrdersMenu::open);
		// Capitol Quest NPCs standing inside the Capitol Quest Wing!
		com.civilcraft.world.station.StationTypes.register(com.civilcraft.world.station.StationType.of("quest_master", "&eQuest Master")
			.npc(net.minecraft.world.entity.npc.villager.VillagerProfession.CARTOGRAPHER)
			.prompt("Work Orders")
			.dress((host, station) -> com.civilcraft.world.station.Dressing.label(host, 2.5, List.of(Txt.of("&e&lQuest Master"), Txt.of("&7Daily Work Orders & Milestones"))))
			.onUse((player, station) -> OrdersMenu.open(player)));
		com.civilcraft.world.station.StationTypes.register(com.civilcraft.world.station.StationType.of("mining_foreman", "&7Mining Foreman")
			.npc(net.minecraft.world.entity.npc.villager.VillagerProfession.TOOLSMITH)
			.prompt("Mining Quests")
			.dress((host, station) -> com.civilcraft.world.station.Dressing.label(host, 2.5, List.of(Txt.of("&7&lMining Foreman"), Txt.of("&8Mining Quests & Buffs"))))
			.onUse((player, station) -> OrdersMenu.open(player)));
		com.civilcraft.world.station.StationTypes.register(com.civilcraft.world.station.StationType.of("combat_instructor", "&cCombat Instructor")
			.npc(net.minecraft.world.entity.npc.villager.VillagerProfession.WEAPONSMITH)
			.prompt("Combat Quests")
			.dress((host, station) -> com.civilcraft.world.station.Dressing.label(host, 2.5, List.of(Txt.of("&c&lCombat Instructor"), Txt.of("&8Combat Quests & Sidequests"))))
			.onUse((player, station) -> com.civilcraft.achievements.Achievements.openMenu(player)));
		CommandRegistrationCallback.EVENT.register((dispatcher, buildContext, selection) -> {
			for (String cmd : new String[] {"orders", "quests", "quest", "daily", "dailies"}) {
				dispatcher.register(Commands.literal(cmd).executes(context -> {
					com.civilcraft.core.guide.Guide.used(context.getSource().getPlayerOrException(), "work orders");
					OrdersMenu.open(context.getSource().getPlayerOrException());
					return 1;
				}));
			}
		});
	}

	/** Today's order day. */
	public static long today() {
		return OrderClock.day(clock.instant(), clock.getZone());
	}

	public static long secondsLeft() {
		return OrderClock.secondsLeft(clock.instant(), clock.getZone());
	}

	/** The player's book, with today's orders posted first if the day has changed. */
	public static OrderBook book(ServerPlayer player) {
		OrderBook book = Profiles.of(player).get(BOOK);
		long today = today();
		if (book.stale(today)) {
			boolean first = book.day < 0;
			book.post(today, OrderPool.draw(progressOf(player), OrderPool.random(player.getUUID(), today, 0)));
			Profiles.of(player).markDirty();
			Txt.send(player, first
				? COLOUR + "The site has work for you. &7Three orders a day, open them with &e/orders&7."
				: COLOUR + "New work orders are up. &7Open them with &e/orders&7.");
		}
		return book;
	}

	/**
	 * Swaps an unfinished order for a different one, once a day and for a fee. Progress on the old one is lost.
	 * Returns why it could not, or null when it did.
	 */
	static @Nullable String swap(ServerPlayer player, int index) {
		OrderBook book = book(player);
		if (index < 0 || index >= book.orders.size()) {
			return "That order is not there any more.";
		}
		if (book.swapped) {
			return "You have swapped an order today already.";
		}
		if (book.orders.get(index).done()) {
			return "That order is done already.";
		}
		long fee = swapFee(player);
		if (!Coins.take(player.getUUID(), fee, Reason.WORK_ORDER, "Work order swap")) {
			return "A swap costs " + Txt.num(fee) + " coins from your purse.";
		}
		book.orders.set(index, OrderPool.replace(book.orders, index, progressOf(player), OrderPool.random(player.getUUID(), book.day, 1 + index)));
		book.swapped = true;
		Profiles.of(player).markDirty();
		Sidebar.touch(player);
		return null;
	}

	static long swapFee(ServerPlayer player) {
		return OrderMath.swapFee(PlayerLevels.level(player));
	}

	private static void checkDay() {
		for (ServerPlayer player : Tasks.server().getPlayerList().getPlayers()) {
			book(player);
		}
	}

	/** A gather the block-based targets cannot see, such as a void ore that wears a vanilla block. */
	public static void gathered(ServerPlayer player, String key) {
		progress(player, OrderKind.GATHER, key, 1, 0);
	}

	private static void progress(ServerPlayer player, OrderKind kind, String target, int amount, int copy) {
		OrderBook book = book(player);
		boolean changed = false;
		for (Order order : List.copyOf(book.orders)) {
			if (order.kind != kind || !order.target.equals(target) || order.done() || !order.countsIn(copy)) {
				continue;
			}
			changed = true;
			if (order.add(amount)) {
				finish(player, book, order);
			}
		}
		if (changed) {
			Profiles.of(player).markDirty();
			Sidebar.touch(player);
		}
	}

	private static void sold(ServerPlayer player, String itemId, int count) {
		OrderBook book = book(player);
		for (Order order : book.orders) {
			if (order.kind == OrderKind.SELL && !order.done() && count > 0) {
				KEPT.computeIfAbsent(player.getUUID(), id -> new HashSet<>()).add(itemId);
			}
		}
		progress(player, OrderKind.SELL, "goods", count, 0);
	}

	/** A sale that counted toward a sell order stays sold, or the same stack could finish the order and come back. */
	private static @Nullable String refuseReturn(ServerPlayer player, String itemId) {
		Set<String> kept = KEPT.get(player.getUUID());
		return kept != null && kept.contains(itemId) ? "Those went toward a work order. The stores keep them." : null;
	}

	private static void reach(ServerPlayer player, int copy) {
		OrderBook book = book(player);
		boolean changed = false;
		for (Order order : List.copyOf(book.orders)) {
			if (order.kind != OrderKind.DEPTH || order.done() || copy <= order.have) {
				continue;
			}
			changed = true;
			if (order.reach(copy)) {
				finish(player, book, order);
			}
		}
		if (changed) {
			Profiles.of(player).markDirty();
			Sidebar.touch(player);
		}
	}

	/** Pays a finished order. {@link Order#claim} lets this through once per order, however often it is called. */
	private static void finish(ServerPlayer player, OrderBook book, Order order) {
		if (!order.claim()) {
			return;
		}
		Profiles.of(player).markDirty();
		long paid = pay(player.getUUID(), order.coins, "Work order: " + order.title);
		book.finished++;
		book.earned += paid;
		Skill skill = Skill.byId(order.skill);
		String xpText = "";
		if (skill != null && order.xp > 0) {
			Skills.addXp(player, skill, order.xp);
			xpText = " &8| " + String.format("&#%06x", skill.color) + "+" + Txt.num(order.xp) + " " + skill.displayName + " XP";
		}
		com.civilcraft.achievements.Achievements.onDailyQuestCompleted(player);
		Txt.send(player, COLOUR + "Order done: &f" + order.title + " &8| &6+" + Txt.num(paid) + " coins" + xpText);
		Sfx.playTo(player, SoundEvents.PLAYER_LEVELUP, 0.5f, 1.6f);
		if (book.claimDay(book.day)) {
			long bonus = pay(player.getUUID(), OrderMath.dayBonus(book.orders, book.streak), "Work orders: full day");
			book.earned += bonus;
			Txt.send(player, COLOUR + "All of today's orders are done. &7Day bonus &6+" + Txt.num(bonus) + " coins&7. "
				+ "Days in a row: &f" + book.streak + "&7.");
			Sfx.risingChime(player.level(), player.position(), 4, 3, 1.0f);
		}
	}

	/** Gives the coins, or as many as the purse can still hold. Returns what was given. */
	private static long pay(UUID player, long coins, String note) {
		long amount = Math.min(coins, Math.max(0, Coins.MAX_BALANCE - Coins.purse(player)));
		if (amount > 0) {
			Coins.give(player, amount, Reason.WORK_ORDER, note);
		}
		return amount;
	}

	private static @Nullable Component sidebar(ServerPlayer player) {
		OrderBook book = book(player);
		if (book.orders.isEmpty()) {
			return null;
		}
		Order next = book.closest();
		if (next == null) {
			return Txt.of(COLOUR + "Orders &adone &8(" + Txt.time(secondsLeft()) + ")");
		}
		String name = next.name.length() > SIDEBAR_NAME ? next.name.substring(0, SIDEBAR_NAME - 1).trim() + "." : next.name;
		if (next.kind == OrderKind.DEPTH) {
			return Txt.of(COLOUR + "Order &7walk to &f" + name.toLowerCase());
		}
		return Txt.of(COLOUR + "Order &f" + Txt.compact(next.have) + "&7/&f" + Txt.compact(next.need) + " &7" + name);
	}

	/** The desk never asks for anything from the copies: what is found down there is for building with and selling. So the depth is always 0. */
	static OrderPool.Progress progressOf(ServerPlayer player) {
		return new OrderPool.Progress(PlayerLevels.level(player), 0, Skills.level(player, Skill.FISHING),
			weakest(player).id, craftables(player));
	}

	private static Skill weakest(ServerPlayer player) {
		Skill weakest = Skill.COMBAT;
		for (Skill skill : Skill.values()) {
			if (Skills.level(player, skill) < Skills.level(player, weakest)) {
				weakest = skill;
			}
		}
		return weakest;
	}

	/** Custom items this player may make at the grid from plain materials alone. */
	private static List<OrderPool.Craftable> craftables(ServerPlayer player) {
		List<OrderPool.Craftable> out = new ArrayList<>();
		Set<String> seen = new HashSet<>();
		for (Recipe recipe : Recipes.all()) {
			if (recipe.station() != Station.GRID || recipe.isUpgrade() || seen.contains(recipe.result())) {
				continue;
			}
			CustomItem item = CustomItems.find(recipe.result());
			if (item == null || !Gates.open(player, recipe)) {
				continue;
			}
			int materials = 0;
			boolean plain = true;
			for (Recipe.Ingredient ingredient : recipe.ingredients()) {
				if (!ingredient.id().startsWith("minecraft:")) {
					plain = false;
					break;
				}
				materials += ingredient.count();
			}
			if (plain && materials > 0 && materials <= MAX_MATERIALS) {
				seen.add(recipe.result());
				out.add(new OrderPool.Craftable(recipe.result(), item.name(), recipe.resultCount(), materials));
			}
		}
		return out;
	}
}
