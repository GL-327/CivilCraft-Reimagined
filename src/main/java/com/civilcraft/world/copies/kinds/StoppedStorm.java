package com.civilcraft.world.copies.kinds;

import static com.civilcraft.stats.Stat.*;

import com.civilcraft.core.Tasks;
import com.civilcraft.items.ItemKind;
import com.civilcraft.items.ability.slayer.Gear;
import com.civilcraft.mobs.Loot;
import com.civilcraft.mobs.MobType;
import com.civilcraft.mobs.boss.Move;
import com.civilcraft.mobs.look.Look;
import com.civilcraft.stats.Vitals;
import com.civilcraft.stats.damage.Damage;
import com.civilcraft.stats.damage.Hit;
import com.civilcraft.vfx.Beam;
import com.civilcraft.vfx.Displays;
import com.civilcraft.vfx.Scene;
import com.civilcraft.vfx.SceneVfx;
import com.civilcraft.vfx.Sfx;
import com.civilcraft.vfx.Telegraph;
import com.civilcraft.vfx.Xf;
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
import eu.pb4.polymer.virtualentity.api.elements.DisplayElement;
import java.util.ArrayList;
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
import net.minecraft.util.Mth;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/**
 * Copy 63, Stopped Storm. A storm held still the second before it hit the camp. Lightning stands as branching glass, rain hangs as
 * threads and beads, the cloud banks are solid enough to walk on and make a second country above the first, and what the wind was
 * carrying hangs where it was let go. Time is the idea: the weapons and the boss stop things, keep them stopped and let them go all
 * at once.
 */
public final class StoppedStorm extends Copy {
	private static final String[] PARTS = {"glass_grove", "bead_moor", "thunderheads", "windwrack"};
	private static final int HOLD = 0xB8DCFF;
	private static final int BOLT = 0xFFF2A0;
	private static final int ICE = 0xCFEAFF;
	private static final Map<LivingEntity, Held> HELD = new HashMap<>();
	private static final Map<LivingEntity, long[]> ARROWS = new HashMap<>();
	private static final Map<UUID, Vec3> RESTED = new HashMap<>();
	private static final Map<UUID, Integer> STILL = new HashMap<>();
	private static final Map<UUID, Long> SPARED = new HashMap<>();
	private static final Map<UUID, Vec3> SEEN = new HashMap<>();
	private static final Set<UUID> CATCHING = new HashSet<>();
	private static MobType camper;
	private static MobType dripper;
	private static MobType body;
	private Acts acts;

	/** What something stopped is owed when it is let go. */
	private static final class Held {
		final ServerPlayer by;
		long end;
		double bank;
		Vec3 pull;

		Held(ServerPlayer by, long end, double bank, Vec3 pull) {
			this.by = by;
			this.end = end;
			this.bank = bank;
			this.pull = pull;
		}
	}

	public StoppedStorm() {
		super("63", "Stopped Storm", -57, 0xB9B8F0);
	}

	@Override
	public String arrival() {
		return "Reading: held. Something is about to happen. It has been about to for some time.";
	}

	@Override
	public List<String> biomes() {
		return List.of(PARTS);
	}

	@Override
	public List<String> rock() {
		return List.of("cc:storm_slate", "cc:cloud_bank", "cc:bolt_glass");
	}

	@Override
	public String bossPlace() {
		return "stoppedstorm_tunnel_camp";
	}

	@Override
	public Land land(long seed, Ground original) {
		return new Sky(seed);
	}

	/**
	 * Everyone who falls here is held for a while by the storm, so a drop from the cloud country is a slow way down and never a hurt.
	 * Now and then there is thunder with nothing behind it.
	 */
	@Override
	public void breathe(ServerPlayer player, ServerLevel level) {
		if (level.getRandom().nextInt(25) == 0) {
			Acts.sound(player, "entity.lightning_bolt.thunder", 0.35, 0.55);
		}
		if (!player.onGround() && !player.getAbilities().flying && !player.isFallFlying() && player.fallDistance > 3 && CATCHING.add(player.getUUID())) {
			double top = player.getY() + player.fallDistance;
			Tasks.Handle[] keep = new Tasks.Handle[1];
			keep[0] = Tasks.every(2, () -> {
				if (!player.isAlive() || player.isRemoved() || player.level() != level) {
					CATCHING.remove(player.getUUID());
					keep[0].cancel();
					return;
				}
				if (player.onGround()) {
					double fall = top - player.getY();
					CATCHING.remove(player.getUUID());
					keep[0].cancel();
					Sfx.burst(level, player.position().add(0, 0.2, 0), ParticleTypes.CLOUD, 10, 0.1);
					if (fall >= 10 && Gear.setForm(player, "stormhold") > 0) {
						Gear.nearby(level, player.position(), 7, Gear.enemies(player)).forEach(each -> stop(player, each, 40, null, 220));
						Sfx.circle(level, player.position().add(0, 0.3, 0), 7, ParticleTypes.SNOWFLAKE, 40);
						Acts.sound(player, "block.beacon.deactivate", 1.2, 1.5);
					}
					return;
				}
				player.resetFallDistance();
				if (!player.hasEffect(MobEffects.SLOW_FALLING)) {
					Acts.effect(player, MobEffects.SLOW_FALLING, 3, 1);
					Acts.sound(player, "block.wool.fall", 0.8, 0.6);
				}
				Sfx.burst(level, player.position().add(0, 0.5, 0), ParticleTypes.CLOUD, 1, 0.01);
			});
		}
	}

	/** Stops something where it stands. What is dealt to it meanwhile is kept and all of it lands when it is let go. */
	private void stop(ServerPlayer by, LivingEntity each, int ticks, Vec3 pull, double bank) {
		if (Gear.resistsControl(each)) {
			return;
		}
		long end = Tasks.tick() + ticks;
		Held old = HELD.get(each);
		if (old != null) {
			old.end = Math.max(old.end, end);
			old.bank += bank;
			if (pull != null) {
				old.pull = pull;
			}
			return;
		}
		Held held = new Held(by, end, bank, pull);
		HELD.put(each, held);
		ServerLevel level = by.level();
		Tasks.Handle[] keep = new Tasks.Handle[1];
		keep[0] = Tasks.every(2, () -> {
			if (!each.isAlive() || each.level() != level) {
				HELD.remove(each);
				keep[0].cancel();
				return;
			}
			if (Tasks.tick() >= held.end) {
				HELD.remove(each);
				keep[0].cancel();
				release(held, each, level);
				return;
			}
			each.setDeltaMovement(0, each.getDeltaMovement().y, 0);
			each.needsSync = true;
			if (each instanceof Mob mob) {
				mob.setTarget(null);
				mob.getNavigation().stop();
			}
			Sfx.burst(level, each.getBoundingBox().getCenter(), ParticleTypes.SNOWFLAKE, 1, 0.01);
		});
		Acts.effect(each, MobEffects.SLOWNESS, ticks / 20.0 + 0.2, 7);
		Sfx.burst(level, each.getBoundingBox().getCenter(), ParticleTypes.END_ROD, 6, 0.05);
	}

	private void release(Held held, LivingEntity each, ServerLevel level) {
		Vec3 at = each.getBoundingBox().getCenter();
		Sfx.burst(level, at, ParticleTypes.CLOUD, 14, 0.3);
		Acts.sound(level, at, "block.glass.break", 1.0, 1.4);
		if (held.by.isRemoved()) {
			return;
		}
		if (held.bank > 0) {
			acts.strike(held.by, each, held.bank);
			Sfx.burst(level, at, ParticleTypes.ELECTRIC_SPARK, 18, 0.4);
		}
		if (each.isAlive()) {
			Vec3 way = held.pull != null ? held.pull.subtract(each.position()) : each.position().subtract(held.by.position());
			if (way.lengthSqr() > 0.01) {
				way = way.normalize();
				each.setDeltaMovement(way.x * 1.2, 0.3, way.z * 1.2);
				each.needsSync = true;
			}
		}
	}

	/** Adds to what something that is stopped will take when it is let go. */
	private static void remember(LivingEntity target, double amount) {
		Held held = HELD.get(target);
		if (held != null) {
			held.bank += amount;
		}
	}

	/**
	 * Four kinds of ground in cells about 230 blocks across. Over all of it lies one layer of cloud, a second country at about the
	 * height of a tall hill: banks with a belly and a flat top, with gaps between. In the thunderheads the cloud comes down to the
	 * ground and the land climbs into it as a long slope, which is how to get up. Everywhere else the way up is a stair some watcher
	 * built round a thread of light.
	 */
	private static final class Sky extends Land {
		private static final int BASE = 62;
		private static final double SLOPE = 85;
		private final double wx, wz;
		private final BlockState slate = b("cc:storm_slate"), cloud = b("cc:cloud_bank"), bolt = b("cc:bolt_glass"), held = b("cc:held_water"), bed = b("bedrock"), air = b("air"),
			moss = b("moss_block"), gravel = b("gravel"), coarse = b("coarse_dirt"), pane = b("light_blue_stained_glass_pane"), glass = b("light_blue_stained_glass"),
			rod = b("end_rod[facing=up]"), lantern = b("lantern"), lightning = b("lightning_rod"), planks = b("spruce_planks"), slab = b("spruce_slab[type=bottom]"),
			log = b("spruce_log[axis=x]"), wool = b("white_wool"), grey = b("light_gray_wool"), leaves = b("oak_leaves[persistent=true]"), barrel = b("barrel[facing=up]"),
			dust = b("light_gray_stained_glass_pane"), hail = b("blue_ice"), tea = b("brown_stained_glass");

		Sky(long seed) {
			super(seed);
			double a = Noise.unit(Noise.hash(seed, 63, 1)) * Math.PI * 2;
			wx = Math.cos(a);
			wz = Math.sin(a);
		}

		@Override
		public int seaLevel() {
			return 20;
		}

		/** Everything one column needs to know about the ground and the cloud over it. */
		private final class Here {
			int kind;
			double blend;
			double h;
			int base;
			int low;
			int high;
			boolean puddle;
			boolean crack;
			int stripe;
			double s;

			Here(int x, int z) {
				Noise.Cell cell = Noise.cell(seed ^ 1, x, z, 230);
				kind = (int) (cell.roll(1) * 4);
				double edge = cell.edge();
				blend = Noise.step(2, 46, edge);
				double ground = BASE + 6 * Noise.layers(seed ^ 2, x, z, 300, 3);
				base = (int) Math.round(ground);
				double m = Noise.layers(seed ^ 51, x, z, 150, 2);
				double thick = (7 + 13 * (0.5 + 0.5 * Noise.at(seed ^ 52, x, z, 80))) * Noise.step(-0.35, -0.05, m);
				double topY = 122 + 10 * Noise.layers(seed ^ 53, x, z, 120, 2) + 2.5 * Noise.at(seed ^ 54, x, z, 17);
				high = (int) Math.round(topY);
				low = thick >= 2 ? high - (int) Math.round(thick) + 1 : high + 1;
				double own;
				switch (kind) {
					case 0 -> {
						own = ground + 4 + 10 * Noise.layers(seed ^ 3, x, z, 75, 3);
						crack = Noise.ridge(seed ^ 23, x, z, 17) > 0.93;
					}
					case 1 -> {
						own = ground + 3 + 14 * Noise.layers(seed ^ 4, x, z, 110, 3);
						double p = Noise.at(seed ^ 5, x, z, 55);
						if (p > 0.35) {
							puddle = true;
							own -= 1.5 + (p - 0.35) * 5;
						}
					}
					case 2 -> {
						s = Math.min(1, edge / SLOPE);
						own = Math.max(ground, ground + s * (topY - ground) + s * 2.2 * Noise.layers(seed ^ 6, x, z, 21, 2));
						if (s >= 1) {
							own = topY;
						}
					}
					default -> {
						double u = x * wx + z * wz + 9 * Noise.at(seed ^ 8, x, z, 50);
						stripe = Math.floorMod((int) Math.floor(u / 5.0), 4);
						own = ground + 5 + 7 * Noise.layers(seed ^ 7, x, z, 90, 2) + 2.2 * Math.sin(u / 6.5);
					}
				}
				h = Noise.mix(ground, own, kind == 2 ? 1 : blend);
			}

			int top() {
				return (int) Math.round(h);
			}

			boolean banked() {
				return low <= high;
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
			int rockTop = h.kind == 2 ? Math.min(top, h.base) : top;
			c.set(c.minY, bed);
			c.fill(c.minY + 1, rockTop, slate);
			if (h.kind == 2 && top > h.base) {
				c.fill(h.base + 1, top, cloud);
			}
			// Tunnels where two slow fields cross zero, and chambers in which a few drops hang in the dark.
			for (int y = -50; y < rockTop - 10; y += 4) {
				double a = Noise.at(seed ^ 31, c.x, y, c.z, 40), b = Noise.at(seed ^ 32, c.x, y, c.z, 40);
				boolean chamber = Noise.at(seed ^ 34, c.x, y, c.z, 55) > 0.58;
				if (Math.abs(a) < 0.07 && Math.abs(b) < 0.07 || chamber) {
					c.fill(y, y + 3, air);
					if (chamber && Noise.at(seed ^ 35, c.x, y, c.z, 7) > 0.78) {
						c.fill(y + 1, y + 2, held);
					}
				}
			}
			switch (h.kind) {
				case 0 -> c.set(top, h.crack ? bolt : slate);
				case 1 -> {
					c.set(top, h.puddle ? held : moss);
					c.set(top - 1, h.puddle ? held : slate);
				}
				case 3 -> c.set(top, h.stripe % 2 == 0 ? gravel : h.stripe == 1 ? coarse : slate);
				default -> {
				}
			}
			if (h.banked()) {
				c.fill(Math.max(h.low, top + 1), h.high, cloud);
			}
		}

		/** A bolt walking up from a point: steps of three to six blocks, jittered sideways, and a branch now and then. */
		private void fork(Dresser d, double x, double y, double z, double dx, double dz, int steps, double w, int depth, int cap) {
			double px = x, py = y, pz = z;
			for (int i = 0; i < steps && py < cap; i++) {
				double nx = Math.clamp(px + dx + d.range(-2.4, 2.4), d.x0 - 13, d.x0 + 28), nz = Math.clamp(pz + dz + d.range(-2.4, 2.4), d.z0 - 13, d.z0 + 28);
				double ny = Math.min(cap, py + d.range(3.0, 6.0));
				d.beam(px, py, pz, nx, ny, nz, w, Math.max(0.5, w * 0.93), bolt);
				if (depth < 3 && i >= 1 && d.random.nextDouble() < 0.5) {
					double a = d.range(0.0, Math.PI * 2);
					fork(d, nx, ny, nz, Math.cos(a) * d.range(1.5, 3.5), Math.sin(a) * d.range(1.5, 3.5), Math.max(2, (steps - i) / 2 + 1), w * 0.72, depth + 1, cap);
				}
				px = nx;
				py = ny;
				pz = nz;
			}
		}

		/** Lightning as a tree: roots spread over the ground, one jagged trunk, and branches that fork higher up until they meet the cloud. */
		private void strike(Dresser d, int x, int y, int z, Here h) {
			int cap = h.banked() ? h.low - 1 : y + d.range(30, 46);
			cap = Math.min(cap, y + 70);
			if (cap - y < 12) {
				return;
			}
			for (int i = 0; i < 6; i++) {
				double a = i * Math.PI / 3 + d.range(-0.3, 0.3), len = d.range(5.0, 12.0);
				int ex = (int) Math.round(x + Math.cos(a) * len), ez = (int) Math.round(z + Math.sin(a) * len);
				d.beam(x, y, z, ex, surface(ex, ez) + 1, ez, 0.8, 0.5, bolt);
			}
			fork(d, x, y - 1, z, d.range(-1.0, 1.0), d.range(-1.0, 1.0), 14, 1.5, 0, cap);
		}

		/** A thread of rain from the belly of a bank to the ground, with a few beads strung on it. */
		private void thread(Dresser d, int x, int y, int z, Here h) {
			if (!h.banked() || h.low - y < 6) {
				return;
			}
			int len = h.low - y;
			d.post(x, y, z, len, pane);
			int beads = d.range(1, 3);
			for (int i = 0; i < beads; i++) {
				d.blob(x, y + d.range(2, Math.max(3, len - 2)), z, 1.1, 1.5, 1.1, 0.0, false, glass);
			}
		}

		/** One drop held in the air, with a point on top where it was falling from and a thread up to the cloud. */
		private void drop(Dresser d, int x, int y, int z, Here h) {
			double r = d.range(1.6, 3.2);
			int at = y + d.range(8, 36);
			d.blob(x, at, z, r, r * 1.25, r, 0.05, false, held);
			int top = at + (int) Math.ceil(r * 1.25);
			d.spike(x, top, z, r * 0.55, d.range(4, 8), 0, 0, held);
			if (h.banked() && h.low - top - 8 > 2) {
				d.post(x, top + 8, z, h.low - top - 8, pane);
			}
		}

		/** The moment a drop hit: a ring of spikes thrown outward round a flat pool and the drop that rose back out of it. */
		private void crown(Dresser d, int x, int y, int z) {
			d.disc(x, y - 1, z, 3.2, false, held);
			for (int i = 0; i < 9; i++) {
				double a = i * Math.PI * 2 / 9 + d.range(-0.2, 0.2);
				d.spike((int) Math.round(x + Math.cos(a) * 3.4), y, (int) Math.round(z + Math.sin(a) * 3.4), 0.7, d.range(3, 6), Math.cos(a) * 1.6, Math.sin(a) * 1.6, held);
			}
			d.blob(x, y + d.range(5, 9), z, 0.9, 1.2, 0.9, 0.0, false, held);
		}

		/** Something the wind was carrying, still in the air, with a streak of dust behind it. */
		private void wreck(Dresser d, int x, int y, int z) {
			int at = y + d.range(4, 26);
			double tx = -wx, tz = -wz;
			switch (d.random.nextInt(5)) {
				case 0 -> {
					// A length of roof, tilted.
					d.blob(x, at, z, 3.2, 1.1, 2.2, 0.35, false, planks);
					d.blob(x, at + 1, z, 2.4, 0.5, 1.6, 0.4, false, slab);
					d.beam(x - 4, at - 1, z - 2, x + 4, at + 2, z + 2, 0.6, 0.6, log);
				}
				case 1 -> {
					// A wall of laundry caught flat.
					for (int i = 0; i < 5; i++) {
						for (int j = 0; j < 3; j++) {
							d.set((int) Math.round(x + i * wz + j * wx * 0.6), at + (int) Math.round(Math.sin(i * 0.9)), (int) Math.round(z - i * wx + j * wz * 0.6), (i + j) % 4 == 0 ? grey : wool);
						}
					}
				}
				case 2 -> {
					// Crates, mid-tumble.
					for (int i = 0; i < 4; i++) {
						d.set(x + d.range(-2, 2), at + d.range(-2, 2), z + d.range(-2, 2), i == 0 ? planks : barrel);
					}
				}
				case 3 -> {
					// A tree that was lifted out whole.
					d.beam(x, at, z, x + wx * 6, at + 2, z + wz * 6, 0.9, 0.5, log);
					d.blob(x + wx * 6, at + 2, z + wz * 6, 3.0, 2.2, 3.0, 0.45, false, leaves);
				}
				default -> {
					// A boulder that was a hill's roof.
					d.blob(x, at, z, 2.6, 2.0, 2.4, 0.3, false, slate);
				}
			}
			for (int i = 1; i <= 6; i++) {
				d.set((int) Math.round(x + tx * i * 1.4), at + (int) Math.round(i * 0.15), (int) Math.round(z + tz * i * 1.4), dust);
			}
		}

		private void ground(Dresser d, double times, int kind, Dresser.Spot spot) {
			int count = (int) times + (d.random.nextDouble() < times - (int) times ? 1 : 0);
			for (int i = 0; i < count; i++) {
				int x = d.x0 + d.random.nextInt(16), z = d.z0 + d.random.nextInt(16);
				if (kind >= 0 && biome(x, z) != kind) {
					continue;
				}
				spot.at(x, surface(x, z) + 1, z);
			}
		}

		private void roof(Dresser d, double times, Dresser.Spot spot) {
			int count = (int) times + (d.random.nextDouble() < times - (int) times ? 1 : 0);
			for (int i = 0; i < count; i++) {
				int x = d.x0 + d.random.nextInt(16), z = d.z0 + d.random.nextInt(16);
				Here h = new Here(x, z);
				if (h.banked()) {
					spot.at(x, h.high + 1, z);
				}
			}
		}

		/** A stair some watcher built to see over the top: a thread of light with the steps wound round it, a block up at every step. */
		private void stair(Dresser d, int mx, int mz) {
			Here h = new Here(mx, mz);
			int y0 = h.top() + 1;
			if (!h.banked() || h.low - y0 < 8 || h.kind == 2) {
				return;
			}
			int n = h.high - y0 + 1;
			d.disc(mx, y0 - 1, mz, 6.4, false, slate);
			for (int pass = 0; pass < 2; pass++) {
				for (int i = 0; i < n; i++) {
					double ang = i * Math.PI / 6;
					int sy = y0 + i;
					for (int ox = -6; ox <= 6; ox++) {
						for (int oz = -6; oz <= 6; oz++) {
							double r = Math.hypot(ox, oz);
							if (r < 2.4 || r > 5.2 || Math.abs(Math.IEEEremainder(Math.atan2(oz, ox) - ang, Math.PI * 2)) > Math.PI / 12 * 1.2) {
								continue;
							}
							if (pass == 0) {
								for (int up = 1; up <= 3; up++) {
									d.set(mx + ox, sy + up, mz + oz, air);
								}
							} else {
								d.set(mx + ox, sy, mz + oz, cloud);
							}
						}
					}
					if (pass == 1 && i % 6 == 3) {
						d.set((int) Math.round(mx + Math.cos(ang) * 5.4), sy + 1, (int) Math.round(mz + Math.sin(ang) * 5.4), lantern);
					}
				}
			}
			d.post(mx, y0, mz, n + 7, rod);
			d.set(mx, y0 + n + 7, mz, lightning);
		}

		@Override
		public void dress(Dresser d) {
			// Everywhere under a bank: the rain that stopped.
			ground(d, 3.5, -1, (x, y, z) -> thread(d, x, y, z, new Here(x, z)));
			// Grove: lightning that stood up where it struck.
			ground(d, 0.8, 0, (x, y, z) -> strike(d, x, y, z, new Here(x, z)));
			ground(d, 9, 0, (x, y, z) -> d.spike(x, y - 1, z, 0.7, d.range(2, 5), d.range(-1.0, 1.0), d.range(-1.0, 1.0), bolt));
			// Moor: strings of beads, drops caught on the way down and the crowns they made.
			ground(d, 14, 1, (x, y, z) -> thread(d, x, y, z, new Here(x, z)));
			ground(d, 2.2, 1, (x, y, z) -> drop(d, x, y, z, new Here(x, z)));
			ground(d, 0.7, 1, (x, y, z) -> crown(d, x, y, z));
			ground(d, 4, 1, (x, y, z) -> d.patch(x, y, z, 5, 6, glass));
			// Thunderheads: the big cloud's own ground, in lumps and the tall columns that carry its anvil.
			roof(d, 0.5, (x, y, z) -> {
				for (int i = 0; i < 3; i++) {
					d.blob(x + d.range(-3, 3), y + d.range(0, 2), z + d.range(-3, 3), d.range(3.0, 6.0), d.range(2.0, 3.5), d.range(3.0, 6.0), 0.3, true, cloud);
				}
			});
			roof(d, 0.22, (x, y, z) -> {
				int ht = d.range(12, 26);
				d.post(x, y, z, ht, cloud);
				d.disc(x, y + ht, z, 6.5, false, cloud);
				d.disc(x, y + ht + 1, z, 4.5, false, cloud);
				d.disc(x, y + ht - 1, z, 3.6, false, cloud);
			});
			roof(d, 0.3, (x, y, z) -> fork(d, x, y - 1, z, d.range(-1.0, 1.0), d.range(-1.0, 1.0), 6, 1.2, 1, y + d.range(14, 26)));
			roof(d, 1.4, (x, y, z) -> d.patch(x, y, z, 4, 6, hail));
			// Windwrack: what the wind was carrying when it stopped.
			ground(d, 3.6, 3, (x, y, z) -> wreck(d, x, y, z));
			ground(d, 8, 3, (x, y, z) -> d.patch(x, y, z, 4, 3, tea));
			// A stair up to the cloud country, one to a cell of about 170 blocks.
			Noise.Cell pick = Noise.cell(seed ^ 61, d.x0 + 8, d.z0 + 8, 170);
			int mx = (int) Math.round(pick.x()), mz = (int) Math.round(pick.z());
			if (pick.roll(1) < 0.85 && mx >= d.x0 && mx < d.x0 + 16 && mz >= d.z0 && mz < d.z0 + 16) {
				stair(d, mx, mz);
			}
		}
	}

	@Override
	protected void content(Kit kit) {
		acts = kit.acts();
		Acts act = acts;
		kit.block("storm_slate", "Storm Slate", 1.6, 0, "Dark rock that is still wet. It was raining on it when it stopped.");
		kit.block("cloud_bank", "Cloud Bank", 0.6, 0, "Cloud with a floor in it. It holds you up out of politeness.");
		kit.block("bolt_glass", "Bolt Glass", 1.2, 9, "Lightning, held. It is warm to the touch and very slightly faster than you expect.");
		kit.block("held_water", "Held Water", 0.8, 3, "A drop that has not finished falling. You can stand on it.");
		kit.ore("stillwater", "Stillwater", 0, -30, 90, 0, Items.PRISMARINE_CRYSTALS, "Water that was held in the air and came down as a pebble. It is cold and it does not drip.");
		kit.ore("fulgurite", "Fulgurite", 1, -40, 90, 2, Items.GOLD_NUGGET, "Sand the bolt went through on its way. It kept the shape of the way out.");
		kit.ore("thunderhead", "Thunderhead", 2, 70, 230, 0, Items.PHANTOM_MEMBRANE, "A knot in the cloud with some weight to it. Hold it up and it holds you back.");
		kit.ore("pausestone", "Pausestone", 3, -64, 30, 1, Items.AMETHYST_SHARD, "Heavy for its size and always about to move.");
		kit.part("unlanded_bolt", "Unlanded Bolt", Items.END_ROD, "The tip of a bolt that never came down. Hold it and your hair stands up and stays that way.");

		kit.armour("stormhold", "Stormhold", new String[] {"Anvil Cowl", "Mantle of Held Rain", "Calm Greaves", "Dry Boots"}, 0x4A5278, 1.1,
				"Cloud on the shoulders and a cape of rain that stopped. It is dry under there.", DEFENSE, 30, HEALTH, 30)
			.two("Still Air. +25 Defense and +20 Health.", DEFENSE, 25, HEALTH, 20)
			.four("Held Fall: you float down from any height. Landing from ten blocks or more stops everything within seven blocks for two seconds and when it lets go it takes 220. After a second of standing still you have 70 more Defense.", STRENGTH, 30)
			.always(player -> {
				Vec3 was = RESTED.put(player.getUUID(), player.position());
				if (was != null && was.distanceToSqr(player.position()) < 0.04) {
					act.buff(player, "stormhold_rest", 2, DEFENSE, 70);
					Sfx.burst(player.level(), player.position().add(0, 1, 0), ParticleTypes.SNOWFLAKE, 3, 0.02);
				}
			})
			.on(1, Kit.onHurt("Rain Hangs", 12, "When something hits you the rain round you stops and an enemy that is touching you is held for a second.", (player, attacker) -> {
				if (Gear.setForm(player, "stormhold") > 0 && attacker != null) {
					stop(player, attacker, 20, null, 0);
				}
			})).winged().make();

		kit.gear("lull_blade", "Lull Blade", ItemKind.SWORD, true, "A long grey blade with a single drop hanging a hand's width past the tip. It has been about to fall since it was made.",
			List.of(Kit.click("Hold the Moment", 60, 10, "Everything within eight blocks stops where it stands for three seconds. When it is let go it takes 150 and is thrown clear.", player -> {
				ServerLevel level = player.level();
				Vec3 at = player.position();
				Gear.nearby(level, at, 8, Gear.enemies(player)).forEach(each -> stop(player, each, 60, null, 150));
				Telegraph.ring(level, at, 0.5, 8, 60, HOLD);
				Sfx.circle(level, at.add(0, 0.3, 0), 8, ParticleTypes.SNOWFLAKE, 48);
				Acts.sound(player, "block.beacon.deactivate", 1.2, 1.4);
			}), Kit.onHit("Remembered", 0, "Each hit this blade lands on something that is stopped is kept. All of it lands when it is let go, 120 a hit.", (player, target) -> remember(target, 120))),
			DAMAGE, 205, STRENGTH, 85, CRIT_DAMAGE, 50, INTELLIGENCE, 30);
		kit.gear("thread_lance", "Thread Lance", ItemKind.SPEAR, false, "The point is glass and the shaft has a line along it with beads on. The line goes a long way past the point.",
			List.of(Kit.click("Stand the Thread", 55, 8, "A thread of rain 18 blocks long is laid in front of you. Everything on it is cut for 260 and caught for two seconds, then pulled along it to the far end.", player -> {
				ServerLevel level = player.level();
				Vec3 eye = player.getEyePosition().add(0, -0.4, 0), look = player.getLookAngle(), end = eye.add(look.scale(18));
				Gear.along(player, eye, end, 1.2).forEach(each -> {
					act.strike(player, each, 260);
					stop(player, each, 40, end, 0);
				});
				Beam.fire(level, eye, end, new Beam.Options(0xBFE8FF, 0.15f, 20, true));
				for (int i = 1; i <= 6; i++) {
					Sfx.burst(level, eye.add(look.scale(i * 3)), ParticleTypes.END_ROD, 2, 0.01);
				}
				Acts.sound(player, "block.amethyst_block.chime", 1, 1.6);
			})), DAMAGE, 178, STRENGTH, 85, SPEED, 10);
		kit.gear("hung_bow", "Hung Bow", ItemKind.BOW, false, "It does not shoot so much as put arrows where they are going to be and wait.",
			List.of(Kit.onHit("Held Arrows", 0, "An arrow that lands stays in the air at the spot, hung. The fifth within six seconds lets them all go at once for 600.", (player, target) -> {
				long now = Tasks.tick();
				ARROWS.values().removeIf(each -> each[1] < now);
				long[] stuck = ARROWS.computeIfAbsent(target, key -> new long[2]);
				stuck[0]++;
				stuck[1] = now + 120;
				Sfx.burst(player.level(), target.getBoundingBox().getCenter(), ParticleTypes.CRIT, 4, 0.2);
				if (stuck[0] >= 5) {
					ARROWS.remove(target);
					act.strike(player, target, 600);
					Sfx.burst(player.level(), target.getBoundingBox().getCenter(), ParticleTypes.ELECTRIC_SPARK, 24, 0.5);
					Acts.sound(player, "entity.arrow.hit_player", 1.2, 0.6);
				} else {
					Acts.sound(player, "block.note_block.chime", 0.8, 1.0 + stuck[0] * 0.15);
				}
			})), DAMAGE, 172, STRENGTH, 75, CRIT_CHANCE, 12);
		kit.gear("hail_maul", "Hail Maul", ItemKind.MACE, false, "A lump of hail on a handle. It has not melted. It has stopped everything near it from doing much else either.",
			List.of(Kit.click("Hang Time", 55, 9, "Slams the ground five blocks round for 220. Everything caught is thrown up and hangs at the top for two and a half seconds, then drops for 380. Arrows and bolts that are not yours within twelve blocks hang too and go back where they came from.", player -> {
				Vec3 at = player.position().add(com.civilcraft.slayer.Kit.flat(player.getLookAngle()).scale(2.5));
				ServerLevel level = player.level();
				act.blast(player, at, ICE, 5, 10, 220, hit -> {
					hit.forEach(each -> {
						if (!Gear.resistsControl(each)) {
							each.setDeltaMovement(0, 0.9, 0);
							each.needsSync = true;
							Tasks.later(8, () -> {
								if (each.isAlive()) {
									stop(player, each, 50, null, 380);
								}
							});
						}
					});
					Sfx.burst(level, at, ParticleTypes.SNOWFLAKE, 30, 0.3);
					Acts.sound(level, at, "block.glass.break", 1.2, 0.6);
				});
				for (Projectile shot : level.getEntitiesOfClass(Projectile.class, new AABB(player.getX() - 12, player.getY() - 6, player.getZ() - 12, player.getX() + 12, player.getY() + 8, player.getZ() + 12))) {
					if (shot.getOwner() == player || !shot.isAlive()) {
						continue;
					}
					Vec3 was = shot.getDeltaMovement();
					Tasks.Handle[] keep = new Tasks.Handle[1];
					long until = Tasks.tick() + 60;
					keep[0] = Tasks.every(2, () -> {
						if (!shot.isAlive()) {
							keep[0].cancel();
						} else if (Tasks.tick() >= until) {
							keep[0].cancel();
							net.minecraft.world.entity.Entity owner = shot.getOwner();
							Vec3 back = owner != null ? owner.getEyePosition().subtract(shot.position()).normalize().scale(Math.max(1.0, was.length())) : was.scale(-1);
							shot.setDeltaMovement(back);
							shot.needsSync = true;
						} else {
							shot.setDeltaMovement(Vec3.ZERO);
							shot.needsSync = true;
						}
					});
				}
			})), DAMAGE, 240, STRENGTH, 100, DEFENSE, 25);
		kit.gear("forecast_rod", "Forecast Rod", ItemKind.STAFF, false, "A weather vane with a bolt inside the ring where the arrow would be. It points at where something is going to be hit.",
			List.of(Kit.click("Call the Strike", 70, 12, "Marks a spot up to 30 blocks off. A bolt waits over it for ten seconds. The moment an enemy steps within three blocks it lands for 700 and cuts everything there.", player -> {
				ServerLevel level = player.level();
				Vec3 at = Acts.aim(player, 30);
				Telegraph.circle(level, at, 3, 200, BOLT);
				Tasks.Handle[] keep = new Tasks.Handle[1];
				long until = Tasks.tick() + 200;
				keep[0] = Tasks.every(4, () -> {
					Sfx.line(level, at.add(0, 22, 0), at.add(0, 2, 0), ParticleTypes.END_ROD, 3.0);
					List<LivingEntity> near = Gear.nearby(level, at, 3, Gear.enemies(player));
					if (!near.isEmpty()) {
						keep[0].cancel();
						near.forEach(each -> act.strike(player, each, 700));
						Sfx.burst(level, at.add(0, 1, 0), ParticleTypes.ELECTRIC_SPARK, 40, 0.8);
						Sfx.line(level, at.add(0, 30, 0), at, ParticleTypes.ELECTRIC_SPARK, 0.5);
						Acts.sound(level, at, "entity.lightning_bolt.impact", 1.5, 1.0);
					} else if (Tasks.tick() >= until) {
						keep[0].cancel();
						Sfx.burst(level, at.add(0, 3, 0), ParticleTypes.CLOUD, 12, 0.1);
					}
				});
				Acts.sound(player, "block.respawn_anchor.charge", 1, 1.4);
			})), DAMAGE, 84, INTELLIGENCE, 224);

		kit.tool(ItemKind.PICKAXE, "waiting_pick", "Waiting Pick", "It has been in the same swing for a long time. The rock does not mind.",
			Kit.click("Keep the Seam", 30, 25, "The eight nearest ores of this world within sixteen blocks are marked with a light that hangs where they are for twenty seconds.", player -> {
				ServerLevel level = player.level();
				Set<net.minecraft.world.level.block.Block> ores = new HashSet<>();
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
					Tasks.Handle[] keep = new Tasks.Handle[1];
					long until = Tasks.tick() + 400;
					keep[0] = Tasks.every(10, () -> {
						if (Tasks.tick() >= until) {
							keep[0].cancel();
						} else {
							Sfx.burst(level, centre, ParticleTypes.END_ROD, 2, 0.02);
						}
					});
				}
				Acts.sound(player, "block.amethyst_block.chime", 1, 0.8);
			}));
		kit.tool(ItemKind.TOOL_AXE, "hail_axe", "Hail Axe", "Fells things the way hail does: all at once and with no ill will.", null, STRENGTH, 12);
		kit.tool(ItemKind.SHOVEL, "drip_spade", "Drip Spade", "Turns the ground over without making it any wetter.", null, DEFENSE, 14);
		kit.tool(ItemKind.HOE, "dry_hoe", "Dry Hoe", "Nothing here has been watered in years. It is all very well kept.", null, HEALTH, 22);
		kit.tool(ItemKind.FISHING_ROD, "tether_rod", "Tether Rod", "The line is a thread of rain. What bites has been waiting to for some time.", null, INTELLIGENCE, 20);

		kit.charm("held_cup", "Held Cup", Items.GLASS_BOTTLE, "The tea is out of the cup and stays out. Nobody has spilled any.",
			"Stand still for two seconds and you have 70 more Defense and mend 1% of your health every second after.", player -> {
				Vec3 was = SEEN.put(player.getUUID(), player.position());
				int still = was != null && was.distanceToSqr(player.position()) < 0.02 ? STILL.merge(player.getUUID(), 1, Integer::sum) : 0;
				if (still == 0) {
					STILL.remove(player.getUUID());
				}
				if (still >= 4) {
					act.buff(player, "held_cup", 1.5, DEFENSE, 70);
					Acts.heal(player, 0.005);
				}
			}, HEALTH, 30, DEFENSE, 10);
		kit.charm("spare_second", "Spare Second", Items.CLOCK, "Somebody kept a second back in case. It is a good one.",
			"Below a third of your health, once every 30 seconds, you take back 35% of your health and everything within four blocks stops for a second and a half.", player -> {
				long now = Tasks.tick();
				if (Vitals.hp(player) < Vitals.maxHp(player) * 0.33 && SPARED.getOrDefault(player.getUUID(), 0L) <= now) {
					SPARED.put(player.getUUID(), now + 600);
					Acts.heal(player, 0.35);
					Gear.nearby(player.level(), player.position(), 4, Gear.enemies(player)).forEach(each -> stop(player, each, 30, null, 0));
					Sfx.circle(player.level(), player.position().add(0, 0.3, 0), 4, ParticleTypes.SNOWFLAKE, 24);
					Acts.sound(player, "block.beacon.deactivate", 1.2, 1.8);
				}
			}, HEALTH, 40, STRENGTH, 15);
		kit.food("held_tea", "Held Tea", Items.HONEY_BOTTLE, "It came down out of the air in one piece and is still hot. Nobody asked how.", "Drink",
			"Heals 25% of your health and gives 60 more Defense and 100 more Health for 30 seconds.", 30, player -> {
				Acts.heal(player, 0.25);
				act.buff(player, "held_tea", 30, DEFENSE, 60, HEALTH, 100);
			}, "minecraft:glass_bottle", 1, "minecraft:fern", 2);
		kit.food("soft_hail", "Soft Hail", Items.SNOWBALL, "A stone of hail that was never allowed to land. It has gone soft from being looked at.", "Eat",
			"Gives 30 more Speed and 40 more Strength for 20 seconds.", 20, player -> act.buff(player, "soft_hail", 20, SPEED, 30, STRENGTH, 40), "minecraft:snowball", 3, "minecraft:sugar", 1);
		kit.odd("held_gust", "Held Gust", Items.WIND_CHARGE, "A breath somebody kept in a jar for after. It is after.",
			Kit.click("Let Go", 0, 30, "The gust is let out under your feet and throws you about twenty blocks up. You come down slowly and nothing hurts.", player -> {
				Acts.leap(player, 0.3, 2.1);
				Acts.effect(player, MobEffects.SLOW_FALLING, 8, 1);
				Sfx.burst(player.level(), player.position(), ParticleTypes.CLOUD, 30, 0.3);
				Acts.sound(player, "entity.breeze.wind_burst", 1.2, 1.2);
			}));

		creatures(kit);
		site("stoppedstorm_weather_post", "The Weather Post", 4, "stoppedstorm_camper", "stoppedstorm_camper", "stoppedstorm_dripper");
		site("stoppedstorm_market", "The Umbrella Market", 3, "stoppedstorm_dripper", "stoppedstorm_camper", "stoppedstorm_dripper");
		site("stoppedstorm_mess", "The Mess Tent", 3, "stoppedstorm_camper", "stoppedstorm_camper", "stoppedstorm_camper");
		kit.loot("stoppedstorm_weather_post", Loot.drop("minecraft:paper", 3, 8, 0.7), Loot.drop("minecraft:copper_ingot", 2, 6, 0.6), Loot.rare("spare_second", 0.02));
		kit.loot("stoppedstorm_market", Loot.drop("minecraft:string", 3, 9, 0.7), Loot.drop("soft_hail", 1, 3, 0.6), Loot.rare("held_cup", 0.02));
		kit.loot("stoppedstorm_mess", Loot.drop("minecraft:iron_ingot", 3, 8, 0.6), Loot.drop("held_tea", 1, 3, 0.7), Loot.rare("held_gust", 0.01));
		kit.loot("stoppedstorm_tunnel_camp", Loot.drop("minecraft:gold_ingot", 4, 12, 0.6), Loot.drop("held_tea", 2, 4, 0.8));
	}

	private void creatures(Kit kit) {
		camper = kit.creature(MobType.define("stoppedstorm_camper", EntityTypes.ZOMBIE).name("Camper").hp(30).speed(1.1).every(10, mob -> {
			// It was caught mid-step and has only ever moved when somebody else did.
			if (mob.getTarget() instanceof ServerPlayer player) {
				Vec3 was = SEEN.put(mob.getUUID(), player.position());
				if (was != null && was.distanceToSqr(player.position()) < 0.02) {
					Acts.effect(mob, MobEffects.SLOWNESS, 1, 7);
				}
			}
		}), Look.suit("stoppedstorm_camper").withHead());
		dripper = kit.creature(MobType.define("stoppedstorm_dripper", EntityTypes.SKELETON).name("Dripper").hp(24).equip(EquipmentSlot.MAINHAND, "minecraft:bow").every(60, mob -> {
			// It hangs a drop over whoever it is looking at and lets it go a second later.
			if (mob.getTarget() instanceof ServerPlayer player && player.distanceToSqr(mob) < 576) {
				Vec3 at = player.position();
				ServerLevel level = (ServerLevel) mob.level();
				Telegraph.circle(level, at, 2.4, 30, ICE).onFire(() -> {
					if (player.isAlive() && player.position().distanceTo(at) < 2.6) {
						Damage.deal(player, mob, Hit.mob(Vitals.maxHp(player) * 0.1).knockback(0));
					}
					Sfx.burst(level, at.add(0, 0.5, 0), ParticleTypes.SPLASH, 20, 0.2);
				});
				Sfx.burst(level, at.add(0, 5, 0), ParticleTypes.FALLING_WATER, 8, 0.02);
				Acts.sound(mob, "block.pointed_dripstone.drip_water", 1.2, 0.7);
			}
		}), Look.suit("stoppedstorm_dripper").withHead());
		MobType forecaster = kit.creature(MobType.define("stoppedstorm_forecaster", EntityTypes.VINDICATOR).name("Forecaster").hp(46).speed(1.1).scale(1.15)
			.equip(EquipmentSlot.MAINHAND, "minecraft:iron_axe").every(30, mob -> {
				// It says where you will be in a second and a half and puts the weather there.
				if (mob.getTarget() instanceof ServerPlayer player && player.distanceToSqr(mob) < 900) {
					Vec3 was = SEEN.put(mob.getUUID(), player.position());
					Vec3 gone = was == null ? Vec3.ZERO : player.position().subtract(was);
					if (gone.length() > 14) {
						gone = gone.normalize().scale(14);
					}
					Vec3 at = player.position().add(gone.x, 0, gone.z);
					ServerLevel level = (ServerLevel) mob.level();
					Telegraph.circle(level, at, 2.6, 30, BOLT).onFire(() -> {
						if (player.isAlive() && player.position().distanceTo(at) < 2.8) {
							Damage.deal(player, mob, Hit.mob(Vitals.maxHp(player) * 0.14).knockback(0));
						}
						Sfx.burst(level, at.add(0, 1, 0), ParticleTypes.ELECTRIC_SPARK, 24, 0.4);
					});
					Acts.sound(mob, "block.respawn_anchor.charge", 1.2, 1.6);
				}
			}), Look.suit("stoppedstorm_forecaster").withHead());
		local(camper, 6);
		local(dripper, 4);
		hunter(forecaster);
		body = kit.creature(CopyBoss.body("stoppedstorm_last_bolt", "The Last Bolt", EntityTypes.ZOMBIE, 2.8), null);
	}

	@Override
	public CopyBoss boss(ServerLevel level, Vec3 centre, int participants) {
		return new LastBolt(this, level, centre, participants);
	}

	/**
	 * The Last Bolt: the lightning that has not landed yet. It stands over the camp with its point a few blocks above the stove. It
	 * strews hail that hangs for two seconds and lands all together, leaves a trail of strikes a step behind whoever runs, forks
	 * down the arena in lanes, holds whoever stands in a ring and lets them go at once, and in the second half settles on everyone
	 * with a column of light.
	 */
	private static final class LastBolt extends CopyBoss {
		LastBolt(Copy copy, ServerLevel level, Vec3 centre, int participants) {
			super(copy, body, level, centre, participants, rare("spare_second", 0.08), rare("held_gust", 0.04));
			basicAttack(pct(11), 1.6);
			move(hangingHail(), 2.0, 12);
			move(whereYouWere(), 1.2, 11);
			move(fork(), 1.6, 10);
			move(letGo(), 1.8, 14);
			move(circles("Afterglow", BOLT, 3.0, 17, Blk.of("cc:bolt_glass"), target -> {
				Vec3 way = com.civilcraft.slayer.Kit.flat(target.position().subtract(boss().position()));
				List<Vec3> spots = new ArrayList<>();
				for (int k = 1; k <= 4; k++) {
					spots.add(boss().position().add(way.scale(5.5 * k)));
				}
				return spots;
			}), 1.4, 9);
			move(lastStrike().fromPhase(2), 2.0, 20);
			phase(0.6, () -> {
				say("&7The rain over the arena stops again. It had started.");
				call(dripper, 2, 9);
			});
			phase(0.3, () -> {
				say("&eEverything holds its breath. Only the light is still moving.");
				call(camper, 3, 9);
			});
		}

		/** Nine drops are hung over the floor and one over each person, and they all come down on the same tick. */
		private Move hangingHail() {
			return Move.of("Hanging Hail", (fight, target, windup) -> {
				Vec3 mid = centre();
				List<Vec3> spots = new ArrayList<>(everyone());
				for (int i = 0; i < 9; i++) {
					double a = boss().getRandom().nextDouble() * Math.PI * 2, r = 4 + boss().getRandom().nextDouble() * 17;
					spots.add(mid.add(Math.cos(a) * r, 0, Math.sin(a) * r));
				}
				for (Vec3 at : spots) {
					Telegraph mark = Telegraph.circle(level(), at, 3.2, windup, ICE);
					fight.mark(mark, () -> {
						fight.hit(mark, pct(19), 0.6, at);
						Sfx.burst(level(), at.add(0, 0.5, 0), ParticleTypes.SNOWFLAKE, 24, 0.3);
						Acts.sound(boss(), "block.glass.break", 1.5, 0.8);
					});
					for (int t = 0; t < windup; t += 6) {
						fight.after(t, () -> Sfx.burst(level(), at.add(0, 5, 0), ParticleTypes.SNOWFLAKE, 3, 0.02));
					}
				}
			});
		}

		/** A strike is put down where everyone is, again and again, and each lands a moment after they have left. */
		private Move whereYouWere() {
			return Move.of("Where You Were", (fight, target, windup) -> {
				for (int k = 0; k < 6; k++) {
					fight.after(k * 8, () -> {
						for (Vec3 at : everyone()) {
							Telegraph mark = Telegraph.circle(level(), at, 2.6, 26, BOLT);
							fight.mark(mark, () -> {
								fight.hit(mark, pct(11), 0.5, at);
								Sfx.burst(level(), at.add(0, 1, 0), ParticleTypes.ELECTRIC_SPARK, 14, 0.3);
								Acts.sound(boss(), "entity.lightning_bolt.impact", 1.0, 1.4);
							});
						}
					});
				}
			});
		}

		/** The bolt forks: a lane to each person, and two more that branch off half way along it. */
		private Move fork() {
			return lanes("Fork", BOLT, 2.4, 18, target -> {
				List<Vec3> ends = new ArrayList<>();
				Vec3 at = boss().position();
				for (Vec3 each : everyone()) {
					Vec3 way = com.civilcraft.slayer.Kit.flat(each.subtract(at)), side = new Vec3(-way.z, 0, way.x), half = at.add(way.scale(14));
					ends.add(at);
					ends.add(at.add(way.scale(30)));
					ends.add(half);
					ends.add(half.add(way.scale(10)).add(side.scale(10)));
					ends.add(half);
					ends.add(half.add(way.scale(10)).subtract(side.scale(10)));
				}
				return ends;
			});
		}

		/** Anyone in the ring is stopped where they stand for a second and a half and then thrown, with a circle of light at their feet. */
		private Move letGo() {
			return Move.of("Let Go", (fight, target, windup) -> {
				Vec3 at = boss().position();
				Telegraph mark = Telegraph.ring(level(), at, 7, 26, windup, HOLD);
				Acts.sound(boss(), "block.beacon.deactivate", 2, 0.7);
				fight.mark(mark, () -> {
					for (ServerPlayer player : fight.present()) {
						double d = Math.hypot(player.getX() - at.x, player.getZ() - at.z);
						if (d < 7 || d > 26) {
							continue;
						}
						Acts.effect(player, MobEffects.SLOWNESS, 1.5, 7);
						Vec3 spot = player.position();
						Telegraph drop = Telegraph.circle(level(), spot, 3.5, 30, BOLT);
						fight.mark(drop, () -> {
							fight.hit(drop, pct(26), 0.0, spot);
							Sfx.burst(level(), spot.add(0, 1, 0), ParticleTypes.ELECTRIC_SPARK, 30, 0.5);
							Vec3 away = com.civilcraft.slayer.Kit.flat(player.position().subtract(at));
							player.setDeltaMovement(away.x * 1.4, 0.5, away.z * 1.4);
							player.connection.send(new net.minecraft.network.protocol.game.ClientboundSetEntityMotionPacket(player));
						});
					}
					Sfx.circle(level(), at.add(0, 0.4, 0), 7, ParticleTypes.SNOWFLAKE, 40);
				});
			});
		}

		/** The bolt it has been holding comes down: one column of light on every person and the middle of the floor. */
		private Move lastStrike() {
			return circles("The Last Strike", BOLT, 5.0, 36, Blk.of("cc:bolt_glass"), target -> {
				List<Vec3> spots = new ArrayList<>(everyone());
				spots.add(centre());
				return spots;
			});
		}

		/**
		 * A branching bolt about seven blocks tall, every piece drawn at full brightness so it is the one thing in a dark place that can
		 * be seen from across it, and a grid of light over the arena so the marks on the floor can be read.
		 */
		@Override
		protected void dress() {
			hideBody(boss());
			BlockState core = Blk.of("sea_lantern"), white = Blk.of("white_concrete"), warm = Blk.of("glowstone");
			Lit bolt = new Lit(boss());
			double[][] trunk = {{0, 0, 0}, {0.5, 1.4, 0.2}, {-0.6, 2.7, -0.2}, {0.7, 4.0, 0.2}, {-0.4, 5.3, -0.1}, {0.2, 6.9, 0}};
			for (int i = 1; i < trunk.length; i++) {
				bolt.bar(white, trunk[i - 1], trunk[i], 0.95f);
				bolt.bar(core, trunk[i - 1], trunk[i], 0.5f);
			}
			// Branches leave the trunk in every direction, so it reads as forked from the front, the side and the back.
			double[][][] forks = {
				{trunk[1], {2.0, 2.3, 0.9}, {2.9, 3.7, 1.2}}, {trunk[1], {-0.8, 2.2, -1.5}, {-1.2, 3.1, -2.6}},
				{trunk[2], {-2.1, 3.5, 0.5}, {-2.8, 4.9, 0.9}}, {trunk[2], {0.9, 3.4, 1.7}, {1.2, 4.4, 2.8}},
				{trunk[3], {1.9, 4.9, -0.8}, {2.5, 6.1, -1.4}}, {trunk[3], {-0.6, 4.9, 1.4}},
				{trunk[4], {-1.5, 6.2, 0.4}, {-2.1, 7.0, 0.5}}, {trunk[4], {1.0, 6.3, -1.0}}};
			for (double[][] fork : forks) {
				for (int i = 1; i < fork.length; i++) {
					bolt.bar(white, fork[i - 1], fork[i], 0.6f);
					bolt.bar(core, fork[i - 1], fork[i], 0.3f);
				}
				bolt.bar(warm, fork[fork.length - 1], new double[] {fork[fork.length - 1][0] * 1.12, fork[fork.length - 1][1] + 0.5, fork[fork.length - 1][2] * 1.12}, 0.34f);
			}
			bolt.start();
			onCleanup(bolt::stop);
			light();
		}

		/** Light blocks over the arena in a grid, so nowhere in it is darker than a torch's edge. They go back to air when the fight ends. */
		private void light() {
			BlockState lamp = Blk.of("light[level=15]");
			Map<BlockPos, BlockState> put = new HashMap<>();
			for (int dx = -30; dx <= 30; dx += 10) {
				for (int dz = -30; dz <= 30; dz += 10) {
					BlockPos.MutableBlockPos at = new BlockPos.MutableBlockPos(Math.floor(centre().x) + dx, Math.floor(centre().y) + 2, Math.floor(centre().z) + dz);
					for (int up = 0; up < 8; up++, at.move(0, 1, 0)) {
						if (level().isLoaded(at) && Blk.isAir(level().getBlockState(at))) {
							put.put(at.immutable(), level().getBlockState(at));
							level().setBlock(at, lamp, 2);
							break;
						}
					}
				}
			}
			onCleanup(() -> put.forEach((pos, was) -> {
				if (level().getBlockState(pos).getBlock() == lamp.getBlock()) {
					level().setBlock(pos, was, 2);
				}
			}));
		}
	}

	/** Display bars worn by a boss at full brightness, tilted and turned with it. {@link Body} cannot light its parts, and these have to show in the dark. */
	private static final class Lit {
		private record Part(DisplayElement element, double right, double up, double forward, float thick, float length, float spin, float tilt) {
		}

		private final Mob boss;
		private final Scene scene;
		private final List<Part> parts = new ArrayList<>();
		private float lastYaw = Float.NaN;

		Lit(Mob boss) {
			this.boss = boss;
			this.scene = Scene.on(boss).budget(SceneVfx.Kind.ESSENTIAL, 40);
		}

		/** A square bar from one point to another, each as right, up and forward in blocks from the boss's feet. */
		void bar(BlockState state, double[] from, double[] to, float thick) {
			// A part's own x axis is the boss's left, which is why right is flipped for the lean.
			double right = to[0] - from[0], up = to[1] - from[1], forward = to[2] - from[2], flat = Math.hypot(right, forward);
			float spin = flat < 1e-6 ? 0 : (float) Math.toDegrees(-Math.atan2(forward, -right));
			float tilt = (float) -Math.toDegrees(Math.atan2(flat, up));
			parts.add(new Part(scene.add(Displays.fullBright(Displays.block(state, Xf.identity().scale(0.01f)))), (from[0] + to[0]) / 2, (from[1] + to[1]) / 2, (from[2] + to[2]) / 2,
				thick, (float) Math.sqrt(flat * flat + up * up), spin, tilt));
		}

		void start() {
			place(boss.yBodyRot, 0);
			scene.every(2, () -> {
				if (Math.abs(Mth.wrapDegrees(boss.yBodyRot - lastYaw)) > 3) {
					place(boss.yBodyRot, 2);
				}
			});
			scene.start();
		}

		void stop() {
			scene.stop();
		}

		private void place(float yaw, int ticks) {
			lastYaw = yaw;
			double sin = Math.sin(Math.toRadians(yaw)), cos = Math.cos(Math.toRadians(yaw));
			for (Part p : parts) {
				Xf xf = Xf.at(p.right() * -cos + p.forward() * -sin, p.up(), p.right() * -sin + p.forward() * cos).rotY(-yaw + p.spin()).rotZ(p.tilt())
					.scale(p.thick(), p.length(), p.thick()).centered();
				if (ticks > 0) {
					scene.tween(p.element(), xf, ticks);
				} else {
					p.element().setTransformation(xf.build());
				}
			}
		}
	}
}
