package com.civilcraft.economy.auction;

import com.civilcraft.core.Tasks;
import com.civilcraft.core.text.Txt;
import com.civilcraft.world.station.NoticeBoard;
import java.time.Duration;
import java.time.Instant;
import java.time.ZonedDateTime;
import java.time.format.DateTimeFormatter;
import net.fabricmc.fabric.api.entity.event.v1.ServerPlayerEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;

/** Wires the auction house and the Underground Auction into the server. */
public final class Auctions {
	private Auctions() {
	}

	public static void init() {
		AuctionMenu.init();
		UndergroundStage.init();
		AuctionHouse.notifier = (player, text) -> {
			ServerPlayer online = Tasks.server().getPlayerList().getPlayer(player);
			if (online != null) {
				Txt.send(online, text);
			}
		};
		ServerLifecycleEvents.SERVER_STARTED.register(server -> {
			Tasks.every(20, () -> {
				AuctionHouse.settleEnded();
				Underground.tick(() -> UndergroundLots.draw(Underground.random));
			});
			Tasks.every(200, AuctionHouse::restock);
			Tasks.later(40, AuctionHouse::restock);
		});
		ServerPlayerEvents.JOIN.register(player -> Tasks.later(100, () -> {
			if (!player.hasDisconnected() && !AuctionHouse.claim(player.getUUID()).isEmpty()) {
				Txt.send(player, "&6You have coins or items waiting in the auction house. &7Use /ah.");
			}
		}));
		NoticeBoard.addLine(35, Auctions::noticeLine);
	}

	private static Component noticeLine() {
		Underground.Session session = Underground.session();
		if (session != null) {
			return Txt.of("&5Underground Auction: &aLIVE &7(lot " + Math.max(1, session.next) + "/" + session.lots.size() + ")");
		}
		ZonedDateTime next = Underground.upcoming();
		if (next == null) {
			return Txt.of("&5Underground Auction: &7closed");
		}
		long seconds = Duration.between(Instant.now(), next).getSeconds();
		return Txt.of("&5Underground Auction: &f" + next.format(DateTimeFormatter.ofPattern("EEE HH:mm")) + " &7(in " + Txt.time(seconds) + ")");
	}
}
