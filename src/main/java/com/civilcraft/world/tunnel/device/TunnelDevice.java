package com.civilcraft.world.tunnel.device;

import com.civilcraft.core.config.Config;
import com.civilcraft.core.text.Txt;
import com.civilcraft.items.Ability;
import com.civilcraft.items.CustomItem;
import com.civilcraft.items.ItemKind;
import com.civilcraft.items.ItemTags;
import com.civilcraft.items.Look;
import com.civilcraft.items.Rarity;
import com.civilcraft.items.Recipe;
import com.civilcraft.items.Source;
import com.civilcraft.items.Station;
import com.civilcraft.items.Trigger;
import com.civilcraft.items.content.Costs;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.Items;

/**
 * The Copy Transit Device: a handheld that takes its owner to the copies and back without a run. How far it goes is
 * {@link DeviceRules}, what a trip costs in time is {@link Timing}, and what the copies ask is {@link Pressure}.
 */
public final class TunnelDevice {
	public static final String ID = "tunnel_device";
	/** The research node that unlocks it. */
	public static final String NODE = "explore_3";

	private TunnelDevice() {
	}

	public static void init() {
		Travel.init();
		Guards.init();
	}

	/** Defines the item and its recipe. Called with the other item tables. */
	public static void register() {
		ItemTags.file("Copy transit hardware | Hold for collection", ID);
		CustomItem.of(ID, "Copy Transit Device", ItemKind.CONSUMABLE, Rarity.MYTHIC)
			.look(Look.of(Items.RECOVERY_COMPASS).model("copy_transit_device").glint())
			.ability(Ability.of("Transit", Trigger.RIGHT_CLICK,
				"Opens a list of the copies you may go to, where you are and a way back. One click starts a short warm-up. Taking a hit breaks it.",
				use -> open(use.player())))
			.lore("&7A tunnel you can carry.",
				"&7It reads the copies the way the system does,",
				"&7and it will not take you past a guard you have not beaten.")
			.tier(5).stack(1).source(Source.CRAFTED).sell(6_000_000).register();
		Costs.of(Recipe.shapeless(ID, 1), "echo_lattice", 3, "stuck_pixel", 12, "torn_facet", 12, "refined_ender_pearl", 8, "runic_keystone", 1)
			.station(Station.ALTAR).register();
	}

	static boolean open(ServerPlayer player) {
		if (!Config.get().tunnelDevice) {
			Txt.actionBar(player, "&7The device is dormant.");
			return false;
		}
		DeviceMenu.open(player);
		return true;
	}
}
