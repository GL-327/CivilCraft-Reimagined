package com.civilcraft.assistant;

import com.civilcraft.core.config.Config;
import com.civilcraft.core.hud.ActionBar;
import com.civilcraft.core.hud.Sidebar;
import com.civilcraft.core.player.ProfileKey;
import com.civilcraft.core.player.Profiles;
import com.civilcraft.core.text.Txt;
import java.util.function.Predicate;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.server.level.ServerPlayer;

/** The assistant that lives in each player's head. Personal moments use its voice; official notices stay on {@code Sys}. */
public final class Assistant {
	static final ProfileKey<AssistantData> DATA = ProfileKey.of("assistant", AssistantData.class, AssistantData::new);
	private static final int STATUS_ORDER = 90;
	/** What she said lately by herself, for the next question. */
	static final Said SAID = new Said();

	private static volatile Predicate<ServerPlayer> driusAvailable = player -> false;
	private static volatile Predicate<ServerPlayer> silencer = player -> false;

	private Assistant() {
	}

	/** Drius answers only while this is true for the player. Without it he is "not installed". */
	public static void setDriusAvailable(Predicate<ServerPlayer> available) {
		driusAvailable = available;
	}

	/** While this is true for a player, Drius is listening: M.I.C.A says one line and never lets anything slip. */
	public static void setSilencer(Predicate<ServerPlayer> active) {
		silencer = active;
	}

	static boolean driusAvailable(ServerPlayer player) {
		return driusAvailable.test(player);
	}

	static boolean silenced(ServerPlayer player) {
		return silencer.test(player);
	}

	public static void init() {
		Sidebar.addLine(STATUS_ORDER, player -> Txt.of(AiCommand.thinking(player.getUUID()) && !Reboot.active(player) ? eyeColour(player) + "◌ &7thinking" : Reboot.statusText(player)));
		Sidebar.addLine(STATUS_ORDER - 1, player -> Power.sidebar(player));
		// The display is hers to light: it is off until the player asks for it, and it goes dark while she sleeps.
		Sidebar.setGate(Power::display);
		ActionBar.setGate(Power::display);
		Power.init();
		Reboot.init();
		Knowledge.init();
		Tips.init();
		Worry.init();
		Cheer.init();
		Welcome.init();
		Helm.init();
		Weather.init();
		Elements.init();
		Dread.init();
		Town.init();
		WayHome.init();
		Bond.init();
		Notice.init();
		Stage.init();
		AiCommand.init();
		Wardrobe.init();
	}

	public static String name() {
		return Config.get().assistantName;
	}

	/** The colour code of her eyes for this player. Everything of hers in their interface wears it. */
	static String eyeColour(ServerPlayer player) {
		return "&#" + Look.hex(Profiles.of(player).get(DATA).look.eyes);
	}

	/** What stands in front of her lines in chat: her name in the colour of her eyes. */
	static String prefix(ServerPlayer player) {
		return eyeColour(player) + name() + " &8\u00bb &f";
	}

	public static void say(ServerPlayer player, String text) {
		say(player, text, Direction.guess(text));
	}

	/**
	 * Says the line in chat, and she acts it out the way the direction says. Asleep, the words still reach the player but she does not
	 * stir. It is kept for a few minutes as something she said by herself, so the next question can ask about it.
	 */
	public static void say(ServerPlayer player, String text, Direction direction) {
		SAID.add(player.getUUID(), text, System.currentTimeMillis());
		answer(player, text, direction);
	}

	/** An answer to the player's own question: said and acted like any line, but it is in her memory of the talk already. */
	static void answer(ServerPlayer player, String text, Direction direction) {
		if (Power.asleep(player)) {
			// Asleep, whatever she has to say comes out as a murmur, and she does not stir for it.
			player.sendSystemMessage(Component.empty().append(Txt.of("&8" + name() + " &8» ")).append(words(text).withStyle(ChatFormatting.GRAY, ChatFormatting.ITALIC)));
			return;
		}
		player.sendSystemMessage(Component.empty().append(Txt.of(prefix(player))).append(words(text).withStyle(ChatFormatting.WHITE)));
		Stage.perform(player, text, direction);
	}

	/** Her words as they are, so "Q&A" stays "Q&A". Only the glitch of a cut-off at the end is drawn as one. */
	static MutableComponent words(String text) {
		int glitch = CutOff.glitchAt(text);
		if (glitch < 0) {
			return Component.literal(text);
		}
		return Component.literal(text.substring(0, glitch)).append(Txt.of(text.substring(glitch)));
	}

	/** The sidebar title for this player: her portrait, then her name. */
	public static Component title(ServerPlayer player) {
		return Stage.title(player);
	}
}
