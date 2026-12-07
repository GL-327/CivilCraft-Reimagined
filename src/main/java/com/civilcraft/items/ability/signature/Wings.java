package com.civilcraft.items.ability.signature;

import com.civilcraft.core.Tasks;
import com.civilcraft.items.AbilityUse;
import com.civilcraft.items.CustomItems;
import com.civilcraft.items.ability.gather.Worn;
import com.civilcraft.items.ability.slayer.PlayerState;
import com.civilcraft.stats.PlayerStats;
import com.civilcraft.stats.Stat;
import com.civilcraft.vfx.Displays;
import com.civilcraft.vfx.Scene;
import com.civilcraft.vfx.SceneVfx;
import com.civilcraft.vfx.Sfx;
import com.civilcraft.vfx.Xf;
import eu.pb4.polymer.virtualentity.api.elements.ItemDisplayElement;
import java.util.UUID;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;

/** Hermes Shoes: two seconds of sprinting unfold feather wings, and sneaking while winged dashes. */
public final class Wings {
	public static final String ID = "hermes_shoes";

	private static final int PERIOD = 2;
	private static final int SPRINT_TO_WING = 40;
	/** Pressing sneak ends the sprint, so the wings outlast it for a moment. */
	private static final int GRACE = 24;
	private static final double DASH = 7;
	private static final int DASH_COOLDOWN = 30;
	private static final int SAFE_TICKS = 80;
	private static final int PIECES = 6;
	private static final double COURIER_SPEED = 25;
	private static final double CARAVAN_FACTOR = 1.10;

	private static final class Stride {
		int sprinting;
		boolean winged;
		long wingsUntil;
		boolean sneaked;
		long dashReady;
		long safeUntil;
	}

	private static final PlayerState<Stride> STRIDES = PlayerState.of(Stride::new);
	private static final Worn FEATHERS = new Worn(Wings::wearing);

	private Wings() {
	}

	public static void init() {
		PlayerStats.addSource((player, out) -> {
			if (wearing(player) && player.level().getBlockState(player.blockPosition().below()).is(Blocks.DIRT_PATH)) {
				out.add(Stat.SPEED, COURIER_SPEED);
			}
		});
		ServerLifecycleEvents.SERVER_STARTED.register(server -> Tasks.every(PERIOD, Wings::tick));
	}

	/** How much faster a caravan the wearer escorts moves; 1 for everyone else. */
	public static double caravanSpeed(ServerPlayer player) {
		return wearing(player) ? CARAVAN_FACTOR : 1;
	}

	public static boolean wearing(ServerPlayer player) {
		return ID.equals(CustomItems.idOf(player.getItemBySlot(EquipmentSlot.FEET)));
	}

	/** The once-a-second passive: it only makes sure the wearer is on the ticker's list. */
	public static boolean watch(AbilityUse use) {
		STRIDES.get(use.player());
		return false;
	}

	private static void tick() {
		for (UUID id : STRIDES.ids()) {
			ServerPlayer player = Tasks.server().getPlayerList().getPlayer(id);
			Stride stride = STRIDES.peek(id);
			if (player == null || stride == null) {
				STRIDES.remove(id);
				continue;
			}
			if (!wearing(player)) {
				FEATHERS.show(player, false, Wings::wings);
				if (Tasks.tick() > stride.safeUntil) {
					STRIDES.remove(id);
				}
				continue;
			}
			long now = Tasks.tick();
			if (now < stride.safeUntil) {
				player.resetFallDistance();
			}
			stride.sprinting = player.isSprinting() ? stride.sprinting + PERIOD : 0;
			if (stride.sprinting >= SPRINT_TO_WING) {
				if (!stride.winged) {
					stride.winged = true;
					Sfx.play(player.level(), player.position(), SoundEvents.ELYTRA_FLYING, 0.8f, 1.6f);
				}
				stride.wingsUntil = now + GRACE;
			} else if (stride.winged && now > stride.wingsUntil) {
				stride.winged = false;
			}
			FEATHERS.show(player, stride.winged, Wings::wings);
			boolean sneaking = player.isShiftKeyDown();
			if (sneaking && !stride.sneaked && stride.winged && now >= stride.dashReady) {
				dash(player, stride);
			}
			stride.sneaked = sneaking;
		}
	}

	/** Feathers fanned out at the ankles; they follow the wearer's turns every other tick. */
	private static Scene wings(ServerPlayer player) {
		Scene scene = Scene.on(player).budget(SceneVfx.Kind.COSMETIC, PIECES);
		ItemDisplayElement[] feathers = new ItemDisplayElement[PIECES];
		for (int i = 0; i < PIECES; i++) {
			feathers[i] = scene.add(Displays.fullBright(Displays.item(new ItemStack(Items.FEATHER), feather(player, i))));
		}
		scene.every(PERIOD, () -> {
			for (int i = 0; i < PIECES; i++) {
				scene.tween(feathers[i], feather(player, i), PERIOD);
			}
		});
		return scene.start();
	}

	private static Xf feather(ServerPlayer player, int i) {
		float side = i % 2 == 0 ? 1 : -1;
		int row = i / 2;
		double yaw = Math.toRadians(player.getYRot());
		double right = side * (0.3 + row * 0.12);
		double back = 0.1 + row * 0.12;
		Vec3 offset = new Vec3(-Math.cos(yaw) * right + Math.sin(yaw) * back, 0.2 + row * 0.12, -Math.sin(yaw) * right - Math.cos(yaw) * back);
		return Xf.at(offset).rotY(-player.getYRot()).rotZ(side * (55 + row * 12)).scale(0.6f + row * 0.1f);
	}

	private static void dash(ServerPlayer player, Stride stride) {
		ServerLevel level = player.level();
		Vec3 start = player.position();
		Vec3 look = player.getLookAngle();
		Vec3 end = start;
		for (double d = 0.5; d <= DASH; d += 0.5) {
			Vec3 offset = look.scale(d);
			if (!level.noCollision(player, player.getBoundingBox().move(offset))) {
				break;
			}
			end = start.add(offset);
		}
		if (end.distanceToSqr(start) < 1) {
			return;
		}
		stride.dashReady = Tasks.tick() + DASH_COOLDOWN;
		stride.safeUntil = Tasks.tick() + SAFE_TICKS;
		Vec3 lift = new Vec3(0, 1, 0);
		trail(level, start.add(lift), end.add(lift));
		player.teleportTo(end.x, end.y, end.z);
		player.resetFallDistance();
		Sfx.play(level, end, SoundEvents.PHANTOM_FLAP, 1.2f, 1.4f);
	}

	/** Feathers left hanging along the line that drift down and fade. */
	private static void trail(ServerLevel level, Vec3 from, Vec3 to) {
		Scene scene = Scene.at(level, from);
		Vec3 line = to.subtract(from);
		int count = (int) Math.min(14, line.length() * 2);
		ItemDisplayElement[] feathers = new ItemDisplayElement[count];
		for (int i = 0; i < count; i++) {
			feathers[i] = scene.add(Displays.fullBright(Displays.item(new ItemStack(Items.FEATHER), Xf.at(line.scale((i + 0.5) / count)).scale(0.6f))));
		}
		scene.at(1, () -> {
			for (int i = 0; i < count; i++) {
				scene.tween(feathers[i], Xf.at(line.scale((i + 0.5) / count)).move(0, -0.8 - 0.05 * i, 0).scale(0.05f).rotZ(180), 16 + i);
			}
		});
		scene.lifetime(34).start();
		Sfx.line(level, from, to, ParticleTypes.CLOUD, 0.8);
	}
}
