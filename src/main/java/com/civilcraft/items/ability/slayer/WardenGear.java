package com.civilcraft.items.ability.slayer;

import com.civilcraft.core.Ids;
import com.civilcraft.core.Tasks;
import com.civilcraft.items.AbilityUse;
import com.civilcraft.items.CustomItem;
import com.civilcraft.items.CustomItems;
import com.civilcraft.stats.Vitals;
import com.civilcraft.stats.damage.Damage;
import com.civilcraft.stats.damage.DamageEvents;
import com.civilcraft.stats.damage.Hit;
import com.civilcraft.vfx.Beam;
import com.civilcraft.vfx.Sfx;
import com.civilcraft.vfx.Shockwave;
import com.civilcraft.vfx.Telegraph;
import java.util.List;
import net.fabricmc.fabric.api.event.Event;
import net.fabricmc.fabric.api.event.player.UseItemCallback;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;

/** Echoplate armor and the Deepsworn Glaive. */
public final class WardenGear {
	public static final String SET = "echoplate";

	private static final int TEAL = 0x00B3C7;
	private static final double STORE_SHARE = 0.2;
	private static final double STORE_CAP = 0.25;
	private static final int RELEASE_COOLDOWN = 12 * 20;
	private static final int CHARGE_TICKS = 10;
	private static final double LANCE_RANGE = 16;

	private static final class Stored {
		double hp;
		final PlayerState.Cooldown release = new PlayerState.Cooldown();
	}

	private static final PlayerState<Stored> STORED = PlayerState.of(Stored::new);

	private WardenGear() {
	}

	public static void init() {
		DamageEvents.AFTER_HIT.register((victim, attacker, amount, crit, kind) -> {
			if (victim instanceof ServerPlayer player && attacker != null && Gear.setForm(player, SET) > 0) {
				Stored stored = STORED.get(player);
				stored.hp = store(stored.hp, amount, Vitals.maxHp(player));
			}
		});
		// Early, so a sneaking player with a glaive in hand releases the ring instead of firing the lance.
		Identifier early = Ids.of("echoplate_release");
		UseItemCallback.EVENT.addPhaseOrdering(early, Event.DEFAULT_PHASE);
		UseItemCallback.EVENT.register(early, (player, level, hand) ->
			player instanceof ServerPlayer sp && !sp.isSpectator() && sp.isShiftKeyDown() && release(sp) ? InteractionResult.SUCCESS_SERVER : InteractionResult.PASS);
	}

	/** Adds a share of the damage taken to what is stored, capped at a share of max HP. */
	static double store(double stored, double damageTaken, double maxHp) {
		return Math.min(maxHp * STORE_CAP, stored + damageTaken * STORE_SHARE);
	}

	/** The set passive, once a second: a teal ring around the wearer that grows denser as more is stored. */
	public static void ring(ServerPlayer player) {
		Stored stored = STORED.peek(player.getUUID());
		if (stored == null || stored.hp < 1) {
			return;
		}
		double fill = Math.min(1, stored.hp / (Vitals.maxHp(player) * STORE_CAP));
		Sfx.circle(player.level(), player.position().add(0, 0.15, 0), 0.9 + fill * 0.3, ParticleTypes.SCULK_SOUL, 10 + (int) (fill * 30));
	}

	private static boolean release(ServerPlayer player) {
		int form = Gear.setForm(player, SET);
		CustomItem held = CustomItems.of(player.getMainHandItem());
		Stored stored = STORED.peek(player.getUUID());
		if (form == 0 || held == null || !held.kind().isWeapon() || stored == null || stored.hp < 1 || !stored.release.ready()) {
			return false;
		}
		stored.release.start(RELEASE_COOLDOWN);
		double radius = form == 2 ? 8 : 6;
		ServerLevel level = player.level();
		Vec3 centre = player.position();
		Shockwave.ring(level, centre, radius, Shockwave.Options.DEFAULT);
		Sfx.circle(level, centre.add(0, 0.2, 0), radius, ParticleTypes.SCULK_SOUL, 48);
		Sfx.play(level, centre, SoundEvents.WARDEN_SONIC_BOOM, 1f, 1.2f);
		double each = stored.hp * 4;
		stored.hp = 0;
		List<LivingEntity> hit = Damage.area(level, centre, radius, player, Hit.trueDamage(each).knockback(0), Gear.enemies(player));
		if (form == 2 && !hit.isEmpty()) {
			Damage.heal(player, healing(each * hit.size(), Vitals.maxHp(player)));
		}
		return true;
	}

	/** The upgraded release heals 30% of the damage it dealt, at most 15% of max HP. */
	static double healing(double dealt, double maxHp) {
		return Math.min(dealt * 0.3, maxHp * 0.15);
	}

	public static boolean sonicLance(AbilityUse use) {
		ServerPlayer player = use.player();
		boolean up = Gear.upgraded(use);
		ServerLevel level = player.level();
		Vec3 eye = player.getEyePosition();
		Vec3 look = player.getLookAngle();
		Vec3 end = eye.add(look.scale(LANCE_RANGE));
		Vec3 ground = player.position();
		Vec3 groundEnd = ground.add(new Vec3(look.x, 0, look.z).normalize().scale(LANCE_RANGE));
		double base = Damage.meleeBase(player) * (up ? 3.5 : 3);
		Sfx.line(level, eye.add(look.scale(0.6)), eye.add(look.scale(2.2)), ParticleTypes.SCULK_SOUL, 0.25);
		Sfx.play(level, ground, SoundEvents.WARDEN_SONIC_CHARGE, 1f, 1f);
		Telegraph.line(level, ground, groundEnd, 1.6, CHARGE_TICKS, TEAL).onFire(() -> {
			if (!player.isAlive()) {
				return;
			}
			Beam.Options beam = new Beam.Options(TEAL, 0.5f, 10, true);
			Beam.fire(level, eye, end, beam);
			Sfx.play(level, ground, SoundEvents.WARDEN_SONIC_BOOM, 1f, 1f);
			strike(player, eye, end, base, 1);
			if (up) {
				Beam line = Beam.sustain(level, eye, end, beam.withColour(0x55E6F5));
				Tasks.later(30, () -> strike(player, eye, end, base, 0.5));
				Tasks.later(60, line::stop);
			}
		});
		return true;
	}

	private static void strike(ServerPlayer player, Vec3 from, Vec3 to, double base, double fraction) {
		if (!player.isAlive()) {
			return;
		}
		for (LivingEntity enemy : Gear.along(player, from, to, 0.8)) {
			Damage.deal(enemy, player, Hit.melee(base * fraction).knockback(0).ignoringIFrames());
		}
	}
}
