package com.civilcraft.items.ability.care;

import com.civilcraft.core.Tasks;
import com.civilcraft.items.AbilityUse;
import com.civilcraft.items.ability.slayer.Gear;
import com.civilcraft.items.ability.slayer.PlayerState;
import com.civilcraft.stats.Vitals;
import com.civilcraft.stats.damage.Damage;
import com.civilcraft.stats.damage.DamageEvents;
import com.civilcraft.stats.damage.Hit;
import com.civilcraft.vfx.Fx;
import com.civilcraft.vfx.Scene;
import com.civilcraft.vfx.Sfx;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.LivingEntity;

/**
 * Forecast Card: it shows you what will hit you next. The nearest enemy is marked and named on the bar. The next hits you take
 * are softened, the marked one the most. After each hit the card reads the room again and marks the next.
 */
public final class Forecast {
	public static final String CARD = "forecast_card";

	static final int HITS = 3;
	static final int TICKS = 240;
	static final double SOFT = 0.6;
	static final double SOFTER = 0.3;
	static final double MEND = 0.03;

	private static final class Hand {
		int left;
		int softened;
		long until;
		LivingEntity next;
		Scene mark;
	}

	private static final PlayerState<Hand> STATE = PlayerState.of(Hand::new, hand -> {
		if (hand.mark != null) {
			hand.mark.stop();
		}
	});
	private static boolean ready;

	private Forecast() {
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
			Hand hand = STATE.peek(player.getUUID());
			if (hand == null || hand.left <= 0 || hand.until <= Tasks.tick()) {
				return;
			}
			boolean foretold = hand.next != null && hand.next == strike.attacker();
			strike.multiply(foretold ? SOFTER : SOFT);
			hand.left--;
			hand.softened++;
			Fx.ring(player.level(), player.position(), 1.8, Care.GOLD, 12, "ring_double");
			Fx.burst(player.level(), Care.chest(player), 0.8, Care.CREAM, 4, 14, "mote");
			Care.tell(player, foretold ? "Foretold, and softened" : "Softened");
			Tasks.later(1, () -> {
				if (hand.left <= 0) {
					end(player, hand);
				} else {
					read(player, hand);
				}
			});
		});
		ServerLifecycleEvents.SERVER_STOPPED.register(server -> { });
	}

	private static void read(ServerPlayer player, Hand hand) {
		if (hand.mark != null) {
			hand.mark.stop();
			hand.mark = null;
		}
		LivingEntity next = Gear.nearestEnemy(player, player.position(), 16);
		hand.next = next;
		if (next != null) {
			hand.mark = Fx.aura(next, Care.GOLD, 0, "sigil");
			Care.tell(player, "Next: " + next.getType().getDescription().getString());
		}
	}

	private static void end(ServerPlayer player, Hand hand) {
		if (hand.until == 0) {
			return;
		}
		hand.until = 0;
		hand.left = 0;
		if (hand.mark != null) {
			hand.mark.stop();
			hand.mark = null;
		}
		ServerLevel level = player.level();
		Fx.burst(level, Care.chest(player), 1.4, Care.PINK, 10, 24, "mote");
		Sfx.play(level, player.position(), SoundEvents.AMETHYST_BLOCK_CHIME, 1.0f, 1.8f);
		if (player.isAlive() && !player.isRemoved()) {
			Damage.heal(player, Vitals.maxHp(player) * MEND * hand.softened);
		}
	}

	public static boolean draw(AbilityUse use) {
		ServerPlayer player = use.player();
		Hand hand = STATE.get(player);
		if (hand.until > Tasks.tick()) {
			return false;
		}
		ServerLevel level = player.level();
		hand.left = HITS;
		hand.softened = 0;
		hand.until = Tasks.tick() + TICKS;

		// Wind-up: a card flips up in front of you and shows a lace border.
		Fx.orb(level, player.getEyePosition().add(player.getLookAngle().scale(1.4)), 0.6, Care.CREAM, 16);
		Fx.burst(level, Care.chest(player), 1.0, Care.GOLD, 8, 16, "star4");
		Sfx.play(level, player.position(), SoundEvents.BOOK_PAGE_TURN.value(), 1.2f, 1.2f);

		// Strike: it reads the room and marks what will come for you.
		Tasks.later(8, () -> {
			Fx.ring(level, player.position(), 3, Care.GOLD, 18, "care_lace");
			read(player, hand);
		});

		// Follow-through: it keeps reading while you fight.
		Tasks.Handle again = Tasks.every(20, () -> {
			if (hand.until > Tasks.tick() && !player.isRemoved()) {
				read(player, hand);
			}
		});

		// Aftermath: out of time, the card turns into warm motes.
		Tasks.later(TICKS, () -> {
			again.cancel();
			if (hand.until != 0 && hand.until <= Tasks.tick() + 1) {
				end(player, hand);
			}
		});
		return true;
	}
}
