package com.civilcraft.items.ability.marvel;

import com.civilcraft.items.AbilityUse;
import com.civilcraft.items.ability.slayer.Gear;
import com.civilcraft.stats.damage.Damage;
import com.civilcraft.stats.damage.Hit;
import com.civilcraft.vfx.Erupt;
import com.civilcraft.vfx.Sfx;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;

/** Hillfold Maul: the ground in front of you slides away in a line and gathers weight as it goes. */
public final class Landslide {
	public static final String MAUL = "hillfold_maul";

	static final double LENGTH = 12;
	static final double NEAR = 2;
	static final double FAR = 4;
	private static final double WIDTH = 1.5;
	private static final int SLOW = 40;
	private static final int SLOW_TICKS = 60;
	private static final int HEAPS = 4;

	private Landslide() {
	}

	/** Weapon hits dealt at {@code distance} blocks along the slide: 2 at your feet rising evenly to 4 at the far end. */
	public static double multiplier(double distance) {
		double t = Math.clamp(distance / LENGTH, 0, 1);
		return NEAR + (FAR - NEAR) * t;
	}

	public static boolean slide(AbilityUse use) {
		ServerPlayer player = use.player();
		ServerLevel level = player.level();
		Vec3 origin = player.position();
		Vec3 flat = Vec3.directionFromRotation(0, player.getYRot());
		Vec3 end = origin.add(flat.scale(LENGTH));
		for (int i = 1; i <= HEAPS; i++) {
			Erupt.spikes(level, origin.add(flat.scale(LENGTH * i / HEAPS)), 1.2 + 0.3 * i, 3 + i, Blocks.MOSSY_COBBLESTONE.defaultBlockState(), Erupt.Options.DEFAULT);
		}
		Sfx.play(level, origin, SoundEvents.ANVIL_LAND, 1.0f, 0.5f);
		Sfx.play(level, end, SoundEvents.STONE.breakSound().orElseThrow().value(), 1.5f, 0.6f);
		double base = Damage.meleeBase(player);
		Vec3 lift = new Vec3(0, 0.5, 0);
		for (LivingEntity enemy : Gear.along(player, origin.add(lift), end.add(lift), WIDTH)) {
			double distance = Math.sqrt(enemy.distanceToSqr(origin));
			Damage.deal(enemy, player, Hit.melee(base * multiplier(distance)).knockback(0.6));
			Gear.slow(enemy, SLOW, SLOW_TICKS);
		}
		return true;
	}
}
