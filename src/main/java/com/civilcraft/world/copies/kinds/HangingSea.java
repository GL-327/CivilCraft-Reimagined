package com.civilcraft.world.copies.kinds;

import static com.civilcraft.stats.Stat.*;

import com.civilcraft.core.Tasks;
import com.civilcraft.items.ItemKind;
import com.civilcraft.items.ability.slayer.Gear;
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
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.protocol.game.ClientboundSetEntityMotionPacket;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/**
 * Copy 27, Hanging Sea. The ocean is the sky: a skin of glass at about two hundred blocks holds a few blocks of water over the whole
 * copy, and the sea bed under it is dry. Light comes down through the water, rain climbs, and the boats that went up are still up
 * there, stuck keel first against the underside with their masts hanging. The Angler Above pays out line and lures from it. Rain
 * shafts lift whoever stands in them as far as the glass.
 */
public final class HangingSea extends Copy {
	private static final String[] PARTS = {"silt_shelf", "lure_garden", "wrack_spurs", "trawl_flats"};
	private static final int LURE = 0xFFC060;
	private static final int DEEP = 0x1E4A8C;
	private static final int NET = 0x7FB8D8;
	private static final Map<Long, Sea> LANDS = new ConcurrentHashMap<>();
	private static final Map<LivingEntity, Long> HOOKED = new HashMap<>();
	private static final Map<LivingEntity, Long> BAIT = new HashMap<>();
	private static MobType drifter;
	private static MobType glimmer;
	private static MobType body;

	public HangingSea() {
		super("27", "Hanging Sea", -24, 0x3E7FC0);
	}

	@Override
	public String arrival() {
		return "Reading: wrong way up. The rain is going up and somebody is paying out line.";
	}

	@Override
	public List<String> biomes() {
		return List.of(PARTS);
	}

	@Override
	public List<String> rock() {
		return List.of("cc:wrack_stone", "cc:tide_silt", "cc:hull_timber");
	}

	@Override
	public String bossPlace() {
		return "hangingsea_angler_mouth";
	}

	@Override
	public Land land(long seed, Ground original) {
		return new Sea(seed);
	}

	private static boolean open(ServerLevel level, ServerPlayer player) {
		BlockPos at = player.blockPosition();
		for (int dy = 2; dy <= 14; dy++) {
			if (!level.getBlockState(at.above(dy)).getCollisionShape(level, at.above(dy)).isEmpty()) {
				return false;
			}
		}
		return true;
	}

	/**
	 * Rain climbs, the light moves, rain shafts lift and now and then the Angler tries a line on somebody standing in the open. The
	 * line is shown for two seconds. Whoever has walked off it is not caught.
	 */
	@Override
	public void breathe(ServerPlayer player, ServerLevel level) {
		Sea sea = LANDS.computeIfAbsent(level.getSeed(), Sea::new);
		Vec3 p = player.position();
		var random = level.getRandom();
		for (int i = 0; i < 9; i++) {
			level.sendParticles(ParticleTypes.END_ROD, p.x + random.nextGaussian() * 9, p.y - 2 + random.nextDouble() * 12, p.z + random.nextGaussian() * 9, 0, 0, 1, 0, 0.35);
		}
		for (int i = 0; i < 3; i++) {
			level.sendParticles(ParticleTypes.GLOW, p.x + random.nextGaussian() * 12, p.y + 4 + random.nextDouble() * 10, p.z + random.nextGaussian() * 12, 0, random.nextGaussian() * 0.4, 0.1, random.nextGaussian() * 0.4, 0.1);
		}
		int[][] looks = {{0, 0}, {40, 0}, {-40, 0}, {0, 40}, {0, -40}};
		for (int[] look : looks) {
			double[] centre = sea.plumeCentre((int) p.x + look[0], (int) p.z + look[1]);
			if (centre == null || Math.hypot(centre[0] - p.x, centre[1] - p.z) > 48) {
				continue;
			}
			for (int i = 0; i < 8; i++) {
				level.sendParticles(ParticleTypes.CLOUD, centre[0] + random.nextGaussian() * 1.6, sea.surface((int) centre[0], (int) centre[1]) + 1 + random.nextDouble() * 6, centre[1] + random.nextGaussian() * 1.6, 0, 0, 1, 0, 0.7);
			}
			if (Math.hypot(centre[0] - p.x, centre[1] - p.z) < Sea.PLUME && !player.isShiftKeyDown()) {
				Acts.effect(player, MobEffects.LEVITATION, 2.2, 4);
				Acts.effect(player, MobEffects.SLOW_FALLING, 12, 1);
			}
		}
		if (Acts.every(player, "hangingsea_line", 40) && open(level, player)) {
			Vec3 at = p;
			int top = sea.ceilAt((int) at.x, (int) at.z);
			Telegraph.circle(level, at, 1.8, 40, LURE);
			Sfx.line(level, new Vec3(at.x, top - 1, at.z), at.add(0, 2.5, 0), ParticleTypes.END_ROD, 1.6);
			Acts.sound(level, at.add(0, 5, 0), "entity.fishing_bobber.splash", 1.2, 0.6);
			Tasks.later(40, () -> {
				if (player.isAlive() && player.level() == level && player.position().distanceTo(at) < 2.2) {
					Damage.deal(player, null, Hit.mob(Vitals.maxHp(player) * 0.06).knockback(0));
					Acts.effect(player, MobEffects.LEVITATION, 1.4, 5);
					Acts.effect(player, MobEffects.SLOW_FALLING, 10, 1);
					Acts.sound(level, at, "entity.fishing_bobber.retrieve", 1.4, 0.5);
				}
			});
		}
	}

	private static void tug(LivingEntity who, Vec3 to, double strength, double lift) {
		Vec3 way = to.subtract(who.position()).multiply(1, 0, 1);
		if (way.lengthSqr() < 0.04) {
			return;
		}
		Vec3 v = way.normalize().scale(strength);
		who.setDeltaMovement(v.x, lift, v.z);
		if (who instanceof ServerPlayer player) {
			player.connection.send(new ClientboundSetEntityMotionPacket(player));
		} else {
			who.needsSync = true;
		}
	}

	/**
	 * Four kinds of ground in cells about 230 blocks across. The shelf is a dry sea bed rippled in lines. The garden has hummocks with
	 * a rain shaft in a basin. Spurs are ridges of wrack stone to 150. Flats are scored by long drag marks and pocked with the craters
	 * where sinkers landed. Over all of it hangs the sea: a glass skin at about 205, belled down in places to 130, with 4 to 10
	 * blocks of water on top. The glass keeps the water up, nothing is placed that can run.
	 */
	private static final class Sea extends Land {
		static final double PLUME = 4.5;
		private static final int BASE = 80;
		private static final int MEMBRANE = 205;
		private final double wx, wz;
		private final BlockState silt = b("cc:tide_silt"), wrack = b("cc:wrack_stone"), coral = b("cc:glim_coral"), hull = b("cc:hull_timber"), bed = b("bedrock"), water = b("water"),
			skin = b("light_blue_stained_glass"), air = b("air"), prism = b("dark_prismarine"), bricks = b("prismarine_bricks"), lantern = b("sea_lantern"), chain = b("iron_chain[axis=y]"),
			ochre = b("ochre_froglight"), green = b("verdant_froglight"), steel = b("polished_deepslate"), bars = b("iron_bars"), bone = b("bone_block"), mast = b("stripped_spruce_log[axis=y]"),
			beamX = b("stripped_dark_oak_log[axis=x]"), sail = b("white_wool"), sail2 = b("light_gray_wool"), red = b("red_concrete"), white = b("white_concrete"), lamp = b("lantern");

		Sea(long seed) {
			super(seed);
			double a = Noise.unit(Noise.hash(seed, 27, 1)) * Math.PI * 2;
			wx = Math.cos(a);
			wz = Math.sin(a);
		}

		@Override
		public int seaLevel() {
			return 40;
		}

		/** The middle of the rain shaft whose cell this spot is in, or null. Shafts only stand in the garden and well inside it. */
		double[] plumeCentre(int x, int z) {
			Noise.Cell cell = Noise.cell(seed ^ 6, x, z, 110);
			if (cell.roll(1) >= 0.7) {
				return null;
			}
			Noise.Cell kind = Noise.cell(seed ^ 1, cell.x(), cell.z(), 230);
			if ((int) (kind.roll(1) * 4) != 1 || kind.edge() < 40) {
				return null;
			}
			return new double[] {cell.x(), cell.z()};
		}

		private final class Here {
			int kind;
			double blend;
			double h;
			double plumeD = -1;
			double furrow = -1;
			int ceil;
			int thick;

			Here(int x, int z) {
				Noise.Cell cell = Noise.cell(seed ^ 1, x, z, 230);
				kind = (int) (cell.roll(1) * 4);
				blend = Noise.step(2, 46, cell.edge());
				double base = BASE + 7 * Noise.layers(seed ^ 2, x, z, 300, 3);
				double own;
				switch (kind) {
					case 0 -> own = base - 2 + 4 * Noise.layers(seed ^ 3, x, z, 110, 3) + 1.3 * Math.sin((x * wx + z * wz) / 5.0 + 5 * Noise.at(seed ^ 4, x, z, 70));
					case 1 -> {
						own = base + 2 + 9 * Math.pow(0.5 + 0.5 * Noise.layers(seed ^ 5, x, z, 60, 3), 1.4);
						double[] pc = plumeCentre(x, z);
						if (pc != null) {
							double d = Math.hypot(x - pc[0], z - pc[1]);
							plumeD = d;
							own = Noise.mix(own, base - 3, 1 - Noise.step(5, 11, d));
						}
					}
					case 2 -> own = base + 8 + 55 * Math.pow(Noise.ridge(seed ^ 11, x, z, 120), 1.6) + 8 * Noise.layers(seed ^ 12, x, z, 34, 2);
					default -> {
						own = base - 7 + 3 * Noise.layers(seed ^ 13, x, z, 90, 2);
						double v = -x * wz + z * wx;
						double q = ((v + 6 * Noise.at(seed ^ 14, x, z, 80)) % 13 + 13) % 13;
						double f = Math.abs(q - 6.5);
						if (f < 2.4) {
							own -= 3.2 * (1 - f / 2.4);
							furrow = f;
						}
						Noise.Cell pit = Noise.cell(seed ^ 15, x, z, 160);
						if (pit.roll(1) < 0.35 && blend > 0.6) {
							double r = 8 + pit.roll(2) * 6, t = pit.distance() / r;
							if (t < 1) {
								own -= 16 * (1 - t * t);
							} else if (t < 1.3) {
								own += 3 * (1.3 - t) / 0.3;
							}
						}
					}
				}
				h = Noise.mix(base, own, blend);
				double ceilBase = MEMBRANE + 8 * Noise.layers(seed ^ 41, x, z, 200, 2);
				Noise.Cell bell = Noise.cell(seed ^ 42, x, z, 210);
				if (bell.roll(1) < 0.5) {
					double r = 80 + bell.roll(2) * 30, t = bell.distance() / r;
					if (t < 1) {
						double s = 1 - t * t;
						ceilBase -= (50 + bell.roll(3) * 30) * s * s;
					}
				}
				ceil = (int) Math.round(Math.max(ceilBase, h + 30));
				thick = 4 + (int) (6 * (0.5 + 0.5 * Noise.at(seed ^ 43, x, z, 80)));
			}

			int top() {
				return (int) Math.round(h);
			}
		}

		@Override
		public int surface(int x, int z) {
			return new Here(x, z).top();
		}

		/** The height of the glass over a column: the first block of the hanging sea. */
		int ceilAt(int x, int z) {
			return new Here(x, z).ceil;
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
			c.fill(c.minY + 1, top, wrack);
			for (int y = c.minY + 2; y < top - 3; y++) {
				if (Math.floorMod(y * 3 + (int) (c.x * 0.2 + c.z * 0.13), 17) < 3) {
					c.set(y, silt);
				}
			}
			for (int y = -52; y < top - 8; y += 4) {
				double a = Noise.at(seed ^ 31, c.x, y, c.z, 38), b = Noise.at(seed ^ 32, c.x, y, c.z, 38);
				boolean open = Math.abs(a) < 0.06 && Math.abs(b) < 0.06 || y < 12 && Noise.at(seed ^ 34, c.x, y, c.z, 60) > 0.52;
				if (open) {
					c.fill(y, y + 3, air);
				}
			}
			switch (h.kind) {
				case 0 -> {
					c.fill(top - 3, top, silt);
					if (Noise.at(seed ^ 51, c.x, c.z, 12) > 0.6) {
						c.set(top, hull);
					}
				}
				case 1 -> {
					c.fill(top - 2, top, silt);
					if (h.plumeD >= 0 && h.plumeD < 5.6) {
						c.set(top, h.plumeD < 4.4 ? (((int) h.plumeD) % 2 == 0 ? wrack : silt) : coral);
					} else if (Noise.at(seed ^ 52, c.x, c.z, 9) > 0.4) {
						c.set(top, coral);
					}
				}
				case 2 -> {
					for (int y = top - 45; y < top; y++) {
						if (Math.floorMod((y >> 2) + Math.floorDiv(c.x, 50), 3) == 0) {
							c.set(y, silt);
						}
					}
					c.set(top, Noise.at(seed ^ 53, c.x, c.z, 10) > 0.2 ? wrack : silt);
				}
				default -> {
					c.fill(top - 2, top, silt);
					if (h.furrow >= 0 && h.furrow < 1.0) {
						c.set(top, wrack);
					}
				}
			}
			c.set(h.ceil, skin);
			c.fill(h.ceil + 1, h.ceil + h.thick, water);
		}

		private void spots(Dresser d, double times, int biome, Dresser.Spot spot) {
			int count = (int) times + (d.random.nextDouble() < times - (int) times ? 1 : 0);
			for (int i = 0; i < count; i++) {
				int x = d.x0 + d.random.nextInt(16), z = d.z0 + d.random.nextInt(16);
				if (biome < 0 || biome(x, z) == biome) {
					spot.at(x, surface(x, z) + 1, z);
				}
			}
		}

		/**
		 * A ship's hull in ribs and patches of plank. {@code dir} 1 hangs it keel up from y0, with the sides running down. {@code dir} -1
		 * sits it keel down at y0 with the sides running up, and a lean along its length.
		 */
		private void ship(Dresser d, int cx, int y0, int cz, double hx, double hz, int len, double beam, int depth, int dir, double tilt, int mastLen) {
			double px = -hz, pz = hx;
			int half = len / 2;
			BlockState deck = b("dark_oak_planks");
			for (int s = -half; s <= half; s++) {
				double t = Math.abs(s) / (double) half;
				double prof = Math.sqrt(Math.max(0, 1 - Math.pow(t, 2.2)));
				double w = beam / 2 * prof, dep = depth * Math.pow(prof, 0.5);
				boolean rib = Math.floorMod(s, 3) == 0;
				int wi = (int) Math.ceil(w);
				for (int o = -wi; o <= wi; o++) {
					if (Math.abs(o) > w + 0.4) {
						continue;
					}
					double f = w < 0.5 ? 0 : Math.min(1, Math.abs(o) / w);
					int dy = (int) Math.round(dep * Math.pow(f, 1.5));
					int x = (int) Math.round(cx + hx * s + px * o), z = (int) Math.round(cz + hz * s + pz * o), y = (int) Math.round(y0 - dir * dy + tilt * s);
					if (o == 0 || rib || Math.abs(o) >= wi || d.random.nextInt(100) < 38) {
						d.set(x, y, z, hull);
						if (rib || o == 0) {
							d.set(x, y - dir, z, hull);
						}
					}
				}
				if (Math.floorMod(s, 6) == 0 && w > 1) {
					int yd = (int) Math.round(y0 - dir * dep + tilt * s);
					for (int o = -wi; o <= wi; o++) {
						if (Math.abs(o) <= w && d.random.nextInt(100) < 70) {
							d.set((int) Math.round(cx + hx * s + px * o), yd, (int) Math.round(cz + hz * s + pz * o), deck);
						}
					}
				}
			}
			for (int m = 0; m < 2; m++) {
				int s = m == 0 ? -len / 5 : len / 4;
				int mx = (int) Math.round(cx + hx * s), mz = (int) Math.round(cz + hz * s);
				int deckY = (int) Math.round(y0 - dir * depth * 0.9 + tilt * s);
				int ml = m == 0 ? mastLen : mastLen * 2 / 3;
				if (dir > 0) {
					for (int k = 0; k <= ml; k++) {
						d.set(mx, deckY - k, mz, mast);
					}
					int yard = deckY - 3;
					d.beam(mx - px * 4, yard, mz - pz * 4, mx + px * 4, yard, mz + pz * 4, 0.5, 0.5, beamX);
					for (int o = -3; o <= 3; o++) {
						for (int k = 1; k <= ml - 5; k++) {
							if (Math.abs(o) <= 4 - k / 3 && d.random.nextInt(100) < 72 - k * 2) {
								d.set((int) Math.round(mx + px * o), yard - k, (int) Math.round(mz + pz * o), (o + k) % 3 == 0 ? sail2 : sail);
							}
						}
					}
					d.set(mx, deckY - ml - 1, mz, lamp);
				} else {
					int lean = d.random.nextBoolean() ? 1 : -1;
					d.beam(mx, deckY, mz, mx + hx * lean * 5 + px * 2, deckY + Math.max(6, ml * 0.6), mz + hz * lean * 5 + pz * 2, 0.7, 0.5, mast);
				}
			}
		}

		/** A hook as tall as a house: a shaft, a curl over and a barb. Two chains run off the eye to the ground. */
		private void hook(Dresser d, int x, int y, int z, double hx, double hz) {
			int height = d.range(12, 24);
			double r = d.range(4.0, 6.0);
			d.beam(x, y - 2, z, x, y + height, z, 1.5, 1.1, steel);
			double px = x, py = y + height, pz = z;
			for (int k = 1; k <= 10; k++) {
				double a = Math.PI * 1.25 * k / 10;
				double nx = x + hx * r * (1 - Math.cos(a)), nz = z + hz * r * (1 - Math.cos(a)), ny = y + height + r * Math.sin(a);
				d.beam(px, py, pz, nx, ny, nz, 1.1 - k * 0.04, 1.0 - k * 0.04, steel);
				px = nx;
				py = ny;
				pz = nz;
			}
			d.beam(px, py, pz, px - hx * 1.3, py + 2.0, pz - hz * 1.3, 0.6, 0.3, steel);
			d.set(x, y + height + 1, z, bars);
			for (int k = 1; k <= 8; k++) {
				d.set((int) Math.round(x + hx * k * 0.9), y + height - k, (int) Math.round(z + hz * k * 0.9), chain);
			}
		}

		/** A stalk that rises, bends over and hangs a lure in front of whatever walks under it. */
		private void stalk(Dresser d, int x, int y, int z) {
			int height = d.range(14, 50);
			double a = d.range(0.0, Math.PI * 2), arm = d.range(4.0, 9.0), lean = d.range(-3.0, 3.0);
			double px = x, py = y - 1, pz = z;
			double tx = x + lean, tz = z + lean * 0.5;
			for (int i = 1; i <= 8; i++) {
				double t = i / 8.0;
				double nx = x + lean * t * t, nz = z + lean * 0.5 * t * t, ny = y - 1 + height * t;
				d.beam(px, py, pz, nx, ny, nz, 0.9 - 0.2 * t, 0.9 - 0.2 * t, prism);
				px = nx;
				py = ny;
				pz = nz;
			}
			double topY = y - 1 + height;
			for (int i = 1; i <= 7; i++) {
				double u = i / 7.0;
				double nx = tx + Math.cos(a) * arm * u, nz = tz + Math.sin(a) * arm * u, ny = topY + arm * 0.9 * Math.sin(Math.PI * u) * 0.8 + 0.5;
				d.beam(px, py, pz, nx, ny, nz, 0.55, 0.55, prism);
				px = nx;
				py = ny;
				pz = nz;
			}
			int lx = (int) Math.round(px), lz = (int) Math.round(pz), ly = (int) Math.round(py);
			d.post(lx, ly - 3, lz, 3, chain);
			BlockState glow = d.random.nextInt(4) == 0 ? green : ochre;
			d.blob(lx, ly - 4.5, lz, 1.5, 1.5, 1.5, 0.0, false, glow);
			d.blob(x, y, z, 2.2, 1.4, 2.2, 0.4, true, coral);
		}

		/** A line from the glass, paid out to a lure. */
		private void line(Dresser d, int x, int z, int bottom) {
			int ceil = ceilAt(x, z);
			for (int yy = ceil - 1; yy > bottom; yy--) {
				d.set(x, yy, z, chain);
			}
			d.blob(x, bottom - 0.5, z, 1.4, 1.4, 1.4, 0.0, false, d.random.nextInt(5) == 0 ? green : ochre);
			d.set(x, bottom - 2, z, bars);
			d.set(x, bottom - 3, z, bars);
			d.set(x + 1, bottom - 4, z, bars);
		}

		@Override
		public void dress(Dresser d) {
			// What hangs from the sea: ships stuck keel first against the glass, and lines with lures.
			spots(d, 0.3, -1, (x, y, z) -> {
				int ceil = ceilAt(x, z), ground = surface(x, z);
				int ml = Math.max(6, Math.min(18, ceil - ground - 36));
				if (ceil - ground > 38) {
					double a = d.range(0.0, Math.PI * 2);
					ship(d, x, ceil - 1, z, Math.cos(a), Math.sin(a), d.range(18, 26), d.range(7.0, 9.0), d.range(6, 8), 1, 0, ml);
				}
			});
			spots(d, 1.4, -1, (x, y, z) -> {
				int ceil = ceilAt(x, z), ground = surface(x, z);
				int len = d.random.nextInt(5) == 0 ? ceil - ground - 3 : d.range(8, 70);
				line(d, x, z, Math.max(ground + 4, ceil - len));
			});
			// Shelf: hulls that came down instead, ribs of something large, and anchors sunk to the eye.
			spots(d, 0.16, 0, (x, y, z) -> {
				double a = d.range(0.0, Math.PI * 2);
				ship(d, x, y - 3, z, Math.cos(a), Math.sin(a), d.range(16, 24), d.range(6.0, 8.0), d.range(5, 7), -1, d.range(-0.4, 0.4), 14);
			});
			spots(d, 0.1, -1, (x, y, z) -> {
				if (biome(x, z) != 0 && biome(x, z) != 3) {
					return;
				}
				double a = d.range(0.0, Math.PI);
				int ribs = d.range(5, 8);
				d.beam(x - Math.cos(a) * 9, y + 1, z - Math.sin(a) * 9, x + Math.cos(a) * 9, y + 2, z + Math.sin(a) * 9, 0.8, 0.7, bone);
				for (int i = 0; i < ribs; i++) {
					double off = (i - (ribs - 1) / 2.0) * 2.6;
					d.arch((int) Math.round(x + Math.cos(a) * off), y + 1, (int) Math.round(z + Math.sin(a) * off), a + Math.PI / 2, d.range(9.0, 13.0), d.range(6.0, 9.0), 1.0, bone);
				}
			});
			spots(d, 0.5, 0, (x, y, z) -> {
				d.post(x, y, z, d.range(5, 9), steel);
				d.set(x, y + 9, z, chain);
				d.disc(x, y + 5, z, 2.2, false, steel);
				d.blob(x, y - 1, z, 2.5, 1.2, 2.5, 0.5, true, silt);
			});
			// Garden: stalks that hold a lure in front of you, beds of reed and a spout round every rain shaft.
			spots(d, 0.9, 1, (x, y, z) -> stalk(d, x, y, z));
			spots(d, 3, 1, (x, y, z) -> {
				for (int i = 0; i < 4; i++) {
					d.spike(x + d.range(-2, 2), y, z + d.range(-2, 2), 0.7, d.range(3, 9), d.range(-1.5, 1.5), d.range(-1.5, 1.5), bricks);
				}
			});
			double[] pc = plumeCentre(d.x0 + 8, d.z0 + 8);
			if (pc != null && pc[0] >= d.x0 && pc[0] < d.x0 + 16 && pc[1] >= d.z0 && pc[1] < d.z0 + 16) {
				int mx = (int) Math.round(pc[0]), mz = (int) Math.round(pc[1]);
				int floor = surface(mx, mz) + 1;
				for (int i = 0; i < 6; i++) {
					double a = Math.PI * 2 * i / 6;
					int px = (int) Math.round(mx + Math.cos(a) * 6.2), pz = (int) Math.round(mz + Math.sin(a) * 6.2), fy = surface(px, pz) + 1;
					d.post(px, fy, pz, 4 + (i % 2) * 3, bricks);
					d.set(px, fy + 4 + (i % 2) * 3, pz, lantern);
				}
			}
			// Spurs: arches, and cables off the highest rock that go up into the sea.
			spots(d, 0.1, 2, (x, y, z) -> d.arch(x, y, z, d.range(0.0, Math.PI), d.range(14.0, 26.0), d.range(10.0, 22.0), 2.4, wrack));
			spots(d, 0.6, 2, (x, y, z) -> {
				if (y > BASE + 38) {
					for (int yy = y; yy < ceilAt(x, z) - 3; yy++) {
						d.set(x, yy, z, chain);
					}
					d.blob(x, y, z, 1.8, 1.2, 1.8, 0.3, false, steel);
				}
			});
			spots(d, 0.6, 2, (x, y, z) -> d.spike(x, y, z, d.range(1.0, 2.0), d.range(6, 14), d.range(-2.0, 2.0), d.range(-2.0, 2.0), wrack));
			// Flats: hooks stood up in the bed, buoys that came down with nothing to float on and nets slung between posts.
			spots(d, 0.12, 3, (x, y, z) -> hook(d, x, y, z, wx, wz));
			spots(d, 0.3, 3, (x, y, z) -> {
				d.blob(x, y + 1, z, 1.8, 1.8, 1.8, 0.0, false, red);
				d.disc(x, y + 1, z, 1.8, false, white);
			});
			spots(d, 0.14, 3, (x, y, z) -> {
				int ax = (int) Math.round(-wz * 11), az = (int) Math.round(wx * 11);
				int y2 = surface(x + ax, z + az) + 1;
				d.post(x, y, z, 9, mast);
				d.post(x + ax, y2, z + az, 9, mast);
				for (int row = 0; row < 3; row++) {
					double px = x, py = y + 8 - row, pz = z;
					for (int k = 1; k <= 8; k++) {
						double t = k / 8.0;
						double nx = x + ax * t, nz = z + az * t, ny = y + 8 - row - 3 * Math.sin(Math.PI * t) + (y2 - y) * t;
						d.beam(px, py, pz, nx, ny, nz, 0.4, 0.4, bars);
						px = nx;
						py = ny;
						pz = nz;
					}
				}
			});
		}
	}

	@Override
	protected void content(Kit kit) {
		Acts act = kit.acts();
		kit.block("tide_silt", "Tide Silt", 0.7, 0, "Grey and damp and fine as flour. It has not been under anything for a long time.");
		kit.block("wrack_stone", "Wrack Stone", 1.5, 0, "Dark rock banded with what the water left. It still feels like it should be wet.");
		kit.block("glim_coral", "Glim Coral", 1.0, 6, "A coral that lights up when it is afraid of you.");
		kit.block("hull_timber", "Hull Timber", 1.2, 0, "Plank that was tarred against water and is now only tarred.");
		kit.ore("skybrine", "Skybrine", 0, -20, 110, 0, Items.PRISMARINE_SHARD, "Salt water that went up and came back as crystal. It is cold from the top down.");
		kit.ore("lurelight", "Lurelight", 1, -40, 100, 8, Items.GLOWSTONE_DUST, "Bait that worked. It is warm and it hums when you look away.");
		kit.ore("drownstone", "Drownstone", 2, -64, 40, 0, Items.DEEPSLATE, "Heavy as a held breath. Things set down near it sink a little.");
		kit.ore("upfall", "Upfall", 3, -64, 10, 2, Items.FEATHER, "White and light and frightened of the ground. Keep a hand on it.");
		kit.part("angler_lure", "Lure of the Angler", Items.GLOW_INK_SAC, "It was a very good lure. You are holding the evidence.");

		kit.armour("lanternfish", "Lanternfish", new String[] {"Lantern Helm", "Gill Mantle", "Trail Greaves", "Fin Boots"}, 0x1E3A6E, 1.0,
				"A stalk with a light on it and a long coat of fins. It was built to be followed.", INTELLIGENCE, 40, SPEED, 6)
			.two("Deep Eye. +30 Intelligence and +20 Speed.", INTELLIGENCE, 30, SPEED, 20)
			.four("Lit Lure: every six seconds the helm lights a lure. Enemies within ten blocks are drawn a step toward you and cut for 150, three times over.", STRENGTH, 40)
			.always(player -> {
				if (Acts.every(player, "lanternfish_lure", 12)) {
					ServerLevel level = player.level();
					for (int i = 0; i < 3; i++) {
						Tasks.later(i * 8, () -> {
							Vec3 at = player.position();
							Sfx.circle(level, at.add(0, 2.4, 0), 2.5, ParticleTypes.END_ROD, 20);
							Gear.nearby(level, at, 10, Gear.enemies(player)).forEach(each -> {
								if (!Gear.resistsControl(each)) {
									tug(each, at, 0.6, 0.1);
								}
								act.strike(player, each, 150);
							});
							Acts.sound(player, "block.amethyst_block.chime", 1.0, 0.8 + 0.2 * level.getRandom().nextInt(3));
						});
					}
				}
			}).winged().make();

		kit.gear("gaff_cutlass", "Gaff Cutlass", ItemKind.SWORD, true, "A cutlass with a hook where the point should be. It does not mind which way you pull.",
			List.of(Kit.click("Haul", 60, 9, "Throws the gaff 22 blocks. The first enemy it finds is hauled to your feet and cut for 250. It stays hooked for six seconds and each hit you land on it reels it a block closer and cuts it for 80 more.", player -> {
				ServerLevel level = player.level();
				Vec3 eye = player.getEyePosition(), look = player.getLookAngle(), end = eye.add(look.scale(22));
				LivingEntity first = Gear.along(player, eye, end, 0.9).stream().min(Comparator.comparingDouble(each -> each.distanceToSqr(eye))).orElse(null);
				Beam.fire(level, eye.add(0, -0.4, 0), first != null ? first.getBoundingBox().getCenter() : end, new Beam.Options(NET, 0.1f, 8, true));
				if (first != null) {
					act.strike(player, first, 250);
					tug(first, player.position().add(look.scale(1.5)), 1.6, 0.25);
					HOOKED.values().removeIf(until -> until < Tasks.tick());
					HOOKED.put(first, Tasks.tick() + 120);
				}
				Acts.sound(player, "entity.fishing_bobber.throw", 1.2, 0.7);
			}), Kit.onHit("Barb", 0, "An enemy that is hooked is reeled a block closer by each hit and cut for 80 more.", (player, target) -> {
				Long until = HOOKED.get(target);
				if (until != null && until > Tasks.tick()) {
					act.strike(player, target, 80);
					tug(target, player.position(), 0.5, 0.05);
				}
			})), DAMAGE, 205, STRENGTH, 85, CRIT_DAMAGE, 45, SPEED, 8);
		kit.gear("tether_harpoon", "Tether Harpoon", ItemKind.SPEAR, false, "Made for something that does not want to come. The rope is the weapon.",
			List.of(Kit.click("Make Fast", 50, 8, "Throws a line 24 blocks. Everything it crosses is cut for 230. The first one is made fast to you for four seconds and cannot get more than six blocks away.", player -> {
				ServerLevel level = player.level();
				Vec3 eye = player.getEyePosition(), end = eye.add(player.getLookAngle().scale(24));
				List<LivingEntity> hit = Gear.along(player, eye, end, 1.0);
				hit.forEach(each -> act.strike(player, each, 230));
				Beam.fire(level, eye.add(0, -0.4, 0), end, new Beam.Options(0xE8E0C8, 0.12f, 8, true));
				hit.stream().min(Comparator.comparingDouble(each -> each.distanceToSqr(eye))).ifPresent(first -> {
					Tasks.Handle rope = Tasks.every(4, () -> {
						if (first.isAlive() && first.position().distanceTo(player.position()) > 6) {
							if (!Gear.resistsControl(first)) {
								tug(first, player.position(), 0.8, 0.1);
							}
							Beam.fire(level, player.getEyePosition().add(0, -0.4, 0), first.getBoundingBox().getCenter(), new Beam.Options(0xE8E0C8, 0.06f, 4, false));
						}
					});
					Tasks.later(80, rope::cancel);
				});
				Acts.sound(player, "item.trident.throw", 1.2, 0.8);
			})), DAMAGE, 182, STRENGTH, 85, DEFENSE, 15);
		kit.gear("lure_bow", "Lure Bow", ItemKind.BOW, false, "It shoots a little light on a string. What follows the light is not the bow's business.",
			List.of(Kit.onHit("Bait", 0, "A struck enemy is bait for six seconds. Once a second every other enemy within ten blocks of it is drawn a block toward it and cut for 60.", (player, target) -> {
				long now = Tasks.tick();
				BAIT.values().removeIf(until -> until < now);
				if (BAIT.containsKey(target)) {
					return;
				}
				BAIT.put(target, now + 120);
				ServerLevel level = player.level();
				Tasks.Handle pulse = Tasks.every(20, () -> {
					if (!target.isAlive()) {
						return;
					}
					Vec3 at = target.position();
					Sfx.circle(level, at.add(0, 0.2, 0), 9, ParticleTypes.END_ROD, 30);
					Gear.nearby(level, at, 10, Gear.enemies(player)).forEach(each -> {
						if (each != target) {
							if (!Gear.resistsControl(each)) {
								tug(each, at, 0.5, 0.05);
							}
							act.strike(player, each, 60);
						}
					});
				});
				Tasks.later(120, pulse::cancel);
			})), DAMAGE, 170, STRENGTH, 75, CRIT_CHANCE, 12);
		kit.gear("plumb_mace", "Plumb Bob", ItemKind.MACE, false, "A lead weight on a haft. Anything that is left alone with it ends up at the bottom.",
			List.of(Kit.click("Plumb", 55, 9, "You rise about six blocks and come down hard. Where you land is struck five blocks round for 380 and everything it hits is dragged to the middle.", player -> {
				ServerLevel level = player.level();
				Acts.leap(player, 0.15, 1.0);
				int[] age = {0};
				Tasks.Handle fall = Tasks.every(2, () -> {
					age[0]++;
					player.resetFallDistance();
					if (age[0] == 7) {
						player.setDeltaMovement(player.getDeltaMovement().x, -1.9, player.getDeltaMovement().z);
						player.connection.send(new ClientboundSetEntityMotionPacket(player));
					}
				});
				Tasks.later(60, fall::cancel);
				Tasks.later(18, () -> {
					Vec3 at = player.position();
					act.blast(player, at, DEEP, 5, 6, 380, hit -> {
						hit.forEach(each -> {
							if (!Gear.resistsControl(each)) {
								tug(each, at, 0.9, 0.0);
							}
						});
						Sfx.burst(level, at, ParticleTypes.CLOUD, 24, 0.3);
						Acts.sound(level, at, "entity.generic.explode", 1.0, 0.7);
					});
				});
			})), DAMAGE, 240, STRENGTH, 100, DEFENSE, 25);
		kit.gear("chum_lantern", "Chum Lantern", ItemKind.STAFF, false, "A ship's lantern with the bait in the glass. Do not stand downwind.",
			List.of(Kit.click("Cast Lure", 70, 12, "Hangs a lure where you look, up to 20 blocks off. For six seconds it draws every enemy within ten blocks a step closer twice a second and cuts them for 70 each time. When it goes out it bursts five blocks round for 420.", player -> {
				ServerLevel level = player.level();
				Vec3 at = Acts.aim(player, 20);
				Telegraph.circle(level, at, 10, 120, LURE);
				Tasks.Handle bait = Tasks.every(10, () -> {
					Sfx.circle(level, at.add(0, 1.5, 0), 1.5, ParticleTypes.END_ROD, 12);
					Gear.nearby(level, at, 10, Gear.enemies(player)).forEach(each -> {
						if (!Gear.resistsControl(each)) {
							tug(each, at, 0.5, 0.05);
						}
						act.strike(player, each, 70);
					});
				});
				Tasks.later(120, () -> {
					bait.cancel();
					Gear.nearby(level, at, 5, Gear.enemies(player)).forEach(each -> act.strike(player, each, 420));
					Sfx.burst(level, at.add(0, 1, 0), ParticleTypes.GLOW, 30, 0.4);
					Acts.sound(level, at, "block.amethyst_block.break", 1.4, 0.6);
				});
				Acts.sound(player, "entity.fishing_bobber.splash", 1.2, 0.6);
			})), DAMAGE, 84, INTELLIGENCE, 224);

		kit.tool(ItemKind.PICKAXE, "float_pick", "Float Pick", "A pick with a cork in the handle. Whatever it knocks loose goes the wrong way.",
			Kit.click("Upfall", 30, 14, "Everything lying on the ground within twelve blocks lifts and comes to you.", player -> {
				ServerLevel level = player.level();
				Vec3 at = player.position().add(0, 1, 0);
				for (ItemEntity each : level.getEntitiesOfClass(ItemEntity.class, new AABB(at.x - 12, at.y - 8, at.z - 12, at.x + 12, at.y + 8, at.z + 12))) {
					Vec3 way = at.subtract(each.position());
					each.setDeltaMovement(way.normalize().scale(0.5).add(0, 0.25, 0));
					each.needsSync = true;
				}
				Sfx.circle(level, player.position().add(0, 0.3, 0), 6, ParticleTypes.CLOUD, 24);
				Acts.sound(player, "block.bubble_column.upwards_inside", 1.0, 1.2);
			}));
		kit.tool(ItemKind.TOOL_AXE, "fillet_axe", "Fillet Axe", "Takes the bark off in one long strip and leaves the rest.", null, STRENGTH, 12);
		kit.tool(ItemKind.SHOVEL, "silt_spade", "Silt Spade", "The silt comes up in sheets and goes back down if you look away.", null, DEFENSE, 14);
		kit.tool(ItemKind.HOE, "weed_hook", "Weed Hook", "For the long grey growth. It grows back out of spite.", null, HEALTH, 22);
		kit.tool(ItemKind.FISHING_ROD, "long_line", "Long Line", "It reaches a long way up. Something up there has noticed and is being polite.", null, INTELLIGENCE, 20);

		kit.charm("cork_float", "Cork Float", Items.CLAY_BALL, "Tied to the belt of every sailor. They are still all up there.",
			"After a fall of more than five blocks you float down for four seconds.", player -> {
				if (player.fallDistance > 5) {
					Acts.effect(player, MobEffects.SLOW_FALLING, 4, 1);
				}
			}, HEALTH, 30, SPEED, 5);
		kit.charm("lead_weight", "Lead Weight", Items.IRON_NUGGET, "Sewn into a hem so the coat would hang. It hangs.",
			"While you sneak you have 120 more Defense.", player -> {
				if (player.isShiftKeyDown()) {
					act.buff(player, "lead_weight", 1.2, DEFENSE, 120);
				}
			}, DEFENSE, 15, HEALTH, 20);
		kit.food("kipper", "Kipper", Items.COOKED_COD, "Smoked until it floated. Nobody was surprised.", "Eat", "Heals 30% of your health and you float down slowly for 30 seconds.", 25, player -> {
			Acts.heal(player, 0.3);
			Acts.effect(player, MobEffects.SLOW_FALLING, 30, 1);
		}, "minecraft:cod", 2, "minecraft:coal", 1);
		kit.food("lure_jelly", "Lure Jelly", Items.HONEY_BOTTLE, "Set in a jar with the light still on. Spread thin.", "Eat", "Gives 60 more Intelligence and 25 more Speed and lets you see in the dark for 40 seconds.", 40, player -> {
			act.buff(player, "lure_jelly", 40, INTELLIGENCE, 60, SPEED, 25);
			Acts.effect(player, MobEffects.NIGHT_VISION, 40, 1);
		}, "minecraft:glow_berries", 3, "minecraft:sugar", 1);
		kit.odd("swim_bladder", "Swim Bladder", Items.PUFFERFISH, "Cut from something that had no business sinking. Pinch the neck and let go.",
			Kit.click("Inflate", 0, 40, "You rise about twelve blocks in three seconds and then float down for fourteen.", player -> {
				Acts.effect(player, MobEffects.LEVITATION, 2.6, 5);
				Acts.effect(player, MobEffects.SLOW_FALLING, 14, 1);
				Sfx.burst(player.level(), player.position().add(0, 0.3, 0), ParticleTypes.CLOUD, 20, 0.2);
				Acts.sound(player, "entity.puffer_fish.blow_up", 1.2, 0.8);
			}));

		creatures(kit);
		site("hangingsea_fallen_hull", "The Fallen Hull", 4, "hangingsea_drifter", "hangingsea_drifter", "hangingsea_glimmer");
		site("hangingsea_launch_quay", "The Launch Quay", 3, "hangingsea_glimmer", "hangingsea_drifter", "hangingsea_drifter");
		site("hangingsea_tackle_house", "The Tackle House", 3, "hangingsea_glimmer", "hangingsea_glimmer", "hangingsea_drifter");
		kit.loot("hangingsea_fallen_hull", Loot.drop("minecraft:string", 3, 9, 0.7), Loot.drop("kipper", 1, 3, 0.6), Loot.rare("cork_float", 0.02));
		kit.loot("hangingsea_launch_quay", Loot.drop("minecraft:iron_chain", 4, 12, 0.8), Loot.drop("division_scrap", 1, 3, 0.4), Loot.drop("lure_jelly", 1, 2, 0.5), Loot.rare("lead_weight", 0.02));
		kit.loot("hangingsea_tackle_house", Loot.drop("minecraft:iron_ingot", 3, 9, 0.6), Loot.drop("minecraft:glow_berries", 2, 8, 0.6), Loot.rare("swim_bladder", 0.01));
		kit.loot("hangingsea_angler_mouth", Loot.drop("minecraft:gold_ingot", 4, 12, 0.6), Loot.drop("lure_jelly", 2, 4, 0.8));
	}

	private void creatures(Kit kit) {
		drifter = kit.creature(MobType.define("hangingsea_drifter", EntityTypes.ZOMBIE).name("Drifter").hp(30).speed(1.0).every(60, mob -> {
			// It lets go of the ground. Everything it was tied to has already gone up.
			if (mob.getTarget() instanceof ServerPlayer player && player.distanceToSqr(mob) > 25 && player.distanceToSqr(mob) < 196) {
				Vec3 way = player.position().subtract(mob.position()).multiply(1, 0, 1).normalize();
				mob.setDeltaMovement(way.x * 0.55, 0.9, way.z * 0.55);
				Acts.effect(mob, MobEffects.SLOW_FALLING, 2.5, 1);
			}
		}), Look.suit("hangingsea_drifter").withHead());
		glimmer = kit.creature(MobType.define("hangingsea_glimmer", EntityTypes.STRAY).name("Glimmer").hp(24).equip(EquipmentSlot.MAINHAND, "minecraft:bow").every(70, mob -> {
			// Its lamp is a lure. Whoever walks toward the light finds that the light has walked them.
			if (mob.getTarget() instanceof ServerPlayer player && player.distanceToSqr(mob) < 400) {
				Vec3 at = mob.position();
				Telegraph.circle((ServerLevel) mob.level(), at, 6, 30, LURE).onFire(() -> {
					if (player.isAlive() && player.position().distanceTo(at) <= 6) {
						tug(player, at, 0.9, 0.2);
						Damage.deal(player, mob, Hit.mob(Vitals.maxHp(player) * 0.06).knockback(0));
					}
				});
				Acts.sound(mob, "block.amethyst_block.resonate", 1.2, 1.2);
			}
		}), Look.suit("hangingsea_glimmer").withHead());
		MobType hookjaw = kit.creature(MobType.define("hangingsea_hookjaw", EntityTypes.VINDICATOR).name("Hookjaw").hp(46).speed(1.1).scale(1.15)
			.equip(EquipmentSlot.MAINHAND, "minecraft:iron_axe").every(50, mob -> {
				// A line out, a snag and a pull. It has never once been the one on the hook.
				if (mob.getTarget() instanceof ServerPlayer player && player.distanceToSqr(mob) > 25 && player.distanceToSqr(mob) < 484) {
					Vec3 from = mob.position().add(0, 0.1, 0), to = player.position();
					Telegraph.line((ServerLevel) mob.level(), from, to, 1.5, 24, NET).onFire(() -> {
						Vec3 line = to.subtract(from), rel = player.position().subtract(from);
						double t = Math.clamp(rel.dot(line) / Math.max(0.01, line.lengthSqr()), 0, 1);
						if (player.isAlive() && from.add(line.scale(t)).distanceTo(player.position()) < 1.3) {
							tug(player, mob.position(), 1.4, 0.3);
							Damage.deal(player, mob, Hit.mob(Vitals.maxHp(player) * 0.11).knockback(0));
						}
					});
					Acts.sound(mob, "entity.fishing_bobber.throw", 1.2, 0.6);
				}
			}), Look.suit("hangingsea_hookjaw").withHead());
		local(drifter, 6);
		local(glimmer, 4);
		hunter(hookjaw);
		body = kit.creature(CopyBoss.body("hangingsea_angler", "The Angler Above", EntityTypes.ZOMBIE, 2.8), null);
	}

	@Override
	public CopyBoss boss(ServerLevel level, Vec3 centre, int participants) {
		return new Angler(this, level, centre, participants);
	}

	/**
	 * The Angler Above: a fish the size of a house with a lamp on a stalk, held over the middle of the floor. It is not hunting. It is
	 * fishing. Hooks lift people off the floor and let them go over its jaws, the lamp goes out and anyone away from the lit patches is
	 * struck, a line reels everyone in and the rain comes up in columns.
	 */
	private static final class Angler extends CopyBoss {
		private boolean told;

		Angler(Copy copy, ServerLevel level, Vec3 centre, int participants) {
			super(copy, body, level, centre, participants, rare("lead_weight", 0.08), rare("swim_bladder", 0.04));
			basicAttack(pct(11), 1.7);
			move(hooked(false), 1.8, 12);
			move(lightsOut(), 1.9, 16);
			move(upfall(), 1.5, 10);
			move(lanes("Trawl", NET, 2.6, 20, target -> {
				List<Vec3> ends = new ArrayList<>();
				Vec3 way = com.civilcraft.slayer.Kit.flat(target.position().subtract(boss().position()));
				Vec3 side = new Vec3(-way.z, 0, way.x);
				for (int k = -1; k <= 1; k++) {
					Vec3 from = boss().position().add(side.scale(k * 8));
					ends.add(from);
					ends.add(from.add(way.scale(32)));
				}
				return ends;
			}), 1.4, 9);
			move(reel(), 1.7, 13);
			move(hooked(true).fromPhase(2), 2.0, 22);
			phase(0.6, () -> {
				say("&7The line goes slack and then it does not.");
				call(glimmer, 2, 9);
			});
			phase(0.3, () -> {
				say("&cSomething up there has stopped being patient.");
				call(drifter, 3, 9);
			});
		}

		private Vec3 lureAt() {
			return boss().position().add(0, 14, 0);
		}

		/** A hook comes down on somebody, lifts them off the floor and lets go. Where they hang a jaw closes. */
		private Move hooked(boolean all) {
			return Move.of(all ? "Deep Hook" : "Hooked", (fight, target, windup) -> {
				List<ServerPlayer> victims = new ArrayList<>();
				if (all) {
					victims.addAll(fight.present());
				} else if (target instanceof ServerPlayer player) {
					victims.add(player);
				}
				Vec3 from = lureAt();
				for (ServerPlayer victim : victims) {
					Vec3 at = victim.position();
					Telegraph mark = Telegraph.circle(level(), at, 2.6, windup, LURE);
					Sfx.line(level(), from, at, ParticleTypes.END_ROD, 1.2);
					fight.mark(mark, () -> {
						List<ServerPlayer> caught = fight.hit(mark, pct(all ? 16 : 13), 0, at);
						for (ServerPlayer each : caught) {
							Acts.effect(each, MobEffects.LEVITATION, 1.1, 5);
							Acts.effect(each, MobEffects.SLOW_FALLING, 8, 1);
							Beam.fire(level(), from, each.getEyePosition(), new Beam.Options(NET, 0.1f, 10, true));
							Vec3 hang = each.position();
							Telegraph bite = Telegraph.circle(level(), new Vec3(hang.x, at.y, hang.z), 4, 38, DEEP);
							fight.mark(bite, () -> fight.hit(bite, pct(all ? 26 : 22), 1.0, boss().position()));
						}
						Acts.sound(boss(), "entity.fishing_bobber.retrieve", 2, 0.5);
					});
				}
			});
		}

		/** The lamp goes out. Three patches stay lit and whoever is not standing in one is struck. */
		private Move lightsOut() {
			return Move.of("Lights Out", (fight, target, windup) -> {
				if (!told) {
					told = true;
					say("&7The lamp drops. Go where it stays lit.");
				}
				Vec3 mid = centre();
				List<Vec3> lit = new ArrayList<>();
				double turn = boss().getRandom().nextDouble() * Math.PI * 2;
				for (int i = 0; i < 3; i++) {
					double a = turn + i * Math.PI * 2 / 3, r = 8 + boss().getRandom().nextInt(10);
					Vec3 spot = mid.add(Math.cos(a) * r, 0, Math.sin(a) * r);
					lit.add(spot);
					Telegraph.circle(level(), spot, 3.6, windup + 10, LURE);
				}
				Telegraph.circle(level(), mid, 26, windup + 10, DEEP);
				Acts.sound(boss(), "block.beacon.deactivate", 3, 0.6);
				fight.after(windup + 10, () -> {
					for (ServerPlayer each : fight.present()) {
						boolean safe = lit.stream().anyMatch(spot -> Math.hypot(spot.x - each.getX(), spot.z - each.getZ()) <= 3.6);
						if (!safe) {
							Damage.deal(each, boss(), Hit.mob(fight.damage(pct(34))).knockback(0));
						}
					}
					Acts.sound(boss(), "entity.generic.explode", 2, 0.5);
				});
			});
		}

		/** Rain comes up in columns, one under each person and some under nobody. Whoever is in one rises. */
		private Move upfall() {
			return Move.of("Upfall", (fight, target, windup) -> {
				List<Vec3> spots = new ArrayList<>(everyone());
				for (int i = 0; i < 4; i++) {
					spots.add(centre().add(boss().getRandom().nextGaussian() * 9, 0, boss().getRandom().nextGaussian() * 9));
				}
				for (Vec3 at : spots) {
					Telegraph mark = Telegraph.circle(level(), at, 3.2, windup, NET);
					fight.mark(mark, () -> {
						for (ServerPlayer each : fight.hit(mark, pct(17), 0, at)) {
							Acts.effect(each, MobEffects.LEVITATION, 0.9, 7);
							Acts.effect(each, MobEffects.SLOW_FALLING, 6, 1);
						}
						for (int i = 0; i < 24; i++) {
							level().sendParticles(ParticleTypes.CLOUD, at.x + boss().getRandom().nextGaussian() * 1.2, at.y + 0.2, at.z + boss().getRandom().nextGaussian() * 1.2, 0, 0, 1, 0, 0.9);
						}
						Acts.sound(level(), at, "block.bubble_column.upwards_inside", 2, 1.0);
					});
				}
			});
		}

		/** A line to everyone, a snap that drags them in and a bite where they land. */
		private Move reel() {
			return Move.of("Reel", (fight, target, windup) -> {
				Vec3 at = boss().position();
				for (ServerPlayer each : fight.present()) {
					Telegraph.line(level(), each.position(), at, 1.2, windup, NET);
				}
				Telegraph bite = Telegraph.circle(level(), at, 7, windup + 24, DEEP);
				fight.mark(bite, () -> {
					fight.hit(bite, pct(30), 1.1, at);
					Acts.sound(boss(), "entity.generic.eat", 3, 0.5);
				});
				fight.after(windup, () -> {
					for (ServerPlayer each : fight.present()) {
						Beam.fire(level(), lureAt(), each.getEyePosition(), new Beam.Options(NET, 0.08f, 8, true));
						tug(each, at, 1.7, 0.35);
					}
					Acts.sound(boss(), "entity.fishing_bobber.retrieve", 3, 0.6);
				});
			});
		}

		@Override
		protected void dress() {
			hideBody(boss());
			BlockState dark = Blk.of("dark_prismarine"), black = Blk.of("black_concrete"), belly = Blk.of("prismarine_bricks"), bone = Blk.of("bone_block"), mouth = Blk.of("red_nether_bricks"),
				eye = Blk.of("sea_lantern"), lure = Blk.of("ochre_froglight"), fin = Blk.of("blue_stained_glass"), chain = Blk.of("iron_chain");
			Body fish = Body.on(boss())
				.block(dark, 0, 3.1, 0.6, 6.4f, 5.0f, 6.4f).block(black, 0, 5.8, -0.2, 2.2f, 0.9f, 6.5f)
				.block(black, 0, 4.6, 3.9, 5.4f, 0.9f, 2.4f).block(dark, 0, 1.1, 3.4, 5.6f, 1.6f, 4.2f).block(mouth, 0, 2.9, 3.4, 4.8f, 1.8f, 3.8f)
				.block(bone, -2.0, 3.8, 5.3, 0.5f, 1.4f, 0.5f, 8f).block(bone, 0, 3.8, 5.4, 0.5f, 1.6f, 0.5f).block(bone, 2.0, 3.8, 5.3, 0.5f, 1.4f, 0.5f, -8f)
				.block(bone, -1.1, 2.2, 5.2, 0.5f, 1.2f, 0.5f, 6f).block(bone, 1.1, 2.2, 5.2, 0.5f, 1.2f, 0.5f, -6f)
				.block(eye, -3.15, 4.7, 2.4, 0.8f, 1.3f, 1.3f).block(eye, 3.15, 4.7, 2.4, 0.8f, 1.3f, 1.3f)
				.block(dark, 0, 2.8, -3.6, 6.0f, 4.6f, 5.0f).block(dark, 0, 2.5, -7.6, 4.4f, 3.4f, 4.0f).block(dark, 0, 2.3, -11, 2.8f, 2.4f, 3.2f)
				.block(fin, 0, 2.4, -13.2, 0.4f, 5.5f, 3.0f).block(fin, -3.9, 1.6, -1.8, 0.3f, 2.4f, 3.6f, 20f).block(fin, 3.9, 1.6, -1.8, 0.3f, 2.4f, 3.6f, -20f)
				.block(fin, 0, 5.9, -5.0, 0.3f, 2.2f, 6.0f).block(belly, 0, 0.9, -3.6, 5.2f, 1.0f, 4.6f)
				.block(dark, 0, 7.1, 0.2, 0.45f, 2.6f, 0.45f).block(dark, 0, 8.4, 3.1, 0.45f, 0.45f, 6.2f).block(dark, 0, 7.4, 6.2, 0.35f, 2.2f, 0.35f)
				.block(lure, 0, 6.0, 6.2, 1.8f, 1.8f, 1.8f).block(chain, 0, 6.9, 6.2, 0.15f, 0.9f, 0.15f);
			fish.start();
			onCleanup(fish::stop);
		}
	}
}
