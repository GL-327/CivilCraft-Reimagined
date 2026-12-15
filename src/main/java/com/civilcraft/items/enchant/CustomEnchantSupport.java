package com.civilcraft.items.enchant;

import com.civilcraft.core.Perms;
import com.civilcraft.core.Tester;
import com.civilcraft.core.text.Txt;
import com.civilcraft.items.CustomItem;
import com.civilcraft.items.CustomItems;
import com.civilcraft.items.ItemData;
import com.civilcraft.items.ItemKind;
import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.brigadier.builder.RequiredArgumentBuilder;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import com.mojang.brigadier.exceptions.Dynamic2CommandExceptionType;
import com.mojang.brigadier.exceptions.DynamicCommandExceptionType;
import com.mojang.brigadier.exceptions.SimpleCommandExceptionType;
import java.util.Collection;
import java.util.Map;
import java.util.Set;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.arguments.EntityArgument;
import net.minecraft.commands.arguments.IntegerArgument;
import net.minecraft.core.Holder;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.enchantment.Enchantment;
import org.jspecify.annotations.Nullable;

/**
 * Bridges CivilCraft's custom gear items with Minecraft's enchantment table, anvil and {@code /enchant} command,
 * and adds all 18 {@link Enchant.Origin#CUSTOM} enchants directly onto {@code /enchant} without changing how they work.
 */
public final class CustomEnchantSupport {
	private static final DynamicCommandExceptionType NOT_LIVING = new DynamicCommandExceptionType(
		name -> Component.literal(name + " is not a valid living entity"));
	private static final DynamicCommandExceptionType NO_ITEM = new DynamicCommandExceptionType(
		name -> Component.literal(name + " is not holding any item"));
	private static final DynamicCommandExceptionType INCOMPATIBLE = new DynamicCommandExceptionType(
		name -> Component.literal(name + " cannot support that enchantment"));
	private static final DynamicCommandExceptionType CONFLICT = new DynamicCommandExceptionType(
		name -> Component.literal(name + " already has a conflicting enchantment"));
	private static final Dynamic2CommandExceptionType LEVEL_TOO_HIGH = new Dynamic2CommandExceptionType(
		(level, max) -> Component.literal(level + " is higher than the maximum level " + max + " for that enchantment"));
	private static final SimpleCommandExceptionType NOTHING = new SimpleCommandExceptionType(
		Component.literal("Nothing changed. No targets held a compatible item"));

	private CustomEnchantSupport() {
	}

	static void init() {
		CommandRegistrationCallback.EVENT.register((dispatcher, buildContext, selection) -> registerCustomEnchants(dispatcher));
	}

	/** Whether this kind of custom item can be enchanted at an enchanting table, anvil or with {@code /enchant}. */
	public static boolean isEnchantableKind(ItemKind kind) {
		return vanillaStandIn(kind) != null;
	}

	/** Canonical vanilla gear item whose enchantment tags mirror this custom item kind. */
	@SuppressWarnings("deprecation")
	public static @Nullable Holder<Item> vanillaStandIn(ItemKind kind) {
		Item item = switch (kind) {
			case SWORD, DAGGER -> Items.DIAMOND_SWORD;
			case SPEAR -> Items.DIAMOND_SPEAR;
			case AXE, TOOL_AXE -> Items.DIAMOND_AXE;
			case MACE -> Items.MACE;
			case PICKAXE -> Items.DIAMOND_PICKAXE;
			case SHOVEL -> Items.DIAMOND_SHOVEL;
			case HOE -> Items.DIAMOND_HOE;
			case BOW -> Items.BOW;
			case FISHING_ROD -> Items.FISHING_ROD;
			case HELMET -> Items.DIAMOND_HELMET;
			case CHESTPLATE -> Items.DIAMOND_CHESTPLATE;
			case LEGGINGS -> Items.DIAMOND_LEGGINGS;
			case BOOTS -> Items.DIAMOND_BOOTS;
			default -> null;
		};
		return item == null ? null : item.builtInRegistryHolder();
	}

	/** Checks whether a vanilla or CivilCraft registry enchantment supports this custom item stack. */
	public static boolean supports(Enchantment enchantment, ItemStack stack) {
		CustomItem custom = CustomItems.of(stack);
		if (custom == null) {
			return false;
		}
		Holder<Item> standIn = vanillaStandIn(custom.kind());
		return standIn != null && enchantment.definition().supportedItems().contains(standIn);
	}

	/** Checks whether a vanilla or CivilCraft registry enchantment can roll at an enchanting table for this custom stack. */
	public static boolean isPrimary(Enchantment enchantment, ItemStack stack) {
		CustomItem custom = CustomItems.of(stack);
		if (custom == null) {
			return false;
		}
		Holder<Item> standIn = vanillaStandIn(custom.kind());
		if (standIn == null) {
			return false;
		}
		return enchantment.definition().primaryItems()
			.map(set -> set.contains(standIn))
			.orElseGet(() -> enchantment.definition().supportedItems().contains(standIn));
	}

	/**
	 * Merges all 18 {@link Enchant.Origin#CUSTOM} enchants into Minecraft's {@code /enchant <targets> <enchant> [level]}
	 * command under both {@code civilcraft:<id>} and {@code <id>}. All 33 registry enchants are already in {@code /enchant}.
	 */
	static void registerCustomEnchants(CommandDispatcher<CommandSourceStack> dispatcher) {
		RequiredArgumentBuilder<CommandSourceStack, ?> targets = Commands.argument("targets", EntityArgument.entities());
		for (Enchant enchant : Enchants.custom()) {
			for (String literal : new String[] {"civilcraft:" + enchant.id(), enchant.id()}) {
				targets.then(Commands.literal(literal)
					.executes(ctx -> applyCustom(ctx.getSource(), EntityArgument.getEntities(ctx, "targets"), enchant, 1))
					.then(Commands.argument("level", IntegerArgument.integer(0))
						.executes(ctx -> applyCustom(ctx.getSource(), EntityArgument.getEntities(ctx, "targets"), enchant,
							IntegerArgument.getInteger(ctx, "level")))));
			}
		}
		LiteralArgumentBuilder<CommandSourceStack> root = Commands.literal("enchant")
			.requires(Perms.admin())
			.then(targets);
		dispatcher.register(root);
	}

	private static int applyCustom(CommandSourceStack source, Collection<? extends Entity> targets, Enchant enchant, int level)
		throws CommandSyntaxException {
		boolean tester = source.getEntity() instanceof ServerPlayer sp && Tester.isActive(sp);
		if (level > enchant.max() && !tester) {
			throw LEVEL_TOO_HIGH.create(level, enchant.max());
		}
		int applied = 0;
		for (Entity entity : targets) {
			if (!(entity instanceof LivingEntity living)) {
				if (targets.size() == 1) {
					throw NOT_LIVING.create(entity.getName().getString());
				}
				continue;
			}
			ItemStack held = living.getMainHandItem();
			if (held.isEmpty()) {
				if (targets.size() == 1) {
					throw NO_ITEM.create(living.getName().getString());
				}
				continue;
			}
			if (level == 0) {
				ItemData.setEnchant(held, enchant.id(), 0);
				applied++;
				continue;
			}
			if (!tester) {
				Set<ItemKind> kinds = StackEnchants.kinds(held);
				if (kinds.stream().noneMatch(enchant::fits)) {
					if (targets.size() == 1) {
						throw INCOMPATIBLE.create(held.getHoverName().getString());
					}
					continue;
				}
				Map<String, Integer> present = StackEnchants.of(held);
				boolean conflicted = false;
				for (String other : present.keySet()) {
					Enchant heldEnchant = Enchants.get(other);
					if (!other.equals(enchant.id()) && (enchant.conflicts().contains(other)
						|| heldEnchant != null && heldEnchant.conflicts().contains(enchant.id()))) {
						conflicted = true;
						break;
					}
				}
				if (conflicted) {
					if (targets.size() == 1) {
						throw CONFLICT.create(held.getHoverName().getString());
					}
					continue;
				}
			}
			ItemData.setEnchant(held, enchant.id(), level);
			applied++;
		}
		if (applied == 0) {
			throw NOTHING.create();
		}
		String label = level == 0 ? "Removed " + enchant.name() : "Applied " + Enchants.label(enchant.id(), level);
		int count = applied;
		source.sendSuccess(() -> Txt.of("&a" + label + " &7on &f" + count + (count == 1 ? " target" : " targets")), true);
		return applied;
	}
}
