package com.civilcraft.items.enchant;

import com.civilcraft.gather.Gathering;
import java.util.List;
import net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;

/** Tether: what a tool breaks or a weapon slays is drawn into the holder's pack, and only what does not fit falls. */
public final class Tether {
	private static final String ID = "tether";
	private static final double REACH = 1.5;

	private Tether() {
	}

	static void init() {
		ServerLivingEntityEvents.AFTER_DEATH.register((entity, source) -> {
			if (!(source.getEntity() instanceof ServerPlayer player) || !has(source.getWeaponItem()) || player.isSpectator()) {
				return;
			}
			// The loot is already on the ground in the tick of the kill, so the new stacks around the body are the drops.
			boolean pulled = false;
			for (ItemEntity drop : entity.level().getEntitiesOfClass(ItemEntity.class, entity.getBoundingBox().inflate(REACH),
				each -> each.tickCount <= 1)) {
				ItemStack stack = drop.getItem().copy();
				Gathering.give(player, stack);
				drop.discard();
				pulled = true;
			}
			if (pulled) {
				player.level().playSound(null, player.blockPosition(), SoundEvents.ITEM_PICKUP, player.getSoundSource(), 0.2f, 1.3f);
			}
		});
	}

	public static boolean has(ItemStack tool) {
		return tool != null && !tool.isEmpty() && StackEnchants.level(tool, ID) > 0;
	}

	/** Moves drops of a broken block into the pack. Leftovers stay in the list for the world. */
	public static void take(ServerPlayer player, ItemStack tool, List<ItemStack> drops) {
		if (!has(tool)) {
			return;
		}
		for (ItemStack stack : drops) {
			if (!stack.isEmpty()) {
				player.getInventory().add(stack);
			}
		}
		drops.removeIf(ItemStack::isEmpty);
	}
}
