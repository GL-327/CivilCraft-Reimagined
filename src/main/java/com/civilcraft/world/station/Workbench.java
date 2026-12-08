package com.civilcraft.world.station;

import com.civilcraft.core.text.Txt;
import java.util.List;
import java.util.function.Consumer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import org.jspecify.annotations.Nullable;

/** The crafting station. The custom crafting menu lives with the items; it plugs in through {@link #setOpener}. */
public final class Workbench {
	private static @Nullable Consumer<ServerPlayer> opener;

	private Workbench() {
	}

	public static void setOpener(Consumer<ServerPlayer> opener) {
		Workbench.opener = opener;
	}

	static void register() {
		StationTypes.register(StationType.of("workbench", "&6Workbench")
			.block(Blocks.CRAFTING_TABLE)
			.prompt("Craft")
			.dress((host, station) -> {
				Dressing.floatingItem(host, new ItemStack(Items.CRAFTING_TABLE), 0.85);
				Dressing.label(host, 1.7, List.of(Txt.of("&6&lWorkbench"), Txt.of("&8Workshop")));
			})
			.onUse((player, station) -> {
				if (opener == null) {
					Txt.actionBar(player, "&7The workbench is being set up.");
				} else {
					opener.accept(player);
				}
			}));
	}
}
