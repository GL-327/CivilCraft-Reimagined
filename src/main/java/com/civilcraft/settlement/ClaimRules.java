package com.civilcraft.settlement;

import com.civilcraft.core.Tasks;
import com.civilcraft.core.text.DyeRgb;
import com.civilcraft.core.text.Txt;
import com.civilcraft.world.protect.Protection;
import com.civilcraft.world.protect.Protection.Query;
import com.civilcraft.world.protect.Protection.Verdict;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import net.fabricmc.fabric.api.entity.event.v1.ServerPlayerEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.DyeColor;

/**
 * What a claim does: it keeps non-members from building and opening containers, keeps fights and explosions out of it,
 * and tells people when they cross its border. A war that wants PvP inside a claim adds its own rule before these
 * (any priority below {@link Protection#DEFAULT}).
 */
final class ClaimRules {
	private static final int WATCH_PERIOD = 20;
	private static final int BORDER_PERIOD = 10;
	private static final int BORDER_REPEATS = 12;
	private static final double BORDER_RANGE = 40;
	private static final double RING_SPACING = 2;
	private static final double[] RING_HEIGHTS = {-2, 0, 2, 4};

	/** The claim each online player was last seen in, by settlement id; empty string for none. */
	private static final Map<UUID, String> LAST = new HashMap<>();

	private ClaimRules() {
	}

	static void init() {
		Protection.addRule(ClaimRules::rule);
		ServerLifecycleEvents.SERVER_STARTED.register(server -> Tasks.every(WATCH_PERIOD, ClaimRules::watch));
		ServerPlayerEvents.LEAVE.register(player -> LAST.remove(player.getUUID()));
		ServerLifecycleEvents.SERVER_STOPPED.register(server -> LAST.clear());
	}

	private static Verdict rule(Query query) {
		Settlement settlement = Settlements.at(query.level(), query.pos());
		if (query.action() == Protection.Action.PVP) {
			// A fight is refused when either fighter stands in a claim.
			Settlement attackerIn = query.player() == null ? null : Settlements.at(query.level(), query.player().blockPosition());
			Settlement here = settlement != null ? settlement : attackerIn;
			return here == null ? Verdict.PASS : Verdict.deny("&cNo fighting inside " + here.name + ".");
		}
		if (settlement == null) {
			return Verdict.PASS;
		}
		boolean member = query.player() != null && settlement.isMember(query.player().getUUID());
		return switch (query.action()) {
			case BREAK, PLACE -> member ? Verdict.ALLOW : Verdict.deny("&cThis land belongs to " + settlement.name + ".");
			// Unpaid upkeep leaves containers and doors open to anyone; the blocks themselves stay protected.
			case CONTAINER -> member || settlement.weakened() ? Verdict.ALLOW : Verdict.deny("&cThis belongs to " + settlement.name + ".");
			// Whatever blows up, nothing in a claim is destroyed: an explosion has no owner to ask.
			case EXPLOSION -> Verdict.DENY;
			// Pistons inside a claim keep working; one reaching in from outside is refused.
			case MACHINE -> query.origin() != null && settlement.claim().contains(query.origin().getX(), query.origin().getZ())
				? Verdict.PASS : Verdict.DENY;
			default -> Verdict.PASS;
		};
	}

	/** The settlement name in its colour, as text for {@link Txt#of}. */
	static String coloured(Settlement settlement) {
		DyeColor dye = DyeColor.byName(settlement.color, DyeColor.WHITE);
		return String.format("&#%06x%s", DyeRgb.text(dye) & 0xFFFFFF, settlement.name);
	}

	private static void watch() {
		for (ServerPlayer player : Tasks.server().getPlayerList().getPlayers()) {
			Settlement here = Settlements.at(player.level(), player.blockPosition());
			String id = here == null ? "" : here.id;
			String before = LAST.put(player.getUUID(), id);
			if (before == null || before.equals(id)) {
				continue;
			}
			if (here != null) {
				Txt.title(player, "", "&7Entering " + coloured(here), 10, 40, 10);
			} else {
				Settlement left = Settlements.byId(before);
				if (left != null) {
					Txt.title(player, "", "&7Leaving " + coloured(left), 10, 40, 10);
				}
			}
		}
	}

	/** A ring of particles along the border, around the player's height, for a few seconds. */
	static void showBorder(ServerPlayer player, Settlement settlement) {
		int[] repeats = {0};
		Tasks.Handle[] handle = new Tasks.Handle[1];
		handle[0] = Tasks.every(BORDER_PERIOD, () -> {
			if (!player.isAlive() || player.hasDisconnected() || ++repeats[0] > BORDER_REPEATS) {
				handle[0].cancel();
				return;
			}
			ring(player, settlement);
		});
	}

	private static void ring(ServerPlayer player, Settlement settlement) {
		ServerLevel level = player.level();
		if (!level.dimension().equals(settlement.dimension)) {
			return;
		}
		double radius = settlement.claim().radius() + 0.5;
		double cx = settlement.center.getX() + 0.5;
		double cz = settlement.center.getZ() + 0.5;
		double step = RING_SPACING / radius;
		for (double angle = 0; angle < Math.PI * 2; angle += step) {
			double x = cx + Math.cos(angle) * radius;
			double z = cz + Math.sin(angle) * radius;
			if (Math.abs(x - player.getX()) > BORDER_RANGE || Math.abs(z - player.getZ()) > BORDER_RANGE) {
				continue;
			}
			for (double dy : RING_HEIGHTS) {
				level.sendParticles(player, ParticleTypes.END_ROD, false, false, x, player.getY() + dy, z, 1, 0, 0, 0, 0);
			}
		}
	}
}
