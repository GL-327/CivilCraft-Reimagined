package com.civilcraft.items.ability.directorate;

import com.civilcraft.core.Tasks;
import com.civilcraft.items.AbilityUse;
import com.civilcraft.items.ability.BowShots;
import com.civilcraft.items.ability.slayer.Gear;
import com.civilcraft.stats.damage.Damage;
import com.civilcraft.stats.damage.DamageEvents;
import com.civilcraft.stats.damage.Hit;
import com.civilcraft.vfx.Displays;
import com.civilcraft.vfx.Fx;
import com.civilcraft.vfx.Scene;
import com.civilcraft.vfx.SceneVfx;
import com.civilcraft.vfx.Sfx;
import com.civilcraft.vfx.Xf;
import eu.pb4.polymer.virtualentity.api.elements.ItemDisplayElement;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.Display;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;

/**
 * Receiver's Ledger: a fully drawn arrow opens an account where it lands. For ten seconds a share of everything you deal inside it
 * is entered, and when it closes the whole sum is paid out to every enemy still inside, in one burst.
 */
public final class Ledger {
	public static final String BOW = "receivers_ledger";

	static final double RADIUS = 5;
	static final int TICKS = 200;
	static final double SHARE = 0.4;
	static final double CAP = 30;
	private static final double LEAST = 0.25;
	private static final int CHARGE = 14;

	private static final class Account {
		final UUID owner;
		final Vec3 pos;
		double entered;
		long lastBeam;
		Scene scene;
		ItemDisplayElement coin;
		float top = 2.4f;

		Account(UUID owner, Vec3 pos) {
			this.owner = owner;
			this.pos = pos;
		}
	}

	private static final List<Account> OPEN = new ArrayList<>();
	private static boolean paying;
	private static boolean ready;

	private Ledger() {
	}

	/** What an account pays out: everything entered, but never more than 30 weapon hits. */
	public static double payout(double entered, double weaponHit) {
		return Math.min(CAP * weaponHit, entered);
	}

	public static void init() {
		if (ready) {
			return;
		}
		ready = true;
		BowShots.init();
		DamageEvents.AFTER_HIT.register((victim, attacker, amount, crit, kind) -> {
			if (paying || amount <= 0 || victim instanceof Player || !(attacker instanceof ServerPlayer player) || OPEN.isEmpty()) {
				return;
			}
			for (Account account : OPEN) {
				if (!account.owner.equals(player.getUUID()) || victim.position().distanceToSqr(account.pos) > RADIUS * RADIUS) {
					continue;
				}
				account.entered += amount * SHARE;
				if (victim.level() instanceof ServerLevel level && Tasks.tick() - account.lastBeam >= 4) {
					account.lastBeam = Tasks.tick();
					Fx.beam(level, Dais.chest(victim), account.pos.add(0, account.top, 0), Dais.GOLD, 6);
					if (!account.scene.isEnded()) {
						account.scene.tween(account.coin, Xf.at(0, account.top, 0).scale(0.45f + (float) Math.min(1.2, account.entered / 3000.0)), 4);
					}
				}
			}
		});
		ServerLifecycleEvents.SERVER_STOPPED.register(server -> OPEN.clear());
	}

	public static boolean audit(AbilityUse use) {
		ServerPlayer player = use.player();
		LivingEntity target = use.context().target();
		if (target == null || !BowShots.lastShotWasFull(player)) {
			return false;
		}
		ServerLevel level = player.level();
		Account account = new Account(player.getUUID(), target.position());
		OPEN.add(account);

		// Wind-up: the arrow lands, a green baize table spreads under it and the margins are ruled.
		Fx.impact(level, account.pos, 0.8, Dais.GOLD);
		Fx.circle(level, account.pos, RADIUS, Dais.GREEN, TICKS);
		Dais.flat(level, account.pos, "scanline_grid", Dais.GREEN, 1.0f, (float) (RADIUS * 2), 10, TICKS, 0);
		Sfx.play(level, account.pos, SoundEvents.BOOK_PUT, 1.2f, 0.7f);
		for (int i = 0; i < 4; i++) {
			double angle = i * Math.PI / 2 + Math.PI / 4;
			Vec3 corner = account.pos.add(Math.cos(angle) * RADIUS * 0.9, 0, Math.sin(angle) * RADIUS * 0.9);
			Tasks.later(2 + i * 2, () -> Fx.pillar(level, corner, 3.5, 0.3, Dais.GOLD, 24));
		}

		// Strike: a coin of gold hangs over the middle and grows with the account.
		account.scene = Scene.at(level, account.pos).budget(SceneVfx.Kind.COSMETIC, 1);
		account.coin = account.scene.add(Displays.billboard(Displays.fullBright(Displays.item(Fx.stack("orb_core", Dais.GOLD), Xf.at(0, account.top, 0).scale(0.1f))),
			Display.BillboardConstraints.CENTER));
		account.scene.at(6, () -> account.scene.tween(account.coin, Xf.at(0, account.top, 0).scale(0.45f), 10));
		account.scene.lifetime(TICKS + CHARGE).start();

		// Aftermath: it is called in. The coin draws in everything entered and pays it out.
		Tasks.later(TICKS - CHARGE, () -> {
			Fx.orb(level, account.pos.add(0, 1.4, 0), 1.2, Dais.GOLD, CHARGE);
			Sfx.risingChime(level, account.pos, 5, 3, 0.7f);
		});
		Tasks.later(TICKS, () -> close(player, account, level));
		return true;
	}

	private static void close(ServerPlayer player, Account account, ServerLevel level) {
		if (!OPEN.remove(account)) {
			return;
		}
		double weaponHit = player.isRemoved() ? 0 : Damage.meleeBase(player);
		double sum = payout(account.entered, weaponHit);
		if (player.isRemoved() || sum < LEAST * weaponHit) {
			Fx.burst(level, account.pos.add(0, 1.2, 0), RADIUS * 0.5, Dais.PAPER, 8, 20, "ember");
			return;
		}
		Fx.pillar(level, account.pos, 12, 1.4, Dais.GOLD, 20);
		Fx.dome(level, account.pos, RADIUS * 0.8, Dais.GOLD, 20);
		Fx.impact(level, account.pos, 1.0 + Math.min(1.6, sum / (6 * weaponHit)), Dais.GOLD);
		Fx.shards(level, account.pos, RADIUS * 0.7, Dais.GREEN, 16, 26);
		Sfx.play(level, account.pos, SoundEvents.LIGHTNING_BOLT_THUNDER, 0.9f, 1.5f);
		paying = true;
		try {
			Damage.area(level, account.pos, RADIUS, player, Hit.trueDamage(sum).ignoringIFrames(), Gear.enemies(player));
		} finally {
			paying = false;
		}
		Dais.tell(player, "&7Paid out: &f" + Math.round(sum));
	}
}
