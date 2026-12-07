package com.civilcraft.items.ability.slayer;

import com.civilcraft.core.Tasks;
import com.civilcraft.items.AbilityUse;
import com.civilcraft.stats.damage.Damage;
import com.civilcraft.stats.damage.DamageEvents;
import com.civilcraft.stats.damage.Hit;
import com.civilcraft.vfx.Beam;
import com.civilcraft.vfx.Displays;
import com.civilcraft.vfx.Scene;
import com.civilcraft.vfx.Tether;
import com.civilcraft.vfx.Xf;
import eu.pb4.polymer.virtualentity.api.elements.BlockDisplayElement;
import java.util.UUID;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/** Broodsilk armor and the Brood Fang. */
public final class SpiderGear {
	public static final String SET = "broodsilk";

	private static final int BIND_TICKS = 160;
	private static final int SWARM_TICKS = 120;
	private static final int SWARM_PERIOD = 10;
	private static final int SWARM_COUNT = 3;
	private static final int PATCH_TICKS = 60;
	private static final int WEB = 0xF2F2F2;

	/** The tether to the last crit target and the crit count that feeds the swarm. */
	private static final class Binding {
		@Nullable UUID target;
		long until;
		@Nullable Tether tether;
		final Gear.Streak crits = new Gear.Streak();

		void release() {
			if (tether != null) {
				tether.stop();
				tether = null;
			}
			target = null;
		}
	}

	private static final PlayerState<Binding> BINDING = PlayerState.of(Binding::new, Binding::release);

	private SpiderGear() {
	}

	public static void init() {
		DamageEvents.BEFORE_HIT.register(strike -> {
			ServerPlayer player = strike.player();
			Binding binding = player == null ? null : BINDING.peek(player.getUUID());
			if (binding != null && strike.victim().getUUID().equals(binding.target) && Tasks.tick() < binding.until) {
				strike.addPercent(10);
			}
		});
		DamageEvents.AFTER_HIT.register((victim, attacker, amount, crit, kind) -> {
			if (crit && attacker instanceof ServerPlayer player && player != victim && (kind == Hit.Kind.MELEE || kind == Hit.Kind.RANGED)) {
				int form = Gear.setForm(player, SET);
				if (form > 0) {
					silkLine(player, victim);
					if (form == 2 && BINDING.get(player).crits.advance(null, 10)) {
						swarm(player, victim, amount);
					}
				}
			}
		});
	}

	private static void silkLine(ServerPlayer player, LivingEntity victim) {
		Binding binding = BINDING.get(player);
		if (victim.getUUID().equals(binding.target) && binding.tether != null) {
			binding.until = Tasks.tick() + BIND_TICKS;
			return;
		}
		binding.release();
		binding.target = victim.getUUID();
		binding.until = Tasks.tick() + BIND_TICKS;
		Tether tether = Tether.link(player, victim, Tether.Options.cord(WEB));
		binding.tether = tether;
		Gear.slow(victim, 15, BIND_TICKS);
		Tasks.later(BIND_TICKS, () -> {
			if (binding.tether == tether && Tasks.tick() >= binding.until) {
				binding.release();
			}
		});
	}

	/** Three spiderlings bite the nearest enemies twice a second for 5% of the hit that summoned them. */
	private static void swarm(ServerPlayer player, LivingEntity victim, double lastHit) {
		ServerLevel level = player.level();
		Vec3 origin = victim.position();
		Scene scene = Scene.at(level, origin);
		BlockDisplayElement[] bodies = new BlockDisplayElement[SWARM_COUNT];
		BlockDisplayElement[] eyes = new BlockDisplayElement[SWARM_COUNT];
		for (int i = 0; i < SWARM_COUNT; i++) {
			bodies[i] = scene.add(Displays.block(Blocks.WOOL.pick(DyeColor.BLACK).defaultBlockState(), pose(i, Vec3.ZERO, 0, 0, 0.45f)));
			eyes[i] = scene.add(Displays.fullBright(Displays.block(Displays.concrete(0xB02E26), pose(i, Vec3.ZERO, 0.12, 0.2, 0.12f))));
		}
		scene.every(SWARM_PERIOD, () -> {
			LivingEntity prey = Gear.nearestEnemy(player, player.position(), 8);
			if (prey == null) {
				return;
			}
			Vec3 rel = prey.position().subtract(origin);
			for (int i = 0; i < SWARM_COUNT; i++) {
				scene.tween(bodies[i], pose(i, rel, 0, 0, 0.45f), 4);
				scene.tween(eyes[i], pose(i, rel, 0.12, 0.2, 0.12f), 4);
			}
			for (int i = 0; i < SWARM_COUNT; i++) {
				Damage.deal(prey, player, Hit.trueDamage(lastHit * 0.05).ignoringIFrames());
			}
		});
		scene.lifetime(SWARM_TICKS).start();
	}

	private static Xf pose(int index, Vec3 at, double lift, double forward, float size) {
		double angle = Math.PI * 2 * index / SWARM_COUNT;
		return Xf.at(at.x + Math.cos(angle) * 0.8 - size / 2, at.y + lift, at.z + Math.sin(angle) * 0.8 + forward - size / 2).scale(size);
	}

	public static boolean webLunge(AbilityUse use) {
		ServerPlayer player = use.player();
		boolean up = Gear.upgraded(use);
		LivingEntity target = Gear.aimedEnemy(player, up ? 8 : 6);
		if (target == null) {
			return false;
		}
		ServerLevel level = player.level();
		Vec3 from = player.position();
		Vec3 toward = target.position().subtract(from);
		Vec3 stop = target.position().subtract(new Vec3(toward.x, 0, toward.z).normalize().scale(1.3));
		if (!level.noCollision(player, player.getBoundingBox().move(stop.subtract(from)))) {
			stop = from;
		}
		Beam.fire(level, player.getEyePosition(), target.getEyePosition(), new Beam.Options(WEB, 0.08f, 6, true));
		player.teleportTo(stop.x, stop.y, stop.z);
		player.resetFallDistance();
		Damage.deal(target, player, Hit.melee(Damage.meleeBase(player) * (up ? 2 : 1.5)));
		Gear.slash(player, WEB, 3, 120);
		if (up) {
			web(player, stop);
		}
		return true;
	}

	/** A 3 s patch of cobweb displays; the real block would trap the wielder and place into protected land. */
	private static void web(ServerPlayer player, Vec3 centre) {
		ServerLevel level = player.level();
		Scene scene = Scene.at(level, centre);
		for (int x = -1; x <= 1; x++) {
			for (int z = -1; z <= 1; z++) {
				scene.add(Displays.block(Blocks.COBWEB.defaultBlockState(), Xf.at(x * 0.9 - 0.45, 0, z * 0.9 - 0.45).scale(0.9f)));
			}
		}
		scene.lifetime(PATCH_TICKS).start();
		Tasks.Handle pulse = Tasks.every(10, () -> {
			for (LivingEntity enemy : Gear.nearby(level, centre, 2, Gear.enemies(player))) {
				Gear.slow(enemy, 40, 25);
			}
		});
		Tasks.later(PATCH_TICKS, pulse::cancel);
	}
}
