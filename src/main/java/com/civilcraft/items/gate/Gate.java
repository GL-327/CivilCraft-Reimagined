package com.civilcraft.items.gate;

import com.civilcraft.core.Tasks;
import com.civilcraft.core.Tester;
import com.civilcraft.core.config.Config;
import com.civilcraft.core.text.Txt;
import com.civilcraft.items.CustomItem;
import com.civilcraft.items.CustomItems;
import com.civilcraft.items.VanillaGear;
import com.civilcraft.items.Equipment;
import com.civilcraft.items.ItemKind;
import com.civilcraft.research.Research;
import com.civilcraft.research.ResearchNode;
import com.civilcraft.research.ResearchTree;
import com.civilcraft.skills.Skill;
import com.civilcraft.skills.SkillMath;
import com.civilcraft.skills.Skills;
import com.civilcraft.stats.Stat;
import com.civilcraft.stats.StatMap;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.function.Function;
import net.fabricmc.fabric.api.entity.event.v1.ServerPlayerEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ItemStack;
import org.jspecify.annotations.Nullable;

/**
 * Whether a player may use a piece of gear. The MFLUX AI in their chip decides what they are cleared to use, so a
 * piece is held back until its research node is done and their skill is up to its tier. A held back piece adds no
 * stats, counts towards no set and fires no abilities, so a weapon hit with it lands as a bare hand.
 *
 * <p>The tree is a team's, so a node a teammate finished counts for everyone. Custom gear is held back by its node
 * and its tier. Vanilla items are free for everyone except the few a node lists by name, which is iron armour, and
 * no skill level holds a vanilla piece back. Relics and pets are not gear.
 */
public final class Gate {
	/** The highest tier the game has. Tier 0 asks for nothing and each step up asks for the same amount more. */
	public static final int TOP_TIER = 5;
	/** The skill level the top tier asks for, as a share of the skill cap. */
	private static final double TOP_SHARE = 0.6;
	/** How long the action bar stays quiet after it has told the player why, in ticks. */
	static final int QUIET_TICKS = 60;

	/** Skills a gathering set can belong to, read from what its pieces give. */
	private static final Map<Stat, Skill> GATHERING = new EnumMap<>(Stat.class);
	static {
		GATHERING.put(Stat.MINING_SPEED, Skill.MINING);
		GATHERING.put(Stat.MINING_FORTUNE, Skill.MINING);
		GATHERING.put(Stat.FARMING_FORTUNE, Skill.FARMING);
		GATHERING.put(Stat.FORAGING_FORTUNE, Skill.FORAGING);
		GATHERING.put(Stat.FISHING_SPEED, Skill.FISHING);
		GATHERING.put(Stat.SEA_CREATURE_CHANCE, Skill.FISHING);
	}
	private static final Stat[] FIGHTING = {Stat.DAMAGE, Stat.STRENGTH, Stat.CRIT_CHANCE, Stat.CRIT_DAMAGE, Stat.FEROCITY};

	/** How the id of a vanilla item's gear profile starts ({@link VanillaGear}). */
	private static final String VANILLA = "vanilla_";

	private static final Map<UUID, Long> TOLD = new HashMap<>();
	/** The last held back piece each player was told about in chat. */
	private static final Map<UUID, String> WARNED = new HashMap<>();
	/** Set by test runs, where players are handed kit and have to be able to use it. */
	private static final boolean UNDER_TEST = System.getProperty("fabric-api.gametest") != null
		|| System.getProperty("fabric.client.gametest") != null || System.getProperty("civilcraft.test") != null;

	private Gate() {
	}

	public static void init() {
		// What an item still asks for is written on it, so a level that clears some has to reach the pack.
		Skills.LEVEL_UP.register((player, skill, from, to) -> Equipment.retell(player));
		ServerPlayerEvents.LEAVE.register(player -> TOLD.remove(player.getUUID()));
		ServerPlayerEvents.LEAVE.register(player -> WARNED.remove(player.getUUID()));
		ServerLifecycleEvents.SERVER_STOPPED.register(server -> TOLD.clear());
	}

	/**
	 * The skill level a tier asks for. Tier 0 asks for none and the top tier for 60 percent of the cap, in even steps:
	 * 6, 12, 18, 24 and 30 with a cap of 50. A tier above the top asks what the top does.
	 */
	public static int skillLevelFor(int tier) {
		int top = (int) Math.round(SkillMath.MAX_LEVEL * TOP_SHARE);
		return top * Math.clamp(tier, 0, TOP_TIER) / TOP_TIER;
	}

	/** Combat and fishing gear of the low tiers asks for less: a fighter or an angler should get started with what they find. */
	private static final int[] EASY_LEVELS = {0, 2, 5, 10, 18};

	/** The skill level a tier asks for in this skill. Combat and fishing ease the lower tiers; the top tier asks the same everywhere. */
	public static int skillLevelFor(int tier, @Nullable Skill skill) {
		int clamped = Math.clamp(tier, 0, TOP_TIER);
		if ((skill == Skill.COMBAT || skill == Skill.FISHING) && clamped < EASY_LEVELS.length) {
			return EASY_LEVELS[clamped];
		}
		return skillLevelFor(tier);
	}

	/** The skill that gear of this kind is used with, or null for things that are not gear. */
	public static @Nullable Skill skillFor(ItemKind kind, StatMap stats) {
		return switch (kind) {
			case SWORD, DAGGER, SPEAR, AXE, MACE, BOW -> Skill.COMBAT;
			case STAFF -> Skill.ENCHANTING;
			case PICKAXE, SHOVEL -> Skill.MINING;
			case TOOL_AXE -> Skill.FORAGING;
			case HOE -> Skill.FARMING;
			case FISHING_ROD -> Skill.FISHING;
			case HELMET, CHESTPLATE, LEGGINGS, BOOTS -> armourSkill(stats);
			default -> null;
		};
	}

	/** Armour is for combat unless it gives a gathering stat and nothing for a fight. */
	static Skill armourSkill(StatMap stats) {
		for (Stat stat : FIGHTING) {
			if (stats.get(stat) != 0) {
				return Skill.COMBAT;
			}
		}
		for (Map.Entry<Stat, Skill> entry : GATHERING.entrySet()) {
			if (stats.get(entry.getKey()) != 0) {
				return entry.getValue();
			}
		}
		return Skill.COMBAT;
	}

	/** Whether the kind of item is worn, wielded or worked with, so a tier means something for it. */
	public static boolean isGear(ItemKind kind) {
		return kind != ItemKind.MATERIAL && kind != ItemKind.CONSUMABLE && kind != ItemKind.STATION
			&& kind != ItemKind.RELIC && kind != ItemKind.PET;
	}

	/** What a piece asks for: the node that lists it, which may be none, and the skill and level for its tier. */
	public record Need(@Nullable ResearchNode node, @Nullable Skill skill, int level) {
		public boolean any() {
			return node != null || skill != null && level > 0;
		}
	}

	public static Need needOf(CustomItem item) {
		ResearchNode node = ResearchTree.nodeListing(item.id());
		// A vanilla piece has a tier so it can be compared with the rest, but no skill level holds one back.
		Skill skill = isGear(item.kind()) && !item.id().startsWith(VANILLA) ? skillFor(item.kind(), item.stats()) : null;
		return new Need(node, skill, skill == null ? 0 : skillLevelFor(item.tier(), skill));
	}

	/**
	 * The words for what holds a player back, or null when nothing does. The research comes first, since no level
	 * helps without it.
	 */
	public static @Nullable String verdict(@Nullable String nodeName, boolean researched, @Nullable Skill skill, int have, int need) {
		if (nodeName != null && !researched) {
			return "Not cleared: research " + nodeName;
		}
		if (skill != null && have < need) {
			return "Not cleared: " + skill.displayName + " " + need;
		}
		return null;
	}

	/**
	 * Whether the rules apply to this player at all. An operator who plays in survival is held to them like anyone
	 * else: on a server run by the people who play on it, letting operators off meant nobody was ever held back.
	 * Creative mode and {@code /tester} lift them.
	 */
	public static boolean applies(ServerPlayer player) {
		return Config.get().itemGates && !UNDER_TEST && !player.isCreative() && !Tester.isActive(player);
	}

	/** Why this player may not use the stack, or null when they may. */
	public static @Nullable String why(ServerPlayer player, ItemStack stack) {
		if (stack.isEmpty() || !applies(player)) {
			return null;
		}
		CustomItem item = CustomItems.of(stack);
		if (item == null) {
			// Vanilla gear is free for everyone unless a research node lists its profile, as one does for iron armour.
			item = VanillaGear.of(stack);
		}
		if (item == null) {
			return null;
		}
		Need need = needOf(item);
		if (!need.any()) {
			return null;
		}
		boolean researched = need.node() == null || Research.unlocked(player, need.node().id());
		int have = need.skill() == null ? 0 : Skills.level(player, need.skill());
		return verdict(need.node() == null ? null : need.node().name(), researched, need.skill(), have, need.level());
	}

	public static boolean blocked(ServerPlayer player, ItemStack stack) {
		return why(player, stack) != null;
	}

	/** What the player wears and holds, with the pieces they may not use taken out, so stats, sets and abilities never see them. */
	public static Function<EquipmentSlot, ItemStack> usable(ServerPlayer player) {
		return slot -> {
			ItemStack stack = player.getItemBySlot(slot);
			return blocked(player, stack) ? ItemStack.EMPTY : stack;
		};
	}

	/** Tells the player why on the action bar, but at most once every few seconds. */
	public static void tell(ServerPlayer player, String why) {
		long now = Tasks.tick();
		Long last = TOLD.get(player.getUUID());
		if (last != null && now - last < QUIET_TICKS) {
			return;
		}
		TOLD.put(player.getUUID(), now);
		Txt.actionBar(player, "&c" + why);
	}

	/**
	 * A player hit something with what is in their hand. If the piece is held back they are told why: on the action bar
	 * every few seconds, and once in chat for each piece, because a weapon that hits like a bare hand with nothing said
	 * looks like a broken weapon.
	 */
	public static void struckWith(ServerPlayer player, ItemStack stack) {
		String why = why(player, stack);
		if (why == null) {
			return;
		}
		tell(player, why);
		String id = CustomItems.idOf(stack);
		if (id != null && !id.equals(WARNED.put(player.getUUID(), id))) {
			Txt.send(player, "&c" + why + ". &7Until then your &f" + stack.getHoverName().getString() + " &7hits like a bare hand.");
		}
	}

	/** Tells the player if they may not use this stack. Returns whether they may not. */
	public static boolean tellIfBlocked(ServerPlayer player, ItemStack stack) {
		String why = why(player, stack);
		if (why != null) {
			tell(player, why);
		}
		return why != null;
	}

	/**
	 * The tooltip lines for a piece of gear: its tier and what it asks for. The viewer, when there is one, sees what they
	 * have in green and what is missing in red.
	 */
	public static List<String> lines(CustomItem item, @Nullable ServerPlayer viewer) {
		List<String> lines = new ArrayList<>();
		if (!isGear(item.kind())) {
			return lines;
		}
		com.civilcraft.items.mastery.WeaponType weaponType = com.civilcraft.items.mastery.WeaponType.of(item);
		lines.add("&7Tier &f" + item.tier() + (weaponType == null ? "" : " &8| &7" + weaponType.displayName));
		Need need = needOf(item);
		boolean judged = viewer != null && applies(viewer);
		List<String> parts = new ArrayList<>();
		if (need.node() != null) {
			boolean done = judged && Research.unlocked(viewer, need.node().id());
			parts.add(colour(judged, done) + "Research " + need.node().name());
		}
		if (need.skill() != null && need.level() > 0) {
			boolean done = judged && Skills.level(viewer, need.skill()) >= need.level();
			parts.add(colour(judged, done) + need.skill().displayName + " " + need.level());
		}
		if (!parts.isEmpty()) {
			lines.add("&7Needs " + String.join(" &8| ", parts));
		}
		return lines;
	}

	private static String colour(boolean judged, boolean done) {
		return !judged ? "&f" : done ? "&a" : "&c";
	}
}
