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
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/**
 * Copy 16, Saltglass. A listening post that lost its signal and kept listening. Salt flats with brine pans and sink holes, dunes of
 * fused glass that all lean one way, ground stood up into hollow spires that sing when the wind is up, and drifts where the post's
 * dishes lie in the ground like bowls and its tape still unwinds across the salt. The wind comes in gusts, and in a gust the whole
 * place plays.
 */
public final class Saltglass extends Copy {
	private static final String[] PARTS = {"salt_flat", "glass_dunes", "singing_spires", "tape_drifts"};
	private static final double GUST = 0.62;
	private static final int NOTE = 0x9CE8F0;
	private static final int DEEP = 0x3A6C8C;
	private static final int TAPE = 0x8A5A3A;
	private static final double[] SCALE = {0, 2, 4, 7, 9, 12, 14};
	private static final Map<UUID, long[]> PIPES = new HashMap<>();
	private static final Map<LivingEntity, Long> RINGING = new HashMap<>();
	private static MobType listener;
	private static MobType chimer;
	private static MobType body;

	public Saltglass() {
		super("16", "Saltglass", -9, 0xA8DCE4);
	}

	/** How hard the wind blows at a moment, 0 to 1. Everyone in the copy sees the same wind. */
	public static double wind(long tick) {
		double a = Math.sin(tick / 900.0), b = Math.sin(tick / 313.0 + 1.7), c = Math.sin(tick / 2113.0 + 4.0);
		return Math.max(0, Math.min(1, 0.5 + 0.28 * a + 0.17 * b + 0.2 * c));
	}

	private static double pitch(int degree) {
		return 0.5 * Math.pow(2, SCALE[Math.floorMod(degree, SCALE.length)] / 12.0);
	}

	@Override
	public String arrival() {
		return "Reading: low. The wind is up and something is holding one note.";
	}

	@Override
	public List<String> biomes() {
		return List.of(PARTS);
	}

	@Override
	public List<String> rock() {
		return List.of("cc:salt_crust", "cc:rock_salt", "cc:dune_glass");
	}

	@Override
	public String bossPlace() {
		return "saltglass_sounding_floor";
	}

	@Override
	public Land land(long seed, Ground original) {
		return new Flats(seed);
	}

	/** Gusts shove anyone in the open and every gust sets some pipe off somewhere near. */
	@Override
	public void breathe(ServerPlayer player, ServerLevel level) {
		double wind = wind(level.getGameTime());
		if (wind < GUST) {
			return;
		}
		Flats.Dir way = Flats.dirOf(level.getSeed());
		if (!player.isShiftKeyDown() && level.canSeeSky(player.blockPosition())) {
			player.setDeltaMovement(player.getDeltaMovement().add(way.x * 0.07 * wind, 0, way.z * 0.07 * wind));
			player.connection.send(new ClientboundSetEntityMotionPacket(player));
		}
		int voices = 1 + (int) ((wind - GUST) * 8);
		for (int i = 0; i < voices; i++) {
			Vec3 at = player.position().add(level.getRandom().nextGaussian() * 16, 8 + level.getRandom().nextInt(30), level.getRandom().nextGaussian() * 16);
			int degree = level.getRandom().nextInt(14);
			Acts.sound(level, at, i % 2 == 0 ? "block.note_block.flute" : "block.amethyst_block.resonate", 1.4, pitch(degree) * (i % 2 == 0 ? 1.6 : 1.0));
			Sfx.burst(level, at, ParticleTypes.NOTE, 1, 0.4);
		}
	}

	/**
	 * Four kinds of ground in cells about 230 blocks across. Flats lie at one level with brine pans, salt plates ridged at their seams
	 * and sink holes. Dunes are one-sided waves lined up across the wind, the long face windward and the short face a drop. Spires
	 * stand on stepped glass shelves. Drifts roll low and have dishes pressed into them, bowls whose rims are panelled.
	 */
	private static final class Flats extends Land {
		private static final int BASE = 78;
		private static final int BRINE = 77;
		private final double wx, wz;
		private final BlockState crust = b("cc:salt_crust"), rockSalt = b("cc:rock_salt"), dune = b("cc:dune_glass"), spire = b("cc:spire_glass"), bed = b("bedrock"), water = b("water"),
			tape = b("brown_concrete"), black = b("black_concrete"), panel = b("smooth_quartz"), panel2 = b("calcite"), joint = b("light_gray_concrete"), iron = b("iron_block"),
			quartz = b("chiseled_quartz_block"), rod = b("lightning_rod"), copper = b("waxed_oxidized_cut_copper"), bars = b("iron_bars");

		record Dir(double x, double z) {
		}

		static Dir dirOf(long seed) {
			double a = Noise.unit(Noise.hash(seed, 16, 1)) * Math.PI * 2;
			return new Dir(Math.cos(a), Math.sin(a));
		}

		Flats(long seed) {
			super(seed);
			Dir d = dirOf(seed);
			wx = d.x;
			wz = d.z;
		}

		@Override
		public int seaLevel() {
			return BRINE + 1;
		}

		/** Everything one column needs to know about the ground there. */
		private final class Here {
			int kind;
			double blend;
			double h;
			double phase = -1;
			double dishT = -1;
			double dishAngle;
			double dishRadius;
			int shaft;
			boolean pan;
			boolean seam;

			Here(int x, int z) {
				Noise.Cell cell = Noise.cell(seed ^ 1, x, z, 230);
				kind = (int) (cell.roll(1) * 4);
				blend = Noise.step(2, 46, cell.edge());
				double base = BASE + 8 * Noise.layers(seed ^ 2, x, z, 300, 3);
				double own;
				switch (kind) {
					case 0 -> {
						own = base - 1 + 1.5 * Noise.layers(seed ^ 3, x, z, 50, 2);
						double p = Noise.at(seed ^ 4, x, z, 120);
						if (p > 0.3) {
							pan = true;
							own = BRINE - 2 - (p - 0.3) * 6;
						} else if (Noise.cell(seed ^ 5, x, z, 13).edge() < 1.0) {
							seam = true;
							own += 1;
						}
						Noise.Cell hole = Noise.cell(seed ^ 6, x, z, 150);
						if (hole.roll(1) < 0.4 && blend > 0.7) {
							double r = 6 + hole.roll(2) * 6, t = hole.distance() / r;
							if (t < 1) {
								shaft = (int) (44 * (1 - t * t));
							} else if (t < 1.25) {
								own += 2 * (1.25 - t) / 0.25;
							}
						}
					}
					case 1 -> {
						double u = x * wx + z * wz;
						double shifted = u + 30 * Noise.at(seed ^ 6, x, z, 90);
						double s = shifted / 58.0 - Math.floor(shifted / 58.0);
						phase = s;
						double prof = s < 0.78 ? 0.5 - 0.5 * Math.cos(Math.PI * s / 0.78) : 1 - (s - 0.78) / 0.22;
						double amp = 22 + 20 * (0.5 + 0.5 * Noise.at(seed ^ 7, x, z, 150));
						own = BASE + 10 + amp * prof + 36 * Math.pow(0.5 + 0.5 * Noise.layers(seed ^ 8, x, z, 240, 2), 1.5);
					}
					case 2 -> own = base + 4 + 22 * Math.pow(Noise.ridge(seed ^ 11, x, z, 130), 1.7) + 6 * Noise.layers(seed ^ 12, x, z, 36, 2);
					default -> {
						own = base + 8 + 16 * Noise.layers(seed ^ 21, x, z, 95, 3) + 3 * Math.sin((x * wx + z * wz) / 9 + 3 * Noise.at(seed ^ 24, x, z, 40));
						Noise.Cell dish = Noise.cell(seed ^ 22, x, z, 190);
						if (dish.roll(1) < 0.75 && blend > 0.5) {
							double r = 30 + dish.roll(2) * 16, t = dish.distance() / r, depth = 18 + dish.roll(3) * 8, top = BASE + 12;
							double bowl = top - depth * Math.max(0, 1 - t * t) + 6 * Math.exp(-Math.pow((t - 1) / 0.1, 2));
							own = Noise.mix(own, bowl, 1 - Noise.step(1.05, 1.35, t));
							if (t < 1.0) {
								dishT = t;
								dishRadius = r;
								dishAngle = Math.atan2(z - dish.z(), x - dish.x());
							}
						}
					}
				}
				h = Noise.mix(base, own, blend);
			}

			int top() {
				return (int) Math.round(h) - shaft;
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
			c.fill(c.minY + 1, top, rockSalt);
			for (int y = c.minY + 2; y < top - 3; y++) {
				if (Math.floorMod(y * 2 + (int) (c.x * 0.15 + c.z * 0.1), 23) < 3) {
					c.set(y, dune);
				}
			}
			// Tunnels where two slow fields cross zero, and now and then a vaulted chamber under them.
			for (int y = -52; y < top - 8; y += 4) {
				double a = Noise.at(seed ^ 31, c.x, y, c.z, 38), b = Noise.at(seed ^ 32, c.x, y, c.z, 38);
				boolean open = Math.abs(a) < 0.06 && Math.abs(b) < 0.06 || y < 12 && Noise.at(seed ^ 34, c.x, y, c.z, 60) > 0.52;
				if (open) {
					c.fill(y, y + 3, b("air"));
				}
			}
			switch (h.kind) {
				case 0 -> {
					if (h.pan) {
						c.set(top, rockSalt);
						c.fill(top + 1, BRINE, water);
					} else {
						c.fill(top - 2, top, crust);
						if (h.seam) {
							c.set(top, rockSalt);
						}
					}
					if (h.shaft > 0) {
						c.fill(top + 1, top + 8, water);
						c.set(top, rockSalt);
					}
				}
				case 1 -> {
					c.fill(top - 3, top, dune);
					if (Math.floorMod((int) Math.floor(h.phase * 23), 5) == 0 || h.phase > 0.77 && h.phase < 0.8) {
						c.set(top, spire);
					}
				}
				case 2 -> {
					for (int y = top - 40; y < top; y++) {
						int band = Math.floorMod((y >> 2) + Math.floorDiv(c.x, 40), 4);
						if (band == 0) {
							c.set(y, crust);
						} else if (band == 1) {
							c.set(y, spire);
						}
					}
					c.set(top, Noise.at(seed ^ 41, c.x, c.z, 9) > 0.1 ? spire : crust);
				}
				default -> {
					c.fill(top - 2, top, crust);
					if (h.dishT >= 0) {
						double ring = h.dishT * h.dishRadius;
						int sector = (int) Math.floor((h.dishAngle + Math.PI) / (Math.PI * 2 / 32));
						boolean seamed = Math.floorMod((int) ring, 6) == 0 || Math.abs(h.dishAngle * ring % (Math.PI * 2 * ring / 32)) < 0.6;
						c.set(top, h.dishT < 0.05 ? iron : seamed ? joint : (sector + (int) ring / 6) % 2 == 0 ? panel : panel2);
					} else if (Noise.ridge(seed ^ 23, c.x, c.z, 14) > 0.975) {
						c.set(top, black);
					} else if (Noise.ridge(seed ^ 23, c.x, c.z, 14) > 0.93) {
						c.set(top, tape);
					} else {
						c.set(top, crust);
					}
				}
			}
		}

		/** A hollow pipe of glass, leaning, wider at the foot, with slits cut on the windward side and the mouth cut on a slant. */
		private void pipe(Dresser d, int x, int y, int z, double r, int height, double leanX, double leanZ, BlockState state) {
			int reach = (int) Math.ceil(r + 2);
			for (int dy = -2; dy <= height; dy++) {
				double t = Math.max(0, dy) / (double) height, ri = r * (1 - 0.3 * t) + (dy < 2 ? 1 : 0);
				double cx = x + leanX * t, cz = z + leanZ * t;
				int slit = (int) (height * 0.55), slit2 = (int) (height * 0.8);
				for (int ox = -reach; ox <= reach; ox++) {
					for (int oz = -reach; oz <= reach; oz++) {
						double dd = Math.hypot(ox, oz);
						if (dd > ri + 0.3 || dd <= ri - 1.0) {
							continue;
						}
						boolean windward = (ox * wx + oz * wz) > 0.8 * dd;
						if (windward && (dy >= slit && dy <= slit + 2 || dy >= slit2 && dy <= slit2 + 1)) {
							continue;
						}
						if (dy == height && ox + oz > 0) {
							continue;
						}
						d.set((int) Math.round(cx) + ox, y + dy, (int) Math.round(cz) + oz, state);
					}
				}
			}
		}

		@Override
		public void dress(Dresser d) {
			// Spires: tall hollow pipes, singly and in fans where the lengths run up like an organ's.
			d.scatter(0.22, 2, (x, y, z) -> pipe(d, x, y, z, d.range(2.5, 5.5), d.range(30, 100), d.range(-5.0, 5.0), d.range(-5.0, 5.0), spire));
			d.scatter(0.16, 2, (x, y, z) -> {
				double a = d.range(0.0, Math.PI);
				int n = d.range(5, 7);
				for (int i = 0; i < n; i++) {
					double off = (i - (n - 1) / 2.0) * 4.2;
					int px = (int) Math.round(x + Math.cos(a) * off), pz = (int) Math.round(z + Math.sin(a) * off);
					pipe(d, px, d.land.surface(px, pz) + 1, pz, 1.9, 14 + i * 5, Math.cos(a) * off * 0.3, Math.sin(a) * off * 0.3, spire);
				}
			});
			d.scatter(0.8, 2, (x, y, z) -> d.spike(x, y, z, d.range(0.8, 1.6), d.range(4, 9), d.range(-2.0, 2.0), d.range(-2.0, 2.0), spire));
			// Dunes: banks of short pipes sticking out of the crests, all fanned the same way.
			d.scatter(0.35, 1, (x, y, z) -> {
				int n = d.range(4, 6);
				for (int i = 0; i < n; i++) {
					int px = (int) Math.round(x + -wz * (i - n / 2.0) * 3.4), pz = (int) Math.round(z + wx * (i - n / 2.0) * 3.4);
					pipe(d, px, d.land.surface(px, pz) - 2, pz, 1.5, 6 + i * 2, wx * 2, wz * 2, spire);
				}
			});
			d.scatter(0.5, 1, (x, y, z) -> d.spike(x, y, z, 1.0, d.range(3, 7), wx * 2, wz * 2, dune));
			// Flats: tuning forks, salt arches and clustered crystal.
			d.scatter(0.1, 0, (x, y, z) -> {
				int h = d.range(14, 30);
				int ax = (int) Math.round(-wz * 3), az = (int) Math.round(wx * 3);
				d.post(x, y - 1, z, h, spire);
				d.post(x + ax, y - 1, z + az, h, spire);
				d.set(x + ax / 3, y - 1, z + az / 3, quartz);
				d.set(x + ax * 2 / 3, y - 1, z + az * 2 / 3, quartz);
				d.set(x + ax / 2, y - 2, z + az / 2, quartz);
				d.post(x + ax / 2, y, z + az / 2, 4, iron);
			});
			d.scatter(0.07, 0, (x, y, z) -> d.arch(x, y, z, d.range(0.0, Math.PI), d.range(12.0, 18.0), d.range(7.0, 12.0), 1.6, crust));
			d.scatter(0.7, 0, (x, y, z) -> {
				for (int i = 0; i < 4; i++) {
					d.spike(x + d.range(-2, 2), y, z + d.range(-2, 2), 0.9, d.range(3, 8), d.range(-1.0, 1.0), d.range(-1.0, 1.0), crust);
				}
			});
			// Drifts: spools, ribbons of tape on the wind and a mast in the middle of every dish.
			d.scatter(0.3, 3, (x, y, z) -> {
				if (d.get(x, y - 1, z).isAir()) {
					return;
				}
				double r = d.range(3.5, 5.5);
				d.post(x, y, z, 6, iron);
				d.disc(x, y, z, r, false, black);
				d.disc(x, y + 5, z, r, false, black);
				for (int i = 1; i < 5; i++) {
					d.disc(x, y + i, z, r - 1.4, false, tape);
				}
			});
			d.scatter(0.7, 3, (x, y, z) -> {
				double px = x, py = y + 1, pz = z;
				BlockState lay = d.random.nextInt(3) == 0 ? black : tape;
				double phase = d.range(0.0, 6.0);
				for (int i = 1; i <= 7; i++) {
					double nx = x + wx * i * 3 + -wz * Math.sin(phase + i) * 2, nz = z + wz * i * 3 + wx * Math.sin(phase + i) * 2, ny = y + 1 + Math.sin(i * 0.7 + phase) * 1.8 + i * 0.6;
					d.beam(px, py, pz, nx, ny, nz, 0.5, 0.5, lay);
					px = nx;
					py = ny;
					pz = nz;
				}
			});
			Noise.Cell dish = Noise.cell(seed ^ 22, d.x0 + 8, d.z0 + 8, 190);
			int mx = (int) Math.round(dish.x()), mz = (int) Math.round(dish.z());
			if (dish.roll(1) < 0.75 && mx >= d.x0 && mx < d.x0 + 16 && mz >= d.z0 && mz < d.z0 + 16 && biome(mx, mz) == 3) {
				int floor = surface(mx, mz) + 1, topY = floor + 30;
				d.post(mx, floor, mz, 30, copper);
				d.post(mx, topY, mz, 2, iron);
				d.post(mx, topY + 2, mz, 3, rod);
				for (int i = 0; i < 3; i++) {
					double a = Math.PI * 2 * i / 3 + 0.4;
					int ex = (int) Math.round(mx + Math.cos(a) * 14), ez = (int) Math.round(mz + Math.sin(a) * 14);
					d.beam(mx, topY - 2, mz, ex, d.land.surface(ex, ez) + 1, ez, 0.6, 0.6, bars);
				}
				for (int i = 0; i < 5; i++) {
					double a = i * 1.26, px = mx, py = topY - 1, pz = mz;
					for (int k = 1; k <= 6; k++) {
						double nx = mx + wx * k * 3 + Math.cos(a) * k * 0.6, nz = mz + wz * k * 3 + Math.sin(a) * k * 0.6, ny = topY - 1 - k * 1.2 + Math.sin(k + a) * 1.5;
						d.beam(px, py, pz, nx, ny, nz, 0.5, 0.5, i % 2 == 0 ? tape : black);
						px = nx;
						py = ny;
						pz = nz;
					}
				}
			}
		}
	}

	@Override
	protected void content(Kit kit) {
		Acts act = kit.acts();
		kit.block("salt_crust", "Salt Crust", 0.9, 0, "A crust cracked into plates. Each plate is the size the sun allowed.");
		kit.block("rock_salt", "Rock Salt", 1.4, 0, "Pink at the heart. It rings when it is struck and keeps ringing.");
		kit.block("dune_glass", "Dune Glass", 1.1, 0, "Sand that was fused by one very long flash and then left to lean.");
		kit.block("spire_glass", "Spire Glass", 1.6, 2, "Clear to the core. Hold it to your ear.");
		kit.ore("saltglass", "Saltglass", 0, -20, 140, 0, Items.PRISMARINE_SHARD, "Salt that melted and came out clear. It is very cold and has a grain like a voice.");
		kit.ore("chime_quartz", "Chime Quartz", 1, -40, 120, 0, Items.QUARTZ, "Every piece is cut to one note. They were all a little flat.");
		kit.ore("fulgur", "Fulgur", 2, -64, 40, 3, Items.GLOWSTONE_DUST, "Where a bolt struck the dunes and stayed. It is still warm and still a bit loud.");
		kit.ore("whitelye", "Whitelye", 3, -64, 0, 1, Items.BONE_MEAL, "What the brine sinks to. Do not put it near anything you want to keep.");
		kit.part("low_note_reed", "Reed of the Low Note", Items.BAMBOO, "A tongue of brass that shook so long it will not lie flat. Hold it and your teeth hum.");

		kit.armour("pipeglass", "Pipeglass", new String[] {"Pipe Crown", "Windchest Plate", "Stop Greaves", "Pedal Boots"}, 0xBFE6EA, 1.0,
				"Clear shards fanned out like organ pipes. It plays a little when you walk.", INTELLIGENCE, 40, ABILITY_DAMAGE, 6)
			.two("Voiced. +20 Ability Damage and +30 Intelligence.", ABILITY_DAMAGE, 20, INTELLIGENCE, 30)
			.four("Seven Pipes: each hit you land sounds a pipe. The seventh within five seconds is a chord that cuts everything within six blocks of the target for 420. In wind you are also 30 faster.", STRENGTH, 40)
			.always(player -> {
				if (Acts.every(player, "pipeglass_wind", 10) && wind(player.level().getGameTime()) > GUST && player.level().canSeeSky(player.blockPosition())) {
					act.buff(player, "pipeglass_wind", 1.5, SPEED, 30);
				}
			})
			.on(1, Kit.onHit("Seven Pipes", 0, "With the whole set worn, the seventh hit inside five seconds is a chord that cuts everything within six blocks of the target for 420.", (player, target) -> {
				if (Gear.setForm(player, "pipeglass") <= 0) {
					return;
				}
				long now = Tasks.tick();
				long[] pipes = PIPES.computeIfAbsent(player.getUUID(), key -> new long[2]);
				if (now - pipes[1] > 100) {
					pipes[0] = 0;
				}
				pipes[1] = now;
				pipes[0]++;
				Acts.sound(player, "block.note_block.chime", 1.0, pitch((int) pipes[0] - 1) * 1.8);
				if (pipes[0] >= 7) {
					pipes[0] = 0;
					Vec3 at = target.position();
					Gear.nearby(player.level(), at, 6, Gear.enemies(player)).forEach(each -> act.strike(player, each, 420));
					Sfx.circle(player.level(), at.add(0, 0.3, 0), 6, ParticleTypes.END_ROD, 48);
					Acts.sound(player, "block.bell.resonate", 1.5, 0.7);
				}
			})).winged().make();

		kit.gear("tuning_blade", "Tuning Blade", ItemKind.SWORD, true, "Two prongs and a stem. It was struck once and has not stopped.",
			List.of(Kit.click("Strike the Fork", 60, 9, "Three rings go out from you, a half second apart, at 4, 8 and 12 blocks. Each cuts what it passes for 170. The second throws it clear.", player -> {
				ServerLevel level = player.level();
				Vec3 at = player.position();
				double[] outer = {4, 8, 12};
				for (int i = 0; i < 3; i++) {
					int n = i;
					double inner = n == 0 ? 0.5 : outer[n - 1];
					Telegraph.ring(level, at, inner, outer[n], 8 + n * 10, NOTE).onFire(() -> {
						Gear.nearby(level, at, outer[n], Gear.enemies(player)).stream().filter(each -> each.position().distanceTo(at) >= inner).forEach(each -> {
							act.strike(player, each, 170);
							if (n == 1 && !Gear.resistsControl(each)) {
								Vec3 away = each.position().subtract(at).normalize();
								each.setDeltaMovement(away.x * 1.0, 0.3, away.z * 1.0);
								each.needsSync = true;
							}
						});
						Acts.sound(level, at, "block.bell.use", 1.2, 1.7 - n * 0.4);
					});
				}
			})), DAMAGE, 205, STRENGTH, 85, CRIT_DAMAGE, 50, INTELLIGENCE, 30);
		kit.gear("pipe_lance", "Pipe Lance", ItemKind.SPEAR, false, "One long pipe with the mouth at the wrong end. Blow in the other.",
			List.of(Kit.click("Blow Through", 50, 7, "Wind goes down the shaft and out of the tip. A lane 20 blocks long cuts for 320 and carries everything in it to the far end.", player -> {
				ServerLevel level = player.level();
				Vec3 eye = player.getEyePosition().add(0, -0.4, 0), look = player.getLookAngle(), end = eye.add(look.scale(20));
				Gear.along(player, eye, end, 1.1).forEach(each -> {
					act.strike(player, each, 320);
					if (!Gear.resistsControl(each)) {
						each.setDeltaMovement(look.x * 1.6, 0.25 + Math.max(0, look.y) * 0.5, look.z * 1.6);
						each.needsSync = true;
					}
				});
				Beam.fire(level, eye, end, new Beam.Options(0xBFF4F8, 0.25f, 8, true));
				Acts.sound(player, "item.trident.riptide_1", 1, 1.4);
			})), DAMAGE, 178, STRENGTH, 85, SPEED, 10);
		kit.gear("aeolian_bow", "Aeolian Bow", ItemKind.BOW, false, "Strung for the wind and not for the hand. It plays itself on bad days.",
			List.of(Kit.onHit("Sympathy", 0, "A struck enemy rings for three seconds. Hit it again while it rings and everything within four and a half blocks of it is cut for 140 and rings too.", (player, target) -> {
				long now = Tasks.tick();
				RINGING.values().removeIf(until -> until < now);
				Long until = RINGING.get(target);
				RINGING.put(target, now + 60);
				Sfx.burst(player.level(), target.getEyePosition(), ParticleTypes.NOTE, 4, 0.5);
				if (until != null) {
					List<LivingEntity> near = Gear.nearby(player.level(), target.position(), 4.5, Gear.enemies(player));
					for (LivingEntity each : near) {
						if (each != target) {
							act.strike(player, each, 140);
							RINGING.put(each, now + 60);
							Beam.fire(player.level(), target.getBoundingBox().getCenter(), each.getBoundingBox().getCenter(), new Beam.Options(NOTE, 0.08f, 6, false));
						}
					}
					Acts.sound(player, "block.note_block.harp", 1, 1.5);
				}
			})), DAMAGE, 172, STRENGTH, 75, CRIT_CHANCE, 12);
		kit.gear("bellows_maul", "Bellows Maul", ItemKind.MACE, false, "A smith's bellows with the nozzle off. It still takes a great deal of air.",
			List.of(Kit.click("Updraft", 55, 8, "Slams the ground five blocks round for 240. Everything caught is thrown high, and whatever is still in the air a second later is cut for 280.", player -> {
				Vec3 at = player.position().add(com.civilcraft.slayer.Kit.flat(player.getLookAngle()).scale(2.5));
				ServerLevel level = player.level();
				act.blast(player, at, NOTE, 5, 10, 240, hit -> {
					hit.forEach(each -> {
						if (!Gear.resistsControl(each)) {
							each.setDeltaMovement(0, 1.1, 0);
							each.needsSync = true;
						}
					});
					Sfx.burst(level, at, ParticleTypes.CLOUD, 30, 0.3);
					Acts.sound(level, at, "block.piston.extend", 1.2, 0.6);
					Tasks.later(20, () -> hit.forEach(each -> {
						if (each.isAlive() && !each.onGround()) {
							act.strike(player, each, 280);
						}
					}));
				});
			})), DAMAGE, 240, STRENGTH, 100, DEFENSE, 25);
		kit.gear("ear_trumpet", "Ear Trumpet", ItemKind.STAFF, false, "It is for listening. It has never been pointed at anything that did not mind.",
			List.of(Kit.click("Eavesdrop", 70, 12, "Listens in a 26 block circle. Everything in it glows for eight seconds and is cut for 110. Whatever is standing still has given itself away and is cut for 450.", player -> {
				ServerLevel level = player.level();
				Vec3 at = player.position();
				Gear.nearby(level, at, 26, Gear.enemies(player)).forEach(each -> {
					boolean still = each.getDeltaMovement().horizontalDistanceSqr() < 0.0009;
					act.strike(player, each, still ? 450 : 110);
					Acts.effect(each, MobEffects.GLOWING, 8, 1);
				});
				for (int i = 1; i <= 4; i++) {
					int r = i * 6;
					Tasks.later(i * 4, () -> Sfx.circle(level, at.add(0, 0.2, 0), r, ParticleTypes.END_ROD, r * 4));
				}
				Acts.sound(player, "block.amethyst_block.resonate", 1.2, 0.6);
			})), DAMAGE, 84, INTELLIGENCE, 224);

		kit.tool(ItemKind.PICKAXE, "sounding_pick", "Sounding Pick", "A geologist's hammer with a tuning fork for a head.",
			Kit.click("Sound the Rock", 30, 20, "Taps the rock. The eight nearest ores of this world within twelve blocks answer with a note, the nearer the louder.", player -> {
				ServerLevel level = player.level();
				Set<net.minecraft.world.level.block.Block> ores = new HashSet<>();
				ores().forEach(ore -> ores.add(Blk.of("cc:" + ore.blockId()).getBlock()));
				BlockPos mid = player.blockPosition();
				List<BlockPos> found = new ArrayList<>();
				for (BlockPos each : BlockPos.betweenClosed(mid.offset(-12, -12, -12), mid.offset(12, 12, 12))) {
					if (ores.contains(level.getBlockState(each).getBlock())) {
						found.add(each.immutable());
					}
				}
				found.sort((a, b) -> Double.compare(a.distSqr(mid), b.distSqr(mid)));
				for (int i = 0; i < Math.min(8, found.size()); i++) {
					BlockPos at = found.get(i);
					double d = Math.sqrt(at.distSqr(mid));
					Vec3 centre = Vec3.atCenterOf(at);
					Tasks.later(i * 3, () -> {
						Acts.sound(level, centre, "block.note_block.bell", Math.max(0.2, 1.4 - d / 10), 0.6 + d / 24);
						Sfx.burst(level, centre, ParticleTypes.NOTE, 2, 0.3);
					});
				}
			}));
		kit.tool(ItemKind.TOOL_AXE, "reed_axe", "Reed Axe", "Cuts glass reeds clean and does not scratch the note.", null, STRENGTH, 12);
		kit.tool(ItemKind.SHOVEL, "brine_spade", "Brine Spade", "For digging out what the pans left behind.", null, DEFENSE, 14);
		kit.tool(ItemKind.HOE, "salt_rake", "Salt Rake", "The rows come out in plates.", null, HEALTH, 22);
		kit.tool(ItemKind.FISHING_ROD, "tape_rod", "Tape Rod", "The line is a strip of tape. What bites comes up with a voice on it.", null, INTELLIGENCE, 20);

		kit.charm("wax_plug", "Wax Plug", Items.HONEYCOMB, "Issued with the post. Nobody could say what for. Everybody still has theirs.",
			"While the wind is up you have 80 more Defense.", player -> {
				if (wind(player.level().getGameTime()) > GUST) {
					act.buff(player, "wax_plug", 1, DEFENSE, 80);
				}
			}, HEALTH, 30, DEFENSE, 10);
		kit.charm("spare_reel", "Spare Reel", Items.MUSIC_DISC_STAL, "A reel of tape in a tin. It is the one where nothing went wrong.",
			"Below half health you mend 2% of your health every five seconds, played back from earlier.", player -> {
				if (Vitals.hp(player) < Vitals.maxHp(player) * 0.5 && Acts.every(player, "spare_reel", 10)) {
					Acts.heal(player, 0.02);
				}
			}, HEALTH, 40, STRENGTH, 15);
		kit.food("salt_tablet", "Salt Tablet", Items.SUGAR, "It tastes of the whole sea at once and of nothing else.", "Eat", "Heals 30% of your health and gives 50 more Defense for 20 seconds.", 25, player -> {
			Acts.heal(player, 0.3);
			act.buff(player, "salt_tablet", 20, DEFENSE, 50);
		}, "minecraft:sugar", 2, "minecraft:bone_meal", 1);
		kit.food("brine_tonic", "Brine Tonic", Items.HONEY_BOTTLE, "Clear, cold and slightly flat. Drink it before it goes off the note.", "Drink",
			"Gives 60 more Intelligence and 25 more Speed for 30 seconds and puts you out if you are on fire.", 40, player -> {
				act.buff(player, "brine_tonic", 30, INTELLIGENCE, 60, SPEED, 25);
				player.clearFire();
			}, "minecraft:glass_bottle", 1, "minecraft:sugar", 1);
		kit.odd("wind_whistle", "Whistle for Wind", Items.NAUTILUS_SHELL, "A shell with a hole in it. Everything here comes when it is called.",
			Kit.click("Call the Wind", 0, 40, "A wall of wind 14 blocks wide stands in front of you for six seconds. It shoves enemies back and turns every arrow and bolt that is not yours.", player -> {
				ServerLevel level = player.level();
				Vec3 way = com.civilcraft.slayer.Kit.flat(player.getLookAngle()), side = new Vec3(-way.z, 0, way.x), mid = player.position().add(way.scale(5));
				Telegraph.line(level, mid.subtract(side.scale(7)), mid.add(side.scale(7)), 1.2, 120, 0xBFF4F8);
				Tasks.Handle gale = Tasks.every(2, () -> {
					for (LivingEntity each : Gear.nearby(level, mid, 9, Gear.enemies(player))) {
						Vec3 off = each.position().subtract(mid);
						if (Math.abs(off.dot(side)) <= 7 && Math.abs(off.dot(way)) <= 2.2 && !Gear.resistsControl(each)) {
							each.setDeltaMovement(way.x * 0.8, 0.15, way.z * 0.8);
							each.needsSync = true;
						}
					}
					for (Projectile shot : level.getEntitiesOfClass(Projectile.class, new AABB(mid.x - 9, mid.y - 2, mid.z - 9, mid.x + 9, mid.y + 5, mid.z + 9))) {
						Vec3 off = shot.position().subtract(mid);
						if (shot.getOwner() != player && Math.abs(off.dot(side)) <= 7 && Math.abs(off.dot(way)) <= 2.2) {
							shot.setDeltaMovement(way.scale(Math.max(0.5, shot.getDeltaMovement().length())));
							shot.needsSync = true;
						}
					}
					Sfx.line(level, mid.subtract(side.scale(7)).add(0, 1, 0), mid.add(side.scale(7)).add(0, 1, 0), ParticleTypes.CLOUD, 1.0);
				});
				Tasks.later(120, gale::cancel);
				Acts.sound(player, "item.goat_horn.sound.0", 1, 1.2);
			}));

		creatures(kit);
		site("saltglass_dish_hut", "The Dish Hut", 4, "saltglass_listener", "saltglass_listener", "saltglass_chimer");
		site("saltglass_tape_library", "The Tape Library", 3, "saltglass_chimer", "saltglass_listener", "saltglass_listener");
		site("saltglass_pipe_hall", "The Pipe Hall", 3, "saltglass_chimer", "saltglass_chimer", "saltglass_listener");
		kit.loot("saltglass_dish_hut", Loot.drop("minecraft:paper", 3, 8, 0.7), Loot.drop("salt_tablet", 1, 3, 0.6), Loot.rare("wax_plug", 0.02));
		kit.loot("saltglass_tape_library", Loot.drop("minecraft:paper", 4, 12, 0.8), Loot.drop("division_scrap", 1, 3, 0.4), Loot.drop("brine_tonic", 1, 2, 0.5), Loot.rare("spare_reel", 0.02));
		kit.loot("saltglass_pipe_hall", Loot.drop("minecraft:iron_ingot", 3, 9, 0.6), Loot.drop("minecraft:amethyst_shard", 2, 8, 0.6), Loot.rare("wind_whistle", 0.01));
		kit.loot("saltglass_sounding_floor", Loot.drop("minecraft:gold_ingot", 4, 12, 0.6), Loot.drop("brine_tonic", 2, 4, 0.8));
	}

	private void creatures(Kit kit) {
		listener = kit.creature(MobType.define("saltglass_listener", EntityTypes.ZOMBIE).name("Listener").hp(30).speed(1.05).every(10, mob -> {
			// It finds you by sound. Somebody creeping is not making any.
			if (mob.getTarget() instanceof ServerPlayer player && player.isShiftKeyDown() && player.distanceToSqr(mob) > 25) {
				mob.setTarget(null);
			}
		}), Look.suit("saltglass_listener").withHead());
		chimer = kit.creature(MobType.define("saltglass_chimer", EntityTypes.STRAY).name("Chimer").hp(24).equip(EquipmentSlot.MAINHAND, "minecraft:bow").every(70, mob -> {
			// It rings. The sound is loudest a little way off and nothing at all right beside it.
			if (mob.getTarget() instanceof ServerPlayer player && player.distanceToSqr(mob) < 400) {
				Vec3 at = mob.position();
				Telegraph.ring((ServerLevel) mob.level(), at, 2, 7, 30, NOTE).onFire(() -> {
					double d = player.position().distanceTo(at);
					if (player.isAlive() && d >= 2 && d <= 7) {
						Damage.deal(player, mob, Hit.mob(Vitals.maxHp(player) * 0.1).knockback(0));
					}
				});
				Acts.sound(mob, "block.amethyst_cluster.hit", 1.2, 0.8);
			}
		}), Look.suit("saltglass_chimer").withHead());
		MobType dishhead = kit.creature(MobType.define("saltglass_dishhead", EntityTypes.VINDICATOR).name("Dishhead").hp(46).speed(1.15).scale(1.15)
			.equip(EquipmentSlot.MAINHAND, "minecraft:iron_axe").every(40, mob -> {
				// It pings. Whoever is still on the line when the ping comes back is what it was listening for.
				if (mob.getTarget() instanceof ServerPlayer player && player.distanceToSqr(mob) > 36 && player.distanceToSqr(mob) < 900) {
					Vec3 from = mob.position().add(0, 0.1, 0), to = player.position();
					Telegraph.line((ServerLevel) mob.level(), from, to, 1.6, 24, DEEP).onFire(() -> {
						Vec3 line = to.subtract(from), rel = player.position().subtract(from);
						double t = Math.clamp(rel.dot(line) / Math.max(0.01, line.lengthSqr()), 0, 1);
						if (player.isAlive() && from.add(line.scale(t)).distanceTo(player.position()) < 1.3) {
							Damage.deal(player, mob, Hit.mob(Vitals.maxHp(player) * 0.13).knockback(0));
						}
						mob.setDeltaMovement(line.normalize().scale(1.1).add(0, 0.2, 0));
					});
					Acts.sound(mob, "block.sculk_sensor.clicking", 1.2, 0.7);
				}
			}), Look.suit("saltglass_dishhead").withHead());
		local(listener, 6);
		local(chimer, 4);
		hunter(dishhead);
		body = kit.creature(CopyBoss.body("saltglass_low_note", "The Low Note", EntityTypes.ZOMBIE, 2.8), null);
	}

	@Override
	public CopyBoss boss(ServerLevel level, Vec3 centre, int participants) {
		return new LowNote(this, level, centre, participants);
	}

	/**
	 * The Low Note: the lowest pipe of the post's organ, which was never meant to be played and was held down anyway. It rings the
	 * floor in bands with calm lanes between, sets a checker of hot cells and flips it, breathes everyone in and blows them out, and
	 * at the end drops a note that is loudest everywhere except right beside it.
	 */
	private static final class LowNote extends CopyBoss {
		LowNote(Copy copy, ServerLevel level, Vec3 centre, int participants) {
			super(copy, body, level, centre, participants, rare("spare_reel", 0.08), rare("wind_whistle", 0.04));
			basicAttack(pct(11), 1.7);
			move(subBass(), 1.6, 11);
			move(standingWave(), 1.8, 14);
			move(intake(), 1.5, 12);
			move(circles("Overtones", NOTE, 3, 20, Blk.of("cc:spire_glass"), target -> {
				Vec3 way = com.civilcraft.slayer.Kit.flat(target.position().subtract(boss().position()));
				List<Vec3> spots = new ArrayList<>();
				for (int k = 1; k <= 4; k++) {
					spots.add(boss().position().add(way.scale(5.5 * k)));
				}
				return spots;
			}), 1.4, 9);
			move(lanes("Tape Run", TAPE, 2.2, 22, target -> {
				List<Vec3> ends = new ArrayList<>();
				for (Vec3 each : everyone()) {
					Vec3 way = com.civilcraft.slayer.Kit.flat(each.subtract(boss().position()));
					ends.add(boss().position());
					ends.add(boss().position().add(way.scale(30)));
				}
				return ends;
			}), 1.4, 8);
			move(lowNote().fromPhase(2), 2.0, 22);
			phase(0.6, () -> {
				say("&7The pipe takes a breath. It is a long one.");
				call(chimer, 2, 9);
			});
			phase(0.3, () -> {
				say("&cA note too low to hear goes through your teeth.");
				call(listener, 3, 9);
			});
		}

		/** The floor rings in three bands, one after another. Between them it is quiet. */
		private Move subBass() {
			return Move.of("Sub-bass", (fight, target, windup) -> {
				Vec3 at = boss().position();
				double[][] bands = {{3, 7}, {10, 14}, {17, 21}};
				for (int i = 0; i < bands.length; i++) {
					Telegraph mark = Telegraph.ring(level(), at, bands[i][0], bands[i][1], windup + i * 16, NOTE);
					fight.mark(mark, () -> {
						fight.hit(mark, pct(20), 0.8, at);
						Acts.sound(boss(), "block.note_block.bass", 2, 0.5);
					});
				}
			});
		}

		/** A checker of hot cells that swaps with the cold ones a moment later, so the place you were standing is the place to leave. */
		private Move standingWave() {
			return Move.of("Standing Wave", (fight, target, windup) -> {
				Vec3 mid = centre();
				int parity = boss().getRandom().nextInt(2);
				for (int pass = 0; pass < 2; pass++) {
					for (int i = -2; i <= 2; i++) {
						for (int j = -2; j <= 2; j++) {
							if (((i + j + parity + pass) & 1) != 0) {
								continue;
							}
							Vec3 at = mid.add(i * 9, 0, j * 9);
							if (at.distanceTo(mid) > 24) {
								continue;
							}
							Telegraph mark = Telegraph.circle(level(), at, 4, windup + pass * 30, pass == 0 ? NOTE : DEEP);
							fight.mark(mark, () -> fight.hit(mark, pct(17), 0.5, at));
						}
					}
				}
			});
		}

		/** It breathes in and drags everyone towards it, then lets the breath out where they have been dragged to. */
		private Move intake() {
			return Move.of("Intake", (fight, target, windup) -> {
				Vec3 at = boss().position();
				for (int t = 0; t < windup; t += 4) {
					fight.after(t, () -> {
						for (ServerPlayer player : fight.present()) {
							Vec3 way = at.subtract(player.position()).multiply(1, 0, 1);
							double d = way.length();
							if (d > 3 && d < 32) {
								player.setDeltaMovement(player.getDeltaMovement().add(way.normalize().scale(0.2)));
								player.connection.send(new ClientboundSetEntityMotionPacket(player));
							}
						}
						Sfx.circle(level(), at.add(0, 1, 0), 10, ParticleTypes.CLOUD, 20);
					});
				}
				Telegraph mark = Telegraph.circle(level(), at, 7, windup + 4, DEEP);
				fight.mark(mark, () -> {
					fight.hit(mark, pct(32), 1.1, at);
					Acts.sound(boss(), "entity.breeze.wind_burst", 2, 0.6);
				});
			});
		}

		/** Everything beyond the pipe's own shadow is struck. The only quiet is close to it. */
		private Move lowNote() {
			return Move.of("The Low Note", (fight, target, windup) -> {
				Vec3 at = boss().position();
				Telegraph mark = Telegraph.ring(level(), at, 6.5, 30, windup, DEEP);
				Acts.sound(boss(), "block.note_block.bass", 3, 0.5);
				fight.mark(mark, () -> {
					fight.hit(mark, pct(40), 0.6, at);
					Acts.sound(boss(), "block.bell.resonate", 3, 0.5);
				});
			});
		}

		@Override
		protected void dress() {
			hideBody(boss());
			BlockState glass = Blk.of("light_blue_stained_glass"), clear = Blk.of("glass"), core = Blk.of("sea_lantern"), brass = Blk.of("waxed_exposed_cut_copper"), dark = Blk.of("black_concrete"),
				reed = Blk.of("cc:spire_glass"), plate = Blk.of("brown_concrete");
			Body pipe = Body.on(boss())
				.block(dark, 0, 0.9, 0, 3.6f, 0.25f, 3.6f, 30f).block(plate, 0, 1.25, 0, 3.0f, 0.2f, 3.0f, -45f)
				.block(brass, 0, 1.8, 0, 3.0f, 0.9f, 3.0f).block(brass, 0, 2.5, 0, 2.5f, 0.6f, 2.5f)
				.block(glass, 0, 6.2, 0, 2.2f, 7.4f, 2.2f).block(core, 0, 6.2, 0, 0.5f, 7.0f, 0.5f)
				.block(dark, 0, 3.7, 1.12, 1.5f, 1.1f, 0.12f).block(brass, 0, 4.35, 1.2, 1.7f, 0.18f, 0.4f).block(core, 0, 3.7, 1.14, 1.2f, 0.12f, 0.08f)
				.block(brass, 0, 10.0, 0, 2.5f, 0.35f, 2.5f).block(clear, 0, 10.4, 0, 1.6f, 0.5f, 1.6f).block(reed, 0, 10.9, 0, 0.3f, 0.7f, 0.3f);
			for (int i = 0; i < 4; i++) {
				double side = 1.9 + i * 1.0, tall = 7.4 - i * 1.7;
				float w = 0.8f - i * 0.08f;
				for (int sign = -1; sign <= 1; sign += 2) {
					pipe.block(glass, sign * side, 1 + tall / 2, -0.9 - i * 0.25, w, (float) tall, w);
					pipe.block(brass, sign * side, 1 + tall + 0.1, -0.9 - i * 0.25, w + 0.1f, 0.2f, w + 0.1f);
				}
			}
			pipe.start();
			onCleanup(pipe::stop);
		}
	}
}
