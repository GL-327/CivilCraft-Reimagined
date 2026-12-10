package com.civilcraft.items.ability.reatom;

import com.civilcraft.core.Tasks;
import com.civilcraft.items.AbilityUse;
import com.civilcraft.items.ability.slayer.Gear;
import com.civilcraft.stats.Mana;
import com.civilcraft.stats.damage.Damage;
import com.civilcraft.stats.damage.Hit;
import com.civilcraft.vfx.Displays;
import com.civilcraft.vfx.Fx;
import com.civilcraft.vfx.Scene;
import com.civilcraft.vfx.SceneVfx;
import com.civilcraft.vfx.Sfx;
import com.civilcraft.vfx.Xf;
import eu.pb4.polymer.virtualentity.api.elements.ItemDisplayElement;
import java.util.Comparator;
import java.util.List;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/**
 * Ashfall Blade: a cloud of ash is thrown ahead of you. It is only ash while it flies and passes harmlessly through anything
 * soft. The first enemy it reaches is where it sets, as the whole blade, for a heavy cut. The blade stays in them for two
 * seconds and then falls back to ash on the spot. Ash that finds nothing is lost, and half the mana comes back.
 */
public final class Ashfall {
	public static final String BLADE = "ashfall_blade";

	static final double RANGE = 28;
	static final double SPEED = 2.2;
	static final double SET = 3.2;
	static final double FALL = 1.2;
	static final double FALL_RADIUS = 3.2;
	static final int STAY = 40;
	static final double REFUND = 0.5;
	private static final int WIND = 8;

	private Ashfall() {
	}

	/** Mana handed back when the ash found nothing. */
	public static double refund(int mana) {
		return mana * REFUND;
	}

	public static boolean cast(AbilityUse use) {
		ServerPlayer player = use.player();
		ServerLevel level = use.level();
		Vec3 look = player.getLookAngle();
		Vec3 start = player.getEyePosition().add(look.scale(0.8)).subtract(0, 0.3, 0);
		ItemStack blade = use.stack().copyWithCount(1);
		int mana = use.ability().mana();

		// Wind-up: ash lifts off the ground round you and gathers at the tip of the blade.
		Fx.circle(level, player.position(), 1.8, Smoke.ASH, WIND + 6);
		Fx.shards(level, player.position(), 1.0, Smoke.ASH, 8, WIND + 8);
		Sfx.play(level, player.position(), SoundEvents.PHANTOM_FLAP, 1.0f, 0.5f);

		Tasks.later(WIND, () -> {
			if (player.isRemoved() || !player.isAlive()) {
				return;
			}
			Vec3[] at = {start};
			double[] travelled = {0};
			Tasks.Handle[] flight = new Tasks.Handle[1];
			Sfx.play(level, start, SoundEvents.ENDERMAN_TELEPORT, 0.8f, 1.9f);
			// Strike: the ash flies. It is not a blade yet and the trail shows it.
			flight[0] = Tasks.every(1, () -> {
				Vec3 next = at[0].add(look.scale(SPEED));
				List<LivingEntity> met = Gear.along(player, at[0], next, 0.6);
				met.sort(Comparator.comparingDouble(entity -> entity.distanceToSqr(at[0])));
				boolean blocked = !level.noCollision(AABB.ofSize(next, 0.3, 0.3, 0.3));
				if (!met.isEmpty()) {
					flight[0].cancel();
					set(player, met.getFirst(), blade, level);
					return;
				}
				Fx.burst(level, at[0], 0.4, Smoke.ASH, 3, 10, "smoke_puff");
				Fx.burst(level, at[0], 0.3, Smoke.EMBER, 1, 8, "ember");
				at[0] = next;
				travelled[0] += SPEED;
				if (blocked || travelled[0] >= RANGE) {
					flight[0].cancel();
					Smoke.puff(level, at[0], 0.7, 6);
					Mana.restore(player, refund(mana));
				}
			});
		});
		return true;
	}

	/** The ash sets into a blade inside the enemy, cuts, stays and falls back to ash. */
	private static void set(ServerPlayer player, LivingEntity victim, ItemStack blade, ServerLevel level) {
		Vec3 spot = Smoke.chest(victim);
		Damage.deal(victim, player, Hit.melee(Damage.meleeBase(player) * SET).ignoringIFrames().knockback(0.4));
		Sfx.play(level, spot, SoundEvents.LIGHTNING_BOLT_THUNDER, 0.6f, 1.9f);
		Fx.impact(level, victim.position(), 1.0, Smoke.CLEAN);
		Fx.slash(level, spot, player.getYRot(), -35, 3.0, Smoke.CLEAN, 8, "slash_heavy");
		Fx.burst(level, spot, 1.2, Smoke.CLEAN, 10, 12, "shard");

		Scene scene = Scene.on(victim).budget(SceneVfx.Kind.COSMETIC, 2);
		float turn = player.getYRot();
		ItemDisplayElement sword = scene.add(Displays.fullBright(Displays.item(blade, Xf.at(0, victim.getBbHeight() * 0.6, 0).rotY(-turn).rotZ(-40).scale(0.1f))));
		scene.at(1, () -> scene.tween(sword, Xf.at(0, victim.getBbHeight() * 0.6, 0).rotY(-turn).rotZ(-40).scale(1.8f), 3));
		scene.at(STAY - 8, () -> scene.tween(sword, Xf.at(0, victim.getBbHeight() * 0.5, 0).rotY(-turn).rotZ(-40).scale(1.3f), 8));
		Vec3 where = victim.position();
		scene.onEnd(() -> {
			// Aftermath: it was never steel. It goes back to ash and takes the enemies standing round it.
			Vec3 at = victim.isAlive() ? victim.position() : where;
			if (!player.isRemoved()) {
				Damage.area(level, at, FALL_RADIUS, player, Hit.melee(Damage.meleeBase(player) * FALL).ignoringIFrames().knockback(0.6), Gear.enemies(player));
			}
			Smoke.puff(level, at.add(0, 1, 0), 2.0, 16);
			Fx.ring(level, at, FALL_RADIUS, Smoke.ASH, 16, "ring_cracked");
			Fx.crack(level, at, 1.8, Smoke.EMBER, 24);
		});
		scene.lifetime(STAY).start();
	}
}
