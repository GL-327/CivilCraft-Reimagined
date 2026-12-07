package com.civilcraft.items.enchant;

import com.civilcraft.mobs.Mobs;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.TamableAnimal;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.player.Player;

/** Who the enchant effects may hurt or chase. */
public final class Targets {
	/** Max HP from which a mob counts as a boss for "bosses half" and "non-boss" rules. */
	private static final double BOSS_HP = 50_000;

	private Targets() {
	}

	public static boolean enemy(LivingEntity entity) {
		return entity.isAlive() && !(entity instanceof Player) && !(entity instanceof TamableAnimal) && (entity instanceof Enemy || Mobs.isTyped(entity));
	}

	public static boolean boss(LivingEntity entity) {
		return Mobs.isTyped(entity) && Mobs.profile(entity).maxHp() >= BOSS_HP;
	}
}
