package com.civilcraft.settlement;

import com.civilcraft.core.gui.Icon;
import com.civilcraft.core.gui.PagedMenu;
import java.util.List;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;

/** Each citizen with their job, perk and where they live and work. */
final class CitizensMenu extends PagedMenu<Citizen> {
	private final Settlement settlement;

	private CitizensMenu(ServerPlayer player, Settlement settlement) {
		super(player, "&8Citizens of " + settlement.name, 4);
		this.settlement = settlement;
	}

	static void open(ServerPlayer player, Settlement settlement) {
		new CitizensMenu(player, settlement).open();
	}

	@Override
	protected List<Citizen> entries() {
		return settlement.citizens;
	}

	@Override
	protected Icon icon(Citizen citizen) {
		Item block = BuiltInRegistries.ITEM.getOptional(Identifier.parse(citizen.job.block)).orElse(Items.PAPER);
		return Icon.of(block).name("&e" + citizen.name + " &7the " + citizen.job.label).lore(
			"&7Lives at &f" + Settlements.pos(citizen.home).toShortString(),
			"&7Works at &f" + Settlements.pos(citizen.work).toShortString(),
			"&7" + citizen.job.label + "s together: " + citizen.job.perkText(citizen.job.total(Citizens.count(settlement.citizens, citizen.job))),
			settlement.producing() ? "&7Makes &f" + Tiers.goodsPerCitizen(settlement.tier) + " &7Trade Goods a day" : "&cNot working: upkeep unpaid");
	}
}
