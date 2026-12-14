package com.civilcraft.items.ability;

import com.civilcraft.items.ability.slayer.PlayerState;
import net.fabricmc.fabric.api.event.Event;
import net.fabricmc.fabric.api.event.EventFactory;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerEntityEvents;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.projectile.arrow.AbstractArrow;
import net.minecraft.world.entity.projectile.arrow.Arrow;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.phys.Vec3;

/** What bows with shot effects need: a callback for every fully drawn arrow and a way to loose extra arrows. */
public final class BowShots {
	@FunctionalInterface
	public interface FullDraw {
		void fired(ServerPlayer shooter, AbstractArrow arrow);
	}

	public static final Event<FullDraw> FULL_DRAW = EventFactory.createArrayBacked(FullDraw.class, listeners -> (shooter, arrow) -> {
		for (FullDraw listener : listeners) {
			listener.fired(shooter, arrow);
		}
	});

	/** Arrows leave a vanilla bow at 3 blocks per tick when fully drawn. */
	private static final double FULL_SPEED = 3.0;
	private static final double FULL_DRAW_FRACTION = 0.97;

	private static final PlayerState<boolean[]> LAST_FULL = PlayerState.of(() -> new boolean[1]);
	private static boolean spawningExtra;
	private static boolean ready;

	private BowShots() {
	}

	/** Every ability that listens for a full draw calls this, so only the first call counts. A second listener would fire each shot twice. */
	public static void init() {
		if (ready) {
			return;
		}
		ready = true;
		ServerEntityEvents.ENTITY_LOAD.register((entity, level) -> {
			if (spawningExtra || !(entity instanceof AbstractArrow arrow) || arrow.isLoadedFromDisk() || !(arrow.getOwner() instanceof ServerPlayer shooter)) {
				return;
			}
			boolean full = arrow.getDeltaMovement().length() >= FULL_SPEED * FULL_DRAW_FRACTION;
			LAST_FULL.get(shooter)[0] = full;
			if (full) {
				FULL_DRAW.invoker().fired(shooter, arrow);
			}
		});
	}

	/** Whether the last arrow the player loosed was fully drawn. Their hits cannot say which arrow they come from. */
	public static boolean lastShotWasFull(ServerPlayer player) {
		boolean[] last = LAST_FULL.peek(player.getUUID());
		return last != null && last[0];
	}

	/** Angles in degrees that spread {@code count} projectiles evenly over {@code spread} degrees, centred on zero. */
	public static double[] fan(int count, double spread) {
		double[] angles = new double[count];
		for (int i = 0; i < count && count > 1; i++) {
			angles[i] = -spread / 2 + spread * i / (count - 1);
		}
		return angles;
	}

	/**
	 * Looses a copy of {@code source} turned {@code yawDegrees} to the side. Damage follows the draw, which is read from the
	 * launch speed when the arrow enters the world, so it is spawned at {@code damageFraction} of the speed and given its full speed after.
	 */
	public static void extraArrow(ServerPlayer owner, AbstractArrow source, double yawDegrees, double damageFraction) {
		ServerLevel level = owner.level();
		Vec3 velocity = source.getDeltaMovement();
		Arrow copy = new Arrow(level, owner, new ItemStack(Items.ARROW), source.getWeaponItem());
		copy.setPos(source.position());
		copy.pickup = AbstractArrow.Pickup.DISALLOWED;
		copy.setDeltaMovement(velocity.scale(damageFraction));
		spawningExtra = true;
		try {
			level.addFreshEntity(copy);
		} finally {
			spawningExtra = false;
		}
		copy.setDeltaMovement(velocity.yRot((float) -Math.toRadians(yawDegrees)));
	}
}
