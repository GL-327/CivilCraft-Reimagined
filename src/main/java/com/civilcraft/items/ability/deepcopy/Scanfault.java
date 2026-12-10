package com.civilcraft.items.ability.deepcopy;

import com.civilcraft.core.Tasks;
import com.civilcraft.core.hud.ActionBar;
import com.civilcraft.core.text.Txt;
import com.civilcraft.items.ability.slayer.Gear;
import com.civilcraft.items.ability.slayer.PlayerState;
import com.civilcraft.stats.damage.DamageEvents;
import com.civilcraft.vfx.Fx;
import com.civilcraft.vfx.Scene;
import com.civilcraft.vfx.Sfx;
import java.util.UUID;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;

/** The Scanfault set: while it is worn a ring of glitch blocks circles you, and every twelve seconds one hit is dropped before it lands. */
public final class Scanfault {
	public static final String SET = "scanfault";

	static final int RECHARGE = 240;
	private static final PlayerState<PlayerState.Cooldown> FRAME = PlayerState.of(PlayerState.Cooldown::new);
	private static final PlayerState<Scene[]> AURA = PlayerState.of(() -> new Scene[1], held -> {
		if (held[0] != null) {
			held[0].stop();
		}
	});
	private static boolean ready;

	private Scanfault() {
	}

	public static void init() {
		if (ready) {
			return;
		}
		ready = true;
		DamageEvents.BEFORE_HIT.register(strike -> {
			if (strike.attacker() != null && strike.victim() instanceof ServerPlayer wearer && Gear.setForm(wearer, SET) > 0 && FRAME.get(wearer).ready()) {
				strike.absorb(0, () -> {
					FRAME.get(wearer).start(RECHARGE);
					Tasks.later(1, () -> dropped(wearer));
				});
			}
		});
		ServerLifecycleEvents.SERVER_STARTED.register(server -> Tasks.every(20, () -> {
			for (UUID id : AURA.ids()) {
				ServerPlayer player = server.getPlayerList().getPlayer(id);
				if (player == null || Gear.setForm(player, SET) == 0) {
					AURA.remove(id);
				}
			}
		}));
	}

	/** Runs once a second while all four pieces are worn: keeps the ring going. */
	public static void wear(ServerPlayer player) {
		Scene[] held = AURA.get(player);
		if (held[0] == null || held[0].isEnded()) {
			held[0] = Fx.aura(player, Glitch.CYAN, 0, "glitch_blocks");
		}
	}

	private static void dropped(ServerPlayer wearer) {
		if (!wearer.isAlive()) {
			return;
		}
		ServerLevel level = wearer.level();
		Fx.afterimage(wearer, Glitch.MAGENTA, 16);
		Glitch.blocks(level, wearer.position(), 1.4, Glitch.CYAN, 10);
		Fx.burst(level, wearer.position().add(0, 1, 0), 1.6, Glitch.PALE, 14, 10, "shard");
		Sfx.play(level, wearer.position(), SoundEvents.ENDERMAN_TELEPORT, 0.8f, 1.9f);
		ActionBar.flash(wearer, Txt.of("&bFrame dropped"), 30);
	}
}
