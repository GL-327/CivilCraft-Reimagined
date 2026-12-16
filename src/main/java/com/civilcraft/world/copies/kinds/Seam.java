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
import java.util.WeakHashMap;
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
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/**
 * Copy 104, The Seam. Two countries pressed together. The lower one is warm and right way up. Over it hangs a cold one with its
 * mountains pointing down, a slab of rock under a bedrock roof that covers about half the ground and leaves the rest open sky.
 * Where a mountain of the one meets a mountain of the other they weld into a pillar with a band of squeezed jade across the join.
 * Some pillars are hollow: a ladder up to the seam and then an updraft to a terrace cut round the hanging mountain.
 */
public final class Seam extends Copy {
	private static final String[] PARTS = {"pressed_plain", "grind_ridge", "pillar_wood", "fault_basin"};
	private static final int WARM = 0xE8A050;
	private static final int COLD = 0x9CC8E8;
	private static final int JADE = 0x58D8A0;
	private static final Map<Long, Press> LANDS = new ConcurrentHashMap<>();
	private static final Map<LivingEntity, Integer> GRAIN = new WeakHashMap<>();
	private static final Map<LivingEntity, Long> PINNED = new HashMap<>();
	private static final Set<Block> ORES = new HashSet<>();
	private static MobType squeezed;
	private static MobType underhang;
	private static MobType body;

	public Seam() {
		super("104", "The Seam", -91, 0xA8B4C0);
	}

	@Override
	public String arrival() {
		return "Reading: two floors. The second one is overhead and is the right way up for somebody.";
	}

	@Override
	public List<String> biomes() {
		return List.of(PARTS);
	}

	@Override
	public List<String> rock() {
		return List.of("stone", "deepslate", "cc:seam_gneiss", "cc:pressed_shale", "cc:upper_rime", "tuff");
	}

	@Override
	public String bossPlace() {
		return "seamline_both_of_it";
	}

	/** The middle of the plain that lies under open sky, so the way in is bright and the other floor is seen from a distance. */
	@Override
	public @Nullable BlockPos arrivalHint() {
		return new BlockPos(0, 0, 0);
	}

	@Override
	public int siteSpacing() {
		return 260;
	}

	@Override
	public Land land(long seed, Ground original) {
		return new Press(seed);
	}

	/**
	 * Once a second. Pillars groan and now and then settle on whoever stands at the join. In a hollow pillar the ladder gives out at the
	 * seam and what is above it is an updraft that lets go at the terrace, so the climb ends in a slow fall and not a bump. Snow falls
	 * in the cold country and ash in the warm one.
	 */
	@Override
	public void breathe(ServerPlayer player, ServerLevel level) {
		Press land = LANDS.computeIfAbsent(level.getSeed(), Press::new);
		Vec3 p = player.position();
		var random = level.getRandom();
		boolean cold = p.y > 205;
		for (int i = 0; i < 4; i++) {
			level.sendParticles(cold ? ParticleTypes.SNOWFLAKE : ParticleTypes.WHITE_ASH, p.x + random.nextGaussian() * 9, p.y + 2 + random.nextDouble() * 8, p.z + random.nextGaussian() * 9, 0, 0, -0.1, 0, 0.3);
		}
		Pillar pillar = land.pillarAt(p.x, p.z);
		if (pillar == null || pillar.w() < 0.99) {
			return;
		}
		double across = Math.hypot(p.x - pillar.cx(), p.z - pillar.cz());
		if (pillar.shaft() && across <= 2.7) {
			// A hollow pillar. Anybody in it who falls is let down gently. Above the seam they are lifted, and at the terrace they are let go.
			Acts.effect(player, MobEffects.SLOW_FALLING, 3, 1);
			if (p.y >= Press.MEET - 3 && p.y < Press.DECK - 1 && !player.isShiftKeyDown()) {
				Acts.effect(player, MobEffects.LEVITATION, 1.3, 4);
				Sfx.burst(level, p.add(0, -1, 0), ParticleTypes.CLOUD, 5, 0.05);
			} else if (p.y >= Press.DECK - 1) {
				Acts.effect(player, MobEffects.SLOW_FALLING, 12, 1);
			}
		}
		boolean joinHeight = Math.abs(p.y - Press.MEET) < 18;
		if (across < pillar.rin() + 16 && joinHeight && Acts.every(player, "seam_groan", 5)) {
			Acts.sound(level, p, "block.deepslate.break", 1.6, 0.4);
			Sfx.burst(level, p.add(0, 1.5, 0), ParticleTypes.ASH, 20, 0.2);
		}
		if (across < pillar.rin() + 10 && joinHeight && Acts.every(player, "seam_settle", 24)) {
			Vec3 at = p;
			Telegraph.circle(level, at, 2.2, 40, JADE);
			Acts.sound(level, at, "block.stone.step", 1.4, 0.3);
			Tasks.later(40, () -> {
				if (player.isAlive() && player.level() == level && player.position().distanceTo(at) < 2.4) {
					Damage.deal(player, null, Hit.mob(Vitals.maxHp(player) * 0.05).knockback(0));
					Acts.effect(player, MobEffects.SLOWNESS, 3, 3);
					Sfx.burst(level, at.add(0, 0.4, 0), ParticleTypes.POOF, 16, 0.2);
					Acts.sound(level, at, "block.stone.break", 1.6, 0.5);
				}
			});
		}
	}

	private record Pillar(int cx, int cz, double rin, double ox, double oz, boolean shaft, double w) {
	}

	private static void shove(LivingEntity who, Vec3 way, double strength, double lift) {
		if (way.lengthSqr() < 0.0004) {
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
	 * The ground and the roof. Open sky lies over about half the land and is where the arrival, the plains and the boss are. The rest is
	 * under a slab. Biomes are by the same map for both floors: ridges that cross under crossing ridges, a wood of amber trees under
	 * a wood of upside down firs, a basin under a glacier with falls of ice.
	 */
	private static final class Press extends Land {
		static final int ROOF = 300;
		static final int MEET = 189;
		static final int DECK = 232;
		static final int BASE = 80;
		private final double wx, wz;
		private final BlockState stone = b("stone"), deep = b("deepslate"), bed = b("bedrock"), air = b("air"), loam = b("cc:lower_loam"), rime = b("cc:upper_rime"),
			gneiss = b("cc:seam_gneiss"), shale = b("cc:pressed_shale"), jade = b("cc:pressure_jade_ore"), terra = b("terracotta"), packed = b("packed_ice"), blueIce = b("blue_ice"),
			snow = b("snow_block"), tuff = b("tuff"), basalt = b("smooth_basalt"), lamp = b("sea_lantern"), chain = b("iron_chain[axis=y]"), ladder = b("ladder[facing=west]"),
			lantern = b("lantern"), hung = b("lantern[hanging=true]"), log = b("stripped_spruce_log[axis=y]"), fence = b("spruce_fence"), grass = b("short_grass"),
			amber = b("acacia_log[axis=y]"), gold = b("oak_leaves[persistent=true]"), fir = b("spruce_leaves[persistent=true]"), fir2 = b("stripped_spruce_log[axis=y]"),
			planks = b("spruce_planks");

		Press(long seed) {
			super(seed);
			double a = Noise.unit(Noise.hash(seed, 104, 1)) * Math.PI * 2;
			wx = Math.cos(a);
			wz = Math.sin(a);
		}

		@Override
		public int seaLevel() {
			return 20;
		}

		/** How much of the roof is over a spot. Under zero there is open sky. The plain at the middle is held open by hand. */
		double cover(double x, double z) {
			return Noise.layers(seed ^ 70, x, z, 520, 3) * 1.4 - 2.2 * (1 - Noise.step(70, 280, Math.hypot(x, z)));
		}

		static double mass(double cover) {
			return Noise.step(-0.18, 0.12, cover);
		}

		/** The ground of the lower country before any pillar rises out of it. */
		double ground(double x, double z, double cover) {
			Noise.Cell cell = Noise.cell(seed ^ 1, x, z, 230);
			double blend = Noise.step(2, 46, cell.edge());
			double mm = Noise.step(0.1, 0.6, mass(cover));
			double base = BASE + 6 * Noise.layers(seed ^ 2, x, z, 300, 3);
			double plain = base + 3 * Noise.layers(seed ^ 3, x, z, 90, 2);
			if (mm <= 0) {
				return plain;
			}
			double own;
			switch (1 + (int) (cell.roll(1) * 3)) {
				case 1 -> {
					double u = x * wx + z * wz, v = -x * wz + z * wx;
					own = base + 4 + 84 * Math.pow(Noise.ridge(seed ^ 11, u, v * 0.35, 150), 1.3) + 5 * Noise.layers(seed ^ 15, x, z, 34, 2);
				}
				case 2 -> own = base + 4 + 10 * Noise.layers(seed ^ 5, x, z, 70, 3) + 16 * Math.pow(0.5 + 0.5 * Noise.layers(seed ^ 6, x, z, 110, 2), 1.5);
				default -> {
					Noise.Cell bowl = Noise.cell(seed ^ 7, x, z, 170);
					double r = 60 + bowl.roll(2) * 30, t = bowl.distance() / r, sink = 0;
					if (t < 1) {
						sink = 36 * (1 - t * t);
					} else if (t < 1.25) {
						sink = -5 * (1.25 - t) / 0.25;
					}
					double rift = Noise.ridge(seed ^ 8, x, z, 110);
					if (rift > 0.92) {
						sink += (rift - 0.92) / 0.08 * 24;
					}
					own = base - 2 - sink + 3 * Noise.layers(seed ^ 9, x, z, 40, 2);
				}
			}
			return Noise.mix(plain, Noise.mix(base, own, blend), mm);
		}

		/** The underside of the slab before any pillar hangs from it. */
		double hang(double x, double z, int kind, double blend) {
			double base = 262 + 8 * Noise.layers(seed ^ 20, x, z, 240, 2);
			double depth;
			switch (kind) {
				case 1 -> {
					double u = x * wx + z * wz, v = -x * wz + z * wx;
					double r = Noise.ridge(seed ^ 12, v, u * 0.35, 150);
					depth = 100 * Math.pow(r, 1.3) + 5 * Noise.layers(seed ^ 13, x, z, 36, 2) * r;
				}
				case 2 -> depth = 6 + 10 * (0.5 + 0.5 * Noise.layers(seed ^ 14, x, z, 70, 2));
				default -> {
					Noise.Cell dome = Noise.cell(seed ^ 21, x, z, 150);
					double r = 60 + dome.roll(2) * 25, t = dome.distance() / r;
					depth = t < 1 ? 64 * Math.pow(1 - t * t, 1.3) : 0;
				}
			}
			return base - Noise.mix(0, depth, blend);
		}

		/** The pillar whose cell a spot is in, or null. Only where the roof is thick and the country is one that has them. */
		Pillar pillarAt(double x, double z) {
			Noise.Cell cell = Noise.cell(seed ^ 6, x, z, 150);
			int cx = (int) Math.round(cell.x()), cz = (int) Math.round(cell.z());
			if (cover(cx, cz) < 0.2) {
				return null;
			}
			int kind = 1 + (int) (Noise.cell(seed ^ 1, cx, cz, 230).roll(1) * 3);
			double rate = kind == 2 ? 0.62 : 0.3;
			if (cell.roll(1) >= rate) {
				return null;
			}
			return new Pillar(cx, cz, 6 + cell.roll(2) * 5, (cell.roll(4) - 0.5) * 9, (cell.roll(5) - 0.5) * 9, cell.roll(3) < 0.7, Noise.step(0, 16, cell.edge()));
		}

		private final class Here {
			final double cover, m;
			final int kind;
			final @Nullable Pillar pillar;
			double d = 1e9, d2 = 1e9, pl, pu;
			final int low, up;
			final boolean slab;

			Here(int x, int z) {
				cover = Press.this.cover(x, z);
				m = mass(cover);
				Noise.Cell cell = Noise.cell(seed ^ 1, x, z, 230);
				int cellKind = 1 + (int) (cell.roll(1) * 3);
				kind = m < 0.35 ? 0 : cellKind;
				double h = ground(x, z, cover), u0 = hang(x, z, cellKind, Noise.step(2, 46, cell.edge()));
				pillar = pillarAt(x, z);
				if (pillar != null) {
					d = Math.hypot(x - pillar.cx(), z - pillar.cz());
					d2 = Math.hypot(x - pillar.cx() - pillar.ox(), z - pillar.cz() - pillar.oz());
					pl = pillar.w() * (1 - Noise.step(pillar.rin() * 0.7, pillar.rin() + 26, d));
					pu = pillar.w() * (1 - Noise.step(pillar.rin() * 0.7, pillar.rin() + 38, d2));
					h = Noise.mix(h, MEET + 2, pl);
					u0 = Noise.mix(u0, MEET - 2, pu);
				}
				low = (int) Math.round(h);
				up = (int) Math.round(Noise.mix(ROOF, u0, m));
				slab = ROOF - up >= 2;
			}
		}

		@Override
		public int surface(int x, int z) {
			return new Here(x, z).low;
		}

		@Override
		public int biome(int x, int z) {
			double cover = cover(x, z);
			return mass(cover) < 0.35 ? 0 : 1 + (int) (Noise.cell(seed ^ 1, x, z, 230).roll(1) * 3);
		}

		@Override
		public void column(Column c) {
			Here h = new Here(c.x, c.z);
			c.set(c.minY, bed);
			int top = h.low;
			for (int y = c.minY + 1; y <= top; y++) {
				c.set(y, y < -8 ? deep : Math.floorMod(y * 5 + (c.x >> 3) * 3 + (c.z >> 3) * 7, 31) < 2 && y > 4 ? shale : stone);
			}
			switch (h.kind) {
				case 0 -> c.fill(top - 2, top, loam);
				case 1 -> {
					c.fill(top - 3, top, gneiss);
					if (Math.floorMod(top + c.x, 3) == 0) {
						c.set(top, shale);
					}
				}
				case 2 -> {
					c.fill(top - 2, top, loam);
					c.fill(top - 5, top - 3, terra);
				}
				default -> {
					c.fill(top - 3, top, shale);
					if (Noise.at(seed ^ 53, c.x, c.z, 9) > 0.35) {
						c.set(top, basalt);
					}
				}
			}
			if (h.slab) {
				for (int y = h.up; y < ROOF; y++) {
					int depth = y - h.up;
					BlockState s;
					if (depth < 4) {
						s = switch (h.kind) {
							case 1 -> depth < 2 || Math.floorMod(c.x + c.z, 3) != 0 ? rime : packed;
							case 2 -> depth == 0 ? snow : rime;
							case 3 -> depth < 2 ? blueIce : packed;
							default -> packed;
						};
						if (depth == 0 && Math.floorMod(c.x * 7 + c.z * 13, 97) == 0) {
							s = lamp;
						}
					} else if (depth < 8) {
						s = rime;
					} else {
						s = Math.floorMod(y * 3 + c.x / 6 + c.z / 5, 29) < 3 ? tuff : deep;
					}
					c.set(y, s);
				}
				c.set(ROOF, bed);
			}
			Pillar p = h.pillar;
			if (p != null && p.w() > 0.99) {
				pillar(c, h, p);
			}
			if (h.kind == 3 && h.slab && h.m > 0.99) {
				Noise.Cell fall = Noise.cell(seed ^ 22, c.x, c.z, 70);
				double r = 1.8 + fall.roll(2) * 2.4;
				if (fall.roll(1) < 0.45 && fall.distance() < r) {
					int bottom = Math.max(h.low + 8, h.up - 30 - (int) (fall.roll(3) * 70));
					if (bottom < h.up) {
						c.fill(bottom, h.up - 1, fall.distance() < r * 0.55 ? blueIce : packed);
					}
				}
			}
		}

		/** The join, the hollow and the terrace of a pillar. */
		private void pillar(Column c, Here h, Pillar p) {
			double dx = c.x - p.cx(), dz = c.z - p.cz();
			boolean strip = Math.abs(dz) <= 1;
			if (h.pl > 0.55 && h.pu > 0.55) {
				for (int y = Math.max(MEET - 4, h.up); y <= Math.min(MEET + 3, h.low); y++) {
					int n = Math.floorMod(c.x * 7 + c.z * 13 + y * 5, 11);
					c.set(y, y == MEET - 1 || y == MEET ? shale : n < 3 ? jade : gneiss);
				}
			}
			if (!p.shaft()) {
				return;
			}
			int floor = (int) Math.round(ground(p.cx(), p.cz(), cover(p.cx(), p.cz())));
			// The terrace: a floor cut round the hanging mountain, hung from the roof on chains with a rail at its edge.
			if (h.up > DECK + 3 && h.up <= DECK + 16 && h.d2 < p.rin() + 70 && h.low < DECK - 8) {
				c.set(DECK, Math.floorMod(c.x + c.z, 2) == 0 ? shale : gneiss);
				c.set(DECK - 1, shale);
				if (h.up >= DECK + 9 && Math.floorMod(c.x * 3 + c.z * 5, 8) == 0) {
					c.fill(DECK + 1, h.up - 1, chain);
				}
				if (h.up >= DECK + 15) {
					c.set(DECK + 1, fence);
					if (Math.floorMod(c.x + c.z, 4) == 0) {
						c.set(DECK + 2, lantern);
					}
				}
			}
			if (Math.hypot(dx, dz) <= 2.45) {
				c.fill(floor, DECK + 4, air);
				if (dx == 2 && dz == 0) {
					c.fill(floor, DECK + 3, ladder);
				}
			} else if (dx == 3 && dz == 0) {
				for (int y = floor + 6; y < DECK - 2; y += 12) {
					if (y < MEET - 1 || y > MEET + 4) {
						c.set(y, lamp);
					}
				}
			}
			if (strip && dx <= -3 && dx >= -(p.rin() + 30)) {
				// The way in at the foot, cut along the lie of the land so the floor follows the ground.
				int fl = (int) Math.round(ground(c.x, c.z, cover(c.x, c.z)));
				c.fill(fl, fl + 3, air);
				if (Math.floorMod((int) dx, 6) == 0 && c.solid(fl + 4)) {
					c.set(fl + 3, hung);
				}
			}
			if (strip && dx >= 3 && dx <= p.rin() + 9) {
				// The door at the join: a shelf out over the drop, with the other floor close over it.
				c.fill(MEET + 1, MEET + 3, air);
				if (!c.solid(MEET)) {
					c.set(MEET, gneiss);
				}
				if (Math.floorMod((int) dx, 4) == 0 && c.solid(MEET + 4)) {
					c.set(MEET + 3, hung);
				}
			}
			if (strip && dx >= 3 && dx <= p.rin() + 60 && h.up <= DECK + 16) {
				c.fill(DECK + 1, DECK + 3, air);
				if (!c.solid(DECK)) {
					c.set(DECK, planks);
				}
				if (Math.floorMod((int) dx, 5) == 0 && c.solid(DECK + 4)) {
					c.set(DECK + 3, hung);
				}
			}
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

		/** A spot on the underside where the roof is thick. {@code y} is the first free block under the slab. */
		private void under(Dresser d, double times, int biome, Dresser.Spot spot) {
			int count = (int) times + (d.random.nextDouble() < times - (int) times ? 1 : 0);
			for (int i = 0; i < count; i++) {
				int x = d.x0 + d.random.nextInt(16), z = d.z0 + d.random.nextInt(16);
				Here h = new Here(x, z);
				if (h.slab && h.m > 0.9 && (biome < 0 || h.kind == biome) && h.up - 1 > h.low + 12) {
					spot.at(x, h.up - 1, z);
				}
			}
		}

		/** Something that hangs: a tooth of rock or ice, thick at the roof and fine at the point. */
		private void tooth(Dresser d, int x, int y, int z, double r, int length, BlockState state) {
			d.beam(x, y + 1, z, x + d.range(-1.5, 1.5), y - length, z + d.range(-1.5, 1.5), r, 0.3, state);
		}

		/** A fir growing down: the trunk hangs from the roof and the skirts are widest at the top. */
		private void hangingFir(Dresser d, int x, int y, int z) {
			int length = d.range(9, 20);
			double width = d.range(2.4, 4.0);
			d.post(x, y - length, z, length + 1, fir2);
			for (int k = 1; k < length; k++) {
				double r = width * (1 - k / (double) length) * (k % 2 == 0 ? 1 : 0.6);
				d.disc(x, y - k, z, Math.max(0, r), true, fir);
			}
		}

		@Override
		public void dress(Dresser d) {
			// The warm country: tufts, boulders, survey stakes and trees the colour of bread crust.
			spots(d, 9, 0, (x, y, z) -> d.set(x, y, z, grass));
			spots(d, 0.5, 0, (x, y, z) -> d.blob(x, y + 0.4, z, d.range(1.4, 3.0), d.range(1.0, 2.0), d.range(1.4, 3.0), 0.4, false, gneiss));
			spots(d, 0.1, 0, (x, y, z) -> {
				d.post(x, y, z, 4, log);
				d.set(x, y + 4, z, lantern);
			});
			spots(d, 0.3, 0, (x, y, z) -> d.tree(x, y, z, d.range(4, 7), 2.6, amber, gold));
			spots(d, 2.4, 2, (x, y, z) -> d.tree(x, y, z, d.range(6, 13), d.range(2.8, 4.2), amber, gold));
			spots(d, 3, 2, (x, y, z) -> d.blob(x, y + 0.5, z, d.range(1.2, 2.2), 1.0, d.range(1.2, 2.2), 0.4, true, gold));
			spots(d, 0.5, 1, (x, y, z) -> d.spike(x, y, z, d.range(1.5, 3.0), d.range(8, 26), d.range(-2.0, 2.0), d.range(-2.0, 2.0), gneiss));
			spots(d, 0.2, 1, (x, y, z) -> {
				for (int i = 0; i < 5; i++) {
					d.disc(x + (i % 2), y + i * 2, z, 3.8 - i * 0.5, false, i % 2 == 0 ? shale : gneiss);
				}
			});
			spots(d, 1.2, 3, (x, y, z) -> d.blob(x, y + 0.5, z, d.range(1.6, 3.4), d.range(1.0, 2.2), d.range(1.6, 3.4), 0.5, false, d.random.nextInt(4) == 0 ? terra : gneiss));
			spots(d, 0.4, 3, (x, y, z) -> d.spike(x, y, z, 1.2, d.range(5, 12), d.range(-2.0, 2.0), d.range(-2.0, 2.0), rime));
			spots(d, 0.08, 3, (x, y, z) -> {
				d.post(x, y, z, 3, basalt);
				d.set(x, y + 3, z, lamp);
			});
			// The cold country: teeth of rime, firs that grow down and hanging blue ice.
			under(d, 1.2, 1, (x, y, z) -> tooth(d, x, y, z, d.range(1.5, 3.4), d.range(6, 26), d.random.nextInt(3) == 0 ? packed : rime));
			under(d, 1.6, 2, (x, y, z) -> hangingFir(d, x, y, z));
			under(d, 0.4, 2, (x, y, z) -> tooth(d, x, y, z, 1.3, d.range(3, 8), snow));
			under(d, 1.0, 3, (x, y, z) -> tooth(d, x, y, z, d.range(1.2, 2.4), d.range(8, 24), blueIce));
			under(d, 0.2, -1, (x, y, z) -> d.set(x, y, z, lamp));
		}
	}

	@Override
	protected void content(Kit kit) {
		Acts act = kit.acts();
		kit.block("lower_loam", "Lower Loam", 0.6, 0, "Red soil that stays warm. The warmth comes up from under it and nobody has said where it is coming from.");
		kit.block("upper_rime", "Upper Rime", 1.2, 0, "Frost on rock that never saw a sky. It grows downward and is in no hurry.");
		kit.block("seam_gneiss", "Seam Gneiss", 1.6, 0, "Rock folded over on itself until the folds are the rock.");
		kit.block("pressed_shale", "Pressed Shale", 1.3, 0, "Plates so thin and so tight that a knife goes in from the side and not at all from above.");
		kit.ore("seamstone", "Seamstone", 0, -60, 290, 0, Items.FLINT, "Grey with a line through it where two pieces met. It splits along the line and nowhere else.");
		kit.ore("lowerite", "Lowerite", 1, -64, 160, 0, Items.BRICK, "Heavy and warm. It came from under the floor, from people who were sure there was nothing over them.");
		kit.ore("upperite", "Upperite", 2, 193, 296, 3, Items.ECHO_SHARD, "Light and cold. It came from over the ceiling, from people who were sure there was nothing under them.");
		kit.ore("pressure_jade", "Pressure Jade", 3, 150, 205, 5, Items.EMERALD, "Green stone squeezed between two countries until it went clear. It is still being squeezed.");
		kit.part("gap_clasp", "Clasp of the Gap", Items.IRON_NUGGET, "It held a gap open for as long as there was one. It has been let go of and is shaking.");

		kit.armour("parted", "Parted", new String[] {"Parted Cowl", "Parted Coat", "Parted Greaves", "Parted Boots"}, 0xA8B4C0, 1.0,
				"Two suits cut down the middle and stitched together. Each half thinks the other is on upside down.", STRENGTH, 36, SPEED, 6)
			.two("Half and Half. +60 Defense and +15 Speed.", DEFENSE, 60, SPEED, 15)
			.four("Turning: the suit turns over every four seconds. Upper: you fall slowly and have 40 more Speed. Lower: you have 220 more Defense and every enemy within four blocks is cut for 110 each second.", STRENGTH, 40)
			.always(player -> {
				ServerLevel level = player.level();
				boolean upper = Tasks.tick() / 80 % 2 == 0;
				if (upper) {
					Acts.effect(player, MobEffects.SLOW_FALLING, 1.4, 1);
					act.buff(player, "parted_upper", 1.4, SPEED, 40);
					Sfx.burst(level, player.position().add(0, 2.2, 0), ParticleTypes.SNOWFLAKE, 5, 0.05);
				} else {
					act.buff(player, "parted_lower", 1.4, DEFENSE, 220);
					Gear.nearby(level, player.position(), 4, Gear.enemies(player)).forEach(each -> act.strike(player, each, 110));
					Sfx.burst(level, player.position().add(0, 0.3, 0), ParticleTypes.ASH, 8, 0.1);
				}
			}).make();

		kit.gear("shear_blade", "Shear Blade", ItemKind.SWORD, true, "Two blades ground against each other until one edge was left. It remembers the other.",
			List.of(Kit.click("Shear", 55, 8, "Cuts a line 16 blocks long for 250. A moment later a second cut comes back along the first, a block to the side, for 330.", player -> {
				ServerLevel level = player.level();
				Vec3 eye = player.getEyePosition(), look = player.getLookAngle(), end = eye.add(look.scale(16));
				Vec3 side = new Vec3(-look.z, 0, look.x);
				side = side.lengthSqr() < 0.01 ? new Vec3(1, 0, 0) : side.normalize();
				Vec3 shift = side;
				Gear.along(player, eye, end, 1.3).forEach(each -> act.strike(player, each, 250));
				Beam.fire(level, eye.add(0, -0.4, 0), end, new Beam.Options(WARM, 0.14f, 8, true));
				Tasks.later(10, () -> {
					Gear.along(player, end.add(shift), eye.add(shift), 1.3).forEach(each -> act.strike(player, each, 330));
					Beam.fire(level, end.add(shift).add(0, -0.4, 0), eye.add(shift).add(0, -0.4, 0), new Beam.Options(COLD, 0.14f, 8, true));
					Acts.sound(level, eye, "item.trident.return", 1.2, 1.4);
				});
				Acts.sound(player, "item.trident.throw", 1.2, 0.5);
			}), Kit.onHit("Grain", 0, "Every third hit on one enemy presses it flat and cuts it for 140 more.", (player, target) -> {
				int hits = GRAIN.merge(target, 1, Integer::sum);
				if (hits >= 3) {
					GRAIN.remove(target);
					act.strike(player, target, 140);
					Sfx.burst(player.level(), target.position().add(0, 1, 0), ParticleTypes.ASH, 14, 0.15);
					Acts.sound(target, "block.deepslate.hit", 1.0, 0.5);
				}
			})), DAMAGE, 205, STRENGTH, 85, CRIT_DAMAGE, 45, SPEED, 8);
		kit.gear("vise_maul", "Vise Maul", ItemKind.MACE, false, "A head in two halves on a screw. Turn it until something says no.",
			List.of(Kit.click("Vise", 50, 9, "Everything within four blocks of the spot in front of you is held still for two seconds and cut for 70 every half second. When the jaws open it is cut for 300 more.", player -> {
				ServerLevel level = player.level();
				Vec3 look = player.getLookAngle();
				Vec3 at = player.position().add(look.x * 3.5, 0, look.z * 3.5);
				List<LivingEntity> held = Gear.nearby(level, at, 4, Gear.enemies(player));
				held.forEach(each -> {
					if (!Gear.resistsControl(each)) {
						Gear.slow(each, 100, 40);
					}
				});
				Telegraph.circle(level, at, 4, 40, WARM);
				int[] beat = {0};
				Tasks.Handle squeeze = Tasks.every(10, () -> {
					beat[0]++;
					held.forEach(each -> {
						if (each.isAlive()) {
							act.strike(player, each, 70);
						}
					});
					Sfx.circle(level, at.add(0, 0.5, 0), 4.0 - beat[0] * 0.8, ParticleTypes.CRIT, 20);
					Acts.sound(level, at, "block.stone.step", 1.2, 0.5 - beat[0] * 0.05);
				});
				Tasks.later(40, () -> {
					squeeze.cancel();
					held.forEach(each -> {
						if (each.isAlive()) {
							act.strike(player, each, 300);
						}
					});
					Sfx.burst(level, at.add(0, 1, 0), ParticleTypes.POOF, 22, 0.25);
					Acts.sound(level, at, "block.deepslate.break", 1.5, 0.6);
				});
			})), DAMAGE, 240, STRENGTH, 100, DEFENSE, 25);
		kit.gear("counterbow", "Counterbow", ItemKind.BOW, false, "The arrow lands and then lands again from the other side.",
			List.of(Kit.onHit("Counterpart", 0.5, "A second after a hit the shot's twin arrives from straight above the target and cuts it for 150.", (player, target) -> {
				ServerLevel level = player.level();
				Tasks.later(20, () -> {
					if (target.isAlive()) {
						Vec3 at = target.position();
						Sfx.line(level, at.add(0, 16, 0), at.add(0, 1, 0), ParticleTypes.SNOWFLAKE, 0.6);
						act.strike(player, target, 150);
						Acts.sound(level, at, "entity.arrow.hit", 1.2, 1.5);
					}
				});
			})), DAMAGE, 172, STRENGTH, 75, CRIT_CHANCE, 12);
		kit.gear("slip_staff", "Slip Staff", ItemKind.STAFF, false, "Cut across the grain. The two halves slide when you look away.",
			List.of(Kit.click("Slip", 70, 12, "Two slabs of ground slide against each other where you look, up to 20 blocks off, for four seconds. Whatever is on the left half is pushed left and whatever is on the right is pushed right. All of it is cut for 80 every half second. At the end they shut for 400 five blocks round.", player -> {
				ServerLevel level = player.level();
				Vec3 at = Acts.aim(player, 20), look = player.getLookAngle();
				Vec3 way = new Vec3(look.x, 0, look.z);
				Vec3 along = way.lengthSqr() < 0.01 ? new Vec3(0, 0, 1) : way.normalize();
				Vec3 across = new Vec3(-along.z, 0, along.x);
				Telegraph.circle(level, at, 5, 80, COLD);
				Tasks.Handle slide = Tasks.every(10, () -> {
					Sfx.line(level, at.add(across.scale(-5)).add(0, 0.4, 0), at.add(across.scale(5)).add(0, 0.4, 0), ParticleTypes.ASH, 0.8);
					Gear.nearby(level, at, 5, Gear.enemies(player)).forEach(each -> {
						act.strike(player, each, 80);
						double side = each.position().subtract(at).dot(across);
						if (!Gear.resistsControl(each)) {
							shove(each, across.scale(side < 0 ? -1 : 1), 0.7, 0.05);
						}
					});
					Acts.sound(level, at, "block.stone.step", 1.0, 0.4);
				});
				Tasks.later(80, () -> {
					slide.cancel();
					Gear.nearby(level, at, 5, Gear.enemies(player)).forEach(each -> act.strike(player, each, 400));
					Sfx.burst(level, at.add(0, 1, 0), ParticleTypes.POOF, 26, 0.3);
					Acts.sound(level, at, "block.deepslate.break", 1.6, 0.4);
				});
				Acts.sound(player, "block.grindstone.use", 1.2, 0.6);
			})), DAMAGE, 84, INTELLIGENCE, 224);
		kit.gear("rivet_pin", "Rivet Pin", ItemKind.DAGGER, false, "It held the first tunnel lining up. It has opinions about things that move.",
			List.of(Kit.click("Rivet", 35, 7, "Drives the pin into the enemy you are looking at, up to seven blocks off, for 240. For five seconds it cannot get more than a block from where it was pinned.", player -> {
				LivingEntity target = Gear.aimedEnemy(player, 7);
				if (target == null) {
					Acts.sound(player, "block.chain.hit", 1.0, 0.8);
					return;
				}
				ServerLevel level = player.level();
				act.strike(player, target, 240);
				Vec3 anchor = target.position();
				PINNED.values().removeIf(until -> until < Tasks.tick());
				PINNED.put(target, Tasks.tick() + 100);
				Beam.fire(level, player.getEyePosition().add(0, -0.4, 0), target.getBoundingBox().getCenter(), new Beam.Options(0xC8C8D0, 0.1f, 8, true));
				Tasks.Handle hold = Tasks.every(2, () -> {
					if (target.isAlive() && target.position().distanceTo(anchor) > 1.0 && !Gear.resistsControl(target)) {
						shove(target, anchor.subtract(target.position()), 0.5, 0);
					}
				});
				Tasks.later(100, hold::cancel);
				Acts.sound(level, anchor, "block.anvil.land", 1.0, 1.6);
			}), Kit.onHit("Drive", 0, "A pinned enemy is cut for 60 more by every hit.", (player, target) -> {
				Long until = PINNED.get(target);
				if (until != null && until > Tasks.tick()) {
					act.strike(player, target, 60);
				}
			})), DAMAGE, 160, STRENGTH, 70, SPEED, 20, CRIT_CHANCE, 14);

		kit.tool(ItemKind.PICKAXE, "faultfinder_pick", "Faultfinder", "A pick with an ear trumpet on the haft. It listens for the places where the rock is hollow with something.",
			Kit.click("Sound", 20, 14, "Taps the rock. Every ore of this copy within ten blocks glints through the stone for five seconds.", player -> {
				ServerLevel level = player.level();
				if (ORES.isEmpty()) {
					for (String id : new String[] {"seamstone", "lowerite", "upperite", "pressure_jade"}) {
						ORES.add(Blk.of("cc:" + id + "_ore").getBlock());
					}
				}
				List<Vec3> found = new ArrayList<>();
				BlockPos at = player.blockPosition();
				BlockPos.MutableBlockPos probe = new BlockPos.MutableBlockPos();
				for (int dx = -10; dx <= 10 && found.size() < 80; dx++) {
					for (int dy = -10; dy <= 10; dy++) {
						for (int dz = -10; dz <= 10; dz++) {
							if (ORES.contains(level.getBlockState(probe.set(at.getX() + dx, at.getY() + dy, at.getZ() + dz)).getBlock()) && found.size() < 80) {
								found.add(Vec3.atCenterOf(probe));
							}
						}
					}
				}
				int[] beat = {0};
				Tasks.Handle glint = Tasks.every(10, () -> {
					beat[0]++;
					found.forEach(spot -> level.sendParticles(ParticleTypes.END_ROD, spot.x, spot.y, spot.z, 1, 0.1, 0.1, 0.1, 0.0));
				});
				Tasks.later(100, glint::cancel);
				Acts.sound(player, "block.amethyst_block.chime", 1.2, found.isEmpty() ? 0.5 : 1.3);
			}), STRENGTH, 10);
		kit.tool(ItemKind.TOOL_AXE, "wedge_axe", "Wedge Axe", "A wedge for splitting a log along the line it already wanted.", null, STRENGTH, 12);
		kit.tool(ItemKind.SHOVEL, "plate_spade", "Plate Spade", "Cuts the ground into plates and lifts one at a time. The plates go back flat.", null, DEFENSE, 14);
		kit.tool(ItemKind.HOE, "drag_hoe", "Drag Hoe", "It drags the top skin one way and the rest of the field the other.", null, HEALTH, 22);
		kit.tool(ItemKind.FISHING_ROD, "slack_line", "Slack Line", "A line with a weight on it and nothing else. It hangs from the ceiling as easily as from a hand.", null, INTELLIGENCE, 20);

		kit.charm("weight_of_two", "Weight of Two", Items.IRON_NUGGET, "Two weights on one cord, one for each floor. Only one hangs at a time.",
			"On the ground you have 90 more Defense. In the air you have 50 more Speed.", player -> {
				if (player.onGround()) {
					act.buff(player, "weight_of_two", 1.6, DEFENSE, 90);
				} else {
					act.buff(player, "weight_of_two", 1.6, SPEED, 50);
				}
			}, HEALTH, 30, SPEED, 5);
		kit.charm("gauge_glass", "Gauge Glass", Items.CLOCK, "A dial for pressure. It reads the room and does not like it.",
			"While three or more enemies are within eight blocks you have 150 more Defense.", player -> {
				if (Gear.nearby(player.level(), player.position(), 8, Gear.enemies(player)).size() >= 3) {
					act.buff(player, "gauge_glass", 1.6, DEFENSE, 150);
				}
			}, DEFENSE, 15, HEALTH, 20);
		kit.food("lower_flatbread", "Lower Flatbread", Items.BREAD, "Baked on a warm stone. It rises toward the floor and leaves the top flat.", "Eat",
			"Heals 25% of your health and gives 60 more Strength for 40 seconds.", 25, player -> {
				Acts.heal(player, 0.25);
				act.buff(player, "lower_flatbread", 40, STRENGTH, 60);
			}, "minecraft:wheat", 3, "minecraft:sugar", 1);
		kit.food("rime_curd", "Rime Curd", Items.MILK_BUCKET, "Set overhead in the cold and brought down in a bowl. It is still deciding which way to go.", "Eat",
			"Heals 15% of your health and gives 120 more Defense for 40 seconds. Your feet go slow for eight.", 40, player -> {
				Acts.heal(player, 0.15);
				act.buff(player, "rime_curd", 40, DEFENSE, 120);
				Acts.effect(player, MobEffects.SLOWNESS, 8, 1);
			}, "minecraft:snowball", 3, "minecraft:bone_meal", 1);
		kit.odd("overhead_hook", "Overhead Hook", Items.TRIPWIRE_HOOK, "For the ceiling. The crews that dug up from below used them for the last stretch.",
			Kit.click("Overhead", 0, 30, "Pulls you up to the first solid block overhead within 40 blocks. You hang under it a moment and then float down for twelve seconds.", player -> {
				ServerLevel level = player.level();
				BlockPos feet = player.blockPosition();
				int ceiling = -1;
				for (int dy = 3; dy <= 40; dy++) {
					BlockPos at = feet.above(dy);
					if (!level.getBlockState(at).getCollisionShape(level, at).isEmpty()) {
						ceiling = at.getY();
						break;
					}
				}
				if (ceiling < 0) {
					Acts.sound(player, "block.chain.hit", 1.0, 0.7);
					return;
				}
				double stop = ceiling - 2.2;
				Beam.fire(level, player.position().add(0, 1, 0), new Vec3(player.getX(), ceiling, player.getZ()), new Beam.Options(0xB8C0C8, 0.08f, 12, true));
				Tasks.Handle pull = Tasks.every(2, () -> {
					if (player.isAlive() && player.getY() < stop) {
						player.setDeltaMovement(0, 1.1, 0);
						player.connection.send(new ClientboundSetEntityMotionPacket(player));
						player.resetFallDistance();
					}
				});
				Tasks.later(50, () -> {
					pull.cancel();
					Acts.effect(player, MobEffects.SLOW_FALLING, 12, 1);
					player.resetFallDistance();
				});
				Acts.sound(player, "block.chain.place", 1.2, 0.8);
			}));

		creatures(kit);
		site("seamline_shear_camp", "The Shear Camp", 4, "seamline_squeezed", "seamline_squeezed", "seamline_underhang");
		site("seamline_meeting_hall", "The Meeting Hall", 3, "seamline_underhang", "seamline_squeezed", "seamline_squeezed");
		site("seamline_press_works", "The Press Works", 3, "seamline_underhang", "seamline_underhang", "seamline_squeezed");
		kit.loot("seamline_shear_camp", Loot.drop("minecraft:iron_chain", 3, 9, 0.7), Loot.drop("lower_flatbread", 1, 3, 0.6), Loot.rare("weight_of_two", 0.02));
		kit.loot("seamline_meeting_hall", Loot.drop("division_scrap", 1, 3, 0.4), Loot.drop("rime_curd", 1, 2, 0.5), Loot.rare("gauge_glass", 0.02));
		kit.loot("seamline_press_works", Loot.drop("minecraft:iron_ingot", 3, 9, 0.6), Loot.drop("minecraft:snowball", 4, 12, 0.6), Loot.rare("overhead_hook", 0.01));
		kit.loot("seamline_both_of_it", Loot.drop("minecraft:gold_ingot", 4, 12, 0.6), Loot.drop("lower_flatbread", 2, 4, 0.8));
	}

	private void creatures(Kit kit) {
		squeezed = kit.creature(MobType.define("seamline_squeezed", EntityTypes.ZOMBIE).name("Squeezed").hp(32).speed(1.0).every(70, mob -> {
			// Pressed thin between two floors and still going. When it is far off it slides over the ground like a sheet.
			if (mob.getTarget() instanceof ServerPlayer player && player.distanceToSqr(mob) > 16 && player.distanceToSqr(mob) < 225) {
				Vec3 way = player.position().subtract(mob.position()).multiply(1, 0, 1).normalize();
				mob.setDeltaMovement(way.x * 1.1, 0.12, way.z * 1.1);
				mob.needsSync = true;
				Acts.sound(mob, "block.stone.step", 1.0, 0.5);
			}
		}), Look.suit("seamline_squeezed").withHead());
		underhang = kit.creature(MobType.define("seamline_underhang", EntityTypes.STRAY).name("Underhang").hp(24).equip(EquipmentSlot.MAINHAND, "minecraft:bow").every(70, mob -> {
			// It lives on the ceiling side of things and lets go of what it was holding over whoever is under it.
			if (mob.getTarget() instanceof ServerPlayer player && player.distanceToSqr(mob) < 400) {
				ServerLevel level = (ServerLevel) mob.level();
				Vec3 at = player.position();
				Telegraph.circle(level, at, 2.4, 24, COLD).onFire(() -> {
					Sfx.line(level, at.add(0, 12, 0), at, ParticleTypes.SNOWFLAKE, 0.7);
					if (player.isAlive() && player.position().distanceTo(at) <= 2.4) {
						Damage.deal(player, mob, Hit.mob(Vitals.maxHp(player) * 0.07).knockback(0));
					}
				});
				Acts.sound(mob, "block.stone.break", 1.0, 1.2);
			}
		}), Look.suit("seamline_underhang").withHead());
		MobType shear = kit.creature(MobType.define("seamline_shear", EntityTypes.VINDICATOR).name("Shear").hp(46).speed(1.1).scale(1.15)
			.equip(EquipmentSlot.MAINHAND, "minecraft:iron_axe").every(60, mob -> {
				// It cuts the ground along a line. One side of the line goes one way and the other side goes the other.
				if (mob.getTarget() instanceof ServerPlayer player && player.distanceToSqr(mob) > 9 && player.distanceToSqr(mob) < 400) {
					ServerLevel level = (ServerLevel) mob.level();
					Vec3 from = mob.position().add(0, 0.1, 0);
					Vec3 along = player.position().subtract(from).multiply(1, 0, 1).normalize();
					Vec3 to = from.add(along.scale(14));
					Vec3 across = new Vec3(-along.z, 0, along.x);
					Telegraph.line(level, from, to, 3.0, 26, WARM).onFire(() -> {
						for (LivingEntity each : Gear.nearby(level, from.add(along.scale(7)), 9, who -> who instanceof ServerPlayer)) {
							Vec3 rel = each.position().subtract(from);
							double t = rel.dot(along), off = rel.dot(across);
							if (t >= 0 && t <= 14 && Math.abs(off) < 1.8) {
								shove(each, across.scale(off < 0 ? -1 : 1), 1.1, 0.25);
								Damage.deal(each, mob, Hit.mob(Vitals.maxHp(each) * 0.1).knockback(0));
							}
						}
					});
					Acts.sound(mob, "block.grindstone.use", 1.2, 0.5);
				}
			}), Look.suit("seamline_shear").withHead());
		local(squeezed, 6);
		local(underhang, 4);
		hunter(shear);
		body = kit.creature(CopyBoss.body("seamline_both", "Both Of It", EntityTypes.ZOMBIE, 5.5), null);
	}

	@Override
	public CopyBoss boss(ServerLevel level, Vec3 centre, int participants) {
		return new Both(this, level, centre, participants);
	}

	/**
	 * Both Of It: one body made of two who do not agree. One half stands on the floor and one hangs from the ceiling with its feet on
	 * the roof of the room, and a thread of jade joins their chests. The floor half stamps and cuts lines, the ceiling half lets go
	 * of rock. Together they close the gap and say opposite things.
	 */
	private static final class Both extends CopyBoss {
		private boolean told;

		Both(Copy copy, ServerLevel level, Vec3 centre, int participants) {
			super(copy, body, level, centre, participants, rare("weight_of_two", 0.08), rare("overhead_hook", 0.04));
			basicAttack(pct(11), 1.7);
			move(circles("Floor Stamp", WARM, 4.6, 14, Blk.of("cc:seam_gneiss"), target -> everyone()), 1.5, 9);
			move(drops(), 1.6, 12);
			move(disagree(), 1.9, 14);
			move(upOrDown(), 2.0, 16);
			move(gap(false), 1.8, 15);
			move(gap(true).fromPhase(2), 1.6, 18);
			phase(0.6, () -> {
				say("&7The roof half stops agreeing with the floor half.");
				call(squeezed, 2, 9);
			});
			phase(0.3, () -> {
				say("&cThere is not room for both of them and both of them stay.");
				call(underhang, 2, 9);
			});
		}

		/** The ceiling half lets go of rock over each person and over a few places where nobody is. */
		private Move drops() {
			return Move.of("Ceiling Drop", (fight, target, windup) -> {
				List<Vec3> spots = new ArrayList<>(everyone());
				spots.addAll(round(centre(), 3, 13, boss().getRandom().nextDouble() * 6));
				for (Vec3 at : spots) {
					Telegraph mark = Telegraph.circle(level(), at, 3.0, windup, COLD);
					fight.mark(mark, () -> {
						Sfx.line(level(), at.add(0, 30, 0), at, ParticleTypes.SNOWFLAKE, 0.7);
						fight.hit(mark, pct(15), 0.6, at);
						Sfx.burst(level(), at.add(0, 0.4, 0), ParticleTypes.POOF, 16, 0.25);
						Acts.sound(level(), at, "block.stone.break", 2, 0.6);
					});
				}
			});
		}

		/** One line along the way to somebody from the floor half and one across it from the ceiling half. They cross on the person. */
		private Move disagree() {
			return Move.of("They Disagree", (fight, target, windup) -> {
				Vec3 at = target.position();
				Vec3 way = com.civilcraft.slayer.Kit.flat(at.subtract(boss().position()));
				Vec3 cross = new Vec3(-way.z, 0, way.x);
				for (int k = 0; k < 2; k++) {
					Vec3 along = k == 0 ? way : cross;
					int colour = k == 0 ? WARM : COLD;
					Vec3 from = at.subtract(along.scale(24)), to = at.add(along.scale(24));
					Telegraph mark = Telegraph.line(level(), from, to, 3.2, windup, colour);
					fight.mark(mark, () -> {
						fight.hit(mark, pct(17), 0.8, from);
						Beam.fire(level(), from.add(0, 0.6, 0), to.add(0, 0.6, 0), new Beam.Options(colour, 0.3f, 8, true));
					});
				}
				Acts.sound(boss(), "block.deepslate.break", 2.5, 0.5);
			});
		}

		/**
		 * The halves say a word each and the second one is the one that counts. After Up everyone must be off the ground and after Down
		 * everyone must be on it. Anybody who is not is struck.
		 */
		private Move upOrDown() {
			return Move.of("Up Or Down", (fight, target, windup) -> {
				boolean first = boss().getRandom().nextBoolean();
				boolean up = !first;
				if (!told) {
					told = true;
					say("&7They never agree. Do what the second one says.");
				}
				fight.after(2, () -> say(first ? "&6Up." : "&6Down."));
				fight.after(windup / 2, () -> say(up ? "&bUp." : "&bDown."));
				Telegraph.circle(level(), centre(), 27, windup + 6, up ? COLD : WARM);
				Acts.sound(boss(), "entity.warden.heartbeat", 3, 0.6);
				fight.after(windup + 6, () -> {
					for (ServerPlayer each : fight.present()) {
						if (each.onGround() == up) {
							Damage.deal(each, boss(), Hit.mob(fight.damage(pct(20))).knockback(0));
						}
					}
					Acts.sound(boss(), "entity.generic.explode", 2, 0.5);
				});
			});
		}

		/** An outer ring and the middle go first. A moment later the band between them is the one that is struck, so whoever stood in it must step out. */
		private Move gap(boolean opens) {
			return Move.of(opens ? "The Gap Opens" : "The Gap Closes", (fight, target, windup) -> {
				Vec3 mid = centre();
				int lag = 24;
				int firstColour = opens ? WARM : COLD, secondColour = opens ? COLD : WARM;
				if (!opens) {
					Telegraph outer = Telegraph.ring(level(), mid, 18, 40, windup, firstColour);
					Telegraph core = Telegraph.circle(level(), mid, 6.5, windup, firstColour);
					Telegraph band = Telegraph.ring(level(), mid, 6.5, 18, windup + lag, secondColour);
					fight.mark(outer, () -> fight.hit(outer, pct(26), 1.0, mid));
					fight.mark(core, () -> fight.hit(core, pct(26), 1.0, mid));
					fight.mark(band, () -> fight.hit(band, pct(30), 1.0, mid));
				} else {
					Telegraph band = Telegraph.ring(level(), mid, 6.5, 18, windup, firstColour);
					Telegraph outer = Telegraph.ring(level(), mid, 18, 40, windup + lag, secondColour);
					Telegraph core = Telegraph.circle(level(), mid, 6.5, windup + lag, secondColour);
					fight.mark(band, () -> fight.hit(band, pct(30), 1.0, mid));
					fight.mark(outer, () -> fight.hit(outer, pct(26), 1.0, mid));
					fight.mark(core, () -> fight.hit(core, pct(26), 1.0, mid));
				}
				Acts.sound(boss(), "block.deepslate.break", 3, 0.4);
			});
		}

		@Override
		protected void dress() {
			hideBody(boss());
			BlockState loam = Blk.of("cc:lower_loam"), red = Blk.of("red_terracotta"), orange = Blk.of("orange_terracotta"), brown = Blk.of("terracotta"),
				frost = Blk.of("cc:upper_rime"), ice = Blk.of("packed_ice"), blue = Blk.of("blue_ice"), white = Blk.of("snow_block"), eye = Blk.of("sea_lantern"),
				thread = Blk.of("cc:pressure_jade_ore"), glass = Blk.of("lime_stained_glass");
			Body both = Body.on(boss())
				.block(red, -2.4, 3.0, 0, 3.0f, 6.0f, 3.2f).block(red, 2.4, 3.0, 0, 3.0f, 6.0f, 3.2f).block(brown, 0, 7.2, 0, 8.6f, 2.4f, 4.8f)
				.block(orange, 0, 10.8, 0.2, 9.8f, 5.0f, 5.6f).block(loam, -5.8, 12.4, 0, 3.4f, 3.4f, 3.8f).block(loam, 5.8, 12.4, 0, 3.4f, 3.4f, 3.8f)
				.block(brown, -6.6, 8.0, 0.8, 2.6f, 6.2f, 2.8f).block(brown, 6.6, 8.0, 0.8, 2.6f, 6.2f, 2.8f).block(orange, 0, 15.6, 0.8, 5.4f, 4.0f, 4.8f)
				.block(eye, -1.2, 15.8, 3.3, 1.0f, 0.8f, 0.5f).block(eye, 1.2, 15.8, 3.3, 1.0f, 0.8f, 0.5f)
				.block(ice, -2.4, 35.0, 0, 3.0f, 6.0f, 3.2f).block(ice, 2.4, 35.0, 0, 3.0f, 6.0f, 3.2f).block(frost, 0, 30.8, 0, 8.6f, 2.4f, 4.8f)
				.block(white, 0, 27.2, 0.2, 9.8f, 5.0f, 5.6f).block(blue, -5.8, 25.6, 0, 3.4f, 3.4f, 3.8f).block(blue, 5.8, 25.6, 0, 3.4f, 3.4f, 3.8f)
				.block(frost, -6.6, 30.0, 0.8, 2.6f, 6.2f, 2.8f).block(frost, 6.6, 30.0, 0.8, 2.6f, 6.2f, 2.8f).block(white, 0, 22.4, 0.8, 5.4f, 4.0f, 4.8f)
				.block(eye, -1.2, 22.2, 3.3, 1.0f, 0.8f, 0.5f).block(eye, 1.2, 22.2, 3.3, 1.0f, 0.8f, 0.5f)
				.block(glass, 0, 19.0, 0.8, 0.9f, 7.0f, 0.9f).block(thread, 0, 19.0, 0.8, 0.5f, 3.2f, 0.5f);
			both.start();
			onCleanup(both::stop);
		}
	}
}
