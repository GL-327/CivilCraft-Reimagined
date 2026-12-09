package com.civilcraft.politics;

import com.civilcraft.core.gui.Icon;
import com.civilcraft.core.gui.Layout;
import com.civilcraft.core.gui.Menu;
import com.civilcraft.core.gui.PagedMenu;
import com.civilcraft.core.gui.TextInput;
import com.civilcraft.core.config.Config;
import com.civilcraft.core.text.Txt;
import com.civilcraft.politics.State.Case;
import com.civilcraft.politics.State.Fine;
import eu.pb4.sgui.api.ClickType;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.Items;

/** Anyone can report a player or appeal a fine; the Judge opens cases from reports and passes sentences. */
final class CourtMenu extends Menu {
	CourtMenu(ServerPlayer player) {
		super(player, "&8Court", 4);
		autoRefresh(100);
	}

	@Override
	protected void draw() {
		UUID me = player.getUUID();
		long now = Government.now();
		long jailed = Court.jailedUntil(me);
		long exiled = Court.exiledUntil(me);
		int[] top = Layout.row(1, jailed > now || exiled > now ? 3 : 2);
		set(top[0], Icon.of(Items.WRITABLE_BOOK).name("&6Report a player").lore("&7For a server-rule matter.", "&7Two players must report before", "&7the Judge can open a case."),
			this::report);
		Fine fine = Government.state().fines.stream()
			.filter(f -> f.target.equals(me) && !f.appealed && now - f.time <= Government.DAY).findFirst().orElse(null);
		if (fine != null) {
			set(top[1], Icon.of(Items.SHIELD).name("&6Appeal your fine").lore("&7Fined &6" + Txt.num(fine.amount), "&7A 24 hour vote: refunded with 60% yes", "&7and 20% turnout", "&eClick to appeal"),
				() -> {
					Politics.tell(player, Polls.appeal(me, fine.id, Government.now()), "Your appeal is open for a vote.");
					refresh();
				});
		} else {
			set(top[1], Icon.of(Items.SHIELD).name("&6Appeal a fine").lore("&7Fines can be appealed for 24 hours."));
		}
		if (jailed > now || exiled > now) {
			set(top[2], Icon.of(Items.IRON_BARS).name("&cYour sentence").lore(jailed > now ? "&7Jail ends in &f" + Txt.time((jailed - now) / 1000) : "&7Exile ends in &f" + Txt.time((exiled - now) / 1000)));
		}
		if (Government.isJudge(me)) {
			int[] bench = Layout.row(2, 2);
			set(bench[0], Icon.of(Items.BOOK).name("&6Reports and cases").lore("&7" + Court.reported(now).size() + " players reported twice", "&7" + Government.state().cases.size() + " cases open"),
				() -> new Cases(player).open());
			set(bench[1], Icon.of(Items.TOTEM_OF_UNDYING).name("&6Pardons").lore("&7End a jail or exile early"), () -> new Sentenced(player).open());
		}
	}

	private void report() {
		TextInput.ask(player, "&8Who?", "", name -> {
			UUID target = Citizens.byName(name);
			if (target == null) {
				Txt.send(player, "&cNobody called " + name + " is known here.");
				return;
			}
			TextInput.ask(player, "&8What happened?", "", reason -> {
				Politics.tell(player, Court.report(player.getUUID(), target, reason, Government.now()), "Reported " + Citizens.name(target) + ".");
			});
		});
	}

	/** Players reported by two others, and open cases. */
	static final class Cases extends PagedMenu<UUID> {
		Cases(ServerPlayer player) {
			super(player, "&8Cases");
		}

		@Override
		protected List<UUID> entries() {
			List<UUID> out = new ArrayList<>(Court.reported(Government.now()));
			Government.state().cases.forEach(c -> out.add(c.target));
			return out;
		}

		@Override
		protected Icon icon(UUID target) {
			Case open = caseOf(target);
			return Icon.of(Items.PLAYER_HEAD).name("&f" + Citizens.name(target)).lore(open == null ? "&7Reported twice, no case yet" : "&7Case open: &f" + open.reasons,
				open == null ? "&eClick to open a case" : "&eClick to pass sentence");
		}

		@Override
		protected void clicked(UUID target, ClickType click) {
			if (caseOf(target) == null && !Politics.tell(player, Court.open(player.getUUID(), target, Government.now()), "Case opened.")) {
				return;
			}
			Case open = caseOf(target);
			if (open != null) {
				new Sentence(player, open.id).open();
			}
		}

		private static Case caseOf(UUID target) {
			return Government.state().cases.stream().filter(c -> c.target.equals(target)).findFirst().orElse(null);
		}
	}

	/** One sentence per case: a fine, jail, exile, or dismissal. */
	static final class Sentence extends Menu {
		private final String caseId;

		Sentence(ServerPlayer player, String caseId) {
			super(player, "&8Sentence", 3);
			this.caseId = caseId;
		}

		@Override
		protected void draw() {
			set(10, Icon.of(Items.GOLD_INGOT).name("&6Fine").lore("&7Up to &6" + Txt.num(Court.MAX_FINE) + " &7to the Treasury"),
				() -> TextInput.askAmount(player, "&8Fine (coins)", "", amount -> done(Court.fine(player.getUUID(), caseId, amount, Government.now()), "Fined.")));
			set(12, Icon.of(Items.IRON_BARS).name("&6Jail").lore("&7Up to " + Config.get().jailMaxMinutes + " minutes in the holding area",
				Government.state().jail == null ? "&cNo holding area is set up" : "&7The sentence ends on its own"),
				() -> TextInput.askAmount(player, "&8Jail (minutes)", "", minutes -> done(Court.jail(player.getUUID(), caseId, (int) Math.min(minutes, 100_000), Government.now()), "Jailed.")));
			set(14, Icon.of(Items.BARRIER).name("&6Exile").lore("&7Up to " + Config.get().exileMaxHours + " hours out of the Capitol"),
				() -> TextInput.askAmount(player, "&8Exile (hours)", "", hours -> done(Court.exile(player.getUUID(), caseId, (int) Math.min(hours, 100_000), Government.now()), "Exiled.")));
			set(16, Icon.of(Items.PAPER).name("&6Dismiss the case"), () -> done(Court.dismiss(player.getUUID(), caseId), "Case dismissed."));
		}

		private void done(String problem, String message) {
			if (Politics.tell(player, problem, message)) {
				close();
			}
		}
	}

	/** Players serving a sentence, for pardons. */
	static final class Sentenced extends PagedMenu<UUID> {
		Sentenced(ServerPlayer player) {
			super(player, "&8Pardons");
		}

		@Override
		protected List<UUID> entries() {
			List<UUID> out = new ArrayList<>(Government.state().jailed.keySet());
			Government.state().exiled.keySet().stream().filter(id -> !out.contains(id)).forEach(out::add);
			return out;
		}

		@Override
		protected Icon icon(UUID target) {
			return Icon.of(Items.PLAYER_HEAD).name("&f" + Citizens.name(target)).lore(Government.state().jailed.containsKey(target) ? "&7In jail" : "&7Exiled", "&eClick to pardon");
		}

		@Override
		protected void clicked(UUID target, ClickType click) {
			if (Politics.tell(player, Court.pardon(player.getUUID(), target), "Pardoned.")) {
				Lockup.freed(target);
			}
			refresh();
		}
	}
}
