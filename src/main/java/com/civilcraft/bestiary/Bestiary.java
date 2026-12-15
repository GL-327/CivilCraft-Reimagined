package com.civilcraft.bestiary;

import com.civilcraft.core.gui.Icon;
import com.civilcraft.core.gui.MainMenu;
import com.civilcraft.core.player.Pool;
import com.civilcraft.core.player.ProfileKey;
import com.civilcraft.core.player.Profiles;
import com.civilcraft.core.text.Txt;
import com.civilcraft.economy.Coins;
import com.civilcraft.economy.Reason;
import com.civilcraft.fishing.SeaCreatures;
import com.civilcraft.mobs.Loot;
import com.civilcraft.mobs.MobProfile;
import com.civilcraft.mobs.Mobs;
import com.civilcraft.stats.PlayerStats;
import com.civilcraft.stats.Stat;
import com.civilcraft.stats.damage.DamageEvents;
import com.civilcraft.vfx.Sfx;
import java.util.function.Predicate;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.minecraft.commands.Commands;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.biome.Biomes;
import org.jspecify.annotations.Nullable;

/**
 * Kill counts per mob family and what the tiers pay: Magic Find against that family, coins, a little health and, at the
 * top, a little strength. Tiered mobs count double and Nemesis mobs ten times.
 */
public final class Bestiary {
	static final ProfileKey<BestiaryData> DATA = ProfileKey.of("bestiary", BestiaryData.class, BestiaryData::new);

	public static final int MAX_TIER = 7;
	private static final long[] THRESHOLDS = {10, 50, 150, 400, 1_000, 2_500, 5_000};
	private static final int TIERED_WEIGHT = 2;
	private static final int NEMESIS_WEIGHT = 10;

	private static Predicate<MobProfile> riftSpawn = profile -> false;
	private static Predicate<LivingEntity> nemesis = mob -> false;

	private Bestiary() {
	}

	public static void init() {
		Pool.track("Bestiary kills", player -> Pool.sum(player, DATA, data -> data.kills.values().stream().mapToLong(Long::longValue).sum()));
		DamageEvents.MOB_KILLED.register((killer, mob, profile, shares) -> {
			if (killer != null) {
				BestiaryFamily family = familyOf(mob, profile);
				if (family != null) {
					add(killer, family, weight(mob, profile));
				}
			}
		});
		Loot.addKillMagicFind((killer, mob) -> {
			BestiaryFamily family = familyOf(mob, null);
			return family == null ? 0 : magicFind(tier(killer, family));
		});
		PlayerStats.addSource((player, out) -> {
			for (BestiaryFamily family : BestiaryFamily.values()) {
				int tier = tier(player, family);
				out.add(Stat.HEALTH, healthAt(tier));
				out.add(Stat.STRENGTH, strengthAt(tier));
			}
		});
		MainMenu.add(41, Icon.of(Items.ZOMBIE_HEAD).name("&6Bestiary").lore("&7Kills by mob family", "&7and the rewards for them"), BestiaryMenu::open);
		CommandRegistrationCallback.EVENT.register((dispatcher, context, selection) -> dispatcher.register(Commands.literal("bestiary")
			.executes(c -> {
				BestiaryMenu.open(c.getSource().getPlayerOrException());
				return 1;
			})));
	}

	/** Incursion waves and rift guardians: the incursion system says which mobs those are. */
	public static void setRiftSpawn(Predicate<MobProfile> isRiftSpawn) {
		riftSpawn = isRiftSpawn;
	}

	public static void setNemesis(Predicate<LivingEntity> isNemesis) {
		nemesis = isNemesis;
	}

	/** Which family a dying mob counts for. {@code profile} may be null when only the vanilla body is known. */
	public static @Nullable BestiaryFamily familyOf(LivingEntity mob, @Nullable MobProfile profile) {
		String typeId = profile == null ? Mobs.profile(mob).typeId() : profile.typeId();
		if (SeaCreatures.isCreature(typeId)) {
			return SeaCreatures.byId(typeId).lava() ? BestiaryFamily.LAVA_CREATURES : BestiaryFamily.SEA_CREATURES;
		}
		if (riftSpawn.test(profile == null ? Mobs.profile(mob) : profile)) {
			return BestiaryFamily.RIFT_SPAWN;
		}
		if (mob.level() instanceof ServerLevel level && level.getBiome(mob.blockPosition()).is(Biomes.DEEP_DARK)) {
			return BestiaryFamily.DEEP;
		}
		return BestiaryFamily.of(mob.getType());
	}

	private static int weight(LivingEntity mob, MobProfile profile) {
		return nemesis.test(mob) ? NEMESIS_WEIGHT : profile.tier() > 0 ? TIERED_WEIGHT : 1;
	}

	public static long kills(ServerPlayer player, BestiaryFamily family) {
		return Pool.sum(player.getUUID(), DATA, data -> data.kills.getOrDefault(family.id(), 0L));
	}

	public static int tier(ServerPlayer player, BestiaryFamily family) {
		return tierOf(kills(player, family));
	}

	public static void add(ServerPlayer player, BestiaryFamily family, int amount) {
		BestiaryData data = Profiles.of(player).get(DATA);
		long shared = kills(player, family);
		long before = data.kills.getOrDefault(family.id(), 0L);
		data.kills.put(family.id(), before + amount);
		Profiles.of(player).markDirty();
		// Coins come with the player's own tiers, so splitting a team never pays for the same tier twice.
		int tier = tierOf(before + amount);
		if (tierOf(shared) != tierOf(shared + amount)) {
			Pool.changed(Pool.members(player.getUUID()));
		}
		for (int reached = tierOf(before) + 1; reached <= tier; reached++) {
			Coins.give(player.getUUID(), coins(reached), Reason.MOB_KILL, family.displayName + " bestiary " + Txt.roman(reached));
			Txt.title(player, " ", "&7" + family.displayName + " Bestiary &f" + Txt.roman(reached) + " &8(+" + Txt.num(coins(reached)) + " coins)", 5, 40, 15);
			Sfx.playTo(player, SoundEvents.AMETHYST_BLOCK_CHIME, 0.7f, 1.2f);
		}
		if (tier > tierOf(before)) {
			PlayerStats.invalidate(player);
		}
	}

	/** 0 to 7: how many thresholds {@code kills} has reached. */
	public static int tierOf(long kills) {
		int tier = 0;
		while (tier < THRESHOLDS.length && kills >= THRESHOLDS[tier]) {
			tier++;
		}
		return tier;
	}

	public static long threshold(int tier) {
		return THRESHOLDS[tier - 1];
	}

	public static long coins(int tier) {
		return 500L * tier * tier;
	}

	/** Magic Find against the family: one point per tier. */
	public static double magicFind(int tier) {
		return tier;
	}

	/** One HP at tiers II, IV and VI. */
	public static int healthAt(int tier) {
		return tier / 2;
	}

	/** One strength at tier VII. */
	public static int strengthAt(int tier) {
		return tier >= MAX_TIER ? 1 : 0;
	}
}
