package com.civilcraft.world.boss;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/**
 * Scripted flight for a boss body that is not a walker: it circles the arena at a height above the ground below it,
 * dives onto a spot, stays down for a while, rises to a great height. The mob has no AI, gravity or collision; this
 * moves it every tick, so it cannot snag on trees or terrain and needs no pathfinding.
 */
public final class Flight {
	private enum Mode {
		ORBIT, DIVE, LAND, ALOFT
	}

	private static final double ORBIT_EASE = 0.12;
	private static final double DIVE_EASE = 0.4;
	private static final double ALOFT_EASE = 0.05;
	private static final double ARRIVED = 0.8;

	private final Mob mob;
	private final ServerLevel level;
	private final Vec3 centre;
	private final double orbitRadius;
	private final double hover;
	private double speed = 0.03;
	private double angle;
	private Mode mode = Mode.ORBIT;
	private Vec3 spot = Vec3.ZERO;
	private int landTicks;
	private double aloft;

	public Flight(Mob mob, ServerLevel level, Vec3 centre, double orbitRadius, double hover) {
		this.mob = mob;
		this.level = level;
		this.centre = centre;
		this.orbitRadius = orbitRadius;
		this.hover = hover;
		this.angle = level.getRandom().nextDouble() * Math.PI * 2;
		mob.setNoAi(true);
		mob.setNoGravity(true);
		mob.noPhysics = true;
	}

	/** Radians a tick around the arena. */
	public void speed(double radiansPerTick) {
		this.speed = radiansPerTick;
	}

	public void orbit() {
		mode = Mode.ORBIT;
	}

	/** Swoops onto {@code ground}, stays there {@code stayTicks}, then goes back to circling. */
	public void dive(Vec3 ground, int stayTicks) {
		mode = Mode.DIVE;
		spot = ground;
		landTicks = stayTicks;
	}

	/** Climbs to {@code height} above the middle of the arena and hangs there. */
	public void rise(double height) {
		mode = Mode.ALOFT;
		aloft = height;
	}

	public boolean down() {
		return mode == Mode.LAND;
	}

	/** One step; the body turns to {@code lookAt} when given, else to where it is going. */
	public void tick(@Nullable Vec3 lookAt) {
		Vec3 now = mob.position();
		double wantX, wantY, wantZ, ease;
		switch (mode) {
			case ORBIT -> {
				angle += speed;
				wantX = centre.x + Math.cos(angle) * orbitRadius;
				wantZ = centre.z + Math.sin(angle) * orbitRadius;
				wantY = top(level, wantX, wantZ, centre.y) + hover;
				ease = ORBIT_EASE;
			}
			case DIVE, LAND -> {
				wantX = spot.x;
				wantY = spot.y;
				wantZ = spot.z;
				ease = DIVE_EASE;
				if (mode == Mode.DIVE && now.distanceToSqr(spot) < ARRIVED * ARRIVED) {
					mode = Mode.LAND;
				} else if (mode == Mode.LAND && --landTicks <= 0) {
					mode = Mode.ORBIT;
				}
			}
			default -> {
				wantX = centre.x;
				wantZ = centre.z;
				wantY = top(level, wantX, wantZ, centre.y) + aloft;
				ease = ALOFT_EASE;
			}
		}
		double x = now.x + (wantX - now.x) * ease, y = now.y + (wantY - now.y) * ease, z = now.z + (wantZ - now.z) * ease;
		Vec3 look = lookAt != null ? lookAt : new Vec3(wantX, wantY, wantZ);
		double dx = look.x - x, dz = look.z - z;
		if (dx * dx + dz * dz > 1e-3) {
			float yaw = (float) Math.toDegrees(Math.atan2(-dx, dz));
			mob.setYRot(yaw);
			mob.setYHeadRot(yaw);
			mob.setYBodyRot(yaw);
		}
		mob.setPos(x, y, z);
		mob.setDeltaMovement(Vec3.ZERO);
	}

	/** The top of the highest block (leaves and water included) at x, z; {@code fallback} when that chunk is not loaded. */
	public static double top(ServerLevel level, double x, double z, double fallback) {
		int bx = (int) Math.floor(x), bz = (int) Math.floor(z);
		return level.hasChunkAt(bx, bz) ? level.getHeight(Heightmap.Types.MOTION_BLOCKING, bx, bz) : fallback;
	}

	/** The top of the highest block that is not a leaf (water counts); {@code fallback} when that chunk is not loaded. */
	public static double ground(ServerLevel level, double x, double z, double fallback) {
		int bx = (int) Math.floor(x), bz = (int) Math.floor(z);
		return level.hasChunkAt(bx, bz) ? level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, bx, bz) : fallback;
	}
}
