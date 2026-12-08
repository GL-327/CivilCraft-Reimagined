package com.civilcraft.economy.auction;

import com.civilcraft.core.Perms;
import com.civilcraft.core.Tasks;
import com.civilcraft.core.config.Config;
import com.civilcraft.core.gui.Icon;
import com.civilcraft.core.gui.Menu;
import com.civilcraft.core.gui.TextInput;
import com.civilcraft.core.player.Profiles;
import com.civilcraft.core.text.Txt;
import com.civilcraft.economy.auction.Underground.Lot;
import com.civilcraft.economy.auction.Underground.Session;
import com.civilcraft.economy.market.CollectorLot;
import com.civilcraft.records.Records;
import com.civilcraft.vfx.Billboard;
import com.civilcraft.vfx.Clickable;
import com.civilcraft.vfx.FloatingItem;
import com.civilcraft.vfx.Sfx;
import com.civilcraft.vfx.Telegraph;
import com.civilcraft.world.station.Dressing;
import com.civilcraft.world.station.Station;
import com.civilcraft.world.station.StationType;
import com.civilcraft.world.station.StationTypes;
import com.civilcraft.world.station.Stations;
import com.mojang.brigadier.arguments.StringArgumentType;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.OptionalLong;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.npc.villager.VillagerProfession;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.phys.Vec3;

/**
 * The Underground Auction as players see it: the auctioneer on the stage, the lot floating above him with a live
 * billboard, the going-once and going-twice calls, the hammer, and the commands and menu for bidding. Everything
 * shown is packet-only and is removed when a lot closes, the event ends or the server stops.
 */
final class UndergroundStage implements Underground.Listener {
	private static final double HEIGHT = 3.4;
	private static final int[] SOLD_COLOURS = {0xFFD34D, 0xFF8A3D};

	/** Not in the Capitol kit and not in any town's tier table: an admin places it with /cca underground set. */
	static final StationType AUCTIONEER = StationType.of("underground_auctioneer", "&5Auctioneer")
		.npc(VillagerProfession.CLERIC)
		.settlements()
		.prompt("Bid")
		.dress((host, station) -> Dressing.label(host, 2.3, List.of(Txt.of("&5&lAuctioneer"), Txt.of("&7Underground Auction"))))
		.onUse((player, station) -> BidMenu.open(player));

	private FloatingItem item;
	private Billboard board;
	private String boardText = "";

	static void init() {
		StationTypes.register(AUCTIONEER);
		UndergroundStage stage = new UndergroundStage();
		Underground.listener = stage;
		ServerLifecycleEvents.SERVER_STOPPING.register(server -> stage.clear());
		CommandRegistrationCallback.EVENT.register((dispatcher, context, selection) -> {
			dispatcher.register(Commands.literal("bid")
				.executes(c -> {
					BidMenu.open(c.getSource().getPlayerOrException());
					return 1;
				})
				.then(Commands.argument("amount", StringArgumentType.word()).executes(c -> {
					OptionalLong amount = TextInput.parseAmount(StringArgumentType.getString(c, "amount"));
					if (amount.isEmpty()) {
						c.getSource().sendFailure(Component.literal("Enter a whole amount such as 1500, 1.5k or 2m."));
						return 0;
					}
					placeBid(c.getSource().getPlayerOrException(), amount.getAsLong());
					return 1;
				})));
			dispatcher.register(Commands.literal("cca").then(Commands.literal("underground").requires(Perms.admin())
				.then(Commands.literal("set").executes(c -> set(c.getSource())))
				.then(Commands.literal("start").executes(c -> start(c.getSource())))
				.then(Commands.literal("stop").executes(c -> stop(c.getSource())))
				.then(Commands.literal("status").executes(c -> status(c.getSource())))));
		});
	}

	static ServerLevel level() {
		Underground.State state = Underground.state();
		if (!state.placed) {
			return null;
		}
		return Tasks.server().getLevel(ResourceKey.create(Registries.DIMENSION, Identifier.parse(state.dimension)));
	}

	static Vec3 centre() {
		Underground.State state = Underground.state();
		return new Vec3(state.x + 0.5, state.y, state.z + 0.5);
	}

	static boolean inRoom(ServerPlayer player) {
		double radius = Config.get().undergroundRadius;
		return player.level() == level() && player.position().distanceToSqr(centre()) <= radius * radius;
	}

	/** Bids for a player, if they are standing in the vault. */
	static void placeBid(ServerPlayer player, long amount) {
		if (!inRoom(player)) {
			Txt.send(player, "&cYou have to stand in the vault to bid.");
			return;
		}
		String error = Underground.bid(player.getUUID(), player.getPlainTextName(), amount);
		if (error == null) {
			Records.undergroundBid(player);
		}
		Txt.send(player, error == null ? "&aBid placed: &6" + Txt.num(amount) + "&a." : "&c" + error);
	}

	private static List<ServerPlayer> room() {
		List<ServerPlayer> present = new ArrayList<>();
		for (ServerPlayer player : Tasks.server().getPlayerList().getPlayers()) {
			if (inRoom(player)) {
				present.add(player);
			}
		}
		return present;
	}

	private static void say(String text) {
		for (ServerPlayer player : room()) {
			Txt.send(player, text);
		}
	}

	@Override
	public void opened(Session session) {
		show(session);
		say("&5Lot " + session.next + "/" + session.lots.size() + "&7: &f" + session.lot.name
			+ " &7opens at &6" + Txt.num(session.bidding.startPrice) + "&7.");
		Sfx.play(level(), centre(), SoundEvents.BELL_BLOCK, 1.4f, 1.1f);
	}

	@Override
	public void bid(Session session, String who, long amount, boolean collector) {
		say((collector ? "&d" : "&f") + who + " &7bids &6" + Txt.num(amount) + "&7.");
		if (level() != null) {
			Sfx.play(level(), centre(), SoundEvents.EXPERIENCE_ORB_PICKUP, 1f, collector ? 0.8f : 1.2f);
		}
		refresh(session);
	}

	@Override
	public void call(Session session, int number) {
		ServerLevel level = level();
		if (level == null || session.bidding.currentBid <= 0) {
			return;
		}
		say(number == 1 ? "&6Going once..." : "&cGoing twice...");
		Sfx.play(level, centre(), SoundEvents.BELL_BLOCK, 1.6f, number == 1 ? 0.9f : 0.7f);
		Vec3 ring = centre().add(0, 0.1, 0);
		if (number == 1) {
			Telegraph.ring(level, ring, 2.6, 3.0, 200, 0xFFAA22);
		} else {
			Telegraph.ring(level, ring, 1.4, 1.8, 200, 0xFF3322);
		}
	}

	@Override
	public void closed(Session session, Lot lot, CollectorLot.Sale sale, String winner) {
		ServerLevel level = level();
		if (item != null) {
			item.flash(SOLD_COLOURS[winner == null ? 1 : 0]);
			item.burst();
		}
		if (level != null) {
			Sfx.impactStack(level, centre(), 1.2f);
		}
		boolean sold = winner != null;
		say(sold ? "&6SOLD! &f" + lot.name + " &7to &d" + winner + " &7for &6" + Txt.num(sale.price()) + "&7."
			: "&7Nobody wanted &f" + lot.name + "&7. It is withdrawn.");
		if (board != null) {
			setBoard(List.of(Txt.of("&5&l" + lot.name), Txt.of(sold ? "&6SOLD to &f" + winner : "&7Withdrawn"),
				Txt.of(sold ? "&7for &6" + Txt.num(sale.price()) : "")));
		}
		if (sale.player() != null) {
			ServerPlayer winnerPlayer = Tasks.server().getPlayerList().getPlayer(sale.player());
			if (winnerPlayer != null) {
				AuctionMenu.deliver(winnerPlayer);
			}
		}
	}

	@Override
	public void tick(Session session) {
		if (item == null) {
			show(session);
		}
		ServerLevel level = level();
		long left = session.remaining();
		if (level != null && left <= 30 && left > 0) {
			Sfx.circle(level, centre().add(0, 0.15, 0), 1.2 + 2.2 * left / 30.0, ParticleTypes.END_ROD, 32);
		}
		refresh(session);
	}

	@Override
	public void ended() {
		clear();
		say("&6The Underground Auction is over. Winners: collect what you won from the auction house if it did not fit your pack.");
	}

	private void show(Session session) {
		ServerLevel level = level();
		clear();
		if (level == null || session.bidding == null) {
			return;
		}
		ItemStack stack = StackCodec.decode(session.lot.item);
		item = FloatingItem.levitate(level, centre(), stack, new FloatingItem.Options(HEIGHT, 0.1, 2.4f, 300, 10));
		Clickable.attach(item.scene(), new Vec3(0, HEIGHT - 0.9, 0), 1.8f, 1.8f, (player, attack) -> BidMenu.open(player));
		List<Component> lines = lines(session);
		board = Billboard.create(level, centre().add(0, HEIGHT + 2.0, 0), 0, lines).facesViewer(true);
		boardText = text(lines);
	}

	private void refresh(Session session) {
		if (board != null && session.bidding != null) {
			setBoard(lines(session));
		}
	}

	private void setBoard(List<Component> lines) {
		String text = text(lines);
		if (!text.equals(boardText)) {
			boardText = text;
			board.setLines(lines);
		}
	}

	private static String text(List<Component> lines) {
		StringBuilder text = new StringBuilder();
		for (Component line : lines) {
			text.append(line.getString()).append('\n');
		}
		return text.toString();
	}

	private static List<Component> lines(Session session) {
		CollectorLot lot = session.bidding;
		long left = session.remaining();
		String high = lot.currentBid <= 0 ? "&7Opening bid &6" + Txt.num(lot.startPrice)
			: "&7High bid &6" + Txt.num(lot.currentBid) + " &7by &f" + leader(session);
		return List.of(
			Txt.of("&5&lLot " + session.next + "/" + session.lots.size() + " &8| &f" + session.lot.name),
			Txt.of(high),
			Txt.of("&7Next bid &6" + Txt.num(lot.minNextBid(Underground.CONFIG))),
			Txt.of((left <= 30 ? "&c" : "&e") + "Time left " + Txt.time(left)));
	}

	private static String leader(Session session) {
		CollectorLot lot = session.bidding;
		if (lot.leaderCollector != null) {
			return lot.leaderCollector;
		}
		return session.leaderName != null ? session.leaderName : Profiles.of(lot.leader).name();
	}

	void clear() {
		if (item != null) {
			item.stop();
			item = null;
		}
		if (board != null) {
			board.stop();
			board = null;
		}
		boardText = "";
	}

	private static int set(CommandSourceStack source) throws com.mojang.brigadier.exceptions.CommandSyntaxException {
		ServerPlayer player = source.getPlayerOrException();
		ServerLevel level = player.level();
		BlockPos pos = player.blockPosition();
		for (Station station : Stations.ofType(AUCTIONEER)) {
			Stations.remove(station);
		}
		if (Stations.place(AUCTIONEER, level, pos, player.getDirection(), null) == null) {
			source.sendFailure(Component.literal("Something already stands here. Pick another spot on the stage."));
			return 0;
		}
		Underground.setStage(level.dimension().identifier().toString(), pos.getX(), pos.getY(), pos.getZ());
		source.sendSuccess(() -> Component.literal("The Underground Auction stage is set here. Bidders must stand within "
			+ Config.get().undergroundRadius + " blocks."), true);
		return 1;
	}

	private static int start(CommandSourceStack source) {
		if (!Underground.placed()) {
			source.sendFailure(Component.literal("Set the stage first with /cca underground set."));
			return 0;
		}
		List<Lot> lots = UndergroundLots.draw(Underground.random);
		String error = Underground.start(lots);
		if (error != null) {
			source.sendFailure(Component.literal(error));
			return 0;
		}
		Underground.announcer.accept("&6&lThe Underground Auction is open! &7Head down to the vault beneath the Capitol market.");
		source.sendSuccess(() -> Component.literal("Started with " + lots.size() + " lots."), true);
		return 1;
	}

	private static int stop(CommandSourceStack source) {
		if (!Underground.live()) {
			source.sendFailure(Component.literal("No Underground Auction is running."));
			return 0;
		}
		Underground.abort();
		source.sendSuccess(() -> Component.literal("Stopped. The leading bid was returned."), true);
		return 1;
	}

	private static int status(CommandSourceStack source) {
		Session session = Underground.session();
		source.sendSystemMessage(Txt.of(Underground.placed() ? "&6Stage set." : "&cNo stage set."));
		if (session != null) {
			source.sendSystemMessage(Txt.of("&7Live: lot &f" + session.next + "/" + session.lots.size() + "&7, step &f" + session.step));
		} else if (Underground.upcoming() != null) {
			source.sendSystemMessage(Txt.of("&7Next: &f" + Underground.upcoming().format(DateTimeFormatter.ofPattern("EEE yyyy-MM-dd HH:mm"))));
		}
		for (Underground.Circle circle : Underground.CIRCLE) {
			source.sendSystemMessage(Txt.of("&7" + circle.name() + ": &6" + Txt.num(circle.account().balance())));
		}
		return 1;
	}

	/** Bid buttons for the lot in play. */
	static final class BidMenu extends Menu {
		private BidMenu(ServerPlayer player) {
			super(player, "&8Underground Auction", 3);
			autoRefresh(10);
		}

		static void open(ServerPlayer player) {
			new BidMenu(player).open();
		}

		@Override
		protected void draw() {
			fill(Icon.filler());
			Session session = Underground.session();
			if (session == null || session.bidding == null) {
				var next = Underground.upcoming();
				set(13, Icon.of(Items.CLOCK).name("&7Nothing is up for bid")
					.lore(next == null ? "&8No event is scheduled" : "&7Next: &f" + next.format(DateTimeFormatter.ofPattern("EEE HH:mm"))));
				closeButton(22);
				return;
			}
			CollectorLot lot = session.bidding;
			long minimum = lot.minNextBid(Underground.CONFIG);
			set(4, Icon.of(StackCodec.decode(session.lot.item)));
			set(10, Icon.of(Items.PAPER).name("&6Lot " + session.next + "/" + session.lots.size())
				.lore(lot.currentBid <= 0 ? "&7Opening bid: &6" + Txt.num(lot.startPrice) : "&7High bid: &6" + Txt.num(lot.currentBid) + " &7(" + leader(session) + ")",
					"&7Time left: &f" + Txt.time(session.remaining()), "&7You carry: &6" + Txt.num(Funds.available(player.getUUID()))));
			set(12, Icon.of(Items.GOLD_NUGGET).name("&aBid " + Txt.num(minimum)).lore("&7The lowest bid allowed"), () -> bid(minimum));
			long bolder = minimum + Math.max(1, lot.currentBid / 10);
			set(14, Icon.of(Items.GOLD_INGOT).name("&aBid " + Txt.num(bolder)).lore("&7About 10% over the high bid"), () -> bid(bolder));
			set(16, Icon.of(Items.NAME_TAG).name("&eBid another amount").lore("&7Type any amount"),
				() -> TextInput.askAmount(player, "&8Your bid", Long.toString(minimum), amount -> {
					placeBid(player, amount);
					open();
				}));
			closeButton(22);
		}

		private void bid(long amount) {
			placeBid(player, amount);
			refresh();
		}
	}
}
