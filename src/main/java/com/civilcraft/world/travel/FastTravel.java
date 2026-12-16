package com.civilcraft.world.travel;

import com.civilcraft.core.Tasks;
import com.civilcraft.core.combat.CombatTag;
import com.civilcraft.core.data.JsonStore;
import com.civilcraft.core.gui.Icon;
import com.civilcraft.core.gui.MainMenu;
import com.civilcraft.core.gui.Menu;
import com.civilcraft.core.gui.TextInput;
import com.civilcraft.core.player.ProfileKey;
import com.civilcraft.core.player.Profiles;
import com.civilcraft.core.text.Txt;
import com.civilcraft.items.CustomItems;
import com.civilcraft.mobs.Danger;
import com.civilcraft.settlement.Settlement;
import com.civilcraft.settlement.Settlements;
import com.civilcraft.vfx.Billboard;
import com.civilcraft.vfx.Scene;
import com.civilcraft.vfx.Sfx;
import com.civilcraft.vfx.Terrain;
import com.civilcraft.world.capitol.Capitol;
import com.civilcraft.world.protect.Protection;
import com.civilcraft.world.station.Dressing;
import com.civilcraft.world.station.Station;
import com.civilcraft.world.station.StationType;
import com.civilcraft.world.station.StationTypes;
import com.civilcraft.world.station.Stations;
import com.mojang.brigadier.CommandDispatcher;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.fabricmc.fabric.api.entity.event.v1.ServerPlayerEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.player.UseBlockCallback;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/**
 * {@code /spawn} and Fast Travel ({@code /warp}, {@code /travel}): instant warps to the Capitol, your Settlement,
 * your Bed, explored Danger Rings and player-placed Field Waystones.
 */
public final class FastTravel {
	public static final String WAYSTONE_ITEM = "field_waystone";

	public static final class Waystone {
		public String id;
		public String name;
		public UUID owner;
		public String dimension;
		public int x, y, z;
		public boolean shared = true;
	}

	static final class StoreData {
		List<Waystone> waystones = new ArrayList<>();
	}

	static final class PlayerTravel {
		Set<String> discoveredWaystones = new LinkedHashSet<>();
		int highestRing = 0;
	}

	private static final JsonStore<StoreData> STORE = JsonStore.open("waystones.json", StoreData.class, StoreData::new);
	private static final ProfileKey<PlayerTravel> TRAVEL = ProfileKey.of("travel", PlayerTravel.class, PlayerTravel::new);
	private static final Map<UUID, Long> COOLDOWN = new HashMap<>();
	private static final long WARP_COOLDOWN_TICKS = 60;
	private static StationType waystoneStation;

	private FastTravel() {
	}

	public static void init() {
		waystoneStation = StationTypes.register(StationType.of("field_waystone", "&bField Waystone")
			.block(Blocks.LODESTONE)
			.prompt("Fast Travel")
			.dress(FastTravel::dressWaystone)
			.onUse((player, station) -> {
				String id = station.get("waystone");
				if (id != null) {
					discover(player, id);
				}
				openMenu(player);
			})
			.onPickUp((player, station) -> {
				String id = station.get("waystone");
				if (id != null) {
					STORE.get().waystones.removeIf(w -> id.equals(w.id));
					STORE.markDirty();
				}
				var stack = CustomItems.stack(WAYSTONE_ITEM, 1);
				if (!player.getInventory().add(stack)) {
					player.drop(stack, false, net.minecraft.util.Prediction.PREDICTED);
				}
			}));

		UseBlockCallback.EVENT.register((player, level, hand, hit) -> {
			if (!(player instanceof ServerPlayer sp) || !(level instanceof ServerLevel sl) || hand != InteractionHand.MAIN_HAND || sp.isSpectator()) {
				return InteractionResult.PASS;
			}
			if (!WAYSTONE_ITEM.equals(CustomItems.idOf(sp.getMainHandItem()))) {
				return InteractionResult.PASS;
			}
			BlockState clicked = sl.getBlockState(hit.getBlockPos());
			BlockPos target = clicked.canBeReplaced() ? hit.getBlockPos() : hit.getBlockPos().relative(hit.getDirection());
			if (!sl.getBlockState(target).canBeReplaced() || Stations.at(sl, target) != null) {
				Txt.actionBar(sp, "&cNo room to place a Field Waystone there.");
				return InteractionResult.SUCCESS;
			}
			if (!Protection.allow(sp, Protection.Action.PLACE, target)) {
				return InteractionResult.SUCCESS;
			}
			TextInput.ask(sp, "&8Name this Waystone", "Outpost", name -> placeWaystone(sp, sl, target, name));
			return InteractionResult.SUCCESS;
		});

		CommandRegistrationCallback.EVENT.register((dispatcher, context, selection) -> registerCommands(dispatcher));
		Top.init();
		MainMenu.add(25, Icon.of(Items.ENDER_PEARL).name("&bFast Travel").lore("&7Warp to the Capitol, your Settlement,", "&7Waystones and explored Danger Rings."), FastTravel::openMenu);
		ServerLifecycleEvents.SERVER_STARTED.register(server -> Tasks.every(40, FastTravel::scanDiscovery));
		ServerPlayerEvents.LEAVE.register(player -> COOLDOWN.remove(player.getUUID()));
		ServerLifecycleEvents.SERVER_STOPPED.register(server -> COOLDOWN.clear());
	}

	private static void registerCommands(CommandDispatcher<CommandSourceStack> dispatcher) {
		dispatcher.register(Commands.literal("spawn").executes(ctx -> {
			warpToCapitol(ctx.getSource().getPlayerOrException());
			return 1;
		}));
		dispatcher.register(Commands.literal("capitol").executes(ctx -> {
			warpToCapitol(ctx.getSource().getPlayerOrException());
			return 1;
		}));
		for (String alias : new String[] {"warp", "travel", "fasttravel"}) {
			dispatcher.register(Commands.literal(alias).executes(ctx -> {
				openMenu(ctx.getSource().getPlayerOrException());
				return 1;
			}));
		}
	}

	public static List<Waystone> allWaystones() {
		return List.copyOf(STORE.get().waystones);
	}

	public static void warpToCapitol(ServerPlayer player) {
		ServerLevel overworld = Tasks.server().overworld();
		BlockPos c = Capitol.center();
		double y = safeGroundY(overworld, c.getX() + 0.5, c.getZ() + 0.5, c.getY());
		warp(player, overworld, c.getX() + 0.5, y, c.getZ() + 0.5, "&6the Capitol");
	}

	public static void openMenu(ServerPlayer player) {
		new TravelMenu(player).open();
	}

	private static void placeWaystone(ServerPlayer player, ServerLevel level, BlockPos target, String rawName) {
		String name = rawName == null || rawName.isBlank() ? "Waystone" : rawName.trim();
		if (name.length() > 24) {
			name = name.substring(0, 24);
		}
		if (!WAYSTONE_ITEM.equals(CustomItems.idOf(player.getMainHandItem()))) {
			Txt.send(player, "&cKeep the Field Waystone in your hand.");
			return;
		}
		if (!level.getBlockState(target).canBeReplaced() || Stations.at(level, target) != null || !Protection.allow(player, Protection.Action.PLACE, target)) {
			Txt.send(player, "&cCannot place a Waystone there.");
			return;
		}
		player.getMainHandItem().shrink(1);
		Waystone w = new Waystone();
		w.id = UUID.randomUUID().toString().substring(0, 8);
		w.name = name;
		w.owner = player.getUUID();
		w.dimension = level.dimension().identifier().toString();
		w.x = target.getX();
		w.y = target.getY();
		w.z = target.getZ();
		w.shared = true;
		STORE.get().waystones.add(w);
		STORE.markDirty();

		Station station = Stations.place(waystoneStation, level, target, player.getDirection().getOpposite(), player.getUUID());
		station.put("waystone", w.id);
		station.put("name", w.name);
		discover(player, w.id);
		Sfx.burst(level, Vec3.atCenterOf(target).add(0, 1, 0), ParticleTypes.PORTAL, 24, 0.2);
		Sfx.play(level, Vec3.atCenterOf(target), SoundEvents.BEACON_ACTIVATE, 0.8f, 1.4f);
		Txt.send(player, "&bField Waystone &f" + w.name + " &bplaced! Use &f/warp &bto travel here anytime.");
	}

	private static void dressWaystone(Scene host, Station station) {
		Dressing.floatingItem(host, new net.minecraft.world.item.ItemStack(Items.ENDER_EYE), 1.15);
		String name = station.get("name");
		Billboard label = Dressing.label(host, 1.9, List.of(Txt.of("&b&l" + (name != null ? name : "Waystone")), Txt.of("&7Right-click for /warp")));
		host.every(40, () -> Sfx.burst(host.level(), host.pos().add(0, 0.8, 0), ParticleTypes.PORTAL, 4, 0.15));
	}

	private static void scanDiscovery() {
		List<Waystone> list = STORE.get().waystones;
		for (ServerPlayer player : Tasks.server().getPlayerList().getPlayers()) {
			PlayerTravel data = Profiles.of(player).get(TRAVEL);
			if (player.level().dimension() == Level.OVERWORLD) {
				int ringIdx = Danger.ring(Danger.distance(player.level(), player.blockPosition())).index();
				if (ringIdx > data.highestRing) {
					data.highestRing = ringIdx;
					Profiles.of(player).markDirty();
					Txt.actionBar(player, "&bFast Travel unlocked: &f" + Danger.RINGS.get(ringIdx).name() + " &7(/warp)");
				}
			}
			String dim = player.level().dimension().identifier().toString();
			for (Waystone w : list) {
				if (w.shared && dim.equals(w.dimension) && !data.discoveredWaystones.contains(w.id)) {
					double d2 = player.distanceToSqr(w.x + 0.5, w.y + 0.5, w.z + 0.5);
					if (d2 <= 16 * 16) {
						discover(player, w.id);
						Txt.send(player, "&bDiscovered Field Waystone: &f" + w.name + " &7(available in &f/warp&7)");
					}
				}
			}
		}
	}

	private static void discover(ServerPlayer player, String waystoneId) {
		PlayerTravel data = Profiles.of(player).get(TRAVEL);
		if (data.discoveredWaystones.add(waystoneId)) {
			Profiles.of(player).markDirty();
		}
	}

	private static boolean warp(ServerPlayer player, ServerLevel targetLevel, double x, double y, double z, String label) {
		if (CombatTag.refuse(player)) {
			return false;
		}
		// A copy is cut off from home: the only way back is the way in, for admins as well.
		if (com.civilcraft.world.copies.Copies.of(player.level()) != null) {
			Txt.actionBar(player, "&cThe copy holds you. Leave by its way out.");
			return false;
		}
		long now = Tasks.tick();
		Long until = COOLDOWN.get(player.getUUID());
		if (until != null && now < until) {
			Txt.actionBar(player, "&cFast Travel ready in " + Math.max(1, (until - now + 19) / 20) + "s");
			return false;
		}
		COOLDOWN.put(player.getUUID(), now + WARP_COOLDOWN_TICKS);
		Sfx.burst(player.level(), player.position().add(0, 1, 0), ParticleTypes.PORTAL, 18, 0.25);
		player.teleportTo(targetLevel, x, y, z, Set.of(), player.getYRot(), player.getXRot(), true);
		player.resetFallDistance();
		Sfx.play(targetLevel, new Vec3(x, y, z), SoundEvents.ENDERMAN_TELEPORT, 0.9f, 1.15f);
		Sfx.burst(targetLevel, new Vec3(x, y + 1, z), ParticleTypes.PORTAL, 18, 0.25);
		Txt.actionBar(player, "&bWarped to " + label);
		return true;
	}

	private static double safeGroundY(ServerLevel level, double x, double z, int hintY) {
		// If the hint position itself is open air above a solid block (e.g., inside the Capitol rotunda), land right on it!
		BlockPos hint = BlockPos.containing(x, hintY, z);
		if (level.getBlockState(hint).getCollisionShape(level, hint).isEmpty()
			&& level.getBlockState(hint.above()).getCollisionShape(level, hint.above()).isEmpty()
			&& !level.getBlockState(hint.below()).getCollisionShape(level, hint.below()).isEmpty()) {
			return hint.getY();
		}
		double y = Terrain.surface(level, x, z, Math.max(hintY + 8, level.getSeaLevel() + 30), 32, 80, new BlockPos.MutableBlockPos());
		return Double.isNaN(y) ? Math.max(hintY, level.getSeaLevel() + 1) : y;
	}

	private static @Nullable ServerLevel levelOf(String dimId) {
		Identifier id = Identifier.tryParse(dimId);
		if (id == null) {
			return null;
		}
		ResourceKey<Level> key = ResourceKey.create(net.minecraft.core.registries.Registries.DIMENSION, id);
		return Tasks.server().getLevel(key);
	}

	private static final class TravelMenu extends Menu {
		TravelMenu(ServerPlayer player) {
			super(player, "&8Fast Travel (/warp)", 6);
		}

		@Override
		protected void draw() {
			PlayerTravel data = Profiles.of(player).get(TRAVEL);
			// Top primary destinations: Capitol, Settlement, Bed/Respawn
			set(10, Icon.of(Items.BEACON).name("&6The Capitol &7(/spawn)")
				.lore("&7The central hub, shops, stations and Quest Hall.", "&7Cost: &aFree", "", "&aClick to warp"), () -> {
				close();
				warpToCapitol(player);
			});

			Settlement own = Settlements.of(player.getUUID());
			if (own != null && !own.relocating) {
				set(12, Icon.of(Items.LODESTONE).name("&e" + own.name + " &7(Settlement)")
					.lore("&7Return to your Settlement Cornerstone.", "&7Cost: &aFree", "", "&aClick to warp"), () -> {
					ServerLevel lvl = Tasks.server().getLevel(own.dimension);
					if (lvl != null) {
						close();
						double y = safeGroundY(lvl, own.center.getX() + 0.5, own.center.getZ() + 0.5, own.center.getY() + 1);
						warp(player, lvl, own.center.getX() + 0.5, y, own.center.getZ() + 0.5, "&e" + own.name);
					}
				});
			} else {
				locked(12, "Settlement Warp", "&8Join or found a settlement (/claim)", "&8to unlock a free town warp.");
			}

			var respawn = player.getRespawnConfig();
			if (respawn != null && respawn.respawnData() != null) {
				BlockPos bed = respawn.respawnData().pos();
				ServerLevel bedLevel = Tasks.server().getLevel(respawn.respawnData().dimension());
				set(14, Icon.of(Items.BED.red()).name("&dHome Bed / Respawn")
					.lore("&7Coordinates: &f" + bed.getX() + ", " + bed.getY() + ", " + bed.getZ(), "&7Cost: &aFree", "", "&aClick to warp"), () -> {
					if (bedLevel != null) {
						close();
						warp(player, bedLevel, bed.getX() + 0.5, bed.getY() + 0.6, bed.getZ() + 0.5, "&dHome");
					}
				});
			} else {
				set(14, Icon.of(Items.BED.white()).name("&7Home Bed").lore("&8Sleep in a bed to set your home warp."));
			}

			set(16, Icon.of(Items.COMPASS).name("&bField Waystones")
				.lore("&7Craft a &bField Waystone &7(/recipe)", "&7to build your own fast travel network!", "&8Walk near public waystones to discover them."));

			// Row 3: Explored Danger Ring Survey Beacons (the rings past the Capitol Lands), each a little inside its ring
			int[] ringSlots = {20, 21, 22, 23};
			int[] ringDistances = {600, 1600, 3200, 6200};
			for (int i = 0; i < ringSlots.length && i + 1 < Danger.RINGS.size(); i++) {
				int ringIdx = i + 1;
				Danger.Ring ring = Danger.RINGS.get(ringIdx);
				boolean unlocked = data.highestRing >= ringIdx;
				if (unlocked) {
					int dist = ringDistances[i];
					set(ringSlots[i], Icon.of(Items.ENDER_EYE).name("&a" + ring.name() + " &8(Lv " + ring.minLevel() + "-" + ring.maxLevel() + ")")
						.lore("&7Explored wilderness ring beacon.", "&7Distance from Capitol: &f~" + dist + " blocks", "", "&aClick to warp"), () -> {
						ServerLevel ow = Tasks.server().overworld();
						BlockPos c = Capitol.center();
						int tx = c.getX() + dist;
						int tz = c.getZ();
						ow.getChunk(tx >> 4, tz >> 4);
						double ty = safeGroundY(ow, tx + 0.5, tz + 0.5, 80);
						close();
						warp(player, ow, tx + 0.5, ty, tz + 0.5, "&a" + ring.name());
					});
				} else {
					set(ringSlots[i], Icon.gui("locked").name("&8" + ring.name() + " (Locked)")
						.lore("&7Travel into &f" + ring.name() + " &7once on foot", "&7to unlock this fast travel beacon."));
				}
			}

			// Row 4-5: Discovered / Owned Field Waystones
			List<Waystone> visible = STORE.get().waystones.stream()
				.filter(w -> player.getUUID().equals(w.owner) || data.discoveredWaystones.contains(w.id))
				.limit(14)
				.toList();
			int slot = 28;
			for (Waystone w : visible) {
				if (slot % 9 == 8) {
					slot += 2;
				}
				if (slot >= 44) {
					break;
				}
				set(slot++, Icon.of(Items.AMETHYST_CLUSTER).name("&b" + w.name)
					.lore("&7Coords: &f" + w.x + ", " + w.y + ", " + w.z,
						player.getUUID().equals(w.owner) ? "&8Your Field Waystone" : "&8Discovered Waystone",
						"", "&aClick to warp"), () -> {
					ServerLevel lvl = levelOf(w.dimension);
					if (lvl != null) {
						close();
						warp(player, lvl, w.x + 0.5, w.y + 1.0, w.z + 0.5, "&b" + w.name);
					}
				});
			}
		}
	}
}
