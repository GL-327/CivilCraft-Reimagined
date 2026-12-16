package com.civilcraft.world.copies;

import com.civilcraft.core.player.ProfileKey;
import com.civilcraft.core.player.Profiles;
import com.civilcraft.core.text.Txt;
import com.civilcraft.items.Ability;
import com.civilcraft.items.AbilityUse;
import com.civilcraft.items.Abilities;
import com.civilcraft.items.CooldownMath;
import com.civilcraft.items.CustomItem;
import com.civilcraft.items.CustomItems;
import com.civilcraft.items.ItemData;
import com.civilcraft.items.ItemKind;
import com.civilcraft.items.ItemTags;
import com.civilcraft.items.Look;
import com.civilcraft.items.Rarity;
import com.civilcraft.items.Source;
import com.civilcraft.items.Tooltips;
import com.civilcraft.items.Trigger;
import com.civilcraft.items.station.StationItems;
import com.civilcraft.vfx.Sfx;
import java.util.ArrayList;
import java.util.List;
import net.fabricmc.fabric.api.event.player.PlayerBlockBreakEvents;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import org.jspecify.annotations.Nullable;

/**
 * Every copy gives each visitor one fragment of itself: the chip that comes away with the first of its own ore they cut. Taken
 * in, a fragment makes every cooldown of their gear a tenth shorter for good, rounded to whole seconds, and the fragments of
 * different copies compound. One fragment of each copy counts; a second of the same copy is only worth trading. All fragments are one item; the copy is in the stack, so
 * the ones from a copy stack with each other and with nothing else, and trade like any other stack.
 */
public final class Fragments {
	public static final String ID = "copy_fragment";
	static final String COPY_KEY = "copy";

	private static final ProfileKey<Taken> KEY = ProfileKey.of("copy_fragments", Taken.class, Taken::new);

	static final class Taken {
		List<String> copies = new ArrayList<>();
		/** The copies whose fragment this player has taken in. */
		List<String> spent = new ArrayList<>();
	}

	private Fragments() {
	}

	public static void register() {
		CustomItem.of(ID, "Copy Fragment", ItemKind.CONSUMABLE, Rarity.RARE).look(Look.of(Items.AMETHYST_SHARD).model("flat/" + ID).glint())
			.ability(Ability.of("Take In", Trigger.RIGHT_CLICK, "Every item cooldown you have is 10% shorter for good, rounded to whole seconds. One of each copy counts.", Fragments::spend))
			.lore("&7A chip off a copy, still humming the way its place did.")
			.source(Source.EVENT).sell(1_500).register();
		ItemTags.file("Copy sample | Handle with the lid on", ID);
		Tooltips.addSection(Tooltips.LORE + 1, (stack, item, viewer, out) -> {
			Copy copy = item.id().equals(ID) ? copyOf(stack) : null;
			if (copy != null) {
				out.add(Txt.of("&7From copy " + copy.number + ", " + copy.name + ". &8\"" + copy.arrival() + "\""));
			}
		});
	}

	static void init() {
		PlayerBlockBreakEvents.AFTER.register((level, player, pos, state, entity) -> {
			if (player instanceof ServerPlayer digger && level instanceof ServerLevel world) {
				Copy copy = Copies.of(world);
				Copy.Ore ore = copy == null ? null : CopyBlocks.oreOf(state.getBlock());
				if (ore != null && copy.ores().contains(ore)) {
					grant(digger, copy);
				}
			}
		});
	}

	/** What the fragment of a copy is called: its name without a leading "The", then "Fragment". */
	public static String nameOf(String copyName) {
		return (copyName.startsWith("The ") ? copyName.substring(4) : copyName) + " Fragment";
	}

	public static ItemStack stack(Copy copy, int count) {
		ItemStack stack = CustomItems.stack(ID, count);
		ItemData.editExtra(stack, tag -> {
			tag.putString(COPY_KEY, copy.number);
			tag.putString(Tooltips.TITLE_KEY, nameOf(copy.name));
		});
		return stack;
	}

	/** The copy a fragment is from, or null for anything else. */
	public static @Nullable Copy copyOf(ItemStack stack) {
		if (!ID.equals(CustomItems.idOf(stack))) {
			return null;
		}
		String number = ItemData.of(stack).extra().getStringOr(COPY_KEY, "");
		return number.isEmpty() ? null : Copies.byNumber(number);
	}

	/** How many copies' fragments this player has taken in. */
	public static int spent(ServerPlayer player) {
		Taken taken = Profiles.of(player).get(KEY);
		return taken.spent == null ? 0 : taken.spent.size();
	}

	/** Whether this player has had the fragment of the copy. */
	public static boolean has(ServerPlayer player, Copy copy) {
		return Profiles.of(player).get(KEY).copies.contains(copy.number);
	}

	/** Hands over the copy's fragment, once for each player. Returns whether this call did. */
	static boolean grant(ServerPlayer player, Copy copy) {
		Taken taken = Profiles.of(player).get(KEY);
		if (taken.copies.contains(copy.number)) {
			return false;
		}
		taken.copies.add(copy.number);
		Profiles.of(player).markDirty();
		StationItems.give(player, stack(copy, 1));
		Txt.send(player, "&bA chip comes away with the ore. &7" + nameOf(copy.name) + ".");
		Sfx.playTo(player, SoundEvents.AMETHYST_BLOCK_CHIME, 0.8f, 1.2f);
		return true;
	}

	private static boolean spend(AbilityUse use) {
		ServerPlayer player = use.player();
		Copy copy = copyOf(use.stack());
		if (copy == null) {
			return false;
		}
		Taken taken = Profiles.of(player).get(KEY);
		if (taken.spent == null) {
			taken.spent = new ArrayList<>();
		}
		if (taken.spent.contains(copy.number)) {
			Txt.actionBar(player, "&7You have already taken in a fragment of copy " + copy.number + ". Trade this one.");
			return false;
		}
		taken.spent.add(copy.number);
		Profiles.of(player).markDirty();
		if (!player.isCreative()) {
			use.stack().shrink(1);
		}
		int pct = (int) Math.round(100 * (1 - CooldownMath.fragmentFactor(taken.spent.size())));
		Txt.actionBar(player, "&bCooldowns 10% shorter for good &8| &7" + taken.spent.size() + " taken in, " + pct + "% off in all");
		Sfx.playTo(player, SoundEvents.AMETHYST_BLOCK_RESONATE, 0.7f, 1.4f);
		return true;
	}
}
