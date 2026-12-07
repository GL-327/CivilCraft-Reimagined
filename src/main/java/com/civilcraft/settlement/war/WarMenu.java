package com.civilcraft.settlement.war;

import com.civilcraft.core.gui.Confirm;
import com.civilcraft.core.gui.Icon;
import com.civilcraft.core.gui.Menu;
import com.civilcraft.core.text.Txt;
import com.civilcraft.politics.Government;
import com.civilcraft.settlement.Role;
import com.civilcraft.settlement.Settlement;
import com.civilcraft.settlement.Settlements;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.Items;
import org.jspecify.annotations.Nullable;

/** The war page of a Town Board: declaring, the siege windows, allies, and the Judge's ruling. Everyone may look. */
public final class WarMenu extends Menu {
	private final Settlement settlement;

	private WarMenu(ServerPlayer player, Settlement settlement) {
		super(player, "&8War", 5);
		this.settlement = settlement;
		autoRefresh(40);
	}

	public static void open(ServerPlayer player, Settlement settlement) {
		new WarMenu(player, settlement).open();
	}

	@Override
	protected void draw() {
		border(Icon.filler());
		backButton(36);
		War war = Wars.of(settlement);
		Role role = settlement.role(player.getUUID());
		if (war == null) {
			noWar(role);
			return;
		}
		Settlement attacker = Settlements.byId(war.attacker);
		Settlement defender = Settlements.byId(war.defender);
		if (attacker == null || defender == null) {
			return;
		}
		set(13, Icon.of(Items.NETHERITE_SWORD).name("&c" + attacker.name + " &7against &9" + defender.name).lore(statusLines(war)).glint());
		Role defendingRole = defender.role(player.getUUID());
		boolean mayChoose = defendingRole != null && defendingRole.atLeast(Role.STEWARD);
		List<String> windows = new ArrayList<>();
		windows.add("&7First: &f" + Wars.format(war.windows[0]));
		windows.add("&7Second: &f" + Wars.format(war.windows[1]));
		windows.add("&8One hour each, between 18:00 and 23:00.");
		if (mayChoose && !WarRules.windowsLocked(war.windows, System.currentTimeMillis())) {
			windows.add("");
			windows.add("&aClick to choose the windows");
			set(20, Icon.of(Items.CLOCK).name("&eSiege windows").lore(windows), () -> WindowMenu.open(player, war));
		} else {
			set(20, Icon.of(Items.CLOCK).name("&eSiege windows").lore(windows));
		}
		set(22, Icon.of(Items.SHIELD).name("&eAllies").lore(alliesLines(war)));
		Settlement mine = Settlements.of(player.getUUID());
		if (mine == null || !war.involves(mine.id)) {
			Role own = mine == null ? null : mine.role(player.getUUID());
			set(24, Icon.of(Items.BANNER.white()).name("&eJoin as an ally").lore(
				"&7Left click: fight for &c" + attacker.name, "&7Right click: fight for &9" + defender.name,
				own != null && own.atLeast(Role.STEWARD) ? "&8You pledge your whole settlement." : "&8You pledge only yourself.",
				"&8Allies fight only inside the defender's claim, in the windows."), click ->
				join(war, click.isRight ? Side.DEFENDER : Side.ATTACKER));
		}
		if (Government.isJudge(player.getUUID()) && !war.unjust && WarRules.maySayUnjust(war.declaredAt, System.currentTimeMillis())) {
			set(29, Icon.of(Items.WRITABLE_BOOK).name("&6Rule it unjust").lore("&7The attacker must pay " + Txt.num(war.cost) + " again", "&7within 12 hours or the war is cancelled."), () ->
				Confirm.ask(player, "&4Rule the war unjust?", Icon.of(Items.WRITABLE_BOOK).name("&6Rule it unjust"), () -> {
					String problem = Wars.markUnjust(player, war);
					Txt.send(player, problem == null ? "&6Ruled." : "&c" + problem);
				}));
		}
		if (war.unjust && !war.unjustPaid && attacker.role(player.getUUID()) == Role.MAYOR) {
			set(31, Icon.of(Items.GOLD_INGOT).name("&6Pay " + Txt.num(war.cost) + " again").lore("&7The Judge ruled the declaration unjust.", "&7Pay now or the war is cancelled, with no refund."), () -> {
				String problem = Wars.payUnjust(player, war);
				Txt.send(player, problem == null ? "&6Paid." : "&c" + problem);
				refresh();
			});
		}
	}

	private void noWar(@Nullable Role role) {
		long now = System.currentTimeMillis();
		List<String> lines = new ArrayList<>();
		lines.add("&7" + settlement.name + " is at peace.");
		if (now < settlement.fortifiedUntil) {
			lines.add("&9Fortified for " + Txt.time((settlement.fortifiedUntil - now) / 1000));
		} else if (now < settlement.shieldUntil) {
			lines.add("&7Cannot be declared on for " + Txt.time((settlement.shieldUntil - now) / 1000));
		}
		if (now < settlement.declareAfter) {
			lines.add("&7Cannot declare again for " + Txt.time((settlement.declareAfter - now) / 1000));
		}
		set(13, Icon.of(Items.BANNER.white()).name("&eNo war").lore(lines));
		if (role == Role.MAYOR) {
			set(22, Icon.of(Items.NETHERITE_SWORD).name("&cDeclare war").lore(
				"&7Village or bigger, against a settlement within 2 tiers.", "&7Costs &6" + Txt.num(WarRules.cost(settlement.tier)) + " &7from the treasury.",
				"&748 hours to prepare, then two one-hour sieges.", "", "&aClick to pick a target"), () -> TargetMenu.open(player, settlement));
		}
	}

	private List<String> statusLines(War war) {
		long now = System.currentTimeMillis();
		List<String> lines = new ArrayList<>();
		String status = Wars.status(settlement);
		if (status != null) {
			lines.add(status);
		}
		lines.add("&7Held &f" + Wars.clock(war.held) + "&8/&f" + Wars.clock(WarRules.HOLD_SECONDS) + " &7of the Cornerstone");
		if (now < war.prepEnd) {
			lines.add("&7Preparation ends in &f" + Txt.time((war.prepEnd - now) / 1000));
		}
		lines.add("&8PvP is on inside " + Wars.nameOf(war.defender) + "'s claim during windows,");
		lines.add("&8deaths cost 10% of the purse, nobody builds or breaks.");
		return lines;
	}

	private List<String> alliesLines(War war) {
		List<String> lines = new ArrayList<>();
		lines.add("&cAttackers &7(" + war.attackerAllies.size() + "/" + WarRules.MAX_ALLIES + ")");
		war.attackerAllies.forEach(token -> lines.add("&8- &f" + allyName(token)));
		lines.add("&9Defenders &7(" + war.defenderAllies.size() + "/" + WarRules.MAX_ALLIES + ")");
		war.defenderAllies.forEach(token -> lines.add("&8- &f" + allyName(token)));
		return lines;
	}

	private static String allyName(String token) {
		String id = token.substring(2);
		return token.startsWith("s:") ? Wars.nameOf(id) : Settlements.nameOf(UUID.fromString(id));
	}

	private void join(War war, Side side) {
		String problem = Wars.join(player, war, side);
		Txt.send(player, problem == null ? "&6You joined the " + (side == Side.ATTACKER ? "attackers." : "defenders.") : "&c" + problem);
		refresh();
	}
}
