package com.civilcraft.settlement.caravan;

import com.civilcraft.core.Tasks;
import com.civilcraft.core.config.Config;
import com.civilcraft.economy.MarketMakerService;
import com.civilcraft.settlement.Settlement;
import com.civilcraft.settlement.Settlements;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;

/** Feeds the two stock tickers that follow settlements: Long Road Caravans (deliveries) and Hearthstone Builders (appeal). */
final class StockSignals {
	private static final int APPEAL_PERIOD_TICKS = 20 * 60 * 5;
	/** A delivery of this many coins pushes the caravan signal up by one. */
	private static final double COINS_PER_POINT = 500_000;

	private StockSignals() {
	}

	static void init() {
		ServerLifecycleEvents.SERVER_STARTED.register(server -> Tasks.every(APPEAL_PERIOD_TICKS, StockSignals::appeal));
	}

	static void delivered(long coins) {
		MarketMakerService.pulse("caravan_value", coins / COINS_PER_POINT);
	}

	private static void appeal() {
		long total = 0;
		for (Settlement settlement : Settlements.all()) {
			total += settlement.appeal == null ? 0 : settlement.appeal.total();
		}
		MarketMakerService.signal("settlement_appeal", total / (double) Math.max(1, Config.get().appealSignalBaseline));
	}
}
