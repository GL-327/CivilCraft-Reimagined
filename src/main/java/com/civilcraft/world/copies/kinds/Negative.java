package com.civilcraft.world.copies.kinds;

import static com.civilcraft.stats.Stat.*;

import com.civilcraft.core.Tasks;
import com.civilcraft.core.text.Txt;
import com.civilcraft.items.ItemKind;
import com.civilcraft.items.ability.slayer.Gear;
import com.civilcraft.mobs.Loot;
import com.civilcraft.mobs.MobTiers;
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
import com.civilcraft.world.copies.Kit;
import com.civilcraft.world.copies.land.Column;
import com.civilcraft.world.copies.land.Dresser;
import com.civilcraft.world.copies.land.Ground;
import com.civilcraft.world.copies.land.Land;
import com.civilcraft.world.copies.land.Noise;
import java.util.ArrayList;
import java.util.Collections;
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
import net.minecraft.util.RandomSource;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.LightLayer;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/**
 * Copy 85, Negative. A photographer went in and only the film came back, and the film is the world. The sky is white and the cloud is
 * black. Light and dark have swapped jobs: anywhere that is lit by a lamp or an ore draws things out of the white and burns whoever
 * stays in it, and the dark is where it is safe. The ground is four kinds of picture: contact strips whose frames are hills between
 * trenches and whose rails are punched with sprocket holes, two landscapes exposed over one another so each shows through the other,
 * burn holes with scorched rings and curled film standing round them, and darkroom trays stepped through three baths.
 */
public final class Negative extends Copy {
	private static final String[] PARTS = {"contact_strips", "double_exposure", "burn_edge", "developing_trays"};
	private static final int BRIGHT = 9;
	private static final int DARK = 4;
	private static final int FLASH = 0xFFFFFF;
	private static final int SHADE = 0x22222C;
	private static final int FIXER = 0xFF9A2E;
	private static final Map<UUID, Integer> EXPOSURE = new HashMap<>();
	private static final Map<UUID, long[]> LATENT = new HashMap<>();
	private static final Map<UUID, Long> CAPPED = new HashMap<>();
	private static final Map<LivingEntity, Long> LEAKED = new HashMap<>();
	private static final List<Umbra> UMBRAS = new ArrayList<>();
	private static Acts acts;
	private static MobType afterimage;
	private static MobType strobe;
	private static MobType body;

	private record Umbra(ServerLevel level, Vec3 at, double radius, long until) {
	}

	public Negative() {
		super("85", "Negative", -75, 0xE4E0F0);
	}

	private static int light(Entity entity) {
		return entity.level().getBrightness(LightLayer.BLOCK, entity.blockPosition());
	}

	private static boolean shaded(Entity entity) {
		long now = Tasks.tick();
		UMBRAS.removeIf(umbra -> umbra.until < now);
		for (Umbra umbra : UMBRAS) {
			if (umbra.level == entity.level() && umbra.at.distanceTo(entity.position()) <= umbra.radius) {
				return true;
			}
		}
		return false;
	}

	/** Where black is safe: no lamp or ore within reach of the spot, or a shadow cast over it. */
	public static boolean dark(Entity entity) {
		return shaded(entity) || light(entity) <= DARK;
	}

	/** Where the picture is burning: lit by a lamp, an ore or the white of a hole. */
	public static boolean bright(Entity entity) {
		return !shaded(entity) && light(entity) >= BRIGHT;
	}

	@Override
	public String arrival() {
		return "Reading: inverted. The sky is white and the sun is a hole in it.";
	}

	@Override
	public List<String> biomes() {
		return List.of(PARTS);
	}

	@Override
	public List<String> rock() {
		return List.of("cc:grain_stone", "cc:blue_earth", "cc:ghost_print");
	}

	@Override
	public String bossPlace() {
		return "negative_light_table";
	}

	@Override
	public Land land(long seed, Ground original) {
		return new Reel(seed);
	}

	/** Once a second: the dark mends and shields, the light draws things out of the white and then burns. */
	@Override
	public void breathe(ServerPlayer player, ServerLevel level) {
		UUID id = player.getUUID();
		if (dark(player)) {
			EXPOSURE.remove(id);
			acts.buff(player, "negative_dark", 1.5, DEFENSE, 50);
			return;
		}
		if (!bright(player)) {
			EXPOSURE.computeIfPresent(id, (key, seen) -> Math.max(0, seen - 1));
			return;
		}
		int seen = EXPOSURE.merge(id, 1, Integer::sum);
		Sfx.burst(level, player.position().add(0, 1, 0), ParticleTypes.END_ROD, 3, 0.05);
		if (seen % 3 == 0) {
			drawOut(player, level);
		}
		Long capped = CAPPED.get(id);
		boolean covered = capped != null && Tasks.tick() - capped < 25;
		if (seen >= 4 && !covered && !player.isCreative()) {
			Damage.deal(player, null, Hit.trueDamage(Vitals.maxHp(player) * 0.025).knockback(0));
			if (seen == 4) {
				Txt.actionBar(player, "&fThe light is getting into you. Find some dark.");
			}
		}
	}

	/** Something comes out of the white, a little way off, and knows where the light is. */
	private void drawOut(ServerPlayer player, ServerLevel level) {
		String tag = "civilcraft." + afterimage.id();
		List<Mob> near = level.getEntitiesOfClass(Mob.class, new AABB(player.blockPosition()).inflate(40), mob -> mob.entityTags().contains(tag));
		if (near.size() >= 5) {
			return;
		}
		RandomSource random = level.getRandom();
		for (int i = 0; i < 6; i++) {
			double angle = random.nextDouble() * Math.PI * 2, far = 12 + random.nextDouble() * 8;
			int x = (int) (player.getX() + Math.cos(angle) * far), z = (int) (player.getZ() + Math.sin(angle) * far);
			if (!level.hasChunk(x >> 4, z >> 4)) {
				continue;
			}
			BlockPos spot = new BlockPos(x, level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x, z), z);
			Mob mob = Mobs.spawn(afterimage, level, Vec3.atBottomCenterOf(spot));
			Mobs.setMaxHp(mob, MobTiers.maxHp(afterimage.maxHp(), mobLevel(), 1));
			mob.setTarget(player);
			Sfx.burst(level, mob.position().add(0, 1, 0), ParticleTypes.END_ROD, 12, 0.2);
			return;
		}
	}

	/**
	 * Four kinds of ground in cells about 240 blocks across. Strips are laid on a fixed grid: each strip has a rail down both edges
	 * punched with sprocket holes, and between the rails a row of frames, every frame one picture of a hill and every gap between
	 * frames a trench. Doubled ground is two landscapes at once, rolling meadow and a range of ridges, and whichever is higher shows
	 * with a band of checkered blocks where they cross. Burns are pits of white light ringed by a scorched lip and ripples of char.
	 * Trays are rows of rectangular basins in three depths, each with a rim.
	 */
	private static final class Reel extends Land {
		private static final int BASE = 80;
		private static final int FRAME_X = 56;
		private static final int STRIP_Z = 72;
		private static final int TRAY_X = 44;
		private static final int TRAY_Z = 30;
		private static final int FRAME = 0, RAIL = 1, TRENCH = 2, PIT = 3;
		private final BlockState turf = b("cc:inverted_turf"), earth = b("cc:blue_earth"), grain = b("cc:grain_stone"), ghost = b("cc:ghost_print"), bed = b("bedrock"),
			water = b("water"), black = b("black_concrete"), gray = b("gray_concrete"), white = b("white_concrete"), orange = b("orange_concrete"), yellow = b("yellow_concrete"),
			char_ = b("blackstone"), lamp = b("sea_lantern"), glass = b("white_stained_glass"), pale = b("light_gray_concrete"), trunk = b("cyan_terracotta"),
			leaves = b("magenta_concrete"), iron = b("iron_block"), bars = b("iron_bars"), air = b("air");

		Reel(long seed) {
			super(seed);
		}

		@Override
		public int seaLevel() {
			return BASE;
		}

		/** Everything one column needs to know about the ground there. */
		private final class Here {
			int kind;
			double blend;
			double h;
			int part;
			double gap;
			boolean fromGhost;
			double r = -1;
			double hole;
			int stage;
			boolean tray;

			Here(int x, int z) {
				Noise.Cell cell = Noise.cell(seed ^ 1, x, z, 240);
				kind = (int) (cell.roll(1) * 4);
				blend = Noise.step(2, 46, cell.edge());
				double base = BASE + 7 * Noise.layers(seed ^ 2, x, z, 300, 3);
				double own = switch (kind) {
					case 0 -> strips(x, z, base);
					case 1 -> doubled(x, z, base);
					case 2 -> burn(x, z, base);
					default -> trays(x, z);
				};
				h = Noise.mix(base, own, blend);
			}

			private double strips(int x, int z, double base) {
				int u = Math.floorMod(x, FRAME_X), v = Math.floorMod(z, STRIP_Z);
				long fi = Math.floorDiv(x, FRAME_X), si = Math.floorDiv(z, STRIP_Z);
				if (v < 9 || v >= 63) {
					boolean punched = Math.floorMod(x, 8) >= 2 && Math.floorMod(x, 8) < 6 && (v >= 3 && v < 7 || v >= 65 && v < 69);
					part = punched ? PIT : RAIL;
					return punched ? base - 6 : base + 15;
				}
				if (u < 6 || u >= 50) {
					part = TRENCH;
					return base - 14 + 2 * Noise.at(seed ^ 41, x, z, 9);
				}
				part = FRAME;
				double nu = (u - 6) / 44.0, nv = (v - 9) / 54.0;
				double pic = Noise.unit(Noise.hash(seed ^ 42, fi, si)), amp = 20 + 34 * Noise.unit(Noise.hash(seed ^ 43, fi, si));
				double win = Math.sin(Math.PI * nu) * Math.sin(Math.PI * nv);
				double shape;
				if (pic < 0.25) {
					shape = Math.pow(win, 0.7);
				} else if (pic < 0.5) {
					shape = win * (0.55 + 0.45 * Math.cos(nu * Math.PI * 4));
				} else if (pic < 0.75) {
					double off = (nu - nv) / 0.2;
					shape = Math.exp(-off * off) * Math.sqrt(Math.sin(Math.PI * nu));
				} else {
					shape = nu * Math.pow(Math.sin(Math.PI * nv), 0.6);
				}
				return base + 4 + amp * shape + 2.5 * Noise.layers(seed ^ 44, x, z, 14, 2);
			}

			private double doubled(int x, int z, double base) {
				double a = base + 4 + 14 * Noise.layers(seed ^ 51, x, z, 80, 3);
				double second = base - 6 + 62 * Math.pow(Noise.ridge(seed ^ 52, x, z, 120), 1.6);
				gap = a - second;
				fromGhost = second > a;
				return Math.max(a, second);
			}

			private double burn(int x, int z, double base) {
				Noise.Cell centre = Noise.cell(seed ^ 61, x, z, 170);
				r = centre.distance();
				hole = 10 + 6 * centre.roll(1);
				if (r < hole) {
					double t = r / hole;
					return base - 36 + 12 * t * t;
				}
				double lip = (r - hole - 3) / 3.6;
				double rim = 20 * Math.exp(-lip * lip);
				double ripple = 7 * Math.sin((r - hole) / 5.0) * Math.exp(-(r - hole) / 60.0);
				return base - 3 + rim + ripple + 2 * Noise.layers(seed ^ 62, x, z, 20, 2);
			}

			private double trays(int x, int z) {
				int row = Math.floorDiv(z, TRAY_Z);
				int shift = x + Math.floorMod(row, 2) * 22;
				int u = Math.floorMod(shift, TRAY_X), v = Math.floorMod(z, TRAY_Z);
				stage = Math.floorMod(Math.floorDiv(shift, TRAY_X), 3);
				if (u >= 4 && u < 40 && v >= 4 && v < 26) {
					tray = true;
					return BASE - 5 - 3 * stage;
				}
				return BASE + 5;
			}

			int top() {
				return (int) Math.round(h);
			}
		}

		@Override
		public int surface(int x, int z) {
			return new Here(x, z).top();
		}

		@Override
		public int biome(int x, int z) {
			return (int) (Noise.cell(seed ^ 1, x, z, 240).roll(1) * 4);
		}

		@Override
		public void column(Column c) {
			Here h = new Here(c.x, c.z);
			int top = h.top();
			c.set(c.minY, bed);
			c.fill(c.minY + 1, top, grain);
			// Pale lines through the rock where an earlier exposure shows through, and thin sheets of cavern like gaps between layers of film.
			for (int y = c.minY + 3; y < top - 3; y++) {
				if (Math.floorMod(y * 3 + c.x / 9 + c.z / 7, 29) == 0) {
					c.set(y, ghost);
				}
			}
			for (int y = -56; y < top - 6; y += 4) {
				if (Math.abs(Noise.at(seed ^ 71, c.x, y, c.z, 56)) < 0.04) {
					c.fill(y, y + 3, air);
				}
			}
			switch (h.kind) {
				case 0 -> {
					switch (h.part) {
						case FRAME -> {
							c.fill(top - 3, top, earth);
							c.set(top, turf);
						}
						case TRENCH -> {
							c.fill(top - 2, top, grain);
							c.set(top, Math.floorMod(c.x + c.z, 7) == 0 ? ghost : grain);
						}
						default -> {
							c.fill(top - 3, top, grain);
							c.set(top, Math.floorMod(c.x, 8) == 0 ? ghost : grain);
						}
					}
				}
				case 1 -> {
					boolean seam = Math.abs(h.gap) < 3.5;
					BlockState skin = h.fromGhost ? ghost : turf;
					if (seam && Math.floorMod(c.x + c.z, 2) == 0) {
						skin = h.fromGhost ? turf : ghost;
					}
					if (h.fromGhost) {
						for (int y = top - 14; y < top; y++) {
							boolean cube = (((y >> 1) + (c.x >> 1) + (c.z >> 1)) & 1) == 0;
							c.set(y, cube ? ghost : earth);
						}
					} else {
						c.fill(top - 4, top, earth);
					}
					c.set(top, skin);
				}
				case 2 -> {
					c.fill(top - 3, top, char_);
					if (h.r < h.hole) {
						c.set(top, h.r < h.hole * 0.4 ? lamp : white);
					} else {
						double over = h.r - h.hole;
						c.set(top, over < 2 ? yellow : over < 5 ? orange : Noise.ridge(seed ^ 63, c.x, c.z, 11) > 0.9 ? gray : black);
					}
				}
				default -> {
					if (h.tray) {
						c.fill(top - 2, top, grain);
						c.set(top, h.stage == 0 ? earth : h.stage == 1 ? white : black);
						if (top < BASE - 1) {
							c.fill(top + 1, BASE, water);
						}
					} else {
						c.fill(top - 2, top, gray);
						c.set(top, Math.floorMod(c.x + c.z, 9) == 0 ? black : pale);
					}
				}
			}
		}

		/** A strip of film curled up into a scroll, standing on end. */
		private void curl(Dresser d, int x, int y, int z, double turns, double width, BlockState state, BlockState tip) {
			double px = x + 5, py = y, pz = z;
			int n = 18;
			for (int i = 1; i <= n; i++) {
				double a = i * turns / n * Math.PI * 2, rad = 5 - i * 3.0 / n;
				double nx = x + Math.cos(a) * rad, nz = z + Math.sin(a) * rad, ny = y + i * 0.75;
				d.beam(px, py, pz, nx, ny, nz, width, width, i > n - 3 ? tip : state);
				px = nx;
				py = ny;
				pz = nz;
			}
		}

		/** A slide mount stood on end: a white frame with perforations down the sides and nothing in it. */
		private void mount(Dresser d, int x, int y, int z, boolean alongX, int w, int tall) {
			for (int i = 0; i <= w; i++) {
				int px = alongX ? x + i : x, pz = alongX ? z : z + i;
				boolean edge = i == 0 || i == w;
				for (int k = -2; k <= tall; k++) {
					if (edge || k == tall || k == 0) {
						d.set(px, y + k, pz, edge && k >= 0 && k % 2 == 0 ? black : white);
					}
				}
			}
		}

		@Override
		public void dress(Dresser d) {
			// Strips: inverted trees on the frames, slide mounts and scrolls of loose film.
			d.scatter(0.6, 0, (x, y, z) -> {
				if (d.get(x, y - 1, z) == turf) {
					d.tree(x, y, z, d.range(5, 9), d.range(2.5, 4.0), trunk, leaves);
				}
			});
			d.scatter(0.1, 0, (x, y, z) -> mount(d, x, y, z, d.random.nextBoolean(), d.range(7, 11), d.range(11, 17)));
			d.scatter(0.12, 0, (x, y, z) -> curl(d, x, y, z, 1.5, 0.9, black, white));
			// Doubled ground: everything is drawn twice, a little to one side, the second time in the other landscape's material.
			d.scatter(0.35, 1, (x, y, z) -> {
				boolean onGhost = d.get(x, y - 1, z) == ghost;
				int tall = d.range(6, 12);
				double crown = d.range(2.5, 4.0);
				d.tree(x, y, z, tall, crown, onGhost ? white : trunk, onGhost ? glass : leaves);
				int sx = x + d.range(3, 5), sz = z + d.range(2, 4), sy = d.top(sx, sz) + 1;
				d.tree(sx, sy, sz, tall - 1, crown, onGhost ? trunk : white, onGhost ? leaves : glass);
			});
			d.scatter(0.25, 1, (x, y, z) -> {
				int tall = d.range(8, 18);
				double lx = d.range(-2.0, 2.0), lz = d.range(-2.0, 2.0);
				d.spike(x, y, z, d.range(1.0, 2.0), tall, lx, lz, grain);
				int sx = x + 3, sz = z + 2;
				d.spike(sx, d.top(sx, sz) + 1, sz, 1.0, tall - 3, lx, lz, glass);
			});
			// Burns: scrolls of scorched film, blisters and the black spikes that stand round every hole.
			d.scatter(0.2, 2, (x, y, z) -> curl(d, x, y, z, 2.0, 1.0, black, orange));
			d.scatter(0.4, 2, (x, y, z) -> d.blob(x, y, z, d.range(3.0, 6.0), d.range(1.5, 3.0), d.range(3.0, 6.0), 0.3, false, black));
			d.scatter(30, 2, (x, y, z) -> {
				Here h = new Here(x, z);
				double over = h.r - h.hole;
				if (h.kind != 2 || h.r < 0 || over < 1 || over > 5 || d.random.nextInt(3) != 0) {
					return;
				}
				Noise.Cell c = Noise.cell(seed ^ 61, x, z, 170);
				double lx = x - c.x(), lz = z - c.z(), len = Math.max(1, Math.hypot(lx, lz));
				d.spike(x, y, z, d.range(0.9, 1.5), d.range(10, 26), lx / len * 5, lz / len * 5, black);
				if (d.random.nextInt(3) == 0) {
					d.set(x, y + 1, z, orange);
				}
			});
			Noise.Cell pit = Noise.cell(seed ^ 61, d.x0 + 8, d.z0 + 8, 170);
			int mx = (int) Math.round(pit.x()), mz = (int) Math.round(pit.z());
			if (mx >= d.x0 && mx < d.x0 + 16 && mz >= d.z0 && mz < d.z0 + 16 && new Here(mx, mz).kind == 2) {
				int floor = surface(mx, mz) + 1;
				d.post(mx, floor, mz, 46, glass);
				d.post(mx, floor, mz, 2, lamp);
			}
			// Trays: enlargers standing over the baths, and drying racks with sheets pegged out.
			d.scatter(0.12, 3, (x, y, z) -> {
				int tall = d.range(12, 20);
				d.post(x, y - 1, z, tall, iron);
				d.disc(x, y + tall, z, 2.0, false, gray);
				d.disc(x, y + tall + 1, z, 1.2, false, black);
				d.beam(x, y + tall - 1, z, x, y + 2, z, 0.8, 3.2, glass);
				d.disc(x, y - 1, z, 5.0, false, white);
			});
			d.scatter(0.2, 3, (x, y, z) -> {
				boolean alongX = d.random.nextBoolean();
				int span = 10;
				for (int i = 0; i <= span; i++) {
					int px = alongX ? x + i : x, pz = alongX ? z : z + i;
					d.set(px, y + 8, pz, bars);
					if (i % 3 == 1) {
						for (int k = 0; k < 6; k++) {
							d.set(px, y + 7 - k, pz, (i / 3) % 2 == 0 ? white : black);
						}
					}
				}
				d.post(x, y, z, 8, iron);
				d.post(alongX ? x + span : x, y, alongX ? z : z + span, 8, iron);
			});
		}
	}

	@Override
	protected void content(Kit kit) {
		Acts act = kit.acts();
		acts = act;
		kit.block("inverted_turf", "Inverted Turf", 0.8, 0, "Grass as the film saw it. It is a colour grass was never meant to be.");
		kit.block("blue_earth", "Blue Earth", 0.9, 0, "Soil as a negative. It is blue and it crumbles exactly like soil.");
		kit.block("grain_stone", "Grain Stone", 1.4, 0, "Stone with the grain left in. Rub it and your thumb comes away grey.");
		kit.block("ghost_print", "Ghost Print", 1.2, 2, "A second picture that did not wash out. It is thinner than the first and it will not leave.");
		kit.ore("silverhalide", "Silverhalide", 0, -20, 140, 12, Items.IRON_NUGGET, "Silver salt that is waiting for light. Down here it shines for nothing.");
		kit.ore("fixer", "Fixer", 1, -40, 120, 9, Items.COPPER_INGOT, "It stops a picture from changing. It stops most things.");
		kit.ore("obverse", "Obverse", 2, -64, 40, 6, Items.AMETHYST_SHARD, "The front of whatever was stamped. The back is somewhere else.");
		kit.ore("darkslide", "Darkslide", 3, -64, 0, 0, Items.COAL, "The sheet that goes in front of the plate. Pull it and the plate sees. Leave it and nothing does.");
		kit.part("blank_plate", "Plate of the Undeveloped", Items.MAP, "A plate with nothing on it yet. Hold it to the light and it is a different nothing every time.");

		kit.armour("lightproof", "Lightproof", new String[] {"Dark Cloth Hood", "Bellows Coat", "Slide Trousers", "Tripod Boots"}, 0x1A1A22, 1.0,
				"Black to the last thread. The light gets in at the seams so the seams are where it shows.", DEFENSE, 60, HEALTH, 30)
			.two("Sealed. +30 Defense and +25 Strength.", DEFENSE, 30, STRENGTH, 25)
			.four("Latent Image: stand in the dark for three seconds and your next hit is developed. It flashes and cuts everything within five blocks of the target for 380 and blinds it for two seconds. In the dark you are also 30 faster.", CRIT_DAMAGE, 30)
			.always(player -> {
				long[] since = LATENT.computeIfAbsent(player.getUUID(), key -> new long[2]);
				if (dark(player)) {
					long now = Tasks.tick();
					if (since[0] == 0) {
						since[0] = now;
					}
					act.buff(player, "lightproof_dark", 1.5, SPEED, 30);
					if (now - since[0] >= 60 && since[1] == 0) {
						since[1] = 1;
						Txt.actionBar(player, "&fDeveloped. Your next hit will show.");
					}
				} else {
					since[0] = 0;
					since[1] = 0;
				}
			})
			.on(1, Kit.onHit("Latent Image", 0, "With the whole set worn and three seconds spent in the dark the next hit is developed. It flashes and cuts everything within five blocks of the target for 380 and blinds it for two seconds.", (player, target) -> {
				if (Gear.setForm(player, "lightproof") <= 0) {
					return;
				}
				long[] since = LATENT.get(player.getUUID());
				if (since == null || since[0] == 0 || Tasks.tick() - since[0] < 60) {
					return;
				}
				since[0] = 0;
				since[1] = 0;
				Vec3 at = target.position();
				ServerLevel level = player.level();
				Gear.nearby(level, at, 5, Gear.enemies(player)).forEach(each -> {
					act.strike(player, each, 380);
					Acts.effect(each, MobEffects.BLINDNESS, 2, 1);
				});
				Sfx.burst(level, at.add(0, 1, 0), ParticleTypes.END_ROD, 60, 0.6);
				Sfx.circle(level, at.add(0, 0.3, 0), 5, ParticleTypes.END_ROD, 40);
				Acts.sound(player, "block.sculk_sensor.clicking", 1.5, 0.6);
			})).winged().make();

		kit.gear("splicing_blade", "Splicing Blade", ItemKind.SWORD, true, "A length of film cut to a point. Every frame on it is the same swing.",
			List.of(Kit.click("Second Exposure", 55, 9, "Cuts a lane 12 blocks long for 240. A second later the same lane is exposed again and cuts whatever is in it for 240. Anything caught by both is blinded for three seconds.", player -> {
				ServerLevel level = player.level();
				Vec3 eye = player.getEyePosition().add(0, -0.3, 0), end = eye.add(player.getLookAngle().scale(12));
				Set<LivingEntity> first = new HashSet<>();
				for (LivingEntity each : Gear.along(player, eye, end, 1.2)) {
					act.strike(player, each, 240);
					first.add(each);
				}
				Beam.fire(level, eye, end, new Beam.Options(FLASH, 0.2f, 8, true));
				Acts.sound(player, "block.sculk_sensor.clicking", 1.2, 1.5);
				Tasks.later(20, () -> {
					Beam.fire(level, eye, end, new Beam.Options(SHADE, 0.3f, 8, true));
					for (LivingEntity each : Gear.along(player, eye, end, 1.2)) {
						act.strike(player, each, 240);
						if (first.contains(each)) {
							Acts.effect(each, MobEffects.BLINDNESS, 3, 1);
						}
					}
					Acts.sound(player, "block.sculk_sensor.clicking", 1.2, 0.8);
				});
			})), DAMAGE, 200, STRENGTH, 80, CRIT_DAMAGE, 50, CRIT_CHANCE, 12);
		kit.gear("tripod_spear", "Tripod Spear", ItemKind.SPEAR, false, "Three legs at one end and a lens hood at the other. It has never once stood level.",
			List.of(Kit.click("Plant the Legs", 50, 9, "Three legs go down 14 blocks ahead. After a second everything within seven blocks is dragged to the middle and cut for 260. Whatever stays in the middle is slowed by 60% for five seconds.", player -> {
				ServerLevel level = player.level();
				Vec3 at = Acts.aim(player, 14);
				Telegraph.circle(level, at, 7, 20, FLASH).onFire(() -> {
					Gear.nearby(level, at, 7, Gear.enemies(player)).forEach(each -> {
						act.strike(player, each, 260);
						if (!Gear.resistsControl(each)) {
							Vec3 in = at.subtract(each.position()).multiply(1, 0, 1);
							each.setDeltaMovement(in.normalize().scale(Math.min(1.2, 0.3 + in.length() * 0.12)).add(0, 0.2, 0));
							each.needsSync = true;
						}
					});
					Gear.slowZone(player, at, 3.5, 100, 60, SHADE);
					Sfx.circle(level, at.add(0, 0.3, 0), 7, ParticleTypes.END_ROD, 40);
					Acts.sound(level, at, "block.piston.extend", 1.2, 0.7);
				});
			})), DAMAGE, 178, STRENGTH, 85, SPEED, 10);
		kit.gear("aperture_bow", "Aperture Bow", ItemKind.BOW, false, "It opens a little wider each time you pull. Nobody has found where it stops.",
			List.of(Kit.onHit("Light Leak", 0, "A hit target leaks light for four seconds. Hit it again while it leaks and the nearest other enemy within nine blocks is cut for 150. Both are blinded for two seconds.", (player, target) -> {
				long now = Tasks.tick();
				LEAKED.values().removeIf(until -> until < now);
				Long until = LEAKED.put(target, now + 80);
				Sfx.burst(player.level(), target.getEyePosition(), ParticleTypes.END_ROD, 6, 0.2);
				if (until == null) {
					return;
				}
				LivingEntity next = Gear.nearby(player.level(), target.position(), 9, Gear.enemies(player)).stream().filter(each -> each != target)
					.min(Comparator.comparingDouble(each -> each.distanceToSqr(target))).orElse(null);
				if (next != null) {
					act.strike(player, next, 150);
					Acts.effect(next, MobEffects.BLINDNESS, 2, 1);
					Acts.effect(target, MobEffects.BLINDNESS, 2, 1);
					Beam.fire(player.level(), target.getBoundingBox().getCenter(), next.getBoundingBox().getCenter(), new Beam.Options(FLASH, 0.08f, 6, false));
					Acts.sound(player, "block.sculk_sensor.clicking", 1, 1.8);
				}
			})), DAMAGE, 172, STRENGTH, 75, CRIT_CHANCE, 12);
		kit.gear("shutter_maul", "Shutter Maul", ItemKind.MACE, false, "A lens barrel on a haft. The shutter takes a long time to close and the hammer takes the same.",
			List.of(Kit.click("Long Exposure", 55, 9, "Opens the shutter on a circle six blocks wide round you for a second and a half. Whatever stood still for all of it is burned in for 520. Whatever moved is cut for 160.", player -> {
				ServerLevel level = player.level();
				Vec3 at = player.position();
				Map<LivingEntity, Vec3> before = new HashMap<>();
				Gear.nearby(level, at, 6, Gear.enemies(player)).forEach(each -> before.put(each, each.position()));
				Telegraph.circle(level, at, 6, 30, FLASH).onFire(() -> {
					Gear.nearby(level, at, 6, Gear.enemies(player)).forEach(each -> {
						Vec3 was = before.get(each);
						boolean still = was != null && was.distanceTo(each.position()) < 1.5;
						act.strike(player, each, still ? 520 : 160);
						Sfx.burst(level, each.getEyePosition(), ParticleTypes.END_ROD, still ? 14 : 3, 0.2);
					});
					Acts.sound(level, at, "block.sculk_sensor.clicking", 1.6, 0.5);
				});
			})), DAMAGE, 232, STRENGTH, 100, DEFENSE, 25);
		kit.gear("flashgun", "Flashgun", ItemKind.STAFF, false, "A bar of magnesium and a reflector. It was only ever meant to be fired once per picture.",
			List.of(Kit.click("Flash", 45, 6, "A cone of white nine blocks long. Everything in it is cut for 190 and blinded for four seconds. Whatever was already blind takes 520 instead.", player -> {
				ServerLevel level = player.level();
				Vec3 look = com.civilcraft.slayer.Kit.flat(player.getLookAngle()), at = player.position();
				Telegraph.cone(level, at, look, 55, 9, 4, FLASH);
				Gear.nearby(level, at, 9, Gear.enemies(player)).stream().filter(each -> Gear.inCone(each.getX() - at.x, each.getZ() - at.z, look.x, look.z, 27.5)).forEach(each -> {
					boolean dazzled = each.hasEffect(MobEffects.BLINDNESS);
					act.strike(player, each, dazzled ? 520 : 190);
					Acts.effect(each, MobEffects.BLINDNESS, 4, 1);
					Sfx.burst(level, each.getEyePosition(), ParticleTypes.END_ROD, dazzled ? 20 : 6, 0.3);
				});
				Sfx.burst(level, at.add(look.scale(2)).add(0, 1.4, 0), ParticleTypes.END_ROD, 24, 0.5);
				Acts.sound(player, "block.sculk_sensor.clicking", 1.6, 1.9);
			})), DAMAGE, 84, INTELLIGENCE, 224);

		kit.tool(ItemKind.PICKAXE, "loupe_pick", "Loupe Pick", "A picker's pick with a loupe set in the head. It is for looking at what you hit.",
			Kit.click("Develop", 30, 20, "Holds the loupe to the rock. The eight nearest ores of this world within sixteen blocks flash white where they lie, once now and again two seconds later.", player -> {
				ServerLevel level = player.level();
				Set<Block> ores = new HashSet<>();
				ores().forEach(ore -> ores.add(Blk.of("cc:" + ore.blockId()).getBlock()));
				BlockPos mid = player.blockPosition();
				List<BlockPos> found = new ArrayList<>();
				for (BlockPos each : BlockPos.betweenClosed(mid.offset(-16, -16, -16), mid.offset(16, 16, 16))) {
					if (ores.contains(level.getBlockState(each).getBlock())) {
						found.add(each.immutable());
					}
				}
				found.sort((a, b) -> Double.compare(a.distSqr(mid), b.distSqr(mid)));
				for (int i = 0; i < Math.min(8, found.size()); i++) {
					Vec3 centre = Vec3.atCenterOf(found.get(i));
					for (int pass = 0; pass < 2; pass++) {
						Tasks.later(pass * 40 + i * 2, () -> {
							Sfx.burst(level, centre, ParticleTypes.END_ROD, 10, 0.08);
							Acts.sound(level, centre, "block.amethyst_block.resonate", 0.8, 1.6);
						});
					}
				}
			}));
		kit.tool(ItemKind.TOOL_AXE, "cropping_axe", "Cropping Axe", "Trims a log to the edge of the frame and not a hair over.", null, STRENGTH, 12);
		kit.tool(ItemKind.SHOVEL, "tray_spade", "Tray Spade", "For lifting things out of the bath without leaving a mark on them.", null, DEFENSE, 14);
		kit.tool(ItemKind.HOE, "clip_rake", "Clip Rake", "Furrows in rows of pegs. What it plants hangs there to dry.", null, HEALTH, 22);
		kit.tool(ItemKind.FISHING_ROD, "film_rod", "Film Rod", "The line is a strip of negative. Whatever bites comes up already developed.", null, INTELLIGENCE, 20);

		kit.charm("lens_cap", "Lens Cap", Items.INK_SAC, "It goes on when the picture is taken. It stays on after.",
			"Bright light does not burn you. It still draws things out of the white.", player -> CAPPED.put(player.getUUID(), Tasks.tick()), HEALTH, 30, DEFENSE, 10);
		kit.charm("grey_card", "Grey Card", Items.FLINT, "Eighteen percent grey. It is what everything averages out to, given time.",
			"In the dark you mend 2% of your health every five seconds.", player -> {
				if (dark(player) && Acts.every(player, "grey_card", 10)) {
					Acts.heal(player, 0.02);
				}
			}, HEALTH, 40, STRENGTH, 15);
		kit.food("stop_bath", "Stop Bath", Items.HONEY_BOTTLE, "Clear and sharp. It stops whatever was happening.", "Drink",
			"Puts you out if you are on fire. Clears what the light has done to you and gives 60 more Defense and 20 more Speed for 25 seconds.", 40, player -> {
				EXPOSURE.remove(player.getUUID());
				player.clearFire();
				act.buff(player, "stop_bath", 25, DEFENSE, 60, SPEED, 20);
			}, "minecraft:glass_bottle", 1, "minecraft:bone_meal", 1);
		kit.food("proof_roll", "Proof Roll", Items.DRIED_KELP, "A print rolled up and left to cure. It is mostly paper and it is not bad.", "Eat",
			"Heals 25% of your health and gives 60 more Intelligence for 20 seconds.", 25, player -> {
				Acts.heal(player, 0.25);
				act.buff(player, "proof_roll", 20, INTELLIGENCE, 60);
			}, "minecraft:paper", 2, "minecraft:ink_sac", 1);
		kit.odd("umbra_lamp", "Umbra Lamp", Items.COAL, "The lamp gives off dark. Nobody has asked what it is burning.",
			Kit.click("Shed Shadow", 0, 40, "Sets a shadow nine blocks wide where you stand for 25 seconds. Inside it you count as in the dark and the creatures of this world lose track of whoever is more than three blocks from them.", player -> {
				ServerLevel level = player.level();
				Vec3 at = player.position();
				UMBRAS.add(new Umbra(level, at, 9, Tasks.tick() + 500));
				Telegraph.circle(level, at, 9, 100, SHADE);
				Tasks.Handle ink = Tasks.every(10, () -> Sfx.circle(level, at.add(0, 0.2, 0), 9, ParticleTypes.SQUID_INK, 18));
				Tasks.later(500, ink::cancel);
				Acts.sound(player, "block.sculk_sensor.clicking", 1, 0.5);
			}));

		creatures(kit);
		site("negative_darkroom", "The Darkroom", 4, "negative_afterimage", "negative_afterimage", "negative_strobe");
		site("negative_drying_line", "The Drying Line", 3, "negative_strobe", "negative_afterimage", "negative_afterimage");
		site("negative_studio", "The Studio", 3, "negative_strobe", "negative_strobe", "negative_afterimage");
		kit.loot("negative_darkroom", Loot.drop("minecraft:paper", 3, 8, 0.7), Loot.drop("stop_bath", 1, 3, 0.6), Loot.rare("lens_cap", 0.02));
		kit.loot("negative_drying_line", Loot.drop("minecraft:paper", 4, 12, 0.8), Loot.drop("division_scrap", 1, 3, 0.4), Loot.drop("proof_roll", 1, 2, 0.5), Loot.rare("grey_card", 0.02));
		kit.loot("negative_studio", Loot.drop("minecraft:iron_ingot", 3, 9, 0.6), Loot.drop("minecraft:amethyst_shard", 2, 8, 0.6), Loot.rare("umbra_lamp", 0.01));
		kit.loot("negative_light_table", Loot.drop("minecraft:gold_ingot", 4, 12, 0.6), Loot.drop("stop_bath", 2, 4, 0.8));
	}

	private void creatures(Kit kit) {
		afterimage = kit.creature(MobType.define("negative_afterimage", EntityTypes.ZOMBIE).name("Afterimage").hp(30).speed(1.1).every(10, mob -> {
			// It goes where the light is. Somebody in the dark has no picture on them to follow.
			if (mob.getTarget() instanceof ServerPlayer player && dark(player) && player.distanceToSqr(mob) > 36) {
				mob.setTarget(null);
			}
		}), Look.suit("negative_afterimage").withHead());
		strobe = kit.creature(MobType.define("negative_strobe", EntityTypes.STRAY).name("Strobe").hp(24).equip(EquipmentSlot.MAINHAND, "minecraft:bow").every(70, mob -> {
			// It fires whenever it can see somebody lit and flashes the spot where they stand.
			if (mob.getTarget() instanceof ServerPlayer player) {
				if (dark(player) && player.distanceToSqr(mob) > 36) {
					mob.setTarget(null);
					return;
				}
				if (player.distanceToSqr(mob) < 576) {
					Vec3 at = player.position();
					Telegraph.circle((ServerLevel) mob.level(), at, 3.5, 24, FLASH).onFire(() -> {
						if (player.isAlive() && player.position().distanceTo(at) <= 3.5) {
							Damage.deal(player, mob, Hit.mob(Vitals.maxHp(player) * 0.08).knockback(0));
							Acts.effect(player, MobEffects.BLINDNESS, 2, 1);
						}
					});
					Acts.sound(mob, "block.sculk_sensor.clicking", 1.2, 1.6);
				}
			}
		}), Look.suit("negative_strobe").withHead());
		MobType sitter = kit.creature(MobType.define("negative_sitter", EntityTypes.VINDICATOR).name("The Sitter").hp(46).speed(1.1).scale(1.15)
			.equip(EquipmentSlot.MAINHAND, "minecraft:iron_axe").every(50, mob -> {
				// It takes a picture of somebody. Whoever is still standing there when it is done is the picture.
				if (mob.getTarget() instanceof ServerPlayer player && player.distanceToSqr(mob) > 25 && player.distanceToSqr(mob) < 900) {
					Vec3 at = player.position();
					Telegraph.circle((ServerLevel) mob.level(), at, 1.8, 30, SHADE).onFire(() -> {
						if (player.isAlive() && player.position().distanceTo(at) < 0.9) {
							Damage.deal(player, mob, Hit.mob(Vitals.maxHp(player) * 0.15).knockback(0));
							Acts.effect(player, MobEffects.SLOWNESS, 3, 2);
						}
					});
					Acts.sound(mob, "block.sculk_sensor.clicking", 1.2, 0.7);
					Txt.actionBar(player, "&7Hold still.");
				}
			}), Look.suit("negative_sitter").withHead());
		local(afterimage, 6);
		local(strobe, 4);
		hunter(sitter);
		body = kit.creature(CopyBoss.body("negative_undeveloped", "The Undeveloped", EntityTypes.ZOMBIE, 2.8), null);
	}

	@Override
	public CopyBoss boss(ServerLevel level, Vec3 centre, int participants) {
		return new Undeveloped(this, level, centre, participants);
	}

	/**
	 * The Undeveloped: a plate in a view camera with nothing on it. Whatever it shows has just been lit and is different every time:
	 * a mouth, a wall, a crowd or a hand. It can flash the whole floor at once and hurts whoever is looking, it takes a second
	 * picture on top of the first where somebody stood, and it deals out the floor as a contact sheet and then deals the negative.
	 */
	private static final class Undeveloped extends CopyBoss {
		Undeveloped(Copy copy, ServerLevel level, Vec3 centre, int participants) {
			super(copy, body, level, centre, participants, rare("umbra_lamp", 0.08), rare("lens_cap", 0.04));
			basicAttack(pct(11), 1.7);
			move(develop(), 1.8, 12);
			move(flash(), 1.9, 15);
			move(afterimage(), 1.5, 11);
			move(contactSheet(), 1.7, 14);
			move(circles("Dust", SHADE, 2.6, 16, Blk.of("black_concrete"), target -> everyone()), 1.4, 9);
			phase(0.6, () -> {
				say("&7The plate has a face on it now. It is nobody.");
				call(afterimage, 2, 9);
			});
			phase(0.3, () -> {
				say("&fThe light is on the plate and the plate is not holding it.");
				call(strobe, 2, 9);
			});
		}

		/** It is lit and shows something, and what it shows is picked then. */
		private Move develop() {
			return Move.of("Develop", (fight, target, windup) -> {
				int form = boss().getRandom().nextInt(4);
				Vec3 at = boss().position();
				Vec3 way = com.civilcraft.slayer.Kit.flat(target.position().subtract(at));
				Vec3 side = new Vec3(-way.z, 0, way.x);
				say(new String[] {"&7The plate shows a mouth.", "&7The plate shows a wall.", "&7The plate shows a crowd.", "&7The plate shows a hand."}[form]);
				Acts.sound(boss(), "block.sculk_sensor.clicking", 2, 0.8);
				Sfx.burst(level(), at.add(0, 6, 0), ParticleTypes.END_ROD, 40, 0.5);
				switch (form) {
					case 0 -> {
						Telegraph mark = Telegraph.cone(level(), at, way, 50, 26, windup, FLASH);
						fight.mark(mark, () -> fight.hit(mark, pct(30), 1.0, at));
					}
					case 1 -> {
						for (int i = 0; i < 2; i++) {
							Vec3 mid = at.add(way.scale(9 + i * 9));
							Telegraph mark = Telegraph.line(level(), mid.subtract(side.scale(18)), mid.add(side.scale(18)), 4, windup + i * 22, FLASH);
							fight.mark(mark, () -> fight.hit(mark, pct(22), 0.8, mid));
						}
					}
					case 2 -> {
						call(afterimage, 3, 8);
						Telegraph mark = Telegraph.circle(level(), at, 7, windup, FLASH);
						fight.mark(mark, () -> fight.hit(mark, pct(12), 1.0, at));
					}
					default -> {
						for (int i = -2; i <= 2; i++) {
							double turn = i * 0.38;
							Vec3 dir = new Vec3(way.x * Math.cos(turn) - way.z * Math.sin(turn), 0, way.x * Math.sin(turn) + way.z * Math.cos(turn));
							Telegraph mark = Telegraph.line(level(), at, at.add(dir.scale(28)), 2.4, windup, FLASH);
							fight.mark(mark, () -> fight.hit(mark, pct(17), 0.7, at));
						}
					}
				}
			});
		}

		/** Everything on the floor is flashed at once. Whoever is looking at the plate takes all of it and is blinded. */
		private Move flash() {
			return Move.of("Flash", (fight, target, windup) -> {
				Vec3 eye = boss().position().add(0, 9, 0);
				say("&fLook away.");
				Telegraph mark = Telegraph.circle(level(), boss().position(), 32, windup, FLASH);
				fight.mark(mark, () -> {
					for (ServerPlayer player : fight.present()) {
						Vec3 to = eye.subtract(player.getEyePosition()).normalize();
						boolean facing = player.getLookAngle().dot(to) > 0.25;
						Damage.deal(player, boss(), Hit.mob(pct(facing ? 38 : 7)).knockback(0));
						if (facing) {
							Acts.effect(player, MobEffects.BLINDNESS, 3, 1);
						}
					}
					Sfx.burst(level(), eye, ParticleTypes.END_ROD, 120, 1.4);
					Acts.sound(boss(), "block.bell.resonate", 3, 1.8);
				});
			});
		}

		/** Where somebody stood is marked and fired. Then wherever they went is marked and fired, on top of the first. */
		private Move afterimage() {
			return Move.of("Second Exposure", (fight, target, windup) -> {
				for (ServerPlayer player : fight.present()) {
					Vec3 first = player.position();
					Telegraph one = Telegraph.circle(level(), first, 3.6, windup, FLASH);
					fight.mark(one, () -> fight.hit(one, pct(16), 0.6, first));
					fight.after(windup, () -> {
						Vec3 second = player.position();
						Telegraph two = Telegraph.circle(level(), second, 3.6, 26, SHADE);
						fight.mark(two, () -> fight.hit(two, pct(16), 0.6, second));
					});
				}
			});
		}

		/** The floor is dealt as nine frames. Some are lit first, and then the negative of the sheet is lit. */
		private Move contactSheet() {
			return Move.of("Contact Sheet", (fight, target, windup) -> {
				Vec3 mid = centre();
				List<Integer> cells = new ArrayList<>(List.of(0, 1, 2, 3, 4, 5, 6, 7, 8));
				Collections.shuffle(cells, new java.util.Random(boss().getRandom().nextLong()));
				Set<Integer> lit = new HashSet<>(cells.subList(0, 5));
				for (int wave = 0; wave < 2; wave++) {
					for (int i = 0; i < 9; i++) {
						if (lit.contains(i) != (wave == 0)) {
							continue;
						}
						Vec3 at = mid.add((i % 3 - 1) * 14, 0, (i / 3 - 1) * 14);
						Telegraph mark = Telegraph.circle(level(), at, 6.4, windup + wave * 34, wave == 0 ? FLASH : SHADE);
						fight.mark(mark, () -> fight.hit(mark, pct(21), 0.5, at));
					}
				}
			});
		}

		@Override
		protected void dress() {
			hideBody(boss());
			BlockState white = Blk.of("white_concrete"), dark = Blk.of("black_concrete"), pale = Blk.of("light_gray_concrete"), core = Blk.of("sea_lantern"),
				iron = Blk.of("iron_block"), cloth = Blk.of("black_wool"), glass = Blk.of("light_gray_stained_glass");
			Body camera = Body.on(boss())
				.block(dark, 0, 0.15, 0, 4.6f, 0.3f, 4.6f).block(iron, 0, 0.5, 0, 1.4f, 0.4f, 1.4f)
				.block(dark, -1.7, 2.9, -1.2, 0.5f, 5.4f, 0.5f).block(dark, 1.7, 2.9, -1.2, 0.5f, 5.4f, 0.5f).block(dark, 0, 2.9, 1.9, 0.5f, 5.4f, 0.5f)
				.block(iron, 0, 5.8, 0, 2.2f, 0.7f, 2.2f)
				.block(dark, 0, 10.8, 0, 7.2f, 9.6f, 0.8f).block(white, 0, 10.8, 0.45, 5.8f, 7.8f, 0.4f).block(core, 0, 10.8, 0.2, 5.2f, 7.2f, 0.2f)
				.block(iron, 0, 15.3, 0.1, 7.4f, 0.3f, 1.0f).block(iron, 0, 6.3, 0.1, 7.4f, 0.3f, 1.0f)
				.block(dark, 0, 10.8, -1.4, 5.2f, 6.4f, 0.9f).block(pale, 0, 10.8, -2.2, 4.4f, 5.6f, 0.9f).block(dark, 0, 10.8, -3.0, 3.8f, 4.8f, 0.9f)
				.block(glass, 0, 10.8, -3.6, 3.0f, 4.0f, 0.3f)
				.block(cloth, 0, 15.8, -1.8, 6.4f, 0.5f, 4.4f).block(cloth, 0, 13.9, -4.2, 6.2f, 3.6f, 0.5f);
			camera.start();
			onCleanup(camera::stop);
		}
	}
}
