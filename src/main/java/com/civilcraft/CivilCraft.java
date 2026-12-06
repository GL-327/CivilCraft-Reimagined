package com.civilcraft;

import net.fabricmc.api.ModInitializer;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class CivilCraft implements ModInitializer {
	public static final String MOD_ID = "civilcraft";
	public static final Logger LOGGER = LoggerFactory.getLogger(MOD_ID);

	@Override
	public void onInitialize() {
		LOGGER.info("CivilCraft Reimagined loading");
	}
}
