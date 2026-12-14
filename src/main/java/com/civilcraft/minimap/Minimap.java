package com.civilcraft.minimap;

import com.civilcraft.core.Tasks;
import com.civilcraft.core.gui.Icon;
import com.civilcraft.core.gui.Lore;
import com.civilcraft.core.gui.MainMenu;
import com.civilcraft.core.hud.Sidebar;
import com.civilcraft.core.text.Txt;
import com.civilcraft.settlement.Settlement;
import com.civilcraft.settlement.Settlements;
import com.civilcraft.world.boss.EventSites;
import com.civilcraft.world.boss.WorldEvents;
import com.civilcraft.world.capitol.Capitol;
import com.civilcraft.world.rift.Rifts;
import com.civilcraft.world.travel.FastTravel;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.fabricmc.fabric.api.entity.event.v1.ServerPlayerEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.minecraft.commands.Commands;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.game.ClientboundMapItemDataPacket;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.ItemLore;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.level.saveddata.maps.MapDecoration;
import net.minecraft.world.level.saveddata.maps.MapDecorationTypes;
import net.minecraft.world.level.saveddata.maps.MapId;
import net.minecraft.world.level.saveddata.maps.MapItemSavedData;
import org.jspecify.annotations.Nullable;

/**
 * Live Tactical Minimap ({@code /minimap}, {@code /map}): gives a packet-rendered filled map (works in main hand
 * or offhand!) showing nearby terrain and live event pins for World Bosses, Open Rifts, the Capitol, Settlements
 * and Waystones, plus a lightweight Sidebar Event Compass line.
 */
public final class Minimap {
	private static final int MAP_ID_BASE = 910_000;
	/** Maps handed out before used a number each, counted up from the base. They still count as minimaps. */
	private static final int MAP_IDS = 10_000;
	private static final int BLOCKS_PER_PIXEL = 4; // 512x512 blocks visible on 128x128 map
	private static final int UPDATE_PERIOD = 10;

	private static final class ViewerState {
		int centerX = Integer.MIN_VALUE;
		int centerZ = Integer.MIN_VALUE;
		byte[] pixels = new byte[128 * 128];
		int nextRow = 128;
		int mapId;
	}

	private static final Map<UUID, ViewerState> VIEWERS = new HashMap<>();

	private Minimap() {
	}

	public static void init() {
		MainMenu.add(26, Icon.of(Items.FILLED_MAP).name("&aTactical Minimap &7(/minimap)")
			.lore("&7Get a live map showing terrain,", "&7World Bosses, Rifts, Settlements", "&7and Waystones! Hold in offhand."), Minimap::giveMap);
		Sidebar.addLine(14, Minimap::eventCompass);
		CommandRegistrationCallback.EVENT.register((dispatcher, context, selection) -> {
			for (String cmd : new String[] {"minimap", "map"}) {
				dispatcher.register(Commands.literal(cmd).executes(ctx -> {
					giveMap(ctx.getSource().getPlayerOrException());
					return 1;
				}));
			}
		});
		ServerLifecycleEvents.SERVER_STARTED.register(server -> Tasks.every(UPDATE_PERIOD, Minimap::tick));
		ServerPlayerEvents.LEAVE.register(player -> VIEWERS.remove(player.getUUID()));
		ServerLifecycleEvents.SERVER_STOPPED.register(server -> VIEWERS.clear());
	}

	public static void giveMap(ServerPlayer player) {
		ViewerState state = stateOf(player);
		// Avoid duplicating if player already carries their minimap.
		for (int i = 0; i < player.getInventory().getContainerSize(); i++) {
			int held = minimapId(player.getInventory().getItem(i));
			if (held != 0) {
				show(state, held);
				Txt.send(player, "&aYou already have your Tactical Minimap! Hold it in your hand or offhand to view live events.");
				sendFrame(player, state, true);
				return;
			}
		}
		ItemStack map = new ItemStack(Items.FILLED_MAP);
		map.set(DataComponents.MAP_ID, new MapId(state.mapId));
		map.set(DataComponents.CUSTOM_NAME, Txt.of("&a&lTactical Minimap"));
		map.set(DataComponents.LORE, new ItemLore(List.of(
			Txt.of("&7Hold in main hand or offhand!"),
			Txt.of("&cRed X &7= World Boss  &5Purple &7= Open Rift"),
			Txt.of("&eYellow &7= Capitol   &aLime &7= Settlements"),
			Txt.of("&bBlue &7= Waystones"))));
		Lore.keepLines(map);
		if (!player.getInventory().add(map)) {
			player.drop(map, false, net.minecraft.util.Prediction.PREDICTED);
		}
		state.centerX = Integer.MIN_VALUE;
		sendFrame(player, state, true);
		Txt.send(player, "&aReceived Tactical Minimap! Put it in your &foffhand &afor a live HUD minimap.");
	}

	private static ViewerState stateOf(ServerPlayer player) {
		return VIEWERS.computeIfAbsent(player.getUUID(), id -> {
			ViewerState s = new ViewerState();
			s.mapId = MAP_ID_BASE;
			return s;
		});
	}

	/**
	 * The map number of a minimap, or 0 for any other item. The picture is sent to one player at a time, so the same number can
	 * be in many packs, and a map keeps working after a log out, a restart or a change of hands.
	 */
	private static int minimapId(ItemStack stack) {
		MapId id = stack.is(Items.FILLED_MAP) ? stack.get(DataComponents.MAP_ID) : null;
		return id != null && id.id() >= MAP_ID_BASE && id.id() < MAP_ID_BASE + MAP_IDS ? id.id() : 0;
	}

	/** Turns the picture to the map with this number. One the client has not been sent yet is drawn from the top. */
	private static void show(ViewerState state, int mapId) {
		if (state.mapId != mapId) {
			state.mapId = mapId;
			state.centerX = Integer.MIN_VALUE;
		}
	}

	private static void tick() {
		for (ServerPlayer player : Tasks.server().getPlayerList().getPlayers()) {
			int held = minimapId(player.getMainHandItem());
			if (held == 0) {
				held = minimapId(player.getOffhandItem());
			}
			if (held == 0) {
				continue;
			}
			ViewerState state = stateOf(player);
			show(state, held);
			sendFrame(player, state, false);
		}
	}

	private static void sendFrame(ServerPlayer player, ViewerState state, boolean forceTerrain) {
		ServerLevel level = player.level();
		int px = player.getBlockX();
		int pz = player.getBlockZ();
		boolean recentered = forceTerrain || Math.abs((long) px - state.centerX) >= 16 || Math.abs((long) pz - state.centerZ) >= 16;
		if (recentered) {
			state.centerX = px;
			state.centerZ = pz;
			state.nextRow = 0;
		}

		// Render terrain incrementally (32 rows per 0.5s update -> full 128x128 refresh in 2s with tiny CPU cost).
		MapItemSavedData.MapPatch patch = null;
		if (state.nextRow < 128) {
			int startRow = state.nextRow;
			int rows = Math.min(32, 128 - startRow);
			byte[] slice = new byte[128 * rows];
			BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
			for (int r = 0; r < rows; r++) {
				int mapZ = startRow + r;
				int wz = state.centerZ + (mapZ - 64) * BLOCKS_PER_PIXEL;
				for (int mapX = 0; mapX < 128; mapX++) {
					int wx = state.centerX + (mapX - 64) * BLOCKS_PER_PIXEL;
					byte color = sampleColor(level, wx, wz, pos);
					state.pixels[mapZ * 128 + mapX] = color;
					slice[r * 128 + mapX] = color;
				}
			}
			state.nextRow = startRow + rows;
			patch = new MapItemSavedData.MapPatch(0, startRow, 128, rows, slice);
		}

		List<MapDecoration> pins = buildPins(player, state);
		player.connection.send(new ClientboundMapItemDataPacket(
			new MapId(state.mapId), (byte) 2, false, Optional.of(pins), Optional.ofNullable(patch)));
	}

	private static byte sampleColor(ServerLevel level, int wx, int wz, BlockPos.MutableBlockPos pos) {
		if (!level.hasChunkAt(wx, wz)) {
			return 0;
		}
		int y = level.getHeight(Heightmap.Types.WORLD_SURFACE, wx, wz) - 1;
		if (y < level.getMinY()) {
			return 0;
		}
		pos.set(wx, y, wz);
		BlockState state = level.getBlockState(pos);
		MapColor mc = state.getMapColor(level, pos);
		if (mc == MapColor.NONE) {
			return 0;
		}
		int shade = (y > 85) ? 2 : (y < 60 ? 0 : 1);
		return mc.getPackedId(MapColor.Brightness.byId(shade));
	}

	/** A spot another feature wants pinned in the overworld, such as a place with a cue on it. */
	public record Marker(double x, double z, String label) {
	}

	private static final List<java.util.function.Supplier<List<Marker>>> MARKERS = new ArrayList<>();

	/** Lets a feature put pins on the map next to the boss and the rifts. The supplier is asked every time the map is drawn. */
	public static void addMarkers(java.util.function.Supplier<List<Marker>> source) {
		MARKERS.add(source);
	}

	private static List<MapDecoration> buildPins(ServerPlayer player, ViewerState state) {
		List<MapDecoration> pins = new ArrayList<>();
		// Player arrow
		byte px = mapCoord(player.getX() - state.centerX);
		byte pz = mapCoord(player.getZ() - state.centerZ);
		byte rot = (byte) (Math.floorMod((int) Math.round(player.getYRot() / 22.5), 16));
		pins.add(new MapDecoration(MapDecorationTypes.PLAYER, px, pz, rot, Optional.empty()));

		if (player.level().dimension() == Level.OVERWORLD) {
			// Capitol pin
			BlockPos cap = Capitol.center();
			pins.add(pin(MapDecorationTypes.YELLOW_BANNER, cap.getX() - state.centerX, cap.getZ() - state.centerZ, "Capitol"));

			// World Boss event pin
			WorldEvents.Active boss = WorldEvents.currentActive();
			if (boss != null) {
				pins.add(pin(MapDecorationTypes.TARGET_X, boss.x - state.centerX, boss.z - state.centerZ, "World Boss"));
			}

			// Active Open Rifts
			for (Rifts.MapMarker r : Rifts.activeMarkers()) {
				pins.add(pin(MapDecorationTypes.PURPLE_BANNER, r.x() - state.centerX, r.z() - state.centerZ, r.label()));
			}

			for (java.util.function.Supplier<List<Marker>> source : MARKERS) {
				for (Marker m : source.get()) {
					pins.add(pin(MapDecorationTypes.TARGET_POINT, m.x() - state.centerX, m.z() - state.centerZ, m.label()));
				}
			}

			// Settlements
			Settlement own = Settlements.of(player.getUUID());
			for (Settlement s : Settlements.all()) {
				if (s.relocating || s.dimension != Level.OVERWORLD) {
					continue;
				}
				var icon = own != null && own.id.equals(s.id) ? MapDecorationTypes.LIME_BANNER : MapDecorationTypes.WHITE_BANNER;
				pins.add(pin(icon, s.center.getX() - state.centerX, s.center.getZ() - state.centerZ, s.name));
			}
		}

		// Waystones in current dimension
		String dim = player.level().dimension().identifier().toString();
		for (FastTravel.Waystone w : FastTravel.allWaystones()) {
			if (dim.equals(w.dimension)) {
				pins.add(pin(MapDecorationTypes.LIGHT_BLUE_BANNER, w.x - state.centerX, w.z - state.centerZ, w.name));
			}
		}
		return pins;
	}

	private static MapDecoration pin(net.minecraft.core.Holder<net.minecraft.world.level.saveddata.maps.MapDecorationType> type,
		double dx, double dz, String name) {
		return new MapDecoration(type, mapCoord(dx), mapCoord(dz), (byte) 8, Optional.of(Component.literal(name)));
	}

	private static byte mapCoord(double blockDelta) {
		// Map decoration coords are -128..127 covering -256..256 blocks (at 4 blocks/pixel -> / 2).
		double scaled = blockDelta / (BLOCKS_PER_PIXEL / 2.0);
		return (byte) Math.clamp(Math.round(scaled), -127, 127);
	}

	private static @Nullable Component eventCompass(ServerPlayer player) {
		if (player.level().dimension() != Level.OVERWORLD) {
			return null;
		}
		WorldEvents.Active boss = WorldEvents.currentActive();
		if (boss != null) {
			double dx = boss.x - player.getX(), dz = boss.z - player.getZ();
			return Txt.of("&cBoss &f" + Math.round(Math.hypot(dx, dz)) + "m &7" + EventSites.compass(dx, dz));
		}
		List<Rifts.MapMarker> rifts = Rifts.activeMarkers();
		if (!rifts.isEmpty()) {
			Rifts.MapMarker nearest = rifts.get(0);
			double best = Double.MAX_VALUE;
			for (Rifts.MapMarker r : rifts) {
				double d = Math.hypot(r.x() - player.getX(), r.z() - player.getZ());
				if (d < best) {
					best = d;
					nearest = r;
				}
			}
			double dx = nearest.x() - player.getX(), dz = nearest.z() - player.getZ();
			return Txt.of("&5Rift &f" + Math.round(best) + "m &7" + EventSites.compass(dx, dz));
		}
		return null;
	}
}
