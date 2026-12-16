package com.civilcraft.items;

import com.civilcraft.CivilCraft;
import com.civilcraft.core.Tasks;
import com.civilcraft.core.Tester;
import com.civilcraft.core.hud.ActionBar;
import com.civilcraft.core.text.Txt;
import com.civilcraft.drius.Drius;
import com.civilcraft.items.gate.Gate;
import com.civilcraft.items.pet.PetPerks;
import com.civilcraft.items.reforge.ReforgeEffects;
import com.civilcraft.stats.Mana;
import com.civilcraft.stats.damage.DamageEvents;
import com.civilcraft.stats.damage.Hit;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.function.Consumer;
import java.util.function.ToDoubleBiFunction;
import net.fabricmc.fabric.api.entity.event.v1.ServerPlayerEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.player.AttackBlockCallback;
import net.fabricmc.fabric.api.event.player.AttackEntityCallback;
import net.fabricmc.fabric.api.event.player.UseBlockCallback;
import net.fabricmc.fabric.api.event.player.UseItemCallback;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Fires item abilities: clicks from Fabric's interaction events, passives once a second, and the damage-driven
 * triggers when the damage pipeline calls {@link #fire}. Handles mana, cooldowns and action bar feedback.
 */
public final class Abilities {
	private static final int FEEDBACK_TICKS = 40;
	private static final int PASSIVE_PERIOD = 20;

	private static final Map<UUID, Map<String, Long>> COOLDOWNS = new HashMap<>();
	private static ToDoubleBiFunction<ServerPlayer, CustomItem> cooldownFactor = (player, item) -> 1;
	private static final List<Consumer<AbilityUse>> CAST_LISTENERS = new ArrayList<>();

	private Abilities() {
	}

	/** True while an ON_HIT ability runs, so an ability that strikes again cannot trigger itself forever. */
	private static boolean insideOnHit;

	static void init() {
		listenToCombat();
		UseItemCallback.EVENT.register((player, level, hand) -> {
			if (player instanceof ServerPlayer sp && hand == InteractionHand.MAIN_HAND && !sp.isSpectator()) {
				CustomItem held = CustomItems.of(sp.getMainHandItem());
				if (held != null && held.kind() == ItemKind.RELIC && held.abilities().stream().noneMatch(a -> a.trigger() == Trigger.RIGHT_CLICK)) {
					if (sp.isShiftKeyDown()) {
						com.civilcraft.items.relic.RelicBag.quickDeposit(sp, sp.getInventory().getSelectedSlot());
					} else {
						com.civilcraft.items.relic.RelicBag.open(sp);
					}
					return InteractionResult.SUCCESS;
				}
				return rightClick(sp, AbilityContext.NONE);
			}
			return InteractionResult.PASS;
		});
		UseBlockCallback.EVENT.register((player, level, hand, hit) -> {
			if (!(player instanceof ServerPlayer sp) || hand != InteractionHand.MAIN_HAND || sp.isSpectator()) {
				return InteractionResult.PASS;
			}
			// A chest or door the player aims at wins over the ability, like with any vanilla item; sneaking skips the block.
			if (!sp.isShiftKeyDown() && usesBlock(level, hit.getBlockPos())) {
				return InteractionResult.PASS;
			}
			return rightClick(sp, AbilityContext.block(hit.getBlockPos()));
		});
		AttackBlockCallback.EVENT.register((player, level, hand, pos, direction) -> {
			if (player instanceof ServerPlayer sp && hand == InteractionHand.MAIN_HAND && !sp.isSpectator()) {
				fire(sp, Trigger.LEFT_CLICK, AbilityContext.block(pos));
			}
			return InteractionResult.PASS;
		});
		AttackEntityCallback.EVENT.register((player, level, hand, entity, hit) -> {
			if (player instanceof ServerPlayer sp && hand == InteractionHand.MAIN_HAND && !sp.isSpectator()) {
				fire(sp, Trigger.LEFT_CLICK, AbilityContext.entity(entity instanceof LivingEntity living ? living : null, 0));
			}
			return InteractionResult.PASS;
		});
		ServerLifecycleEvents.SERVER_STARTED.register(server -> Tasks.every(PASSIVE_PERIOD, Abilities::passives));
		ServerPlayerEvents.LEAVE.register(player -> COOLDOWNS.remove(player.getUUID()));
		ServerLifecycleEvents.SERVER_STOPPED.register(server -> COOLDOWNS.clear());
		Tester.onEnable(player -> COOLDOWNS.remove(player.getUUID()));
	}

	/**
	 * Fires every ability of the player's held and worn items that has this trigger. Clicks only look at the main hand.
	 * The damage pipeline calls this for ON_HIT, ON_KILL and ON_DAMAGED. Returns whether anything fired.
	 */
	public static boolean fire(ServerPlayer player, Trigger trigger, AbilityContext context) {
		if (Drius.locked(player)) {
			return false;
		}
		boolean fired = false;
		for (EquipmentSlot slot : Equipment.SLOTS) {
			if (trigger.isClick() && slot != EquipmentSlot.MAINHAND) {
				continue;
			}
			ItemStack stack = player.getItemBySlot(slot);
			CustomItem item = CustomItems.of(stack);
			if (item == null) {
				item = VanillaGear.of(stack);
			}
			if (item == null || !worksIn(item, slot)) {
				continue;
			}
			String held = Gate.why(player, stack);
			for (Ability ability : item.abilities(item.isUpgraded(stack))) {
				if (ability.trigger() == trigger) {
					if (held != null) {
						// Held back by research or skill: the ability stays quiet, and the player is told now and then.
						if (trigger != Trigger.PASSIVE) {
							Gate.tell(player, held);
						}
						continue;
					}
					fired |= attempt(player, new AbilityUse(player, stack, item, ability, trigger, context));
				}
			}
		}
		return fired;
	}

	/** Called after a clicked ability worked, with what was cast. Passives and damage triggers are not reported. */
	public static void onCast(Consumer<AbilityUse> listener) {
		CAST_LISTENERS.add(listener);
	}

	/** Whether the player is holding the use button with the main-hand item, as channelled items need. */
	public static boolean holding(ServerPlayer player) {
		return player.isUsingItem() && player.getUsedItemHand() == InteractionHand.MAIN_HAND;
	}

	/** Seconds until the ability can be used again, 0 when ready. */
	public static double cooldownLeft(ServerPlayer player, CustomItem item, Ability ability) {
		if (Tester.isActive(player)) {
			return 0;
		}
		Map<String, Long> cooldowns = COOLDOWNS.get(player.getUUID());
		long ready = cooldowns == null ? 0 : cooldowns.getOrDefault(key(item, ability), 0L);
		return Math.max(0, ready - Tasks.tick()) / 20.0;
	}

	/** Lets a skill shorten the cooldowns of its own tools, such as rods for a practised angler. */
	public static void setCooldownFactor(ToDoubleBiFunction<ServerPlayer, CustomItem> factor) {
		cooldownFactor = factor;
	}

	/** The cooldown a cast starts with: the ability's own, times the skill factor and the player's pet, less the copy fragments taken in. */
	public static int castTicks(ServerPlayer player, CustomItem item, Ability ability) {
		int ticks = CooldownMath.cast(ability.cooldownTicks(), cooldownFactor.applyAsDouble(player, item) * PetPerks.cooldownFactor(player));
		return CooldownMath.withFragments(ticks, com.civilcraft.world.copies.Fragments.spent(player));
	}

	/** Shortens a running cooldown to at most {@code seconds}, for abilities that recover faster in the right hands. Call it after the cast. */
	public static void capCooldown(ServerPlayer player, ItemStack stack, CustomItem item, Ability ability, double seconds) {
		Map<String, Long> cooldowns = COOLDOWNS.get(player.getUUID());
		long cap = Tasks.tick() + Math.round(seconds * 20);
		if (cooldowns != null && cooldowns.getOrDefault(key(item, ability), 0L) > cap) {
			cooldowns.put(key(item, ability), cap);
			// The stack that was cast, not whatever is in the hand by now: the player may have switched slots since.
			player.getCooldowns().addCooldown(stack, (int) Math.round(seconds * 20));
		}
	}

	private static InteractionResult rightClick(ServerPlayer player, AbilityContext context) {
		ItemStack held = player.getMainHandItem();
		CustomItem item = CustomItems.of(held);
		if (item == null || !worksIn(item, EquipmentSlot.MAINHAND)) {
			return InteractionResult.PASS;
		}
		Trigger trigger = player.isShiftKeyDown() && has(item, held, Trigger.SNEAK_RIGHT_CLICK) ? Trigger.SNEAK_RIGHT_CLICK : Trigger.RIGHT_CLICK;
		if (!has(item, held, trigger)) {
			return InteractionResult.PASS;
		}
		// Even a failed use is consumed, so the base item's own right-click behaviour never runs.
		return fire(player, trigger, context) ? InteractionResult.SUCCESS_SERVER : InteractionResult.CONSUME;
	}

	/** Pets belong to no slot, but a click on one in the hand has to reach its ability or it could never be added to the pet menu. */
	private static boolean worksIn(CustomItem item, EquipmentSlot slot) {
		return item.kind().slot() == slot || item.kind() == ItemKind.PET && slot == EquipmentSlot.MAINHAND;
	}

	private static boolean has(CustomItem item, ItemStack stack, Trigger trigger) {
		for (Ability ability : item.abilities(item.isUpgraded(stack))) {
			if (ability.trigger() == trigger) {
				return true;
			}
		}
		return false;
	}

	private static boolean usesBlock(Level level, BlockPos pos) {
		BlockState state = level.getBlockState(pos);
		return state.getMenuProvider(level, pos) != null
			|| state.is(BlockTags.DOORS) || state.is(BlockTags.TRAPDOORS) || state.is(BlockTags.FENCE_GATES)
			|| state.is(BlockTags.BUTTONS) || state.is(BlockTags.BEDS);
	}

	private static boolean attempt(ServerPlayer player, AbilityUse use) {
		Ability ability = use.ability();
		boolean passive = use.trigger() == Trigger.PASSIVE;
		boolean tell = use.trigger().isClick();
		boolean tester = Tester.isActive(player);
		if (!passive && !tester) {
			double left = cooldownLeft(player, use.item(), ability);
			if (left > 0) {
				if (tell) {
					ActionBar.flash(player, Txt.of("&c" + ability.name() + " &7ready in &c" + Txt.num(Math.ceil(left * 10) / 10) + "s"), FEEDBACK_TICKS);
				}
				return false;
			}
			if (ability.mana() > 0 && Mana.current(player) < manaCost(player, ability)) {
				if (tell) {
					ActionBar.flash(player, Txt.of("&cNot enough mana"), FEEDBACK_TICKS);
				}
				return false;
			}
		}
		boolean worked;
		try {
			worked = ability.handler().test(use);
		} catch (RuntimeException e) {
			CivilCraft.LOGGER.error("Ability {} of {} failed", ability.name(), use.item().id(), e);
			return false;
		}
		if (!worked || passive) {
			return worked;
		}
		if (use.trigger().isClick()) {
			for (Consumer<AbilityUse> listener : CAST_LISTENERS) {
				listener.accept(use);
			}
		}
		if (!tester && ability.mana() > 0 && com.civilcraft.items.enchant.Upkeep.freeCast(player, use.stack())) {
			ActionBar.flash(player, Txt.of("&bUnbreaking &7held the emitter: no mana (" + ability.name() + ")"), FEEDBACK_TICKS);
		} else if (!tester && ability.mana() > 0 && Mana.spend(player, manaCost(player, ability))) {
			ActionBar.flash(player, Txt.of("&b-" + Txt.num(manaCost(player, ability)) + " Mana &7(" + ability.name() + ")"), FEEDBACK_TICKS);
		}
		if (!tester && ability.cooldownTicks() > 0) {
			int ticks = castTicks(player, use.item(), ability);
			COOLDOWNS.computeIfAbsent(player.getUUID(), id -> new HashMap<>()).put(key(use.item(), ability), Tasks.tick() + ticks);
			// Shows the sweep on the item in the hotbar; the real cooldown is the one above.
			player.getCooldowns().addCooldown(use.stack(), ticks);
		}
		return true;
	}

	private static void passives() {
		for (ServerPlayer player : Tasks.server().getPlayerList().getPlayers()) {
			fire(player, Trigger.PASSIVE, AbilityContext.NONE);
			Equipment.runSetPassives(player);
		}
	}

	private static String key(CustomItem item, Ability ability) {
		return item.id() + "/" + ability.name();
	}

	private static void listenToCombat() {
		DamageEvents.AFTER_HIT.register((victim, attacker, amount, crit, kind) -> {
			boolean weaponHit = kind == Hit.Kind.MELEE || kind == Hit.Kind.RANGED;

			if (weaponHit && attacker instanceof ServerPlayer player && victim != player && !insideOnHit) {
				insideOnHit = true;
				try {
					fire(player, Trigger.ON_HIT, AbilityContext.entity(victim, amount));
				} finally {
					insideOnHit = false;
				}
			}

			if (victim instanceof ServerPlayer player && attacker instanceof LivingEntity source && source != player) {
				fire(player, Trigger.ON_DAMAGED, AbilityContext.entity(source, amount));
			}
		});
		DamageEvents.MOB_KILLED.register((killer, mob, profile, shares) -> {
			if (killer != null) {
				fire(killer, Trigger.ON_KILL, AbilityContext.entity(mob, 0));
			}
		});
	}

	/** The ability's mana cost for this player, after the pet perks and the reforge that make casting cheaper. */
	private static double manaCost(ServerPlayer player, Ability ability) {
		return Tester.isActive(player) ? 0 : ability.mana() * PetPerks.manaCostFactor(player) * ReforgeEffects.manaCostFactor(player);
	}
}
