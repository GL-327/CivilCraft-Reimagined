package com.civilcraft.settlement;

import com.civilcraft.core.Ids;
import com.civilcraft.core.Perms;
import com.civilcraft.core.config.Config;
import com.civilcraft.core.gui.Confirm;
import com.civilcraft.core.gui.Icon;
import com.civilcraft.core.gui.TextInput;
import com.civilcraft.core.text.Sys;
import com.civilcraft.core.text.Txt;
import com.civilcraft.economy.Coins;
import com.civilcraft.economy.Reason;
import com.civilcraft.items.CustomItems;
import com.civilcraft.vfx.Billboard;
import com.civilcraft.vfx.FloatingItem;
import com.civilcraft.vfx.Scene;
import com.civilcraft.vfx.Sfx;
import com.civilcraft.world.capitol.Capitol;
import com.civilcraft.world.protect.Protection;
import com.civilcraft.world.station.Dressing;
import com.civilcraft.world.station.Station;
import com.civilcraft.world.station.StationType;
import com.civilcraft.world.station.StationTypes;
import com.civilcraft.world.station.Stations;
import java.util.List;
import net.fabricmc.fabric.api.event.Event;
import net.fabricmc.fabric.api.event.player.PlayerBlockBreakEvents;
import net.fabricmc.fabric.api.event.player.UseBlockCallback;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/** The Cornerstone: the item that founds a settlement, and the station that stands at its centre. */
final class Cornerstone {
	static final String ITEM = "settlement_cornerstone";
	/** Stations that belong to a settlement carry its id under this key. */
	static final String OWNER_KEY = "settlement";

	private static final Identifier EARLY = Ids.of("cornerstone_break");
	private static final double EMBLEM_HEIGHT = 1.55;
	private static final List<Item> EMBLEMS = List.of(
		Items.LANTERN, Items.BELL, Items.CLOCK, Items.GOLDEN_HELMET, Items.DIAMOND, Items.NETHER_STAR);

	private static StationType type;

	private Cornerstone() {
	}

	static StationType type() {
		return type;
	}

	static void register() {
		type = StationTypes.register(StationType.of("settlement_cornerstone", "&6Cornerstone")
			.block(Blocks.LODESTONE)
			.prompt("Town menu")
			.dress(Cornerstone::dress)
			.onUse((player, station) -> {
				Settlement settlement = Settlements.byId(station.get(OWNER_KEY));
				if (settlement == null) {
					Txt.actionBar(player, "&7This Cornerstone belongs to nobody.");
				} else {
					TownMenu.open(player, settlement);
				}
			})
			.onPickUp((player, station) -> {
				// Only admins reach here (the station has no owner): picking it up ends the settlement.
				Settlement settlement = Settlements.byId(station.get(OWNER_KEY));
				if (settlement != null) {
					Settlements.dissolve(settlement, player, 0, "was removed by an admin.");
				}
			}));

		UseBlockCallback.EVENT.register(Cornerstone::place);

		// Ahead of the station's own handler, which refuses every break: the Mayor's sneak + break picks up the Cornerstone for FREE.
		PlayerBlockBreakEvents.BEFORE.addPhaseOrdering(EARLY, Event.DEFAULT_PHASE);
		PlayerBlockBreakEvents.BEFORE.register(EARLY, (level, player, pos, state, blockEntity) -> {
			if (!(player instanceof ServerPlayer sp) || !(level instanceof ServerLevel serverLevel)) {
				return true;
			}
			Station station = Stations.at(serverLevel, pos);
			if (station == null || !station.type.equals(type.id())) {
				return true;
			}
			if (Perms.isAdmin(sp) && (sp.isCreative() || Protection.isBypassing(sp))) {
				return true;
			}
			Settlement settlement = Settlements.byId(station.get(OWNER_KEY));
			if (settlement != null && settlement.role(sp.getUUID()) == Role.MAYOR && sp.isShiftKeyDown()) {
				String problem = Settlements.beginRelocate(settlement, sp);
				if (problem != null) {
					Txt.actionBar(sp, "&c" + problem);
				} else {
					Txt.actionBar(sp, "&aCornerstone picked up for free! Place it at your new site.");
				}
			} else if (settlement != null && settlement.role(sp.getUUID()) == Role.MAYOR) {
				Txt.actionBar(sp, "&7Sneak + break to pick up & move for free (or /town disband)");
			} else {
				Txt.actionBar(sp, "&cOnly the Mayor can move this Cornerstone.");
			}
			return false;
		});
	}

	static void askToDisband(ServerPlayer mayor, Settlement settlement) {
		Confirm.ask(mayor, "&4Disband " + settlement.name + "?",
			Icon.of(Items.TNT).name("&cDisband " + settlement.name)
				.lore("&7The claim, its citizens and its stockpile are lost.", "&7The treasury is paid out to you,", "&7and you get the Cornerstone back.", "&7The founding fee is not refunded."),
			() -> {
				if (settlement.role(mayor.getUUID()) == Role.MAYOR && Settlements.byId(settlement.id) != null) {
					Settlements.dissolve(settlement, mayor, 0, "was disbanded by its Mayor.");
				}
			});
	}

	static void giveBack(ServerLevel level, Settlement settlement, @Nullable ServerPlayer to) {
		ItemStack stack = CustomItems.stack(ITEM, 1);
		if (to == null || !to.getInventory().add(stack)) {
			level.addFreshEntity(new ItemEntity(level, settlement.center.getX() + 0.5, settlement.center.getY() + 1, settlement.center.getZ() + 0.5, stack));
		}
	}

	/** Right-click with a Cornerstone: checks the spot, asks for a name, charges the fee, founds. */
	private static InteractionResult place(Player player, Level level, InteractionHand hand, BlockHitResult hit) {
		if (!(player instanceof ServerPlayer sp) || !(level instanceof ServerLevel serverLevel) || hand != InteractionHand.MAIN_HAND || sp.isSpectator()) {
			return InteractionResult.PASS;
		}
		if (!ITEM.equals(CustomItems.idOf(sp.getMainHandItem()))) {
			return InteractionResult.PASS;
		}
		BlockState clicked = level.getBlockState(hit.getBlockPos());
		if (!sp.isShiftKeyDown() && (clicked.getMenuProvider(level, hit.getBlockPos()) != null
			|| clicked.is(BlockTags.DOORS) || clicked.is(BlockTags.TRAPDOORS) || clicked.is(BlockTags.FENCE_GATES) || clicked.is(BlockTags.BUTTONS))) {
			return InteractionResult.PASS;
		}
		BlockPos target = clicked.canBeReplaced() ? hit.getBlockPos() : hit.getBlockPos().relative(hit.getDirection());
		// If the player is relocating an existing settlement, place it immediately for FREE (preserving everything!).
		Settlement own = Settlements.of(sp.getUUID());
		if (own != null && own.relocating && own.role(sp.getUUID()) == Role.MAYOR) {
			String problem = relocateProblem(sp, serverLevel, target, own);
			if (problem != null) {
				Txt.actionBar(sp, "&c" + problem);
				return InteractionResult.SUCCESS;
			}
			sp.getMainHandItem().shrink(1);
			Settlements.finishRelocate(own, sp, serverLevel, target);
			Station station = Stations.place(type, serverLevel, target, sp.getDirection().getOpposite(), null);
			station.put(OWNER_KEY, own.id);
			Vec3 at = Vec3.atCenterOf(target);
			Sfx.burst(serverLevel, at.add(0, 1, 0), ParticleTypes.END_ROD, 35, 0.25);
			Sfx.play(serverLevel, at, SoundEvents.BEACON_ACTIVATE, 1f, 1.2f);
			Txt.send(sp, "&aMoved &f" + own.name + " &afor free! Your claim, members, tier and treasury were kept.");
			return InteractionResult.SUCCESS;
		}
		String problem = placementProblem(sp, serverLevel, target);
		if (problem != null) {
			Txt.actionBar(sp, "&c" + problem);
			return InteractionResult.SUCCESS;
		}
		TextInput.ask(sp, "&8Name your settlement", "", name -> found(sp, serverLevel, target, name));
		return InteractionResult.SUCCESS;
	}

	private static @Nullable String relocateProblem(ServerPlayer player, ServerLevel level, BlockPos target, Settlement own) {
		if (!level.getBlockState(target).canBeReplaced() || Stations.at(level, target) != null) {
			return "There is no room for it there.";
		}
		BlockPos spawn = Capitol.center();
		double spawnDistance = Math.hypot(target.getX() - spawn.getX(), target.getZ() - spawn.getZ());
		String problem = Settlements.foundingProblem(level.dimension() == Level.OVERWORLD, spawnDistance,
			Settlements.nearestDistanceExcluding(level.dimension(), target, own.id), false);
		if (problem != null) {
			return problem;
		}
		if (!Protection.allow(player, Protection.Action.PLACE, target)) {
			return "You cannot build here.";
		}
		return null;
	}

	private static @Nullable String placementProblem(ServerPlayer player, ServerLevel level, BlockPos target) {
		if (!level.getBlockState(target).canBeReplaced() || Stations.at(level, target) != null) {
			return "There is no room for it there.";
		}
		BlockPos spawn = Capitol.center();
		double spawnDistance = Math.hypot(target.getX() - spawn.getX(), target.getZ() - spawn.getZ());
		String problem = Settlements.foundingProblem(level.dimension() == Level.OVERWORLD, spawnDistance,
			Settlements.nearestDistance(level.dimension(), target), Settlements.of(player.getUUID()) != null);
		if (problem != null) {
			return problem;
		}
		if (!Protection.allow(player, Protection.Action.PLACE, target)) {
			return "You cannot build here.";
		}
		long fee = Config.get().settlementFoundingFee;
		if (Coins.purse(player.getUUID()) < fee) {
			return "Founding costs " + Txt.num(fee) + " coins in your purse.";
		}
		return null;
	}

	private static void found(ServerPlayer player, ServerLevel level, BlockPos target, String name) {
		// Time passes while the name is typed: everything is checked again.
		String problem = placementProblem(player, level, target);
		if (problem == null) {
			problem = Settlements.nameProblem(name);
		}
		if (problem == null && !ITEM.equals(CustomItems.idOf(player.getMainHandItem()))) {
			problem = "Keep the Cornerstone in your hand.";
		}
		if (problem != null) {
			Txt.send(player, "&c" + problem);
			return;
		}
		if (!Coins.take(player.getUUID(), Config.get().settlementFoundingFee, Reason.UPKEEP, "Founding fee of " + name.trim())) {
			Txt.send(player, "&cYou can no longer pay the founding fee.");
			return;
		}
		player.getMainHandItem().shrink(1);
		Settlement settlement = Settlements.create(player.getUUID(), name, level.dimension(), target, System.currentTimeMillis());
		Station station = Stations.place(type, level, target, player.getDirection().getOpposite(), null);
		station.put(OWNER_KEY, settlement.id);
		Vec3 at = Vec3.atCenterOf(target);
		Sfx.burst(level, at.add(0, 1, 0), ParticleTypes.END_ROD, 40, 0.25);
		Sfx.play(level, at, SoundEvents.BEACON_ACTIVATE, 1f, 1.2f);
		Tags.refreshAll();
		Sys.broadcast("Outstation registered: " + settlement.name + ".");
		Txt.send(player, "&7Members can join within " + Config.get().settlementLapseDays + " days. Invite a friend with &f/town invite <player>&7, or open the Cornerstone for the town menu.");
	}

	private static void dress(Scene host, Station station) {
		Settlement start = Settlements.byId(station.get(OWNER_KEY));
		FloatingItem banner = Dressing.floatingItem(host, banner(start), 0.95);
		FloatingItem emblem = FloatingItem.levitate(host.level(), host.pos(), new ItemStack(emblem(start)),
			new FloatingItem.Options(EMBLEM_HEIGHT, 0.05, 0.4f, 80, 10));
		host.onEnd(emblem::stop);
		Billboard label = Dressing.label(host, 2.1, lines(start));
		int[] shown = {start == null ? 0 : start.tier};
		String[] colour = {start == null ? "" : start.color};
		host.every(20, () -> {
			Settlement now = Settlements.byId(station.get(OWNER_KEY));
			label.setLines(lines(now));
			if (now != null && (now.tier != shown[0] || !now.color.equals(colour[0]))) {
				shown[0] = now.tier;
				colour[0] = now.color;
				banner.setItem(banner(now));
				emblem.setItem(new ItemStack(emblem(now)));
				emblem.flash(0xFFD700);
			}
		});
	}

	private static List<Component> lines(@Nullable Settlement settlement) {
		if (settlement == null) {
			return List.of(Txt.of("&7Unclaimed Cornerstone"), Txt.of("&8Outstation Marker"));
		}
		return List.of(Txt.of("&l" + ClaimRules.coloured(settlement)), Txt.of("&8Outstation Marker"), Txt.of("&7" + Tiers.of(settlement.tier).name() + " &8" + Txt.roman(settlement.tier)));
	}

	private static ItemStack banner(@Nullable Settlement settlement) {
		DyeColor dye = settlement == null ? DyeColor.WHITE : DyeColor.byName(settlement.color, DyeColor.WHITE);
		return new ItemStack(Items.BANNER.pick(dye));
	}

	private static Item emblem(@Nullable Settlement settlement) {
		return EMBLEMS.get(Math.clamp(settlement == null ? 0 : settlement.tier - 1, 0, EMBLEMS.size() - 1));
	}
}
