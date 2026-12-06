package com.civilcraft.items;

import java.util.Map;
import java.util.TreeMap;
import java.util.function.Consumer;
import net.minecraft.core.component.DataComponents;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.CustomData;
import org.jspecify.annotations.Nullable;

/**
 * The state of one stack: reforge, enchant levels, upgrade stars, kill counter, the upgraded flag and a free compound for abilities.
 * It lives in the stack's custom data under one key, and an item with no state has no custom data at all, so
 * identical materials still stack while anything with different state does not.
 *
 * <p>{@link #of} reads a snapshot; the static setters change the stack.
 */
public final class ItemData {
	private static final String ROOT = "cc";
	private static final String REFORGE = "reforge";
	private static final String ENCHANTS = "enchants";
	private static final String STARS = "stars";
	private static final String KILLS = "kills";
	private static final String EXTRA = "extra";
	private static final String UPGRADED = "upgraded";

	private final CompoundTag tag;

	private ItemData(CompoundTag tag) {
		this.tag = tag;
	}

	public static ItemData of(ItemStack stack) {
		CustomData data = stack.get(DataComponents.CUSTOM_DATA);
		return new ItemData(data == null ? new CompoundTag() : data.copyTag().getCompoundOrEmpty(ROOT));
	}

	public @Nullable String reforge() {
		return tag.getString(REFORGE).orElse(null);
	}

	/** Enchant id to level, sorted by id. */
	public Map<String, Integer> enchants() {
		Map<String, Integer> levels = new TreeMap<>();
		CompoundTag saved = tag.getCompoundOrEmpty(ENCHANTS);
		for (String id : saved.keySet()) {
			levels.put(id, saved.getIntOr(id, 0));
		}
		return levels;
	}

	public int enchant(String id) {
		return tag.getCompoundOrEmpty(ENCHANTS).getIntOr(id, 0);
	}

	public int stars() {
		return tag.getIntOr(STARS, 0);
	}

	public int kills() {
		return tag.getIntOr(KILLS, 0);
	}

	/** Whether the stack was upgraded in place at an altar; only meaningful for items that declare an upgraded form. */
	public boolean upgraded() {
		return tag.getBooleanOr(UPGRADED, false);
	}

	/** A copy of the free-form compound. Change it with {@link #editExtra}. */
	public CompoundTag extra() {
		return tag.getCompoundOrEmpty(EXTRA);
	}

	/** Null or blank removes the reforge. */
	public static void setReforge(ItemStack stack, @Nullable String id) {
		edit(stack, root -> {
			if (id == null || id.isBlank()) {
				root.remove(REFORGE);
			} else {
				root.putString(REFORGE, id);
			}
		});
	}

	/** A level of 0 or less removes the enchant. */
	public static void setEnchant(ItemStack stack, String id, int level) {
		edit(stack, root -> {
			CompoundTag enchants = root.getCompoundOrEmpty(ENCHANTS);
			if (level <= 0) {
				enchants.remove(id);
			} else {
				enchants.putInt(id, level);
			}
			putOrRemove(root, ENCHANTS, enchants);
		});
	}

	public static void setStars(ItemStack stack, int stars) {
		edit(stack, root -> {
			if (stars <= 0) {
				root.remove(STARS);
			} else {
				root.putInt(STARS, stars);
			}
		});
	}

	public static void setUpgraded(ItemStack stack, boolean upgraded) {
		edit(stack, root -> {
			if (upgraded) {
				root.putBoolean(UPGRADED, true);
			} else {
				root.remove(UPGRADED);
			}
		});
	}

	public static void addKills(ItemStack stack, int amount) {
		edit(stack, root -> {
			int kills = Math.max(0, root.getIntOr(KILLS, 0) + amount);
			if (kills == 0) {
				root.remove(KILLS);
			} else {
				root.putInt(KILLS, kills);
			}
		});
	}

	public static void editExtra(ItemStack stack, Consumer<CompoundTag> change) {
		edit(stack, root -> {
			CompoundTag extra = root.getCompoundOrEmpty(EXTRA);
			change.accept(extra);
			putOrRemove(root, EXTRA, extra);
		});
	}

	private static void edit(ItemStack stack, Consumer<CompoundTag> change) {
		CustomData.update(DataComponents.CUSTOM_DATA, stack, whole -> {
			CompoundTag root = whole.getCompoundOrEmpty(ROOT);
			change.accept(root);
			putOrRemove(whole, ROOT, root);
		});
	}

	/** An empty compound is dropped, so a stack that went back to no state compares equal to a fresh one. */
	private static void putOrRemove(CompoundTag parent, String key, CompoundTag child) {
		if (child.isEmpty()) {
			parent.remove(key);
		} else {
			parent.put(key, child);
		}
	}
}
