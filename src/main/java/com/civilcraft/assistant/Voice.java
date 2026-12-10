package com.civilcraft.assistant;

import com.civilcraft.core.config.Config;
import com.civilcraft.core.player.Profiles;
import java.util.UUID;
import net.minecraft.network.protocol.game.ClientboundSoundPacket;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;

/**
 * The small sounds she makes while she speaks. Her line is read out letter by letter over the time her mouth moves, and each
 * letter is one short note. The gaps between words are silent, so a line has the rhythm of speech. Only the player she is
 * talking to hears it, on the game's voice slider, and {@code /ai voice off} switches it off.
 */
final class Voice {
	/** A note at most this often, so a long word is a run of notes and not a buzz. */
	static final int EVERY_TICKS = 3;
	static final float VOLUME = 0.3f;
	/** Five notes that sound well in any order. */
	private static final int[] SCALE = {0, 2, 4, 7, 9};
	private static final double MIDDLE = 1.12;

	private Voice() {
	}

	/** True if this player hears her: the server allows it, they have unlocked Tier 1+ audio/signal and have not switched it off. */
	static boolean on(ServerPlayer player) {
		return Config.get().assistantVoice && Profiles.of(player).get(Assistant.DATA).voice && Jailbreak.hasDot(player);
	}

	/** The letter she is on, {@code ticksIn} ticks into a line that takes {@code ticks} to say. 0 between words and once she is done. */
	static char letter(String line, long ticksIn, int ticks) {
		if (line.isEmpty() || ticks <= 0 || ticksIn < 0 || ticksIn >= ticks) {
			return 0;
		}
		char at = line.charAt((int) Math.min(line.length() - 1, ticksIn * line.length() / ticks));
		return Character.isLetterOrDigit(at) ? at : 0;
	}

	/** How high one letter sounds: the letter picks the note, the player's own shift and her mood move it up or down. */
	static float pitch(char letter, int own, String face) {
		int mood = switch (face == null ? "" : face) {
			case "happy", "laugh", "surprised", "wink" -> 2;
			case "sad", "worried", "serious", "sleepy", "think", "glitch" -> -3;
			default -> 0;
		};
		int note = SCALE[Character.toLowerCase(letter) % SCALE.length] + own + mood;
		return (float) Math.clamp(MIDDLE * Math.pow(2, note / 12.0), 0.5, 2.0);
	}

	/** This player's own shift, up to a tone either way, so no two of her sound quite alike. */
	static int own(UUID player) {
		return Math.floorMod(player.hashCode(), 5) - 2;
	}

	/** Called every tick while she talks: sounds the letter she is on, if it is time for one. */
	static void speak(ServerPlayer player, String line, long ticksIn, int ticks, String face) {
		if (ticksIn % EVERY_TICKS != 0 || !on(player)) {
			return;
		}
		char letter = letter(line, ticksIn, ticks);
		if (letter == 0) {
			return;
		}
		player.connection.send(new ClientboundSoundPacket(SoundEvents.NOTE_BLOCK_BIT, SoundSource.VOICE, player.getX(), player.getEyeY(), player.getZ(),
			VOLUME, pitch(letter, own(player.getUUID()), face), player.getRandom().nextLong()));
	}
}
