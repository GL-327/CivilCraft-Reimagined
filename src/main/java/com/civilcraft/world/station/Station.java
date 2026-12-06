package com.civilcraft.world.station;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/** A placed station. Plain data, saved as is; what it looks like and does comes from its {@link StationType}. */
public final class Station {
	public UUID id;
	public String type;
	public ResourceKey<Level> dimension;
	/** The block of a block station, or the feet of an NPC. */
	public BlockPos pos;
	public Direction facing = Direction.SOUTH;
	public int level = 1;
	/** Null for public stations that only admins manage. */
	public @Nullable UUID owner;
	/** State the type wants to keep between restarts. */
	public Map<String, String> data = new HashMap<>();

	Station() {
	}

	Station(StationType type, ResourceKey<Level> dimension, BlockPos pos, Direction facing, @Nullable UUID owner) {
		this.id = UUID.randomUUID();
		this.type = type.id();
		this.dimension = dimension;
		this.pos = pos.immutable();
		this.facing = facing;
		this.owner = owner;
	}

	/** Null when the type is no longer registered; the station stays in the file but does nothing. */
	public @Nullable StationType type() {
		return StationTypes.get(type);
	}

	/** Where the displays stand: the top of the block, or the floor under an NPC. */
	public Vec3 anchor() {
		StationType t = type();
		return new Vec3(pos.getX() + 0.5, t != null && t.isNpc() ? pos.getY() : pos.getY() + 1.0, pos.getZ() + 0.5);
	}

	public @Nullable String get(String key) {
		return data.get(key);
	}

	public void put(String key, String value) {
		data.put(key, value);
		Stations.markDirty();
	}
}
