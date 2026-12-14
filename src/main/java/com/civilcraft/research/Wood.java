package com.civilcraft.research;

import com.civilcraft.items.CustomItems;
import net.minecraft.tags.ItemTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import org.jspecify.annotations.Nullable;

/**
 * Needs that ask for one kind of wood product take every species of it. A need for oak logs is met by any log, a
 * need for planks by any planks, and so on. A log, a wood block, a stripped log, a stripped wood block and planks
 * are five different kinds: a need for one is never met by another.
 *
 * <p>The kind comes from the id the tree asks for. Membership is the vanilla item tag (so a pack's own species
 * counts too) together with the same kind of name, because the tags lump logs, wood and stripped blocks together.
 * Anything else, custom items included, still has to be the exact item.
 */
public final class Wood {
	private Wood() {
	}

	/** One kind of wood product, such as "any stripped log". */
	public record Family(String label, String suffix, boolean stripped) {
		/** Whether an item id is a member by name: a vanilla item ending in this suffix and stripped or not as this kind is. */
		public boolean accepts(String itemId) {
			String id = CustomItems.canonical(itemId);
			if (!id.startsWith("minecraft:")) {
				return false;
			}
			String name = id.substring("minecraft:".length());
			if (name.startsWith("stripped_") != stripped) {
				return false;
			}
			String species = stripped ? name.substring("stripped_".length()) : name;
			return species.length() > suffix.length() + 1 && species.endsWith("_" + suffix);
		}

		TagKey<Item> tag() {
			return suffix.equals("planks") ? ItemTags.PLANKS : ItemTags.LOGS_THAT_BURN;
		}
	}

	private static final Family LOG = new Family("Any log", "log", false);
	private static final Family WOOD = new Family("Any wood", "wood", false);
	private static final Family STRIPPED_LOG = new Family("Any stripped log", "log", true);
	private static final Family STRIPPED_WOOD = new Family("Any stripped wood", "wood", true);
	private static final Family PLANKS = new Family("Any planks", "planks", false);

	/** The kind of wood product an id asks for, or null when it is something else. */
	public static @Nullable Family of(String itemId) {
		for (Family family : new Family[] {LOG, WOOD, STRIPPED_LOG, STRIPPED_WOOD, PLANKS}) {
			if (family.accepts(itemId)) {
				return family;
			}
		}
		return null;
	}

	/** "Any log" and the like for a wood need, or null when the id is not one. */
	public static @Nullable String label(String itemId) {
		Family family = of(itemId);
		return family == null ? null : family.label();
	}

	/** Whether an item id meets a need, by name alone. The same item always does. */
	public static boolean matches(String needId, String haveId) {
		if (CustomItems.canonical(needId).equals(CustomItems.canonical(haveId))) {
			return true;
		}
		Family family = of(needId);
		return family != null && family.accepts(haveId);
	}

	/** Whether a stack meets a need: the same item, or for a wood need any species of it that carries the vanilla tag. */
	public static boolean matches(String needId, ItemStack stack) {
		String id = CustomItems.idOf(stack);
		if (id == null) {
			return false;
		}
		if (CustomItems.canonical(needId).equals(id)) {
			return true;
		}
		Family family = of(needId);
		return family != null && family.accepts(id) && stack.is(family.tag());
	}
}
