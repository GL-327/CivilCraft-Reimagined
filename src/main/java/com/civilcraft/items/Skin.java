package com.civilcraft.items;

import com.civilcraft.core.Ids;
import com.civilcraft.core.gui.Lore;
import eu.pb4.polymer.common.api.PolymerCommonUtils;
import eu.pb4.polymer.core.api.item.PolymerItem;
import eu.pb4.polymer.resourcepack.api.PolymerResourcePackUtils;
import java.util.List;
import net.fabricmc.fabric.api.networking.v1.context.PacketContext;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.ItemLore;
import net.minecraft.world.item.equipment.Equippable;
import net.minecraft.world.item.equipment.trim.ArmorTrim;
import net.minecraft.world.item.equipment.trim.TrimMaterial;
import net.minecraft.world.item.equipment.trim.TrimPattern;
import org.jspecify.annotations.Nullable;

/** What a client sees of a custom item: the base item, our model when it has the pack, and a tooltip made for that viewer. */
final class Skin implements PolymerItem {
	private final CustomItem def;

	Skin(CustomItem def) {
		this.def = def;
	}

	@Override
	public Item getPolymerItem(ItemStack stack, PacketContext context) {
		return def.look().base();
	}

	@Override
	public @Nullable Identifier getPolymerItemModel(ItemStack stack, PacketContext context, HolderLookup.Provider lookup) {
		// Without the pack the client has no such model, so it falls back to the base item's own.
		return def.look().needsModelDefinition() && PolymerResourcePackUtils.hasMainPack(context) ? Ids.of(def.id()) : null;
	}

	@Override
	public void modifyBasePolymerItemStack(ItemStack out, ItemStack stack, PacketContext context, HolderLookup.Provider lookup) {
		Lore.keepLines(out);
		Look look = def.look();
		boolean hasPack = PolymerResourcePackUtils.hasMainPack(context);
		Motion motion = Motion.of(look.shownModel());
		if (motion != null) {
			// The swing goes with the model: a client without the pack sees the base item, so its own swing is the base item's.
			if (hasPack) {
				out.set(DataComponents.ATTACK_ANIMATION, motion.swing());
			} else {
				out.remove(DataComponents.ATTACK_ANIMATION);
			}
		}
		if (look.armor() == null) {
			return;
		}
		Equippable equippable = out.get(DataComponents.EQUIPPABLE);
		if (equippable != null && !hasPack) {
			// Without the pack there are no textures of ours to wear, so the piece shows as its vanilla material.
			out.set(DataComponents.EQUIPPABLE, new Equippable(equippable.slot(), equippable.equipSound(), java.util.Optional.of(look.armor().vanillaAsset()),
				equippable.cameraOverlay(), equippable.allowedEntities(), equippable.dispensable(), equippable.swappable(),
				equippable.damageOnHurt(), equippable.equipOnInteract(), equippable.canBeSheared(), equippable.shearingSound()));
		}
		// A set with textures of its own is drawn whole. A trim over it would only cover the paint, so it stays for the vanilla material.
		boolean ownTextures = hasPack && look.worn() != null;
		if (!ownTextures && look.trimPattern() != null && look.trimMaterial() != null) {
			var pattern = lookup.lookupOrThrow(Registries.TRIM_PATTERN)
				.getOrThrow(ResourceKey.<TrimPattern>create(Registries.TRIM_PATTERN, Identifier.withDefaultNamespace(look.trimPattern())));
			var material = lookup.lookupOrThrow(Registries.TRIM_MATERIAL)
				.getOrThrow(ResourceKey.<TrimMaterial>create(Registries.TRIM_MATERIAL, Identifier.withDefaultNamespace(look.trimMaterial())));
			out.set(DataComponents.TRIM, new ArmorTrim(material, pattern));
		}
	}

	@Override
	public void modifyClientTooltip(List<Component> tooltip, ItemStack stack, PacketContext context) {
		// The vanilla lines (attributes, components) are replaced wholesale; lore another feature put on the stack stays at the end.
		tooltip.clear();
		tooltip.addAll(Tooltips.lines(stack, PolymerCommonUtils.getPlayer(context)));
		ItemLore extra = stack.get(DataComponents.LORE);
		if (extra != null) {
			tooltip.addAll(extra.lines());
		}
	}
}
