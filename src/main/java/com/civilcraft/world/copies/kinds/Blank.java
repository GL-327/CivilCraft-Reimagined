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
import com.civilcraft.world.protect.Protection;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.protocol.game.ClientboundBlockUpdatePacket;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

/**
 * Copy 13, Blank. Nothing of the original is left. The system lost its readings here and filed an empty page, and the page has
 * started drawing itself: white ground with its edges and contours inked in, shading hatched on the slopes, mountains drawn half way
 * up and left as outlines in the air, places rubbed out down to the desk underneath and a forest that is only scribble. One red
 * pencil has been round marking what it does not like. Lines are faint pencil until you come near, and then they are inked.
 */
public final class Blank extends Copy {
	private static final String[] PARTS = {"margin", "half_drawn", "rubbed_out", "scribble_wood", "dog_ears"};
	private static final int INK = 0x141418;
	private static final int RED = 0xC8282C;
	private static final int GREY = 0x9A9AA0;
	private static final Map<UUID, Vec3> STILL_AT = new HashMap<>();
	private static final Map<UUID, Long> STILL_SINCE = new HashMap<>();
	private static final Set<UUID> FADED = new HashSet<>();
	private static final Map<UUID, LinkedHashMap<LivingEntity, Long>> DOTS = new HashMap<>();
	private static final Map<UUID, Set<Long>> INKED = new HashMap<>();
	private static MobType scribbler;
	private static MobType outline;
	private static MobType body;

	public Blank() {
		super("13", "Blank", -3, 0xE8E4DA);
	}

	@Override
	public String arrival() {
		return "Reading: none. The page is filling itself in.";
	}

	@Override
	public List<String> biomes() {
		return List.of(PARTS);
	}

	@Override
	public List<String> rock() {
		return List.of("cc:blank_paper", "cc:cross_hatch");
	}

	@Override
	public String bossPlace() {
		return "blank_drafting_table";
	}

	@Override
	public Land land(long seed, Ground original) {
		return new Page(seed);
	}

	/**
	 * A ream of paper laid on a desk. The top sheet rolls in low hills in the margin, climbs to mountains that are drawn solid half
	 * way and are only contour lines above that, is rubbed through to the desk in round holes with strips left across them, goes
	 * rough under the scribbled wood and lies in stacked sheets whose corners have curled up into arches. Every contour is a pencil
	 * line, every slope is hatched and the edge of each part of the page is ruled in ink.
	 */
	private static final class Page extends Land {
		private static final int STEP = 7;
		private static final int POOL = 71;
		private static final int DESK = -58;
		private final BlockState paper = b("cc:blank_paper"), ink = b("cc:drawn_ink"), pencil = b("cc:pencil_mark"), hatch = b("cc:cross_hatch"), red = b("red_concrete"),
			smudge = b("light_gray_concrete"), crumb = b("white_concrete"), desk = b("dark_oak_planks"), grain = b("stripped_dark_oak_log[axis=x]"), bedrock = b("bedrock"),
			water = b("water"), air = b("air"), dot = b("black_carpet"), wool = b("black_wool"), redWool = b("red_wool");

		Page(long seed) {
			super(seed);
		}

		@Override
		public int seaLevel() {
			return POOL + 1;
		}

		/** The page at one spot before anything is cut from it: its height, which part it is in and how far into that part. */
		private record Shape(double h, int kind, double blend, double edge, double cut) {
		}

		private Shape shape(double x, double z) {
			Noise.Cell cell = Noise.cell(seed ^ 1, x, z, 230);
			int kind = (int) (cell.roll(1) * PARTS.length);
			double blend = Noise.step(2, 46, cell.edge());
			double base = 84 + 18 * Noise.layers(seed ^ 2, x, z, 300, 3);
			double own = switch (kind) {
				case 1 -> base + 6 + 150 * Math.pow(Noise.ridge(seed ^ 11, x, z, 150), 1.8) + 36 * Math.pow(Noise.ridge(seed ^ 12, x, z, 60), 2);
				case 2 -> base + 10 + 14 * Noise.layers(seed ^ 21, x, z, 90, 2);
				case 3 -> base + 12 + 30 * Noise.layers(seed ^ 31, x, z, 70, 3);
				case 4 -> 9 * Math.floor((base + 16 + 64 * (0.5 + 0.5 * Noise.layers(seed ^ 41, x, z, 160, 2))) / 9);
				default -> base + 8 * Noise.layers(seed ^ 3, x, z, 80, 2);
			};
			double h = Noise.mix(base, own, blend);
			double cut = kind == 1 ? Noise.mix(h + 1, base + 30 + 46 * (0.5 + 0.5 * Noise.at(seed ^ 13, x, z, 110)), blend) : 9999;
			return new Shape(h, kind, blend, cell.edge(), cut);
		}

		/** How far a spot is rubbed out: above 0.34 the edge is worn down, above 0.44 it is gone to the desk. */
		private double rubbed(int x, int z, Shape s) {
			return s.kind != 2 ? 0 : (Noise.at(seed ^ 22, x, z, 52) + 0.35 * Noise.at(seed ^ 23, x, z, 17)) * s.blend;
		}

		/** A corner of the top sheet curled up off the page, rolled over its own hinge. */
		private record Curl(double hinge, double radius, double u, boolean rim) {
			boolean at(int y) {
				double middle = hinge + radius, d = Math.sqrt(u * u + (y - middle) * (y - middle));
				if (Math.abs(d - radius) > 1.05) {
					return false;
				}
				double a = Math.atan2(u, middle - y);
				if (a < 0) {
					a += Math.PI * 2;
				}
				return a > 0.3 && a < Math.PI * 1.35;
			}

			int highest() {
				for (int y = (int) (hinge + radius * 2 + 2); y >= (int) hinge; y--) {
					if (at(y)) {
						return y;
					}
				}
				return Integer.MIN_VALUE;
			}
		}

		private Curl curl(int x, int z, Shape s) {
			if (s.kind != 4 || s.blend < 0.7) {
				return null;
			}
			Noise.Cell cell = Noise.cell(seed ^ 42, x, z, 70);
			if (cell.roll(1) > 0.55) {
				return null;
			}
			double a = cell.roll(2) * Math.PI * 2, r = 8 + cell.roll(3) * 12, half = 10 + cell.roll(4) * 12;
			double dx = x - cell.x(), dz = z - cell.z();
			double u = dx * Math.cos(a) + dz * Math.sin(a), v = -dx * Math.sin(a) + dz * Math.cos(a);
			if (Math.abs(v) > half || u < -r - 2 || u > r + 2) {
				return null;
			}
			return new Curl(Math.round(shape(cell.x(), cell.z()).h) + 1, r, u, Math.abs(v) > half - 1.2);
		}

		/** Everything one column needs to know. */
		private final class Here {
			final Shape s;
			final int top;
			final int solid;
			final boolean wire;
			final boolean ring;
			final boolean contour;
			final boolean steep;
			final boolean cliff;
			final boolean edge;
			final int hole;
			final Curl curl;

			Here(int x, int z) {
				s = shape(x, z);
				double sx = shape(x + 1, z).h, sz = shape(x, z + 1).h;
				int band = (int) Math.floor(s.h / STEP);
				contour = band != (int) Math.floor(sx / STEP) || band != (int) Math.floor(sz / STEP);
				double slope = Math.abs(s.h - sx) + Math.abs(s.h - sz);
				steep = slope > 2.2;
				cliff = slope > 5;
				edge = s.edge < 1.6;
				double e = rubbed(x, z, s);
				int h = (int) Math.round(s.h);
				if (e > 0.44) {
					hole = Noise.ridge(seed ^ 24, x, z, 38) > 0.88 ? 3 : 2;
				} else if (e > 0.34) {
					hole = 1;
					h -= (int) ((e - 0.34) / 0.1 * 7);
				} else {
					hole = 0;
				}
				top = h;
				wire = s.kind == 1 && s.h > s.cut + 1;
				solid = wire ? (int) Math.round(s.cut) : h;
				ring = wire && (contour || Noise.ridge(seed ^ 11, x, z, 150) > 0.975);
				curl = curl(x, z, s);
			}

			int surface() {
				int ground = hole == 2 ? DESK : hole == 3 ? top : wire && !ring ? solid : top;
				return curl == null ? ground : Math.max(ground, curl.highest());
			}
		}

		@Override
		public int surface(int x, int z) {
			return new Here(x, z).surface();
		}

		@Override
		public int biome(int x, int z) {
			return (int) (Noise.cell(seed ^ 1, x, z, 230).roll(1) * PARTS.length);
		}

		@Override
		public void column(Column c) {
			Here h = new Here(c.x, c.z);
			c.set(c.minY, bedrock);
			c.fill(c.minY + 1, DESK - 1, desk);
			// The desk has a grain to it, which you only see from the bottom of a hole.
			c.set(DESK, Math.floorMod(c.z, 5) == 0 ? grain : desk);
			if (h.hole == 2) {
				return;
			}
			if (h.hole == 3) {
				// A strip the eraser missed, still hanging across the hole.
				c.fill(h.top - 3, h.top, paper);
				c.set(h.top - 3, smudge);
				c.set(h.top, h.contour ? pencil : paper);
				return;
			}
			int top = h.solid;
			c.fill(DESK + 1, top, paper);
			// The ream: a pencil line every thirteen sheets, hatching every so often between.
			for (int y = DESK + 4; y < top - 3; y++) {
				if (Math.floorMod(y, 13) == 0) {
					c.set(y, pencil);
				} else if (Math.floorMod(y + c.x / 7, 31) == 0) {
					c.set(y, hatch);
				}
			}
			if (h.wire) {
				// Drawn this far and no further. The pencil stops in a hard line and only the contours go on up.
				c.set(top, ink);
				if (h.ring) {
					c.set(h.top, h.contour ? pencil : ink);
				}
			} else if (h.edge) {
				c.set(top, ink);
				c.set(top - 1, ink);
			} else if (h.hole == 1) {
				c.set(top, smudge);
				if (Noise.at(seed ^ 25, c.x, c.z, 5) > 0.3) {
					c.set(top - 1, smudge);
				}
			} else if (h.s.kind == 4 && h.cliff) {
				// The edge of a sheet is a ruled line, two thick.
				c.set(top, ink);
				c.set(top - 1, ink);
				c.fill(top - 6, top - 2, hatch);
			} else if (h.contour) {
				c.set(top, pencil);
			} else if (h.steep) {
				c.fill(top - 3, top, hatch);
			} else if (h.s.kind == 3) {
				c.set(top, Noise.at(seed ^ 32, c.x, c.z, 24) > 0.35 ? paper : hatch);
			}
			if (!h.wire && h.hole == 0 && top < POOL && rubbed(c.x, c.z, h.s) < 0.2) {
				// Ink has run into the low places and stayed.
				c.fill(top + 1, POOL, water);
			}
			if (h.curl != null) {
				for (int y = (int) h.curl.hinge; y <= h.curl.hinge + h.curl.radius * 2 + 2; y++) {
					if (h.curl.at(y)) {
						c.set(y, h.curl.rim ? ink : h.curl.at(y + 1) ? paper : pencil);
					}
				}
			}
		}

		@Override
		public void dress(Dresser d) {
			d.scatter(0.5, 0, (x, y, z) -> {
				if (d.get(x, y - 1, z).isAir() || !d.get(x, y, z).isAir()) {
					return;
				}
				int roll = d.random.nextInt(10);
				if (roll < 4) {
					// A tree as a child draws one: a stick and a circle, the circle never quite closed.
					int tall = d.range(5, 9);
					d.post(x, y, z, tall, ink);
					double r = d.range(2.5, 4.0);
					drawn(d, x, y + tall + r * 0.8, z, r, ink, 0.9);
					drawn(d, x, y + tall + r * 0.8, z, r * 0.6, ink, 0.6);
				} else if (roll < 8) {
					d.patch(x, y, z, 4, 7, dot);
				} else {
					// Somebody marked this spot in red and did not say why.
					redCircle(d, x, z, d.range(3.0, 6.0));
				}
			});
			d.scatter(0.22, 1, (x, y, z) -> {
				// Construction lines, left up when the mountain was not.
				int tall = d.range(30, 60);
				double lx = d.range(-3.0, 3.0), lz = d.range(-3.0, 3.0);
				d.beam(x, y - 1, z, x + lx, y + tall, z + lz, 0.5, 0.5, pencil);
				double a = d.range(0.0, Math.PI);
				d.beam(x + lx - Math.cos(a) * 12, y + tall - 4, z + lz - Math.sin(a) * 12, x + lx + Math.cos(a) * 12, y + tall - 4, z + lz + Math.sin(a) * 12, 0.5, 0.5, ink);
			});
			d.scatter(0.35, 1, (x, y, z) -> {
				// A stroke that was started in the air and never finished.
				double a = d.range(0.0, Math.PI * 2), up = d.range(12.0, 40.0), long_ = d.range(7.0, 13.0);
				d.beam(x, y + up, z, x + Math.cos(a) * long_, y + up + d.range(-4.0, 4.0), z + Math.sin(a) * long_, 0.6, 0.3, ink);
			});
			d.scatter(1.2, 2, (x, y, z) -> {
				// Eraser crumbs rolled up at the edges and dropping off the strips into the holes.
				for (int[] side : new int[][] {{1, 0}, {-1, 0}, {0, 1}, {0, -1}}) {
					if (d.get(x + side[0], y - 1, z + side[1]).isAir() && d.get(x + side[0], y - 4, z + side[1]).isAir()) {
						d.hang(x + side[0], y - 2, z + side[1], d.range(2, 7), d.random.nextInt(3) == 0 ? smudge : crumb);
						return;
					}
				}
				if (d.random.nextInt(3) == 0) {
					d.blob(x, y, z, d.range(0.8, 1.6), 0.7, d.range(0.8, 1.6), 0.4, true, d.random.nextBoolean() ? crumb : smudge);
				}
			});
			d.scatter(0.9, 3, (x, y, z) -> {
				if (d.get(x, y - 1, z).isAir()) {
					return;
				}
				// A tree done in a hurry: one line up and a scribble on top that went round and round.
				int tall = d.range(8, 15);
				double lean = d.range(-2.0, 2.0);
				d.beam(x, y - 1, z, x + lean, y + tall, z - lean, 0.7, 0.5, ink);
				double cx = x + lean, cy = y + tall + 2, cz = z - lean, r = d.range(3.5, 6.0);
				double px = cx, py = cy, pz = cz;
				for (int i = 0; i < 16; i++) {
					double nx = cx + d.range(-r, r), ny = cy + d.range(-r * 0.7, r * 0.7), nz = cz + d.range(-r, r);
					d.beam(px, py, pz, nx, ny, nz, 0.4, 0.4, i % 5 == 4 ? wool : ink);
					px = nx;
					py = ny;
					pz = nz;
				}
				for (int i = 0; i < 3; i++) {
					d.hang((int) Math.round(cx + d.range(-r, r)), (int) Math.round(cy - r * 0.7) - 1, (int) Math.round(cz + d.range(-r, r)), d.range(2, 6), ink);
				}
			});
			d.scatter(0.4, 4, (x, y, z) -> {
				int roll = d.random.nextInt(3);
				if (roll == 0) {
					redCircle(d, x, z, d.range(5.0, 9.0));
				} else if (roll == 1) {
					// Crossed out, the whole hill.
					double a = d.range(0.0, Math.PI), r = d.range(6.0, 11.0);
					for (double turn : new double[] {a + Math.PI / 4, a - Math.PI / 4}) {
						for (double t = -r; t <= r; t += 0.7) {
							int px = (int) Math.round(x + Math.cos(turn) * t), pz = (int) Math.round(z + Math.sin(turn) * t);
							d.set(px, d.top(px, pz), pz, red);
						}
					}
				} else {
					// Underlined, twice.
					double a = d.range(0.0, Math.PI);
					for (int line = 0; line < 2; line++) {
						for (double t = -12; t <= 12; t += 0.7) {
							int px = (int) Math.round(x + Math.cos(a) * t - Math.sin(a) * line * 2), pz = (int) Math.round(z + Math.sin(a) * t + Math.cos(a) * line * 2);
							d.set(px, d.top(px, pz), pz, line == 0 ? red : redWool);
						}
					}
				}
			});
		}

		/** A circle drawn in one stroke that does not quite meet itself. */
		private void drawn(Dresser d, double cx, double cy, double cz, double r, BlockState state, double share) {
			double start = d.range(0.0, Math.PI * 2);
			for (double a = 0; a < Math.PI * 2 * share + 0.6; a += 0.5 / r) {
				d.set((int) Math.round(cx + Math.cos(start + a) * r), (int) Math.round(cy + Math.sin(start + a) * r * 0.9), (int) Math.round(cz), state);
				d.set((int) Math.round(cx), (int) Math.round(cy + Math.sin(start + a + 1) * r * 0.9), (int) Math.round(cz + Math.cos(start + a + 1) * r), state);
			}
		}

		private void redCircle(Dresser d, int x, int z, double r) {
			for (double a = 0; a < Math.PI * 2.1; a += 0.6 / r) {
				int px = (int) Math.round(x + Math.cos(a) * r), pz = (int) Math.round(z + Math.sin(a) * r);
				d.set(px, d.top(px, pz), pz, red);
			}
		}
	}

	@Override
	protected void content(Kit kit) {
		Acts act = kit.acts();
		kit.block("blank_paper", "Blank Page", 0.8, 0, "There is nothing on it yet. Give it a minute.");
		kit.block("drawn_ink", "Drawn Ink", 1.2, 0, "A line somebody was sure of.");
		kit.block("pencil_mark", "Pencil Mark", 0.6, 0, "A line somebody was not sure of. Come closer and it makes up its mind.");
		kit.block("cross_hatch", "Cross Hatching", 1.0, 0, "Shade, done the slow way.");
		kit.ore("inkstone", "Inkstone", 0, 20, 220, 0, Items.INK_SAC, "Grind it with a little water and you can write with it. It would rather you did.");
		kit.ore("graphene_shale", "Graphene Shale", 1, 0, 180, 0, Items.FLINT, "Sheets of lead one thick, stacked in the dark. It leaves a mark on everything.");
		kit.ore("chalkheart", "Chalkheart", 2, -30, 120, 5, Items.BONE_MEAL, "The white in the middle of the page. Break it and the page gets whiter.");
		kit.ore("erasure", "Erasure", 3, -55, 60, 3, Items.CLAY_BALL, "Hold a piece and your fingers forget what they were doing.");
		kit.part("draft_corner", "Corner of the First Draft", Items.PAPER, "Torn off the first thing ever drawn here. It has been rubbed out and gone over so often it is nearly felt.");

		kit.armour("linework", "Linework", new String[] {"Drawn Face", "Outlined Plate", "Ruled Greaves", "Sketched Boots"}, 0xF0EEE8, 0.95,
				"White plates with the edges inked in. Somebody else filled in the middle.", DEFENSE, 40, INTELLIGENCE, 40)
			.two("Clean Lines. +30 Defense and +40 Intelligence.", DEFENSE, 30, INTELLIGENCE, 40)
			.four("Not Yet Drawn: stand still for two seconds and you fade back into the page. Nothing can find you until you move. The first hit after that is a fresh line for 300.", HEALTH, 40)
			.always(player -> {
				UUID id = player.getUUID();
				long now = Tasks.tick();
				Vec3 was = STILL_AT.get(id);
				if (was == null || was.distanceToSqr(player.position()) > 0.01) {
					STILL_AT.put(id, player.position());
					STILL_SINCE.put(id, now);
					return;
				}
				if (now - STILL_SINCE.getOrDefault(id, now) >= 40) {
					Acts.effect(player, MobEffects.INVISIBILITY, 1.5, 1);
					if (FADED.add(id)) {
						Acts.sound(player, "item.book.page_turn", 0.8, 0.7);
					}
					for (Mob mob : player.level().getEntitiesOfClass(Mob.class, player.getBoundingBox().inflate(24), each -> each.getTarget() == player)) {
						mob.setTarget(null);
					}
				}
			})
			.on(1, Kit.onHit("Fresh Line", 0, "With the whole set worn, the first hit after you have faded into the page cuts again for 300.", (player, target) -> {
				if (Gear.setForm(player, "linework") > 0 && FADED.remove(player.getUUID())) {
					act.strike(player, target, 300);
					Beam.fire(player.level(), player.getEyePosition(), target.getEyePosition(), new Beam.Options(INK, 0.1f, 8, true));
				}
			})).winged().make();

		kit.gear("ruling_edge", "Ruling Edge", ItemKind.SWORD, true, "A steel rule with an edge on it. It cannot draw a curve and does not want to.",
			List.of(Kit.click("Rule Off", 60, 10, "Rules a line twenty blocks long across your front. For six seconds nothing hostile crosses it: whatever tries is thrown back and cut.", player -> {
				ServerLevel level = player.level();
				Vec3 way = com.civilcraft.slayer.Kit.flat(player.getLookAngle()), side = new Vec3(-way.z, 0, way.x), mid = player.position().add(way.scale(4));
				Telegraph.line(level, mid.subtract(side.scale(10)), mid.add(side.scale(10)), 0.8, 120, INK);
				Map<LivingEntity, Double> sides = new HashMap<>();
				Map<LivingEntity, Integer> cut = new HashMap<>();
				int[] age = {0};
				Tasks.Handle hold = Tasks.every(4, () -> {
					age[0] += 4;
					for (LivingEntity each : Gear.nearby(level, mid, 12, Gear.enemies(player))) {
						Vec3 off = each.position().subtract(mid);
						double along = off.dot(side), across = off.dot(way);
						if (Math.abs(along) > 10) {
							continue;
						}
						double own = sides.computeIfAbsent(each, key -> across >= 0 ? 1.0 : -1.0);
						if (Math.abs(across) < 1.4 || Math.signum(across) != own) {
							if (!Gear.resistsControl(each)) {
								each.setDeltaMovement(way.x * own * 0.9, 0.3, way.z * own * 0.9);
								each.needsSync = true;
							}
							if (age[0] - cut.getOrDefault(each, -99) >= 20) {
								cut.put(each, age[0]);
								act.strike(player, each, 160);
							}
						}
					}
				});
				Tasks.later(120, hold::cancel);
				Acts.sound(player, "item.book.page_turn", 1, 1.6);
			})), DAMAGE, 198, STRENGTH, 86, CRIT_DAMAGE, 45, DEFENSE, 20);
		kit.gear("scratching_knife", "Scratching Knife", ItemKind.DAGGER, false, "For taking out a line that should not be there. It does not ask which.",
			List.of(Kit.onHit("Rub Out", 0, "Each hit rubs out a little more of what is left: a second cut worth 6% of the health it still has, up to 600.", (player, target) -> {
				act.strike(player, target, Math.min(600, Vitals.hp(target) * 0.06 / power()));
				Sfx.burst(player.level(), target.getEyePosition(), ParticleTypes.WHITE_ASH, 8, 0.05);
			})), DAMAGE, 118, STRENGTH, 58, CRIT_CHANCE, 22, SPEED, 10);
		kit.gear("inkwell", "Inkwell", ItemKind.MACE, false, "Cut glass, full to the brim and very heavy. It has never spilled. It is waiting.",
			List.of(Kit.onHit("Full Stop", 0, "Every third hit is a full stop. The enemy stops dead where it stands for a second and a half and takes 220 more.", (player, target) -> {
				if (!Acts.every(player, "blank_full_stop", 3)) {
					return;
				}
				act.strike(player, target, 220);
				if (!Gear.resistsControl(target)) {
					target.setDeltaMovement(0, Math.min(0, target.getDeltaMovement().y), 0);
					target.needsSync = true;
					Acts.effect(target, MobEffects.SLOWNESS, 1.5, 10);
				}
				Sfx.burst(player.level(), target.position().add(0, 1, 0), ParticleTypes.SQUID_INK, 18, 0.1);
				Acts.sound(target, "block.glass.hit", 1, 0.5);
			})), DAMAGE, 246, STRENGTH, 104, DEFENSE, 25);
		kit.gear("tracing_bow", "Tracing Bow", ItemKind.BOW, false, "Strung with a line of thread rubbed in graphite. Everything it touches is joined to everything else.",
			List.of(Kit.onHit("Join the Dots", 0, "Each arrow puts a dot on what it hits. Three dots on three enemies inside five seconds and lines join them, cutting everything they cross for 260.", (player, target) -> {
				long now = Tasks.tick();
				LinkedHashMap<LivingEntity, Long> dots = DOTS.computeIfAbsent(player.getUUID(), key -> new LinkedHashMap<>());
				dots.entrySet().removeIf(each -> !each.getKey().isAlive() || now - each.getValue() > 100);
				dots.put(target, now);
				Sfx.burst(player.level(), target.getEyePosition(), ParticleTypes.SQUID_INK, 6, 0.02);
				if (dots.size() < 3) {
					return;
				}
				List<LivingEntity> corners = new ArrayList<>(dots.keySet());
				dots.clear();
				Set<LivingEntity> cut = new HashSet<>();
				for (int i = 0; i < corners.size(); i++) {
					Vec3 from = corners.get(i).getBoundingBox().getCenter(), to = corners.get((i + 1) % corners.size()).getBoundingBox().getCenter();
					Beam.fire(player.level(), from, to, new Beam.Options(INK, 0.12f, 14, true));
					cut.addAll(Gear.along(player, from, to, 1.0));
				}
				cut.forEach(each -> act.strike(player, each, 260));
				Acts.sound(player, "ui.cartography_table.take_result", 1, 1.2);
			})), DAMAGE, 178, STRENGTH, 70, CRIT_CHANCE, 14, CRIT_DAMAGE, 40);
		kit.gear("red_pencil", "The Red Pencil", ItemKind.STAFF, false, "The only colour in the place. It is used for saying no.",
			List.of(Kit.click("Cross It Out", 65, 7, "Marks a red cross eight blocks wide where you look. A second later both strokes cut for 240. Whatever stands where they meet is cut by both.", player -> {
				ServerLevel level = player.level();
				Vec3 at = Acts.aim(player, 24), way = com.civilcraft.slayer.Kit.flat(player.getLookAngle());
				for (double turn : new double[] {Math.PI / 4, -Math.PI / 4}) {
					Vec3 stroke = com.civilcraft.slayer.Kit.rotate(way, turn).scale(4), from = at.subtract(stroke), to = at.add(stroke);
					Telegraph.line(level, from, to, 1.4, 20, RED).onFire(() -> Gear.along(player, from.add(0, 0.5, 0), to.add(0, 0.5, 0), 1.2).forEach(each -> act.strike(player, each, 240)));
				}
				Acts.sound(player, "ui.cartography_table.take_result", 1, 0.8);
			})), DAMAGE, 84, INTELLIGENCE, 224);

		kit.tool(ItemKind.PICKAXE, "graphite_pick", "Graphite Pick", "A pencil sharpened to a point at both ends. It wears down as it goes, like everything here.", null, INTELLIGENCE, 25);
		kit.tool(ItemKind.TOOL_AXE, "guillotine_axe", "Guillotine Axe", "The blade off a paper guillotine, on a handle. It cuts square and only square.", null, STRENGTH, 12);
		kit.tool(ItemKind.SHOVEL, "blotting_spade", "Blotting Spade", "Soaks up what it digs. Wring it out over somewhere you do not mind.", null, DEFENSE, 15);
		kit.tool(ItemKind.HOE, "margin_hoe", "Margin Hoe", "Keeps a straight edge down the side of everything.", null, HEALTH, 25);
		kit.tool(ItemKind.FISHING_ROD, "line_rod", "Line Rod", "Fish in the ink. Whatever bites was drawn a minute ago.", null, INTELLIGENCE, 20);

		kit.charm("rubber_crumb", "Rubber Crumb", Items.SNOWBALL, "All that is left of an eraser that did a great deal of work.",
			"Every twenty seconds a spare layer is drawn over you. The next blows rub that off first.", player -> {
				if (Acts.every(player, "blank_crumb", 40)) {
					Acts.effect(player, MobEffects.ABSORPTION, 20, 2);
				}
			}, DEFENSE, 20, HEALTH, 20);
		kit.charm("margin_note", "Margin Note", Items.PAPER, "Written down the side in very small letters: keep to the lines.",
			"While you stand on a drawn line you have 30 more Speed and 20 more Strength.", player -> {
				var under = player.level().getBlockState(player.blockPosition().below()).getBlock();
				if (under == Blk.of("cc:drawn_ink").getBlock() || under == Blk.of("cc:pencil_mark").getBlock() || under == Blk.of("cc:cross_hatch").getBlock()) {
					act.buff(player, "margin_note", 1, SPEED, 30, STRENGTH, 20);
				}
			}, SPEED, 8, INTELLIGENCE, 30);
		kit.food("rice_paper_roll", "Rice Paper Roll", Items.BREAD, "You can read the paper through the roll. It says lunch.", "Eat",
			"+40 Defense and +10 Speed for 30 seconds.", 25, player -> act.buff(player, "rice_paper_roll", 30, DEFENSE, 40, SPEED, 10), "minecraft:paper", 2, "minecraft:carrot", 1);
		kit.food("ink_noodles", "Ink Noodles", Items.MUSHROOM_STEW, "Black noodles in black broth. Do not wear anything white.", "Eat",
			"+60 Intelligence and +10 Ability Damage for 30 seconds.", 25, player -> act.buff(player, "ink_noodles", 30, INTELLIGENCE, 60, ABILITY_DAMAGE, 10),
			"minecraft:ink_sac", 1, "minecraft:wheat", 2, "minecraft:bowl", 1);
		kit.odd("last_eraser", "The Last Eraser", Items.SNOWBALL, "Worn to a stub on one corner. There is enough for a few more doors.",
			Kit.click("Rub Through", 0, 30, "Rubs a hole two wide and three high through up to six blocks of wall in front of you. It is drawn back in after ten seconds.", player -> {
				ServerLevel level = player.level();
				Vec3 way = com.civilcraft.slayer.Kit.flat(player.getLookAngle()), side = new Vec3(-way.z, 0, way.x);
				Map<BlockPos, BlockState> taken = new LinkedHashMap<>();
				for (int deep = 1; deep <= 6; deep++) {
					for (int across = 0; across < 2; across++) {
						for (int up = 0; up < 3; up++) {
							BlockPos at = BlockPos.containing(player.position().add(way.scale(deep + 0.5)).add(side.scale(across - 0.5)).add(0, up + 0.1, 0));
							BlockState was = level.getBlockState(at);
							if (was.isAir() || taken.containsKey(at) || level.getBlockEntity(at) != null || was.getDestroySpeed(level, at) < 0
								|| !Protection.allow(player, Protection.Action.PLACE, at)) {
								continue;
							}
							taken.put(at, was);
							level.setBlockAndUpdate(at, Blk.of("air"));
						}
					}
				}
				Sfx.burst(level, player.position().add(way.scale(3)).add(0, 1.5, 0), ParticleTypes.WHITE_ASH, 30, 0.1);
				Acts.sound(player, "block.wool.break", 1, 1.6);
				Tasks.later(200, () -> taken.forEach((at, was) -> {
					if (level.getBlockState(at).isAir()) {
						level.setBlockAndUpdate(at, was);
					}
				}));
			}));

		creatures(kit);
		site("blank_sketch_house", "The Sketched House", 4, "blank_scribbler", "blank_scribbler", "blank_outline");
		site("blank_reading_room", "The Reading Room", 3, "blank_outline", "blank_outline", "blank_scribbler");
		site("blank_pencil_tower", "The Half Drawn Tower", 3, "blank_scribbler", "blank_outline");
		kit.loot("blank_sketch_house", Loot.drop("minecraft:paper", 6, 16, 0.8), Loot.drop("rice_paper_roll", 1, 2, 0.6), Loot.rare("margin_note", 0.02));
		kit.loot("blank_reading_room", Loot.drop("minecraft:ink_sac", 3, 9, 0.7), Loot.drop("division_scrap", 1, 3, 0.4), Loot.drop("ink_noodles", 1, 2, 0.5), Loot.rare("last_eraser", 0.01));
		kit.loot("blank_pencil_tower", Loot.drop("minecraft:charcoal", 4, 10, 0.6), Loot.drop("minecraft:iron_ingot", 3, 8, 0.5), Loot.rare("rubber_crumb", 0.02));
		kit.loot("blank_drafting_table", Loot.drop("minecraft:gold_ingot", 4, 12, 0.6), Loot.drop("ink_noodles", 2, 4, 0.8));
	}

	private void creatures(Kit kit) {
		scribbler = kit.creature(MobType.define("blank_scribbler", EntityTypes.ZOMBIE).name("Scribble").hp(26).speed(1.2).every(40, mob -> {
			// It goes round and round on the ground about whoever it is after, until they are caught up in the lines.
			if (mob.getTarget() instanceof ServerPlayer player && player.distanceToSqr(mob) < 144) {
				Acts.effect(player, MobEffects.SLOWNESS, 2, 2);
				Sfx.circle((ServerLevel) mob.level(), player.position().add(0, 0.15, 0), 1.6, ParticleTypes.SQUID_INK, 14);
				Acts.sound(player, "ui.cartography_table.take_result", 0.7, 1.6);
			}
		}), Look.suit("blank_scribbler").withHead());
		outline = kit.creature(MobType.define("blank_outline", EntityTypes.SKELETON).name("Outline").hp(22).equip(EquipmentSlot.MAINHAND, "minecraft:bow").every(10, mob -> {
			// It is only drawn in when somebody is close enough to see it.
			boolean near = mob.level().getNearestPlayer(mob, 8) != null;
			if (mob.isInvisible() == near) {
				mob.setInvisible(!near);
				if (near) {
					Sfx.burst((ServerLevel) mob.level(), mob.getEyePosition(), ParticleTypes.SQUID_INK, 10, 0.05);
				}
			}
		}), Look.suit("blank_outline").withHead());
		MobType corrector = kit.creature(MobType.define("blank_corrector", EntityTypes.WITHER_SKELETON).name("The Corrector").hp(42).scale(1.15)
			.equip(EquipmentSlot.MAINHAND, "minecraft:stick").every(60, mob -> {
				// It rings you in red. Still inside the ring when it closes and you have been corrected.
				if (!(mob.getTarget() instanceof ServerPlayer player) || player.distanceToSqr(mob) > 400) {
					return;
				}
				Vec3 at = player.position();
				Telegraph.circle((ServerLevel) mob.level(), at, 2.6, 30, RED).onFire(() -> {
					if (player.isAlive() && player.position().distanceToSqr(at) < 2.6 * 2.6) {
						Damage.deal(player, mob, Hit.mob(Vitals.maxHp(player) * 0.14).knockback(0));
						Acts.sound(player, "ui.cartography_table.take_result", 1, 0.5);
					}
				});
			}), Look.suit("blank_corrector").withHead());
		local(scribbler, 6);
		local(outline, 4);
		hunter(corrector);
		body = kit.creature(CopyBoss.body("blank_first_draft", "The First Draft", EntityTypes.ZOMBIE, 2.4), null);
	}

	@Override
	public CopyBoss boss(ServerLevel level, Vec3 centre, int participants) {
		return new FirstDraft(this, level, centre, participants);
	}

	/** Lines come in as you come near them, and now and then a page turns somewhere a long way off. */
	@Override
	public void breathe(ServerPlayer player, ServerLevel level) {
		if (player.tickCount % 1200 < 20) {
			INKED.remove(player.getUUID());
		}
		Set<Long> done = INKED.computeIfAbsent(player.getUUID(), key -> new HashSet<>());
		BlockState pencil = Blk.of("cc:pencil_mark"), ink = Blk.of("cc:drawn_ink");
		BlockPos at = player.blockPosition();
		BlockPos.MutableBlockPos p = new BlockPos.MutableBlockPos();
		for (int dx = -10; dx <= 10; dx++) {
			for (int dz = -10; dz <= 10; dz++) {
				if (dx * dx + dz * dz > 100) {
					continue;
				}
				for (int dy = -6; dy <= 6; dy++) {
					p.set(at.getX() + dx, at.getY() + dy, at.getZ() + dz);
					if (level.getBlockState(p).getBlock() == pencil.getBlock() && done.add(p.asLong())) {
						player.connection.send(new ClientboundBlockUpdatePacket(p.immutable(), ink));
					}
				}
			}
		}
		if (level.getRandom().nextInt(15) == 0) {
			Vec3 off = player.position().add(level.getRandom().nextGaussian() * 24, 2, level.getRandom().nextGaussian() * 24);
			Acts.sound(level, off, "item.book.page_turn", 0.7, 0.6 + level.getRandom().nextDouble() * 0.3);
		}
	}

	/**
	 * The First Draft: the first figure anyone drew here, a stick man as tall as a house with a red pencil in one hand. It hatches
	 * the floor in two passes, draws round where people stand and joins that to where they ran, sends an eraser down the room in
	 * bands, rules dotted lines to everyone and at the end stops being drawn and is drawn again somewhere else.
	 */
	private static final class FirstDraft extends CopyBoss {
		FirstDraft(Copy copy, ServerLevel level, Vec3 centre, int participants) {
			super(copy, body, level, centre, participants, rare("margin_note", 0.08), rare("last_eraser", 0.04));
			basicAttack(pct(11), 1.6);
			move(hatching(), 1.4, 10);
			move(redraw(), 1.6, 12);
			move(rubOut(), 1.5, 13);
			move(circles("Dotted Line", INK, 1.3, 14, null, target -> {
				List<Vec3> dots = new ArrayList<>();
				for (Vec3 each : everyone()) {
					Vec3 way = each.subtract(boss().position());
					double far = Math.max(1, way.horizontalDistance());
					Vec3 step = com.civilcraft.slayer.Kit.flat(way).scale(3.2);
					for (int i = 1; i * 3.2 < far + 9; i++) {
						dots.add(boss().position().add(step.scale(i)));
					}
				}
				return dots;
			}), 1.2, 9);
			move(Moves.teleportStrike("Drawn In", 5, pct(26)).fromPhase(2), 1.6, 14);
			phase(0.6, () -> {
				say("&7It draws itself some company. Not very well.");
				call(outline, 3, 9);
			});
			phase(0.3, () -> {
				say("&cIt has started going over everything again, harder.");
				call(scribbler, 3, 9);
			});
		}

		/** Hatching in two passes: one set of lines and then the same across them. The gaps are where to stand. */
		private Move hatching() {
			return Move.of("Hatching", (fight, target, windup) -> {
				double a = boss().getRandom().nextDouble() * Math.PI;
				for (int pass = 0; pass < 2; pass++) {
					double turn = a + pass * Math.PI / 2, shift = boss().getRandom().nextDouble() * 5;
					Vec3 along = new Vec3(Math.cos(turn), 0, Math.sin(turn)), across = new Vec3(-along.z, 0, along.x);
					Runnable lay = () -> {
						for (double o = -22 + shift; o <= 22; o += 5) {
							Vec3 mid = centre().add(across.scale(o)), from = mid.subtract(along.scale(24)), to = mid.add(along.scale(24));
							Telegraph mark = Telegraph.line(level(), from, to, 1.8, Math.max(16, windup), INK);
							fight.mark(mark, () -> fight.hit(mark, pct(18), 0.3, mid));
						}
					};
					if (pass == 0) {
						lay.run();
					} else {
						fight.after(18, lay);
					}
				}
			});
		}

		/** It draws round where everyone stands, and when it goes over the lines again it joins each one to where they went. */
		private Move redraw() {
			return Move.of("Redraw", (fight, target, windup) -> {
				Map<ServerPlayer, Vec3> was = new HashMap<>();
				for (ServerPlayer player : present()) {
					was.put(player, player.position());
					Telegraph.circle(level(), player.position(), 1.6, windup, GREY);
				}
				fight.after(windup, () -> was.forEach((player, then) -> {
					Vec3 now = player.position(), to = now.distanceToSqr(then) < 1 ? then.add(1, 0, 0) : now;
					Telegraph mark = Telegraph.line(level(), then, to, 2.2, 14, INK);
					fight.mark(mark, () -> fight.hit(mark, pct(24), 0.4, then));
				}));
			});
		}

		/** An eraser goes down the room in bands, one after another, and what it catches is left weaker for a while. */
		private Move rubOut() {
			return Move.of("Rubbed Out", (fight, target, windup) -> {
				Vec3 way = com.civilcraft.slayer.Kit.flat(target.position().subtract(centre())), side = new Vec3(-way.z, 0, way.x);
				for (int i = 0; i < 6; i++) {
					Vec3 mid = centre().add(way.scale(-20 + i * 8)), from = mid.subtract(side.scale(24)), to = mid.add(side.scale(24));
					fight.after(i * 6 + 1, () -> {
						Telegraph mark = Telegraph.line(level(), from, to, 7, Math.max(16, windup), 0xD8D4CC);
						fight.mark(mark, () -> {
							for (ServerPlayer hit : fight.hit(mark, pct(20), 0.2, mid)) {
								Acts.effect(hit, MobEffects.WEAKNESS, 4, 1);
							}
							Sfx.line(level(), from.add(0, 0.4, 0), to.add(0, 0.4, 0), ParticleTypes.WHITE_ASH, 1.0);
						});
					});
				}
			});
		}

		@Override
		protected void dress() {
			hideBody(boss());
			BlockState line = Blk.of("black_concrete"), page = Blk.of("white_concrete"), red = Blk.of("red_concrete"), lead = Blk.of("cc:pencil_mark");
			// A person as somebody sketched them in a hurry: the head and the right side are inked, the left side is still pencil, and the
			// construction lines through the head were never rubbed out. Every bar has depth so it reads from all four sides.
			Body figure = Body.on(boss())
				// Right leg, inked. The left one is three dashes over its pencil guide.
				.block(line, 0.75, 1.5, 0, 0.5f, 3.0f, 0.5f).block(line, 0.75, 0.12, 0.4, 0.6f, 0.24f, 1.2f)
				.block(line, -0.75, 0.5, 0, 0.5f, 0.8f, 0.5f).block(line, -0.75, 1.55, 0, 0.5f, 0.7f, 0.5f).block(line, -0.75, 2.6, 0, 0.5f, 0.6f, 0.5f)
				.block(lead, -0.75, 1.5, 0, 0.1f, 3.0f, 0.1f).block(lead, -0.75, 0.04, 0.5, 0.5f, 0.08f, 1.4f)
				// Hips and torso: a box of four posts and two rings with a page behind it, half shaded in rough strokes.
				.block(line, 0, 3.15, 0, 2.4f, 0.35f, 0.6f)
				.block(line, -0.9, 4.35, -0.35, 0.22f, 2.4f, 0.22f).block(line, 0.9, 4.35, -0.35, 0.22f, 2.4f, 0.22f)
				.block(line, -0.9, 4.35, 0.35, 0.22f, 2.4f, 0.22f).block(line, 0.9, 4.35, 0.35, 0.22f, 2.4f, 0.22f)
				.block(line, 0, 5.55, 0, 3.6f, 0.35f, 0.7f).block(page, 0, 4.35, 0, 1.5f, 2.2f, 0.12f)
				.block(line, -0.45, 3.7, 0.45, 0.8f, 0.08f, 0.1f).block(line, -0.45, 4.05, 0.45, 0.8f, 0.08f, 0.1f).block(line, -0.45, 4.4, 0.45, 0.8f, 0.08f, 0.1f)
				.block(line, -0.45, 4.75, 0.45, 0.8f, 0.08f, 0.1f).block(line, -0.45, 5.1, 0.45, 0.8f, 0.08f, 0.1f)
				// The right arm holds the red pencil out in front of it. The left one stops at the elbow and carries on in lead.
				.block(line, 2.6, 5.55, 0, 1.6f, 0.32f, 0.32f).block(line, 3.35, 5.0, 0.3, 0.32f, 1.1f, 0.32f)
				.block(red, 3.35, 4.7, 1.9, 0.26f, 0.26f, 3.0f).block(line, 3.35, 4.7, 3.55, 0.12f, 0.12f, 0.35f)
				.block(line, -2.45, 5.55, 0, 1.3f, 0.32f, 0.32f).block(lead, -3.6, 5.55, 0, 1.4f, 0.1f, 0.1f).block(lead, -4.3, 4.9, 0, 0.1f, 1.3f, 0.1f)
				// Neck and head: an outlined square, one eye inked, the other and the mouth only marked in, and the guides still across it.
				.block(line, 0, 5.95, 0, 0.3f, 0.5f, 0.3f)
				.block(line, 0, 7.55, 0, 1.8f, 0.24f, 1.1f).block(line, 0, 6.15, 0, 1.8f, 0.24f, 1.1f)
				.block(line, -0.9, 6.85, 0, 0.24f, 1.6f, 1.1f).block(line, 0.9, 6.85, 0, 0.24f, 1.6f, 1.1f)
				.block(page, 0, 6.85, 0.1, 1.5f, 1.4f, 0.4f)
				.block(line, 0.4, 7.1, 0.55, 0.26f, 0.26f, 0.08f).block(lead, -0.4, 7.1, 0.55, 0.26f, 0.26f, 0.08f).block(lead, 0, 6.5, 0.55, 0.7f, 0.08f, 0.08f)
				.block(lead, 0, 6.85, 0.6, 0.07f, 2.1f, 0.07f).block(lead, 0, 6.85, 0.6, 2.1f, 0.07f, 0.07f)
				.block(red, -0.6, 7.95, 0, 0.6f, 0.1f, 0.1f).block(red, 0.1, 8.1, 0, 0.5f, 0.1f, 0.1f);
			figure.start();
			onCleanup(figure::stop);
		}
	}
}
