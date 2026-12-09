package com.civilcraft.settlement;

import com.civilcraft.core.gui.Icon;
import com.civilcraft.core.gui.Layout;
import com.civilcraft.core.gui.Menu;
import com.civilcraft.core.gui.PagedMenu;
import com.civilcraft.core.text.Txt;
import com.civilcraft.settlement.scan.Appeal;
import com.civilcraft.settlement.scan.Cells;
import com.civilcraft.settlement.scan.Reject;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.Items;

/** What each part of the appeal scored, when the last full scan finished, and why some spaces did not count. */
final class AppealMenu extends Menu {
	/** A full rescan can be asked for once an hour per settlement. */
	private static final long RESCAN_COOLDOWN_MILLIS = 3_600_000L;
	private static final Map<String, Long> LAST_RESCAN = new HashMap<>();

	private final Settlement settlement;

	private AppealMenu(ServerPlayer player, Settlement settlement) {
		super(player, "&8Appeal of " + settlement.name, 5);
		this.settlement = settlement;
		autoRefresh(40);
	}

	static void open(ServerPlayer player, Settlement settlement) {
		new AppealMenu(player, settlement).open();
	}

	@Override
	protected void draw() {
		Appeal appeal = Settlements.appealOf(settlement);
		Role role = settlement.role(player.getUUID());
		boolean steward = role != null && role.atLeast(Role.STEWARD);
		// What the score is made of on two rows, then the scan itself.
		int[] parts = Layout.grid(1, 7);
		int[] tools = Layout.row(3, steward ? 3 : 2);
		set(4, Icon.of(Items.EMERALD).name("&eAppeal &f" + Txt.num(appeal.total())).lore(tierLines(appeal)).glint());
		set(parts[0], Icon.of(Items.BED.red()).name("&eRooms &f" + Txt.num(appeal.roomScore()))
			.lore("&7" + appeal.rooms().size() + " of " + Appeal.MAX_ROOMS + " counted",
				"&7Walls on every side, a door, light, space to live in.", "", "&aClick to list them"), () -> RoomsMenu.open(player, settlement));
		set(parts[1], Icon.of(Items.DIRT_PATH).name("&eRoads &f" + appeal.roads()).lore("&7Path and stone brick roads: 1 per " + Appeal.ROAD_BLOCKS_PER_POINT + " blocks, up to " + Appeal.MAX_ROADS));
		set(parts[2], Icon.of(Items.WHEAT).name("&eFarms &f" + appeal.farms()).lore("&7" + Appeal.PER_PLOT + " per field of " + Appeal.FARM_CROPS_PER_PLOT + " crops, up to " + Appeal.MAX_FARMS));
		set(parts[3], Icon.of(Items.HAY_BLOCK).name("&ePens &f" + appeal.pens()).lore("&7" + Appeal.PER_PEN + " per fenced pen of 4+ animals, up to " + Appeal.MAX_PENS));
		set(parts[4], Icon.of(Items.BELL).name("&eBell &f" + appeal.bell()).lore("&7" + Appeal.BELL_SCORE + " for a bell in the claim"));
		set(parts[5], Icon.of(Items.LANTERN).name("&eLighting &f" + appeal.light()).lore("&7Up to " + Appeal.LIGHT_SCORE + " by how much of the claim is lit"));
		set(parts[6], Icon.of(Items.STONECUTTER).name("&eMasons and events &f" + String.format("%+d", appeal.masonPercent()) + "%").lore("&7Each mason adds 1%, up to 5%", "&7Wars and sieges add or take away 10%"));
		set(tools[0], Icon.of(Items.CLOCK).name("&eScan").lore(scanLines()));
		set(tools[1], Icon.of(Items.BARRIER).name("&eSpaces that did not count").lore(rejectLines(appeal)));
		if (steward) {
			long wait = LAST_RESCAN.getOrDefault(settlement.id, 0L) + RESCAN_COOLDOWN_MILLIS - System.currentTimeMillis();
			set(tools[2], Icon.of(Items.SPYGLASS).name("&eScan again")
				.lore(wait > 0 ? List.of("&7Available in &f" + Txt.time(wait / 1000)) : List.of("&7Look at the whole claim again now.", "&8Changes are picked up on their own.")), () -> {
				if (wait <= 0) {
					LAST_RESCAN.put(settlement.id, System.currentTimeMillis());
					Scanner.rescan(settlement, player);
					refresh();
				}
			});
		}
	}

	private List<String> tierLines(Appeal appeal) {
		List<String> lines = new ArrayList<>();
		lines.add("&7" + settlement.tierInfo().name() + " &8| &7needs " + Txt.num(settlement.tierInfo().appeal()) + " to hold");
		if (settlement.tier < Tiers.MAX) {
			Tiers.Tier next = Tiers.of(settlement.tier + 1);
			lines.add("&7" + next.name() + " at &f" + Txt.num(next.appeal()) + " &7(" + Txt.num(Math.max(0, next.appeal() - appeal.total())) + " to go)");
		}
		lines.add("&8Public bonus " + (appeal.roads() + appeal.farms() + appeal.pens() + appeal.bell() + appeal.light()) + " of 200");
		return lines;
	}

	private List<String> scanLines() {
		Scan scan = settlement.scan;
		List<String> lines = new ArrayList<>();
		lines.add(scan.fullFinishedAt == 0 ? "&7No full scan has finished yet."
			: "&7Last full scan finished &f" + Txt.time((System.currentTimeMillis() - scan.fullFinishedAt) / 1000) + " &7ago");
		lines.add(Scanner.progress(settlement));
		lines.add("&8Only loaded chunks are scanned, so spots nobody");
		lines.add("&8has been near wait until someone visits.");
		return lines;
	}

	private static List<String> rejectLines(Appeal appeal) {
		List<String> lines = new ArrayList<>();
		if (appeal.rejects().isEmpty()) {
			lines.add("&7None. Everything closed in counts.");
		}
		appeal.rejects().entrySet().stream().sorted(Map.Entry.<String, Integer>comparingByValue().reversed()).limit(8)
			.forEach(entry -> lines.add("&f" + entry.getValue() + " &7" + Reject.valueOf(entry.getKey()).reason));
		return lines;
	}

	/** Every counted room with its score and where it is. */
	private static final class RoomsMenu extends PagedMenu<Appeal.Counted> {
		private final Settlement settlement;

		RoomsMenu(ServerPlayer player, Settlement settlement) {
			super(player, "&8Rooms of " + settlement.name);
			this.settlement = settlement;
		}

		static void open(ServerPlayer player, Settlement settlement) {
			new RoomsMenu(player, settlement).open();
		}

		@Override
		protected List<Appeal.Counted> entries() {
			return Settlements.appealOf(settlement).rooms();
		}

		@Override
		protected Icon icon(Appeal.Counted entry) {
			var room = entry.room();
			long middle = room.key();
			List<String> lines = new ArrayList<>();
			lines.add("&7Around &f" + Cells.x(middle) + ", " + Cells.y(middle) + ", " + Cells.z(middle));
			lines.add("&7Space &f" + room.volume() + " &8| &7block types &f" + room.types());
			lines.add("&7Beds &f" + room.beds().size() + " &8| &7workstations &f" + room.workstations().size()
				+ " &8| &7chests &f" + room.containers().size() + " &8| &7decor &f" + room.decor().size());
			if (!entry.note().isEmpty()) {
				lines.add("&8Cut down: " + entry.note());
			}
			return Icon.of(room.beds().isEmpty() ? Items.OAK_DOOR : Items.BED.red()).name("&eRoom &f" + entry.score()).lore(lines);
		}
	}
}
