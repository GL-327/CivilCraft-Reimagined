package com.civilcraft.items.ability.catalogue;

import com.civilcraft.core.Tasks;
import com.civilcraft.items.AbilityUse;
import com.civilcraft.items.ability.slayer.Gear;
import com.civilcraft.items.ability.slayer.PlayerState;
import com.civilcraft.stats.damage.Damage;
import com.civilcraft.stats.damage.Hit;
import com.civilcraft.vfx.Displays;
import com.civilcraft.vfx.Fx;
import com.civilcraft.vfx.Scene;
import com.civilcraft.vfx.SceneVfx;
import com.civilcraft.vfx.Sfx;
import com.civilcraft.vfx.Xf;
import eu.pb4.polymer.virtualentity.api.elements.ItemDisplayElement;
import java.util.List;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/** N-17-TD "Copy Dagger": one dagger, copied twice. Throw the copy, then trade places with it. */
public final class CopyDagger {
	public static final String ID = "n_17_td";

	static final double SPEED = 2.4;
	static final double RANGE = 20;
	static final int STAYS = 160;
	static final double STAB_HITS = 2.5;
	static final double SWAP_HITS = 4;
	static final int SWAP_HOLD = 20;
	private static final int CYAN = 0x7FE0FF;
	private static final int WHITE = 0xEAFBFF;

	private static final class Copy {
		boolean out;
		boolean flying;
		Vec3 pos = Vec3.ZERO;
		Vec3 dir = Vec3.ZERO;
		Vec3 origin = Vec3.ZERO;
		double travelled;
		int age;
		@Nullable LivingEntity stuck;
		Scene scene;
		ItemDisplayElement blade;
		Tasks.Handle loop;

		void drop() {
			out = false;
			flying = false;
			stuck = null;
			if (loop != null) {
				loop.cancel();
			}
			if (scene != null) {
				scene.stop();
			}
		}
	}

	private static final PlayerState<Copy> COPIES = PlayerState.of(Copy::new, Copy::drop);

	private CopyDagger() {
	}

	public static boolean toss(AbilityUse use) {
		ServerPlayer player = use.player();
		Copy copy = COPIES.get(player);
		if (copy.out) {
			return false;
		}
		ServerLevel level = use.level();
		Vec3 look = player.getLookAngle();
		copy.out = true;
		copy.flying = true;
		copy.stuck = null;
		copy.age = 0;
		copy.travelled = 0;
		copy.dir = look;
		copy.pos = player.getEyePosition().add(look.scale(0.8));
		copy.origin = copy.pos;
		Scene scene = Scene.at(level, copy.origin).budget(SceneVfx.Kind.COSMETIC, 1);
		copy.blade = scene.add(Displays.fullBright(Displays.item(new ItemStack(Items.IRON_SWORD), pose(Vec3.ZERO, look))));
		copy.scene = scene.lifetime(STAYS + 40).start();
		Fx.burst(level, copy.pos, 0.8, CYAN, 6, 7, "spark");
		Fx.afterimage(player, CYAN, 8);
		Sfx.play(level, copy.pos, SoundEvents.PLAYER_ATTACK_SWEEP, 1.0f, 1.5f);
		copy.loop = Tasks.every(1, () -> fly(player, copy, level));
		return true;
	}

	private static Xf pose(Vec3 rel, Vec3 dir) {
		return Xf.at(rel).aim(dir.x, dir.y, dir.z).rotX(-45).scale(0.8f);
	}

	private static void fly(ServerPlayer player, Copy copy, ServerLevel level) {
		if (!Cat.on(player) || player.level() != level || ++copy.age > STAYS) {
			if (copy.out) {
				Fx.burst(level, copy.pos, 1.0, CYAN, 8, 8, "spark");
			}
			copy.drop();
			return;
		}
		if (copy.flying) {
			Vec3 next = copy.pos.add(copy.dir.scale(SPEED));
			BlockHitResult wall = level.clip(new ClipContext(copy.pos, next, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, player));
			List<LivingEntity> met = Gear.along(player, copy.pos, next, 0.5);
			if (!met.isEmpty()) {
				LivingEntity enemy = met.get(0);
				copy.stuck = enemy;
				copy.pos = enemy.position().add(0, enemy.getBbHeight() * 0.6, 0);
				copy.flying = false;
				Damage.deal(enemy, player, Hit.melee(Damage.meleeBase(player) * STAB_HITS).knockback(0));
				Fx.impact(level, copy.pos, 0.5, CYAN);
				Sfx.play(level, copy.pos, SoundEvents.ARROW_HIT, 1.0f, 1.4f);
			} else if (wall.getType() != HitResult.Type.MISS) {
				copy.pos = wall.getLocation();
				copy.flying = false;
				Fx.ring(level, copy.pos, 1.5, CYAN, 8, "ring_clean");
				Sfx.play(level, copy.pos, SoundEvents.ARROW_HIT, 1.0f, 1.4f);
			} else {
				copy.pos = next;
				copy.travelled += SPEED;
				Fx.burst(level, next, 0.4, CYAN, 1, 5, "spark");
				if (copy.travelled >= RANGE) {
					copy.flying = false;
					Fx.ring(level, copy.pos, 1.2, CYAN, 8, "ring_dotted");
				}
			}
		} else if (copy.stuck != null) {
			if (!copy.stuck.isAlive()) {
				copy.stuck = null;
			} else {
				copy.pos = copy.stuck.position().add(0, copy.stuck.getBbHeight() * 0.6, 0);
			}
		}
		copy.scene.tween(copy.blade, pose(copy.pos.subtract(copy.origin), copy.dir), 1);
		if (!copy.flying && copy.age % 10 == 0) {
			Fx.burst(level, copy.pos, 0.6, WHITE, 2, 6, "star4");
		}
	}

	public static boolean swap(AbilityUse use) {
		ServerPlayer player = use.player();
		Copy copy = COPIES.peek(player.getUUID());
		if (copy == null || !copy.out) {
			return false;
		}
		ServerLevel level = use.level();
		Vec3 old = player.position();
		LivingEntity stuck = copy.stuck;
		Vec3 spot = stuck != null && stuck.isAlive() ? stuck.position() : copy.pos;
		Vec3 delta = spot.subtract(old);
		if (!level.noCollision(player.getBoundingBox().move(delta))) {
			spot = spot.add(0, 1, 0);
			if (!level.noCollision(player.getBoundingBox().move(spot.subtract(old)))) {
				return false;
			}
		}
		Fx.afterimage(player, CYAN, 12);
		Fx.circle(level, old, 1.8, CYAN, 10);
		Fx.bolt(level, old.add(0, 1, 0), spot.add(0, 1, 0), WHITE, 6);
		player.teleportTo(spot.x, spot.y, spot.z);
		player.resetFallDistance();
		Sfx.play(level, old, SoundEvents.ENDERMAN_TELEPORT, 1.0f, 1.8f);
		Sfx.play(level, spot, SoundEvents.ENDERMAN_TELEPORT, 1.0f, 1.3f);
		if (stuck != null && stuck.isAlive()) {
			if (!Gear.resistsControl(stuck)) {
				stuck.teleportTo(old.x, old.y, old.z);
			}
			Damage.deal(stuck, player, Hit.melee(Damage.meleeBase(player) * SWAP_HITS).knockback(0).ignoringIFrames());
			Cat.hold(stuck, SWAP_HOLD);
			Fx.afterimage(stuck, CYAN, 10);
		}
		Vec3 landed = spot;
		Fx.impact(level, landed, 0.9, CYAN);
		Fx.burst(level, landed.add(0, 1, 0), 1.6, WHITE, 10, 9, "spark");
		Cat.later(player, 4, () -> Fx.ring(level, old, 2.4, CYAN, 10, "ring_double"));
		copy.drop();
		return true;
	}
}
