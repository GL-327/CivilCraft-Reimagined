package com.civilcraft.world.copies.kinds;

import static com.civilcraft.stats.Stat.*;

import com.civilcraft.core.Tasks;
import com.civilcraft.core.text.Txt;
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
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

/**
 * Copy 57, Fairground. A world grown from one postcard of a fair. Hills pitched like tent canvas and striped by the seam, orchards
 * whose trees fruit light bulbs, a midway where the rides came up out of the soil like plants (a wheel half grown, a carousel with
 * roots) and a car park of queues with nothing at the front. The games are not run by anybody and still pay out. Every ticket that
 * was in the postcard was bought, so tickets are what the place is made of: found, spent and torn.
 */
public final class Fairground extends Copy {
	private static final String[] PARTS = {"canvas_hills", "bulb_grove", "grown_midway", "the_queue"};
	private static final int GOLD = 0xFFC94A;
	private static final int RED = 0xE0485A;
	private static final int DARK = 0x4A2A3A;
	private static final int BULB = 0xFFE690;
	private static final Map<UUID, Integer> BULBS = new HashMap<>();
	private static final Map<UUID, Long> HURT = new HashMap<>();
	private static final Map<LivingEntity, long[]> PUNCHES = new HashMap<>();
	private static final Map<UUID, Map<LivingEntity, Long>> TARGETS = new HashMap<>();
	private static final Map<UUID, Stand> STANDING = new HashMap<>();
	private static final Map<UUID, Stamp> STAMPS = new HashMap<>();
	private static Acts acts;
	private static MobType queuer;
	private static MobType barker;
	private static MobType body;

	private record Stand(Vec3 at, long since) {
	}

	private record Stamp(ServerLevel level, Vec3 at, long tick) {
	}

	public Fairground() {
		super("57", "Fairground", -52, 0xF0B040);
	}

	/** Which of the four kinds of ground lies under a spot. The same answer the land gives. */
	public static int kindAt(long seed, double x, double z) {
		return (int) (Noise.cell(seed ^ 1, x, z, 230).roll(1) * 4);
	}

	@Override
	public String arrival() {
		return "Reading: low. There is music a long way off and the smell of hot sugar.";
	}

	@Override
	public List<String> biomes() {
		return List.of(PARTS);
	}

	@Override
	public List<String> rock() {
		return List.of("cc:candy_rock", "cc:sawdust", "cc:canvas_cream");
	}

	@Override
	public String bossPlace() {
		return "fairground_big_top";
	}

	@Override
	public Land land(long seed, Ground original) {
		return new Midway(seed);
	}

	/** The queue carries whoever stands in it a little way along. A stall somewhere on the midway pays out now and then. */
	@Override
	public void breathe(ServerPlayer player, ServerLevel level) {
		int kind = kindAt(level.getSeed(), player.getX(), player.getZ());
		if (kind == 3 && !player.isShiftKeyDown() && player.onGround()) {
			Midway.Dir way = Midway.dirOf(level.getSeed());
			player.setDeltaMovement(player.getDeltaMovement().add(way.x() * 0.1, 0, way.z() * 0.1));
			player.connection.send(new ClientboundSetEntityMotionPacket(player));
		}
		if (kind == 2 && Acts.every(player, "fairground_prize", 75)) {
			int roll = level.getRandom().nextInt(3);
			Acts.sound(player, "block.bell.use", 1.2, 1.5);
			Sfx.burst(level, player.position().add(0, 1.6, 0), ParticleTypes.FIREWORK, 12, 0.2);
			if (roll == 0) {
				Acts.heal(player, 0.1);
				player.sendSystemMessage(Txt.of("&7A bell goes off at a stall nobody runs. It paid you in health."));
			} else if (roll == 1) {
				acts.buff(player, "fairground_prize", 30, MAGIC_FIND, 60);
				player.sendSystemMessage(Txt.of("&7A bell goes off at a stall nobody runs. It paid you in luck."));
			} else {
				acts.buff(player, "fairground_prize", 30, SPEED, 30);
				player.sendSystemMessage(Txt.of("&7A bell goes off at a stall nobody runs. It paid you in a spring in the step."));
			}
		}
	}

	/**
	 * Four kinds of ground in cells about 230 blocks across. Hills are tents: every cell has a peak, a skirt that scallops at the hem
	 * and canvas laid in stripes by the seam. Groves roll gently under the bulb trees. The midway is level and has rides standing out
	 * of it, a wheel on a stem and a carousel on roots. The queue is a car park of painted lanes with a rope down each.
	 */
	private static final class Midway extends Land {
		private static final int BASE = 80;
		private static final int SEAMS = 14;
		private final double qx, qz;
		private final BlockState candy = b("cc:candy_rock"), red = b("cc:canvas_red"), cream = b("cc:canvas_cream"), saw = b("cc:sawdust"), bed = b("bedrock"), moss = b("moss_block"),
			dirt = b("dirt"), tar = b("gray_concrete"), stone = b("stone"), line = b("yellow_concrete"), copper = b("waxed_cut_copper"), rope = b("crimson_slab[type=bottom]"),
			shroom = b("shroomlight"), glow = b("glowstone"), ochre = b("ochre_froglight"), green = b("verdant_froglight"), pearl = b("pearlescent_froglight"), air = b("air"),
			trunk = b("stripped_mangrove_log[axis=y]"), roots = b("mangrove_roots"), gold = b("gold_block"), planks = b("spruce_planks"), pole = b("stripped_spruce_log[axis=y]"),
			redWool = b("red_wool"), whiteWool = b("white_wool"), leaves = b("azalea_leaves[persistent=true]"), floss = b("pink_wool"), dark = b("stripped_dark_oak_log[axis=y]"),
			chain = b("iron_chain[axis=y]"), seat = b("oak_slab[type=top]"), cane = b("red_concrete"), candyWhite = b("white_concrete"), fence = b("spruce_fence"),
			counter = b("spruce_slab[type=top]"), target = b("target"), awning = b("white_wool"), crate = b("barrel[facing=up]"), arch = b("waxed_oxidized_cut_copper");
		private final BlockState[] pastel = {b("pink_concrete"), b("light_blue_concrete"), b("yellow_concrete"), b("lime_concrete"), b("white_concrete"), b("orange_concrete")};
		private final BlockState[] bulbs = {glow, shroom, ochre, green, pearl};

		record Dir(double x, double z) {
		}

		static Dir dirOf(long seed) {
			double a = Noise.unit(Noise.hash(seed, 57, 1)) * Math.PI * 2;
			return new Dir(Math.cos(a), Math.sin(a));
		}

		Midway(long seed) {
			super(seed);
			Dir d = dirOf(seed);
			qx = d.x;
			qz = d.z;
		}

		/** The level of the midway before any ride has flattened it. */
		private double rolling(double x, double z) {
			return BASE + 2 + 2.5 * Noise.layers(seed ^ 12, x, z, 90, 2);
		}

		/** Everything one column needs to know about the ground there. */
		private final class Here {
			int kind;
			double blend;
			double h;
			int seam = -1;
			boolean skirt;
			int ride;
			double rx, rz, ux, uz;
			int cy;

			Here(int x, int z) {
				Noise.Cell cell = Noise.cell(seed ^ 1, x, z, 230);
				kind = (int) (cell.roll(1) * 4);
				blend = Noise.step(2, 46, cell.edge());
				double base = BASE + 6 * Noise.layers(seed ^ 2, x, z, 300, 3);
				double own;
				switch (kind) {
					case 0 -> {
						Noise.Cell tent = Noise.cell(seed ^ 3, x, z, 70);
						double reach = 30 + tent.roll(2) * 8, peak = 26 + tent.roll(1) * 40;
						double a = Math.atan2(z - tent.z(), x - tent.x());
						double hem = reach * (1 + 0.07 * Math.sin(a * SEAMS));
						double u = Math.min(1, tent.distance() / hem);
						seam = Math.floorMod((int) Math.floor((a + Math.PI) / (Math.PI * 2 / SEAMS)), SEAMS);
						skirt = u >= 1;
						own = base + 2 + peak * Math.pow(1 - u, 1.3) + 1.4 * Math.cos(a * SEAMS) * (1 - u);
					}
					case 1 -> own = base + 3 + 9 * Noise.layers(seed ^ 8, x, z, 110, 3);
					case 2 -> {
						own = rolling(x, z);
					}
					default -> own = BASE - 1 + 0.8 * Noise.layers(seed ^ 16, x, z, 60, 2);
				}
				h = Noise.mix(base, own, blend);
				if (kind == 2) {
					Noise.Cell rc = Noise.cell(seed ^ 13, x, z, 96);
					double roll = rc.roll(1);
					int type = roll < 0.4 ? 1 : roll < 0.8 ? 2 : 0;
					if (type != 0 && kindAt(seed, rc.x(), rc.z()) == 2 && Noise.cell(seed ^ 1, rc.x(), rc.z(), 230).edge() > 60) {
						ride = type;
						rx = rc.x();
						rz = rc.z();
						cy = (int) Math.round(rolling(rx, rz));
						double plane = rc.roll(4) * Math.PI;
						ux = Math.cos(plane);
						uz = Math.sin(plane);
						double pad = type == 1 ? 9 : 14;
						h = Noise.mix(h, cy, 1 - Noise.step(pad, pad + 10, rc.distance()));
					}
				}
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
			return kindAt(seed, x, z);
		}

		@Override
		public void column(Column c) {
			Here h = new Here(c.x, c.z);
			int top = h.top();
			c.set(c.minY, bed);
			c.fill(c.minY + 1, top, candy);
			for (int y = c.minY + 2; y < top - 4; y++) {
				if (Math.floorMod(y * 2 + (int) (c.x * 0.2 + c.z * 0.1), 19) < 3) {
					c.set(y, saw);
				}
			}
			// The underworks: service tunnels on a grid, with a bulb in the ceiling now and then.
			for (int lvl = 0; lvl < 2; lvl++) {
				int y0 = 28 + lvl * 26;
				boolean along = Math.abs(Math.floorMod(c.z + 13 * lvl, 64) - 32) <= 2, across = Math.abs(Math.floorMod(c.x + 29 * lvl, 64) - 32) <= 2;
				if ((along || across) && y0 + 8 < top) {
					c.fill(y0, y0 + 3, air);
					if (Math.floorMod(c.x + c.z, 9) == 0) {
						c.set(y0 + 3, shroom);
					}
				}
			}
			switch (h.kind) {
				case 0 -> {
					if (h.skirt) {
						c.fill(top - 2, top, saw);
						c.set(top, saw);
					} else {
						BlockState stripe = h.seam % 2 == 0 ? red : cream;
						c.fill(top - 3, top, stripe);
						c.set(top, stripe);
					}
				}
				case 1 -> {
					c.fill(top - 3, top, dirt);
					c.set(top, Noise.ridge(seed ^ 9, c.x, c.z, 40) > 0.9 ? saw : moss);
				}
				case 2 -> {
					c.fill(top - 2, top, saw);
					c.set(top, saw);
					if (h.ride == 1) {
						wheel(c, h, top);
					} else if (h.ride == 2) {
						carousel(c, h, top);
					}
				}
				default -> {
					c.fill(top - 2, top, stone);
					c.set(top, tar);
					if (h.blend > 0.9) {
						double u = c.x * qx + c.z * qz, v = -c.x * qz + c.z * qx;
						double lane = Math.floorMod((long) Math.floor(v), 16) + (v - Math.floor(v));
						boolean ropeLine = lane < 1.0 || lane > 5 && lane < 6.0;
						double along = ((u % 3) + 3) % 3;
						if (lane > 2.8 && lane < 3.6) {
							c.set(top, line);
						}
						if (ropeLine) {
							if (along < 1.2) {
								c.set(top + 1, copper);
								c.set(top + 2, shroom);
							} else {
								c.set(top + 1, rope);
							}
						}
					}
				}
			}
		}

		/** A wheel on a stem. Half the rim is grown and the rest is spokes with buds on the ends. The lower part is still in the ground. */
		private void wheel(Column c, Here h, int top) {
			double dx = c.x - h.rx, dz = c.z - h.rz;
			double u = dx * h.ux + dz * h.uz, w = -dx * h.uz + dz * h.ux, aw = Math.abs(w);
			if (aw > 3.2 || Math.abs(u) > 19.5) {
				return;
			}
			final double radius = 17, step = Math.PI / 6;
			int hub = h.cy + 7;
			if (Math.abs(u) <= 0.9 && aw <= 0.9) {
				for (int y = top + 1; y <= hub; y++) {
					c.set(y, trunk);
				}
				if (Math.abs(u) < 0.5 && aw < 0.5) {
					c.set(top + 1, roots);
				}
			}
			for (int y = Math.max(top + 1, (int) (hub - radius - 3)); y <= hub + radius + 3; y++) {
				double v = y - hub, rr = Math.hypot(u, v), ang = Math.atan2(v, u);
				if (rr > radius + 1.3) {
					continue;
				}
				boolean gap = ang > 0.15 && ang < 1.25;
				if (aw <= 1.3 && Math.abs(rr - radius) < 1.1 && !gap) {
					c.set(y, Math.floorMod((int) Math.floor(ang / (step / 2)), 2) == 0 ? red : cream);
					continue;
				}
				if (aw <= 0.8 && rr < radius - 0.5) {
					if (rr < 2.3) {
						c.set(y, gold);
						continue;
					}
					double off = ((ang % step) + step) % step;
					off = Math.min(off, step - off);
					if (off * rr < 0.7 && (!gap || rr < radius * 0.78)) {
						c.set(y, rr > radius * 0.78 && gap ? shroom : copper);
						continue;
					}
				}
				if (aw <= 2.3 && rr < radius + 0.6) {
					for (int k = 0; k < 12; k++) {
						double ca = k * step + step / 2;
						double normal = ca > Math.PI ? ca - Math.PI * 2 : ca;
						if (normal > 0.15 && normal < 1.25) {
							continue;
						}
						double cu = radius * Math.cos(ca), cv = radius * Math.sin(ca) - 2.8, dd = Math.hypot(u - cu, v - cv);
						if (dd < 2.0) {
							c.set(y, aw < 1.4 && dd > 1.2 ? pastel[k % pastel.length] : pastel[(k + 3) % pastel.length]);
							break;
						}
						if (Math.hypot(u - cu, v - cv - 2.5) < 0.8 && aw < 0.9) {
							c.set(y, shroom);
							break;
						}
					}
				}
			}
		}

		/** A carousel with roots: a striped platform on a ring of brass poles under a canvas roof, the roots of it spread out over the ground. */
		private void carousel(Column c, Here h, int top) {
			double dx = c.x - h.rx, dz = c.z - h.rz, d = Math.hypot(dx, dz);
			if (d > 18) {
				return;
			}
			double a = Math.atan2(dz, dx), sector = (a + Math.PI) / (Math.PI * 2 / 12.0), frac = sector - Math.floor(sector);
			BlockState stripe = Math.floorMod((int) Math.floor(sector), 2) == 0 ? red : cream;
			if (d <= 12.4) {
				c.set(top + 1, d < 2 ? gold : d >= 8 ? stripe : planks);
				for (int k = 0; k < 12; k++) {
					double pa = k * Math.PI / 6, pd = Math.hypot(dx - 9.2 * Math.cos(pa), dz - 9.2 * Math.sin(pa));
					if (pd < 0.8) {
						for (int y = top + 2; y <= top + 10; y++) {
							c.set(y, copper);
						}
					} else if (pd < 1.6) {
						c.set(top + 3, pastel[k % pastel.length]);
						c.set(top + 4, pastel[k % pastel.length]);
					}
				}
			}
			if (d <= 1.3) {
				for (int y = top + 2; y <= top + 12; y++) {
					c.set(y, copper);
				}
				if (d < 0.8) {
					for (int y = top + 13; y <= top + 17; y++) {
						c.set(y, trunk);
					}
					c.set(top + 18, shroom);
				}
			}
			if (d <= 13.6) {
				int ry = top + 11 + (int) Math.round((13.6 - d) * 0.5);
				c.set(ry, stripe);
				if (d > 3) {
					c.set(ry - 1, stripe);
				}
				if (d > 12.4 && (frac < 0.18 || frac > 0.82)) {
					c.set(top + 10, shroom);
				}
			}
			if (d > 12.2 && d < 19) {
				for (int k = 0; k < 8; k++) {
					double diff = a - (k * Math.PI / 4 + 0.2);
					double perp = d * Math.abs(Math.sin(diff)), ahead = Math.cos(diff);
					double length = 14 + 4 * Noise.unit(Noise.hash(seed, 57, k + 100));
					if (ahead > 0 && perp < 0.9 && d < length) {
						c.set(top + 1, roots);
						if (d < 15) {
							c.set(top + 2, roots);
						}
					}
				}
			}
		}

		/** A tree fruiting light bulbs: dark trunk and a green crown with bulbs hung on short chains round the underside. */
		private void bulbTree(Dresser d, int x, int y, int z) {
			int height = d.range(7, 12);
			for (int i = 0; i < height; i++) {
				d.set(x, y + i, z, dark);
			}
			d.blob(x, y + height, z, 4.6, 3.4, 4.6, 0.35, true, leaves);
			d.blob(x + d.range(-3, 3), y + height - 2, z + d.range(-3, 3), 3.0, 2.4, 3.0, 0.35, true, leaves);
			int n = d.range(7, 12);
			for (int i = 0; i < n; i++) {
				double a = d.range(0.0, Math.PI * 2), r = d.range(1.5, 4.6);
				int bx = (int) Math.round(x + Math.cos(a) * r), bz = (int) Math.round(z + Math.sin(a) * r), by = y + height - 2 + d.range(-1, 1), len = d.range(0, 2);
				for (int k = 0; k <= len; k++) {
					d.set(bx, by - k, bz, chain);
				}
				d.set(bx, by - len - 1, bz, bulbs[d.random.nextInt(bulbs.length)]);
			}
		}

		/** A booth with a striped awning, a counter and a back wall of targets, put there for a game that nobody runs. */
		private void stall(Dresser d, int x, int y, int z) {
			for (int i = -2; i <= 2; i++) {
				d.set(x + i, y, z + 1, counter);
				d.set(x + i, y, z - 1, planks);
				d.set(x + i, y + 1, z - 1, planks);
				d.set(x + i, y + 2, z - 1, i % 2 == 0 ? target : planks);
				BlockState stripe = Math.floorMod(i, 2) == 0 ? redWool : whiteWool;
				d.set(x + i, y + 4, z - 1, stripe);
				d.set(x + i, y + 4, z, stripe);
				d.set(x + i, y + 4, z + 1, stripe);
				d.set(x + i, y + 3, z + 2, stripe);
				d.set(x + i, y + 2, z + 2, i % 2 == 0 ? shroom : air);
			}
			for (int sx = -2; sx <= 2; sx += 4) {
				for (int sz = -1; sz <= 1; sz += 2) {
					d.post(x + sx, y, z + sz, 4, pole);
				}
			}
			d.set(x, y + 1, z, crate);
		}

		@Override
		public void dress(Dresser d) {
			// Hills: a pole and a pennant on every peak, pegs round the hem and the odd cane stuck in the canvas.
			Noise.Cell tent = Noise.cell(seed ^ 3, d.x0 + 8, d.z0 + 8, 70);
			int tx = (int) Math.round(tent.x()), tz = (int) Math.round(tent.z());
			if (tx >= d.x0 && tx < d.x0 + 16 && tz >= d.z0 && tz < d.z0 + 16 && biome(tx, tz) == 0) {
				int g = surface(tx, tz) + 1;
				d.post(tx, g, tz, 9, fence);
				for (int i = 0; i < 4; i++) {
					for (int j = 0; j <= 1 - i / 2; j++) {
						d.set(tx + 1 + i, g + 8 - j, tz, i % 2 == 0 ? redWool : whiteWool);
					}
				}
				d.set(tx, g + 9, tz, glow);
			}
			d.scatter(0.5, 0, (x, y, z) -> {
				int height = d.range(5, 9);
				for (int i = 0; i < height; i++) {
					d.set(x, y + i, z, i % 2 == 0 ? cane : candyWhite);
				}
				double a = d.range(0.0, Math.PI * 2);
				int cx = (int) Math.round(Math.cos(a)), cz = (int) Math.round(Math.sin(a));
				d.set(x + cx, y + height, z + cz, cane);
				d.set(x + cx * 2, y + height, z + cz * 2, candyWhite);
				d.set(x + cx * 2, y + height - 1, z + cz * 2, cane);
			});
			d.scatter(0.8, 0, (x, y, z) -> d.post(x, y, z, 2, fence));
			// Groves: bulb trees in plenty, bushes of spun sugar and the bulbs that have dropped.
			d.scatter(1.5, 1, (x, y, z) -> bulbTree(d, x, y, z));
			d.scatter(0.7, 1, (x, y, z) -> d.blob(x, y + 1, z, 2.4, 1.8, 2.4, 0.4, true, floss));
			d.scatter(1.0, 1, (x, y, z) -> {
				for (int i = 0; i < 3; i++) {
					d.set(x + d.range(-1, 1), y, z + d.range(-1, 1), bulbs[d.random.nextInt(bulbs.length)]);
				}
			});
			// Midway: teacups on stems, swing masts, spun sugar bushes and stalls.
			d.scatter(0.3, 2, (x, y, z) -> {
				BlockState colour = pastel[d.random.nextInt(pastel.length)];
				int lift = 3, r = d.range(3, 4);
				for (int i = 0; i < lift; i++) {
					d.set(x, y + i, z, trunk);
				}
				d.blob(x, y, z, 2.2, 1.2, 2.2, 0.4, true, leaves);
				d.disc(x, y + lift - 1, z, r + 1.8, false, candyWhite);
				for (int ox = -r - 1; ox <= r + 1; ox++) {
					for (int oz = -r - 1; oz <= r + 1; oz++) {
						double dd = Math.hypot(ox, oz);
						if (dd <= r + 0.3) {
							d.set(x + ox, y + lift, z + oz, colour);
							if (dd > r - 1.0) {
								d.set(x + ox, y + lift + 1, z + oz, colour);
								d.set(x + ox, y + lift + 2, z + oz, colour);
							}
						}
					}
				}
				d.set(x + r + 1, y + lift + 1, z, colour);
				d.set(x + r + 2, y + lift + 1, z, colour);
				d.set(x + r + 2, y + lift + 2, z, colour);
			});
			d.scatter(0.12, 2, (x, y, z) -> {
				int height = d.range(20, 26);
				for (int i = 0; i < height; i++) {
					d.set(x, y + i, z, trunk);
				}
				for (int k = 0; k < 4; k++) {
					double a = Math.PI / 2 * k + 0.3;
					d.spike((int) Math.round(x + Math.cos(a) * 1.5), y + 1, (int) Math.round(z + Math.sin(a) * 1.5), 0.9, 4, Math.cos(a) * 2, Math.sin(a) * 2, roots);
				}
				for (int deg = 0; deg < 360; deg += 6) {
					double a = Math.toRadians(deg);
					int rx = (int) Math.round(x + Math.cos(a) * 7), rz = (int) Math.round(z + Math.sin(a) * 7);
					d.set(rx, y + height, rz, deg / 30 % 2 == 0 ? redWool : whiteWool);
					if (deg % 45 == 0) {
						for (int j = 1; j <= 8; j++) {
							d.set(rx, y + height - j, rz, chain);
						}
						d.set(rx, y + height - 9, rz, seat);
						d.set(rx, y + height + 1, rz, shroom);
					}
				}
			});
			d.scatter(0.6, 2, (x, y, z) -> d.blob(x, y + 1, z, 2.2, 1.6, 2.2, 0.4, true, floss));
			d.scatter(0.12, 2, (x, y, z) -> stall(d, x, y, z));
			// Queue: stalls with nobody behind them and gates that open on more car park.
			d.scatter(0.1, 3, (x, y, z) -> stall(d, x, y, z));
			d.scatter(0.06, 3, (x, y, z) -> {
				d.arch(x, y, z, d.range(0.0, Math.PI), d.range(8.0, 12.0), d.range(8.0, 11.0), 1.4, arch);
				d.set(x, y + 9, z, shroom);
			});
		}
	}

	@Override
	protected void content(Kit kit) {
		acts = kit.acts();
		Acts act = acts;
		kit.block("candy_rock", "Candy Rock", 1.4, 0, "Banded pink and white all the way down. It tastes of chalk. It was never meant to be eaten.");
		kit.block("canvas_red", "Red Canvas", 0.9, 0, "Stiff with old rain. Somebody sewed every seam by hand and none of them has come undone.");
		kit.block("canvas_cream", "Cream Canvas", 0.9, 0, "The pale stripe. It keeps clean longer than the red one and is proud of it.");
		kit.block("sawdust", "Sawdust", 0.6, 0, "Put down so the ground would be kind to whatever fell on it.");
		kit.ore("candystone", "Candystone", 0, -20, 140, 0, Items.SUGAR, "Pink to the middle. It is hard enough to chip a tooth and every tooth it chipped was happy.");
		kit.ore("bulbglass", "Bulbglass", 1, -40, 120, 6, Items.GLOW_INK_SAC, "Glass blown thin round a thread of light. It is warm and nobody has ever plugged it in.");
		kit.ore("ticket_tin", "Ticket Tin", 2, -64, 60, 0, Items.IRON_NUGGET, "Tin rolled thin and stamped with a number. It comes out of the rock already torn in half.");
		kit.ore("brassorgan", "Brassorgan", 3, -64, 0, 2, Items.COPPER_INGOT, "Pipes of brass that grew in the stone and are tuned for a tune nobody has finished.");
		kit.part("ringmasters_button", "Ringmaster's Button", Items.NETHER_STAR, "Red as the coat and the size of a fist. There is still a bit of thread in it.");

		kit.armour("footlight", "Footlight", new String[] {"Footlight Topper", "Footlight Tailcoat", "Pinstripe Trousers", "Patent Spats"}, 0xC8343C, 1.0,
				"A tailcoat with a bulb at every seam. They come on when you walk in and nobody has found the switch.", DEFENSE, 30, CRIT_CHANCE, 5)
			.two("House Lights. +25 Crit Damage and +30 Speed.", CRIT_DAMAGE, 25, SPEED, 30)
			.four("Every Bulb Lit: the coat has ten bulbs. One lights for every second you go without being hit and each gives 12 Defense and 6 Strength. Being hit puts out half of them.", STRENGTH, 40)
			.always(player -> {
				if (Gear.setForm(player, "footlight") <= 0) {
					return;
				}
				UUID id = player.getUUID();
				long now = Tasks.tick();
				int lit = BULBS.getOrDefault(id, 0);
				if (now - HURT.getOrDefault(id, 0L) >= 20 && lit < 10 && Acts.every(player, "footlight_bulb", 2)) {
					lit++;
					BULBS.put(id, lit);
					Sfx.burst(player.level(), player.position().add(0, 1.0, 0), ParticleTypes.END_ROD, 3, 0.05);
					Acts.sound(player, "block.note_block.pling", 0.5, 0.6 + lit * 0.1);
				}
				if (lit > 0) {
					act.buff(player, "footlight_bulbs", 1.5, DEFENSE, 12 * lit, STRENGTH, 6 * lit);
				}
			})
			.on(1, Kit.onHurt("Fuse", 0, "With the whole set worn, being hit puts out half the bulbs.", (player, attacker) -> {
				if (Gear.setForm(player, "footlight") <= 0) {
					return;
				}
				BULBS.put(player.getUUID(), BULBS.getOrDefault(player.getUUID(), 0) / 2);
				HURT.put(player.getUUID(), Tasks.tick());
				Acts.sound(player, "block.glass.break", 0.8, 1.6);
			})).winged().make();

		kit.gear("barkers_cane", "Barker's Cane", ItemKind.SWORD, true, "Striped like a stick of rock with a blade down the middle. He sold it by shouting.",
			List.of(Kit.click("Step Right Up", 60, 9, "Calls everything in the 14 blocks ahead of you over. What stands farther than three blocks is dragged to you and cut for 150. What is already close is cut for 330.", player -> {
				ServerLevel level = player.level();
				Vec3 at = player.position(), look = com.civilcraft.slayer.Kit.flat(player.getLookAngle());
				for (LivingEntity each : Gear.nearby(level, at, 14, Gear.enemies(player))) {
					Vec3 off = each.position().subtract(at).multiply(1, 0, 1);
					if (off.dot(look) <= 0) {
						continue;
					}
					if (off.length() > 3) {
						act.strike(player, each, 150);
						if (!Gear.resistsControl(each)) {
							Vec3 way = off.normalize().scale(-1.3);
							each.setDeltaMovement(way.x, 0.3, way.z);
							each.needsSync = true;
						}
					} else {
						act.strike(player, each, 330);
					}
				}
				Sfx.line(level, at.add(0, 1.2, 0), at.add(look.scale(14)).add(0, 1.2, 0), ParticleTypes.FIREWORK, 0.8);
				Acts.sound(player, "item.goat_horn.sound.2", 1.2, 1.2);
			})), DAMAGE, 200, STRENGTH, 80, CRIT_DAMAGE, 55, SPEED, 10);
		kit.gear("ticket_punch", "Ticket Punch", ItemKind.DAGGER, false, "The jaws are the right size for one hole. It has made a great many holes in a great many things.",
			List.of(Kit.click("Punch the Card", 30, 4, "Punches the nearest enemy within five blocks for 130. The third punch on the same enemy inside ten seconds tears the ticket for 520 more and slows it by 60 percent for three seconds.", player -> {
				LivingEntity target = Gear.nearestEnemy(player, player.position(), 5);
				if (target == null) {
					return;
				}
				long now = Tasks.tick();
				PUNCHES.values().removeIf(entry -> entry[1] < now);
				long[] card = PUNCHES.computeIfAbsent(target, key -> new long[2]);
				card[0]++;
				card[1] = now + 200;
				act.strike(player, target, 130);
				Acts.sound(player, "block.chain.hit", 1.0, 1.8);
				Sfx.burst(player.level(), target.getBoundingBox().getCenter(), ParticleTypes.CRIT, 6, 0.2);
				if (card[0] >= 3) {
					PUNCHES.remove(target);
					act.strike(player, target, 520);
					Gear.slow(target, 60, 60);
					Acts.sound(player, "entity.item.break", 1.2, 0.7);
					Sfx.burst(player.level(), target.getBoundingBox().getCenter(), ParticleTypes.FIREWORK, 12, 0.3);
				}
			})), DAMAGE, 150, STRENGTH, 60, CRIT_CHANCE, 25, CRIT_DAMAGE, 90, SPEED, 20);
		kit.gear("carousel_pole", "Carousel Pole", ItemKind.SPEAR, false, "Brass, with a horse still on it. The horse has been going round for years and has never once been ridden.",
			List.of(Kit.click("Round and Round", 55, 8, "You spin on the pole for a second and a half. Everything within five blocks is cut for 110 three times and carried round with you.", player -> {
				ServerLevel level = player.level();
				for (int i = 0; i < 3; i++) {
					Tasks.later(i * 10, () -> {
						Vec3 at = player.position();
						for (LivingEntity each : Gear.nearby(level, at, 5, Gear.enemies(player))) {
							act.strike(player, each, 110);
							Vec3 off = each.position().subtract(at).multiply(1, 0, 1);
							if (!Gear.resistsControl(each) && off.lengthSqr() > 0.01) {
								Vec3 way = new Vec3(-off.z, 0, off.x).normalize().scale(0.7);
								each.setDeltaMovement(way.x, 0.15, way.z);
								each.needsSync = true;
							}
						}
						Sfx.circle(level, at.add(0, 0.4, 0), 5, ParticleTypes.END_ROD, 30);
						Acts.sound(level, at, "block.note_block.chime", 1.0, 0.8 + 0.2 * Math.floorMod(Tasks.tick(), 3));
					});
				}
			})), DAMAGE, 180, STRENGTH, 85, DEFENSE, 15, SPEED, 10);
		kit.gear("gallery_bow", "Gallery Bow", ItemKind.BOW, false, "It was bolted to the counter on a chain. The chain is still on it.",
			List.of(Kit.onHit("Payout", 0, "Each enemy you hit becomes a target for eight seconds. Hit three different targets inside that time and the stall pays out: you mend 6% of your health and every one of them is cut for 180.", (player, target) -> {
				long now = Tasks.tick();
				Map<LivingEntity, Long> row = TARGETS.computeIfAbsent(player.getUUID(), key -> new HashMap<>());
				row.values().removeIf(until -> until < now);
				row.entrySet().removeIf(entry -> !entry.getKey().isAlive());
				row.put(target, now + 160);
				Acts.sound(player, "block.note_block.hat", 1.0, 1.4);
				if (row.size() >= 3) {
					List<LivingEntity> paid = new ArrayList<>(row.keySet());
					row.clear();
					Acts.heal(player, 0.06);
					paid.forEach(each -> {
						act.strike(player, each, 180);
						Sfx.burst(player.level(), each.getBoundingBox().getCenter(), ParticleTypes.FIREWORK, 8, 0.2);
					});
					Acts.sound(player, "block.bell.use", 1.4, 1.6);
				}
			})), DAMAGE, 170, STRENGTH, 70, CRIT_CHANCE, 15, MAGIC_FIND, 15);
		kit.gear("high_striker", "High Striker", ItemKind.MACE, false, "A mallet for the test of strength. Nobody has ever got the bell to ring and kept the arm.",
			List.of(Kit.click("Ring the Bell", 55, 8, "Slams the ground four blocks ahead for 250 and throws up what it catches. If it catches three or more the bell rings and everything within ten blocks is cut for 220 more.", player -> {
				ServerLevel level = player.level();
				Vec3 at = player.position().add(com.civilcraft.slayer.Kit.flat(player.getLookAngle()).scale(4));
				act.blast(player, at, GOLD, 4.5, 10, 250, hit -> {
					hit.forEach(each -> {
						if (!Gear.resistsControl(each)) {
							each.setDeltaMovement(0, 1.0, 0);
							each.needsSync = true;
						}
					});
					Sfx.burst(level, at, ParticleTypes.CLOUD, 20, 0.3);
					Acts.sound(level, at, "block.anvil.land", 1.0, 0.8);
					if (hit.size() >= 3) {
						Tasks.later(12, () -> {
							Gear.nearby(level, at, 10, Gear.enemies(player)).forEach(each -> act.strike(player, each, 220));
							Sfx.circle(level, at.add(0, 0.5, 0), 10, ParticleTypes.END_ROD, 40);
							Acts.sound(level, at, "block.bell.resonate", 2.0, 1.0);
						});
					}
				});
			})), DAMAGE, 235, STRENGTH, 100, DEFENSE, 20);

		kit.tool(ItemKind.PICKAXE, "takings_pick", "Takings Pick", "A fair's float is counted twice and still comes out short. This counts what is underneath.",
			Kit.click("Count the Takings", 30, 20, "Counts what lies under the ground nearby. The six nearest ores of this world within 14 blocks flash gold for a moment.", player -> {
				ServerLevel level = player.level();
				Set<net.minecraft.world.level.block.Block> ores = new HashSet<>();
				ores().forEach(ore -> ores.add(Blk.of("cc:" + ore.blockId()).getBlock()));
				BlockPos mid = player.blockPosition();
				List<BlockPos> found = new ArrayList<>();
				for (BlockPos each : BlockPos.betweenClosed(mid.offset(-14, -14, -14), mid.offset(14, 14, 14))) {
					if (ores.contains(level.getBlockState(each).getBlock())) {
						found.add(each.immutable());
					}
				}
				found.sort((a, b) -> Double.compare(a.distSqr(mid), b.distSqr(mid)));
				for (int i = 0; i < Math.min(6, found.size()); i++) {
					Vec3 centre = Vec3.atCenterOf(found.get(i));
					Tasks.later(i * 4, () -> {
						Acts.sound(level, centre, "entity.experience_orb.pickup", 1.0, 1.4);
						Sfx.burst(level, centre, ParticleTypes.WAX_ON, 8, 0.4);
					});
				}
			}));
		kit.tool(ItemKind.TOOL_AXE, "tent_axe", "Tent Axe", "For cutting guy ropes in a hurry. It has always been in a hurry.", null, STRENGTH, 12);
		kit.tool(ItemKind.SHOVEL, "sawdust_spade", "Sawdust Spade", "Wide enough to put down a whole ring of it at once.", null, DEFENSE, 14);
		kit.tool(ItemKind.HOE, "midway_rake", "Midway Rake", "Rakes the rows into stripes. Everything here is in stripes.", null, HEALTH, 22);
		kit.tool(ItemKind.FISHING_ROD, "duck_rod", "Duck Rod", "A hook on a string for the stall where you fish up a number. Something else answers the number.", null, MAGIC_FIND, 18);

		kit.charm("torn_ticket", "Torn Ticket", Items.PAPER, "Half of one. The other half went through the gate and did not come back.",
			"Stand still for three seconds and you have 90 more Defense until you move.", player -> {
				long now = Tasks.tick();
				Stand stand = STANDING.get(player.getUUID());
				if (stand == null || stand.at().distanceToSqr(player.position()) > 0.25) {
					STANDING.put(player.getUUID(), new Stand(player.position(), now));
				} else if (now - stand.since() >= 60) {
					act.buff(player, "torn_ticket", 1.5, DEFENSE, 90);
				}
			}, HEALTH, 30, DEFENSE, 10);
		kit.charm("prize_goldfish", "Prize Goldfish", Items.COD, "It lives in a bag of water and has outlived three owners. It has never once looked well.",
			"Below a third of your health the fish thrashes and you have 120 more Speed.", player -> {
				if (Vitals.hp(player) < Vitals.maxHp(player) / 3) {
					act.buff(player, "prize_goldfish", 1.5, SPEED, 120);
				}
			}, HEALTH, 40, SPEED, 10);
		kit.food("toffee_apple", "Toffee Apple", Items.APPLE, "The shell is thick enough to hear. What is under it has been waiting.", "Eat",
			"Heals 25% of your health and gives 60 more Strength for 25 seconds.", 25, player -> {
				Acts.heal(player, 0.25);
				act.buff(player, "toffee_apple", 25, STRENGTH, 60);
			}, "minecraft:apple", 1, "minecraft:sugar", 2);
		kit.food("spun_sugar", "Spun Sugar", Items.SWEET_BERRIES, "A cloud on a stick. It is gone before it has finished being sweet.", "Eat",
			"Gives 45 more Speed and 40 more Intelligence for 40 seconds.", 40, player -> act.buff(player, "spun_sugar", 40, SPEED, 45, INTELLIGENCE, 40),
			"minecraft:sugar", 3, "minecraft:stick", 1);
		kit.odd("reentry_stamp", "Re-entry Stamp", Items.GOLD_NUGGET, "Pressed on the back of the hand at the gate. The ink says you may come back. It does not say to what.",
			Kit.click("Hand Stamp", 0, 3, "Stamps your hand where you stand. Use it again within a minute and you are back there, and everything within five blocks of the place you left is cut for 300.", player -> {
				ServerLevel level = player.level();
				long now = Tasks.tick();
				Stamp stamp = STAMPS.get(player.getUUID());
				if (stamp == null || stamp.level() != level || now - stamp.tick() > 1200) {
					STAMPS.put(player.getUUID(), new Stamp(level, player.position(), now));
					Acts.sound(player, "block.wool.place", 1.0, 0.8);
					player.sendSystemMessage(Txt.of("&7Stamped."));
					return;
				}
				STAMPS.remove(player.getUUID());
				Vec3 left = player.position();
				Gear.nearby(level, left, 5, Gear.enemies(player)).forEach(each -> act.strike(player, each, 300));
				Sfx.burst(level, left.add(0, 1, 0), ParticleTypes.FIREWORK, 20, 0.3);
				player.teleportTo(stamp.at().x, stamp.at().y, stamp.at().z);
				player.resetFallDistance();
				Acts.sound(player, "entity.enderman.teleport", 1.0, 1.6);
			}));

		creatures(kit);
		site("fairground_ticket_booth", "The Ticket Booth", 4, "fairground_queuer", "fairground_queuer", "fairground_barker");
		site("fairground_shooting_gallery", "The Shooting Gallery", 3, "fairground_barker", "fairground_queuer", "fairground_queuer");
		site("fairground_mirror_house", "The House of Mirrors", 3, "fairground_barker", "fairground_barker", "fairground_queuer");
		kit.loot("fairground_ticket_booth", Loot.drop("minecraft:paper", 3, 9, 0.8), Loot.drop("toffee_apple", 1, 3, 0.6), Loot.rare("torn_ticket", 0.02));
		kit.loot("fairground_shooting_gallery", Loot.drop("minecraft:gold_nugget", 4, 12, 0.7), Loot.drop("spun_sugar", 1, 3, 0.5), Loot.rare("prize_goldfish", 0.02));
		kit.loot("fairground_mirror_house", Loot.drop("minecraft:glass_bottle", 2, 6, 0.6), Loot.drop("division_scrap", 1, 3, 0.4), Loot.rare("reentry_stamp", 0.01));
		kit.loot("fairground_big_top", Loot.drop("minecraft:gold_ingot", 4, 12, 0.6), Loot.drop("spun_sugar", 2, 4, 0.8));
	}

	private void creatures(Kit kit) {
		queuer = kit.creature(MobType.define("fairground_queuer", EntityTypes.ZOMBIE).name("Queuer").hp(30).speed(1.0).every(20, mob -> {
			// It has a place in the line and keeps it. It only moves for somebody who comes right up to it.
			if (mob.getTarget() instanceof ServerPlayer player && player.distanceToSqr(mob) > 144) {
				mob.setTarget(null);
			}
		}), Look.suit("fairground_queuer").withHead());
		barker = kit.creature(MobType.define("fairground_barker", EntityTypes.STRAY).name("Barker").hp(24).equip(EquipmentSlot.MAINHAND, "minecraft:bow").every(60, mob -> {
			// Step right up. Whoever it calls is pulled over, and nothing is sold when they arrive.
			if (mob.getTarget() instanceof ServerPlayer player && player.distanceToSqr(mob) > 36 && player.distanceToSqr(mob) < 400) {
				Vec3 from = mob.position().add(0, 0.1, 0), to = player.position();
				Telegraph.line((ServerLevel) mob.level(), from, to, 1.4, 24, GOLD).onFire(() -> {
					if (player.isAlive() && player.distanceToSqr(mob) < 600) {
						Vec3 way = mob.position().subtract(player.position()).multiply(1, 0, 1).normalize();
						player.setDeltaMovement(way.x * 1.1, 0.3, way.z * 1.1);
						player.connection.send(new ClientboundSetEntityMotionPacket(player));
					}
				});
				Acts.sound(mob, "item.goat_horn.sound.4", 1.2, 1.3);
			}
		}), Look.suit("fairground_barker").withHead());
		MobType customer = kit.creature(MobType.define("fairground_last_customer", EntityTypes.VINDICATOR).name("Last Customer").hp(46).speed(1.1).scale(1.1)
			.equip(EquipmentSlot.MAINHAND, "minecraft:stick").every(50, mob -> {
				// It throws at whatever is standing in front of it. Coconut shy, and it has been practising.
				if (mob.getTarget() instanceof ServerPlayer player && player.distanceToSqr(mob) > 25 && player.distanceToSqr(mob) < 484) {
					Vec3 at = player.position();
					Telegraph.circle((ServerLevel) mob.level(), at, 2.6, 22, RED).onFire(() -> {
						if (player.isAlive() && player.position().distanceTo(at) <= 2.6) {
							Damage.deal(player, mob, Hit.mob(Vitals.maxHp(player) * 0.13).knockback(0));
						}
					});
					Acts.sound(mob, "entity.snowball.throw", 1.2, 0.7);
				}
			}), Look.suit("fairground_last_customer").withHead());
		local(queuer, 6);
		local(barker, 4);
		hunter(customer);
		body = kit.creature(CopyBoss.body("fairground_ringmasters_coat", "The Ringmaster's Coat", EntityTypes.ZOMBIE, 2.8), null);
	}

	@Override
	public CopyBoss boss(ServerLevel level, Vec3 centre, int participants) {
		return new RingmastersCoat(this, level, centre, participants);
	}

	/**
	 * The Ringmaster's Coat: a tailcoat with nobody in it that runs the fight as a show in three acts. The first is the chase lights,
	 * the spotlight and the cannon. The second brings a carousel arm round the ring. The third is the curtain, which closes from both
	 * sides and takes whoever stayed in the middle.
	 */
	private static final class RingmastersCoat extends CopyBoss {
		RingmastersCoat(Copy copy, ServerLevel level, Vec3 centre, int participants) {
			super(copy, body, level, centre, participants, rare("reentry_stamp", 0.08), rare("prize_goldfish", 0.04));
			basicAttack(pct(11), 1.7);
			move(chaseLights(), 1.6, 11);
			move(spotlight(), 1.8, 14);
			move(circles("Confetti Cannon", GOLD, 3, 19, Blk.of("cc:canvas_red"), target -> round(target.position(), 4, 5, boss().getRandom().nextDouble() * 6)), 1.4, 9);
			move(lanes("Cane Flourish", RED, 2.4, 21, target -> {
				List<Vec3> ends = new ArrayList<>();
				for (Vec3 each : everyone()) {
					Vec3 way = com.civilcraft.slayer.Kit.flat(each.subtract(boss().position()));
					for (double turn : new double[] {-0.4, 0, 0.4}) {
						Vec3 aim = new Vec3(way.x * Math.cos(turn) - way.z * Math.sin(turn), 0, way.x * Math.sin(turn) + way.z * Math.cos(turn));
						ends.add(boss().position());
						ends.add(boss().position().add(aim.scale(28)));
					}
				}
				return ends;
			}), 1.4, 8);
			move(carouselArm().fromPhase(2), 1.9, 16);
			move(curtainCall().fromPhase(3), 2.0, 20);
			phase(0.6, () -> {
				say("&6ACT TWO. The house lights come up. There is nobody in the seats.");
				call(barker, 2, 9);
			});
			phase(0.3, () -> {
				say("&cACT THREE. The coat takes a bow with nothing to bow with.");
				call(queuer, 3, 9);
			});
		}

		/** The bulbs round the ring go off one after another like a marquee, and then the inner ring runs the other way. */
		private Move chaseLights() {
			return Move.of("Chase Lights", (fight, target, windup) -> {
				Vec3 mid = centre();
				double turn = boss().getRandom().nextDouble() * Math.PI * 2;
				int n = 14, m = 8;
				for (int i = 0; i < n; i++) {
					double a = turn + Math.PI * 2 * i / n;
					Vec3 at = mid.add(Math.cos(a) * 14, 0, Math.sin(a) * 14);
					int step = i;
					Telegraph mark = Telegraph.circle(level(), at, 3.2, windup + i * 5, BULB);
					fight.mark(mark, () -> {
						fight.hit(mark, pct(15), 0.6, at);
						Acts.sound(boss(), "block.note_block.pling", 1.5, 0.6 + 0.06 * step);
					});
				}
				for (int j = 0; j < m; j++) {
					double a = turn - Math.PI * 2 * j / m;
					Vec3 at = mid.add(Math.cos(a) * 7, 0, Math.sin(a) * 7);
					int step = j;
					Telegraph mark = Telegraph.circle(level(), at, 2.8, windup + n * 5 + 8 + j * 5, GOLD);
					fight.mark(mark, () -> {
						fight.hit(mark, pct(15), 0.6, at);
						Acts.sound(boss(), "block.note_block.pling", 1.5, 1.4 - 0.06 * step);
					});
				}
			});
		}

		/** One person is picked out and everyone else in the tent is in the dark. Whoever is outside the light when it lands is struck. */
		private Move spotlight() {
			return Move.of("Spotlight", (fight, target, windup) -> {
				Vec3 at = target.position();
				Telegraph.circle(level(), at, 4.5, windup + 10, BULB);
				Telegraph dark = Telegraph.ring(level(), at, 4.5, 44, windup + 10, DARK);
				fight.mark(dark, () -> {
					fight.hit(dark, pct(34), 0.7, at);
					Sfx.circle(level(), at.add(0, 0.4, 0), 4.5, ParticleTypes.END_ROD, 24);
					Acts.sound(boss(), "block.beacon.deactivate", 2, 1.2);
				});
				Acts.sound(boss(), "block.beacon.activate", 2, 1.5);
			});
		}

		/** Two arms sweep the ring like a ride's, a twelfth of a turn at a time. Run with them or stand where they have been. */
		private Move carouselArm() {
			return Move.of("Carousel Arm", (fight, target, windup) -> {
				Vec3 at = boss().position();
				double start = boss().getRandom().nextDouble() * Math.PI * 2;
				for (int i = 0; i < 12; i++) {
					for (int arm = 0; arm < 2; arm++) {
						double a = start + i * Math.PI / 6 + arm * Math.PI;
						Vec3 end = at.add(Math.cos(a) * 26, 0, Math.sin(a) * 26);
						Telegraph mark = Telegraph.line(level(), at, end, 3.0, windup + i * 7, arm == 0 ? GOLD : RED);
						fight.mark(mark, () -> {
							fight.hit(mark, pct(18), 0.9, at);
							Acts.sound(boss(), "block.note_block.chime", 1.2, 0.7);
						});
					}
				}
			});
		}

		/** The curtain closes. Strips of the ring go one from each side and nearer the middle every time, and the last is the middle itself. */
		private Move curtainCall() {
			return Move.of("Curtain Call", (fight, target, windup) -> {
				Vec3 mid = centre();
				double turn = boss().getRandom().nextDouble() * Math.PI;
				Vec3 along = new Vec3(Math.cos(turn), 0, Math.sin(turn)), across = new Vec3(-along.z, 0, along.x);
				int i = 0;
				for (double off = 22; off >= 0; off -= 4.4) {
					for (int side = -1; side <= 1; side += 2) {
						if (off == 0 && side == 1) {
							continue;
						}
						Vec3 centreLine = mid.add(across.scale(off * side));
						Vec3 a = centreLine.subtract(along.scale(26)), b = centreLine.add(along.scale(26));
						Telegraph mark = Telegraph.line(level(), a, b, 4.4, windup + i * 12, RED);
						fight.mark(mark, () -> {
							fight.hit(mark, pct(17), 0.6, centreLine);
							Acts.sound(boss(), "block.wool.fall", 2, 0.7);
						});
					}
					i++;
				}
			});
		}

		@Override
		protected void dress() {
			hideBody(boss());
			BlockState coat = Blk.of("red_concrete"), shade = Blk.of("red_terracotta"), shirt = Blk.of("white_concrete"), black = Blk.of("black_concrete"), bulb = Blk.of("shroomlight"),
				gold = Blk.of("gold_block"), cuff = Blk.of("quartz_block");
			Body shape = Body.on(boss())
				.block(coat, 0, 4.4, 0, 3.4f, 5.2f, 1.8f).block(shade, 0, 2.2, 0, 3.4f, 1.2f, 1.8f)
				.block(shirt, 0, 5.0, 0.86, 1.2f, 3.8f, 0.12f).block(black, -0.8, 6.3, 0.96, 0.6f, 2.0f, 0.12f, 12f).block(black, 0.8, 6.3, 0.96, 0.6f, 2.0f, 0.12f, -12f)
				.block(black, 0, 7.1, 1.0, 1.6f, 0.4f, 0.12f).block(gold, 0, 5.4, 0.97, 0.2f, 0.2f, 0.1f).block(gold, 0, 4.4, 0.97, 0.2f, 0.2f, 0.1f).block(gold, 0, 3.4, 0.97, 0.2f, 0.2f, 0.1f)
				.block(coat, -2.4, 5.0, 0, 1.2f, 3.8f, 1.2f).block(coat, 2.4, 5.0, 0, 1.2f, 3.8f, 1.2f)
				.block(cuff, -2.4, 2.9, 0, 1.4f, 0.5f, 1.4f).block(cuff, 2.4, 2.9, 0, 1.4f, 0.5f, 1.4f)
				.block(shirt, -2.4, 2.1, 0, 0.9f, 0.9f, 0.9f).block(shirt, 2.4, 2.1, 0, 0.9f, 0.9f, 0.9f)
				.block(coat, -0.9, 0.2, -1.1, 1.4f, 3.6f, 0.3f).block(coat, 0.9, 0.2, -1.1, 1.4f, 3.6f, 0.3f)
				.block(black, 0, 8.6, 0, 2.2f, 0.4f, 2.2f).block(black, 0, 9.5, 0, 1.6f, 1.6f, 1.6f).block(gold, 0, 8.9, 0, 1.7f, 0.25f, 1.7f);
			for (int i = 0; i < 5; i++) {
				double y = 2.4 + i * 1.0;
				shape.block(bulb, -1.72, y, 0.8, 0.28f, 0.28f, 0.28f).block(bulb, 1.72, y, 0.8, 0.28f, 0.28f, 0.28f);
			}
			for (int i = 0; i < 4; i++) {
				shape.block(bulb, -1.55, 0.3 + i * 0.9, -1.2, 0.28f, 0.28f, 0.28f).block(bulb, 1.55, 0.3 + i * 0.9, -1.2, 0.28f, 0.28f, 0.28f);
			}
			shape.start();
			onCleanup(shape::stop);
		}
	}
}
