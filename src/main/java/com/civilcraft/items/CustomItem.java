package com.civilcraft.items;

import com.civilcraft.stats.StatMap;
import java.util.ArrayList;
import java.util.List;
import java.util.regex.Pattern;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import org.jspecify.annotations.Nullable;

/**
 * The definition of a custom item, declared as one readable chain and finished with {@link #register()}:
 *
 * <pre>{@code
 * CustomItem.of("venomous_dagger", "Venomous Dagger", ItemKind.DAGGER, Rarity.EPIC)
 *     .look(Look.of(Items.IRON_SWORD).tint(0x4caf50).glint())
 *     .stats(Stat.DAMAGE, 150, Stat.STRENGTH, 40)
 *     .ability(...).lore("&7...").tier(3).source(Source.SLAYER).sell(12_000).register();
 * }</pre>
 */
public final class CustomItem {
	private static final Pattern ID = Pattern.compile("[a-z0-9_]+");

	private final String id;
	private final String name;
	private final ItemKind kind;
	private final Rarity rarity;
	private final StatMap stats = new StatMap();
	private final List<Ability> abilities = new ArrayList<>();
	private final List<String> lore = new ArrayList<>();
	private @Nullable Look look;
	private @Nullable String set;
	private int tier;
	private Source source = Source.CRAFTED;
	private long sellPrice;
	private int stackSize;
	private double attackSpeed;
	private boolean channelled;
	private @Nullable Item item;
	private @Nullable String upgradePrefix;
	private StatMap upgradeStats = new StatMap();
	private final List<Ability> upgradeAbilities = new ArrayList<>();
	private final List<String> upgradeLore = new ArrayList<>();

	private CustomItem(String id, String name, ItemKind kind, Rarity rarity) {
		this.id = id;
		this.name = name;
		this.kind = kind;
		this.rarity = rarity;
		this.stackSize = kind.defaultStackSize();
		this.attackSpeed = kind.attackSpeed();
	}

	public static CustomItem of(String id, String name, ItemKind kind, Rarity rarity) {
		if (!ID.matcher(id).matches()) {
			throw new IllegalArgumentException("Item id '" + id + "' must be lower case letters, digits and underscores");
		}
		if (name.isBlank()) {
			throw new IllegalArgumentException("Item " + id + " has no name");
		}
		return new CustomItem(id, name, kind, rarity);
	}

	public CustomItem look(Look look) {
		this.look = look;
		return this;
	}

	/** Stat and value pairs, for example {@code stats(Stat.DAMAGE, 150, Stat.CRIT_CHANCE, 15)}. */
	public CustomItem stats(Object... statValuePairs) {
		stats.addAll(StatMap.of(statValuePairs));
		return this;
	}

	public CustomItem ability(Ability ability) {
		abilities.add(ability);
		return this;
	}

	/** Makes this a piece of the {@link ArmorSet} with that id. */
	public CustomItem set(String setId) {
		this.set = setId;
		return this;
	}

	/** Flavour text, shown in grey italics below the abilities. Colour codes are allowed. */
	public CustomItem lore(String... lines) {
		lore.addAll(List.of(lines));
		return this;
	}

	/**
	 * Declares the upgraded form, reached in place at an altar: same id, reforge and enchants, plus a flag.
	 * The prefix goes in front of the name ("Ascended"), the rarity shows one step higher, and these stats replace the base ones.
	 */
	public CustomItem upgraded(String prefix, StatMap stats) {
		this.upgradePrefix = prefix;
		this.upgradeStats = stats.copy();
		return this;
	}

	/** Abilities of the upgraded form. When there are none, it keeps the base abilities. */
	public CustomItem upgradedAbility(Ability ability) {
		requireUpgrade();
		upgradeAbilities.add(ability);
		return this;
	}

	/** Flavour text of the upgraded form. When there is none, it keeps the base text. */
	public CustomItem upgradedLore(String... lines) {
		requireUpgrade();
		upgradeLore.addAll(List.of(lines));
		return this;
	}

	/** Gear tier 0 to 5, see the design frame. */
	public CustomItem tier(int tier) {
		if (tier < 0 || tier > 5) {
			throw new IllegalArgumentException(id + ": tier must be 0 to 5");
		}
		this.tier = tier;
		return this;
	}

	public CustomItem source(Source source) {
		this.source = source;
		return this;
	}

	/** What an NPC pays for one, in coins. 0 means it cannot be sold. */
	public CustomItem sell(long coins) {
		this.sellPrice = coins;
		return this;
	}

	public CustomItem stack(int size) {
		this.stackSize = size;
		return this;
	}

	/** Attacks per second when held; defaults to the kind's value. */
	public CustomItem attackSpeed(double speed) {
		this.attackSpeed = speed;
		return this;
	}

	/** Hold-to-use item: the client draws the bow pose while the button is held, and {@link Abilities#holding} reports it. */
	public CustomItem channelled() {
		this.channelled = true;
		return this;
	}

	public boolean isChannelled() {
		return channelled;
	}

	/** Creates and registers the real item. Call this once, while the mod initialises. */
	public CustomItem register() {
		check();
		CustomItems.register(this);
		return this;
	}

	/** Problems with the declaration; shared by registration and tests. */
	void check() {
		if (look == null) {
			throw new IllegalStateException(id + ": no look");
		}
		// A model drawn under the item's own id is picked up without the declaration naming it.
		if (look.model() == null && !(look.base() instanceof BlockItem) && Look.hasModel(id)) {
			look = look.model(id);
		}
		look.validate(id);
		if (kind.isArmor() != (look.armor() != null)) {
			throw new IllegalStateException(id + (kind.isArmor() ? ": armor needs Look.armor(...)" : ": only armor can have Look.armor(...)"));
		}
		if (stackSize < 1 || stackSize > 99) {
			throw new IllegalStateException(id + ": stack size must be 1 to 99");
		}
		if (stackSize > 1 && (kind.isWeapon() || kind.isTool() || kind.isArmor())) {
			throw new IllegalStateException(id + ": gear cannot stack");
		}
	}

	private void requireUpgrade() {
		if (upgradePrefix == null) {
			throw new IllegalStateException(id + ": declare .upgraded(...) first");
		}
	}

	void bind(Item item) {
		this.item = item;
	}

	public String id() {
		return id;
	}

	public String name() {
		return name;
	}

	public ItemKind kind() {
		return kind;
	}

	public Rarity rarity() {
		return rarity;
	}

	public Look look() {
		if (look == null) {
			throw new IllegalStateException(id + ": no look");
		}
		return look;
	}

	/** Whether this stack carries the upgraded flag of an item that has an upgraded form. */
	public boolean isUpgraded(ItemStack stack) {
		return upgradePrefix != null && ItemData.of(stack).upgraded();
	}

	public boolean hasUpgrade() {
		return upgradePrefix != null;
	}

	/** "Ascended", or null when the item has no upgraded form. */
	public @Nullable String upgradePrefix() {
		return upgradePrefix;
	}

	/** The display name of the row: with the prefix when {@code upgraded} and the item has an upgraded form. */
	public String name(boolean upgraded) {
		return upgraded && upgradePrefix != null ? upgradePrefix + " " + name : name;
	}

	public Rarity rarity(boolean upgraded) {
		return upgraded && upgradePrefix != null ? rarity.next() : rarity;
	}

	/** The stats of the base or upgraded row. Read-only. */
	public StatMap stats(boolean upgraded) {
		return upgraded && upgradePrefix != null ? upgradeStats : stats;
	}

	public List<Ability> abilities(boolean upgraded) {
		return upgraded && !upgradeAbilities.isEmpty() ? List.copyOf(upgradeAbilities) : abilities();
	}

	public List<String> lore(boolean upgraded) {
		return upgraded && !upgradeLore.isEmpty() ? List.copyOf(upgradeLore) : lore();
	}

	/** The item's own stats. Treat as read-only; {@link ItemStats#of} adds reforges and other modifiers. */
	public StatMap stats() {
		return stats;
	}

	public List<Ability> abilities() {
		return List.copyOf(abilities);
	}

	public @Nullable String set() {
		return set;
	}

	public List<String> lore() {
		return List.copyOf(lore);
	}

	public int tier() {
		return tier;
	}

	public Source source() {
		return source;
	}

	public long sellPrice() {
		return sellPrice;
	}

	public int stackSize() {
		return stackSize;
	}

	public double attackSpeed() {
		return attackSpeed;
	}

	public Item item() {
		if (item == null) {
			throw new IllegalStateException(id + " is not registered yet");
		}
		return item;
	}

	@Override
	public String toString() {
		return "CustomItem[" + id + "]";
	}
}
