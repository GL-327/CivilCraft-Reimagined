package com.civilcraft.items.compare;

import com.civilcraft.items.Ability;
import com.civilcraft.items.CustomItem;
import com.civilcraft.items.CustomItems;
import com.civilcraft.items.ItemKind;
import com.civilcraft.items.ItemStats;
import com.civilcraft.items.Trigger;
import com.civilcraft.items.VanillaGear;
import com.civilcraft.stats.StatMap;
import java.util.List;
import net.minecraft.world.item.ItemStack;
import org.jspecify.annotations.Nullable;

/** What the compare and upgrade screens read off one stack: its name, kind, stats and abilities. */
record Gear(ItemStack stack, String name, @Nullable ItemKind kind, StatMap stats, List<Ability> abilities, @Nullable CustomItem custom, @Nullable String id) {
	/** A single-item copy of the stack read as gear, or null for an empty one. Custom items count with their reforges and upgrades. */
	static @Nullable Gear of(ItemStack stack) {
		if (stack.isEmpty()) {
			return null;
		}
		ItemStack one = stack.copyWithCount(1);
		CustomItem custom = CustomItems.of(one);
		if (custom != null) {
			boolean upgraded = custom.isUpgraded(one);
			return new Gear(one, custom.name(upgraded), custom.kind(), ItemStats.of(one), custom.abilities(upgraded), custom, custom.id());
		}
		CustomItem profile = VanillaGear.of(one);
		String name = one.getHoverName().getString();
		if (profile != null) {
			return new Gear(one, name, profile.kind(), profile.stats(false).copy(), profile.abilities(), null, profile.id());
		}
		return new Gear(one, name, null, new StatMap(), List.of(), null, null);
	}

	List<AbilityNotes.Facts> facts() {
		return abilities.stream().map(Gear::factsOf).toList();
	}

	static AbilityNotes.Facts factsOf(Ability ability) {
		return AbilityNotes.facts(ability.name(), ability.trigger() == Trigger.PASSIVE, ability.mana(), ability.cooldownSeconds(), ability.description());
	}
}
