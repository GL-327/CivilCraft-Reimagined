package com.civilcraft.items.ability.care;

import static com.civilcraft.stats.Stat.CRIT_DAMAGE;
import static com.civilcraft.stats.Stat.SPEED;
import static com.civilcraft.stats.Stat.STRENGTH;

import com.civilcraft.core.Tasks;
import com.civilcraft.items.AbilityUse;
import com.civilcraft.items.ability.gather.Buffs;
import com.civilcraft.items.ability.slayer.Gear;
import com.civilcraft.stats.StatMap;
import com.civilcraft.stats.damage.Damage;
import com.civilcraft.stats.damage.DamageEvents;
import com.civilcraft.stats.damage.Hit;
import com.civilcraft.vfx.Fx;
import com.civilcraft.vfx.Sfx;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;

/**
 * Unpicking Shears: they cut the strengths off an enemy and hand them to you. The enemy hits players for less and, if it can be
 * slowed, moves slower. What it lost you wear as Strength, Crit Damage and Speed until the thread runs out.
 */
public final class Unpicking {
	public static final String SHEARS = "unpicking_shears";

	static final double REACH = 12;
	static final int TICKS = 160;
	static final double CUT_HIT = 0.5;
	static final double SNIP = 0.6;
	private static final String KEY = "unpicked";
	private static final int WIND = 8;
	private static final Map<UUID, Long> CUT = new HashMap<>();
	private static boolean ready;

	private Unpicking() {
	}

	public static void init() {
		Buffs.init();
		if (ready) {
			return;
		}
		ready = true;
		DamageEvents.BEFORE_HIT.register(strike -> {
			if (strike.attacker() == null || !(strike.victim() instanceof ServerPlayer)) {
				return;
			}
			Long until = CUT.get(strike.attacker().getUUID());
			if (until != null && until > Tasks.tick()) {
				strike.multiply(CUT_HIT);
			}
		});
		ServerLifecycleEvents.SERVER_STOPPED.register(server -> CUT.clear());
	}

	public static boolean cut(AbilityUse use) {
		ServerPlayer player = use.player();
		LivingEntity target = Gear.aimedEnemy(player, REACH);
		if (target == null) {
			target = Gear.nearestEnemy(player, player.position(), 8);
		}
		if (target == null) {
			Care.tell(player, "Nothing to snip");
			return false;
		}
		LivingEntity victim = target;
		ServerLevel level = player.level();
		boolean soft = !Gear.resistsControl(victim);
		double base = Damage.meleeBase(player) * SNIP;

		// Wind-up: the blades open and gold thread is drawn tight between you and it.
		Fx.beam(level, Care.chest(player), Care.chest(victim), Care.GOLD, WIND + 4);
		Fx.burst(level, Care.chest(victim), 0.8, Care.GOLD, 6, 14, "care_curl");
		Sfx.play(level, player.position(), SoundEvents.SHEEP_SHEAR, 1.2f, 1.0f);

		// Strike: two snips cross on it and the strengths come away.
		Tasks.later(WIND, () -> {
			if (!victim.isAlive() || player.isRemoved()) {
				return;
			}
			Vec3 at = Care.chest(victim);
			float yaw = player.getYRot();
			Fx.slash(level, at, yaw, 30, 2.4, Care.WHITE, 8, "slash_cross");
			Fx.slash(level, at, yaw, -30, 2.4, Care.GOLD, 8, "slash_thin");
			Sfx.play(level, at, SoundEvents.SHEEP_SHEAR, 1.4f, 1.6f);
			Damage.deal(victim, player, Hit.ability(base, 0).ignoringIFrames());
			CUT.put(victim.getUUID(), Tasks.tick() + TICKS);
			if (soft) {
				Gear.slow(victim, 25, TICKS);
			}
			Buffs.give(player, KEY, StatMap.of(STRENGTH, soft ? 70 : 40, CRIT_DAMAGE, soft ? 30 : 15, SPEED, 10), TICKS);
			for (int i = 0; i < 3; i++) {
				Tasks.later(i * 3, () -> Fx.beam(level, Care.chest(victim), Care.chest(player), Care.GOLD, 8));
			}
		});

		// Follow-through: loose threads trail off the enemy and wind round you.
		Tasks.later(WIND + 6, () -> {
			Fx.aura(victim, Care.PINK, TICKS - 10, "care_curl");
			Fx.aura(player, Care.GOLD, TICKS - 10, "star4");
		});

		// Aftermath: the offcuts fall and the thread runs out.
		Tasks.later(WIND + TICKS, () -> {
			CUT.remove(victim.getUUID());
			Fx.burst(level, Care.chest(victim), 1.0, Care.GOLD, 8, 20, "care_curl");
			if (!player.isRemoved()) {
				Fx.ring(level, player.position(), 2, Care.GOLD, 14, "ring_dotted");
			}
		});
		return true;
	}
}
