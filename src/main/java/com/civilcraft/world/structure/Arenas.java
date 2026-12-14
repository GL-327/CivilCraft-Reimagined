package com.civilcraft.world.structure;

import com.civilcraft.CivilCraft;
import java.util.List;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.phys.AABB;
import org.jspecify.annotations.Nullable;

/**
 * The ground of a world boss: a spec placed where the fight is, read back in world coordinates with the turn applied, and
 * put back when the fight is over. The saved ground is the site record in {@code structure_sites.json}, so an arena a
 * fight left behind is put back when the server next starts. A spec that {@link Sites} never lists is an arena.
 */
public final class Arenas {
	/** A box of block coordinates in the world, both corners included. */
	public record Box(int minX, int minY, int minZ, int maxX, int maxY, int maxZ) {
		/** Whether the point is over the box, by its columns. */
		public boolean contains(double x, double z) {
			return x >= minX && x < maxX + 1 && z >= minZ && z < maxZ + 1;
		}

		public double centreX() {
			return (minX + maxX + 1) / 2.0;
		}

		public double centreZ() {
			return (minZ + maxZ + 1) / 2.0;
		}
	}

	/** A bollard of the Dry Harbour in the world, with the terrace it is on: {@code floor}, {@code shelf} or {@code quay}. */
	public record Bollard(BlockPos pos, String terrace) {
	}

	/** Either the arena or the one plain line that says why there is none. */
	public record Result(@Nullable Arena arena, @Nullable String refusal) {
	}

	/** One placed arena. Everything it hands out is in world coordinates, with the rotation of the site applied. */
	public static final class Arena {
		private final ServerLevel level;
		private final PlacedSite site;
		private final StructureSpec spec;

		private Arena(ServerLevel level, PlacedSite site, StructureSpec spec) {
			this.level = level;
			this.site = site;
			this.spec = spec;
		}

		public ServerLevel level() {
			return level;
		}

		public StructureSpec spec() {
			return spec;
		}

		public PlacedSite site() {
			return site;
		}

		/** The world y of spec y 0, the ground course. */
		public int ground() {
			return site.y;
		}

		public int rotation() {
			return site.rotation;
		}

		/** The block where a spec cell stands. */
		public BlockPos cell(int x, int y, int z) {
			int[] at = Placer.turn(spec, site.rotation, x, z);
			return new BlockPos(site.x + at[0], site.y + y, site.z + at[1]);
		}

		/** The box a box of spec cells covers once turned. */
		public Box box(int x0, int y0, int z0, int x1, int y1, int z1) {
			BlockPos a = cell(x0, y0, z0);
			BlockPos b = cell(x1, y1, z1);
			return new Box(Math.min(a.getX(), b.getX()), Math.min(a.getY(), b.getY()), Math.min(a.getZ(), b.getZ()),
				Math.max(a.getX(), b.getX()), Math.max(a.getY(), b.getY()), Math.max(a.getZ(), b.getZ()));
		}

		/** A named zone of the spec, or null when the spec has none of that name. */
		public @Nullable Box zone(String name) {
			StructureSpec.Zone zone = spec.zone(name);
			return zone == null ? null : box(zone.minX(), zone.minY(), zone.minZ(), zone.maxX(), zone.maxY(), zone.maxZ());
		}

		/** How many plots a side of the plot grid has. */
		public int plots() {
			StructureSpec.Anchors a = spec.anchors();
			return (spec.sizeX() - 2 * a.originX() + a.gutter()) / (a.plot() + a.gutter());
		}

		/** Plot ({@code column}, {@code row}) counted along the spec's own x and z, at the height of the ground course. */
		public Box plot(int column, int row) {
			StructureSpec.Anchors a = spec.anchors();
			int pitch = a.plot() + a.gutter();
			int x = a.originX() + column * pitch;
			int z = a.originZ() + row * pitch;
			return box(x, a.originY(), z, x + a.plot() - 1, a.originY(), z + a.plot() - 1);
		}

		/** The top block of the plinth. The boss stands on the face above it. */
		public BlockPos plinth() {
			StructureSpec.Anchors a = spec.anchors();
			return cell(a.plinthX(), a.plinthY(), a.plinthZ());
		}

		/** The Dry Harbour's anchors. Throws for a spec that has none. */
		public StructureSpec.Harbour harbour() {
			StructureSpec.Harbour harbour = spec.harbour();
			if (harbour == null) {
				throw new IllegalStateException(spec.id() + " has no basin");
			}
			return harbour;
		}

		/** The basin of the Dry Harbour from the top of the floor to the top of the quay. */
		public Box basin() {
			StructureSpec.Harbour h = harbour();
			return box(h.minX(), h.floorY() + 1, h.minZ(), h.maxX(), h.quayY(), h.maxZ());
		}

		public List<Bollard> bollards() {
			return harbour().bollards().stream().map(each -> new Bollard(cell(each.x(), each.y(), each.z()), each.terrace())).toList();
		}

		/** The cell the tide drains to. */
		public BlockPos sump() {
			StructureSpec.Harbour h = harbour();
			return cell(h.sumpX(), h.sumpY(), h.sumpZ());
		}

		/** The Sundial Court's anchors. Throws for a spec that has none. */
		public StructureSpec.Dial dial() {
			StructureSpec.Dial dial = spec.dial();
			if (dial == null) {
				throw new IllegalStateException(spec.id() + " has no dial");
			}
			return dial;
		}

		/** The middle of the dial, at the top of its floor course. */
		public BlockPos dialCentre() {
			StructureSpec.Dial d = dial();
			return cell(d.centreX(), d.centreY(), d.centreZ());
		}

		/** The twelve hour stones, clockwise from the spec's north. */
		public List<BlockPos> hours() {
			return dial().hours().stream().map(each -> cell(each[0], each[1], each[2])).toList();
		}

		public BlockPos gnomonTip() {
			StructureSpec.Dial d = dial();
			return cell(d.tipX(), d.tipY(), d.tipZ());
		}

		/** The ground the site covers, from its lowest saved layer up. */
		public AABB footprint() {
			return new AABB(site.x, site.minY, site.z, site.x + site.width, site.maxY + 1, site.z + site.depth);
		}
	}

	private Arenas() {
	}

	/** Puts the restore of any arena a fight left behind on the server's start. */
	public static void init() {
		ServerLifecycleEvents.SERVER_STARTED.register(server -> putBackLeftovers());
	}

	/** Why {@code specId} cannot stand with its middle at ({@code cx}, {@code cz}), or null when it can. */
	public static @Nullable String refusal(ServerLevel level, String specId, int cx, int cz) {
		return attempt(level, specId, 0, cx, cz, false).refusal();
	}

	/** Places the arena now, with the ground it covers saved. A turn is in quarter turns. */
	public static Result place(ServerLevel level, String specId, int rotation, int cx, int cz) {
		return attempt(level, specId, rotation, cx, cz, true);
	}

	private static Result attempt(ServerLevel level, String specId, int rotation, int cx, int cz, boolean build) {
		StructureSpec spec = StructureSpec.load(specId);
		if (spec == null) {
			return new Result(null, "The ground for this is missing.");
		}
		Placer.Check check = Placer.checkArena(level, spec, rotation, cx, cz);
		if (check.plan() == null) {
			return new Result(null, check.refusal());
		}
		if (!build) {
			return new Result(null, null);
		}
		PlacedSite site = Placer.place(check.plan(), true, null);
		// Nobody opens a container here, so the minimap pin and the recycling of opened sites never apply.
		site.opened = true;
		Structures.save();
		return new Result(new Arena(level, site, spec), null);
	}

	/** Puts the saved ground back. The record goes when the last block is back. */
	public static void restore(Arena arena, boolean now) {
		Placer.restore(arena.level, arena.site, now);
	}

	/** Every recorded site whose spec is no wild site is an arena that was never put back: a run that ended badly. */
	static void putBackLeftovers() {
		for (PlacedSite site : Structures.sites().stream().filter(each -> Sites.get(each.spec) == null).toList()) {
			ServerLevel level = Structures.levelOf(site);
			if (level == null) {
				continue;
			}
			CivilCraft.LOGGER.info("Putting back the {} left at {} {}", site.spec, site.x, site.z);
			Placer.restore(level, site, true);
		}
	}
}
