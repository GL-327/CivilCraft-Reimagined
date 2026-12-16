package com.civilcraft.items;

import com.civilcraft.core.text.Txt;
import com.civilcraft.core.text.Wrap;
import com.civilcraft.items.gate.Gate;
import com.civilcraft.stats.Stat;
import com.civilcraft.stats.StatMap;
import com.civilcraft.stats.damage.CombatMath;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.function.Function;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.ItemAttributeModifiers;
import org.jspecify.annotations.Nullable;

/**
 * Builds the name and tooltip of a custom stack for one viewer. Nothing is stored on the stack: the lines are
 * made when the stack is sent, so a reforge or a changed set count can never leave stale text behind.
 */
public final class Tooltips {
	/** Adds lines to the tooltip of a custom item. Return nothing to stay out of the way; a blank line is placed between sections. */
	@FunctionalInterface
	public interface Section {
		void add(ItemStack stack, CustomItem item, @Nullable ServerPlayer viewer, List<Component> out);
	}

	private record Entry(int order, Section section) {
	}

	public static final int STATS = 100;
	public static final int ENCHANTS = 200;
	public static final int ABILITIES = 300;
	public static final int SET = 400;
	public static final int LORE = 500;
	public static final int FOOTER = 1000;
	public static final int TAG = 2000;

	/** A stack whose extra data holds a string under this key is named by it, for items whose name depends on what they are from. */
	public static final String TITLE_KEY = "title";

	private static final List<Entry> EXTRA = new ArrayList<>();

	private Tooltips() {
	}

	/** Drops the sections other features added; for tests. */
	static void reset() {
		EXTRA.clear();
	}

	/** Other features add their own lines: pick an order relative to the constants, for example {@code ENCHANTS + 1}. */
	public static void addSection(int order, Section section) {
		EXTRA.add(new Entry(order, section));
	}

	/** Reforge prefix, upgrade prefix, name and stars, in the rarity colour. Falls back to the plain item name for vanilla stacks. */
	public static Component name(ItemStack stack) {
		CustomItem item = CustomItems.of(stack);
		if (item == null) {
			return stack.getHoverName();
		}
		ItemData data = ItemData.of(stack);
		boolean upgraded = item.hasUpgrade() && data.upgraded();
		String reforge = data.reforge();
		String own = data.extra().getStringOr(TITLE_KEY, "");
		String text = (reforge == null ? "" : title(reforge) + " ") + (own.isEmpty() ? item.name(upgraded) : own);
		Component name = item.rarity(upgraded).paint(text, false);
		if (data.stars() > 0) {
			name = Txt.of("").copy().append(name).append(Txt.of(" &#e8b04a" + "✪".repeat(Math.min(5, data.stars()))));
		}
		return name;
	}

	/** Everything below the name, for a viewer who may be null (then no set pieces count as worn). */
	public static List<Component> lines(ItemStack stack, @Nullable ServerPlayer viewer) {
		return lines(stack, viewer, viewer == null ? slot -> ItemStack.EMPTY : Gate.usable(viewer));
	}

	static List<Component> lines(ItemStack stack, @Nullable ServerPlayer viewer, Function<EquipmentSlot, ItemStack> worn) {
		CustomItem item = CustomItems.of(stack);
		if (item == null) {
			return List.of();
		}
		boolean upgraded = item.isUpgraded(stack);
		List<Entry> sections = new ArrayList<>(EXTRA);
		sections.add(new Entry(STATS, (s, i, v, out) -> stats(s, i, out)));
		sections.add(new Entry(ENCHANTS, (s, i, v, out) -> enchants(s, out)));
		sections.add(new Entry(ABILITIES, (s, i, v, out) -> abilities(i, upgraded, out)));
		sections.add(new Entry(SET, (s, i, v, out) -> set(i, worn, out)));
		sections.add(new Entry(LORE, (s, i, v, out) -> {
			lore(i, upgraded, out);
			if (i.kind() == ItemKind.RELIC) {
				out.add(Txt.of("&dAccessory Bag (/bag): &7Right-click to open, Sneak+Right-click to equip."));
			}
		}));
		sections.add(new Entry(FOOTER, (s, i, v, out) -> {
			Gate.lines(i, v).forEach(line -> out.add(Txt.of(line)));
			out.add(i.rarity(upgraded).paint(i.rarity(upgraded).label() + " " + i.kind().footer(), true));
		}));
		sections.add(new Entry(TAG, (s, i, v, out) -> {
			String tag = ItemTags.line(i, upgraded);
			if (tag != null) {
				out.add(Txt.of(tag));
			}
		}));
		sections.sort(Comparator.comparingInt(Entry::order));

		List<Component> lines = new ArrayList<>();
		for (Entry entry : sections) {
			List<Component> part = new ArrayList<>();
			entry.section.add(stack, item, viewer, part);
			if (!part.isEmpty()) {
				if (!lines.isEmpty()) {
					lines.add(Txt.of(""));
				}
				lines.addAll(part);
			}
		}
		return lines;
	}

	/** The stat row and passives of a vanilla item's profile, added below its own tooltip. */
	static List<Component> profileLines(CustomItem profile) {
		List<Component> out = new ArrayList<>();
		out.add(Txt.of(""));
		for (Stat stat : Stat.values()) {
			double value = profile.stats().get(stat);
			if (value != 0) {
				String color = hex(stat.color());
				out.add(Txt.of(color + stat.symbol() + " &7" + stat.displayName() + ": " + color + signed(stat, value)));
			}
		}
		out.add(Txt.of(""));
		abilities(profile, false, out);
		return out;
	}

	/** Reforge prefix, vanilla item display name and stars painted in CivilCraft's rarity colour. */
	static Component vanillaName(ItemStack stack, CustomItem profile) {
		ItemData data = ItemData.of(stack);
		String reforge = data.reforge();
		String baseName = stack.getItem().getName(stack).getString();
		String text = (reforge == null ? "" : title(reforge) + " ") + baseName;
		Component name = profile.rarity().paint(text, false);
		if (data.stars() > 0) {
			name = Txt.of("").copy().append(name).append(Txt.of(" &#e8b04a" + "✪".repeat(Math.min(5, data.stars()))));
		}
		return name;
	}

	/** Full CivilCraft-styled tooltip lines for vanilla gear: base Damage/Defense + bonus stats, enchants, abilities and rarity footer. */
	static List<Component> vanillaLines(ItemStack stack, CustomItem profile) {
		List<Component> lines = new ArrayList<>();
		List<Component> statLines = new ArrayList<>();
		vanillaStats(stack, profile, statLines);
		appendSection(lines, statLines);

		List<Component> enchantLines = new ArrayList<>();
		enchants(stack, enchantLines);
		appendSection(lines, enchantLines);

		List<Component> abilityLines = new ArrayList<>();
		abilities(profile, false, abilityLines);
		appendSection(lines, abilityLines);

		List<Component> footer = List.of(profile.rarity().paint(profile.rarity().label() + " " + profile.kind().footer(), true));
		appendSection(lines, footer);
		return lines;
	}

	private static void appendSection(List<Component> target, List<Component> part) {
		if (part.isEmpty()) {
			return;
		}
		if (!target.isEmpty()) {
			target.add(Txt.of(""));
		}
		target.addAll(part);
	}

	private static void vanillaStats(ItemStack stack, CustomItem profile, List<Component> out) {
		StatMap base = new StatMap();
		base.addAll(profile.stats());
		ItemAttributeModifiers attrs = stack.getOrDefault(DataComponents.ATTRIBUTE_MODIFIERS, ItemAttributeModifiers.EMPTY);
		EquipmentSlot slot = profile.kind().slot();
		if (slot == EquipmentSlot.MAINHAND) {
			double attackAttr = attrs.compute(Attributes.ATTACK_DAMAGE, 1.0, slot);
			double dmg = CombatMath.vanillaWeaponDamage(attackAttr);
			if (dmg > 0) {
				base.add(Stat.DAMAGE, dmg);
			}
		} else {
			double armor = attrs.compute(Attributes.ARMOR, 0.0, slot);
			double toughness = attrs.compute(Attributes.ARMOR_TOUGHNESS, 0.0, slot);
			double def = CombatMath.armorDefense(armor, toughness);
			if (def > 0) {
				base.add(Stat.DEFENSE, def);
			}
		}
		StatMap total = new StatMap();
		total.addAll(base);
		// Include any reforge or enchant bonuses cleanly on top of the base stats.
		StatMap withMods = ItemStats.of(stack, profile);
		for (Stat stat : Stat.values()) {
			double delta = withMods.get(stat) - profile.stats().get(stat);
			if (delta != 0) {
				total.add(stat, delta);
			}
		}
		for (Stat stat : Stat.values()) {
			double value = total.get(stat);
			double bonus = value - base.get(stat);
			if (value == 0 && bonus == 0) {
				continue;
			}
			String color = hex(stat.color());
			String line = color + stat.symbol() + " &7" + stat.displayName() + ": " + color + signed(stat, value);
			if (bonus != 0) {
				line += " &#8c9eda(" + signed(stat, bonus) + ")";
			}
			out.add(Txt.of(line));
		}
		int kills = ItemData.of(stack).kills();
		if (kills > 0) {
			out.add(Txt.of("&7Kills: &f" + Txt.num(kills)));
		}
	}

	private static void stats(ItemStack stack, CustomItem item, List<Component> out) {
		StatMap total = ItemStats.of(stack, item);
		StatMap base = item.stats(item.isUpgraded(stack));
		for (Stat stat : Stat.values()) {
			double value = total.get(stat);
			double bonus = value - base.get(stat);
			if (value == 0 && bonus == 0) {
				continue;
			}
			String color = hex(stat.color());
			String line = color + stat.symbol() + " &7" + stat.displayName() + ": " + color + signed(stat, value);
			if (bonus != 0) {
				line += " &#8c9eda(" + signed(stat, bonus) + ")";
			}
			out.add(Txt.of(line));
		}
		int kills = ItemData.of(stack).kills();
		if (kills > 0) {
			out.add(Txt.of("&7Kills: &f" + Txt.num(kills)));
		}
	}

	/** Every enchant on the stack, custom and vanilla component ones alike, with its level in roman numerals. */
	private static void enchants(ItemStack stack, List<Component> out) {
		Map<String, Integer> levels = com.civilcraft.items.enchant.StackEnchants.of(stack);
		if (levels.isEmpty()) {
			return;
		}
		List<String> names = new ArrayList<>();
		levels.forEach((id, level) -> names.add(com.civilcraft.items.enchant.Enchants.label(id, level)));
		wrap("&#8c9eda" + String.join(", ", names), out);
	}

	private static void abilities(CustomItem item, boolean upgraded, List<Component> out) {
		boolean first = true;
		for (Ability ability : item.abilities(upgraded)) {
			if (!first) {
				out.add(Txt.of(""));
			}
			first = false;
			out.add(Txt.of("&#d9a441Ability: " + ability.name() + "  &#e6d36a&l" + ability.trigger().label()));
			wrap("&7" + ability.description(), out);
			if (ability.mana() > 0) {
				out.add(Txt.of("&8Mana Cost: &#5cc8d0" + Txt.num(ability.mana())));
			}
			if (ability.cooldownSeconds() > 0) {
				out.add(Txt.of("&8Cooldown: &#8fb59a" + Txt.num(ability.cooldownSeconds()) + "s"));
			}
		}
	}

	private static void set(CustomItem item, Function<EquipmentSlot, ItemStack> worn, List<Component> out) {
		ArmorSet set = item.set() == null ? null : Sets.find(item.set());
		if (set == null) {
			return;
		}
		Sets.Worn state = Sets.state(worn, set);
		out.add(Txt.of("&#d9a441Set Bonus: " + set.name() + " &7(" + state.count() + "/" + set.pieces().size() + ")"));
		for (ArmorSet.Bonus bonus : set.bonuses()) {
			boolean met = state.count() >= bonus.pieces();
			boolean variant = met && state.allUpgraded();
			wrap((met ? "&#8fb59a(" : "&8(") + bonus.pieces() + ") " + (met ? "&7" : "&8") + bonus.description(variant), out);
			StatMap stats = bonus.stats(variant);
			if (!stats.isEmpty()) {
				List<String> parts = new ArrayList<>();
				stats.forEach((stat, value) -> parts.add((met ? hex(stat.color()) : "&8") + signed(stat, value) + " " + stat.symbol() + " " + stat.displayName()));
				wrap("&8   " + String.join(met ? "&7, " : "&8, ", parts), out);
			}
		}
	}

	private static void lore(CustomItem item, boolean upgraded, List<Component> out) {
		for (String line : item.lore(upgraded)) {
			wrap("&7&o" + line, out);
		}
	}

	private static void wrap(String text, List<Component> out) {
		for (String line : Wrap.lines(text)) {
			out.add(Txt.of(line));
		}
	}

	private static String signed(Stat stat, double value) {
		return (value > 0 ? "+" : "") + stat.format(value);
	}

	private static String hex(int rgb) {
		return String.format("&#%06x", rgb);
	}

	/** "very_sharp" becomes "Very Sharp". */
	static String title(String id) {
		StringBuilder out = new StringBuilder();
		for (String word : id.split("_")) {
			if (!word.isEmpty()) {
				out.append(out.isEmpty() ? "" : " ").append(Character.toUpperCase(word.charAt(0))).append(word.substring(1).toLowerCase(Locale.ROOT));
			}
		}
		return out.toString();
	}
}
