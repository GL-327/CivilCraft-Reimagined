package com.civilcraft.minimap;

import com.civilcraft.core.data.JsonStore;
import com.civilcraft.core.gui.Confirm;
import com.civilcraft.core.gui.Icon;
import com.civilcraft.core.gui.PagedMenu;
import com.civilcraft.core.gui.TextInput;
import com.civilcraft.core.text.Txt;
import com.civilcraft.economy.Coins;
import com.civilcraft.economy.Reason;
import com.civilcraft.social.Teams;
import net.minecraft.commands.arguments.StringArgument;
import eu.pb4.sgui.api.ClickType;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.minecraft.commands.Commands;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.Items;
import org.jspecify.annotations.Nullable;

/**
 * Waypoints: survey marks the chip files with the survey desk. They show on the corner map and the survey chart of the owner
 * and of everyone in the owner's team. The desk still bills the way MFLUX did, so each standing mark on one file costs
 * {@link #STEP} more than the last: the price is {@code STEP * (marks owned + 1)}, and closing a mark brings the next one down.
 */
public final class Waypoints {
	public static final long STEP = 2_500;
	public static final int NAME_MAX = 24;

	public static final class Mark {
		public String name = "";
		public String dimension = "minecraft:overworld";
		public int x;
		public int y;
		public int z;
		public int colour;
	}

	public static final class Data {
		public Map<UUID, List<Mark>> marks = new HashMap<>();
	}

	private static final JsonStore<Data> STORE = JsonStore.open("waypoints.json", Data.class, Data::new);

	/** Pin colours, given out in turn, skipping those the owner already has while any are free. */
	static final int[] COLOURS = {0xFF5FA2, 0x7CFF4F, 0xFFE04A, 0x5FA8FF, 0xFF8A3D, 0xC77DFF, 0x4FFFD2, 0xFFFFFF};

	private Waypoints() {
	}

	static void init() {
		CommandRegistrationCallback.EVENT.register((dispatcher, context, selection) -> {
			for (String cmd : new String[] {"waypoint", "wp"}) {
				dispatcher.register(Commands.literal(cmd).executes(ctx -> {
					open(ctx.getSource().getPlayerOrException());
					return 1;
				}).then(Commands.literal("add").then(Commands.argument("name", StringArgument.greedyString()).executes(ctx -> {
					return add(ctx.getSource().getPlayerOrException(), StringArgument.getString(ctx, "name")) ? 1 : 0;
				}))).then(Commands.literal("remove").then(Commands.argument("name", StringArgument.greedyString()).executes(ctx -> {
					ServerPlayer player = ctx.getSource().getPlayerOrException();
					Mark mark = find(player.getUUID(), StringArgument.getString(ctx, "name"));
					return mark != null && remove(player, mark) ? 1 : notFound(player);
				}))).then(Commands.literal("rename").then(Commands.argument("name", StringArgument.string())
					.then(Commands.argument("new", StringArgument.greedyString()).executes(ctx -> {
						ServerPlayer player = ctx.getSource().getPlayerOrException();
						Mark mark = find(player.getUUID(), StringArgument.getString(ctx, "name"));
						return mark != null && rename(player, mark, StringArgument.getString(ctx, "new")) ? 1 : notFound(player);
					})))).then(Commands.literal("list").executes(ctx -> {
						list(ctx.getSource().getPlayerOrException());
						return 1;
					})));
			}
		});
	}

	private static int notFound(ServerPlayer player) {
		Txt.send(player, "&cYou have no waypoint by that name. &f/waypoint list &7shows them.");
		return 0;
	}

	/** This player's own marks, oldest first. */
	public static List<Mark> owned(UUID player) {
		return STORE.get().marks.getOrDefault(player, List.of());
	}

	/** What the next mark costs this player. */
	public static long price(UUID player) {
		return STEP * (owned(player).size() + 1);
	}

	/** Every mark this player is shown: their own and their teammates', in the world they are in. */
	static List<Mark> shown(ServerPlayer player) {
		String dimension = player.level().dimension().identifier().toString();
		List<Mark> out = new ArrayList<>();
		for (UUID member : Teams.members(player.getUUID())) {
			for (Mark mark : owned(member)) {
				if (mark.dimension.equals(dimension)) {
					out.add(mark);
				}
			}
		}
		return out;
	}

	static @Nullable Mark find(UUID player, String name) {
		String wanted = clean(name);
		for (Mark mark : owned(player)) {
			if (mark.name.equalsIgnoreCase(wanted)) {
				return mark;
			}
		}
		return null;
	}

	/** A name with its colour codes and outer spaces taken off, or an empty one if nothing is left. */
	static String clean(String typed) {
		return typed.replaceAll("[&§].", "").strip();
	}

	private static @Nullable String checkName(ServerPlayer player, String typed, @Nullable Mark keeping) {
		String name = clean(typed);
		if (name.isEmpty() || name.length() > NAME_MAX) {
			Txt.send(player, "&cA waypoint name is 1 to " + NAME_MAX + " letters long.");
			return null;
		}
		Mark same = find(player.getUUID(), name);
		if (same != null && same != keeping) {
			Txt.send(player, "&cYou already have a waypoint called &f" + same.name + "&c.");
			return null;
		}
		return name;
	}

	/** Files a mark where the player stands and bills them for it. False and nothing taken if the name or the purse will not do. */
	public static boolean add(ServerPlayer player, String typed) {
		String name = checkName(player, typed, null);
		if (name == null) {
			return false;
		}
		long price = price(player.getUUID());
		if (!Coins.take(player.getUUID(), price, Reason.WAYPOINT, "waypoint " + name)) {
			Txt.send(player, "&cThe survey desk bills &6" + Txt.num(price) + " coins &cfor your next mark and your purse holds &6"
				+ Txt.num(Coins.purse(player.getUUID())) + "&c.");
			return false;
		}
		Mark mark = new Mark();
		mark.name = name;
		mark.dimension = player.level().dimension().identifier().toString();
		mark.x = player.getBlockX();
		mark.y = player.getBlockY();
		mark.z = player.getBlockZ();
		mark.colour = freeColour(player.getUUID());
		STORE.get().marks.computeIfAbsent(player.getUUID(), id -> new ArrayList<>()).add(mark);
		STORE.markDirty();
		Txt.send(player, "&aFiled &f" + name + " &aat &f" + mark.x + " " + mark.y + " " + mark.z + " &7for &6" + Txt.num(price)
			+ " coins&7. The next one costs &6" + Txt.num(price(player.getUUID())) + "&7.");
		return true;
	}

	private static int freeColour(UUID player) {
		List<Mark> marks = owned(player);
		for (int colour : COLOURS) {
			if (marks.stream().noneMatch(m -> m.colour == colour)) {
				return colour;
			}
		}
		return COLOURS[marks.size() % COLOURS.length];
	}

	public static boolean remove(ServerPlayer player, Mark mark) {
		List<Mark> marks = STORE.get().marks.get(player.getUUID());
		if (marks == null || !marks.remove(mark)) {
			return false;
		}
		if (marks.isEmpty()) {
			STORE.get().marks.remove(player.getUUID());
		}
		STORE.markDirty();
		Txt.send(player, "&7Closed &f" + mark.name + "&7. The next mark costs &6" + Txt.num(price(player.getUUID())) + " coins&7.");
		return true;
	}

	public static boolean rename(ServerPlayer player, Mark mark, String typed) {
		String name = checkName(player, typed, mark);
		if (name == null) {
			return false;
		}
		mark.name = name;
		STORE.markDirty();
		Txt.send(player, "&aRenamed to &f" + name + "&a.");
		return true;
	}

	private static void list(ServerPlayer player) {
		List<Mark> marks = owned(player.getUUID());
		if (marks.isEmpty()) {
			Txt.send(player, "&7You have no waypoints. &f/waypoint add <name> &7files one where you stand for &6"
				+ Txt.num(price(player.getUUID())) + " coins&7.");
			return;
		}
		for (Mark mark : marks) {
			Txt.send(player, "&f" + mark.name + " &7" + where(player, mark));
		}
		Txt.send(player, "&7The next one costs &6" + Txt.num(price(player.getUUID())) + " coins&7.");
	}

	/** "120 64 -300, 85m NE", or the world it is in when that is not the player's. */
	static String where(ServerPlayer player, Mark mark) {
		String at = mark.x + " " + mark.y + " " + mark.z;
		if (!mark.dimension.equals(player.level().dimension().identifier().toString())) {
			return at + " &8" + mark.dimension.substring(mark.dimension.indexOf(':') + 1).replace('_', ' ');
		}
		double dx = mark.x + 0.5 - player.getX();
		double dz = mark.z + 0.5 - player.getZ();
		return at + "&8, &f" + Math.round(Math.hypot(dx, dz)) + "m &7" + com.civilcraft.world.boss.EventSites.compass(dx, dz);
	}

	/** The dye of a pin's colour, for its icon in the menu. */
	static net.minecraft.world.item.Item dye(int colour) {
		var dyes = Items.DYE;
		return switch (java.util.Arrays.stream(COLOURS).boxed().toList().indexOf(colour)) {
			case 0 -> dyes.pink();
			case 1 -> dyes.lime();
			case 2 -> dyes.yellow();
			case 3 -> dyes.lightBlue();
			case 4 -> dyes.orange();
			case 5 -> dyes.purple();
			case 6 -> dyes.cyan();
			default -> dyes.white();
		};
	}

	public static void open(ServerPlayer player) {
		new MarkMenu(player).open();
	}

	private static final class MarkMenu extends PagedMenu<Mark> {
		MarkMenu(ServerPlayer player) {
			super(player, "Waypoints");
		}

		@Override
		protected List<Mark> entries() {
			List<Mark> marks = new ArrayList<>(owned(player.getUUID()));
			marks.sort(Comparator.comparing(m -> m.name.toLowerCase(Locale.ROOT)));
			return marks;
		}

		@Override
		protected Icon icon(Mark mark) {
			return Icon.of(dye(mark.colour)).name("&f" + mark.name).lore("&7" + where(player, mark), "",
				"&eLeft click &7to rename", "&eRight click &7to close it", "&8Closing gives nothing back, but the next mark costs less.");
		}

		@Override
		protected void clicked(Mark mark, ClickType click) {
			if (click.isRight) {
				Confirm.ask(player, "Close " + mark.name + "?", Icon.of(dye(mark.colour)).name("&f" + mark.name)
					.lore("&7The survey desk takes it off your bill.", "&7Nothing is paid back.", "",
						"&7Your next mark will cost &6" + Txt.num(STEP * owned(player.getUUID()).size()) + " coins&7."), () -> {
						remove(player, mark);
						Waypoints.open(player);
					});
			} else {
				TextInput.ask(player, "Rename " + mark.name, mark.name, text -> {
					rename(player, mark, text);
					Waypoints.open(player);
				});
			}
		}

		@Override
		protected String emptyText() {
			return "No waypoints yet";
		}

		@Override
		protected void draw() {
			super.draw();
			long price = price(player.getUUID());
			button(4, Icon.of(Items.COMPASS).name("&aMark where you stand").lore("&7Files a waypoint here for &6" + Txt.num(price) + " coins&7.",
				"&7Each one you keep costs &6" + Txt.num(STEP) + " &7more than the last.", "&7Your team sees it on their maps too.", "",
				"&7Purse: &6" + Txt.num(Coins.purse(player.getUUID()))), () -> TextInput.ask(player, "Name the waypoint", "", text -> {
					add(player, text);
					Waypoints.open(player);
				}));
		}
	}
}
