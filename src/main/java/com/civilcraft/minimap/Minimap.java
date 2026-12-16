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
		Survey.init();
		Waypoints.init();
		MainMenu.add(26, Icon.of(Items.FILLED_MAP).name("&aMaps &7(/minimap)")
			.lore("&7The corner map, the survey chart", "&7of everywhere you have been,", "&7and your waypoints.", "",
				"&eClick to open"), player -> new MapMenu(player).open());
		Sidebar.addLine(14, Minimap::eventCompass);
		CommandRegistrationCallback.EVENT.register((dispatcher, context, selection) -> {
			for (String cmd : new String[] {"minimap", "map"}) {
				dispatcher.register(Commands.literal(cmd).executes(ctx -> {
					toggleHud(ctx.getSource().getPlayerOrException());
					return 1;
				}).then(Commands.literal("size").executes(ctx -> {
					toggleSize(ctx.getSource().getPlayerOrException());
					return 1;
				})).then(Commands.literal("world").executes(ctx -> {
					toggleChart(ctx.getSource().getPlayerOrException());
					return 1;
				})).then(Commands.literal("zoom").executes(ctx -> {
					zoom(ctx.getSource().getPlayerOrException(), 1, true);
					return 1;
				}).then(Commands.literal("in").executes(ctx -> {
					zoom(ctx.getSource().getPlayerOrException(), -1, false);
					return 1;
				})).then(Commands.literal("out").executes(ctx -> {
					zoom(ctx.getSource().getPlayerOrException(), 1, false);
					return 1;
				}))).then(Commands.literal("waypoints").executes(ctx -> {
					Waypoints.open(ctx.getSource().getPlayerOrException());
					return 1;
				})));
			}
		});
		ServerLifecycleEvents.SERVER_STARTED.register(server -> Tasks.every(UPDATE_PERIOD, Minimap::tick));
		ServerLifecycleEvents.SERVER_STARTED.register(server -> Tasks.every(1, Minimap::hudTick));
		ServerPlayerEvents.LEAVE.register(player -> VIEWERS.remove(player.getUUID()));
		ServerPlayerEvents.LEAVE.register(player -> dropHud(player.getUUID()));
		ServerLifecycleEvents.SERVER_STOPPED.register(server -> VIEWERS.clear());
		ServerLifecycleEvents.SERVER_STOPPED.register(server -> HUDS.clear());
	}

	// ================================= The corner map =================================
	//
	// The map in the top left corner is text. Each square is one character of the civilcraft:minimap font, coloured by the text
	// colour, and the pack's text shader moves every one to its place in the corner (tools/minimap.py). The text rides in the
	// titles of two boss bars of the player's own, whose strips the pack leaves blank: one for the ground, which is long and
	// changes only when the player steps onto another block, and one for the marks on top of it, which is short and changes
	// as often as anyone turns or moves. The old map item still works for anyone who kept one, but nobody is given a new one.

	/** Tiles across and down, and the first character of the fonts. Kept in step with tools/minimap.py. */
	static final int TILES = 80;
	private static final int FIRST_TILE = 0xE000;
	/** The ground is looked at again this often even when the player stands still, for what was built or dug meanwhile. */
	private static final int REDRAW_TICKS = 40;
	private static final int FRAME = 0x0E0F13;
	private static final int RIM = 0xF2B233;
	private static final int UNSEEN = 0x22252D;
	private static final int OUTLINE = 0x101114;
	private static final net.minecraft.network.chat.Style TILE = style("minimap");
	private static final net.minecraft.network.chat.Style BIG_TILE = style("minimap_big");
	/** The survey chart: tiles across and down, its first character and how many blocks a tile covers at each zoom. */
	static final int CHART_TILES = 128;
	private static final int CHART_FIRST = 0xF0000;
	/** UTF-16 units in one piece of a run of tiles: a pair of them is one tile of the chart. */
	private static final int RUN = 8_000;
	static final int[] ZOOMS = {4, 8, 16, 32};
	private static final int CHART_REDRAW_TICKS = 100;
	private static final int CHART_UNSEEN = 0x15171C;
	private static final net.minecraft.network.chat.Style CHART_TILE = style("minimap_world");
	/** Below ground the corner map is a slice at the player's feet: walls, and the floor darker the further down it is. */
	private static final int WALL = 0x16181D;
	private static final int DROP = 0x050506;
	private static final int CAVE_RIM = 0x8A8F99;
	/** Teammates in the order the team lists them, each in a colour of their own. */
	private static final int[] MATES = {0x55FFFF, 0x7DFF7D, 0xFFB061, 0xFF85FF};

	/** A tile is drawn whole by the shader, so the shadow every title gets would only be a second, darker square under it. */
	private static net.minecraft.network.chat.Style style(String font) {
		return net.minecraft.network.chat.Style.EMPTY.withFont(new net.minecraft.network.chat.FontDescription.Resource(com.civilcraft.core.Ids.of(font)))
			.withBold(false).withItalic(false).withoutShadow();
	}

	public static class Prefs {
		/** Whether the corner map is drawn for this player. */
		public boolean hud = true;
		/** Whether a block is two pixels across instead of one. */
		public boolean big;
		/** Whether the survey chart is open over the middle of the screen. */
		public boolean chart;
		/** Which of the zooms the chart is drawn at. */
		public int zoom;
	}

	private static final com.civilcraft.core.player.ProfileKey<Prefs> PREFS = com.civilcraft.core.player.ProfileKey.of("minimap", Prefs.class, Prefs::new);

	private static final class Hud {
		final net.minecraft.server.level.ServerBossEvent ground = bar();
		final net.minecraft.server.level.ServerBossEvent marks = bar();
		final net.minecraft.server.level.ServerBossEvent legend = bar();
		String legendShown = "";
		boolean chart;
		int chartX;
		int chartZ;
		int zoom;
		int[] groundShown = new int[0];
		List<int[]> marksShown = List.of();
		int x = Integer.MIN_VALUE;
		int z;
		Level level;
		boolean big;
		long drawnAt;

		private static net.minecraft.server.level.ServerBossEvent bar() {
			net.minecraft.server.level.ServerBossEvent bar = new net.minecraft.server.level.ServerBossEvent(UUID.randomUUID(), Component.empty(),
				net.minecraft.world.BossEvent.BossBarColor.PINK, net.minecraft.world.BossEvent.BossBarOverlay.PROGRESS);
			bar.setProgress(0);
			return bar;
		}
	}

	private static final Map<UUID, Hud> HUDS = new HashMap<>();

	public static boolean toggleHud(ServerPlayer player) {
		Prefs prefs = com.civilcraft.core.player.Profiles.of(player).get(PREFS);
		prefs.hud = !prefs.hud;
		com.civilcraft.core.player.Profiles.of(player).markDirty();
		Txt.send(player, prefs.hud ? "&aMinimap on. &7It is in the top left corner. &f/minimap &7turns it off and &f/minimap size &7makes it bigger or smaller."
			: "&7Minimap off. &f/minimap &7turns it back on.");
		return prefs.hud;
	}

	public static boolean toggleSize(ServerPlayer player) {
		Prefs prefs = com.civilcraft.core.player.Profiles.of(player).get(PREFS);
		prefs.big = !prefs.big;
		prefs.hud = true;
		com.civilcraft.core.player.Profiles.of(player).markDirty();
		Txt.send(player, prefs.big ? "&aMinimap at double size." : "&aMinimap at normal size.");
		return prefs.big;
	}

	public static boolean toggleChart(ServerPlayer player) {
		Prefs prefs = com.civilcraft.core.player.Profiles.of(player).get(PREFS);
		prefs.chart = !prefs.chart;
		prefs.hud = true;
		com.civilcraft.core.player.Profiles.of(player).markDirty();
		Txt.send(player, prefs.chart ? "&aSurvey chart open. &f/map zoom &7zooms out and &f/map world &7closes it." : "&7Survey chart closed.");
		return prefs.chart;
	}

	/** Steps the chart's zoom by one, round from the widest back to the closest when {@code wrap} is set. Opens the chart. */
	public static void zoom(ServerPlayer player, int step, boolean wrap) {
		Prefs prefs = com.civilcraft.core.player.Profiles.of(player).get(PREFS);
		int next = prefs.zoom + step;
		prefs.zoom = wrap ? Math.floorMod(next, ZOOMS.length) : Math.clamp(next, 0, ZOOMS.length - 1);
		com.civilcraft.core.player.Profiles.of(player).markDirty();
		if (!prefs.chart) {
			toggleChart(player);
		}
		Txt.send(player, "&7Survey chart at &f" + ZOOMS[prefs.zoom] + " &7blocks a square.");
	}

	static Prefs prefs(ServerPlayer player) {
		return com.civilcraft.core.player.Profiles.of(player).get(PREFS);
	}

	private static void dropHud(UUID player) {
		Hud hud = HUDS.remove(player);
		if (hud != null) {
			hud.ground.removeAllPlayers();
			hud.marks.removeAllPlayers();
			hud.legend.removeAllPlayers();
		}
	}

	/** Runs every tick and sends only what changed: the ground when the player is on another block, the marks when one of them moved. */
	private static void hudTick() {
		for (ServerPlayer player : Tasks.server().getPlayerList().getPlayers()) {
			Prefs prefs = com.civilcraft.core.player.Profiles.of(player).get(PREFS);
			if (!prefs.hud) {
				dropHud(player.getUUID());
				continue;
			}
			Hud hud = HUDS.computeIfAbsent(player.getUUID(), id -> new Hud());
			if (!hud.ground.getPlayers().contains(player)) {
				// A player who died or changed worlds is a new object, and the bars have to be given to that one. The
				// ground goes first: the client draws them in the order they came, and the marks belong on top.
				hud.ground.removeAllPlayers();
				hud.marks.removeAllPlayers();
				hud.legend.removeAllPlayers();
				hud.ground.addPlayer(player);
				hud.marks.addPlayer(player);
				hud.groundShown = new int[0];
				hud.marksShown = List.of();
				hud.x = Integer.MIN_VALUE;
				hud.chart = false;
			}
			if (prefs.chart != hud.chart) {
				// The legend is the third bar, so it is given after the other two and taken away when the chart closes.
				hud.chart = prefs.chart;
				hud.groundShown = new int[0];
				hud.marksShown = List.of();
				hud.legendShown = "";
				hud.x = Integer.MIN_VALUE;
				hud.level = null;
				if (prefs.chart) {
					hud.legend.addPlayer(player);
				} else {
					hud.legend.removeAllPlayers();
				}
			}
			if (prefs.chart) {
				chartTick(player, prefs, hud);
				continue;
			}
			net.minecraft.network.chat.Style style = prefs.big ? BIG_TILE : TILE;
			long now = Tasks.tick();
			int x = player.getBlockX();
			int z = player.getBlockZ();
			if (x != hud.x || z != hud.z || player.level() != hud.level || prefs.big != hud.big || now - hud.drawnAt >= REDRAW_TICKS) {
				boolean restyled = prefs.big != hud.big;
				hud.x = x;
				hud.z = z;
				hud.level = player.level();
				hud.big = prefs.big;
				hud.drawnAt = now;
				int[] ground = ground(player);
				if (restyled || !java.util.Arrays.equals(ground, hud.groundShown)) {
					hud.groundShown = ground;
					hud.ground.setName(tiles(ground, style));
				}
				if (restyled) {
					hud.marksShown = List.of();
				}
			}
			List<int[]> marks = marks(player, new View(TILES, x - TILES / 2, z - TILES / 2, 1));
			if (!same(marks, hud.marksShown)) {
				hud.marksShown = marks;
				hud.marks.setName(marked(marks, style, FIRST_TILE));
			}
		}
	}

	private static boolean same(List<int[]> a, List<int[]> b) {
		if (a.size() != b.size()) {
			return false;
		}
		for (int i = 0; i < a.size(); i++) {
			if (!java.util.Arrays.equals(a.get(i), b.get(i))) {
				return false;
			}
		}
		return true;
	}

	/** The picture as text: every tile is its own character, and the tiles of one colour are sent together. */
	static Component tiles(int[] colours, net.minecraft.network.chat.Style style) {
		return tiles(colours, style, FIRST_TILE);
	}

	static Component tiles(int[] colours, net.minecraft.network.chat.Style style, int first) {
		Map<Integer, StringBuilder> byColour = new java.util.LinkedHashMap<>();
		for (int i = 0; i < colours.length; i++) {
			byColour.computeIfAbsent(colours[i], colour -> new StringBuilder()).appendCodePoint(first + i);
		}
		net.minecraft.network.chat.MutableComponent text = Component.empty();
		// A string in a packet holds at most 65535 bytes, and a tile past the first plane takes six, so a long run is sent in pieces.
		byColour.forEach((colour, chars) -> {
			for (int start = 0; start < chars.length(); start += RUN) {
				text.append(Component.literal(chars.substring(start, Math.min(chars.length(), start + RUN))).withStyle(style.withColor(colour)));
			}
		});
		return text;
	}

	/** The marks as text, in the order given, so a later one is drawn over an earlier one. Each is a tile index and a colour. */
	private static Component marked(List<int[]> marks, net.minecraft.network.chat.Style style, int first) {
		net.minecraft.network.chat.MutableComponent text = Component.empty();
		for (int[] mark : marks) {
			text.append(Component.literal(Character.toString(first + mark[0])).withStyle(style.withColor(mark[1])));
		}
		return text;
	}

	/**
	 * One colour for each tile, row by row from the north west, a block to a tile with the player's own block in the middle.
	 * North is up. The ground has the colour a map would give it, lit where it rises towards the north and shaded where it
	 * falls, and a frame goes round it. Grass and flowers are looked through, so a meadow is one green and not a scatter.
	 * Under a roof, in a cave or under a world's ceiling, it is a slice at the player's feet instead.
	 */
	private static int[] ground(ServerPlayer player) {
		ServerLevel level = player.level();
		int half = TILES / 2;
		int west = player.getBlockX() - half;
		int north = player.getBlockZ() - half;
		boolean cave = underground(player);
		int[] colours = new int[TILES * TILES];
		int[] above = new int[TILES];
		java.util.Arrays.fill(above, Integer.MIN_VALUE);
		BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
		net.minecraft.world.level.chunk.LevelChunk chunk = null;
		// One row more than is shown, to the north, so the first row has something to be lit against.
		for (int row = -1; row < TILES; row++) {
			int z = north + row;
			for (int column = 0; column < TILES; column++) {
				int x = west + column;
				if (chunk == null || chunk.getPos().x() != x >> 4 || chunk.getPos().z() != z >> 4) {
					chunk = level.getChunkSource().getChunkNow(x >> 4, z >> 4);
				}
				int y = Integer.MIN_VALUE;
				int colour = UNSEEN;
				if (chunk != null && cave) {
					colour = slice(level, chunk, pos, x, player.getBlockY(), z);
				} else if (chunk != null) {
					y = chunk.getHeight(Heightmap.Types.MOTION_BLOCKING, x & 15, z & 15);
					if (y >= level.getMinY()) {
						MapColor map = chunk.getBlockState(pos.set(x, y, z)).getMapColor(level, pos);
						if (map != MapColor.NONE) {
							int northY = above[column];
							MapColor.Brightness light = northY == Integer.MIN_VALUE || y == northY ? MapColor.Brightness.NORMAL
								: y > northY ? MapColor.Brightness.HIGH : MapColor.Brightness.LOW;
							colour = map.calculateARGBColor(light) & 0xFFFFFF;
						}
					} else {
						y = Integer.MIN_VALUE;
					}
				}
				if (row >= 0) {
					colours[row * TILES + column] = colour;
				}
				above[column] = y;
			}
		}
		frame(colours, TILES, cave ? CAVE_RIM : RIM);
		return colours;
	}

	/** Under a world's ceiling, or with more than four blocks of something over the player's head. Leaves do not count. */
	static boolean underground(ServerPlayer player) {
		ServerLevel level = player.level();
		if (level.dimensionType().hasCeiling()) {
			return true;
		}
		int top = level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, player.getBlockX(), player.getBlockZ()) - 1;
		return top > player.getBlockY() + 4;
	}

	/**
	 * One tile of the slice: a wall where the player could not stand, otherwise the floor under the feet, lit when it is level
	 * with them and darker the further down it lies, and nearly black where it drops away out of reach.
	 */
	private static int slice(ServerLevel level, net.minecraft.world.level.chunk.LevelChunk chunk, BlockPos.MutableBlockPos pos, int x, int feet, int z) {
		BlockState at = chunk.getBlockState(pos.set(x, feet, z));
		BlockState head = chunk.getBlockState(pos.set(x, feet + 1, z));
		if (at.isSolid() && head.isSolid()) {
			return WALL;
		}
		for (int depth = 0; depth < 12; depth++) {
			BlockState floor = chunk.getBlockState(pos.set(x, feet - 1 - depth, z));
			if (floor.isSolid() || !floor.getFluidState().isEmpty()) {
				MapColor map = floor.getMapColor(level, pos);
				if (map == MapColor.NONE) {
					return DROP;
				}
				MapColor.Brightness light = depth == 0 ? MapColor.Brightness.HIGH : depth < 3 ? MapColor.Brightness.NORMAL
					: depth < 6 ? MapColor.Brightness.LOW : MapColor.Brightness.LOWEST;
				return map.calculateARGBColor(light) & 0xFFFFFF;
			}
		}
		return DROP;
	}

	/** A dark edge with a thin line of the rim colour inside it, and a red notch in the middle of the top: north. */
	private static void frame(int[] colours, int tiles, int rim) {
		int half = tiles / 2;
		for (int i = 0; i < tiles; i++) {
			for (int ring = 0; ring < 2; ring++) {
				int tone = ring == 0 ? FRAME : i == 0 || i == tiles - 1 ? FRAME : rim;
				colours[ring * tiles + i] = tone;
				colours[(tiles - 1 - ring) * tiles + i] = tone;
				colours[i * tiles + ring] = tone;
				colours[i * tiles + tiles - 1 - ring] = tone;
			}
		}
		for (int dx = -2; dx <= 1; dx++) {
			colours[half + dx] = 0xE0483C;
			colours[tiles + half + dx] = 0xE0483C;
		}
	}

	// ================================= The survey chart =================================
	//
	// The big map in the middle of the screen is drawn the same way as the corner map, from the civilcraft:minimap_world font,
	// and only from what this player's chip has filed (Survey). It is centred on a chunk corner near the player and moves on
	// once they walk a fifth of the way to its edge, so it is not sent again for every step. A third bar under it carries the
	// legend: the zoom, the team and the nearest waypoints, each with the colour its pin has.

	private static void chartTick(ServerPlayer player, Prefs prefs, Hud hud) {
		int zoom = ZOOMS[Math.clamp(prefs.zoom, 0, ZOOMS.length - 1)];
		int x = player.getBlockX();
		int z = player.getBlockZ();
		int reach = zoom * CHART_TILES / 5;
		long now = Tasks.tick();
		boolean moved = hud.level != player.level() || hud.zoom != zoom || Math.abs(x - hud.chartX) > reach || Math.abs(z - hud.chartZ) > reach;
		if (moved || now - hud.drawnAt >= CHART_REDRAW_TICKS) {
			if (moved) {
				int snap = Math.max(16, zoom);
				hud.chartX = Math.floorDiv(x, snap) * snap;
				hud.chartZ = Math.floorDiv(z, snap) * snap;
				hud.zoom = zoom;
				hud.level = player.level();
			}
			hud.drawnAt = now;
			int[] ground = chartGround(player, hud.chartX, hud.chartZ, zoom);
			if (!java.util.Arrays.equals(ground, hud.groundShown)) {
				hud.groundShown = ground;
				hud.ground.setName(tiles(ground, CHART_TILE, CHART_FIRST));
			}
		}
		int half = CHART_TILES / 2;
		List<int[]> marks = marks(player, new View(CHART_TILES, hud.chartX - half * zoom, hud.chartZ - half * zoom, zoom));
		if (!same(marks, hud.marksShown)) {
			hud.marksShown = marks;
			hud.marks.setName(marked(marks, CHART_TILE, CHART_FIRST));
		}
		Component legend = legend(player, zoom);
		String text = legend.toString();
		if (!text.equals(hud.legendShown)) {
			hud.legendShown = text;
			hud.legend.setName(legend);
		}
	}

	/** The chart's ground: what this player has seen, each tile coloured from the middle of the blocks it covers. */
	static int[] chartGround(ServerPlayer player, int centreX, int centreZ, int zoom) {
		int[] colours = new int[CHART_TILES * CHART_TILES];
		int half = CHART_TILES / 2;
		boolean charted = Survey.charted(player.level());
		String dimension = Survey.key(player.level());
		UUID id = player.getUUID();
		for (int row = 0; row < CHART_TILES; row++) {
			int z = centreZ + (row - half) * zoom + zoom / 2;
			for (int column = 0; column < CHART_TILES; column++) {
				int colour = charted ? Survey.colour(id, dimension, centreX + (column - half) * zoom + zoom / 2, z) : -1;
				colours[row * CHART_TILES + column] = colour < 0 ? CHART_UNSEEN : colour;
			}
		}
		frame(colours, CHART_TILES, RIM);
		return colours;
	}

	private static Component legend(ServerPlayer player, int zoom) {
		net.minecraft.network.chat.MutableComponent line = Txt.of("&6Survey chart &8| &f" + zoom + " &7blocks a square ").copy();
		if (!Survey.charted(player.level())) {
			return line.append(Txt.of("&8| &7nothing to chart under a roof"));
		}
		line.append(swatch(0xFFFFFF)).append(Txt.of("&fyou "));
		List<ServerPlayer> mates = mates(player);
		for (int i = 0; i < mates.size(); i++) {
			line.append(swatch(MATES[i % MATES.length])).append(Txt.of("&f" + mates.get(i).getPlainTextName() + " "));
		}
		List<Waypoints.Mark> marks = new ArrayList<>(Waypoints.shown(player));
		marks.sort(java.util.Comparator.comparingDouble(m -> player.distanceToSqr(m.x + 0.5, player.getY(), m.z + 0.5)));
		for (Waypoints.Mark mark : marks.subList(0, Math.min(6, marks.size()))) {
			long metres = Math.round(Math.sqrt(player.distanceToSqr(mark.x + 0.5, player.getY(), mark.z + 0.5)));
			line.append(swatch(mark.colour)).append(Txt.of("&f" + mark.name + " &7" + metres + "m "));
		}
		return line;
	}

	private static Component swatch(int colour) {
		return Component.literal("\u25A0 ").withStyle(net.minecraft.network.chat.Style.EMPTY.withColor(colour));
	}

	/** The teammates whose place this player is shown, in the world the player is in. */
	private static List<ServerPlayer> mates(ServerPlayer player) {
		List<ServerPlayer> out = new ArrayList<>();
		for (ServerPlayer mate : com.civilcraft.social.Teams.located(player)) {
			if (mate.level() == player.level()) {
				out.add(mate);
			}
		}
		return out;
	}

	/** Where a map is: how many tiles a side, the block at its north west corner and how many blocks a tile covers. */
	record View(int tiles, int west, int north, int scale) {
		int column(double x) {
			return Math.floorDiv((int) Math.floor(x) - west, scale);
		}

		int row(double z) {
			return Math.floorDiv((int) Math.floor(z) - north, scale);
		}
	}

	/** A three by three square with a dark edge. */
	private static final String[] DOT = {".OOO.", "OXXXO", "OXXXO", "OXXXO", ".OOO."};
	/** A small diamond: a teammate. */
	private static final String[] DIAMOND = {"..O..", ".OXO.", "OXXXO", ".OXO.", "..O.."};
	/** A pin standing on its point: a waypoint. The point is the place. */
	private static final String[] PIN = {".OOO.", "OXXXO", "OXXXO", "OXXXO", ".OXO.", "..X.."};
	/** A cross: what holds a copy's way down. */
	private static final String[] CROSS = {"XO.OX", "OXOXO", ".OXO.", "OXOXO", "XO.OX"};
	private static final int COPY_BOSS = 0xFF3A6E;

	/**
	 * A tile for something that may be off the map, pulled in along the line from the player so that it sits on the rim in its
	 * own direction. A plain clamp would slide it along an edge and point the wrong way. {@code half} is half the picture.
	 */
	static int[] toward(View view, int fromColumn, int fromRow, int column, int row, int half) {
		int low = 2 + half, high = view.tiles() - 3 - half;
		double dx = column - fromColumn, dz = row - fromRow, fit = 1;
		if (column < low || column > high) {
			fit = Math.min(fit, ((column < low ? low : high) - fromColumn) / dx);
		}
		if (row < low || row > high) {
			fit = Math.min(fit, ((row < low ? low : high) - fromRow) / dz);
		}
		return new int[] {(int) Math.round(fromColumn + dx * fit), (int) Math.round(fromRow + dz * fit)};
	}

	/**
	 * What is drawn over the ground, bottom first: the Capitol, a boss, open rifts and other pins in the first world,
	 * waystones on the chart, tunnels and fallen packs, waypoints, teammates anywhere, and last the player, a white square with a red nose out in front
	 * the way they face. A mark for something off the map sits on the edge it lies beyond, so it still points the way.
	 */
	private static List<int[]> marks(ServerPlayer player, View view) {
		List<int[]> out = new ArrayList<>();
		boolean chart = view.tiles() == CHART_TILES;
		if (player.level().dimension() == Level.OVERWORLD) {
			BlockPos capitol = Capitol.center();
			sprite(out, view, DOT, view.column(capitol.getX()), view.row(capitol.getZ()), 0xFFD23A);
			WorldEvents.Active boss = WorldEvents.currentActive();
			if (boss != null) {
				sprite(out, view, DOT, view.column(boss.x), view.row(boss.z), 0xFF4040);
			}
			for (Rifts.MapMarker rift : Rifts.activeMarkers()) {
				sprite(out, view, DOT, view.column(rift.x()), view.row(rift.z()), 0xC060FF);
			}
			for (java.util.function.Supplier<List<Marker>> source : MARKERS) {
				for (Marker marker : source.get()) {
					sprite(out, view, DOT, view.column(marker.x()), view.row(marker.z()), 0xFFAA00);
				}
			}
		}
		if (chart) {
			String dimension = player.level().dimension().identifier().toString();
			for (FastTravel.Waystone stone : FastTravel.allWaystones()) {
				int column = view.column(stone.x);
				int row = view.row(stone.z);
				if (dimension.equals(stone.dimension) && column >= 2 && row >= 2 && column < view.tiles() - 2 && row < view.tiles() - 2) {
					out.add(new int[] {row * view.tiles() + column, 0x6FD3FF});
				}
			}
		}
		// Tunnels: violet once they are mended, grey while they are broken. Somebody's own dropped pack is drawn like a waypoint.
		for (com.civilcraft.world.copies.Gates.Pin tunnel : com.civilcraft.world.copies.Gates.pins(player)) {
			sprite(out, view, DOT, view.column(tunnel.x()), view.row(tunnel.z()), tunnel.repaired() ? 0xA87CFF : 0x8A8A94);
		}
		for (net.minecraft.world.phys.Vec3 pack : com.civilcraft.world.copies.FallenPacks.of(player)) {
			sprite(out, view, PIN, view.column(pack.x), view.row(pack.z), 0xE8D8B0);
		}
		net.minecraft.world.phys.Vec3 fell = com.civilcraft.core.death.DeathMarks.of(player);
		if (fell != null) {
			int[] at = toward(view, Math.clamp(view.column(player.getX()), 4, view.tiles() - 5), Math.clamp(view.row(player.getZ()), 4, view.tiles() - 5),
				view.column(fell.x), view.row(fell.z), PIN.length / 2);
			sprite(out, view, PIN, at[0], at[1], 0xE0405A);
		}
		for (Waypoints.Mark mark : Waypoints.shown(player)) {
			sprite(out, view, PIN, view.column(mark.x), view.row(mark.z), mark.colour);
		}
		net.minecraft.world.phys.Vec3 boss = com.civilcraft.world.copies.BossPlaces.marker(player);
		if (boss != null) {
			int[] at = toward(view, Math.clamp(view.column(player.getX()), 4, view.tiles() - 5), Math.clamp(view.row(player.getZ()), 4, view.tiles() - 5),
				view.column(boss.x), view.row(boss.z), CROSS.length / 2);
			sprite(out, view, CROSS, at[0], at[1], COPY_BOSS);
		}
		List<ServerPlayer> mates = mates(player);
		for (int i = 0; i < mates.size(); i++) {
			sprite(out, view, DIAMOND, view.column(mates.get(i).getX()), view.row(mates.get(i).getZ()), MATES[i % MATES.length]);
		}
		int column = Math.clamp(view.column(player.getX()), 4, view.tiles() - 5);
		int row = Math.clamp(view.row(player.getZ()), 4, view.tiles() - 5);
		sprite(out, view, DOT, column, row, 0xFFFFFF);
		// The nose: two tiles out from the middle, in one of eight directions, so a small turn does not redraw it.
		int eighth = Math.floorMod(Math.round(player.getYRot() / 45f), 8);
		int[][] ahead = {{0, 1}, {-1, 1}, {-1, 0}, {-1, -1}, {0, -1}, {1, -1}, {1, 0}, {1, 1}};
		for (int step = 2; step <= 3; step++) {
			out.add(new int[] {(row + ahead[eighth][1] * step) * view.tiles() + column + ahead[eighth][0] * step, 0xFF5555});
		}
		return out;
	}

	/**
	 * Draws a little picture with its anchor on a tile: the middle, or for a pin its point. X is the colour, O a dark edge and a
	 * dot nothing. Kept inside the frame, so one for something off the map sits on the edge it lies beyond.
	 */
	private static void sprite(List<int[]> out, View view, String[] picture, int column, int row, int colour) {
		int wide = picture[0].length();
		int tall = picture.length;
		int anchorX = wide / 2;
		int anchorY = picture == PIN ? tall - 1 : tall / 2;
		column = Math.clamp(column, 2 + anchorX, view.tiles() - 3 - (wide - 1 - anchorX));
		row = Math.clamp(row, 2 + anchorY, view.tiles() - 3 - (tall - 1 - anchorY));
		for (int dy = 0; dy < tall; dy++) {
			for (int dx = 0; dx < wide; dx++) {
				char c = picture[dy].charAt(dx);
				if (c != '.') {
					out.add(new int[] {(row - anchorY + dy) * view.tiles() + column - anchorX + dx, c == 'X' ? colour : OUTLINE});
				}
			}
		}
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
