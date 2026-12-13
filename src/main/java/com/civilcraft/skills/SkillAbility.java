package com.civilcraft.skills;

import com.civilcraft.core.Tasks;
import com.civilcraft.core.player.Profiles;
import com.civilcraft.core.text.Txt;
import com.civilcraft.stats.Mana;
import com.civilcraft.stats.PlayerStats;
import com.civilcraft.stats.Stat;
import com.civilcraft.stats.StatMap;
import com.civilcraft.stats.Vitals;
import com.civilcraft.stats.damage.Damage;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.fabricmc.fabric.api.entity.event.v1.ServerPlayerEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.minecraft.commands.Commands;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;
import org.jspecify.annotations.Nullable;

/**
 * Signature active abilities unlocked from the {@code /skills} tree. A player may choose only ONE
 * Skill Tree Ability across all skills at a time (respec to pick another). Triggered with {@code /skill}
 * or {@code /ability} or from the Skills menu.
 */
public enum SkillAbility {
	WAR_CRY("war_cry", Skill.COMBAT, "War Cry", Items.NETHERITE_SWORD, 5, 10, 45,
		"+25 Strength, +15% Crit Damage and +15 Speed for 10 s.",
		StatMap.of(Stat.STRENGTH, 25, Stat.CRIT_DAMAGE, 15, Stat.SPEED, 15)),
	VEIN_SURGE("vein_surge", Skill.MINING, "Vein Surge", Items.DIAMOND_PICKAXE, 5, 12, 45,
		"+120 Mining Speed and +30 Mining Fortune for 12 s.",
		StatMap.of(Stat.MINING_SPEED, 120, Stat.MINING_FORTUNE, 30)),
	HARVEST_BLOOM("harvest_bloom", Skill.FARMING, "Harvest Bloom", Items.GOLDEN_HOE, 5, 15, 45,
		"+60 Farming Fortune and +20 Speed for 15 s.",
		StatMap.of(Stat.FARMING_FORTUNE, 60, Stat.SPEED, 20)),
	TIMBER_FURY("timber_fury", Skill.FORAGING, "Timber Fury", Items.DIAMOND_AXE, 5, 12, 45,
		"+60 Foraging Fortune and +25 Speed for 12 s.",
		StatMap.of(Stat.FORAGING_FORTUNE, 60, Stat.SPEED, 25)),
	TIDAL_PULL("tidal_pull", Skill.FISHING, "Tidal Pull", Items.FISHING_ROD, 5, 20, 45,
		"+35 Fishing Speed and +8 Sea Creature Chance for 20 s.",
		StatMap.of(Stat.FISHING_SPEED, 35, Stat.SEA_CREATURE_CHANCE, 8)),
	ALCHEMICAL_SURGE("alchemical_surge", Skill.ALCHEMY, "Alchemical Surge", Items.BREWING_STAND, 5, 12, 45,
		"Heals 20% max HP and grants +25 Health Regen and +15 Speed for 12 s.",
		StatMap.of(Stat.HEALTH_REGEN, 25, Stat.SPEED, 15)),
	ARCANE_SURGE("arcane_surge", Skill.ENCHANTING, "Arcane Surge", Items.ENCHANTING_TABLE, 5, 12, 45,
		"Restores 50% max Mana and grants +35 Intelligence and +10 Ability Damage for 12 s.",
		StatMap.of(Stat.INTELLIGENCE, 35, Stat.ABILITY_DAMAGE, 10));

	public final String id;
	public final Skill skill;
	public final String name;
	public final Item icon;
	public final int unlockLevel;
	public final int durationSeconds;
	public final int cooldownSeconds;
	public final String description;
	public final StatMap bonus;

	private record Active(SkillAbility ability, long expiresTick) {
	}

	private static final Map<UUID, Active> ACTIVE = new HashMap<>();
	private static final Map<UUID, Long> COOLDOWN_UNTIL = new HashMap<>();

	SkillAbility(String id, Skill skill, String name, Item icon, int unlockLevel, int durationSeconds, int cooldownSeconds,
		String description, StatMap bonus) {
		this.id = id;
		this.skill = skill;
		this.name = name;
		this.icon = icon;
		this.unlockLevel = unlockLevel;
		this.durationSeconds = durationSeconds;
		this.cooldownSeconds = cooldownSeconds;
		this.description = description;
		this.bonus = bonus;
	}

	public static @Nullable SkillAbility byId(@Nullable String id) {
		if (id == null) {
			return null;
		}
		for (SkillAbility each : values()) {
			if (each.id.equals(id)) {
				return each;
			}
		}
		return null;
	}

	public static @Nullable SkillAbility forSkill(Skill skill) {
		for (SkillAbility each : values()) {
			if (each.skill == skill) {
				return each;
			}
		}
		return null;
	}

	public static @Nullable SkillAbility chosen(ServerPlayer player) {
		return byId(Skills.data(player).chosenAbility);
	}

	static void init() {
		PlayerStats.addSource((player, out) -> {
			Active current = ACTIVE.get(player.getUUID());
			if (current != null && current.expiresTick > Tasks.tick()) {
				out.addAll(current.ability.bonus);
			}
		});
		CommandRegistrationCallback.EVENT.register((dispatcher, ctx, selection) -> {
			for (String alias : new String[] {"skill", "ability", "sa"}) {
				dispatcher.register(Commands.literal(alias).executes(c -> {
					trigger(c.getSource().getPlayerOrException());
					return 1;
				}));
			}
		});
		ServerPlayerEvents.LEAVE.register(p -> {
			ACTIVE.remove(p.getUUID());
			COOLDOWN_UNTIL.remove(p.getUUID());
		});
		ServerLifecycleEvents.SERVER_STOPPED.register(s -> {
			ACTIVE.clear();
			COOLDOWN_UNTIL.clear();
		});
	}

	/** Chooses this as the player's sole Skill Tree Ability; fails if level too low or another ability is already chosen. */
	public static Perks.Pick choose(ServerPlayer player, SkillAbility ability) {
		SkillData data = Skills.data(player);
		if (data.level(ability.skill) < ability.unlockLevel) {
			return Perks.Pick.LEVEL_TOO_LOW;
		}
		if (!data.chooseAbility(ability)) {
			return Perks.Pick.ALREADY_CHOSEN;
		}
		Profiles.of(player).markDirty();
		return Perks.Pick.DONE;
	}

	/** Activates the player's chosen Skill Tree Ability if off cooldown. */
	public static boolean trigger(ServerPlayer player) {
		SkillData data = Skills.data(player);
		SkillAbility chosen = data.chosenAbility();
		if (chosen == null) {
			Txt.send(player, "&eYou have not chosen a Skill Tree Ability yet. Open &f/skills &eto pick one.");
			return false;
		}
		long now = Tasks.tick();
		long ready = COOLDOWN_UNTIL.getOrDefault(player.getUUID(), 0L);
		if (now < ready) {
			long secs = Math.max(1, (ready - now + 19) / 20);
			Txt.actionBar(player, "&c" + chosen.name + " ready in " + secs + "s");
			return false;
		}
		ACTIVE.put(player.getUUID(), new Active(chosen, now + chosen.durationSeconds * 20L));
		COOLDOWN_UNTIL.put(player.getUUID(), now + chosen.cooldownSeconds * 20L);
		if (chosen == ALCHEMICAL_SURGE) {
			Damage.heal(player, Vitals.maxHp(player) * 0.20);
		} else if (chosen == ARCANE_SURGE) {
			Mana.restore(player, Mana.max(player) * 0.50);
		}
		PlayerStats.invalidate(player);
		Tasks.later(chosen.durationSeconds * 20 + 1, () -> {
			ServerPlayer live = Tasks.server().getPlayerList().getPlayer(player.getUUID());
			if (live != null) {
				PlayerStats.invalidate(live);
			}
		});
		player.level().playSound(null, player.blockPosition(), SoundEvents.BEACON_POWER_SELECT, SoundSource.PLAYERS, 0.8f, 1.3f);
		Txt.actionBar(player, "&6★ " + chosen.name + " &aactivated! &7(" + chosen.durationSeconds + "s)");
		return true;
	}
}
