package com.civilcraft.mixin;

import com.civilcraft.mobs.look.MobLook;
import com.llamalad7.mixinextras.sugar.Local;
import com.mojang.datafixers.util.Pair;
import java.util.List;
import net.minecraft.network.protocol.game.ClientboundSetEquipmentPacket;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

/** A mob with a mannequin body shows its items on the mannequin, so its own equipment is sent to clients as empty. */
@Mixin(ClientboundSetEquipmentPacket.class)
abstract class SetEquipmentPacketMixin {
	@ModifyVariable(method = "<init>(ILjava/util/List;)V", at = @At("HEAD"), argsOnly = true)
	private static List<Pair<EquipmentSlot, ItemStack>> civilcraft$hideGear(List<Pair<EquipmentSlot, ItemStack>> slots, @Local(argsOnly = true) int entity) {
		if (!MobLook.hidesGear(entity)) {
			return slots;
		}
		return slots.stream().map(pair -> Pair.of(pair.getFirst(), ItemStack.EMPTY)).toList();
	}
}
