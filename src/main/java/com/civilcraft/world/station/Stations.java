package com.civilcraft.world.station;

import com.civilcraft.core.Tasks;
import com.civilcraft.core.data.JsonStore;
import com.civilcraft.core.text.Txt;
import com.civilcraft.vfx.Clickable;
import com.civilcraft.vfx.Scene;
import com.civilcraft.vfx.SceneVfx;
import com.civilcraft.vfx.WorldProps;
import com.civilcraft.world.protect.Protection;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import org.jspecify.annotations.Nullable;

/** Every placed station: saved, protected, and dressed with displays whenever its chunk is loaded. */
public final class Stations {
	static final JsonStore<StationData> STORE = JsonStore.open("stations.json", StationData.class, StationData::new);

	private static final String PROP = "station";
	private static final int TICK_PERIOD = 20;
	private static final int LOOK_PERIOD = 5;

	private Stations() {
	}

	public static void init() {
		Workbench.register();
		NoticeBoard.register();
		// Ahead of the admin override, so not even an op knocks a station block out by accident.
		Protection.addRule(Protection.FIRST - 100, query -> switch (query.action()) {
			case BREAK, PLACE, EXPLOSION, MACHINE -> at(query.level(), query.pos()) != null
				? Protection.Verdict.deny("&cThat is part of a station.") : Protection.Verdict.PASS;
			default -> Protection.Verdict.PASS;
		});
		Interaction.init();
		StationCommand.init();
		ServerLifecycleEvents.SERVER_STARTED.register(Stations::start);
	}

	/**
	 * Puts a station into the world and returns it, or null when something already stands on that spot.
	 * Block stations replace whatever is at {@code pos} with their block.
	 */
	public static @Nullable Station place(StationType type, ServerLevel level, BlockPos pos, Direction facing, @Nullable UUID owner) {
		if (at(level, pos) != null) {
			return null;
		}
		Station station = new Station(type, level.dimension(), pos, facing, owner);
		STORE.get().add(station);
		STORE.markDirty();
		if (type.block() != null) {
			level.setBlockAndUpdate(pos, blockState(type.block(), facing));
		}
		dress(level, station);
		return station;
	}

	/** Takes the station away without ceremony; a block station's block is cleared and drops nothing. */
	public static void remove(Station station) {
		STORE.get().remove(station);
		STORE.markDirty();
		ServerLevel level = levelOf(station);
		if (level != null) {
			WorldProps.remove(level, station.pos, PROP);
			StationType type = station.type();
			if (type != null && type.block() != null && level.getBlockState(station.pos).is(type.block())) {
				level.removeBlock(station.pos, false);
			}
		}
	}

	/** Moves a station to another spot and keeps all it holds. False when a station already stands there. */
	public static boolean move(Station station, ServerLevel level, BlockPos pos, Direction facing) {
		if (at(level, pos) != null) {
			return false;
		}
		StationType type = station.type();
		WorldProps.remove(level, station.pos, PROP);
		if (type != null && type.block() != null && level.getBlockState(station.pos).is(type.block())) {
			level.removeBlock(station.pos, false);
		}
		STORE.get().remove(station);
		station.pos = pos.immutable();
		station.facing = facing;
		STORE.get().add(station);
		STORE.markDirty();
		if (type != null && type.block() != null) {
			level.setBlockAndUpdate(pos, blockState(type.block(), facing));
		}
		dress(level, station);
		return true;
	}

	/** Remove, after telling the type who picked it up so it can hand something back. */
	public static void pickUp(ServerPlayer by, Station station) {
		if (at(by.level(), station.pos) != station) {
			return;
		}
		StationType type = station.type();
		if (type != null && type.pickUp() != null) {
			type.pickUp().accept(by, station);
		}
		remove(station);
	}

	public static @Nullable Station at(ServerLevel level, BlockPos pos) {
		return STORE.get().at(level.dimension(), pos);
	}

	/** The closest station within {@code radius} blocks of {@code pos}; {@code type} may be null for any type. */
	public static @Nullable Station nearest(ServerLevel level, BlockPos pos, @Nullable StationType type, double radius) {
		Station best = null;
		double bestDistance = radius * radius;
		for (Station station : STORE.get().in(level.dimension())) {
			double distance = station.pos.distSqr(pos);
			if (distance <= bestDistance && (type == null || station.type.equals(type.id()))) {
				best = station;
				bestDistance = distance;
			}
		}
		return best;
	}

	public static List<Station> ofType(StationType type) {
		List<Station> found = new ArrayList<>();
		for (Station station : STORE.get().all()) {
			if (station.type.equals(type.id())) {
				found.add(station);
			}
		}
		return found;
	}

	public static List<Station> all() {
		return List.copyOf(STORE.get().all());
	}

	static Iterable<Station> in(ServerLevel level) {
		return STORE.get().in(level.dimension());
	}

	static void markDirty() {
		STORE.markDirty();
	}

	static @Nullable ServerLevel levelOf(Station station) {
		return Tasks.server().getLevel(station.dimension);
	}

	private static void start(MinecraftServer server) {
		for (Station station : STORE.get().all()) {
			ServerLevel level = server.getLevel(station.dimension);
			if (level != null && station.type() != null) {
				dress(level, station);
			}
		}
		Tasks.every(TICK_PERIOD, Stations::tick);
	}

	/** Registers the station's displays; they are built now if the chunk is loaded, and again at every later load. */
	private static void dress(ServerLevel level, Station station) {
		WorldProps.put(level, station.pos, PROP, () -> build(level, station));
	}

	private static Scene build(ServerLevel level, Station station) {
		StationType type = station.type();
		Scene host = Scene.at(level, station.anchor()).budget(SceneVfx.Kind.ESSENTIAL, 2);
		Clickable.Handler click = (player, attack) -> Interaction.click(player, station, attack);
		if (type.isNpc()) {
			NpcBody body = new NpcBody(type.body(), type.profession(), Txt.of(type.name()), station.facing.toYRot(), click);
			host.add(body);
			host.every(LOOK_PERIOD, () -> body.watch(level, host.pos()));
		} else {
			Clickable.attach(host, 1.0f, 1.6f, click);
		}
		type.dress().accept(host, station);
		return host.start();
	}

	/** Once a second: runs the type tick and puts back a block that something removed behind our back. */
	private static void tick() {
		MinecraftServer server = Tasks.server();
		for (Station station : new ArrayList<>(STORE.get().all())) {
			StationType type = station.type();
			ServerLevel level = server.getLevel(station.dimension);
			if (type == null || level == null || level.getChunkSource().getChunkNow(station.pos.getX() >> 4, station.pos.getZ() >> 4) == null) {
				continue;
			}
			if (type.block() != null && !level.getBlockState(station.pos).is(type.block())) {
				level.setBlockAndUpdate(station.pos, blockState(type.block(), station.facing));
			}
			if (type.tick() != null) {
				type.tick().accept(station);
			}
		}
	}

	private static BlockState blockState(Block block, Direction facing) {
		BlockState state = block.defaultBlockState();
		return state.hasProperty(BlockStateProperties.HORIZONTAL_FACING) ? state.setValue(BlockStateProperties.HORIZONTAL_FACING, facing) : state;
	}
}
