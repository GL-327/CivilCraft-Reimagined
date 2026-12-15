package com.civilcraft.world.copies.kinds;

import static com.civilcraft.stats.Stat.*;

import com.civilcraft.core.Tasks;
import com.civilcraft.items.ItemKind;
import com.civilcraft.items.ability.slayer.Gear;
import com.civilcraft.mobs.Loot;
import com.civilcraft.mobs.MobType;
import com.civilcraft.mobs.Mobs;
import com.civilcraft.mobs.boss.BossFight;
import com.civilcraft.mobs.boss.Move;
import com.civilcraft.mobs.boss.Moves;
import com.civilcraft.mobs.look.Look;
import com.civilcraft.slayer.Body;
import com.civilcraft.stats.Mana;
import com.civilcraft.stats.Vitals;
import com.civilcraft.stats.damage.Damage;
import com.civilcraft.stats.damage.Hit;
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
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.CropBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

/**
 * Copy 4, Overgrowth. Every plant in the original was counted twice when it came through. Trees stand on the branches of trees,
 * roots arch over the hills like bridges and under the crowns there is nothing but green light. A seed store burst here and the
 * crew sent to cut it back are somewhere inside.
 */
public final class Overgrowth extends Copy {
	private static MobType carrier;
	private static MobType twicegrown;
	private static MobType body;
	private static final Map<UUID, Integer> STILL = new HashMap<>();
	private static final Map<UUID, Integer> RINGS = new HashMap<>();
	private static final Map<UUID, Integer> HURT = new HashMap<>();
	private static final Map<UUID, List<Seed>> SEEDS = new HashMap<>();

	private record Seed(Vec3 at, long until) {
	}

	public Overgrowth() {
		super("4", "Overgrowth", 85, 0x5E9E3A);
	}

	@Override
	public String arrival() {
		return "Count the trees if you like. There will be more on the way back.";
	}

	@Override
	public List<String> biomes() {
		return List.of("overgrowth_canopy", "overgrowth_rootland", "overgrowth_tangle");
	}

	@Override
	public List<String> rock() {
		return List.of("cc:seedloam", "stone", "deepslate");
	}

	@Override
	public String bossPlace() {
		return "overgrowth_double_grove";
	}

	@Override
	public Land land(long seed, Ground original) {
		return new Thicket(seed, original);
	}

	/**
	 * The original's hills pulled half again as high. Three kinds of ground take turns: the canopy, where trees forty blocks tall
	 * carry a second forest on their crowns, the rootland, where roots as thick as a house arch out of one hill and into the next,
	 * and the tangle, where seed mounds stand in grass that flowers in pairs.
	 */
	private static final class Thicket extends Echo {
		private static final int CANOPY = 0;
		private static final int ROOTS = 1;
		private static final int TANGLE = 2;
		private final BlockState rock = b("stone"), deep = b("deepslate"), loam = b("cc:seedloam"), bark = b("cc:twicebark"), heart = b("cc:ringwood"), grass = b("grass_block"),
			moss = b("moss_block"), carpet = b("moss_carpet"), fern = b("fern"), tuft = b("short_grass"), tallLow = b("tall_grass[half=lower]"), tallHigh = b("tall_grass[half=upper]"),
			rooted = b("rooted_dirt"), mud = b("mud"), water = b("water"), lily = b("lily_pad"), bed = b("bedrock"), crown = b("dark_oak_leaves[persistent=true]"),
			bloom = b("flowering_azalea_leaves[persistent=true]"), strand = b("oak_leaves[persistent=true]"), vine = b("cave_vines_plant[berries=true]"),
			vineTip = b("cave_vines[berries=true,age=25]"), roots = b("hanging_roots"), poppy = b("poppy"), daisy = b("oxeye_daisy"), cornflower = b("blue_orchid"), log = b("oak_log[axis=y]"),
			leaves = b("oak_leaves[persistent=true]"), birch = b("birch_log[axis=y]"), birchLeaves = b("birch_leaves[persistent=true]"), stem = b("moss_block"),
			petalRed = b("red_wool"), petalWhite = b("white_wool"), petalPink = b("pink_wool"), eye = b("yellow_concrete"), seedhead = b("cc:seedloam");

		Thicket(long seed, Ground original) {
			super(seed, original);
		}

		@Override
		public boolean echo() {
			return false;
		}

		@Override
		public int surface(int x, int z) {
			return reshape(x, z, smooth(x, z));
		}

		@Override
		protected int reshape(int x, int z, int base) {
			double up = base <= 62 ? base : 62 + (base - 62) * 1.55 + Noise.ridge(seed ^ 3, x, z, 170) * 26;
			double tangle = Noise.step(0.12, 0.3, wild(x, z));
			if (tangle > 0) {
				// Seed mounds: where the sacks came down, the hill is mostly seed.
				Noise.Cell mound = Noise.cell(seed ^ 41, x, z, 74);
				double wide = 20 + mound.roll(1) * 16, fall = Math.max(0, 1 - mound.distance() / wide);
				up += tangle * fall * fall * (16 + mound.roll(2) * 26);
			}
			return (int) Math.min(205, up);
		}

		private double wild(double x, double z) {
			return Noise.at(seed ^ 1, x, z, 300) + 0.3 * Noise.at(seed ^ 2, x, z, 95);
		}

		@Override
		public int biome(int x, int z) {
			double w = wild(x, z);
			return w > 0.2 ? TANGLE : w < -0.22 ? ROOTS : CANOPY;
		}

		@Override
		public void column(Column c) {
			int top = surface(c.x, c.z);
			int biome = biome(c.x, c.z);
			c.fill(c.minY, 0, deep);
			c.fill(1, top, rock);
			caves(c, top, 0.1);
			c.set(c.minY, bed);
			// Roots go down through the stone further than any root should.
			double vein = Noise.ridge(seed ^ 9, c.x, c.z, 34);
			if (vein > 0.88) {
				for (int y = top - 34; y < top - 4; y++) {
					if (c.solid(y) && Math.floorMod(y + c.x, 7) != 0) {
						c.set(y, rooted);
					}
				}
			}
			c.fill(top - 4, top - 1, loam);
			if (top < 62) {
				c.set(top, mud);
				c.fill(top + 1, 62, water);
				if (Noise.unit(Noise.hash(seed, c.x, c.z, 5)) < 0.12) {
					c.set(63, lily);
				}
				return;
			}
			boolean shade = biome == CANOPY && giant(c, top);
			if (biome == ROOTS) {
				arches(c, top);
			}
			long h = Noise.hash(seed, c.x, c.z, 6);
			double roll = Noise.unit(h);
			if (shade || biome == ROOTS) {
				c.set(top, moss);
				if (c.get(top + 1).isAir()) {
					c.set(top + 1, roll < 0.3 ? carpet : roll < 0.45 ? fern : roll < 0.48 ? rooted : c.get(top + 1));
				}
				return;
			}
			c.set(top, grass);
			if (biome == TANGLE) {
				// Flowers come up in pairs, side by side: the second is the count coming through again.
				double pair = Noise.unit(Noise.hash(seed, Math.floorDiv(c.x, 2), c.z, 7));
				if (pair < 0.05) {
					c.set(top + 1, pair < 0.017 ? poppy : pair < 0.034 ? daisy : cornflower);
				} else if (roll < 0.55) {
					c.set(top + 1, tallLow);
					c.set(top + 2, tallHigh);
				} else if (roll < 0.8) {
					c.set(top + 1, tuft);
				}
			} else if (roll < 0.25) {
				c.set(top + 1, tuft);
			}
		}

		/**
		 * One of the great trees, if this column is under one. The trunk flares into fins at the foot, five or six limbs climb to a
		 * crown flat enough to carry a forest. A second, smaller tree grows on out of the top of the first. True when the column
		 * is in the shade.
		 */
		private boolean giant(Column c, int top) {
			Noise.Cell t = Noise.cell(seed ^ 11, c.x, c.z, 46);
			if (biome((int) t.x(), (int) t.z()) != CANOPY) {
				return false;
			}
			int base = surface((int) t.x(), (int) t.z());
			if (base < 63) {
				return false;
			}
			double r0 = 2.4 + t.roll(1) * 2.2, reach = 13 + t.roll(3) * 7, d = t.distance();
			int tall = 30 + (int) (t.roll(2) * 20), crownY = base + tall;
			double dx = c.x - t.x(), dz = c.z - t.z(), angle = Math.atan2(dz, dx);
			int crown2 = crownY + 11 + (int) (t.roll(6) * 7);
			double r1 = r0 * 0.55, reach2 = reach * 0.45;
			if (d < r0) {
				c.fill(top + 1, d < r1 ? crown2 : crownY + 1, bark);
				if (d < 1.2) {
					c.fill(top + 1, top + 2, heart);
				}
				return true;
			}
			int fins = 4 + (int) (t.roll(4) * 3);
			if (d < r0 + 6 && arc(angle, fins, t.roll(5)) * d < 1.1) {
				c.fill(top + 1, base + (int) ((r0 + 6 - d) * 2.4), bark);
			}
			int limbs = 5 + (int) (t.roll(7) * 2);
			double out = reach * 0.62;
			if (d < out && arc(angle, limbs, t.roll(8)) * d < 1.3) {
				int y = crownY - 11 + (int) ((d - r0) * 9 / (out - r0));
				c.fill(y, y + 1, bark);
			}
			double edge = reach * (0.86 + 0.14 * Noise.at(seed ^ 13, c.x, c.z, 7));
			boolean shade = false;
			if (d < edge && t.edge() > 1.6) {
				// The crown is a floor: leaves under, earth and grass on top, so the forest up there has something to stand in.
				double inner = 1 - d / edge;
				int under = crownY - 2 - (int) (inner * 4), roof = crownY + (int) (inner * 2.5);
				c.fill(under, roof - 1, crown);
				if (d < edge - 2.5) {
					c.set(roof - 1, loam);
					c.set(roof, grass);
				} else {
					c.set(roof, crown);
				}
				long h = Noise.hash(seed, c.x, c.z, 15);
				double hang = Noise.unit(h);
				if (hang < 0.07) {
					int length = 3 + (int) (Noise.unit(Noise.mix(h)) * 11);
					BlockState strandOf = hang < 0.025 ? vine : strand;
					for (int i = 1; i <= length && c.get(under - i).isAir() && under - i > top + 2; i++) {
						c.set(under - i, i == length && strandOf == vine ? vineTip : strandOf);
					}
				}
				shade = true;
			}
			if (d < reach2) {
				// The tree that grew out of the tree.
				double inner = 1 - d / reach2;
				int under = crown2 - 1 - (int) (inner * 2), roof = crown2 + 1 + (int) (inner * 2);
				c.fill(under, roof, bloom);
				if (d < r1) {
					c.fill(roof - 1, roof, bark);
				}
			}
			return shade;
		}

		/** How far round the circle, in radians, the nearest of {@code count} evenly spaced spokes is. */
		private static double arc(double angle, int count, double turn) {
			double s = (angle / (Math.PI * 2) + turn) * count;
			return Math.abs(s - Math.round(s)) * Math.PI * 2 / count;
		}

		/** Roots thick as a cottage, coming out of one hill and going into the next, often two of them crossing. */
		private void arches(Column c, int top) {
			Noise.Cell r = Noise.cell(seed ^ 21, c.x, c.z, 62);
			int foot = surface((int) r.x(), (int) r.z());
			int count = r.roll(6) > 0.4 ? 2 : 1;
			for (int k = 0; k < count; k++) {
				double a = r.roll(7 + k) * Math.PI, span = 34 + r.roll(9 + k) * 28, rise = 13 + r.roll(11 + k) * 15, thick = 2.2 + r.roll(13 + k) * 1.8;
				double dx = c.x - r.x(), dz = c.z - r.z();
				double along = dx * Math.cos(a) + dz * Math.sin(a), across = -dx * Math.sin(a) + dz * Math.cos(a);
				if (Math.abs(across) >= thick || Math.abs(along) > span / 2) {
					continue;
				}
				double t = Math.abs(along) / (span / 2), mid = foot + k * 4 + rise * Math.sqrt(1 - t * t);
				double half = Math.sqrt(thick * thick - across * across);
				int lo = (int) Math.floor(mid - half), hi = (int) Math.ceil(mid + half);
				if (t > 0.9) {
					lo = Math.min(lo, top);
				}
				c.fill(lo, hi, bark);
				if (hi - lo > 3) {
					c.set((lo + hi) / 2, heart);
				}
				if (c.get(hi + 1).isAir()) {
					c.set(hi + 1, carpet);
				}
				if (lo - 1 > top + 1 && c.get(lo - 1).isAir()) {
					c.set(lo - 1, roots);
				}
			}
		}

		@Override
		public void dress(Dresser d) {
			// A forest on the crowns of the forest. Where a crown is grass, a tree stands on it, and some of those have one more on top.
			d.scatter(5, CANOPY, (x, y, z) -> {
				if (d.get(x, y - 1, z).getBlock() != grass.getBlock() || y < 90) {
					return;
				}
				int trunk = d.range(3, 5);
				d.tree(x, y, z, trunk, 2.4, log, leaves);
				if (d.random.nextInt(3) == 0) {
					d.tree(x, y + trunk + 2, z, d.range(2, 3), 1.6, birch, birchLeaves);
				}
			});
			// In the tangle the flowers are as tall as trees, and every stem carries two heads.
			d.scatter(0.45, TANGLE, (x, y, z) -> {
				if (d.get(x, y - 1, z).getBlock() != grass.getBlock()) {
					return;
				}
				if (d.random.nextInt(3) == 0) {
					// A hedge with a hedge growing out of it.
					d.blob(x, y + 1, z, 3.2, 2.2, 3.2, 0.25, true, leaves);
					d.blob(x, y + 4, z, 1.8, 1.4, 1.8, 0.2, true, bloom);
					return;
				}
				int tall = d.range(8, 13);
				BlockState petal = switch (d.random.nextInt(3)) {
					case 0 -> petalRed;
					case 1 -> petalWhite;
					default -> petalPink;
				};
				d.post(x, y, z, tall, stem);
				d.beam(x, y + tall / 2, z, x + 2, y + tall / 2 + 2, z + 1, 0.4, 0.4, strand);
				head(d, x, y + tall, z, 2.6, petal);
				int side = d.random.nextBoolean() ? 1 : -1;
				d.beam(x, y + tall - 4, z, x + 3 * side, y + tall - 2, z, 0.4, 0.4, stem);
				head(d, x + 3 * side, y + tall - 2, z, 1.8, petal);
			});
			// Under the roots: old stumps that grew back, and young trees in pairs.
			d.scatter(0.7, ROOTS, (x, y, z) -> {
				if (d.random.nextInt(2) == 0) {
					d.post(x, y, z, 2, heart);
					d.blob(x + 1, y + 3, z, 1.6, 1.4, 1.6, 0.3, true, leaves);
					d.beam(x, y + 1, z, x + 1, y + 3, z, 0.4, 0.4, log);
				} else {
					d.tree(x, y, z, d.range(3, 4), 1.8, log, leaves);
					d.tree(x + 2, y, z + 1, d.range(3, 4), 1.8, log, leaves);
				}
			});
		}

		private void head(Dresser d, int x, int y, int z, double radius, BlockState petal) {
			d.disc(x, y, z, radius, false, petal);
			d.disc(x, y + 1, z, radius * 0.45, false, eye);
			d.set(x, y + 1, z, seedhead);
		}
	}

	@Override
	protected void content(Kit kit) {
		Acts act = kit.acts();
		kit.block("twicebark", "Twicebark", 2.0, 0, "Bark grown over bark. Cut through one ring and there is another.");
		kit.block("seedloam", "Seedloam", 0.8, 0, "More seed than soil. It crunches.");
		kit.block("ringwood", "Ringwood", 1.6, 0, "Every ring is doubled. The tree is twice as old as it is.");
		kit.ore("sapstone", "Sapstone", 0, -40, 160, 0, Items.HONEYCOMB, "Stone that weeps. Wipe it and it weeps again.");
		kit.ore("rootiron", "Rootiron", 1, -48, 80, 0, Items.IRON_NUGGET, "Iron with roots through it. The roots are still looking for water.");
		kit.ore("amberjack", "Amberjack", 2, -64, 30, 2, Items.GOLD_NUGGET, "Amber with a seed in it. Hold it to the light and there are two.");
		kit.ore("thornlight", "Thornlight", 3, -64, 8, 6, Items.AMETHYST_SHARD, "A thorn that gives off light. It has grown since you picked it up.");
		kit.part("double_acorn", "Double Acorn", Items.WHEAT_SEEDS, "Two acorns in one cup. Plant it and stand well back.");

		kit.armour("second_growth", "Second Growth", new String[] {"Branch Crown", "Barkplate", "Rootbound Greaves", "Burl Boots"}, 0x5C4A2E, 1.05,
				"It was a sapling when you put it on.", HEALTH_REGEN, 14, STRENGTH, 18)
			.two("It grows back where it is cut. +25 Health Regen.", HEALTH_REGEN, 25)
			.four("Rings: every kill puts a ring of bark on you for 30 seconds, +14 Defense and +6 Strength each, up to eight rings.", DEFENSE, 30)
			.on(1, Kit.onKill("Rings", 0, "With the whole set worn, every kill adds a ring of bark: +14 Defense and +6 Strength for 30 seconds, up to eight.", (player, dead) -> {
				if (Gear.setForm(player, "second_growth") < Gear.FULL_SET) {
					return;
				}
				int rings = Math.min(8, RINGS.merge(player.getUUID(), 1, Integer::sum));
				long mark = Tasks.tick();
				act.buff(player, "bark_rings", 30, DEFENSE, 14 * rings, STRENGTH, 6 * rings);
				Tasks.later(600, () -> {
					if (Tasks.tick() - mark >= 600) {
						RINGS.remove(player.getUUID());
					}
				});
				Acts.sound(player, "block.wood.place", 0.8, 0.6 + rings * 0.05);
			})).winged().make();

		kit.gear("clearing_axe", "Clearing Axe", ItemKind.AXE, true, "Made for a path that closed behind the crew every night.",
			List.of(Kit.click("Timber", 55, 6, "Marks a line fourteen blocks ahead. A second later a trunk comes down along it and leaves everything under it slowed.", player -> {
				Vec3 from = player.position(), way = com.civilcraft.slayer.Kit.flat(player.getLookAngle()), to = from.add(way.scale(14));
				Telegraph.line(player.level(), from, to, 2.4, 20, 0x8A6A3A).onFire(() -> {
					Gear.along(player, from.add(0, 0.8, 0), to.add(0, 0.8, 0), 1.3).forEach(each -> {
						act.strike(player, each, 340);
						if (!Gear.resistsControl(each)) {
							Acts.effect(each, MobEffects.SLOWNESS, 2.5, 4);
						}
					});
					Erupt.spikes(player.level(), from.add(way.scale(7)), 4, 8, Blk.of("cc:twicebark"), new Erupt.Options(2.2f, 0.9f, 12, 6));
					Acts.sound(player.level(), from.add(way.scale(7)), "entity.zombie.break_wooden_door", 1.2, 0.5);
				});
				Acts.sound(player, "block.wood.break", 1, 0.6);
			})), DAMAGE, 240, STRENGTH, 95, CRIT_DAMAGE, 40);
		kit.gear("grafting_knife", "Grafting Knife", ItemKind.DAGGER, false, "For taking cuttings. Everything here takes.",
			List.of(Kit.onHit("Graft", 0, "A hit on an enemy that is slowed takes a cutting from it: it is cut again for 170 and you mend by 2% of your health.", (player, target) -> {
				if (target.hasEffect(MobEffects.SLOWNESS)) {
					act.strike(player, target, 170);
					Acts.heal(player, 0.02);
					Acts.sound(player, "block.rooted_dirt.place", 0.8, 0.9);
				}
			})), DAMAGE, 120, STRENGTH, 60, CRIT_CHANCE, 14, ATTACK_SPEED, 10);
		kit.gear("sprout_spear", "Sprout Spear", ItemKind.SPEAR, false, "The shaft is alive. It has put out two leaves since breakfast.",
			List.of(Kit.click("Sprout Line", 50, 5, "Drives the butt into the ground. Wooden spikes come up one after another toward where you look.", player -> {
				Vec3 start = player.position(), way = com.civilcraft.slayer.Kit.flat(player.getLookAngle());
				BlockState spike = Blk.of("cc:twicebark");
				for (int i = 1; i <= 6; i++) {
					Vec3 at = start.add(way.scale(i * 2.2));
					Tasks.later(i * 3, () -> act.eruption(player, at, 0x6AB040, 1.8, 2, 160, spike, hit -> hit.forEach(each -> Acts.effect(each, MobEffects.SLOWNESS, 1, 2))));
				}
				Acts.sound(player, "block.rooted_dirt.break", 1, 0.6);
			})), DAMAGE, 180, STRENGTH, 80, SPEED, 8);
		kit.gear("bramble_bow", "Bramble Bow", ItemKind.BOW, false, "Strung with a bramble that has not stopped growing.",
			List.of(Kit.onHit("Seeded", 1, "An arrow that hits plants a seed. Four seconds later thorns burst up where it struck.", (player, target) -> {
				Vec3 at = target.position();
				act.blast(player, at, 0x8AC040, 3.5, 80, 280, hit -> Acts.sound(player.level(), at, "block.sweet_berry_bush.break", 1.2, 0.6));
			})), DAMAGE, 170, STRENGTH, 75, CRIT_CHANCE, 10);
		kit.gear("rootstaff", "Rootstaff", ItemKind.STAFF, false, "It grew to fit the hand of whoever held it last.",
			List.of(Kit.click("Twice Over", 75, 5, "Strikes where you look. A second later it strikes the same place again, wider.", player -> {
				Vec3 at = Acts.aim(player, 20);
				act.blast(player, at, 0x9AE070, 3.5, 12, 330, hit -> {
				});
				Tasks.later(32, () -> act.blast(player, at, 0x4E9A34, 6, 12, 330, hit -> {
				}));
				Acts.sound(player, "block.big_dripleaf.tilt_down", 1, 0.6);
			})), DAMAGE, 90, INTELLIGENCE, 220);

		kit.tool(ItemKind.PICKAXE, "root_pick", "Root Pick", "The roots go down further than the rock does.", null, MINING_SPEED, 20);
		kit.tool(ItemKind.TOOL_AXE, "sap_hatchet", "Sap Hatchet", "The cut fills with sap before you can make the next.", null, STRENGTH, 15);
		kit.tool(ItemKind.SHOVEL, "seed_trowel", "Seed Trowel", "Every hole it digs has a seed in the bottom already.", null, HEALTH, 30);
		kit.tool(ItemKind.HOE, "doubling_hoe", "Doubling Hoe", "Plant one row and two come up.",
			Kit.click("Second Sowing", 30, 20, "Every crop within two blocks of you grows on by a stage.", player -> {
				ServerLevel level = player.level();
				BlockPos middle = player.blockPosition();
				for (BlockPos at : BlockPos.betweenClosed(middle.offset(-2, -1, -2), middle.offset(2, 1, 2))) {
					BlockState state = level.getBlockState(at);
					if (state.getBlock() instanceof CropBlock crop && crop.isValidBonemealTarget(level, at, state, net.minecraft.world.level.block.BonemealSource.INTERACTION)) {
						crop.performBonemeal(level, level.getRandom(), at.immutable(), state, net.minecraft.world.level.block.BonemealSource.INTERACTION);
					}
				}
				Acts.sound(player, "item.bone_meal.use", 1, 0.8);
			}), SPEED, 8);
		kit.tool(ItemKind.FISHING_ROD, "vine_rod", "Vine Rod", "The line grows longer while you wait.", null, FISHING_SPEED, 6);

		kit.charm("twin_leaf", "Twin Leaf", Items.OAK_LEAVES, "Two leaves on one stalk. Each thinks it is the only one.",
			"With leaves over your head, nothing more than eight blocks off can keep track of you.", player -> {
				BlockPos head = player.blockPosition();
				boolean covered = false;
				for (int up = 2; up <= 9 && !covered; up++) {
					covered = player.level().getBlockState(head.above(up)).is(BlockTags.LEAVES);
				}
				if (covered) {
					player.level().getEntitiesOfClass(Mob.class, player.getBoundingBox().inflate(32), mob -> mob.getTarget() == player && mob.distanceToSqr(player) > 64 && BossFight.of(mob) == null)
						.forEach(mob -> mob.setTarget(null));
				}
			}, DEFENSE, 25, SPEED, 6);
		kit.charm("spilling_pouch", "Spilling Pouch", Items.BUNDLE, "It is never quite empty and it is never quite full.",
			"When a creature hurts you a seed drops near you. Step on it in ten seconds and it mends 4% of your health.", Overgrowth::pouch, HEALTH, 50, HEALTH_REGEN, 8);
		kit.food("windfall_pie", "Windfall Pie", Items.PUMPKIN_PIE, "The apples fell twice. They are still good.", "Eat", "Fills your mana and gives 60 more Intelligence for a minute.", 45, player -> {
			Mana.restore(player, Mana.max(player));
			act.buff(player, "windfall_pie", 60, INTELLIGENCE, 60);
		}, "minecraft:apple", 2, "minecraft:sugar", 1);
		kit.food("sap_tea", "Sap Tea", Items.HONEY_BOTTLE, "It sets if you leave it.", "Drink", "Gives 30 more Ferocity for 30 seconds.", 30,
			player -> act.buff(player, "sap_tea", 30, FEROCITY, 30), "minecraft:glass_bottle", 2, "minecraft:honeycomb", 1);
		kit.odd("second_sapling", "Second Sapling", Items.OAK_SAPLING, "It has already grown once. It is happy to do it again.",
			Kit.click("Grow", 0, 40, "Plants it where you look. Over two seconds it grows into an oak you can climb.", player -> grow(player.level(), Acts.aim(player, 6))));

		carrier = kit.creature(MobType.define("overgrowth_seedcarrier", EntityTypes.ZOMBIE).name("Seed Carrier").hp(30).speed(1.05).equip(EquipmentSlot.OFFHAND, "minecraft:wheat_seeds")
			.every(100, mob -> {
				// Roots come up round whoever it is following and hold them a moment.
				LivingEntity target = mob.getTarget();
				if (target != null && target.distanceToSqr(mob) < 100 && mob.level() instanceof ServerLevel level) {
					Acts.effect(target, MobEffects.SLOWNESS, 1.5, 5);
					Acts.ring(level, target.position(), Blk.of("hanging_roots"), 6, 0.9, 0.6f, 30);
					Acts.sound(target, "block.rooted_dirt.place", 1, 0.6);
				}
			}), Look.suit("overgrowth_seedcarrier").withHead());
		twicegrown = kit.creature(MobType.define("overgrowth_twicegrown", EntityTypes.SKELETON).name("Twice-Grown").hp(24).equip(EquipmentSlot.MAINHAND, "minecraft:bow")
			.every(10, mob -> {
				// Cut it in half and you have two of it.
				if (!mob.entityTags().contains("overgrowth_split") && Vitals.hp(mob) < Vitals.maxHp(mob) * 0.5 && mob.level() instanceof ServerLevel level) {
					mob.addTag("overgrowth_split");
					Mob other = Mobs.spawn(twicegrown, level, mob.position().add(0.7, 0, 0.7));
					other.addTag("overgrowth_split");
					Mobs.setMaxHp(other, Vitals.maxHp(mob) * 0.5);
					other.setTarget(mob.getTarget());
					Acts.sound(mob, "block.azalea_leaves.break", 1.2, 0.7);
				}
			}), Look.suit("overgrowth_twicegrown").withHead());
		hunter(kit.creature(MobType.define("overgrowth_pruner", EntityTypes.VINDICATOR).name("The Pruner").hp(44).speed(1.15).scale(1.1).equip(EquipmentSlot.MAINHAND, "minecraft:iron_axe")
			.every(5, mob -> {
				// Leaves are no wall to it. It cuts its way straight through.
				if (mob.getTarget() != null && mob.level() instanceof ServerLevel level) {
					BlockPos at = mob.blockPosition();
					for (BlockPos each : BlockPos.betweenClosed(at.offset(-1, 0, -1), at.offset(1, 2, 1))) {
						if (level.getBlockState(each).is(BlockTags.LEAVES)) {
							level.destroyBlock(each, false);
						}
					}
				}
			}), Look.suit("overgrowth_pruner").withHead()));
		local(carrier, 6);
		local(twicegrown, 4);
		body = kit.creature(CopyBoss.body("overgrowth_double_oak", "The Double Oak", EntityTypes.ZOMBIE, 2.6), null);

		site("overgrowth_seed_store", "The Burst Seed Store", 4, "overgrowth_seedcarrier", "overgrowth_seedcarrier", "overgrowth_twicegrown");
		site("overgrowth_cutters_camp", "The Cutters' Last Camp", 4, "overgrowth_twicegrown", "overgrowth_seedcarrier");
		site("overgrowth_glasshouse", "The Glasshouse in the Glasshouse", 3, "overgrowth_twicegrown", "overgrowth_twicegrown", "overgrowth_seedcarrier");
		kit.loot("overgrowth_seed_store", Loot.drop("minecraft:wheat_seeds", 6, 20, 0.9), Loot.drop("windfall_pie", 1, 2, 0.5), Loot.drop("minecraft:iron_ingot", 2, 8, 0.5), Loot.rare("spilling_pouch", 0.02));
		kit.loot("overgrowth_cutters_camp", Loot.drop("sap_tea", 1, 2, 0.6), Loot.drop("division_scrap", 1, 3, 0.4), Loot.drop("minecraft:iron_axe", 1, 1, 0.2), Loot.rare("twin_leaf", 0.02));
		kit.loot("overgrowth_glasshouse", Loot.drop("minecraft:bone_meal", 4, 12, 0.8), Loot.drop("minecraft:gold_ingot", 2, 6, 0.4), Loot.rare("second_sapling", 0.01));
		kit.loot("overgrowth_double_grove", Loot.drop("minecraft:gold_ingot", 4, 12, 0.6), Loot.drop("windfall_pie", 2, 4, 0.7));
	}

	/** The pouch drops a seed each time a creature lands a blow, and mends whoever steps on one in time. */
	private static void pouch(ServerPlayer player) {
		UUID id = player.getUUID();
		List<Seed> seeds = SEEDS.computeIfAbsent(id, key -> new ArrayList<>());
		int stamp = player.getLastHurtByMobTimestamp();
		Integer was = HURT.put(id, stamp);
		long now = Tasks.tick();
		if (was != null && was != stamp && seeds.size() < 4) {
			double a = player.getRandom().nextDouble() * Math.PI * 2;
			Vec3 at = player.position().add(Math.cos(a) * 2.5, 0, Math.sin(a) * 2.5);
			seeds.add(new Seed(at, now + 200));
			Telegraph.circle(player.level(), at, 0.7, 200, 0x9AD050);
		}
		seeds.removeIf(seed -> {
			if (seed.at().distanceToSqr(player.position()) < 1.6) {
				Acts.heal(player, 0.04);
				Acts.sound(player, "block.azalea.place", 1, 1.3);
				return true;
			}
			return now > seed.until();
		});
	}

	/** Grows an oak where somebody points, a block a tick at a time, in air only. */
	private static void grow(ServerLevel level, Vec3 aim) {
		BlockPos foot = BlockPos.containing(aim);
		for (int i = 0; i < 4 && level.getBlockState(foot.below()).isAir(); i++) {
			foot = foot.below();
		}
		BlockPos root = foot;
		BlockState log = Blk.of("oak_log"), leaves = Blk.of("oak_leaves[persistent=true]");
		for (int y = 0; y < 7; y++) {
			BlockPos at = root.above(y);
			Tasks.later(y * 4, () -> {
				if (level.getBlockState(at).canBeReplaced()) {
					level.setBlockAndUpdate(at, log);
				}
			});
		}
		Tasks.later(30, () -> {
			for (BlockPos at : BlockPos.betweenClosed(root.offset(-3, 4, -3), root.offset(3, 8, 3))) {
				double dx = at.getX() - root.getX(), dy = (at.getY() - root.getY() - 6) * 1.4, dz = at.getZ() - root.getZ();
				if (dx * dx + dy * dy + dz * dz < 10 && level.getBlockState(at).isAir()) {
					level.setBlockAndUpdate(at, leaves);
				}
			}
			Acts.sound(level, Vec3.atCenterOf(root), "block.azalea_leaves.place", 1.2, 0.7);
		});
	}

	@Override
	public CopyBoss boss(ServerLevel level, Vec3 centre, int participants) {
		return new DoubleOak(this, level, centre, participants);
	}

	/**
	 * The Double Oak. Two oaks grown into one, each sure the other is the copy. Its roots run out under the floor in spokes and its
	 * seeds land twice. When it is hurt enough its crowns close over the clearing so that only three spots of light are left.
	 */
	private static final class DoubleOak extends CopyBoss {
		private static final int BARK = 0x8A6A3A;
		private static final int SEED = 0xD8C060;
		private static final int LEAF = 0x5EA83A;
		private static final int LIGHT = 0xD8FF9A;

		DoubleOak(Copy copy, ServerLevel level, Vec3 centre, int participants) {
			super(copy, body, level, centre, participants, rare("twin_leaf", 0.08), rare("second_sapling", 0.04));
			basicAttack(pct(12), 1.8);
			move(rootRun(), 1.4, 9);
			move(seedfall(), 1.5, 11);
			move(Moves.tether("Strangler", 16, pct(14), 0.9), 1.2, 12);
			move(Moves.slam("Heavy Bough", 7, pct(30)), 1.6, 10);
			move(Moves.pool("Sap Pool", 3.5, 6, pct(5)).fromPhase(2), 1.0, 14);
			move(canopy().fromPhase(2), 1.9, 18);
			phase(0.6, () -> {
				say("&7It splits down the grain. Both halves stand up.");
				call(carrier, 3, 9);
			});
			phase(0.3, () -> {
				say("&cThe second half has put down roots of its own.");
				call(twicegrown, 3, 9);
			});
		}

		/** Roots run out under the floor along six spokes, a step at a time. */
		private Move rootRun() {
			return Move.of("Root Run", (fight, target, windup) -> {
				fight.cue(SoundEvents.EVOKER_PREPARE_ATTACK, 0.6f);
				Vec3 from = boss().position();
				double turn = boss().getRandom().nextDouble() * Math.PI;
				BlockState wood = Blk.of("cc:twicebark");
				for (int k = 0; k < 6; k++) {
					double a = turn + k * Math.PI / 3;
					Vec3 way = new Vec3(Math.cos(a), 0, Math.sin(a));
					for (int i = 1; i <= 7; i++) {
						Vec3 at = from.add(way.scale(i * 2.6));
						Telegraph mark = Telegraph.circle(level(), at, 1.7, windup + i * 4, BARK);
						fight.mark(mark, () -> {
							fight.hit(mark, pct(18), 0.5, at);
							Erupt.spikes(level(), at, 1.7, 3, wood, new Erupt.Options(2.0f, 0.8f, 10, 5));
						});
					}
				}
			});
		}

		/** Seeds land where everyone stands and round the clearing, and a moment later each one comes up as a bush, wider. */
		private Move seedfall() {
			return Move.of("Seedfall", (fight, target, windup) -> {
				fight.cue(SoundEvents.BONE_MEAL_USE, 0.6f);
				List<Vec3> spots = new ArrayList<>(everyone());
				for (int i = 0; i < 7; i++) {
					spots.add(centre().add(boss().getRandom().nextGaussian() * 8, 0, boss().getRandom().nextGaussian() * 8));
				}
				BlockState bush = Blk.of("azalea_leaves");
				for (Vec3 at : spots) {
					Telegraph seed = Telegraph.circle(level(), at, 1.4, windup, SEED);
					fight.mark(seed, () -> {
						fight.hit(seed, pct(12), 0.2, at);
						Telegraph shoot = Telegraph.circle(level(), at, 3.2, 30, LEAF);
						fight.mark(shoot, () -> {
							fight.hit(shoot, pct(24), 0.7, at);
							Erupt.spikes(level(), at, 3.2, 6, bush, new Erupt.Options(2.4f, 0.9f, 12, 6));
						});
					});
				}
			});
		}

		/** Both crowns close. It goes dark, and only three spots of light are safe to stand in. */
		private Move canopy() {
			return Move.of("The Canopy Closes", (fight, target, windup) -> {
				fight.cue(SoundEvents.CHORUS_FLOWER_GROW, 0.5f);
				List<Vec3> safe = round(centre(), 3, 9, boss().getRandom().nextDouble() * 6);
				for (Vec3 at : safe) {
					fight.mark(Telegraph.circle(level(), at, 2.6, windup, LIGHT), () -> {
					});
				}
				for (ServerPlayer player : present()) {
					Acts.effect(player, MobEffects.DARKNESS, windup / 20.0 + 2, 1);
				}
				fight.after(windup, () -> {
					for (ServerPlayer player : present()) {
						boolean lit = safe.stream().anyMatch(at -> Math.hypot(at.x - player.getX(), at.z - player.getZ()) < 2.8);
						if (!lit) {
							Damage.deal(player, boss(), Hit.mob(damage(pct(42))).knockback(0));
						}
					}
					Acts.sound(level(), centre(), "block.azalea_leaves.break", 2, 0.5);
				});
			});
		}

		@Override
		protected void dress() {
			hideBody(boss());
			BlockState oak = Blk.of("oak_log"), dark = Blk.of("dark_oak_log"), wood = Blk.of("dark_oak_wood"), leaves = Blk.of("oak_leaves"), bloom = Blk.of("flowering_azalea_leaves"),
				dleaves = Blk.of("dark_oak_leaves"), glow = Blk.of("shroomlight");
			Body worn = Body.on(boss())
				.block(wood, 0.9, 0.3, 0.6, 1.2f, 0.6f, 0.8f).block(wood, -1.0, 0.3, 0.5, 1.1f, 0.6f, 0.9f).block(wood, 0.2, 0.3, -1.0, 0.9f, 0.6f, 1.3f).block(wood, -0.6, 0.25, -0.8, 0.7f, 0.5f, 0.7f)
				.block(oak, -0.55, 2.0, 0, 1.0f, 3.4f, 1.0f).block(dark, 0.6, 2.4, 0.05, 1.0f, 4.2f, 1.0f)
				.block(oak, -1.3, 3.7, 0, 0.35f, 1.6f, 0.35f, 25).block(dark, 1.4, 4.3, 0, 0.35f, 1.6f, 0.35f, -25)
				.block(leaves, -1.2, 4.6, 0, 2.6f, 1.8f, 2.4f).block(dleaves, 1.1, 5.6, 0.1, 2.4f, 1.8f, 2.2f).block(bloom, 0, 6.3, -0.1, 1.8f, 1.0f, 1.8f)
				.block(leaves, -2.2, 4.2, 0.6, 0.9f, 0.9f, 0.9f).block(dleaves, 2.3, 5.0, -0.5, 0.9f, 0.9f, 0.9f)
				.block(glow, -0.55, 3.2, 0.52, 0.28f, 0.28f, 0.1f).block(glow, 0.6, 3.6, 0.52, 0.28f, 0.28f, 0.1f).block(Blk.of("cc:ringwood"), 0.02, 1.4, 0.45, 0.25f, 2.2f, 0.15f);
			worn.start();
			onCleanup(worn::stop);
		}
	}

	/** Stand still long enough and the grass starts to grow over your boots. */
	@Override
	public void breathe(ServerPlayer player, ServerLevel level) {
		if (player.getKnownMovement().horizontalDistanceSqr() > 0.0004) {
			STILL.remove(player.getUUID());
			return;
		}
		int still = STILL.merge(player.getUUID(), 1, Integer::sum);
		if (still >= 8) {
			Acts.effect(player, MobEffects.SLOWNESS, 1.5, still >= 14 ? 2 : 1);
			if (still == 8) {
				Acts.sound(player, "block.grass.place", 0.9, 0.6);
			}
		}
	}
}
