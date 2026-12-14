package com.civilcraft.automation;

import com.civilcraft.core.Tasks;
import com.civilcraft.core.data.JsonStore;
import com.civilcraft.core.gui.Icon;
import com.civilcraft.core.gui.Menu;
import com.civilcraft.core.text.Txt;
import com.civilcraft.economy.Coins;
import com.civilcraft.economy.Reason;
import com.civilcraft.items.CustomItems;
import com.civilcraft.mobs.Mobs;
import com.civilcraft.vfx.Billboard;
import com.civilcraft.vfx.Sfx;
import com.civilcraft.world.protect.Protection;
import com.civilcraft.world.station.Dressing;
import com.civilcraft.world.station.Station;
import com.civilcraft.world.station.StationType;
import com.civilcraft.world.station.StationTypes;
import com.civilcraft.world.station.Stations;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.player.UseBlockCallback;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/**
 * Craftable Containment Mob Spawners (Zombie, Skeleton, Spider, Creeper, Enderman, Blaze, Slime, Piglin — Tiers I to V).
 * Spawns leveled mobs when a player is within 24 blocks with a strict active cap (6 mobs/spawner, 4 spawners/player)
 * and tags mobs so they grant strong 60% Combat XP and full drops without causing server lag.
 */
public final class Spawners {
	public enum Kind {
		ZOMBIE("mob_spawner_zombie", "Zombie Spawner", EntityTypes.ZOMBIE, Items.ROTTEN_FLESH),
		SKELETON("mob_spawner_skeleton", "Skeleton Spawner", EntityTypes.SKELETON, Items.BONE),
		SPIDER("mob_spawner_spider", "Spider Spawner", EntityTypes.SPIDER, Items.STRING),
		CREEPER("mob_spawner_creeper", "Creeper Spawner", EntityTypes.CREEPER, Items.GUNPOWDER),
		ENDERMAN("mob_spawner_enderman", "Enderman Spawner", EntityTypes.ENDERMAN, Items.ENDER_PEARL),
		BLAZE("mob_spawner_blaze", "Blaze Spawner", EntityTypes.BLAZE, Items.BLAZE_ROD),
		SLIME("mob_spawner_slime", "Slime Spawner", EntityTypes.SLIME, Items.SLIME_BALL),
		PIGLIN("mob_spawner_piglin", "Piglin Spawner", EntityTypes.PIGLIN, Items.GOLD_INGOT);

		public final String itemId;
		public final String name;
		public final EntityType<? extends Mob> entityType;
		public final Item icon;

		Kind(String itemId, String name, EntityType<? extends Mob> entityType, Item icon) {
			this.itemId = itemId;
			this.name = name;
			this.entityType = entityType;
			this.icon = icon;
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
	private static final int MAX_PER_PLAYER = 4;
	private static final int MAX_NEARBY_MOBS = 6;
	private static final int[] PERIOD_TICKS = {0, 220, 180, 140, 110, 80};
	private static final int[] MOB_LEVEL = {0, 6, 12, 20, 30, 42};
	private static final long[] UPGRADE_COSTS = {0, 0, 15_000, 45_000, 120_000, 300_000};

	public static final class Placed {
		public String id;
		public UUID owner;
		public String kind;
		public String dimension;
		public int x, y, z;
		public int tier = 1;
		public transient long nextSpawnTick;
	}

	static final class StoreData {
		List<Placed> spawners = new ArrayList<>();
	}

	private static final JsonStore<StoreData> STORE = JsonStore.open("spawners.json", StoreData.class, StoreData::new);
	private static StationType stationType;

	private Spawners() {
	}

	public static void init() {
		stationType = StationTypes.register(StationType.of("containment_spawner", "&cMob Spawner")
			.block(Blocks.SPAWNER)
			.prompt("Manage Spawner")
			.dress((host, station) -> {
				Placed p = byId(station.get("spawner"));
				Kind kind = p == null ? Kind.ZOMBIE : kindOf(p);
				Dressing.floatingItem(host, new ItemStack(kind.icon), 1.05);
				Billboard label = Dressing.label(host, 1.85, labelLines(p));
				host.every(40, () -> label.setLines(labelLines(byId(station.get("spawner")))));
			})
			.onUse((player, station) -> {
				Placed p = byId(station.get("spawner"));
				if (p == null || !player.getUUID().equals(p.owner)) {
					Txt.actionBar(player, "&cThis spawner belongs to another player.");
					return;
				}
				new SpawnerMenu(player, p, station).open();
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
				Txt.actionBar(sp, "&cNo room to place a spawner there.");
				return InteractionResult.SUCCESS;
			}
			if (!Protection.allow(sp, Protection.Action.PLACE, target)) {
				return InteractionResult.SUCCESS;
			}
			long owned = STORE.get().spawners.stream().filter(s -> sp.getUUID().equals(s.owner)).count();
			if (owned >= MAX_PER_PLAYER) {
				Txt.actionBar(sp, "&cSpawner cap reached (" + owned + "/" + MAX_PER_PLAYER + ")!");
				return InteractionResult.SUCCESS;
			}
			int tier = Carried.tier(sp.getMainHandItem(), MAX_TIER);
			sp.getMainHandItem().shrink(1);
			Placed p = new Placed();
			p.id = UUID.randomUUID().toString().substring(0, 8);
			p.owner = sp.getUUID();
			p.kind = kind.name();
			p.dimension = sl.dimension().identifier().toString();
			p.x = target.getX();
			p.y = target.getY();
			p.z = target.getZ();
			p.tier = tier;
			STORE.get().spawners.add(p);
			STORE.markDirty();

			Station st = Stations.place(stationType, sl, target, sp.getDirection().getOpposite(), sp.getUUID());
			st.put("spawner", p.id);
			Sfx.play(sl, Vec3.atCenterOf(target), SoundEvents.SPAWNER.placeSound().orElseThrow().value(), 0.8f, 1.0f);
			Txt.send(sp, "&cPlaced &f" + kind.name + " " + Txt.roman(tier) + " &c(" + (owned + 1) + "/" + MAX_PER_PLAYER + ")! Spawns Lv " + MOB_LEVEL[tier] + " mobs for 60% Combat XP.");
			return InteractionResult.SUCCESS;
		});

		ServerLifecycleEvents.SERVER_STARTED.register(server -> Tasks.every(20, Spawners::tick));
	}

	private static void tick() {
		long now = Tasks.tick();
		for (Placed p : STORE.get().spawners) {
			if (now < p.nextSpawnTick) {
				continue;
			}
			int tier = Math.clamp(p.tier, 1, MAX_TIER);
			p.nextSpawnTick = now + PERIOD_TICKS[tier];
			ServerLevel level = levelOf(p.dimension);
			if (level == null || !level.hasChunkAt(p.x, p.z)) {
				continue;
			}
			boolean playerNear = false;
			for (ServerPlayer player : level.players()) {
				if (!player.isSpectator() && player.distanceToSqr(p.x + 0.5, p.y + 0.5, p.z + 0.5) <= 24 * 24) {
					playerNear = true;
					break;
				}
			}
			if (!playerNear) {
				continue;
			}
			// Wide enough that mobs a player leads away from the spawner still count towards its cap.
			AABB box = new AABB(p.x, p.y, p.z, p.x + 1, p.y + 1, p.z + 1).inflate(48);
			int nearby = level.getEntitiesOfClass(Mob.class, box, m -> m.isAlive() && m.entityTags().contains("cc_spawner_" + p.id)).size();
			if (nearby >= MAX_NEARBY_MOBS) {
				continue;
			}
			Kind kind = kindOf(p);
			double ox = (level.getRandom().nextDouble() - 0.5) * 6.0;
			double oz = (level.getRandom().nextDouble() - 0.5) * 6.0;
			Vec3 at = new Vec3(p.x + 0.5 + ox, p.y + 1.0, p.z + 0.5 + oz);
			int mobTier = tier >= 4 && level.getRandom().nextDouble() < 0.25 ? 1 : 0;
			Mob mob = Mobs.spawnConfiguredVanilla(kind.entityType, level, at, MOB_LEVEL[tier], mobTier, 0, 0, 1.0);
			mob.addTag("cc_custom_spawner");
			mob.addTag("cc_spawner_" + p.id);
			Sfx.burst(level, new Vec3(p.x + 0.5, p.y + 0.8, p.z + 0.5), ParticleTypes.FLAME, 6, 0.08);
		}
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

	private static @Nullable Placed byId(@Nullable String id) {
		if (id == null) {
			return null;
		}
		for (Placed p : STORE.get().spawners) {
			if (id.equals(p.id)) {
				return p;
			}
		}
		return null;
	}

	private static void pickup(ServerPlayer player, Station station) {
		Placed p = byId(station.get("spawner"));
		if (p != null) {
			STORE.get().spawners.remove(p);
			STORE.markDirty();
			Kind kind = kindOf(p);
			ItemStack item = Carried.item(kind.itemId, Math.clamp(p.tier, 1, MAX_TIER), 0);
			if (!player.getInventory().add(item)) {
				player.drop(item, false, net.minecraft.util.Prediction.PREDICTED);
			}
		}
	}

	private static @Nullable ServerLevel levelOf(String dimId) {
		Identifier id = Identifier.tryParse(dimId);
		if (id == null) {
			return null;
		}
		ResourceKey<Level> key = ResourceKey.create(net.minecraft.core.registries.Registries.DIMENSION, id);
		return Tasks.server().getLevel(key);
	}

	private static List<net.minecraft.network.chat.Component> labelLines(@Nullable Placed p) {
		if (p == null) {
			return List.of(Txt.of("&cMob Spawner"));
		}
		Kind k = kindOf(p);
		return List.of(Txt.of("&c&l" + k.name + " " + Txt.roman(p.tier)), Txt.of("&7Spawns Lv " + MOB_LEVEL[Math.clamp(p.tier, 1, MAX_TIER)] + " &8| 60% Combat XP"));
	}

	private static final class SpawnerMenu extends Menu {
		private final Placed placed;
		private final Station station;

		SpawnerMenu(ServerPlayer player, Placed placed, Station station) {
			super(player, "&8" + kindOf(placed).name + " " + Txt.roman(placed.tier), 3);
			this.placed = placed;
			this.station = station;
		}

		@Override
		protected void draw() {
			Kind kind = kindOf(placed);
			int tier = Math.clamp(placed.tier, 1, MAX_TIER);
			set(11, Icon.of(kind.icon).name("&c&l" + kind.name + " " + Txt.roman(tier))
				.lore("&7Mob Level: &fLv " + MOB_LEVEL[tier],
					"&7Spawn Interval: &f" + (PERIOD_TICKS[tier] / 20.0) + "s",
					"&7Cap: &f" + MAX_NEARBY_MOBS + " active mobs nearby",
					"&7Combat XP: &a60% full rate &8(vs 10% vanilla)"));

			if (tier < MAX_TIER) {
				long cost = UPGRADE_COSTS[tier + 1];
				set(13, Icon.of(Items.DIAMOND).name("&eUpgrade to Tier " + Txt.roman(tier + 1))
					.lore("&7Mob Level: &fLv " + MOB_LEVEL[tier] + " -> &aLv " + MOB_LEVEL[tier + 1],
						"&7Interval: &f" + (PERIOD_TICKS[tier] / 20.0) + "s -> &a" + (PERIOD_TICKS[tier + 1] / 20.0) + "s",
						"&7Cost: &6" + Txt.num(cost) + " coins", "", "&aClick to upgrade"),
					() -> {
						if (!Coins.take(player.getUUID(), cost, Reason.SHOP_PURCHASE, "Upgrade " + kind.name)) {
							Txt.send(player, "&cYou need &6" + Txt.num(cost) + " coins &cto upgrade.");
							return;
						}
						placed.tier = tier + 1;
						STORE.markDirty();
						Sfx.play(player.level(), player.position(), SoundEvents.PLAYER_LEVELUP, 0.8f, 1.3f);
						Txt.send(player, "&aUpgraded &f" + kind.name + " &ato Tier " + Txt.roman(placed.tier) + "!");
						close();
						new SpawnerMenu(player, placed, station).open();
					});
			} else {
				set(13, Icon.of(Items.EMERALD_BLOCK).name("&aMax Tier Reached"));
			}

			set(15, Icon.of(Items.BARRIER).name("&cPick Up Spawner &7(Free)")
				.lore("&7Returns this spawner to your inventory."), () -> {
				close();
				pickup(player, station);
				Stations.remove(station);
				Txt.send(player, "&aPicked up your " + kind.name + "!");
			});
		}
	}
}
