package com.civilcraft.items;

import com.civilcraft.items.ability.slayer.Gear;
import com.civilcraft.stats.damage.DamageEvents;
import com.civilcraft.stats.damage.Hit;
import com.civilcraft.stats.damage.Strike;
import com.civilcraft.vfx.Sfx;
import com.civilcraft.vfx.Shockwave;
import net.minecraft.network.protocol.game.ClientboundSetEntityMotionPacket;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.phys.Vec3;

/**
 * What every mace does. The further its wielder fell onto the target, the harder the blow lands, and a blow that lands
 * breaks the fall. A mace is slow on flat ground, so the drop is the point of it.
 */
public final class Maces {
	/** A drop shorter than this is only a hop. */
	static final double LEAST_FALL = 1.5;
	/** Falling further than this adds nothing more. */
	static final double MOST_FALL = 12;
	/** Percent of the hit added for each block fallen. */
	static final double PERCENT_A_BLOCK = 15;
	/** From this many blocks the ground round the target jumps too. */
	private static final double HEAVY_FALL = 5;
	private static boolean hooked;

	private Maces() {
	}

	/** The tooltip entry every mace carries. The blow itself is worked out in {@link #onStrike}. */
	public static Ability smash() {
		return Ability.of("Smash", Trigger.ON_HIT, "Dropping onto a target adds " + (int) PERCENT_A_BLOCK + "% to the hit for every block you fell, up to "
			+ (int) MOST_FALL + " blocks. A blow that lands breaks your fall.", Gear::onEvents);
	}

	public static synchronized void init() {
		if (hooked) {
			return;
		}
		hooked = true;
		DamageEvents.BEFORE_HIT.register(Maces::onStrike);
	}

	/** Percent added to a mace hit after falling this far. */
	static double bonusPercent(double fallen) {
		return fallen < LEAST_FALL ? 0 : Math.min(fallen, MOST_FALL) * PERCENT_A_BLOCK;
	}

	private static void onStrike(Strike strike) {
		ServerPlayer player = strike.player();
		// Only a swing of the weapon itself: a hit dealt by an ability has no vanilla source.
		if (player == null || strike.kind() != Hit.Kind.MELEE || strike.source() == null || strike.source().getDirectEntity() != player) {
			return;
		}
		CustomItem item = CustomItems.of(player.getMainHandItem());
		if (item == null || item.kind() != ItemKind.MACE) {
			return;
		}
		double fallen = player.fallDistance;
		double bonus = bonusPercent(fallen);
		if (bonus <= 0) {
			return;
		}
		strike.addPercent(bonus);
		strike.onLand(() -> land(player, strike.victim().position(), fallen));
	}

	private static void land(ServerPlayer player, Vec3 at, double fallen) {
		ServerLevel level = player.level();
		player.resetFallDistance();
		Vec3 motion = player.getDeltaMovement();
		player.setDeltaMovement(motion.x, 0.05, motion.z);
		player.connection.send(new ClientboundSetEntityMotionPacket(player));
		boolean heavy = fallen >= HEAVY_FALL;
		Sfx.play(level, at, heavy ? SoundEvents.MACE_SMASH_GROUND_HEAVY : SoundEvents.MACE_SMASH_GROUND, 1f, 1f);
		if (heavy) {
			Shockwave.ring(level, at, 3, new Shockwave.Options(1, 0.5, 3, 1.15));
		}
	}
}
