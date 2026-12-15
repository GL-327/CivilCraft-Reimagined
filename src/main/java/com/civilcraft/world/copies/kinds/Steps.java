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
import com.civilcraft.stats.damage.Damage;
import com.civilcraft.stats.damage.Hit;
import com.civilcraft.vfx.Beam;
import com.civilcraft.vfx.Erupt;
import com.civilcraft.vfx.Telegraph;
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
import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.BlockPos;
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
 * Copy 5, The Steps. Height came through in too few numbers, so the ground can only stand at a handful of levels and every slope
 * in the original became a stair. The hills are stepped, the lakes are square and the clouds are cut flat on top. A quarry crew came
 * to find one slope and dug until there was nothing left to dig.
 */
public final class Steps extends Copy {
	/** The rises from one level to the next, over and over. Every one is five to nine blocks. */
	private static final int[] RISES = {5, 7, 6, 9, 5, 8, 6, 9, 7};
	private static final int LOW = -64;
	/** For each height, the level at or under it. */
	private static final int[] FLOOR = new int[420];
	/** For each height, the level nearest it. */
	private static final int[] NEAR = new int[420];

	static {
		List<Integer> levels = new ArrayList<>();
		for (int y = 63, i = 0; y < LOW + FLOOR.length + 10; y += RISES[i++ % RISES.length]) {
			levels.add(y);
		}
		for (int y = 63, i = 0; y > LOW - 10; ) {
			y -= RISES[RISES.length - 1 - i++ % RISES.length];
			levels.add(y);
		}
		levels.sort(Integer::compare);
		for (int i = 0; i < FLOOR.length; i++) {
			int y = i + LOW, under = levels.getFirst(), near = levels.getFirst();
			for (int level : levels) {
				if (level <= y) {
					under = level;
				}
				if (Math.abs(level - y) < Math.abs(near - y)) {
					near = level;
				}
			}
			FLOOR[i] = under;
			NEAR[i] = near;
		}
	}

	private static MobType leveller;
	private static MobType plumbline;
	private static MobType body;

	public Steps() {
		super("5", "The Steps", 76, 0xC8B080);
	}

	/** The level at or under a height. */
	static int floor(int y) {
		return FLOOR[Math.clamp(y - LOW, 0, FLOOR.length - 1)];
	}

	/** The level {@code count} levels up from a level, or down when it is below nought. */
	static int up(int level, int count) {
		int y = level;
		for (int i = 0; i < Math.abs(count); i++) {
			y = count > 0 ? floor(nextAbove(y)) : floor(y - 1);
		}
		return y;
	}

	private static int nextAbove(int level) {
		int y = level + 1;
		while (floor(y) == level && y < LOW + FLOOR.length) {
			y++;
		}
		return y;
	}

	@Override
	public String arrival() {
		return "Mind the step. Mind the next one.";
	}

	@Override
	public List<String> biomes() {
		return List.of("steps_terraces", "steps_squares", "steps_quarry");
	}

	@Override
	public List<String> rock() {
		return List.of("cc:riserstone", "stone", "deepslate");
	}

	@Override
	public String bossPlace() {
		return "steps_plumb_works";
	}

	/** A structure stands on a level, like everything else here. */
	@Override
	public int level(int y) {
		return NEAR[Math.clamp(y - LOW, 0, NEAR.length - 1)];
	}

	/** His works are a pit, and the rim of it sits at the ground. */
	@Override
	public int bossSink() {
		return 10;
	}

	@Override
	public Land land(long seed, Ground original) {
		return new Stair(seed, original);
	}

	/**
	 * The original's hills pulled up by four fifths and then let down onto the nearest level under them. On the terraces the steps
	 * follow the old contours. On the squares the ground is read once every twelve blocks, so hills and lakes come out square. In
	 * the quarry the crew's pits go down in square benches and their spoil goes up beside them the same way.
	 */
	private static final class Stair extends Echo {
		private static final int TERRACES = 0;
		private static final int SQUARES = 1;
		private static final int QUARRY = 2;
		private static final int TILE = 12;
		private final BlockState stone = b("stone"), deep = b("deepslate"), riser = b("cc:riserstone"), kerb = b("cc:kerbstone"), cloud = b("cc:flatcloud"), grass = b("grass_block"),
			dirt = b("dirt"), sand = b("sand"), gravel = b("gravel"), water = b("water"), clay = b("clay"), bed = b("bedrock"), band = b("smooth_sandstone"), tuft = b("short_grass"),
			log = b("oak_log[axis=y]"), leaves = b("oak_leaves[persistent=true]"), spruce = b("spruce_log[axis=y]"), needles = b("spruce_leaves[persistent=true]"),
			pole = b("stripped_birch_log[axis=y]"), red = b("red_terracotta"), white = b("white_terracotta"), beam = b("stripped_spruce_log[axis=x]"), chain = b("iron_chain[axis=y]"),
			lamp = b("lantern"), cut = b("cc:riserstone");

		Stair(long seed, Ground original) {
			super(seed, original);
		}

		@Override
		public boolean echo() {
			return false;
		}

		private double wild(double x, double z) {
			return Noise.at(seed ^ 1, x, z, 280) + 0.3 * Noise.at(seed ^ 2, x, z, 80);
		}

		@Override
		public int biome(int x, int z) {
			double w = wild(x, z);
			return w > 0.2 ? SQUARES : w < -0.22 ? QUARRY : TERRACES;
		}

		/** The height the original's ground would have here, pulled up, before it is let down onto a level. */
		private double raw(int x, int z) {
			int base = smooth(x, z);
			return base <= 62 ? 62 - (62 - base) * 1.3 : 62 + (base - 62) * 1.8 + Noise.ridge(seed ^ 3, x, z, 210) * 32;
		}

		@Override
		protected int reshape(int x, int z, int base) {
			return floor((int) raw(x, z));
		}

		@Override
		public int surface(int x, int z) {
			return switch (biome(x, z)) {
				case SQUARES -> {
					int tx = Math.floorDiv(x, TILE), tz = Math.floorDiv(z, TILE);
					int level = floor((int) raw(tx * TILE + TILE / 2, tz * TILE + TILE / 2));
					double lift = Noise.unit(Noise.hash(seed, tx, tz, 31));
					yield level >= 63 && lift < 0.22 ? up(level, lift < 0.06 ? 2 : 1) : level;
				}
				case QUARRY -> quarry(x, z);
				default -> floor((int) Math.min(230, raw(x, z)));
			};
		}

		/** A square pit dug down in benches, or a square heap of spoil stacked up in them. */
		private int quarry(int x, int z) {
			Noise.Cell pit = Noise.cell(seed ^ 31, x, z, 150);
			int middle = floor((int) Math.max(63, raw((int) pit.x(), (int) pit.z())));
			double half = 36 + pit.roll(1) * 22, square = Math.max(Math.abs(x - pit.x()), Math.abs(z - pit.z()));
			if (square >= half) {
				return Math.max(middle, floor((int) raw(x, z)));
			}
			double in = 1 - square / half;
			return pit.roll(2) < 0.6 ? up(middle, -(int) (in * 10)) : up(middle, (int) (in * 8));
		}

		@Override
		public void column(Column c) {
			int top = surface(c.x, c.z);
			int biome = biome(c.x, c.z);
			c.fill(c.minY, 0, deep);
			c.fill(1, top, stone);
			caves(c, top, 0.09);
			c.set(c.minY, bed);
			// Riserstone for the faces of the steps, with a pale course at every level, so every cliff in the world lines up.
			for (int y = Math.max(1, top - 70); y < top; y++) {
				if (c.solid(y)) {
					c.set(y, floor(y) == y ? band : riser);
				}
			}
			if (top < 62) {
				c.set(top, biome == QUARRY ? gravel : sand);
				c.set(top - 1, clay);
				c.fill(top + 1, 62, water);
				clouds(c);
				return;
			}
			boolean edge = surface(c.x + 1, c.z) < top || surface(c.x - 1, c.z) < top || surface(c.x, c.z + 1) < top || surface(c.x, c.z - 1) < top;
			if (biome == QUARRY) {
				c.set(top, edge ? kerb : Noise.unit(Noise.hash(seed, c.x, c.z, 8)) < 0.2 ? gravel : riser);
			} else {
				c.fill(top - 2, top - 1, dirt);
				c.set(top, edge ? kerb : grass);
				if (!edge && Noise.unit(Noise.hash(seed, c.x, c.z, 9)) < 0.18) {
					c.set(top + 1, tuft);
				}
				if (biome == SQUARES && !edge) {
					pond(c, top);
				}
			}
			clouds(c);
		}

		/** Now and then a square of the squares holds a square of water, flush with the ground round it. */
		private void pond(Column c, int top) {
			int tx = Math.floorDiv(c.x, TILE), tz = Math.floorDiv(c.z, TILE);
			int lx = Math.floorMod(c.x, TILE), lz = Math.floorMod(c.z, TILE);
			if (Noise.unit(Noise.hash(seed, tx, tz, 33)) < 0.12 && lx >= 3 && lx <= TILE - 4 && lz >= 3 && lz <= TILE - 4) {
				c.fill(top - 2, top, water);
				c.set(top - 3, clay);
				c.set(top + 1, net.minecraft.world.level.block.Blocks.AIR.defaultBlockState());
			}
		}

		/** Square clouds, cut flat on top and stepped underneath, at levels like everything else. */
		private void clouds(Column c) {
			Noise.Cell sky = Noise.cell(seed ^ 51, c.x, c.z, 64);
			if (sky.roll(2) > 0.55) {
				return;
			}
			double half = 9 + sky.roll(1) * 15, square = Math.max(Math.abs(c.x - sky.x()), Math.abs(c.z - sky.z()));
			if (square >= half) {
				return;
			}
			int roof = up(floor(196), (int) (sky.roll(3) * 4));
			int under = roof - 2 - 2 * (int) ((1 - square / half) * 3);
			c.fill(under, roof, cloud);
		}

		@Override
		public void dress(Dresser d) {
			// On the squares the trees are square as well: a box of leaves on a post, and now and then a second box on the first.
			d.scatter(1.2, SQUARES, (x, y, z) -> {
				if (d.get(x, y - 1, z).getBlock() != grass.getBlock()) {
					return;
				}
				int trunk = d.range(3, 5), size = d.random.nextBoolean() ? 2 : 1;
				d.post(x, y, z, trunk + 1, log);
				box(d, x, y + trunk, z, size, size * 2 + 1, leaves);
				if (d.random.nextInt(3) == 0) {
					box(d, x, y + trunk + size * 2 + 1, z, size - 1 < 1 ? 1 : size - 1, 2, leaves);
				}
			});
			d.scatter(0.6, TERRACES, (x, y, z) -> {
				if (d.get(x, y - 1, z).getBlock() != grass.getBlock()) {
					return;
				}
				if (d.random.nextInt(3) == 0) {
					// A levelling staff, left standing where it was read.
					for (int i = 0; i < 4; i++) {
						d.set(x, y + i, z, i % 2 == 0 ? red : white);
					}
					d.set(x, y + 4, z, pole);
					return;
				}
				// A fir in tiers: squares getting smaller, like a hill.
				int tall = d.range(7, 10);
				d.post(x, y, z, tall, spruce);
				for (int tier = 0, r = 2; r >= 0; tier++, r--) {
					box(d, x, y + 3 + tier * 2, z, r, 1, needles);
				}
				d.set(x, y + tall, z, needles);
			});
			// The quarry's derricks, with a block of riserstone still on the chain.
			d.scatter(0.25, QUARRY, (x, y, z) -> {
				int reach = d.range(3, 5);
				d.post(x, y, z, 8, spruce);
				for (int i = 1; i <= reach; i++) {
					d.set(x + i, y + 7, z, beam);
				}
				int drop = d.range(2, 4);
				for (int i = 1; i <= drop; i++) {
					d.set(x + reach, y + 7 - i, z, chain);
				}
				d.set(x + reach, y + 6 - drop, z, cut);
				d.set(x, y + 8, z, lamp);
				box(d, x - 3, y, z + 2, 1, 2, cut);
			});
		}

		/** A square of {@code half} each way round a post, {@code tall} high, in air only. */
		private static void box(Dresser d, int x, int y, int z, int half, int tall, BlockState state) {
			for (int dx = -half; dx <= half; dx++) {
				for (int dz = -half; dz <= half; dz++) {
					for (int dy = 0; dy < tall; dy++) {
						d.soft(x + dx, y + dy, z + dz, state);
					}
				}
			}
		}
	}

	@Override
	protected void content(Kit kit) {
		Acts act = kit.acts();
		kit.block("riserstone", "Riserstone", 1.8, 0, "It breaks along the level lines and nowhere else.");
		kit.block("kerbstone", "Kerbstone", 2.0, 0, "Every step ends in one. Somebody set them very straight.");
		kit.block("flatcloud", "Flatcloud", 0.4, 0, "Cloud with its top planed off. You can stand on it, which is the trouble.");
		kit.ore("stepstone", "Stepstone", 0, -40, 170, 0, Items.FLINT, "Every face of it is flat. So is the inside.");
		kit.ore("plumbite", "Plumbite", 1, -48, 80, 0, Items.IRON_NUGGET, "Heavy, and it hangs straight down even when you hold it sideways.");
		kit.ore("cubic_tin", "Cubic Tin", 2, -64, 30, 0, Items.RAW_IRON, "It breaks into cubes. The cubes break into cubes.");
		kit.ore("level_salt", "Level Salt", 3, -64, 8, 4, Items.SUGAR, "A salt crystal flat as still water. The bubble in it sits dead in the middle.");
		kit.part("plumb_weight", "Foreman's Plumb", Items.GOLD_NUGGET, "It has never once hung crooked. He would not have allowed it.");

		kit.armour("terrace", "Terrace Plate", new String[] {"Tiered Helm", "Stacked Cuirass", "Banked Greaves", "Plinth Boots"}, 0xC8A870, 1.15,
				"Each plate is a size smaller than the one under it. It stops at the top.", DEFENSE, 20, STRENGTH, 16)
			.two("Square to the world. +40 Defense.", DEFENSE, 40)
			.four("Higher Ground: while you stand higher than every enemy within ten blocks, you have 140 more Defense and 40 more Strength.", HEALTH, 60)
			.always(player -> {
				List<LivingEntity> near = Gear.nearby(player.level(), player.position(), 10, Gear.enemies(player));
				if (!near.isEmpty() && near.stream().allMatch(each -> each.getY() < player.getY() - 1.5)) {
					act.buff(player, "higher_ground", 1.5, DEFENSE, 140, STRENGTH, 40);
				}
			}).make();

		kit.gear("even_edge", "The Even Edge", ItemKind.SWORD, true, "Ground flat along both sides and checked against the foreman's plumb.",
			List.of(Kit.click("Square Cut", 50, 5, "Marks a square five blocks across in front of you. Half a second later everything inside it is cut.", player -> {
				Vec3 way = com.civilcraft.slayer.Kit.flat(player.getLookAngle());
				Vec3 middle = player.position().add(way.scale(4)), side = new Vec3(-way.z, 0, way.x);
				ServerLevel level = player.level();
				Vec3[] corner = {middle.add(way.scale(2.5)).add(side.scale(2.5)), middle.add(way.scale(2.5)).add(side.scale(-2.5)), middle.add(way.scale(-2.5)).add(side.scale(-2.5)),
					middle.add(way.scale(-2.5)).add(side.scale(2.5))};
				for (int i = 0; i < 4; i++) {
					Vec3 from = corner[i].add(0, 0.2, 0), to = corner[(i + 1) % 4].add(0, 0.2, 0);
					Beam.fire(level, from, to, new Beam.Options(0xF0E0B0, 0.12f, 10, false));
				}
				Tasks.later(10, () -> {
					Gear.nearby(level, middle, 3.6, Gear.enemies(player)).stream()
						.filter(each -> Math.abs((each.getX() - middle.x) * way.x + (each.getZ() - middle.z) * way.z) < 2.6 && Math.abs((each.getX() - middle.x) * side.x + (each.getZ() - middle.z) * side.z) < 2.6)
						.forEach(each -> act.strike(player, each, 380));
					Acts.sound(level, middle, "block.stone.break", 1.2, 0.7);
				});
			})), DAMAGE, 205, STRENGTH, 90, CRIT_DAMAGE, 50);
		kit.gear("tamping_maul", "Tamping Maul", ItemKind.MACE, false, "For knocking things down to where they belong.",
			List.of(Kit.click("Settle", 60, 8, "Every enemy within six blocks that stands higher than you is pulled down to your level and struck hard. The rest are struck lightly.", player -> {
				for (LivingEntity each : Gear.nearby(player.level(), player.position(), 6, Gear.enemies(player))) {
					boolean above = each.getY() > player.getY() + 1;
					if (above && !Gear.resistsControl(each)) {
						Vec3 way = player.position().subtract(each.position());
						each.setDeltaMovement(way.x * 0.15, -1.6, way.z * 0.15);
						each.needsSync = true;
					}
					act.strike(player, each, above ? 320 : 140);
				}
				Erupt.spikes(player.level(), player.position(), 3, 6, Blk.of("cc:riserstone"), new Erupt.Options(1.6f, 0.8f, 10, 5));
				Acts.sound(player, "entity.iron_golem.attack", 1, 0.6);
			})), DAMAGE, 250, STRENGTH, 105);
		kit.gear("benching_axe", "Benching Axe", ItemKind.AXE, false, "It only cuts true when you hold it square.",
			List.of(Kit.onHit("Square On", 0, "Facing square to north, south, east or west, every hit cuts a second time for 150.", (player, target) -> {
				double yaw = Math.floorMod((int) player.getYRot(), 90);
				if (yaw < 10 || yaw > 80) {
					act.strike(player, target, 150);
					Acts.sound(player, "block.stone.hit", 0.8, 1.4);
				}
			})), DAMAGE, 230, STRENGTH, 95);
		kit.gear("feeler_gauge", "Feeler Gauge", ItemKind.DAGGER, false, "Twelve blades, each a hair thicker than the last. Every gap has its number.",
			List.of(Kit.onHit("From a Step Up", 0, "Striking an enemy that stands at least two blocks below you cuts again for 260.", (player, target) -> {
				if (player.getY() > target.getY() + 2) {
					act.strike(player, target, 260);
					Acts.sound(player, "item.trident.hit", 0.8, 1.2);
				}
			})), DAMAGE, 120, STRENGTH, 60, CRIT_CHANCE, 15, SPEED, 10);
		kit.gear("grid_bow", "Grid Bow", ItemKind.BOW, false, "The string is marked off in equal parts. So is everything you aim at.",
			List.of(Kit.swing("Grid Shot", 55, 7, "Marks a grid of nine squares round where you look. They go off one row at a time.", player -> {
				Vec3 at = Acts.aim(player, 26), way = com.civilcraft.slayer.Kit.flat(player.getLookAngle()), side = new Vec3(-way.z, 0, way.x);
				for (int row = -1; row <= 1; row++) {
					for (int col = -1; col <= 1; col++) {
						act.blast(player, at.add(way.scale(row * 3.2)).add(side.scale(col * 3.2)), 0xE8D8A0, 1.6, 12 + (row + 1) * 8, 220, hit -> {
						});
					}
				}
				Acts.sound(player, "entity.arrow.shoot", 1, 0.7);
			})), DAMAGE, 170, STRENGTH, 75, CRIT_CHANCE, 12);

		kit.tool(ItemKind.PICKAXE, "bench_pick", "Bench Pick", "It takes the rock off in courses, a level at a time.", null, MINING_FORTUNE, 10);
		kit.tool(ItemKind.TOOL_AXE, "square_hatchet", "Square Hatchet", "Every log it cuts comes out square at the ends.", null, STRENGTH, 15);
		kit.tool(ItemKind.SHOVEL, "level_spade", "Level Spade", "Whatever you dig, the hole is flat at the bottom.", null, DEFENSE, 12);
		kit.tool(ItemKind.HOE, "row_hoe", "Row Hoe", "The rows come out the same length. The crops do not argue.", null, SPEED, 8);
		kit.tool(ItemKind.FISHING_ROD, "square_rod", "Square Rod", "The fish in the square lakes are square on.", null, FISHING_SPEED, 6);

		kit.charm("spirit_level", "Spirit Level", Items.GLASS_BOTTLE, "The bubble is in the middle. It has always been in the middle.",
			"On ground that is level two blocks round you, you have 35 more Strength and 10 more Crit Chance.", player -> {
				BlockPos under = player.blockPosition().below();
				ServerLevel level = player.level();
				if (!level.getBlockState(under).isSolid()) {
					return;
				}
				for (int dx = -2; dx <= 2; dx += 2) {
					for (int dz = -2; dz <= 2; dz += 2) {
						BlockPos at = under.offset(dx, 0, dz);
						if (!level.getBlockState(at).isSolid() || level.getBlockState(at.above()).isSolid()) {
							return;
						}
					}
				}
				act.buff(player, "spirit_level", 1, STRENGTH, 35, CRIT_CHANCE, 10);
			}, DEFENSE, 20, STRENGTH, 12);
		kit.charm("hanging_bob", "Hanging Bob", Items.LEAD, "A plumb bob on a short line. It hangs true even in your pocket.",
			"While you are falling you have 90 more Defense, and it lasts a moment after you land.", player -> {
				if (player.fallDistance > 2.5) {
					act.buff(player, "hanging_bob", 1.5, DEFENSE, 90);
				}
			}, HEALTH, 40, SPEED, 6);
		kit.food("square_meal", "Square Meal", Items.BREAD, "Cut to size. All four sides.", "Eat", "Gives 25 more Health, Defense and Strength for a minute.", 30,
			player -> act.buff(player, "square_meal", 60, HEALTH, 25, DEFENSE, 25, STRENGTH, 25), "minecraft:bread", 1, "minecraft:cooked_beef", 1);
		kit.food("salt_lick", "Salt Lick", Items.SUGAR, "Level Salt pressed into a square. Lick it and the next step looks smaller.", "Lick", "Gives Jump Boost III for forty seconds.", 40,
			player -> Acts.effect(player, MobEffects.JUMP_BOOST, 40, 3), "minecraft:sugar", 2, "minecraft:clay_ball", 1);
		kit.odd("carried_step", "A Carried Step", Items.OAK_STAIRS, "A wooden step with handles. Wherever it is put down, the next one is the right height.",
			Kit.click("Put It Down", 0, 25, "Lays a flight of eight wooden steps up in front of you, one a moment. After twenty seconds they are taken up again.", player -> {
				ServerLevel level = player.level();
				net.minecraft.core.Direction way = player.getDirection();
				BlockState step = Blk.of("oak_stairs[facing=" + way.getSerializedName() + "]");
				BlockPos start = player.blockPosition();
				for (int i = 1; i <= 8; i++) {
					BlockPos at = start.relative(way, i).above(i - 1);
					Tasks.later(i * 2, () -> {
						if (level.getBlockState(at).canBeReplaced()) {
							level.setBlockAndUpdate(at, step);
							Acts.sound(level, Vec3.atCenterOf(at), "block.wood.place", 0.8, 0.9);
							Tasks.later(400, () -> {
								if (level.getBlockState(at) == step) {
									level.setBlockAndUpdate(at, net.minecraft.world.level.block.Blocks.AIR.defaultBlockState());
								}
							});
						}
					});
				}
			}));

		leveller = kit.creature(MobType.define("steps_leveller", EntityTypes.ZOMBIE).name("Leveller").hp(30).speed(1.0).equip(EquipmentSlot.OFFHAND, "minecraft:stick")
			.every(20, mob -> {
				// It does not climb steps. It jumps them, whole.
				LivingEntity target = mob.getTarget();
				if (target != null && target.getY() > mob.getY() + 2 && target.distanceToSqr(mob) < 144 && mob.onGround()) {
					Vec3 way = com.civilcraft.slayer.Kit.flat(target.position().subtract(mob.position()));
					double rise = Math.min(10, target.getY() - mob.getY());
					mob.setDeltaMovement(way.x * 0.45, 0.5 + rise * 0.09, way.z * 0.45);
					mob.needsSync = true;
					Acts.sound(mob, "entity.goat.long_jump", 1, 0.8);
				}
			}), Look.suit("steps_leveller").withHead());
		plumbline = kit.creature(MobType.define("steps_plumbline", EntityTypes.STRAY).name("Plumbline").hp(22).equip(EquipmentSlot.MAINHAND, "minecraft:bow")
			.every(80, mob -> {
				// It drops a weight on whoever it is watching, straight down from nowhere.
				LivingEntity target = mob.getTarget();
				if (target != null && target.distanceToSqr(mob) < 400 && mob.level() instanceof ServerLevel level) {
					Vec3 at = target.position();
					Telegraph.circle(level, at, 1.3, 20, 0x8A90A0).onFire(() -> {
						if (mob.isAlive() && target.isAlive() && Math.hypot(target.getX() - at.x, target.getZ() - at.z) < 1.4) {
							mob.doHurtTarget(level, target);
							Acts.effect(target, MobEffects.SLOWNESS, 2, 3);
						}
						Acts.sound(level, at, "block.anvil.land", 0.6, 1.2);
					});
				}
			}), Look.suit("steps_plumbline").withHead());
		hunter(kit.creature(MobType.define("steps_grader", EntityTypes.VINDICATOR).name("The Grader").hp(45).speed(1.15).scale(1.15).equip(EquipmentSlot.MAINHAND, "minecraft:iron_shovel")
			.every(40, mob -> {
				// It shoves whoever it is after toward the edge of the step.
				LivingEntity target = mob.getTarget();
				if (target != null && target.distanceToSqr(mob) < 16) {
					Vec3 way = com.civilcraft.slayer.Kit.flat(target.position().subtract(mob.position()));
					target.setDeltaMovement(way.x * 1.7, 0.35, way.z * 1.7);
					target.needsSync = true;
					if (target instanceof ServerPlayer player) {
						player.connection.send(new net.minecraft.network.protocol.game.ClientboundSetEntityMotionPacket(player));
					}
					Acts.sound(mob, "block.gravel.break", 1.2, 0.6);
				}
			}), Look.suit("steps_grader").withHead()));
		local(leveller, 6);
		local(plumbline, 4);
		body = kit.creature(CopyBoss.body("steps_foreman_plumb", "Foreman Plumb", EntityTypes.ZOMBIE, 2.4), null);

		site("steps_site_office", "The Site Office", 4, "steps_leveller", "steps_leveller", "steps_plumbline");
		sunk("steps_quarry_bench", "The Ninth Bench", 4, 11, "steps_plumbline", "steps_leveller", "steps_leveller");
		site("steps_the_slope", "The Slope", 2, "steps_leveller", "steps_plumbline");
		kit.loot("steps_site_office", Loot.drop("minecraft:paper", 4, 12, 0.8), Loot.drop("square_meal", 1, 2, 0.6), Loot.drop("minecraft:iron_ingot", 3, 9, 0.6), Loot.rare("spirit_level", 0.02));
		kit.loot("steps_quarry_bench", Loot.drop("salt_lick", 1, 2, 0.6), Loot.drop("minecraft:iron_pickaxe", 1, 1, 0.15), Loot.drop("division_scrap", 1, 3, 0.4), Loot.rare("hanging_bob", 0.02));
		kit.loot("steps_the_slope", Loot.drop("minecraft:gold_ingot", 2, 6, 0.5), Loot.drop("crew_tag", 1, 1, 0.08), Loot.rare("carried_step", 0.01));
		kit.loot("steps_plumb_works", Loot.drop("minecraft:gold_ingot", 4, 12, 0.6), Loot.drop("square_meal", 2, 4, 0.7));
	}

	@Override
	public CopyBoss boss(ServerLevel level, Vec3 centre, int participants) {
		return new Foreman(this, level, centre, participants);
	}

	/**
	 * Foreman Plumb. He fights in his own pit, a square dug in benches. He calls the levels: first everyone up on the benches is
	 * out of true, then everyone down on the floor is. His plumb finds whoever stands still.
	 */
	private static final class Foreman extends CopyBoss {
		private static final int CHALK = 0xF0E6C8;
		private static final int LEAD = 0x7A8090;
		private static final int SALT = 0xFFF6E0;

		Foreman(Copy copy, ServerLevel level, Vec3 centre, int participants) {
			super(copy, body, level, centre, participants, rare("spirit_level", 0.08), rare("carried_step", 0.04));
			basicAttack(pct(11), 1.6);
			move(levelGround(), 1.6, 12);
			move(plumbDrop(), 1.4, 9);
			move(Moves.charge("Square Push", 16, 3, pct(26)), 1.3, 10);
			move(Moves.leap("Drop a Level", 5, pct(28)), 1.5, 13);
			move(Moves.volley("Setting Out", 5, 1.2, 18, pct(16)), 1.2, 11);
			move(digDown().fromPhase(2), 1.8, 14);
			phase(0.6, () -> {
				say("&7He lays a level on the floor. It is not level enough.");
				call(leveller, 3, 9);
			});
			phase(0.3, () -> {
				say("&cHe starts taking the floor out from under you.");
				call(plumbline, 3, 9);
			});
		}

		/** Everyone up on the benches is out of true. The floor is safe. */
		private Move levelGround() {
			return Move.of("Level Ground", (fight, target, windup) -> {
				fight.cue(SoundEvents.ANVIL_USE, 0.6f);
				fight.mark(Telegraph.ring(level(), centre(), 13, 25, windup, CHALK), () -> {
					strikeWhere(true, pct(34));
					Erupt.spikes(level(), centre(), 20, 14, Blk.of("cc:kerbstone"), new Erupt.Options(1.8f, 0.8f, 10, 6));
				});
			});
		}

		/** The floor is struck. Get up on a bench. */
		private Move digDown() {
			return Move.of("Dig Down", (fight, target, windup) -> {
				fight.cue(SoundEvents.ANVIL_LAND, 0.5f);
				fight.mark(Telegraph.circle(level(), centre(), 13, windup, SALT), () -> {
					strikeWhere(false, pct(38));
					Erupt.spikes(level(), centre(), 12, 16, Blk.of("cc:riserstone"), new Erupt.Options(2.6f, 0.9f, 14, 8));
				});
			});
		}

		/** Strikes everyone up on the benches, or everyone down on the floor, by the level they stand on and nothing else. */
		private void strikeWhere(boolean benches, double amount) {
			for (ServerPlayer player : present()) {
				if (player.getY() > centre().y + 1.5 == benches) {
					Damage.deal(player, boss(), Hit.mob(damage(amount)).knockback(0));
				}
			}
		}

		/** A circle under each person that follows them while he sights, then holds still and lets the weight go. */
		private Move plumbDrop() {
			return Move.of("Plumb Drop", (fight, target, windup) -> {
				fight.cue(SoundEvents.BELL_RESONATE, 0.5f);
				int sight = Math.max(4, windup - 12);
				for (ServerPlayer player : present()) {
					fight.after(sight, () -> {
						if (!player.isAlive()) {
							return;
						}
						Vec3 at = player.position();
						Telegraph mark = Telegraph.circle(level(), at, 2.2, 12, LEAD);
						fight.mark(mark, () -> {
							fight.hit(mark, pct(30), 0.3, at);
							Erupt.spikes(level(), at, 1.6, 4, Blk.of("lightning_rod"), new Erupt.Options(2.8f, 0.6f, 10, 4));
						});
					});
				}
			});
		}

		@Override
		protected void dress() {
			hideBody(boss());
			BlockState sand = Blk.of("smooth_sandstone"), cut = Blk.of("cut_sandstone"), kerb = Blk.of("chiseled_sandstone"), hat = Blk.of("yellow_concrete"), lead = Blk.of("iron_block"),
				gold = Blk.of("gold_block"), beam = Blk.of("stripped_spruce_log"), chain = Blk.of("iron_chain"), eye = Blk.of("sea_lantern");
			Body worn = Body.on(boss())
				.block(cut, 0, 0.5, 0, 2.6f, 1.0f, 2.6f).block(sand, 0, 1.5, 0, 2.0f, 1.0f, 2.0f).block(kerb, 0, 2.4, 0, 1.5f, 0.8f, 1.5f).block(sand, 0, 3.15, 0, 1.0f, 0.7f, 1.0f)
				.block(cut, 1.25, 2.3, 0, 0.6f, 0.6f, 0.6f).block(cut, -1.25, 2.3, 0, 0.6f, 0.6f, 0.6f).block(cut, 1.25, 1.6, 0, 0.45f, 0.8f, 0.45f).block(cut, -1.25, 1.6, 0, 0.45f, 0.8f, 0.45f)
				.block(hat, 0, 3.6, 0, 1.3f, 0.25f, 1.3f).block(hat, 0, 3.85, 0, 0.8f, 0.3f, 0.8f)
				.block(eye, -0.22, 3.2, 0.5, 0.16f, 0.16f, 0.05f).block(eye, 0.22, 3.2, 0.5, 0.16f, 0.16f, 0.05f)
				.block(beam, 0.6, 4.4, 0.6, 0.2f, 1.6f, 0.2f).block(beam, 0.6, 5.2, 1.2, 0.2f, 0.2f, 1.4f).block(chain, 0.6, 4.5, 1.85, 0.08f, 1.2f, 0.08f)
				.block(gold, 0.6, 3.7, 1.85, 0.4f, 0.4f, 0.4f).block(lead, 0.6, 3.35, 1.85, 0.2f, 0.3f, 0.2f);
			worn.start();
			onCleanup(worn::stop);
		}
	}

	/** Somewhere below, the crew are still at it. */
	@Override
	public void breathe(ServerPlayer player, ServerLevel level) {
		if (level.getRandom().nextInt(9) == 0) {
			Vec3 off = player.position().add(level.getRandom().nextGaussian() * 6, -10 - level.getRandom().nextInt(14), level.getRandom().nextGaussian() * 6);
			Acts.sound(level, off, level.getRandom().nextBoolean() ? "block.stone.break" : "block.stone.hit", 0.5, 0.7);
		}
	}
}
