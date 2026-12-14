package com.civilcraft.world.end;

import com.civilcraft.core.Tasks;
import com.civilcraft.core.Tester;
import com.civilcraft.core.config.Config;
import com.civilcraft.items.ArmorSet;
import com.civilcraft.items.Sets;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.biome.Biomes;

/**
 * The End as somewhere that pushes back, built the way the Nether is. {@link Thinning} builds on anyone who stays,
 * {@link EndHazards} marks the ground before it strikes, {@link EndMobs} makes what lives there stronger and marks some,
 * {@link EndLoot} puts what they shed into the chests and the stone, and {@link DragonFight} rebuilds the dragon on top of
 * the vanilla one. Nothing here changes terrain, so an End players have built in is left as it is.
 */
public final class End {
	public static final String PLUGWARDEN = "plugwarden";
	public static final String CHORUSGROWN = "chorusgrown";
	public static final String VOIDCALLER = "voidcaller";
	public static final String TETHER = "tether_line";

	/** The kinds of ground, with how fast thinning builds on each against the main island. */
	public enum Zone {
		MAIN(0.3), MIDLANDS(0.6), HIGHLANDS(0.7), BARRENS(0.9), SMALL(1.2);

		public final double thinning;

		Zone(double thinning) {
			this.thinning = thinning;
		}

		/** Whether this is outer ground: anything but the main island. */
		public boolean outer() {
			return this != MAIN;
		}
	}

	private End() {
	}

	public static void init() {
		Thinning.init();
		EndHazards.init();
		EndMobs.init();
		EndLoot.init();
		DragonFight.init();
		ServerLifecycleEvents.SERVER_STARTED.register(server -> Tasks.every(20, End::second));
	}

	private static void second() {
		for (ServerPlayer player : Tasks.server().getPlayerList().getPlayers()) {
			Thinning.tick(player);
			EndHazards.tick(player);
		}
	}

	public static boolean enabled() {
		return Config.get().endUpdate;
	}

	public static boolean in(ServerPlayer player) {
		return player.level().dimension() == Level.END;
	}

	/** Whether the place can hurt this player at all: not in creative, not watching, not an admin in tester mode. */
	public static boolean exposed(ServerPlayer player) {
		return player.isAlive() && !player.isCreative() && !player.isSpectator() && !Tester.isActive(player);
	}

	public static Zone zone(ServerLevel level, BlockPos pos) {
		Holder<Biome> biome = level.getBiome(pos);
		if (biome.is(Biomes.END_MIDLANDS)) {
			return Zone.MIDLANDS;
		}
		if (biome.is(Biomes.END_HIGHLANDS)) {
			return Zone.HIGHLANDS;
		}
		if (biome.is(Biomes.END_BARRENS)) {
			return Zone.BARRENS;
		}
		return biome.is(Biomes.SMALL_END_ISLANDS) ? Zone.SMALL : Zone.MAIN;
	}

	/** How many pieces of a set the player wears. */
	public static int pieces(ServerPlayer player, String setId) {
		ArmorSet set = Sets.find(setId);
		return set == null ? 0 : Sets.worn(player, set);
	}
}
