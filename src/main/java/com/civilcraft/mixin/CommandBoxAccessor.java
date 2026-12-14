package com.civilcraft.mixin;

import com.mojang.brigadier.CommandDispatcher;
import net.minecraft.commands.CommandBox;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

/** Since 26.4 the game no longer hands out its command tree. The admin menu walks the one suggestions are made from. */
@Mixin(CommandBox.class)
public interface CommandBoxAccessor {
	@Accessor("dispatcher")
	CommandDispatcher<?> civilcraft$dispatcher();
}