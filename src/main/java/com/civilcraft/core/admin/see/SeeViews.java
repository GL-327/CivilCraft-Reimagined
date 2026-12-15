package com.civilcraft.core.admin.see;

import com.civilcraft.core.Perms;
import com.civilcraft.core.text.Txt;
import com.civilcraft.echest.VirtualEchest;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.fabricmc.fabric.api.entity.event.v1.ServerPlayerEvents;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.arguments.EntityArgument;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.SimpleMenuProvider;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ChestMenu;

/**
 * Admin views of another player's things: {@code /invsee <player>}, {@code /backpack see <player>} and
 * {@code /backpack vanilla <player>} for the vanilla ender chest (also under {@code /bp}).
 *
 * <p>Every view shows the real containers of the player it is about, never a copy, so a stack that is moved in a view
 * is moved for the player too and nothing can be duplicated. A view closes when that player logs out.
 */
public final class SeeViews {
	/** An open window of an admin onto a player's vanilla container. */
	private record Watch(ServerPlayer admin, AbstractContainerMenu menu) {
		boolean open() {
			return admin.containerMenu == menu;
		}
	}

	private static final Map<UUID, List<Watch>> WATCHES = new HashMap<>();

	private SeeViews() {
	}

	public static void init() {
		CommandRegistrationCallback.EVENT.register((dispatcher, buildContext, selection) -> dispatcher.register(Commands.literal("invsee")
			.requires(Perms.admin())
			.then(Commands.argument("player", EntityArgument.player()).executes(context -> {
				ServerPlayer admin = context.getSource().getPlayerOrException();
				ServerPlayer target = EntityArgument.getPlayer(context, "player");
				if (target == admin) {
					context.getSource().sendFailure(Component.literal("That is your own pack. Open your inventory instead."));
					return 0;
				}
				InvView.open(admin, target);
				return 1;
			}))));
		ServerPlayerEvents.LEAVE.register(SeeViews::targetLeft);
	}

	/** {@code see <player>}: the target's virtual ender chest pages. */
	public static LiteralArgumentBuilder<CommandSourceStack> echestSee() {
		return Commands.literal("see").requires(Perms.admin())
			.then(Commands.argument("player", EntityArgument.player()).executes(context -> {
				ServerPlayer admin = context.getSource().getPlayerOrException();
				VirtualEchest.openFor(admin, EntityArgument.getPlayer(context, "player"), 0);
				return 1;
			}));
	}

	/** {@code vanilla <player>}: the target's ordinary ender chest, the one every ender chest block opens. */
	public static LiteralArgumentBuilder<CommandSourceStack> vanillaSee() {
		return Commands.literal("vanilla").requires(Perms.admin())
			.then(Commands.argument("player", EntityArgument.player()).executes(context -> {
				ServerPlayer admin = context.getSource().getPlayerOrException();
				openVanilla(admin, EntityArgument.getPlayer(context, "player"));
				return 1;
			}));
	}

	private static void openVanilla(ServerPlayer admin, ServerPlayer target) {
		admin.openMenu(new SimpleMenuProvider((id, inventory, player) -> ChestMenu.threeRows(id, inventory, target.getEnderChestInventory()),
			Component.literal(target.getPlainTextName() + "'s Ender Chest")));
		watch(target, admin);
	}

	/** Remembers that {@code admin} has {@code target}'s container open, so it can be closed when the target leaves. */
	static void watch(ServerPlayer target, ServerPlayer admin) {
		List<Watch> list = WATCHES.computeIfAbsent(target.getUUID(), id -> new ArrayList<>());
		list.removeIf(watch -> !watch.open());
		list.add(new Watch(admin, admin.containerMenu));
	}

	private static void targetLeft(ServerPlayer target) {
		List<Watch> list = WATCHES.remove(target.getUUID());
		if (list != null) {
			for (Watch watch : list) {
				if (watch.open()) {
					watch.admin.closeContainer();
					Txt.send(watch.admin, "&e" + target.getPlainTextName() + " logged out. The view was closed.");
				}
			}
		}
		VirtualEchest.closeAdminViews(target.getUUID());
	}

}
