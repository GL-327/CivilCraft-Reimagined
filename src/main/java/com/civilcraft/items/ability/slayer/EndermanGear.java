package com.civilcraft.items.ability.slayer;

import com.civilcraft.core.Tasks;
import com.civilcraft.items.AbilityUse;
import com.civilcraft.stats.damage.Damage;
import com.civilcraft.stats.damage.DamageEvents;
import com.civilcraft.stats.damage.Hit;
import com.civilcraft.vfx.Beam;
import com.civilcraft.vfx.Displays;
import com.civilcraft.vfx.Scene;
import com.civilcraft.vfx.Sfx;
import com.civilcraft.vfx.Slash;
import com.civilcraft.vfx.Xf;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/** Nullweave armor and the Rift Katana. */
public final class EndermanGear {
	public static final String SET = "nullweave";

	private static final int PURPLE = 0xB04CFF;
	private static final int MARK_TICKS = 100;
	private static final int TELEPORT_WINDOW = 20;
	private static final int ECHO_COOLDOWN = 120;
	private static final int ECHO_DELAY = 10;
	private static final int RECALL_TICKS = 40;
	private static final double STEP = 0.4;

	private static final class Rift {
		final Map<UUID, Long> marks = new HashMap<>();
		@Nullable UUID spent;
		long teleportedAt = -TELEPORT_WINDOW * 2L;
		@Nullable Vec3 returnTo;
		long returnUntil;
		final PlayerState.Cooldown echo = new PlayerState.Cooldown();
	}

	private static final PlayerState<Rift> RIFTS = PlayerState.of(Rift::new);

	private EndermanGear() {
	}

	public static void init() {
		DamageEvents.BEFORE_HIT.register(strike -> {
			ServerPlayer player = strike.player();
			Rift rift = player == null ? null : RIFTS.peek(player.getUUID());
			if (rift != null && isMarked(rift, strike.victim()) && (rift.teleportedAt + TELEPORT_WINDOW >= Tasks.tick() || fromBehind(player, strike.victim()))) {
				strike.addPercent(40);
				rift.spent = strike.victim().getUUID();
			}
		});
		DamageEvents.AFTER_HIT.register((victim, attacker, amount, crit, kind) -> {
			if (!(attacker instanceof ServerPlayer player) || player == victim || (kind != Hit.Kind.MELEE && kind != Hit.Kind.RANGED)) {
				return;
			}
			int form = Gear.setForm(player, SET);
			if (form == 0) {
				return;
			}
			Rift rift = RIFTS.get(player);
			if (victim.getUUID().equals(rift.spent)) {
				rift.marks.remove(victim.getUUID());
				rift.spent = null;
			}
			if (crit) {
				mark(player, rift, victim);
			}
			if (form == 2 && kind == Hit.Kind.MELEE && rift.echo.ready()) {
				rift.echo.start(ECHO_COOLDOWN);
				echo(player, victim, amount);
			}
		});
	}

	private static boolean isMarked(Rift rift, LivingEntity victim) {
		Long until = rift.marks.get(victim.getUUID());
		return until != null && until > Tasks.tick();
	}

	private static boolean fromBehind(ServerPlayer attacker, LivingEntity victim) {
		Vec3 facing = victim.getLookAngle();
		return !Gear.inCone(attacker.getX() - victim.getX(), attacker.getZ() - victim.getZ(), facing.x, facing.z, 120);
	}

	private static void mark(ServerPlayer player, Rift rift, LivingEntity victim) {
		rift.marks.values().removeIf(until -> until <= Tasks.tick());
		rift.marks.put(victim.getUUID(), Tasks.tick() + MARK_TICKS);
		Scene scene = Scene.on(victim);
		scene.add(Displays.fullBright(Displays.item(new ItemStack(Items.ENDER_EYE), Xf.at(0, victim.getBbHeight() + 0.6, 0).scale(0.5f))));
		scene.lifetime(MARK_TICKS).start();
	}

	/** The hit lands again half a second later as a ghost slash for 35% of its damage. */
	private static void echo(ServerPlayer player, LivingEntity victim, double amount) {
		Tasks.later(ECHO_DELAY, () -> {
			if (!player.isAlive() || !victim.isAlive()) {
				return;
			}
			Vec3 from = victim.position().add(0, victim.getBbHeight() / 2, 0);
			Slash.arc(player.level(), from.add(player.getLookAngle().scale(-1.2)), player.getYRot(), 0, 2.4, 120, player.getMainHandItem(), new Slash.Options(4, PURPLE, true));
			Damage.deal(victim, player, Hit.trueDamage(amount * 0.35).ignoringIFrames());
		});
	}

	public static boolean riftcut(AbilityUse use) {
		ServerPlayer player = use.player();
		boolean up = Gear.upgraded(use);
		Vec3 start = player.position();
		Vec3 end = reach(player, up ? 10 : 8);
		if (end.distanceToSqr(start) < 1) {
			return false;
		}
		ServerLevel level = player.level();
		Rift rift = RIFTS.get(player);
		rift.teleportedAt = Tasks.tick();
		if (up) {
			rift.returnTo = start;
			rift.returnUntil = Tasks.tick() + RECALL_TICKS;
		}
		Vec3 lift = new Vec3(0, 1, 0);
		Beam.fire(level, start.add(lift), end.add(lift), new Beam.Options(PURPLE, 0.3f, 8, true));
		Sfx.line(level, start.add(lift), end.add(lift), ParticleTypes.REVERSE_PORTAL, 0.3);
		player.teleportTo(end.x, end.y, end.z);
		player.resetFallDistance();
		Sfx.play(level, end, SoundEvents.ENDERMAN_TELEPORT, 1f, 1.3f);
		double base = Damage.meleeBase(player) * (up ? 2.5 : 2);
		for (LivingEntity enemy : Gear.along(player, start.add(lift), end.add(lift), 0.8)) {
			Damage.deal(enemy, player, Hit.melee(base).knockback(0).ignoringIFrames());
		}
		return true;
	}

	/** The second cast of the upgraded katana, free of cost: back to where the first one began. */
	public static boolean riftReturn(AbilityUse use) {
		ServerPlayer player = use.player();
		Rift rift = RIFTS.peek(player.getUUID());
		if (rift == null || rift.returnTo == null || Tasks.tick() > rift.returnUntil) {
			return false;
		}
		Vec3 back = rift.returnTo;
		rift.returnTo = null;
		rift.teleportedAt = Tasks.tick();
		Sfx.line(player.level(), player.position().add(0, 1, 0), back.add(0, 1, 0), ParticleTypes.REVERSE_PORTAL, 0.3);
		player.teleportTo(back.x, back.y, back.z);
		player.resetFallDistance();
		Sfx.play(player.level(), back, SoundEvents.ENDERMAN_TELEPORT, 1f, 1.0f);
		return true;
	}

	/** The furthest point up to {@code distance} blocks along the look direction that the player's body still fits. */
	private static Vec3 reach(ServerPlayer player, double distance) {
		Vec3 start = player.position();
		Vec3 direction = player.getLookAngle();
		Vec3 best = start;
		for (double d = STEP; d <= distance; d += STEP) {
			Vec3 offset = direction.scale(d);
			if (!player.level().noCollision(player, player.getBoundingBox().move(offset))) {
				break;
			}
			best = start.add(offset);
		}
		return best;
	}
}
