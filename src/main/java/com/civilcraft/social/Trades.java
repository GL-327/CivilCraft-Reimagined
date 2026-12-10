package com.civilcraft.social;

import com.civilcraft.CivilCraft;
import com.civilcraft.core.Tasks;
import com.civilcraft.core.text.Txt;
import com.civilcraft.economy.Coins;
import com.civilcraft.economy.Reason;
import com.civilcraft.items.CustomItems;
import com.civilcraft.vfx.Sfx;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import net.fabricmc.fabric.api.entity.event.v1.ServerEntityLevelChangeEvents;
import net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents;
import net.fabricmc.fabric.api.entity.event.v1.ServerPlayerEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.ClickEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.HoverEvent;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.Container;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.storage.LevelResource;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/**
 * Hand-overs between two people standing close together: requests, the live deals, and everything that ends one early.
 *
 * <p>A deal is called off, and every item goes back to its owner, when either person closes the menu, leaves, dies, is moved
 * to another world, is teleported, walks too far off, or the server stops. Goods that do not fit back into an inventory are
 * held for their owner (see {@link TradeVault}) and never dropped. Coins are never held by the deal: they move through the
 * purses and the ledger at the swap, and only if both purses still hold what was offered.
 */
public final class Trades {
	/** How close two people must stand to start a deal. */
	static final double REACH = 16;
	/** How far apart they may drift while it is open. */
	static final double LEASH = 24;
	/** Moving further than this within one tick is a teleport. */
	static final double JUMP = 8;
	static final int REQUEST_TICKS = 20 * 60;
	static final Deal.Purse PURSE = new Deal.Purse() {
		@Override
		public long balance(UUID player) {
			return Coins.purse(player);
		}

		@Override
		public boolean transfer(UUID from, UUID to, long amount, String note) {
			return Coins.transfer(from, to, amount, Reason.PAY, note);
		}
	};

	record Request(UUID from, UUID to, String fromName, long expires) {
	}

	/** A deal with the people, menus and places attached to it. */
	static final class Live {
		final Deal deal;
		final String[] names;
		final TradeMenu[] menus = new TradeMenu[2];
		final ResourceKey<Level> level;
		final Vec3[] last = new Vec3[2];
		long shown = -1;

		Live(Deal deal, String[] names, ResourceKey<Level> level) {
			this.deal = deal;
			this.names = names;
			this.level = level;
		}
	}

	private static final Map<UUID, Live> BY_PLAYER = new HashMap<>();
	private static final List<Request> REQUESTS = new ArrayList<>();
	private static int nextId = 1;

	private Trades() {
	}

	public static void init() {
		TradeCommand.init();
		ServerLifecycleEvents.SERVER_STARTED.register(server -> {
			nextId = 1;
			TradeVault.recover();
			Tasks.every(1, Trades::tick);
		});
		ServerLifecycleEvents.SERVER_STOPPING.register(server -> {
			for (Live live : lives()) {
				end(live, "&7The hand-over was called off. The server is stopping.", Set.of());
			}
			REQUESTS.clear();
		});
		// Runs before the game saves the leaving player, so what goes back into their inventory is saved with it.
		ServerPlayerEvents.LEAVE.register(player -> {
			REQUESTS.removeIf(request -> request.from().equals(player.getUUID()) || request.to().equals(player.getUUID()));
			Live live = BY_PLAYER.get(player.getUUID());
			if (live != null) {
				end(live, "&7" + player.getPlainTextName() + " left. The hand-over was called off.", Set.of());
				// The game writes inventories straight after this, so the record of open deals must match them now.
				Tasks.server().getPlayerList().saveAll();
				TradeVault.saveNow();
			}
		});
		ServerPlayerEvents.JOIN.register(Trades::deliverHeld);
		ServerPlayerEvents.AFTER_RESPAWN.register((oldPlayer, newPlayer, alive) -> deliverHeld(newPlayer));
		// Before death drops anything: the goods go back into the inventory and share its fate like everything else in it.
		ServerLivingEntityEvents.ALLOW_DEATH.register((entity, source, amount) -> {
			if (entity instanceof ServerPlayer player && BY_PLAYER.get(player.getUUID()) instanceof Live live) {
				end(live, "&7" + player.getPlainTextName() + " was reatomised. The hand-over was called off.", Set.of());
			}
			return true;
		});
		ServerEntityLevelChangeEvents.AFTER_PLAYER_CHANGE_LEVEL.register((player, from, to) -> {
			if (BY_PLAYER.get(player.getUUID()) instanceof Live live) {
				end(live, "&7" + player.getPlainTextName() + " went to another world. The hand-over was called off.", Set.of());
			}
		});
	}

	// ------------------------------------------------------------------ requests

	static int request(ServerPlayer from, ServerPlayer to) {
		String why = blocker(from, to);
		if (why != null) {
			fail(from, why);
			return 0;
		}
		long now = Tasks.tick();
		REQUESTS.removeIf(request -> request.expires() <= now);
		Request back = find(to.getUUID(), from.getUUID());
		if (back != null) {
			// They had already asked: asking back is a yes.
			REQUESTS.remove(back);
			start(to, from);
			return 1;
		}
		if (find(from.getUUID(), to.getUUID()) != null) {
			fail(from, "You already asked " + to.getPlainTextName() + ". Wait for an answer.");
			return 0;
		}
		REQUESTS.add(new Request(from.getUUID(), to.getUUID(), from.getPlainTextName(), now + REQUEST_TICKS));
		String name = from.getPlainTextName();
		Component accept = Txt.of("&a&l[Accept]").copy().withStyle(style -> style
			.withClickEvent(new ClickEvent.RunCommand("/trade accept " + name))
			.withHoverEvent(new HoverEvent.ShowText(Txt.of("&7Open the trade with &f" + name))));
		Component decline = Txt.of("&c[Decline]").copy().withStyle(style -> style
			.withClickEvent(new ClickEvent.RunCommand("/trade deny " + name))
			.withHoverEvent(new HoverEvent.ShowText(Txt.of("&7Say no to &f" + name))));
		to.sendSystemMessage(Component.empty().append(Txt.PREFIX).append(Txt.of("&f" + name + " &7wants to trade with you. "))
			.append(accept).append(Txt.of(" ")).append(decline));
		Txt.send(from, "&7You asked &f" + to.getPlainTextName() + " &7to trade. The request stands for a minute.");
		Sfx.play(to.level(), to.position(), SoundEvents.EXPERIENCE_ORB_PICKUP, 0.5f, 1.8f);
		return 1;
	}

	static int accept(ServerPlayer to, @Nullable ServerPlayer from) {
		long now = Tasks.tick();
		REQUESTS.removeIf(request -> request.expires() <= now);
		Request request = from != null ? find(from.getUUID(), to.getUUID()) : latestTo(to.getUUID());
		if (request == null) {
			fail(to, from != null ? from.getPlainTextName() + " has not asked you to trade, or the request ran out." : "Nobody has asked you to trade.");
			return 0;
		}
		ServerPlayer asker = Tasks.server().getPlayerList().getPlayer(request.from());
		REQUESTS.remove(request);
		if (asker == null) {
			fail(to, request.fromName() + " is no longer here.");
			return 0;
		}
		String why = blocker(to, asker);
		if (why != null) {
			fail(to, why);
			return 0;
		}
		start(asker, to);
		return 1;
	}

	static int deny(ServerPlayer to, @Nullable ServerPlayer from) {
		Request request = from != null ? find(from.getUUID(), to.getUUID()) : latestTo(to.getUUID());
		if (request == null) {
			fail(to, "There is no request to turn down.");
			return 0;
		}
		REQUESTS.remove(request);
		Txt.send(to, "&7You turned down &f" + request.fromName() + "&7.");
		ServerPlayer asker = Tasks.server().getPlayerList().getPlayer(request.from());
		if (asker != null) {
			Txt.send(asker, "&f" + to.getPlainTextName() + " &7does not want to trade right now.");
		}
		return 1;
	}

	static int cancel(ServerPlayer player) {
		Live live = BY_PLAYER.get(player.getUUID());
		if (live == null) {
			int before = REQUESTS.size();
			REQUESTS.removeIf(request -> request.from().equals(player.getUUID()));
			if (REQUESTS.size() == before) {
				fail(player, "You are not trading with anyone.");
				return 0;
			}
			Txt.send(player, "&7Your trade requests were taken back.");
			return 1;
		}
		end(live, "&7" + player.getPlainTextName() + " called off the hand-over.", Set.of());
		return 1;
	}

	static int returns(ServerPlayer player) {
		int before = TradeVault.heldCount(player.getUUID());
		if (before == 0) {
			Txt.send(player, "&7Nothing from a trade is held for you.");
			return 0;
		}
		int left = TradeVault.deliver(player);
		if (left == 0) {
			Txt.send(player, "&aEverything held for you from trades is back in your inventory.");
		} else {
			Txt.send(player, "&e" + (before - left) + " of " + before + " stacks came back. Make room for the other " + left + " and run &f/trade returns &eagain.");
		}
		return 1;
	}

	/** Why these two cannot start a deal, or null. */
	private static @Nullable String blocker(ServerPlayer self, ServerPlayer other) {
		if (self == other || self.getUUID().equals(other.getUUID())) {
			return "You cannot trade with yourself.";
		}
		if (self.isSpectator() || other.isSpectator()) {
			return "Spectators cannot trade.";
		}
		if (BY_PLAYER.containsKey(self.getUUID())) {
			return "Finish the trade you are in first.";
		}
		if (BY_PLAYER.containsKey(other.getUUID())) {
			return other.getPlainTextName() + " is already trading with someone.";
		}
		if (self.level() != other.level() || self.position().distanceTo(other.position()) > REACH) {
			return "Stand within " + (int) REACH + " blocks of " + other.getPlainTextName() + " to trade.";
		}
		if (!self.isAlive() || !other.isAlive()) {
			return "Nobody can trade right now.";
		}
		return null;
	}

	private static @Nullable Request find(UUID from, UUID to) {
		long now = Tasks.tick();
		for (Request request : REQUESTS) {
			if (request.from().equals(from) && request.to().equals(to) && request.expires() > now) {
				return request;
			}
		}
		return null;
	}

	private static @Nullable Request latestTo(UUID to) {
		Request latest = null;
		for (Request request : REQUESTS) {
			if (request.to().equals(to) && (latest == null || request.expires() > latest.expires())) {
				latest = request;
			}
		}
		return latest;
	}

	// ------------------------------------------------------------------ live deals

	private static void start(ServerPlayer a, ServerPlayer b) {
		REQUESTS.removeIf(request -> request.from().equals(a.getUUID()) || request.from().equals(b.getUUID()));
		Deal deal = new Deal(nextId++, a.getUUID(), b.getUUID());
		Live live = new Live(deal, new String[] {a.getPlainTextName(), b.getPlainTextName()}, a.level().dimension());
		BY_PLAYER.put(a.getUUID(), live);
		BY_PLAYER.put(b.getUUID(), live);
		live.last[0] = a.position();
		live.last[1] = b.position();
		TradeVault.mirror(deal);
		live.menus[0] = new TradeMenu(a, live, 0);
		live.menus[1] = new TradeMenu(b, live, 1);
		live.menus[0].open();
		live.menus[1].open();
		live.shown = deal.version();
		Sfx.play(a.level(), a.position().add(b.position()).scale(0.5), SoundEvents.ARMOR_EQUIP_LEATHER.value(), 0.8f, 1.2f);
	}

	@Nullable
	static Live of(UUID player) {
		return BY_PLAYER.get(player);
	}

	/** A click on a stack in the viewer's own inventory: the whole stack goes into their half. */
	static void offer(ServerPlayer player, Live live, int side, int inventorySlot) {
		if (!live.deal.live() || inventorySlot < 0 || inventorySlot >= Inventory.INVENTORY_SIZE) {
			return;
		}
		int moved = live.deal.offer(side, player.getInventory(), inventorySlot, Tasks.tick());
		if (moved == 0 && !player.getInventory().getItem(inventorySlot).isEmpty()) {
			Txt.actionBar(player, "&cYour half is full.");
		}
		changed(live);
	}

	/** A click on one of the viewer's own goods: it goes back into their inventory as far as it fits. */
	static void withdraw(ServerPlayer player, Live live, int side, int goodsSlot) {
		int moved = live.deal.withdraw(side, goodsSlot, player.getInventory(), 0, Inventory.INVENTORY_SIZE, Tasks.tick());
		if (moved == 0 && !live.deal.shown(side, goodsSlot).isEmpty()) {
			Txt.actionBar(player, "&cNo room in your inventory.");
		}
		changed(live);
	}

	static void setCoins(ServerPlayer player, Live live, int side, long coins) {
		long purse = Coins.purse(player.getUUID());
		long wanted = Math.clamp(coins, 0, purse);
		if (coins > purse) {
			Txt.actionBar(player, "&cYou hold &6" + Txt.num(purse) + " &ccoins.");
		}
		live.deal.setCoins(side, wanted, Tasks.tick());
		changed(live);
	}

	static void sign(ServerPlayer player, Live live, int side) {
		if (live.deal.signed(side)) {
			live.deal.unsign(side);
			changed(live);
			return;
		}
		Deal.Result result = live.deal.sign(side, Tasks.tick(), PURSE);
		if (!result.done()) {
			Txt.actionBar(player, switch (result.problem()) {
				case TOO_SOON -> "&eSomething just changed. Look it over first.";
				case EMPTY -> "&eThere is nothing in the trade yet.";
				case SHORT -> "&cYou do not hold the coins you put in.";
				default -> "&cYou cannot sign right now.";
			});
			return;
		}
		Sfx.play(player.level(), player.position(), SoundEvents.VILLAGER_WORK_CARTOGRAPHER, 0.7f, 1.2f);
		changed(live);
	}

	/** Mirrors the deal to disk and redraws both menus if anything changed since they were last drawn. */
	private static void changed(Live live) {
		if (live.shown == live.deal.version() || !live.deal.live()) {
			return;
		}
		live.shown = live.deal.version();
		TradeVault.mirror(live.deal);
		for (TradeMenu menu : live.menus) {
			if (menu != null && menu.isOpen()) {
				menu.refresh();
			}
		}
	}

	/** Called by a menu that was closed or replaced while its deal was still open. */
	static void menuGone(Live live, ServerPlayer player) {
		if (BY_PLAYER.get(player.getUUID()) == live && live.deal.live()) {
			end(live, "&7" + player.getPlainTextName() + " closed the trade. Everything went back.", Set.of());
		}
	}

	private static List<Live> lives() {
		List<Live> out = new ArrayList<>();
		for (Live live : BY_PLAYER.values()) {
			if (!out.contains(live)) {
				out.add(live);
			}
		}
		return out;
	}

	private static void tick() {
		if (BY_PLAYER.isEmpty()) {
			if (!REQUESTS.isEmpty() && Tasks.tick() % 20 == 0) {
				long now = Tasks.tick();
				REQUESTS.removeIf(request -> request.expires() <= now);
			}
			return;
		}
		for (Live live : lives()) {
			if (!check(live)) {
				continue;
			}
			Deal deal = live.deal;
			boolean due = deal.tick();
			if (due) {
				complete(live);
			} else if (deal.countdown() > 0 && deal.countdown() % 20 == 0) {
				for (TradeMenu menu : live.menus) {
					menu.refresh();
					ServerPlayer viewer = menu.getPlayer();
					Sfx.play(viewer.level(), viewer.position(), SoundEvents.EXPERIENCE_ORB_PICKUP, 0.35f, 0.9f + 0.2f * (3 - deal.countdown() / 20));
				}
			}
		}
	}

	/** False if the deal had to end: someone gone, dead, moved to another world, teleported or too far off. */
	private static boolean check(Live live) {
		ServerPlayer[] players = new ServerPlayer[2];
		for (int side = 0; side < 2; side++) {
			ServerPlayer player = Tasks.server().getPlayerList().getPlayer(live.deal.player(side));
			String name = live.names[side];
			if (player == null || player.hasDisconnected()) {
				end(live, "&7" + name + " left. The hand-over was called off.", Set.of());
				return false;
			}
			if (player.isDeadOrDying() || player.isRemoved()) {
				// Too late to put anything back into an inventory the death has already dropped: hold it for after the respawn.
				end(live, "&7" + name + " was reatomised. The hand-over was called off.", Set.of(player.getUUID()));
				return false;
			}
			if (player.level().dimension() != live.level) {
				end(live, "&7" + name + " went to another world. The hand-over was called off.", Set.of());
				return false;
			}
			if (live.last[side] != null && player.position().distanceToSqr(live.last[side]) > JUMP * JUMP) {
				end(live, "&7" + name + " was moved away. The hand-over was called off.", Set.of());
				return false;
			}
			live.last[side] = player.position();
			TradeMenu menu = live.menus[side];
			if (menu == null || !menu.isOpen() || player.containerMenu == player.inventoryMenu) {
				end(live, "&7" + name + " closed the trade. Everything went back.", Set.of());
				return false;
			}
			players[side] = player;
		}
		if (players[0].position().distanceTo(players[1].position()) > LEASH) {
			end(live, "&7You moved too far apart. The hand-over was called off.", Set.of());
			return false;
		}
		return true;
	}

	/** The countdown ran out: swap in one step, or say why not and wait for both to sign again. */
	private static void complete(Live live) {
		Deal deal = live.deal;
		ServerPlayer a = Tasks.server().getPlayerList().getPlayer(deal.player(0));
		ServerPlayer b = Tasks.server().getPlayerList().getPlayer(deal.player(1));
		if (a == null || b == null) {
			end(live, "&7Someone left. The hand-over was called off.", Set.of());
			return;
		}
		List<ItemStack> fromA = deal.goods(0), fromB = deal.goods(1);
		long coinsA = deal.coins(0), coinsB = deal.coins(1);
		String note = "Trade #" + deal.id() + " between " + live.names[0] + " and " + live.names[1];
		Deal.Result result = deal.swap(new Container[] {a.getInventory(), b.getInventory()}, 0, Inventory.INVENTORY_SIZE, PURSE, note);
		if (!result.done()) {
			ServerPlayer[] players = {a, b};
			for (int side = 0; side < 2; side++) {
				boolean mine = result.side() == side;
				String other = live.names[1 - side];
				String who = live.names[result.side() < 0 ? 0 : result.side()];
				fail(players[side], switch (result.problem()) {
					case SHORT -> mine ? "Your purse no longer holds the coins you put in. Change the amount and sign again."
						: who + " no longer holds the coins they put in. Both of you need to sign again.";
					case NO_ROOM -> mine ? "You have no room for what " + other + " is giving you. Make room and sign again."
						: who + " has no room for your goods. Both of you need to sign again.";
					case COINS_FAILED -> "The coins could not move. Check both purses and sign again.";
					default -> "The trade could not finish. Sign again.";
				});
			}
			changed(live);
			return;
		}
		ServerPlayer[] players = {a, b};
		for (int side = 0; side < 2; side++) {
			List<ItemStack> spill = result.overflow().get(side);
			if (!spill.isEmpty()) {
				// Room was checked a moment ago on the same tick. If this ever happens, the goods are held, never dropped.
				CivilCraft.LOGGER.error("Trade {} could not place {} stacks for {}; they are held", deal.id(), spill.size(), live.names[side]);
				TradeVault.hold(deal.player(side), spill);
			}
		}
		record(live, fromA, coinsA, fromB, coinsB);
		forget(live);
		for (int side = 0; side < 2; side++) {
			ServerPlayer player = players[side];
			String got = summary(side == 0 ? fromB : fromA, side == 0 ? coinsB : coinsA);
			Txt.send(player, "&aTrade done with &f" + live.names[1 - side] + "&a. You received " + got + "&a.");
			Sfx.play(player.level(), player.position(), SoundEvents.PLAYER_LEVELUP, 0.6f, 1.4f);
			player.level().sendParticles(ParticleTypes.HAPPY_VILLAGER, player.getX(), player.getY() + 1.2, player.getZ(), 10, 0.4, 0.5, 0.4, 0.02);
		}
		closeMenus(live);
	}

	/**
	 * Ends a live deal and gives every item back. People in {@code hold} cannot take goods right now, so theirs are held for
	 * them. Everyone else gets theirs back in their inventory, and what does not fit is held too.
	 */
	private static void end(Live live, String message, Set<UUID> hold) {
		if (BY_PLAYER.get(live.deal.player(0)) != live && BY_PLAYER.get(live.deal.player(1)) != live) {
			return;
		}
		forget(live);
		Deal deal = live.deal;
		for (int side = 0; side < 2; side++) {
			UUID id = deal.player(side);
			ServerPlayer player = Tasks.server().getPlayerList().getPlayer(id);
			List<ItemStack> rest = player == null || hold.contains(id) ? deal.takeOut(side)
				: deal.handBack(side, player.getInventory(), 0, Inventory.INVENTORY_SIZE);
			TradeVault.hold(id, rest);
			if (player != null) {
				Txt.send(player, message);
				if (!rest.isEmpty()) {
					Txt.send(player, "&eSome of your goods did not fit. They are held for you. Make room and run &f/trade returns&e.");
				}
				Sfx.play(player.level(), player.position(), SoundEvents.VILLAGER_NO, 0.5f, 1f);
			}
		}
		closeMenus(live);
	}

	private static void forget(Live live) {
		BY_PLAYER.remove(live.deal.player(0), live);
		BY_PLAYER.remove(live.deal.player(1), live);
		TradeVault.forget(live.deal);
	}

	private static void closeMenus(Live live) {
		for (TradeMenu menu : live.menus) {
			if (menu != null) {
				menu.end();
			}
		}
	}

	private static void deliverHeld(ServerPlayer player) {
		if (TradeVault.heldCount(player.getUUID()) == 0) {
			return;
		}
		int left = TradeVault.deliver(player);
		Txt.send(player, left == 0 ? "&aGoods held for you from an earlier trade are back in your inventory."
			: "&eSome goods from an earlier trade are still held for you. Make room and run &f/trade returns&e.");
	}

	// ------------------------------------------------------------------ the record

	/** One line per finished trade in the server log and in {@code civilcraft/trades/<date>.log}. */
	private static void record(Live live, List<ItemStack> fromA, long coinsA, List<ItemStack> fromB, long coinsB) {
		Deal deal = live.deal;
		String line = LocalTime.now().truncatedTo(ChronoUnit.SECONDS) + " #" + deal.id()
			+ " " + live.names[0] + " (" + deal.player(0) + ") gave " + describe(fromA) + " and " + coinsA + " coins;"
			+ " " + live.names[1] + " (" + deal.player(1) + ") gave " + describe(fromB) + " and " + coinsB + " coins";
		CivilCraft.LOGGER.info("Trade {}", line);
		try {
			Path folder = Tasks.server().getWorldPath(LevelResource.ROOT).resolve("civilcraft").resolve("trades");
			Files.createDirectories(folder);
			Files.writeString(folder.resolve(LocalDate.now() + ".log"), line + System.lineSeparator(), StandardCharsets.UTF_8,
				StandardOpenOption.CREATE, StandardOpenOption.APPEND);
		} catch (IOException error) {
			CivilCraft.LOGGER.error("Could not write the trade record", error);
		}
	}

	static String describe(List<ItemStack> stacks) {
		if (stacks.isEmpty()) {
			return "[]";
		}
		List<String> parts = new ArrayList<>();
		for (ItemStack stack : stacks) {
			String id = CustomItems.idOf(stack);
			if (id == null) {
				id = BuiltInRegistries.ITEM.getKey(stack.getItem()).toString();
			}
			parts.add(id + " x" + stack.getCount() + " \"" + stack.getHoverName().getString() + "\"");
		}
		return parts.toString();
	}

	private static String summary(List<ItemStack> stacks, long coins) {
		Map<String, Integer> counts = new HashMap<>();
		for (ItemStack stack : stacks) {
			counts.merge(stack.getHoverName().getString(), stack.getCount(), Integer::sum);
		}
		List<String> parts = new ArrayList<>();
		for (Iterator<Map.Entry<String, Integer>> it = counts.entrySet().iterator(); it.hasNext() && parts.size() < 4; ) {
			Map.Entry<String, Integer> entry = it.next();
			parts.add("&f" + entry.getValue() + "x " + entry.getKey());
		}
		if (counts.size() > 4) {
			parts.add("&7and " + (counts.size() - 4) + " more");
		}
		if (coins > 0) {
			parts.add("&6" + Txt.num(coins) + " coins");
		}
		return parts.isEmpty() ? "&7nothing" : String.join("&7, ", parts);
	}

	private static void fail(ServerPlayer player, String why) {
		Txt.send(player, "&c" + why);
		Sfx.play(player.level(), player.position(), SoundEvents.VILLAGER_NO, 0.5f, 1f);
	}
}
