package com.civilcraft.settlement.war;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import org.jspecify.annotations.Nullable;

/** One war between two settlements, saved as is. Allies are {@code s:<settlement id>} or {@code p:<player uuid>}. */
public final class War {
	public String id;
	public String attacker;
	public String defender;
	public long declaredAt;
	public long prepEnd;
	/** Start times of the two one-hour siege windows, in epoch millis. */
	public long[] windows = new long[2];
	/** Seconds the attackers have held the Cornerstone, over both windows. */
	public int held;
	public boolean unjust;
	public boolean unjustPaid;
	public long unjustAt;
	public long cost;
	public List<String> attackerAllies = new ArrayList<>();
	public List<String> defenderAllies = new ArrayList<>();

	public static String settlementToken(String settlementId) {
		return "s:" + settlementId;
	}

	public static String playerToken(UUID player) {
		return "p:" + player;
	}

	public boolean involves(String settlementId) {
		return attacker.equals(settlementId) || defender.equals(settlementId);
	}

	/** Which side a player fights on: their own settlement's, or the side they or their settlement joined as an ally. */
	public Side side(UUID player, @Nullable String settlementId) {
		if (settlementId != null) {
			if (attacker.equals(settlementId)) {
				return Side.ATTACKER;
			}
			if (defender.equals(settlementId)) {
				return Side.DEFENDER;
			}
		}
		String self = playerToken(player);
		String town = settlementId == null ? null : settlementToken(settlementId);
		if (attackerAllies.contains(self) || town != null && attackerAllies.contains(town)) {
			return Side.ATTACKER;
		}
		if (defenderAllies.contains(self) || town != null && defenderAllies.contains(town)) {
			return Side.DEFENDER;
		}
		return Side.NONE;
	}

	public List<String> allies(Side side) {
		return side == Side.ATTACKER ? attackerAllies : defenderAllies;
	}
}
