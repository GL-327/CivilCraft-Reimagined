package com.civilcraft.items.ability.care;

import com.civilcraft.core.Tasks;
import com.civilcraft.items.AbilityUse;
import com.civilcraft.stats.damage.Damage;
import com.civilcraft.stats.damage.DamageEvents;
import com.civilcraft.stats.damage.Hit;
import com.civilcraft.items.ability.slayer.Gear;
import com.civilcraft.items.ability.slayer.PlayerState;
import com.civilcraft.stats.Vitals;
import com.civilcraft.vfx.Displays;
import com.civilcraft.vfx.Fx;
import com.civilcraft.vfx.Scene;
import com.civilcraft.vfx.SceneVfx;
import com.civilcraft.vfx.Sfx;
import com.civilcraft.vfx.Xf;
import eu.pb4.polymer.virtualentity.api.elements.ItemDisplayElement;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.Display;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;

/**
 * Stand-In Bear: a plush takes your place. For a few seconds it takes most of every hit meant for you and thumps whatever hit it.
 * When it is spent or the time is up it bursts and the stuffing mends you.
 */
public final class StandIn {
	public static final String BEAR = "stand_in_bear";

	static final int HITS = 5;
	static final int TICKS = 200;
	static final double LEAK = 0.15;
	static final double THUMP = 0.8;
	static final double MEND = 0.04;

	private static final class Plush {
		int left;
		int absorbed;
		long until;
		Vec3 pos = Vec3.ZERO;
		Scene scene;
		ItemDisplayElement body;
	}

	private static final PlayerState<Plush> STATE = PlayerState.of(Plush::new, plush -> {
		if (plush.scene != null) {
			plush.scene.stop();
		}
	});
	private static boolean ready;

	private StandIn() {
	}

	public static void init() {
		if (ready) {
			return;
		}
		ready = true;
		DamageEvents.BEFORE_HIT.register(strike -> {
			if (!(strike.victim() instanceof ServerPlayer player) || !strike.kind().equals(Hit.Kind.MOB)) {
				return;
			}
			Plush plush = STATE.peek(player.getUUID());
			if (plush == null || plush.left <= 0 || plush.until <= Tasks.tick()) {
				return;
			}
			strike.multiply(LEAK);
			plush.left--;
			plush.absorbed++;
			Tasks.later(1, () -> hit(player, plush, strike.attacker() instanceof LivingEntity mob ? mob : null));
		});
		ServerLifecycleEvents.SERVER_STOPPED.register(server -> { });
	}

	private static void hit(ServerPlayer player, Plush plush, LivingEntity attacker) {
		ServerLevel level = player.level();
		if (plush.scene != null && !plush.scene.isEnded()) {
			plush.scene.tween(plush.body, Xf.at(0, 0.95, 0).scale(1.2f), 2);
			Tasks.later(3, () -> {
				if (plush.scene != null && !plush.scene.isEnded()) {
					plush.scene.tween(plush.body, Xf.at(0, 0.95, 0).scale(1.6f), 4);
				}
			});
		}
		Fx.burst(level, plush.pos.add(0, 1, 0), 0.9, Care.CREAM, 6, 16, "smoke_puff");
		Sfx.play(level, plush.pos, SoundEvents.WOOL.breakSound().orElseThrow().value(), 1.2f, 0.7f);
		if (attacker != null && attacker.isAlive() && Gear.enemies(player).test(attacker)) {
			Damage.knockback(attacker, plush.pos, 1.2);
			Damage.deal(attacker, player, Hit.ability(Damage.meleeBase(player) * THUMP, 0).ignoringIFrames());
			Fx.burst(level, Care.chest(attacker), 0.6, Care.PINK, 3, 12, "mote");
		}
		if (plush.left <= 0) {
			finish(player, plush);
		}
	}

	private static void finish(ServerPlayer player, Plush plush) {
		if (plush.until == 0) {
			return;
		}
		plush.until = 0;
		if (plush.scene != null) {
			plush.scene.stop();
		}
		ServerLevel level = player.level();
		Fx.burst(level, plush.pos.add(0, 1, 0), 1.6, Care.PINK, 14, 26, "mote");
		Fx.ring(level, plush.pos, 3, Care.GOLD, 18, "care_lace");
		Sfx.play(level, plush.pos, SoundEvents.AMETHYST_BLOCK_CHIME, 1.2f, 1.4f);
		if (!player.isRemoved() && player.isAlive()) {
			Damage.heal(player, Vitals.maxHp(player) * MEND * plush.absorbed);
			Care.tell(player, "The bear is spent");
		}
	}

	public static boolean stand(AbilityUse use) {
		ServerPlayer player = use.player();
		Plush plush = STATE.get(player);
		if (plush.until > Tasks.tick()) {
			Care.tell(player, "It is already standing in");
			return false;
		}
		ServerLevel level = player.level();
		plush.left = HITS;
		plush.absorbed = 0;
		plush.pos = player.position();
		plush.until = Tasks.tick() + TICKS;
		Vec3 pos = plush.pos;

		// Wind-up: stuffing swirls up from the ground in a ring of lace.
		Fx.ring(level, pos, 2.6, Care.CREAM, 20, "care_lace");
		Fx.burst(level, pos.add(0, 0.4, 0), 1.0, Care.CREAM, 10, 18, "smoke_puff");
		Sfx.play(level, pos, SoundEvents.WOOL.placeSound().orElseThrow().value(), 1.4f, 0.6f);

		// Strike: a column of stuffing rises beside you, tied with a knot, and plants itself.
		Scene scene = Scene.at(level, pos).budget(SceneVfx.Kind.COSMETIC, 3);
		plush.body = scene.add(Displays.billboard(Displays.fullBright(Displays.item(Fx.stack("plume", Care.PINK), Xf.at(0, 0.2, 0).scale(0.2f))), Display.BillboardConstraints.VERTICAL));
		ItemDisplayElement bow = scene.add(Displays.billboard(Displays.fullBright(Displays.item(Fx.stack("stitch_knot", Care.ROSE), Xf.at(0, 1.3, 0).scale(0.1f))), Display.BillboardConstraints.CENTER));
		ItemDisplayElement heart = scene.add(Displays.billboard(Displays.fullBright(Displays.item(Fx.stack("mote", Care.ROSE), Xf.at(0, 2.2, 0).scale(0.1f))), Display.BillboardConstraints.CENTER));
		scene.at(2, () -> {
			scene.tween(plush.body, Xf.at(0, 0.95, 0).scale(1.6f), 6);
			scene.tween(bow, Xf.at(0, 1.35, 0.1).scale(0.6f), 6);
			scene.tween(heart, Xf.at(0, 2.2, 0).scale(0.5f), 6);
		});
		scene.every(10, () -> scene.tween(heart, Xf.at(0, 2.2 + 0.12 * Math.sin(scene.age() / 4.0), 0).scale(0.5f), 10));
		plush.scene = scene.lifetime(TICKS + 4).start();

		// Aftermath: when the time is up it bursts whether or not it was hit.
		Tasks.later(TICKS, () -> {
			if (plush.until != 0 && plush.until <= Tasks.tick() + 1) {
				finish(player, plush);
			}
		});
		return true;
	}
}
