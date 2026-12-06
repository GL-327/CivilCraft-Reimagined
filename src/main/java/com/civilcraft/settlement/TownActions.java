package com.civilcraft.settlement;

import com.civilcraft.core.Tasks;
import com.civilcraft.core.config.Config;
import com.civilcraft.core.text.Txt;
import java.util.UUID;
import net.minecraft.network.chat.ClickEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import org.jspecify.annotations.Nullable;

/** What players do to a settlement, shared by the town menu and the {@code /town} command. Each returns what to tell the player when it failed. */
final class TownActions {
	private TownActions() {
	}

	static @Nullable String invite(Settlement settlement, ServerPlayer by, String targetName) {
		if (!settlement.canInvite(by.getUUID())) {
			return "You may not invite people to " + settlement.name + ".";
		}
		ServerPlayer target = Tasks.server().getPlayerList().getPlayerByName(targetName);
		if (target == null) {
			return targetName + " is not online.";
		}
		if (Settlements.of(target.getUUID()) != null) {
			return target.getPlainTextName() + " already belongs to a settlement.";
		}
		if (settlement.members.size() >= Config.get().settlementMaxMembers) {
			return settlement.name + " is full.";
		}
		Settlements.invite(settlement, target.getUUID());
		Component join = Txt.of("&e" + by.getPlainTextName() + " &7invited you to &6" + settlement.name + "&7. &a[Click to join]")
			.copy().withStyle(style -> style.withClickEvent(new ClickEvent.RunCommand("/town join " + settlement.name)));
		target.sendSystemMessage(join);
		Txt.send(by, "&7Invited &f" + target.getPlainTextName() + "&7. The invitation lasts " + Settlements.INVITE_MINUTES + " minutes.");
		return null;
	}

	static @Nullable String join(Settlement settlement, ServerPlayer player) {
		if (Settlements.of(player.getUUID()) != null) {
			return "You already belong to a settlement.";
		}
		if (!Settlements.invited(settlement, player.getUUID())) {
			return "You have no invitation to " + settlement.name + ".";
		}
		String problem = settlement.join(player.getUUID(), Config.get().settlementMaxMembers, System.currentTimeMillis());
		if (problem == null) {
			Settlements.clearInvites(player.getUUID());
			Settlements.changed();
			Tags.refreshAll();
			Settlements.tell(settlement, "&e" + player.getPlainTextName() + " &7joined " + settlement.name + ". &8(" + settlement.members.size() + " members)");
		}
		return problem;
	}

	static @Nullable String leave(Settlement settlement, ServerPlayer player) {
		String problem = settlement.leave(player.getUUID());
		if (problem == null) {
			Settlements.changed();
			Tags.refreshAll();
			Settlements.tell(settlement, "&e" + player.getPlainTextName() + " &7left " + settlement.name + ".");
			Txt.send(player, "&7You left " + settlement.name + ".");
		}
		return problem;
	}

	static @Nullable String kick(Settlement settlement, ServerPlayer by, UUID target) {
		String name = Settlements.nameOf(target);
		String problem = settlement.kick(by.getUUID(), target);
		if (problem == null) {
			Settlements.changed();
			Tags.refreshAll();
			Settlements.tell(settlement, "&e" + name + " &7was removed from " + settlement.name + " by " + by.getPlainTextName() + ".");
			ServerPlayer removed = Tasks.server().getPlayerList().getPlayer(target);
			if (removed != null) {
				Txt.send(removed, "&cYou were removed from " + settlement.name + ".");
			}
		}
		return problem;
	}

	static @Nullable String setSteward(Settlement settlement, ServerPlayer by, UUID target, boolean steward) {
		String problem = settlement.setSteward(by.getUUID(), target, steward);
		if (problem == null) {
			Settlements.changed();
			Settlements.tell(settlement, "&e" + Settlements.nameOf(target) + " &7is now " + (steward ? "a steward." : "a member."));
		}
		return problem;
	}

	static @Nullable String transfer(Settlement settlement, ServerPlayer by, UUID target) {
		String problem = settlement.transfer(by.getUUID(), target);
		if (problem == null) {
			Settlements.changed();
			Settlements.tell(settlement, "&e" + Settlements.nameOf(target) + " &7is the new Mayor of " + settlement.name + ".");
		}
		return problem;
	}
}
