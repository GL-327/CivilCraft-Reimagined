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
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

/**
 * Copy 19, Lung. A world that breathes on a slow count and a work camp that learned to move on it. Every player in the copy sees the
 * same breath: in for ten seconds, held, out for ten seconds, held again. In the open the wind runs toward the middle of the nearest
 * lobe on the in-breath and away from it on the out, the ground heaves under anyone standing on it as the breath turns, and
 * creatures, armour and weapons all read the same count. The ground is four kinds of lung: bubble hills, branching ridges under a
 * forest that opens and closes, a pleural sheet laid over a gap, and ribs standing in rows with arcades cut through them.
 */
public final class Lung extends Copy {
	private static final String[] PARTS = {"alveoli", "bronchial_wood", "pleural_sheet", "rib_arcade"};
	private static final int CYCLE = 480;
	private static final int PINK = 0xF2A0B8;
	private static final int DEEP = 0x9A3A5A;
	private static final int PALE = 0xFBE4EA;
	private static final Map<UUID, double[]> HELD = new HashMap<>();
	private static final Map<LivingEntity, long[]> LEAKS = new HashMap<>();
	private static MobType tallyman;
	private static MobType wheezer;
	private static MobType body;

	public Lung() {
		super("19", "Lung", -14, 0xF29AB4);
	}

	/** How full the world is, 0 to 1. In for ten seconds, a two second hold at the top, out for ten and a two second hold at the bottom. */
	public static double fill(long tick) {
		int t = (int) (tick % CYCLE);
		if (t < 200) {
			double x = t / 200.0;
			return x * x * (3 - 2 * x);
		}
		if (t < 240) {
			return 1;
		}
		if (t < 440) {
			double x = (t - 240) / 200.0;
			return 1 - x * x * (3 - 2 * x);
		}
		return 0;
	}

	/** 1 while the world breathes in, -1 while it breathes out and 0 in either hold. */
	public static int flow(long tick) {
		int t = (int) (tick % CYCLE);
		return t < 200 ? 1 : t < 240 ? 0 : t < 440 ? -1 : 0;
	}

	@Override
	public String arrival() {
		return "Reading: slow. Something is breathing and it is not you.";
	}

	@Override
	public List<String> biomes() {
		return List.of(PARTS);
	}

	@Override
	public List<String> rock() {
		return List.of("cc:spongestone", "cc:rib_bone", "cc:pleura");
	}

	@Override
	public String bossPlace() {
		return "lung_held_floor";
	}

	@Override
	public Land land(long seed, Ground original) {
		return new Lobes(seed);
	}

	/**
	 * The wind goes in and out with the world. In the open it leans toward the middle of the nearest lobe while the world fills and away
	 * while it empties, and as each breath begins the ground heaves under anyone standing on it.
	 */
	@Override
	public void breathe(ServerPlayer player, ServerLevel level) {
		long now = level.getGameTime();
		int flow = flow(now);
		Vec3 at = player.position();
		boolean sneaking = player.isShiftKeyDown();
		if (flow != 0 && !sneaking && level.canSeeSky(player.blockPosition())) {
			Noise.Cell lobe = Noise.cell(level.getSeed() ^ 91, at.x, at.z, 300);
			Vec3 toward = new Vec3(lobe.x() - at.x, 0, lobe.z() - at.z);
			if (toward.lengthSqr() > 16) {
				Vec3 way = toward.normalize().scale(flow * 0.12);
				player.setDeltaMovement(player.getDeltaMovement().add(way.x, 0, way.z));
				player.connection.send(new ClientboundSetEntityMotionPacket(player));
			}
			Sfx.burst(level, at.add(0, 1.2, 0), ParticleTypes.CLOUD, 3, 0.1);
		}
		int phase = (int) (now % CYCLE);
		if (phase < 20 && player.onGround() && !sneaking) {
			player.setDeltaMovement(player.getDeltaMovement().x, 0.55, player.getDeltaMovement().z);
			player.connection.send(new ClientboundSetEntityMotionPacket(player));
			player.resetFallDistance();
			Acts.sound(player, "block.bubble_column.upwards_ambient", 1.2, 0.6);
		} else if (phase >= 240 && phase < 260) {
			Acts.effect(player, MobEffects.SLOW_FALLING, 4, 1);
			Acts.sound(player, "block.bubble_column.whirlpool_ambient", 1.2, 0.6);
		}
	}

	/**
	 * Four kinds of lung in cells about 240 blocks across. Alveoli are clusters of domes, some hollow with a mouth in the side. Bronchi
	 * are branching ridges. The pleura is a skin laid over a gap with holes in it and adhesions holding it up. Ribs stand in curving
	 * rows with arcades cut through them. All of it sits on long swells that run one way, so the hills rise and fall in time with nothing.
	 */
	private static final class Lobes extends Land {
		private static final int BASE = 82;
		private final double wx, wz;
		private final BlockState sponge = b("cc:spongestone"), rib = b("cc:rib_bone"), skin = b("cc:pleura"), bark = b("cc:bronchial_bark"), bed = b("bedrock"), air = b("air"),
			water = b("water"), glow = b("shroomlight"), vein = b("nether_wart_block"), cherry = b("cherry_leaves[persistent=true]"), pinkGlass = b("pink_stained_glass"),
			petals = b("pink_petals[flower_amount=3]"), wart = b("red_nether_bricks");

		Lobes(long seed) {
			super(seed);
			double a = Noise.unit(Noise.hash(seed, 19, 1)) * Math.PI * 2;
			wx = Math.cos(a);
			wz = Math.sin(a);
		}

		@Override
		public int seaLevel() {
			return BASE - 12;
		}

		private static double sq(double v) {
			return v * v;
		}

		/** Everything one column needs to know about the ground there. */
		private final class Here {
			final int x, z;
			int kind;
			double blend;
			double h;
			// alveoli
			boolean dome, hollow, mouth, pit;
			int floorY, inner;
			// bronchi
			double crest;
			// pleura
			int sheetTop;
			boolean sheet, hole, pillar;
			double pillarRadius, pillarDist;
			// ribs
			double q;
			int doorTop = -1;

			Here(int x, int z) {
				this.x = x;
				this.z = z;
				Noise.Cell cell = Noise.cell(seed ^ 1, x, z, 240);
				kind = (int) (cell.roll(1) * 4);
				blend = Noise.step(2, 46, cell.edge());
				double base = BASE + 9 * Noise.layers(seed ^ 2, x, z, 320, 3) + 5 * Math.sin((x * wx + z * wz) / 62.0);
				double own;
				switch (kind) {
					case 0 -> {
						Noise.Cell bub = Noise.cell(seed ^ 3, x, z, 44);
						double r = 12 + bub.roll(2) * 10, t = bub.distance() / r, big = 16 + bub.roll(3) * 20;
						double flo = base - 4 + 3 * Noise.layers(seed ^ 4, x, z, 40, 2);
						double rise = big * Math.sqrt(Math.max(0, 1 - t * t));
						double lip = t < 1.35 ? 3 * (1.35 - t) / 0.35 : 0;
						pit = t > 1.4 && Noise.cell(seed ^ 5, x, z, 17).distance() < 1.8;
						own = flo + (t < 1 ? rise : lip - (pit ? 3 : 0));
						floorY = (int) Math.round(Noise.mix(base, flo, blend));
						dome = t < 1;
						hollow = dome && blend > 0.6 && bub.roll(4) < 0.6;
						inner = floorY + (int) (blend * (big * Math.sqrt(Math.max(0, 1 - sq(t / 0.9))) - 3));
						double a = bub.roll(5) * Math.PI * 2;
						double dx = x - bub.x(), dz = z - bub.z();
						double along = dx * Math.cos(a) + dz * Math.sin(a), perp = -dx * Math.sin(a) + dz * Math.cos(a);
						mouth = hollow && t > 0.5 && t < 1.04 && along > 0 && Math.abs(perp) < 3.3;
					}
					case 1 -> {
						double r1 = Noise.ridge(seed ^ 11, x, z, 120), r2 = Noise.ridge(seed ^ 13, x, z, 52);
						crest = Math.max(r1, 0.55 * r2);
						own = base + 6 + 30 * Math.pow(crest, 1.25) + 3 * Noise.layers(seed ^ 12, x, z, 26, 2);
					}
					case 2 -> own = base + 14 + 8 * Noise.layers(seed ^ 21, x, z, 150, 2);
					default -> {
						double p = x * wx + z * wz + 46 * Noise.at(seed ^ 31, x, z, 140), v = -x * wz + z * wx;
						double idx = Math.floor(p / 26.0), s = p / 26.0 - idx;
						q = Math.abs(s - 0.5) * 26;
						double flo = base - 2 + 2.5 * Noise.layers(seed ^ 32, x, z, 60, 2);
						double tall = 22 + 16 * (0.5 + 0.5 * Noise.at(seed ^ 33, x, z, 110));
						double wall = q < 3.5 ? 1 - 0.12 * sq(q / 3.5) : 0.88 * Math.exp(-(q - 3.5) / 1.6);
						own = flo + tall * wall;
						floorY = (int) Math.round(Noise.mix(base, flo, blend));
						if (Noise.unit(Noise.hash(seed ^ 34, (long) idx, 0)) < 0.7 && q < 5.5) {
							double along = v + idx * 17, dd = (along / 46.0 - Math.floor(along / 46.0) - 0.5) * 46;
							double door = 13 * Math.sqrt(Math.max(0, 1 - sq(dd / 7)));
							if (door >= 3 && blend > 0.6) {
								doorTop = floorY + (int) door;
							}
						}
					}
				}
				h = Noise.mix(base, own, blend);
				if (kind == 2) {
					sheetTop = (int) Math.round(h);
					sheet = blend > 0.75;
					Noise.Cell post = Noise.cell(seed ^ 23, x, z, 21);
					pillarDist = post.distance();
					pillarRadius = 1.6 + post.roll(2) * 1.6;
					pillar = sheet && post.roll(3) < 0.55 && pillarDist < pillarRadius * 2.3;
					hole = sheet && !(post.roll(3) < 0.55 && pillarDist < 7) && Noise.at(seed ^ 22, x, z, 38) > 0.42;
				}
			}

			int top() {
				return kind == 2 && hole ? sheetTop - 12 : (int) Math.round(h);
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
			c.fill(c.minY + 1, top, sponge);
			for (int y = c.minY + 2; y < top - 3; y++) {
				if (Math.floorMod(y * 3 + ((c.x * 7 + c.z * 5) >> 3), 29) < 3) {
					c.set(y, rib);
				}
			}
			// Spongy rooms: the ground is full of small empty chambers, some of which run into each other.
			for (int y = -56; y < top - 8; y += 4) {
				if (Noise.at(seed ^ 41, c.x, y, c.z, 20) > 0.5) {
					c.fill(y, y + 3, air);
				}
			}
			switch (h.kind) {
				case 0 -> {
					c.fill(top - 2, top - 1, sponge);
					c.set(top, h.pit ? skin : sponge);
					if (h.hollow && h.inner > h.floorY + 2) {
						int ceiling = Math.min(h.inner, top - 3);
						c.fill(h.floorY + 1, ceiling, air);
						c.set(h.floorY, skin);
						if (Math.floorMod(c.x * 31 + c.z * 17, 41) == 0) {
							c.set(ceiling, glow);
						}
					}
					if (h.mouth) {
						c.fill(h.floorY + 1, Math.min(h.floorY + 6, top - 2), air);
						c.set(h.floorY, skin);
					}
				}
				case 1 -> {
					c.fill(top - 2, top - 1, sponge);
					c.set(top, Noise.at(seed ^ 15, c.x, c.z, 7) > 0.55 ? rib : h.crest < 0.25 ? skin : sponge);
				}
				case 2 -> {
					int floor = h.sheetTop - 12;
					if (h.sheet && !h.hole) {
						boolean pool = Noise.at(seed ^ 24, c.x, c.z, 70) > 0.05;
						c.fill(floor + 1, h.sheetTop - 2, air);
						c.set(floor, skin);
						if (pool) {
							c.fill(floor + 1, floor + 3, water);
						}
						if (h.pillar) {
							for (int y = floor + 1; y <= h.sheetTop - 2; y++) {
								double span = 2.0 * (y - floor - 1) / (double) (h.sheetTop - 3 - floor) - 1;
								if (h.pillarDist < h.pillarRadius * (1 + 1.2 * span * span)) {
									c.set(y, rib);
								}
							}
						}
						c.set(h.sheetTop - 1, skin);
						c.set(h.sheetTop, skin);
					} else if (h.hole) {
						c.set(top, skin);
						if (Noise.at(seed ^ 24, c.x, c.z, 70) > 0.05) {
							c.fill(top + 1, top + 3, water);
						}
					} else {
						c.fill(top - 2, top - 1, sponge);
						c.set(top, skin);
					}
				}
				default -> {
					if (h.q < 4.4) {
						c.fill(h.floorY - 4, top - 1, rib);
						c.set(top, Noise.at(seed ^ 35, c.x, c.z, 5) > 0.5 ? sponge : rib);
					} else {
						c.fill(top - 2, top - 1, sponge);
						c.set(top, Noise.at(seed ^ 36, c.x, c.z, 6) > 0.62 ? rib : sponge);
					}
					if (h.doorTop > h.floorY) {
						c.fill(h.floorY + 1, Math.min(h.doorTop, top - 4), air);
					}
				}
			}
		}

		/** A tree of the bronchi: a trunk that forks three ways, each fork forking again, every tip a puff of pale leaves. */
		private void bronchus(Dresser d, int x, int y, int z, double len) {
			double lean = d.range(-1.5, 1.5), lean2 = d.range(-1.5, 1.5);
			double tx = x + lean, ty = y + len, tz = z + lean2;
			d.beam(x, y - 2, z, tx, ty, tz, 2.0, 1.2, bark);
			double turn = d.range(0.0, 6.28);
			for (int i = 0; i < 3; i++) {
				double a = turn + i * 2.094, bx = tx + Math.cos(a) * len * 0.4, bz = tz + Math.sin(a) * len * 0.4, by = ty + len * 0.3;
				d.beam(tx, ty, tz, bx, by, bz, 1.2, 0.8, bark);
				for (int k = 0; k < 2; k++) {
					double a2 = a + (k == 0 ? -0.8 : 0.8), ex = bx + Math.cos(a2) * len * 0.2, ez = bz + Math.sin(a2) * len * 0.2, ey = by + len * 0.2;
					d.beam(bx, by, bz, ex, ey, ez, 0.8, 0.5, bark);
					d.blob(ex, ey + 1, ez, 2.4, 1.8, 2.4, 0.4, true, cherry);
				}
			}
		}

		@Override
		public void dress(Dresser d) {
			// Alveoli: capillaries laid over the domes, clusters of clear bubbles and drifts of pale petals.
			d.scatter(0.9, 0, (x, y, z) -> {
				double px = x, pz = z, a = d.range(0.0, 6.28);
				int py = y;
				for (int i = 0; i < 4; i++) {
					a += d.range(-0.8, 0.8);
					double nx = px + Math.cos(a) * 3, nz = pz + Math.sin(a) * 3;
					int ny = d.land.surface((int) Math.round(nx), (int) Math.round(nz)) + 1;
					d.beam(px, py, pz, nx, ny, nz, 0.6, 0.6, i % 2 == 0 ? vein : wart);
					px = nx;
					pz = nz;
					py = ny;
				}
			});
			d.scatter(0.5, 0, (x, y, z) -> {
				int n = d.range(3, 5);
				for (int i = 0; i < n; i++) {
					double r = d.range(1.4, 3.0);
					d.blob(x + d.range(-3.0, 3.0), y + r - 1, z + d.range(-3.0, 3.0), r, r, r, 0.1, false, pinkGlass);
				}
			});
			d.scatter(1.6, 0, (x, y, z) -> d.patch(x, y, z, 4, 7, petals));
			// Bronchi: where the thicket is closed the trees stand close and double up. Where it is open there is only a stump of bone.
			d.scatter(2.4, 1, (x, y, z) -> {
				double thick = Noise.at(seed ^ 61, x, z, 60);
				if (thick < -0.15) {
					d.post(x, y, z, d.range(1, 3), rib);
					return;
				}
				bronchus(d, x, y, z, d.range(10.0, 16.0));
				if (thick > 0.3) {
					bronchus(d, x + d.range(-4, 4), y, z + d.range(-4, 4), d.range(8.0, 13.0));
				}
			});
			d.scatter(1.0, 1, (x, y, z) -> d.patch(x, y, z, 5, 8, petals));
			// Pleura: cilia standing in lawns, blisters of clear skin and the odd rib driven in like a tent peg.
			d.scatter(3.0, 2, (x, y, z) -> {
				for (int i = 0; i < 6; i++) {
					d.spike(x + d.range(-3, 3), y, z + d.range(-3, 3), 0.5, d.range(3, 6), d.range(-1.0, 1.0), d.range(-1.0, 1.0), pinkGlass);
				}
			});
			d.scatter(0.35, 2, (x, y, z) -> d.blob(x, y + 1, z, d.range(3.0, 5.0), d.range(2.0, 3.5), d.range(3.0, 5.0), 0.1, false, pinkGlass));
			d.scatter(0.3, 2, (x, y, z) -> d.spike(x, y, z, 1.0, d.range(5, 9), d.range(-3.0, 3.0), d.range(-3.0, 3.0), rib));
			// Ribs: spines of stacked vertebrae with the processes sticking out, small arches between the rows, and marrow glowing in the base of the walls.
			d.scatter(0.3, 3, (x, y, z) -> {
				int n = d.range(5, 9);
				for (int i = 0; i < n; i++) {
					d.disc(x, y + i * 2, z, 3.4 - (i % 2) * 0.6, false, rib);
					d.disc(x, y + i * 2 + 1, z, 2.0, false, sponge);
				}
				for (int side = -1; side <= 1; side += 2) {
					d.spike(x + side * 3, y + n, z, 0.8, 5, side * 3.5, 0, rib);
				}
			});
			d.scatter(0.12, 3, (x, y, z) -> d.arch(x, y, z, Math.atan2(wx, -wz), d.range(14.0, 20.0), d.range(10.0, 15.0), 1.8, rib));
			d.scatter(0.5, 3, (x, y, z) -> d.blob(x, y, z, 1.4, 1.1, 1.4, 0.3, false, glow));
		}
	}

	@Override
	protected void content(Kit kit) {
		Acts act = kit.acts();
		kit.block("spongestone", "Spongestone", 0.9, 0, "Full of small rooms. The rooms are empty and a little warm.");
		kit.block("rib_bone", "Rib Bone", 1.5, 0, "Laid in hoops. Nobody carved the hoops.");
		kit.block("pleura", "Pleura", 0.7, 0, "A wet skin over everything. It stays wet.");
		kit.block("bronchial_bark", "Bronchial Bark", 1.1, 0, "Grain that forks. It splits where a branch would have been.");
		kit.ore("bellowstone", "Bellowstone", 0, -20, 140, 0, Items.CLAY_BALL, "Stone that gives under a thumb and comes back. It is warm on the in-breath.");
		kit.ore("pleurite", "Pleurite", 1, -40, 120, 0, Items.PHANTOM_MEMBRANE, "A skin of mineral between two layers of rock. It peels off in sheets if you ask.");
		kit.ore("rosemarrow", "Rosemarrow", 2, -64, 40, 3, Items.BONE, "Pink and soft at the middle of the bone rock. The crews ate some and then stopped.");
		kit.ore("airlode", "Airlode", 3, -64, 0, 2, Items.FEATHER, "A grain of the air this world is made to breathe. It is lighter than the room it is in.");
		kit.part("bottled_breath", "Bottled Held Breath", Items.GLASS_BOTTLE, "It was let out once and caught. The cork is under strain.");

		kit.armour("bellowrib", "Bellowrib", new String[] {"Gasping Hood", "Swell Cuirass", "Pleat Greaves", "Bellows Boots"}, 0xF29AB4, 1.0,
				"Ribbed pink plate that fills when the air does. The crews wore it to know when to lift.", HEALTH, 40, DEFENSE, 10)
			.two("Drawn. +60 Health and +20 Defense.", HEALTH, 60, DEFENSE, 20)
			.four("Swell: your Defense follows the world's breath, up to 70 more when it is full. Your Speed follows it the other way, up to 25 more when it is empty. Hold It: sneak to hold your breath for five seconds. Hits you land while holding are stored. When you let go they leave you in a ring eight blocks wide.", STRENGTH, 40)
			.always(player -> {
				double f = fill(player.level().getGameTime());
				act.buff(player, "bellowrib_swell", 1.5, DEFENSE, (int) (70 * f), SPEED, (int) (25 * (1 - f)));
			})
			.on(0, Kit.onHit("Stored Breath", 0, "With the whole set worn and your breath held, each hit you land is stored for the ring.", (player, target) -> {
				double[] held = HELD.get(player.getUUID());
				if (held != null && Tasks.tick() < held[0] && Gear.setForm(player, "bellowrib") > 0) {
					held[1] = Math.min(2400, held[1] + 90);
					Sfx.burst(player.level(), player.position().add(0, 1.2, 0), ParticleTypes.CLOUD, 4, 0.1);
				}
			}))
			.on(1, Kit.sneak("Hold It", 30, 20, "With the whole set worn, holds your breath for five seconds. What you hit in that time is stored and let go as a ring eight blocks wide.", player -> {
				if (Gear.setForm(player, "bellowrib") <= 0) {
					return;
				}
				ServerLevel level = player.level();
				HELD.put(player.getUUID(), new double[] {Tasks.tick() + 100, 0});
				Acts.sound(player, "block.bubble_column.upwards_ambient", 1.4, 0.5);
				Tasks.later(100, () -> {
					double[] held = HELD.remove(player.getUUID());
					if (held == null || held[1] <= 0 || !player.isAlive()) {
						return;
					}
					Vec3 at = player.position();
					Gear.nearby(level, at, 8, Gear.enemies(player)).forEach(each -> act.strike(player, each, held[1]));
					Sfx.circle(level, at.add(0, 0.3, 0), 8, ParticleTypes.CLOUD, 48);
					Acts.sound(player, "entity.breeze.wind_burst", 1.6, 0.6);
				});
			})).winged().make();

		kit.gear("last_gasp", "Last Gasp", ItemKind.SWORD, true, "Drawn in one breath and never let out. The edge is the part that is waiting.",
			List.of(Kit.click("Draw and Let Go", 60, 9, "Draws every enemy within 12 blocks in over one second. Then lets go: everything within four blocks of you is cut for 360 and thrown eight blocks out.", player -> {
				ServerLevel level = player.level();
				for (int i = 0; i < 4; i++) {
					Tasks.later(i * 5, () -> {
						Acts.pull(player, player.position(), 12, 0.45);
						Sfx.circle(level, player.position().add(0, 0.5, 0), 5, ParticleTypes.CLOUD, 20);
					});
				}
				Tasks.later(22, () -> {
					Vec3 here = player.position();
					Gear.nearby(level, here, 4, Gear.enemies(player)).forEach(each -> {
						act.strike(player, each, 360);
						if (!Gear.resistsControl(each)) {
							Vec3 away = each.position().subtract(here).multiply(1, 0, 1);
							away = away.lengthSqr() < 0.01 ? new Vec3(1, 0, 0) : away.normalize();
							each.setDeltaMovement(away.x * 1.7, 0.4, away.z * 1.7);
							each.needsSync = true;
						}
					});
					Sfx.burst(level, here.add(0, 1, 0), ParticleTypes.CLOUD, 30, 0.5);
					Acts.sound(level, here, "entity.breeze.wind_burst", 1.5, 0.7);
				});
				Acts.sound(player, "block.bubble_column.upwards_ambient", 1.4, 0.5);
			})), DAMAGE, 207, STRENGTH, 90, CRIT_DAMAGE, 40);
		kit.gear("tidal_pike", "Tidal Pike", ItemKind.SPEAR, false, "The point goes where the world is going. Do not argue with it.",
			List.of(Kit.click("Ride the Breath", 50, 7, "A lane 22 blocks long cuts for 340. While the world breathes in it drags what it cuts to you. While it breathes out it throws them down the lane. In either hold it is nine blocks long, cuts for 230 and leaves them almost still.", player -> {
				ServerLevel level = player.level();
				int flow = flow(level.getGameTime());
				Vec3 eye = player.getEyePosition().add(0, -0.4, 0), look = player.getLookAngle(), end = eye.add(look.scale(flow == 0 ? 9 : 22));
				Gear.along(player, eye, end, 1.1).forEach(each -> {
					act.strike(player, each, flow == 0 ? 230 : 340);
					if (Gear.resistsControl(each)) {
						return;
					}
					if (flow > 0) {
						Vec3 back = player.position().subtract(each.position()).multiply(1, 0, 1);
						Vec3 way = back.lengthSqr() < 0.01 ? Vec3.ZERO : back.normalize();
						each.setDeltaMovement(way.x * 1.3, 0.25, way.z * 1.3);
					} else if (flow < 0) {
						each.setDeltaMovement(look.x * 1.8, 0.3, look.z * 1.8);
					} else {
						Acts.effect(each, MobEffects.SLOWNESS, 4, 6);
					}
					each.needsSync = true;
				});
				Beam.fire(level, eye, end, new Beam.Options(PINK, 0.25f, 8, true));
				Acts.sound(player, "item.trident.riptide_1", 1, flow >= 0 ? 0.8 : 1.4);
			})), DAMAGE, 178, STRENGTH, 85, SPEED, 10);
		kit.gear("leak_bow", "Leaking Bow", ItemKind.BOW, false, "Every arrow leaves a hole and something comes out of it.",
			List.of(Kit.onHit("Pinprick", 0, "Each arrow leaves a hole that stays open for eight seconds. An enemy with two or more holes is shoved back by what leaks out and cut for 90 more. The fifth hole collapses it: everything within six blocks is dragged in and cut for 480.", (player, target) -> {
				long now = Tasks.tick();
				LEAKS.values().removeIf(v -> v[1] < now);
				long[] st = LEAKS.get(target);
				if (st == null) {
					st = new long[2];
				}
				st[0]++;
				st[1] = now + 160;
				LEAKS.put(target, st);
				ServerLevel level = player.level();
				Sfx.burst(level, target.getEyePosition(), ParticleTypes.CLOUD, 6, 0.1);
				if (st[0] >= 5) {
					LEAKS.remove(target);
					Vec3 at = target.position();
					Acts.pull(player, at, 6, 0.9);
					Gear.nearby(level, at, 6, Gear.enemies(player)).forEach(each -> act.strike(player, each, 480));
					Sfx.circle(level, at.add(0, 0.4, 0), 6, ParticleTypes.CLOUD, 40);
					Acts.sound(level, at, "entity.breeze.wind_burst", 1.4, 0.5);
				} else if (st[0] >= 2) {
					act.strike(player, target, 90);
					Vec3 away = target.position().subtract(player.position()).multiply(1, 0, 1);
					if (!Gear.resistsControl(target) && away.lengthSqr() > 0.01) {
						away = away.normalize();
						target.setDeltaMovement(away.x * 0.9, 0.2, away.z * 0.9);
						target.needsSync = true;
					}
					Acts.sound(level, target.position(), "block.bubble_column.whirlpool_ambient", 1.0, 1.4);
				}
			})), DAMAGE, 172, STRENGTH, 75, CRIT_CHANCE, 12);
		kit.gear("diaphragm_maul", "Diaphragm Maul", ItemKind.MACE, false, "A flat head and a handle with a joint in it. It does not hit so much as push for a very long time.",
			List.of(Kit.click("Squeeze", 55, 8, "Marks a circle seven blocks wide three blocks ahead. Everything in it is drawn to the middle. A moment later it is squeezed: each is cut for 260, and 15% more for every other enemy in the circle, up to six.", player -> {
				ServerLevel level = player.level();
				Vec3 at = player.position().add(com.civilcraft.slayer.Kit.flat(player.getLookAngle()).scale(3));
				Telegraph.circle(level, at, 7, 26, DEEP).onFire(() -> {
					List<LivingEntity> in = Gear.nearby(level, at, 7, Gear.enemies(player));
					double more = 1 + 0.15 * Math.min(6, Math.max(0, in.size() - 1));
					in.forEach(each -> act.strike(player, each, 260 * more));
					Sfx.circle(level, at.add(0, 0.3, 0), 3, ParticleTypes.CLOUD, 24);
					Acts.sound(level, at, "entity.iron_golem.damage", 1.4, 0.5);
				});
				for (int i = 0; i < 3; i++) {
					Tasks.later(6 + i * 6, () -> Acts.pull(player, at, 7, 0.5));
				}
				Acts.sound(player, "block.bubble_column.upwards_ambient", 1.2, 0.5);
			})), DAMAGE, 240, STRENGTH, 100, DEFENSE, 25);
		kit.gear("cupping_glass", "Cupping Glass", ItemKind.STAFF, false, "A glass cup on a pole. It was for drawing the bad out and it draws.",
			List.of(Kit.click("Draw Out", 70, 12, "Seals a circle five blocks wide where you look, up to 24 blocks away, for five seconds. Whatever is inside is cut for 75 every half second and is pressed to the ground.", player -> {
				Vec3 at = Acts.aim(player, 24);
				Acts.patch(player, at, PINK, 5, 100, each -> {
					act.strike(player, each, 75);
					Acts.effect(each, MobEffects.SLOWNESS, 1, 4);
					Vec3 m = each.getDeltaMovement();
					each.setDeltaMovement(m.x, Math.min(m.y, -0.1), m.z);
					each.needsSync = true;
				});
				Sfx.sphere(player.level(), at.add(0, 1.5, 0), 2.5, ParticleTypes.END_ROD, 24);
				Acts.sound(player, "block.glass.place", 1.4, 0.6);
			})), DAMAGE, 84, INTELLIGENCE, 224);

		kit.tool(ItemKind.PICKAXE, "spiro_pick", "Spirometer Pick", "A pick with a gauge on the haft. The needle only moves for ore.",
			Kit.click("Breathe on the Rock", 30, 20, "Blows across the rock. The nearest ten ores of this world within 14 blocks glow for six seconds. While the world breathes out the range is 20.", player -> {
				ServerLevel level = player.level();
				int reach = flow(level.getGameTime()) < 0 ? 20 : 14;
				Set<net.minecraft.world.level.block.Block> ores = new HashSet<>();
				ores().forEach(ore -> ores.add(Blk.of("cc:" + ore.blockId()).getBlock()));
				BlockPos mid = player.blockPosition();
				List<BlockPos> found = new ArrayList<>();
				for (BlockPos each : BlockPos.betweenClosed(mid.offset(-reach, -reach, -reach), mid.offset(reach, reach, reach))) {
					if (ores.contains(level.getBlockState(each).getBlock())) {
						found.add(each.immutable());
					}
				}
				found.sort((a, b) -> Double.compare(a.distSqr(mid), b.distSqr(mid)));
				for (int i = 0; i < Math.min(10, found.size()); i++) {
					Vec3 centre = Vec3.atCenterOf(found.get(i));
					for (int k = 0; k < 6; k++) {
						Tasks.later(k * 20, () -> Sfx.burst(level, centre, ParticleTypes.END_ROD, 3, 0.04));
					}
				}
				Acts.sound(player, "block.bubble_column.upwards_ambient", 1.0, 1.2);
			}));
		kit.tool(ItemKind.TOOL_AXE, "rib_axe", "Rib Axe", "A curved rib with an edge ground on it. It remembers being longer.", null, STRENGTH, 12);
		kit.tool(ItemKind.SHOVEL, "lobe_spade", "Lobe Spade", "Takes up soft ground whole and sets it down the same way.", null, DEFENSE, 14);
		kit.tool(ItemKind.HOE, "cilia_rake", "Cilia Rake", "The tines all lean one way and sweep at once.", null, HEALTH, 22);
		kit.tool(ItemKind.FISHING_ROD, "trachea_rod", "Trachea Rod", "A ribbed tube for a rod. Whatever bites takes a breath first.", null, INTELLIGENCE, 20);

		kit.charm("spare_breath", "Spare Breath", Items.GLASS_BOTTLE, "One more lungful, kept in case. Everyone carried one and nobody opened theirs.",
			"You do not drown. While the world breathes in you are 25 faster.", player -> {
				if (player.isUnderWater()) {
					Acts.effect(player, MobEffects.WATER_BREATHING, 3, 1);
				}
				if (flow(player.level().getGameTime()) > 0) {
					act.buff(player, "spare_breath", 1, SPEED, 25);
				}
			}, HEALTH, 30, SPEED, 5);
		kit.charm("rib_splint", "Rib Splint", Items.BONE, "A strip of bone to bind a cracked rib. It was always used on someone else.",
			"While the world breathes out you mend 1% of your health every two seconds. While it breathes in you have 60 more Defense.", player -> {
				int flow = flow(player.level().getGameTime());
				if (flow < 0 && Acts.every(player, "rib_splint", 4)) {
					Acts.heal(player, 0.01);
				} else if (flow > 0) {
					act.buff(player, "rib_splint", 1, DEFENSE, 60);
				}
			}, HEALTH, 40, STRENGTH, 15);
		kit.food("puff_loaf", "Puff Loaf", Items.BREAD, "Mostly air. They timed the baking to the breath and it rose all the same.", "Eat", "Heals 25% of your health and gives 40 more Health and 20 more Strength for 25 seconds.", 25, player -> {
			Acts.heal(player, 0.25);
			act.buff(player, "puff_loaf", 25, HEALTH, 40, STRENGTH, 20);
		}, "minecraft:wheat", 3, "minecraft:bone_meal", 1);
		kit.food("marrow_broth", "Marrow Broth", Items.MUSHROOM_STEW, "Pink and thin. It was drunk on the out-breath, to be sure of keeping it down.", "Drink", "Heals 40% of your health and gives 60 more Defense for 20 seconds.", 40, player -> {
			Acts.heal(player, 0.4);
			act.buff(player, "marrow_broth", 20, DEFENSE, 60);
		}, "minecraft:bone", 1, "minecraft:glass_bottle", 1);
		kit.odd("paper_bag", "Paper Bag", Items.PAPER, "Brown and creased and a little damp inside. Breathe into it and it reads the world's breath.",
			Kit.click("Breathe Into It", 0, 40, "Reads the world's breath. In-breath: every enemy within 12 blocks is drawn to you. Out-breath: they are thrown out. In a hold: they are stopped for four seconds and cut for 300. Each is cut for 120 whichever it is.", player -> {
				ServerLevel level = player.level();
				int flow = flow(level.getGameTime());
				Vec3 at = player.position();
				Gear.nearby(level, at, 12, Gear.enemies(player)).forEach(each -> {
					act.strike(player, each, flow == 0 ? 300 : 120);
					if (Gear.resistsControl(each)) {
						return;
					}
					Vec3 off = each.position().subtract(at).multiply(1, 0, 1);
					Vec3 way = off.lengthSqr() < 0.01 ? new Vec3(1, 0, 0) : off.normalize();
					if (flow > 0) {
						each.setDeltaMovement(-way.x * 1.2, 0.3, -way.z * 1.2);
					} else if (flow < 0) {
						each.setDeltaMovement(way.x * 1.7, 0.4, way.z * 1.7);
					} else {
						each.setDeltaMovement(0, 0, 0);
						Acts.effect(each, MobEffects.SLOWNESS, 4, 7);
					}
					each.needsSync = true;
				});
				Sfx.circle(level, at.add(0, 0.5, 0), flow > 0 ? 3 : 10, ParticleTypes.CLOUD, 40);
				Acts.sound(player, "block.bubble_column.whirlpool_ambient", 1.4, flow >= 0 ? 0.6 : 1.2);
			}));

		creatures(kit);
		site("lung_tally_camp", "The Tally Camp", 4, "lung_tallyman", "lung_tallyman", "lung_wheezer");
		site("lung_bellows_works", "The Bellows Works", 3, "lung_wheezer", "lung_tallyman", "lung_tallyman");
		site("lung_the_lift", "The Lift", 3, "lung_wheezer", "lung_wheezer", "lung_tallyman");
		kit.loot("lung_tally_camp", Loot.drop("minecraft:paper", 3, 8, 0.7), Loot.drop("puff_loaf", 1, 3, 0.6), Loot.rare("rib_splint", 0.02));
		kit.loot("lung_bellows_works", Loot.drop("minecraft:iron_ingot", 3, 9, 0.6), Loot.drop("division_scrap", 1, 3, 0.4), Loot.drop("marrow_broth", 1, 2, 0.5), Loot.rare("spare_breath", 0.02));
		kit.loot("lung_the_lift", Loot.drop("minecraft:string", 3, 9, 0.7), Loot.drop("minecraft:leather", 2, 8, 0.6), Loot.rare("paper_bag", 0.01));
		kit.loot("lung_held_floor", Loot.drop("minecraft:gold_ingot", 4, 12, 0.6), Loot.drop("marrow_broth", 2, 4, 0.8));
	}

	private void creatures(Kit kit) {
		tallyman = kit.creature(MobType.define("lung_tallyman", EntityTypes.ZOMBIE).name("Tallyman").hp(30).speed(1.0).every(20, mob -> {
			// It works on the out-breath. On the in-breath it stands and counts.
			int flow = flow(mob.level().getGameTime());
			if (flow < 0) {
				Acts.effect(mob, MobEffects.SPEED, 2, 2);
			} else if (flow > 0) {
				Acts.effect(mob, MobEffects.SLOWNESS, 2, 2);
			}
		}), Look.suit("lung_tallyman").withHead());
		wheezer = kit.creature(MobType.define("lung_wheezer", EntityTypes.STRAY).name("Wheezer").hp(24).equip(EquipmentSlot.MAINHAND, "minecraft:bow").every(80, mob -> {
			// A long breath out, for anyone who has come too close to the one with the bow.
			if (mob.getTarget() instanceof ServerPlayer player && player.distanceToSqr(mob) < 400) {
				ServerLevel level = (ServerLevel) mob.level();
				Vec3 at = mob.position();
				Telegraph.circle(level, at, 5, 24, PINK).onFire(() -> {
					if (player.isAlive() && player.position().distanceTo(at) <= 5) {
						Damage.deal(player, mob, Hit.mob(Vitals.maxHp(player) * 0.09).knockback(0));
						Vec3 away = player.position().subtract(at).multiply(1, 0, 1);
						if (away.lengthSqr() > 0.01) {
							player.setDeltaMovement(away.normalize().scale(1.2).add(0, 0.25, 0));
							player.connection.send(new ClientboundSetEntityMotionPacket(player));
						}
					}
				});
				Acts.sound(mob, "entity.breeze.wind_burst", 1.0, 1.4);
			}
		}), Look.suit("lung_wheezer").withHead());
		MobType gulper = kit.creature(MobType.define("lung_gulper", EntityTypes.VINDICATOR).name("Gulper").hp(46).speed(1.1).scale(1.15)
			.equip(EquipmentSlot.MAINHAND, "minecraft:iron_axe").every(60, mob -> {
				// It breathes in. Whoever is on the far side of it comes along, and then it bites.
				if (mob.getTarget() instanceof ServerPlayer player && player.distanceToSqr(mob) > 36 && player.distanceToSqr(mob) < 484) {
					ServerLevel level = (ServerLevel) mob.level();
					for (int i = 0; i < 4; i++) {
						Tasks.later(i * 4, () -> {
							Vec3 way = mob.position().subtract(player.position()).multiply(1, 0, 1);
							if (player.isAlive() && way.lengthSqr() > 4) {
								player.setDeltaMovement(player.getDeltaMovement().add(way.normalize().scale(0.35)));
								player.connection.send(new ClientboundSetEntityMotionPacket(player));
							}
						});
					}
					Tasks.later(16, () -> {
						Vec3 at = mob.position();
						Telegraph.circle(level, at, 3.2, 20, DEEP).onFire(() -> {
							if (player.isAlive() && player.position().distanceTo(at) <= 3.2) {
								Damage.deal(player, mob, Hit.mob(Vitals.maxHp(player) * 0.13).knockback(0));
							}
						});
					});
					Acts.sound(mob, "block.bubble_column.upwards_ambient", 1.4, 0.5);
				}
			}), Look.suit("lung_gulper").withHead());
		local(tallyman, 6);
		local(wheezer, 4);
		hunter(gulper);
		body = kit.creature(CopyBoss.body("lung_held_breath", "The Held Breath", EntityTypes.ZOMBIE, 2.8), null);
	}

	@Override
	public CopyBoss boss(ServerLevel level, Vec3 centre, int participants) {
		return new HeldBreath(this, level, centre, participants);
	}

	/**
	 * The Held Breath: the last breath the camp took, which was never let out. It reaches with ribs, swells a bubble round each person,
	 * fans a breath across the floor in a sweep and at the end stops, so that anyone who is still moving when it stops is struck and
	 * everyone is blown to the wall when it lets go.
	 */
	private static final class HeldBreath extends CopyBoss {
		HeldBreath(Copy copy, ServerLevel level, Vec3 centre, int participants) {
			super(copy, body, level, centre, participants, rare("rib_splint", 0.08), rare("paper_bag", 0.04));
			basicAttack(pct(11), 1.7);
			move(ribs(), 1.7, 13);
			move(bubbles(), 1.5, 12);
			move(exhale(), 1.8, 14);
			move(circles("Pinpricks", PINK, 3, 19, Blk.of("cc:pleura"), target -> round(target.position(), 5, 6, boss().getRandom().nextDouble() * 6)), 1.4, 9);
			move(lanes("Windpipe", PALE, 2.4, 22, target -> {
				List<Vec3> ends = new ArrayList<>();
				for (Vec3 each : everyone()) {
					Vec3 way = com.civilcraft.slayer.Kit.flat(each.subtract(boss().position()));
					ends.add(boss().position());
					ends.add(boss().position().add(way.scale(32)));
				}
				return ends;
			}), 1.4, 8);
			move(heldBreath().fromPhase(2), 2.0, 24);
			phase(0.6, () -> {
				say("&7It fills. The walls lean out to make room.");
				call(wheezer, 2, 9);
			});
			phase(0.3, () -> {
				say("&cIt stops breathing. So should you.");
				call(tallyman, 3, 9);
			});
		}

		/** Ribs close in rows across the floor, each row with one gap. The gap is a different place every row. */
		private Move ribs() {
			return Move.of("Ribs", (fight, target, windup) -> {
				Vec3 mid = centre();
				double turn = boss().getRandom().nextDouble() * Math.PI;
				Vec3 along = new Vec3(Math.cos(turn), 0, Math.sin(turn)), across = new Vec3(-along.z, 0, along.x);
				int gap = boss().getRandom().nextInt(5);
				for (int i = -3; i <= 3; i++) {
					Vec3 row = mid.add(across.scale(i * 6));
					int open = Math.floorMod(gap + i * 2, 5) - 2;
					for (int side = -1; side <= 1; side += 2) {
						Vec3 from = row.add(along.scale(side == -1 ? -26 : open * 5 + 3));
						Vec3 to = row.add(along.scale(side == -1 ? open * 5 - 3 : 26));
						Telegraph mark = Telegraph.line(level(), from, to, 2.4, windup + (i + 3) * 5, PALE);
						fight.mark(mark, () -> fight.hit(mark, pct(17), 0.5, mid));
					}
				}
				Acts.sound(boss(), "block.bone_block.break", 2, 0.6);
			});
		}

		/** A bubble is blown round everyone, and a bigger one goes off over the same ground a moment after. Standing together is the mistake. */
		private Move bubbles() {
			return Move.of("Inflate", (fight, target, windup) -> {
				for (ServerPlayer player : fight.present()) {
					Vec3 at = player.position();
					Telegraph small = Telegraph.circle(level(), at, 3.5, windup, PINK);
					fight.mark(small, () -> fight.hit(small, pct(15), 0.4, at));
					Telegraph big = Telegraph.ring(level(), at, 3.5, 7.5, windup + 26, DEEP);
					fight.mark(big, () -> {
						fight.hit(big, pct(21), 0.9, at);
						Sfx.sphere(level(), at.add(0, 1.5, 0), 6, ParticleTypes.CLOUD, 40);
					});
				}
				Acts.sound(boss(), "block.bubble_column.upwards_ambient", 2, 0.5);
			});
		}

		/** A breath fanned across a quarter of the floor, lane after lane, from one side to the other. */
		private Move exhale() {
			return Move.of("Exhale", (fight, target, windup) -> {
				Vec3 at = boss().position();
				Vec3 first = com.civilcraft.slayer.Kit.flat(target.position().subtract(at));
				double base = Math.atan2(first.z, first.x) - 0.8;
				for (int i = 0; i < 7; i++) {
					double a = base + i * 0.267;
					Vec3 to = at.add(Math.cos(a) * 30, 0, Math.sin(a) * 30);
					Telegraph mark = Telegraph.line(level(), at, to, 3.4, windup + i * 6, PALE);
					fight.mark(mark, () -> {
						fight.hit(mark, pct(13), 1.0, at);
						Beam.fire(level(), at.add(0, 0.6, 0), to.add(0, 0.6, 0), new Beam.Options(PALE, 0.5f, 6, true));
					});
				}
				Acts.sound(boss(), "entity.breeze.wind_burst", 2, 0.5);
			});
		}

		/**
		 * It stops. For three seconds nothing moves in the room and anyone who does is struck as they move. Then it lets go and
		 * everyone is thrown to the wall.
		 */
		private Move heldBreath() {
			return Move.of("The Held Breath", (fight, target, windup) -> {
				Vec3 at = boss().position();
				Map<UUID, Vec3> last = new HashMap<>();
				fight.cue(SoundEvents.BUBBLE_COLUMN_UPWARDS_AMBIENT, 0.5f);
				Telegraph whole = Telegraph.circle(level(), at, 31, windup + 60, PALE);
				fight.mark(whole, () -> {
					hitEveryone(36, pct(22), 1.8, at);
					Sfx.circle(level(), at.add(0, 0.5, 0), 20, ParticleTypes.CLOUD, 80);
					Acts.sound(boss(), "entity.breeze.wind_burst", 3, 0.5);
				});
				for (int t = windup; t < windup + 60; t += 10) {
					fight.after(t, () -> {
						Sfx.circle(level(), at.add(0, 1, 0), 3 + (level().getGameTime() % 7), ParticleTypes.END_ROD, 12);
						for (ServerPlayer player : fight.present()) {
							Vec3 was = last.put(player.getUUID(), player.position());
							if (was != null && was.distanceTo(player.position()) > 0.7 && player.isAlive()) {
								Damage.deal(player, boss(), Hit.mob(damage(pct(8))).knockback(0));
								Sfx.burst(level(), player.position().add(0, 1, 0), ParticleTypes.CLOUD, 8, 0.2);
							}
						}
					});
				}
			});
		}

		@Override
		protected void dress() {
			hideBody(boss());
			BlockState flesh = Blk.of("cc:pleura"), sponge = Blk.of("cc:spongestone"), bone = Blk.of("cc:rib_bone"), glass = Blk.of("pink_stained_glass"), core = Blk.of("sea_lantern"),
				vein = Blk.of("nether_wart_block"), clear = Blk.of("glass");
			Body lungs = Body.on(boss())
				.block(bone, 0, 0.5, 0, 5.6f, 0.4f, 5.6f, 15f)
				.block(glass, 0, 5.4, 0, 6.6f, 9.6f, 5.4f).block(clear, 0, 10.4, 0, 3.0f, 0.5f, 3.0f)
				.block(bone, 0, 8.2, 0, 0.9f, 5.0f, 0.9f).block(core, 0, 4.4, 0, 0.8f, 0.8f, 0.8f);
			for (int sign = -1; sign <= 1; sign += 2) {
				lungs.block(flesh, sign * 1.9, 2.5, 0, 2.6f, 2.2f, 2.6f).block(sponge, sign * 2.1, 4.5, 0, 3.2f, 2.6f, 3.0f).block(flesh, sign * 1.9, 6.6, 0, 2.7f, 2.2f, 2.4f)
					.block(sponge, sign * 1.4, 8.2, 0, 1.5f, 1.4f, 1.6f).block(vein, sign * 1.0, 8.9, 0, 0.5f, 2.2f, 0.5f, sign * 25f);
			}
			for (int i = 0; i < 5; i++) {
				lungs.block(bone, 0, 5.8 + i * 0.9, 0, 1.4f, 0.22f, 1.4f);
			}
			lungs.block(bone, -2.8, 3.6, 1.8, 0.4f, 3.4f, 0.4f, 12f).block(bone, 2.8, 3.6, 1.8, 0.4f, 3.4f, 0.4f, -12f).block(bone, 0, 3.0, 2.2, 3.0f, 0.3f, 0.3f);
			lungs.start();
			onCleanup(lungs::stop);
		}
	}
}
