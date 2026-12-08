package com.civilcraft.politics.crisis;

import com.civilcraft.core.gui.Confirm;
import com.civilcraft.core.gui.Icon;
import com.civilcraft.core.gui.Menu;
import com.civilcraft.core.text.Txt;
import com.civilcraft.economy.Treasury;
import com.civilcraft.economy.stocks.Stocks;
import com.civilcraft.economy.stocks.Stocks.Position;
import com.civilcraft.politics.Government;
import com.civilcraft.politics.crisis.CrisisType.Response;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;

/** The crisis page of the government menu: what is happening, what each response costs, and the choice for the Chair. */
public final class CrisisMenu extends Menu {
	private static final int[] RESPONSE_SLOTS = {11, 13, 15};

	public CrisisMenu(ServerPlayer player) {
		super(player, "&8Crisis", 4);
		autoRefresh(40);
	}

	@Override
	protected void draw() {
		border(Icon.filler());
		CrisisEngine engine = Crises.engine();
		CrisisType type = Crises.active();
		boolean ruler = player.getUUID().equals(Government.ruler());
		if (engine == null || type == null) {
			set(13, Icon.of(Items.BELL).name("&aNo crisis").lore("&7The nation is calm."));
		} else {
			long now = System.currentTimeMillis();
			set(4, Icon.of(icon(type)).name(type.colour + type.title).lore("&7" + type.about, "&7" + Crises.status()).glint());
			boolean open = engine.undecided();
			for (int i = 0; i < type.responses.size(); i++) {
				int index = i;
				Response response = type.responses.get(i);
				boolean chosen = engine.state().response == i;
				Icon icon = Icon.of(chosen ? Items.EMERALD : open ? Items.PAPER : Items.FLINT).name("&6" + response.name())
					.lore("&7" + response.about(), response.cost() > 0 ? "&7Costs &6" + Txt.num(response.cost()) + " &7from the Treasury" : "&7Costs nothing");
				if (chosen) {
					icon.lore("&aChosen" + (engine.state().defaulted ? " by default" : "")).glint();
				} else if (open && ruler) {
					icon.lore("&eClick to choose");
				} else if (open) {
					icon.lore("&7The Chair has " + Txt.time(engine.decisionLeft(now) / 1000) + " to choose");
				}
				if (open && ruler) {
					set(RESPONSE_SLOTS[i], icon, () -> Confirm.ask(player, "&8" + response.name(), Icon.of(Items.PAPER).name("&6" + response.name())
						.lore("&7" + response.about(), "&7Paid from the Treasury, once"), () -> {
							String problem = Crises.respond(player.getUUID(), index);
							player.sendSystemMessage(Txt.of(problem != null ? "&c" + problem : "&aThe response is chosen."));
							open();
						}));
				} else {
					set(RESPONSE_SLOTS[i], icon);
				}
			}
		}
		portfolio(ruler);
		backButton(27);
		closeButton(35);
	}

	private static Item icon(CrisisType type) {
		return switch (type) {
			case BLIGHT -> Items.WHEAT;
			case RIFT_SURGE -> Items.ENDER_EYE;
			case MARKET_PANIC -> Items.GOLD_INGOT;
			case NIGHT_OF_THE_RESTLESS -> Items.ROTTEN_FLESH;
			case HEATWAVE -> Items.BLAZE_POWDER;
			case BANDIT_KINGS -> Items.IRON_AXE;
		};
	}

	/** What a Treasury Backstop bought: the Chair can sell it back whenever the brokers will take it. */
	private void portfolio(boolean ruler) {
		int shares = 0;
		for (Position position : Stocks.positions(Stocks.TREASURY).values()) {
			shares += position.shares;
		}
		if (shares == 0) {
			return;
		}
		Icon icon = Icon.of(Items.CHEST).name("&6Treasury shares").lore("&7The Treasury holds &f" + Txt.num(shares) + " &7shares from a backstop",
			"&7Treasury &6" + Txt.num(Treasury.national().balance()));
		if (ruler) {
			set(31, icon.lore("&eClick to sell them"), () -> Confirm.ask(player, "&8Sell shares", Icon.of(Items.CHEST).name("&6Sell the Treasury's shares"), () -> {
				// The office may have changed hands while this dialog was open.
				if (!player.getUUID().equals(Government.ruler())) {
					player.sendSystemMessage(Txt.of("&cYou no longer hold the office that can sell these."));
					return;
				}
				long coins = Stocks.sellForTreasury();
				player.sendSystemMessage(Txt.of(coins > 0 ? "&aThe Treasury received " + Txt.num(coins) + " coins." : "&cThe brokers cannot buy any today."));
				open();
			}));
		} else {
			set(31, icon);
		}
	}
}
