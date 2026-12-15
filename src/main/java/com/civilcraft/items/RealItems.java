package com.civilcraft.items;

import com.civilcraft.core.Ids;
import com.civilcraft.items.enchant.CustomEnchantSupport;
import com.civilcraft.items.reforge.ReforgeEffects;
import eu.pb4.polymer.core.api.item.PolymerItem;
import java.util.List;
import java.util.Optional;
import net.minecraft.core.Holder;
import net.minecraft.core.HolderGetter;
import net.minecraft.core.HolderSet;
import net.minecraft.core.Registry;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.TagKey;
import net.minecraft.util.ARGB;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.entity.EquipmentSlotGroup;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.BowItem;
import net.minecraft.world.item.CrossbowItem;
import net.minecraft.world.item.FishingRodItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ItemUseAnimation;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.SwingAnimationType;
import net.minecraft.world.item.component.AttackRange;
import net.minecraft.world.item.component.BlockTransformers;
import net.minecraft.world.item.component.Consumable;
import net.minecraft.world.item.component.DyedItemColor;
import net.minecraft.world.item.component.ItemAttributeModifiers;
import net.minecraft.world.item.component.KineticWeapon;
import net.minecraft.world.item.component.PiercingWeapon;
import net.minecraft.world.item.component.SwingAnimation;
import net.minecraft.world.item.component.Tool;
import net.minecraft.world.item.component.Weapon;
import net.minecraft.world.item.enchantment.Enchantable;
import net.minecraft.world.item.equipment.Equippable;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;

/**
 * Creates the real registered items. They are plain vanilla classes with the right components (no durability, no
 * vanilla enchantability, tool rules, attack speed, equippable) except bows and fishing rods, whose behaviour lives
 * in the class. A {@link Skin} makes them show up as their vanilla base item to clients.
 */
final class RealItems {
	private static final float WEAPON_BLOCK_DISABLE_SECONDS = 5.0F;

	/** The name is the item's own, so the server (chat, logs, other features) sees the same text as the tooltip. */
	static final class CustomBaseItem extends Item {
		CustomBaseItem(Properties properties) {
			super(properties);
		}

		@Override
		public Component getName(ItemStack stack) {
			return CustomItems.of(stack) == null ? super.getName(stack) : Tooltips.name(stack);
		}
	}

	static final class CustomBowItem extends BowItem {
		CustomBowItem(Properties properties) {
			super(properties);
		}

		// A Rapid bow counts each held tick for more, so it reaches full draw sooner. The client still plays its usual draw.
		@Override
		public boolean releaseUsing(ItemStack stack, Level level, LivingEntity shooter, int timeLeft) {
			int duration = getUseDuration(stack, shooter);
			int held = (int) Math.round((duration - timeLeft) * ReforgeEffects.drawSpeed(stack));
			return super.releaseUsing(stack, level, shooter, duration - held);
		}

		@Override
		public Component getName(ItemStack stack) {
			return CustomItems.of(stack) == null ? super.getName(stack) : Tooltips.name(stack);
		}
	}

	/** A bow whose base item is a crossbow: it is loaded by holding use and looses on the next press, as the client expects of one. */
	static final class CustomCrossbowItem extends CrossbowItem {
		CustomCrossbowItem(Properties properties) {
			super(properties);
		}

		@Override
		public Component getName(ItemStack stack) {
			return CustomItems.of(stack) == null ? super.getName(stack) : Tooltips.name(stack);
		}
	}

	static final class CustomRodItem extends FishingRodItem {
		CustomRodItem(Properties properties) {
			super(properties);
		}

		@Override
		public Component getName(ItemStack stack) {
			return CustomItems.of(stack) == null ? super.getName(stack) : Tooltips.name(stack);
		}
	}

	private RealItems() {
	}

	static Item register(CustomItem def) {
		ResourceKey<Item> key = ResourceKey.create(Registries.ITEM, Ids.of(def.id()));
		Item.Properties properties = properties(def).setId(key);
		Item item = switch (def.kind()) {
			case BOW -> def.look().base() == Items.CROSSBOW ? new CustomCrossbowItem(properties) : new CustomBowItem(properties);
			case FISHING_ROD -> new CustomRodItem(properties);
			default -> new CustomBaseItem(properties);
		};
		Registry.register(BuiltInRegistries.ITEM, key, item);
		PolymerItem.registerOverlay(item, new Skin(def));
		return item;
	}

	static Item.Properties properties(CustomItem def) {
		ItemKind kind = def.kind();
		Look look = def.look();
		Item.Properties properties = new Item.Properties().stacksTo(def.stackSize());
		if (look.glinting()) {
			properties.component(DataComponents.ENCHANTMENT_GLINT_OVERRIDE, true);
		}
		Motion motion = Motion.of(look.shownModel());
		if (motion != null) {
			// The server sends a player's swing to everyone else with the animation of the item on the server, so it sits here too.
			properties.component(DataComponents.ATTACK_ANIMATION, motion.swing());
		}
		if (def.isChannelled()) {
			// An hour of use time never runs out mid-channel. The sound id does not exist, so holding the button is silent.
			// The item's motion picks the pose. A bow's draw raises both arms to aim.
			ItemUseAnimation animation = motion != null && motion.use() != null ? motion.use() : ItemUseAnimation.BOW;
			properties.component(DataComponents.CONSUMABLE, Consumable.builder().consumeSeconds(3600).animation(animation)
				.hasConsumeParticles(false).sound(Holder.direct(SoundEvent.createVariableRangeEvent(Ids.of("silence")))).build());
		}
		if (CustomEnchantSupport.isEnchantableKind(kind)) {
			properties.component(DataComponents.ENCHANTABLE, new Enchantable(10 + def.tier() * 3));
		}
		if (kind.statsWhileHeld() && def.attackSpeed() != ItemKind.BASE_ATTACK_SPEED) {
			properties.attributes(ItemAttributeModifiers.builder()
				.add(Attributes.ATTACK_SPEED, new AttributeModifier(Item.BASE_ATTACK_SPEED_ID, def.attackSpeed() - ItemKind.BASE_ATTACK_SPEED,
					AttributeModifier.Operation.ADD_VALUE), EquipmentSlotGroup.MAINHAND)
				.build());
		}
		// Custom gear has no durability, so the damage a tool or weapon takes per use is zero everywhere below.
		float speed = 6 + def.tier();
		switch (kind) {
			case SWORD, DAGGER -> properties.delayedComponent(DataComponents.TOOL, RealItems::swordRules).component(DataComponents.WEAPON, new Weapon(0, 0));
			case SPEAR -> {
				properties.delayedComponent(DataComponents.TOOL, RealItems::swordRules)
					.component(DataComponents.WEAPON, new Weapon(0, 0))
					.delayedHolderComponent(DataComponents.DAMAGE_TYPE, DamageTypes.SPEAR)
					.component(DataComponents.PIERCING_WEAPON, new PiercingWeapon(true, false,
						Optional.of(SoundEvents.SPEAR_ATTACK), Optional.of(SoundEvents.SPEAR_HIT)))
					.component(DataComponents.ATTACK_RANGE, new AttackRange(2.0F, 4.5F, 2.0F, 6.5F, 0.125F, 0.5F))
					.component(DataComponents.MINIMUM_ATTACK_CHARGE, 1.0F);
				if (motion == null) {
					properties.component(DataComponents.ATTACK_ANIMATION, new SwingAnimation(SwingAnimationType.STAB, 14));
				}
				boolean hasRightClick = def.abilities().stream().anyMatch(a -> a.trigger() == Trigger.RIGHT_CLICK);
				if (!hasRightClick && !def.isChannelled()) {
					float mult = 0.85F + 0.1F * def.tier();
					properties.component(DataComponents.KINETIC_WEAPON, new KineticWeapon(
						10, 12,
						KineticWeapon.Condition.ofAttackerSpeed(60, 10.5F),
						KineticWeapon.Condition.ofAttackerSpeed(130, 5.1F),
						KineticWeapon.Condition.ofRelativeSpeed(200, 4.6F),
						0.38F, mult,
						Optional.of(SoundEvents.SPEAR_USE), Optional.of(SoundEvents.SPEAR_HIT)));
				}
			}
			case MACE -> properties.component(DataComponents.WEAPON, new Weapon(0, WEAPON_BLOCK_DISABLE_SECONDS));
			case AXE -> properties.delayedComponent(DataComponents.TOOL, blocks -> toolRules(blocks, BlockTags.MINEABLE_WITH_AXE, speed))
				.component(DataComponents.WEAPON, new Weapon(0, WEAPON_BLOCK_DISABLE_SECONDS));
			case PICKAXE -> properties.delayedComponent(DataComponents.TOOL, blocks -> toolRules(blocks, BlockTags.MINEABLE_WITH_PICKAXE, speed));
			case TOOL_AXE -> properties.delayedComponent(DataComponents.TOOL, blocks -> toolRules(blocks, BlockTags.MINEABLE_WITH_AXE, speed))
				.delayedComponent(DataComponents.BLOCK_TRANSFORMER, context -> context.getOrThrow(BlockTransformers.AXE));
			case HOE -> properties.delayedComponent(DataComponents.TOOL, blocks -> toolRules(blocks, BlockTags.MINEABLE_WITH_HOE, speed))
				.delayedComponent(DataComponents.BLOCK_TRANSFORMER, context -> context.getOrThrow(BlockTransformers.HOE));
			case SHOVEL -> properties.delayedComponent(DataComponents.TOOL, blocks -> toolRules(blocks, BlockTags.MINEABLE_WITH_SHOVEL, speed))
				.delayedComponent(DataComponents.BLOCK_TRANSFORMER, context -> context.getOrThrow(BlockTransformers.SHOVEL));
			case HELMET, CHESTPLATE, LEGGINGS, BOOTS -> {
				// A helmet worn as a model (its own, or its set's head) has no worn asset: the client then draws the model on the wearer's head.
				Equippable.Builder equippable = Equippable.builder(kind.slot()).setDamageOnHurt(false);
				if (!wornAsModel(def)) {
					equippable.setAsset(look.wornAsset());
				}
				properties.component(DataComponents.EQUIPPABLE, equippable.build());
				if (look.armorColor() >= 0) {
					// The renderer reads this value as ARGB and treats 0 as "not dyed", so it needs the alpha byte.
					properties.component(DataComponents.DYED_COLOR, new DyedItemColor(ARGB.opaque(look.armorColor())));
				}
				if ("skyglider_cloak".equals(def.id())) {
					properties.component(DataComponents.GLIDER, net.minecraft.util.Unit.INSTANCE);
				}
			}
			default -> {
			}
		}
		return properties;
	}

	/** Whether the piece is drawn on the head as its item model instead of as a worn texture. */
	static boolean wornAsModel(CustomItem def) {
		Look look = def.look();
		return def.kind() == ItemKind.HELMET && (look.model() != null && look.worn() == null || look.headModel() != null);
	}

	// The same call vanilla makes for its swords.
	@SuppressWarnings("deprecation")
	private static Tool swordRules(HolderGetter.Provider blocks) {
		return new Tool(List.of(
			Tool.Rule.minesAndDrops(HolderSet.direct(Blocks.COBWEB.builtInRegistryHolder()), 15.0F),
			Tool.Rule.overrideSpeed(blocks.getOrThrow(BlockTags.SWORD_INSTANTLY_MINES), Float.MAX_VALUE),
			Tool.Rule.overrideSpeed(blocks.getOrThrow(BlockTags.SWORD_EFFICIENT), 1.5F)), 1.0F, 0, false);
	}

	/** Mines and drops everything the tool type can, whatever the block's vanilla tier, so no tier tags get in the way. */
	private static Tool toolRules(HolderGetter.Provider blocks, TagKey<Block> mineable, float speed) {
		return new Tool(List.of(Tool.Rule.minesAndDrops(blocks.getOrThrow(mineable), speed)), 1.0F, 0, true);
	}
}
