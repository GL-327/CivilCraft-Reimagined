package com.civilcraft.world.tunnel;

import com.civilcraft.CivilCraft;
import com.civilcraft.core.Ids;
import com.civilcraft.core.Perms;
import com.civilcraft.core.Tasks;
import com.civilcraft.core.config.Config;
import com.civilcraft.core.player.ProfileKey;
import com.civilcraft.core.player.Profiles;
import com.civilcraft.core.text.Txt;
import com.civilcraft.level.PlayerLevels;
import com.civilcraft.vfx.Clickable;
import com.civilcraft.vfx.Scene;
import com.civilcraft.vfx.SceneVfx;
import com.civilcraft.world.capitol.Capitol;
import com.civilcraft.world.station.Dressing;
import com.civilcraft.world.tunnel.device.Landing;
import com.civilcraft.world.tunnel.device.Travel;
import com.civilcraft.world.tunnel.run.Gateway;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.Set;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.RegistryAccess;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.biome.MultiNoiseBiomeSource;
import net.minecraft.world.level.biome.MultiNoiseBiomeSourceParameterLists;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.dimension.DimensionType;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.NoiseGeneratorSettings;
import net.minecraft.world.phys.Vec3;
import xyz.nucleoid.fantasy.Fantasy;
import xyz.nucleoid.fantasy.RuntimeLevelConfig;
import xyz.nucleoid.fantasy.RuntimeLevelHandle;

/**
 * The 124 copies as worlds people can walk into. A copy is opened the first time someone goes there and closed again a
 * couple of minutes after the last person leaves, so only the copies in use are loaded. Their files are cleared on start.
 */
public final class CopyWorlds {
	private static final ResourceKey<DimensionType> TYPE = ResourceKey.create(Registries.DIMENSION_TYPE, Ids.of("copy"));
	private static final ResourceKey<DimensionType> HEAVEN_TYPE = ResourceKey.create(Registries.DIMENSION_TYPE, Ids.of("heaven"));
	private static final ProfileKey<Walked> WALKED = ProfileKey.of("copies_walked", Walked.class, Walked::new);
	private static final int SWEEP_TICKS = 100;
	private static final int IDLE_TICKS = 20 * 120;
	private static final float GATE_SIZE = 0.6f;
	private static final int SEARCH = 12;

	/** The deepest copy someone has walked to, saved on their profile. */
	static final class Walked {
		int deepest;
	}

	private static final class Open {
		final RuntimeLevelHandle handle;
		final BlockPos gate;
		final Scene scene;
		int idle;

		Open(RuntimeLevelHandle handle, BlockPos gate, Scene scene) {
			this.handle = handle;
			this.gate = gate;
			this.scene = scene;
		}
	}

	private static final Map<Integer, Open> OPEN = new HashMap<>();

	private CopyWorlds() {
	}

	static void init() {
		ServerLifecycleEvents.SERVER_STARTED.register(server -> Tasks.every(SWEEP_TICKS, CopyWorlds::sweep));
		ServerLifecycleEvents.SERVER_STOPPED.register(server -> OPEN.clear());
		// A copy is not kept, so nobody is left saved inside one: they wake at the site instead.
		ServerPlayConnectionEvents.DISCONNECT.register((handler, server) -> leave(handler.player));
		ServerLifecycleEvents.SERVER_STOPPING.register(server -> List.copyOf(server.getPlayerList().getPlayers()).forEach(CopyWorlds::leave));
	}

	private static void leave(ServerPlayer player) {
		if (player.level() instanceof ServerLevel level && Tunnel.isCopy(level) && !Copies.inPlot(level, player.blockPosition())) {
			home(player);
		}
	}

	/** The world of {@code copy}, opened now if nobody is in it. */
	public static ServerLevel open(int copy) {
		return opened(copy).handle.asLevel();
	}

	public static boolean isOpen(int copy) {
		return OPEN.containsKey(copy);
	}

	/** The copies loaded right now, shallowest first. */
	public static List<Integer> openCopies() {
		return OPEN.keySet().stream().sorted().toList();
	}

	public static int deepest(ServerPlayer player) {
		return Profiles.of(player).get(WALKED).deepest;
	}

	/**
	 * Whether the system lets {@code player} into {@code copy}: every copy down to 100, copy 101 for a file of at least
	 * {@link Config#heavenLevel} and nothing past it. Admins go anywhere the system opens.
	 */
	public static boolean mayEnter(ServerPlayer player, int copy) {
		if (copy < 1 || copy > Depth.HEAVEN) {
			return false;
		}
		return copy <= Depth.LAST_OPEN || Perms.isAdmin(player) || PlayerLevels.level(player) >= Config.get().heavenLevel;
	}

	/** Takes {@code player} to the tunnel at the point of entry of {@code copy}, if the system lets them in. */
	public static void send(ServerPlayer player, int copy) {
		send(player, copy, false);
	}

	/** As {@link #send(ServerPlayer, int)}; an admin command passes {@code anyOpen} to go to any copy the system opens, 101 included. */
	public static void send(ServerPlayer player, int copy, boolean anyOpen) {
		if (!(anyOpen && copy >= 1 && copy <= Depth.HEAVEN) && !mayEnter(player, copy)) {
			Txt.actionBar(player, copy > Depth.HEAVEN ? "&7The system has no copy " + copy + "." : "&cThe system will not open copy " + copy + ".");
			return;
		}
		Open open = opened(Depth.check(copy));
		ServerLevel level = open.handle.asLevel();
		Walked walked = Profiles.of(player).get(WALKED);
		if (copy > walked.deepest) {
			walked.deepest = copy;
			Profiles.of(player).markDirty();
		}
		// Never the void and never a run's standing copy: the spot is checked and a small floor is laid if there is none.
		Vec3 at = Landing.inCopy(level, open.gate, 0, 4);
		player.teleportTo(level, at.x, at.y, at.z, Set.of(), 180, 0, true);
		Txt.actionBar(player, Depth.heaven(copy) ? "&dCopy 101 &7came from somewhere else" : "&7Copy " + copy + " &8| &7Fidelity &f" + Depth.fidelity(copy) + "%");
	}

	/**
	 * Back to the server world: to the spot the transit device took the player from when it did, otherwise to the tunnel site at
	 * the Capitol.
	 */
	public static void home(ServerPlayer player) {
		if (!Travel.restore(player)) {
			capitol(player);
		}
	}

	/** To the tunnel site in the server world, on safe ground. */
	public static void capitol(ServerPlayer player) {
		ServerLevel overworld = Tasks.server().overworld();
		BlockPos centre = Capitol.center();
		BlockPos spot = Landing.near(overworld, centre.getX(), centre.getZ(), 8, pos -> true);
		if (spot == null) {
			spot = Landing.surface(overworld, centre.getX(), centre.getZ());
		}
		player.teleportTo(overworld, spot.getX() + 0.5, spot.getY(), spot.getZ() + 0.5, Set.of(), player.getYRot(), 0, true);
	}

	private static Open opened(int copy) {
		Open open = OPEN.get(copy);
		if (open != null) {
			return open;
		}
		MinecraftServer server = Tasks.server();
		RegistryAccess access = server.registryAccess();
		BlockPos centre = Capitol.center();
		Wear wear = new Wear(copy, server.overworld().getSeed(), centre.getX(), centre.getZ());
		var biomes = access.lookupOrThrow(Registries.BIOME);
		MultiNoiseBiomeSource overworld = MultiNoiseBiomeSource.createFromPreset(
			access.lookupOrThrow(Registries.MULTI_NOISE_BIOME_SOURCE_PARAMETER_LIST).getOrThrow(MultiNoiseBiomeSourceParameterLists.OVERWORLD));
		var settings = access.lookupOrThrow(Registries.NOISE_SETTINGS).getOrThrow(NoiseGeneratorSettings.OVERWORLD);
		CopyGenerator generator;
		if (Depth.heaven(copy)) {
			// The same ground as the original, grown over by a world that had a big bang of its own.
			generator = new CopyGenerator(new HeavenBiomes(overworld, biomes), settings, wear, false);
		} else if (Config.get().copyTerrainFaults) {
			List<Holder<Biome>> voids = new ArrayList<>();
			for (int i = 1; i <= 4; i++) {
				biomes.get(ResourceKey.create(Registries.BIOME, Ids.of("copy_" + i))).ifPresent(voids::add);
			}
			generator = new CopyGenerator(new CopyBiomes(overworld, voids, wear), settings, wear, true);
		} else {
			// The ground is the original world's exactly. What goes wrong in a copy is what lives in it.
			generator = new CopyGenerator(overworld, settings, wear, false);
		}
		RuntimeLevelConfig config = new RuntimeLevelConfig()
			.setDimensionType(Depth.heaven(copy) ? HEAVEN_TYPE : TYPE)
			.setGenerator(generator)
			.setSeed(wear.seed())
			.mirrorOverworldGameState();
		RuntimeLevelHandle handle = Fantasy.get(server).getOrOpenPersistentLevel(Copies.dimension(copy).identifier(), config);
		ServerLevel level = handle.asLevel();
		BlockPos gate = arrival(level, centre);
		open = new Open(handle, gate, gate(level, gate, copy));
		OPEN.put(copy, open);
		CivilCraft.LOGGER.info("Opened copy {} with its tunnel at {}", copy, gate.toShortString());
		return open;
	}

	/** Dry ground nearest the point of entry, with a small floor laid if the copy left none there. */
	private static BlockPos arrival(ServerLevel level, BlockPos centre) {
		for (int r = 0; r <= SEARCH; r += 2) {
			for (int dx = -r; dx <= r; dx += 2) {
				for (int dz = -r; dz <= r; dz += 2) {
					if (Math.max(Math.abs(dx), Math.abs(dz)) != r) {
						continue;
					}
					int x = centre.getX() + dx, z = centre.getZ() + dz;
					int y = level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x, z);
					BlockState below = level.getBlockState(new BlockPos(x, y - 1, z));
					if (y > level.getMinY() + 1 && y < level.getMaxY() - 8 && !below.isAir() && below.getFluidState().isEmpty()) {
						return new BlockPos(x, y, z);
					}
				}
			}
		}
		int y = Math.max(level.getSeaLevel() + 1, level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, centre.getX(), centre.getZ()));
		for (int dx = -2; dx <= 2; dx++) {
			for (int dz = -2; dz <= 6; dz++) {
				level.setBlock(new BlockPos(centre.getX() + dx, y - 1, centre.getZ() + dz), Blocks.STONE.defaultBlockState(), 2);
			}
		}
		return new BlockPos(centre.getX(), y, centre.getZ());
	}

	/** The tunnel was copied with everything else, so every copy has one at its point of entry. */
	private static Scene gate(ServerLevel level, BlockPos at, int copy) {
		Scene host = Scene.at(level, Vec3.atBottomCenterOf(at)).budget(SceneVfx.Kind.ESSENTIAL, 14);
		Gateway.build(host, Gateway.OPEN_COLOUR, GATE_SIZE);
		Clickable.attach(host, 2.6f, 4.4f, (player, attack) -> new CopyGateMenu(player, copy).open());
		Dressing.label(host, 7 * GATE_SIZE + 0.9, Txt.of("&b&lCOPY " + copy + " &7" + Depth.fidelity(copy) + "%"));
		return host.start();
	}

	private static void sweep() {
		for (Iterator<Map.Entry<Integer, Open>> it = OPEN.entrySet().iterator(); it.hasNext(); ) {
			Map.Entry<Integer, Open> entry = it.next();
			Open open = entry.getValue();
			ServerLevel level = open.handle.asLevel();
			if (!level.players().isEmpty() || Copies.usedIn(level)) {
				open.idle = 0;
				continue;
			}
			open.idle += SWEEP_TICKS;
			if (open.idle >= IDLE_TICKS) {
				open.scene.stop();
				if (Depth.heaven(entry.getKey())) {
					// Copy 101 puts itself back. Once everyone has gone it is thrown away, and the next to come finds it whole.
					open.handle.delete();
				} else {
					open.handle.unload();
				}
				it.remove();
				CivilCraft.LOGGER.info("Closed copy {}", entry.getKey());
			}
		}
	}
}
