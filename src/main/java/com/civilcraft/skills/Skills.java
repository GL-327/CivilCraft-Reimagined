package com.civilcraft.skills;

import com.civilcraft.core.config.Config;
import com.civilcraft.core.gui.Icon;
import com.civilcraft.core.gui.MainMenu;
import com.civilcraft.core.player.ProfileKey;
import com.civilcraft.core.player.Profiles;
import com.civilcraft.items.Gates;
import com.civilcraft.stats.PlayerStats;
import java.util.UUID;
import net.fabricmc.fabric.api.event.Event;
import net.fabricmc.fabric.api.event.EventFactory;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.Items;

/** Seven skills that level in the background and give small, steady bonuses. */
public final class Skills {
	@FunctionalInterface
	public interface LevelUp {
		void levelled(ServerPlayer player, Skill skill, int from, int to);
	}

	/** A skill went up a level by XP, not by an admin. */
	public static final Event<LevelUp> LEVEL_UP = EventFactory.createArrayBacked(LevelUp.class, listeners -> (player, skill, from, to) -> {
		for (LevelUp listener : listeners) {
			listener.levelled(player, skill, from, to);
		}
	});

	static final ProfileKey<SkillData> DATA = ProfileKey.of("skills", SkillData.class, SkillData::new);

	/** XP for reaching collection tiers I to VII, in the collection's skill. */
	private static final int[] COLLECTION_TIER_XP = {250, 1_000, 2_250, 4_000, 6_250, 9_000, 12_250};

	private Skills() {
	}

	public static void init() {
		PlayerStats.addSource(SkillStats::contribute);
		SkillFeedback.init();
		Perks.init();
		SkillAbility.init();
		XpSources.init();
		SkillCommands.init();
		MainMenu.add(10, Icon.of(Items.EXPERIENCE_BOTTLE).name("&aSkills").lore("&7Levels, bonuses and perks"), SkillsMenu::open);
		Gates.provider("skill", Skills::meets, arg -> "Requires " + describe(arg));
	}

	static SkillData data(ServerPlayer player) {
		return Profiles.of(player).get(DATA);
	}

	public static int level(ServerPlayer player, Skill skill) {
		return data(player).level(skill);
	}

	/** Works for offline players too. */
	public static int level(UUID player, Skill skill) {
		return Profiles.of(player).get(DATA).level(skill);
	}

	public static double xp(ServerPlayer player, Skill skill) {
		return data(player).xp(skill);
	}

	/** XP before the player's perks and the server multiplier; the gain is shown on the action bar and may level the skill. */
	public static void addXp(ServerPlayer player, Skill skill, double base) {
		addXp(player, skill, base, 0);
	}

	/** {@code bonusPercent} is a bonus that only applies to this source, on top of the skill-wide perks. */
	public static void addXp(ServerPlayer player, Skill skill, double base, double bonusPercent) {
		if (base <= 0) {
			return;
		}
		double amount = base * (1 + (Perks.xpBonus(player, skill) + bonusPercent) / 100) * Config.get().skillXpMultiplier;
		grant(player, skill, amount);
	}

	/** Collection systems call this when a player reaches a tier (1 to 7); the XP goes to the collection's skill. */
	public static void collectionTier(ServerPlayer player, Skill skill, int tier) {
		if (tier >= 1 && tier <= COLLECTION_TIER_XP.length) {
			addXp(player, skill, COLLECTION_TIER_XP[tier - 1]);
		}
	}

	/** Moves a skill to exactly this level without feedback; for admins. */
	public static void setLevel(ServerPlayer player, Skill skill, int level) {
		SkillData data = data(player);
		data.setLevel(skill, Math.clamp(level, 1, SkillMath.MAX_LEVEL));
		Profiles.of(player).markDirty();
		PlayerStats.invalidate(player);
	}

	/** Adds exact XP with no perk bonus, for admins. */
	public static void giveXp(ServerPlayer player, Skill skill, double amount) {
		grant(player, skill, amount);
	}

	private static void grant(ServerPlayer player, Skill skill, double amount) {
		SkillData data = data(player);
		int before = data.addXp(skill, amount);
		Profiles.of(player).markDirty();
		int after = data.level(skill);
		SkillFeedback.gained(player, skill, amount);
		if (after > before) {
			PlayerStats.invalidate(player);
			SkillFeedback.levelUp(player, skill, before, after);
			LEVEL_UP.invoker().levelled(player, skill, before, after);
		}
	}

	private static boolean meets(ServerPlayer player, String arg) {
		String[] parts = arg.split(":");
		Skill skill = parts.length == 2 ? Skill.byId(parts[0]) : null;
		return skill != null && level(player, skill) >= Integer.parseInt(parts[1]);
	}

	private static String describe(String arg) {
		String[] parts = arg.split(":");
		Skill skill = parts.length == 2 ? Skill.byId(parts[0]) : null;
		return skill == null ? "an unknown skill" : skill.displayName + " level " + parts[1];
	}
}
