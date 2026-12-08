package com.civilcraft.core.text;

import com.civilcraft.core.Tasks;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;

/** The System's voice: official notices signed MFLUX. Personal feedback and errors stay on {@link Txt}. */
public final class Sys {
	public static final String PREFIX = "&8[MFLUX] &7";

	private Sys() {
	}

	public static Component line(String text) {
		return Txt.of(PREFIX + text);
	}

	public static void say(ServerPlayer player, String text) {
		player.sendSystemMessage(line(text));
	}

	public static void broadcast(String text) {
		Tasks.server().getPlayerList().broadcastSystemMessage(line(text), false);
	}
}
