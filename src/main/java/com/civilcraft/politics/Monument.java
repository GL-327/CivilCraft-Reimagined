package com.civilcraft.politics;

import com.civilcraft.core.text.Txt;
import com.civilcraft.drius.Drius;
import com.civilcraft.politics.State.Attempt;
import com.civilcraft.records.Records;
import com.civilcraft.vfx.Billboard;
import com.civilcraft.world.station.Dressing;
import com.civilcraft.world.station.Station;
import com.civilcraft.world.station.StationType;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;

/** The Seat at the foot of the Capitol monument: shows who rules, and is where a coup starts and is held. */
final class Monument {
	private static final int REFRESH_TICKS = 20;

	private Monument() {
	}

	static StationType type() {
		return StationType.of("capitol_monument", "&6Capitol Monument")
			.block(Blocks.QUARTZ_STAIRS)
			.prompt("Approach")
			.dress((host, station) -> {
				Dressing.floatingItem(host, new ItemStack(Items.GOLDEN_HELMET), 1.3);
				Billboard board = Dressing.label(host, 2.3, lines()).background(0x66000000);
				host.every(REFRESH_TICKS, () -> board.setLines(lines()));
			})
			.onUse(Monument::use);
	}

	private static void use(ServerPlayer player, Station station) {
		Records.monumentUsed(player);
		Drius.monument(player);
		Attempt attempt = Coup.current();
		if (attempt != null) {
			String problem = Coup.defend(player.getUUID());
			if (problem == null) {
				Txt.send(player, "&aYou stand with the defenders. Hold the ring so the conspirators cannot.");
			} else {
				Txt.send(player, "&7" + problem);
			}
			return;
		}
		if (Government.isDictator(player.getUUID())) {
			new GovMenu(player).open();
			return;
		}
		new CoupMenu(player, station).open();
	}

	static List<Component> lines() {
		State s = Government.state();
		List<Component> out = new ArrayList<>();
		out.add(Txt.of("&6&lCapitol Monument"));
		out.add(Txt.of("&8Sigma-7 Marker"));
		if (s.dictator != null) {
			out.add(Txt.of("&cDictator &f" + Citizens.name(s.dictator)));
			if (!s.plaque.isEmpty()) {
				out.add(Txt.of("&7&o" + s.plaque));
			}
		} else {
			UUID chair = Government.chair();
			out.add(Txt.of("&7Chair &f" + (chair == null ? "vacant" : Citizens.name(chair))));
		}
		Attempt attempt = s.coup;
		if (attempt != null) {
			out.add(Txt.of("&c&l" + (attempt.revolution ? "REVOLUTION" : "COUP") + " &7led by &f" + Citizens.name(attempt.leader)));
			out.add(Txt.of("&7Held &f" + Txt.time(attempt.heldMs / 1000) + "&7 of &f" + Txt.time(Coup.HOLD_MS / 1000)));
		}
		return out;
	}
}
