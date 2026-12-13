package com.civilcraft.core.gui;

import com.civilcraft.core.Tasks;
import com.civilcraft.core.config.Config;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerEntityEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.player.UseBlockCallback;
import net.fabricmc.fabric.api.event.player.UseItemCallback;
import net.minecraft.core.component.DataComponents;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.CustomData;

/**
 * The compass every player carries in the ninth hotbar slot: a right click with it opens the main menu, the same as {@code /cc}.
 * It stays in that slot. Moved, it goes back; dropped, it is gone and a new one takes its place; whatever was put in its
 * slot moves to a free one. The stack only looks like a compass. Under it is an empty enchanted book, which nothing crafts
 * with and no villager buys, so a copy tucked away in a chest is worth nothing.
 */
public final class MenuCompass {
	/** The ninth hotbar slot. */
	public static final int SLOT = 8;
	private static final String MARK = "civilcraft_menu";
	private static final int PERIOD = 10;

	private MenuCompass() {
	}

	public static void init() {
		ServerLifecycleEvents.SERVER_STARTED.register(server -> Tasks.every(PERIOD, MenuCompass::tick));
		UseItemCallback.EVENT.register((player, level, hand) -> {
			if (player instanceof ServerPlayer sp && is(player.getItemInHand(hand))) {
				MainMenu.open(sp);
				return InteractionResult.SUCCESS;
			}
			return InteractionResult.PASS;
		});
		UseBlockCallback.EVENT.register((player, level, hand, hit) -> {
			if (player instanceof ServerPlayer sp && is(player.getItemInHand(hand))) {
				MainMenu.open(sp);
				return InteractionResult.SUCCESS;
			}
			return InteractionResult.PASS;
		});
		// One that was thrown away or fell out on death never lies on the ground.
		ServerEntityEvents.ENTITY_LOAD.register((entity, level) -> {
			if (entity instanceof ItemEntity item && is(item.getItem())) {
				Tasks.later(1, item::discard);
			}
		});
	}

	public static boolean is(ItemStack stack) {
		CustomData data = stack.get(DataComponents.CUSTOM_DATA);
		return data != null && data.copyTag().getBooleanOr(MARK, false);
	}

	static ItemStack stack() {
		ItemStack stack = Icon.of(Items.ENCHANTED_BOOK).name("&aCivilCraft Menu &7(Right Click)")
			.lore("&7Opens the menu: your stats, skills,", "&7the markets and everything else.", "", "&eRight click to open &8(/cc)").stack();
		stack.set(DataComponents.ITEM_MODEL, Identifier.withDefaultNamespace("compass"));
		stack.set(DataComponents.ENCHANTMENT_GLINT_OVERRIDE, false);
		stack.set(DataComponents.MAX_STACK_SIZE, 1);
		CompoundTag tag = new CompoundTag();
		tag.putBoolean(MARK, true);
		stack.set(DataComponents.CUSTOM_DATA, CustomData.of(tag));
		return stack;
	}

	private static void tick() {
		boolean on = Config.get().menuCompass;
		for (ServerPlayer player : Tasks.server().getPlayerList().getPlayers()) {
			if (!player.isSpectator() && player.isAlive()) {
				keep(player, on);
			}
		}
	}

	/** Puts the compass back in its slot and takes away every other one the player holds. With the feature off it takes them all. */
	private static void keep(ServerPlayer player, boolean on) {
		Inventory inventory = player.getInventory();
		for (int slot = 0; slot < inventory.getContainerSize(); slot++) {
			if (!(on && slot == SLOT) && is(inventory.getItem(slot))) {
				inventory.setItem(slot, ItemStack.EMPTY);
			}
		}
		if (is(player.containerMenu.getCarried())) {
			player.containerMenu.setCarried(ItemStack.EMPTY);
		}
		if (!on || is(inventory.getItem(SLOT))) {
			return;
		}
		ItemStack displaced = inventory.getItem(SLOT);
		inventory.setItem(SLOT, stack());
		if (!displaced.isEmpty() && !inventory.add(displaced)) {
			player.spawnAtLocation(player.level(), displaced);
		}
	}
}
