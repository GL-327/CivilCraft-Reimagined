package com.civilcraft.items.ability.signature;

import com.civilcraft.items.AbilityUse;
import com.civilcraft.items.ability.slayer.Gear;
import com.civilcraft.stats.damage.Damage;
import com.civilcraft.stats.damage.DamageEvents;
import com.civilcraft.stats.damage.Hit;
import com.civilcraft.vfx.Beam;
import com.civilcraft.vfx.Sfx;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Predicate;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;

/** The Riftbinder Staff: a six-coloured beam that jumps from the first enemy it meets to two more. */
public final class PrismBolt {
	public static final String STAFF = "riftbinder_staff";

	private static final int[] PRISM = {0x7FD8FF, 0x7DDC5A, 0xE8D18A, 0x2FBFA8, 0xFF6A1F, 0xB04CFF};
	private static final double RANGE = 20;
	private static final double CHAIN_REACH = 5;
	private static final int CHAINS = 2;
	private static final double BASE = 900;
	private static final double CHAIN_SHARE = 0.5;

	/** The incursion system installs who counts as an incursion mob or rift guardian. */
	private static Predicate<LivingEntity> riftMob = mob -> false;

	private PrismBolt() {
	}

	public static void riftMobs(Predicate<LivingEntity> check) {
		riftMob = check;
	}

	public static void init() {
		DamageEvents.BEFORE_HIT.register(strike -> {
			ServerPlayer player = strike.player();
			if (player != null && riftMob.test(strike.victim()) && Gear.weaponForm(player, STAFF) > 0) {
				strike.addPercent(15);
			}
		});
	}

	public static boolean cast(AbilityUse use) {
		ServerPlayer player = use.player();
		LivingEntity first = Gear.aimedEnemy(player, RANGE);
		if (first == null) {
			return false;
		}
		ServerLevel level = player.level();
		Vec3 eye = player.getEyePosition();
		Vec3 from = eye.add(player.getLookAngle().scale(0.8)).add(0, -0.25, 0);
		List<LivingEntity> hit = new ArrayList<>(List.of(first));
		LivingEntity last = first;
		beam(level, from, centre(first));
		Damage.deal(first, player, Hit.ability(BASE, 1.0).knockback(0));
		for (int i = 0; i < CHAINS; i++) {
			LivingEntity next = null;
			for (LivingEntity candidate : Gear.nearby(level, last.position(), CHAIN_REACH, Gear.enemies(player))) {
				if (!hit.contains(candidate) && (next == null || candidate.distanceToSqr(last) < next.distanceToSqr(last))) {
					next = candidate;
				}
			}
			if (next == null) {
				break;
			}
			beam(level, centre(last), centre(next));
			Damage.deal(next, player, Hit.ability(BASE * CHAIN_SHARE, 1.0).knockback(0));
			hit.add(next);
			last = next;
		}
		Sfx.play(level, player.position(), SoundEvents.AMETHYST_BLOCK_RESONATE, 1.4f, 1.6f);
		return true;
	}

	private static Vec3 centre(LivingEntity entity) {
		return entity.position().add(0, entity.getBbHeight() / 2, 0);
	}

	/** Six thin beams side by side, one per prism colour. */
	private static void beam(ServerLevel level, Vec3 from, Vec3 to) {
		Vec3 axis = to.subtract(from).normalize();
		Vec3 side = axis.cross(new Vec3(0, 1, 0));
		side = side.lengthSqr() < 1e-6 ? new Vec3(1, 0, 0) : side.normalize();
		Vec3 up = side.cross(axis).normalize();
		for (int i = 0; i < PRISM.length; i++) {
			double angle = Math.PI * 2 * i / PRISM.length;
			Vec3 offset = side.scale(Math.cos(angle) * 0.09).add(up.scale(Math.sin(angle) * 0.09));
			Beam.fire(level, from.add(offset), to.add(offset), new Beam.Options(PRISM[i], 0.05f, 10, i == 0));
		}
	}
}
