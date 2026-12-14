package com.civilcraft.items.station;

import com.civilcraft.CivilCraft;
import com.civilcraft.core.Tasks;
import com.civilcraft.core.text.Txt;
import com.civilcraft.economy.Coins;
import com.civilcraft.economy.Reason;
import com.civilcraft.items.CustomItem;
import com.civilcraft.items.CustomItems;
import com.civilcraft.items.ItemData;
import com.civilcraft.items.Rarity;
import com.civilcraft.items.Tooltips;
import com.civilcraft.items.reforge.Reforge;
import com.civilcraft.items.reforge.Reforges;
import com.civilcraft.settlement.Job;
import com.civilcraft.settlement.Settlement;
import com.civilcraft.settlement.Settlements;
import com.civilcraft.skills.Perk;
import com.civilcraft.skills.Perks;
import com.civilcraft.stats.StatMap;
import com.civilcraft.stats.Stat;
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
import java.util.concurrent.ThreadLocalRandom;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.minecraft.core.particles.ColorParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/**
 * The Reforge Anvil: place an item, pay the fee for its rarity and the anvil hammers a random new reforge onto it.
 * The Capitol has one and so may a Village or bigger; a settlement's smiths make the fee cheaper there.
 */
public final class ReforgeAnvil {
	private static final int ROLL_TICKS = 26;
	private static final int SYNC_TICKS = 5;
	private static final double ITEM_HEIGHT = 1.1;

	/** Stations whose hammering is playing, by station id, until this server tick. */
	private static final Map<UUID, Long> ROLLING_UNTIL = new HashMap<>();

	private static final class View {
		String signature;
		boolean rolling;
	}

	private ReforgeAnvil() {
	}

	public static void init() {
		// The settlement type carries the id the tier table unlocks; the Capitol's own is part of the admin kit.
		StationTypes.register(anvil("reforge_anvil").settlements());
		StationTypes.register(anvil("capitol_reforge_anvil"));
		ServerLifecycleEvents.SERVER_STOPPED.register(server -> ROLLING_UNTIL.clear());
	}

	private static StationType anvil(String id) {
		return StationType.of(id, "&6Reforge Anvil")
			.block(Blocks.SMITHING_TABLE)
			.prompt("Reforge")
			.dress(ReforgeAnvil::dress)
			.onUse(ReforgeAnvil::use)
			.tick(station -> {
				ServerPlayer owner = Sessions.expiredOwner(station);
				if (owner != null) {
					giveBack(owner, station, load(station));
				}
			})
			.onPickUp((by, station) -> {
				AnvilState state = load(station);
				StationItems.give(Sessions.receiver(state.owner(), by), state.take());
				ROLLING_UNTIL.remove(station.id);
			});
	}

	private static void dress(Scene host, Station station) {
		FloatingItem item = Dressing.floatingItem(host, ItemStack.EMPTY, ITEM_HEIGHT);
		Billboard board = Dressing.label(host, 2.3, lines(station, new AnvilState(), false));
		View view = new View();
		host.every(SYNC_TICKS, () -> sync(station, view, item, board));
	}

	private static void sync(Station station, View view, FloatingItem item, Billboard board) {
		boolean rolling = rolling(station);
		String saved = station.get("state");
		String signature = (saved == null ? "" : saved) + (rolling ? "!" : "");
		if (signature.equals(view.signature)) {
			return;
		}
		view.signature = signature;
		AnvilState state;
		try {
			state = AnvilState.fromJson(saved);
		} catch (RuntimeException e) {
			CivilCraft.LOGGER.error("Unreadable reforge anvil at {}", station.pos, e);
			return;
		}
		item.setItem(state.item());
		board.setLines(lines(station, state, rolling));
		if (view.rolling && !rolling && !state.item().isEmpty()) {
			item.flash(colourOf(state.item()));
		}
		view.rolling = rolling;
	}

	private static List<Component> lines(Station station, AnvilState state, boolean rolling) {
		List<Component> lines = new ArrayList<>();
		lines.add(Txt.of("&6&lReforge Anvil"));
		lines.add(Txt.of("&8Maintenance"));
		if (state.idle()) {
			lines.add(Txt.of("&7Right-click with a weapon,"));
			lines.add(Txt.of("&7armor, tool or rod"));
			return lines;
		}
		ItemStack stack = state.item();
		lines.add(Tooltips.name(stack));
		if (rolling) {
			lines.add(Txt.of("&eHammering..."));
			return lines;
		}
		Reforge current = Reforges.of(stack);
		lines.add(Txt.of("&7Reforge: " + (current == null ? "&8none" : "&9" + current.name())));
		if (current != null) {
			lines.add(Txt.of("&7" + describe(current, stack)));
		}
		lines.add(Txt.of("&7Cost: &6" + Txt.num(fee(station, state.owner(), stack)) + " coins"));
		lines.add(Txt.of("&aRight-click to roll"));
		lines.add(Txt.of("&8Sneak + right-click: take back"));
		return lines;
	}

	/** "+12 Strength, +12 Crit Damage" or the unique effect. */
	private static String describe(Reforge reforge, ItemStack stack) {
		CustomItem item = CustomItems.of(stack);
		if (item == null) {
			return "";
		}
		Rarity rarity = item.rarity(item.isUpgraded(stack));
		List<String> parts = new ArrayList<>();
		StatMap bonus = reforge.bonus(rarity, item.kind());
		for (Stat stat : Stat.values()) {
			if (bonus.get(stat) != 0) {
				parts.add("+" + stat.format(bonus.get(stat)) + " " + stat.displayName());
			}
		}
		if (reforge.effect() != null && reforge.effect().live()) {
			parts.add(reforge.effectText(rarity));
		}
		return String.join(", ", parts);
	}

	private static void use(ServerPlayer player, Station station) {
		AnvilState state = load(station);
		if (state.idle()) {
			place(player, station, state);
		} else if (!player.getUUID().equals(state.owner())) {
			Txt.actionBar(player, "&cIn use by " + Sessions.nameOf(state.owner()));
		} else if (rolling(station)) {
			Txt.actionBar(player, "&eThe hammer is still swinging");
		} else if (player.isShiftKeyDown()) {
			giveBack(player, station, state);
		} else {
			roll(player, station, state);
		}
	}

	private static void place(ServerPlayer player, Station station, AnvilState state) {
		ItemStack held = player.getMainHandItem();
		if (held.isEmpty()) {
			Txt.actionBar(player, "&7Hold the item to reforge");
		} else if (!Reforges.reforgeable(held)) {
			Txt.actionBar(player, "&cThat cannot be reforged");
		} else if (state.place(player.getUUID(), held, System.currentTimeMillis())) {
			save(station, state);
			Sfx.play(level(station), station.anchor(), SoundEvents.ANVIL.placeSound().orElseThrow().value(), 0.6f, 1.3f);
		}
	}

	private static void roll(ServerPlayer player, Station station, AnvilState state) {
		ItemStack stack = state.item();
		CustomItem item = CustomItems.of(stack);
		Reforge next = item == null ? null : Reforges.roll(item.kind(), ItemData.of(stack).reforge(), ThreadLocalRandom.current());
		if (next == null) {
			Txt.actionBar(player, "&cNothing else fits this item");
			return;
		}
		long fee = fee(station, player.getUUID(), stack);
		if (!Coins.take(player.getUUID(), fee, Reason.REFORGE, "Reforge " + item.name())) {
			Txt.actionBar(player, "&cYou need " + Txt.num(fee) + " coins in your purse");
			return;
		}
		state.apply(next, System.currentTimeMillis());
		save(station, state);
		ROLLING_UNTIL.put(station.id, Tasks.tick() + ROLL_TICKS);
		hammer(level(station), station.anchor(), colourOf(stack));
		Txt.send(player, "&6Anvil &8| &7Reforged: &9" + next.name() + " &7for &6" + Txt.num(fee));
	}

	/** Three strikes with sparks and a rising pitch, then a flash in the item's rarity colour. */
	private static void hammer(ServerLevel level, Vec3 anchor, int colour) {
		Vec3 spot = anchor.add(0, ITEM_HEIGHT - 0.3, 0);
		Scene scene = Scene.at(level, spot);
		for (int strike = 0; strike < 3; strike++) {
			float pitch = 0.9f + 0.15f * strike;
			scene.at(1 + 7 * strike, () -> {
				Sfx.play(level, spot, SoundEvents.ANVIL_USE, 0.8f, pitch);
				Sfx.play(level, spot, SoundEvents.IRON_GOLEM_ATTACK, 0.5f, pitch + 0.3f);
				level.sendParticles(ParticleTypes.ELECTRIC_SPARK, spot.x, spot.y, spot.z, 18, 0.25, 0.15, 0.25, 0.3);
				level.sendParticles(ParticleTypes.LAVA, spot.x, spot.y, spot.z, 3, 0.2, 0.1, 0.2, 0);
			});
		}
		scene.at(22, () -> {
			level.sendParticles(ColorParticleOption.create(ParticleTypes.FLASH, colour), spot.x, spot.y, spot.z, 1, 0, 0, 0, 0);
			Sfx.burst(level, spot, ParticleTypes.END_ROD, 24, 0.25);
			Sfx.play(level, spot, SoundEvents.ANVIL_LAND, 0.6f, 1.4f);
			Sfx.risingChime(level, spot, 3, 3, 1.0f);
		});
		scene.lifetime(ROLL_TICKS - 2).start();
	}

	private static void giveBack(ServerPlayer player, Station station, AnvilState state) {
		ItemStack item = state.take();
		save(station, state);
		StationItems.give(player, item);
		Txt.actionBar(player, "&7Item returned");
	}

	/** The fee for this item's rarity, less the player's Reforger's Friend perk and, in a settlement, its smiths' discount. */
	private static long fee(Station station, @Nullable UUID player, ItemStack stack) {
		CustomItem item = CustomItems.of(stack);
		Rarity rarity = item == null ? Rarity.COMMON : item.rarity(item.isUpgraded(stack));
		double discount = player == null ? 0 : Perks.value(player, Perk.REFORGERS_FRIEND);
		Settlement settlement = Settlements.ofStation(station);
		if (settlement != null) {
			discount += com.civilcraft.settlement.Perks.total(settlement, Job.SMITH);
		}
		return Reforges.fee(rarity, discount);
	}

	private static int colourOf(ItemStack stack) {
		CustomItem item = CustomItems.of(stack);
		return item == null ? 0xFFFFFF : item.rarity(item.isUpgraded(stack)).color();
	}

	private static boolean rolling(Station station) {
		Long until = ROLLING_UNTIL.get(station.id);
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
