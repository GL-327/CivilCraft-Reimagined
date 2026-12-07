package com.civilcraft.world.protect;

import com.civilcraft.world.protect.Protection.Action;
import net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents;
import net.fabricmc.fabric.api.event.Event;
import net.fabricmc.fabric.api.event.player.AttackEntityCallback;
import net.fabricmc.fabric.api.event.player.ItemEvents;
import net.fabricmc.fabric.api.event.player.PlayerBlockBreakEvents;
import net.fabricmc.fabric.api.event.player.UseBlockCallback;
import net.fabricmc.fabric.api.event.player.UseEntityCallback;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Container;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.animal.equine.AbstractChestedHorse;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.entity.decoration.HangingEntity;
import net.minecraft.world.entity.vehicle.ContainerEntity;
import net.minecraft.world.item.ArmorStandItem;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.BoneMealItem;
import net.minecraft.world.item.BrushItem;
import net.minecraft.world.item.BucketItem;
import net.minecraft.world.item.EndCrystalItem;
import net.minecraft.world.item.EnderEyeItem;
import net.minecraft.world.item.FireChargeItem;
import net.minecraft.world.item.FlintAndSteelItem;
import net.minecraft.world.item.HangingEntityItem;
import net.minecraft.world.item.HoneycombItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.MinecartItem;
import net.minecraft.world.item.ShearsItem;
import net.minecraft.world.item.SpawnEggItem;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;

/** Feeds player actions into {@link Protection}. Pistons, explosions and spawns are covered by mixins. */
final class ProtectionEvents {
	private ProtectionEvents() {
	}

	static void init() {
		// Default-phase handlers (stations) run first, so protection only sees what nobody else has claimed.
		PlayerBlockBreakEvents.BEFORE.addPhaseOrdering(Event.DEFAULT_PHASE, Protection.PHASE);
		UseBlockCallback.EVENT.addPhaseOrdering(Event.DEFAULT_PHASE, Protection.PHASE);
		PlayerBlockBreakEvents.BEFORE.register(Protection.PHASE, (level, player, pos, state, blockEntity) ->
			!(player instanceof ServerPlayer sp) || Protection.allow(sp, Action.BREAK, pos));

		UseBlockCallback.EVENT.register(Protection.PHASE, (player, level, hand, hit) -> {
			if (player instanceof ServerPlayer sp && level.getBlockEntity(hit.getBlockPos()) instanceof Container
				&& !Protection.allow(sp, Action.CONTAINER, hit.getBlockPos())) {
				return InteractionResult.FAIL;
			}
			return InteractionResult.PASS;
		});

		ItemEvents.USE_ON.register(ProtectionEvents::useOn);

		ItemEvents.USE.register((level, player, hand) -> {
			if (player instanceof ServerPlayer sp && player.getItemInHand(hand).getItem() instanceof BucketItem
				&& player.pick(player.blockInteractionRange(), 1f, true) instanceof BlockHitResult hit
				&& hit.getType() == HitResult.Type.BLOCK
				&& !(Protection.allow(sp, Action.PLACE, hit.getBlockPos()) && Protection.allow(sp, Action.PLACE, hit.getBlockPos().relative(hit.getDirection())))) {
				return InteractionResult.FAIL;
			}
			return null;
		});

		AttackEntityCallback.EVENT.register((player, level, hand, entity, hit) -> {
			if (!(player instanceof ServerPlayer sp)) {
				return InteractionResult.PASS;
			}
			boolean allowed = switch (entity) {
				case ServerPlayer victim -> victim == sp || Protection.allowPvp(sp, victim);
				case HangingEntity hanging -> Protection.allow(sp, Action.BREAK, hanging.blockPosition());
				case ArmorStand stand -> Protection.allow(sp, Action.BREAK, stand.blockPosition());
				default -> !Protection.isKept(entity) || Protection.allow(sp, Action.BREAK, entity.blockPosition());
			};
			return allowed ? InteractionResult.PASS : InteractionResult.FAIL;
		});

		// Right-clicking things that hold items: frames and armor stands count as building, chest boats and pack animals as containers.
		UseEntityCallback.EVENT.register((player, level, hand, entity, hit) -> {
			if (!(player instanceof ServerPlayer sp)) {
				return InteractionResult.PASS;
			}
			boolean allowed = switch (entity) {
				case HangingEntity hanging -> Protection.allow(sp, Action.PLACE, hanging.blockPosition());
				case ArmorStand stand -> Protection.allow(sp, Action.PLACE, stand.blockPosition());
				case AbstractChestedHorse horse -> !horse.hasChest() || Protection.allow(sp, Action.CONTAINER, horse.blockPosition());
				case ContainerEntity container -> Protection.allow(sp, Action.CONTAINER, entity.blockPosition());
				default -> true;
			};
			return allowed ? InteractionResult.PASS : InteractionResult.FAIL;
		});

		// Arrows, tridents, TNT and the like: the damage source names the player who is responsible.
		ServerLivingEntityEvents.ALLOW_DAMAGE.register((entity, source, amount) -> allowDamage(entity, source));
	}

	private static boolean allowDamage(LivingEntity entity, DamageSource source) {
		if (entity instanceof ServerPlayer victim && source.getEntity() instanceof ServerPlayer attacker && attacker != victim) {
			return Protection.allowPvp(attacker, victim);
		}
		if (Protection.isKept(entity)) {
			return Protection.allowsEntityDamage(entity, source);
		}
		return true;
	}

	private static InteractionResult useOn(UseOnContext context) {
		if (!(context.getPlayer() instanceof ServerPlayer player) || !changesBlocks(context.getItemInHand())) {
			return null;
		}
		BlockPos clicked = context.getClickedPos();
		boolean allowed = context.getItemInHand().getItem() instanceof BlockItem
			? Protection.allow(player, Action.PLACE, new BlockPlaceContext(context).getClickedPos())
			: Protection.allow(player, Action.PLACE, clicked) && Protection.allow(player, Action.PLACE, clicked.relative(context.getClickedFace()));
		return allowed ? null : InteractionResult.FAIL;
	}

	/** Only items that alter blocks or place things; anything else (food, tools used as weapons) must keep working. */
	private static boolean changesBlocks(ItemStack stack) {
		Item item = stack.getItem();
		return item instanceof BlockItem || stack.has(DataComponents.BLOCK_TRANSFORMER)
			|| item instanceof FlintAndSteelItem || item instanceof FireChargeItem || item instanceof BoneMealItem
			|| item instanceof HoneycombItem || item instanceof ShearsItem || item instanceof BrushItem
			|| item instanceof ArmorStandItem || item instanceof HangingEntityItem || item instanceof EndCrystalItem
			|| item instanceof MinecartItem || item instanceof EnderEyeItem || item instanceof SpawnEggItem;
	}
}
