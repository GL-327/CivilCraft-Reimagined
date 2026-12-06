package com.civilcraft.skills;

import com.civilcraft.core.Tasks;
import com.civilcraft.core.hud.ActionBar;
import com.civilcraft.core.text.Txt;
import com.civilcraft.stats.Stat;
import com.civilcraft.stats.StatMap;
import com.civilcraft.vfx.Sfx;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import net.fabricmc.fabric.api.entity.event.v1.ServerPlayerEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.phys.Vec3;

/** What the player sees and hears: one merged XP line, and a short celebration on a level-up. */
final class SkillFeedback {
	private static final int MERGE_TICKS = 20;
	private static final int LINE_TICKS = 50;

	private static final class Pending {
		final Skill skill;
		double amount;

		Pending(Skill skill) {
			this.skill = skill;
		}
	}

	private static final Map<UUID, Pending> PENDING = new HashMap<>();

	private SkillFeedback() {
	}

	static void init() {
		ServerPlayerEvents.LEAVE.register(player -> PENDING.remove(player.getUUID()));
		ServerLifecycleEvents.SERVER_STOPPED.register(server -> PENDING.clear());
	}

	/** Gains within a second of each other (a vein of ore) become one line. */
	static void gained(ServerPlayer player, Skill skill, double amount) {
		UUID id = player.getUUID();
		Pending pending = PENDING.get(id);
		if (pending != null && pending.skill == skill) {
			pending.amount += amount;
			return;
		}
		if (pending != null) {
			flush(player, pending);
		}
		Pending fresh = new Pending(skill);
		fresh.amount = amount;
		PENDING.put(id, fresh);
		Tasks.later(MERGE_TICKS, () -> {
			if (PENDING.get(id) == fresh) {
				PENDING.remove(id);
				ServerPlayer online = Tasks.server().getPlayerList().getPlayer(id);
				if (online != null) {
					flush(online, fresh);
				}
			}
		});
	}

	private static void flush(ServerPlayer player, Pending pending) {
		SkillData data = Skills.data(player);
		int level = data.level(pending.skill);
		String progress = level >= SkillMath.MAX_LEVEL ? "MAX"
			: Txt.num(Math.floor(SkillMath.into(data.xp(pending.skill), level))) + "/" + Txt.num(SkillMath.toNext(level));
		ActionBar.flash(player, Txt.of("&6+" + Txt.num(Math.max(1, Math.round(pending.amount))) + " " + pending.skill.displayName + " &7(" + progress + ")"), LINE_TICKS);
	}

	static void levelUp(ServerPlayer player, Skill skill, int from, int to) {
		StatMap gained = skill.perLevel.copy().scale(to - from);
		StringBuilder gives = new StringBuilder();
		gained.forEach((stat, value) -> gives.append(gives.isEmpty() ? "" : ", ").append("+").append(Txt.num(value)).append(" ").append(stat.displayName()));
		if (skill.potionDuration > 0) {
			gives.append(gives.isEmpty() ? "" : ", ").append("+").append(Txt.num(skill.potionDuration * (to - from))).append("% potion duration");
		}
		Txt.title(player, "&6" + skill.displayName + " " + to, "&7" + gives, 5, 40, 10);
		Txt.send(player, "&a" + skill.displayName + " level " + to + "&7: " + gives);
		if (milestoneBetween(from, to)) {
			Txt.send(player, "&eA perk choice is waiting in /skills.");
		}
		Vec3 pos = player.position();
		Sfx.risingChime(player.level(), pos, 4, 3, 1.0f);
		Sfx.helix(player.level(), pos, 0.9, 2.2, 2, ParticleTypes.HAPPY_VILLAGER, 28);
	}

	private static boolean milestoneBetween(int from, int to) {
		for (int milestone : Perk.MILESTONES) {
			if (milestone > from && milestone <= to) {
				return true;
			}
		}
		return false;
	}

	/** Display helper: a stat value rounded down, as the catalog asks. */
	static String floor(Stat stat, double value) {
		return stat.format(Math.floor(value + 1e-9));
	}
}
