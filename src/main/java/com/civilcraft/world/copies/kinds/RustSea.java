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
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

/**
 * Copy 79, Rust Sea. Division 13 walked its armour down here and the armour would not come off. Dunes of iron flakes creep across the
 * ground in crescents and bury whoever stands still in them. Between the dunes lie the ribs and sealed bays of walking machines that
 * sank to the knee, with a red lamp still burning in some of them. Mesas of laminated plate shed their edges in steps, and funnels
 * where the flakes drain away turn slowly round a plug of hull. Plates that look like floor are not always floor.
 */
public final class RustSea extends Copy {
	private static final String[] PARTS = {"flake_dunes", "hull_fields", "plate_mesas", "the_drain"};
	private static final int RED = 0xE0402A;
	private static final int LAMP = 0xFF5A3C;
	private static final int OX = 0x8A2A22;
	private static final Map<UUID, double[]> GAIT = new HashMap<>();
	private static final Map<String, double[]> STILL = new HashMap<>();
	private static final Map<UUID, Long> LAMP_READY = new HashMap<>();
	private static final Map<LivingEntity, long[]> RIVETS = new HashMap<>();
	private static final Map<Long, Integer> CRUMBLING = new HashMap<>();
	private static MobType pilot;
	private static MobType spotter;
	private static MobType body;

	public RustSea() {
		super("79", "Rust Sea", -70, 0x9A4A2E);
	}

	@Override
	public String arrival() {
		return "Reading: low. The ground is going somewhere slowly and you are on it.";
	}

	@Override
	public List<String> biomes() {
		return List.of(PARTS);
	}

	@Override
	public List<String> rock() {
		return List.of("cc:flake_sand", "cc:rust_scale", "cc:hull_plate");
	}

	@Override
	public String bossPlace() {
		return "rustsea_thirteenth_hull";
	}

	@Override
	public Land land(long seed, Ground original) {
		return new Sea(seed);
	}

	/** Whether somebody has stayed about where they were since the last time this was asked for them. */
	private static boolean stood(ServerPlayer player, String key) {
		double[] last = STILL.computeIfAbsent(player.getUUID() + key, k -> new double[] {player.getX(), player.getZ()});
		boolean still = Math.hypot(player.getX() - last[0], player.getZ() - last[1]) < 0.45;
		last[0] = player.getX();
		last[1] = player.getZ();
		return still;
	}

	/**
	 * Once a second. Whoever stands still on loose flakes is slowly buried, a stack for every second, and moving frees them. A thin
	 * plate lets somebody stand on it once and then goes.
	 */
	@Override
	public void breathe(ServerPlayer player, ServerLevel level) {
		if (player.isSpectator()) {
			return;
		}
		BlockPos under = player.getOnPos();
		net.minecraft.world.level.block.Block below = level.getBlockState(under).getBlock();
		double[] sunk = STILL.computeIfAbsent(player.getUUID() + "sunk", k -> new double[] {0, 0, 0});
		if (below == Blk.of("cc:flake_sand").getBlock() && stood(player, "bury")) {
			sunk[2]++;
			if (sunk[2] >= 3) {
				Acts.effect(player, MobEffects.SLOWNESS, 3, (int) Math.min(4, sunk[2] / 3));
				Sfx.burst(level, player.position().add(0, 0.2, 0), ParticleTypes.ASH, 10, 0.05);
			}
			if (sunk[2] == 3) {
				Txt.actionBar(player, "&7The flakes are at your ankles and they are not stopping.");
			}
			if (sunk[2] >= 9) {
				Acts.effect(player, MobEffects.MINING_FATIGUE, 3, 1);
			}
			if (sunk[2] == 12) {
				Txt.actionBar(player, "&cThe flakes are at your knees.");
			}
		} else {
			stood(player, "bury");
			sunk[2] = 0;
		}
		if (below == Blk.of("cc:thin_plate").getBlock()) {
			long key = under.asLong();
			int seconds = CRUMBLING.merge(key, 1, Integer::sum);
			if (seconds >= 2) {
				CRUMBLING.remove(key);
				level.destroyBlock(under, false);
				Acts.sound(level, Vec3.atCenterOf(under), "block.copper.break", 1.2, 0.6);
				Sfx.burst(level, Vec3.atCenterOf(under), ParticleTypes.ASH, 20, 0.15);
			} else {
				Acts.sound(level, Vec3.atCenterOf(under), "block.chain.hit", 0.8, 0.5);
			}
		}
	}

	/**
	 * Four kinds of ground in cells about 220 blocks across. Dunes are crescents, each with its horns downwind and a steep lee face,
	 * one to every 80 blocks or so. Hull fields lie low and carry the ribs and sealed bays of a sunk machine, one to a cell, bent and
	 * pitched, and plates over pits. Mesas rise in terraces whose edges shear. Drains are funnels that the flakes run down.
	 */
	private static final class Sea extends Land {
		private static final int BASE = 84;
		private final double wx, wz;
		private final BlockState flake = b("cc:flake_sand"), scale = b("cc:rust_scale"), plate = b("cc:hull_plate"), thin = b("cc:thin_plate"), bed = b("bedrock"), air = b("air"),
			lamp = b("redstone_lamp[lit=true]"), bars = b("iron_bars"), iron = b("iron_block"), raw = b("raw_copper_block"), rawIron = b("raw_iron_block");

		Sea(long seed) {
			super(seed);
			double a = Noise.unit(Noise.hash(seed, 79, 1)) * Math.PI * 2;
			wx = Math.cos(a);
			wz = Math.sin(a);
		}

		private final class Here {
			Noise.Cell cell;
			int kind;
			double blend, h;
			boolean lee;
			double drain = -1, ang;
			int tier;
			boolean pit;

			Here(int x, int z) {
				cell = Noise.cell(seed ^ 1, x, z, 220);
				kind = (int) (cell.roll(1) * 4);
				blend = Noise.step(2, 46, cell.edge());
				double base = BASE + 6 * Noise.layers(seed ^ 2, x, z, 300, 3);
				double own;
				switch (kind) {
					case 0 -> {
						Noise.Cell d = Noise.cell(seed ^ 3, x, z, 80);
						double dx = x - d.x(), dz = z - d.z();
						double u = dx * wx + dz * wz, v = -dx * wz + dz * wx;
						double r = 13 + d.roll(1) * 9, amp = (16 + d.roll(2) * 18) * Noise.step(1, 16, d.edge());
						double a = u < 0 ? r * 1.7 : r * 0.7;
						double mound = Math.max(0, 1 - (u / a) * (u / a) - (v / r) * (v / r));
						double bite = Math.max(0, 1 - Math.pow((u - 0.45 * r) / (0.55 * r), 2) - Math.pow(v / (0.6 * r), 2));
						double shape = Math.max(0, mound - 0.9 * bite);
						lee = bite > 0.05;
						double ripple = 0.9 * Math.sin(u * 1.1 + 3 * Noise.at(seed ^ 4, x, z, 30)) * (shape > 0 ? 1 : 0.4);
						own = base - 3 + amp * shape + 2 * Noise.layers(seed ^ 5, x, z, 60, 2) + ripple;
					}
					case 1 -> {
						own = base - 5 + 3 * Noise.layers(seed ^ 6, x, z, 40, 2) + 5 * Math.pow(Math.max(0, Noise.at(seed ^ 7, x, z, 45)), 1.5);
						pit = Noise.ridge(seed ^ 42, x, z, 30) > 0.86;
					}
					case 2 -> {
						double q = Math.max(0, Math.min(1, 0.5 + 0.8 * Noise.layers(seed ^ 21, x, z, 170, 3)));
						double t = q * 6.2;
						int i = (int) Math.floor(t);
						tier = i;
						own = BASE + 6 + 9 * (i + Noise.step(0.72, 0.92, t - i)) + 2 * Noise.layers(seed ^ 22, x, z, 36, 2);
					}
					default -> {
						Noise.Cell f = Noise.cell(seed ^ 31, x, z, 200);
						double radius = 70 + f.roll(1) * 25, t = f.distance() / radius;
						ang = Math.atan2(z - f.z(), x - f.x());
						own = base + 2 * Noise.layers(seed ^ 32, x, z, 50, 2);
						if (t < 1.25) {
							drain = t;
							own = base - 55 * Math.pow(Math.max(0, 1 - t), 1.6) + 2.0 * Math.sin(ang * 3 + f.distance() * 0.35) * Math.min(1, t * 3) + 5 * Math.exp(-Math.pow((t - 1) / 0.12, 2));
						}
					}
				}
				h = Noise.mix(base, own, blend);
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
			return (int) (Noise.cell(seed ^ 1, x, z, 220).roll(1) * 4);
		}

		@Override
		public void column(Column c) {
			Here h = new Here(c.x, c.z);
			int top = h.top();
			c.set(c.minY, bed);
			c.fill(c.minY + 1, top, scale);
			for (int y = c.minY + 2; y < top - 3; y++) {
				if (Math.floorMod((y >> 1) + (int) (c.x * 0.1 + c.z * 0.07), 7) == 0) {
					c.set(y, plate);
				}
			}
			// Boiler runs where two slow fields cross zero, and now and then a hall under them.
			for (int y = -52; y < top - 8; y += 4) {
				double a = Noise.at(seed ^ 51, c.x, y, c.z, 34), b = Noise.at(seed ^ 52, c.x, y, c.z, 34);
				if (Math.abs(a) < 0.055 && Math.abs(b) < 0.055 || y < 8 && Noise.at(seed ^ 54, c.x, y, c.z, 56) > 0.54) {
					c.fill(y, y + 3, air);
				}
			}
			switch (h.kind) {
				case 0 -> {
					c.fill(Math.min(top - 3, BASE - 10), top, flake);
					if (Noise.at(seed ^ 61, c.x, c.z, 16) > 0.5) {
						c.set(top, scale);
					}
				}
				case 1 -> {
					c.fill(top - 2, top, flake);
					if (h.pit && h.blend > 0.5) {
						c.fill(top - 3, top - 1, air);
						c.set(top - 4, plate);
						c.set(top, thin);
					}
					if (h.blend > 0.3) {
						hull(c, h, top);
					}
				}
				case 2 -> {
					for (int y = top - 60; y < top; y++) {
						int band = Math.floorMod(y / 3 + Math.floorDiv(c.x, 40), 5);
						c.set(y, band == 0 ? plate : scale);
					}
					c.set(top, Noise.at(seed ^ 63, c.x, c.z, 22) > 0.1 ? flake : scale);
					// Shelves of flaking plate cut into the cliffs, so the edges overhang.
					for (int y = top - 34; y < top - 6; y += 4) {
						if (Noise.at(seed ^ 64, c.x, y, c.z, 24) > 0.58) {
							c.fill(y, y + 3, air);
						}
					}
				}
				default -> {
					c.fill(top - 3, top, flake);
					if (h.drain >= 0 && h.drain < 0.14) {
						c.fill(top - 2, top, plate);
					} else if (h.drain >= 0 && Math.floorMod((int) (h.drain * 22), 5) == 0) {
						c.set(top, scale);
					}
				}
			}
		}

		/** The ribs of a sunk machine: a spindle lying at a pitch and bent along its length, every seventh block a rib and some bays sealed. */
		private void hull(Column c, Here h, int top) {
			Noise.Cell cell = h.cell;
			double a = cell.roll(3) * Math.PI, ax = Math.cos(a), az = Math.sin(a);
			double dx = c.x - cell.x(), dz = c.z - cell.z();
			double u = dx * ax + dz * az, v = -dx * az + dz * ax;
			double half = (56 + cell.roll(4) * 40) / 2;
			if (Math.abs(u) > half) {
				return;
			}
			double r0 = 11 + cell.roll(5) * 7, t = u / half, rt = r0 * (1 - 0.55 * t * t);
			double vv = v - (cell.roll(7) - 0.5) * 0.8 * u;
			if (Math.abs(vv) >= rt) {
				return;
			}
			double cy = BASE - 4 + r0 * 0.3 + (cell.roll(6) - 0.5) * 0.5 * u;
			double pos = u + half, f = pos - 7 * Math.floor(pos / 7);
			int k = (int) Math.floor(pos / 7);
			boolean rib = f < 1.7;
			long bay = Noise.hash(seed ^ cell.id(), k, 5);
			boolean closed = Math.floorMod(bay, 3) == 0;
			if (!rib && !closed) {
				return;
			}
			double wall = rib ? 1.9 : 1.2;
			double outer = Math.sqrt(rt * rt - vv * vv);
			double inner = rt - wall > Math.abs(vv) ? Math.sqrt((rt - wall) * (rt - wall) - vv * vv) : 0;
			BlockState skin = rib || Math.floorMod(bay >> 8, 2) == 0 ? plate : scale;
			boolean window = !rib && Math.abs(vv) > rt * 0.5 && Math.abs(vv) < rt * 0.82 && f > 2.4 && f < 5.2 && Math.floorMod(bay >> 16, 3) != 0;
			if (!window) {
				c.fill((int) Math.ceil(cy + inner), (int) Math.floor(cy + outer), skin);
				c.fill((int) Math.ceil(cy - outer), (int) Math.floor(cy - inner), skin);
			}
			if (!rib && Math.abs(vv) < 0.7 && f > 3 && f < 4 && Math.floorMod(bay >> 4, 2) == 0) {
				int y = (int) Math.floor(cy + inner) - 1;
				if (y > top) {
					c.set(y, lamp);
				}
			}
		}

		/** A gear stood on its edge and half buried, with teeth. */
		private void gear(Dresser d, int x, int y, int z, int r, boolean alongX, BlockState state) {
			for (int a = 0; a < 360; a += 5) {
				double rad = Math.toRadians(a);
				int reach = (a / 15) % 2 == 0 ? r + 1 : r;
				int px = (int) Math.round(Math.cos(rad) * reach), py = (int) Math.round(Math.sin(rad) * reach);
				d.set(alongX ? x + px : x, y + py, alongX ? z : z + px, state);
			}
			for (int s = 0; s < 6; s++) {
				double rad = Math.toRadians(s * 60 + 20);
				for (int i = 1; i < r; i++) {
					int px = (int) Math.round(Math.cos(rad) * i), py = (int) Math.round(Math.sin(rad) * i);
					d.set(alongX ? x + px : x, y + py, alongX ? z : z + px, state);
				}
			}
			d.set(x, y, z, iron);
		}

		@Override
		public void dress(Dresser d) {
			// Dunes: half buried gear wheels, a girder or two, and now and then a pole with a red lamp on it that nobody turned off.
			d.scatter(0.3, 0, (x, y, z) -> gear(d, x, y + d.range(0, 2), z, d.range(4, 7), d.random.nextBoolean(), d.random.nextInt(3) == 0 ? rawIron : plate));
			d.scatter(0.5, 0, (x, y, z) -> d.spike(x, y - 1, z, 0.9, d.range(4, 9), d.range(-3.0, 3.0), d.range(-3.0, 3.0), plate));
			d.scatter(0.1, 0, (x, y, z) -> {
				int h = d.range(9, 15);
				d.post(x, y - 1, z, h, bars);
				d.set(x, y + h - 1, z, iron);
				d.set(x, y + h, z, lamp);
				d.set(x + 1, y + h - 1, z, bars);
			});
			// Hull fields: legs that stood and then did not, bent at the knee, a foot plate on the ground, and girders.
			d.scatter(0.28, 1, (x, y, z) -> {
				double a = d.range(0.0, Math.PI * 2), out = d.range(4.0, 8.0);
				double kx = x + Math.cos(a) * out, kz = z + Math.sin(a) * out, ky = y + d.range(8, 13);
				double fx = kx + Math.cos(a + d.range(-1.0, 1.0)) * d.range(3.0, 6.0), fz = kz + Math.sin(a + d.range(-1.0, 1.0)) * d.range(3.0, 6.0);
				d.beam(x, y - 3, z, kx, ky, kz, 2.0, 1.5, plate);
				d.blob(kx, ky, kz, 2.4, 2.4, 2.4, 0.3, false, rawIron);
				d.beam(kx, ky, kz, fx, y + d.range(0, 3), fz, 1.5, 2.2, scale);
				d.disc((int) Math.round(fx), y, (int) Math.round(fz), 3.2, false, plate);
			});
			d.scatter(0.9, 1, (x, y, z) -> d.spike(x, y - 1, z, 0.8, d.range(5, 11), d.range(-4.0, 4.0), d.range(-4.0, 4.0), scale));
			d.scatter(0.12, 1, (x, y, z) -> {
				int h = d.range(6, 10);
				d.post(x, y - 1, z, h, bars);
				d.set(x, y + h, z, lamp);
			});
			// Mesas: curled sheets and arches of plate.
			d.scatter(0.2, 2, (x, y, z) -> d.arch(x, y, z, d.range(0.0, Math.PI), d.range(10.0, 17.0), d.range(6.0, 11.0), 1.5, scale));
			d.scatter(0.7, 2, (x, y, z) -> {
				double a = d.range(0.0, Math.PI * 2);
				d.beam(x, y - 1, z, x + Math.cos(a) * 5, y + d.range(3, 7), z + Math.sin(a) * 5, 2.2, 0.6, plate);
			});
			// Drains: what the flakes pour round. A plug of hull at the middle of every funnel with a wheel on top of it.
			Noise.Cell cell = Noise.cell(seed ^ 31, d.x0 + 8, d.z0 + 8, 200);
			int mx = (int) Math.round(cell.x()), mz = (int) Math.round(cell.z());
			if (mx >= d.x0 && mx < d.x0 + 16 && mz >= d.z0 && mz < d.z0 + 16 && biome(mx, mz) == 3) {
				int floor = surface(mx, mz) + 1;
				d.post(mx, floor - 2, mz, 26, plate);
				d.post(mx + 1, floor - 2, mz, 20, scale);
				d.post(mx - 1, floor - 2, mz, 17, rawIron);
				gear(d, mx, floor + 20, mz, 6, true, rawIron);
				d.set(mx, floor + 27, mz, lamp);
				for (int i = 0; i < 4; i++) {
					double a = Math.PI / 2 * i + 0.5;
					d.beam(mx, floor + 10, mz, mx + Math.cos(a) * 11, floor + 2, mz + Math.sin(a) * 11, 0.8, 0.8, bars);
				}
			}
		}
	}

	@Override
	protected void content(Kit kit) {
		Acts act = kit.acts();
		kit.block("flake_sand", "Flake Sand", 0.6, 0, "Iron ground as fine as sand. Every grain is a little of something that used to walk.");
		kit.block("rust_scale", "Rust Scale", 1.5, 0, "Rust that lifted off in a sheet and was pressed back down by the next one. It comes away in layers.");
		kit.block("hull_plate", "Hull Plate", 2.2, 0, "Armour plate with the paint gone. It was a hull before it was a floor and it is still deciding.");
		kit.block("thin_plate", "Thin Plate", 0.4, 0, "A plate rusted down to the thickness of a bad idea. Do not stand on it. Everybody stands on it.");
		kit.ore("walkersteel", "Walkersteel", 0, -20, 140, 0, Items.IRON_NUGGET, "Steel that was bent into a leg and stayed bent. It remembers the step and wants to take it again.");
		kit.ore("oxblood", "Oxblood", 1, -40, 120, 0, Items.REDSTONE, "The red under the red. It seeps out of hull plate in the dark and sets like glue.");
		kit.ore("boltcore", "Boltcore", 2, -64, 40, 2, Items.COPPER_INGOT, "The middle of a bolt that nobody ever undid. It is still tight and still warm.");
		kit.ore("flake", "Flake", 3, -64, 0, 1, Items.FLINT, "One flake that does not turn to dust. Hold it up and you can see the lamp through it.");
		kit.part("walker_lamp", "Lamp of the Thirteenth", Items.REDSTONE_LAMP, "The one red lamp from a walker that was never switched off. It is warm and it keeps looking at you.");

		kit.armour("walker_frame", "Walker Frame", new String[] {"Cockpit Hood", "Gantry Cage", "Knee Struts", "Stomp Plates"}, 0x8A3A22, 1.25,
				"A frame built to carry the one inside. It has one lamp and you could call that a face.", STRENGTH, 40, CRIT_DAMAGE, 10)
			.two("Frame Up. +30 Defense and +40 Health.", DEFENSE, 30, HEALTH, 40)
			.four("Gait: every second you keep moving builds a stack, up to five. Each stack gives 10 Strength and 14 Defense. At five the lamp is lit and every third second your step thumps and cuts everything within five blocks for 260. Stand still for two seconds and the stacks go.", STRENGTH, 30)
			.always(player -> {
				double[] g = GAIT.computeIfAbsent(player.getUUID(), key -> new double[] {player.getX(), player.getZ(), 0, 0, 0});
				double moved = Math.hypot(player.getX() - g[0], player.getZ() - g[1]);
				g[0] = player.getX();
				g[1] = player.getZ();
				if (moved > 1.5) {
					g[2] = Math.min(5, g[2] + 1);
					g[3] = 0;
				} else if (++g[3] >= 2) {
					g[2] = 0;
					g[4] = 0;
				}
				int stacks = (int) g[2];
				if (stacks > 0) {
					act.buff(player, "walker_gait", 2, STRENGTH, 10 * stacks, DEFENSE, 14 * stacks);
				}
				if (stacks == 5 && ++g[4] >= 3) {
					g[4] = 0;
					ServerLevel level = player.level();
					Gear.nearby(level, player.position(), 5, Gear.enemies(player)).forEach(each -> act.strike(player, each, 260));
					Sfx.circle(level, player.position().add(0, 0.2, 0), 5, ParticleTypes.ASH, 40);
					Acts.sound(player, "entity.iron_golem.step", 1.3, 0.5);
				}
			})
			.on(0, Kit.sneak("Lamp Lit", 40, 25, "The lamp comes on for eight seconds. Everything hunting you within sixteen blocks stops to look at it and is slowed hard for three, and you have 120 more Defense.", player -> {
				ServerLevel level = player.level();
				act.buff(player, "walker_lamp", 8, DEFENSE, 120);
				Gear.nearby(level, player.position(), 16, Gear.enemies(player)).forEach(each -> {
					if (!Gear.resistsControl(each)) {
						Acts.effect(each, MobEffects.SLOWNESS, 3, 4);
					}
				});
				Sfx.circle(level, player.position().add(0, 1, 0), 16, ParticleTypes.FLAME, 60);
				Acts.sound(player, "block.beacon.activate", 1, 0.5);
			}))
			.on(1, Kit.onHurt("Shrug", 10, "When something hits you the frame throws it off. It is shoved back four blocks and cut for 220.", (player, attacker) -> {
				if (!Gear.enemies(player).test(attacker)) {
					return;
				}
				act.strike(player, attacker, 220);
				if (!Gear.resistsControl(attacker)) {
					Vec3 away = attacker.position().subtract(player.position()).multiply(1, 0, 1).normalize();
					attacker.setDeltaMovement(away.x * 1.4, 0.4, away.z * 1.4);
					attacker.needsSync = true;
				}
				Acts.sound(player, "block.anvil.land", 0.9, 0.6);
			})).make();

		kit.gear("walker_cleaver", "Walker Cleaver", ItemKind.SWORD, true, "Cut from the thigh plate of something that stood twelve feet. It came with a lot of its weight.",
			List.of(Kit.click("Shear Plate", 60, 8, "A wide cut six blocks out for 210. What it cuts starts to flake and three seconds later is cut again for 150 wherever it has got to.", player -> {
				ServerLevel level = player.level();
				Vec3 at = player.position(), way = new Vec3(player.getLookAngle().x, 0, player.getLookAngle().z).normalize();
				Telegraph.cone(level, at, way, 110, 6.5, 6, RED).onFire(() -> {
					List<LivingEntity> hit = Gear.nearby(level, at, 6.5, Gear.enemies(player)).stream().filter(each -> {
						Vec3 off = each.position().subtract(at).multiply(1, 0, 1);
						return off.length() < 1 || off.normalize().dot(way) > 0.3;
					}).toList();
					hit.forEach(each -> act.strike(player, each, 210));
					Sfx.burst(level, at.add(way.scale(3)).add(0, 1, 0), ParticleTypes.ASH, 30, 0.4);
					Acts.sound(level, at, "item.axe.scrape", 1.3, 0.6);
					Tasks.later(60, () -> hit.forEach(each -> {
						if (each.isAlive()) {
							act.strike(player, each, 150);
							Sfx.burst(level, each.getBoundingBox().getCenter(), ParticleTypes.ASH, 12, 0.2);
						}
					}));
				});
			})), DAMAGE, 208, STRENGTH, 90, CRIT_DAMAGE, 40, DEFENSE, 20);
		kit.gear("spotting_lance", "Spotting Lance", ItemKind.SPEAR, false, "A rod with a lamp at the end for telling the big guns where to look. They were told.",
			List.of(Kit.click("Paint the Target", 50, 9, "A red lane 24 blocks long cuts everything in it for 240. The furthest one is lit, and two seconds later a shell lands on it, five blocks wide, for 400.", player -> {
				ServerLevel level = player.level();
				Vec3 eye = player.getEyePosition().add(0, -0.4, 0), look = player.getLookAngle(), end = eye.add(look.scale(24));
				List<LivingEntity> hit = Gear.along(player, eye, end, 1.1);
				Beam.fire(level, eye, end, new Beam.Options(LAMP, 0.18f, 8, true));
				Acts.sound(player, "block.beacon.power_select", 1, 1.4);
				hit.forEach(each -> act.strike(player, each, 240));
				hit.stream().max((a, b) -> Double.compare(a.distanceToSqr(player), b.distanceToSqr(player))).ifPresent(far -> {
					Vec3 mark = far.position();
					Acts.effect(far, MobEffects.GLOWING, 3, 1);
					Telegraph.circle(level, mark, 5, 40, LAMP).onFire(() -> {
						Gear.nearby(level, mark, 5, Gear.enemies(player)).forEach(each -> act.strike(player, each, 400));
						Sfx.burst(level, mark.add(0, 0.5, 0), ParticleTypes.EXPLOSION, 3, 0.4);
						Acts.sound(level, mark, "entity.generic.explode", 1.2, 0.8);
					});
				});
			})), DAMAGE, 182, STRENGTH, 85, CRIT_CHANCE, 10);
		kit.gear("rivet_bow", "Rivet Bow", ItemKind.BOW, false, "It shoots rivets. They hold two things together and the second thing is whatever you are aiming at.",
			List.of(Kit.onHit("Rivet", 0, "Every arrow that lands leaves a rivet. The third within six seconds pins the target where it stands for three seconds and cuts it for 380.", (player, target) -> {
				long now = Tasks.tick();
				RIVETS.values().removeIf(each -> each[1] < now);
				long[] rivet = RIVETS.computeIfAbsent(target, key -> new long[] {0, 0});
				rivet[0]++;
				rivet[1] = now + 120;
				Acts.sound(player, "block.anvil.place", 0.6, 1.8);
				if (rivet[0] >= 3) {
					RIVETS.remove(target);
					act.strike(player, target, 380);
					if (!Gear.resistsControl(target)) {
						Acts.effect(target, MobEffects.SLOWNESS, 3, 7);
					}
					Sfx.burst(player.level(), target.getBoundingBox().getCenter(), ParticleTypes.CRIT, 20, 0.4);
					Acts.sound(player, "block.chain.break", 1.2, 0.7);
				}
			})), DAMAGE, 168, STRENGTH, 75, CRIT_CHANCE, 14);
		kit.gear("piston_maul", "Piston Maul", ItemKind.MACE, false, "The piston off something that walked. It strokes once for every step it remembers.",
			List.of(Kit.click("Three Strokes", 55, 8, "Three presses walk away from you, four blocks apart and three blocks wide, for 140 then 200 then 300. The last one leaves the flakes loose and slow.", player -> {
				ServerLevel level = player.level();
				Vec3 way = new Vec3(player.getLookAngle().x, 0, player.getLookAngle().z).normalize(), from = player.position();
				int[] hurt = {140, 200, 300};
				for (int i = 0; i < 3; i++) {
					int n = i;
					Vec3 at = from.add(way.scale(3.5 + n * 4.5));
					Tasks.later(n * 8, () -> act.blast(player, at, RED, 3, 8, hurt[n], hit -> {
						Sfx.burst(level, at, ParticleTypes.ASH, 24, 0.3);
						Acts.sound(level, at, "block.piston.extend", 1.2, 0.5 + n * 0.1);
						if (n == 2) {
							Acts.patch(player, at, OX, 3.5, 80, each -> Acts.effect(each, MobEffects.SLOWNESS, 1.2, 2));
						}
					}));
				}
			})), DAMAGE, 238, STRENGTH, 100, DEFENSE, 30);
		kit.gear("oxidiser", "Oxidiser", ItemKind.STAFF, false, "It does not hurt anything. It only makes it a little older, very fast.",
			List.of(Kit.click("Rust Bloom", 70, 12, "A patch six blocks wide goes red where you aim, up to 20 blocks off. For six seconds whatever stands in it is cut for 70 twice a second and slowed.", player -> {
				ServerLevel level = player.level();
				Vec3 at = Acts.aim(player, 20);
				Acts.patch(player, at, OX, 6, 120, each -> {
					act.strike(player, each, 70);
					if (!Gear.resistsControl(each)) {
						Acts.effect(each, MobEffects.SLOWNESS, 1, 1);
					}
				});
				Tasks.Handle haze = Tasks.every(10, () -> Sfx.burst(level, at.add(0, 0.3, 0), ParticleTypes.ASH, 10, 0.4));
				Tasks.later(120, haze::cancel);
				Acts.sound(player, "block.copper.break", 1.2, 0.4);
			})), DAMAGE, 84, INTELLIGENCE, 224);

		kit.tool(ItemKind.PICKAXE, "prybar_pick", "Prybar Pick", "A prybar with one end sharpened by somebody who was in a hurry.",
			Kit.click("Pry", 30, 20, "Leans on the ground and feels for the six nearest ores of this world within fourteen blocks. A red line runs to each.", player -> {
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
				Vec3 from = player.getEyePosition().add(0, -0.5, 0);
				for (int i = 0; i < Math.min(6, found.size()); i++) {
					Vec3 to = Vec3.atCenterOf(found.get(i));
					Tasks.later(i * 4, () -> {
						Beam.fire(level, from, to, new Beam.Options(LAMP, 0.05f, 16, false));
						Acts.sound(level, to, "block.chain.place", 0.8, 0.8);
					});
				}
			}));
		kit.tool(ItemKind.TOOL_AXE, "torch_axe", "Torch Axe", "The head is always a little too hot to look at.", null, STRENGTH, 12);
		kit.tool(ItemKind.SHOVEL, "flake_scoop", "Flake Scoop", "It does not so much dig as bail.", null, DEFENSE, 14);
		kit.tool(ItemKind.HOE, "sift_rake", "Sift Rake", "Rakes the flakes into rows and the magnets in the tines keep what is worth keeping.", null, HEALTH, 22);
		kit.tool(ItemKind.FISHING_ROD, "cable_rod", "Cable Rod", "The line is a length of cable. Things come up on it that were still plugged in.", null, INTELLIGENCE, 20);

		kit.charm("cockpit_tag", "Cockpit Tag", Items.NAME_TAG, "Hung on the seat. The name was rubbed off by somebody leaning on it for years.",
			"While you stand still you have 60 more Defense.", player -> {
				if (stood(player, "tag")) {
					act.buff(player, "cockpit_tag", 1.5, DEFENSE, 60);
				}
			}, HEALTH, 30, DEFENSE, 10);
		kit.charm("spare_lamp", "Spare Lamp", Items.REDSTONE_TORCH, "Every frame carried one. None of them were ever needed, until the one time.",
			"Below a third of your health the lamp lights and slows everything within six blocks for four seconds. Once every 40 seconds.", player -> {
				long now = Tasks.tick();
				if (Vitals.hp(player) < Vitals.maxHp(player) / 3 && LAMP_READY.getOrDefault(player.getUUID(), 0L) <= now) {
					LAMP_READY.put(player.getUUID(), now + 800);
					Gear.nearby(player.level(), player.position(), 6, Gear.enemies(player)).forEach(each -> {
						if (!Gear.resistsControl(each)) {
							Acts.effect(each, MobEffects.SLOWNESS, 4, 3);
						}
					});
					Sfx.circle(player.level(), player.position().add(0, 1, 0), 6, ParticleTypes.FLAME, 30);
					Acts.sound(player, "block.beacon.activate", 1, 0.8);
				}
			}, HEALTH, 40, STRENGTH, 15);
		kit.food("tinned_ration", "Tinned Ration", Items.COOKED_BEEF, "Date stamped. The date is a year that has not happened and that does not seem to worry it.", "Eat",
			"Heals 35% of your health and gives 40 more Strength for 20 seconds.", 25, player -> {
				Acts.heal(player, 0.35);
				act.buff(player, "tinned_ration", 20, STRENGTH, 40);
			}, "minecraft:iron_nugget", 2, "minecraft:dried_kelp", 2);
		kit.food("boiler_tea", "Boiler Tea", Items.HONEY_BOTTLE, "Brewed off the engine. It is hot, it is brown and the cup it comes in is also hot.", "Drink",
			"Gives 30 more Speed and 40 more Defense for 30 seconds and puts you out if you are on fire.", 40, player -> {
				act.buff(player, "boiler_tea", 30, SPEED, 30, DEFENSE, 40);
				player.clearFire();
			}, "minecraft:glass_bottle", 1, "minecraft:charcoal", 1);
		kit.odd("stuck_valve", "Stuck Valve", Items.LEVER, "It was stuck for years. Now it is not, and it has views.",
			Kit.click("Vent", 0, 25, "Opens the valve and throws you ten blocks the way you face. Everything in your path is cut for 260.", player -> {
				ServerLevel level = player.level();
				Vec3 eye = player.getEyePosition(), look = player.getLookAngle();
				Gear.along(player, eye, eye.add(look.scale(10)), 1.4).forEach(each -> act.strike(player, each, 260));
				Acts.leap(player, 1.9, 0.35);
				Sfx.burst(level, player.position().add(0, 0.5, 0), ParticleTypes.CLOUD, 30, 0.3);
				Acts.sound(player, "block.piston.extend", 1.2, 1.4);
			}));

		creatures(kit);
		site("rustsea_cockpit", "The Cockpit", 4, "rustsea_pilot", "rustsea_pilot", "rustsea_spotter");
		site("rustsea_engine_room", "The Engine Room", 3, "rustsea_spotter", "rustsea_pilot", "rustsea_pilot");
		site("rustsea_leg_gantry", "The Leg Gantry", 3, "rustsea_pilot", "rustsea_spotter", "rustsea_spotter");
		kit.loot("rustsea_cockpit", Loot.drop("minecraft:redstone", 3, 9, 0.7), Loot.drop("tinned_ration", 1, 3, 0.6), Loot.rare("cockpit_tag", 0.02));
		kit.loot("rustsea_engine_room", Loot.drop("minecraft:iron_ingot", 3, 9, 0.7), Loot.drop("division_scrap", 1, 3, 0.4), Loot.drop("boiler_tea", 1, 2, 0.5), Loot.rare("stuck_valve", 0.01));
		kit.loot("rustsea_leg_gantry", Loot.drop("minecraft:copper_ingot", 3, 9, 0.6), Loot.drop("minecraft:iron_nugget", 4, 12, 0.7), Loot.rare("spare_lamp", 0.02));
		kit.loot("rustsea_thirteenth_hull", Loot.drop("minecraft:gold_ingot", 4, 12, 0.6), Loot.drop("tinned_ration", 2, 4, 0.8));
	}

	private void creatures(Kit kit) {
		pilot = kit.creature(MobType.define("rustsea_pilot", EntityTypes.ZOMBIE).name("Pilot").hp(34).speed(0.9).every(10, mob -> {
			// It sits where it sat, as still as the wreck, until somebody is close enough to be the reason.
			ServerLevel level = (ServerLevel) mob.level();
			mob.setNoAi(level.players().stream().noneMatch(player -> !player.isSpectator() && player.distanceToSqr(mob) < 144));
		}), Look.suit("rustsea_pilot").withHead());
		spotter = kit.creature(MobType.define("rustsea_spotter", EntityTypes.SKELETON).name("Spotter").hp(24).equip(EquipmentSlot.MAINHAND, "minecraft:bow").every(60, mob -> {
			// It puts a red circle where you are standing. Where you were standing is where the shell comes down.
			if (mob.getTarget() instanceof ServerPlayer player && player.distanceToSqr(mob) < 784) {
				Vec3 at = player.position();
				Telegraph.circle((ServerLevel) mob.level(), at, 3, 26, LAMP).onFire(() -> {
					if (player.isAlive() && player.position().distanceTo(at) <= 3.3) {
						Damage.deal(player, mob, Hit.mob(Vitals.maxHp(player) * 0.12).knockback(0));
					}
				});
				Acts.sound(mob, "block.beacon.power_select", 1.2, 1.5);
			}
		}), Look.suit("rustsea_spotter").withHead());
		MobType strider = kit.creature(MobType.define("rustsea_strider", EntityTypes.VINDICATOR).name("Strider").hp(48).speed(0.95).scale(1.3)
			.equip(EquipmentSlot.MAINHAND, "minecraft:iron_axe").every(50, mob -> {
				// A man welded into a leg frame that only knows one step. It takes it whenever you are near.
				if (mob.getTarget() instanceof ServerPlayer player && player.distanceToSqr(mob) < 144) {
					Vec3 at = mob.position();
					Telegraph.circle((ServerLevel) mob.level(), at, 4.5, 24, RED).onFire(() -> {
						if (player.isAlive() && player.position().distanceTo(at) <= 4.8) {
							Damage.deal(player, mob, Hit.mob(Vitals.maxHp(player) * 0.15).knockback(0.8));
						}
					});
					Acts.sound(mob, "entity.iron_golem.step", 1.4, 0.5);
				}
			}), Look.suit("rustsea_strider").withHead());
		local(pilot, 6);
		local(spotter, 4);
		hunter(strider);
		body = kit.creature(CopyBoss.body("rustsea_thirteenth", "The Thirteenth Walker", EntityTypes.ZOMBIE, 2.6), null);
	}

	@Override
	public CopyBoss boss(ServerLevel level, Vec3 centre, int participants) {
		return new Thirteenth(this, level, centre, participants);
	}

	/**
	 * The Thirteenth Walker: the frame that was walked down by whoever was nearest and would not come off him. It still carries him. It
	 * strides after people with a foot that lands where they were, swings its lamp across the floor like the hand of a clock, drops
	 * flakes from above, whips cable along the ground, and once it is hurt enough it reels one person in to the cockpit.
	 */
	private static final class Thirteenth extends CopyBoss {
		Thirteenth(Copy copy, ServerLevel level, Vec3 centre, int participants) {
			super(copy, body, level, centre, participants, rare("spare_lamp", 0.08), rare("stuck_valve", 0.04));
			basicAttack(pct(11), 1.7);
			move(footfalls(), 1.2, 12);
			move(lampSweep(), 1.5, 14);
			move(circles("Flake Fall", OX, 3.2, 17, Blk.of("cc:rust_scale"), target -> {
				List<Vec3> spots = new ArrayList<>(round(boss().position(), 5, 11, boss().getRandom().nextDouble() * 6));
				spots.addAll(everyone());
				return spots;
			}), 1.5, 9);
			move(lanes("Cable Whip", LAMP, 2.0, 18, target -> {
				List<Vec3> ends = new ArrayList<>();
				for (Vec3 each : everyone()) {
					Vec3 way = com.civilcraft.slayer.Kit.flat(each.subtract(boss().position()));
					ends.add(boss().position());
					ends.add(boss().position().add(way.scale(30)));
				}
				return ends;
			}), 1.4, 8);
			move(seize().fromPhase(2), 2.0, 20);
			phase(0.6, () -> {
				say("&7A hatch comes open on the back. Somebody is still sitting in it.");
				call(pilot, 2, 9);
			});
			phase(0.3, () -> {
				say("&cThe lamp goes red and it stays red.");
				call(spotter, 2, 9);
			});
		}

		/** A foot comes down where somebody is, and again where they have got to, five times. Standing still is the mistake. */
		private Move footfalls() {
			return Move.of("Footfalls", (fight, target, windup) -> {
				for (int i = 0; i < 5; i++) {
					fight.after(i * 10, () -> {
						Vec3 at = target.position();
						Telegraph mark = Telegraph.circle(level(), at, 3.2, 26, RED);
						fight.mark(mark, () -> {
							fight.hit(mark, pct(14), 0.6, at);
							Acts.sound(boss(), "entity.iron_golem.step", 2, 0.5);
						});
					});
				}
			});
		}

		/** The lamp swings round like the hand of a clock, a long lane every 11 degrees for a third of the way round. Running with it is safe. */
		private Move lampSweep() {
			return Move.of("Lamp Sweep", (fight, target, windup) -> {
				Vec3 from = boss().position();
				double start = Math.atan2(target.getZ() - from.z, target.getX() - from.x) - 0.9;
				boolean clockwise = boss().getRandom().nextBoolean();
				for (int i = 0; i < 12; i++) {
					double a = start + (clockwise ? 1 : -1) * i * 0.16;
					Vec3 to = from.add(Math.cos(a) * 30, 0, Math.sin(a) * 30);
					Telegraph mark = Telegraph.line(level(), from, to, 2.4, windup + i * 6, LAMP);
					fight.mark(mark, () -> fight.hit(mark, pct(15), 0.6, from));
				}
				Acts.sound(boss(), "block.beacon.activate", 2, 0.5);
			});
		}

		/** One person is reeled in to the cockpit across the floor and crushed against it. */
		private Move seize() {
			return Move.of("Seize", (fight, target, windup) -> {
				Vec3 at = boss().position();
				for (int t = 0; t < windup; t += 4) {
					fight.after(t, () -> {
						if (target instanceof ServerPlayer player && player.isAlive()) {
							Vec3 way = at.subtract(player.position()).multiply(1, 0, 1);
							double d = way.length();
							if (d > 3) {
								player.setDeltaMovement(player.getDeltaMovement().add(way.normalize().scale(Math.min(0.6, 0.2 + d * 0.02))));
								player.connection.send(new ClientboundSetEntityMotionPacket(player));
								Beam.fire(level(), at.add(0, 3, 0), player.position().add(0, 1, 0), new Beam.Options(LAMP, 0.06f, 4, false));
							}
						}
					});
				}
				Telegraph mark = Telegraph.circle(level(), at, 5.5, windup + 4, RED);
				fight.mark(mark, () -> {
					fight.hit(mark, pct(34), 1.0, at);
					Acts.sound(boss(), "block.anvil.land", 2, 0.5);
				});
			});
		}

		@Override
		protected void dress() {
			hideBody(boss());
			BlockState plate = Blk.of("cc:hull_plate"), scale = Blk.of("cc:rust_scale"), raw = Blk.of("raw_copper_block"), dark = Blk.of("black_concrete"), iron = Blk.of("iron_block"),
				glass = Blk.of("red_stained_glass"), lamp = Blk.of("redstone_block"), seat = Blk.of("brown_terracotta"), bars = Blk.of("iron_bars");
			Body walker = Body.on(boss())
				.block(plate, 0, 6.0, 0, 5.8f, 3.4f, 6.4f).block(scale, 0, 7.9, -0.4, 4.8f, 0.5f, 5.4f).block(dark, 0, 5.0, 0, 5.2f, 0.7f, 5.8f)
				.block(glass, 0, 8.6, 1.5, 3.6f, 2.2f, 3.0f).block(seat, 0, 8.3, 1.5, 0.9f, 1.5f, 0.9f).block(lamp, 0, 8.7, 3.1, 1.0f, 1.0f, 0.5f)
				.block(raw, 0, 6.8, -3.9, 4.2f, 3.2f, 2.4f).block(iron, -1.3, 9.4, -4.0, 0.8f, 2.8f, 0.8f).block(iron, 1.3, 9.2, -4.0, 0.8f, 2.4f, 0.8f)
				.block(dark, -1.3, 10.9, -4.0, 1.1f, 0.4f, 1.1f).block(dark, 1.3, 10.5, -4.0, 1.1f, 0.4f, 1.1f);
			for (int sign = -1; sign <= 1; sign += 2) {
				walker.block(plate, sign * 3.9, 7.0, 0.6, 2.0f, 2.8f, 3.2f).block(bars, sign * 4.5, 6.2, 2.6, 0.9f, 0.9f, 4.2f).block(iron, sign * 4.5, 6.2, 4.8, 1.5f, 1.5f, 0.8f)
					.block(plate, sign * 2.4, 3.9, -0.4, 1.7f, 3.2f, 1.9f).block(raw, sign * 2.4, 2.2, 0.5, 1.4f, 2.4f, 1.6f).block(scale, sign * 2.4, 0.3, 1.4, 2.8f, 0.6f, 3.8f)
					.block(iron, sign * 2.4, 2.9, 0.1, 1.9f, 1.9f, 1.9f, 25f);
			}
			walker.start();
			onCleanup(walker::stop);
		}
	}
}
