package com.civilcraft.world.tunnel;

import com.civilcraft.core.Perms;
import com.civilcraft.core.config.Config;
import com.civilcraft.world.capitol.Capitol;
import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import com.mojang.brigadier.exceptions.SimpleCommandExceptionType;
import java.util.HashMap;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.fabricmc.fabric.api.entity.event.v1.ServerPlayerEvents;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

/** {@code /cca tunnel preview <depth>}, {@code copy <n>}, {@code leave} and {@code list}. */
final class TunnelCommand {
	private record Visit(Copies.Handle copy, ResourceKey<Level> dimension, Vec3 pos, float yaw, float pitch) {
	}

	private static final Map<UUID, Visit> VISITS = new HashMap<>();

	private TunnelCommand() {
	}

	static void init() {
		CommandRegistrationCallback.EVENT.register((dispatcher, context, selection) -> dispatcher.register(Commands.literal("cca")
			.then(Commands.literal("tunnel").requires(Perms.admin())
				.then(Commands.literal("preview")
					.then(Commands.argument("depth", IntegerArgumentType.integer(1, Depth.runStops()))
						.executes(c -> preview(c.getSource(), IntegerArgumentType.getInteger(c, "depth")))))
				.then(Commands.literal("copy")
					.then(Commands.argument("copy", IntegerArgumentType.integer(1, Depth.COUNT))
						.executes(c -> {
							CopyWorlds.send(c.getSource().getPlayerOrException(), IntegerArgumentType.getInteger(c, "copy"));
							return 1;
						})))
				.then(Commands.literal("leave").executes(c -> leave(c.getSource().getPlayerOrException(), c.getSource())))
				.then(Commands.literal("list").executes(c -> list(c.getSource()))))));
		ServerPlayerEvents.LEAVE.register(player -> {
			if (VISITS.containsKey(player.getUUID())) {
				leave(player, null);
			}
		});
	}

	private static int preview(CommandSourceStack source, int depth) throws CommandSyntaxException {
		ServerPlayer player = source.getPlayerOrException();
		if (VISITS.containsKey(player.getUUID())) {
			leave(player, null);
		}
		ServerLevel overworld = source.getServer().overworld();
		source.sendSuccess(() -> Component.literal("Taking a copy of the Capitol, then degrading it to depth " + depth + "."), false);
		long seed = System.nanoTime();
		Copies.capture(overworld, Capitol.center(), Config.get().tunnelRadius).whenComplete((scan, error) -> {
			if (error != null) {
				source.sendFailure(Component.literal("The scan failed: " + error.getMessage()));
				return;
			}
			Copies.Handle copy = Copies.build(depth, scan, seed);
			copy.ready().whenComplete((done, failure) -> {
				if (failure != null) {
					source.sendFailure(Component.literal("The copy failed: " + failure.getMessage()));
					Copies.release(copy);
				} else if (player.isRemoved()) {
					Copies.release(copy);
				} else {
					VISITS.put(player.getUUID(), new Visit(copy, player.level().dimension(), player.position(), player.getYRot(), player.getXRot()));
					enter(player, copy);
					source.sendSuccess(() -> Component.literal("Copy " + depth + " is ready: " + copy.stats() + "."), false);
				}
			});
		});
		return 1;
	}

	private static int leave(ServerPlayer player, CommandSourceStack source) {
		Visit visit = VISITS.remove(player.getUUID());
		if (visit == null) {
			if (source != null) {
				source.sendFailure(Component.literal("You are not in a copy."));
			}
			return 0;
		}
		ServerLevel back = player.level().getServer().getLevel(visit.dimension());
		if (back != null) {
			player.teleportTo(back, visit.pos().x, visit.pos().y, visit.pos().z, Set.of(), visit.yaw(), visit.pitch(), true);
		}
		Copies.release(visit.copy());
		return 1;
	}

	private static int list(CommandSourceStack source) {
		var copies = Copies.active();
		if (copies.isEmpty()) {
			source.sendSuccess(() -> Component.literal("No copies are standing."), false);
		}
		for (Copies.Handle copy : copies) {
			source.sendSuccess(() -> Component.literal("Depth " + copy.depth() + " at " + copy.origin().toShortString() + ": "
				+ (copy.isReady() ? copy.stats() : "building")), false);
		}
		return copies.size();
	}

	private static void enter(ServerPlayer player, Copies.Handle copy) {
		player.teleportTo(copy.level(), copy.spot().getX() + 0.5, copy.spot().getY(), copy.spot().getZ() + 0.5, Set.of(), player.getYRot(), 0, true);
	}
}
