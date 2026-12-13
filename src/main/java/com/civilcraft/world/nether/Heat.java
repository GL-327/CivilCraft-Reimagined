package com.civilcraft.world.nether;

import com.civilcraft.core.Tasks;
import com.civilcraft.core.config.Config;
import com.civilcraft.core.hud.ActionBar;
import com.civilcraft.core.hud.Sidebar;
import com.civilcraft.core.text.Txt;
import com.civilcraft.items.ability.gather.Buffs;
import com.civilcraft.items.relic.Relics;
import com.civilcraft.stats.Stat;
import com.civilcraft.stats.StatMap;
import com.civilcraft.stats.Vitals;
import com.civilcraft.stats.damage.Damage;
import com.civilcraft.stats.damage.Hit;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import net.fabricmc.fabric.api.entity.event.v1.ServerPlayerEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Heat builds on a player for as long as they stay in the Nether, from 0 to 100. How fast depends on the ground, on lava
 * close by, on being on fire and on what they wear. At 50 wounds close slowly. At 80 the player slows and starts to burn
 * a little each second, though that alone never kills. At 100 it does.
 *
 * <p>It comes down by leaving, by standing beside ice or snow the player brought, by a Coolant Flask and by gear: each
 * piece of the three nether sets slows it and a full Kilnplate stops it. Fire Resistance halves it.
 */
public final class Heat {
	public static final double MAX = 100;
	static final double HOT = 50;
	static final double SCORCHING = 80;
	/** Heat a second on the open wastes with nothing else going on: a little over four minutes from cold to the top. */
	static final double BASE = 0.4;
	static final double BY_LAVA = 0.6;
	static final double BURNING = 1.5;
	private static final double BY_ICE = 3;
	private static final double OUTSIDE = 5;
	private static final double WARDED = 2;
	private static final int REACH = 3;
	private static final double SCORCH_SHARE = 0.015;
	private static final double STROKE_SHARE = 0.05;

	private static final Map<UUID, Double> HEAT = new HashMap<>();
	/** Until which tick a Coolant Flask keeps halving what a player gains. */
	private static final Map<UUID, Long> COOLED = new HashMap<>();
	private static final Set<UUID> TOLD = new HashSet<>();

	private Heat() {
	}

	static void init() {
		Sidebar.addLine(60, player -> Nether.in(player) && Config.get().netherHeat && Nether.exposed(player)
			? Txt.of("&6Heat ").copy().append(Txt.bar(of(player) / MAX, 12, colour(of(player)), 0x553322)).append(Txt.of(" &f" + (int) of(player) + "%"))
			: null);
		ServerPlayerEvents.LEAVE.register(player -> forget(player.getUUID()));
		// Whoever reatomises comes back cold.
		ServerPlayerEvents.AFTER_RESPAWN.register((old, player, alive) -> HEAT.remove(player.getUUID()));
		ServerLifecycleEvents.SERVER_STOPPED.register(server -> {
			HEAT.clear();
			COOLED.clear();
			TOLD.clear();
		});
	}

	private static void forget(UUID id) {
		HEAT.remove(id);
		COOLED.remove(id);
		TOLD.remove(id);
	}

	public static double of(ServerPlayer player) {
		return HEAT.getOrDefault(player.getUUID(), 0.0);
	}

	/** Adds heat from something that is not the air: a vent, an ember, the Stoker standing close. What the player wears still counts. */
	public static void add(ServerPlayer player, double amount) {
		if (Config.get().netherHeat && Nether.exposed(player)) {
			HEAT.merge(player.getUUID(), amount * (1 - ward(player)), (a, b) -> Math.min(MAX, a + b));
		}
	}

	/** Takes heat off at once and halves what the player gains for {@code ticks}. */
	public static void cool(ServerPlayer player, double amount, int ticks) {
		HEAT.computeIfPresent(player.getUUID(), (id, heat) -> Math.max(0, heat - amount));
		COOLED.put(player.getUUID(), Tasks.tick() + ticks);
	}

	/** The share of heat a player's gear keeps off, from 0 to 1. A full Kilnplate keeps all of it off. */
	public static double ward(ServerPlayer player) {
		int kiln = Nether.pieces(player, Nether.KILNPLATE);
		if (kiln >= 4) {
			return 1;
		}
		double ward = 0.2 * kiln + 0.08 * Nether.pieces(player, Nether.SOULWICK) + 0.08 * Nether.pieces(player, Nether.WARPSTRIDE)
			+ (Relics.has(player, Nether.COIL) ? 0.3 : 0);
		return Math.min(0.9, ward);
	}

	/** Heat gained in one second. {@code ward} is the share gear keeps off. */
	static double gain(Nether.Zone zone, boolean byLava, boolean burning, boolean fireResistant, boolean cooled, double ward) {
		double gain = BASE * zone.heat + (byLava ? BY_LAVA : 0) + (burning ? BURNING : 0);
		if (fireResistant) {
			gain /= 2;
		}
		if (cooled) {
			gain /= 2;
		}
		return gain * (1 - Math.clamp(ward, 0, 1));
	}

	static void tick(ServerPlayer player) {
		UUID id = player.getUUID();
		double before = of(player);
		if (!Nether.in(player) || !Config.get().netherHeat || !Nether.exposed(player)) {
			// Also once more at nothing, so the slow healing does not outlast the heat for someone who came back cold.
			if (before > 0 || Buffs.has(player, "heat_hot")) {
				set(player, before - OUTSIDE, before);
			}
			return;
		}
		ServerLevel level = player.level();
		BlockPos feet = player.blockPosition();
		boolean lava = false;
		boolean ice = false;
		BlockPos.MutableBlockPos at = new BlockPos.MutableBlockPos();
		for (int x = -REACH; x <= REACH && !ice; x++) {
			for (int z = -REACH; z <= REACH && !ice; z++) {
				for (int y = -1; y <= 1; y++) {
					at.set(feet.getX() + x, feet.getY() + y, feet.getZ() + z);
					BlockState state = level.getBlockState(at);
					if (cold(state)) {
						ice = true;
						break;
					}
					lava |= state.getFluidState().is(FluidTags.LAVA);
				}
			}
		}
		double ward = ward(player);
		Long cooled = COOLED.get(id);
		double change = ice ? -BY_ICE : ward >= 1 ? -WARDED
			: gain(Nether.zone(level, feet), lava, player.isOnFire(), player.hasEffect(MobEffects.FIRE_RESISTANCE), cooled != null && cooled > Tasks.tick(), ward)
				* Config.get().netherHeatRate;
		if (TOLD.add(id)) {
			Txt.send(player, "&6Heat. &7It builds for as long as you stay down here, faster by lava and on basalt. Ice or snow you set down cools you, "
				+ "and so do a Coolant Flask and the gear made from what lives here. It is on your sidebar.");
		}
		set(player, before + change, before);
	}

	/** Stores the new heat and does what it does: the slow healing, the slowing, the burning and the word when a line is crossed. */
	private static void set(ServerPlayer player, double wanted, double before) {
		double heat = Math.clamp(wanted, 0, MAX);
		if (heat <= 0) {
			HEAT.remove(player.getUUID());
		} else {
			HEAT.put(player.getUUID(), heat);
		}
		Buffs.set(player, "heat_hot", heat >= HOT, StatMap.of(Stat.HEALTH_REGEN, -40), null);
		if (heat >= HOT && before < HOT) {
			ActionBar.flash(player, Txt.of("&6The heat is getting to you. Wounds close slowly."), 60);
		}
		if (heat >= SCORCHING) {
			if (before < SCORCHING) {
				ActionBar.flash(player, Txt.of("&cYou are scorching. Cool down or get out."), 60);
			}
			player.addEffect(new MobEffectInstance(MobEffects.SLOWNESS, 40, 0, true, false, true));
			double max = Vitals.maxHp(player);
			// Scorching wears a player down to a quarter and stops. Only the top of the scale kills.
			if (heat >= MAX) {
				player.igniteForSeconds(2);
				Damage.deal(player, null, Hit.trueDamage(max * STROKE_SHARE).ignoringIFrames());
			} else if (Vitals.hp(player) > max * 0.25) {
				Damage.deal(player, null, Hit.trueDamage(max * SCORCH_SHARE).ignoringIFrames());
			}
		}
	}

	private static boolean cold(BlockState state) {
		return state.is(Blocks.ICE) || state.is(Blocks.PACKED_ICE) || state.is(Blocks.BLUE_ICE) || state.is(Blocks.SNOW_BLOCK) || state.is(Blocks.POWDER_SNOW);
	}

	private static int colour(double heat) {
		return heat >= SCORCHING ? 0xFF3B1E : heat >= HOT ? 0xFF8A2A : 0xFFC85A;
	}
}
