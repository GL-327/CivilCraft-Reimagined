package com.civilcraft.world.copies;

import com.civilcraft.core.gui.Icon;
import com.civilcraft.core.gui.Menu;
import com.civilcraft.core.text.Txt;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.Items;
import org.jspecify.annotations.Nullable;

/** A tunnel up close: what it needs when it is broken, and where it will take you when it is not. */
final class GateMenu extends Menu {
	private static final int[] STRAIGHT = {28, 29, 30, 31, 32, 33, 34, 37, 38, 39, 40, 41, 42, 43};
	private static final double REACH = 12;

	private final Gates.Gate gate;
	private final BlockPos at;
	private int page;

	GateMenu(ServerPlayer player, Gates.Gate gate, BlockPos at) {
		super(player, gate.repaired() ? "&dTunnel" : "&8Broken tunnel", gate.repaired() ? 6 : 3);
		this.gate = gate;
		this.at = at;
	}

	@Override
	protected void draw() {
		if (gate.repaired()) {
			drawOpen();
		} else {
			drawBroken();
		}
	}

	private void drawBroken() {
		if (gate.kind() == Gates.Kind.DOWN && gate.copy().last()) {
			set(13, Icon.gui("locked").name("&7It leads nowhere").lore("&7The ring is cracked and the light is out.", "&7There is nothing on the other side to mend it to.", "&7There never was."));
			return;
		}
		String barred = Gates.barred(gate, player);
		Cost cost = Gates.repairs(gate, player);
		List<String> lore = new ArrayList<>(List.of("&7The ring is cracked and the light is out.", "&7Once it is mended it stays mended,", "&7for everybody.", "", "&7It needs:"));
		lore.addAll(cost.lines(player));
		lore.add("");
		lore.add(barred != null ? "&c" + barred : cost.met(player) ? "&eClick to repair it" : "&cYou do not have all of it.");
		set(13, Icon.of(Items.SMITHING_TABLE).name("&fRepair the tunnel").lore(lore.toArray(String[]::new)), () -> {
			if (near() && barred == null && cost.met(player)) {
				player.closeContainer();
				Gates.repair(gate, player, at);
			}
		});
	}

	private void drawOpen() {
		Copy here = Copies.of(player.level());
		Copy down = gate.onward();
		if (down != null) {
			set(11, way(down, "&bOn down", CopyLog.isOpen(player, down)), () -> go(down, null));
		} else if (gate.kind() == Gates.Kind.ARRIVAL) {
			set(11, Icon.gui("locked").name("&7The way down is not here").lore("&7It is somewhere out in this copy,", "&7and something will be standing at it."));
		}
		set(13, Icon.of(Items.COMPASS).name(here == null ? "&fThe server world" : "&f" + here.title()).lore(
			here == null ? "&7The first copy. You live here." : here.uncounted() ? "&7The system has no reading." : "&7Fidelity &f" + here.fidelity + "%",
			"&7Mobs near level &f" + (here == null ? "?" : here.mobLevel())));
		if (here != null) {
			Copy up = here.uncounted() ? null : Copies.before(here);
			if (up != null) {
				set(15, way(up, "&aBack up", true), () -> go(up, null));
			}
			set(up == null ? 15 : 16, Icon.of(Items.BELL).name("&6Home").lore("&7Back to where you left the server world.", "", "&eClick to go"), () -> {
				player.closeContainer();
				Trips.home(player);
			});
		}
		Map<Copy, String> wakes = Trips.wakesNear(player);
		List<Copy> straight = Copies.all().stream().filter(copy -> copy != here && (CopyLog.isOpen(player, copy) || wakes.containsKey(copy))).toList();
		set(22, Icon.of(Items.PRISMARINE_CRYSTALS).name("&fStraight there").lore("&7A tunnel follows what it is fed.", "&7Put in one piece of a copy's ore and it",
			"&7opens on that copy, if you have been", "&7let in there before."));
		int pages = Math.max(1, (straight.size() + STRAIGHT.length - 1) / STRAIGHT.length);
		page = Math.floorMod(page, pages);
		for (int i = 0; i < STRAIGHT.length; i++) {
			int index = page * STRAIGHT.length + i;
			if (index >= straight.size()) {
				break;
			}
			Copy copy = straight.get(index);
			String follow = wakes.get(copy), ticket = Trips.ticket(player, copy);
			Icon icon = Icon.of(follow != null ? Items.ENDER_EYE : ticket != null ? Items.ENDER_PEARL : Items.FLINT).name("&f" + copy.title());
			if (follow != null) {
				icon.lore("&7" + follow + " just went through.", "", "&eClick to follow");
			} else if (ticket != null) {
				icon.lore("&7Takes one &f" + com.civilcraft.items.CustomItems.get(ticket).name() + "&7.", "", "&eClick to go");
			} else {
				icon.lore("&cYou carry none of its ore.", "&7Walk there, or bring some.");
			}
			set(STRAIGHT[i], icon, () -> {
				if (follow != null) {
					go(copy, null);
				} else if (ticket != null) {
					go(copy, ticket);
				}
			});
		}
		if (pages > 1) {
			set(49, Icon.of(Items.ARROW).name("&fMore").lore("&7Page " + (page + 1) + " of " + pages), () -> {
				page++;
				refresh();
			});
		}
	}

	private Icon way(Copy copy, String label, boolean open) {
		return open ? Icon.of(Items.ENDER_EYE).name(label).lore("&7To &f" + copy.title(), "&7Fidelity &f" + copy.fidelity + "%", "&7Mobs near level &f" + copy.mobLevel(), "", "&eClick to go")
			: Icon.gui("locked").name(label).lore("&7To copy " + copy.number, "&cIt is not open to you.", "&7Beat what guards this tunnel first,", "&7or go through behind somebody who has.");
	}

	private boolean near() {
		return at.closerToCenterThan(player.position(), REACH);
	}

	private void go(Copy copy, @Nullable String ticket) {
		player.closeContainer();
		if (!near()) {
			return;
		}
		if (ticket != null && !player.isCreative() && (!CopyLog.isOpen(player, copy) || !new Cost().with(ticket, 1).take(player))) {
			Txt.actionBar(player, "&cThe tunnel did not take it.");
			return;
		}
		Trips.go(player, copy, true);
	}
}
