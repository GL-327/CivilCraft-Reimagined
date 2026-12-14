package com.civilcraft.automation;

import com.civilcraft.core.Tasks;
import com.civilcraft.core.data.JsonStore;
import com.civilcraft.core.gui.Icon;
import com.civilcraft.core.gui.Menu;
import com.civilcraft.core.text.Txt;
import com.civilcraft.economy.Coins;
import com.civilcraft.economy.Reason;
import com.civilcraft.items.CustomItems;
import com.civilcraft.level.PlayerLevels;
import com.civilcraft.skills.Skill;
import com.civilcraft.skills.Skills;
import com.civilcraft.vfx.Billboard;
import com.civilcraft.vfx.Sfx;
import com.civilcraft.world.protect.Protection;
import com.civilcraft.world.station.Station;
import com.civilcraft.world.station.StationType;
import com.civilcraft.world.station.StationTypes;
import com.civilcraft.world.station.Stations;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import net.fabricmc.fabric.api.event.player.UseBlockCallback;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/**
 * Automated Skill Minions (Mining, Farming, Foraging, Fishing, Combat — Tiers I to V).
 * Zero server-tick lag: minions are packet-only Polymer drone stations that compute their generated resources
 * and Skill XP lazily from wall-clock elapsed time (including offline time!) whenever opened or claimed.
 */
public final class Minions {
	public enum Kind {
		MINING("mining_minion", "Mining Minion", Skill.MINING, Items.IRON_PICKAXE,
			new String[] {"minecraft:cobblestone", "minecraft:coal", "minecraft:raw_iron", "minecraft:raw_gold", "minecraft:diamond"},
			new int[] {45, 25, 18, 8, 4}, 6.0),
		FARMING("farming_minion", "Farming Minion", Skill.FARMING, Items.IRON_HOE,
			new String[] {"minecraft:wheat", "minecraft:carrot", "minecraft:potato", "minecraft:sugar_cane", "minecraft:pumpkin"},
			new int[] {35, 25, 20, 12, 8}, 5.5),
		FORAGING("foraging_minion", "Foraging Minion", Skill.FORAGING, Items.IRON_AXE,
			new String[] {"minecraft:oak_log", "minecraft:spruce_log", "minecraft:birch_log", "minecraft:dark_oak_log", "minecraft:apple"},
			new int[] {35, 25, 20, 15, 5}, 6.0),
		FISHING("fishing_minion", "Fishing Minion", Skill.FISHING, Items.FISHING_ROD,
			new String[] {"minecraft:cod", "minecraft:salmon", "minecraft:prismarine_shard", "minecraft:ink_sac", "minecraft:nautilus_shell"},
			new int[] {42, 30, 15, 11, 2}, 7.0),
		COMBAT("combat_minion", "Combat Minion", Skill.COMBAT, Items.IRON_SWORD,
			new String[] {"feral_essence", "tainted_marrow", "chitin_plate", "minecraft:bone", "minecraft:string"},
			new int[] {30, 22, 20, 16, 12}, 7.5);

		public final String itemId;
		public final String name;
		public final Skill skill;
		public final Item icon;
		public final String[] drops;
		public final int[] weights;
		public final double xpPerAction;

		Kind(String itemId, String name, Skill skill, Item icon, String[] drops, int[] weights, double xpPerAction) {
			this.itemId = itemId;
			this.name = name;
			this.skill = skill;
			this.icon = icon;
			this.drops = drops;
			this.weights = weights;
			this.xpPerAction = xpPerAction;
		}

		public static @Nullable Kind byItem(String id) {
			for (Kind k : values()) {
				if (k.itemId.equals(id)) {
					return k;
				}
			}
			return null;
		}
	}

	public static final int MAX_TIER = 5;
	/** The least distance between two minions, in blocks, so their labels do not overlap. */
	public static final int SPACING = 4;
	private static final int[] SECONDS_PER_ACTION = {0, 26, 20, 15, 11, 8};
	private static final int[] STORAGE_CAP = {0, 192, 384, 640, 1024, 1536};
	private static final long[] UPGRADE_COSTS = {0, 0, 8_000, 25_000, 75_000, 200_000};

	public static final class Placed {
		public String id;
		public UUID owner;
		public String kind;
		public int tier = 1;
		public long lastCalcMs;
		public long fuelUntilMs;
		public double bankedXp;
		public Map<String, Integer> stored = new LinkedHashMap<>();
	}

	static final class StoreData {
		List<Placed> minions = new ArrayList<>();
	}

	private static final JsonStore<StoreData> STORE = JsonStore.open("minions.json", StoreData.class, StoreData::new);
	private static StationType stationType;

	private Minions() {
	}

	public static void init() {
		stationType = StationTypes.register(StationType.of("skill_minion", "&aSkill Minion")
			.block(Blocks.CHISELED_STONE_BRICKS)
			.prompt("Manage Minion")
			.dress((host, station) -> {
				Placed p = byId(station.get("minion"));
				Kind kind = p == null ? Kind.MINING : kindOf(p);
				com.civilcraft.world.station.Dressing.floatingItem(host, new ItemStack(kind.icon), 1.05);
				Billboard label = com.civilcraft.world.station.Dressing.label(host, 1.85, labelLines(p));
				host.every(40, () -> {
					Placed now = byId(station.get("minion"));
					label.setLines(labelLines(now));
					Sfx.burst(host.level(), host.pos().add(0, 1.0, 0), ParticleTypes.HAPPY_VILLAGER, 1, 0.05);
				});
			})
			.onUse((player, station) -> {
				Placed p = byId(station.get("minion"));
				if (p == null) {
					Txt.actionBar(player, "&cThis minion is empty.");
					return;
				}
				if (!player.getUUID().equals(p.owner)) {
					Txt.actionBar(player, "&cThis minion belongs to another player.");
					return;
				}
				catchUp(p, System.currentTimeMillis());
				new MinionMenu(player, p, station).open();
			})
			.onPickUp((player, station) -> pickup(player, station)));

		UseBlockCallback.EVENT.register((player, level, hand, hit) -> {
			if (!(player instanceof ServerPlayer sp) || !(level instanceof ServerLevel sl) || hand != InteractionHand.MAIN_HAND || sp.isSpectator()) {
				return InteractionResult.PASS;
			}
			Kind kind = Kind.byItem(CustomItems.idOf(sp.getMainHandItem()));
			if (kind == null) {
				return InteractionResult.PASS;
			}
			BlockState clicked = sl.getBlockState(hit.getBlockPos());
			BlockPos target = clicked.canBeReplaced() ? hit.getBlockPos() : hit.getBlockPos().relative(hit.getDirection());
			if (!sl.getBlockState(target).canBeReplaced() || Stations.at(sl, target) != null) {
				Txt.actionBar(sp, "&cNo room to place a minion there.");
				return InteractionResult.SUCCESS;
			}
			if (!Protection.allow(sp, Protection.Action.PLACE, target)) {
				return InteractionResult.SUCCESS;
			}
			// Two labels side by side run into one another and neither can be read.
			if (Stations.nearest(sl, target, stationType, SPACING - 0.01) != null) {
				Txt.actionBar(sp, "&cToo close to another minion. Leave " + SPACING + " blocks between them.");
				return InteractionResult.SUCCESS;
			}
			int cap = maxMinions(sp);
			long owned = STORE.get().minions.stream().filter(m -> sp.getUUID().equals(m.owner)).count();
			if (owned >= cap) {
				Txt.actionBar(sp, "&cMinion cap reached (" + owned + "/" + cap + ")! Level up to unlock more slots.");
				return InteractionResult.SUCCESS;
			}
			int tier = Carried.tier(sp.getMainHandItem(), MAX_TIER);
			long fuel = Carried.fuelMs(sp.getMainHandItem());
			sp.getMainHandItem().shrink(1);
			Placed placed = new Placed();
			placed.id = UUID.randomUUID().toString().substring(0, 8);
			placed.owner = sp.getUUID();
			placed.kind = kind.name();
			placed.tier = tier;
			placed.lastCalcMs = System.currentTimeMillis();
			placed.fuelUntilMs = fuel > 0 ? placed.lastCalcMs + fuel : 0;
			STORE.get().minions.add(placed);
			STORE.markDirty();

			Station st = Stations.place(stationType, sl, target, sp.getDirection().getOpposite(), sp.getUUID());
			st.put("minion", placed.id);
			Sfx.play(sl, Vec3.atCenterOf(target), SoundEvents.ANVIL.placeSound().orElseThrow().value(), 0.7f, 1.4f);
			Txt.send(sp, "&aPlaced &f" + kind.name + " " + Txt.roman(tier) + " &a(" + (owned + 1) + "/" + cap + ")! Right-click to collect items & " + kind.skill.displayName + " XP.");
			return InteractionResult.SUCCESS;
		});
	}

	public static int maxMinions(ServerPlayer player) {
		return Math.min(8, 4 + PlayerLevels.level(player) / 10);
	}

	/** The kind on file, or the first one when the file names a kind that is not there any more. */
	private static Kind kindOf(Placed placed) {
		for (Kind kind : Kind.values()) {
			if (kind.name().equals(placed.kind)) {
				return kind;
			}
		}
		return Kind.values()[0];
	}

	public static @Nullable Placed byId(@Nullable String id) {
		if (id == null) {
			return null;
		}
		for (Placed m : STORE.get().minions) {
			if (id.equals(m.id)) {
				return m;
			}
		}
		return null;
	}

	/** Lazily computes offline/online production since {@code lastCalcMs}. Pure wall-clock math, zero tick overhead! */
	public static void catchUp(Placed p, long nowMs) {
		if (p.lastCalcMs <= 0 || nowMs <= p.lastCalcMs) {
			p.lastCalcMs = nowMs;
			return;
		}
		Kind kind = kindOf(p);
		int tier = Math.clamp(p.tier, 1, MAX_TIER);
		int cap = STORAGE_CAP[tier];
		int currentTotal = p.stored.values().stream().mapToInt(Integer::intValue).sum();
		if (currentTotal >= cap) {
			p.lastCalcMs = nowMs;
			return;
		}
		long elapsedSec = (nowMs - p.lastCalcMs) / 1000L;
		int cycleSec = SECONDS_PER_ACTION[tier];
		if (elapsedSec < cycleSec) {
			return;
		}
		// Fueled time runs at 2x speed!
		long fueledMs = Math.max(0, Math.min(nowMs, p.fuelUntilMs) - p.lastCalcMs);
		double effectiveSec = elapsedSec + (fueledMs / 1000.0);
		int actions = (int) Math.min(cap - currentTotal, Math.floor(effectiveSec / cycleSec));
		if (actions <= 0) {
			return;
		}
		int totalWeight = 0;
		for (int w : kind.weights) {
			totalWeight += w;
		}
		int remaining = actions;
		for (int i = 0; i < kind.drops.length && remaining > 0; i++) {
			int share = i == kind.drops.length - 1 ? remaining : Math.min(remaining, (int) Math.round(actions * (kind.weights[i] / (double) totalWeight)));
			if (share > 0) {
				p.stored.merge(kind.drops[i], share, Integer::sum);
				remaining -= share;
			}
		}
		p.bankedXp += actions * kind.xpPerAction * (1 + (tier - 1) * 0.2);
		p.lastCalcMs = actions >= cap - currentTotal ? nowMs
			: carriedFrom(p.lastCalcMs, nowMs, p.fuelUntilMs, Math.round((effectiveSec - actions * (double) cycleSec) * 1000));
		STORE.markDirty();
	}

	/**
	 * Where the count starts next time, so that the {@code restMs} of work towards an unfinished cycle is not thrown away
	 * whenever somebody looks. Time with fuel counts twice, so that stretch is gone back over at half length.
	 */
	static long carriedFrom(long lastMs, long nowMs, long fuelUntilMs, long restMs) {
		long plain = Math.clamp(nowMs - fuelUntilMs, 0, nowMs - lastMs);
		long back = restMs <= plain ? restMs : plain + (restMs - plain) / 2;
		return nowMs - Math.clamp(back, 0, nowMs - lastMs);
	}

	private static void pickup(ServerPlayer player, Station station) {
		Placed p = byId(station.get("minion"));
		if (p != null) {
			claimAll(player, p);
			// What the pack had no room for lands at the player's feet. The record goes now, so it is the last chance.
			p.stored.forEach((id, count) -> {
				for (int left = count; left > 0;) {
					ItemStack stack = CustomItems.resolve(id, 1);
					stack.setCount(Math.min(left, stack.getMaxStackSize()));
					left -= stack.getCount();
					player.drop(stack, false, net.minecraft.util.Prediction.PREDICTED);
				}
			});
			p.stored.clear();
			STORE.get().minions.remove(p);
			STORE.markDirty();
			Kind kind = kindOf(p);
			ItemStack item = Carried.item(kind.itemId, Math.clamp(p.tier, 1, MAX_TIER), p.fuelUntilMs - System.currentTimeMillis());
			if (!player.getInventory().add(item)) {
				player.drop(item, false, net.minecraft.util.Prediction.PREDICTED);
			}
		}
	}

	private static void claimAll(ServerPlayer player, Placed p) {
		catchUp(p, System.currentTimeMillis());
		Kind kind = kindOf(p);
		int itemsGiven = 0;
		for (String id : new ArrayList<>(p.stored.keySet())) {
			int count = p.stored.getOrDefault(id, 0);
			if (count <= 0) {
				p.stored.remove(id);
				continue;
			}
			ItemStack proto = CustomItems.resolve(id, 1);
			int given = 0;
			while (given < count) {
				int chunk = Math.min(count - given, proto.getMaxStackSize());
				ItemStack stack = proto.copyWithCount(chunk);
				player.getInventory().add(stack);
				given += chunk - stack.getCount();
				if (!stack.isEmpty()) {
					break;
				}
			}
			itemsGiven += given;
			if (given >= count) {
				p.stored.remove(id);
			} else {
				p.stored.put(id, count - given);
			}
		}
		double xp = p.bankedXp;
		if (xp >= 1) {
			p.bankedXp = 0;
			Skills.addXp(player, kind.skill, xp);
		}
		STORE.markDirty();
		if (itemsGiven > 0 || xp >= 1) {
			Txt.send(player, "&aCollected &f" + itemsGiven + " items" + (xp >= 1 ? " &aand &b+" + Txt.num(Math.round(xp)) + " " + kind.skill.displayName + " XP" : "") + " &afrom your " + kind.name + "!");
			Sfx.play(player.level(), player.position(), SoundEvents.EXPERIENCE_ORB_PICKUP, 0.8f, 1.3f);
		} else {
			Txt.actionBar(player, "&7Nothing ready to collect yet.");
		}
	}

	private static List<net.minecraft.network.chat.Component> labelLines(@Nullable Placed p) {
		if (p == null) {
			return List.of(Txt.of("&7Minion"));
		}
		Kind k = kindOf(p);
		boolean fueled = p.fuelUntilMs > System.currentTimeMillis();
		return List.of(
			Txt.of("&a&l" + k.name + " " + Txt.roman(p.tier)),
			Txt.of(fueled ? "&6⚡ 2x Fueled &8| &7Right-click" : "&7Right-click to collect"));
	}

	private static final class MinionMenu extends Menu {
		private final Placed placed;
		private final Station station;

		MinionMenu(ServerPlayer player, Placed placed, Station station) {
			super(player, "&8" + kindOf(placed).name + " " + Txt.roman(placed.tier), 4);
			this.placed = placed;
			this.station = station;
		}

		@Override
		protected void draw() {
			catchUp(placed, System.currentTimeMillis());
			Kind kind = kindOf(placed);
			int tier = Math.clamp(placed.tier, 1, MAX_TIER);
			int storedCount = placed.stored.values().stream().mapToInt(Integer::intValue).sum();
			long fuelLeftMin = Math.max(0, (placed.fuelUntilMs - System.currentTimeMillis()) / 60_000L);

			set(4, Icon.of(kind.icon).name("&a&l" + kind.name + " " + Txt.roman(tier))
				.lore("&7Skill: &f" + kind.skill.displayName,
					"&7Cycle Speed: &f" + SECONDS_PER_ACTION[tier] + "s" + (fuelLeftMin > 0 ? " &6(2x Fueled: " + fuelLeftMin + "m)" : ""),
					"&7Storage: &f" + storedCount + "&7/&f" + STORAGE_CAP[tier],
					"&7Banked XP: &b+" + Txt.num(Math.round(placed.bankedXp)) + " " + kind.skill.displayName + " XP"));

			// Display stored item icons on row 2
			int slot = 10;
			for (Map.Entry<String, Integer> e : placed.stored.entrySet()) {
				if (slot >= 17) {
					break;
				}
				set(slot++, Icon.of(CustomItems.resolve(e.getKey(), 1)).lore("&7Stored: &f" + Txt.num(e.getValue())));
			}

			// Row 3: Actions
			set(20, Icon.of(Items.HOPPER).name("&aCollect All Items & Skill XP")
				.lore("&7Items: &f" + storedCount, "&7XP: &b+" + Txt.num(Math.round(placed.bankedXp)) + " " + kind.skill.displayName + " XP", "", "&aClick to collect"),
				() -> {
					claimAll(player, placed);
					refresh();
				});

			set(22, Icon.of(Items.COAL).name("&6Add Fuel &7(2x Speed for 60m)")
				.lore("&7Consumes &f8 Coal &7or &f2 Blaze Powder", "&7from your inventory for 1 hour of 2x speed.",
					fuelLeftMin > 0 ? "&aActive: " + fuelLeftMin + " min remaining" : "&7Not currently fueled", "", "&eClick to refuel"),
				() -> {
					if (consumeItem(player, Items.BLAZE_POWDER, 2) || consumeItem(player, Items.COAL, 8)) {
						long base = Math.max(System.currentTimeMillis(), placed.fuelUntilMs);
						placed.fuelUntilMs = base + 3_600_000L;
						STORE.markDirty();
						Sfx.play(player.level(), player.position(), SoundEvents.FIRECHARGE_USE, 0.7f, 1.2f);
						Txt.send(player, "&6Fueled " + kind.name + " for +60 minutes of 2x speed!");
						refresh();
					} else {
						Txt.send(player, "&cCarry 8 Coal or 2 Blaze Powder to fuel this minion.");
					}
				});

			if (tier < MAX_TIER) {
				long cost = UPGRADE_COSTS[tier + 1];
				set(24, Icon.of(Items.DIAMOND).name("&eUpgrade to Tier " + Txt.roman(tier + 1))
					.lore("&7Speed: &f" + SECONDS_PER_ACTION[tier] + "s -> &a" + SECONDS_PER_ACTION[tier + 1] + "s",
						"&7Storage: &f" + STORAGE_CAP[tier] + " -> &a" + STORAGE_CAP[tier + 1],
						"&7Cost: &6" + Txt.num(cost) + " coins", "", "&aClick to upgrade"),
					() -> {
						if (!Coins.take(player.getUUID(), cost, Reason.SHOP_PURCHASE, "Upgrade " + kind.name + " to T" + (tier + 1))) {
							Txt.send(player, "&cYou need &6" + Txt.num(cost) + " coins &cto upgrade.");
							return;
						}
						placed.tier = tier + 1;
						STORE.markDirty();
						Sfx.play(player.level(), player.position(), SoundEvents.PLAYER_LEVELUP, 0.8f, 1.3f);
						Txt.send(player, "&aUpgraded &f" + kind.name + " &ato Tier " + Txt.roman(placed.tier) + "!");
						close();
						new MinionMenu(player, placed, station).open();
					});
			} else {
				set(24, Icon.of(Items.EMERALD_BLOCK).name("&aMax Tier Reached").lore("&7This minion is Tier V."));
			}

			set(31, Icon.of(Items.BARRIER).name("&cPick Up Minion &7(Free)")
				.lore("&7Collects all stored items & XP and", "&7returns the minion to your inventory."),
				() -> {
					close();
					pickup(player, station);
					Stations.remove(station);
					Txt.send(player, "&aPicked up your " + kind.name + "!");
				});
		}

		private static boolean consumeItem(ServerPlayer player, Item item, int need) {
			int have = 0;
			for (int i = 0; i < player.getInventory().getContainerSize(); i++) {
				ItemStack s = player.getInventory().getItem(i);
				if (s.is(item)) {
					have += s.getCount();
				}
			}
			if (have < need) {
				return false;
			}
			int left = need;
			for (int i = 0; i < player.getInventory().getContainerSize() && left > 0; i++) {
				ItemStack s = player.getInventory().getItem(i);
				if (s.is(item)) {
					int take = Math.min(left, s.getCount());
					s.shrink(take);
					left -= take;
				}
			}
			return true;
		}
	}
}
