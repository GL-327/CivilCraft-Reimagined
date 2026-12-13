package com.civilcraft.core;

import com.civilcraft.core.anticheat.AntiCheat;
import com.civilcraft.core.config.Config;
import com.civilcraft.core.data.JsonStore;
import com.civilcraft.core.gui.MainMenu;
import com.civilcraft.core.gui.MenuCompass;
import com.civilcraft.core.gui.SettingsMenu;
import com.civilcraft.core.hud.ActionBar;
import com.civilcraft.core.hud.Sidebar;
import com.civilcraft.core.hud.TabMenu;
import com.civilcraft.core.player.Profiles;
import com.civilcraft.stats.Mana;
import com.civilcraft.stats.PlayerStats;
import com.civilcraft.stats.Fed;
import com.civilcraft.stats.StatsMenu;
import java.nio.file.Path;
import net.fabricmc.fabric.api.entity.event.v1.ServerPlayerEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.minecraft.world.level.storage.LevelResource;

/** Starts everything the rest of the mod stands on. Call once, first, from the mod initialiser. */
public final class Core {
	private static int minutesSinceSave;

	private Core() {
	}

	public static void init() {
		Tasks.init();
		Config.init();
		Profiles.init();
		PlayerStats.init();
		StatsMenu.init();
		Fed.init();
		Mana.init();
		Sidebar.init();
		TabMenu.init();
		SettingsMenu.init();
		ActionBar.init();
		MainMenu.init();
		MenuCompass.init();
		AntiCheat.init();

		ServerLifecycleEvents.SERVER_STARTING.register(server -> {
			Path root = server.getWorldPath(LevelResource.ROOT).resolve("civilcraft");
			JsonStore.loadAll(root);
			Profiles.start(root);
		});
		ServerLifecycleEvents.SERVER_STARTED.register(server -> {
			minutesSinceSave = 0;
			Tasks.every(20 * 60, Core::autosave);
		});
		// Inventories are saved by the game, coins and claims by us. Writing ours at the same moments (every world save and
		// every time a player leaves) means a crash rolls both back to the same point instead of leaving items without their price.
		ServerLifecycleEvents.AFTER_SAVE.register((server, flush, force) -> saveAll(true));
		// Profiles.init() already saves the leaving player's own profile on LEAVE without flushing all 26 world stores.
		ServerLifecycleEvents.SERVER_STOPPING.register(server -> saveAll(false));
		ServerLifecycleEvents.SERVER_STOPPED.register(server -> {
			// Players are gone by now; this catches anything changed while the server shut down.
			Profiles.stop();
			JsonStore.unloadAll();
		});
	}

	private static void autosave() {
		if (++minutesSinceSave >= Config.get().autosaveMinutes) {
			minutesSinceSave = 0;
			saveAll(true);
		}
	}

	private static void saveAll(boolean async) {
		JsonStore.saveAll(async);
		Profiles.saveAll();
	}
}
