package com.civilcraft.stats.damage;

import com.civilcraft.core.Ids;
import com.civilcraft.stats.PlayerStats;
import com.civilcraft.stats.Stat;
import com.civilcraft.stats.StatMap;
import net.fabricmc.fabric.api.attachment.v1.AttachmentRegistry;
import net.fabricmc.fabric.api.attachment.v1.AttachmentType;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerEntityEvents;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.projectile.arrow.AbstractArrow;
import net.minecraft.world.entity.projectile.arrow.ThrownTrident;
import org.jspecify.annotations.Nullable;

/**
 * Arrows and thrown tridents carry the shooter's offensive stats from the moment they are fired, so swapping gear
 * while an arrow is in the air changes nothing. Not saved: an arrow reloaded from disk hits like a vanilla one.
 */
final class Shots {
	record Shot(double damage, double strength, double critChance, double critDamage, double draw) {
	}

	private static final double BOW_FULL_SPEED = 3.0;
	private static final double TRIDENT_FULL_SPEED = 2.5;

	private static final AttachmentType<Shot> SHOT = AttachmentRegistry.create(Ids.of("shot"));

	private Shots() {
	}

	static void init() {
		ServerEntityEvents.ENTITY_LOAD.register((entity, level) -> {
			if (entity instanceof AbstractArrow arrow && !arrow.isLoadedFromDisk() && arrow.getOwner() instanceof ServerPlayer shooter) {
				arrow.setAttached(SHOT, snapshot(arrow, shooter));
			}
		});
	}

	static @Nullable Shot of(@Nullable Entity projectile) {
		return projectile == null ? null : projectile.getAttached(SHOT);
	}

	private static Shot snapshot(AbstractArrow arrow, ServerPlayer shooter) {
		StatMap stats = PlayerStats.of(shooter);
		double full = arrow instanceof ThrownTrident ? TRIDENT_FULL_SPEED : BOW_FULL_SPEED;
		double draw = CombatMath.drawScale(arrow.getDeltaMovement().length(), full);
		return new Shot(stats.get(Stat.DAMAGE), stats.get(Stat.STRENGTH), stats.get(Stat.CRIT_CHANCE), stats.get(Stat.CRIT_DAMAGE), draw);
	}
}
