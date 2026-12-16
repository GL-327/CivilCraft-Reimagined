package com.civilcraft.world.copies.kinds;

import static com.civilcraft.stats.Stat.*;

import com.civilcraft.core.Tasks;
import com.civilcraft.core.text.Txt;
import com.civilcraft.items.ItemKind;
import com.civilcraft.items.ability.gather.FarmAbilities;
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
import com.civilcraft.world.copies.DeepOre;
import com.civilcraft.world.copies.Kit;
import com.civilcraft.world.copies.land.Column;
import com.civilcraft.world.copies.land.Dresser;
import com.civilcraft.world.copies.land.Ground;
import com.civilcraft.world.copies.land.Land;
import com.civilcraft.world.copies.land.Noise;
import com.civilcraft.world.ore.VoidOre;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.protocol.game.ClientboundSetEntityMotionPacket;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.LightLayer;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

/**
 * Copy 74, Nursery. A playroom seen from the height of a toy. Crayon lawns drawn in strokes, mountains of stacked painted blocks, a rug
 * with a road on it and a floor of boards with the legs of furniture standing out of it like towers and a bed for a horizon. At
 * night something puts away whatever is left in the open and in the dark. Light and a roof both keep it off.
 */
public final class Nursery extends Copy {
	private static final String[] PARTS = {"crayon_lawn", "block_ranges", "rug_road", "floorboards"};
	private static final int TIN = 0xC4D0D8;
	private static final int WAX = 0xE8B040;
	private static final int NOTE = 0xF2D86A;
	private static final int HAND = 0x8A6A52;
	private static final int STUFF = 0xF4EBD8;
	private static final int SAFE = 0x7CC868;
	private static final int BOX = 0xB8905A;
	private static final Map<UUID, Long> TIDY = new HashMap<>();
	private static final Map<UUID, Long> WARNED = new HashMap<>();
	private static final Map<UUID, Vec3> LAST = new HashMap<>();
	private static final Map<UUID, Integer> STILL = new HashMap<>();
	private static final Set<UUID> WOUND = new HashSet<>();
	private static MobType stuffed;
	private static MobType drummer;
	private static MobType body;

	public Nursery() {
		super("74", "Nursery", -66, 0xF0C878);
	}

	private static boolean night(ServerLevel level) {
		return FarmAbilities.isNight(level.getOverworldClockTime());
	}

	private static Vec3 way(ServerPlayer player) {
		Vec3 flat = com.civilcraft.slayer.Kit.flat(player.getLookAngle());
		return flat.lengthSqr() < 1e-4 ? new Vec3(0, 0, 1) : flat.normalize();
	}

	@Override
	public String arrival() {
		return "Reading: low. Everything is very large. Somewhere a lamp is still on and somebody has gone to bed.";
	}

	@Override
	public List<String> biomes() {
		return List.of(PARTS);
	}

	@Override
	public List<String> rock() {
		return List.of("cc:floorboard", "cc:block_paint", "cc:rug_weave");
	}

	@Override
	public String bossPlace() {
		return "nursery_playroom_rug";
	}

	@Override
	public Land land(long seed, Ground original) {
		return new Floor(seed);
	}

	/** After dark it puts things away: whoever is out in the open and not near a light gets a hand brought down on them. */
	@Override
	public void breathe(ServerPlayer player, ServerLevel level) {
		if (!night(level) || player.isSpectator()) {
			return;
		}
		BlockPos at = player.blockPosition();
		if (!level.canSeeSky(at) || level.getBrightness(LightLayer.BLOCK, at) >= 8) {
			return;
		}
		UUID id = player.getUUID();
		long night = level.getOverworldClockTime() / 24_000;
		Long was = WARNED.put(id, night);
		if (was == null || was != night) {
			player.sendSystemMessage(Txt.of("&7The lamp is out. Something is putting things away. Stay lit or stay under something."));
		}
		long now = Tasks.tick();
		if (now < TIDY.getOrDefault(id, 0L)) {
			return;
		}
		TIDY.put(id, now + 200 + level.getRandom().nextInt(160));
		Vec3 spot = player.position();
		Telegraph.circle(level, spot, 3.4, 34, HAND).onFire(() -> {
			for (ServerPlayer each : level.players()) {
				Vec3 off = each.position().subtract(spot);
				if (!each.isSpectator() && Math.hypot(off.x, off.z) <= 3.4 && Math.abs(off.y) < 4) {
					Damage.deal(each, null, Hit.mob(Vitals.maxHp(each) * 0.22).knockback(0));
					each.setDeltaMovement(0, 0.9, 0);
					each.connection.send(new ClientboundSetEntityMotionPacket(each));
				}
			}
			Sfx.burst(level, spot.add(0, 0.3, 0), ParticleTypes.CLOUD, 20, 0.6);
			Acts.sound(level, spot, "block.chest.close", 1.4, 0.6);
		});
	}

	/**
	 * Four kinds of ground in cells about 240 blocks across. Lawns are rolling and drawn in diagonal strokes. Ranges are mountains
	 * of 12 block cubes stacked in steps of six, each cube a colour of its own. Rugs are flat, woven in diamonds, with a road wound
	 * across them. Floors are boards, and in places a bed stands over them with its legs in the boards and a dark gap underneath.
	 */
	private static final class Floor extends Land {
		private static final int BASE = 72;
		private static final int CUBE = 12;
		private static final int FRAME = 14;
		private final double roadCos, roadSin;
		private final BlockState turf = b("cc:crayon_turf"), paint = b("cc:block_paint"), weave = b("cc:rug_weave"), board = b("cc:floorboard"), bedrock = b("bedrock"),
			greenWool = b("green_wool"), limeWool = b("lime_wool"), white = b("white_wool"), grayRoad = b("gray_concrete"), yellowRoad = b("yellow_concrete"),
			kerbA = b("white_concrete"), kerbB = b("light_gray_concrete"), oak = b("oak_planks"), birch = b("birch_planks"), spruce = b("spruce_planks"),
			darkOak = b("dark_oak_planks"), glassBlue = b("light_blue_stained_glass"), glassPink = b("pink_stained_glass"), black = b("black_concrete"),
			grayWool = b("gray_wool"), lightGrayWool = b("light_gray_wool"), brownWool = b("brown_wool"), pinkWool = b("pink_wool"), stuffing = b("white_wool"),
			drawerFloor = b("brown_wool"), air = b("air"), ring = b("stripped_spruce_log[axis=y]"), yellowC = b("yellow_concrete"), redC = b("red_concrete"), blueC = b("blue_concrete");
		private final BlockState[] paints = {b("red_concrete"), b("yellow_concrete"), b("blue_concrete"), b("lime_concrete"), b("orange_concrete")};
		private final BlockState[] rugWool = {b("red_wool"), b("orange_wool"), b("white_wool"), b("blue_wool")};
		private final BlockState[] quilt = {b("red_wool"), b("white_wool"), b("blue_wool"), b("yellow_wool")};
		private final BlockState[] crayons = {b("red_concrete"), b("blue_concrete"), b("yellow_concrete"), b("lime_concrete"), b("orange_concrete"), b("purple_concrete"), b("pink_concrete")};
		private final BlockState[] strokes;

		Floor(long seed) {
			super(seed);
			double a = Noise.unit(Noise.hash(seed, 74, 1)) * Math.PI * 2;
			roadCos = Math.cos(a);
			roadSin = Math.sin(a);
			strokes = new BlockState[] {greenWool, greenWool, turf, turf, limeWool, turf};
		}

		@Override
		public int seaLevel() {
			return 30;
		}

		/** Everything one column needs to know about the ground there. */
		private final class Here {
			int kind;
			double blend;
			double edge;
			double h;
			int tier;
			int tint;
			boolean groove;
			boolean road;
			boolean dash;
			boolean kerb;
			double along;
			int bedPart;
			int bedTop;
			double dx, dz;
			boolean pillow;

			Here(int x, int z) {
				Noise.Cell cell = Noise.cell(seed ^ 1, x, z, 240);
				kind = (int) (cell.roll(1) * 4);
				blend = Noise.step(2, 40, cell.edge());
				edge = cell.edge();
				double base = BASE + 6 * Noise.layers(seed ^ 2, x, z, 300, 3);
				double own;
				switch (kind) {
					case 0 -> own = base + 4 + 20 * Noise.layers(seed ^ 3, x, z, 90, 3);
					case 1 -> {
						int cx = Math.floorDiv(x, CUBE), cz = Math.floorDiv(z, CUBE);
						double mx = cx * CUBE + CUBE / 2.0, mz = cz * CUBE + CUBE / 2.0;
						double env = Noise.ridge(seed ^ 11, mx, mz, 170);
						double raw = 110 * Math.pow(env, 1.8) + 14 * Noise.at(seed ^ 12, mx, mz, 40);
						double roll = Noise.unit(Noise.hash(seed ^ 13, cx, cz));
						tier = Math.max(0, (int) Math.floor(Math.max(0, raw) / 6) - (roll < 0.2 ? 1 : 0) + (roll > 0.92 ? 1 : 0));
						tint = (int) (Noise.unit(Noise.hash(seed ^ 14, cx, cz)) * 5);
						int lx = Math.floorMod(x, CUBE), lz = Math.floorMod(z, CUBE);
						groove = tier > 0 && (lx == 0 || lx == CUBE - 1 || lz == 0 || lz == CUBE - 1);
						own = BASE + 2 + tier * 6 - (groove ? 1 : 0);
					}
					case 2 -> {
						own = BASE + 3;
						if (blend > 0.85) {
							double u = x * roadCos + z * roadSin, v = -x * roadSin + z * roadCos;
							double d = Math.abs(v - (36 * Math.sin(u / 70) + 14 * Math.sin(u / 27 + 1)));
							along = u;
							if (d < 5) {
								road = true;
								dash = d < 0.7 && Math.floorMod((int) Math.floor(u), 10) < 5;
							} else if (d < 6.2) {
								kerb = true;
							}
						}
					}
					default -> own = BASE + 1 + 1.5 * Noise.layers(seed ^ 5, x, z, 60, 2);
				}
				h = Noise.mix(base, own, blend);
				Noise.Cell bc = Noise.cell(seed ^ 22, x, z, 360);
				dx = x - bc.x();
				dz = z - bc.z();
				if (Math.abs(dx) <= 31 && Math.abs(dz) <= 17 && bc.roll(1) < 0.7 && biome((int) Math.round(bc.x()), (int) Math.round(bc.z())) == 3) {
					kind = 3;
					double ax = Math.abs(dx), az = Math.abs(dz);
					if (dx <= -28) {
						bedPart = 2;
						bedTop = BASE + 40 + (az > 14 ? 6 : 0) + (Math.floorMod((int) Math.floor(az), 6) == 0 ? 2 : 0);
					} else if (dx >= 28) {
						bedPart = 3;
						bedTop = BASE + 26 + (az > 14 ? 2 : 0);
					} else if (ax <= 27 && az <= 16) {
						bedPart = ax >= 24 && az >= 13 ? 4 : 1;
						bedTop = BASE + FRAME + 4;
						pillow = bedPart == 1 && dx >= -25 && dx <= -16 && az >= 2 && az <= 13;
						if (pillow) {
							bedTop += 3;
						}
					}
				}
			}

			int top() {
				if (bedPart > 0) {
					return bedTop;
				}
				return (int) Math.round(h) - (road ? 1 : 0);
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
			int floor = h.bedPart > 0 ? BASE : top;
			c.set(c.minY, bedrock);
			c.fill(c.minY + 1, floor, board);
			// Pockets of stuffing, and now and then a drawer: a box of air with a wool floor, shut in the stone.
			for (int y = floor - 12; y > c.minY + 4; y -= 3) {
				if (Noise.at(seed ^ 33, c.x, y, c.z, 16) > 0.58) {
					c.fill(y, y + 2, stuffing);
				}
			}
			int lx = Math.floorMod(c.x, 34), lz = Math.floorMod(c.z, 34);
			if (lx >= 6 && lx <= 27 && lz >= 8 && lz <= 25) {
				int cx = Math.floorDiv(c.x, 34), cz = Math.floorDiv(c.z, 34);
				for (int row = 0; row < 9; row++) {
					int y0 = -50 + row * 20;
					if (y0 + 9 < floor - 8 && Noise.unit(Noise.hash(seed ^ 41, cx * 16L + row, cz)) < 0.14) {
						c.fill(y0, y0 + 7, air);
						c.set(y0 - 1, drawerFloor);
					}
				}
			}
			for (int y = -48; y < floor - 8; y += 4) {
				double a = Noise.at(seed ^ 31, c.x, y, c.z, 36), b = Noise.at(seed ^ 32, c.x, y, c.z, 36);
				if (Math.abs(a) < 0.05 && Math.abs(b) < 0.05) {
					c.fill(y, y + 2, air);
				}
			}
			if (h.bedPart > 0) {
				bedColumn(c, h);
				return;
			}
			switch (h.kind) {
				case 0 -> {
					c.fill(top - 2, top - 1, turf);
					int stroke = Math.floorMod((int) Math.floor(c.x * 0.7 + c.z * 0.7 + 6 * Noise.at(seed ^ 4, c.x, c.z, 14)), 6);
					c.set(top, strokes[stroke]);
				}
				case 1 -> {
					for (int y = top - 26; y <= top; y++) {
						c.set(y, h.groove && y == top ? paint : paints[Math.floorMod(h.tint + Math.floorDiv(y, 6), 5)]);
					}
				}
				case 2 -> {
					c.fill(top - 3, top - 1, weave);
					if (h.road) {
						c.set(top, h.dash ? yellowRoad : grayRoad);
					} else if (h.kerb) {
						c.set(top, Math.floorMod((int) Math.floor(h.along / 3), 2) == 0 ? kerbA : kerbB);
					} else if (h.edge < 2.5) {
						c.set(top, rugWool[2]);
					} else if (h.edge < 9) {
						c.set(top, rugWool[h.edge < 5.5 ? 3 : 2]);
					} else {
						int a = Math.abs(Math.floorMod(c.x, 24) - 12), b = Math.abs(Math.floorMod(c.z, 24) - 12);
						c.set(top, rugWool[(a + b) / 4 % 3]);
					}
				}
				default -> {
					c.fill(top - 3, top - 1, board);
					int row = Math.floorDiv(c.z, 6);
					c.set(top, Math.floorMod(c.z, 6) == 0 ? spruce : Math.floorMod(row, 3) == 0 ? oak : Math.floorMod(row, 3) == 1 ? board : birch);
				}
			}
		}

		/** A bed over the boards: legs at the corners, a frame, a quilt, pillows, and a headboard and footboard that stand a long way up. */
		private void bedColumn(Column c, Here h) {
			switch (h.bedPart) {
				case 2 -> c.fill(BASE + 1, h.bedTop, Math.floorMod((int) h.dz, 3) == 0 ? spruce : darkOak);
				case 3 -> c.fill(BASE + 1, h.bedTop, darkOak);
				case 4 -> c.fill(BASE + 1, h.bedTop, spruce);
				default -> {
					c.fill(BASE + FRAME, BASE + FRAME + 1, birch);
					c.fill(BASE + FRAME + 2, h.bedTop - 1, white);
					int sx = Math.floorDiv((int) Math.floor(h.dx) + 60, 6), sz = Math.floorDiv((int) Math.floor(h.dz) + 40, 6);
					if (h.pillow) {
						c.set(h.bedTop, white);
					} else {
						c.set(h.bedTop, quilt[Math.floorMod(sx + sz * 2, 4)]);
					}
				}
			}
		}

		/** A road's position and whether a spot is on it, for the things that drive about on it. */
		private Here at(int x, int z) {
			return new Here(x, z);
		}

		private void cube(Dresser d, int x, int y, int z, int s, BlockState colour) {
			for (int dx = 0; dx < s; dx++) {
				for (int dy = -4; dy < s; dy++) {
					for (int dz = 0; dz < s; dz++) {
						d.set(x + dx, y + dy, z + dz, colour);
					}
				}
			}
		}

		/** A toy block with a face painted on one side, a mark on two more and a letter's worth of nothing on the last. */
		private void toyBlock(Dresser d, int x, int y, int z, int s, BlockState colour, boolean faces) {
			cube(d, x, y, z, s, colour);
			if (!faces) {
				return;
			}
			int m = s / 2;
			int front = z + s;
			d.set(x + m - 2, y + s - 3, front, black);
			d.set(x + m + 1, y + s - 3, front, black);
			d.set(x + m - 2, y + 2, front, black);
			d.set(x + m + 1, y + 2, front, black);
			d.set(x + m - 1, y + 1, front, black);
			d.set(x + m, y + 1, front, black);
			d.set(x + m - 3, y + s - 5, front, pinkWool);
			d.set(x + m + 2, y + s - 5, front, pinkWool);
			for (int i = -2; i <= 2; i++) {
				d.set(x - 1, y + m + i, z + m, kerbA);
				d.set(x + m + i, y + s, z + m, kerbA);
			}
			d.set(x + s, y + m, z + m, kerbA);
		}

		private void ball(Dresser d, int cx, int cy, int cz, int r) {
			for (int dx = -r; dx <= r; dx++) {
				for (int dy = -r; dy <= r; dy++) {
					for (int dz = -r; dz <= r; dz++) {
						double dd = Math.sqrt(dx * dx + dy * dy + dz * dz);
						if (dd > r + 0.3) {
							continue;
						}
						int seg = (int) Math.floor((Math.atan2(dz, dx) + Math.PI) / (Math.PI * 2 / 6));
						d.set(cx + dx, cy + dy, cz + dz, dy > r * 0.7 ? blueC : seg % 2 == 0 ? redC : kerbA);
					}
				}
			}
		}

		private void car(Dresser d, int x, int y, int z, boolean alongX, BlockState colour) {
			for (int i = 0; i < 5; i++) {
				for (int j = 0; j < 3; j++) {
					int px = alongX ? x + i : x + j, pz = alongX ? z + j : z + i;
					d.set(px, y, pz, colour);
					if (i >= 1 && i <= 3) {
						d.set(px, y + 1, pz, j == 1 && i == 2 ? colour : glassBlue);
						d.set(px, y + 2, pz, colour);
					}
				}
			}
			for (int i : new int[] {0, 4}) {
				for (int j : new int[] {-1, 3}) {
					d.set(alongX ? x + i : x + j, y - 1 + 1, alongX ? z + j : z + i, black);
				}
			}
			d.set(alongX ? x + 4 : x, y + 1, alongX ? z : z + 4, yellowC);
			d.set(alongX ? x + 4 : x + 2, y + 1, alongX ? z + 2 : z + 4, yellowC);
		}

		private void leg(Dresser d, int x, int y, int z, int w, int height) {
			for (int dy = -3; dy < height; dy++) {
				BlockState s = Math.floorMod(dy, 14) == 13 || dy == 0 ? ring : spruce;
				for (int dx = 0; dx < w; dx++) {
					for (int dz = 0; dz < w; dz++) {
						d.set(x + dx, y + dy, z + dz, s);
					}
				}
			}
		}

		@Override
		public void dress(Dresser d) {
			// Lawns: blades of crayon, flowers and trees drawn flat, and crayons stood up and left lying.
			d.scatter(14, 0, (x, y, z) -> {
				BlockState g = d.random.nextInt(3) == 0 ? limeWool : greenWool;
				d.spike(x, y, z, 0.6, d.range(4, 11), d.range(-2.0, 2.0), d.range(-2.0, 2.0), g);
			});
			d.scatter(1.6, 0, (x, y, z) -> {
				int stem = d.range(5, 9);
				d.post(x, y, z, stem, greenWool);
				boolean across = d.random.nextBoolean();
				BlockState petals = paints()[d.random.nextInt(5)];
				d.blob(x, y + stem + 2, z, across ? 3.2 : 0.8, 3.2, across ? 0.8 : 3.2, 0.1, false, petals);
				d.blob(x, y + stem + 2, z, across ? 1.4 : 1.0, 1.4, across ? 1.0 : 1.4, 0, false, yellowC);
			});
			d.scatter(0.5, 0, (x, y, z) -> {
				int trunk = d.range(8, 15);
				d.post(x, y, z, trunk, brownWool);
				d.blob(x, y + trunk + 3, z, 6.5, 6.5, 0.9, 0.35, false, d.random.nextBoolean() ? greenWool : limeWool);
				d.blob(x, y + trunk + 3, z, 0.9, 6.5, 6.5, 0.35, false, greenWool);
			});
			d.scatter(0.2, 0, (x, y, z) -> {
				BlockState colour = crayons[d.random.nextInt(crayons.length)];
				int h = d.range(14, 36);
				for (int dy = -3; dy < h; dy++) {
					for (int dx = -1; dx <= 1; dx++) {
						for (int dz = -1; dz <= 1; dz++) {
							d.set(x + dx, y + dy, z + dz, dy > h * 0.25 && dy < h * 0.7 ? (dx == 0 && dz == 0 ? colour : kerbA) : colour);
						}
					}
				}
				d.spike(x, y + h, z, 1.5, 6, 0, 0, colour);
			});
			d.scatter(0.25, 0, (x, y, z) -> {
				BlockState colour = crayons[d.random.nextInt(crayons.length)];
				double a = d.range(0.0, Math.PI);
				double len = d.range(10.0, 17.0);
				d.beam(x, y + 1.6, z, x + Math.cos(a) * len, y + 1.6, z + Math.sin(a) * len, 1.7, 1.7, colour);
				d.beam(x + Math.cos(a) * len, y + 1.6, z + Math.sin(a) * len, x + Math.cos(a) * (len + 3), y + 1.6, z + Math.sin(a) * (len + 3), 1.4, 0.3, colour);
			});
			// Ranges: stacks of toy blocks with faces on them, and a ball that was left on a ledge.
			d.scatter(0.35, 1, (x, y, z) -> {
				if (d.land.surface(x, z) > BASE + 60) {
					return;
				}
				BlockState first = paints()[d.random.nextInt(5)];
				toyBlock(d, x, y, z, 8, first, true);
				if (d.random.nextInt(3) > 0) {
					toyBlock(d, x + 1, y + 8, z + 1, 6, paints()[d.random.nextInt(5)], true);
					if (d.random.nextBoolean()) {
						toyBlock(d, x + 2, y + 14, z + 2, 4, paints()[d.random.nextInt(5)], false);
					}
				}
			});
			d.scatter(0.12, 1, (x, y, z) -> ball(d, x, y + 5, z, d.range(4, 6)));
			// Rugs: cars on the road, marbles, tops and blocks.
			d.scatter(4, 2, (x, y, z) -> {
				Here at = at(x, z);
				if (at.road && !at.dash && d.random.nextInt(3) == 0) {
					boolean alongX = Math.abs(roadCos) > 0.7;
					car(d, x, y, z, alongX, paints()[d.random.nextInt(5)]);
				}
			});
			d.scatter(0.3, 2, (x, y, z) -> {
				if (!at(x, z).road) {
					d.blob(x, y + 2, z, 3, 3, 3, 0, false, d.random.nextBoolean() ? glassBlue : glassPink);
				}
			});
			d.scatter(0.3, 2, (x, y, z) -> {
				if (!at(x, z).road) {
					d.post(x, y, z, 6, spruce);
					d.spike(x, y, z, 2.6, 7, 0, 0, redC);
					d.disc(x, y + 7, z, 3.2, false, yellowC);
				}
			});
			d.scatter(0.3, 2, (x, y, z) -> {
				if (!at(x, z).road) {
					toyBlock(d, x, y, z, 5, paints()[d.random.nextInt(5)], false);
				}
			});
			// Floors: tables to walk under, legs of things too large to see, and dust.
			d.scatter(0.1, 3, (x, y, z) -> {
				if (d.land.surface(x, z) > BASE + 6) {
					return;
				}
				for (int[] at : new int[][] {{0, 0}, {11, 0}, {0, 11}, {11, 11}}) {
					leg(d, x + at[0], y, z + at[1], 3, 26);
				}
				for (int dx = -1; dx <= 14; dx++) {
					for (int dz = -1; dz <= 14; dz++) {
						boolean rim = dx < 0 || dz < 0 || dx > 13 || dz > 13;
						d.set(x + dx, y + 26, z + dz, rim ? spruce : oak);
						d.set(x + dx, y + 27, z + dz, rim ? darkOak : birch);
					}
				}
			});
			d.scatter(0.14, 3, (x, y, z) -> {
				if (d.land.surface(x, z) > BASE + 6) {
					return;
				}
				int h = d.range(50, 100);
				leg(d, x, y, z, 4, h);
				if (d.random.nextBoolean()) {
					for (int dx = -2; dx < 9; dx++) {
						for (int dz = -2; dz < 9; dz++) {
							d.set(x + dx, y + h, z + dz, darkOak);
							d.set(x + dx, y + h + 1, z + dz, spruce);
						}
					}
				}
			});
			d.scatter(0.8, 3, (x, y, z) -> {
				if (d.land.surface(x, z) <= BASE + 6) {
					double r = d.range(1.5, 3.2);
					d.blob(x, y + 1, z, r, r * 0.7, r, 0.5, true, d.random.nextBoolean() ? grayWool : lightGrayWool);
				}
			});
		}

		private BlockState[] paints() {
			return paints;
		}
	}

	@Override
	protected void content(Kit kit) {
		Acts act = kit.acts();
		kit.block("crayon_turf", "Crayon Turf", 0.8, 0, "Green, laid on in strokes. It leaves a little on your boots.");
		kit.block("block_paint", "Block Paint", 1.3, 0, "Painted wood with the paint a little proud of it. Somebody was told to stay inside the lines.");
		kit.block("rug_weave", "Rug Weave", 1.0, 0, "Thick wool in a pattern that goes on after you stop looking at it. It is warm to the touch.");
		kit.block("floorboard", "Floorboard", 1.5, 0, "Wide boards with the nails sunk. They give a little underfoot, the way a floor does when someone is on the stairs.");
		kit.ore("waxstone", "Waxstone", 0, 0, 200, 0, Items.HONEYCOMB, "Candle wax that took on the weight of stone. It is warm and it smells of a birthday.");
		kit.ore("buttonite", "Buttonite", 1, -40, 140, 0, Items.LAPIS_LAZULI, "A blue stone with four holes in it. Nobody can say what it was sewn to.");
		DeepOre.take(this, VoidOre.LUMENITE);
		kit.ore("tin_soldier", "Tin Soldier", 3, -64, 40, 3, Items.IRON_NUGGET, "Tin with the paint still on one side. It stands up when you set it down and it does not like to be knocked over.");
		kit.part("button_eye", "Button Eye", Items.CLAY_BALL, "Sewn on once and sewn on again. It looks at you and does not seem to mind, which is worse.");

		kit.armour("windup_guard", "Windup Guard", new String[] {"Shako", "Keyed Tunic", "Striped Trousers", "Parade Boots"}, 0xC0382E, 1.0,
				"A tin soldier painted in a hurry, with a brass key in the back as long as he is. Everything about it is a little too big and very polite.", DEFENSE, 12, HEALTH, 30)
			.two("Painted On. +25 Defense and +40 Health.", DEFENSE, 25, HEALTH, 40)
			.four("Key Turns: after three seconds standing still the key in your back winds. After dark it takes half that. The next hit you land is followed by a second blow for 420.", STRENGTH, 40)
			.always(player -> {
				if (Gear.setForm(player, "windup_guard") <= 0 || !Acts.every(player, "windup_key", 10)) {
					return;
				}
				UUID id = player.getUUID();
				Vec3 now = player.position();
				Vec3 was = LAST.put(id, now);
				int still = was != null && was.distanceToSqr(now) < 0.04 ? STILL.merge(id, 10, Integer::sum) : 0;
				if (still == 0) {
					STILL.remove(id);
				}
				int need = night(player.level()) ? 30 : 60;
				if (still >= need && WOUND.add(id)) {
					Acts.sound(player, "block.note_block.chime", 1.0, 0.6);
					Sfx.burst(player.level(), player.position().add(0, 1.2, 0), ParticleTypes.CRIT, 8, 0.4);
				}
			})
			.on(1, Kit.onHit("Key Turns", 0, "With the whole set worn and the key wound, a hit you land is followed by a second blow for 420.", (player, target) -> {
				if (Gear.setForm(player, "windup_guard") <= 0 || !WOUND.remove(player.getUUID())) {
					return;
				}
				STILL.remove(player.getUUID());
				act.strike(player, target, 420);
				Sfx.burst(player.level(), target.getEyePosition(), ParticleTypes.CRIT, 14, 0.5);
				Acts.sound(player, "block.piston.extend", 1.0, 1.4);
			})).winged().make();

		kit.gear("tin_sabre", "Tin Sabre", ItemKind.SWORD, true, "A parade sword with a key in the pommel. It has never been drawn on anything that was not also made of tin.",
			List.of(Kit.click("Wind-Up Charge", 60, 8, "Winds for half a second then runs flat out. Everything in a 14 block lane is cut for 250 and you are carried most of the way.", player -> {
				ServerLevel level = player.level();
				Vec3 dir = way(player), from = player.position();
				Telegraph.line(level, from, from.add(dir.scale(14)), 1.8, 10, TIN);
				Acts.sound(player, "block.piston.contract", 1.2, 1.6);
				Tasks.later(10, () -> {
					if (!player.isAlive()) {
						return;
					}
					Vec3 start = player.position().add(0, 1, 0), end = start.add(dir.scale(14));
					Gear.along(player, start, end, 1.3).forEach(each -> act.strike(player, each, 250));
					player.setDeltaMovement(dir.x * 2.4, 0.12, dir.z * 2.4);
					player.connection.send(new ClientboundSetEntityMotionPacket(player));
					Beam.fire(level, start, end, new Beam.Options(TIN, 0.2f, 6, true));
					Acts.sound(player, "item.trident.riptide_1", 1, 1.3);
				});
			})), DAMAGE, 210, STRENGTH, 90, CRIT_DAMAGE, 45, SPEED, 10);
		kit.gear("crayon_lance", "Crayon Lance", ItemKind.SPEAR, false, "Wax, as long as a person and still in its paper. The point is worn down to the shape of somebody's whole childhood.",
			List.of(Kit.click("Draw", 55, 9, "Draws a line of wax 18 blocks long where you look. For six seconds anything on it is slowed by half and cut for 70 twice a second.", player -> {
				Vec3 dir = way(player), from = player.position();
				for (int i = 1; i <= 5; i++) {
					Vec3 at = from.add(dir.scale(i * 3.6));
					Tasks.later(i * 2, () -> Acts.patch(player, at, WAX, 2.4, 120, each -> {
						act.strike(player, each, 70);
						Gear.slow(each, 50, 20);
					}));
				}
				Acts.sound(player, "block.wool.break", 1.0, 0.7);
			})), DAMAGE, 182, STRENGTH, 72, ABILITY_DAMAGE, 8);
		kit.gear("popgun_bow", "Popgun Bow", ItemKind.BOW, false, "It fires darts with a rubber cup on the end. They stick to anything and they are very hard to get off.",
			List.of(Kit.onHit("Suction Dart", 0, "A struck enemy has a dart stuck to it on a string tied to you. A second and a half later the string goes tight, drags it to you and cuts it for 150.", (player, target) -> {
				ServerLevel level = player.level();
				Beam.fire(level, player.getEyePosition(), target.getBoundingBox().getCenter(), new Beam.Options(WAX, 0.05f, 30, false));
				Tasks.later(30, () -> {
					if (!target.isAlive() || !player.isAlive()) {
						return;
					}
					act.strike(player, target, 150);
					Vec3 pull = player.position().subtract(target.position());
					if (!Gear.resistsControl(target) && pull.length() > 3) {
						Vec3 n = pull.normalize();
						target.setDeltaMovement(n.x * 1.1, 0.3, n.z * 1.1);
						target.needsSync = true;
					}
					Acts.sound(player, "block.note_block.snare", 1.0, 1.6);
				});
			})), DAMAGE, 170, STRENGTH, 70, CRIT_CHANCE, 10);
		kit.gear("bench_mallet", "Peg Mallet", ItemKind.MACE, false, "For pounding pegs into a bench until they go through. It has opinions about things that stick up.",
			List.of(Kit.click("Whack", 40, 6, "The three nearest enemies within eight blocks are hit one after another for 210, a third of a second apart. Each is knocked flat and slowed for two seconds.", player -> {
				ServerLevel level = player.level();
				List<LivingEntity> near = new ArrayList<>(Gear.nearby(level, player.position(), 8, Gear.enemies(player)));
				near.sort(Comparator.comparingDouble(each -> each.distanceToSqr(player)));
				for (int i = 0; i < Math.min(3, near.size()); i++) {
					LivingEntity each = near.get(i);
					Tasks.later(i * 7, () -> {
						if (!each.isAlive()) {
							return;
						}
						act.strike(player, each, 210);
						Gear.slow(each, 80, 40);
						if (!Gear.resistsControl(each)) {
							each.setDeltaMovement(0, -0.9, 0);
							each.needsSync = true;
						}
						Sfx.burst(level, each.position().add(0, 0.2, 0), ParticleTypes.CLOUD, 10, 0.3);
						Acts.sound(level, each.position(), "block.wood.hit", 1.4, 0.7);
					});
				}
			})), DAMAGE, 236, STRENGTH, 105, DEFENSE, 20);
		kit.gear("music_box_wand", "Music Box Wand", ItemKind.STAFF, false, "A music box on a stick, with a tin dancer who has been turning since before you were born. It plays one tune and the tune is a goodnight.",
			List.of(Kit.click("Lullaby", 75, 14, "Plays a slow tune. Everything within 14 blocks is slowed by 70 percent for four seconds. Then every one still alive wakes with a start and is cut for 400.", player -> {
				ServerLevel level = player.level();
				Vec3 at = player.position();
				List<LivingEntity> sleepers = new ArrayList<>(Gear.nearby(level, at, 14, Gear.enemies(player)));
				sleepers.forEach(each -> Gear.slow(each, 70, 80));
				Telegraph.circle(level, at, 14, 80, NOTE);
				for (int i = 0; i < 5; i++) {
					int n = i;
					Tasks.later(i * 16, () -> Acts.sound(level, at, "block.note_block.harp", 1.2, 0.7 + n * 0.1));
				}
				Tasks.later(80, () -> sleepers.forEach(each -> {
					if (each.isAlive()) {
						act.strike(player, each, 400);
						Sfx.burst(level, each.getEyePosition(), ParticleTypes.NOTE, 6, 0.4);
					}
				}));
			})), DAMAGE, 80, INTELLIGENCE, 230);

		kit.tool(ItemKind.PICKAXE, "winding_pick", "Winding Pick", "A toy pick with a key in the handle. Turn it and it goes at the rock by itself for a while.",
			Kit.click("Wind Up", 30, 22, "Winds the pick. For ten seconds you have 120 more Mining Speed. Then it runs down and you are slow for four.", player -> {
				act.buff(player, "winding_pick", 10, MINING_SPEED, 120);
				Acts.sound(player, "block.note_block.chime", 1.0, 0.5);
				Tasks.later(200, () -> Acts.effect(player, MobEffects.SLOWNESS, 4, 1));
			}));
		kit.tool(ItemKind.TOOL_AXE, "plastic_axe", "Plastic Axe", "It will not cut anything it was not told to.", null, STRENGTH, 12);
		kit.tool(ItemKind.SHOVEL, "pail_spade", "Pail Spade", "It came with a pail. The pail is somewhere else, full of something.", null, DEFENSE, 14);
		kit.tool(ItemKind.HOE, "sandbox_hoe", "Sandbox Hoe", "Rows come out the width of a small hand.", null, HEALTH, 22);
		kit.tool(ItemKind.FISHING_ROD, "thread_rod", "Thread Rod", "The line is a length of thread with a needle at the end. What bites is not always a fish.", null, INTELLIGENCE, 20);

		kit.charm("night_light", "Night-Light", Items.CANDLE, "Left plugged in for years. It makes a small round place where nothing is wrong.",
			"After dark you have 90 more Defense and 20 more Speed.", player -> {
				if (night(player.level())) {
					act.buff(player, "night_light", 1.5, DEFENSE, 90, SPEED, 20);
				}
			}, HEALTH, 30, DEFENSE, 10);
		kit.charm("loose_button", "Loose Button", Items.STRING, "It came off in the last wash. Somebody will be back for it.",
			"Below a third of your health you have 150 more Defense.", player -> {
				if (Vitals.hp(player) < Vitals.maxHp(player) / 3) {
					act.buff(player, "loose_button", 1.5, DEFENSE, 150);
				}
			}, HEALTH, 40, STRENGTH, 15);
		kit.food("crustless_square", "Crustless Square", Items.BREAD, "Cut into a square with the edges taken off. It is how you can tell somebody was fond of you.", "Eat",
			"Heals 35% of your health and gives 60 more Defense for 20 seconds.", 25, player -> {
				Acts.heal(player, 0.35);
				act.buff(player, "crustless_square", 20, DEFENSE, 60);
			}, "minecraft:bread", 2, "minecraft:honeycomb", 1);
		kit.food("warm_milk", "Warm Milk", Items.HONEY_BOTTLE, "Not too hot. There is a skin on it and you will drink it anyway.", "Drink",
			"Gives 40 more Health Regen and 40 more Defense for 40 seconds and puts you out if you are on fire. After dark the bonuses are doubled.", 40, player -> {
				double scale = night(player.level()) ? 2 : 1;
				act.buff(player, "warm_milk", 40, HEALTH_REGEN, 40 * scale, DEFENSE, 40 * scale);
				player.clearFire();
			}, "minecraft:glass_bottle", 1, "minecraft:sugar", 1);
		kit.odd("jack_in_the_box", "Jack-in-the-Box", Items.BARREL, "Turn the handle and it plays the tune. You always know what is coming and it still gets you.",
			Kit.click("Pop Up", 0, 35, "Sets a box down three blocks ahead. Two seconds later it opens and everything within six blocks is cut for 300 and thrown back.", player -> {
				ServerLevel level = player.level();
				Vec3 at = player.position().add(way(player).scale(3));
				Acts.sound(player, "block.note_block.chime", 1.2, 0.9);
				Telegraph.circle(level, at, 6, 40, WAX).onFire(() -> {
					Gear.nearby(level, at, 6, Gear.enemies(player)).forEach(each -> {
						act.strike(player, each, 300);
						if (!Gear.resistsControl(each)) {
							Vec3 away = each.position().subtract(at).normalize();
							each.setDeltaMovement(away.x * 1.2, 0.5, away.z * 1.2);
							each.needsSync = true;
						}
					});
					Sfx.burst(level, at.add(0, 1, 0), ParticleTypes.CLOUD, 24, 0.6);
					Acts.sound(level, at, "entity.firework_rocket.blast", 1.4, 0.8);
				});
			}));

		creatures(kit);
		site("nursery_toy_box", "The Toy Box", 4, "nursery_stuffed", "nursery_stuffed", "nursery_drummer");
		site("nursery_shelf", "The Low Shelf", 3, "nursery_drummer", "nursery_stuffed", "nursery_stuffed");
		site("nursery_dolls_house", "The Doll's House", 3, "nursery_drummer", "nursery_drummer", "nursery_stuffed");
		kit.loot("nursery_toy_box", Loot.drop("minecraft:string", 3, 8, 0.7), Loot.drop("crustless_square", 1, 3, 0.6), Loot.rare("night_light", 0.02));
		kit.loot("nursery_shelf", Loot.drop("minecraft:paper", 4, 12, 0.8), Loot.drop("division_scrap", 1, 3, 0.4), Loot.drop("warm_milk", 1, 2, 0.5), Loot.rare("loose_button", 0.02));
		kit.loot("nursery_dolls_house", Loot.drop("minecraft:white_wool", 4, 10, 0.7), Loot.drop("minecraft:candle", 2, 6, 0.6), Loot.rare("jack_in_the_box", 0.01));
		kit.loot("nursery_playroom_rug", Loot.drop("minecraft:gold_nugget", 6, 18, 0.6), Loot.drop("warm_milk", 2, 4, 0.8));
	}

	private void creatures(Kit kit) {
		stuffed = kit.creature(MobType.define("nursery_stuffed", EntityTypes.ZOMBIE).name("Stuffed Thing").hp(30).speed(1.0).every(60, mob -> {
			// It was loved by being held, so it holds on.
			if (mob.getTarget() instanceof ServerPlayer player && player.distanceToSqr(mob) < 25) {
				Acts.effect(player, MobEffects.SLOWNESS, 2, 3);
				Damage.deal(player, mob, Hit.mob(Vitals.maxHp(player) * 0.08).knockback(0));
				Sfx.burst((ServerLevel) mob.level(), mob.position().add(0, 1, 0), ParticleTypes.CLOUD, 8, 0.4);
				Acts.sound(mob, "block.wool.break", 1.0, 0.8);
			}
		}), Look.suit("nursery_stuffed").withHead());
		drummer = kit.creature(MobType.define("nursery_drummer", EntityTypes.ZOMBIE).name("Tin Drummer").hp(26).speed(1.0).every(80, mob -> {
			// He keeps the beat. Everything near him walks in step with it, a little quicker than it meant to.
			if (mob.getTarget() instanceof ServerPlayer) {
				for (Mob each : mob.level().getEntitiesOfClass(Mob.class, mob.getBoundingBox().inflate(12))) {
					if (each != mob && each.isAlive()) {
						Acts.effect(each, MobEffects.SPEED, 4, 1);
					}
				}
				Acts.sound(mob, "block.note_block.snare", 1.4, 0.8);
			}
		}), Look.suit("nursery_drummer").withHead());
		MobType tidier = kit.creature(MobType.define("nursery_tidier", EntityTypes.VINDICATOR).name("Tidier").hp(48).speed(1.15).scale(1.2).every(50, mob -> {
			// It sweeps whatever is in front of it back where it belongs, which is away from it.
			if (mob.getTarget() instanceof ServerPlayer target && target.distanceToSqr(mob) > 9 && target.distanceToSqr(mob) < 256) {
				ServerLevel level = (ServerLevel) mob.level();
				Vec3 from = mob.position();
				Vec3 dir = com.civilcraft.slayer.Kit.flat(target.position().subtract(from));
				if (dir.lengthSqr() < 1e-4) {
					return;
				}
				Vec3 facing = dir.normalize();
				Telegraph.cone(level, from, facing, 50, 10, 24, BOX).onFire(() -> {
					for (ServerPlayer each : level.players()) {
						Vec3 rel = each.position().subtract(from);
						if (!each.isSpectator() && Math.hypot(rel.x, rel.z) < 10 && Gear.inCone(rel.x, rel.z, facing.x, facing.z, 25)) {
							Damage.deal(each, mob, Hit.mob(Vitals.maxHp(each) * 0.14).knockback(0));
							each.setDeltaMovement(facing.x * 1.3, 0.45, facing.z * 1.3);
							each.connection.send(new ClientboundSetEntityMotionPacket(each));
						}
					}
					Acts.sound(mob, "block.chest.close", 1.2, 0.7);
				});
				Acts.sound(mob, "block.wool.break", 1.2, 0.6);
			}
		}), Look.suit("nursery_tidier").withHead());
		local(stuffed, 6);
		local(drummer, 4);
		hunter(tidier);
		body = kit.creature(CopyBoss.body("nursery_favourite", "The Favourite", EntityTypes.ZOMBIE, 3.0), null);
	}

	@Override
	public CopyBoss boss(ServerLevel level, Vec3 centre, int participants) {
		return new Favourite(this, level, centre, participants);
	}

	/**
	 * The Favourite: a toy loved to pieces and mended every time, so that none of it is the first of it. It means no harm. It throws
	 * itself onto where you stand and holds on, turns the lamp out and brings the hand down, sweeps the floor in lanes, splits at the
	 * seams, and at the end it wants everyone back in the box.
	 */
	private static final class Favourite extends CopyBoss {
		Favourite(Copy copy, ServerLevel level, Vec3 centre, int participants) {
			super(copy, body, level, centre, participants, rare("jack_in_the_box", 0.04), rare("loose_button", 0.08));
			basicAttack(pct(11), 1.7);
			move(holdTight(), 1.6, 12);
			move(bedtime(), 1.8, 14);
			move(lanes("Tidy Up", BOX, 3.0, 20, target -> {
				Vec3 dir = com.civilcraft.slayer.Kit.flat(target.position().subtract(boss().position()));
				Vec3 along = dir.lengthSqr() < 1e-4 ? new Vec3(0, 0, 1) : dir.normalize();
				Vec3 side = new Vec3(-along.z, 0, along.x);
				List<Vec3> ends = new ArrayList<>();
				for (int k = -1; k <= 1; k++) {
					Vec3 mid = centre().add(side.scale(k * 8));
					ends.add(mid.subtract(along.scale(26)));
					ends.add(mid.add(along.scale(26)));
				}
				return ends;
			}), 1.5, 11);
			move(circles("Seams Give", STUFF, 3.5, 17, Blk.of("white_wool"), target -> {
				List<Vec3> spots = new ArrayList<>(round(boss().position(), 5, 11, boss().getRandom().nextDouble() * 6));
				spots.add(target.position());
				return spots;
			}), 1.4, 9);
			move(backInTheBox().fromPhase(2), 2.0, 22);
			phase(0.6, () -> {
				say("&7It has been sewn up again. It is not the same shape.");
				call(stuffed, 2, 9);
			});
			phase(0.3, () -> {
				say("&cIt holds out both arms and does not let go.");
				call(drummer, 2, 9);
			});
		}

		/** It throws itself onto the spot you were on and holds on. Whoever is in its arms cannot run. */
		private Move holdTight() {
			return Move.of("Hold Tight", (fight, target, windup) -> {
				Vec3 to = target.position();
				Telegraph aim = Telegraph.circle(level(), to, 4.5, windup, SAFE);
				fight.mark(aim, () -> {
					boss().teleportTo(to.x, to.y, to.z);
					fight.hit(aim, pct(30), 0.3, to);
					for (ServerPlayer each : fight.present()) {
						if (each.position().distanceTo(to) <= 4.5) {
							Acts.effect(each, MobEffects.SLOWNESS, 3, 5);
						}
					}
					Sfx.burst(level(), to.add(0, 1, 0), ParticleTypes.CLOUD, 30, 0.6);
					Acts.sound(boss(), "block.wool.break", 2, 0.5);
				});
			});
		}

		/** The lamp goes out and three hands come down, one under you and two where you might run to. */
		private Move bedtime() {
			return Move.of("Bedtime", (fight, target, windup) -> {
				say("&7The lamp goes out.");
				for (ServerPlayer each : fight.present()) {
					Acts.effect(each, MobEffects.DARKNESS, 4, 0);
					for (int i = 0; i < 3; i++) {
						double a = boss().getRandom().nextDouble() * Math.PI * 2, off = i == 0 ? 0 : 6 + boss().getRandom().nextInt(4);
						Vec3 at = each.position().add(Math.cos(a) * off, 0, Math.sin(a) * off);
						Telegraph mark = Telegraph.circle(level(), at, 3.4, windup + i * 14, HAND);
						fight.mark(mark, () -> {
							fight.hit(mark, pct(24), 0.6, at);
							Acts.sound(boss(), "block.chest.close", 1.6, 0.5);
						});
					}
				}
			});
		}

		/** The lid comes down on the whole floor, and only the three open boxes are safe. */
		private Move backInTheBox() {
			return Move.of("Back in the Box", (fight, target, windup) -> {
				say("&7It wants you back in the box. Find a box.");
				List<Vec3> boxes = round(centre(), 3, 13, boss().getRandom().nextDouble() * 6);
				for (Vec3 at : boxes) {
					Telegraph.circle(level(), at, 2.8, windup + 6, SAFE);
				}
				Telegraph all = Telegraph.circle(level(), centre(), 26, windup, HAND);
				fight.mark(all, () -> {
					for (ServerPlayer each : fight.present()) {
						boolean safe = boxes.stream().anyMatch(at -> Math.hypot(each.getX() - at.x, each.getZ() - at.z) <= 2.8);
						if (!safe) {
							Damage.deal(each, boss(), Hit.mob(pct(42)).knockback(0));
						}
					}
					Acts.sound(boss(), "block.chest.close", 2.5, 0.5);
				});
			});
		}

		@Override
		protected void dress() {
			hideBody(boss());
			BlockState plush = Blk.of("yellow_terracotta"), pad = Blk.of("orange_terracotta"), muzzle = Blk.of("white_terracotta"), red = Blk.of("red_wool"), blue = Blk.of("blue_wool"),
				green = Blk.of("lime_wool"), fluff = Blk.of("white_wool"), thread = Blk.of("black_wool"), button = Blk.of("black_concrete"), hole = Blk.of("white_concrete");
			Body bear = Body.on(boss())
				.block(plush, -1.0, 0.9, 0, 1.7f, 1.8f, 1.9f).block(plush, 1.0, 0.9, 0, 1.7f, 1.8f, 1.9f)
				.block(pad, -1.0, 0.25, 0.9, 1.5f, 0.5f, 1.2f).block(pad, 1.0, 0.25, 0.9, 1.5f, 0.5f, 1.2f)
				.block(plush, 0, 3.3, 0, 3.8f, 3.0f, 2.6f)
				.block(blue, -0.9, 3.9, 1.32, 1.0f, 1.0f, 0.12f).block(red, 1.0, 2.6, 1.32, 1.1f, 0.9f, 0.12f)
				.block(thread, 0, 3.3, 1.36, 3.7f, 0.1f, 0.08f).block(thread, -1.0, 3.3, 1.38, 0.1f, 0.4f, 0.08f).block(thread, 0.2, 3.3, 1.38, 0.1f, 0.4f, 0.08f)
				.block(thread, 1.4, 3.3, 1.38, 0.1f, 0.4f, 0.08f)
				.block(fluff, -1.7, 2.3, 1.1, 0.8f, 0.6f, 0.8f).block(fluff, -1.9, 1.9, 1.15, 0.5f, 0.4f, 0.5f)
				.block(plush, 0, 5.9, 0.1, 3.2f, 2.6f, 2.6f).block(muzzle, 0, 5.5, 1.5, 1.4f, 1.0f, 0.7f).block(button, 0, 5.85, 1.9, 0.5f, 0.35f, 0.2f)
				.block(plush, -1.4, 7.5, 0, 1.1f, 1.2f, 0.9f).block(plush, 1.9, 6.4, 0, 0.9f, 1.5f, 0.9f).block(red, 1.9, 6.4, 0.42, 0.5f, 0.9f, 0.1f)
				.block(button, -0.8, 6.3, 1.4, 0.8f, 0.8f, 0.15f).block(hole, -0.92, 6.42, 1.5, 0.14f, 0.14f, 0.06f).block(hole, -0.68, 6.18, 1.5, 0.14f, 0.14f, 0.06f)
				.block(thread, 0.65, 6.55, 1.4, 0.2f, 0.2f, 0.1f).block(thread, 1.15, 6.55, 1.4, 0.2f, 0.2f, 0.1f).block(thread, 0.9, 6.3, 1.4, 0.2f, 0.2f, 0.1f)
				.block(thread, 0.65, 6.05, 1.4, 0.2f, 0.2f, 0.1f).block(thread, 1.15, 6.05, 1.4, 0.2f, 0.2f, 0.1f)
				.block(thread, -0.4, 5.15, 1.62, 0.25f, 0.12f, 0.1f).block(thread, 0.4, 5.15, 1.62, 0.25f, 0.12f, 0.1f)
				.block(plush, -2.4, 3.7, 1.0, 1.1f, 1.1f, 2.6f).block(plush, 2.4, 3.7, 1.0, 1.1f, 1.1f, 2.6f)
				.block(pad, -2.4, 3.7, 2.5, 1.2f, 1.2f, 0.5f).block(pad, 2.4, 3.7, 2.5, 1.2f, 1.2f, 0.5f)
				.block(green, 2.4, 3.95, 0.7, 1.12f, 0.5f, 1.12f);
			bear.start();
			onCleanup(bear::stop);
		}
	}
}
