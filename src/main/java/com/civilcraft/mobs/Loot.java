package com.civilcraft.mobs;

import com.civilcraft.CivilCraft;
import com.civilcraft.core.text.Txt;
import com.civilcraft.stats.PlayerStats;
import com.civilcraft.stats.Stat;
import com.civilcraft.vfx.Beam;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.Style;
import net.minecraft.network.chat.TextColor;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/**
 * A drop table. Items are named by string id so this package never depends on the items package: custom ids go to
 * the resolver the items package installs with {@link #setCustomItems}, anything else is looked up as a vanilla item.
 * Ids that resolve to nothing are reported once when the server starts. By convention custom ids have no namespace
 * ({@code "feral_essence"}) and vanilla ones are written in full ({@code "minecraft:diamond"}).
 */
public final class Loot {
	/** {@code chance} is 0..1. Rare drops are scaled by Magic Find; {@code announced} ones also get a chat line. */
	public record Drop(String item, int min, int max, double chance, boolean rare, boolean announced) {
	}

	public record Rolled(Drop drop, int count) {
	}

	@FunctionalInterface
	public interface ItemResolver {
		/** A single item for {@code id}, or null if the id is not one of yours. */
		@Nullable ItemStack resolve(String id);
	}

	/** Called with every stack a mob's loot hands to a player, so collections can count what was earned. */
	@FunctionalInterface
	public interface DropListener {
		void dropped(ServerPlayer player, ItemStack stack);
	}

	/** Extra Magic Find a killer has against one particular mob, such as a bestiary bonus. */
	@FunctionalInterface
	public interface KillBonus {
		double magicFind(ServerPlayer killer, LivingEntity mob);
	}

	public static final Loot EMPTY = new Loot(List.of());

	private static final Set<String> KNOWN_IDS = new LinkedHashSet<>();
	private static final int BEAM_TICKS = 100;
	private static ItemResolver customItems = id -> null;
	private static final List<DropListener> DROP_LISTENERS = new ArrayList<>();
	private static final List<KillBonus> KILL_BONUSES = new ArrayList<>();

	private final List<Drop> drops;

	private Loot(List<Drop> drops) {
		this.drops = drops;
	}

	public static Loot of(Drop... drops) {
		for (Drop drop : drops) {
			KNOWN_IDS.add(drop.item());
		}
		return new Loot(List.of(drops));
	}

	/** Builds a dynamic drop table without adding its item ids to the static startup validation set. */
	public static Loot dynamic(Drop... drops) {
		return new Loot(List.of(drops));
	}

	public static Drop drop(String item, int min, int max, double chance) {
		return new Drop(item, min, max, chance, false, false);
	}

	public static Drop rare(String item, double chance) {
		return new Drop(item, 1, 1, chance, true, true);
	}

	/** A percentage drop that Magic Find improves but that is too common to announce (a 35% crafting material). */
	public static Drop scaled(String item, int min, int max, double chance) {
		return new Drop(item, min, max, chance, true, false);
	}

	public static void setCustomItems(ItemResolver resolver) {
		customItems = resolver;
	}

	public static void onDrop(DropListener listener) {
		DROP_LISTENERS.add(listener);
	}

	public static void addKillMagicFind(KillBonus bonus) {
		KILL_BONUSES.add(bonus);
	}

	/** The extra Magic Find {@code killer} has against {@code mob}; 0 without a killer. */
	public static double killMagicFind(@Nullable ServerPlayer killer, LivingEntity mob) {
		double total = 0;
		if (killer != null) {
			for (KillBonus bonus : KILL_BONUSES) {
				total += bonus.magicFind(killer, mob);
			}
		}
		return total;
	}

	public List<Drop> drops() {
		return drops;
	}

	/** A copy of the item for {@code id} with {@code count}, or null if nothing knows that id. */
	public static @Nullable ItemStack resolve(String id, int count) {
		ItemStack custom = customItems.resolve(id);
		if (custom != null && !custom.isEmpty()) {
			return custom.copyWithCount(count);
		}
		Identifier key = Identifier.tryParse(id);
		Item item = key == null ? null : BuiltInRegistries.ITEM.getOptional(key).orElse(null);
		return item == null || item == Items.AIR ? null : new ItemStack(item, count);
	}

	static void reportUnresolved() {
		List<String> missing = new ArrayList<>();
		for (String id : KNOWN_IDS) {
			if (resolve(id, 1) == null) {
				missing.add(id);
			}
		}
		if (!missing.isEmpty()) {
			CivilCraft.LOGGER.warn("Loot tables name items nothing provides: {}", String.join(", ", missing));
		}
	}

	/** Rare chances grow with Magic Find; common drops do not. {@code shareFactor} is 1 outside boss fights. */
	public static double chance(Drop drop, double magicFind, double shareFactor) {
		if (!drop.rare()) {
			return drop.chance();
		}
		return Math.min(1, drop.chance() * (1 + magicFind / 100) * shareFactor);
	}

	/** A boss participant's rare-drop weight: an equal share is 1, from 0.5 for a small helper to 1.5 for a carry. */
	public static double shareFactor(double share, int participants) {
		return Math.clamp(share * Math.max(1, participants), 0.5, 1.5);
	}

	/** The drops that came up, as (drop, count) pairs with count 0 left out. */
	public List<Rolled> roll(RandomSource random, double magicFind, double shareFactor) {
		List<Rolled> out = new ArrayList<>();
		for (Drop drop : drops) {
			if (random.nextDouble() < chance(drop, magicFind, shareFactor)) {
				int count = drop.min() + (drop.max() > drop.min() ? random.nextInt(drop.max() - drop.min() + 1) : 0);
				if (count > 0) {
					out.add(new Rolled(drop, count));
				}
			}
		}
		return out;
	}

	/** Normal mob loot: on the ground for anyone; the killer's Magic Find counts and rare drops are announced to them. */
	public void dropAt(ServerLevel level, Vec3 pos, @Nullable ServerPlayer killer) {
		dropAt(level, pos, killer, 0);
	}

	/** As {@link #dropAt(ServerLevel, Vec3, ServerPlayer)}, with {@code extraMagicFind} on top of the killer's own. */
	public void dropAt(ServerLevel level, Vec3 pos, @Nullable ServerPlayer killer, double extraMagicFind) {
		double magicFind = killer == null ? 0 : PlayerStats.get(killer, Stat.MAGIC_FIND) + extraMagicFind;
		for (Rolled rolled : roll(level.getRandom(), magicFind, 1)) {
			ItemStack stack = resolve(rolled.drop().item(), rolled.count());
			if (stack == null) {
				continue;
			}
			if (killer != null) {
				credit(killer, stack);
			}
			spawn(level, pos, stack, null);
			if (rolled.drop().announced() && killer != null) {
				announce(killer, stack, magicFind);
			}
		}
	}

	/** Boss loot for one participant: dropped where only they can pick it up, with a beam in the item's colour. */
	public void dropFor(ServerPlayer player, ServerLevel level, Vec3 pos, double share, int participants) {
		double magicFind = PlayerStats.get(player, Stat.MAGIC_FIND);
		for (Rolled rolled : roll(level.getRandom(), magicFind, shareFactor(share, participants))) {
			ItemStack stack = resolve(rolled.drop().item(), rolled.count());
			if (stack == null) {
				continue;
			}
			Vec3 at = pos.add(level.getRandom().nextDouble() * 3 - 1.5, 0.5, level.getRandom().nextDouble() * 3 - 1.5);
			credit(player, stack);
			ItemEntity item = spawn(level, at, stack, player);
			item.setExtendedLifetime();
			Beam.sky(level, at, BEAM_TICKS, colour(stack));
			if (rolled.drop().rare()) {
				announce(player, stack, magicFind);
			}
		}
	}

	private static void credit(ServerPlayer player, ItemStack stack) {
		for (DropListener listener : DROP_LISTENERS) {
			listener.dropped(player, stack);
		}
	}

	private static ItemEntity spawn(ServerLevel level, Vec3 pos, ItemStack stack, @Nullable ServerPlayer owner) {
		ItemEntity item = new ItemEntity(level, pos.x, pos.y, pos.z, stack);
		item.setDefaultPickUpDelay();
		if (owner != null) {
			item.setTarget(owner.getUUID());
		}
		level.addFreshEntity(item);
		return item;
	}

	private static void announce(ServerPlayer player, ItemStack stack, double magicFind) {
		Component line = Txt.of("&#e8b04a&lRARE DROP! ").copy().append(stack.getHoverName());
		if (magicFind > 0) {
			line = line.copy().append(Txt.of(" &#c9a0e8(+" + Txt.num(magicFind) + "% ✧ Magic Find)"));
		}
		player.sendSystemMessage(line);
	}

	/** Custom items colour their name by rarity; vanilla ones fall back to their own rarity colour. */
	private static int colour(ItemStack stack) {
		TextColor named = stack.getHoverName().getStyle().getColor();
		if (named != null) {
			return named.getValue();
		}
		TextColor rarity = Style.EMPTY.applyLegacyFormat(stack.getRarity().color()).getColor();
		return rarity == null ? 0xFFFFFF : rarity.getValue();
	}
}
