package com.civilcraft.mixin.gather;

import net.minecraft.world.Container;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.ItemCombinerMenu;
import net.minecraft.world.inventory.ResultContainer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

/** The anvil's input slots and user live on its parent class, which a mixin on the anvil cannot shadow. */
@Mixin(ItemCombinerMenu.class)
public interface ItemCombinerAccessor {
	@Accessor("inputSlots")
	Container civilcraft$inputSlots();

	@Accessor("player")
	Player civilcraft$player();

	@Accessor("resultSlots")
	ResultContainer civilcraft$resultSlots();
}
