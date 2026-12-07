package com.civilcraft.items.enchant;

import com.civilcraft.core.Tasks;
import com.civilcraft.core.hud.ActionBar;
import com.civilcraft.core.text.Txt;
import com.civilcraft.items.ability.slayer.PlayerState;
import com.civilcraft.stats.PlayerStats;
import com.civilcraft.stats.Stat;
import com.civilcraft.stats.Vitals;
import com.civilcraft.stats.damage.CombatMath;
import com.civilcraft.stats.damage.Damage;
import com.civilcraft.stats.damage.DamageEvents;
import com.civilcraft.stats.damage.Hit;
import com.civilcraft.stats.damage.Strike;
import com.civilcraft.vfx.Burst;
import com.civilcraft.vfx.DamageNumbers;
import com.civilcraft.vfx.Shockwave;
import com.civilcraft.vfx.Sfx;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.block.Blocks;

/** The armor enchants: Brambleguard, Second Wind, Quickstep, Aegis Pulse and Grudgekeeper. */
final class ArmorEnchants {
	private static final long SECOND_WIND_COOLDOWN = 90 * 20;
	private static final int AEGIS_PERIOD = 20 * 20;
	private static final int GRUDGE_WINDOW = 5 * 20;
	private static final int GRUDGE_STACKS = 5;

	/** {ready tick} */
	private static final PlayerState<long[]> SECOND_WIND = PlayerState.of(() -> new long[1]);
	/** {Speed ends at tick, Speed bonus} */
	private static final PlayerState<long[]> QUICKSTEP = PlayerState.of(() -> new long[2]);
	/** The ticks of the last five hits taken, newest overwriting oldest. */
	private static final PlayerState<long[]> GRUDGE = PlayerState.of(() -> new long[GRUDGE_STACKS]);

	private ArmorEnchants() {
	}

	static void init() {
		DamageEvents.AFTER_HIT.register(ArmorEnchants::taken);
		DamageEvents.BEFORE_HIT.register(ArmorEnchants::grudge);
		PlayerStats.addSource((player, out) -> {
			long[] step = QUICKSTEP.peek(player.getUUID());
			if (step != null && step[0] > Tasks.tick()) {
				out.add(Stat.SPEED, step[1]);
			}
		});
		ServerLifecycleEvents.SERVER_STARTED.register(server -> Tasks.every(AEGIS_PERIOD, () -> server.getPlayerList().getPlayers().forEach(ArmorEnchants::aegis)));
	}

	private static int level(ServerPlayer player, EquipmentSlot slot, String id) {
		return StackEnchants.level(player.getItemBySlot(slot), id);
	}

	private static void taken(LivingEntity victim, Entity attacker, double amount, boolean crit, Hit.Kind kind) {
		if (!(victim instanceof ServerPlayer player) || !(player.level() instanceof ServerLevel level)) {
			return;
		}
		brambleguard(player, attacker, amount, kind);
		quickstep(player, level);
		secondWind(player, level);
		int grudge = level(player, EquipmentSlot.CHEST, "grudgekeeper");
		if (grudge > 0) {
			long[] hits = GRUDGE.get(player);
			int oldest = 0;
			for (int i = 1; i < hits.length; i++) {
				oldest = hits[i] < hits[oldest] ? i : oldest;
			}
			hits[oldest] = Tasks.tick();
			ActionBar.flash(player, Txt.of("&c" + "● ".repeat(stacks(hits, Tasks.tick()))), 40);
		}
	}

	private static void brambleguard(ServerPlayer player, Entity attacker, double amount, Hit.Kind kind) {
		int lvl = level(player, EquipmentSlot.CHEST, "brambleguard");
		if (lvl == 0 || kind != Hit.Kind.MOB || !(attacker instanceof LivingEntity mob) || !(mob.level() instanceof ServerLevel level) || mob.distanceTo(player) > 4) {
			return;
		}
		Damage.deal(mob, player, Hit.trueDamage(amount * Enchants.get("brambleguard").value(lvl) / 100).ignoringIFrames().style(DamageNumbers.Style.POISON));
		Sfx.line(level, player.position().add(0, 1, 0), mob.position().add(0, 1, 0), ParticleTypes.COMPOSTER, 0.25);
		Sfx.play(level, mob.position(), SoundEvents.SWEET_BERRY_BUSH_PICK_BERRIES, 0.8f, 0.8f);
	}

	private static void quickstep(ServerPlayer player, ServerLevel level) {
		int lvl = level(player, EquipmentSlot.FEET, "quickstep");
		if (lvl == 0) {
			return;
		}
		long[] step = QUICKSTEP.get(player);
		step[0] = Tasks.tick() + 40;
		step[1] = (long) Enchants.get("quickstep").value(lvl);
		PlayerStats.invalidate(player);
		Tasks.later(41, () -> PlayerStats.invalidate(player));
		Sfx.circle(level, player.position().add(0, 0.1, 0), 0.9, ParticleTypes.CLOUD, 16);
	}

	private static void secondWind(ServerPlayer player, ServerLevel level) {
		int lvl = level(player, EquipmentSlot.LEGS, "second_wind");
		long[] ready = SECOND_WIND.get(player);
		if (lvl == 0 || ready[0] > Tasks.tick() || Vitals.hp(player) >= 0.25 * Vitals.maxHp(player) || !player.isAlive()) {
			return;
		}
		ready[0] = Tasks.tick() + SECOND_WIND_COOLDOWN;
		double pulse = Vitals.maxHp(player) * Enchants.get("second_wind").value(lvl) / 100 / 3;
		for (int second = 0; second < 3; second++) {
			Tasks.later(20 * second, () -> Damage.heal(player, pulse));
		}
		Shockwave.ring(level, player.position(), 2.5, Shockwave.Options.DEFAULT);
		Sfx.play(level, player.position(), SoundEvents.BREEZE_WIND_CHARGE_BURST.value(), 0.8f, 1.2f);
	}

	/** A translucent shell: vanilla absorption in the same units as the player's bar, so every hit eats it before health. */
	private static void aegis(ServerPlayer player) {
		int lvl = level(player, EquipmentSlot.HEAD, "aegis_pulse");
		if (lvl == 0 || !player.isAlive() || !(player.level() instanceof ServerLevel level)) {
			return;
		}
		double shell = Vitals.maxHp(player) * Enchants.get("aegis_pulse").value(lvl) / 100;
		player.setAbsorptionAmount((float) CombatMath.toVanilla(shell, Vitals.maxHp(player), player.getMaxHealth()));
		Burst.sphere(level, player.position().add(0, 1, 0), 1.2, Blocks.STAINED_GLASS.lightBlue().defaultBlockState(), Burst.Options.DEFAULT);
		Sfx.play(level, player.position(), SoundEvents.AMETHYST_BLOCK_RESONATE, 0.7f, 1.4f);
	}

	private static void grudge(Strike strike) {
		ServerPlayer player = strike.player();
		if (player == null || strike.kind() != Hit.Kind.MELEE && strike.kind() != Hit.Kind.RANGED) {
			return;
		}
		int lvl = level(player, EquipmentSlot.CHEST, "grudgekeeper");
		long[] hits = lvl == 0 ? null : GRUDGE.peek(player.getUUID());
		if (hits != null) {
			strike.addPercent(Enchants.get("grudgekeeper").value(lvl) * stacks(hits, Tasks.tick()));
		}
	}

	/** Hits taken within the last five seconds, at most five. */
	static int stacks(long[] hitTicks, long now) {
		int count = 0;
		for (long tick : hitTicks) {
			if (tick > 0 && now - tick <= GRUDGE_WINDOW) {
				count++;
			}
		}
		return Math.min(count, GRUDGE_STACKS);
	}
}
