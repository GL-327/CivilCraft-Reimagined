package com.civilcraft.items.ability.thirteen;

import com.civilcraft.core.Tasks;
import com.civilcraft.items.ability.slayer.Gear;
import com.civilcraft.items.ability.slayer.PlayerState;
import com.civilcraft.vfx.Fx;
import com.civilcraft.vfx.Scene;
import java.util.UUID;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.minecraft.server.level.ServerPlayer;

/** One persistent orbiting effect per wearer of a set. It is dropped as soon as the set is no longer worn. */
final class WornAura {
	private final String set;
	private final int colour;
	private final String sprite;
	private final PlayerState<Scene[]> held = PlayerState.of(() -> new Scene[1], scene -> {
		if (scene[0] != null) {
			scene[0].stop();
		}
	});

	WornAura(String set, int colour, String sprite) {
		this.set = set;
		this.colour = colour;
		this.sprite = sprite;
	}

	void init() {
		ServerLifecycleEvents.SERVER_STARTED.register(server -> Tasks.every(20, () -> {
			for (UUID id : held.ids()) {
				ServerPlayer player = server.getPlayerList().getPlayer(id);
				if (player == null || Gear.setForm(player, set) == 0) {
					held.remove(id);
				}
			}
		}));
	}

	void keep(ServerPlayer player) {
		Scene[] scene = held.get(player);
		if (scene[0] == null || scene[0].isEnded()) {
			scene[0] = Fx.aura(player, colour, 0, sprite);
		}
	}
}
