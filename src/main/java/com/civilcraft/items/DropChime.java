package com.civilcraft.items;

import com.civilcraft.core.Tasks;
import com.civilcraft.vfx.Sfx;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;

/**
 * Items that make a sound when a player drops them. An item asks for one with {@link #ring}; the drop itself is reported by
 * {@code ServerPlayerMixin}. Players nearby hear it where the stack lands, and one player rings at most once a second so a
 * stack dropped in single items cannot make a racket.
 */
public final class DropChime {
	private record Chime(SoundEvent sound, float volume, float pitch) {
	}

	/** A drop this soon after the last one by the same player makes no sound. */
	static final int COOLDOWN_TICKS = 20;
	private static final Map<String, Chime> CHIMES = new HashMap<>();
	private static final Map<UUID, Long> LAST = new HashMap<>();

	private DropChime() {
	}

	/** Makes the custom item with this id ring when it is dropped. */
	public static void ring(String itemId, SoundEvent sound, float volume, float pitch) {
		CHIMES.put(itemId, new Chime(sound, volume, pitch));
	}

	/** Whether a player who last rang at {@code last} may ring at {@code now}. A null {@code last} means never. */
	static boolean ready(Long last, long now) {
		return last == null || now - last >= COOLDOWN_TICKS;
	}

	/** Called when a living player drops a stack. Rings if the item asked to and the player has not rung this second. */
	public static void dropped(ServerPlayer player, ItemStack stack, ItemEntity item) {
		if (CHIMES.isEmpty() || !(player.level() instanceof ServerLevel level)) {
			return;
		}
		CustomItem custom = CustomItems.of(stack);
		Chime chime = custom == null ? null : CHIMES.get(custom.id());
		if (chime == null) {
			return;
		}
		long now = Tasks.tick();
		if (!ready(LAST.get(player.getUUID()), now)) {
			return;
		}
		LAST.put(player.getUUID(), now);
		Sfx.play(level, item.position(), chime.sound, chime.volume, chime.pitch);
	}
}
