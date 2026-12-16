package com.civilcraft.world.copies.kinds;

import static com.civilcraft.stats.Stat.*;

import com.civilcraft.core.Tasks;
import com.civilcraft.core.text.Txt;
import com.civilcraft.items.ItemKind;
import com.civilcraft.items.ability.slayer.Gear;
import com.civilcraft.mobs.Loot;
import com.civilcraft.mobs.MobType;
import com.civilcraft.mobs.Mobs;
import com.civilcraft.mobs.boss.Move;
import com.civilcraft.mobs.look.Look;
import com.civilcraft.slayer.Body;
import com.civilcraft.stats.Vitals;
import com.civilcraft.stats.damage.Damage;
import com.civilcraft.stats.damage.Hit;
import com.civilcraft.vfx.Beam;
import com.civilcraft.vfx.Sfx;
import com.civilcraft.vfx.Telegraph;
import com.civilcraft.world.copies.Acts;
import com.civilcraft.world.copies.Blk;
import com.civilcraft.world.copies.Copy;
import com.civilcraft.world.copies.CopyBoss;
import com.civilcraft.world.copies.DeepOre;
import com.civilcraft.world.copies.Kit;
import com.civilcraft.world.copies.Landing;
import com.civilcraft.world.copies.land.Column;
import com.civilcraft.world.copies.land.Dresser;
import com.civilcraft.world.copies.land.Ground;
import com.civilcraft.world.copies.land.Land;
import com.civilcraft.world.copies.land.Noise;
import com.civilcraft.world.ore.VoidOre;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/**
 * Copy 91, Orrery. A survey was sent to count the small worlds and the number kept going up. There is no ground. There are round
 * worlds of 15 to 45 blocks across hanging in the dark, each with a skin of its own kind, a middle full of ore and weather that
 * never leaves it. They sit near enough for a jump to cross, and some have a brass ring round them or a brass arm out to the next
 * one. Everyone here is lighter than they ought to be, and anybody who drops out of the bottom is handed back to a world.
 */
public final class Orrery extends Copy {
	private static final String[] PARTS = {"dust_worlds", "storm_worlds", "rime_worlds", "ember_worlds"};
	private static final int BRASS = 0xE0B060;
	private static final int PALE = 0xE8E4D8;
	private static final int SHADE = 0x40407C;
	private static final int HAND = 0xF0D070;
	private static final int DARK = -72;
	private static final int[] PLANETS = {0xE8A050, 0x6CB4E8, 0xD8D0C0, 0xC8503C, 0x9CD870};
	private static MobType counter;
	private static MobType nudger;
	private static MobType remainder;
	private static MobType body;

	public Orrery() {
		super("91", "Orrery", -80, 0xD9B36A);
	}

	@Override
	public String arrival() {
		return "Reading: none. Worlds in every direction and a number you were not told.";
	}

	@Override
	public List<String> biomes() {
		return List.of(PARTS);
	}

	@Override
	public List<String> rock() {
		return List.of("cc:core_rock", "cc:moon_rind", "cc:storm_loam", "cc:rime_crust");
	}

	@Override
	public String bossPlace() {
		return "orrery_the_uncounted";
	}

	@Override
	public int siteSpacing() {
		return 90;
	}

	/** There is no ground, so a structure may stand on the edge of a world and hang its plinth over the dark. */
	@Override
	public boolean floats() {
		return true;
	}

	/** The boss's place is built where there is nothing to stand on at all, and that is mid air at a fixed height. */
	@Override
	public int level(int y) {
		return y < -100 ? 118 : y;
	}

	@Override
	public Land land(long seed, Ground original) {
		return Field.of(seed);
	}

	// ---------------------------------------------------------------- what the dark does to somebody

	/** Everyone is lighter here. Anyone who falls out of the bottom is put back on a world, and every world has its weather. */
	@Override
	public void breathe(ServerPlayer player, ServerLevel level) {
		Acts.effect(player, MobEffects.JUMP_BOOST, 3, 5);
		Acts.effect(player, MobEffects.SLOW_FALLING, 3, 1);
		Field field = Field.of(level.getSeed());
		if (player.getY() < DARK) {
			handBack(player, level, field);
			return;
		}
		Field.Orb near = field.near(player.getX(), player.getY(), player.getZ());
		if (near != null) {
			weather(player, level, near.kind());
		}
	}

	private static void handBack(ServerPlayer player, ServerLevel level, Field field) {
		Field.Orb to = field.landing(player.getX(), player.getZ());
		BlockPos spot = null;
		if (to != null) {
			int x = (int) to.x(), z = (int) to.z();
			level.getChunk(x >> 4, z >> 4);
			spot = Landing.near(level, x, z, 8, at -> true);
		}
		if (spot == null) {
			return;
		}
		player.teleportTo(level, spot.getX() + 0.5, spot.getY(), spot.getZ() + 0.5, Set.of(), player.getYRot(), player.getXRot(), true);
		player.resetFallDistance();
		Txt.actionBar(player, "&7The dark gives you back.");
		Acts.sound(player, "block.respawn_anchor.deplete", 1.0, 1.4);
		Sfx.burst(level, player.position().add(0, 1, 0), ParticleTypes.END_ROD, 20, 0.2);
	}

	/** Each kind of world has the weather it has always had. It is the same on every one of that kind and on no other. */
	private static void weather(ServerPlayer player, ServerLevel level, int kind) {
		double x = player.getX(), y = player.getY(), z = player.getZ();
		switch (kind) {
			case 0 -> level.sendParticles(ParticleTypes.ASH, x, y + 3, z, 60, 9, 4, 9, 0.02);
			case 1 -> {
				level.sendParticles(ParticleTypes.FALLING_WATER, x, y + 8, z, 70, 9, 0.5, 9, 0);
				if (level.getRandom().nextInt(9) == 0) {
					double bx = x + level.getRandom().nextInt(41) - 20, bz = z + level.getRandom().nextInt(41) - 20;
					Sfx.line(level, new Vec3(bx, y + 30, bz), new Vec3(bx, y - 2, bz), ParticleTypes.ELECTRIC_SPARK, 0.6);
					Acts.sound(level, new Vec3(bx, y, bz), "entity.lightning_bolt.thunder", 0.8, 1.3);
				}
			}
			case 2 -> level.sendParticles(ParticleTypes.SNOWFLAKE, x, y + 5, z, 80, 9, 3, 9, 0.01);
			default -> {
				level.sendParticles(ParticleTypes.SMALL_FLAME, x, y + 0.5, z, 24, 8, 2, 8, 0.02);
				level.sendParticles(ParticleTypes.ASH, x, y + 3, z, 20, 9, 4, 9, 0.02);
			}
		}
	}

	/** Five planets turn about the head, each on its own orbit and at its own speed. Only to look at. */
	private static void orbit(ServerPlayer player) {
		ServerLevel level = player.level();
		for (int step = 0; step < 10; step++) {
			Tasks.later(step * 2, () -> {
				if (!player.isAlive()) {
					return;
				}
				double t = level.getGameTime() * 0.11;
				for (int i = 0; i < PLANETS.length; i++) {
					double a = t * (1.0 + i * 0.37) + i * 1.26, r = 0.7 + 0.09 * i;
					level.sendParticles(new DustParticleOptions(PLANETS[i], i == 2 ? 1.1f : 0.8f), player.getX() + Math.cos(a) * r,
						player.getY() + player.getBbHeight() + 0.3 + Math.sin(a * 1.3) * 0.1 * (i - 2), player.getZ() + Math.sin(a) * r, 1, 0, 0, 0, 0);
				}
			});
		}
	}

	// ---------------------------------------------------------------- the land

	/**
	 * A cloud of round worlds with nothing between them. The great ones are 30 to 45 blocks across and stand in five layers; the small
	 * ones are 15 to 27 across and stand in twelve. Every world is held inside a cell of its own, so no two touch and a column only
	 * has to ask the cell it is in. A great world may have a brass ring round it and a brass arm out to another great world.
	 */
	private static final class Field extends Land {
		static final int G = 88;
		static final int GY = 68;
		static final int GY0 = -60;
		static final int GK = 5;
		static final int S = 34;
		static final int SY = 30;
		static final int SY0 = -62;
		static final int SK = 12;
		static final int VOID = -140;
		private static final Map<Long, Field> ALL = new ConcurrentHashMap<>();

		/** {@code cut} is the height a great world's top is shaved flat at, so there is a place to stand a house. */
		record Orb(long id, double x, double y, double z, double r, int kind, boolean great, boolean ringed, double tiltX, double tiltZ, double spoke, double cut) {
			int top() {
				return (int) Math.floor(Math.min(y + r, cut));
			}

			double surfaceAt(double off) {
				return Math.min(y + Math.sqrt(Math.max(0, r * r - off * off)), cut);
			}
		}

		record Arm(double x0, double y0, double z0, double x1, double y1, double z1) {
		}

		private final Map<Long, Orb[]> greats = new ConcurrentHashMap<>();
		private final Map<Long, Orb[]> smalls = new ConcurrentHashMap<>();
		private final Map<Long, Arm[]> arms = new ConcurrentHashMap<>();
		private final BlockState rind = b("cc:moon_rind"), core = b("cc:core_rock"), loam = b("cc:storm_loam"), rime = b("cc:rime_crust"), tuff = b("tuff"), slate = b("deepslate"),
			ice = b("packed_ice"), basalt = b("basalt"), clay = b("orange_terracotta"), magma = b("magma_block"), air = b("air"), lamp = b("sea_lantern"),
			brass = b("waxed_cut_copper"), brass2 = b("waxed_exposed_cut_copper"), bars = b("iron_bars"), post = b("lantern"), truss = b("waxed_copper_block"),
			moonsilt = b("cc:moonsilt_ore"), orbitine = b("cc:orbitine_ore"), quarkite = b("cc:quarkite_ore"), perigee = b("cc:perigee_ore");

		private Field(long seed) {
			super(seed);
		}

		static Field of(long seed) {
			return ALL.computeIfAbsent(seed, Field::new);
		}

		@Override
		public int seaLevel() {
			return 0;
		}

		private static long key(int i, int j) {
			return (long) i << 32 | j & 0xFFFFFFFFL;
		}

		Orb[] greatCell(int i, int j) {
			Orb[] found = greats.get(key(i, j));
			if (found != null) {
				return found;
			}
			Orb[] made = new Orb[GK];
			for (int k = 0; k < GK; k++) {
				long h = Noise.hash(seed ^ 0x61, i, j, k);
				if (Noise.unit(h) >= 0.4) {
					continue;
				}
				double r = 15 + 7.5 * Noise.unit(Noise.mix(h + 1)), m = r + 9;
				boolean ring = r >= 17 && Noise.unit(Noise.mix(h + 6)) < 0.5;
				double x = i * G + m + (G - 2 * m) * Noise.unit(Noise.mix(h + 2)), z = j * G + m + (G - 2 * m) * Noise.unit(Noise.mix(h + 3));
				double y = GY0 + GY * k + r + (GY - 2 * r) * Noise.unit(Noise.mix(h + 4));
				made[k] = new Orb(h, x, y, z, r, (int) (Noise.unit(Noise.mix(h + 5)) * 4), true, ring, (Noise.unit(Noise.mix(h + 7)) - 0.5) * 0.2,
					(Noise.unit(Noise.mix(h + 8)) - 0.5) * 0.2, Noise.unit(Noise.mix(h + 9)) * Math.PI, y + 0.93 * r);
			}
			if (greats.size() > 4000) {
				greats.clear();
			}
			greats.put(key(i, j), made);
			return made;
		}

		Orb[] smallCell(int i, int j) {
			Orb[] found = smalls.get(key(i, j));
			if (found != null) {
				return found;
			}
			Orb[] made = new Orb[SK];
			for (int k = 0; k < SK; k++) {
				long h = Noise.hash(seed ^ 0x73, i, j, k);
				if (Noise.unit(h) >= 0.45) {
					continue;
				}
				double r = 7.5 + 6 * Noise.unit(Noise.mix(h + 1));
				double x = i * S + r + (S - 2 * r) * Noise.unit(Noise.mix(h + 2)), z = j * S + r + (S - 2 * r) * Noise.unit(Noise.mix(h + 3));
				double y = SY0 + SY * k + r + (SY - 2 * r) * Noise.unit(Noise.mix(h + 4));
				if (crowded(x, y, z, r)) {
					continue;
				}
				made[k] = new Orb(h, x, y, z, r, (int) (Noise.unit(Noise.mix(h + 5)) * 4), false, false, 0, 0, 0, y + r);
			}
			if (smalls.size() > 16000) {
				smalls.clear();
			}
			smalls.put(key(i, j), made);
			return made;
		}

		/** Whether a small world would run into a great one or its ring. */
		private boolean crowded(double x, double y, double z, double r) {
			for (int i = Math.floorDiv((int) (x - r - 12), G); i <= Math.floorDiv((int) (x + r + 12), G); i++) {
				for (int j = Math.floorDiv((int) (z - r - 12), G); j <= Math.floorDiv((int) (z + r + 12), G); j++) {
					for (Orb g : greatCell(i, j)) {
						if (g != null && Math.sqrt((g.x - x) * (g.x - x) + (g.y - y) * (g.y - y) + (g.z - z) * (g.z - z)) < g.r + (g.ringed ? 9 : 2) + r + 1.5) {
							return true;
						}
					}
				}
			}
			return false;
		}

		/** The brass arms that start at a great world: one to each neighbour it is near enough to and level enough with. */
		private Arm[] armsOf(Orb a) {
			Arm[] found = arms.get(a.id);
			if (found != null) {
				return found;
			}
			List<Arm> list = new ArrayList<>();
			int ci = Math.floorDiv((int) a.x, G), cj = Math.floorDiv((int) a.z, G);
			for (int i = ci - 1; i <= ci + 1; i++) {
				for (int j = cj - 1; j <= cj + 1; j++) {
					for (Orb o : greatCell(i, j)) {
						if (o == null || o.id == a.id) {
							continue;
						}
						double dx = o.x - a.x, dz = o.z - a.z, d = Math.hypot(dx, dz);
						if (d < 1) {
							continue;
						}
						double ux = dx / d, uz = dz / d, oa = 0.55 * a.r, ob = 0.55 * o.r, len = d - oa - ob;
						double y0 = a.surfaceAt(oa), y1 = o.surfaceAt(ob);
						if (len < 12 || len > 56 || Math.abs(y1 - y0) > 0.75 * len) {
							continue;
						}
						if (Noise.unit(Noise.hash(seed ^ 0x5A, Math.min(a.id, o.id), Math.max(a.id, o.id))) > 0.5) {
							continue;
						}
						list.add(new Arm(a.x + ux * oa, y0, a.z + uz * oa, o.x - ux * ob, y1, o.z - uz * ob));
					}
				}
			}
			Arm[] made = list.toArray(new Arm[0]);
			if (arms.size() > 4000) {
				arms.clear();
			}
			arms.put(a.id, made);
			return made;
		}

		/** Every world with a column of this spot through it. A world never reaches out of its own cell, so there is one cell of each size to ask. */
		private List<Orb> through(int x, int z) {
			List<Orb> found = new ArrayList<>(4);
			for (Orb o : greatCell(Math.floorDiv(x, G), Math.floorDiv(z, G))) {
				if (o != null && (x - o.x) * (x - o.x) + (z - o.z) * (z - o.z) <= o.r * o.r) {
					found.add(o);
				}
			}
			for (Orb o : smallCell(Math.floorDiv(x, S), Math.floorDiv(z, S))) {
				if (o != null && (x - o.x) * (x - o.x) + (z - o.z) * (z - o.z) <= o.r * o.r) {
					found.add(o);
				}
			}
			return found;
		}

		private static int topAt(Orb o, int x, int z) {
			double h2 = o.r * o.r - (x - o.x) * (x - o.x) - (z - o.z) * (z - o.z);
			return h2 < 0 ? Integer.MIN_VALUE : (int) Math.floor(Math.min(o.y + Math.sqrt(h2), o.cut));
		}

		private @Nullable Orb highest(int x, int z) {
			Orb best = null;
			int top = Integer.MIN_VALUE;
			for (Orb o : through(x, z)) {
				int t = topAt(o, x, z);
				if (t > top) {
					top = t;
					best = o;
				}
			}
			return best;
		}

		/** Only a great world's own top counts as ground, so a house is never set down on a small one or half off the edge of anything. */
		@Override
		public int surface(int x, int z) {
			Orb o = highest(x, z);
			return o != null && o.great ? topAt(o, x, z) : VOID;
		}

		@Override
		public int biome(int x, int z) {
			Orb o = highest(x, z);
			return o != null ? o.kind : (int) (Noise.cell(seed ^ 3, x, z, 160).roll(1) * 4);
		}

		/** The world nearest somebody, if one is within 14 blocks of the skin. */
		@Nullable Orb near(double px, double py, double pz) {
			Orb best = null;
			double bestGap = 14;
			int ci = Math.floorDiv((int) px, S), cj = Math.floorDiv((int) pz, S), gi = Math.floorDiv((int) px, G), gj = Math.floorDiv((int) pz, G);
			for (int i = ci - 1; i <= ci + 1; i++) {
				for (int j = cj - 1; j <= cj + 1; j++) {
					for (Orb o : smallCell(i, j)) {
						double gap = gap(o, px, py, pz);
						if (o != null && gap < bestGap) {
							bestGap = gap;
							best = o;
						}
					}
				}
			}
			for (int i = gi - 1; i <= gi + 1; i++) {
				for (int j = gj - 1; j <= gj + 1; j++) {
					for (Orb o : greatCell(i, j)) {
						double gap = gap(o, px, py, pz);
						if (o != null && gap < bestGap) {
							bestGap = gap;
							best = o;
						}
					}
				}
			}
			return best;
		}

		private static double gap(@Nullable Orb o, double px, double py, double pz) {
			return o == null ? Double.MAX_VALUE : Math.sqrt((o.x - px) * (o.x - px) + (o.y - py) * (o.y - py) + (o.z - pz) * (o.z - pz)) - o.r;
		}

		/** Where somebody who fell out of the bottom is set down: the nearest world whose top is at a sensible height. */
		@Nullable Orb landing(double px, double pz) {
			Orb best = null;
			double bestD = Double.MAX_VALUE;
			int gi = Math.floorDiv((int) px, G), gj = Math.floorDiv((int) pz, G), ci = Math.floorDiv((int) px, S), cj = Math.floorDiv((int) pz, S);
			for (int ring = 1; ring <= 4 && best == null; ring++) {
				for (int i = gi - ring; i <= gi + ring; i++) {
					for (int j = gj - ring; j <= gj + ring; j++) {
						for (Orb o : greatCell(i, j)) {
							if (o != null && o.top() >= 30 && o.top() <= 220 && Math.hypot(o.x - px, o.z - pz) < bestD) {
								bestD = Math.hypot(o.x - px, o.z - pz);
								best = o;
							}
						}
					}
				}
			}
			for (int i = ci - 3; i <= ci + 3; i++) {
				for (int j = cj - 3; j <= cj + 3; j++) {
					for (Orb o : smallCell(i, j)) {
						if (o != null && o.top() >= 30 && o.top() <= 220 && Math.hypot(o.x - px, o.z - pz) < bestD * 0.7) {
							bestD = Math.hypot(o.x - px, o.z - pz) / 0.7;
							best = o;
						}
					}
				}
			}
			return best;
		}

		private BlockState skin(int kind) {
			return switch (kind) {
				case 0 -> rind;
				case 1 -> loam;
				case 2 -> rime;
				default -> clay;
			};
		}

		private BlockState mantle(int kind) {
			return switch (kind) {
				case 0 -> tuff;
				case 1 -> slate;
				case 2 -> ice;
				default -> basalt;
			};
		}

		@Override
		public void column(Column c) {
			int x = c.x, z = c.z;
			for (Orb o : through(x, z)) {
				world(c, o, x, z);
			}
			for (Orb o : greatCell(Math.floorDiv(x, G), Math.floorDiv(z, G))) {
				if (o != null && o.ringed) {
					ring(c, o, x, z);
				}
			}
			for (int i = Math.floorDiv(x, G) - 1; i <= Math.floorDiv(x, G) + 1; i++) {
				for (int j = Math.floorDiv(z, G) - 1; j <= Math.floorDiv(z, G) + 1; j++) {
					for (Orb o : greatCell(i, j)) {
						if (o != null) {
							for (Arm arm : armsOf(o)) {
								arm(c, arm, x, z);
							}
						}
					}
				}
			}
		}

		/** One world through one column: a skin, a mantle under it and a core with ore in clusters, and a lit hollow at the middle of a great one. */
		private void world(Column c, Orb o, int x, int z) {
			double dx = x - o.x, dz = z - o.z, half = Math.sqrt(o.r * o.r - dx * dx - dz * dz);
			int top = (int) Math.floor(Math.min(o.y + half, o.cut)), bottom = (int) Math.ceil(o.y - half);
			for (int y = bottom; y <= top; y++) {
				double dy = y - o.y, dist = Math.sqrt(dx * dx + dy * dy + dz * dz), depth = o.r - dist, t = dist / o.r;
				BlockState state;
				if (top - y < 2 || depth < 2.2) {
					state = skin(o.kind);
					if (o.kind == 3 && y == top && Noise.unit(Noise.hash(seed ^ 0x21, x, y, z)) < 0.05) {
						state = magma;
					}
				} else if (depth < 5.5) {
					state = Noise.unit(Noise.hash(seed ^ 0x22, x, y, z)) < 0.25 ? core : mantle(o.kind);
				} else if (o.great && dist < 0.12 * o.r) {
					state = dist < 1.3 ? lamp : air;
				} else {
					state = ore(o, x, y, z, t);
				}
				c.set(y, state);
			}
		}

		/** Ore comes in clusters of eight, a block of two each way, and each kind keeps to its own depth. Quarkite is only found low down. */
		private BlockState ore(Orb o, int x, int y, int z, double t) {
			double u = Noise.unit(Noise.hash(seed ^ 0x77, x >> 1, y >> 1, z >> 1));
			if (u < 0.04) {
				return t < 0.3 ? perigee : core;
			}
			if (u < 0.10) {
				return y <= -8 && y >= -64 && t < 0.8 ? quarkite : core;
			}
			if (u < 0.15) {
				return t > 0.2 && t < 0.8 ? orbitine : core;
			}
			if (u < 0.22) {
				return t > 0.4 ? moonsilt : core;
			}
			return core;
		}

		/** A flat brass road round a great world with four spokes in to its skin and a low rail on the outside. */
		private void ring(Column c, Orb o, int x, int z) {
			double dx = x - o.x, dz = z - o.z, rho = Math.hypot(dx, dz), radius = o.r + 6;
			if (rho > radius + 2.2 || rho < o.r * 0.85) {
				return;
			}
			int y = (int) Math.round(o.y + 0.25 * o.r + o.tiltX * dx + o.tiltZ * dz);
			boolean deck = rho >= radius - 1.6 && rho <= radius + 2.0;
			for (int k = 0; k < 4 && !deck && rho < radius; k++) {
				double a = o.spoke + k * Math.PI / 2, sx = Math.cos(a), sz = Math.sin(a);
				deck = dx * sx + dz * sz > 0 && Math.abs(dx * sz - dz * sx) <= 1.5;
			}
			if (!deck || c.solid(y)) {
				return;
			}
			c.set(y, (int) (rho * 1.7) % 2 == 0 ? brass : brass2);
			if (rho > radius + 1.2) {
				c.set(y + 1, bars);
			}
		}

		/** A deck three blocks wide between two worlds, with a rail each side, a spine of brass under it and a lamp now and then. */
		private void arm(Column c, Arm a, int x, int z) {
			double ax = a.x1 - a.x0, az = a.z1 - a.z0, len2 = ax * ax + az * az;
			double t = ((x - a.x0) * ax + (z - a.z0) * az) / len2;
			if (t < 0 || t > 1) {
				return;
			}
			double across = Math.abs((x - a.x0) * az - (z - a.z0) * ax) / Math.sqrt(len2);
			if (across > 2.6) {
				return;
			}
			int y = (int) Math.round(a.y0 + (a.y1 - a.y0) * t);
			if (across <= 1.6) {
				if (!c.solid(y)) {
					c.set(y, (int) (t * Math.sqrt(len2)) % 4 < 2 ? brass : brass2);
				}
				if (across < 0.8 && !c.solid(y - 1)) {
					c.set(y - 1, truss);
				}
			} else {
				if (!c.solid(y + 1)) {
					c.set(y + 1, bars);
				}
				if (!c.solid(y)) {
					c.set(y, brass2);
				}
				if ((int) (t * Math.sqrt(len2)) % 9 == 4 && !c.solid(y + 2)) {
					c.set(y + 2, post);
				}
			}
		}

		// ------------------------------------------------------------ what stands on a world

		@Override
		public void dress(Dresser d) {
			Set<Long> done = new HashSet<>();
			for (int x = d.x0; x <= d.x0 + 15; x += 15) {
				for (int z = d.z0; z <= d.z0 + 15; z += 15) {
					for (Orb o : greatCell(Math.floorDiv(x, G), Math.floorDiv(z, G))) {
						if (o != null && done.add(o.id) && reaches(d, o)) {
							decorate(d, o, 3 + (int) (o.r / 4));
						}
					}
					for (Orb o : smallCell(Math.floorDiv(x, S), Math.floorDiv(z, S))) {
						if (o != null && done.add(o.id) && reaches(d, o)) {
							decorate(d, o, 2 + (int) (o.r / 5));
						}
					}
				}
			}
		}

		private static boolean reaches(Dresser d, Orb o) {
			return o.x + o.r >= d.x0 && o.x - o.r <= d.x0 + 15 && o.z + o.r >= d.z0 && o.z - o.r <= d.z0 + 15;
		}

		private void decorate(Dresser d, Orb o, int tries) {
			for (int i = 0; i < tries; i++) {
				int x = d.x0 + d.random.nextInt(16), z = d.z0 + d.random.nextInt(16);
				if (Math.hypot(x - o.x, z - o.z) > o.r * 0.82) {
					continue;
				}
				int top = topAt(o, x, z), y = top + 1;
				if (!d.get(x, top, z).is(skin(o.kind).getBlock()) && !d.get(x, top, z).is(magma.getBlock()) || !d.get(x, y, z).isAir()) {
					continue;
				}
				int pick = d.random.nextInt(10);
				switch (o.kind) {
					case 0 -> {
						if (pick < 5) {
							d.blob(x, y + 0.5, z, d.range(1.5, 3.0), d.range(1.0, 2.0), d.range(1.5, 3.0), 0.3, true, rind);
						} else if (pick < 8) {
							d.spike(x, y, z, d.range(1.0, 1.8), d.range(5, 12), d.range(-2.0, 2.0), d.range(-2.0, 2.0), rind);
						} else {
							d.post(x, y, z, d.range(5, 9), bars);
							d.set(x, y + 9, z, b("end_rod"));
						}
					}
					case 1 -> {
						if (pick < 6) {
							d.tree(x, y, z, d.range(5, 9), d.range(2.2, 3.4), b("warped_stem"), b("warped_wart_block"));
						} else if (pick < 8) {
							int h = d.range(7, 12);
							d.post(x, y, z, h, truss);
							d.set(x, y + h, z, b("lightning_rod"));
						} else {
							d.patch(x, y, z, 4, 9, b("warped_roots"));
						}
					}
					case 2 -> {
						if (pick < 5) {
							d.conifer(x, y, z, d.range(7, 12), 3.0, b("spruce_log"), b("snow_block"));
						} else if (pick < 8) {
							d.spike(x, y, z, d.range(1.0, 1.7), d.range(6, 14), d.range(-2.0, 2.0), d.range(-2.0, 2.0), ice);
						} else {
							d.patch(x, y, z, 4, 9, b("snow"));
						}
					}
					default -> {
						if (pick < 5) {
							d.tree(x, y, z, d.range(4, 7), d.range(2.0, 3.0), b("crimson_stem"), b("nether_wart_block"));
						} else if (pick < 8) {
							d.spike(x, y, z, d.range(1.0, 1.8), d.range(5, 11), d.range(-1.5, 1.5), d.range(-1.5, 1.5), basalt);
						} else {
							d.patch(x, y - 1, z, 3, 5, magma);
						}
					}
				}
			}
		}
	}

	// ---------------------------------------------------------------- content

	@Override
	protected void content(Kit kit) {
		Acts act = kit.acts();
		kit.block("moon_rind", "Moon Rind", 1.0, 0, "A grey skin a few blocks thick. It is the only part of a world anybody was ever asked to count.");
		kit.block("core_rock", "Core Rock", 1.6, 0, "What is under the skin. Heavy for its size. It does not mind being counted.");
		kit.block("storm_loam", "Storm Loam", 0.7, 0, "Dark wet earth from a world where it is always about to rain. It is always about to.");
		kit.block("rime_crust", "Rime Crust", 0.8, 0, "Frost that gave up being weather and settled down.");
		kit.ore("moonsilt", "Moonsilt", 0, -60, 300, 0, Items.CLAY_BALL, "Fine pale grit that collects in the low places of a world. There is a lot of it and every grain was counted.");
		kit.ore("orbitine", "Orbitine", 1, -60, 300, 1, Items.AMETHYST_SHARD, "Blue stone in rings. A good deal of it is going round something.");
		DeepOre.take(this, VoidOre.QUARKITE);
		kit.ore("perigee", "Perigee", 3, -60, 300, 3, Items.GOLD_NUGGET, "Where one world came closest to another. It came close enough to leave a mark and the mark is gold.");
		kit.part("leftover_pebble", "Pebble of the Moon Left Over", Items.SNOWBALL, "A chip of the one nobody counted. It weighs whatever it likes.");

		kit.armour("armillary", "Armillary", new String[] {"Ring Crown", "Gimbal Cuirass", "Axis Greaves", "Perihelion Boots"}, 0xD9B36A, 1.0,
				"Rings on rings and a small world on each. They turn. Nobody put a motor in.", SPEED, 6, CRIT_DAMAGE, 20)
			.two("Weightless. +20 Speed and +25 Crit Damage.", SPEED, 20, CRIT_DAMAGE, 25)
			.four("Zero Weight: while you are off the ground every hit you land strikes the target again for 220 and shoves it away. Five planets turn about your head.", STRENGTH, 40)
			.always(player -> {
				orbit(player);
				if (!player.onGround()) {
					act.buff(player, "armillary_air", 1.5, SPEED, 25);
				}
			})
			.on(1, Kit.onHit("Zero Weight", 0, "With the whole set worn every hit you land while off the ground strikes again for 220 and shoves the target away.", (player, target) -> {
				if (Gear.setForm(player, "armillary") <= 0 || player.onGround()) {
					return;
				}
				act.strike(player, target, 220);
				if (!Gear.resistsControl(target)) {
					Vec3 away = target.position().subtract(player.position()).multiply(1, 0, 1).normalize();
					target.setDeltaMovement(away.x * 0.9, 0.35, away.z * 0.9);
					target.needsSync = true;
				}
				Sfx.burst(player.level(), target.getEyePosition(), ParticleTypes.END_ROD, 8, 0.2);
			})).winged().make();

		kit.gear("meridian_blade", "Meridian Blade", ItemKind.SWORD, true, "A sword with a brass ring for a guard. The ring turns. The blade does not care which way.",
			List.of(Kit.click("Transit", 60, 9, "Steps 14 blocks the way you look. Everything you pass through is cut for 240 and a ring goes off where you land for 180.", player -> {
				ServerLevel level = player.level();
				Vec3 from = player.getEyePosition(), to = from.add(player.getLookAngle().scale(14));
				List<LivingEntity> through = Gear.along(player, from, to, 1.4);
				if (!Acts.blink(player, 14)) {
					return;
				}
				through.forEach(each -> act.strike(player, each, 240));
				Beam.fire(level, from.add(0, -0.4, 0), player.position().add(0, 1, 0), new Beam.Options(HAND, 0.2f, 8, true));
				act.blast(player, player.position(), HAND, 4, 12, 180, hit -> Acts.sound(level, player.position(), "block.amethyst_block.resonate", 1.2, 0.8));
			})), DAMAGE, 205, STRENGTH, 85, CRIT_DAMAGE, 50, SPEED, 10);
		kit.gear("second_hand", "Second Hand", ItemKind.SPEAR, false, "The long thin hand of a clock the size of a barn. It is still going round and it will go round you.",
			List.of(Kit.click("Sweep", 50, 8, "Swings a hand nine blocks long once round you in a second. Everything it passes is cut for 230.", player -> {
				ServerLevel level = player.level();
				Set<LivingEntity> cut = new HashSet<>();
				double start = player.getYRot() * Math.PI / 180;
				for (int i = 0; i < 16; i++) {
					int n = i;
					Tasks.later(n, () -> {
						if (!player.isAlive()) {
							return;
						}
						double a = start + n * Math.PI * 2 / 16;
						Vec3 from = player.position().add(0, 0.9, 0), to = from.add(Math.cos(a) * 9, 0, Math.sin(a) * 9);
						Gear.along(player, from, to, 0.9).stream().filter(cut::add).forEach(each -> act.strike(player, each, 230));
						Sfx.line(level, from, to, ParticleTypes.END_ROD, 0.8);
					});
				}
				Acts.sound(player, "item.trident.throw", 1, 0.6);
			})), DAMAGE, 180, STRENGTH, 85, SPEED, 10);
		kit.gear("apogee_bow", "Apogee Bow", ItemKind.BOW, false, "Strung with brass wire. It was for lobbing things at the top of the sky and it lobs well.",
			List.of(Kit.onHit("Apogee", 0, "An arrow that lands more than 20 blocks away is cut again for 380.", (player, target) -> {
				if (player.distanceTo(target) > 20) {
					act.strike(player, target, 380);
					Sfx.burst(player.level(), target.getEyePosition(), ParticleTypes.END_ROD, 10, 0.3);
					Acts.sound(player, "block.bell.use", 0.8, 1.6);
				}
			})), DAMAGE, 172, STRENGTH, 75, CRIT_CHANCE, 12);
		kit.gear("pendulum_bob", "Pendulum Bob", ItemKind.MACE, false, "The weight on the end of a very long clock. It has only ever wanted to swing.",
			List.of(Kit.click("Down Stroke", 55, 9, "Throws you up and forward. You come down in a slam that cuts everything within six blocks for 360 and throws it back.", player -> {
				Acts.leap(player, 0.8, 1.2);
				long start = Tasks.tick();
				Tasks.Handle[] watch = new Tasks.Handle[1];
				watch[0] = Tasks.every(2, () -> {
					if (!player.isAlive() || Tasks.tick() - start > 100) {
						watch[0].cancel();
					} else if (Tasks.tick() - start >= 6 && player.onGround()) {
						watch[0].cancel();
						Vec3 at = player.position();
						act.blast(player, at, BRASS, 6, 5, 360, hit -> {
							hit.forEach(each -> {
								if (!Gear.resistsControl(each)) {
									Vec3 away = each.position().subtract(at).multiply(1, 0, 1).normalize();
									each.setDeltaMovement(away.x * 0.9, 0.5, away.z * 0.9);
									each.needsSync = true;
								}
							});
							Sfx.burst(player.level(), at, ParticleTypes.CLOUD, 30, 0.3);
							Acts.sound(player, "block.anvil.land", 1.0, 0.6);
						});
					}
				});
			})), DAMAGE, 240, STRENGTH, 100, DEFENSE, 25);
		kit.gear("saros_staff", "Saros Staff", ItemKind.STAFF, false, "A pole with a brass disc for a head. It was for working out when the light goes. It works that out.",
			List.of(Kit.click("Eclipse", 70, 12, "A shadow six blocks wide falls where you look and stays six seconds. Everything in it is slowed by half and cut for 90 twice a second.", player -> {
				Vec3 at = Acts.aim(player, 30);
				Acts.patch(player, at, SHADE, 6, 120, each -> {
					act.strike(player, each, 90);
					Gear.slow(each, 50, 20);
				});
				Acts.sound(player, "entity.warden.sonic_charge", 1.0, 1.6);
			})), DAMAGE, 84, INTELLIGENCE, 224);

		kit.tool(ItemKind.PICKAXE, "lunar_pick", "Lunar Pick", "A geologist's pick with a very light head. It was for chipping a world and it chips.",
			Kit.click("Fall Toward", 30, 12, "Everything dropped within 20 blocks of you rolls to your feet.", player -> {
				ServerLevel level = player.level();
				Vec3 at = player.position();
				for (ItemEntity item : level.getEntitiesOfClass(ItemEntity.class, new AABB(at, at).inflate(20))) {
					item.setDeltaMovement(at.add(0, 0.5, 0).subtract(item.position()).scale(0.12));
					item.needsSync = true;
				}
				Sfx.circle(level, at.add(0, 0.3, 0), 6, ParticleTypes.END_ROD, 24);
				Acts.sound(player, "block.beacon.ambient", 1.0, 1.8);
			}));
		kit.tool(ItemKind.TOOL_AXE, "cog_axe", "Cog Axe", "Cuts anything that is turning.", null, STRENGTH, 12);
		kit.tool(ItemKind.SHOVEL, "regolith_spade", "Regolith Spade", "For the top few blocks of a world and nothing under.", null, DEFENSE, 14);
		kit.tool(ItemKind.HOE, "dust_rake", "Dust Rake", "The rows come out in rings.", null, HEALTH, 22);
		kit.tool(ItemKind.FISHING_ROD, "guy_line_rod", "Guy Line Rod", "The line is a guy rope. Whatever bites does so from a very long way down.", null, INTELLIGENCE, 20);

		kit.charm("loose_cog", "Loose Cog", Items.CLOCK, "Off the clockwork. It does not fit anything you own and it will not stay still in a pocket.",
			"While you are off the ground you have 45 more Speed.", player -> {
				if (!player.onGround()) {
					act.buff(player, "loose_cog", 1, SPEED, 45);
				}
			}, HEALTH, 30, SPEED, 5);
		kit.charm("pocket_planet", "Pocket Planet", Items.HEART_OF_THE_SEA, "A world the size of a marble. It has weather. It is raining on your thumb.",
			"While you crouch on the ground you have 100 more Defense.", player -> {
				if (player.isShiftKeyDown() && player.onGround()) {
					act.buff(player, "pocket_planet", 1, DEFENSE, 100);
				}
			}, HEALTH, 40, STRENGTH, 15);
		kit.food("crater_cake", "Crater Cake", Items.COOKIE, "A round cake with a dent in the top. The dent is deliberate.", "Eat", "Heals 35% of your health and gives 60 more Defense for 20 seconds.", 25, player -> {
			Acts.heal(player, 0.35);
			act.buff(player, "crater_cake", 20, DEFENSE, 60);
		}, "minecraft:wheat", 2, "minecraft:sugar", 1);
		kit.food("orbit_tonic", "Orbit Tonic", Items.HONEY_BOTTLE, "It fizzes upward. Hold the glass level or it will leave.", "Drink", "Gives 60 more Speed for 30 seconds and a strong jump for 45.", 40, player -> {
			act.buff(player, "orbit_tonic", 30, SPEED, 60);
			Acts.effect(player, MobEffects.JUMP_BOOST, 45, 7);
		}, "minecraft:glass_bottle", 1, "minecraft:sugar", 1);
		kit.odd("tally_stick", "Tally Stick", Items.BAMBOO, "A notch for every world. The notches are still being cut and nobody is holding the knife.",
			Kit.click("Recount", 40, 14, "Numbers every enemy within 14 blocks from the nearest outward, up to eight. Each is cut in turn for 70 times its number.", player -> {
				ServerLevel level = player.level();
				Vec3 at = player.position();
				List<LivingEntity> near = new ArrayList<>(Gear.nearby(level, at, 14, Gear.enemies(player)));
				near.sort((a, b) -> Double.compare(a.distanceToSqr(player), b.distanceToSqr(player)));
				for (int i = 0; i < Math.min(8, near.size()); i++) {
					int n = i + 1;
					LivingEntity each = near.get(i);
					Tasks.later(i * 8, () -> {
						if (each.isAlive()) {
							act.strike(player, each, 70 * n);
							Beam.fire(level, player.getEyePosition(), each.getBoundingBox().getCenter(), new Beam.Options(PALE, 0.08f, 6, false));
							Acts.sound(level, each.position(), "block.note_block.hat", 1.0, 0.7 + n * 0.1);
						}
					});
				}
			}));

		creatures(kit);
		sunk("orrery_counting_post", "The Counting Post", 4, 6, "orrery_counter", "orrery_counter", "orrery_nudger");
		sunk("orrery_winding_room", "The Winding Room", 3, 6, "orrery_nudger", "orrery_counter", "orrery_counter");
		sunk("orrery_lens_house", "The Lens House", 3, 6, "orrery_nudger", "orrery_nudger", "orrery_counter");
		kit.loot("orrery_counting_post", Loot.drop("minecraft:paper", 3, 8, 0.7), Loot.drop("crater_cake", 1, 3, 0.6), Loot.rare("loose_cog", 0.02));
		kit.loot("orrery_winding_room", Loot.drop("minecraft:copper_ingot", 3, 9, 0.7), Loot.drop("division_scrap", 1, 3, 0.4), Loot.drop("orbit_tonic", 1, 2, 0.5), Loot.rare("pocket_planet", 0.02));
		kit.loot("orrery_lens_house", Loot.drop("minecraft:amethyst_shard", 2, 8, 0.6), Loot.drop("minecraft:spyglass", 1, 1, 0.2), Loot.rare("tally_stick", 0.01));
		kit.loot("orrery_the_uncounted", Loot.drop("minecraft:gold_ingot", 4, 12, 0.6), Loot.drop("orbit_tonic", 2, 4, 0.8));
	}

	private void creatures(Kit kit) {
		counter = kit.creature(MobType.define("orrery_counter", EntityTypes.ZOMBIE).name("Counter").hp(30).speed(1.0).every(20, mob -> {
			// Hurt badly it counts itself again, and the number goes up. Each one is counted once and no more.
			if (mob.getHealth() < mob.getMaxHealth() * 0.5 && mob.getTarget() != null && !mob.entityTags().contains("orrery_counted") && mob.level() instanceof ServerLevel level) {
				mob.addTag("orrery_counted");
				Mob twin = Mobs.spawn(counter, level, mob.position().add(1.2, 0, 0));
				Mobs.setMaxHp(twin, mob.getMaxHealth());
				twin.addTag("orrery_counted");
				twin.setTarget(mob.getTarget());
				Acts.sound(mob, "block.note_block.pling", 1.0, 1.4);
				Sfx.burst(level, mob.position().add(0, 1, 0), ParticleTypes.POOF, 10, 0.1);
			}
		}), Look.suit("orrery_counter").withHead());
		nudger = kit.creature(MobType.define("orrery_nudger", EntityTypes.SKELETON).name("Nudger").hp(24).equip(EquipmentSlot.MAINHAND, "minecraft:bow").every(50, mob -> {
			// It shoves whatever comes close. On a world that is round, a shove is all it has to do.
			if (mob.getTarget() instanceof ServerPlayer player && player.distanceToSqr(mob) < 49 && mob.level() instanceof ServerLevel level) {
				Vec3 away = player.position().subtract(mob.position()).multiply(1, 0, 1).normalize();
				player.setDeltaMovement(away.x * 1.3, 0.45, away.z * 1.3);
				player.connection.send(new net.minecraft.network.protocol.game.ClientboundSetEntityMotionPacket(player));
				Sfx.burst(level, mob.position().add(0, 1, 0), ParticleTypes.CLOUD, 10, 0.2);
				Acts.sound(mob, "entity.breeze.wind_burst", 1.0, 1.2);
			}
		}), Look.suit("orrery_nudger").withHead());
		remainder = kit.creature(MobType.define("orrery_remainder", EntityTypes.VINDICATOR).name("Remainder").hp(46).speed(1.15).scale(1.15)
			.equip(EquipmentSlot.MAINHAND, "minecraft:iron_axe").every(40, mob -> {
				// It is what is left when the count is divided. It carries the one: whoever it marks is thrown up a floor.
				if (mob.getTarget() instanceof ServerPlayer player && player.distanceToSqr(mob) < 144 && player.onGround()) {
					Vec3 at = player.position();
					Telegraph.circle((ServerLevel) mob.level(), at, 3, 24, BRASS).onFire(() -> {
						if (player.isAlive() && player.position().distanceTo(at) <= 3.2) {
							Damage.deal(player, mob, Hit.mob(Vitals.maxHp(player) * 0.1).knockback(0));
							player.setDeltaMovement(0, 1.5, 0);
							player.connection.send(new net.minecraft.network.protocol.game.ClientboundSetEntityMotionPacket(player));
						}
					});
					Acts.sound(mob, "block.note_block.bell", 1.2, 0.9);
				}
			}), Look.suit("orrery_remainder").withHead());
		local(counter, 6);
		local(nudger, 4);
		hunter(remainder);
		body = kit.creature(CopyBoss.body("orrery_moon_left_over", "The Moon Left Over", EntityTypes.ZOMBIE, 2.8), null);
	}

	@Override
	public CopyBoss boss(ServerLevel level, Vec3 centre, int participants) {
		return new MoonLeftOver(this, level, centre, participants);
	}

	/**
	 * The Moon Left Over: the world the count never reached, which has gone round nothing since and has come down to see what
	 * counted the others. It splits the floor into a lit half and a dark half and strikes each in turn, swings an hour hand across
	 * half the sky, drops itself on whoever is furthest from the rest, hits the craters it was always going to have and, once it is
	 * low, puts the lights out and strikes where everyone was standing.
	 */
	private static final class MoonLeftOver extends CopyBoss {
		MoonLeftOver(Copy copy, ServerLevel level, Vec3 centre, int participants) {
			super(copy, body, level, centre, participants, rare("pocket_planet", 0.08), rare("tally_stick", 0.04));
			basicAttack(pct(11), 1.8);
			move(terminator(), 1.8, 13);
			move(hourHand(), 1.6, 12);
			move(perigee(), 1.6, 11);
			move(circles("Craters", 0xB8B8B0, 4, 19, Blk.of("cc:moon_rind"), target -> {
				List<Vec3> spots = new ArrayList<>();
				for (Vec3 each : everyone()) {
					spots.add(each);
					spots.add(each.add(boss().getRandom().nextInt(13) - 6, 0, boss().getRandom().nextInt(13) - 6));
				}
				return spots;
			}), 1.4, 9);
			move(newMoon().fromPhase(2), 1.8, 20);
			phase(0.6, () -> {
				say("&7A second shadow comes up the wall. It is also the moon.");
				call(nudger, 2, 9);
			});
			phase(0.3, () -> {
				say("&cThe light goes out of it and the numbers do not.");
				call(counter, 2, 9);
			});
		}

		/** Half the floor is lit and half is dark, with a narrow seam between. The lit half is struck first and the dark half a moment after. */
		private Move terminator() {
			return Move.of("Terminator", (fight, target, windup) -> {
				Vec3 mid = centre();
				double a = boss().getRandom().nextDouble() * Math.PI;
				Vec3 along = new Vec3(Math.cos(a), 0, Math.sin(a)), side = new Vec3(-along.z, 0, along.x);
				for (int s = -1; s <= 1; s += 2) {
					Vec3 at = mid.add(side.scale(s * 13.5));
					double note = s < 0 ? 1.4 : 0.6;
					Telegraph mark = Telegraph.line(level(), at.subtract(along.scale(30)), at.add(along.scale(30)), 22, windup + (s < 0 ? 0 : 34), s < 0 ? PALE : SHADE);
					fight.mark(mark, () -> {
						fight.hit(mark, pct(26), 0.7, at);
						Acts.sound(boss(), "block.beacon.deactivate", 2, note);
					});
				}
			});
		}

		/** A fan of lines is shown at once, one after the other across half the circle, so the safe half is plain to see from the start. */
		private Move hourHand() {
			return Move.of("Hour Hand", (fight, target, windup) -> {
				Vec3 at = boss().position();
				double turn = boss().getRandom().nextDouble() * Math.PI * 2;
				int way = boss().getRandom().nextBoolean() ? 1 : -1;
				for (int i = 0; i < 9; i++) {
					double a = turn + way * i * 0.35;
					Vec3 end = at.add(Math.cos(a) * 28, 0, Math.sin(a) * 28);
					Telegraph mark = Telegraph.line(level(), at, end, 3.2, windup + i * 5, HAND);
					fight.mark(mark, () -> {
						fight.hit(mark, pct(17), 0.4, at);
						Beam.fire(level(), at.add(0, 0.6, 0), end.add(0, 0.6, 0), new Beam.Options(HAND, 0.4f, 6, true));
					});
				}
				Acts.sound(boss(), "block.note_block.chime", 2, 0.5);
			});
		}

		/** The moon marks whoever stands furthest out and comes down on them, and stays where it came down. */
		private Move perigee() {
			return Move.of("Perigee", (fight, target, windup) -> {
				Vec3 from = boss().position(), at = target.position();
				for (Vec3 each : everyone()) {
					if (each.distanceTo(from) > at.distanceTo(from)) {
						at = each;
					}
				}
				Vec3 spot = at;
				Telegraph mark = Telegraph.circle(level(), spot, 7, windup + 20, 0xC8503C);
				fight.mark(mark, () -> {
					fight.hit(mark, pct(34), 1.2, spot);
					boss().teleportTo(spot.x, spot.y, spot.z);
					com.civilcraft.vfx.Erupt.spikes(level(), spot, 7, 14, Blk.of("cc:core_rock"), new com.civilcraft.vfx.Erupt.Options(2.6f, 0.9f, 12, 6));
					Acts.sound(boss(), "entity.generic.explode", 2, 0.5);
				});
			});
		}

		/** The lights go out for everyone and the places they stood are struck a moment later. */
		private Move newMoon() {
			return Move.of("New Moon", (fight, target, windup) -> {
				for (ServerPlayer each : fight.present()) {
					Acts.effect(each, MobEffects.DARKNESS, 4, 1);
					Vec3 at = each.position();
					Telegraph mark = Telegraph.circle(level(), at, 5, windup + 30, 0x6070A0);
					fight.mark(mark, () -> fight.hit(mark, pct(30), 0.6, at));
				}
				Acts.sound(boss(), "entity.warden.sonic_charge", 2, 0.6);
			});
		}

		@Override
		protected void dress() {
			hideBody(boss());
			BlockState rind = Blk.of("cc:moon_rind"), core = Blk.of("cc:core_rock"), dust = Blk.of("light_gray_concrete"), dark = Blk.of("gray_concrete"), brass = Blk.of("waxed_cut_copper"),
				gold = Blk.of("gold_block"), blue = Blk.of("light_blue_concrete"), red = Blk.of("red_concrete"), lamp = Blk.of("sea_lantern");
			Body moon = Body.on(boss())
				.block(rind, 0, 0.7, 0, 2.4f, 1.0f, 2.4f).block(dust, 0, 1.6, 0, 4.0f, 1.0f, 4.0f, 45f).block(rind, 0, 2.6, 0, 5.4f, 1.0f, 5.4f).block(core, 0, 3.6, 0, 6.2f, 1.2f, 6.2f, 45f)
				.block(rind, 0, 4.6, 0, 5.4f, 1.0f, 5.4f).block(dust, 0, 5.6, 0, 4.0f, 1.0f, 4.0f, 45f).block(rind, 0, 6.5, 0, 2.4f, 0.9f, 2.4f)
				.block(dark, 1.9, 4.4, 2.9, 1.8f, 1.8f, 0.4f).block(dark, -2.0, 3.0, 3.0, 1.2f, 1.2f, 0.4f).block(dark, 0.6, 2.0, 3.0, 0.9f, 0.9f, 0.4f).block(lamp, -1.4, 5.0, 2.9, 0.5f, 0.5f, 0.3f);
			for (int i = 0; i < 12; i++) {
				double a = Math.PI * 2 * i / 12;
				moon.block(i % 4 == 0 ? gold : brass, Math.cos(a) * 5.4, 3.6 + Math.sin(a) * 0.9, Math.sin(a) * 5.4, 0.5f, 0.5f, 0.5f);
			}
			moon.block(blue, 5.4, 4.5, 0, 1.2f, 1.2f, 1.2f).block(red, -2.8, 2.7, -4.6, 0.9f, 0.9f, 0.9f).block(dust, -2.6, 4.6, 4.7, 0.7f, 0.7f, 0.7f);
			moon.start();
			onCleanup(moon::stop);
		}
	}
}
