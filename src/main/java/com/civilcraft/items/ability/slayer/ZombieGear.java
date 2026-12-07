package com.civilcraft.items.ability.slayer;

import com.civilcraft.items.AbilityUse;
import com.civilcraft.mobs.Family;
import com.civilcraft.mobs.Mobs;
import com.civilcraft.stats.Vitals;
import com.civilcraft.stats.damage.Damage;
import com.civilcraft.stats.damage.DamageEvents;
import com.civilcraft.stats.damage.Hit;
import com.civilcraft.vfx.Beam;
import com.civilcraft.vfx.Erupt;
import com.civilcraft.vfx.Shockwave;
import com.civilcraft.vfx.Sfx;
import net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;

/** Gravecaller armor and the Grave Cleaver. */
public final class ZombieGear {
	public static final String SET = "gravecaller";
	public static final String CLEAVER = "grave_cleaver";

	private static final int RISE_COOLDOWN = 120 * 20;
	private static final double SURVIVE_FRACTION = 0.2;
	private static final double RISE_RADIUS = 5;
	private static final double RISE_KNOCKBACK = 6.0 / 2.5;

	private static final PlayerState<PlayerState.Cooldown> RISE = PlayerState.of(PlayerState.Cooldown::new);
	private static final PlayerState<Gear.Streak> HITS = PlayerState.of(Gear.Streak::new);

	private ZombieGear() {
	}

	public static void init() {
		DamageEvents.MOB_KILLED.register((killer, mob, profile, shares) -> {
			if (killer != null && Gear.setForm(killer, SET) > 0) {
				graveHunger(killer, mob, profile.family() == Family.ZOMBIE ? 0.06 : 0.04);
			}
		});
		DamageEvents.BEFORE_HIT.register(strike -> {
			ServerPlayer player = strike.player();
			if (player != null && Mobs.profile(strike.victim()).family() == Family.ZOMBIE && Gear.weaponForm(player, CLEAVER) > 0) {
				strike.addPercent(25);
			}
		});
		ServerLivingEntityEvents.ALLOW_DEATH.register((entity, source, amount) -> !(entity instanceof ServerPlayer player) || !riseAgain(player));
	}

	private static void graveHunger(ServerPlayer player, LivingEntity corpse, double fraction) {
		Damage.heal(player, Vitals.maxHp(player) * fraction);
		Beam.fire(player.level(), corpse.position().add(0, 0.8, 0), player.position().add(0, 1, 0), new Beam.Options(0x55FF55, 0.12f, 8, true));
		Sfx.burst(player.level(), player.position().add(0, 1, 0), ParticleTypes.HAPPY_VILLAGER, 8, 0.2);
	}

	/** Lethal damage leaves the player on 20% health instead; true when it did, so the death is cancelled. */
	private static boolean riseAgain(ServerPlayer player) {
		if (Gear.setForm(player, SET) < 2) {
			return false;
		}
		PlayerState.Cooldown cooldown = RISE.get(player);
		if (!cooldown.ready()) {
			return false;
		}
		cooldown.start(RISE_COOLDOWN);
		player.setHealth(Math.max(1, player.getMaxHealth() * (float) SURVIVE_FRACTION));
		ServerLevel level = player.level();
		Vec3 centre = player.position();
		Shockwave.ring(level, centre, RISE_RADIUS, Shockwave.Options.DEFAULT);
		for (LivingEntity mob : Gear.nearby(level, centre, RISE_RADIUS, entity -> entity instanceof Mob)) {
			Damage.knockback(mob, centre, RISE_KNOCKBACK);
		}
		Sfx.play(level, centre, SoundEvents.TOTEM_USE, 1f, 0.8f);
		return true;
	}

	public static boolean rotCleave(AbilityUse use) {
		ServerPlayer player = use.player();
		LivingEntity target = use.context().target();
		boolean up = Gear.upgraded(use);
		Gear.slash(player, 0x55CC44, 3.2, 120);
		Gear.coneHit(player, 2.5, 45, up ? 0.65 : 0.5, 0.2, target);
		if (up && target != null && target.isAlive() && HITS.get(player).advance(null, 5)) {
			ServerLevel level = player.level();
			Vec3 at = target.position();
			Erupt.spikes(level, at, 0.7, 4, Blocks.BONE_BLOCK.defaultBlockState(), new Erupt.Options(2.2f, 0.45f, 10, 3));
			Erupt.spikes(level, at, 1.1, 5, Blocks.COARSE_DIRT.defaultBlockState(), new Erupt.Options(0.9f, 0.7f, 10, 3));
			Damage.deal(target, player, Hit.melee(Damage.meleeBase(player) * 1.5).ignoringIFrames().knockback(0));
		}
		return true;
	}
}
