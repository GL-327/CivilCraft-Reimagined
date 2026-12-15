package com.civilcraft.items;

import java.util.Comparator;
import java.util.Iterator;
import java.util.List;
import java.util.stream.Stream;
import net.minecraft.SharedConstants;
import net.minecraft.core.component.DataComponentInitializers;
import com.civilcraft.core.Ids;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.data.registries.VanillaRegistries;
import net.minecraft.server.Bootstrap;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

/** Shared test setup: the Minecraft bootstrap and a clean item catalogue whose items are vanilla smithing templates and pottery sherds, which stack to 64. */
public final class TestItems {
	private static Iterator<Item> standIns;

	private TestItems() {
	}

	private static boolean booted;

	/** The Minecraft bootstrap, plus the step the game does when it loads data: giving every item its default components. */
	public static synchronized void bootstrap() {
		if (booted) {
			return;
		}
		SharedConstants.tryDetectVersion();
		Bootstrap.bootStrap();
		BuiltInRegistries.DATA_COMPONENT_INITIALIZERS.build(VanillaRegistries.createWorldLookup()).forEach(DataComponentInitializers.PendingComponents::apply);
		booted = true;
	}

	private static final List<Item> SPARE = new java.util.ArrayList<>();

	/** Empties every registry of this package. Items declared afterwards get a fresh one of those as their real item. */
	public static void reset() {
		CustomItems.reset();
		Sets.reset();
		Recipes.reset();
		ItemStats.reset();
		Gates.reset();
		Tooltips.reset();
		List<Item> flat = BuiltInRegistries.ITEM.stream()
			// Stand-ins must stack to 64 like materials do, and there must be more of them than custom items.
			// Inert ones come first, so the items tests actually look at never double as a recipe ingredient.
			.filter(item -> item.getDefaultMaxStackSize() == 64 && !(item instanceof BlockItem) && item != Items.STICK)
			.sorted(Comparator.comparing((Item item) -> !BuiltInRegistries.ITEM.getKey(item).getPath()
				.matches(".*_(smithing_template|pottery_sherd|spawn_egg|dye)")))
			.toList();
		// When the flat items run out, blocks stand in, newest first: the old ones are what recipes are made of.
		List<Item> blocks = BuiltInRegistries.ITEM.stream()
			.filter(item -> item.getDefaultMaxStackSize() == 64 && item instanceof BlockItem)
			.toList().reversed();
		// There are more custom items than vanilla ones that stack to 64, so the last to register get whatever is left.
		List<Item> rest = BuiltInRegistries.ITEM.stream()
			.filter(item -> item.getDefaultMaxStackSize() != 64 && item != Items.AIR)
			.toList();
		// The spares are in the registry too once they are made, and one must not be lent out twice.
		standIns = Stream.concat(Stream.concat(flat.stream(), blocks.stream()), rest.stream()).filter(item -> !SPARE.contains(item)).iterator();
		int[] made = {0};
		CustomItems.factory = def -> standIns.hasNext() ? standIns.next() : spare(made[0]++);
	}

	/** Plain items made for tests once there are more custom items than the game has items to lend. Each is made once and kept. */
	private static Item spare(int index) {
		while (SPARE.size() <= index) {
			Identifier id = Ids.of("test_stand_in_" + SPARE.size());
			Item item = Registry.register(BuiltInRegistries.ITEM, id, new Item(new Item.Properties().setId(ResourceKey.create(Registries.ITEM, id))));
			// Made after the game bound everything else its components, so it borrows those of something plain.
			item.builtInRegistryHolder().bindComponents(Items.FLINT.components());
			SPARE.add(item);
		}
		return SPARE.get(index);
	}

	public static ItemStack stack(String id) {
		return CustomItems.stack(id, 1);
	}
}
