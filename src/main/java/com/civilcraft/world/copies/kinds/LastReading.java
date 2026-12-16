package com.civilcraft.world.copies.kinds;

import static com.civilcraft.stats.Stat.*;

import com.civilcraft.core.Tasks;
import com.civilcraft.core.text.Txt;
import com.civilcraft.items.ItemKind;
import com.civilcraft.items.ability.slayer.Gear;
import com.civilcraft.items.relic.Relics;
import com.civilcraft.mobs.Loot;
import com.civilcraft.mobs.MobType;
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
import com.civilcraft.world.copies.Kit;
import com.civilcraft.world.copies.land.Column;
import com.civilcraft.world.copies.land.Dresser;
import com.civilcraft.world.copies.land.Ground;
import com.civilcraft.world.copies.land.Land;
import com.civilcraft.world.copies.land.Noise;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.Vec3;

/**
 * Copy 100, Last Reading. The deepest post MFLUX held, kept the way it was left: ash for snow, bunkers sunk in the ground and fences
 * that all lean down because what they were keeping out was below. Everybody here carries a reading. It climbs while they stand
 * in one place or dig down and it falls while they walk. At 70 a siren starts and it begins to cost them. Gear, armour, the
 * creatures and the boss all read it.
 */
public final class LastReading extends Copy {
	private static final String[] PARTS = {"ash_plain", "trench_country", "vent_field", "terrace_pit"};
	private static final int AMBER = 0xF2A020;
	private static final int STEAM = 0xB8C4CC;
	private static final int WELD = 0xFFD060;
	private static final int ALARM = 0xE0301C;
	private static final int R = 0;
	private static final int AX = 1;
	private static final int AZ = 2;
	private static final int STILL = 3;
	private static final int SEAL = 4;
	private static final int BAND = 5;
	private static final int SEEN = 6;
	private static final String[] WORDS = {"quiet", "ticking", "loud", "siren", "closed"};
	private static final Map<UUID, double[]> STATE = new HashMap<>();
	private static MobType watchman;
	private static MobType counter;
	private static MobType body;

	public LastReading() {
		super("100", "Last Reading", -87, 0xE8841C);
	}

	private static double[] state(ServerPlayer player) {
		return STATE.computeIfAbsent(player.getUUID(), key -> new double[8]);
	}

	/** Somebody's reading, 0 to 100. */
	public static double reading(ServerPlayer player) {
		double[] s = STATE.get(player.getUUID());
		return s == null ? 0 : s[R];
	}

	/** Puts some on a reading or takes some off. A sealed suit refuses anything added and a full Sealsuit takes half of it. */
	public static void add(ServerPlayer player, double amount) {
		double[] s = state(player);
		double change = amount;
		if (change > 0) {
			if (player.level().getGameTime() < s[SEAL]) {
				return;
			}
			if (Gear.setForm(player, "sealsuit") > 0) {
				change *= 0.5;
			}
		}
		s[R] = Math.clamp(s[R] + change, 0, 100);
	}

	/** The reading cannot rise for this long. */
	public static void seal(ServerPlayer player, double seconds) {
		state(player)[SEAL] = player.level().getGameTime() + seconds * 20;
	}

	private static void hurt(ServerPlayer player, double share) {
		if (!player.isCreative() && !player.isSpectator()) {
			Damage.deal(player, null, Hit.trueDamage(Vitals.maxHp(player) * share).knockback(0));
		}
	}

	private static void siren(ServerPlayer player) {
		Acts.sound(player, "block.note_block.pling", 1.8, 1.45);
		Tasks.later(10, () -> Acts.sound(player, "block.note_block.pling", 1.8, 0.95));
	}

	/**
	 * Once a second. The reading rises by a little each second somebody stays within three blocks of where they were, faster the
	 * longer they stay and faster again the deeper under the ground they are. Walking further than that takes six off. From 50 it
	 * slows digging, from 70 a siren sounds and costs health and at 100 it costs more.
	 */
	@Override
	public void breathe(ServerPlayer player, ServerLevel level) {
		if (player.isSpectator()) {
			return;
		}
		long now = level.getGameTime();
		double[] s = state(player);
		Vec3 at = player.position();
		if (now - s[SEEN] > 600) {
			s[R] = 0;
			s[AX] = at.x;
			s[AZ] = at.z;
			s[STILL] = 0;
			s[BAND] = 0;
		}
		s[SEEN] = now;
		boolean suit = Gear.setForm(player, "sealsuit") > 0;
		if (Math.hypot(at.x - s[AX], at.z - s[AZ]) > 3.0) {
			s[AX] = at.x;
			s[AZ] = at.z;
			s[STILL] = 0;
			s[R] = Math.max(0, s[R] - (suit ? 9 : 6));
		} else {
			s[STILL]++;
			int top = level.getHeight(Heightmap.Types.MOTION_BLOCKING, player.getBlockX(), player.getBlockZ());
			double deep = Math.min(2.0, Math.max(0, top - player.getBlockY() - 6) / 15.0);
			add(player, 0.8 + Math.min(1.6, s[STILL] / 20.0) + deep);
		}
		if (Relics.has(player, "spare_dial")) {
			s[R] = Math.max(0, s[R] - 1.5);
		}
		double r = s[R];
		int band = r >= 100 ? 4 : r >= 70 ? 3 : r >= 50 ? 2 : r >= 25 ? 1 : 0;
		for (int i = 0; i < (int) (r / 14); i++) {
			double pitch = 1.8 + level.getRandom().nextDouble() * 0.3;
			Tasks.later(level.getRandom().nextInt(18), () -> Acts.sound(player, "block.note_block.hat", 0.35, pitch));
		}
		if (band >= 2) {
			Acts.effect(player, MobEffects.MINING_FATIGUE, 3, band >= 3 ? 1 : 0);
		}
		if (band >= 3) {
			siren(player);
			Sfx.burst(level, at.add(0, 2.2, 0), ParticleTypes.FLAME, 3, 0.05);
			hurt(player, band == 4 ? 0.04 : 0.02);
		}
		if (band != (int) s[BAND] || band >= 2 && now % 100 < 20) {
			Txt.actionBar(player, "&6Reading " + (int) r + " &7" + WORDS[band] + (band >= 3 ? ". &cKeep moving." : band == 2 ? ". Do not sit." : ""));
		}
		s[BAND] = band;
	}

	@Override
	public String arrival() {
		return "Reading: last. Stand still and the needle will tell you why not to.";
	}

	@Override
	public List<String> biomes() {
		return List.of(PARTS);
	}

	@Override
	public List<String> rock() {
		return List.of("cc:poured_grey", "cc:slag_crust", "cc:ash_drift");
	}

	@Override
	public String bossPlace() {
		return "lastreading_final_desk";
	}

	@Override
	public int bossSink() {
		return 8;
	}

	@Override
	public Land land(long seed, Ground original) {
		return new Post(seed);
	}

	/**
	 * Four kinds of ground in cells about 230 blocks across. Ash plains lie in long swells pitted with craters. Trench country is
	 * cut by trenches that wander on a grid and stop and start. Vent fields are low mounds, each with a hole at its heart and a few
	 * stacks. Terrace pits step down in seven rings, eight blocks to a step, to a floor far below the plain. Under all of it are
	 * the post's own rooms and corridors, at fixed depths so that the pits cut open some of them.
	 */
	private static final class Post extends Land {
		private static final int BASE = 92;
		private static final int STEPS = 7;
		private static final int RISE = 8;
		private static final double PIT = 92;
		private static final int[] FLOORS = {76, 60, 44, 28};
		private final BlockState ash = b("cc:ash_drift"), pour = b("cc:poured_grey"), slag = b("cc:slag_crust"), bed = b("bedrock"), planks = b("spruce_planks"),
			wall = b("dark_oak_planks"), bags = b("light_gray_terracotta"), magma = b("magma_block"), fire = b("campfire[lit=true,signal_fire=true]"), air = b("air"),
			yellow = b("yellow_concrete"), black = b("black_concrete"), white = b("white_concrete"), red = b("red_concrete"), iron = b("iron_block"),
			bars = b("iron_bars"), chain = b("iron_chain[axis=y]"), lantern = b("lantern"), grey = b("gray_concrete"), lgrey = b("light_gray_concrete"),
			copper = b("copper_block"), pole = b("dark_oak_log[axis=y]"), orange = b("orange_concrete");

		Post(long seed) {
			super(seed);
		}

		@Override
		public int seaLevel() {
			return 4;
		}

		/** Everything one column needs to know about the ground there. */
		private final class Here {
			int kind;
			double h;
			boolean crater;
			double craterT = 2;
			double trench;
			boolean parapet;
			boolean vent;
			double ventT = 2;
			int hole;
			int ring = -1;
			boolean riser;
			boolean stripe;

			Here(int x, int z) {
				Noise.Cell cell = Noise.cell(seed ^ 1, x, z, 230);
				kind = (int) (cell.roll(1) * 4);
				double blend = Noise.step(2, 46, cell.edge());
				double base = BASE + 14 * Noise.layers(seed ^ 2, x, z, 320, 3);
				double own;
				switch (kind) {
					case 0 -> {
						own = base + 4 + 9 * (0.5 + 0.5 * Noise.layers(seed ^ 3, x, z, 150, 2)) + 2 * Noise.layers(seed ^ 4, x, z, 30, 2);
						Noise.Cell hit = Noise.cell(seed ^ 5, x, z, 58);
						if (hit.roll(1) < 0.6) {
							double r = 7 + hit.roll(2) * 8, t = hit.distance() / r, depth = 5 + hit.roll(3) * 10;
							if (t < 1) {
								own -= depth * (1 - t * t);
								crater = true;
								craterT = t;
							} else if (t < 1.35) {
								own += 3.5 * (1 - (t - 1) / 0.35);
							}
						}
					}
					case 1 -> {
						own = base - 1 + 4 * Noise.layers(seed ^ 6, x, z, 48, 2);
						double u = x + 16 * Noise.at(seed ^ 7, x, z, 90), v = z + 16 * Noise.at(seed ^ 8, x, z, 90);
						double mu = u - 46 * Math.floor(u / 46), mv = v - 46 * Math.floor(v / 46);
						double du = Math.min(mu, 46 - mu), dv = Math.min(mv, 46 - mv);
						double a = Noise.step(-0.45, -0.2, Noise.at(seed ^ 9, x, z, 110)), b = Noise.step(-0.45, -0.2, Noise.at(seed ^ 12, x, z, 110));
						double d = Math.min(a > 0.02 ? du : 99, b > 0.02 ? dv : 99);
						double strength = d == du ? a : b;
						trench = 11 * (1 - Noise.step(1.8, 3.2, d)) * strength;
						parapet = trench < 0.3 && d < 5.4 && d > 2.8 && strength > 0.5;
						own += trench > 0 ? -trench : parapet ? 2 : 0;
					}
					case 2 -> {
						own = base - 3 + 5 * Noise.layers(seed ^ 10, x, z, 70, 2);
						Noise.Cell mound = Noise.cell(seed ^ 11, x, z, 30);
						if (mound.roll(1) < 0.75) {
							double r = 5 + mound.roll(2) * 4, t = mound.distance() / r;
							if (t < 1) {
								own += (3 + mound.roll(3) * 6) * (1 - t);
								ventT = t;
							}
							if (t < 0.2) {
								vent = true;
								hole = 6;
							}
						}
					}
					default -> {
						double dist = cell.distance() + 5 * Noise.at(seed ^ 14, x, z, 40);
						double t = dist / PIT;
						own = base;
						if (t < 1) {
							double level = (1 - t) * STEPS;
							int k = (int) Math.floor(level);
							double f = level - k;
							double s = Noise.step(0, 0.14, f);
							double idx = Math.max(0, k - 1 + s);
							ring = k;
							riser = k >= 1 && f < 0.14;
							stripe = k >= 1 && f >= 0.14 && f < 0.2;
							own = base - RISE * idx - (t < 0.09 ? 14 * (1 - t / 0.09) : 0);
						}
					}
				}
				h = Noise.mix(base, own, blend);
			}

			int top() {
				return (int) Math.round(h) - hole;
			}
		}

		@Override
		public int surface(int x, int z) {
			return new Here(x, z).top();
		}

		@Override
		public int biome(int x, int z) {
			return (int) (Noise.cell(seed ^ 1, x, z, 230).roll(1) * 4);
		}

		@Override
		public void column(Column c) {
			Here h = new Here(c.x, c.z);
			int top = h.top();
			c.set(c.minY, bed);
			for (int y = c.minY + 1; y <= top; y++) {
				c.set(y, y < 16 ? (Math.floorMod(y * 3 + (c.x >> 2) + (c.z >> 2), 5) == 0 ? pour : slag) : Math.floorMod(y * 5 + (c.x >> 3) * 3 + (c.z >> 3), 17) < 2 ? slag : pour);
			}
			// The post's own rooms and corridors, at fixed heights.
			for (int i = 0; i < FLOORS.length; i++) {
				int floor = FLOORS[i];
				if (floor + 5 >= top - 2) {
					continue;
				}
				Noise.Cell room = Noise.cell(seed ^ (60 + i), c.x, c.z, 38);
				if (room.roll(1) < 0.45 && Math.abs(c.x - room.x()) <= 4 + (int) (room.roll(2) * 4) && Math.abs(c.z - room.z()) <= 4 + (int) (room.roll(3) * 4)) {
					c.fill(floor + 1, floor + 4, air);
					if (Math.floorMod(c.x + c.z, 7) == 0) {
						c.set(floor + 4, lantern);
					}
				}
				Noise.Cell hall = Noise.cell(seed ^ (80 + i), c.x, c.z, 52);
				if (hall.edge() < 2.4 && hall.roll(1) < 0.6) {
					c.fill(floor + 1, floor + 3, air);
				}
			}
			switch (h.kind) {
				case 0 -> {
					if (h.crater && h.craterT < 0.55) {
						c.fill(top - 2, top, slag);
					} else {
						c.fill(top - 3, top, ash);
					}
				}
				case 1 -> {
					if (h.trench > 9.5) {
						c.set(top, planks);
						c.fill(top - 3, top - 1, ash);
					} else if (h.trench > 0.8) {
						c.fill(top - 2, top, (c.x + c.z) % 3 == 0 ? planks : wall);
					} else if (h.parapet) {
						c.fill(top - 2, top, bags);
					} else {
						c.fill(top - 3, top, ash);
					}
				}
				case 2 -> {
					if (h.vent) {
						c.set(top, magma);
						c.set(top + 1, fire);
					} else if (h.ventT < 0.8) {
						c.fill(top - 2, top, slag);
					} else {
						c.fill(top - 3, top, ash);
					}
				}
				default -> {
					if (h.stripe) {
						c.set(top, (c.x + c.z) % 2 == 0 ? yellow : black);
						c.fill(top - 5, top - 1, pour);
					} else if (h.riser) {
						c.fill(top - 6, top, pour);
					} else if (h.ring < 0 || h.ring == STEPS) {
						c.fill(top - 3, top, ash);
					} else if (h.ring == STEPS - 1 && h.h < BASE - RISE * 5.5) {
						c.fill(top - 2, top, slag);
					} else if (h.ring % 2 == 0) {
						c.fill(top - 2, top, pour);
					} else {
						c.fill(top - 3, top, ash);
					}
				}
			}
		}

		/** The way ground falls away: a direction, or null when nothing near drops by three or more. */
		private double[] downhill(int x, int z) {
			int here = surface(x, z);
			double bestDrop = 2.5;
			double[] best = null;
			for (int i = 0; i < 8; i++) {
				double a = Math.PI * i / 4, dx = Math.cos(a), dz = Math.sin(a);
				double drop = here - surface((int) Math.round(x + dx * 7), (int) Math.round(z + dz * 7));
				if (drop > bestDrop) {
					bestDrop = drop;
					best = new double[] {dx, dz};
				}
			}
			return best;
		}

		/** A run of fence along the first edge found downhill. Every arm leans out over the drop and every chain hangs into it. */
		private void fence(Dresser d, int x, int z) {
			double[] way = downhill(x, z);
			if (way == null) {
				return;
			}
			int start = surface(x, z);
			int lx = x, lz = z;
			boolean found = false;
			for (int i = 1; i <= 14; i++) {
				int px = (int) Math.round(x + way[0] * i), pz = (int) Math.round(z + way[1] * i);
				if (surface(px, pz) <= start - 3) {
					found = true;
					break;
				}
				lx = px;
				lz = pz;
			}
			if (!found) {
				return;
			}
			double nx = -way[1], nz = way[0];
			int[] last = null;
			for (int i = -6; i <= 6; i += 3) {
				int fx = (int) Math.round(lx + nx * i), fz = (int) Math.round(lz + nz * i);
				int y = surface(fx, fz) + 1;
				d.post(fx, y, fz, 4, grey);
				double ex = fx + way[0] * 2.6, ez = fz + way[1] * 2.6;
				d.beam(fx, y + 4, fz, ex, y + 2.8, ez, 0.5, 0.5, bars);
				d.hang((int) Math.round(ex), y + 2, (int) Math.round(ez), 2, chain);
				if (last != null) {
					for (int k = 1; k < 3; k++) {
						int bx = last[0] + (int) Math.round((fx - last[0]) * k / 3.0), bz = last[1] + (int) Math.round((fz - last[1]) * k / 3.0);
						int by = surface(bx, bz) + 1;
						d.post(bx, by, bz, 3, bars);
					}
				}
				last = new int[] {fx, fz};
			}
		}

		/** A dial on a post. */
		private void gauge(Dresser d, int x, int y, int z) {
			boolean alongX = d.random.nextBoolean();
			int h = d.range(9, 14);
			d.post(x, y - 1, z, h, iron);
			int cy = y + h + 2;
			double needle = d.range(0.0, Math.PI * 2);
			for (int u = -4; u <= 4; u++) {
				for (int v = -4; v <= 4; v++) {
					double dd = Math.hypot(u, v);
					if (dd > 3.3) {
						continue;
					}
					double ang = Math.toDegrees(Math.atan2(v, u));
					BlockState state = dd > 2.5 ? black : dd > 1.5 && ang > 100 && ang < 175 ? red : white;
					d.set(alongX ? x + u : x, cy + v, alongX ? z : z + u, state);
				}
			}
			for (int t = 0; t <= 2; t++) {
				int u = (int) Math.round(Math.cos(needle) * t), v = (int) Math.round(Math.sin(needle) * t);
				d.set(alongX ? x + u : x, cy + v, alongX ? z : z + u, black);
			}
		}

		/** A siren on a pole: a crossbar and two flared horns. */
		private void mast(Dresser d, int x, int y, int z) {
			int h = d.range(9, 13);
			d.post(x, y - 1, z, h, bars);
			d.post(x, y - 1, z, 3, iron);
			boolean alongX = d.random.nextBoolean();
			for (int side = -1; side <= 1; side += 2) {
				int hx = alongX ? x + side * 3 : x, hz = alongX ? z : z + side * 3;
				for (int i = 0; i < 4; i++) {
					d.disc(hx, y + h + i, hz, 0.6 + i * 0.6, false, i == 3 ? orange : copper);
				}
			}
			for (int i = -2; i <= 2; i++) {
				d.set(alongX ? x + i : x, y + h - 1, alongX ? z : z + i, iron);
			}
		}

		/** A stack of slag with a hot grate in its throat. */
		private void chimney(Dresser d, int x, int y, int z) {
			int h = d.range(6, 14);
			double r = d.range(1.6, 2.6);
			for (int dy = -2; dy <= h; dy++) {
				double ri = r * (1 - 0.25 * dy / (double) h);
				int reach = (int) Math.ceil(ri + 1);
				for (int ox = -reach; ox <= reach; ox++) {
					for (int oz = -reach; oz <= reach; oz++) {
						double dd = Math.hypot(ox, oz);
						if (dd <= ri + 0.3 && dd > ri - 1.0) {
							d.set(x + ox, y + dy, z + oz, dy % 5 == 0 && dy > 0 ? iron : slag);
						}
					}
				}
			}
			d.set(x, y + h - 3, z, bars);
			d.set(x, y + h - 2, z, fire);
		}

		/** A doorway cut into the foot of a terrace wall, facing the middle of the pit. */
		private void door(Dresser d, int x, int z) {
			Noise.Cell cell = Noise.cell(seed ^ 1, x, z, 230);
			double vx = cell.x() - x, vz = cell.z() - z, len = Math.hypot(vx, vz);
			if (len < 24) {
				return;
			}
			vx /= len;
			vz /= len;
			int s0 = surface(x, z);
			for (int i = 1; i <= 14; i++) {
				int px = (int) Math.round(x + vx * i), pz = (int) Math.round(z + vz * i);
				int s1 = surface(px, pz);
				if (s1 > s0 - 6) {
					continue;
				}
				int fy = s1 + 1;
				double nx = -vz, nz = vx;
				for (int w = -1; w <= 1; w++) {
					for (int dep = 0; dep <= 3; dep++) {
						for (int up = 0; up <= 2; up++) {
							d.set((int) Math.round(px - vx * dep + nx * w), fy + up, (int) Math.round(pz - vz * dep + nz * w), air);
						}
					}
				}
				for (int up = 0; up <= 3; up++) {
					for (int w = -2; w <= 2; w += 4) {
						d.set((int) Math.round(px - vx + nx * w), fy + up, (int) Math.round(pz - vz + nz * w), up % 2 == 0 ? yellow : black);
					}
				}
				for (int w = -2; w <= 2; w++) {
					d.set((int) Math.round(px - vx + nx * w), fy + 3, (int) Math.round(pz - vz + nz * w), black);
				}
				d.set((int) Math.round(px - vx * 2), fy + 2, (int) Math.round(pz - vz * 2), lantern);
				return;
			}
		}

		@Override
		public void dress(Dresser d) {
			d.scatter(0.05, -1, (x, y, z) -> gauge(d, x, y, z));
			// Ash plains: swells of slag, siren masts, burnt poles and fence runs on the lip of every crater.
			d.scatter(0.5, 0, (x, y, z) -> d.blob(x, y, z, d.range(1.5, 3.5), d.range(1.0, 2.0), d.range(1.5, 3.5), 0.3, false, slag));
			d.scatter(0.12, 0, (x, y, z) -> mast(d, x, y, z));
			d.scatter(0.6, 0, (x, y, z) -> {
				int h = d.range(3, 7);
				d.post(x, y - 1, z, h, pole);
				d.spike(x, y + h, z, 0.6, 2, d.range(-1.0, 1.0), d.range(-1.0, 1.0), pole);
			});
			d.scatter(0.25, 0, (x, y, z) -> fence(d, x, z));
			// Trench country: chevron posts, lamps on the parapet and coils of wire laid over the trenches.
			d.scatter(0.5, 1, (x, y, z) -> {
				for (int i = 0; i < 4; i++) {
					d.set(x, y + i, z, i % 2 == 0 ? yellow : black);
				}
				d.set(x, y + 4, z, lantern);
			});
			d.scatter(0.2, 1, (x, y, z) -> d.arch(x, y, z, d.range(0.0, Math.PI), d.range(5.0, 9.0), d.range(2.5, 4.0), 0.5, bars));
			d.scatter(0.25, 1, (x, y, z) -> fence(d, x, z));
			// Vent fields: stacks, slag thorns and a mast now and then.
			d.scatter(0.35, 2, (x, y, z) -> chimney(d, x, y, z));
			d.scatter(0.8, 2, (x, y, z) -> d.spike(x, y, z, 0.9, d.range(3, 7), d.range(-1.0, 1.0), d.range(-1.0, 1.0), slag));
			d.scatter(0.05, 2, (x, y, z) -> mast(d, x, y, z));
			// Terrace pits: a fence along every lip, a door at the foot of every wall and lamps along the steps.
			d.scatter(0.9, 3, (x, y, z) -> fence(d, x, z));
			d.scatter(1.0, 3, (x, y, z) -> door(d, x, z));
			d.scatter(0.4, 3, (x, y, z) -> {
				d.post(x, y, z, 3, grey);
				d.set(x, y + 3, z, lantern);
			});
		}
	}

	@Override
	protected void content(Kit kit) {
		Acts act = kit.acts();
		kit.block("ash_drift", "Ash Drift", 0.6, 0, "It fell as snow does and it does not melt. It is warm underneath, which is the opposite of snow.");
		kit.block("poured_grey", "Poured Grey", 1.6, 0, "Concrete with lead in it. It was poured once in a hurry and has been setting since.");
		kit.block("slag_crust", "Slag Crust", 1.2, 4, "Black glass with a seam of orange in it. The seam is not paint.");
		kit.ore("bunkerlead", "Bunkerlead", 0, -20, 140, 0, Items.IRON_NUGGET, "Lead from the walls, drawn out and gone dull. Everything here is lined with it. It has not helped.");
		kit.ore("geigerite", "Geigerite", 1, -40, 120, 3, Items.GLOWSTONE_DUST, "It ticks in the hand. It ticks faster the longer you hold it and you will find you hold it still.");
		kit.ore("sealwax", "Sealwax", 2, -64, 60, 0, Items.REDSTONE, "Red wax for stamping a closing. It will seal a door, a letter and a mouth.");
		kit.ore("final_copper", "Final Copper", 3, -64, 30, 1, Items.COPPER_INGOT, "The last of the wiring. It carries a current that stopped some time ago and keeps the habit.");
		kit.part("night_key", "Night Key", Items.TRIPWIRE_HOOK, "The key the crew locks up with. It has been turned so many times that it is smooth and warm.");

		kit.armour("sealsuit", "Sealsuit", new String[] {"Sealed Hood", "Tank Jacket", "Taped Leggings", "Boot Covers"}, 0xE8841C, 1.0,
				"Hazard orange, a lead harness and two tanks down the back. The visor was sealed at the factory. Nobody has found how it opens.", STRENGTH, 35, SPEED, 6)
			.two("Rated. +30 Defense and +20 Strength.", DEFENSE, 30, STRENGTH, 20)
			.four("Sealed: your reading rises at half the rate and falls half as fast again. At 70 or more you have 120 more Defense.", STRENGTH, 30)
			.always(player -> {
				if (reading(player) >= 70) {
					act.buff(player, "sealsuit_guard", 1.5, DEFENSE, 120);
				}
			})
			.on(0, Kit.click("Seal the Visor", 30, 40, "Seals the suit for eight seconds. Your reading cannot rise and you have 150 more Defense.", player -> {
				seal(player, 8);
				act.buff(player, "sealsuit_seal", 8, DEFENSE, 150);
				Sfx.circle(player.level(), player.position().add(0, 1, 0), 1.4, ParticleTypes.CLOUD, 20);
				Acts.sound(player, "block.iron_door.close", 1.2, 1.2);
			}))
			.on(1, Kit.onHurt("Vent the Tanks", 10, "Hit while your reading is 50 or more and the tanks vent: 30 comes off your reading and everything within four blocks of you is cut for 260.", (player, attacker) -> {
				if (Gear.setForm(player, "sealsuit") <= 0 || reading(player) < 50) {
					return;
				}
				add(player, -30);
				Gear.nearby(player.level(), player.position(), 4, Gear.enemies(player)).forEach(each -> act.strike(player, each, 260));
				Sfx.circle(player.level(), player.position().add(0, 0.6, 0), 4, ParticleTypes.CLOUD, 30);
				Acts.sound(player, "entity.breeze.wind_burst", 1.2, 1.1);
			})).winged().make();

		kit.gear("closing_order", "Closing Order", ItemKind.SWORD, true, "The order as a plate of lead, with the seal still wet. It will not be countersigned. It can be served.",
			List.of(Kit.click("Serve the Order", 60, 9, "Cuts a wide arc six blocks deep for 230 plus 5 for every point of your reading. Served, the order is struck off: your reading drops by 40.", player -> {
				ServerLevel level = player.level();
				Vec3 at = player.position(), look = com.civilcraft.slayer.Kit.flat(player.getLookAngle());
				double damage = 230 + 5 * reading(player);
				Gear.slash(player, AMBER, 6, 170);
				for (LivingEntity each : Gear.nearby(level, at, 6, Gear.enemies(player))) {
					Vec3 off = each.position().subtract(at);
					if (Gear.inCone(off.x, off.z, look.x, look.z, 75)) {
						act.strike(player, each, damage);
					}
				}
				add(player, -40);
				Acts.sound(player, "block.anvil.land", 1.0, 1.5);
			})), DAMAGE, 205, STRENGTH, 90, CRIT_DAMAGE, 40, DEFENSE, 20);
		kit.gear("alarm_pike", "Alarm Pike", ItemKind.SPEAR, false, "Two horns on a pole. Wind it up and the whole room knows where you are.",
			List.of(Kit.click("Sound the Alarm", 55, 12, "Winds a siren up where you stand. Each second for five it drags everything within 12 blocks about two blocks closer and cuts it for 70. The fifth cuts for 360. Each pulse puts 10 on your reading.", player -> {
				ServerLevel level = player.level();
				Vec3 at = player.position();
				for (int i = 0; i < 5; i++) {
					int n = i;
					Tasks.later(n * 20, () -> {
						if (!player.isAlive()) {
							return;
						}
						Gear.nearby(level, at, 12, Gear.enemies(player)).forEach(each -> {
							act.strike(player, each, n == 4 ? 360 : 70);
							Vec3 way = at.subtract(each.position()).multiply(1, 0, 1);
							if (!Gear.resistsControl(each) && way.length() > 2.5) {
								Vec3 push = way.normalize().scale(0.9);
								each.setDeltaMovement(push.x, 0.1, push.z);
								each.needsSync = true;
							}
						});
						Sfx.circle(level, at.add(0, 0.3, 0), 12, ParticleTypes.END_ROD, 40);
						Acts.sound(level, at, "block.note_block.bit", 2.0, n % 2 == 0 ? 1.4 : 0.9);
						add(player, 10);
					});
				}
			})), DAMAGE, 178, STRENGTH, 85, SPEED, 10);
		kit.gear("flare_bow", "Flare Bow", ItemKind.BOW, false, "It does not fire arrows. It fires the thing you fire when you want to be found.",
			List.of(Kit.swing("Fire the Flare", 40, 10, "Fires a flare up to 30 blocks out. It burns for eight seconds. Every half second everything within six blocks of it glows and is cut for 50 plus your reading.", player -> {
				Vec3 at = Acts.aim(player, 30);
				double damage = 50 + reading(player);
				ServerLevel level = player.level();
				Acts.patch(player, at, AMBER, 6, 160, each -> {
					act.strike(player, each, damage);
					Acts.effect(each, MobEffects.GLOWING, 2, 0);
				});
				Tasks.Handle glow = Tasks.every(4, () -> Sfx.burst(level, at.add(0, 2.5, 0), ParticleTypes.FLAME, 4, 0.06));
				Tasks.later(160, glow::cancel);
				Beam.fire(level, player.getEyePosition().add(0, -0.4, 0), at.add(0, 2, 0), new Beam.Options(AMBER, 0.12f, 8, false));
				Acts.sound(player, "entity.firework_rocket.launch", 1.2, 0.8);
			})), DAMAGE, 170, STRENGTH, 75, CRIT_CHANCE, 12);
		kit.gear("hatch_maul", "Hatch Maul", ItemKind.MACE, false, "The wheel off a blast door, on a pole, for anyone who wanted to shut something harder.",
			List.of(Kit.click("Dog the Hatch", 55, 10, "Slams the ground five blocks round for 250 and shuts a hatch on whatever it catches: held for two seconds, then cut for 200 more. For three seconds you have 60 more Defense and 2 for every point of your reading.", player -> {
				Vec3 at = player.position().add(com.civilcraft.slayer.Kit.flat(player.getLookAngle()).scale(2.5));
				ServerLevel level = player.level();
				double guard = 60 + 2 * reading(player);
				act.blast(player, at, AMBER, 5, 10, 250, hit -> {
					hit.forEach(each -> Gear.slow(each, 90, 40));
					act.buff(player, "hatch_maul", 3, DEFENSE, guard);
					Sfx.burst(level, at, ParticleTypes.CLOUD, 24, 0.25);
					Acts.sound(level, at, "block.iron_door.close", 1.5, 0.6);
					Tasks.later(40, () -> hit.forEach(each -> {
						if (each.isAlive()) {
							act.strike(player, each, 200);
						}
					}));
				});
			})), DAMAGE, 235, STRENGTH, 95, DEFENSE, 30);
		kit.gear("wall_tally", "Wall Tally", ItemKind.STAFF, false, "The count, on a board, in chalk. It is kept up to date by something that is not the chalk.",
			List.of(Kit.click("Take the Count", 70, 12, "Counts every enemy within 22 blocks. The wall counts you as well: every 25 of your reading is one more on the count, up to 14. Three seconds later each counted enemy is cut for 90 plus 70 for every one on the count.", player -> {
				ServerLevel level = player.level();
				List<LivingEntity> seen = Gear.nearby(level, player.position(), 22, Gear.enemies(player));
				int count = Math.min(14, seen.size() + (int) (reading(player) / 25));
				seen.forEach(each -> {
					Acts.effect(each, MobEffects.GLOWING, 3, 0);
					Sfx.burst(level, each.getEyePosition().add(0, 0.4, 0), ParticleTypes.CRIT, 6, 0.2);
				});
				Txt.actionBar(player, "&7Counted &6" + count + "&7.");
				Acts.sound(player, "block.note_block.xylophone", 1.2, 1.3);
				Tasks.later(60, () -> seen.forEach(each -> {
					if (each.isAlive()) {
						act.strike(player, each, 90 + 70 * count);
					}
				}));
			})), DAMAGE, 84, INTELLIGENCE, 224);

		kit.tool(ItemKind.PICKAXE, "plumb_pick", "Plumb Pick", "A weight on a line and a pick on the weight. It tells you what is under you, and how far.",
			Kit.click("Drop the Plumb", 30, 20, "Lets a plumb line down through the ground under you, five blocks wide and forty deep. Every ore of this world on the line shows itself and the count is said.", player -> {
				ServerLevel level = player.level();
				Set<net.minecraft.world.level.block.Block> ores = new HashSet<>();
				ores().forEach(ore -> ores.add(Blk.of("cc:" + ore.blockId()).getBlock()));
				BlockPos mid = player.blockPosition();
				int found = 0;
				for (int dy = 1; dy <= 40; dy++) {
					for (int dx = -2; dx <= 2; dx++) {
						for (int dz = -2; dz <= 2; dz++) {
							BlockPos at = mid.offset(dx, -dy, dz);
							if (ores.contains(level.getBlockState(at).getBlock())) {
								found++;
								Vec3 centre = Vec3.atCenterOf(at);
								Sfx.burst(level, centre, ParticleTypes.END_ROD, 3, 0.05);
								if (found <= 6) {
									Tasks.later(found * 3, () -> Acts.sound(level, centre, "block.note_block.hat", 1.0, 1.0 + (mid.getY() - centre.y) / 60));
								}
							}
						}
					}
				}
				Sfx.line(level, player.position(), player.position().add(0, -40, 0), ParticleTypes.CRIT, 1.0);
				Txt.actionBar(player, found == 0 ? "&7The plumb hangs free." : "&6" + found + " &7below.");
			}));
		kit.tool(ItemKind.TOOL_AXE, "fence_axe", "Fence Axe", "For the one part of the fence that was meant to be cut.", null, STRENGTH, 12);
		kit.tool(ItemKind.SHOVEL, "ash_scoop", "Ash Scoop", "It holds a great deal and it is never full.", null, DEFENSE, 14);
		kit.tool(ItemKind.HOE, "drain_hoe", "Drain Hoe", "Cleans the channels between the beds. There were beds.", null, HEALTH, 22);
		kit.tool(ItemKind.FISHING_ROD, "dip_rod", "Dip Rod", "A line with a lamp on the end of it. Whatever is down there is shy until the lamp goes.", null, INTELLIGENCE, 20);

		kit.charm("spare_dial", "Spare Dial", Items.CLOCK, "Issued as a spare. The one it was spare for is long past mending.",
			"Your reading falls 1.5 faster every second.", player -> {
			}, HEALTH, 30, DEFENSE, 15);
		kit.charm("dead_switch", "Dead Switch", Items.LEVER, "You hold it down. If you let go, something happens. Nobody wrote what.",
			"While your reading is 50 or more you have 70 more Strength and 40 more Speed.", player -> {
				if (reading(player) >= 50) {
					act.buff(player, "dead_switch", 2, STRENGTH, 70, SPEED, 40);
				}
			}, STRENGTH, 15, CRIT_CHANCE, 5);
		kit.food("tinned_peaches", "Tinned Peaches", Items.GOLDEN_CARROT, "Packed before any of this. The tin is dented and the peaches are fine, which is the worst part.", "Eat",
			"Heals 30% of your health and takes 25 off your reading.", 20, player -> {
				Acts.heal(player, 0.3);
				add(player, -25);
			}, "minecraft:iron_nugget", 3, "minecraft:sugar", 2);
		kit.food("thermos_tea", "Thermos of Tea", Items.HONEY_BOTTLE, "Still hot. Nobody will say whose it was.", "Drink",
			"Takes 40 off your reading and gives 40 more Speed for 20 seconds.", 30, player -> {
				add(player, -40);
				act.buff(player, "thermos_tea", 20, SPEED, 40);
			}, "minecraft:glass_bottle", 1, "minecraft:dried_kelp", 2);
		kit.odd("hand_siren", "Hand Siren", Items.BELL, "A crank and a horn. It was for calling the shift. It calls everything.",
			Kit.click("Crank the Siren", 0, 30, "Winds the siren: everything within 18 blocks is slowed by 60% for four seconds and the nearest five are cut for 120. It puts 30 on your reading.", player -> {
				ServerLevel level = player.level();
				Vec3 at = player.position();
				List<LivingEntity> near = Gear.nearby(level, at, 18, Gear.enemies(player));
				near.forEach(each -> Gear.slow(each, 60, 80));
				near.stream().sorted(Comparator.comparingDouble(each -> each.distanceToSqr(at))).limit(5).forEach(each -> act.strike(player, each, 120));
				add(player, 30);
				siren(player);
				Sfx.circle(level, at.add(0, 0.3, 0), 18, ParticleTypes.END_ROD, 60);
				Acts.sound(player, "block.bell.use", 2.0, 0.6);
			}));

		creatures(kit);
		sunk("lastreading_sunk_bunker", "Bunker 4", 4, 7, "lastreading_watchman", "lastreading_watchman", "lastreading_counter");
		site("lastreading_gauge_house", "The Gauge House", 3, "lastreading_counter", "lastreading_watchman", "lastreading_watchman");
		sunk("lastreading_siren_post", "The Siren Post", 3, 4, "lastreading_counter", "lastreading_counter", "lastreading_watchman");
		kit.loot("lastreading_sunk_bunker", Loot.drop("minecraft:paper", 3, 8, 0.7), Loot.drop("tinned_peaches", 1, 3, 0.6), Loot.rare("spare_dial", 0.02));
		kit.loot("lastreading_gauge_house", Loot.drop("minecraft:paper", 4, 12, 0.8), Loot.drop("division_scrap", 1, 3, 0.4), Loot.drop("thermos_tea", 1, 2, 0.5), Loot.rare("dead_switch", 0.02));
		kit.loot("lastreading_siren_post", Loot.drop("minecraft:iron_ingot", 3, 9, 0.6), Loot.drop("minecraft:copper_ingot", 2, 8, 0.6), Loot.rare("hand_siren", 0.01));
		kit.loot("lastreading_final_desk", Loot.drop("minecraft:gold_ingot", 4, 12, 0.6), Loot.drop("thermos_tea", 2, 4, 0.8));
	}

	private void creatures(Kit kit) {
		watchman = kit.creature(MobType.define("lastreading_watchman", EntityTypes.ZOMBIE).name("Watchman").hp(30).speed(1.0).every(20, mob -> {
			// He is still doing his round. Whoever is loud, he finds. Whoever is quiet is part of the furniture.
			if (mob.getTarget() instanceof ServerPlayer player && reading(player) >= 40 && mob.distanceToSqr(player) < 900) {
				Acts.effect(mob, MobEffects.SPEED, 2, 1);
			}
		}), Look.suit("lastreading_watchman").withHead());
		counter = kit.creature(MobType.define("lastreading_counter", EntityTypes.STRAY).name("Counter").hp(24).equip(EquipmentSlot.MAINHAND, "minecraft:bow").every(80, mob -> {
			// He counts whoever is in front of him and marks the place they stand. It is a poor place to stand for long.
			if (mob.getTarget() instanceof ServerPlayer player && player.distanceToSqr(mob) < 576) {
				Vec3 at = player.position();
				Telegraph.circle((ServerLevel) mob.level(), at, 3, 36, AMBER).onFire(() -> {
					if (player.isAlive() && player.position().distanceTo(at) <= 3) {
						Damage.deal(player, mob, Hit.mob(Vitals.maxHp(player) * 0.11).knockback(0));
						add(player, 6);
					}
				});
				Acts.sound(mob, "block.note_block.xylophone", 1.0, 1.4);
			}
		}), Look.suit("lastreading_counter").withHead());
		MobType washer = kit.creature(MobType.define("lastreading_washer", EntityTypes.VINDICATOR).name("Washer").hp(46).speed(1.1).scale(1.15)
			.equip(EquipmentSlot.MAINHAND, "minecraft:iron_axe").every(50, mob -> {
				// It was sent to hose the crew down. It still has the hose, and the spray puts a good deal on a reading.
				if (mob.getTarget() instanceof ServerPlayer player && player.distanceToSqr(mob) > 16 && player.distanceToSqr(mob) < 196) {
					Vec3 from = mob.position(), way = com.civilcraft.slayer.Kit.flat(player.position().subtract(from));
					Telegraph.cone((ServerLevel) mob.level(), from, way, 40, 14, 26, STEAM).onFire(() -> {
						Vec3 off = player.position().subtract(from);
						if (player.isAlive() && off.horizontalDistance() < 14 && Gear.inCone(off.x, off.z, way.x, way.z, 40)) {
							Damage.deal(player, mob, Hit.mob(Vitals.maxHp(player) * 0.08).knockback(0));
							add(player, 16);
						}
					});
					Acts.sound(mob, "block.water.ambient", 1.4, 0.6);
				}
			}), Look.suit("lastreading_washer").withHead());
		local(watchman, 6);
		local(counter, 4);
		hunter(washer);
		body = kit.creature(CopyBoss.body("lastreading_closing_crew", "The Closing Crew", EntityTypes.ZOMBIE, 2.0), null);
	}

	@Override
	public CopyBoss boss(ServerLevel level, Vec3 centre, int participants) {
		return new ClosingCrew(this, level, centre, participants);
	}

	/**
	 * The Closing Crew: four people in sealed suits who lock the post up every night and have not been told to stop. Each has a job.
	 * The counter takes a headcount and strikes anyone who stands where somebody else does. The valve hand shuts the doors in order
	 * and leaves two open. The sealer welds a line to each of them. The foreman calls the count at the end, and whoever has been
	 * standing still has the most on theirs.
	 */
	private static final class ClosingCrew extends CopyBoss {
		ClosingCrew(Copy copy, ServerLevel level, Vec3 centre, int participants) {
			super(copy, body, level, centre, participants, rare("dead_switch", 0.08), rare("hand_siren", 0.04));
			basicAttack(pct(10), 1.7);
			move(headcount(), 1.7, 11);
			move(lockUp(), 1.8, 14);
			move(pressureRing(), 1.6, 12);
			move(weld(), 1.4, 9);
			move(finalCount().fromPhase(2), 2.0, 22);
			phase(0.6, () -> {
				say("&6Foreman: &7Shift is not over. Lock the east side.");
				call(watchman, 2, 9);
			});
			phase(0.3, () -> {
				say("&6Foreman: &7Lights out. Count everybody.");
				call(counter, 2, 9);
			});
		}

		/** What the reading adds to a hit: the more somebody has stood still, the more of this lands on them. */
		private void extra(Telegraph mark, double share) {
			for (ServerPlayer player : present()) {
				if (mark.contains(player.position())) {
					Damage.deal(player, boss(), Hit.mob(damage(pct(share) * reading(player) / 100)).knockback(0));
				}
			}
		}

		/** One ring under every person. It hurts more for each other person inside it, so stand apart. */
		private Move headcount() {
			return Move.of("Headcount", (fight, target, windup) -> {
				say("&6Counter: &7One. Two. Do not stand together.");
				fight.cue(SoundEvents.EVOKER_PREPARE_ATTACK, 0.9f);
				for (ServerPlayer person : fight.present()) {
					Vec3 at = person.position();
					Telegraph mark = Telegraph.circle(level(), at, 4.5, windup, AMBER);
					fight.mark(mark, () -> {
						long inside = fight.present().stream().filter(other -> mark.contains(other.position())).count();
						fight.hit(mark, pct(14 + 7 * Math.max(0, inside - 1)), 0.6, at);
						extra(mark, 10);
						Acts.sound(boss(), "block.bell.use", 1.5, 0.8);
					});
				}
			});
		}

		/** Six of eight doors shut one after another down spokes from the middle. The two beside each other that stay open are the way out. */
		private Move lockUp() {
			return Move.of("Lock Up", (fight, target, windup) -> {
				say("&6Valve: &7Doors. In order. Starting now.");
				fight.cue(SoundEvents.EVOKER_PREPARE_SUMMON, 0.7f);
				Vec3 at = boss().position();
				int open = boss().getRandom().nextInt(8);
				double turn = boss().getRandom().nextDouble() * 0.8;
				for (int k = 0; k < 8; k++) {
					if (k == open || k == (open + 1) % 8) {
						continue;
					}
					double a = Math.PI * 2 * k / 8 + turn;
					Vec3 end = at.add(Math.cos(a) * 30, 0, Math.sin(a) * 30);
					Telegraph mark = Telegraph.line(level(), at, end, 7.5, windup + k * 3, AMBER);
					fight.mark(mark, () -> {
						fight.hit(mark, pct(26), 0.8, at);
						extra(mark, 12);
						Acts.sound(boss(), "block.iron_door.close", 2, 0.7);
					});
				}
			});
		}

		/** Six jets round somebody and a quiet middle. The middle is where the reading climbs. */
		private Move pressureRing() {
			return Move.of("Pressure Ring", (fight, target, windup) -> {
				say("&6Valve: &7Pressure is up. Somebody stand in the middle.");
				fight.cue(SoundEvents.EVOKER_PREPARE_ATTACK, 1.2f);
				for (ServerPlayer person : fight.present()) {
					Vec3 mid = person.position();
					for (int i = 0; i < 6; i++) {
						double a = Math.PI * i / 3;
						Vec3 at = mid.add(Math.cos(a) * 5.5, 0, Math.sin(a) * 5.5);
						Telegraph mark = Telegraph.circle(level(), at, 3, windup, STEAM);
						fight.mark(mark, () -> {
							fight.hit(mark, pct(18), 0.5, at);
							Sfx.burst(level(), at.add(0, 1, 0), ParticleTypes.CLOUD, 14, 0.2);
						});
					}
					fight.after(windup, () -> {
						if (person.isAlive() && person.position().distanceTo(mid) < 2.5) {
							add(person, 18);
						}
					});
				}
			});
		}

		/** A bar of heat from the boss to each person that stays hot for four seconds. */
		private Move weld() {
			return Move.of("Weld", (fight, target, windup) -> {
				say("&6Sealer: &7Hold still. This will not take long.");
				fight.cue(SoundEvents.EVOKER_PREPARE_SUMMON, 1.4f);
				Vec3 from = boss().position();
				for (Vec3 to : everyone()) {
					Vec3 way = com.civilcraft.slayer.Kit.flat(to.subtract(from));
					Vec3 end = from.add(way.scale(26));
					Telegraph mark = Telegraph.line(level(), from, end, 2.4, windup, WELD);
					fight.mark(mark, () -> {
						fight.hit(mark, pct(16), 0.4, from);
						extra(mark, 8);
						for (int t = 10; t <= 80; t += 10) {
							fight.after(t, () -> {
								Sfx.line(level(), from.add(0, 0.4, 0), end.add(0, 0.4, 0), ParticleTypes.SMALL_FLAME, 1.0);
								for (ServerPlayer person : fight.present()) {
									Vec3 line = end.subtract(from), rel = person.position().subtract(from);
									double along = Math.clamp(rel.dot(line) / Math.max(0.01, line.lengthSqr()), 0, 1);
									if (from.add(line.scale(along)).distanceTo(person.position()) < 1.5) {
										Damage.deal(person, boss(), Hit.mob(damage(pct(5))).knockback(0));
									}
								}
							});
						}
					});
				}
			});
		}

		/** The siren winds up and then everybody is counted. What it takes depends on how long they have stood still. */
		private Move finalCount() {
			return Move.of("Final Count", (fight, target, windup) -> {
				say("&6Foreman: &7Everyone present. Reading out.");
				Vec3 at = boss().position();
				Telegraph mark = Telegraph.circle(level(), at, 32, windup, ALARM);
				for (int t = 0; t < windup; t += 10) {
					double pitch = t % 20 == 0 ? 1.45 : 0.95;
					fight.after(t, () -> {
						Acts.sound(boss(), "block.note_block.pling", 2.5, pitch);
						Sfx.circle(level(), at.add(0, 1, 0), 8, ParticleTypes.FLAME, 24);
					});
				}
				fight.mark(mark, () -> {
					for (ServerPlayer person : fight.present()) {
						double share = 10 + 0.28 * reading(person);
						Damage.deal(person, boss(), Hit.mob(damage(pct(share))).knockback(0));
						add(person, -40);
					}
					Acts.sound(boss(), "block.bell.resonate", 3, 0.5);
				});
			});
		}

		/** Four people in sealed suits standing shoulder to shoulder, each with the tool of the job. */
		@Override
		protected void dress() {
			hideBody(boss());
			BlockState suit = Blk.of("orange_concrete"), dark = Blk.of("black_concrete"), tank = Blk.of("light_gray_concrete"), glass = Blk.of("light_blue_stained_glass"),
				yellow = Blk.of("yellow_concrete"), slate = Blk.of("gray_concrete"), wheel = Blk.of("iron_block"), flame = Blk.of("magma_block"),
				chalk = Blk.of("white_concrete");
			Body crew = Body.on(boss());
			person(crew, 0.0, 0.3, 1.2f, suit, dark, tank, glass, yellow);
			person(crew, -2.0, 0.0, 1.0f, suit, dark, tank, glass, slate);
			person(crew, 2.0, 0.0, 1.0f, suit, dark, tank, glass, wheel);
			person(crew, 0.0, -2.0, 1.0f, suit, dark, tank, glass, flame);
			crew.block(chalk, -2.0, 2.5, 0.9, 0.9f, 1.0f, 0.1f);
			crew.start();
			onCleanup(crew::stop);
		}

		/** One crew member: boots, a suit, a tank, a hood with a visor and whatever the job holds. */
		private static void person(Body crew, double ox, double oz, float size, BlockState suit, BlockState dark, BlockState tank, BlockState glass, BlockState tool) {
			crew.block(dark, ox, 0.7 * size, oz, 0.9f * size, 1.4f * size, 0.6f * size)
				.block(suit, ox, 2.0 * size, oz, 1.1f * size, 1.3f * size, 0.7f * size)
				.block(tank, ox, 2.1 * size, oz - 0.6 * size, 0.7f * size, 1.3f * size, 0.45f * size)
				.block(suit, ox, 3.1 * size, oz, 0.85f * size, 0.85f * size, 0.85f * size)
				.block(glass, ox, 3.12 * size, oz + 0.45 * size, 0.6f * size, 0.35f * size, 0.1f * size)
				.block(tool, ox + 0.85 * size, 2.1 * size, oz + 0.4 * size, 0.3f * size, 0.9f * size, 0.3f * size);
		}
	}
}
