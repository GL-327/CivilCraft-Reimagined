package com.civilcraft.assistant;

import com.civilcraft.core.Ids;
import com.civilcraft.core.config.Config;
import com.civilcraft.core.hud.Sidebar;
import com.civilcraft.core.player.ProfileKey;
import com.civilcraft.core.text.Txt;
import java.util.Locale;
import java.util.function.Predicate;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.FontDescription;
import net.minecraft.network.chat.Style;
import net.minecraft.server.level.ServerPlayer;

/** The assistant that lives in each player's head. Personal moments use its voice; official notices stay on {@code Sys}. */
public final class Assistant {
	static final ProfileKey<AssistantData> DATA = ProfileKey.of("assistant", AssistantData.class, AssistantData::new);
	/** The private-use character the font draws as the mascot. */
	static final String MASCOT = "\uE000";
	private static final int STATUS_ORDER = 90;

	private static volatile Predicate<ServerPlayer> driusAvailable = player -> false;
	private static volatile Predicate<ServerPlayer> silencer = player -> false;

	private Assistant() {
	}

	/** Drius answers only while this is true for the player. Without it he is "not installed". */
	public static void setDriusAvailable(Predicate<ServerPlayer> available) {
		driusAvailable = available;
	}

	/** While this is true for a player, Drius is listening: Cara says one line and never lets anything slip. */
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
		Sidebar.addLine(STATUS_ORDER, player -> Txt.of(AiCommand.thinking(player.getUUID()) && !Reboot.active(player) ? "&d◌ &7thinking" : Reboot.statusText(player)));
		Reboot.init();
		Knowledge.init();
		Tips.init();
		AiCommand.init();
	}

	public static String name() {
		return Config.get().assistantName;
	}

	public static String format(String text) {
		return "&d" + name() + " &8» &f" + text;
	}

	public static Component line(String text) {
		return Txt.of(format(text));
	}

	public static void say(ServerPlayer player, String text) {
		player.sendSystemMessage(line(text));
	}

	/** The sidebar title: the mascot picture, then the name. */
	public static Component title() {
		Component mascot = Component.literal(MASCOT).withStyle(Style.EMPTY.withFont(new FontDescription.Resource(Ids.of("assistant"))));
		return Component.empty().append(mascot).append(Txt.of(" &d&l" + name().toUpperCase(Locale.ROOT)));
	}
}
