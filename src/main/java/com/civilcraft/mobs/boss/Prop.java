package com.civilcraft.mobs.boss;

import com.civilcraft.mobs.MobType;
import com.civilcraft.mobs.Mobs;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.phys.Vec3;

/**
 * Something in an arena that players can break (a banner, an anchor, a decoy): a motionless, invisible mob that
 * belongs to the fight, so it takes hits through the normal damage pipeline and shows its HP. Dress it with displays.
 * It is removed with the fight like any other add.
 */
public final class Prop {
	private final Mob mob;

	private Prop(Mob mob) {
		this.mob = mob;
	}

	/** Invisibility and fire resistance are effects because vanilla clears a plain invisible flag and burns undead in daylight. */
	public static Prop plant(BossFight fight, MobType type, Vec3 at) {
		Mob mob = Mobs.spawn(type, fight.level(), at, fight.owner());
		mob.setNoAi(true);
		mob.setSilent(true);
		mob.addEffect(new MobEffectInstance(MobEffects.INVISIBILITY, MobEffectInstance.INFINITE_DURATION, 0, false, false, false));
		mob.addEffect(new MobEffectInstance(MobEffects.FIRE_RESISTANCE, MobEffectInstance.INFINITE_DURATION, 0, false, false, false));
		return new Prop(mob);
	}

	public Mob mob() {
		return mob;
	}

	public boolean standing() {
		return mob.isAlive();
	}

	public Vec3 position() {
		return mob.position();
	}

	public void remove() {
		mob.discard();
	}
}
