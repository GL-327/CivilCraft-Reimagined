package com.civilcraft.settlement.war;

import com.civilcraft.core.gui.Confirm;
import com.civilcraft.core.gui.Icon;
import com.civilcraft.core.gui.PagedMenu;
import com.civilcraft.core.text.Txt;
import com.civilcraft.settlement.Settlement;
import com.civilcraft.settlement.Settlements;
import com.civilcraft.settlement.Tiers;
import eu.pb4.sgui.api.ClickType;
import java.util.Comparator;
import java.util.List;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.item.Items;

/** Every other settlement, with the reason it cannot be attacked or what the war would cost. */
final class TargetMenu extends PagedMenu<Settlement> {
	private final Settlement attacker;

	private TargetMenu(ServerPlayer player, Settlement attacker) {
		super(player, "&8Declare war on...", 5);
		this.attacker = attacker;
	}

	static void open(ServerPlayer player, Settlement attacker) {
		new TargetMenu(player, attacker).open();
	}

	@Override
	protected List<Settlement> entries() {
		return Settlements.all().stream().filter(other -> other != attacker).sorted(Comparator.comparingInt((Settlement other) -> -other.tier)).toList();
	}

	private String problem(Settlement target) {
		return WarRules.declareProblem(attacker.tier, target.tier, Wars.of(attacker) != null, Wars.of(target) != null,
			attacker.declareAfter, target.shieldUntil, Settlements.treasury(attacker).balance(), System.currentTimeMillis());
	}

	@Override
	protected Icon icon(Settlement target) {
		String problem = problem(target);
		Icon icon = Icon.of(Items.BANNER.pick(DyeColor.byName(target.color, DyeColor.WHITE))).name("&f" + target.name).lore(
			"&7" + Tiers.of(target.tier).name() + ", " + target.members.size() + " members",
			problem == null ? "&cCosts " + Txt.num(WarRules.cost(attacker.tier)) + " coins" : "&8" + problem,
			"", problem == null ? "&aClick to declare" : "&8Not possible now");
		return problem == null ? icon.glint() : icon;
	}

	@Override
	protected void clicked(Settlement target, ClickType click) {
		String problem = problem(target);
		if (problem != null) {
			Txt.send(player, "&c" + problem);
			return;
		}
		Confirm.ask(player, "&4War on " + target.name + "?", Icon.of(Items.NETHERITE_SWORD).name("&cDeclare war on " + target.name)
			.lore("&7Costs &6" + Txt.num(WarRules.cost(attacker.tier)) + " &7from the treasury,", "&7gone for good. The sieges begin in 48 hours."), () -> {
			String refused = Wars.declare(player, attacker, target);
			Txt.send(player, refused == null ? "&cWar declared." : "&c" + refused);
		});
	}
}
