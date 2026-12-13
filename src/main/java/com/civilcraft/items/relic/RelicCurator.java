package com.civilcraft.items.relic;

import com.civilcraft.core.gui.Confirm;
import com.civilcraft.core.gui.Icon;
import com.civilcraft.core.gui.Menu;
import com.civilcraft.core.text.Txt;
import java.util.List;
import com.civilcraft.economy.Coins;
import com.civilcraft.economy.Reason;
import com.civilcraft.world.station.Dressing;
import com.civilcraft.world.station.StationType;
import com.civilcraft.world.station.StationTypes;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.npc.villager.VillagerProfession;
import net.minecraft.world.item.Items;

/** The Relic Curator at the Capitol, who sells the bag's next slots once the collection tiers are there. */
final class RelicCurator {
	private static final class CuratorMenu extends Menu {
		CuratorMenu(ServerPlayer player) {
			super(player, "&8Relic Curator", 3);
		}

		@Override
		protected void draw() {
			int slots = RelicBag.slots(player);
			int tiers = Relics.collectionTiers(player);
			int slayer = Relics.bestSlayerLevel(player);
			Slots.Step next = Slots.next(slots);
			set(11, Icon.of(Items.ECHO_SHARD).name("&dYour bag: " + slots + " slots")
				.lore("&7Collection tiers: &f" + (tiers == Integer.MAX_VALUE ? "all" : Txt.num(tiers)), "&7Best bounty level: &f" + slayer));
			if (next == null) {
				set(15, Icon.of(Items.STAINED_GLASS_PANE.lime()).name("&aYour bag is full size"));
			} else if (!Slots.unlocked(next, tiers, slayer)) {
				set(15, Icon.of(Items.STAINED_GLASS_PANE.red()).name("&c" + next.slots() + " slots: not yet")
					.lore(needs(next)));
			} else {
				set(15, Icon.of(Items.EMERALD).name("&a" + next.slots() + " slots for &6" + Txt.num(next.cost())).lore(needs(next), "&eClick to buy"),
					() -> Confirm.ask(player, "&8Buy " + next.slots() + " slots", Icon.of(Items.ECHO_SHARD).name("&dBag of " + next.slots())
						.lore("&7Cost: &6" + Txt.num(next.cost())), () -> buy(next)));
			}
		}

		private String needs(Slots.Step step) {
			return "&7Needs " + step.collectionTiers() + " collection tiers" + (step.slayerLevel() > 0 ? " and bounty level " + step.slayerLevel() : "")
				+ ", &6" + Txt.num(step.cost()) + " coins";
		}

		private void buy(Slots.Step step) {
			boolean current = step.equals(Slots.next(RelicBag.slots(player)));
			if (!current || !Slots.unlocked(step, Relics.collectionTiers(player), Relics.bestSlayerLevel(player))) {
				Txt.actionBar(player, "&cThat step is not available");
			} else if (Coins.take(player.getUUID(), step.cost(), Reason.RELIC_BAG, "Relic bag " + step.slots() + " slots")) {
				RelicBag.growTo(player, step.slots());
				Txt.send(player, "&dRelic Curator &8| &7Your bag now holds &f" + step.slots() + " &7relics.");
			} else {
				Txt.actionBar(player, "&cYou need " + Txt.num(step.cost()) + " coins in your purse");
			}
			open();
		}
	}

	private RelicCurator() {
	}

	static void open(ServerPlayer player) {
		new CuratorMenu(player).open();
	}

	static void init() {
		StationTypes.register(StationType.of("relic_curator", "&dRelic Curator")
			.npc(VillagerProfession.CARTOGRAPHER)
			.prompt("Buy bag slots")
			.dress((host, station) -> Dressing.label(host, 2.5, List.of(Txt.of("&dRelic Curator"), Txt.of("&8Evidence Locker"))))
			.onUse((player, station) -> new CuratorMenu(player).open()));
	}
}
