package com.civilcraft.core;

import java.util.function.Predicate;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.permissions.Permissions;

public final class Perms {
	private Perms() {
	}

	/** For {@code .requires(Perms.admin())} on admin and debug commands. */
	public static Predicate<CommandSourceStack> admin() {
		return source -> source.permissions().hasPermission(Permissions.COMMANDS_GAMEMASTER);
	}

	public static boolean isAdmin(ServerPlayer player) {
		return player.permissions().hasPermission(Permissions.COMMANDS_GAMEMASTER);
	}
}
