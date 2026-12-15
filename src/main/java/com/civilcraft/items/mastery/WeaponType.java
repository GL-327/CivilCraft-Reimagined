package com.civilcraft.items.mastery;

import com.civilcraft.items.CustomItem;
import com.civilcraft.items.CustomItems;
import com.civilcraft.items.ItemKind;
import com.civilcraft.items.VanillaGear;
import com.civilcraft.stats.Stat;
import java.util.Locale;
import java.util.Map;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import org.jspecify.annotations.Nullable;

/**
 * The class of weapon an item belongs to. Each class has its own handling record in the chip the MFLUX AI runs in a
 * player, so a mastery earned with a dagger does nothing for a hammer. The type comes from {@link #of(ItemKind, double,
 * String, String)}, a rule on the item's kind, attack speed and name, with {@link #OVERRIDES} for the items it gets wrong.
 */
public enum WeaponType {
	DAGGER("Dagger", Items.IRON_SWORD, Stat.CRIT_CHANCE, 1),
	SHORTSWORD("Shortsword", Items.GOLDEN_SWORD, Stat.FEROCITY, 2),
	LONGSWORD("Longsword", Items.DIAMOND_SWORD, Stat.CRIT_DAMAGE, 3),
	GREATSWORD("Greatsword", Items.NETHERITE_SWORD, Stat.STRENGTH, 3),
	AXE("Axe", Items.IRON_AXE, Stat.STRENGTH, 2),
	HAMMER("Hammer", Items.MACE, Stat.STRENGTH, 2),
	SPEAR("Spear", Items.IRON_SPEAR, Stat.CRIT_CHANCE, 1),
	STAFF("Staff", Items.BLAZE_ROD, Stat.INTELLIGENCE, 10),
	SHORTBOW("Shortbow", Items.BOW, Stat.CRIT_CHANCE, 1),
	LONGBOW("Longbow", Items.SPECTRAL_ARROW, Stat.CRIT_DAMAGE, 3),
	CROSSBOW("Crossbow", Items.CROSSBOW, Stat.STRENGTH, 3),
	THROWN("Thrown", Items.TRIDENT, Stat.SPEED, 1);

	public final String displayName;
	public final Item icon;
	/** The stat the type adds a little of at each milestone level, and how much per milestone. */
	public final Stat milestoneStat;
	public final double milestoneAmount;

	WeaponType(String displayName, Item icon, Stat milestoneStat, double milestoneAmount) {
		this.displayName = displayName;
		this.icon = icon;
		this.milestoneStat = milestoneStat;
		this.milestoneAmount = milestoneAmount;
	}

	public String id() {
		return name().toLowerCase(Locale.ROOT);
	}

	public boolean ranged() {
		return this == SHORTBOW || this == LONGBOW || this == CROSSBOW || this == THROWN;
	}

	/** Items the rule below puts in the wrong class, by item id. */
	static final Map<String, WeaponType> OVERRIDES = Map.ofEntries(
		Map.entry("rift_katana", LONGSWORD),
		Map.entry("sovereign_edge", LONGSWORD),
		Map.entry("hourglass_sabre", SHORTSWORD),
		Map.entry("riftstep_blade", SHORTSWORD),
		Map.entry("feral_blade", SHORTSWORD),
		Map.entry("deepsworn_glaive", GREATSWORD),
		Map.entry("kiln_cleaver", AXE),
		Map.entry("chorus_thorn", DAGGER),
		Map.entry("hollow_lantern", STAFF),
		Map.entry("anchor_pike", SPEAR),
		Map.entry("anchor_maul", HAMMER),
		Map.entry("seal_breaker", GREATSWORD),
		Map.entry("cinder_halberd", SPEAR),
		Map.entry("warlord_halberd", SPEAR),
		Map.entry("warp_javelin", THROWN),
		Map.entry("vanilla_trident", THROWN),
		Map.entry("vanilla_mace", HAMMER),
		Map.entry("vanilla_crossbow", CROSSBOW),
		Map.entry("vanilla_bow", SHORTBOW));

	/** Whether the item is something mastery covers: a weapon kind, or a vanilla axe, which fights as well as it chops. */
	public static boolean isWeapon(ItemKind kind, String id) {
		return kind.isWeapon() || kind == ItemKind.TOOL_AXE && id.startsWith("vanilla_");
	}

	/** The type for a weapon, or null when the kind is not a weapon. */
	public static @Nullable WeaponType of(ItemKind kind, double attackSpeed, String id, String name) {
		if (!isWeapon(kind, id)) {
			return null;
		}
		WeaponType forced = OVERRIDES.get(id);
		if (forced != null) {
			return forced;
		}
		String n = name.toLowerCase(Locale.ROOT);
		return switch (kind) {
			case STAFF -> STAFF;
			case DAGGER -> DAGGER;
			case SPEAR -> SPEAR;
			case MACE -> HAMMER;
			case BOW -> n.contains("crossbow") || n.contains("arbalest") ? CROSSBOW : n.contains("longbow") ? LONGBOW : SHORTBOW;
			case TOOL_AXE -> AXE;
			case AXE -> n.contains("maul") || n.contains("hammer") || n.contains("gavel") || n.contains("smash") ? HAMMER
				: n.contains("halberd") ? SPEAR : AXE;
			default -> swordType(attackSpeed, n);
		};
	}

	private static WeaponType swordType(double attackSpeed, String n) {
		if (n.contains("spear") || n.contains("lance") || n.contains("pike")) {
			return SPEAR;
		}
		if (n.contains("trident")) {
			return THROWN;
		}
		if (n.contains("mace") || n.contains("maul") || n.contains("hammer")) {
			return HAMMER;
		}
		if (n.contains("cleaver") || n.contains("axe")) {
			return AXE;
		}
		if (n.contains("greatsword") || n.contains("claymore")) {
			return GREATSWORD;
		}
		if (n.contains("dagger") || n.contains("knife") || n.contains("dirk")) {
			return DAGGER;
		}
		if (attackSpeed < 1.3) {
			return GREATSWORD;
		}
		return attackSpeed > 1.9 ? SHORTSWORD : LONGSWORD;
	}

	public static @Nullable WeaponType of(CustomItem item) {
		return of(item.kind(), item.attackSpeed(), item.id(), item.name());
	}

	/** The type of whatever the stack is, custom or vanilla, or null for anything that is not a weapon. */
	public static @Nullable WeaponType of(ItemStack stack) {
		if (stack.isEmpty()) {
			return null;
		}
		CustomItem item = CustomItems.of(stack);
		if (item == null) {
			item = VanillaGear.of(stack);
		}
		return item == null ? null : of(item);
	}
}
