package com.civilcraft.politics;

import com.civilcraft.core.gui.Confirm;
import com.civilcraft.core.gui.Icon;
import com.civilcraft.core.gui.Layout;
import com.civilcraft.core.gui.Menu;
import com.civilcraft.core.gui.TextInput;
import com.civilcraft.core.text.Txt;
import com.civilcraft.economy.Treasury;
import com.civilcraft.politics.crisis.CrisisMenu;
import com.civilcraft.politics.crisis.Crises;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;

/** The government overview from {@code /gov}: who holds office, the rates, the Treasury, and a door to everything else. */
final class GovMenu extends Menu {
	GovMenu(ServerPlayer player) {
		super(player, "&8Government", 6);
		autoRefresh(40);
	}

	@Override
	protected void draw() {
		UUID me = player.getUUID();
		long now = Government.now();
		State s = Government.state();

		// Top bar: where the election stands. First row: who holds office and what the Treasury holds.
		set(4, Icon.of(Items.CLOCK).name("&6" + s.phase.label).lore("&7Ends in &f" + Txt.time(Election.timeLeft(now) / 1000),
			s.phase == Phase.TERM ? "&7Nominations open then" : "&eClick to take part"), () -> Podium.use(player));
		List<Icon> offices = new ArrayList<>();
		offices.add(holder(Items.GOLDEN_HELMET, "Chair", Government.chair(), "&7Sets taxes and bank interest,", "&7chooses National Perks"));
		offices.add(holder(Items.IRON_HELMET, "Vice Chair", Government.viceChair(), "&7Can veto one Chair decision", "&7a term, acts if the Chair is away"));
		offices.add(holder(Items.BOOK, "Judge", Government.judge(), "&7Holds court: fines, jail, exile"));
		if (s.dictator != null) {
			offices.add(holder(Items.NETHER_STAR, "Dictator", s.dictator, "&7The other offices are suspended"));
		}
		offices.add(Icon.of(Items.GOLD_INGOT).name("&6National Treasury").lore("&7Balance &6" + Txt.num(Treasury.national().balance()),
			"&7Bank interest &f" + String.format("%.2f", Government.bankInterestRate() * 100) + "% &7a week"));
		int[] top = Layout.row(1, offices.size());
		for (int i = 0; i < top.length; i++) {
			set(top[i], offices.get(i));
		}

		// Second and third rows: the departments.
		int[] rooms = Layout.grid(2, 7);
		set(rooms[0], Icon.of(Items.EMERALD).name("&6Taxes and interest").lore("&7Sales &f" + Taxes.Kind.SALES.format(Taxes.rate(Taxes.Kind.SALES))
			+ " &8| &7Shop &f" + Taxes.Kind.SHOP_SELL.format(Taxes.rate(Taxes.Kind.SHOP_SELL))), () -> new TaxMenu(player).open());
		set(rooms[1], Icon.of(Items.ENCHANTED_BOOK).name("&6National Perks").lore("&7" + Perks.active().size() + " of " + Perks.capacity() + " active"),
			() -> new PerkMenu(player).open());
		set(rooms[2], Icon.of(Items.PAPER).name("&6Public record").lore("&7The last " + ActLog.KEEP + " acts"), () -> new RecordMenu(player).open());
		set(rooms[3], Icon.of(Items.TNT).name("&6Impeachment and votes").lore("&7" + s.petitions.size() + " petitions, " + s.polls.size() + " votes open"),
			() -> new ImpeachMenu(player).open());
		set(rooms[4], Icon.of(Items.IRON_BARS).name("&6Court").lore(Government.isJudge(me) ? List.of("&7Report a player, appeal a fine", "&eYou hold court") : List.of("&7Report a player, appeal a fine")),
			() -> new CourtMenu(player).open());
		set(rooms[5], Icon.of(Items.BANNER.white()).name("&6Parties").lore("&7" + s.parties.size() + " of " + Parties.MAX_PARTIES + " registered"),
			() -> new PartyMenu(player).open());
		set(rooms[6], Crises.icon(), () -> new CrisisMenu(player).open());

		// Fourth row: what your own office lets you do.
		List<Icon> powers = new ArrayList<>();
		List<Runnable> uses = new ArrayList<>();
		if (Government.isChair(me)) {
			powers.add(Icon.of(Items.FIREWORK_ROCKET).name("&6Festival Day").lore("&7+10% skill XP for 24 hours", "&7Costs &6" + Txt.num(Perks.FESTIVAL_COST) + " &7from the Treasury, once a term"));
			uses.add(() -> Confirm.ask(player, "&8Festival Day", Icon.of(Items.FIREWORK_ROCKET).name("&6Call a Festival Day").lore("&7Costs " + Txt.num(Perks.FESTIVAL_COST)),
				() -> Politics.tell(player, Perks.festival(me, Government.now()), "Festival Day has begun.")));
			powers.add(Icon.of(Items.GOLD_INGOT).name("&6Settlement grants").lore("&7Give a settlement coins from the Treasury,", "&7once a week for each"));
			uses.add(() -> new GrantMenu(player).open());
		}
		if (Government.isViceChair(me)) {
			powers.add(Icon.of(Items.SHIELD).name("&6Veto").lore("&7Revert one Chair decision this term,", "&7within 24 hours of it"));
			uses.add(() -> new VetoMenu(player).open());
		}
		if (Government.isDictator(me)) {
			powers.add(Icon.of(Items.CHEST).name("&6Take the Treasury's share").lore("&7Once: a tenth of the Treasury into your purse"));
			uses.add(() -> Confirm.ask(player, "&8The Treasury's share", Icon.of(Items.CHEST).name("&6Take a tenth of the Treasury"),
				() -> Politics.tell(player, Coup.takeCut(me), "The coins are yours.")));
			powers.add(Icon.of(Items.OAK_SIGN).name("&6Rename the plaque").lore(s.plaque.isEmpty() ? "&7The monument plaque is blank" : "&7\"" + s.plaque + "\""));
			uses.add(() -> TextInput.ask(player, "&8Monument plaque", s.plaque, text -> {
				Politics.tell(player, Coup.rename(me, text), "The plaque is changed.");
				open();
			}));
		}
		int[] mine = Layout.row(4, powers.size());
		for (int i = 0; i < mine.length; i++) {
			set(mine[i], powers.get(i), uses.get(i));
		}
	}

	private Icon holder(Item item, String title, UUID holder, String... about) {
		Icon icon = Icon.of(item).name("&6" + title).lore(holder == null ? "&7Vacant" : "&f" + Citizens.name(holder)).lore(about);
		return holder != null && holder.equals(player.getUUID()) ? icon.glint().lore("&aThat is you") : icon;
	}
}
