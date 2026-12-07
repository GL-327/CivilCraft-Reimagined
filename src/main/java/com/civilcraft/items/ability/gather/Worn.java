package com.civilcraft.items.ability.gather;

import com.civilcraft.core.Tasks;
import com.civilcraft.items.ability.slayer.PlayerState;
import com.civilcraft.vfx.Scene;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Function;
import java.util.function.Predicate;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.minecraft.server.level.ServerPlayer;
import org.jspecify.annotations.Nullable;

/** A display scene that rides on a player while their gear asks for it: a moon orb, a heart, leaf wings. */
public final class Worn {
	private static final List<Worn> ALL = new ArrayList<>();

	static {
		// Passives stop firing once the gear comes off, so something has to take the display down.
		ServerLifecycleEvents.SERVER_STARTED.register(server -> Tasks.every(20, () -> ALL.forEach(Worn::prune)));
	}

	private final Predicate<ServerPlayer> stillWorn;
	private final PlayerState<Scene[]> scenes = PlayerState.of(() -> new Scene[1], held -> {
		if (held[0] != null) {
			held[0].stop();
		}
	});

	/** {@code stillWorn} says whether the gear that wants the display is still on the player. */
	public Worn(Predicate<ServerPlayer> stillWorn) {
		this.stillWorn = stillWorn;
		ALL.add(this);
	}

	/** Builds the scene when it should show and is missing (or its entity was replaced), drops it when it should not. */
	public void show(ServerPlayer player, boolean on, Function<ServerPlayer, Scene> make) {
		if (!on) {
			scenes.remove(player.getUUID());
			return;
		}
		Scene[] held = scenes.get(player);
		if (held[0] == null || held[0].isEnded() || held[0].entity() != player) {
			if (held[0] != null) {
				held[0].stop();
			}
			held[0] = make.apply(player);
		}
	}

	public @Nullable Scene scene(ServerPlayer player) {
		Scene[] held = scenes.peek(player.getUUID());
		return held == null ? null : held[0];
	}

	private void prune() {
		for (var id : scenes.ids()) {
			ServerPlayer player = Tasks.server().getPlayerList().getPlayer(id);
			if (player == null || !stillWorn.test(player)) {
				scenes.remove(id);
			}
		}
	}
}
