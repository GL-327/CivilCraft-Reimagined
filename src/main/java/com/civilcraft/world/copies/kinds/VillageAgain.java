package com.civilcraft.world.copies.kinds;

import static com.civilcraft.stats.Stat.*;

import com.civilcraft.core.Tasks;
import com.civilcraft.core.text.Txt;
import com.civilcraft.items.ItemKind;
import com.civilcraft.items.ability.slayer.Gear;
import com.civilcraft.mobs.Loot;
import com.civilcraft.mobs.MobType;
import com.civilcraft.mobs.Mobs;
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
import java.util.List;
import net.minecraft.core.BlockPos;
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
 * Copy 10, Village Again. It copied one village and could not stop. The same house, street and lamp post go on for ever over hills
 * pulled twice their height, off the edges of the plots they were laid on, stacked, sunk, halved and laid twice. Everyone who
 * came to live in them answered to the same name.
 */
public final class VillageAgain extends Copy {
	private static MobType ennis;
	private static MobType upstairs;
	private static MobType body;

	public VillageAgain() {
		super("10", "Village Again", 22, 0xC8643C);
	}

	@Override
	public String arrival() {
		return "You have been here before. So has everybody.";
	}

	@Override
	public List<String> biomes() {
		return List.of();
	}

	@Override
	public List<String> rock() {
		return List.of("stone", "deepslate", "cc:lanestone");
	}

	@Override
	public String bossPlace() {
		return "again_bell_square";
	}

	@Override
	public int siteSpacing() {
		return 300;
	}

	@Override
	public Land land(long seed, Ground original) {
		return new Village(seed, original);
	}

	/** Who is one of the village's own, by the name they were given. */
	private static boolean local(LivingEntity entity) {
		String type = Mobs.profile(entity).typeId();
		return type != null && type.startsWith("again_");
	}

	/**
	 * The original's ground pulled up to twice its height and broken into plots, each raised or dropped as a whole so that their
	 * edges are cliffs. Over all of it lies one street grid, with one house to each block. The grid is laid again in every region
	 * with its own spacing and offset, so where two regions meet the streets stop and the houses are cut in half.
	 */
	private static final class Village extends Echo {
		private static final int W = 9, D = 7, STREET = 3;
		private final BlockState rock = b("stone"), deep = b("deepslate"), bed = b("bedrock"), water = b("water"), grass = b("grass_block"), dirt = b("dirt"), sand = b("sand"), air = b("air"),
			lane = b("cc:lanestone"), daub = b("cc:wattle_daub"), tile = b("cc:eave_tile"), cobble = b("cobblestone"), mossy = b("mossy_cobblestone"), floor = b("spruce_planks"),
			log = b("stripped_spruce_log[axis=y]"), beam = b("stripped_spruce_wood"), glass = b("glass"), fence = b("spruce_fence"), lantern = b("lantern"), hanging = b("lantern[hanging=true]"),
			brick = b("bricks"), smoke = b("campfire[lit=true]"), barrel = b("barrel[facing=up]"), plate = b("spruce_pressure_plate"), bench = b("crafting_table"), path = b("dirt_path"),
			bell = b("bell[attachment=floor,facing=north]"), well = b("water"), slab = b("spruce_slab[type=bottom]");
		private final BlockState[] stairs = {b("deepslate_tile_stairs[facing=south]"), b("deepslate_tile_stairs[facing=north]"), b("deepslate_tile_stairs[facing=east]"), b("deepslate_tile_stairs[facing=west]")};

		Village(long seed, Ground original) {
			super(seed, original);
		}

		@Override
		public boolean echo() {
			return false;
		}

		@Override
		public boolean original() {
			return false;
		}

		@Override
		public int biome(int x, int z) {
			return -1;
		}

		/** Where blocks go: into a column, or only counted to find the top. */
		private interface Put {
			void set(int y, BlockState state);
		}

		private static final class Top implements Put {
			int top = Integer.MIN_VALUE;

			@Override
			public void set(int y, BlockState state) {
				if (!state.isAir() && state.getFluidState().isEmpty()) {
					top = Math.max(top, y);
				}
			}
		}

		private int ground(int x, int z) {
			int base = smooth(x, z);
			double up = base <= 63 ? base : 63 + (base - 63) * 2.1;
			up += 22 * Noise.layers(seed ^ 51, x, z, 260, 3) * (base > 62 ? 1 : 0.3);
			if (base > 64) {
				// Each plot was copied at its own height, so their edges are cliffs.
				up += Math.round((Noise.cell(seed ^ 50, x, z, 64).roll(1) - 0.5) * 9) * 4;
			}
			return (int) Math.round(Math.max(16, Math.min(250, up)));
		}

		/** One copy of the grid: a block of land with its spacing and where it starts. */
		private record Grid(long id, int size, int ox, int oz) {
		}

		private Grid grid(int x, int z) {
			Noise.Cell region = Noise.cell(seed ^ 60, x, z, 300);
			int size = 22 + (int) (region.roll(3) * 8);
			return new Grid(region.id(), size, (int) (region.roll(1) * size), (int) (region.roll(2) * size));
		}

		/** What stands on one block of the grid. */
		private record Lot(int kind, int floor, int stack, boolean turned, double cutA, double cutD, int shiftX, int shiftZ) {
			static final int HOUSE = 0, EMPTY = 1, WELL = 2, TOWER = 3;
		}

		private Lot lot(Grid g, int bx, int bz) {
			long h = Noise.hash(seed ^ g.id(), bx, bz);
			double r = Noise.unit(h), v = Noise.unit(Noise.mix(h + 1));
			int x0 = bx * g.size() + g.ox(), z0 = bz * g.size() + g.oz();
			int middle = ground(x0 + STREET + 2 + W / 2, z0 + STREET + 2 + D / 2);
			boolean turned = Noise.unit(Noise.mix(h + 2)) < 0.5;
			if (r < 0.08 || middle < 64) {
				return new Lot(Lot.EMPTY, middle, 1, turned, 0, 99, 0, 0);
			}
			if (r < 0.13) {
				return new Lot(Lot.WELL, middle, 1, turned, 0, 99, 0, 0);
			}
			if (r < 0.17) {
				return new Lot(Lot.TOWER, middle, 1, turned, 0, 99, 0, 0);
			}
			double cutA = Noise.unit(Noise.mix(h + 3)) * Math.PI * 2;
			if (v < 0.12) {
				// Sunk to the eaves.
				return new Lot(Lot.HOUSE, middle - 4, 1, turned, 0, 99, 0, 0);
			} else if (v < 0.27) {
				return new Lot(Lot.HOUSE, middle, 2 + (int) (Noise.unit(Noise.mix(h + 4)) * 2), turned, 0, 99, 0, 0);
			} else if (v < 0.42) {
				// Half a house, cut clean through and open to the weather.
				return new Lot(Lot.HOUSE, middle, 1, turned, cutA, Noise.unit(Noise.mix(h + 5)) * 2 - 1, 0, 0);
			} else if (v < 0.52) {
				// Laid twice, a little apart.
				return new Lot(Lot.HOUSE, middle, 1, turned, 0, 99, 2, 1);
			} else if (v < 0.6) {
				// Laid where the ground used to be.
				return new Lot(Lot.HOUSE, middle + 9, 1, turned, 0, 99, 0, 0);
			}
			return new Lot(Lot.HOUSE, middle, 1, turned, 0, 99, 0, 0);
		}

		@Override
		protected int reshape(int x, int z, int base) {
			return surface(x, z);
		}

		@Override
		public int surface(int x, int z) {
			Top top = new Top();
			int g = build(top, x, z);
			return Math.max(g, top.top);
		}

		@Override
		public void column(Column c) {
			int g = ground(c.x, c.z);
			c.fill(c.minY, 0, deep);
			c.fill(1, g, rock);
			caves(c, g, 0.10);
			c.set(c.minY, bed);
			c.fill(g - 3, g - 1, dirt);
			c.set(g, g <= 63 ? sand : grass);
			if (g < 62) {
				c.fill(g + 1, 62, water);
			}
			// The village was laid on top of the one before, and that one on the one before it.
			Grid grid = grid(c.x, c.z);
			int lx = Math.floorMod(c.x - grid.ox(), grid.size()), lz = Math.floorMod(c.z - grid.oz(), grid.size());
			for (int down : new int[] {18, 37, 59}) {
				int y = g - down;
				if (lx < STREET || lz < STREET) {
					c.set(y, lane);
				} else if (lx == STREET + 2 || lx == STREET + 2 + W - 1 || lz == STREET + 2 || lz == STREET + 2 + D - 1) {
					c.fill(y, y + 3, daub);
				}
			}
			int cleared = build(c::set, c.x, c.z);
			if (cleared < g) {
				// A house was cut into the hill here; what was over its floor is gone.
				for (int y = cleared + 1; y <= g; y++) {
					if (c.get(y) == grass || c.get(y) == dirt || c.get(y) == rock || c.get(y) == sand) {
						c.set(y, air);
					}
				}
			}
		}

		/**
		 * Lays whatever the grid puts on this column and answers where the ground ends now: the ground, or the floor of a house
		 * that has been cut into it.
		 */
		private int build(Put put, int x, int z) {
			int g = ground(x, z);
			Grid grid = grid(x, z);
			int bx = Math.floorDiv(x - grid.ox(), grid.size()), bz = Math.floorDiv(z - grid.oz(), grid.size());
			int lx = Math.floorMod(x - grid.ox(), grid.size()), lz = Math.floorMod(z - grid.oz(), grid.size());
			int ground = g;
			if (g >= 63 && (lx < STREET || lz < STREET)) {
				if (Noise.at(seed ^ 52, x, z, 9) > -0.55) {
					put.set(g, lx == 1 || lz == 1 ? lane : path);
				}
				if (lx == STREET - 1 && lz == STREET - 1) {
					// A lamp post on every corner, whatever the corner is on.
					for (int y = g + 1; y <= g + 3; y++) {
						put.set(y, fence);
					}
					put.set(g + 4, lantern);
				}
				return ground;
			}
			Lot lot = lot(grid, bx, bz);
			int hx = lx - STREET - 2, hz = lz - STREET - 2;
			switch (lot.kind()) {
				case Lot.WELL -> {
					int dx = Math.abs(hx - W / 2), dz = Math.abs(hz - D / 2), f = lot.floor();
					if (dx <= 1 && dz <= 1) {
						if (dx == 0 && dz == 0) {
							put.set(f, well);
							put.set(f - 1, well);
						} else {
							put.set(f + 1, cobble);
						}
						if (dx == 1 && dz == 1) {
							put.set(f + 2, fence);
							put.set(f + 3, fence);
						}
						put.set(f + 4, slab);
						if (dx == 0 && dz == 0) {
							put.set(f + 3, hanging);
						}
					} else if (dx <= 3 && dz <= 3 && g >= 63) {
						put.set(g, lane);
					}
				}
				case Lot.TOWER -> {
					int dx = Math.abs(hx - W / 2), dz = Math.abs(hz - D / 2), f = lot.floor();
					if (dx <= 2 && dz <= 2) {
						for (int y = Math.min(g, f) - 2; y <= f + 16; y++) {
							boolean edge = dx == 2 || dz == 2, open = y >= f + 12 && y <= f + 14 && (dx < 2 || dz < 2);
							put.set(y, edge && !open ? (dx == 2 && dz == 2 ? log : y % 4 == 0 ? brick : lane) : y == f + 11 || y == f + 17 ? tile : air);
						}
						put.set(f + 17, tile);
						if (dx == 0 && dz == 0) {
							put.set(f + 12, bell);
						}
						ground = Math.min(ground, f - 3);
					}
				}
				case Lot.HOUSE -> {
					for (int i = 0; i < lot.stack(); i++) {
						ground = Math.min(ground, house(put, lot, hx, hz, lot.floor() + i * 9, g, i == 0));
					}
					if (lot.shiftX() != 0) {
						house(put, lot, hx - lot.shiftX(), hz - lot.shiftZ(), lot.floor() + 1, g, true);
					}
				}
				default -> {
				}
			}
			return ground;
		}

		/** One copy of the house. Answers how far down the ground has been cleared for it. */
		private int house(Put put, Lot lot, int hx, int hz, int f, int g, boolean first) {
			// a runs along the ridge and b across it.
			int a = lot.turned() ? hz : hx, b = lot.turned() ? hx : hz, length = lot.turned() ? D : W, width = lot.turned() ? W : D;
			if (a < -1 || a > length || b < -1 || b > width) {
				return g;
			}
			if (lot.cutD() < 50 && (a - length / 2.0) * Math.cos(lot.cutA()) + (b - width / 2.0) * Math.sin(lot.cutA()) > lot.cutD() * 2) {
				return g;
			}
			boolean inside = a >= 0 && a < length && b >= 0 && b < width;
			int ridge = width / 2, rise = Math.min(b + 1, width - b);
			int roof = f + 4 + rise;
			int low = g;
			if (inside) {
				if (first && g < f) {
					// Stilts at the corners down to wherever the ground went.
					boolean corner = (a == 0 || a == length - 1) && (b == 0 || b == width - 1);
					for (int y = f - 1; y > g && (corner || y >= f - 2); y--) {
						put.set(y, corner ? log : cobble);
					}
				}
				for (int y = f + 1; y < roof; y++) {
					put.set(y, air);
				}
				low = Math.min(g, f);
				put.set(f, floor);
				boolean wallA = a == 0 || a == length - 1, wallB = b == 0 || b == width - 1;
				if (wallA || wallB) {
					for (int y = f + 1; y <= f + 4; y++) {
						BlockState wall = wallA && wallB ? log : y == f + 4 ? beam : y == f + 1 ? cobble : daub;
						if (wallB && !wallA && (a == 2 || a == length - 3) && (y == f + 2 || y == f + 3)) {
							wall = glass;
						}
						if (b == 0 && a == length / 2 && y <= f + 2) {
							wall = air;
						}
						put.set(y, wall);
					}
					if (wallA && !wallB) {
						for (int y = f + 5; y < roof; y++) {
							put.set(y, b == ridge && y == f + 6 ? glass : daub);
						}
					}
				} else if (a == 2 && b == width - 2) {
					put.set(f + 1, fence);
					put.set(f + 2, plate);
				} else if (a == length - 2 && b == 1) {
					put.set(f + 1, barrel);
				} else if (a == 1 && b == width - 2) {
					put.set(f + 1, bench);
				} else if (a == length / 2 && b == ridge) {
					put.set(f + 4, hanging);
				}
			}
			put.set(roof, b == ridge ? tile : stairs[lot.turned() ? (b < ridge ? 2 : 3) : (b < ridge ? 0 : 1)]);
			if (inside && a == length - 2 && b == width - 2) {
				// The chimney, and it is always lit.
				for (int y = f + 1; y <= f + 10; y++) {
					put.set(y, brick);
				}
				put.set(f + 11, smoke);
			}
			return low;
		}

		@Override
		public void dress(Dresser d) {
			d.scatter(1.1, -1, (x, y, z) -> {
				if (d.get(x, y - 1, z).getBlock() != grass.getBlock()) {
					return;
				}
				switch (d.random.nextInt(7)) {
					case 0, 1 -> {
						// A vegetable patch, the same three rows every time.
						for (int i = 0; i < 3; i++) {
							for (int j = -1; j <= 1; j++) {
								if (d.get(x + i * 2, y - 1, z + j).getBlock() == grass.getBlock() && d.get(x + i * 2, y, z + j).isAir()) {
									d.set(x + i * 2, y - 1, z + j, b("farmland[moisture=7]"));
									d.set(x + i * 2, y, z + j, i == 1 ? b("carrots[age=7]") : b("wheat[age=7]"));
								}
							}
						}
					}
					case 2 -> {
						// A front door with no house behind it.
						d.set(x, y, z, b("spruce_door[facing=south,half=lower]"));
						d.set(x, y + 1, z, b("spruce_door[facing=south,half=upper]"));
						d.set(x - 1, y, z, log);
						d.set(x - 1, y + 1, z, log);
						d.set(x + 1, y, z, log);
						d.set(x + 1, y + 1, z, log);
						d.set(x - 1, y + 2, z, beam);
						d.set(x, y + 2, z, beam);
						d.set(x + 1, y + 2, z, beam);
					}
					case 3 -> d.blob(x, y, z, 1.4, 1.2, 1.4, 0.1, true, b("hay_block[axis=y]"));
					case 4 -> {
						for (int i = 0; i < 5; i++) {
							d.set(x + i, y, z, fence);
						}
					}
					default -> d.patch(x, y, z, 3, 6, d.random.nextBoolean() ? b("poppy") : b("dandelion"));
				}
			});
		}
	}

	@Override
	protected void content(Kit kit) {
		Acts act = kit.acts();
		kit.block("wattle_daub", "Wattle and Daub", 1.4, 0, "Every wall in the village is this, and every wall has the same crack in it.");
		kit.block("lanestone", "Lanestone", 1.8, 0, "Worn smooth by the same feet going the same way.");
		kit.block("eave_tile", "Eave Tile", 1.2, 0, "Number 4 is stamped in the back. They are all number 4.");
		kit.ore("hearthclay", "Hearthclay", 0, -32, 120, 2, Items.BRICK, "It is warm, as if somebody had just stepped away from the fire.");
		kit.ore("doorbrass", "Doorbrass", 1, -48, 70, 0, Items.GOLD_NUGGET, "Every lump is the shape of the same front door key.");
		kit.ore("roofslate", "Roofslate", 2, -64, 36, 0, Items.FLINT, "It splits along the lines of the tiles it is going to be.");
		kit.ore("bellmetal", "Bellmetal", 3, -64, 8, 4, Items.RAW_GOLD, "Tap it and every bell in the village answers.");
		kit.part("cracked_clapper", "Cracked Clapper", Items.IRON_INGOT, "It rang one name for so long it split.");

		kit.armour("tiled_coat", "Tiled Coat", new String[] {"Gable Hood", "Roof-Tile Coat", "Lane Breeches", "Doorstep Boots"}, 0x5A6470, 1.05,
				"A coat cut from the roof of a house that was not using it.", DEFENSE, 30, STRENGTH, 15)
			.two("Under your own roof. +40 Defense.", DEFENSE, 40)
			.four("Roll Call: every enemy within ten blocks answers to you. Each one gives you 14 Defense and 8 Strength, up to six of them.", HEALTH, 60)
			.always(player -> {
				int count = Math.min(6, Gear.nearby(player.level(), player.position(), 10, Gear.enemies(player)).size());
				if (count > 0) {
					act.buff(player, "roll_call", 1.5, DEFENSE, 14 * count, STRENGTH, 8 * count);
				}
			}).winged().make();

		kit.gear("answering_clapper", "Answering Clapper", ItemKind.MACE, true, "When it rings, everybody turns round. They cannot help it.",
			List.of(Kit.click("Your Name", 55, 7, "Strikes the ground and rings out a name. Everything near that turns to look at you takes the full weight of it.", player -> {
				for (LivingEntity each : Gear.nearby(player.level(), player.position(), 8, Gear.enemies(player))) {
					Vec3 toMe = player.position().subtract(each.position()).normalize();
					boolean turned = each.getLookAngle().dot(toMe) > 0.3;
					act.strike(player, each, turned ? 400 : 150);
					if (turned) {
						Acts.effect(each, MobEffects.SLOWNESS, 1.5, 4);
					}
				}
				Acts.ring(player.level(), player.position(), Blk.of("gold_block"), 10, 3, 0.4f, 20);
				Acts.sound(player, "block.bell.use", 1.4, 0.6);
			})), DAMAGE, 245, STRENGTH, 105, CRIT_DAMAGE, 40);
		kit.gear("next_of_kin", "Next of Kin", ItemKind.DAGGER, false, "There is always another one of them to give it to.",
			List.of(Kit.onKill("Next of Kin", 0.5, "When something dies the name passes on. The nearest enemy within ten blocks takes the blow that was left over.", (player, dead) -> {
				LivingEntity next = Gear.nearestEnemy(player, dead.position(), 10);
				if (next != null && next != dead) {
					act.strike(player, next, 270);
					com.civilcraft.vfx.Beam.fire(player.level(), dead.getBoundingBox().getCenter(), next.getBoundingBox().getCenter(), new com.civilcraft.vfx.Beam.Options(0xE8C060, 0.12f, 6, false));
				}
			})), DAMAGE, 120, STRENGTH, 62, CRIT_CHANCE, 18, SPEED, 10);
		kit.gear("front_to_back", "Front to Back", ItemKind.SWORD, false, "Every house here has its back door straight behind its front one.",
			List.of(Kit.click("In One Door", 45, 6, "You go straight through, eight blocks, as if the way were a hall. Everything you pass is cut.", player -> {
				Vec3 from = player.position().add(0, 1, 0);
				if (Acts.blink(player, 8)) {
					Vec3 to = player.position().add(0, 1, 0);
					Gear.along(player, from, to, 1.4).forEach(each -> act.strike(player, each, 230));
					com.civilcraft.vfx.Beam.fire(player.level(), from, to, new com.civilcraft.vfx.Beam.Options(0xC8643C, 0.4f, 6, false));
					Acts.sound(player, "block.wooden_door.open", 1, 0.9);
					Tasks.later(4, () -> Acts.sound(player, "block.wooden_door.close", 1, 0.9));
				}
			})), DAMAGE, 200, STRENGTH, 88, CRIT_DAMAGE, 48);
		kit.gear("same_again", "Same Again", ItemKind.BOW, false, "Whatever you hit, there is another one just like it somewhere near.",
			List.of(Kit.onHit("Same Again", 0.3, "The arrow finds another one just like what it hit, within twelve blocks, and hits that as well.", (player, target) -> {
				LivingEntity twin = Gear.nearby(player.level(), target.position(), 12, Gear.enemies(player)).stream()
					.filter(each -> each != target && each.getType() == target.getType()).min(java.util.Comparator.comparingDouble(each -> each.distanceToSqr(target))).orElse(null);
				if (twin != null) {
					act.strike(player, twin, 175);
					com.civilcraft.vfx.Beam.fire(player.level(), target.getBoundingBox().getCenter(), twin.getBoundingBox().getCenter(), new com.civilcraft.vfx.Beam.Options(0xD8B070, 0.1f, 6, false));
				}
			})), DAMAGE, 166, STRENGTH, 76, CRIT_CHANCE, 13);
		kit.gear("lamp_pole", "Lamp Pole", ItemKind.SPEAR, false, "Pulled up off a corner. There is another on the next corner.",
			List.of(Kit.click("Hang a Lamp", 60, 10, "Hangs a lamp where you are looking for six seconds. It shows up everything near it and strikes the nearest of them every second.", player -> {
				Vec3 at = Acts.aim(player, 14).add(0, 1.5, 0);
				ServerLevel level = player.level();
				Acts.ring(level, at, Blk.of("lantern"), 3, 0.3, 0.6f, 120);
				Tasks.Handle shine = Tasks.every(20, () -> {
					List<LivingEntity> lit = Gear.nearby(level, at, 7, Gear.enemies(player));
					lit.forEach(each -> Acts.effect(each, MobEffects.GLOWING, 1.2, 1));
					lit.stream().min(java.util.Comparator.comparingDouble(each -> each.position().distanceToSqr(at))).ifPresent(each -> {
						act.strike(player, each, 140);
						com.civilcraft.vfx.Beam.fire(level, at, each.getBoundingBox().getCenter(), new com.civilcraft.vfx.Beam.Options(0xFFD890, 0.1f, 5, true));
					});
				});
				Tasks.later(120, shine::cancel);
				Acts.sound(player, "block.lantern.place", 1, 0.8);
			})), DAMAGE, 180, STRENGTH, 82, SPEED, 10);

		kit.tool(ItemKind.PICKAXE, "hearth_pick", "Hearth Pick", "Kept by the fire, where the last one was kept.", null, HEALTH, 30);
		kit.tool(ItemKind.TOOL_AXE, "lintel_axe", "Lintel Axe", "Cuts a beam the length of a door. Only that length.", null, DEFENSE, 12);
		kit.tool(ItemKind.SHOVEL, "path_spade", "Path Spade", "Every path it cuts goes to the same door.", null, SPEED, 6);
		kit.tool(ItemKind.HOE, "allotment_hoe", "Allotment Hoe", "Three rows. Always three rows.", null, STRENGTH, 10);
		kit.tool(ItemKind.FISHING_ROD, "well_rod", "Well Rod", "For the well. Everyone fishes in the well. Nobody remembers why.", null, HEALTH, 25);

		kit.charm("door_knocker", "Door Knocker", Items.TRIPWIRE_HOOK, "Brass, in the shape of a hand holding a ring. It has knocked on every door here.",
			"While you crouch nothing knocks you back and you have 80 more Defense.", player -> {
				if (player.isShiftKeyDown()) {
					act.buff(player, "door_knocker", 1.5, DEFENSE, 80);
					Acts.effect(player, MobEffects.RESISTANCE, 1.5, 1);
				}
			}, DEFENSE, 30, HEALTH, 30);
		kit.charm("party_wall", "Party Wall", Items.BRICK, "A brick from the wall between two houses. Both sides say it is theirs.",
			"The nearest teammate within eight blocks gets 50 Defense and 20 Strength from you.", player -> {
				player.level().players().stream().filter(other -> other != player && Gear.friendly(player, other) && other.distanceToSqr(player) < 64)
					.min(java.util.Comparator.comparingDouble(other -> other.distanceToSqr(player))).ifPresent(other -> act.buff(other, "party_wall", 1.5, DEFENSE, 50, STRENGTH, 20));
			}, STRENGTH, 20, DEFENSE, 20);
		kit.food("same_stew", "Same Stew", Items.RABBIT_STEW, "Made yesterday. Made the day before. It is always made yesterday.", "Eat",
			"Heals 10% of your health, then the same again five seconds later and again five seconds after that.", 25, player -> {
				for (int i = 0; i < 3; i++) {
					Tasks.later(i * 100, () -> {
						if (player.isAlive()) {
							Acts.heal(player, 0.1);
						}
					});
				}
			}, "minecraft:carrot", 2, "minecraft:bowl", 1);
		kit.food("doorstep_loaf", "Doorstep Loaf", Items.BREAD, "A slice as thick as the step it was left on.", "Eat", "+60 Defense and +25 Strength for 30 seconds.", 20,
			player -> act.buff(player, "doorstep_loaf", 30, DEFENSE, 60, STRENGTH, 25), "minecraft:wheat", 3);
		kit.odd("borrowed_name", "Borrowed Name", Items.NAME_TAG, "A name tag. It says Ennis. They all say Ennis.",
			Kit.click("Call It Ennis", 0, 40, "Calls the creature you are looking at by the name. For ten seconds it thinks the others are after its house and goes for them.", player -> {
				LivingEntity aimed = Gear.aimedEnemy(player, 20);
				if (!(aimed instanceof Mob mob) || Gear.resistsControl(mob)) {
					return;
				}
				Tasks.Handle turn = Tasks.every(20, () -> {
					if (mob.isAlive()) {
						Gear.nearby((ServerLevel) mob.level(), mob.position(), 12, each -> each != mob && each instanceof Mob && each.isAlive()).stream().findFirst().ifPresent(mob::setTarget);
						Acts.effect(mob, MobEffects.GLOWING, 1.2, 1);
					}
				});
				Tasks.later(200, turn::cancel);
				Acts.sound(player, "entity.villager.ambient", 1, 0.7);
			}));

		creatures(kit);
		site("again_register_office", "The Register Office", 4, "again_ennis", "again_ennis", "again_upstairs");
		site("again_village_green", "The Village Green", 4, "again_ennis", "again_upstairs", "again_upstairs");
		site("again_last_good_copy", "The Last Good Copy", 2, "again_ennis", "again_ennis", "again_ennis");
		kit.loot("again_register_office", Loot.drop("minecraft:paper", 6, 16, 0.8), Loot.drop("division_scrap", 1, 3, 0.4), Loot.drop("crew_tag", 1, 1, 0.06), Loot.rare("borrowed_name", 0.01));
		kit.loot("again_village_green", Loot.drop("doorstep_loaf", 1, 3, 0.7), Loot.drop("minecraft:emerald", 2, 6, 0.5), Loot.rare("party_wall", 0.02));
		kit.loot("again_last_good_copy", Loot.drop("same_stew", 1, 2, 0.6), Loot.drop("minecraft:gold_ingot", 3, 8, 0.5), Loot.rare("door_knocker", 0.02));
		kit.loot("again_bell_square", Loot.drop("minecraft:gold_ingot", 4, 12, 0.6), Loot.drop("same_stew", 2, 4, 0.8));
	}

	private void creatures(Kit kit) {
		ennis = kit.creature(MobType.define("again_ennis", EntityTypes.ZOMBIE_VILLAGER).name("Ennis").hp(26).speed(1.1).every(10, mob -> {
			// Call one of them and they all answer.
			LivingEntity attacker = mob.getLastHurtByMob();
			if (mob.hurtTime == 9 && attacker != null) {
				Gear.nearby((ServerLevel) mob.level(), mob.position(), 16, each -> each instanceof Mob && each != mob && local(each)).forEach(each -> ((Mob) each).setTarget(attacker));
				Acts.sound(mob, "entity.villager.no", 1, 0.8);
			}
		}), Look.suit("again_ennis").withHead());
		upstairs = kit.creature(MobType.define("again_upstairs", EntityTypes.HUSK).name("Ennis, Upstairs").hp(24).speed(1.2).every(30, mob -> {
			// It comes down off the roofs on to whoever walks under them.
			LivingEntity target = mob.getTarget();
			if (target != null && mob.onGround() && mob.getY() - target.getY() > 2.5 && mob.position().multiply(1, 0, 1).distanceTo(target.position().multiply(1, 0, 1)) < 8) {
				Vec3 way = target.position().subtract(mob.position());
				mob.setDeltaMovement(way.x * 0.16, 0.45, way.z * 0.16);
				mob.needsSync = true;
				Acts.sound(mob, "block.wooden_trapdoor.open", 1, 0.7);
			}
		}), Look.suit("again_upstairs").withHead());
		MobType census = kit.creature(MobType.define("again_census", EntityTypes.VINDICATOR).name("The Census").hp(44).scale(1.12).equip(EquipmentSlot.MAINHAND, "minecraft:iron_axe").every(140, mob -> {
			// It writes you down. After that everyone here knows where you live.
			if (mob.getTarget() instanceof ServerPlayer player && player.distanceToSqr(mob) < 576) {
				Acts.effect(player, MobEffects.GLOWING, 6, 1);
				Gear.nearby((ServerLevel) mob.level(), player.position(), 32, each -> each instanceof Mob && local(each)).forEach(each -> ((Mob) each).setTarget(player));
				Txt.actionBar(player, "&7Your name has been taken down.");
				Acts.sound(mob, "item.book.page_turn", 1.2, 0.8);
			}
		}), Look.suit("again_census").withHead());
		local(ennis, 6);
		local(upstairs, 4);
		hunter(census);
		body = kit.creature(CopyBoss.body("again_bellringer", "The Bellringer", EntityTypes.ZOMBIE, 2.4), null);
	}

	@Override
	public CopyBoss boss(ServerLevel level, Vec3 centre, int participants) {
		return new Bellringer(this, level, centre, participants);
	}

	/** Now and then somebody calls the name. You nearly turn round. */
	@Override
	public void breathe(ServerPlayer player, ServerLevel level) {
		if (level.getRandom().nextInt(150) == 0) {
			Txt.actionBar(player, "&7Somebody calls Ennis. You nearly answer.");
		} else if (level.getRandom().nextInt(40) == 0) {
			Vec3 off = player.position().add(level.getRandom().nextGaussian() * 30, 8, level.getRandom().nextGaussian() * 30);
			Acts.sound(level, off, "block.bell.use", 0.5, 0.7);
		}
	}

	/**
	 * The Bellringer. It rings the one name and anybody who turns round to it is struck, until it starts ringing other names and then
	 * it is the ones who do not turn who are. It drops bell ropes across the square, lights lamps along the crossroads round you and
	 * comes out of whichever door is nearest.
	 */
	private static final class Bellringer extends CopyBoss {
		private static final int BRASS = 0xD8A848;

		Bellringer(Copy copy, ServerLevel level, Vec3 centre, int participants) {
			super(copy, body, level, centre, participants, rare("door_knocker", 0.08), rare("borrowed_name", 0.04));
			basicAttack(pct(12), 1.7);
			move(call(true), 1.6, 11);
			move(lanes("Bell Ropes", 0xB08850, 2, 24, target -> {
				List<Vec3> ends = new ArrayList<>();
				double a = boss().getRandom().nextDouble() * Math.PI;
				Vec3 along = new Vec3(Math.cos(a), 0, Math.sin(a)), across = new Vec3(-Math.sin(a), 0, Math.cos(a));
				for (int i = -3; i <= 3; i++) {
					Vec3 mid = centre().add(across.scale(i * 4 + 2));
					ends.add(mid.add(along.scale(20)));
					ends.add(mid.subtract(along.scale(20)));
				}
				return ends;
			}), 1.4, 9);
			move(circles("Crossroads", 0xFFD890, 1.6, 20, null, target -> {
				List<Vec3> spots = new ArrayList<>();
				Vec3 at = target.position();
				spots.add(at);
				for (int i = 1; i <= 4; i++) {
					spots.add(at.add(i * 3, 0, 0));
					spots.add(at.add(-i * 3, 0, 0));
					spots.add(at.add(0, 0, i * 3));
					spots.add(at.add(0, 0, -i * 3));
				}
				return spots;
			}), 1.3, 10);
			move(Moves.teleportStrike("Every Door", 4.5, pct(28)), 1.2, 13);
			move(Moves.slam("Drop the Bell", 6, pct(30)), 1.8, 14);
			move(call(false).fromPhase(2), 1.6, 12);
			phase(0.6, () -> {
				say("&7It rings for Ennis. Three of them come.");
				call(ennis, 3, 9);
			});
			phase(0.3, () -> {
				say("&cIt has started ringing names nobody has.");
				call(upstairs, 3, 9);
			});
		}

		/**
		 * It rings the name. With {@code answered} true anybody looking its way when the bell sounds is struck; with it false, anybody
		 * who is not.
		 */
		private Move call(boolean answered) {
			return Move.of(answered ? "Ennis!" : "Somebody Else", (fight, target, windup) -> {
				say(answered ? "&eIt calls your name. Do not turn round." : "&cIt calls a name. Turn round, quickly.");
				Telegraph mark = Telegraph.circle(level(), centre(), 24, windup, answered ? BRASS : 0x8A3020);
				fight.mark(mark, () -> {
					for (ServerPlayer player : present()) {
						Vec3 toBoss = boss().position().subtract(player.position()).normalize();
						boolean looking = player.getLookAngle().dot(toBoss) > 0.35;
						if (looking == answered) {
							Damage.deal(player, boss(), Hit.mob(damage(pct(32))).knockback(0));
							Acts.effect(player, MobEffects.SLOWNESS, 2, 2);
						}
					}
					Acts.sound(level(), centre(), "block.bell.use", 3, answered ? 0.5 : 0.8);
				});
			});
		}

		@Override
		protected void dress() {
			hideBody(boss());
			BlockState bronze = Blk.of("waxed_copper_block"), dark = Blk.of("waxed_oxidized_copper"), gold = Blk.of("gold_block"), rope = Blk.of("stripped_oak_log"), cloth = Blk.of("black_wool");
			Body worn = Body.on(boss())
				.block(bronze, 0, 1.0, 0, 2.8f, 0.5f, 2.8f).block(gold, 0, 0.7, 0, 3.0f, 0.2f, 3.0f).block(bronze, 0, 1.8, 0, 2.4f, 1.2f, 2.4f).block(bronze, 0, 2.8, 0, 2.0f, 1.0f, 2.0f)
				.block(dark, 0, 3.6, 0, 1.6f, 0.7f, 1.6f).block(bronze, 0, 4.2, 0, 1.0f, 0.5f, 1.0f).block(gold, 0, 4.6, 0, 0.5f, 0.4f, 0.5f)
				.block(Blk.of("iron_block"), 0, 0.2, 0, 0.6f, 0.6f, 0.6f).block(rope, 0, 6.2, 0, 0.18f, 3.0f, 0.18f)
				.block(cloth, -1.5, 2.8, 0, 0.4f, 1.6f, 0.4f).block(cloth, 1.5, 2.8, 0, 0.4f, 1.6f, 0.4f).block(Blk.of("bone_block"), -1.5, 1.8, 0.1, 0.3f, 0.4f, 0.3f)
				.block(Blk.of("bone_block"), 1.5, 1.8, 0.1, 0.3f, 0.4f, 0.3f).block(dark, 0, 2.8, 1.02, 0.9f, 0.3f, 0.06f).block(Blk.of("shroomlight"), 0, 3.6, 0.82, 0.5f, 0.25f, 0.06f);
			worn.start();
			onCleanup(worn::stop);
		}
	}
}
