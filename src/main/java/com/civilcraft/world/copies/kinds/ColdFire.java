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
import java.util.List;
import java.util.Map;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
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

/**
 * Copy 52, Cold Fire. Hot and cold changed places and nobody told the stove crew. Blue fire gives off cold and freezes whoever stands
 * in it, ice is hot to stand on, and both are cured by the other: a person with white fingers warms them at the ice and a person who
 * is scalded cools down at the fire. The ground is four kinds of it: low black dunes split by fissures of blue fire, a burnt forest
 * standing in snow, ridges of flames that froze upright into glass and terraced glaciers with steam standing off them.
 */
public final class ColdFire extends Copy {
	private static final String[] PARTS = {"blue_burn", "snowchar_wood", "glass_flames", "steam_glacier"};
	private static final int BLUE = 0x58B8FF;
	private static final int AMBER = 0xFF9A48;
	private static final int CHILL = 0;
	private static final int SCALD = 1;
	private static final int WARMED = 2;
	private static final int SEEN = 3;
	private static final Map<UUID, long[]> TEMPER = new HashMap<>();
	private static final Map<LivingEntity, Long> CHILLED = new HashMap<>();
	private static final Map<LivingEntity, long[]> BITTEN = new HashMap<>();
	private static final Map<UUID, int[]> ARROWS = new HashMap<>();
	private static Block fireBlock;
	private static Block iceBlock;
	private static MobType stoker;
	private static MobType coatless;
	private static MobType body;

	public ColdFire() {
		super("52", "Cold Fire", -48, 0x58B4F0);
	}

	/** What a person is carrying: chill, scald, when they last warmed at ice and when they were last asked about. */
	private static long[] temper(ServerPlayer player) {
		return TEMPER.computeIfAbsent(player.getUUID(), key -> new long[4]);
	}

	private static void hurt(ServerPlayer player, double share) {
		if (!player.isCreative() && !player.isSpectator()) {
			Damage.deal(player, null, Hit.trueDamage(Vitals.maxHp(player) * share).knockback(0));
		}
	}

	/** Cold on somebody. Anybody who is scalded is cooled instead, since that is what cold is for here. */
	static void chill(ServerPlayer player, int amount) {
		long[] t = temper(player);
		if (t[SCALD] > 0) {
			t[SCALD] = 0;
			player.clearFire();
			t[SEEN] = player.level().getGameTime();
			Acts.heal(player, 0.06);
			Txt.actionBar(player, "&7The fire is cold. The burn goes out of your hands.");
			Sfx.burst(player.level(), player.position().add(0, 1, 0), ParticleTypes.SNOWFLAKE, 14, 0.15);
			return;
		}
		if (t[CHILL] == 0) {
			Txt.actionBar(player, "&9Your fingers are going white. Something warm would help.");
		}
		t[CHILL] = Math.min(10, t[CHILL] + amount);
	}

	/** Heat on somebody. Anybody who is chilled is warmed instead. */
	static void scald(ServerPlayer player, int amount) {
		long[] t = temper(player);
		if (t[CHILL] > 0) {
			t[CHILL] = 0;
			player.setTicksFrozen(0);
			t[WARMED] = player.level().getGameTime();
			t[SEEN] = t[WARMED];
			Acts.heal(player, 0.06);
			Txt.actionBar(player, "&7The ice is warm. Your hands come back.");
			Sfx.burst(player.level(), player.position().add(0, 1, 0), ParticleTypes.FLAME, 14, 0.1);
			return;
		}
		if (t[SCALD] == 0) {
			Txt.actionBar(player, "&6Your hands are red and nothing is on fire. Something cold would help.");
		}
		t[SCALD] = Math.min(10, t[SCALD] + amount);
	}

	private static boolean touches(ServerLevel level, BlockPos at, Block block) {
		return level.getBlockState(at).is(block);
	}

	/** Once a second: fire that is blue freezes, ice that is hot burns, and each puts out what the other did. */
	@Override
	public void breathe(ServerPlayer player, ServerLevel level) {
		if (fireBlock == null) {
			fireBlock = Blk.of("cc:blue_cinder").getBlock();
			iceBlock = Blk.of("cc:scald_ice").getBlock();
		}
		long now = level.getGameTime();
		long[] t = temper(player);
		if (now - t[SEEN] > 400) {
			t[CHILL] = 0;
			t[SCALD] = 0;
		}
		t[SEEN] = now;
		BlockPos feet = player.blockPosition();
		BlockPos under = feet.below();
		BlockPos[] around = {feet.north(), feet.south(), feet.east(), feet.west()};
		boolean fire = touches(level, feet, fireBlock) || touches(level, under, fireBlock);
		boolean standing = touches(level, feet, iceBlock) || touches(level, under, iceBlock);
		boolean nearIce = standing;
		for (BlockPos each : around) {
			fire |= touches(level, each, fireBlock);
			nearIce |= touches(level, each, iceBlock);
		}
		if (fire) {
			chill(player, 2);
		}
		if (standing) {
			scald(player, 2);
		} else if (nearIce && t[CHILL] > 0) {
			scald(player, 0);
		}
		if (t[CHILL] > 0) {
			player.setTicksFrozen((int) Math.min(140, t[CHILL] * 16));
			if (t[CHILL] >= 3) {
				Acts.effect(player, MobEffects.SLOWNESS, 2, t[CHILL] >= 6 ? 2 : 1);
			}
			if (t[CHILL] >= 6) {
				hurt(player, 0.03);
			}
			Sfx.burst(level, player.position().add(0, 1, 0), ParticleTypes.SNOWFLAKE, 3, 0.05);
			t[CHILL]--;
		}
		if (t[SCALD] > 0) {
			hurt(player, t[SCALD] >= 6 ? 0.04 : 0.02);
			Sfx.burst(level, player.position().add(0, 1, 0), ParticleTypes.SMALL_FLAME, 3, 0.05);
			t[SCALD]--;
		}
		if (player.isOnFire() && !fire && now % 20 == 0) {
			Txt.actionBar(player, "&7You are on fire. The blue kind of fire would put it out.");
		}
	}

	@Override
	public String arrival() {
		return "Reading: inverted. The fire is cold. Do not take that as a figure of speech.";
	}

	@Override
	public List<String> biomes() {
		return List.of(PARTS);
	}

	@Override
	public List<String> rock() {
		return List.of("cc:cinder_snow", "cc:scald_ice", "cc:flame_glass");
	}

	@Override
	public String bossPlace() {
		return "coldfire_stove_works";
	}

	@Override
	public Land land(long seed, Ground original) {
		return new Stoveland(seed);
	}

	/**
	 * Four kinds of ground in cells about 220 blocks across. Burns are low black dunes split by fissures of blue fire with wells that
	 * drop out of them. The wood is rolling snow with the trunks left standing. Flames are ridges with tongues of glass stood on
	 * them. Glaciers rise in terraces and are cut by crevasses, and steam stands up off them in columns.
	 */
	private static final class Stoveland extends Land {
		private static final int BASE = 84;
		private final BlockState snow = b("snow_block"), cinder = b("cc:cinder_snow"), fire = b("cc:blue_cinder"), ice = b("cc:scald_ice"), glass = b("cc:flame_glass"),
			soot = b("blackstone"), char_ = b("polished_blackstone"), coal = b("coal_block"), bed = b("bedrock"), packed = b("packed_ice"), blue = b("light_blue_stained_glass"),
			orange = b("orange_stained_glass"), yellow = b("yellow_stained_glass"), steam = b("white_stained_glass"), vapour = b("light_gray_stained_glass"), iron = b("iron_block"),
			bars = b("iron_bars"), basalt = b("smooth_basalt"), air = b("air"), plate = b("black_concrete");

		Stoveland(long seed) {
			super(seed);
		}

		@Override
		public int seaLevel() {
			return BASE - 30;
		}

		private final class Here {
			int kind;
			double blend;
			double h;
			int shaft;
			boolean fissure;

			Here(int x, int z) {
				Noise.Cell cell = Noise.cell(seed ^ 1, x, z, 220);
				kind = (int) (cell.roll(1) * 4);
				blend = Noise.step(2, 46, cell.edge());
				double base = BASE + 8 * Noise.layers(seed ^ 2, x, z, 300, 3);
				double own;
				switch (kind) {
					case 0 -> {
						own = base - 2 + 6 * Noise.layers(seed ^ 3, x, z, 60, 3);
						double r = Noise.ridge(seed ^ 4, x, z, 75);
						if (r > 0.94) {
							fissure = true;
							own = base - 8 - (r - 0.94) * 80;
						}
						Noise.Cell well = Noise.cell(seed ^ 6, x, z, 140);
						if (well.roll(1) < 0.35 && blend > 0.7) {
							double rad = 4 + well.roll(2) * 3, t = well.distance() / rad;
							if (t < 1) {
								shaft = (int) (26 * (1 - t * t));
							} else if (t < 1.3) {
								own += 2 * (1.3 - t) / 0.3;
							}
						}
					}
					case 1 -> {
						own = base + 3 + 16 * Noise.layers(seed ^ 8, x, z, 120, 3) + 4 * Noise.at(seed ^ 9, x, z, 30);
						if (Noise.ridge(seed ^ 10, x, z, 90) > 0.96) {
							own -= 5;
						}
					}
					case 2 -> own = base + 6 + 46 * Math.pow(Noise.ridge(seed ^ 11, x, z, 120), 1.6) + 6 * Noise.layers(seed ^ 12, x, z, 34, 2);
					default -> {
						double t = 0.5 + 0.5 * Noise.layers(seed ^ 21, x, z, 170, 3), s = t * 7, f = Math.floor(s);
						own = base + 4 + 30 * (f + Noise.step(0.7, 1.0, s - f)) / 7;
						double r = Noise.ridge(seed ^ 22, x, z, 55);
						if (r > 0.94 && blend > 0.6) {
							shaft = (int) (14 + 22 * Math.min(1, (r - 0.94) / 0.04));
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
			return (int) (Noise.cell(seed ^ 1, x, z, 220).roll(1) * 4);
		}

		@Override
		public void column(Column c) {
			Here h = new Here(c.x, c.z);
			int top = h.top();
			c.set(c.minY, bed);
			c.fill(c.minY + 1, top, cinder);
			for (int y = c.minY + 2; y < top - 3; y++) {
				int band = Math.floorMod(y * 2 + (int) (c.x * 0.15 + c.z * 0.1), 23);
				if (band < 3) {
					c.set(y, (y >> 3 & 1) == 0 ? ice : glass);
				}
			}
			// Flues: chimneys of open air that run up from the dark to near the top, and below them caverns whose floors burn blue.
			Noise.Cell flue = Noise.cell(seed ^ 31, c.x, c.z, 70);
			boolean chimney = flue.roll(1) < 0.3 && flue.distance() < 2.6;
			for (int y = -52; y < top - 8; y += 4) {
				boolean open = chimney && y < top - 14 || y < 14 && Noise.at(seed ^ 34, c.x, y, c.z, 70) > 0.5;
				if (open) {
					c.fill(y, y + 3, air);
					if (y > c.minY + 1 && c.solid(y - 1)) {
						c.set(y - 1, fire);
					}
				}
			}
			switch (h.kind) {
				case 0 -> {
					if (h.fissure) {
						c.fill(top - 2, top, fire);
					} else {
						c.fill(top - 2, top - 1, soot);
						c.set(top, Noise.at(seed ^ 41, c.x, c.z, 9) > 0.3 ? cinder : Noise.at(seed ^ 42, c.x, c.z, 5) > 0.2 ? basalt : soot);
					}
					if (h.shaft > 0) {
						c.fill(top - 1, top, fire);
					}
				}
				case 1 -> {
					c.fill(top - 3, top - 1, cinder);
					c.set(top, snow);
					if (Noise.ridge(seed ^ 43, c.x, c.z, 16) > 0.97) {
						c.set(top, char_);
					}
				}
				case 2 -> {
					for (int y = top - 30; y < top; y++) {
						int band = Math.floorMod((y >> 1) + Math.floorDiv(c.x, 30), 5);
						if (band < 2) {
							c.set(y, glass);
						}
					}
					c.set(top, Noise.at(seed ^ 44, c.x, c.z, 8) > 0.05 ? glass : basalt);
				}
				default -> {
					for (int y = top - 14; y < top; y++) {
						c.set(y, (y >> 2 & 1) == 0 ? ice : packed);
					}
					c.set(top, ice);
				}
			}
		}

		/** A plume of blue fire: a glass skin round a core of it, leaning, with two shorter tongues beside it. */
		private void plume(Dresser d, int x, int y, int z) {
			int height = d.range(10, 28);
			double lx = d.range(-4.0, 4.0), lz = d.range(-4.0, 4.0);
			d.spike(x, y - 1, z, 2.8, height, lx, lz, blue);
			d.spike(x, y - 1, z, 1.7, (int) (height * 0.9), lx, lz, fire);
			for (int i = 0; i < 2; i++) {
				int ox = d.range(-3, 3), oz = d.range(-3, 3);
				d.spike(x + ox, y - 1, z + oz, 1.4, height / 2 + d.range(0, 4), lx * 0.6 + ox, lz * 0.6 + oz, blue);
			}
		}

		/** A stove left standing out of doors: an iron box with a grate that burns blue, a pipe and a lid of soot. */
		private void stove(Dresser d, int x, int y, int z) {
			for (int dx = -2; dx <= 2; dx++) {
				for (int dz = -1; dz <= 1; dz++) {
					for (int dy = 0; dy < 3; dy++) {
						d.set(x + dx, y + dy, z + dz, dy == 2 ? plate : iron);
					}
				}
			}
			d.set(x, y + 1, z + 2, fire);
			d.set(x - 1, y + 1, z + 2, bars);
			d.set(x + 1, y + 1, z + 2, bars);
			d.set(x, y + 2, z + 2, bars);
			d.post(x + 1, y + 3, z, 3, iron);
			d.post(x + 1, y + 6, z, d.range(4, 9), bars);
			d.disc(x, y + 3, z, 2.0, true, snow);
		}

		/** A trunk with the bark gone and the branches burnt to stubs. Snow stands round the foot and some of them still hold an ember. */
		private void burnt(Dresser d, int x, int y, int z) {
			int height = d.range(9, 22);
			double lx = d.range(-2.0, 2.0), lz = d.range(-2.0, 2.0);
			BlockState trunk = d.random.nextInt(3) == 0 ? coal : soot;
			d.spike(x, y - 1, z, 1.5, height, lx, lz, trunk);
			int branches = d.range(3, 6);
			for (int i = 0; i < branches; i++) {
				double t = d.range(0.45, 0.92), a = d.range(0.0, Math.PI * 2), reach = d.range(2.5, 6.0);
				double bx = x + lx * t, bz = z + lz * t, by = y + height * t;
				d.beam(bx, by, bz, bx + Math.cos(a) * reach, by + d.range(0.5, 4.0), bz + Math.sin(a) * reach, 0.9, 0.35, d.random.nextInt(3) == 0 ? soot : coal);
			}
			d.disc(x, y, z, d.range(2.0, 3.4), true, snow);
			if (d.random.nextInt(6) == 0) {
				d.set(x + 1, y, z, fire);
				d.set(x, y, z + 1, fire);
			}
		}

		/** A tongue of flame that set hard: a glass skin round a solid heart, bending as it goes and curling at the tip. */
		private void tongue(Dresser d, int x, int y, int z) {
			int height = d.range(24, 64);
			double a = d.range(0.0, Math.PI * 2), curl = d.range(4.0, 11.0), w = d.range(1.0, 1.4);
			double x1 = x + Math.cos(a) * curl * 0.15, z1 = z + Math.sin(a) * curl * 0.15, y1 = y + height * 0.5;
			double x2 = x + Math.cos(a) * curl, z2 = z + Math.sin(a) * curl, y2 = y + height * 0.85;
			double x3 = x2 + Math.cos(a + 1.3) * curl * 0.5, z3 = z2 + Math.sin(a + 1.3) * curl * 0.5, y3 = y + height;
			d.beam(x, y - 2, z, x1, y1, z1, 3.8 * w, 3.0 * w, orange);
			d.beam(x1, y1, z1, x2, y2, z2, 3.0 * w, 2.0 * w, orange);
			d.beam(x2, y2, z2, x3, y3, z3, 2.0 * w, 0.4, yellow);
			d.beam(x, y - 2, z, x1, y1, z1, 2.2 * w, 1.6 * w, glass);
			d.beam(x1, y1, z1, x2, y2, z2, 1.6 * w, 1.0 * w, glass);
			d.beam(x2, y2 - 1, z2, x3, y3 - 2, z3, 1.0 * w, 0.3, glass);
		}

		/** A column of steam that froze as it rose, wider the higher it gets, and a spread of cloud at the top. */
		private void steamColumn(Dresser d, int x, int y, int z) {
			int height = d.range(14, 36);
			double lx = d.range(-0.25, 0.25), lz = d.range(-0.25, 0.25);
			for (int dy = 0; dy < height; dy += 2) {
				double r = 1.3 + dy * 0.07;
				d.blob(x + lx * dy, y + dy, z + lz * dy, r, 1.5, r, 0.4, true, dy > height * 0.6 ? vapour : steam);
			}
			d.blob(x + lx * height, y + height, z + lz * height, 4.5, 1.8, 4.5, 0.5, true, vapour);
		}

		@Override
		public void dress(Dresser d) {
			// Burns: plumes, ember beds and the stoves the crew left out.
			d.scatter(0.55, 0, (x, y, z) -> plume(d, x, y, z));
			d.scatter(0.9, 0, (x, y, z) -> d.blob(x, y, z, d.range(1.5, 3.0), 1.1, d.range(1.5, 3.0), 0.4, false, fire));
			d.scatter(0.08, 0, (x, y, z) -> stove(d, x, y, z));
			d.scatter(0.7, 0, (x, y, z) -> d.spike(x, y, z, 1.0, d.range(3, 7), d.range(-1.0, 1.0), d.range(-1.0, 1.0), soot));
			// The wood: trunks, drifts and fallen logs.
			d.scatter(3.4, 1, (x, y, z) -> burnt(d, x, y, z));
			d.scatter(0.9, 1, (x, y, z) -> d.blob(x, y, z, d.range(3.0, 6.0), d.range(1.0, 2.0), d.range(3.0, 6.0), 0.5, false, snow));
			d.scatter(0.5, 1, (x, y, z) -> {
				double a = d.range(0.0, Math.PI * 2), len = d.range(5.0, 10.0);
				d.beam(x, y + 1, z, x + Math.cos(a) * len, y + 1.5, z + Math.sin(a) * len, 1.0, 0.8, d.random.nextBoolean() ? soot : coal);
			});
			// Flames: tongues of glass and the small sparks round their feet.
			d.scatter(0.2, 2, (x, y, z) -> tongue(d, x, y, z));
			d.scatter(0.9, 2, (x, y, z) -> d.spike(x, y - 1, z, 1.1, d.range(4, 10), d.range(-2.0, 2.0), d.range(-2.0, 2.0), glass));
			d.scatter(0.06, 2, (x, y, z) -> d.arch(x, y, z, d.range(0.0, Math.PI), d.range(12.0, 18.0), d.range(9.0, 14.0), 1.5, glass));
			// Glaciers: seracs of hot ice and the steam that stands over them.
			d.scatter(0.6, 3, (x, y, z) -> d.spike(x, y - 1, z, d.range(1.6, 3.2), d.range(8, 22), d.range(-2.0, 2.0), d.range(-2.0, 2.0), d.random.nextBoolean() ? ice : packed));
			d.scatter(0.35, 3, (x, y, z) -> steamColumn(d, x, y, z));
		}
	}

	@Override
	protected void content(Kit kit) {
		Acts act = kit.acts();
		kit.block("cinder_snow", "Cinder Snow", 0.8, 0, "Snow with the soot left in. It never melts and it never gets clean.");
		kit.block("blue_cinder", "Blue Cinder", 1.2, 9, "It burns and gives off cold. Put a hand on it once. People do.");
		kit.block("scald_ice", "Scald Ice", 1.0, 0, "Warm to hold. Stand on it for a while and you will see why that is a bad sign.");
		kit.block("flame_glass", "Flame Glass", 1.5, 5, "A flame that set. You can see the shape it was going to be.");
		kit.ore("frostcoal", "Frostcoal", 0, -20, 140, 0, Items.COAL, "Coal that frosts over while it burns. The ash comes out white.");
		kit.ore("ashice", "Ashice", 1, -40, 120, 0, Items.IRON_NUGGET, "Ice with a grey grain to it. It will warm a hand and a kettle and not a room.");
		kit.ore("pilot_blue", "Pilot Blue", 2, -64, 50, 6, Items.LAPIS_LAZULI, "The small flame at the heart of a stove that never goes out. It has been cold the whole time.");
		kit.ore("emberlack", "Emberlack", 3, -64, 0, 2, Items.REDSTONE, "A red lacquer on the rock. It looks hot. It is the one thing here that is.");
		kit.part("grate_door", "Grate Door", Items.IRON_TRAPDOOR, "Hinged and off its hinge. It is warm to the touch, which is the wrong way round.");

		kit.armour("stoveplate", "Stoveplate", new String[] {"Stovepipe Hat", "Grate Plate", "Firebox Greaves", "Ash Pan Boots"}, 0x3E4656, 1.0,
				"Cast iron plates with a blue flame behind the bars. The coat went into the stove. The stove came out and put itself on.", DEFENSE, 50, STRENGTH, 6)
			.two("Banked. +30 Defense and +40 Health.", DEFENSE, 30, HEALTH, 40)
			.four("Coats on the Fire: while you are chilled you have 70 more Strength and 40 more Defense. While you are scalded you have 40 more Speed and 40 more Crit Damage.", STRENGTH, 40)
			.always(player -> {
				long[] t = temper(player);
				if (t[CHILL] > 0) {
					act.buff(player, "stove_chill", 1.5, STRENGTH, 70, DEFENSE, 40);
				}
				if (t[SCALD] > 0) {
					act.buff(player, "stove_scald", 1.5, SPEED, 40, CRIT_DAMAGE, 40);
				}
			})
			.on(1, Kit.onHurt("Grate Door", 10, "With the whole set worn, whatever hits you opens the grate: everything within four blocks is slowed for three seconds and cut for 150.", (player, attacker) -> {
				if (Gear.setForm(player, "stoveplate") <= 0) {
					return;
				}
				Vec3 at = player.position();
				Gear.nearby(player.level(), at, 4, Gear.enemies(player)).forEach(each -> {
					act.strike(player, each, 150);
					Acts.effect(each, MobEffects.SLOWNESS, 3, 3);
				});
				Sfx.circle(player.level(), at.add(0, 0.4, 0), 4, ParticleTypes.SOUL_FIRE_FLAME, 40);
				Acts.sound(player, "block.iron_trapdoor.open", 1.2, 0.7);
			})).winged().make();

		kit.gear("pilot_blade", "Pilot Blade", ItemKind.SWORD, true, "A strip of stove iron with a slot cut along it. The pilot burns in the slot and is very pleased.",
			List.of(Kit.click("Light the Pilot", 55, 8, "A blue flame runs 12 blocks along your look and cuts for 210. What it cuts is slowed for four seconds. A slowed enemy cut by it again within six seconds is shocked for 340 more.", player -> {
				List<LivingEntity> hit = act.lance(player, BLUE, 12, 1.6, 210);
				long now = Tasks.tick();
				CHILLED.values().removeIf(until -> until < now);
				for (LivingEntity each : hit) {
					if (CHILLED.remove(each) != null) {
						act.strike(player, each, 340);
						Sfx.burst(player.level(), each.getEyePosition(), ParticleTypes.FLAME, 14, 0.2);
					} else {
						CHILLED.put(each, now + 120);
						Acts.effect(each, MobEffects.SLOWNESS, 4, 4);
						Sfx.burst(player.level(), each.getEyePosition(), ParticleTypes.SNOWFLAKE, 14, 0.2);
					}
				}
				Acts.sound(player, "item.firecharge.use", 1, 0.6);
			})), DAMAGE, 205, STRENGTH, 85, CRIT_DAMAGE, 50, DEFENSE, 15);
		kit.gear("frost_poker", "Frost Poker", ItemKind.DAGGER, false, "A fire poker with a hook on the end. It is for moving coals and it moves them somewhere colder.",
			List.of(Kit.onHit("Frostbite", 0, "Each hit on the same enemy within four seconds stacks frostbite and slows it harder. The fifth stack shatters it for 380 and the stacks go.", (player, target) -> {
				long now = Tasks.tick();
				BITTEN.values().removeIf(bite -> bite[1] < now);
				long[] bite = BITTEN.computeIfAbsent(target, key -> new long[2]);
				bite[0]++;
				bite[1] = now + 80;
				Acts.effect(target, MobEffects.SLOWNESS, 2, (int) bite[0]);
				Sfx.burst(player.level(), target.getEyePosition(), ParticleTypes.SNOWFLAKE, 5, 0.2);
				if (bite[0] >= 5) {
					BITTEN.remove(target);
					act.strike(player, target, 380);
					Sfx.burst(player.level(), target.getEyePosition(), ParticleTypes.END_ROD, 20, 0.3);
					Acts.sound(player, "block.glass.break", 1, 1.4);
				}
			})), DAMAGE, 120, STRENGTH, 60, CRIT_CHANCE, 22, SPEED, 14);
		kit.gear("damper_axe", "Damper Axe", ItemKind.AXE, false, "The damper plate off a flue, on a haft. It was made to stop a draught and it will stop you.",
			List.of(Kit.click("Bank the Fire", 60, 14, "Slams the plate down five blocks ahead and blue fire stands on it for six seconds. Everything inside is cut for 80 twice a second and slowed.", player -> {
				ServerLevel level = player.level();
				Vec3 at = player.position().add(com.civilcraft.slayer.Kit.flat(player.getLookAngle()).scale(5));
				Acts.patch(player, at, BLUE, 4.5, 120, each -> {
					act.strike(player, each, 80);
					Acts.effect(each, MobEffects.SLOWNESS, 1.5, 3);
				});
				Sfx.circle(level, at.add(0, 0.3, 0), 4.5, ParticleTypes.SOUL_FIRE_FLAME, 40);
				Acts.sound(level, at, "block.anvil.land", 1.2, 0.7);
			})), DAMAGE, 238, STRENGTH, 95, DEFENSE, 20);
		kit.gear("grate_bow", "Grate Bow", ItemKind.BOW, false, "Strung across a stove grate. The arrows come out lit, and the wrong colour for it.",
			List.of(Kit.onHit("Cold Draught", 0, "Every third arrow that lands shuts the damper on its target: it cannot move for one and a half seconds and is cut for 260.", (player, target) -> {
				int[] count = ARROWS.computeIfAbsent(player.getUUID(), key -> new int[1]);
				if (++count[0] % 3 != 0) {
					return;
				}
				act.strike(player, target, 260);
				Acts.effect(target, MobEffects.SLOWNESS, 1.5, 11);
				if (!Gear.resistsControl(target)) {
					target.setDeltaMovement(Vec3.ZERO);
					target.needsSync = true;
				}
				Sfx.burst(player.level(), target.getEyePosition(), ParticleTypes.SNOWFLAKE, 18, 0.2);
				Acts.sound(player, "block.iron_trapdoor.close", 1, 0.8);
			})), DAMAGE, 172, STRENGTH, 75, CRIT_CHANCE, 14);
		kit.gear("draught_staff", "Draught Staff", ItemKind.STAFF, false, "A length of stovepipe with the damper still in it. It moves whatever is in the room to the other side of the room.",
			List.of(Kit.click("Turn Over", 70, 12, "Turns what ails you into a ring eight blocks wide. Chilled: it leaves you as heat and cuts everything in the ring for 400. Scalded or burning: it leaves you as cold, cuts for 200 and slows everything for four seconds. Neither: it chills you a little first and cuts for 150.", player -> {
				ServerLevel level = player.level();
				Vec3 at = player.position();
				long[] t = temper(player);
				double damage;
				boolean heat = t[CHILL] > 0;
				boolean cold = t[SCALD] > 0 || player.isOnFire();
				if (heat) {
					damage = 400;
					t[CHILL] = 0;
					player.setTicksFrozen(0);
					t[WARMED] = level.getGameTime();
				} else if (cold) {
					damage = 200;
					t[SCALD] = 0;
					player.clearFire();
				} else {
					damage = 150;
					chill(player, 3);
				}
				Gear.nearby(level, at, 8, Gear.enemies(player)).forEach(each -> {
					act.strike(player, each, damage);
					if (!heat && cold) {
						Acts.effect(each, MobEffects.SLOWNESS, 4, 5);
					}
				});
				for (int i = 1; i <= 4; i++) {
					int r = i * 2;
					Tasks.later(i * 3, () -> Sfx.circle(level, at.add(0, 0.3, 0), r, heat ? ParticleTypes.FLAME : ParticleTypes.SNOWFLAKE, r * 6));
				}
				Acts.sound(player, "block.fire.extinguish", 1.2, 0.7);
			})), DAMAGE, 84, INTELLIGENCE, 224);

		kit.tool(ItemKind.PICKAXE, "flue_pick", "Flue Pick", "A chimney sweep's pick. The soot was the hard part.",
			Kit.click("Pilot Light", 30, 20, "Lights a small blue pilot at the head. For eight seconds you have 120 more Mining Speed and 40 more Mining Fortune.", player -> {
				act.buff(player, "flue_pick", 8, MINING_SPEED, 120, MINING_FORTUNE, 40);
				Sfx.burst(player.level(), player.getEyePosition().add(player.getLookAngle()), ParticleTypes.SOUL_FIRE_FLAME, 10, 0.05);
				Acts.sound(player, "item.firecharge.use", 0.8, 1.3);
			}));
		kit.tool(ItemKind.TOOL_AXE, "log_splitter", "Log Splitter", "For cutting wood that has been burnt to a column of char. It splits clean and then it splits again.", null, STRENGTH, 12);
		kit.tool(ItemKind.SHOVEL, "cinder_shovel", "Cinder Shovel", "The ash is white and goes down a long way.", null, DEFENSE, 14);
		kit.tool(ItemKind.HOE, "snow_rake", "Snow Rake", "Rakes the drifts back off the black ground. They come straight back.", null, HEALTH, 22);
		kit.tool(ItemKind.FISHING_ROD, "drip_rod", "Drip Rod", "A line down a stovepipe. Something at the bottom takes the hook and is warm to hold.", null, INTELLIGENCE, 20);

		kit.charm("ember_button", "Ember Button", Items.IRON_NUGGET, "A coat button that was left in the fire. It never got warm and it never went out.",
			"While you are scalded or on fire you mend 1.5% of your health every two seconds.", player -> {
				if ((temper(player)[SCALD] > 0 || player.isOnFire()) && Acts.every(player, "ember_button", 4)) {
					Acts.heal(player, 0.015);
				}
			}, HEALTH, 30, DEFENSE, 10);
		kit.charm("dead_matchbook", "Dead Matchbook", Items.PAPER, "Every match is struck and every match is out. The cover says the stove company was proud of it.",
			"For eight seconds after you warm yourself at the ice you have 60 more Strength.", player -> {
				if (player.level().getGameTime() - temper(player)[WARMED] < 160) {
					act.buff(player, "dead_matchbook", 1, STRENGTH, 60);
				}
			}, HEALTH, 40, STRENGTH, 15);
		kit.food("cold_toast", "Cold Toast", Items.BREAD, "Toasted over blue fire. It comes out stiff and tastes of the bottom of a freezer.", "Eat",
			"Heals 30% of your health and takes the chill and the scald off you.", 25, player -> {
				long[] t = temper(player);
				t[CHILL] = 0;
				t[SCALD] = 0;
				player.clearFire();
				player.setTicksFrozen(0);
				Acts.heal(player, 0.3);
			}, "minecraft:bread", 1, "minecraft:coal", 1);
		kit.food("scald_lolly", "Scald Lolly", Items.SNOWBALL, "A stick of ice. The first lick is the worst one.", "Eat",
			"Gives 70 more Strength and 40 more Crit Damage for 20 seconds. Scalds you a little.", 40, player -> {
				act.buff(player, "scald_lolly", 20, STRENGTH, 70, CRIT_DAMAGE, 40);
				scald(player, 2);
			}, "minecraft:packed_ice", 1, "minecraft:stick", 1);
		kit.odd("hand_warmer", "Hand Warmer", Items.IRON_INGOT, "A tin you fill with coals. It is full of ice. It works either way.",
			Kit.click("Hand Off", 0, 30, "Passes whatever chill or scald you carry to every enemy within ten blocks. They are cut for 260 and slowed for three seconds and you mend 10%. With nothing to pass it only cuts for 100.", player -> {
				ServerLevel level = player.level();
				long[] t = temper(player);
				boolean had = t[CHILL] > 0 || t[SCALD] > 0 || player.isOnFire();
				t[CHILL] = 0;
				t[SCALD] = 0;
				player.clearFire();
				player.setTicksFrozen(0);
				if (had) {
					Acts.heal(player, 0.1);
				}
				Gear.nearby(level, player.position(), 10, Gear.enemies(player)).forEach(each -> {
					act.strike(player, each, had ? 260 : 100);
					if (had) {
						Acts.effect(each, MobEffects.SLOWNESS, 3, 4);
					}
				});
				Sfx.circle(level, player.position().add(0, 0.4, 0), 10, ParticleTypes.SNOWFLAKE, 70);
				Acts.sound(player, "block.iron_trapdoor.close", 1, 1.2);
			}));

		creatures(kit);
		site("coldfire_warming_hut", "The Warming Hut", 4, "coldfire_stoker", "coldfire_stoker", "coldfire_coatless");
		site("coldfire_flue_gallery", "The Flue Gallery", 3, "coldfire_coatless", "coldfire_stoker", "coldfire_stoker");
		site("coldfire_tally_shed", "The Tally Shed", 3, "coldfire_coatless", "coldfire_coatless", "coldfire_stoker");
		kit.loot("coldfire_warming_hut", Loot.drop("minecraft:paper", 3, 8, 0.7), Loot.drop("cold_toast", 1, 3, 0.6), Loot.rare("ember_button", 0.02));
		kit.loot("coldfire_flue_gallery", Loot.drop("minecraft:coal", 4, 12, 0.8), Loot.drop("division_scrap", 1, 3, 0.4), Loot.drop("scald_lolly", 1, 2, 0.5), Loot.rare("dead_matchbook", 0.02));
		kit.loot("coldfire_tally_shed", Loot.drop("minecraft:iron_ingot", 3, 9, 0.6), Loot.drop("minecraft:packed_ice", 2, 8, 0.6), Loot.rare("hand_warmer", 0.01));
		kit.loot("coldfire_stove_works", Loot.drop("minecraft:gold_ingot", 4, 12, 0.6), Loot.drop("cold_toast", 2, 4, 0.8));
	}

	private void creatures(Kit kit) {
		stoker = kit.creature(MobType.define("coldfire_stoker", EntityTypes.ZOMBIE).name("Stoker").hp(30).speed(1.0).every(20, mob -> {
			// His hands are cold. Whoever he gets hold of takes it.
			if (mob.getTarget() instanceof ServerPlayer player && player.distanceToSqr(mob) < 12) {
				chill(player, 2);
			}
		}), Look.suit("coldfire_stoker").withHead());
		coatless = kit.creature(MobType.define("coldfire_coatless", EntityTypes.STRAY).name("Coatless").hp(24).equip(EquipmentSlot.MAINHAND, "minecraft:bow").every(80, mob -> {
			// It threw its coat off a long time ago and the coat is still hot. It throws it at you.
			if (mob.getTarget() instanceof ServerPlayer player && player.distanceToSqr(mob) < 576) {
				Vec3 from = mob.position().add(0, 0.1, 0), to = player.position();
				Telegraph.line((ServerLevel) mob.level(), from, to, 1.6, 24, AMBER).onFire(() -> {
					Vec3 line = to.subtract(from), rel = player.position().subtract(from);
					double t = Math.clamp(rel.dot(line) / Math.max(0.01, line.lengthSqr()), 0, 1);
					if (player.isAlive() && from.add(line.scale(t)).distanceTo(player.position()) < 1.3) {
						Damage.deal(player, mob, Hit.mob(Vitals.maxHp(player) * 0.1).knockback(0));
						scald(player, 4);
					}
				});
				Acts.sound(mob, "block.fire.ambient", 1.2, 1.4);
			}
		}), Look.suit("coldfire_coatless").withHead());
		MobType sweep = kit.creature(MobType.define("coldfire_sweep", EntityTypes.VINDICATOR).name("Flue Sweep").hp(46).speed(1.1).scale(1.15)
			.equip(EquipmentSlot.MAINHAND, "minecraft:iron_axe").every(50, mob -> {
				// It empties its bag of soot where you stand. The soot is the cold kind.
				if (mob.getTarget() instanceof ServerPlayer player && player.distanceToSqr(mob) > 9 && player.distanceToSqr(mob) < 400) {
					Vec3 at = player.position();
					Telegraph.circle((ServerLevel) mob.level(), at, 3, 24, BLUE).onFire(() -> {
						if (player.isAlive() && player.position().distanceTo(at) < 3.2) {
							Damage.deal(player, mob, Hit.mob(Vitals.maxHp(player) * 0.13).knockback(0));
							chill(player, 3);
						}
					});
					Acts.sound(mob, "block.powder_snow.break", 1.2, 0.7);
				}
			}), Look.suit("coldfire_sweep").withHead());
		local(stoker, 6);
		local(coatless, 4);
		hunter(sweep);
		body = kit.creature(CopyBoss.body("coldfire_cold_stove", "The Cold Stove", EntityTypes.ZOMBIE, 2.8), null);
	}

	@Override
	public CopyBoss boss(ServerLevel level, Vec3 centre, int participants) {
		return new ColdStove(this, level, centre, participants);
	}

	/**
	 * The Cold Stove: stove nine, told to keep the camp warm and doing exactly that in the way it now understands it. It opens its door
	 * on a cone of cold, hands out a burn or a chill to everybody and marks cold and hot rings that only take whoever is carrying
	 * the other, sends a flue run at each person and lights pilots under their feet. At the end it burns itself out in two rings.
	 */
	private static final class ColdStove extends CopyBoss {
		ColdStove(Copy copy, ServerLevel level, Vec3 centre, int participants) {
			super(copy, body, level, centre, participants, rare("dead_matchbook", 0.08), rare("hand_warmer", 0.04));
			basicAttack(pct(11), 1.7);
			move(openDoor(), 1.6, 11);
			move(swap(), 2.2, 16);
			move(circles("Pilot Lights", BLUE, 3.5, 22, Blk.of("cc:blue_cinder"), target -> {
				List<Vec3> spots = new ArrayList<>(everyone());
				spots.add(target.position());
				return spots;
			}), 1.4, 9);
			move(lanes("Flue Run", AMBER, 2.2, 22, target -> {
				List<Vec3> ends = new ArrayList<>();
				for (Vec3 each : everyone()) {
					Vec3 way = com.civilcraft.slayer.Kit.flat(each.subtract(boss().position()));
					ends.add(boss().position());
					ends.add(boss().position().add(way.scale(32)));
				}
				return ends;
			}), 1.4, 8);
			move(burnOut().fromPhase(2), 2.0, 20);
			phase(0.6, () -> {
				say("&7The stove puts another log on. It is a person.");
				call(stoker, 2, 9);
			});
			phase(0.3, () -> {
				say("&cThe damper is shut and the draught has nowhere to go.");
				call(coatless, 3, 9);
			});
		}

		/** The door swings open and a cone of cold comes out of it. Anyone it catches is chilled, or cooled if they were burning. */
		private Move openDoor() {
			return Move.of("Open Door", (fight, target, windup) -> {
				Vec3 from = boss().position();
				Vec3 way = com.civilcraft.slayer.Kit.flat(target.position().subtract(from));
				Telegraph mark = Telegraph.cone(level(), from, way, 70, 22, windup, BLUE);
				Acts.sound(boss(), "block.iron_door.open", 2, 0.5);
				fight.mark(mark, () -> {
					fight.hit(mark, pct(24), 1.2, from).forEach(player -> chill(player, 4));
					Sfx.line(level(), from.add(0, 1.2, 0), from.add(way.scale(20)).add(0, 1.2, 0), ParticleTypes.SOUL_FIRE_FLAME, 0.8);
					Acts.sound(boss(), "entity.breeze.wind_burst", 2, 0.6);
				});
			});
		}

		/**
		 * It breathes cold on some and a burn on the rest, then marks rings of blue and amber round the floor. Blue takes whoever is
		 * not burning. Amber takes whoever is not chilled. Whoever got the right ring is cured and the rest are struck.
		 */
		private Move swap() {
			return Move.of("Swap", (fight, target, windup) -> {
				Vec3 mid = centre();
				int n = 6;
				double turn = boss().getRandom().nextDouble() * 6;
				List<ServerPlayer> people = fight.present();
				for (int i = 0; i < people.size(); i++) {
					if (i % 2 == 0) {
						chill(people.get(i), 6);
					} else {
						scald(people.get(i), 6);
					}
				}
				say("&7Blue takes the burned. Amber takes the cold.");
				for (int i = 0; i < n; i++) {
					boolean cold = i % 2 == 0;
					Vec3 at = mid.add(Math.cos(turn + Math.PI * 2 * i / n) * 11, 0, Math.sin(turn + Math.PI * 2 * i / n) * 11);
					Telegraph mark = Telegraph.circle(level(), at, 5, windup, cold ? BLUE : AMBER);
					fight.mark(mark, () -> {
						for (ServerPlayer player : fight.present()) {
							if (!mark.contains(player.position())) {
								continue;
							}
							long[] t = temper(player);
							if (cold ? t[SCALD] > 0 : t[CHILL] > 0) {
								if (cold) {
									chill(player, 0);
								} else {
									scald(player, 0);
								}
							} else {
								Damage.deal(player, boss(), Hit.mob(damage(pct(30))).knockback(0));
								if (cold) {
									chill(player, 5);
								} else {
									scald(player, 5);
								}
							}
						}
						Sfx.burst(level(), at.add(0, 1, 0), cold ? ParticleTypes.SOUL_FIRE_FLAME : ParticleTypes.FLAME, 40, 0.4);
						Acts.sound(boss(), "block.fire.extinguish", 1.5, cold ? 0.6 : 1.3);
					});
				}
			});
		}

		/** The last log: an amber ring burns the outer floor, then a blue one closes on the stove. Only the space beside it is spared both. */
		private Move burnOut() {
			return Move.of("Burn Out", (fight, target, windup) -> {
				Vec3 at = boss().position();
				Telegraph outer = Telegraph.ring(level(), at, 13, 34, windup, AMBER);
				Telegraph inner = Telegraph.ring(level(), at, 4.5, 13, windup + 24, BLUE);
				Acts.sound(boss(), "block.fire.ambient", 3, 0.5);
				fight.mark(outer, () -> {
					fight.hit(outer, pct(38), 0.6, at).forEach(player -> scald(player, 5));
					Acts.sound(boss(), "block.fire.extinguish", 3, 0.5);
				});
				fight.mark(inner, () -> {
					fight.hit(inner, pct(38), 0.6, at).forEach(player -> chill(player, 5));
					Acts.sound(boss(), "entity.breeze.wind_burst", 3, 0.5);
				});
			});
		}

		@Override
		protected void dress() {
			hideBody(boss());
			BlockState iron = Blk.of("iron_block"), dark = Blk.of("black_concrete"), plate = Blk.of("polished_blackstone"), bars = Blk.of("iron_bars"), flame = Blk.of("cc:blue_cinder"),
				tongue = Blk.of("light_blue_stained_glass"), rust = Blk.of("waxed_oxidized_copper"), coat = Blk.of("gray_wool"), ice = Blk.of("cc:scald_ice"), soot = Blk.of("coal_block");
			Body stove = Body.on(boss())
				.block(iron, 0, 3.4, 0, 3.6f, 3.0f, 2.8f).block(plate, 0, 5.0, 0, 3.9f, 0.3f, 3.1f).block(dark, -0.8, 5.25, 0.2, 1.1f, 0.2f, 1.1f).block(dark, 0.8, 5.25, 0.2, 1.1f, 0.2f, 1.1f)
				.block(soot, 0, 2.0, 0, 3.8f, 0.4f, 3.0f)
				.block(bars, 0, 3.0, 1.45, 1.8f, 1.2f, 0.12f).block(flame, 0, 3.0, 1.3, 1.6f, 1.0f, 0.3f).block(tongue, 0, 3.9, 1.4, 1.0f, 0.9f, 0.3f).block(tongue, 0.3, 4.6, 1.4, 0.5f, 0.8f, 0.2f)
				.block(iron, 1.0, 7.1, -0.7, 0.95f, 4.2f, 0.95f).block(rust, 1.0, 9.3, -0.7, 1.15f, 0.3f, 1.15f).block(dark, 1.0, 9.7, -0.7, 0.7f, 0.5f, 0.7f)
				.block(iron, 1.7, 4.1, 1.55, 0.2f, 2.0f, 1.7f, 55f).block(rust, 1.85, 4.1, 1.35, 0.1f, 0.3f, 0.3f, 55f)
				.block(coat, 1.55, 3.9, 1.95, 0.1f, 1.5f, 0.9f, 55f).block(ice, 0, 1.2, 1.8, 1.1f, 0.5f, 1.1f);
			for (int i = 0; i < 4; i++) {
				double sx = i % 2 == 0 ? -1.4 : 1.4, sz = i < 2 ? -1.0 : 1.0;
				stove.block(iron, sx, 0.9, sz, 0.7f, 1.8f, 0.7f).block(dark, sx, 0.15, sz, 1.0f, 0.3f, 1.0f);
			}
			stove.start();
			onCleanup(stove::stop);
		}
	}
}
