package com.civilcraft.items.ability.signature;

import com.civilcraft.core.Tasks;
import com.civilcraft.core.hud.ActionBar;
import com.civilcraft.core.text.Txt;
import com.civilcraft.items.AbilityUse;
import com.civilcraft.items.ability.slayer.Gear;
import com.civilcraft.stats.damage.Damage;
import com.civilcraft.stats.damage.DamageEvents;
import com.civilcraft.stats.damage.Hit;
import com.civilcraft.vfx.Beam;
import com.civilcraft.vfx.Displays;
import com.civilcraft.vfx.Scene;
import com.civilcraft.vfx.Sfx;
import com.civilcraft.vfx.Shockwave;
import com.civilcraft.vfx.Xf;
import eu.pb4.polymer.virtualentity.api.elements.BlockDisplayElement;
import eu.pb4.polymer.virtualentity.api.elements.ItemDisplayElement;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/** Harvey's Stick: throw it, everything near where it lands is dragged in, and Biscuit brings it back. */
public final class Harvey {
	public static final String ID = "harveys_stick";

	private static final double THROW_RANGE = 18;
	private static final double YANK_RADIUS = 7;
	private static final double BURST_RADIUS = 4;
	private static final double BURST_BASE = 1_200;
	private static final int FLIGHT_TICKS = 12;
	private static final int YANK_TICKS = 10;
	private static final int FETCH_TICKS = 120;
	private static final int GOOD_BOY_TICKS = 80;
	private static final int MAX_TETHERS = 8;
	private static final int CORD = 0xB08A5A;

	/** Enemies that were yanked, and until when every player hits them 15% harder. */
	private static final Map<UUID, Long> GOOD_BOY = new HashMap<>();

	private Harvey() {
	}

	public static void init() {
		ServerLifecycleEvents.SERVER_STOPPED.register(server -> GOOD_BOY.clear());
		DamageEvents.BEFORE_HIT.register(strike -> {
			Long until = strike.player() == null ? null : GOOD_BOY.get(strike.victim().getUUID());
			if (until != null && until > Tasks.tick()) {
				strike.addPercent(15);
			}
		});
	}

	public static boolean fetch(AbilityUse use) {
		ServerPlayer player = use.player();
		ServerLevel level = player.level();
		Vec3 eye = player.getEyePosition();
		Vec3 far = eye.add(player.getLookAngle().scale(THROW_RANGE));
		Vec3 stop = level.clip(new ClipContext(eye, far, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, player)).getLocation();
		Vec3 down = level.clip(new ClipContext(stop.add(0, 0.5, 0), stop.add(0, -24, 0), ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, player)).getLocation();
		if (stop.y - down.y > 23) {
			ActionBar.flash(player, Txt.of("&cNothing to plant it in"), 30);
			return false;
		}
		Vec3 landing = down;
		Vec3 hand = eye.add(player.getLookAngle().scale(0.6)).add(0, -0.3, 0);
		Scene scene = Scene.at(level, landing);
		ItemDisplayElement stick = scene.add(Displays.fullBright(Displays.item(new ItemStack(Items.STICK), Xf.at(hand.subtract(landing)).scale(1.2f))));
		Dog dog = new Dog(scene, player.position().subtract(landing));
		double arc = Math.min(5, hand.distanceTo(landing) * 0.3);
		scene.at(1, () -> scene.tween(stick, Xf.at(hand.add(landing).scale(0.5).subtract(landing)).move(0, arc, 0).scale(1.2f).rotZ(540), FLIGHT_TICKS / 2));
		scene.at(1 + FLIGHT_TICKS / 2, () -> scene.tween(stick, Xf.at(0, 0.7, 0).scale(1.6f).rotZ(1080), FLIGHT_TICKS / 2));
		scene.at(FLIGHT_TICKS + 2, () -> {
			scene.tween(stick, Xf.at(0, 0.9, 0).scale(1.8f).rotZ(45), 2);
			Sfx.play(level, landing, SoundEvents.WOOD.placeSound().orElseThrow().value(), 1.4f, 0.8f);
			Sfx.burst(level, landing.add(0, 0.2, 0), ParticleTypes.CRIT, 8, 0.2);
			yank(player, scene, landing, stick);
		});
		dog.run(scene, landing, stick, FLIGHT_TICKS - 2, hand, player);
		scene.lifetime(FETCH_TICKS + 4).start();
		return true;
	}

	private static void yank(ServerPlayer player, Scene scene, Vec3 landing, ItemDisplayElement stick) {
		ServerLevel level = player.level();
		List<LivingEntity> caught = Gear.nearby(level, landing, YANK_RADIUS, Gear.enemies(player));
		Vec3 top = landing.add(0, 1.4, 0);
		List<Beam> cords = new ArrayList<>();
		long until = Tasks.tick() + YANK_TICKS + GOOD_BOY_TICKS;
		GOOD_BOY.values().removeIf(t -> t <= Tasks.tick());
		for (LivingEntity enemy : caught) {
			GOOD_BOY.put(enemy.getUUID(), until);
			if (cords.size() < MAX_TETHERS) {
				cords.add(Beam.sustain(level, top, centre(enemy), new Beam.Options(CORD, 0.05f, 10, false)));
			}
		}
		int[] left = {YANK_TICKS};
		Tasks.Handle[] pull = new Tasks.Handle[1];
		pull[0] = Tasks.every(1, () -> {
			left[0]--;
			for (int i = 0; i < caught.size(); i++) {
				LivingEntity enemy = caught.get(i);
				if (!Gear.resistsControl(enemy) && enemy.isAlive()) {
					Vec3 to = landing.subtract(enemy.position());
					double speed = Math.min(1.8, Math.sqrt(to.x * to.x + to.z * to.z) / (left[0] + 1) * 1.15);
					Vec3 push = to.normalize().scale(speed);
					enemy.setDeltaMovement(push.x, Math.max(0.1, enemy.getDeltaMovement().y), push.z);
					enemy.syncVelocity = true;
				}
				if (i < cords.size()) {
					cords.get(i).aim(top, centre(enemy));
				}
			}
			if (left[0] <= 0) {
				pull[0].cancel();
				cords.forEach(Beam::stop);
				burst(player, landing);
			}
		});
	}

	private static void burst(ServerPlayer player, Vec3 landing) {
		ServerLevel level = player.level();
		Shockwave.ring(level, landing, BURST_RADIUS, Shockwave.Options.DEFAULT);
		Sfx.impactStack(level, landing, 1.4f);
		if (player.isAlive()) {
			Damage.area(level, landing, BURST_RADIUS, player, Hit.ability(BURST_BASE, 1.0).ignoringIFrames().knockback(0.4), Gear.enemies(player));
		}
	}

	private static Vec3 centre(LivingEntity entity) {
		return entity.position().add(0, entity.getBbHeight() * 0.6, 0);
	}

	/**
	 * Biscuit: a wool head and a bone body that trot out to the stick and bring it back, arriving as the cooldown ends.
	 * Positions are kept relative to the scene's anchor, the landing spot.
	 */
	private static final class Dog {
		private static final float SCALE = 0.55f;

		private final BlockDisplayElement head;
		private final ItemDisplayElement body;
		private final ItemDisplayElement tail;
		private Vec3 pos;
		private float yaw;
		private int step;
		private boolean carrying;

		Dog(Scene scene, Vec3 start) {
			this.pos = start;
			this.head = scene.add(Displays.block(Blocks.WOOL.white().defaultBlockState(), Xf.at(start).scale(0.01f)));
			this.body = scene.add(Displays.item(new ItemStack(Items.BONE), Xf.at(start).scale(0.01f)));
			this.tail = scene.add(Displays.item(new ItemStack(Items.BONE), Xf.at(start).scale(0.01f)));
		}

		void run(Scene scene, Vec3 landing, ItemDisplayElement stick, int outFrom, Vec3 hand, ServerPlayer owner) {
			Vec3 start = pos;
			Vec3 fetchAt = Vec3.ZERO;
			int outTicks = 14;
			int backFrom = FETCH_TICKS - 26;
			scene.at(1, () -> place(scene, start, 4));
			scene.every(2, () -> {
				int t = ++step * 2;
				if (t <= outFrom) {
					return;
				}
				Vec3 goal;
				if (t < outFrom + outTicks) {
					goal = lerp(start, fetchAt.add(0.8, 0, 0.8), (t - outFrom) / (double) outTicks);
				} else if (t < backFrom) {
					goal = fetchAt.add(0.8, 0, 0.8);
					carrying = true;
				} else {
					Vec3 home = owner.position().subtract(landing).add(0.8, 0, 0);
					goal = lerp(fetchAt.add(0.8, 0, 0.8), home, Math.min(1, (t - backFrom) / 24.0));
					carrying = true;
				}
				face(goal);
				pos = goal.add(0, Math.abs(Math.sin(t * 0.9)) * 0.12, 0);
				place(scene, pos, 2);
				if (carrying) {
					scene.tween(stick, Xf.at(pos.add(0, 0.55, 0)).scale(1.0f).rotZ(90), 2);
				}
			});
			scene.at(FETCH_TICKS, () -> Sfx.burst(owner.level(), owner.position().add(0, 1.4, 0), ParticleTypes.HEART, 3, 0.2));
		}

		private void face(Vec3 goal) {
			Vec3 d = goal.subtract(pos);
			if (d.x * d.x + d.z * d.z > 1e-4) {
				yaw = (float) Math.toDegrees(Math.atan2(-d.x, d.z));
			}
		}

		private void place(Scene scene, Vec3 at, int ticks) {
			scene.tween(head, Xf.at(at.add(0, 0.55, 0)).rotY(yaw).scale(0.3f).centered(), ticks);
			scene.tween(body, Xf.at(at.add(0, 0.3, 0)).rotY(yaw).rotX(90).scale(SCALE * 1.6f), ticks);
			scene.tween(tail, Xf.at(at.add(0, 0.45, 0)).rotY(yaw).rotX(-35).scale(SCALE * 0.7f), ticks);
		}

		private static Vec3 lerp(Vec3 a, Vec3 b, double t) {
			return a.add(b.subtract(a).scale(Math.clamp(t, 0, 1)));
		}
	}
}
