package com.civilcraft.settlement;

import com.civilcraft.core.text.Txt;
import com.civilcraft.settlement.caravan.Caravans;
import com.civilcraft.settlement.siege.Sieges;
import com.civilcraft.settlement.war.Wars;
import com.civilcraft.vfx.Billboard;
import com.civilcraft.world.protect.Protection;
import com.civilcraft.world.station.Dressing;
import com.civilcraft.world.station.NoticeBoard;
import com.civilcraft.world.station.Station;
import com.civilcraft.world.station.StationType;
import com.civilcraft.world.station.StationTypes;
import com.civilcraft.world.station.Stations;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import org.jspecify.annotations.Nullable;

/** The Town Board: a lectern that shows one settlement's own state, and the way settlements put their other stations in the world. */
final class TownBoard {
	static final String ID = "town_board";
	/** The Town Board stands within this many blocks of the Cornerstone. */
	private static final double BOARD_REACH = 8;
	private static final double AIM_RANGE = 8;
	private static final int REFRESH_TICKS = 40;

	private static StationType type;

	private TownBoard() {
	}

	static void register() {
		type = StationTypes.register(StationType.of(ID, "&6Town Board")
			.block(Blocks.LECTERN)
			.prompt("Open")
			.settlements()
			.dress((host, station) -> {
				Billboard board = Dressing.label(host, 1.3, lines(Settlements.byId(station.get(Cornerstone.OWNER_KEY)))).background(0x66000000);
				host.every(REFRESH_TICKS, () -> board.setLines(lines(Settlements.byId(station.get(Cornerstone.OWNER_KEY)))));
			})
			.onUse((player, station) -> {
				Settlement settlement = Settlements.byId(station.get(Cornerstone.OWNER_KEY));
				if (settlement == null) {
					Txt.actionBar(player, "&7This board belongs to no settlement.");
				} else if (!Caravans.deliverTo(player, settlement)) {
					TownMenu.open(player, settlement);
				}
			}));
		NoticeBoard.addLine(30, () -> {
			List<Settlement> all = Settlements.all();
			return Txt.of("&7Settlements &f" + all.size() + (all.isEmpty() ? "" : " &8| &7largest &f" + all.stream()
				.max(java.util.Comparator.comparingInt(s -> s.appeal == null ? 0 : s.appeal.total())).get().name));
		});
	}

	static List<Component> lines(@Nullable Settlement settlement) {
		List<Component> lines = new ArrayList<>();
		if (settlement == null) {
			lines.add(Txt.of("&6&lTown Board"));
			lines.add(Txt.of("&8Outstation Board"));
			lines.add(Txt.of("&7Not assigned to a settlement"));
			return lines;
		}
		long due = Upkeep.due(settlement);
		long balance = Settlements.treasury(settlement).balance();
		lines.add(Txt.of("&l" + ClaimRules.coloured(settlement)));
		lines.add(Txt.of("&8Outstation Board"));
		lines.add(Txt.of("&7" + Tiers.of(settlement.tier).name() + " &8| &7Appeal &f" + Txt.num(settlement.appeal == null ? 0 : settlement.appeal.total())));
		lines.add(Txt.of("&7Citizens &f" + settlement.citizens.size() + "&8/&f" + Tiers.of(settlement.tier).citizens()
			+ " &8| &7Goods &f" + Txt.num(settlement.goods())));
		lines.add(Txt.of("&7Treasury &6" + Txt.compact(balance) + " &8| &7upkeep &6" + Txt.compact(due) + "&7/day"));
		String war = Wars.status(settlement);
		if (war != null) {
			lines.add(Txt.of(war));
		}
		String siege = Sieges.status(settlement);
		if (siege != null) {
			lines.add(Txt.of(siege));
		}
		if (settlement.unpaidDays > 0) {
			lines.add(Txt.of("&c&lUpkeep unpaid for " + settlement.unpaidDays + " day" + (settlement.unpaidDays == 1 ? "" : "s")));
			lines.add(Txt.of("&c" + Settlements.penalty(settlement)));
		} else if (balance < due * 2) {
			long days = balance / Math.max(1, due);
			lines.add(Txt.of("&eTreasury covers " + days + " more day" + (days == 1 ? "" : "s")));
		}
		return lines;
	}

	/** Puts a station of the settlement's where the steward is aiming, checking tier, range and that it is not there twice. */
	static @Nullable String place(ServerPlayer player, Settlement settlement, StationType station) {
		Role role = settlement.role(player.getUUID());
		if (role == null || !role.atLeast(Role.STEWARD)) {
			return "Only the Mayor and stewards place stations.";
		}
		if (!station.settlementsMayPlace() || !Tiers.mayPlace(settlement.tier, station.id())) {
			return station.name() + " is not unlocked yet.";
		}
		if (Stations.ofType(station).stream().anyMatch(existing -> settlement.id.equals(existing.get(Cornerstone.OWNER_KEY)))) {
			return "There is one already; pick it up first to move it.";
		}
		if (!(player.pick(AIM_RANGE, 1f, false) instanceof BlockHitResult hit) || hit.getType() != HitResult.Type.BLOCK) {
			return "Aim at the ground where it should stand.";
		}
		ServerLevel level = player.level();
		BlockPos target = level.getBlockState(hit.getBlockPos()).canBeReplaced() ? hit.getBlockPos() : hit.getBlockPos().relative(hit.getDirection());
		if (!settlement.dimension.equals(level.dimension()) || !settlement.claim().contains(target.getX(), target.getZ())) {
			return "Stations go inside the claim.";
		}
		if (station.id().equals(ID) && Math.sqrt(target.distSqr(settlement.center)) > BOARD_REACH) {
			return "The Town Board stands within " + (int) BOARD_REACH + " blocks of the Cornerstone.";
		}
		if (!level.getBlockState(target).canBeReplaced() || Stations.at(level, target) != null) {
			return "There is no room for it there.";
		}
		if (!Protection.allow(player, Protection.Action.PLACE, target)) {
			return "You cannot build there.";
		}
		Station placed = Stations.place(station, level, target, player.getDirection().getOpposite(), player.getUUID());
		if (placed == null) {
			return "There is no room for it there.";
		}
		placed.put(Cornerstone.OWNER_KEY, settlement.id);
		return null;
	}
}
