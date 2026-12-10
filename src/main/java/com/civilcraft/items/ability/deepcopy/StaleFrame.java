package com.civilcraft.items.ability.deepcopy;

import com.civilcraft.core.Tasks;
import com.civilcraft.items.AbilityUse;
import com.civilcraft.items.ability.BowShots;
import com.civilcraft.items.ability.slayer.Gear;
import com.civilcraft.items.ability.slayer.PlayerState;
import com.civilcraft.vfx.Fx;
import com.civilcraft.vfx.Sfx;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.projectile.arrow.AbstractArrow;
import net.minecraft.world.entity.projectile.arrow.Arrow;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.phys.Vec3;

/** Stale Frame Bow: for a few seconds every full draw is drawn again a second later, from the place you stood and along the line you shot. */
public final class StaleFrame {
	public static final String BOW = "stale_frame_bow";

	static final int WINDOW = 140;
	static final int DELAY = 20;
	static final double SHARE = 0.8;
	private static final PlayerState<long[]> OPEN = PlayerState.of(() -> new long[1]);
	private static boolean ready;

	private StaleFrame() {
	}

	public static void init() {
		if (ready) {
			return;
		}
		ready = true;
		BowShots.init();
		BowShots.FULL_DRAW.register((shooter, arrow) -> {
			if (Gear.weaponForm(shooter, BOW) > 0 && isOpen(shooter)) {
				replay(shooter, arrow);
			}
		});
	}

	public static boolean isOpen(ServerPlayer player) {
		return OPEN.get(player)[0] > Tasks.tick();
	}

	/** The cast: opens the window and shows it as an aura of glitch blocks and a scan ring at your feet. */
	public static boolean open(AbilityUse use) {
		ServerPlayer player = use.player();
		ServerLevel level = player.level();
		OPEN.get(player)[0] = Tasks.tick() + WINDOW;
		Fx.ring(level, player.position(), 3.2, Glitch.CYAN, 16, "ring_dotted");
		Glitch.scan(level, player.position(), player.getYRot(), 6, 6, Glitch.MAGENTA, 18);
		Fx.aura(player, Glitch.CYAN, WINDOW, "glitch_blocks");
		Sfx.play(level, player.position(), SoundEvents.BEACON_ACTIVATE, 0.8f, 1.8f);
		return true;
	}

	private static void replay(ServerPlayer shooter, AbstractArrow arrow) {
		ServerLevel level = shooter.level();
		Vec3 where = arrow.position();
		Vec3 velocity = arrow.getDeltaMovement();
		Vec3 foot = shooter.position();
		ItemStack weapon = arrow.getWeaponItem();
		// Beat one: the pose you shot from is left standing in the air and a ring marks the floor under it.
		Fx.afterimage(shooter, Glitch.CYAN, DELAY);
		Fx.ring(level, foot, 1.4, Glitch.MAGENTA, DELAY, "ring_dotted");
		// Beat two: the old frame stutters just before it comes back.
		Tasks.later(DELAY - 6, () -> Glitch.blocks(level, where, 0.9, Glitch.MAGENTA, 8));
		// Beat three: the arrow is loosed again from where it first left the bow.
		Tasks.later(DELAY, () -> {
			if (!shooter.isAlive() || shooter.isRemoved()) {
				return;
			}
			Arrow copy = new Arrow(level, shooter, new ItemStack(Items.ARROW), weapon);
			copy.setPos(where);
			copy.pickup = AbstractArrow.Pickup.DISALLOWED;
			// Spawned slower than a full draw so it is not mistaken for one, then given its real speed.
			copy.setDeltaMovement(velocity.scale(SHARE));
			level.addFreshEntity(copy);
			copy.setDeltaMovement(velocity);
			Vec3 aim = velocity.normalize();
			Fx.bolt(level, where, where.add(aim.scale(6)), Glitch.MAGENTA, 6);
			Glitch.blocks(level, where, 0.7, Glitch.CYAN, 6);
			Sfx.play(level, where, SoundEvents.CROSSBOW_SHOOT, 1.0f, 1.5f);
		});
	}
}
