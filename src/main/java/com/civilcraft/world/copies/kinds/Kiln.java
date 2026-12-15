package com.civilcraft.world.copies.kinds;

import static com.civilcraft.stats.Stat.*;

import com.civilcraft.core.Tasks;
import com.civilcraft.items.ItemKind;
import com.civilcraft.items.ability.slayer.Gear;
import com.civilcraft.mobs.Loot;
import com.civilcraft.mobs.MobType;
import com.civilcraft.mobs.boss.Move;
import com.civilcraft.mobs.boss.Moves;
import com.civilcraft.mobs.look.Look;
import com.civilcraft.slayer.Body;
import com.civilcraft.stats.Mana;
import com.civilcraft.stats.Vitals;
import com.civilcraft.stats.damage.Damage;
import com.civilcraft.stats.damage.Hit;
import com.civilcraft.vfx.Beam;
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
import com.civilcraft.world.protect.Protection;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

/**
 * Copy 23, Kiln. Below nought the copy stopped forgetting and started making things up, and what it made up here was a firing.
 * The whole world went through a kiln. Its hills came out glazed celadon and crazed with fine dark lines, its mountains are
 * stacks of blue and white bowls with the lids still on, and the plains between are dunes of clay dust with sherds standing in
 * them as tall as towers. Pots bigger than houses stand about half sunk, cracked open so you can walk in. Under the black crust
 * of the firebox country the ovens are still lit. A clay party came for the clay and were kept: they were fired with the rest.
 */
public final class Kiln extends Copy {
	private static final String[] BIOMES = {"glazed_downs", "cobalt_steeps", "bisque_dunes", "firebox", "slip_flats"};
	private static final int CELADON = 0x7FB8A4;
	private static final Map<UUID, Integer> CRACKS = new HashMap<>();
	private static final Map<UUID, Map<UUID, Integer>> GILT = new HashMap<>();
	private static final Map<UUID, Integer> HEAT = new HashMap<>();
	private static final Map<UUID, Integer> SPYHOLE = new HashMap<>();
	private static MobType greenware;
	private static MobType stoker;
	private static MobType body;

	public Kiln() {
		super("23", "Kiln", -19, CELADON);
	}

	@Override
	public String arrival() {
		return "It is warm underfoot. Everything here has been fired once already.";
	}

	@Override
	public List<String> biomes() {
		return List.of(BIOMES);
	}

	@Override
	public List<String> rock() {
		return List.of("cc:bisque", "white_terracotta", "terracotta", "brown_terracotta", "orange_terracotta", "cc:oven_brick");
	}

	@Override
	public String bossPlace() {
		return "kilnworld_bottle_kiln";
	}

	@Override
	public Land land(long seed, Ground original) {
		return new Fired(seed);
	}

	/** Takes blocks from {@link Fired#lay}: a column being made, or a tally of where the solid blocks are. */
	@FunctionalInterface
	private interface Out {
		void set(int y, BlockState state);

		default void fill(int from, int to, BlockState state) {
			for (int y = from; y <= to; y++) {
				set(y, state);
			}
		}
	}

	/**
	 * Fired ground. Five countries, each the shape of a different thing in a pottery, laid over one rolling body of fired clay.
	 * The glazed downs are domes up to two hundred blocks high, crazed all over and mended in places with seams of gold, with
	 * pinholes in the glaze you can fall a long way down. The cobalt steeps are blue and white terraces with stacks of bowls a
	 * hundred blocks tall standing on them, a lid on each that hangs out over the drop. The bisque dunes are clay dust with
	 * curved sherds standing in it, leaning, thirty to sixty blocks long. The firebox is a black crust with glowing cracks, and
	 * under it domed ovens are still lit, with a chimney up out of each and a ramp down into it. The slip flats are low and wet.
	 * Over all of it pots the size of towers stand in hollows, cracked open at the foot, and the handles of pots buried whole
	 * come up out of the ground in arches.
	 */
	private static final class Fired extends Land {
		private static final int LOW = -64;
		private static final int HIGH = 320;
		private final BlockState celadon = b("cc:celadon_glaze"), cobalt = b("cc:cobalt_glaze"), bisque = b("cc:bisque"), brick = b("cc:oven_brick"), white = b("white_terracotta"),
			terra = b("terracotta"), brown = b("brown_terracotta"), orange = b("orange_terracotta"), bedrock = b("bedrock"), crack = b("cyan_terracotta"), gold = b("gold_block"),
			calcite = b("calcite"), magma = b("magma_block"), shroom = b("shroomlight"), crust = b("black_terracotta"), ash = b("gray_terracotta"), mud = b("mud"), clay = b("clay"),
			powder = b("white_concrete_powder"), air = b("air"), leaves = b("oak_leaves[persistent=true]"), bloom = b("flowering_azalea_leaves[persistent=true]"), tuft = b("short_grass"),
			crock = b("decorated_pot"), orchid = b("blue_orchid"), cornflower = b("cornflower"), dead = b("dead_bush"), fire = b("campfire[lit=true]"), roots = b("mangrove_roots"),
			lily = b("lily_of_the_valley");

		Fired(long seed) {
			super(seed);
		}

		/** One pot standing in its hollow. */
		private record Pot(double x, double z, double d, int foot, int tall, double belly, double crack, double broken, double seam, int glaze) {
			double radius(double t) {
				if (t < 0.72) {
					return belly * (0.5 + 0.5 * Math.sin(Math.PI * t / 0.72));
				}
				return t < 0.9 ? belly * 0.36 : belly * 0.47;
			}
		}

		private static double turn(double a, double b) {
			double d = Math.abs(a - b) % (Math.PI * 2);
			return d > Math.PI ? Math.PI * 2 - d : d;
		}

		private int kind(int x, int z) {
			return (int) (Noise.cell(seed ^ 0x11, x, z, 230).roll(1) * BIOMES.length);
		}

		@Override
		public int biome(int x, int z) {
			return kind(x, z);
		}

		/** The fired body of the land with nothing standing on it or dug out of it. */
		private double ground(double x, double z) {
			Noise.Cell bc = Noise.cell(seed ^ 0x11, x, z, 230);
			int kind = (int) (bc.roll(1) * BIOMES.length);
			double e = Noise.step(2, 40, bc.edge());
			double base = 74 + 22 * Noise.layers(seed ^ 2, x, z, 380, 3);
			return switch (kind) {
				case 0 -> base + e * (105 * Math.pow(Math.max(0, 0.55 + 0.6 * Noise.layers(seed ^ 3, x, z, 150, 2)), 2.2) + 8);
				case 1 -> {
					double t = 70 * Math.max(0, Noise.layers(seed ^ 4, x, z, 200, 2) + 0.35);
					double stepped = Math.floor(t / 9) * 9 + (t % 9) * 0.2;
					yield base + e * (stepped + 12);
				}
				case 2 -> base + e * (16 * Noise.ridge(seed ^ 6, x + 0.5 * z, z, 70) + 5 * Noise.at(seed ^ 7, x, z, 40) - 10);
				case 3 -> base + e * (24 + 5 * Noise.at(seed ^ 9, x, z, 60));
				default -> Noise.mix(base, 57 + 3 * Noise.layers(seed ^ 12, x, z, 60, 2), e);
			};
		}

		private Pot pot(int x, int z) {
			Noise.Cell pc = Noise.cell(seed ^ 14, x, z, 270);
			if (pc.roll(1) > 0.6) {
				return null;
			}
			double belly = 13 + 9 * pc.roll(2);
			if (pc.distance() > belly + 32) {
				return null;
			}
			int tall = 46 + (int) (30 * pc.roll(3));
			double low = Math.min(ground(pc.x(), pc.z()), 74 + 22 * Noise.layers(seed ^ 2, pc.x(), pc.z(), 380, 3) + 10);
			int foot = (int) Math.round(low - tall * (0.1 + 0.25 * pc.roll(4)));
			return new Pot(pc.x(), pc.z(), pc.distance(), foot, tall, belly, pc.roll(5) * Math.PI * 2, pc.roll(6) * Math.PI * 2, pc.roll(7) * Math.PI * 2,
				(int) (pc.roll(8) * 3));
		}

		@Override
		public int surface(int x, int z) {
			boolean[] solid = new boolean[HIGH - LOW];
			lay(x, z, (y, state) -> {
				if (y >= LOW && y < HIGH) {
					solid[y - LOW] = !state.isAir() && state.getFluidState().isEmpty();
				}
			});
			for (int y = HIGH - 1; y >= LOW; y--) {
				if (solid[y - LOW]) {
					return y;
				}
			}
			return LOW;
		}

		@Override
		public void column(Column c) {
			lay(c.x, c.z, c::set);
		}

		/** Lays one column. Everything here is a function of position and seed, so surface and column can never disagree. */
		private void lay(int x, int z, Out o) {
			Noise.Cell bc = Noise.cell(seed ^ 0x11, x, z, 230);
			int kind = (int) (bc.roll(1) * BIOMES.length);
			double e = Noise.step(2, 40, bc.edge());
			double h = ground(x, z);
			Pot pot = pot(x, z);
			if (pot != null) {
				// The pot stands in a hollow of its own, so it is never buried past the shoulder.
				h = Math.min(h, Noise.mix(pot.foot + pot.tall * 0.45, h, Noise.step(pot.belly + 2, pot.belly + 30, pot.d)));
			}
			int top = (int) Math.round(h);
			o.set(LOW, bedrock);
			if (Noise.unit(Noise.hash(seed, x, z)) < 0.5) {
				o.set(LOW + 1, bedrock);
			}
			o.fill(LOW + 1, Math.min(top, 0), brown);
			for (int y = 1; y <= top - 12; y++) {
				// Fired in courses: a band of orange every seventh block, so a cliff shows how the clay was laid.
				o.set(y, Math.floorMod(y + (int) (3 * Noise.at(seed ^ 21, x, z, 90)), 7) == 0 ? orange : terra);
			}
			o.fill(Math.max(1, top - 11), top - 3, white);
			o.fill(top - 2, top, bisque);
			boolean crazed = Noise.cell(seed ^ 16, x, z, 7).edge() < 0.8;
			switch (kind) {
				case 0 -> {
					o.fill(top - 1, top, celadon);
					if (Noise.ridge(seed ^ 17, x, z, 300) > 0.97 * (2 - e)) {
						// Somebody mended the hills. The seams run for miles.
						o.set(top, gold);
					} else if (crazed) {
						o.set(top, crack);
					}
				}
				case 1 -> {
					for (int y = top - 7; y <= top; y++) {
						o.set(y, Math.floorMod(y + (int) (2 * Noise.at(seed ^ 22, x, z, 50)), 5) < 2 ? calcite : cobalt);
					}
					if (crazed && Noise.at(seed ^ 23, x, z, 30) > 0.2) {
						o.set(top, calcite);
					}
				}
				case 2 -> {
					if (Noise.ridge(seed ^ 6, x + 0.5 * z, z, 70) > 0.85 && e > 0.5) {
						o.set(top, powder);
					}
				}
				case 3 -> {
					o.fill(top - 3, top, crust);
					if (crazed && Noise.at(seed ^ 24, x, z, 40) > -0.1) {
						// The crust has cracked and the heat shows through.
						o.set(top, magma);
						o.set(top - 1, magma);
					} else if (Noise.at(seed ^ 25, x, z, 24) > 0.45) {
						o.set(top, ash);
					}
				}
				default -> {
					double wet = Noise.at(seed ^ 13, x, z, 30);
					o.fill(top - 2, top, wet > 0.25 ? mud : clay);
					if (wet > 0.55) {
						o.set(top, bisque);
					}
				}
			}
			if (kind == 3 && e > 0.3) {
				fissure(x, z, top, e, o);
				oven(x, z, top, e, o);
			}
			if (kind == 0 && e > 0.5) {
				pinhole(x, z, top, o);
			}
			if (kind == 1 && e > 0.6) {
				stack(x, z, top, o);
			}
			if ((kind == 2 || kind == 0) && e > 0.4) {
				sherd(x, z, kind == 2 ? 0.7 : 0.15, o);
			}
			if ((kind == 2 || kind == 4) && e > 0.4) {
				handle(x, z, o);
			}
			if (pot != null && pot.d < pot.belly + 1) {
				pot(pot, x, z, o);
			}
		}

		/** A long crack in the firebox crust, twenty-odd blocks deep, with the heat lying in the bottom. */
		private void fissure(int x, int z, int top, double e, Out o) {
			double rf = Noise.ridge(seed ^ 10, x, z, 190);
			if (rf < 0.9) {
				return;
			}
			int floor = top - (int) Math.round(e * (rf - 0.9) / 0.1 * 26);
			if (floor < top - 2) {
				o.fill(floor + 1, top, air);
				o.set(floor, magma);
				o.set(floor - 1, magma);
			}
		}

		/** A domed oven under the crust, still lit, with a chimney up out of it and a ramp going down into it. */
		private void oven(int x, int z, int top, double e, Out o) {
			Noise.Cell oc = Noise.cell(seed ^ 11, x, z, 96);
			if (oc.roll(1) > 0.7 || e < 0.6) {
				return;
			}
			double rx = 14 + 6 * oc.roll(2), ry = 9;
			int mid = (int) Math.round(ground(oc.x(), oc.z())) - 30;
			double d = oc.distance();
			if (d < rx + 2) {
				double inner = d < rx ? ry * Math.sqrt(1 - (d / rx) * (d / rx)) : -1;
				double outer = (ry + 2) * Math.sqrt(Math.max(0, 1 - (d / (rx + 2)) * (d / (rx + 2))));
				o.fill((int) Math.round(mid - outer), (int) Math.round(mid + outer), brick);
				if (inner > 0) {
					int floor = (int) Math.round(mid - inner);
					o.fill(floor + 1, (int) Math.round(mid + inner), air);
					o.set(floor, Math.floorMod(x + z, 5) < 2 ? magma : brick);
					if (d < 1.6) {
						o.set(floor + 1, fire);
					}
				}
			}
			if (d < 3.2) {
				// The chimney, and three courses of it standing up out of the crust.
				o.fill(mid, top + 3, d < 2.2 ? air : brick);
			}
			double a = oc.roll(3) * Math.PI * 2;
			double along = (x - oc.x()) * Math.cos(a) + (z - oc.z()) * Math.sin(a), across = -(x - oc.x()) * Math.sin(a) + (z - oc.z()) * Math.cos(a);
			if (along > rx - 3 && along < rx + 40 && Math.abs(across) < 2.6) {
				int floor = (int) Math.round(mid - ry * 0.6 + (along - rx + 3) * 0.75);
				if (floor < top) {
					o.set(floor, brick);
					o.fill(floor + 1, Math.min(top, floor + 5), air);
					if (Math.abs(across) > 1.8 && floor + 5 < top) {
						o.fill(floor + 1, floor + 5, brick);
					}
				}
			}
		}

		/** A pinhole in the glaze: a round shaft forty blocks deep, glazed all the way down and glowing at the bottom. */
		private void pinhole(int x, int z, int top, Out o) {
			Noise.Cell hc = Noise.cell(seed ^ 18, x, z, 110);
			if (hc.roll(1) > 0.45) {
				return;
			}
			double r = 4 + 5 * hc.roll(2), d = hc.distance();
			if (d < r) {
				o.fill(top - 44, top, air);
				o.set(top - 45, Math.floorMod(x * 3 + z, 4) == 0 ? shroom : celadon);
			} else if (d < r + 1.5) {
				o.fill(top - 45, top, celadon);
			}
		}

		/** A stack of blue and white bowls a hundred blocks high, the lid still on it and wider than the stack. */
		private void stack(int x, int z, int top, Out o) {
			Noise.Cell sc = Noise.cell(seed ^ 5, x, z, 52);
			if (sc.roll(1) > 0.7) {
				return;
			}
			double r0 = 4 + 5 * sc.roll(2), d = sc.distance(), lid = r0 + 3 + 2 * sc.roll(5);
			if (d > lid + 0.5) {
				return;
			}
			int crown = Math.max(top + 40, 125 + (int) (85 * sc.roll(3)));
			double phase = sc.roll(4) * 30;
			for (int y = top - 2; y <= crown; y++) {
				double r = r0 * (0.78 + 0.22 * Math.sin((y + phase) / 4.5));
				if (y < top + 8) {
					r *= 0.72;
				}
				if (y > crown - 3) {
					r = lid;
				}
				if (d <= r) {
					boolean white = Math.floorMod((int) Math.floor((y + phase) / 4.5 * 2 / Math.PI), 4) == 0 || y > crown - 3 && y == crown;
					o.set(y, white ? calcite : cobalt);
				}
			}
			if (d < 1.6) {
				o.fill(crown + 1, crown + 3, calcite);
			}
		}

		/** A curved sherd of a pot nobody could have made, standing in the dust and leaning, its glaze on the upper face. */
		private void sherd(int x, int z, double chance, Out o) {
			Noise.Cell sh = Noise.cell(seed ^ 8, x, z, 66);
			if (sh.roll(1) > chance || sh.distance() > 70) {
				return;
			}
			double length = 22 + 36 * sh.roll(2), wide = 6 + 8 * sh.roll(3), a = sh.roll(4) * Math.PI * 2, tilt = Math.toRadians(12 + 30 * sh.roll(5));
			double sin = Math.sin(tilt), cos = Math.cos(tilt);
			double dx = x - sh.x(), dz = z - sh.z();
			double u = -dx * Math.sin(a) + dz * Math.cos(a), s = dx * Math.cos(a) + dz * Math.sin(a) - 0.03 * u * u;
			double v = s / sin;
			if (v < -8 || v > length) {
				return;
			}
			double half = wide * (1 - Math.pow(Math.max(0, v) / length, 1.6)) * (0.85 + 0.15 * Math.sin(v * 0.8 + sh.roll(6) * 10));
			if (Math.abs(u) > half) {
				return;
			}
			double mid = ground(sh.x(), sh.z()) - 8 + v * cos;
			double thick = 1.1 / sin;
			BlockState face = sh.roll(7) < 0.5 ? celadon : cobalt;
			for (int y = (int) Math.round(mid - thick); y <= (int) Math.round(mid + thick); y++) {
				o.set(y, y > mid + 0.3 ? (Math.abs(u) > half - 1 ? crack : face) : bisque);
			}
		}

		/** The handle of a pot that was buried whole, standing up out of the ground as an arch you can walk under. */
		private void handle(int x, int z, Out o) {
			Noise.Cell hc = Noise.cell(seed ^ 15, x, z, 170);
			if (hc.roll(1) > 0.5) {
				return;
			}
			double ring = 13 + 13 * hc.roll(2), tube = 2.5 + 1.8 * hc.roll(3), a = hc.roll(4) * Math.PI;
			double dx = x - hc.x(), dz = z - hc.z();
			double t = -dx * Math.sin(a) + dz * Math.cos(a), u = dx * Math.cos(a) + dz * Math.sin(a);
			if (Math.abs(t) >= tube) {
				return;
			}
			double w = Math.sqrt(tube * tube - t * t), outer = ring + w, inner = ring - w;
			if (Math.abs(u) > outer) {
				return;
			}
			double base = ground(hc.x(), hc.z()) - ring * 0.3;
			int hi = (int) Math.round(base + Math.sqrt(outer * outer - u * u));
			int lo = Math.abs(u) < inner ? (int) Math.round(base + Math.sqrt(inner * inner - u * u)) : (int) Math.round(base - 4);
			boolean mended = Math.abs(Math.abs(u) - ring * 0.45) < 0.8;
			for (int y = lo; y <= hi; y++) {
				o.set(y, mended ? gold : y >= hi - 1 ? celadon : y <= lo + 1 && Math.abs(u) < inner ? cobalt : bisque);
			}
		}

		/** One column of a pot: the foot, the shell with its crack and broken rim, and the hollow inside. */
		private void pot(Pot p, int x, int z, Out o) {
			double phi = Math.atan2(z - p.z, x - p.x);
			BlockState glaze = p.glaze == 0 ? celadon : p.glaze == 1 ? cobalt : bisque;
			double foot = p.radius(0);
			if (p.d <= foot + 0.5) {
				o.fill(p.foot - 1, p.foot + 1, bisque);
				if (p.d < 1.5) {
					o.set(p.foot + 1, shroom);
				}
			}
			for (int y = p.foot + 2; y <= p.foot + p.tall; y++) {
				double t = (y - p.foot) / (double) p.tall, r = p.radius(t);
				if (p.d > r + 0.5) {
					continue;
				}
				if (p.d <= r - 2.2) {
					o.set(y, air);
					continue;
				}
				double gap = (0.22 - 0.16 * t) * (1 + 0.3 * Math.sin(y * 0.9));
				double off = turn(phi, p.crack);
				if (t < 0.8 && off < gap || t > 0.62 + 0.15 * Math.abs(Math.sin(phi * 7)) && turn(phi, p.broken) < 0.6) {
					o.set(y, air);
					continue;
				}
				boolean skin = p.d > r - 1;
				if (skin && turn(phi, p.seam + 0.15 * Math.sin(y * 0.3)) < 0.05) {
					o.set(y, gold);
				} else if (skin && (t < 0.8 && off < gap + 0.06 || Noise.cell(seed ^ 19, phi * p.belly, y, 6).edge() < 0.5)) {
					o.set(y, crack);
				} else {
					o.set(y, skin ? glaze : bisque);
				}
			}
		}

		@Override
		public void dress(Dresser d) {
			// Glaze ran in the firing and set where it dripped, off every overhang and edge.
			d.scatter(3, -1, (x, y, z) -> {
				int kind = kind(x, z);
				BlockState drip = kind == 1 ? cobalt : kind == 3 ? magma : kind == 0 ? celadon : bisque;
				for (int[] side : new int[][] {{1, 0}, {-1, 0}, {0, 1}, {0, -1}}) {
					if (d.get(x + side[0], y - 1, z + side[1]).isAir() && d.get(x + side[0], y - 3, z + side[1]).isAir()) {
						d.hang(x + side[0], y - 1, z + side[1], d.range(2, 7), drip);
						return;
					}
				}
			});
			d.scatter(1.2, 0, (x, y, z) -> {
				if (d.get(x, y - 1, z).getBlock() != celadon.getBlock()) {
					return;
				}
				int roll = d.random.nextInt(10);
				if (roll < 4) {
					// A tree of fired clay with a crown that came out of the kiln a pale green.
					int trunk = d.range(4, 7);
					double lean = d.range(-1.5, 1.5);
					d.beam(x, y - 1, z, x + lean, y + trunk, z - lean, 0.9, 0.5, white);
					d.blob(x + lean, y + trunk + 1, z - lean, 2.6, 1.7, 2.6, 0.3, true, d.random.nextInt(3) == 0 ? bloom : leaves);
				} else if (roll < 8) {
					d.patch(x, y, z, 3, 9, d.random.nextBoolean() ? tuft : lily);
				} else {
					// A tea bowl as wide as a cart, dropped and left.
					double r = d.range(2.4, 3.6);
					d.disc(x, y, z, r - 1, false, celadon);
					for (int a = 0; a < 24; a++) {
						double ang = a * Math.PI / 12;
						d.set((int) Math.round(x + Math.cos(ang) * r), y + 1, (int) Math.round(z + Math.sin(ang) * r), a % 5 == 0 ? crack : celadon);
					}
				}
			});
			d.scatter(1.4, 1, (x, y, z) -> {
				net.minecraft.world.level.block.Block under = d.get(x, y - 1, z).getBlock();
				if (under != cobalt.getBlock() && under != calcite.getBlock()) {
					return;
				}
				if (d.random.nextInt(3) == 0) {
					// A vase that grew where it stood, banded like everything here.
					int tall = d.range(3, 6);
					for (int i = 0; i < tall; i++) {
						d.set(x, y + i, z, i % 2 == 0 ? calcite : cobalt);
					}
					d.set(x, y + tall, z, orchid);
				} else {
					d.patch(x, y, z, 3, 7, d.random.nextBoolean() ? cornflower : orchid);
				}
			});
			d.scatter(1.0, 2, (x, y, z) -> {
				int roll = d.random.nextInt(8);
				if (roll < 3) {
					d.patch(x, y, z, 3, 4, dead);
				} else if (roll < 5) {
					// A pot of an ordinary size, nearly under the dust.
					d.set(x, y - 1, z, crock);
				} else {
					double a = d.range(0.0, Math.PI * 2);
					d.spike(x, y, z, 1.1, d.range(4, 9), Math.cos(a) * 3, Math.sin(a) * 3, d.random.nextBoolean() ? celadon : bisque);
				}
			});
			d.scatter(0.9, 3, (x, y, z) -> {
				if (d.random.nextInt(3) == 0) {
					// A vent in the crust. The fire under it has never been let out.
					int tall = d.range(2, 4);
					d.post(x, y - 1, z, tall + 1, brick);
					d.set(x, y + tall, z, fire);
				} else {
					d.patch(x, y, z, 2, 3, dead);
				}
			});
			d.scatter(1.1, 4, (x, y, z) -> {
				int roll = d.random.nextInt(6);
				if (roll < 3) {
					// Stalks of slip that set as they dripped.
					d.post(x, y, z, d.range(2, 5), roots);
				} else if (roll < 5) {
					d.patch(x, y, z, 3, 5, d.random.nextBoolean() ? clay : mud);
				} else {
					d.set(x, y - 1, z, crock);
				}
			});
		}
	}

	@Override
	protected void content(Kit kit) {
		Acts act = kit.acts();
		kit.block("celadon_glaze", "Celadon Glaze", 1.6, 0, "Green as deep water and smooth as it. Look close and it is crazed all over.");
		kit.block("cobalt_glaze", "Cobalt Glaze", 1.6, 0, "Blue painted on white by a hand that knew the pattern too well.");
		kit.block("bisque", "Bisque", 1.0, 0, "Clay that has been fired once. It is still waiting for the second time.");
		kit.block("oven_brick", "Oven Brick", 2.0, 4, "Still warm. It has been warm for longer than anyone has been counting.");
		kit.ore("celadon", "Celadon", 0, 20, 220, 0, Items.EMERALD, "A green that only comes out of a kiln that was starved of air.");
		kit.ore("biscuit", "Biscuit", 1, 0, 180, 0, Items.BRICK, "Fired once and never glazed. It rings when you tap it.");
		kit.ore("cobalt_slip", "Cobalt Slip", 2, -20, 120, 4, Items.LAPIS_LAZULI, "Blue enough to paint a whole world with. Somebody did.");
		kit.ore("crazing", "Crazing", 3, -50, 60, 7, Items.AMETHYST_SHARD, "A web of fine cracks with light in them. It is still cooling.");
		kit.part("waster_sherd", "Waster Sherd", Items.BRICK, "A piece of the pot that went wrong in the firing. It is the only thing here that was not meant.");

		kit.armour("goldmend", "Goldmend", new String[] {"Jar Lid", "Mended Belly", "Foot Ring", "Glazed Boots"}, 0x5E9C88, 1.05,
				"Every piece was broken once and put back with gold. It is stronger at the seams.", DEFENSE, 40, STRENGTH, 30)
			.two("Thick Walled. +45 Defense and +20 Strength.", DEFENSE, 45, STRENGTH, 20)
			.four("Crazed Through: each blow you take puts a crack in the glaze. At the fifth the glaze bursts off you, striking everything within five blocks for 420 and is mended with gold.", HEALTH, 50)
			.on(1, Kit.onHurt("Crazed Through", 0.3, "With the whole set worn, every blow cracks the glaze. The fifth crack bursts it outward.", (player, from) -> {
				if (Gear.setForm(player, "goldmend") <= 0) {
					return;
				}
				int cracks = CRACKS.merge(player.getUUID(), 1, Integer::sum);
				Acts.sound(player, "block.amethyst_block.chime", 0.8, 0.6 + cracks * 0.15);
				if (cracks >= 5) {
					CRACKS.remove(player.getUUID());
					Gear.nearby(player.level(), player.position(), 5, Gear.enemies(player)).forEach(each -> act.strike(player, each, 420));
					Acts.ring(player.level(), player.position(), Blk.of("cc:celadon_glaze"), 10, 2.2, 0.4f, 16);
					Acts.ring(player.level(), player.position().add(0, 0.6, 0), Blk.of("gold_block"), 6, 1.4, 0.25f, 24);
					Acts.sound(player, "block.decorated_pot.shatter", 1.2, 0.7);
				}
			})).make();

		kit.gear("mended_sherd", "The Mended Sherd", ItemKind.SWORD, true, "A curved piece of the biggest pot anybody ever saw, ground to an edge. The gold seam down it is where it broke the first time.",
			List.of(Kit.onHit("Gold in the Crack", 0, "Every hit leaves a seam of gold in what it cuts, up to five. They stay for ten seconds.", (player, target) -> {
				Map<UUID, Integer> marks = GILT.computeIfAbsent(player.getUUID(), key -> new HashMap<>());
				int now = Math.min(5, marks.getOrDefault(target.getUUID(), 0) + 1);
				marks.put(target.getUUID(), now);
				Tasks.later(200, () -> marks.computeIfPresent(target.getUUID(), (key, was) -> was == now ? null : was));
			}), Kit.click("Break Along the Seams", 60, 8, "Everything within twenty blocks with gold in it breaks along the seams: 120 and 90 more for every seam.", player -> {
				Map<UUID, Integer> marks = GILT.remove(player.getUUID());
				if (marks == null) {
					return;
				}
				for (LivingEntity each : Gear.nearby(player.level(), player.position(), 20, Gear.enemies(player))) {
					Integer seams = marks.get(each.getUUID());
					if (seams != null) {
						act.strike(player, each, 120 + 90 * seams);
						Beam.fire(player.level(), player.getEyePosition(), each.getEyePosition(), new Beam.Options(0xF0C040, 0.1f, 8, true));
						Acts.ring(player.level(), each.position(), Blk.of("gold_block"), Math.max(3, seams * 2), 0.9, 0.2f, 14);
					}
				}
				Acts.sound(player, "block.decorated_pot.shatter", 1, 1.2);
			})), DAMAGE, 204, STRENGTH, 88, CRIT_DAMAGE, 45);
		kit.gear("updraught_bow", "Updraught", ItemKind.BOW, false, "The stave came out of the flue of an oven. It still draws.",
			List.of(Kit.onHit("Draw the Fire", 1, "An arrow that lands in something burning draws the fire out of it: everything within four blocks of it catches and is struck for 140.", (player, target) -> {
				if (!target.isOnFire()) {
					return;
				}
				for (LivingEntity each : Gear.nearby(player.level(), target.position(), 4, Gear.enemies(player))) {
					each.igniteForSeconds(3);
					if (each != target) {
						act.strike(player, each, 140);
						Beam.fire(player.level(), target.getEyePosition(), each.getEyePosition(), new Beam.Options(0xFF8A30, 0.12f, 6, true));
					}
				}
				Acts.sound(target, "item.firecharge.use", 1, 1.2);
			})), DAMAGE, 168, STRENGTH, 60, CRIT_CHANCE, 14, SPEED, 6);
		kit.gear("wheelhead", "Wheelhead", ItemKind.MACE, false, "The turning head of a potter's wheel on a handle. It has not stopped turning since it was taken off.",
			List.of(Kit.click("Throw a Pot", 65, 9, "For three seconds everything within seven blocks is turned round you like clay on a wheel and struck every second. Then it flies off the rim.", player -> {
				ServerLevel level = player.level();
				int[] age = {0};
				Tasks.Handle spin = Tasks.every(2, () -> {
					if (!player.isAlive() || player.level() != level) {
						return;
					}
					age[0] += 2;
					Vec3 mid = player.position();
					for (LivingEntity each : Gear.nearby(level, mid, 7, Gear.enemies(player))) {
						if (Gear.resistsControl(each)) {
							continue;
						}
						Vec3 off = each.position().subtract(mid);
						Vec3 round = new Vec3(-off.z, 0, off.x).normalize().scale(0.55).add(off.normalize().scale(age[0] >= 58 ? 1.6 : -0.08));
						each.setDeltaMovement(round.x, age[0] >= 58 ? 0.5 : 0.05, round.z);
						each.needsSync = true;
						if (age[0] % 20 == 0) {
							act.strike(player, each, 110);
						}
					}
				});
				Tasks.later(60, spin::cancel);
				Acts.ring(level, player.position(), Blk.of("cc:bisque"), 8, 3.5, 0.35f, 60);
				Acts.sound(player, "block.grindstone.use", 1, 0.6);
			})), DAMAGE, 252, STRENGTH, 104, DEFENSE, 25);
		kit.gear("fettling_knife", "Fettling Knife", ItemKind.DAGGER, false, "For trimming what is left on a pot when it comes off the wheel. Things come off the wheel here with a lot left on.",
			List.of(Kit.sneak("Stoke", 30, 6, "Everything within five blocks catches fire for four seconds.", player -> {
				Gear.nearby(player.level(), player.position(), 5, Gear.enemies(player)).forEach(each -> each.igniteForSeconds(4));
				Acts.ring(player.level(), player.position(), Blk.of("magma_block"), 8, 2.5, 0.3f, 14);
				Acts.sound(player, "item.firecharge.use", 1, 0.8);
			}), Kit.onHit("Fettle", 0, "A hit on something that is burning puts it out and takes off what the fire loosened: a second cut for 220.", (player, target) -> {
				if (target.isOnFire()) {
					target.clearFire();
					act.strike(player, target, 220);
					Acts.sound(target, "block.fire.extinguish", 0.8, 1.3);
				}
			})), DAMAGE, 118, STRENGTH, 58, CRIT_CHANCE, 22, SPEED, 12);
		kit.gear("glaze_ladle", "Glaze Ladle", ItemKind.STAFF, false, "A ladle for pouring glaze over a pot. The pots here are very big. So is the ladle.",
			List.of(Kit.click("Dip in Glaze", 70, 7, "Pours glaze over where you look. Everything in it is held fast for a second and a half. Three seconds later the glaze is fired on: 380 and weakened.", player -> {
				Vec3 at = Acts.aim(player, 22);
				ServerLevel level = player.level();
				List<LivingEntity> caught = Gear.nearby(level, at, 4, Gear.enemies(player));
				caught.stream().filter(each -> !Gear.resistsControl(each)).forEach(each -> Acts.effect(each, MobEffects.SLOWNESS, 1.5, 10));
				Telegraph.circle(level, at, 4, 60, CELADON).onFire(() -> {
					for (LivingEntity each : caught) {
						if (each.isAlive() && each.position().distanceTo(at) < 7) {
							act.strike(player, each, 380);
							Acts.effect(each, MobEffects.WEAKNESS, 5, 2);
						}
					}
					Acts.sound(level, at, "block.amethyst_block.break", 1.2, 0.7);
				});
				Acts.sound(player, "item.bucket.empty", 1, 0.7);
			})), DAMAGE, 88, INTELLIGENCE, 222);

		kit.tool(ItemKind.PICKAXE, "sherd_pick", "Sherd Pick", "Two sherds lashed to a handle. They break the glaze where it is already crazed.", null, STRENGTH, 10);
		kit.tool(ItemKind.TOOL_AXE, "stoking_axe", "Stoking Axe", "For splitting wood for a fire that has never needed any.", null, DEFENSE, 12);
		kit.tool(ItemKind.SHOVEL, "slip_spade", "Slip Spade", "The clay sticks to it. You get used to that.", null, SPEED, 6);
		kit.tool(ItemKind.HOE, "wedging_hoe", "Wedging Hoe", "Turns the clay over to get the air out. The ground here has had a lot of air got out of it.", null, HEALTH, 25);
		kit.tool(ItemKind.FISHING_ROD, "slip_pit_rod", "Slip Pit Rod", "For fishing in the slip. Some of what bites was put in to soak.", null, INTELLIGENCE, 20);

		kit.charm("firing_cone", "Firing Cone", Items.BLAZE_POWDER, "A little cone of clay that bends when the heat is right. It is bent.",
			"After ten seconds of fighting without a break it bends: +30 Strength and +25 Crit Damage until you stop.", player -> {
				boolean fighting = player.tickCount - player.getLastHurtMobTimestamp() < 60;
				int heat = fighting ? HEAT.merge(player.getUUID(), 1, Integer::sum) : 0;
				if (!fighting) {
					HEAT.remove(player.getUUID());
				}
				if (heat >= 10) {
					act.buff(player, "firing_cone", 1.5, STRENGTH, 30, CRIT_DAMAGE, 25);
				}
			}, STRENGTH, 15, DEFENSE, 15);
		kit.charm("sagger", "Sagger", Items.FLOWER_POT, "A clay box for keeping a pot out of the flames. It fits round you.",
			"You do not burn. Standing in fire or on hot ground mends 2% of your health a second.", player -> {
				Acts.effect(player, MobEffects.FIRE_RESISTANCE, 2, 1);
				BlockState under = player.level().getBlockState(player.blockPosition().below());
				if (player.isOnFire() || player.isInLava() || under.getBlock() == Blk.of("magma_block").getBlock()) {
					Acts.heal(player, 0.02);
				}
			}, DEFENSE, 30, HEALTH, 30);
		kit.food("ember_potato", "Ember Potato", Items.BAKED_POTATO, "Pushed into the side of an oven in the morning and pulled out at night. Nobody has ever had to light one.", "Eat",
			"+40 Defense and +20 Strength for 30 seconds.", 25, player -> act.buff(player, "ember_potato", 30, DEFENSE, 40, STRENGTH, 20), "minecraft:potato", 3);
		kit.food("crackle_tea", "Crackle Tea", Items.HONEY_BOTTLE, "Poured into a bowl that crazes as you drink. The cracks sing a little.", "Drink",
			"Heals 15% of your health and gives back 35% of your mana.", 25, player -> {
				Acts.heal(player, 0.15);
				Mana.restore(player, Mana.max(player) * 0.35);
			}, "minecraft:sweet_berries", 4, "minecraft:glass_bottle", 1);
		kit.odd("cracked_lid", "Cracked Lid", Items.BOWL, "The lid of a pot that is no longer anywhere. It will go over anything.",
			Kit.click("Pot Yourself", 0, 45, "Puts a pot of bisque over you for six seconds. When it is lifted it shatters and strikes everything within four blocks.", player -> {
				ServerLevel level = player.level();
				BlockState shell = Blk.of("cc:bisque");
				BlockPos feet = player.blockPosition();
				List<BlockPos> laid = new ArrayList<>();
				for (int dx = -2; dx <= 2; dx++) {
					for (int dy = -1; dy <= 3; dy++) {
						for (int dz = -2; dz <= 2; dz++) {
							double r = Math.sqrt(dx * dx + (dy - 1) * (dy - 1) * 0.8 + dz * dz);
							BlockPos at = feet.offset(dx, dy, dz);
							if (r > 1.6 && r < 2.6 && level.getBlockState(at).isAir() && Protection.allow(player, Protection.Action.PLACE, at)) {
								level.setBlockAndUpdate(at, shell);
								laid.add(at);
							}
						}
					}
				}
				Tasks.later(120, () -> {
					laid.forEach(at -> {
						if (level.getBlockState(at).getBlock() == shell.getBlock()) {
							level.setBlockAndUpdate(at, Blk.of("air"));
						}
					});
					if (player.isAlive() && player.level() == level) {
						Gear.nearby(level, player.position(), 4, Gear.enemies(player)).forEach(each -> act.strike(player, each, 300));
						Acts.ring(level, player.position(), shell, 10, 2.5, 0.4f, 14);
					}
					Acts.sound(level, Vec3.atCenterOf(feet), "block.decorated_pot.shatter", 1.2, 0.8);
				});
				Acts.sound(player, "block.decorated_pot.place", 1, 0.6);
			}));

		creatures(kit);
		sunk("kilnworld_clay_camp", "The Clay Party's Camp", 4, 3, "kilnworld_greenware", "kilnworld_greenware", "kilnworld_stoker");
		site("kilnworld_drying_shed", "The Drying Shed", 3, "kilnworld_greenware", "kilnworld_stoker");
		site("kilnworld_glaze_mill", "The Glaze Mill", 3, "kilnworld_stoker", "kilnworld_stoker", "kilnworld_greenware");
		kit.loot("kilnworld_clay_camp", Loot.drop("minecraft:clay_ball", 6, 16, 0.8), Loot.drop("ember_potato", 1, 3, 0.6), Loot.drop("division_scrap", 1, 3, 0.4), Loot.rare("cracked_lid", 0.01));
		kit.loot("kilnworld_drying_shed", Loot.drop("minecraft:brick", 4, 12, 0.7), Loot.drop("crackle_tea", 1, 2, 0.5), Loot.rare("firing_cone", 0.02));
		kit.loot("kilnworld_glaze_mill", Loot.drop("minecraft:lapis_lazuli", 3, 9, 0.6), Loot.drop("minecraft:gold_nugget", 6, 18, 0.6), Loot.rare("sagger", 0.02));
		kit.loot("kilnworld_bottle_kiln", Loot.drop("minecraft:gold_ingot", 4, 12, 0.6), Loot.drop("ember_potato", 2, 4, 0.8), Loot.drop("crackle_tea", 1, 3, 0.6));
	}

	private void creatures(Kit kit) {
		greenware = kit.creature(MobType.define("kilnworld_greenware", EntityTypes.ZOMBIE).name("Greenware").hp(26).speed(1.0).every(40, mob -> {
			// Unfired clay. Look away and it slumps to slip and stands up again behind you.
			if (!(mob.getTarget() instanceof ServerPlayer player) || player.distanceToSqr(mob) > 256 || player.distanceToSqr(mob) < 9) {
				return;
			}
			Vec3 look = com.civilcraft.slayer.Kit.flat(player.getLookAngle()), toward = com.civilcraft.slayer.Kit.flat(mob.position().subtract(player.position()));
			if (look.lengthSqr() > 0.01 && toward.lengthSqr() > 0.01 && look.normalize().dot(toward.normalize()) < 0.2) {
				Vec3 behind = player.position().subtract(look.normalize().scale(2.5));
				Acts.ring((ServerLevel) mob.level(), mob.position(), Blk.of("mud"), 6, 0.8, 0.3f, 12);
				mob.teleportTo(behind.x, player.getY(), behind.z);
				Acts.sound(mob, "block.mud.place", 1, 0.6);
			}
		}), Look.suit("kilnworld_greenware").withHead());
		stoker = kit.creature(MobType.define("kilnworld_stoker", EntityTypes.SKELETON).name("Stoker").hp(24).equip(EquipmentSlot.MAINHAND, "minecraft:bow").every(60, mob -> {
			// It blows on the coals. Whoever it is after, if they are burning, burns worse.
			if (mob.getTarget() instanceof ServerPlayer player && player.distanceToSqr(mob) < 196) {
				player.igniteForSeconds(2);
				if (player.isOnFire()) {
					Damage.deal(player, mob, Hit.mob(Vitals.maxHp(player) * 0.04));
				}
				Acts.sound(mob, "entity.blaze.shoot", 0.6, 0.6);
			}
		}), Look.suit("kilnworld_stoker").withHead());
		MobType fireman = kit.creature(MobType.define("kilnworld_fireman", EntityTypes.WITHER_SKELETON).name("The Fireman").hp(42).scale(1.15).equip(EquipmentSlot.MAINHAND, "minecraft:iron_shovel").every(20, mob -> {
			// He opens the spyhole and looks at you. Whatever he can see through it for four seconds is fired.
			if (!(mob.getTarget() instanceof ServerPlayer player) || player.distanceToSqr(mob) > 400 || !mob.hasLineOfSight(player)) {
				SPYHOLE.remove(mob.getUUID());
				return;
			}
			int seen = SPYHOLE.merge(mob.getUUID(), 1, Integer::sum);
			if (seen == 3) {
				Acts.sound(player, "block.iron_trapdoor.open", 1.2, 0.6);
			}
			if (seen >= 4) {
				SPYHOLE.remove(mob.getUUID());
				Beam.fire((ServerLevel) mob.level(), mob.getEyePosition(), player.getEyePosition(), new Beam.Options(0xFF8A30, 0.2f, 10, true));
				Damage.deal(player, mob, Hit.mob(Vitals.maxHp(player) * 0.15));
				player.igniteForSeconds(4);
				Acts.sound(player, "block.furnace.fire_crackle", 1.5, 0.6);
			}
		}), Look.suit("kilnworld_fireman").withHead());
		local(greenware, 6);
		local(stoker, 4);
		hunter(fireman);
		body = kit.creature(CopyBoss.body("kilnworld_mistake", "The Potter's Mistake", EntityTypes.WITHER_SKELETON, 1.8), null);
	}

	@Override
	public CopyBoss boss(ServerLevel level, Vec3 centre, int participants) {
		return new Mistake(this, level, centre, participants);
	}

	/** The glaze pings as it cools. Somewhere a long way off a pot gives way. */
	@Override
	public void breathe(ServerPlayer player, ServerLevel level) {
		if (level.getRandom().nextInt(6) == 0) {
			Vec3 off = player.position().add(level.getRandom().nextGaussian() * 12, 0, level.getRandom().nextGaussian() * 12);
			Acts.sound(level, off, "block.amethyst_block.chime", 0.4, 1.4 + level.getRandom().nextDouble() * 0.5);
		} else if (level.getRandom().nextInt(40) == 0) {
			Vec3 off = player.position().add(level.getRandom().nextGaussian() * 40, 0, level.getRandom().nextGaussian() * 40);
			Acts.sound(level, off, "block.decorated_pot.shatter", 1.5, 0.4);
		}
	}

	/**
	 * The Potter's Mistake: the one pot in the world that came out of the kiln wrong. It slumped in the firing, its glaze ran and
	 * its neck went over, and it woke up. It pours glaze down the floor in runs that go further each beat, throws sherds of
	 * itself, calls the saggers down and shuts the kiln on whoever is not in one, crazes the floor into a net of cracks and in
	 * the end falls over on you.
	 */
	private static final class Mistake extends CopyBoss {
		private static final int HOT = 0xFF8A30;

		Mistake(Copy copy, ServerLevel level, Vec3 centre, int participants) {
			super(copy, body, level, centre, participants, rare("firing_cone", 0.08), rare("cracked_lid", 0.04));
			basicAttack(pct(11), 1.7);
			move(glazeRun(), 1.5, 10);
			move(circles("Sherds", 0x9AD0BC, 1.6, 18, Blk.of("cc:celadon_glaze"), target -> {
				List<Vec3> spots = new ArrayList<>();
				for (Vec3 each : everyone()) {
					spots.add(each);
					spots.addAll(round(each, 3, 4.5, boss().getRandom().nextDouble() * 6));
				}
				return spots;
			}), 1.3, 9);
			move(Moves.nova("Off the Wheel", 6, 15, pct(26)), 1.6, 12);
			move(shutTheKiln(), 2.0, 18);
			move(craze().fromPhase(2), 1.6, 13);
			move(Moves.charge("Slump", 22, 5, pct(30), 1.2, 1.0).fromPhase(2), 1.8, 14);
			phase(0.6, () -> {
				say("&7The clay that was kept gets up off the shelves.");
				call(greenware, 3, 9);
			});
			phase(0.3, () -> {
				say("&cIt is being fired again. It glows through the cracks.");
				call(stoker, 2, 10);
			});
		}

		/** Glaze runs down the floor from its foot in six runs, each going on a stretch further every half second. */
		private Move glazeRun() {
			return Move.of("Glaze Run", (fight, target, windup) -> {
				Vec3 at = boss().position();
				double turn = boss().getRandom().nextDouble() * Math.PI;
				for (int i = 0; i < 6; i++) {
					double a = turn + i * Math.PI / 3;
					Vec3 way = new Vec3(Math.cos(a), 0, Math.sin(a));
					for (int stretch = 0; stretch < 3; stretch++) {
						Vec3 from = at.add(way.scale(2 + stretch * 7)), to = at.add(way.scale(9 + stretch * 7));
						int delay = stretch * 10;
						fight.after(delay, () -> {
							Telegraph mark = Telegraph.line(level(), from, to, 2.6, Math.max(14, windup), 0x9AD0BC);
							fight.mark(mark, () -> fight.hit(mark, pct(16), 0.2, from));
						});
					}
				}
				Acts.sound(level(), at, "item.bucket.empty", 2, 0.5);
			});
		}

		/** Three saggers come down round the room. When the kiln is shut whoever is not under one is fired. */
		private Move shutTheKiln() {
			return Move.of("Shut the Kiln", (fight, target, windup) -> {
				List<Vec3> safe = round(centre(), 3, 13, boss().getRandom().nextDouble() * 6);
				for (Vec3 each : safe) {
					Telegraph.circle(level(), each, 3.2, windup + 10, 0x7AB8E8);
					Acts.ring(level(), each, Blk.of("cc:bisque"), 8, 3.2, 0.35f, windup + 10);
				}
				Telegraph.ring(level(), centre(), 0, 26, windup, HOT);
				fight.after(windup, () -> {
					for (ServerPlayer player : present()) {
						boolean under = safe.stream().anyMatch(each -> each.distanceTo(player.position()) < 3.4);
						if (!under) {
							Damage.deal(player, boss(), Hit.mob(damage(pct(45))).knockback(0));
							player.igniteForSeconds(4);
						}
					}
					Acts.sound(level(), centre(), "block.fire.ambient", 3, 0.5);
					Acts.sound(level(), centre(), "block.iron_door.close", 2, 0.5);
				});
			});
		}

		/** The floor crazes. Cracks run between points scattered round the room and each point joins its two nearest. */
		private Move craze() {
			return lanes("Crazing", 0xE8F4F0, 1.6, 22, target -> {
				List<Vec3> points = new ArrayList<>();
				for (int i = 0; i < 7; i++) {
					double a = boss().getRandom().nextDouble() * Math.PI * 2, r = 4 + boss().getRandom().nextDouble() * 18;
					points.add(centre().add(Math.cos(a) * r, 0, Math.sin(a) * r));
				}
				points.add(target.position());
				List<Vec3> ends = new ArrayList<>();
				for (Vec3 p : points) {
					points.stream().filter(q -> q != p).sorted(java.util.Comparator.comparingDouble(q -> q.distanceToSqr(p))).limit(2).forEach(q -> {
						ends.add(p);
						ends.add(q);
					});
				}
				return ends;
			});
		}

		@Override
		protected void dress() {
			hideBody(boss());
			BlockState celadon = Blk.of("cc:celadon_glaze"), bisque = Blk.of("cc:bisque"), cobalt = Blk.of("cc:cobalt_glaze"), gold = Blk.of("gold_block"), crack = Blk.of("cyan_terracotta"),
				hot = Blk.of("magma_block"), glow = Blk.of("shroomlight");
			Body pot = Body.on(boss())
				.block(bisque, 0, 0.2, 0, 1.6f, 0.4f, 1.6f)
				.block(celadon, 0.2, 1.5, 0, 3.0f, 2.2f, 2.8f).block(celadon, 1.4, 1.1, 0.2, 1.2f, 1.4f, 2.2f)
				.block(cobalt, 0.2, 1.9, 0, 3.1f, 0.3f, 2.9f).block(cobalt, 1.45, 1.9, 0.2, 1.25f, 0.3f, 2.25f)
				.block(gold, -0.6, 1.6, 1.42, 0.14f, 2.0f, 0.1f).block(gold, 0.3, 2.4, 1.42, 1.3f, 0.14f, 0.1f).block(crack, 0.9, 1.0, 1.42, 0.1f, 1.2f, 0.1f)
				.block(hot, -0.5, 2.0, 1.45, 0.35f, 0.25f, 0.05f).block(hot, 0.6, 2.05, 1.45, 0.35f, 0.25f, 0.05f)
				.block(celadon, 0.1, 2.9, 0, 2.0f, 0.6f, 2.0f).block(celadon, 0.4, 3.6, -0.1, 1.0f, 1.2f, 1.0f).block(celadon, 0.75, 4.25, -0.2, 1.5f, 0.3f, 1.5f)
				.block(glow, 0.75, 4.32, -0.2, 0.9f, 0.2f, 0.9f)
				.block(celadon, -1.55, 2.2, 0, 0.25f, 1.3f, 0.3f).block(celadon, 1.95, 2.5, 0, 0.25f, 0.9f, 0.3f)
				.block(celadon, -0.9, 0.5, 1.2, 0.25f, 0.8f, 0.25f).block(celadon, 1.6, 0.4, -0.8, 0.25f, 0.9f, 0.25f)
				.block(bisque, -2.2, 0.15, 0.8, 1.4f, 0.25f, 1.4f, 20f);
			pot.start();
			onCleanup(pot::stop);
		}
	}
}
