package com.civilcraft.world.copies.kinds;

import static com.civilcraft.stats.Stat.*;

import com.civilcraft.core.Ids;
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
import com.civilcraft.world.copies.Acts;
import com.civilcraft.world.copies.Blk;
import com.civilcraft.world.copies.Copy;
import com.civilcraft.world.copies.CopyBoss;
import com.civilcraft.world.copies.Kit;
import com.civilcraft.world.copies.land.Column;
import com.civilcraft.world.copies.land.Dresser;
import com.civilcraft.world.copies.land.Echo;
import com.civilcraft.world.copies.land.Ground;
import com.civilcraft.world.copies.land.Land;
import com.civilcraft.world.copies.land.Noise;
import com.civilcraft.vfx.Telegraph;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

/**
 * Copy 8, Every Season. The original's hills pulled up and cut into strips, a season to a strip, spring, summer, autumn and winter
 * in turn, and between every two of them a wall of weather that piled up where it met the next and set hard. The post that was
 * sent to watch it filled four years of log books in a week.
 */
public final class EverySeason extends Copy {
	private static final String[] SEASONS = {"spring", "summer", "autumn", "winter"};
	private static final Map<UUID, Long> GLASS = new HashMap<>();
	private static final Map<UUID, Integer> TURN = new HashMap<>();
	private static MobType snowcomer;
	private static MobType sunstruck;
	private static MobType body;

	public EverySeason() {
		super("8", "Every Season", 43, 0xD9A54A);
	}

	@Override
	public String arrival() {
		return "Snow on one shoulder. Sun on the other.";
	}

	@Override
	public List<String> biomes() {
		return List.of(SEASONS);
	}

	@Override
	public List<String> rock() {
		return List.of("stone", "deepslate", "cc:pressed_gale");
	}

	@Override
	public String bossPlace() {
		return "season_almanac_wheel";
	}

	@Override
	public Land land(long seed, Ground original) {
		return new Calendar(seed, original);
	}

	/** Which season a spot is in, read from its biome, or -1 outside this copy. */
	private static int seasonAt(ServerLevel level, BlockPos pos) {
		Holder<Biome> biome = level.getBiome(pos);
		for (int i = 0; i < SEASONS.length; i++) {
			if (biome.is(ResourceKey.create(Registries.BIOME, Ids.of("copies/8/" + SEASONS[i])))) {
				return i;
			}
		}
		return -1;
	}

	/**
	 * The ground in strips. Each strip is 120 to 200 blocks across and runs a long way, bending a little. The original's heights
	 * are pulled up by the season: spring least, winter most. Where two strips meet a wall of pressed weather stands, up to eighty
	 * blocks high, leaning over like a wave about to break, with holes worn through it and a cloud caught on top.
	 */
	private static final class Calendar extends Echo {
		private static final int SPRING = 0, SUMMER = 1, AUTUMN = 2, WINTER = 3;
		private static final double WIDTH = 160, BLEND = 28;
		private static final double[] PULL = {1.45, 1.3, 1.75, 2.1};
		private final double cos, sin;
		private final int shift;
		private final BlockState rock = b("stone"), deep = b("deepslate"), bed = b("bedrock"), water = b("water"), ice = b("ice"), grass = b("grass_block"), dirt = b("dirt"),
			moss = b("moss_block"), mud = b("mud"), sand = b("sand"), sandstone = b("sandstone"), smooth = b("smooth_sandstone"), loam = b("cc:sunbaked_loam"), podzol = b("podzol"),
			coarse = b("coarse_dirt"), mould = b("cc:leafmould"), snow = b("snow_block"), rime = b("cc:rime_turf"), packed = b("packed_ice"), blue = b("blue_ice"), gale = b("cc:pressed_gale"),
			cloud = b("white_wool"), gravel = b("gravel"), cherryLog = b("cherry_log[axis=y]"), cherry = b("cherry_leaves[persistent=true]"), azalea = b("flowering_azalea_leaves[persistent=true]"),
			poplar = b("poplar_log[axis=y]"), orange = b("orange_poplar_leaves[persistent=true]"), red = b("red_poplar_leaves[persistent=true]"), yellow = b("yellow_poplar_leaves[persistent=true]"),
			litter = b("leaf_litter"), spruce = b("spruce_log[axis=y]"), bare = b("stripped_spruce_log[axis=y]"), spruceLeaves = b("spruce_leaves[persistent=true]"), layer = b("snow[layers=2]"),
			bone = b("bone_block[axis=y]"), hay = b("hay_block[axis=y]"), dead = b("dead_bush"), cactus = b("cactus"), pumpkin = b("pumpkin"), face = b("carved_pumpkin[facing=south]"),
			icicle = b("ice"), fern = b("fern"), firefly = b("firefly_bush");
		private final BlockState[] clay = {b("terracotta"), b("orange_terracotta"), b("yellow_terracotta"), b("red_terracotta"), b("white_terracotta"), b("brown_terracotta"), b("light_gray_terracotta")};
		private final BlockState[] flowers = {b("dandelion"), b("poppy"), b("cornflower"), b("oxeye_daisy"), b("allium"), b("azure_bluet"), b("lily_of_the_valley")};
		private final BlockState[] kept;

		Calendar(long seed, Ground original) {
			super(seed, original);
			double a = Noise.unit(Noise.hash(seed, 8, 8)) * Math.PI;
			cos = Math.cos(a);
			sin = Math.sin(a);
			shift = (int) (Noise.unit(Noise.hash(seed, 8, 9)) * 4);
			kept = new BlockState[] {moss, smooth, mould, snow};
		}

		@Override
		public boolean echo() {
			return false;
		}

		@Override
		public boolean original() {
			return false;
		}

		/** Where a column falls among the strips. */
		private final class Here {
			final int season;
			final int ground;
			final int pond;
			final long edge;
			final double off;
			final double along;
			final double height;

			Here(int x, int z) {
				double u = x * cos + z * sin + 55 * Noise.layers(seed ^ 12, x, z, 520, 2);
				along = -x * sin + z * cos;
				long k = (long) Math.floor(u / WIDTH);
				if (u < edge(k)) {
					k--;
				} else if (u >= edge(k + 1)) {
					k++;
				}
				season = season(k);
				double left = u - edge(k), right = edge(k + 1) - u;
				edge = left < right ? k : k + 1;
				off = u - edge(edge);
				int other = season(left < right ? k - 1 : k + 1);
				int base = smooth(x, z);
				double own = raw(x, z, season, base);
				double gap = Math.abs(off);
				if (gap < BLEND) {
					double t = gap / BLEND;
					own = Noise.mix((own + raw(x, z, other, base)) / 2, own, t * t * (3 - 2 * t));
				}
				int top = (int) Math.round(Math.min(250, Math.max(12, own)));
				int dig = 0;
				if (season == SPRING && top > 65) {
					double n = Noise.at(seed ^ 30, x, z, 55);
					dig = n > 0.5 ? Math.min(4, (int) ((n - 0.5) * 26)) : 0;
				}
				pond = dig;
				ground = top - dig;
				height = wallHeight(edge, along);
			}

			/** Whether the wall of weather fills this block. */
			boolean wall(int y) {
				double h = y - ground - pond;
				if (h <= 0 || height <= 0 || h > height) {
					return false;
				}
				double t = h / height;
				double lean = ((Noise.hash(seed, edge, 44) & 1) == 0 ? 1 : -1) * (7 + 5 * Noise.unit(Noise.hash(seed, edge, 45))) * t * t;
				double width = (5.5 + 2.5 * Noise.at(seed ^ 42 ^ edge, along, 0, 45)) * (1 - 0.78 * t) + 0.8 + 1.1 * Noise.at(seed ^ 43, along, y, 11);
				if (Math.abs(off - lean) >= width) {
					return false;
				}
				// Holes the wind has worn right through.
				return h < 6 || t > 0.85 || Noise.at(seed ^ 46 ^ edge, along, y * 1.4, 18) < 0.56;
			}

			int top() {
				int roof = (int) Math.min(300, ground + pond + height);
				for (int y = roof; y > ground; y--) {
					if (wall(y)) {
						return y;
					}
				}
				return ground;
			}
		}

		private double edge(long k) {
			return k * WIDTH + 20 * (2 * Noise.unit(Noise.hash(seed, k, 13)) - 1);
		}

		private int season(long k) {
			return Math.floorMod(k + shift, 4);
		}

		private double wallHeight(long edge, double along) {
			double open = Noise.step(-0.55, -0.32, Noise.at(seed ^ 41 ^ edge * 31, along, 0, 150));
			return open <= 0 ? 0 : (34 + 46 * (0.5 + 0.5 * Noise.layers(seed ^ 40 ^ edge * 17, along, 0, 120, 2))) * open;
		}

		/** The ground a season would make of the original's height here. */
		private double raw(int x, int z, int season, int base) {
			double up = base <= 63 ? base : 63 + (base - 63) * PULL[season];
			return switch (season) {
				case SPRING -> up + 5 * Noise.at(seed ^ 31, x, z, 46);
				case SUMMER -> {
					double n = Noise.layers(seed ^ 32, x, z, 230, 2);
					// Mesas in steps of seven, with dunes between them.
					yield up + (n > 0.12 ? Math.floor((n - 0.12) * 130 / 7) * 7 + 7 : 0) + 5 * Noise.ridge(seed ^ 33, x, z, 40);
				}
				case AUTUMN -> up + 36 * Math.pow(Noise.ridge(seed ^ 34, x, z, 190), 3) + 4 * Noise.at(seed ^ 35, x, z, 30);
				default -> {
					double r = Noise.ridge(seed ^ 36, x, z, 120);
					yield up + 12 * r + 70 * Math.pow(Math.max(0, r - 0.55) / 0.45, 2);
				}
			};
		}

		@Override
		protected int reshape(int x, int z, int base) {
			return new Here(x, z).top();
		}

		@Override
		public int surface(int x, int z) {
			return new Here(x, z).top();
		}

		@Override
		public int biome(int x, int z) {
			double u = x * cos + z * sin + 55 * Noise.layers(seed ^ 12, x, z, 520, 2);
			long k = (long) Math.floor(u / WIDTH);
			if (u < edge(k)) {
				k--;
			} else if (u >= edge(k + 1)) {
				k++;
			}
			return season(k);
		}

		@Override
		public void column(Column c) {
			Here h = new Here(c.x, c.z);
			int g = h.ground;
			c.fill(c.minY, 0, deep);
			c.fill(1, g, rock);
			caves(c, g, 0.10);
			c.set(c.minY, bed);
			// Every year it went through is pressed into the rock, one thin bed to a season.
			int wob = (int) (3 * Noise.at(seed ^ 37, c.x, c.z, 70));
			for (int y = 4; y < g - 8; y++) {
				if (Math.floorMod(y + wob, 13) == 0 && c.solid(y)) {
					c.set(y, kept[Math.floorMod(Math.floorDiv(y + wob, 13), 4)]);
				}
			}
			switch (h.season) {
				case SPRING -> {
					c.fill(g - 3, g - 1, dirt);
					double n = Noise.at(seed ^ 38, c.x, c.z, 30);
					c.set(g, n > 0.35 ? moss : grass);
					if (h.pond > 0) {
						c.fill(g - 1, g, mud);
						c.fill(g + 1, g + h.pond, water);
					} else if (Noise.at(seed ^ 30, c.x, c.z, 55) > 0.44) {
						c.set(g, mud);
					}
				}
				case SUMMER -> {
					if (Noise.layers(seed ^ 32, c.x, c.z, 230, 2) > 0.1 && g > 70) {
						for (int y = g - 26; y < g; y++) {
							c.set(y, clay[Math.floorMod(Math.floorDiv(y, 3) + (int) (2 * Noise.at(seed ^ 39, c.x, c.z, 300)), clay.length)]);
						}
						c.set(g, loam);
					} else {
						c.fill(g - 5, g - 1, sandstone);
						c.set(g, Noise.at(seed ^ 40, c.x, c.z, 26) > 0.3 ? loam : sand);
					}
				}
				case AUTUMN -> {
					c.fill(g - 3, g - 1, dirt);
					double n = Noise.at(seed ^ 41, c.x, c.z, 24);
					c.set(g, g > 150 ? gravel : n > 0.3 ? mould : n < -0.35 ? coarse : podzol);
				}
				default -> {
					c.fill(g - 2, g, snow);
					if (g > 165) {
						c.fill(g - 3, g, packed);
						if (Noise.ridge(seed ^ 36, c.x, c.z, 120) > 0.93) {
							c.set(g, blue);
						}
					} else if (Noise.at(seed ^ 42, c.x, c.z, 34) > 0.2) {
						c.set(g, rime);
					}
				}
			}
			if (g < 62) {
				c.fill(g + 1, 62, water);
				if (h.season == WINTER) {
					c.set(62, ice);
				}
			}
			if (h.height <= 0) {
				return;
			}
			int seasonA = season(h.edge - 1), seasonB = season(h.edge);
			int band = (int) (4 * Noise.at(seed ^ 47, h.along, 0, 60));
			int roof = (int) Math.min(300, g + h.pond + h.height);
			for (int y = g + 1; y <= roof; y++) {
				if (h.wall(y)) {
					int b = Math.floorMod(y + band, 9);
					c.set(y, b == 5 ? kept[seasonA] : b == 7 ? kept[seasonB] : b == 8 ? packed : gale);
				}
			}
			// A cloud caught on the top of the wall and kept there.
			if (h.height > 24 && Math.abs(h.off) < 16) {
				double n = Noise.at(seed ^ 48, c.x, c.z, 26);
				if (n > 0) {
					int low = (int) Math.min(306, g + h.pond + h.height + 9);
					c.fill(low, Math.min(316, low + (int) (n * 7)), cloud);
				}
			}
		}

		@Override
		public void dress(Dresser d) {
			d.scatter(1.4, SPRING, (x, y, z) -> {
				Block under = d.get(x, y - 1, z).getBlock();
				if (under != grass.getBlock() && under != moss.getBlock()) {
					return;
				}
				int roll = d.random.nextInt(10);
				if (roll < 3) {
					// Blossom out before the leaves, as if it had been told.
					int trunk = d.range(4, 6);
					d.beam(x, y - 1, z, x + d.range(-2, 2), y + trunk, z + d.range(-2, 2), 0.6, 0.4, cherryLog);
					d.blob(x, y + trunk + 1, z, 3.2, 2.2, 3.2, 0.35, true, d.random.nextBoolean() ? cherry : azalea);
				} else if (roll < 8) {
					BlockState flower = flowers[d.random.nextInt(flowers.length)];
					d.patch(x, y, z, 3, 10, flower);
				} else {
					d.patch(x, y, z, 2, 6, fern);
				}
			});
			d.scatter(0.7, SUMMER, (x, y, z) -> {
				Block under = d.get(x, y - 1, z).getBlock();
				int roll = d.random.nextInt(10);
				if (under == sand.getBlock() && roll < 4) {
					d.post(x, y, z, d.range(2, 4), cactus);
				} else if (roll < 6) {
					// The ribs of something that died of the heat on the second day.
					double a = d.random.nextDouble() * Math.PI;
					for (int i = -2; i <= 2; i++) {
						d.arch(x + (int) Math.round(Math.cos(a) * i * 2), y, z + (int) Math.round(Math.sin(a) * i * 2), a + Math.PI / 2, 6 - Math.abs(i), 5 - Math.abs(i), 0.45, bone);
					}
				} else if (roll < 8) {
					d.blob(x, y, z, 1.6, 1.3, 1.6, 0.1, true, hay);
				} else {
					d.patch(x, y, z, 3, 5, dead);
				}
			});
			d.scatter(1.3, AUTUMN, (x, y, z) -> {
				int roll = d.random.nextInt(10);
				if (roll < 4) {
					int trunk = d.range(7, 12);
					d.post(x, y - 1, z, trunk + 1, poplar);
					BlockState leaves = roll == 0 ? red : roll == 1 ? yellow : orange;
					d.blob(x, y + trunk - 2, z, 2.0, 4.5, 2.0, 0.25, true, leaves);
					d.blob(x + 1, y, z, 2.6, 0.9, 2.6, 0.4, true, leaves);
				} else if (roll < 7) {
					// Leaves banked up against nothing, as if a wall had stood here once.
					d.blob(x, y, z, d.range(2.0, 3.6), d.range(1.0, 2.0), d.range(2.0, 3.6), 0.3, true, d.random.nextBoolean() ? orange : red);
				} else if (roll < 9) {
					d.patch(x, y, z, 4, 12, litter);
				} else {
					d.patch(x, y, z, 3, 3, pumpkin);
				}
			});
			d.scatter(1.0, WINTER, (x, y, z) -> {
				int roll = d.random.nextInt(10);
				if (roll < 3) {
					d.conifer(x, y, z, d.range(8, 13), 2.6, spruce, spruceLeaves);
					d.patch(x, y, z, 3, 8, layer);
				} else if (roll < 5) {
					// A tree that lost every leaf at once.
					int trunk = d.range(6, 9);
					d.post(x, y - 1, z, trunk + 1, bare);
					for (int i = 0; i < 5; i++) {
						double a = i * 1.3 + d.random.nextDouble();
						d.beam(x, y + trunk - i, z, x + Math.cos(a) * 3.5, y + trunk - i + 2.5, z + Math.sin(a) * 3.5, 0.4, 0.3, bare);
					}
				} else if (roll < 8) {
					d.spike(x, y, z, d.range(1.2, 2.4), d.range(7, 20), d.range(-3.0, 3.0), d.range(-3.0, 3.0), packed);
				} else if (roll < 9) {
					// Somebody made a snowman on Monday. It is still Monday for the snowman.
					d.set(x, y, z, snow);
					d.set(x, y + 1, z, snow);
					d.set(x, y + 2, z, face);
				} else {
					d.patch(x, y, z, 4, 10, layer);
				}
			});
			// Icicles hang from the underside of the walls where they lean out.
			d.scatter(2, -1, (x, y, z) -> {
				for (int dy = 6; dy < 60; dy++) {
					if (d.get(x, y + dy, z).getBlock() == gale.getBlock() && d.get(x, y + dy - 1, z).isAir()) {
						d.hang(x, y + dy - 1, z, d.range(2, 5), icicle);
						return;
					}
				}
			});
			d.scatter(0.25, SUMMER, (x, y, z) -> d.patch(x, y, z, 2, 2, firefly));
		}
	}

	@Override
	protected void content(Kit kit) {
		Acts act = kit.acts();
		kit.block("pressed_gale", "Pressed Gale", 2.2, 0, "Wind that piled up against the next season and set. There is a whole storm in one block.");
		kit.block("rime_turf", "Rime Turf", 0.9, 0, "Grass that froze between one step and the next.");
		kit.block("leafmould", "Leafmould", 0.7, 0, "Three autumns of leaves pressed into one.");
		kit.block("sunbaked_loam", "Sunbaked Loam", 1.1, 0, "Cracked in a pattern somebody could read if they knew how.");
		kit.ore("hailstone", "Hailstone", 0, -32, 140, 0, Items.SNOWBALL, "It never melts. It never quite stops being cold either.");
		kit.ore("heatglass", "Heatglass", 1, -40, 90, 6, Items.GLOWSTONE_DUST, "Sand that had one summer too many and turned to glass in the ground.");
		kit.ore("leaf_copper", "Leaf Copper", 2, -64, 50, 0, Items.COPPER_NUGGET, "It comes out of the rock in thin curled sheets, like leaves in a gutter.");
		kit.ore("thaw", "Thaw", 3, -64, 10, 3, Items.PRISMARINE_CRYSTALS, "Always wet. Always just about to be spring.");
		kit.part("almanac_leaf", "Last Leaf of the Almanac", Items.PAPER, "Tomorrow's weather, for every day there will ever be. It is all written on the same line.");

		kit.armour("four_quarters", "Four Quarters", new String[] {"Budding Hood", "Midsummer Coat", "Leaf-Fall Breeches", "Snowline Boots"}, 0xC89040, 1.0,
				"No two pieces were made in the same weather.", STRENGTH, 20, HEALTH_REGEN, 8)
			.two("Dressed for anything. +25 Health Regen.", HEALTH_REGEN, 25)
			.four("The Turn of the Year: the set goes round the year once a minute. Spring mends you, summer adds Strength, autumn adds Crit Damage and winter adds Defense.", STRENGTH, 30)
			.always(player -> {
				switch ((int) (Tasks.tick() / 300 % 4)) {
					case 0 -> Acts.heal(player, 0.02);
					case 1 -> act.buff(player, "four_quarters", 1.5, STRENGTH, 70);
					case 2 -> act.buff(player, "four_quarters", 1.5, CRIT_DAMAGE, 45);
					default -> act.buff(player, "four_quarters", 1.5, DEFENSE, 110);
				}
			}).winged().make();

		kit.gear("equinox", "Equinox", ItemKind.SWORD, true, "The day and the night were the same length once, here. It was a Tuesday.",
			List.of(Kit.click("Even Shares", 50, 5, "A cut in front of you, split down the middle. What is on your left freezes and what is on your right burns.", player -> {
				Vec3 look = com.civilcraft.slayer.Kit.flat(player.getLookAngle());
				Gear.slash(player, 0x9CD8FF, 6.5, 120);
				for (LivingEntity each : Gear.nearby(player.level(), player.position(), 6.5, Gear.enemies(player))) {
					Vec3 to = com.civilcraft.slayer.Kit.flat(each.position().subtract(player.position()));
					if (to.dot(look) < 0) {
						continue;
					}
					if (look.x * to.z - look.z * to.x < 0) {
						act.strike(player, each, 200);
						each.setTicksFrozen(Math.max(each.getTicksFrozen(), 160));
						Acts.effect(each, MobEffects.SLOWNESS, 3, 3);
					} else {
						act.strike(player, each, 240);
						each.igniteForSeconds(4);
					}
				}
				Acts.sound(player, "block.fire.extinguish", 0.8, 1.2);
			})), DAMAGE, 205, STRENGTH, 90, CRIT_DAMAGE, 45);
		kit.gear("hail_lance", "Hail Lance", ItemKind.SPEAR, false, "It was left out in the hail and the hail stuck.",
			List.of(Kit.click("Hail Front", 45, 6, "A storm walks out from you along the way you face. Six falls of hail, each a little further and a little later.", player -> {
				Vec3 look = com.civilcraft.slayer.Kit.flat(player.getLookAngle());
				for (int i = 1; i <= 6; i++) {
					Vec3 at = player.position().add(look.scale(i * 2.2));
					act.blast(player, at, 0xDCEEFF, 2.0, 6 + i * 4, 150, hit -> hit.forEach(each -> Acts.effect(each, MobEffects.SLOWNESS, 2, 2)));
				}
				Acts.sound(player, "block.powder_snow.break", 1, 0.6);
			})), DAMAGE, 178, STRENGTH, 80, SPEED, 12);
		kit.gear("windfall_axe", "Windfall Axe", ItemKind.AXE, false, "For trees the wind has already started on.",
			List.of(Kit.onKill("Windfall", 1, "A kill shakes everything near it loose: it goes up like leaves and comes down a second later, hard.", (player, dead) -> {
				Vec3 at = dead.position();
				List<LivingEntity> lifted = Gear.nearby(player.level(), at, 6, Gear.enemies(player));
				lifted.stream().filter(each -> !Gear.resistsControl(each)).forEach(each -> Acts.effect(each, MobEffects.LEVITATION, 1.1, 4));
				Acts.sound(player, "block.azalea_leaves.break", 1.2, 0.7);
				Tasks.later(26, () -> lifted.stream().filter(LivingEntity::isAlive).forEach(each -> act.strike(player, each, 230)));
			})), DAMAGE, 238, STRENGTH, 95);
		kit.gear("turning_bow", "Turning Bow", ItemKind.BOW, false, "Strung in spring. Drawn in winter. Same afternoon.",
			List.of(Kit.onHit("The Year Turns", 0, "Every arrow brings the next season to what it hits: spring pollen that poisons, summer fire, autumn that weakens and winter that freezes.", (player, target) -> {
				int turn = TURN.merge(player.getUUID(), 1, Integer::sum) % 4;
				switch (turn) {
					case 0 -> Acts.effect(target, MobEffects.POISON, 3, 2);
					case 1 -> target.igniteForSeconds(3);
					case 2 -> Acts.effect(target, MobEffects.WEAKNESS, 4, 2);
					default -> {
						target.setTicksFrozen(Math.max(target.getTicksFrozen(), 160));
						Acts.effect(target, MobEffects.SLOWNESS, 2, 2);
					}
				}
			})), DAMAGE, 168, STRENGTH, 78, CRIT_CHANCE, 11);
		kit.gear("weathervane", "Weathervane", ItemKind.STAFF, false, "It turns to face whatever is coming, and then it points.",
			List.of(Kit.click("Gale", 65, 6, "A gale goes out twelve blocks ahead and carries every enemy in its way to the far end.", player -> {
				Vec3 from = player.getEyePosition().add(0, -0.5, 0), end = from.add(com.civilcraft.slayer.Kit.flat(player.getLookAngle()).scale(12));
				for (LivingEntity each : Gear.along(player, from, end, 2.4)) {
					act.strike(player, each, 160);
					if (!Gear.resistsControl(each)) {
						Vec3 way = end.subtract(each.position());
						each.setDeltaMovement(way.multiply(0.16, 0, 0.16).add(0, 0.35, 0));
						each.needsSync = true;
					}
				}
				com.civilcraft.vfx.Beam.fire(player.level(), from, end, new com.civilcraft.vfx.Beam.Options(0xE8F4FF, 0.9f, 8, false));
				Acts.sound(player, "entity.breeze.wind_burst", 1, 0.8);
			})), DAMAGE, 88, INTELLIGENCE, 212);

		kit.tool(ItemKind.PICKAXE, "rime_pick", "Rime Pick", "Frost grows back on it while you watch.", null, DEFENSE, 12);
		kit.tool(ItemKind.TOOL_AXE, "leafsplitter", "Leafsplitter", "It was made for one tree and that tree never stopped dropping leaves.", null, STRENGTH, 14);
		kit.tool(ItemKind.SHOVEL, "snowline_spade", "Snowline Spade", "Dig down far enough and you are in summer.", null, SPEED, 6);
		kit.tool(ItemKind.HOE, "harvest_hook", "Harvest Hook", "Sow and reap in the same swing. It saves time.", null, HEALTH, 30);
		kit.tool(ItemKind.FISHING_ROD, "ice_hole_rod", "Ice-Hole Rod", "The hole froze over while the float was still in it.", null, SPEED, 6);

		kit.charm("falling_glass", "Falling Glass", Items.CLOCK, "A barometer from the weather post. The needle has been round the dial so often it has worn a groove.",
			"When you fall under a third of your health the glass drops: Resistance and Regeneration for five seconds. Once a minute.", player -> {
				if (Vitals.hp(player) < Vitals.maxHp(player) / 3 && Tasks.tick() - GLASS.getOrDefault(player.getUUID(), -9999L) > 1200) {
					GLASS.put(player.getUUID(), (long) Tasks.tick());
					Acts.effect(player, MobEffects.RESISTANCE, 5, 2);
					Acts.effect(player, MobEffects.REGENERATION, 5, 2);
					Acts.sound(player, "block.amethyst_block.chime", 1, 0.6);
				}
			}, HEALTH, 50, DEFENSE, 25);
		kit.charm("pressed_flower", "Pressed Flower", Items.POPPY, "Picked in four seasons. Pressed in a week.",
			"What you stand on decides. Snow and ice give Defense, sand and clay give Speed, fallen leaves give Crit Damage and grass mends you.", player -> {
				String under = net.minecraft.core.registries.BuiltInRegistries.BLOCK.getKey(player.level().getBlockState(player.blockPosition().below()).getBlock()).getPath();
				if (under.contains("snow") || under.contains("ice") || under.equals("rime_turf")) {
					act.buff(player, "pressed_flower", 1.5, DEFENSE, 60);
				} else if (under.contains("sand") || under.contains("terracotta") || under.equals("sunbaked_loam")) {
					act.buff(player, "pressed_flower", 1.5, SPEED, 25);
				} else if (under.contains("leaves") || under.contains("podzol") || under.equals("leafmould") || under.equals("leaf_litter")) {
					act.buff(player, "pressed_flower", 1.5, CRIT_DAMAGE, 30);
				} else if (under.contains("grass") || under.contains("moss")) {
					Acts.heal(player, 0.01);
				}
			}, STRENGTH, 22, CRIT_CHANCE, 4);
		kit.food("harvest_pie", "Harvest Pie", Items.PUMPKIN_PIE, "Baked for a winter that came the next morning.", "Eat", "+120 Health for a minute.", 30,
			player -> act.buff(player, "harvest_pie", 60, HEALTH, 120), "minecraft:pumpkin", 1, "minecraft:wheat", 2);
		kit.food("meltwater", "Meltwater", Items.POTION, "Off the last snow. It is the coldest thing you will ever drink.", "Drink",
			"Puts you out, heals 15% of your health and keeps fire off you for a minute.", 25, player -> {
				player.clearFire();
				Acts.heal(player, 0.15);
				Acts.effect(player, MobEffects.FIRE_RESISTANCE, 60, 1);
			}, "minecraft:snowball", 3, "minecraft:glass_bottle", 1);
		kit.odd("weathercock", "Weathercock", Items.FEATHER, "A tin cockerel off the roof of the weather post. It has not been still since.",
			Kit.click("Turn to the Wind", 0, 30, "A gust takes you a long way the way you face and lets you down slowly.", player -> {
				Acts.leap(player, 2.8, 1.0);
				Acts.effect(player, MobEffects.SLOW_FALLING, 6, 1);
				Acts.sound(player, "entity.breeze.wind_burst", 1, 1.2);
			}));

		creatures(kit);
		site("season_weather_post", "The Weather Post", 4, "season_snowcomer", "season_sunstruck", "season_leaf_heap");
		site("season_orchard", "The Orchard of the Year", 4, "season_leaf_heap", "season_leaf_heap", "season_sunstruck");
		site("season_drift_house", "The House in the Drift", 3, "season_snowcomer", "season_snowcomer", "season_leaf_heap");
		kit.loot("season_weather_post", Loot.drop("minecraft:paper", 4, 12, 0.8), Loot.drop("meltwater", 1, 2, 0.6), Loot.drop("division_scrap", 1, 3, 0.4), Loot.rare("falling_glass", 0.02));
		kit.loot("season_orchard", Loot.drop("harvest_pie", 1, 3, 0.7), Loot.drop("minecraft:apple", 2, 6, 0.7), Loot.drop("minecraft:gold_ingot", 2, 6, 0.4), Loot.rare("pressed_flower", 0.02));
		kit.loot("season_drift_house", Loot.drop("minecraft:iron_ingot", 3, 10, 0.6), Loot.drop("meltwater", 1, 2, 0.5), Loot.drop("crew_tag", 1, 1, 0.06), Loot.rare("weathercock", 0.01));
		kit.loot("season_almanac_wheel", Loot.drop("minecraft:gold_ingot", 4, 12, 0.6), Loot.drop("harvest_pie", 2, 4, 0.8));
	}

	private void creatures(Kit kit) {
		snowcomer = kit.creature(MobType.define("season_snowcomer", EntityTypes.STRAY).name("Snowcomer").hp(24).equip(EquipmentSlot.MAINHAND, "minecraft:bow").every(40, mob -> {
			// It brings its own winter wherever it walks.
			for (ServerPlayer player : ((ServerLevel) mob.level()).players()) {
				if (player.distanceToSqr(mob) < 36) {
					player.setTicksFrozen(Math.min(130, player.getTicksFrozen() + 70));
					Acts.effect(player, MobEffects.SLOWNESS, 1.2, 1);
				}
			}
		}), Look.suit("season_snowcomer").withHead());
		sunstruck = kit.creature(MobType.define("season_sunstruck", EntityTypes.HUSK).name("Sunstruck").hp(30).speed(1.15).every(100, mob -> {
			// Now and then it catches light, and it does not mind who else does.
			if (mob.getTarget() != null && mob.getTarget().distanceToSqr(mob) < 9) {
				mob.igniteForSeconds(3);
				mob.getTarget().igniteForSeconds(3);
				Acts.sound(mob, "item.firecharge.use", 0.8, 0.8);
			}
		}), Look.suit("season_sunstruck").withHead());
		MobType heap = kit.creature(MobType.define("season_leaf_heap", EntityTypes.ZOMBIE).name("Leaf Heap").hp(22).speed(1.2).every(10, mob -> {
			// Hit it and it comes apart and blows somewhere else.
			if (mob.hurtTime == 9) {
				for (int tries = 0; tries < 6; tries++) {
					double a = mob.getRandom().nextDouble() * Math.PI * 2;
					BlockPos spot = BlockPos.containing(mob.getX() + Math.cos(a) * 6, mob.getY(), mob.getZ() + Math.sin(a) * 6);
					for (int dy = 3; dy >= -3; dy--) {
						BlockPos feet = spot.above(dy);
						if (mob.level().getBlockState(feet).isAir() && mob.level().getBlockState(feet.above()).isAir() && mob.level().getBlockState(feet.below()).isSolid()) {
							Acts.ring((ServerLevel) mob.level(), mob.position(), Blk.of("orange_poplar_leaves"), 6, 1, 0.3f, 16);
							mob.teleportTo(feet.getX() + 0.5, feet.getY(), feet.getZ() + 0.5);
							Acts.sound(mob, "block.azalea_leaves.break", 1, 1.2);
							return;
						}
					}
				}
			}
		}), Look.suit("season_leaf_heap").withHead());
		MobType observer = kit.creature(MobType.define("season_observer", EntityTypes.PILLAGER).name("The Duty Observer").hp(42).scale(1.1).equip(EquipmentSlot.MAINHAND, "minecraft:crossbow").every(160, mob -> {
			// It takes a reading on you. A second later the weather it wrote down arrives.
			LivingEntity target = mob.getTarget();
			if (target instanceof ServerPlayer player && player.distanceToSqr(mob) < 900) {
				Vec3 at = player.position();
				Telegraph.circle((ServerLevel) mob.level(), at, 2.6, 26, 0xDCEEFF).onFire(() -> {
					if (player.isAlive() && player.position().distanceTo(at) < 2.6) {
						Damage.deal(player, mob, Hit.mob(Vitals.maxHp(player) * 0.12));
						Acts.effect(player, MobEffects.SLOWNESS, 2, 2);
					}
					Acts.sound((ServerLevel) mob.level(), at, "block.powder_snow.break", 1.2, 0.5);
				});
				Acts.sound(mob, "item.book.page_turn", 1, 0.9);
			}
		}), Look.suit("season_observer").withHead());
		local(snowcomer, 4);
		local(sunstruck, 4);
		local(heap, 5);
		hunter(observer);
		body = kit.creature(CopyBoss.body("season_almanac", "The Almanac", EntityTypes.SKELETON, 2.4), null);
	}

	@Override
	public CopyBoss boss(ServerLevel level, Vec3 centre, int participants) {
		return new Almanac(this, level, centre, participants);
	}

	/** Each season in its own sound, and winter gets into you. */
	@Override
	public void breathe(ServerPlayer player, ServerLevel level) {
		int season = seasonAt(level, player.blockPosition());
		if (season == 3) {
			player.setTicksFrozen(Math.min(130, player.getTicksFrozen() + 60));
		}
		if (season >= 0 && level.getRandom().nextInt(5) == 0) {
			String[] sounds = {"weather.rain", "block.fire.ambient", "block.azalea_leaves.break", "block.powder_snow.step"};
			Vec3 off = player.position().add(level.getRandom().nextGaussian() * 6, 1, level.getRandom().nextGaussian() * 6);
			Acts.sound(level, off, sounds[season], 0.4, 0.9);
		}
	}

	/**
	 * The Almanac. It knows what the weather will be and it is always right because it is the weather. It turns the year round
	 * the floor a quarter at a time, scatters leaf fall, leaves only its own shadow cool on the dog days and at the end brings
	 * the first frost in from the edge in three steps.
	 */
	private static final class Almanac extends CopyBoss {
		private static final int[] COLOURS = {0xF4A8C8, 0xFFD050, 0xE07828, 0xBFE4FF};
		private int turn;

		Almanac(Copy copy, ServerLevel level, Vec3 centre, int participants) {
			super(copy, body, level, centre, participants, rare("pressed_flower", 0.08), rare("weathercock", 0.04));
			basicAttack(pct(11), 1.6);
			move(quarters(), 1.4, 12);
			move(Moves.barrage("Hail", 9, 9, pct(17)), 1.2, 9);
			move(circles("Leaf Fall", 0xE07828, 1.8, 18, Blk.of("orange_poplar_leaves"), target -> {
				List<Vec3> spots = new ArrayList<>();
				for (Vec3 each : everyone()) {
					spots.addAll(round(each, 4, 3.2, boss().getRandom().nextDouble() * 6));
					spots.add(each);
				}
				return spots;
			}), 1.3, 10);
			move(dogDays(), 1.8, 15);
			move(Moves.charge("Gale Front", 20, 3, pct(25)), 1.2, 11);
			move(frost().fromPhase(2), 1.6, 16);
			phase(0.6, () -> {
				say("&7It turns a page. Somebody comes in out of the snow.");
				call(snowcomer, 3, 9);
			});
			phase(0.3, () -> {
				say("&cIt has skipped to the end of the year.");
				call(sunstruck, 2, 9);
			});
		}

		/** The floor in four quarters, going off one after another round the year. The safe one is always the one that has just gone. */
		private Move quarters() {
			return Move.of("Four Quarters", (fight, target, windup) -> {
				int start = turn++ % 4;
				for (int i = 0; i < 4; i++) {
					int season = (start + i) % 4;
					double a = Math.PI / 2 * season;
					Vec3 way = new Vec3(Math.cos(a), 0, Math.sin(a));
					fight.after(i * 14, () -> {
						Telegraph mark = Telegraph.cone(level(), centre(), way, 90, 22, Math.max(16, windup), COLOURS[season]);
						fight.mark(mark, () -> fight.hit(mark, pct(24), 0.5, centre()));
					});
				}
			});
		}

		/** The sun comes out over the whole place. The only shade is the Almanac's own shadow, thrown off to one side. */
		private Move dogDays() {
			return Move.of("Dog Days", (fight, target, windup) -> {
				double a = boss().getRandom().nextDouble() * Math.PI * 2;
				Vec3 shade = boss().position().add(Math.cos(a) * 8, 0, Math.sin(a) * 8);
				Telegraph.circle(level(), centre(), 22, windup, 0xFFC040);
				Telegraph safe = Telegraph.circle(level(), shade, 3.5, windup, 0x302018);
				fight.mark(safe, () -> {
					for (ServerPlayer player : present()) {
						if (player.position().distanceTo(shade) > 3.8) {
							Damage.deal(player, boss(), Hit.mob(damage(pct(30))).knockback(0));
							player.igniteForSeconds(3);
						}
					}
					Acts.sound(level(), centre(), "item.firecharge.use", 2, 0.6);
				});
			});
		}

		/** The first frost walks in from the edge in three rings, each a little nearer the middle. */
		private Move frost() {
			return Move.of("First Frost", (fight, target, windup) -> {
				double[][] rings = {{15, 22}, {9, 15}, {3, 9}};
				for (int i = 0; i < rings.length; i++) {
					double inner = rings[i][0], outer = rings[i][1];
					fight.after(i * 18, () -> {
						Telegraph mark = Telegraph.ring(level(), centre(), inner, outer, Math.max(16, windup - 6), 0xBFE4FF);
						fight.mark(mark, () -> {
							for (ServerPlayer player : fight.hit(mark, pct(22), 0.2, centre())) {
								player.setTicksFrozen(Math.max(player.getTicksFrozen(), 120));
								Acts.effect(player, MobEffects.SLOWNESS, 2, 3);
							}
						});
					});
				}
			});
		}

		@Override
		protected void dress() {
			hideBody(boss());
			BlockState cover = Blk.of("brown_terracotta"), spine = Blk.of("dark_oak_planks"), page = Blk.of("white_concrete"), gold = Blk.of("gold_block");
			Body worn = Body.on(boss())
				.block(spine, 0, 0.9, 0, 0.5f, 1.8f, 0.5f).block(spine, 0, 0.15, 0, 1.6f, 0.3f, 1.2f)
				.block(cover, -1.05, 3.4, 0, 2.0f, 2.8f, 0.25f).block(cover, 1.05, 3.4, 0, 2.0f, 2.8f, 0.25f).block(spine, 0, 3.4, -0.05, 0.3f, 2.9f, 0.4f)
				.block(Blk.of("pink_concrete"), -1.0, 4.1, 0.2, 1.7f, 1.2f, 0.12f).block(Blk.of("lime_concrete"), 1.0, 4.1, 0.2, 1.7f, 1.2f, 0.12f)
				.block(Blk.of("orange_concrete"), -1.0, 2.75, 0.2, 1.7f, 1.2f, 0.12f).block(page, 1.0, 2.75, 0.2, 1.7f, 1.2f, 0.12f)
				.block(page, -1.0, 3.4, 0.08, 1.85f, 2.6f, 0.12f).block(page, 1.0, 3.4, 0.08, 1.85f, 2.6f, 0.12f)
				.block(Blk.of("red_wool"), 0.15, 1.8, 0.25, 0.18f, 1.6f, 0.06f)
				.block(gold, 0, 5.6, 0, 1.0f, 1.0f, 0.2f).block(Blk.of("shroomlight"), 0, 5.6, 0.12, 0.6f, 0.6f, 0.1f)
				.block(Blk.of("packed_ice"), -2.3, 4.8, 0, 0.5f, 0.5f, 0.5f).block(Blk.of("orange_poplar_leaves"), 2.3, 4.8, 0, 0.6f, 0.6f, 0.6f)
				.block(Blk.of("cherry_leaves"), -2.3, 2.0, 0, 0.6f, 0.6f, 0.6f).block(Blk.of("hay_block"), 2.3, 2.0, 0, 0.55f, 0.55f, 0.55f);
			worn.start();
			onCleanup(worn::stop);
		}
	}
}
