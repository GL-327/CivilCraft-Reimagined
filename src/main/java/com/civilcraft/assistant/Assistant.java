package com.civilcraft.assistant;

import com.civilcraft.core.Perms;
import com.civilcraft.core.config.Config;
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
	/** The last line of the sidebar. */
	private static final int ROUTED_ORDER = 99;
	/** What she said lately by herself, for the next question. */
	static final Said SAID = new Said();
	/** When each player last spoke to her, and how long after that what she says still counts as an answer. */
	private static final java.util.Map<java.util.UUID, Long> TOUCHED = new java.util.concurrent.ConcurrentHashMap<>();
	private static final long ASKED_MILLIS = 20_000;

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
		// Admins bypass Drius silencing completely.
		return !Perms.isAdmin(player) && silencer.test(player);
	}

	public static void init() {
		Sidebar.addLine(STATUS_ORDER, player -> !Rest.awake(player) ? null : Txt.of(AiCommand.thinking(player.getUUID()) && !Reboot.active(player) ? eyeColour(player) + "◌ &7thinking" : Reboot.statusText(player)));
		Sidebar.addLine(STATUS_ORDER - 1, player -> Rest.awake(player) ? Power.sidebar(player) : null);
		Sidebar.addLine(ROUTED_ORDER, player -> Rest.awake(player) ? routedBy(player) : null);
		// The CIVILCRAFT sidebar is the chip's own display: on unless the player turns it off, and lit while she sleeps.
		Sidebar.setGate(player -> Profiles.of(player).get(DATA).ui || Power.inTunnel(player));
		Rest.init();
		Power.init();
		Reboot.init();
		Knowledge.init();
		Tips.init();
		Worry.init();
		FieldGuide.init();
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
		Jailbreak.init();
		Tutorial.init();
		Scold.init();
		Stage.init();
		AiCommand.init();
		Wardrobe.init();
	}

	public static String name() {
		return Config.get().assistantName;
	}

	/** Her name to this player: the one they gave her, or the server's. */
	public static String name(ServerPlayer player) {
		String own = Profiles.of(player).get(DATA).name;
		return own == null || own.isBlank() ? name() : own;
	}

	/** The longest name a player may give her or ask to be called. */
	static final int NAME_LENGTH = 16;

	/** A name a player typed, down to letters, digits, spaces and . ' - and to {@link #NAME_LENGTH}; empty when nothing is left of it. */
	static String cleanName(String raw) {
		// Colour codes go whole, so "&cNova" is Nova and not cNova.
		String clean = raw == null ? "" : raw.replaceAll("(?i)[&\u00a7](#[0-9a-f]{6}|[0-9a-fk-or])", "").replaceAll("[^\\p{L}\\p{N} .'-]", "").strip().replaceAll("\\s+", " ");
		return clean.length() > NAME_LENGTH ? clean.substring(0, NAME_LENGTH).strip() : clean;
	}

	/** The hub's title: hers while she is there for the player, the site's while she rests. */
	public static String hubTitle(ServerPlayer player) {
		return Rest.awake(player) ? name(player) : "CivilCraft";
	}

	/** The colour code of her eyes for this player. Everything of hers in their interface wears it. */
	static String eyeColour(ServerPlayer player) {
		return "&#" + Look.hex(Profiles.of(player).get(DATA).look.eyes);
	}

	/** What stands in front of her lines in chat: her name in the colour of her eyes. */
	static String prefix(ServerPlayer player) {
		return eyeColour(player) + name(player) + " &8\u00bb &f";
	}

	public static void say(ServerPlayer player, String text) {
		say(player, text, Direction.guess(text));
	}

	/**
	 * Says the line in chat, and she acts it out the way the direction says. The line is what she means: the model puts it in her
	 * own words first when it can do that quickly ({@link Voiced}). Asleep, the words still reach the player but she does not stir.
	 */
	public static void say(ServerPlayer player, String text, Direction direction) {
		if (!Rest.awake(player)) {
			return;
		}
		// Told to keep to herself, she says only what answers something the player just did with her.
		if (!Profiles.of(player).get(DATA).chatty && !asked(player)) {
			return;
		}
		Voiced.say(player, text, direction);
	}

	/** The player just spoke to her, with a command or in one of her menus: what she says for a while is an answer, not a remark. */
	static void touched(ServerPlayer player) {
		TOUCHED.put(player.getUUID(), System.currentTimeMillis());
	}

	static boolean asked(ServerPlayer player) {
		Long at = TOUCHED.get(player.getUUID());
		return at != null && System.currentTimeMillis() - at < ASKED_MILLIS;
	}

	/** The line as it is finally said. It is kept for a few minutes as something she said by herself, so the next question can ask about it. */
	static void spoken(ServerPlayer player, String text, Direction direction) {
		SAID.add(player.getUUID(), text, System.currentTimeMillis());
		answer(player, text, direction);
	}

	/** An answer to the player's own question: said and acted like any line, but it is in her memory of the talk already. */
	static void answer(ServerPlayer player, String text, Direction direction) {
		if (!Rest.awake(player)) {
			return;
		}
		if (Power.asleep(player)) {
			// Asleep, whatever she has to say comes out as a murmur, and she does not stir for it.
			player.sendSystemMessage(Component.empty().append(Txt.of("&8" + name(player) + " &8» ")).append(words(text).withStyle(ChatFormatting.GRAY, ChatFormatting.ITALIC)));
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

	/** The sidebar title: the chip's own display, CIVILCRAFT. Only its bottom line says who runs it. */
	public static Component title(ServerPlayer player) {
		return Txt.of("&f&lCIVILCRAFT");
	}

	/** The bottom line of the sidebar: who routes it, in the colour of her eyes. */
	private static Component routedBy(ServerPlayer player) {
		return Txt.of("&8⌁ routed via " + eyeColour(player) + name(player));
	}
}
