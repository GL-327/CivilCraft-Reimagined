package com.civilcraft.collections;

import com.civilcraft.core.gui.Icon;
import com.civilcraft.core.gui.MainMenu;
import com.civilcraft.core.player.Pool;
import com.civilcraft.core.player.ProfileKey;
import com.civilcraft.core.player.Profiles;
import com.civilcraft.core.text.Txt;
import com.civilcraft.gather.Fishing;
import com.civilcraft.gather.Gathering;
import com.civilcraft.items.CustomItems;
import com.civilcraft.items.Gates;
import com.civilcraft.items.enchant.EnchantBooks;
import com.civilcraft.items.relic.Relics;
import com.civilcraft.mobs.Loot;
import com.civilcraft.skills.Skill;
import com.civilcraft.skills.Skills;
import com.civilcraft.vfx.Sfx;
import java.util.UUID;
import java.util.function.ToIntFunction;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.fabricmc.fabric.api.loot.v3.LootTableEvents;
import net.minecraft.commands.Commands;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;

/**
 * Counts what players gather: harvest drops, fishing catches and loot from mobs they killed. Picking an item up,
 * trading for it or taking it from a chest never counts, because nothing here listens to those.
 */
public final class Collecting {
	static final ProfileKey<CollectionData> DATA = ProfileKey.of("collections", CollectionData.class, CollectionData::new);

	/** The same table as {@code Skills.collectionTier}; Nether Wart also pays half of it as Alchemy XP. */
	private static final int[] TIER_XP = {250, 1_000, 2_250, 4_000, 6_250, 9_000, 12_250};

	private Collecting() {
	}

	public static void init() {
		Pool.track("Items collected", player -> Pool.sum(player, DATA, data -> data.counts.values().stream().mapToLong(Long::longValue).sum()));
		Gathering.HARVEST.register(harvest -> addAll(harvest.player(), harvest.drops()));
		Fishing.CATCH.register(fish -> addAll(fish.player(), fish.loot()));
		Loot.onDrop(Collecting::add);
		LootTableEvents.MODIFY_DROPS.register((table, context, drops) -> {
			if (context.getOptional(LootContextParams.THIS_ENTITY) instanceof LivingEntity victim && !(victim instanceof Player)
				&& context.getOptional(LootContextParams.LAST_DAMAGE_PLAYER) instanceof ServerPlayer killer) {
				addAll(killer, drops);
			}
		});
		registerGate();
		Relics.setCollectionTiers(Collecting::totalTiers);
		MainMenu.add(40, Icon.of(Items.BOOKSHELF).name("&6Collections").lore("&7Everything you have gathered,", "&7and what it unlocks"), CollectionsMenu::open);
		CommandRegistrationCallback.EVENT.register((dispatcher, context, selection) -> dispatcher.register(Commands.literal("collections")
			.executes(c -> {
				CollectionsMenu.open(c.getSource().getPlayerOrException());
				return 1;
			})));
	}

	static void registerGate() {
		Gates.provider("collection", (player, arg) -> reached(key -> tier(player, key), arg), Collecting::describe);
	}

	public static long count(ServerPlayer player, String key) {
		return count(player.getUUID(), key);
	}

	public static long count(UUID player, String key) {
		return Pool.sum(player, DATA, data -> data.counts.getOrDefault(key, 0L));
	}

	public static int tier(ServerPlayer player, String key) {
		Collection collection = CollectionTable.byKey(key);
		return collection == null ? 0 : collection.tierOf(count(player, key));
	}

	public static int totalTiers(ServerPlayer player) {
		int total = 0;
		for (Collection collection : CollectionTable.all()) {
			total += collection.tierOf(count(player, collection.key()));
		}
		return total;
	}

	/** Counts a gathered stack. Custom items count under their custom id, never under the vanilla item they look like. */
	public static void add(ServerPlayer player, ItemStack stack) {
		String id = CustomItems.idOf(stack);
		if (id != null) {
			add(player, id, stack.getCount());
		}
	}

	public static void addAll(ServerPlayer player, Iterable<ItemStack> stacks) {
		for (ItemStack stack : stacks) {
			add(player, stack);
		}
	}

	public static void add(ServerPlayer player, String itemId, int amount) {
		Collection collection = CollectionTable.byItem(itemId);
		if (collection == null || amount <= 0 || player.isCreative()) {
			return;
		}
		CollectionData data = Profiles.of(player).get(DATA);
		long before = data.counts.getOrDefault(collection.key(), 0L);
		long after = before + amount;
		data.counts.put(collection.key(), after);
		Profiles.of(player).markDirty();
		for (int tier = collection.tierOf(before) + 1; tier <= collection.tierOf(after); tier++) {
			reached(player, collection, tier);
		}
	}

	/** For admins and tests: sets a count outright, paying nothing. */
	public static void set(UUID player, String key, long count) {
		Profiles.of(player).get(DATA).counts.put(key, count);
		Profiles.of(player).markDirty();
	}

	private static void reached(ServerPlayer player, Collection collection, int tier) {
		Skills.collectionTier(player, collection.skill(), tier);
		if (collection.key().equals("nether_wart")) {
			Skills.addXp(player, Skill.ALCHEMY, TIER_XP[tier - 1] * 0.5);
		}
		for (String unlock : collection.unlocksAt(tier)) {
			String[] book = unlock.split(":");
			if (book[0].equals("book")) {
				Gathering.give(player, EnchantBooks.of(book[1], Integer.parseInt(book[2])));
			}
		}
		Txt.title(player, " ", "&7" + collection.name() + " Collection &f" + Txt.roman(tier), 5, 40, 15);
		Sfx.playTo(player, SoundEvents.AMETHYST_BLOCK_CHIME, 0.7f, 0.8f + tier * 0.1f);
	}

	/** {@code arg} is {@code "iron:3"}: the collection key and the tier it must have reached. */
	static boolean reached(ToIntFunction<String> tierOf, String arg) {
		String[] parts = arg.split(":");
		return tierOf.applyAsInt(parts[0]) >= Integer.parseInt(parts[1]);
	}

	static String describe(String arg) {
		String[] parts = arg.split(":");
		Collection collection = CollectionTable.byKey(parts[0]);
		return "Requires " + (collection == null ? parts[0] : collection.name()) + " Collection " + Txt.roman(Integer.parseInt(parts[1]));
	}
}
