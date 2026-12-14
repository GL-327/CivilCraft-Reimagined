package com.civilcraft.items;

import com.civilcraft.core.gui.Icon;
import com.civilcraft.core.gui.PagedMenu;
import com.civilcraft.items.gate.Gate;
import eu.pb4.sgui.api.ClickType;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.server.level.ServerPlayer;

/**
 * Every set there is, one icon each. A set here is a line of gear ({@link Families}): the armour, and the weapon and tools
 * that go with it. Clicking one shows the whole of it laid out, with what it is made of.
 */
final class SetIndex extends PagedMenu<Families.Family> {
	private final List<Families.Family> sets = new ArrayList<>();

	private SetIndex(ServerPlayer player, boolean recipesOnly) {
		super(player, recipesOnly ? "&8Recipes: Sets" : "&8Items: Sets");
		List<CustomItem> gear = new ArrayList<>();
		for (CustomItem item : CustomItems.all()) {
			boolean made = !Recipes.byResult(item.id()).isEmpty() || !Recipes.byBase(item.id()).isEmpty();
			if (Gate.isGear(item.kind()) && (!recipesOnly || made)) {
				gear.add(item);
			}
		}
		for (Families.Family family : Families.of(gear)) {
			if (!family.loose()) {
				sets.add(family);
			}
		}
	}

	static void open(ServerPlayer player, boolean recipesOnly) {
		new SetIndex(player, recipesOnly).open();
	}

	@Override
	protected List<Families.Family> entries() {
		return sets;
	}

	@Override
	protected Icon icon(Families.Family set) {
		int armour = set.armour().size();
		int gear = set.gear().size();
		List<String> lore = new ArrayList<>();
		if (armour > 0) {
			lore.add("&f" + armour + " &7armour " + (armour == 1 ? "piece" : "pieces"));
		}
		if (gear > 0) {
			lore.add("&f" + gear + " &7" + (gear == 1 ? "weapon or tool" : "weapons and tools"));
		}
		lore.add("");
		lore.add("&eClick to see the whole set");
		return Icon.plain(CustomItems.stack(set.face().id(), 1)).name("&6" + set.name()).lore(lore);
	}

	@Override
	protected void clicked(Families.Family set, ClickType click) {
		FamilyMenu.openFamily(player, set);
	}

	@Override
	protected boolean searchable() {
		return true;
	}

	@Override
	protected String searchText(Families.Family set) {
		return set.name();
	}
}
