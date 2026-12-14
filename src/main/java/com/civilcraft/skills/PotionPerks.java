package com.civilcraft.skills;

import com.civilcraft.core.Ids;
import com.civilcraft.core.Tasks;
import com.civilcraft.core.hud.ActionBar;
import com.civilcraft.core.text.Txt;
import com.civilcraft.gather.Alchemy;
import com.civilcraft.gather.Enchanting;
import com.civilcraft.gather.Gathering;
import com.civilcraft.items.enchant.LevelCaps;
import com.civilcraft.mixin.gather.BrewingStandAccessor;
import com.civilcraft.stats.damage.Damage;
import com.civilcraft.stats.damage.Hit;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents;
import net.fabricmc.fabric.api.entity.event.v1.ServerPlayerEvents;
import net.fabricmc.fabric.api.event.Event;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerEntityEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.player.UseBlockCallback;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.AreaEffectCloud;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.projectile.throwableitemprojectile.AbstractThrownPotion;
import net.minecraft.world.inventory.BrewingStandMenu;
import net.minecraft.world.inventory.EnchantmentMenu;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.alchemy.Potion;
import net.minecraft.world.item.alchemy.PotionContents;
import net.minecraft.world.item.alchemy.Potions;
import net.minecraft.world.item.crafting.BrewingInput;
import net.minecraft.world.item.crafting.BrewingRecipe;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.EnchantingTableBlock;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/**
 * Alchemy and Enchanting perks: potion durations and healing, splash and lingering reach, brewing stand speed and
 * bonuses, and the table, anvil and grindstone adjustments. The static methods at the top are called by the mixins.
 */
public final class PotionPerks {
	/** The player taking an item out of a grindstone right now, so the experience it hands out can be raised. */
	public static @Nullable ServerPlayer grindstoneUser;

	private record Stand(ResourceKey<Level> dimension, long pos) {
	}

	private static final int STAND_MEMORY = 256;
	private static final int HOTBAR = 9;
	private static final int HINT_TICKS = 25;
	private static final double SPLASH_DAMAGE_RADIUS = 4;

	/** Who last opened each brewing stand, so the stand can brew for them; remembered for the stands used most recently. */
	private static final Map<Stand, UUID> STAND_USERS = new LinkedHashMap<>(64, 0.75f, true) {
		@Override
		protected boolean removeEldestEntry(Map.Entry<Stand, UUID> eldest) {
			return size() > STAND_MEMORY;
		}
	};
	private static final Map<UUID, BlockPos> TABLES = new HashMap<>();
	private static final Map<UUID, List<ItemStack>> KEPT_POTIONS = new HashMap<>();
	private static final Identifier DEATH_IS_CERTAIN = Ids.of("death_is_certain");
	private static final Map<Item, String> INGREDIENT_HINTS = new HashMap<>();

	private PotionPerks() {
	}

	public static MobEffectInstance scaled(ServerPlayer player, MobEffectInstance effect) {
		// Beacons and conduits refresh their effect constantly and mark it ambient; only real potions are lengthened.
		if (effect.isAmbient() || effect.isInfiniteDuration()) {
			return effect;
		}
		SkillData data = Skills.data(player);
		Holder<MobEffect> type = effect.getEffect();
		double percent = 0;
		if (type.value().isBeneficial()) {
			percent += data.level(Skill.ALCHEMY) * Skill.ALCHEMY.potionDuration;
			percent += data.has(Perk.LONG_BREW) ? Perk.LONG_BREW.value() : 0;
			percent += data.has(Perk.ELIXIR_LORE) ? Perk.ELIXIR_LORE.value() : 0;
		}
		if (data.has(Perk.ANTIDOTE) && (type.value() == MobEffects.POISON.value() || type.value() == MobEffects.WITHER.value())) {
			percent -= Perk.ANTIDOTE.value();
		}
		if (data.has(Perk.FIRE_TONIC) && type.value() == MobEffects.FIRE_RESISTANCE.value()) {
			percent += Perk.FIRE_TONIC.value();
		}
		if (percent == 0) {
			return effect;
		}
		int duration = Math.max(1, (int) Math.round(effect.getDuration() * (1 + percent / 100)));
		return new MobEffectInstance(type, duration, effect.getAmplifier(), false, effect.isVisible(), effect.showIcon());
	}

	/** {@code source} is the player who drank the potion, or the potion entity that was thrown; {@code owner} the player behind it. */
	public static float healed(float amount, @Nullable Entity source, @Nullable Entity owner) {
		if (owner instanceof ServerPlayer player) {
			if (source == player) {
				return amount * (1 + (float) Perks.value(player, Perk.STRONG_BREW) / 100);
			}
			if (source instanceof AbstractThrownPotion) {
				return amount * (1 + (float) Perks.value(player, Perk.FIELD_MEDIC) / 100);
			}
		}
		return amount;
	}

	public static double splashBonus(@Nullable Entity owner) {
		return owner instanceof ServerPlayer player && Perks.has(player, Perk.SPLASH_MASTERY) ? Perk.SPLASH_MASTERY.value() : 0;
	}

	public static void splashed(@Nullable Entity owner, ServerLevel level, Vec3 at) {
		if (owner instanceof ServerPlayer player && Perks.has(player, Perk.VOLATILE)) {
			Damage.area(level, at, SPLASH_DAMAGE_RADIUS + splashBonus(owner), player, Hit.trueDamage(Perk.VOLATILE.value()), target -> target instanceof Enemy);
		}
	}

	public static int bookCombineCost(ServerPlayer player, int cost) {
		return Perks.has(player, Perk.BOOK_BINDER) ? Math.max(1, (int) Math.round(cost * (1 - Perk.BOOK_BINDER.value() / 100))) : cost;
	}

	public static int grindstoneExperience(int amount) {
		ServerPlayer player = grindstoneUser;
		return player != null && Perks.has(player, Perk.GRINDSTONE_GAINS) ? (int) Math.round(amount * (1 + Perk.GRINDSTONE_GAINS.value() / 100)) : amount;
	}

	/** Runs at the end of every brewing stand tick; {@code before} is how long the brew had left when the tick began. */
	public static void brewTicked(ServerLevel level, BlockPos pos, BrewingStandAccessor stand, int before) {
		int now = stand.civilcraft$brewTime();
		if (before == 0 && now == 0 || STAND_USERS.isEmpty()) {
			return;
		}
		UUID id = STAND_USERS.get(new Stand(level.dimension(), pos.asLong()));
		ServerPlayer user = id == null ? null : level.getServer().getPlayerList().getPlayer(id);
		if (user == null) {
			return;
		}
		SkillData data = Skills.data(user);
		// Starting a brew spends one use of the fuel; a lucky pour gives it back.
		if (before == 0 && now > 0 && data.has(Perk.CAREFUL_POUR) && user.getRandom().nextDouble() * 100 < Perk.CAREFUL_POUR.value()) {
			stand.civilcraft$setFuel(stand.civilcraft$fuel() + 1);
		}
		// One extra tick off every tenth tick is 10% faster. Never the last tick, which is the one that finishes the brew.
		if (before > 0 && now > 1 && data.has(Perk.QUICK_BREW) && Tasks.tick() % Math.round(100 / Perk.QUICK_BREW.value()) == 0) {
			stand.civilcraft$setBrewTime(now - 1);
		}
	}

	static void init() {
		UseBlockCallback.EVENT.register((player, level, hand, hit) -> {
			if (player instanceof ServerPlayer serverPlayer) {
				if (level.getBlockState(hit.getBlockPos()).is(Blocks.BREWING_STAND)) {
					STAND_USERS.put(new Stand(level.dimension(), hit.getBlockPos().asLong()), serverPlayer.getUUID());
				} else if (level.getBlockState(hit.getBlockPos()).is(Blocks.ENCHANTING_TABLE)) {
					TABLES.put(serverPlayer.getUUID(), hit.getBlockPos().immutable());
				}
			}
			return InteractionResult.PASS;
		});
		Alchemy.TAKEN.register(PotionPerks::doubleBatch);
		Enchanting.TABLE.register((player, cost, lapis) -> {
			if (!player.hasInfiniteMaterials() && Perks.has(player, Perk.LAPIS_SAVER) && player.getRandom().nextDouble() * 100 < Perk.LAPIS_SAVER.value()
				&& player.containerMenu instanceof EnchantmentMenu menu) {
				menu.getSlot(1).getItem().grow(lapis);
			}
		});
		ServerEntityEvents.ENTITY_LOAD.register((entity, level) -> {
			if (entity instanceof AreaEffectCloud cloud && cloud.tickCount == 0 && cloud.getOwner() instanceof ServerPlayer owner
				&& Perks.has(owner, Perk.LINGERING_MASTERY)) {
				cloud.setDuration((int) (cloud.getDuration() * (1 + Perk.LINGERING_MASTERY.value() / 100)));
			}
		});
		// After everything that may call the death off (a run's recovery, a relic, a rebuild): nothing is taken out for a death that does not happen.
		ServerLivingEntityEvents.ALLOW_DEATH.addPhaseOrdering(Event.DEFAULT_PHASE, DEATH_IS_CERTAIN);
		ServerLivingEntityEvents.ALLOW_DEATH.register(DEATH_IS_CERTAIN, (entity, source, amount) -> {
			if (entity instanceof ServerPlayer player && Perks.has(player, Perk.FIELD_KIT)) {
				keepPotions(player);
			}
			return true;
		});
		ServerPlayerEvents.AFTER_RESPAWN.register((old, player, alive) -> {
			List<ItemStack> kept = KEPT_POTIONS.remove(old.getUUID());
			if (kept != null) {
				kept.forEach(stack -> Gathering.give(player, stack));
			}
		});
		ServerPlayerEvents.LEAVE.register(player -> {
			TABLES.remove(player.getUUID());
			// Left from the death screen: the potions go where the rest of the drops went.
			List<ItemStack> kept = KEPT_POTIONS.remove(player.getUUID());
			if (kept != null) {
				kept.forEach(stack -> player.spawnAtLocation(player.level(), stack));
			}
		});
		ServerLifecycleEvents.SERVER_STARTED.register(server -> {
			INGREDIENT_HINTS.clear();
			Tasks.every(10, PotionPerks::hints);
		});
		ServerLifecycleEvents.SERVER_STOPPED.register(server -> {
			STAND_USERS.clear();
			TABLES.clear();
			KEPT_POTIONS.clear();
		});
	}

	private static void doubleBatch(ServerPlayer player, ItemStack potion) {
		if (Perks.has(player, Perk.DOUBLE_BATCH) && player.getRandom().nextDouble() * 100 < Perk.DOUBLE_BATCH.value()) {
			Alchemy.clearMark(potion);
			Gathering.give(player, potion);
		}
	}

	/** Taken out of the inventory just before death drops everything, and given back after the respawn. */
	private static void keepPotions(ServerPlayer player) {
		List<ItemStack> kept = new ArrayList<>();
		for (int slot = 0; slot < HOTBAR; slot++) {
			ItemStack stack = player.getInventory().getItem(slot);
			if (stack.is(Items.POTION) || stack.is(Items.SPLASH_POTION) || stack.is(Items.LINGERING_POTION)) {
				kept.add(stack.copy());
				player.getInventory().setItem(slot, ItemStack.EMPTY);
			}
		}
		if (!kept.isEmpty()) {
			KEPT_POTIONS.computeIfAbsent(player.getUUID(), id -> new ArrayList<>()).addAll(kept);
		}
	}

	private static void hints() {
		for (ServerPlayer player : Tasks.server().getPlayerList().getPlayers()) {
			SkillData data = Skills.data(player);
			if (data.has(Perk.BREWMASTERS_EYE) && player.containerMenu instanceof BrewingStandMenu stand && stand.getBrewingTicks() > 0) {
				ActionBar.flash(player, Txt.of("&dBrewing &7" + Txt.time((stand.getBrewingTicks() + 19) / 20)), HINT_TICKS);
			} else if (data.has(Perk.SHELF_SENSE) && player.containerMenu instanceof EnchantmentMenu && TABLES.containsKey(player.getUUID())) {
				BlockPos table = TABLES.get(player.getUUID());
				int power = LevelCaps.power(shelves(player.level(), table), LevelCaps.outerShelves(player.level(), table));
				ActionBar.flash(player, Txt.of("&dShelves &7" + power + "/" + (LevelCaps.VANILLA_SHELVES + LevelCaps.OUTER_SHELVES)
					+ " &8(top cost " + 2 * power + ")"), HINT_TICKS);
			} else if (data.has(Perk.INGREDIENT_SENSE)) {
				String hint = hintFor(player.level(), player.getMainHandItem());
				if (hint != null) {
					ActionBar.flash(player, Txt.of("&dMakes &7" + hint), HINT_TICKS);
				}
			}
		}
	}

	private static int shelves(ServerLevel level, BlockPos table) {
		int count = 0;
		for (BlockPos offset : EnchantingTableBlock.BOOKSHELF_OFFSETS) {
			if (EnchantingTableBlock.isValidBookShelf(level, table, offset)) {
				count++;
			}
		}
		return count;
	}

	/** What a brewing ingredient turns plain and awkward potions into, or null if it is not an ingredient. Cached per item. */
	private static @Nullable String hintFor(ServerLevel level, ItemStack ingredient) {
		if (ingredient.isEmpty()) {
			return null;
		}
		String cached = INGREDIENT_HINTS.get(ingredient.getItem());
		if (cached != null) {
			return cached.isEmpty() ? null : cached;
		}
		List<String> results = new ArrayList<>();
		for (Holder<Potion> base : List.of(Potions.WATER, Potions.AWKWARD)) {
			ItemStack bottle = PotionContents.createItemStack(Items.POTION, base);
			BrewingInput input = new BrewingInput(bottle, ingredient);
			Optional<RecipeHolder<BrewingRecipe>> recipe = level.recipeAccess().getRecipeFor(RecipeType.BREWING, input, level);
			recipe.ifPresent(holder -> results.add(holder.value().assemble(input).getHoverName().getString()));
		}
		String hint = String.join(", ", results);
		INGREDIENT_HINTS.put(ingredient.getItem(), hint);
		return hint.isEmpty() ? null : hint;
	}
}
