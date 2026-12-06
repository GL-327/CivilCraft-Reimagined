package com.civilcraft;

import com.civilcraft.core.Core;
import com.civilcraft.economy.Economy;
import com.civilcraft.items.CustomItems;
import com.civilcraft.vfx.SceneVfx;
import com.civilcraft.world.capitol.Capitol;
import com.civilcraft.world.protect.Protection;
import com.civilcraft.world.station.Stations;
import net.fabricmc.api.ModInitializer;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class CivilCraft implements ModInitializer {
	public static final String MOD_ID = "civilcraft";
	public static final Logger LOGGER = LoggerFactory.getLogger(MOD_ID);

	@Override
	public void onInitialize() {
		Core.init();
		SceneVfx.init();
		Economy.init();
		CustomItems.init();
		Protection.init();
		Stations.init();
		Capitol.init();
		LOGGER.info("CivilCraft Reimagined loaded");
	}
}
