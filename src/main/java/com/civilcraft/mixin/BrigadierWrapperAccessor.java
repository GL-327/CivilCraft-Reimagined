package com.civilcraft.mixin;

import com.mojang.brigadier.arguments.ArgumentType;
import net.minecraft.commands.arguments.BrigadierWrapperArgument;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Invoker;

/** The Brigadier type under the game's wrapper around it, which is where a number's limits and a string's kind are kept. */
@Mixin(BrigadierWrapperArgument.class)
public interface BrigadierWrapperAccessor {
	@Invoker("original")
	ArgumentType<?> civilcraft$original();
}