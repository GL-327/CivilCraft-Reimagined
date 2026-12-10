package com.civilcraft.items.ability.thirteen;

import com.civilcraft.core.Tasks;
import com.civilcraft.core.hud.ActionBar;
import com.civilcraft.core.text.Txt;
import com.civilcraft.items.Abilities;
import com.civilcraft.items.ability.slayer.PlayerState;
import com.civilcraft.items.relic.Relics;
import com.civilcraft.stats.Mana;
import com.civilcraft.stats.Vitals;
import com.civilcraft.stats.damage.DamageEvents;
import com.civilcraft.stats.damage.Hit;
import com.civilcraft.vfx.Fx;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.minecraft.server.level.ServerPlayer;

/** The two relics. Neither has a click: the bag counts them and these listeners do the rest. */
public final class FieldRelics {
	public static final String CELL = "reserve_cell";
	public static final String LAMP = "failsafe_lamp";

	static final int RECHARGE = 600;
	static final int WINDOW = 60;
	static final double CELL_BONUS = 50;
	static final double LOW = 0.4;
	static final double LAMP_DEALT = 1.25;
	static final double LAMP_TAKEN = 0.85;
	private static final int AMBER = 0xFFB02E;
	private static final int RED = 0xFF4A2A;

	private static final PlayerState<PlayerState.Cooldown> CHARGE = PlayerState.of(PlayerState.Cooldown::new);
	private static final PlayerState<long[]> BOOST = PlayerState.of(() -> new long[1]);
	private static boolean ready;

	private FieldRelics() {
	}

	/** True at or under 40% of max health. */
	public static boolean low(double hp, double max) {
		return hp <= max * LOW;
	}

	private static boolean low(ServerPlayer player) {
		return low(Vitals.hp(player), Vitals.maxHp(player));
	}

	public static void init() {
		if (ready) {
			return;
		}
		ready = true;
		Abilities.onCast(use -> {
			ServerPlayer player = use.player();
			if (use.ability().mana() > 0 && Relics.has(player, CELL) && CHARGE.get(player).ready()) {
				CHARGE.get(player).start(RECHARGE);
				BOOST.get(player)[0] = Tasks.tick() + WINDOW;
				// The cast has not been charged yet, so the refund goes in a tick later.
				Tasks.later(1, () -> Mana.restore(player, use.ability().mana()));
				Fx.aura(player, AMBER, WINDOW, "star4");
				ActionBar.flash(player, Txt.of("&6Reserve cell spent"), 40);
			}
		});
		DamageEvents.BEFORE_HIT.register(strike -> {
			ServerPlayer dealer = strike.player();
			if (dealer != null) {
				long[] boost = BOOST.peek(dealer.getUUID());
				if (strike.kind() == Hit.Kind.ABILITY && boost != null && Tasks.tick() < boost[0] && Relics.has(dealer, CELL)) {
					strike.addPercent(CELL_BONUS);
				}
				if (low(dealer) && Relics.has(dealer, LAMP)) {
					strike.multiply(LAMP_DEALT);
				}
			}
			if (strike.victim() instanceof ServerPlayer wearer && low(wearer) && Relics.has(wearer, LAMP)) {
				strike.multiply(LAMP_TAKEN);
			}
		});
		ServerLifecycleEvents.SERVER_STARTED.register(server -> Tasks.every(20, () -> {
			for (ServerPlayer player : server.getPlayerList().getPlayers()) {
				if (player.isAlive() && low(player) && Relics.has(player, LAMP)) {
					Fx.aura(player, RED, 24, "ember");
				}
			}
		}));
	}
}
