package com.civilcraft.slayer;

import com.civilcraft.core.Tasks;
import com.civilcraft.core.gui.Icon;
import com.civilcraft.core.gui.MainMenu;
import com.civilcraft.core.hud.Sidebar;
import com.civilcraft.core.player.Pool;
import com.civilcraft.core.player.Profiles;
import com.civilcraft.core.text.Txt;
import com.civilcraft.items.Gates;
import com.civilcraft.mobs.Family;
import com.civilcraft.slayer.family.SlayerFamilies;
import com.civilcraft.slayer.understudy.Understudy;
import com.civilcraft.vfx.Sfx;
import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;
import java.util.function.ToIntFunction;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.item.Items;
import org.jspecify.annotations.Nullable;

/** Bounty families, bounty levels and the contract system: the public face of the package. */
public final class Slayers {
	private static final Map<String, SlayerFamily> FAMILIES = new LinkedHashMap<>();
	private static ToIntFunction<ServerPlayer> combatLevel = player -> Integer.MAX_VALUE;

	private Slayers() {
	}

	public static void init() {
		Pool.track("Slayer XP", player -> Pool.sum(player, SlayerData.KEY, data -> data.xp.values().stream().mapToLong(Long::longValue).sum()));
		Sidebar.addLine(13, Slayers::sidebar);
		SlayerFamilies.registerAll();
		Gates.provider("slayer", Slayers::meetsGate, arg -> {
			String[] parts = arg.split(":");
			SlayerFamily family = FAMILIES.get(parts[0]);
			return "Requires " + (family == null ? parts[0] : family.name()) + " bounty level " + Txt.roman(Integer.parseInt(parts[1]));
		});
		SlayerAltar.register();
		Quests.init();
		Rituals.init();
		Understudy.init();
		SlayerCommand.init();
		MainMenu.add(40, Icon.of(Items.WRITABLE_BOOK).name(SlayerText.HOUSE + "Bounties").lore("&7Contracts on the seven specimens,", "&7your levels and any pay you are owed"), SlayerMenu::open);
	}

	/** Adds a family; call from {@link SlayerFamilies#registerAll}. */
	/** The contract a player has open, for the sidebar: the specimen, its tier and how far the charge has got. */
	private static @Nullable Component sidebar(ServerPlayer player) {
		Quest quest = quest(player);
		if (quest == null) {
			return null;
		}
		String name = quest.family.isEmpty() ? quest.family : Character.toUpperCase(quest.family.charAt(0)) + quest.family.substring(1);
		String tier = quest.tier >= 1 && quest.tier <= 5 ? new String[] {"I", "II", "III", "IV", "V"}[quest.tier - 1] : String.valueOf(quest.tier);
		String state = quest.fighting ? "&cfight" : quest.isFull() ? "&aready" : "&f" + (int) Math.floor(quest.charge / Math.max(1, quest.needed) * 100) + "%";
		return Txt.of(SlayerText.HOUSE + "Bounty &f" + name + " " + tier + " " + state);
	}

	public static void register(SlayerFamily family) {
		if (family.tiers().isEmpty() || family.boss().isEmpty()) {
			throw new IllegalStateException("Bounty family " + family.id() + " needs a boss and at least one tier");
		}
		if (FAMILIES.putIfAbsent(family.id(), family) != null) {
			throw new IllegalStateException("Bounty family " + family.id() + " is registered twice");
		}
	}

	public static Collection<SlayerFamily> families() {
		return FAMILIES.values();
	}

	public static @Nullable SlayerFamily family(String id) {
		return FAMILIES.get(id);
	}

	public static @Nullable SlayerFamily family(Family mobs) {
		return FAMILIES.get(mobs.name().toLowerCase(Locale.ROOT));
	}

	/** Bounty level 0 to 7 in a mob family; 0 for a family that has no bounty. */
	public static int level(ServerPlayer player, Family family) {
		return level(player.getUUID(), family);
	}

	public static int level(UUID player, Family family) {
		return Levels.forXp(xp(player, family));
	}

	public static long xp(UUID player, Family family) {
		return Pool.sum(player, SlayerData.KEY, data -> data.xp(id(family)));
	}

	/** The player's open contract, or null. */
	public static @Nullable Quest quest(ServerPlayer player) {
		return Profiles.of(player).get(SlayerData.KEY).quest;
	}

	/** Adds bounty XP, tells the player if they are online and a level was gained. Returns the new level. */
	public static int addXp(UUID player, SlayerFamily family, long amount) {
		SlayerData data = Profiles.of(player).get(SlayerData.KEY);
		long own = data.xp(family.id());
		data.xp.put(family.id(), own + amount);
		Profiles.of(player).markDirty();
		long after = xp(player, family.mobs());
		long before = after - amount;
		int level = Levels.forXp(after);
		ServerPlayer online = Tasks.server().getPlayerList().getPlayer(player);
		if (online != null) {
			if (level > Levels.forXp(before)) {
				Txt.actionBar(online, SlayerText.colour(family) + family.name() + " bounty level " + Txt.roman(level));
				Sfx.play(online.level(), online.position(), SoundEvents.PLAYER_LEVELUP, 1f, 1f);
			} else {
				Txt.actionBar(online, SlayerText.colour(family) + "+" + Txt.num(amount) + " " + family.name() + " bounty XP");
			}
		}
		return level;
	}

	/** Sets the player's XP to exactly the threshold of {@code level} (0 clears it). */
	public static void setLevel(UUID player, SlayerFamily family, int level) {
		long mates = xp(player, family.mobs()) - Profiles.of(player).get(SlayerData.KEY).xp(family.id());
		Profiles.of(player).get(SlayerData.KEY).xp.put(family.id(), Math.max(0, Levels.xpFor(level) - mates));
		Profiles.of(player).markDirty();
	}

	/**
	 * Points the Combat level requirements at the real skill. Until something calls this every player counts as
	 * meeting them.
	 */
	public static void setCombatLevel(ToIntFunction<ServerPlayer> source) {
		combatLevel = source;
	}

	static int combatLevel(ServerPlayer player) {
		return combatLevel.applyAsInt(player);
	}

	/** The item id of an enchanted book for loot tables, e.g. {@code book("leeching", 3)}. */
	public static String book(String enchant, int level) {
		return "enchant_book:" + enchant + ":" + level;
	}

	private static boolean meetsGate(ServerPlayer player, String arg) {
		String[] parts = arg.split(":");
		SlayerFamily family = FAMILIES.get(parts[0]);
		return family != null && level(player, family.mobs()) >= Integer.parseInt(parts[1]);
	}

	private static String id(Family family) {
		return family.name().toLowerCase(Locale.ROOT);
	}
}
