package com.civilcraft.world.nether;

import com.civilcraft.core.Tasks;
import com.civilcraft.core.Tester;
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
 * The Nether as somewhere that pushes back. Three things make it so: {@link Heat}, which builds on anyone who stays;
 * {@link NetherHazards}, what each kind of ground does to the people standing on it; and {@link NetherMobs}, stronger
 * mobs, the marked ones among them and the Stoker. {@link NetherLoot} puts what they shed into the chests down there.
 * The gear that answers all of it is in {@code NetherGear}.
 */
public final class Nether {
	/** The armour sets and relics of the nether batch that heat and the hazards ask about. */
	public static final String KILNPLATE = "kilnplate";
	public static final String SOULWICK = "soulwick";
	public static final String WARPSTRIDE = "warpstride";
	public static final String COIL = "coolant_coil";
	public static final String VEIL = "ash_veil";

	/** The five kinds of ground, with how fast heat builds on each against the open wastes. */
	public enum Zone {
		WASTES(1.0), DELTAS(1.75), VALLEY(0.5), CRIMSON(1.0), WARPED(0.6);

		public final double heat;

		Zone(double heat) {
			this.heat = heat;
		}
	}

	private Nether() {
	}

	public static void init() {
		Heat.init();
		NetherHazards.init();
		NetherMobs.init();
		NetherLoot.init();
		ServerLifecycleEvents.SERVER_STARTED.register(server -> Tasks.every(20, Nether::second));
	}

	private static void second() {
		for (ServerPlayer player : Tasks.server().getPlayerList().getPlayers()) {
			Heat.tick(player);
			NetherHazards.tick(player);
		}
	}

	public static boolean in(ServerPlayer player) {
		return player.level().dimension() == Level.NETHER;
	}

	/** Whether the place can hurt this player at all: not in creative, not watching, not an admin in tester mode. */
	public static boolean exposed(ServerPlayer player) {
		return player.isAlive() && !player.isCreative() && !player.isSpectator() && !Tester.isActive(player);
	}

	public static Zone zone(ServerLevel level, BlockPos pos) {
		Holder<Biome> biome = level.getBiome(pos);
		if (biome.is(Biomes.BASALT_DELTAS)) {
			return Zone.DELTAS;
		}
		if (biome.is(Biomes.SOUL_SAND_VALLEY)) {
			return Zone.VALLEY;
		}
		if (biome.is(Biomes.CRIMSON_FOREST)) {
			return Zone.CRIMSON;
		}
		return biome.is(Biomes.WARPED_FOREST) ? Zone.WARPED : Zone.WASTES;
	}

	/** How many pieces of a set the player wears. */
	public static int pieces(ServerPlayer player, String setId) {
		ArmorSet set = Sets.find(setId);
		return set == null ? 0 : Sets.worn(player, set);
	}
}
