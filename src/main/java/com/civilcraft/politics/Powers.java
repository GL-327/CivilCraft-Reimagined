package com.civilcraft.politics;

import static com.civilcraft.politics.Government.DAY;

import com.civilcraft.core.text.Txt;
import com.civilcraft.economy.Reason;
import com.civilcraft.economy.Treasury;
import com.civilcraft.politics.State.Decision;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;
import org.jspecify.annotations.Nullable;

/** What the Chair does beyond taxes and perks (bank interest, grants) and the Vice Chair's veto. */
final class Powers {
	private static final long WEEK = 7 * DAY;
	private static final String TOTAL = "_total";
	private static final String WINDOW = "_start";

	private Powers() {
	}

	static @Nullable String setInterest(UUID actor, int basisPoints) {
		if (!actor.equals(Government.ruler())) {
			return "Only the Chair or the Dictator sets the bank interest.";
		}
		if (basisPoints < 0 || basisPoints > Government.MAX_INTEREST_BP) {
			return "Bank interest stays between 0% and 1.5% a week.";
		}
		Government.state().interestBp = basisPoints;
		Government.save();
		ActLog.announce("Payroll interest set to " + String.format(Locale.ROOT, "%.2f", basisPoints / 100.0) + "% a week. Authorised: " + Citizens.name(actor) + ".");
		return null;
	}

	/**
	 * A grant from the Treasury to a settlement's account: at most one per settlement per week and 10% of the Treasury
	 * per week in all. Settlements open {@code Treasury.account("settlement:<id>")}.
	 */
	static @Nullable String grant(UUID actor, String settlementId, long amount, long now) {
		State s = Government.state();
		if (!Government.isChair(actor)) {
			return "Only the Chair gives grants.";
		}
		if (amount <= 0) {
			return "Enter an amount above 0.";
		}
		Map<String, Long> week = s.grantWeek;
		if (now - week.getOrDefault(WINDOW, 0L) >= WEEK) {
			week.clear();
			week.put(WINDOW, now);
		}
		Long last = week.get("t:" + settlementId);
		if (last != null) {
			return "That settlement already received a grant this week.";
		}
		Treasury national = Treasury.national();
		long limit = (national.balance() + week.getOrDefault(TOTAL, 0L)) / 10;
		long granted = week.getOrDefault(TOTAL, 0L);
		if (granted + amount > limit) {
			return "Grants are capped at 10% of the Treasury a week. You can still give " + Txt.num(Math.max(0, limit - granted)) + ".";
		}
		if (!national.transferTo(Treasury.account("settlement:" + settlementId), amount, Reason.SETTLEMENT, "Grant")) {
			return "The Treasury cannot cover that.";
		}
		week.put("t:" + settlementId, now);
		week.put(TOTAL, granted + amount);
		Decision decision = Decisions.add(Decision.Kind.GRANT, actor, "Grant of " + Txt.num(amount) + " to " + nameOf(settlementId), now);
		decision.key = settlementId;
		decision.amount = amount;
		Government.save();
		ActLog.announce("Budget transfer: " + Txt.num(amount) + " coins to outstation " + nameOf(settlementId) + ". Authorised: " + Citizens.name(actor) + ".");
		return null;
	}

	private static String nameOf(String settlementId) {
		com.civilcraft.settlement.Settlement settlement = com.civilcraft.settlement.Settlements.byId(settlementId);
		return settlement == null ? settlementId : settlement.name;
	}

	/** The Vice Chair reverts one Chair decision per term, within 24 hours of it. */
	static @Nullable String veto(UUID vice, String decisionId, long now) {
		State s = Government.state();
		if (!Government.isViceChair(vice)) {
			return "Only the Vice Chair can veto.";
		}
		if (s.vetoTerm == s.termStart && s.vetoTerm != 0) {
			return "You have already used your veto this term.";
		}
		Decision decision = Decisions.vetoable(now).stream().filter(d -> d.id.equals(decisionId)).findFirst().orElse(null);
		if (decision == null) {
			return "That decision can no longer be vetoed.";
		}
		switch (decision.kind) {
			case TAX -> Taxes.revert(decision);
			case PERK -> Perks.revert(decision);
			case GRANT -> refundGrant(decision);
		}
		decision.vetoed = true;
		s.vetoTerm = s.termStart;
		Government.save();
		ActLog.announce("Budget order vetoed by " + Citizens.name(vice) + ": " + decision.text + ".");
		return null;
	}

	/** What the settlement still holds of the grant goes back to the Treasury. */
	private static void refundGrant(Decision decision) {
		State s = Government.state();
		Treasury account = Treasury.account("settlement:" + decision.key);
		long back = Math.min(decision.amount, account.balance());
		if (back > 0) {
			account.transferTo(Treasury.national(), back, Reason.SETTLEMENT, "Grant vetoed");
		}
		if (decision.time >= s.grantWeek.getOrDefault(WINDOW, 0L)) {
			s.grantWeek.remove("t:" + decision.key);
			// Only what came back can be given again. A grant from the week before was never in this week's total.
			s.grantWeek.merge(TOTAL, -back, (a, b) -> Math.max(0, a + b));
		}
	}
}
