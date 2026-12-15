package com.civilcraft.assistant;

import com.civilcraft.core.Tasks;
import com.civilcraft.core.player.Profiles;
import com.civilcraft.items.CustomItem;
import com.civilcraft.items.CustomItems;
import com.civilcraft.items.content.Curios;
import com.civilcraft.mobs.Danger;
import com.civilcraft.politics.Government;
import com.civilcraft.politics.Phase;
import com.civilcraft.stats.damage.DamageEvents;
import com.civilcraft.world.miscopy.Miscopy;
import com.civilcraft.world.rift.Rifts;
import com.civilcraft.world.station.Station;
import com.civilcraft.world.station.Stations;
import com.civilcraft.world.tunnel.Tunnel;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import net.fabricmc.fabric.api.entity.event.v1.ServerPlayerEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;

/** The assistant explains each thing the first time it matters, once per player and never more than one tip every 90 seconds. */
final class Tips {
	enum Tip {
		BANK("bank", "That's the Banker. Coins in the bank are safe when you die. Coins in your purse are not."),
		BAZAAR("bazaar", "The Bazaar Clerk buys and sells raw goods. Prices move with what everyone else is doing."),
		SLAYER("slayer", "A Bounty Altar. Sign a contract, kill that kind of mob to charge it and the specimen comes. /bounty shows all seven."),
		REFORGE("reforge", "The Reforge Anvil gives your gear a reforge for a few coins."),
		RUNIC("runic", "The Runic Altar is where the better gear is made, from materials you gather. /recipe shows what you need."),
		WAY_OUT("way_out", "The Way Out takes a team of up to four down through the copies you have open, one boss at a time. Bring friends."),
		NOTICES("notices", "The Notice Board lists news and work. Worth a look now and then."),
		PODIUM("podium", "The Election Podium. This is where the Chair is chosen. /gov and /vote do the rest."),
		ITEM("item", "Ooh, that one is special. /customitems shows everything like it and /recipe shows how it's made."),
		CURIO("curio", "Ooh, where did you find that? Things come out a little odd further from the Capitol. A Shopkeeper will buy it off you."),
		DEATH("death", "That was reatomisation. Nothing to worry about. Part of your purse waits as a Credit Note where you fell."),
		FRONTIER("frontier", "You've left the Capitol Lands. Things get stronger out here. The sidebar shows which ring you're in."),
		FIDELITY("fidelity", "Fidelity is dropping. The further from the Capitol, the less things hold together. Settlements keep it steady."),
		TUNNEL("tunnel", "A tunnel! They open out here now and then. A group can close one before it collapses."),
		ELECTION("election", "There's an election on. /gov shows where it stands and /vote lets you choose.");

		final String id;
		final String text;

		Tip(String id, String text) {
			this.id = id;
			this.text = text;
		}
	}

	static final long GAP_TICKS = 90 * 20;
	private static final int SCAN_TICKS = 40;
	private static final double STATION_RADIUS = 6;
	private static final double TUNNEL_RADIUS = 100;
	private static final int LOW_FIDELITY = 60;

	private static final Map<UUID, Long> LAST = new HashMap<>();
	private static final Map<UUID, Set<Tip>> WANTED = new HashMap<>();

	private Tips() {
	}

	static void init() {
		ServerLifecycleEvents.SERVER_STARTED.register(server -> Tasks.every(SCAN_TICKS, Tips::scan));
		DamageEvents.PLAYER_KILLED.register((victim, killer, cause) -> want(victim, Tip.DEATH));
		// The pause between tips is kept until the server stops, so a relog does not bring a tip straight back.
		ServerPlayerEvents.LEAVE.register(player -> WANTED.remove(player.getUUID()));
		ServerLifecycleEvents.SERVER_STOPPED.register(server -> {
			LAST.clear();
			WANTED.clear();
		});
	}

	/** True once enough time has passed since the player's last tip. {@code last} is null when they have had none this session. */
	static boolean allowed(long now, Long last) {
		return last == null || now - last >= GAP_TICKS;
	}

	static void setEnabled(ServerPlayer player, boolean on) {
		Profiles.of(player).get(Assistant.DATA).tips = on;
		Profiles.of(player).markDirty();
		if (!on) {
			WANTED.remove(player.getUUID());
		}
	}

	static boolean enabled(ServerPlayer player) {
		// Asleep she says nothing by herself.
		return Profiles.of(player).get(Assistant.DATA).tips && Power.on(player);
	}

	private static void want(ServerPlayer player, Tip tip) {
		AssistantData data = Profiles.of(player).get(Assistant.DATA);
		if (data.tips && !data.seen.contains(tip.id)) {
			WANTED.computeIfAbsent(player.getUUID(), id -> new LinkedHashSet<>()).add(tip);
		}
	}

	private static void scan() {
		for (ServerPlayer player : Tasks.server().getPlayerList().getPlayers()) {
			if (!Rest.awake(player) || !enabled(player) || Reboot.active(player)) {
				continue;
			}
			ServerLevel level = player.level();
			if (!Tunnel.isCopy(level)) {
				look(player, level);
			}
			flush(player);
		}
	}

	private static void look(ServerPlayer player, ServerLevel level) {
		Station station = Stations.nearest(level, player.blockPosition(), null, STATION_RADIUS);
		if (station != null) {
			switch (station.type) {
				case "banker" -> want(player, Tip.BANK);
				case "bazaar_clerk" -> want(player, Tip.BAZAAR);
				case "slayer_altar" -> want(player, Tip.SLAYER);
				case "reforge_anvil" -> want(player, Tip.REFORGE);
				case "runic_altar" -> want(player, Tip.RUNIC);
				case "tunnel_gate" -> want(player, Tip.WAY_OUT);
				case "notice_board" -> want(player, Tip.NOTICES);
				case "election_podium" -> want(player, Tip.PODIUM);
				default -> {
				}
			}
		}
		boolean special = false;
		boolean odd = false;
		for (ItemStack stack : player.getInventory().getNonEquipmentItems()) {
			CustomItem item = stack.isEmpty() ? null : CustomItems.of(stack);
			if (item != null && Curios.is(item.id())) {
				odd = true;
			} else if (item != null) {
				special = true;
			}
		}
		if (odd) {
			want(player, Tip.CURIO);
		}
		if (special) {
			want(player, Tip.ITEM);
		}
		if (Danger.ring(Danger.distance(level, player.blockPosition())).index() > 0) {
			want(player, Tip.FRONTIER);
		}
		if (Miscopy.fidelity(level, player.blockPosition()) < LOW_FIDELITY) {
			want(player, Tip.FIDELITY);
		}
		Vec3 tunnel = Rifts.nearestTo(player);
		if (tunnel != null && tunnel.distanceToSqr(player.position()) <= TUNNEL_RADIUS * TUNNEL_RADIUS) {
			want(player, Tip.TUNNEL);
		}
		if (Government.phase() != Phase.TERM) {
			want(player, Tip.ELECTION);
		}
	}

	private static void flush(ServerPlayer player) {
		Set<Tip> wanted = WANTED.get(player.getUUID());
		if (wanted == null || wanted.isEmpty() || !allowed(Tasks.tick(), LAST.get(player.getUUID()))) {
			return;
		}
		Tip tip = wanted.iterator().next();
		wanted.remove(tip);
		AssistantData data = Profiles.of(player).get(Assistant.DATA);
		if (data.seen.add(tip.id)) {
			Profiles.of(player).markDirty();
			LAST.put(player.getUUID(), Tasks.tick());
			Assistant.say(player, tip.text);
		}
	}
}
