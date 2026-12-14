package com.civilcraft.items.enchant;

import com.civilcraft.CivilCraft;
import com.civilcraft.core.Ids;
import com.civilcraft.core.Tasks;
import com.civilcraft.core.text.Txt;
import com.civilcraft.economy.Coins;
import com.civilcraft.economy.Reason;
import com.civilcraft.gather.Enchanting;
import com.civilcraft.items.CustomItems;
import com.civilcraft.items.ItemData;
import com.civilcraft.items.Tooltips;
import com.civilcraft.items.station.AnvilState;
import com.civilcraft.items.station.Sessions;
import com.civilcraft.items.station.StationItems;
import com.civilcraft.settlement.Job;
import com.civilcraft.settlement.Settlement;
import com.civilcraft.settlement.Settlements;
import com.civilcraft.skills.Perk;
import com.civilcraft.skills.Perks;
import com.civilcraft.vfx.Billboard;
import com.civilcraft.vfx.FloatingItem;
import com.civilcraft.vfx.Scene;
import com.civilcraft.vfx.Sfx;
import com.civilcraft.world.station.Dressing;
import com.civilcraft.world.station.Station;
import com.civilcraft.world.station.StationType;
import com.civilcraft.world.station.StationTypes;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.minecraft.core.Holder;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.ItemEnchantments;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/**
 * The Enchanting Lectern: place a piece of gear (or a book), right-click with an Enchanted Book to see what it will do and
 * what it costs, right-click again to confirm. The session rules are the Reforge Anvil's: one owner, nothing is lost,
 * an untouched item is handed back, and picking the station up returns what it holds.
 */
public final class EnchantingLectern {
	private static final String ID = "enchanting_lectern";
	private static final double ITEM_HEIGHT = 1.25;
	private static final int PREVIEW_TICKS = 15 * 20;
	private static final int SYNC_TICKS = 5;
	private static final int RITE_TICKS = 34;

	/** A book shown to its owner and waiting for the confirming click. */
	private record Preview(UUID player, String enchant, int level, long fee, long expires) {
	}

	private static final Map<UUID, Preview> PREVIEWS = new HashMap<>();
	private static final Map<UUID, Long> RITE_UNTIL = new HashMap<>();

	private static final class View {
		String signature;
	}

	private EnchantingLectern() {
	}

	static void init() {
		StationTypes.register(StationType.of(ID, "&dEnchanting Lectern")
			.block(Blocks.LECTERN)
			.prompt("Enchant")
			.dress(EnchantingLectern::dress)
			.onUse(EnchantingLectern::use)
			.tick(station -> {
				ServerPlayer owner = Sessions.expiredOwner(station);
				if (owner != null) {
					giveBack(owner, station, load(station));
				}
			})
			.onPickUp((by, station) -> {
				AnvilState state = load(station);
				StationItems.give(Sessions.receiver(state.owner(), by), state.take());
				PREVIEWS.remove(station.id);
				RITE_UNTIL.remove(station.id);
			}));
		ServerLifecycleEvents.SERVER_STOPPED.register(server -> {
			PREVIEWS.clear();
			RITE_UNTIL.clear();
		});
	}

	private static void dress(Scene host, Station station) {
		FloatingItem item = Dressing.floatingItem(host, ItemStack.EMPTY, ITEM_HEIGHT);
		Billboard board = Dressing.label(host, 2.4, lines(station, new AnvilState()));
		View view = new View();
		host.every(SYNC_TICKS, () -> sync(station, view, item, board));
	}

	private static void sync(Station station, View view, FloatingItem item, Billboard board) {
		Preview preview = preview(station);
		String saved = station.get("state");
		String signature = (saved == null ? "" : saved) + (preview == null ? "" : preview.enchant() + preview.level()) + (rite(station) ? "!" : "");
		if (signature.equals(view.signature)) {
			return;
		}
		view.signature = signature;
		AnvilState state;
		try {
			state = AnvilState.fromJson(saved);
		} catch (RuntimeException e) {
			CivilCraft.LOGGER.error("Unreadable enchanting lectern at {}", station.pos, e);
			return;
		}
		item.setItem(state.item());
		board.setLines(lines(station, state));
	}

	private static List<Component> lines(Station station, AnvilState state) {
		List<Component> lines = new ArrayList<>();
		lines.add(Txt.of("&d&lEnchanting Lectern"));
		lines.add(Txt.of("&8Applied Research Bench"));
		if (state.idle()) {
			lines.add(Txt.of("&7Right-click with gear"));
			lines.add(Txt.of("&7or a book to begin"));
			return lines;
		}
		lines.add(Tooltips.name(state.item()));
		if (rite(station)) {
			lines.add(Txt.of("&dThe runes are turning..."));
			return lines;
		}
		Preview preview = preview(station);
		if (preview == null) {
			lines.add(Txt.of("&7Right-click with an Enchanted Book"));
			lines.add(Txt.of("&8Sneak + right-click: take back"));
			return lines;
		}
		lines.add(Txt.of("&9" + Enchants.label(preview.enchant(), preview.level())));
		lines.add(Txt.of(preview.fee() > 0 ? "&7Cost: &6" + Txt.num(preview.fee()) + " coins" : "&7No fee"));
		lines.add(Txt.of("&aRight-click the book again to confirm"));
		return lines;
	}

	private static void use(ServerPlayer player, Station station) {
		AnvilState state = load(station);
		if (state.idle()) {
			place(player, station, state);
		} else if (!player.getUUID().equals(state.owner())) {
			Txt.actionBar(player, "&cIn use by " + Sessions.nameOf(state.owner()));
		} else if (rite(station)) {
			Txt.actionBar(player, "&dThe runes are still turning");
		} else if (player.isShiftKeyDown()) {
			giveBack(player, station, state);
		} else {
			book(player, station, state);
		}
	}

	private static void place(ServerPlayer player, Station station, AnvilState state) {
		ItemStack held = player.getMainHandItem();
		if (held.isEmpty()) {
			Txt.actionBar(player, "&7Hold the item to enchant");
		} else if (StackEnchants.kinds(held).isEmpty() && EnchantBooks.read(held) == null) {
			Txt.actionBar(player, "&cThat cannot be enchanted");
		} else if (state.place(player.getUUID(), held, System.currentTimeMillis())) {
			save(station, state);
			Sfx.play(level(station), station.anchor(), SoundEvents.BOOK_PAGE_TURN.value(), 0.8f, 1.1f);
		}
	}

	/** First click with a book previews it, a second click with the same book confirms. */
	private static void book(ServerPlayer player, Station station, AnvilState state) {
		EnchantBooks.Contents book = EnchantBooks.readHeld(player.getMainHandItem());
		if (book == null) {
			Txt.actionBar(player, "&7Hold an Enchanted Book, or sneak to take the item back");
			return;
		}
		ItemStack target = state.item();
		EnchantBooks.Contents inside = EnchantBooks.read(target);
		int result;
		if (inside != null) {
			result = inside.id().equals(book.id()) && inside.level() == book.level() ? Enchants.combined(book.id(), book.level()) : 0;
			if (result == 0) {
				Txt.actionBar(player, "&cTwo books combine only when they match and the shop sells the next level");
				return;
			}
		} else {
			Enchants.Plan plan = Enchants.plan(StackEnchants.kinds(target), StackEnchants.of(target), book.id(), book.level());
			if (!plan.ok()) {
				Txt.actionBar(player, "&c" + plan.outcome().message);
				return;
			}
			result = plan.level();
		}
		long fee = inside == null && Enchants.get(book.id()).origin() != Enchant.Origin.VANILLA ? fee(station, player, book.level()) : 0;
		Preview shown = preview(station);
		if (shown == null || !shown.player().equals(player.getUUID()) || !shown.enchant().equals(book.id()) || shown.level() != book.level()) {
			PREVIEWS.put(station.id, new Preview(player.getUUID(), book.id(), book.level(), fee, Tasks.tick() + PREVIEW_TICKS));
			state.touch(System.currentTimeMillis());
			save(station, state);
			Txt.actionBar(player, "&7" + (inside != null ? "Combine into " + Enchants.label(book.id(), result) : Enchants.label(book.id(), result)) + (fee > 0 ? " for &6" + Txt.num(fee) : "") + "&7: click again");
			return;
		}
		// Charge what the first click quoted, even if a discount came or went before the second.
		long due = shown.fee();
		if (due > 0 && !Coins.take(player.getUUID(), due, Reason.ENCHANT, "Enchant " + Enchants.label(book.id(), book.level()))) {
			Txt.actionBar(player, "&cYou need " + Txt.num(due) + " coins in your purse");
			return;
		}
		if (inside != null) {
			ItemData.setEnchant(target, book.id(), result);
		} else {
			applyTo(player.level(), target, book.id(), result);
		}
		player.getMainHandItem().shrink(1);
		PREVIEWS.remove(station.id);
		state.touch(System.currentTimeMillis());
		save(station, state);
		RITE_UNTIL.put(station.id, Tasks.tick() + RITE_TICKS);
		rite(level(station), station.anchor(), Enchants.get(book.id()).custom() ? 0xC77DFF : 0x7FD8FF);
		Txt.send(player, "&dLectern &8| &7" + Enchants.label(book.id(), result) + (due > 0 ? " &7for &6" + Txt.num(due) : ""));
		Enchanting.BOOK_APPLIED.invoker().applied(player, book.level());
	}

	/** Puts {@code id} at {@code level} on the stack: custom enchants in the item data, the rest in the enchantments component. */
	static void applyTo(ServerLevel level, ItemStack stack, String id, int value) {
		Enchant enchant = Enchants.get(id);
		if (enchant.custom()) {
			ItemData.setEnchant(stack, id, value);
			return;
		}
		Identifier key = enchant.registry() ? Ids.of(id) : Identifier.withDefaultNamespace(id);
		Holder<Enchantment> holder = level.registryAccess().lookupOrThrow(Registries.ENCHANTMENT)
			.getOrThrow(ResourceKey.create(Registries.ENCHANTMENT, key));
		ItemEnchantments.Mutable enchantments = new ItemEnchantments.Mutable(stack.getOrDefault(DataComponents.ENCHANTMENTS, ItemEnchantments.EMPTY));
		enchantments.set(holder, value);
		stack.set(DataComponents.ENCHANTMENTS, enchantments.toImmutable());
	}

	/** The custom fee less the player's Discount Anvil perk and, in a settlement, its scribes' discount. */
	private static long fee(Station station, ServerPlayer player, int level) {
		double discount = Perks.value(player, Perk.DISCOUNT_ANVIL);
		Settlement settlement = Settlements.ofStation(station);
		if (settlement != null) {
			discount += com.civilcraft.settlement.Perks.total(settlement, Job.SCRIBE);
		}
		return Enchants.fee(level, discount);
	}

	/** Runes spiral in from a wide ring to the item, then a flash and a rising chime. */
	private static void rite(ServerLevel level, Vec3 anchor, int colour) {
		Vec3 spot = anchor.add(0, ITEM_HEIGHT - 0.2, 0);
		Scene scene = Scene.at(level, spot);
		for (int t = 0; t < 24; t += 2) {
			double radius = 1.1 - t * 0.04;
			double height = t * 0.012;
			int step = t;
			scene.at(t, () -> {
				Sfx.circle(level, spot.add(0, height, 0), radius, ParticleTypes.ENCHANT, 14);
				Sfx.circle(level, spot.add(0, -height, 0), radius * 0.8, ParticleTypes.WITCH, 6);
				if (step % 8 == 0) {
					Sfx.play(level, spot, SoundEvents.ENCHANTMENT_TABLE_USE, 0.6f, 1.0f + step * 0.02f);
				}
			});
		}
		scene.at(26, () -> {
			Sfx.burst(level, spot, ParticleTypes.END_ROD, 26, 0.3);
			Sfx.play(level, spot, SoundEvents.BEACON_POWER_SELECT, 0.7f, 1.6f);
			Sfx.risingChime(level, spot, 3, 3, 1.1f);
		});
		scene.lifetime(RITE_TICKS - 2).start();
	}

	private static void giveBack(ServerPlayer player, Station station, AnvilState state) {
		ItemStack item = state.take();
		save(station, state);
		PREVIEWS.remove(station.id);
		StationItems.give(player, item);
		Txt.actionBar(player, "&7Item returned");
	}

	private static @Nullable Preview preview(Station station) {
		Preview preview = PREVIEWS.get(station.id);
		if (preview != null && preview.expires() <= Tasks.tick()) {
			PREVIEWS.remove(station.id);
			return null;
		}
		return preview;
	}

	private static boolean rite(Station station) {
		Long until = RITE_UNTIL.get(station.id);
		return until != null && Tasks.tick() < until;
	}

	private static AnvilState load(Station station) {
		return AnvilState.fromJson(station.get("state"));
	}

	private static void save(Station station, AnvilState state) {
		Sessions.save(station, state.idle() ? "" : state.toJson(), state.owner(), state.touched());
	}

	private static ServerLevel level(Station station) {
		return Tasks.server().getLevel(station.dimension);
	}
}
