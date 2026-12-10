package com.civilcraft.items.ability.directorate;

import com.civilcraft.core.Tasks;
import com.civilcraft.items.AbilityUse;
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
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.Display;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;

/**
 * Presiding Gavel: it names an enemy and the sentence lands five seconds later. Every hit you deal to the accused in the meantime
 * is added to it. If the accused dies first the sentence is read out over the nearest enemy instead.
 */
public final class Gavel {
	public static final String AXE = "presiding_gavel";

	static final double REACH = 24;
	static final int DELAY = 100;
	static final double OWN = 2.0;
	static final double SHARE = 0.85;
	static final double CAP = 40;
	static final double PASS_RANGE = 8;
	private static final int FALL = 12;

	private static final class Sentence {
		final UUID owner;
		final Vec3 where;
		double dealt;
		int hits;
		Scene scene;
		ItemDisplayElement weight;
		float top;

		Sentence(UUID owner, Vec3 where) {
			this.owner = owner;
			this.where = where;
		}
	}

	private static final Map<UUID, Sentence> SENTENCES = new HashMap<>();
	private static boolean ready;

	private Gavel() {
	}

	/** What the sentence comes to: twice one weapon hit and 85% of everything dealt to the accused, never over 40 hits. */
	public static double sentenceOf(double weaponHit, double dealt) {
		return Math.min(CAP * weaponHit, OWN * weaponHit + SHARE * dealt);
	}

	public static void init() {
		if (ready) {
			return;
		}
		ready = true;
		DamageEvents.AFTER_HIT.register((victim, attacker, amount, crit, kind) -> {
			Sentence sentence = SENTENCES.get(victim.getUUID());
			if (sentence == null || amount <= 0 || !(attacker instanceof ServerPlayer player) || !player.getUUID().equals(sentence.owner)) {
				return;
			}
			sentence.dealt += amount;
			sentence.hits++;
			if (victim.level() instanceof ServerLevel level) {
				Fx.burst(level, Dais.chest(victim), 0.7, Dais.GOLD, 4, 10, "ember");
				Sfx.play(level, victim.position(), SoundEvents.ANVIL_LAND, 0.35f, 1.8f);
				if (sentence.scene != null && !sentence.scene.isEnded()) {
					sentence.scene.tween(sentence.weight, Xf.at(0, sentence.top, 0).scale(0.4f + Math.min(1.1f, sentence.hits * 0.1f)), 4);
				}
			}
		});
		ServerLifecycleEvents.SERVER_STOPPED.register(server -> SENTENCES.clear());
	}

	public static boolean sentence(AbilityUse use) {
		ServerPlayer player = use.player();
		ServerLevel level = player.level();
		LivingEntity accused = Gear.aimedEnemy(player, REACH);
		if (accused == null) {
			Dais.tell(player, "&cNobody in sight to sentence");
			return false;
		}
		if (SENTENCES.containsKey(accused.getUUID())) {
			Dais.tell(player, "&cIt is already sentenced");
			return false;
		}
		Sentence sentence = new Sentence(player.getUUID(), accused.position());
		SENTENCES.put(accused.getUUID(), sentence);

		// Wind-up: the court sits round the accused and the gavel falls three times, each harder than the last.
		Fx.circle(level, accused.position(), 2.6, Dais.GOLD, 28);
		Fx.aura(accused, Dais.GOLD, DELAY, "chain_link");
		for (int i = 0; i < 3; i++) {
			int k = i;
			Tasks.later(i * 6, () -> {
				if (accused.isRemoved()) {
					return;
				}
				Fx.impact(level, accused.position(), 0.3 + 0.15 * k, Dais.GOLD);
				Sfx.play(level, accused.position(), SoundEvents.ANVIL_LAND, 1.0f, 1.5f - 0.25f * k);
			});
		}
		sentence.top = accused.getBbHeight() + 0.7f;
		sentence.scene = Scene.on(accused).budget(SceneVfx.Kind.COSMETIC, 1);
		sentence.weight = sentence.scene.add(Displays.billboard(Displays.fullBright(Displays.item(Fx.stack("orb_core", Dais.GOLD), Xf.at(0, sentence.top, 0).scale(0.15f))),
			Display.BillboardConstraints.CENTER));
		sentence.scene.at(1, () -> sentence.scene.tween(sentence.weight, Xf.at(0, sentence.top, 0).scale(0.4f), 18));
		sentence.scene.lifetime(DELAY + 4).start();

		// Strike: the sentence is read out and lands.
		Tasks.later(DELAY, () -> land(player, accused, sentence));
		return true;
	}

	private static void land(ServerPlayer player, LivingEntity accused, Sentence sentence) {
		if (SENTENCES.get(accused.getUUID()) != sentence) {
			return;
		}
		SENTENCES.remove(accused.getUUID());
		sentence.scene.stop();
		if (player.isRemoved() || !(player.level() instanceof ServerLevel level)) {
			return;
		}
		double amount = sentenceOf(Damage.meleeBase(player), sentence.dealt);
		LivingEntity target = accused.isAlive() ? accused : Gear.nearestEnemy(player, sentence.where, PASS_RANGE);
		if (target == null) {
			Fx.burst(level, sentence.where.add(0, 1, 0), 1.2, Dais.PAPER, 8, 20, "ember");
			return;
		}
		Vec3 at = target.position();
		Fx.pillar(level, at, 14, 1.0, Dais.GOLD, FALL + 10);
		Fx.comet(level, at, 16, Dais.PAPER, FALL);
		Sfx.risingChime(level, at, 4, 2, 0.7f);

		// Aftermath: the floor cracks where it was served and the number is read to you.
		Tasks.later(FALL, () -> {
			Vec3 now = target.isAlive() ? target.position() : at;
			if (target.isAlive() && !player.isRemoved()) {
				Damage.deal(target, player, Hit.trueDamage(amount).ignoringIFrames());
			}
			Sfx.play(level, now, SoundEvents.LIGHTNING_BOLT_THUNDER, 0.8f, 1.7f);
			Fx.impact(level, now, 1.0 + Math.min(1.6, sentence.hits * 0.12), Dais.GOLD);
			Fx.crack(level, now, 3.5, Dais.RED, 50);
			Fx.shards(level, now, 2.6, Dais.GOLD, 12, 26);
			Fx.ring(level, now, 5, Dais.GOLD, 22, "ring_double");
			Dais.tell(player, "&7Sentence served: &f" + Math.round(amount));
		});
	}
}
