package com.civilcraft.profile;

import com.civilcraft.bestiary.Bestiary;
import com.civilcraft.bestiary.BestiaryFamily;
import com.civilcraft.collections.Collecting;
import com.civilcraft.collections.Collection;
import com.civilcraft.collections.CollectionTable;
import com.civilcraft.core.gui.Icon;
import com.civilcraft.core.gui.Menu;
import com.civilcraft.core.text.Txt;
import com.civilcraft.items.pet.Pet;
import com.civilcraft.items.pet.PetTable;
import com.civilcraft.items.pet.Pets;
import com.civilcraft.level.LevelMath;
import com.civilcraft.level.PlayerLevels;
import com.civilcraft.orders.OrderBook;
import com.civilcraft.orders.Orders;
import com.civilcraft.skills.Skill;
import com.civilcraft.skills.Skills;
import com.civilcraft.slayer.Levels;
import com.civilcraft.slayer.SlayerFamily;
import com.civilcraft.slayer.Slayers;
import com.civilcraft.stats.PlayerStats;
import com.civilcraft.stats.Stat;
import com.civilcraft.stats.StatMap;
import com.civilcraft.world.copies.Copy;
import com.civilcraft.world.copies.CopyLog;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.List;
import net.minecraft.core.component.DataComponents;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.ResolvableProfile;

/**
 * One player's file, read by another. Worn and held items are shown as copies of the real ones with their own
 * tooltips. Nothing has a click action and the viewer's own inventory is locked while it is open, so nothing can be
 * taken out or put in.
 */
final class ProfileMenu extends Menu {
	private static final int[] GEAR = {10, 19, 28, 37};
	private static final EquipmentSlot[] WORN = {EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET};
	private static final String[] WORN_NAMES = {"helmet", "chestpiece", "leggings", "boots"};
	private static final List<Stat> MAIN_STATS = List.of(Stat.HEALTH, Stat.DEFENSE, Stat.DAMAGE, Stat.STRENGTH, Stat.CRIT_CHANCE,
		Stat.CRIT_DAMAGE, Stat.INTELLIGENCE, Stat.SPEED, Stat.FEROCITY, Stat.MAGIC_FIND);
	private static final List<Stat> GATHER_STATS = List.of(Stat.MINING_FORTUNE, Stat.FARMING_FORTUNE, Stat.FORAGING_FORTUNE, Stat.SEA_CREATURE_CHANCE);
	private static final int TOP = 3;
	private static final int PETS_LISTED = 8;

	private final ServerPlayer target;
	private final String name;

	private ProfileMenu(ServerPlayer viewer, ServerPlayer target) {
		super(viewer, "&8" + (viewer == target ? "Your file" : "File of " + target.getPlainTextName()), 6);
		this.target = target;
		this.name = target.getPlainTextName();
		setLockPlayerInventory(true);
	}

	static void open(ServerPlayer viewer, ServerPlayer target) {
		new ProfileMenu(viewer, target).open();
	}

	/** The player's own head, for lists of people. */
	static ItemStack head(ServerPlayer player) {
		ItemStack head = new ItemStack(Items.PLAYER_HEAD);
		head.set(DataComponents.PROFILE, ResolvableProfile.createResolved(player.getGameProfile()));
		return head;
	}

	@Override
	protected void draw() {
		autoRefresh(40);
		set(4, summary());
		for (int i = 0; i < GEAR.length; i++) {
			set(GEAR[i], worn(target.getItemBySlot(WORN[i]), WORN_NAMES[i]));
		}
		set(12, held(target.getMainHandItem(), "main hand"));
		set(21, held(target.getOffhandItem(), "off hand"));
		set(30, petOut());
		set(39, petsKept());
		set(14, stats());
		set(16, fileLevel());
		set(23, skills());
		set(25, bounties());
		set(32, collections());
		set(34, bestiary());
		set(41, depth());
		set(43, orders());
	}

	@Override
	public void onTick() {
		if (target.hasDisconnected()) {
			close();
			Txt.send(player, "&7" + name + " has left the site.");
			return;
		}
		super.onTick();
	}

	private Icon summary() {
		return Icon.of(head(target)).name("&f" + name).lore(
			"&7File level " + ProfileView.COLOUR + PlayerLevels.level(target),
			"&7Deepest copy walked: &f" + deepestText(),
			"",
			"&8Read only. Nothing here can be taken.");
	}

	/** A display copy of what is worn: the real item and its tooltip, never the stack itself. */
	private static Icon worn(ItemStack stack, String slot) {
		return stack.isEmpty() ? Icon.of(Items.ARMOR_STAND).name("&8No " + slot) : Icon.of(stack);
	}

	private static Icon held(ItemStack stack, String hand) {
		return stack.isEmpty() ? Icon.of(Items.ITEM_FRAME).name("&8Nothing in the " + hand) : Icon.of(stack);
	}

	private Icon petOut() {
		Pets.Active active = Pets.active(target);
		if (active == null) {
			return Icon.of(Items.LEAD).name("&8No pet out");
		}
		return Icon.of(Pets.stack(active.pet().id(), active.entry().xp));
	}

	private Icon petsKept() {
		List<Pets.Entry> kept = Pets.data(target).pets;
		List<String> lore = new ArrayList<>();
		if (kept.isEmpty()) {
			lore.add("&7No pets yet.");
		}
		List<Pets.Entry> sorted = kept.stream().sorted(Comparator.comparingInt(Pets.Entry::level).reversed()).toList();
		for (int i = 0; i < sorted.size() && i < PETS_LISTED; i++) {
			Pets.Entry entry = sorted.get(i);
			Pet pet = PetTable.find(entry.id);
			if (pet != null) {
				lore.add(String.format("&#%06x", pet.rarity().color()) + pet.name() + " &7level &f" + entry.level());
			}
		}
		if (sorted.size() > PETS_LISTED) {
			lore.add("&8and " + (sorted.size() - PETS_LISTED) + " more");
		}
		return Icon.of(Items.LEAD).name("&dPets kept: &f" + kept.size()).lore(lore);
	}

	private Icon stats() {
		StatMap total = PlayerStats.of(target);
		List<String> lore = new ArrayList<>();
		for (Stat stat : MAIN_STATS) {
			lore.add(statLine(stat, total));
		}
		lore.add("");
		for (Stat stat : GATHER_STATS) {
			lore.add(statLine(stat, total));
		}
		return Icon.of(Items.PAPER).name("&6Stats").lore(lore);
	}

	private static String statLine(Stat stat, StatMap total) {
		return stat.code() + stat.symbol() + " " + stat.displayName() + " &f" + stat.format(Math.round(total.get(stat) * 10) / 10.0);
	}

	private Icon fileLevel() {
		LevelMath.Breakdown points = PlayerLevels.breakdown(target);
		return Icon.of(Items.WRITTEN_BOOK).name(ProfileView.COLOUR + "File level " + PlayerLevels.level(target)).lore(
			"&7Skills: &f" + Txt.num(points.skills()) + " points",
			"&7Collections: &f" + Txt.num(points.collections()) + " points",
			"&7Bestiary: &f" + Txt.num(points.bestiary()) + " points",
			"&7Bounties: &f" + Txt.num(points.slayer()) + " points",
			"",
			"&7To the next level: &f" + Txt.num(points.toNext()) + " points");
	}

	private Icon skills() {
		List<String> lore = new ArrayList<>();
		int sum = 0;
		for (Skill skill : Skill.values()) {
			int level = Skills.level(target, skill);
			sum += level;
			lore.add(String.format("&#%06x", skill.color) + skill.displayName + " &f" + level);
		}
		lore.add("");
		lore.add("&7Average: &f" + Txt.num(Math.round(sum * 10.0 / Skill.values().length) / 10.0));
		return Icon.of(Items.EXPERIENCE_BOTTLE).name("&aSkills").lore(lore);
	}

	private Icon bounties() {
		List<String> lore = new ArrayList<>();
		for (SlayerFamily family : Slayers.families()) {
			int level = Slayers.level(target.getUUID(), family.mobs());
			lore.add(String.format("&#%06x", family.colour()) + family.name() + " &f" + level + "&7/" + Levels.MAX);
		}
		if (lore.isEmpty()) {
			lore.add("&7No bounty work yet.");
		}
		return Icon.of(Items.WRITABLE_BOOK).name("&6Bounty levels").lore(lore);
	}

	private Icon collections() {
		List<Collection> all = CollectionTable.all();
		int tiers = 0;
		int started = 0;
		int maxed = 0;
		for (Collection collection : all) {
			int tier = Collecting.tier(target, collection.key());
			tiers += tier;
			started += tier > 0 ? 1 : 0;
			maxed += tier >= Collection.MAX_TIER ? 1 : 0;
		}
		List<String> lore = new ArrayList<>();
		lore.add("&7Tiers: &f" + tiers + "&7/" + all.size() * Collection.MAX_TIER);
		lore.add("&7Started: &f" + started + "&7/" + all.size());
		lore.add("&7Maxed: &f" + maxed);
		List<Collection> best = all.stream().filter(c -> Collecting.tier(target, c.key()) > 0)
			.sorted(Comparator.comparingLong((Collection c) -> Collecting.count(target, c.key())).reversed()).limit(TOP).toList();
		if (!best.isEmpty()) {
			lore.add("");
			lore.add("&7Biggest:");
			for (Collection collection : best) {
				lore.add("&8 - &f" + collection.name() + " " + Txt.roman(Collecting.tier(target, collection.key()))
					+ " &8(" + Txt.compact(Collecting.count(target, collection.key())) + ")");
			}
		}
		return Icon.of(Items.BOOKSHELF).name("&6Collections").lore(lore);
	}

	private Icon bestiary() {
		int tiers = 0;
		long kills = 0;
		for (BestiaryFamily family : BestiaryFamily.values()) {
			tiers += Bestiary.tier(target, family);
			kills += Bestiary.kills(target, family);
		}
		List<String> lore = new ArrayList<>();
		lore.add("&7Tiers: &f" + tiers + "&7/" + BestiaryFamily.values().length * Bestiary.MAX_TIER);
		lore.add("&7Kills: &f" + Txt.num(kills));
		List<BestiaryFamily> best = Arrays.stream(BestiaryFamily.values()).filter(f -> Bestiary.kills(target, f) > 0)
			.sorted(Comparator.comparingLong((BestiaryFamily f) -> Bestiary.kills(target, f)).reversed()).limit(TOP).toList();
		if (!best.isEmpty()) {
			lore.add("");
			lore.add("&7Most cleared:");
			for (BestiaryFamily family : best) {
				lore.add("&8 - &f" + family.displayName + " &8(" + Txt.compact(Bestiary.kills(target, family)) + ")");
			}
		}
		return Icon.of(Items.ZOMBIE_HEAD).name("&6Bestiary").lore(lore);
	}

	private Icon depth() {
		Copy deepest = CopyLog.deepest(target);
		List<String> lore = new ArrayList<>();
		if (deepest == null) {
			lore.add("&7Has not been through the tunnel yet.");
		} else {
			lore.add(deepest.uncounted() ? "&7The system has no reading there." : "&7Fidelity there: &f" + deepest.fidelity + "%");
			lore.add("&7Structures found: &f" + CopyLog.foundCount(target));
		}
		return Icon.of(Items.RECOVERY_COMPASS).name("&3Deepest copy: &f" + deepestText()).lore(lore);
	}

	private Icon orders() {
		OrderBook book = Orders.book(target);
		int streak = book.streak(Orders.today());
		return Icon.of(Items.MAP).name("&#e0a458Work orders").lore(
			"&7Done today: &f" + book.doneCount() + "&7/&f" + book.orders.size(),
			"&7Days in a row: &f" + streak,
			"&7Best run: &f" + book.bestStreak,
			"&7Finished in all: &f" + Txt.num(book.finished));
	}

	private String deepestText() {
		Copy deepest = CopyLog.deepest(target);
		return deepest == null ? "none" : "copy " + deepest.number;
	}
}
