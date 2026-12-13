package com.civilcraft.world.miscopy;

import com.civilcraft.core.Perms;
import com.civilcraft.core.config.Config;
import com.civilcraft.core.text.Txt;
import com.civilcraft.mobs.Danger;
import com.civilcraft.settlement.Settlements;
import com.civilcraft.world.capitol.Capitol;
import com.mojang.brigadier.CommandDispatcher;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.Level;

/**
 * Things that came out of the copy wrong, more of them the further from the Capitol. Every effect reads the
 * fidelity of the spot through {@link #fidelity}, which is 100 (nothing happens) in the Capitol Lands, in other
 * dimensions and inside a settlement claim.
 */
public final class Miscopy {
	private Miscopy() {
	}

	public static void init() {
		Creatures.init();
		Floaters.init();
		Sunrise.init();
		ServerLifecycleEvents.SERVER_STARTED.register(server -> Pegs.register(server.overworld()));
		ServerLifecycleEvents.SERVER_STOPPED.register(server -> {
			Floaters.reset();
			Sunrise.reset();
		});
		CommandRegistrationCallback.EVENT.register((dispatcher, context, selection) -> register(dispatcher));
	}

	static boolean isOverworld(ServerLevel level) {
		return level.dimension() == Level.OVERWORLD;
	}

	/** Fidelity here, or 100 where no miscopy effect applies at all. */
	public static int fidelity(ServerLevel level, BlockPos pos) {
		int fidelity = fidelityIgnoringClaims(level, pos);
		return fidelity < 100 && Settlements.at(level, pos) != null ? 100 : fidelity;
	}

	/** As {@link #fidelity}, without the claim lookup: for scanning many chunks cheaply. */
	static int fidelityIgnoringClaims(ServerLevel level, BlockPos pos) {
		if (!isOverworld(level)) {
			return 100;
		}
		double distance = Danger.distance(level, pos);
		return Danger.ring(distance).index() == 0 ? 100 : Danger.fidelity(distance, Danger.borderRadius(level));
	}

	private static void register(CommandDispatcher<CommandSourceStack> dispatcher) {
		dispatcher.register(Commands.literal("cca").then(Commands.literal("miscopy").requires(Perms.admin())
			.then(Commands.literal("here").executes(context -> {
				ServerPlayer player = context.getSource().getPlayerOrException();
				report(player);
				return 1;
			}))
			.then(Commands.literal("sunrise").executes(context -> {
				Sunrise.play(context.getSource().getPlayerOrException());
				context.getSource().sendSystemMessage(Txt.of("&7Second sunrise playing for you."));
				return 1;
			}))));
	}

	private static void report(ServerPlayer player) {
		ServerLevel level = player.level();
		BlockPos pos = player.blockPosition();
		Config config = Config.get();
		int fidelity = fidelity(level, pos);
		say(player, "&7Fidelity here: &f" + fidelity + "&7 (" + Danger.ring(Danger.distance(level, pos)).name() + ")");
		if (fidelity >= 100) {
			say(player, "&7No miscopy effects apply here.");
		} else {
			double spread = MiscopyRules.scaleSpread(fidelity, config.miscopyScaleSpread);
			say(player, "&7Sizes: &f" + String.format("%.2f", 1 - spread) + " to " + String.format("%.2f", 1 + spread));
			say(player, "&7Watchers: &f" + String.format("%.1f", MiscopyRules.watcherChance(fidelity, config.miscopyWatcherChance) * 100) + "% of passive animals");
			ChunkPos chunk = player.chunkPosition();
			MiscopyRules.Floater floater = MiscopyRules.floater(chunk.x(), chunk.z(), fidelity, config.miscopyFloaterChance);
			say(player, "&7Floaters: &f" + String.format("%.1f", MiscopyRules.floaterChance(fidelity, config.miscopyFloaterChance) * 100) + "% of chunks, this chunk "
				+ (floater == null ? "has none" : "has " + floater.pieces().size() + " block(s) " + floater.lift() + " up"));
		}
		BlockPos centre = Capitol.center();
		MiscopyRules.Peg nearest = null;
		double best = Double.MAX_VALUE;
		for (MiscopyRules.Peg peg : MiscopyRules.pegs(centre.getX(), centre.getZ())) {
			double d = Math.hypot(peg.x() - pos.getX(), peg.z() - pos.getZ());
			if (d < best) {
				best = d;
				nearest = peg;
			}
		}
		say(player, "&7Nearest peg: &f" + nearest.distance() + " m " + nearest.compass() + "&7, " + Math.round(best) + " blocks away");
		say(player, "&7Second sunrise: &f" + (Sunrise.applies(player) ? "yes, at dawn" : "no"));
	}

	private static void say(ServerPlayer player, String text) {
		player.sendSystemMessage(Txt.of(text));
	}
}
