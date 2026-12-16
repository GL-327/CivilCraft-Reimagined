package com.civilcraft.world.copies.kinds;

import static com.civilcraft.stats.Stat.*;

import com.civilcraft.core.Tasks;
import com.civilcraft.core.text.Txt;
import com.civilcraft.items.CustomItems;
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
import com.civilcraft.vfx.Erupt;
import com.civilcraft.vfx.Sfx;
import com.civilcraft.vfx.Telegraph;
import com.civilcraft.world.copies.Acts;
import com.civilcraft.world.copies.Blk;
import com.civilcraft.world.copies.Copy;
import com.civilcraft.world.copies.CopyBoss;
import com.civilcraft.world.copies.CopySites;
import com.civilcraft.world.copies.CopyWorlds;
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
import java.util.Optional;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.core.GlobalPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.protocol.game.ClientboundSetEntityMotionPacket;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.ExperienceOrb;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.LodestoneTracker;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/**
 * Copy 31, True North. Every compass in a Division came to point at one surveyor, and the iron followed. Black sand pulled up into
 * lattices of spikes along field lines, floating lodestone islands that lean towards each other with a mountain of sand reaching up
 * under each, plates of slate split into red and blue domains with cliffs between them, and a pale calm basin where the field
 * cancels and a compass has nothing to say. Metal is pulled and pushed by the ground it stands on. The field also turns over now
 * and then and everything it did does the opposite.
 */
public final class TrueNorth extends Copy {
	private static final String[] PARTS = {"blacksand_spikes", "lode_reach", "pole_domains", "the_null"};
	private static final int RED = 0xD8503C;
	private static final int PALE = 0xEFEAE0;
	private static final int FIELD = 0x6C9BD8;
	private static final int DARK = 0x3C4048;
	private static final long TURN = 12000;
	private static final String[] METAL = {"iron", "steel", "chainmail", "lode", "blacksand", "polarite", "driftsteel", "needle", "compass", "shield", "anvil", "bucket", "shears", "crossbow", "magnet"};
	private static final String[] CARRIED = {"lodestar", "blacksand_iron", "polarite", "driftsteel"};
	private static final EquipmentSlot[] SLOTS = {EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET, EquipmentSlot.MAINHAND, EquipmentSlot.OFFHAND};
	private static final double[] WEIGHT = {1, 2, 1.5, 1, 1, 0.5};
	private static final Map<UUID, Long> SHIELDED = new HashMap<>();
	private static MobType filing;
	private static MobType horseshoe;
	private static MobType body;

	public TrueNorth() {
		super("31", "True North", -28, 0xB8504A);
	}

	// ---------------------------------------------------------------- what the field does to somebody

	private static int metalOf(ItemStack stack) {
		if (stack.isEmpty()) {
			return 0;
		}
		com.civilcraft.items.CustomItem custom = CustomItems.of(stack);
		String id = custom != null ? custom.id() : BuiltInRegistries.ITEM.getKey(stack.getItem()).getPath();
		if (id.startsWith("driftplate")) {
			return 0;
		}
		for (String key : METAL) {
			if (id.contains(key)) {
				return 1;
			}
		}
		return 0;
	}

	/** How much of this copy's iron somebody is wearing and carrying. Armour counts most, then the hands, then the pockets. */
	public static double load(ServerPlayer player) {
		double sum = 0;
		for (int i = 0; i < SLOTS.length; i++) {
			sum += metalOf(player.getItemBySlot(SLOTS[i])) * WEIGHT[i];
		}
		int ore = 0;
		for (int i = 0; i < player.getInventory().getContainerSize(); i++) {
			ItemStack stack = player.getInventory().getItem(i);
			com.civilcraft.items.CustomItem custom = stack.isEmpty() ? null : CustomItems.of(stack);
			if (custom != null) {
				for (String key : CARRIED) {
					if (custom.id().contains(key)) {
						ore += stack.getCount();
						break;
					}
				}
			}
		}
		return sum + Math.min(3, ore / 24.0);
	}

	/** Whether the field has no hold on somebody: the full set, or the pocket compass in the last few seconds. */
	public static boolean inert(ServerPlayer player) {
		Long last = SHIELDED.get(player.getUUID());
		return Gear.setForm(player, "driftplate") > 0 || last != null && Tasks.tick() - last < 70;
	}

	/** What the field would do to somebody here, 0 when it can do nothing. */
	private static double pullOn(ServerPlayer player) {
		return inert(player) ? 0 : load(player);
	}

	private static void shove(ServerPlayer player, double x, double y, double z) {
		player.setDeltaMovement(player.getDeltaMovement().add(x, y, z));
		player.connection.send(new ClientboundSetEntityMotionPacket(player));
	}

	/** True for a stretch at the end of every turn, when the field is the wrong way round. */
	public static boolean turned(long tick) {
		return tick % TURN >= TURN - 800;
	}

	@Override
	public String arrival() {
		return "Reading: wrong. Every needle here agrees with every other one.";
	}

	@Override
	public List<String> biomes() {
		return List.of(PARTS);
	}

	@Override
	public List<String> rock() {
		return List.of("cc:lode_rock", "cc:lode_sand", "cc:pole_slate");
	}

	@Override
	public String bossPlace() {
		return "truenorth_the_pole";
	}

	/** Every compass here points at the pole, and a second pole would leave them nothing to agree on. */
	@Override
	public int bossRooms() {
		return 1;
	}

	@Override
	public Land land(long seed, Ground original) {
		return new Reach(seed);
	}

	/**
	 * Iron is pulled about by where it stands. In the spike fields the sand clings to it. Under an island it is lifted towards the
	 * stone. On a red plateau it is shoved off and in a blue basin it is held. In the basin nothing happens and a compass spins. Every
	 * compass anywhere else points at the pole.
	 */
	@Override
	public void breathe(ServerPlayer player, ServerLevel level) {
		Reach land = new Reach(level.getSeed());
		int x = player.getBlockX(), z = player.getBlockZ();
		int kind = land.biome(x, z);
		pointCompasses(player, kind);
		long tick = level.getGameTime();
		if (tick % TURN >= TURN - 800 && tick % TURN < TURN - 780) {
			Txt.actionBar(player, "&7The needle swings right round.");
			Acts.sound(player, "block.respawn_anchor.charge", 1, 0.6);
		}
		double load = pullOn(player);
		if (load <= 0 || kind == 3) {
			return;
		}
		double sign = turned(tick) ? -1 : 1;
		double weight = Math.min(load, 6);
		switch (kind) {
			case 0 -> {
				if (sign > 0) {
					Acts.effect(player, MobEffects.SLOWNESS, 2.5, 1 + (int) (weight / 3));
				} else {
					shove(player, 0, 0.35 * Math.min(weight, 3) / 3, 0);
				}
			}
			case 1 -> {
				Reach.Isl island = land.nearest(x, z);
				if (island != null) {
					double d = Math.hypot(island.x() - player.getX(), island.z() - player.getZ());
					if (d < island.r() * 1.5) {
						Vec3 way = new Vec3(island.x() - player.getX(), 0, island.z() - player.getZ()).normalize();
						double up = 0.13 * weight * sign + (sign > 0 ? 0.1 : 0);
						shove(player, way.x * 0.05 * weight * sign, Math.min(0.9, up), way.z * 0.05 * weight * sign);
						Acts.effect(player, MobEffects.SLOW_FALLING, 4, 1);
						Sfx.burst(player.level(), player.position().add(0, 1, 0), ParticleTypes.ELECTRIC_SPARK, 6, 0.3);
					}
				}
			}
			default -> {
				Noise.Cell domain = land.domain(x, z);
				Vec3 out = new Vec3(player.getX() - domain.x(), 0, player.getZ() - domain.z()).normalize();
				double pole = land.pole(x, z) * sign;
				shove(player, out.x * 0.14 * weight * pole, 0.1, out.z * 0.14 * weight * pole);
			}
		}
	}

	/** Every plain compass points at the pole, except where the field cancels and it goes back to spinning. */
	private void pointCompasses(ServerPlayer player, int kind) {
		CopySites.Placed place = CopyWorlds.sites(this).bossPlace();
		if (place == null) {
			return;
		}
		LodestoneTracker pointing = new LodestoneTracker(Optional.of(GlobalPos.of(player.level().dimension(), place.zone("boss"))), false);
		for (int i = 0; i < player.getInventory().getContainerSize(); i++) {
			ItemStack stack = player.getInventory().getItem(i);
			if (!stack.is(Items.COMPASS) || CustomItems.of(stack) != null) {
				continue;
			}
			if (kind == 3) {
				stack.remove(DataComponents.LODESTONE_TRACKER);
			} else if (!pointing.equals(stack.get(DataComponents.LODESTONE_TRACKER))) {
				stack.set(DataComponents.LODESTONE_TRACKER, pointing);
			}
		}
	}

	/**
	 * Four kinds of ground in cells about 260 blocks across. Spike fields are lattices of sand cones standing tall along a few lines
	 * and flat between them, with a few giants. Reach is rolling sand with lodestone islands over it, each leaning towards the island
	 * next to it, and under each a mountain of sand pulled up to meet it. Domains are slate plates, high ones and low ones, cut off
	 * square at their edges. The basin is a dead flat ring of chalk with a compass rose laid in it.
	 */
	private static final class Reach extends Land {
		private static final int BASE = 80;
		private static final int SPACING = 190;
		private static final double[] DENSITY = {0.3, 0.9, 0.3, 0.0};
		private final BlockState sand = b("cc:lode_sand"), rock = b("cc:lode_rock"), slate = b("cc:pole_slate"), chalk = b("cc:null_chalk"), bed = b("bedrock"), air = b("air"),
			north = b("red_terracotta"), south = b("light_blue_terracotta"), lode = b("lodestone"), red = b("red_concrete"), black = b("black_concrete"), grey = b("light_gray_concrete");

		record Isl(int i, int j, double x, double z, double r, double top, double thick, boolean on, double ux, double uz, double tilt) {
		}

		record Cover(Isl isl, double t, int top, int bottom) {
		}

		Reach(long seed) {
			super(seed);
		}

		@Override
		public int seaLevel() {
			return -64;
		}

		int kindAt(double x, double z) {
			return (int) (Noise.cell(seed ^ 1, x, z, 260).roll(1) * 4);
		}

		Noise.Cell domain(int x, int z) {
			return Noise.cell(seed ^ 10, x, z, 95);
		}

		int pole(int x, int z) {
			return domain(x, z).roll(1) < 0.5 ? 1 : -1;
		}

		Isl raw(int i, int j) {
			long h = Noise.hash(seed ^ 77, i, j);
			double cx = (i + 0.2 + 0.6 * Noise.unit(h)) * SPACING, cz = (j + 0.2 + 0.6 * Noise.unit(Noise.mix(h + 1))) * SPACING;
			double chance = Noise.unit(Noise.mix(h + 5));
			boolean on = chance < 0.9 && chance < DENSITY[kindAt(cx, cz)];
			return new Isl(i, j, cx, cz, 20 + 10 * Noise.unit(Noise.mix(h + 2)), BASE + 78 + 50 * Noise.unit(Noise.mix(h + 3)), 9 + 9 * Noise.unit(Noise.mix(h + 4)), on, 0, 0, 0);
		}

		/** The island with its lean: towards whichever island next to it is nearest, and tilted up or down to meet it. */
		Isl partnered(Isl a) {
			Isl best = null;
			double bestD = Double.MAX_VALUE;
			for (int[] o : new int[][] {{1, 0}, {-1, 0}, {0, 1}, {0, -1}}) {
				Isl n = raw(a.i() + o[0], a.j() + o[1]);
				double d = Math.hypot(n.x() - a.x(), n.z() - a.z());
				if (n.on() && d < bestD) {
					best = n;
					bestD = d;
				}
			}
			if (best == null) {
				return a;
			}
			return new Isl(a.i(), a.j(), a.x(), a.z(), a.r(), a.top(), a.thick(), true, (best.x() - a.x()) / bestD, (best.z() - a.z()) / bestD,
				Math.clamp((best.top() - a.top()) / bestD * 0.8, -0.2, 0.2));
		}

		/** The island whose middle is nearest, if any is near enough to matter. */
		Isl nearest(int x, int z) {
			int ci = Math.floorDiv(x, SPACING), cj = Math.floorDiv(z, SPACING);
			Isl best = null;
			double bestD = Double.MAX_VALUE;
			for (int i = ci - 1; i <= ci + 1; i++) {
				for (int j = cj - 1; j <= cj + 1; j++) {
					Isl a = raw(i, j);
					double d = Math.hypot(x - a.x(), z - a.z());
					if (a.on() && d < bestD) {
						best = a;
						bestD = d;
					}
				}
			}
			return best;
		}

		/** The island over this column, with the heights of its top and its underside. Null in clear air. */
		Cover cover(int x, int z) {
			int ci = Math.floorDiv(x, SPACING), cj = Math.floorDiv(z, SPACING);
			for (int i = ci - 1; i <= ci + 1; i++) {
				for (int j = cj - 1; j <= cj + 1; j++) {
					Isl a = raw(i, j);
					if (!a.on() || Math.hypot(x - a.x(), z - a.z()) > a.r() * 1.75) {
						continue;
					}
					a = partnered(a);
					double dx = x - a.x(), dz = z - a.z(), along = dx * a.ux() + dz * a.uz(), side = -dx * a.uz() + dz * a.ux();
					double ae = along > 0 ? along / 1.5 : along;
					double t = Math.sqrt(ae * ae + side * side) / a.r() * (1 + 0.12 * Noise.at(seed ^ 78, x, z, 12));
					if (t >= 1) {
						continue;
					}
					double top = a.top() + 4 * (1 - t * t) + a.tilt() * along;
					double bottom = top - a.thick() * (1 - t * t) - 24 * Math.pow(1 - t, 2.5);
					return new Cover(a, t, (int) Math.round(top), (int) Math.round(bottom));
				}
			}
			return null;
		}

		/** Everything one column needs to know about the ground there. */
		private final class Here {
			int kind;
			double blend;
			double h;
			int pole;
			boolean spike;
			Noise.Cell cell;

			Here(int x, int z) {
				cell = Noise.cell(seed ^ 1, x, z, 260);
				kind = (int) (cell.roll(1) * 4);
				blend = Noise.step(2, 60, cell.edge());
				double base = BASE + 8 * Noise.layers(seed ^ 2, x, z, 300, 3);
				double own;
				switch (kind) {
					case 0 -> {
						double floor = base - 3 + 1.4 * Noise.layers(seed ^ 3, x, z, 36, 2);
						double mask = Noise.step(0.25, 0.7, Noise.ridge(seed ^ 4, x, z, 150));
						Noise.Cell cone = Noise.cell(seed ^ 5, x, z, 15);
						double t = cone.distance() / 8.5;
						double tall = 6 + 32 * Math.pow(cone.roll(1), 1.6);
						double spikes = t < 1 ? tall * mask * Math.pow(1 - t, 1.5) : 0;
						Noise.Cell big = Noise.cell(seed ^ 6, x, z, 120);
						double giant = 0;
						if (big.roll(1) < 0.3 && mask > 0.25) {
							double u = big.distance() / (11 + 6 * big.roll(2));
							if (u < 1) {
								giant = (62 + 48 * big.roll(3)) * Math.pow(1 - u, 1.4);
							}
						}
						own = floor + Math.max(spikes, giant);
						spike = spikes > 2 || giant > 2;
					}
					case 1 -> own = base + 5 * Noise.layers(seed ^ 8, x, z, 70, 2) + 1.2 * Math.sin((x * 0.8 + z * 0.6) / 5 + 2 * Noise.at(seed ^ 9, x, z, 40));
					case 2 -> {
						Noise.Cell plate = domain(x, z);
						pole = plate.roll(1) < 0.5 ? 1 : -1;
						own = base + (pole > 0 ? 30 : -12) + 3 * Noise.layers(seed ^ 11, x, z, 30, 2);
						if (plate.edge() < 3) {
							own -= 7 * (1 - plate.edge() / 3);
						}
					}
					default -> own = base - 8 + 1.0 * Math.sin(cell.distance() / 5.5) + 0.8 * Noise.layers(seed ^ 12, x, z, 80, 2);
				}
				h = Noise.mix(base, own, blend);
				// Under an island the sand has been pulled up towards it.
				Isl near = nearest(x, z);
				if (near != null) {
					double gd = Math.hypot(x - near.x(), z - near.z()), reach = near.r() * 0.62;
					if (gd < reach) {
						double apex = near.top() + 4 - near.thick() - 24 - 9;
						h = Math.max(h, BASE + (apex - BASE) * Math.pow(1 - gd / reach, 1.7));
					}
				}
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
			return kindAt(x, z);
		}

		@Override
		public void column(Column c) {
			Here h = new Here(c.x, c.z);
			int top = h.top();
			c.set(c.minY, bed);
			c.fill(c.minY + 1, top, rock);
			for (int y = -52; y < top - 8; y += 4) {
				double a = Noise.at(seed ^ 31, c.x, y, c.z, 38), b = Noise.at(seed ^ 32, c.x, y, c.z, 38);
				if (Math.abs(a) < 0.06 && Math.abs(b) < 0.06 || y < 12 && Noise.at(seed ^ 34, c.x, y, c.z, 60) > 0.55) {
					c.fill(y, y + 3, air);
				}
			}
			switch (h.kind) {
				case 0, 1 -> c.fill(top - 3, top, sand);
				case 2 -> {
					c.fill(c.minY + 1, top - 2, slate);
					c.set(top - 1, slate);
					c.set(top, h.pole > 0 ? north : south);
				}
				default -> {
					c.fill(top - 5, top, chalk);
					double dx = c.x - h.cell.x(), dz = c.z - h.cell.z(), d = Math.hypot(dx, dz);
					if (h.blend > 0.7 && d < 48) {
						if (Math.abs(d - 46) < 1.3) {
							c.set(top, grey);
						} else if (d < 45 && (Math.abs(dx) < 1.4 || Math.abs(dz) < 1.4)) {
							c.set(top, dz < 0 && Math.abs(dx) < 1.4 ? red : black);
						} else if (d > 30 && d < 40 && Math.abs(Math.abs(dx) - Math.abs(dz)) < 1.1) {
							c.set(top, grey);
						}
					}
				}
			}
			Cover cover = cover(c.x, c.z);
			if (cover != null) {
				c.fill(cover.bottom(), cover.top(), rock);
				c.set(cover.top(), sand);
				c.set(cover.top() - 1, sand);
				for (int y = cover.bottom(); y < cover.top() - 2; y++) {
					if (Math.floorMod(y * 7 + c.x * 3 + c.z * 5, 31) == 0) {
						c.set(y, lode);
					}
				}
			}
		}

		/** Leans a spike towards the island nearest to it, a few blocks over its height. */
		private double[] lean(Dresser d, int x, int z) {
			Isl n = nearest(x, z);
			if (n == null) {
				return new double[] {d.range(-2.0, 2.0), d.range(-2.0, 2.0)};
			}
			Vec3 way = new Vec3(n.x() - x, 0, n.z() - z).normalize().scale(d.range(2.5, 5.5));
			return new double[] {way.x, way.z};
		}

		@Override
		public void dress(Dresser d) {
			// Spike fields: more cones leaning towards the nearest island, and arches of sand standing on two feet like the lines of a field.
			d.scatter(1.4, 0, (x, y, z) -> {
				double[] lean = lean(d, x, z);
				d.spike(x, y, z, d.range(1.0, 2.4), d.range(7, 20), lean[0], lean[1], sand);
			});
			d.scatter(0.14, 0, (x, y, z) -> d.arch(x, y, z, d.range(0.0, Math.PI), d.range(14.0, 24.0), d.range(10.0, 18.0), 1.3, sand));
			// Reach: tall crystals of lodestone on the islands, all leaning at the island next door. Rubble drifting well above.
			d.scatter(2.2, 1, (x, y, z) -> {
				Cover cover = surface(x, z) < y - 6 ? cover(x, z) : null;
				if (cover != null && cover.t() < 0.85) {
					d.spike(x, y, z, d.range(1.2, 2.2), d.range(5, 12), cover.isl().ux() * d.range(2.0, 5.0), cover.isl().uz() * d.range(2.0, 5.0), d.random.nextInt(3) == 0 ? rock : lode);
				} else {
					double[] lean = lean(d, x, z);
					d.spike(x, y, z, d.range(0.9, 1.6), d.range(4, 9), lean[0], lean[1], sand);
				}
			});
			d.scatter(0.5, 1, (x, y, z) -> d.blob(x, y + d.range(25, 60), z, d.range(2.0, 4.0), d.range(1.5, 3.0), d.range(2.0, 4.0), 0.4, false, rock));
			// Domains: the surveyors' ranging poles, red and white, driven in a long way apart.
			d.scatter(0.5, 2, (x, y, z) -> {
				int h = d.range(10, 18);
				for (int k = 0; k < h; k++) {
					d.set(x, y + k, z, k % 3 == 2 ? b("white_concrete") : red);
				}
				d.set(x, y + h, z, b("end_rod"));
			});
			// Basin: needles that lost their north lying every way on the chalk, and drifts of sand where they gathered.
			d.scatter(1.1, 3, (x, y, z) -> {
				double a = d.range(0.0, Math.PI * 2), len = d.range(7.0, 13.0);
				d.beam(x, y, z, x + Math.cos(a) * len, y, z + Math.sin(a) * len, 0.45, 0.45, b("iron_block"));
				d.set((int) Math.round(x + Math.cos(a) * len), y, (int) Math.round(z + Math.sin(a) * len), red);
			});
			d.scatter(0.6, 3, (x, y, z) -> d.blob(x, y, z, 2.5, 1.2, 2.5, 0.4, true, sand));
		}
	}

	// ---------------------------------------------------------------- content

	@Override
	protected void content(Kit kit) {
		Acts act = kit.acts();
		kit.block("lode_sand", "Lode Sand", 0.9, 0, "Black grains that all lie the same way round. Pour it and it stands up.");
		kit.block("lode_rock", "Lode Rock", 1.6, 0, "Grey and heavy. Keys leave your pocket near it.");
		kit.block("pole_slate", "Pole Slate", 1.4, 0, "Red bands and blue bands that never mix. Each slab has a north.");
		kit.block("null_chalk", "Null Chalk", 0.8, 0, "Pale and calm. Nothing in it has an opinion.");
		kit.ore("lodestar", "Lodestar", 0, -20, 140, 0, Items.IRON_NUGGET, "A star of dark iron that was picked up by something and never put down.");
		kit.ore("blacksand_iron", "Blacksand Iron", 1, -40, 120, 0, Items.RAW_IRON, "Iron washed out of the spikes. It grips the hand a little.");
		kit.ore("polarite", "Polarite", 2, -64, 40, 2, Items.AMETHYST_SHARD, "Two halves that will not be parted. Break one and the halves come out already apart.");
		kit.ore("driftsteel", "Driftsteel", 3, -64, 0, 1, Items.HEAVY_CORE, "Steel that holds itself in the air. Set it down and it will not stay down.");
		kit.part("true_needle", "The True Needle", Items.BLAZE_ROD, "A needle with no north end and no south end. Hold it and every other needle turns to look.");

		kit.armour("driftplate", "Driftplate", new String[] {"Halo Crown", "Gimbal Plate", "Standoff Greaves", "Hover Boots"}, 0xB5BCC8, 1.0,
				"Plates held off the body by the field. They have never touched whoever wears them.", DEFENSE, 60, STRENGTH, 25)
			.two("Held Off. +40 Defense and +20 Strength.", DEFENSE, 40, STRENGTH, 20)
			.four("Standoff: nothing here can push or pull you. Once a second everything hostile within four and a half blocks is shoved back and cut for 90.", DEFENSE, 60)
			.always(player -> {
				if (Acts.every(player, "driftplate_push", 2)) {
					Vec3 at = player.position();
					boolean rang = false;
					for (LivingEntity each : Gear.nearby(player.level(), at, 4.5, Gear.enemies(player))) {
						act.strike(player, each, 90);
						if (!Gear.resistsControl(each)) {
							Vec3 away = each.position().subtract(at).multiply(1, 0, 1).normalize();
							each.setDeltaMovement(away.x * 0.9, 0.25, away.z * 0.9);
							each.needsSync = true;
						}
						rang = true;
					}
					if (rang) {
						Sfx.circle(player.level(), at.add(0, 0.4, 0), 4.5, ParticleTypes.ELECTRIC_SPARK, 28);
						Acts.sound(player, "block.copper_bulb.turn_on", 1, 1.6);
					}
				}
			}).winged().make();

		kit.gear("bearing_blade", "Bearing Blade", ItemKind.SWORD, true, "A compass needle that kept growing. One half is red and one half is pale and neither will be turned.",
			List.of(Kit.click("True Bearing", 60, 9, "Everything within 14 blocks is dragged onto the line you face. A second later the line cuts for 340.", player -> {
				ServerLevel level = player.level();
				Vec3 from = player.position().add(0, 0.2, 0), way = com.civilcraft.slayer.Kit.flat(player.getLookAngle()).normalize(), end = from.add(way.scale(18));
				for (LivingEntity each : Gear.nearby(level, from.add(way.scale(8)), 14, Gear.enemies(player))) {
					if (Gear.resistsControl(each)) {
						continue;
					}
					double along = Math.clamp(each.position().subtract(from).dot(way), 2, 18);
					Vec3 drag = from.add(way.scale(along)).subtract(each.position()).multiply(1, 0, 1);
					if (drag.lengthSqr() > 0.01) {
						Vec3 v = drag.normalize().scale(Math.min(1.4, drag.length() * 0.3));
						each.setDeltaMovement(v.x, 0.1, v.z);
						each.needsSync = true;
					}
				}
				Telegraph.line(level, from, end, 1.8, 20, RED).onFire(() -> {
					Gear.along(player, from, end, 1.8).forEach(each -> act.strike(player, each, 340));
					Beam.fire(level, from.add(0, 1, 0), end.add(0, 1, 0), new Beam.Options(RED, 0.3f, 8, true));
					Acts.sound(level, from, "block.respawn_anchor.deplete", 1.2, 1.4);
				});
				Acts.sound(player, "block.respawn_anchor.charge", 1, 1.5);
			})), DAMAGE, 205, STRENGTH, 80, CRIT_DAMAGE, 55, SPEED, 10);
		kit.gear("gauss_pike", "Gauss Pike", ItemKind.SPEAR, false, "Three rings float on the shaft and none of them touches it. Do not drop it point first.",
			List.of(Kit.click("Rail Shot", 50, 7, "A lane 20 blocks long cuts for 300 and throws everything in it out to the sides. You are thrown back the way you struck.", player -> {
				ServerLevel level = player.level();
				Vec3 eye = player.getEyePosition().add(0, -0.4, 0), look = player.getLookAngle(), end = eye.add(look.scale(20));
				Vec3 flat = com.civilcraft.slayer.Kit.flat(look).normalize(), side = new Vec3(-flat.z, 0, flat.x);
				Gear.along(player, eye, end, 1.2).forEach(each -> {
					act.strike(player, each, 300);
					if (!Gear.resistsControl(each)) {
						double s = Math.signum(each.position().subtract(player.position()).dot(side));
						s = s == 0 ? 1 : s;
						each.setDeltaMovement(side.x * s * 1.5, 0.35, side.z * s * 1.5);
						each.needsSync = true;
					}
				});
				Beam.fire(level, eye, end, new Beam.Options(FIELD, 0.2f, 8, true));
				Acts.leap(player, -0.9, 0.2);
				Acts.sound(player, "entity.firework_rocket.blast", 1, 0.7);
			})), DAMAGE, 178, STRENGTH, 85, SPEED, 10);
		kit.gear("polar_bow", "Polar Bow", ItemKind.BOW, false, "Strung between a north limb and a south limb. The arrows arrive already leaning.",
			List.of(Kit.onHit("Pole", 1.5, "A struck enemy becomes a pole. Everything else within 8 blocks of it is dragged to it and cut for 120.", (player, target) -> {
				ServerLevel level = player.level();
				for (LivingEntity each : Gear.nearby(level, target.position(), 8, Gear.enemies(player))) {
					if (each == target) {
						continue;
					}
					act.strike(player, each, 120);
					Vec3 way = target.position().subtract(each.position()).multiply(1, 0, 1);
					if (!Gear.resistsControl(each) && way.lengthSqr() > 0.04) {
						Vec3 v = way.normalize().scale(Math.min(1.1, way.length() * 0.35));
						each.setDeltaMovement(v.x, 0.2, v.z);
						each.needsSync = true;
					}
					Beam.fire(level, each.getBoundingBox().getCenter(), target.getBoundingBox().getCenter(), new Beam.Options(FIELD, 0.08f, 6, false));
				}
				Sfx.circle(level, target.position().add(0, 0.3, 0), 8, ParticleTypes.ELECTRIC_SPARK, 36);
				Acts.sound(player, "block.respawn_anchor.set_spawn", 1, 1.6);
			})), DAMAGE, 172, STRENGTH, 75, CRIT_CHANCE, 12);
		kit.gear("horseshoe_maul", "Horseshoe Maul", ItemKind.MACE, false, "The biggest horseshoe in the Division, set on a handle. It was not made for a horse.",
			List.of(Kit.click("Hold Down", 55, 12, "Drops a well where you look. For five seconds it drags enemies within seven blocks to its middle and holds them there. Whatever is still in it at the end is cut for 520.", player -> {
				ServerLevel level = player.level();
				Vec3 at = Acts.aim(player, 16);
				Telegraph.circle(level, at, 7, 100, FIELD);
				Tasks.Handle hold = Tasks.every(4, () -> {
					for (LivingEntity each : Gear.nearby(level, at, 7, Gear.enemies(player))) {
						Vec3 way = at.subtract(each.position()).multiply(1, 0, 1);
						if (!Gear.resistsControl(each)) {
							Vec3 v = way.normalize().scale(Math.min(0.5, way.length() * 0.25));
							each.setDeltaMovement(v.x, -0.05, v.z);
							each.needsSync = true;
						}
					}
					Sfx.circle(level, at.add(0, 0.3, 0), 6, ParticleTypes.ELECTRIC_SPARK, 20);
				});
				Tasks.later(100, () -> {
					hold.cancel();
					Gear.nearby(level, at, 7, Gear.enemies(player)).forEach(each -> act.strike(player, each, 520));
					Sfx.burst(level, at.add(0, 0.5, 0), ParticleTypes.EXPLOSION, 3, 0.4);
					Acts.sound(level, at, "block.anvil.land", 1.4, 0.6);
				});
				Acts.sound(player, "block.respawn_anchor.charge", 1.2, 0.5);
			})), DAMAGE, 240, STRENGTH, 100, DEFENSE, 25);
		kit.gear("dowsing_fork", "Dowsing Fork", ItemKind.STAFF, false, "A forked stick with a stone floating between the prongs. It points down. It is very sure.",
			List.of(Kit.click("Reverse the Field", 70, 14, "A bubble nine blocks wide stands on you for six seconds. Enemies are shoved out of it and cut for 80 twice a second. Every arrow and bolt in it turns about.", player -> {
				ServerLevel level = player.level();
				Tasks.Handle bubble = Tasks.every(5, () -> {
					Vec3 at = player.position();
					for (LivingEntity each : Gear.nearby(level, at, 9, Gear.enemies(player))) {
						act.strike(player, each, 80);
						if (!Gear.resistsControl(each)) {
							Vec3 away = each.position().subtract(at).multiply(1, 0, 1).normalize();
							each.setDeltaMovement(away.x * 0.8, 0.2, away.z * 0.8);
							each.needsSync = true;
						}
					}
					for (Projectile shot : level.getEntitiesOfClass(Projectile.class, new AABB(at.x - 9, at.y - 3, at.z - 9, at.x + 9, at.y + 6, at.z + 9))) {
						Vec3 in = at.subtract(shot.position());
						if (shot.getOwner() != player && shot.getDeltaMovement().dot(in) > 0) {
							shot.setDeltaMovement(shot.getDeltaMovement().scale(-1));
							shot.needsSync = true;
						}
					}
					Sfx.circle(level, at.add(0, 0.5, 0), 9, ParticleTypes.ELECTRIC_SPARK, 40);
				});
				Tasks.later(120, bubble::cancel);
				Acts.sound(player, "block.respawn_anchor.deplete", 1.2, 0.7);
			})), DAMAGE, 84, INTELLIGENCE, 224);

		kit.tool(ItemKind.PICKAXE, "survey_pick", "Survey Pick", "A pick with a magnet in the butt. It is always finding things in the dirt that you dropped.",
			Kit.click("Draw", 20, 15, "Every dropped item and orb within 24 blocks flies to you.", player -> {
				ServerLevel level = player.level();
				AABB box = player.getBoundingBox().inflate(24);
				for (ItemEntity item : level.getEntitiesOfClass(ItemEntity.class, box)) {
					Vec3 way = player.position().add(0, 0.5, 0).subtract(item.position());
					item.setDeltaMovement(way.normalize().scale(Math.min(1.2, 0.3 + way.length() * 0.06)));
					item.needsSync = true;
				}
				for (ExperienceOrb orb : level.getEntitiesOfClass(ExperienceOrb.class, box)) {
					Vec3 way = player.position().add(0, 0.5, 0).subtract(orb.position());
					orb.setDeltaMovement(way.normalize().scale(Math.min(1.2, 0.3 + way.length() * 0.06)));
					orb.needsSync = true;
				}
				Sfx.circle(level, player.position().add(0, 0.2, 0), 8, ParticleTypes.ELECTRIC_SPARK, 40);
				Acts.sound(player, "block.respawn_anchor.charge", 1, 1.8);
			}));
		kit.tool(ItemKind.TOOL_AXE, "bar_axe", "Bar Axe", "A bar of iron that has been told it is an axe. It does not argue.", null, STRENGTH, 12);
		kit.tool(ItemKind.SHOVEL, "filing_spade", "Filing Spade", "Goes through sand like a comb through hair. The sand comes up combed.", null, DEFENSE, 14);
		kit.tool(ItemKind.HOE, "field_rake", "Field Rake", "Rakes a row and the row stays where it is raked.", null, HEALTH, 22);
		kit.tool(ItemKind.FISHING_ROD, "lode_rod", "Lode Rod", "The hook is a lump of lodestone. It only ever catches what is already made of metal.", null, INTELLIGENCE, 20);

		kit.charm("pocket_compass", "Pocket Compass", Items.COMPASS, "Issued to every hand in the Division. They all say the same direction. Nobody asks which.",
			"Nothing here can push or pull you and you have 40 more Speed.", player -> {
				SHIELDED.put(player.getUUID(), Tasks.tick());
				act.buff(player, "pocket_compass", 1, SPEED, 40);
			}, HEALTH, 30, DEFENSE, 10);
		kit.charm("dip_needle", "Dip Needle", Items.END_ROD, "A needle on a pin that tips towards the ground. Anything that tips is off it.",
			"While you are off the ground you have 90 more Defense and 30 more Strength.", player -> {
				if (!player.onGround() && !player.isInWater()) {
					act.buff(player, "dip_needle", 1, DEFENSE, 90, STRENGTH, 30);
				}
			}, HEALTH, 40, STRENGTH, 15);
		kit.food("ferrous_porridge", "Ferrous Porridge", Items.RABBIT_STEW, "Hot and grey and a little sweet. It tastes of coins held in the mouth.", "Eat",
			"Heals 35% of your health and gives 45 more Strength for 20 seconds.", 25, player -> {
				Acts.heal(player, 0.35);
				act.buff(player, "ferrous_porridge", 20, STRENGTH, 45);
			}, "minecraft:wheat", 3, "minecraft:iron_nugget", 2);
		kit.food("marching_loaf", "Marching Loaf", Items.BREAD, "Stamped with an N on the top. Every loaf in the box has the N in a different place.", "Eat",
			"Heals 25% of your health and gives 40 more Speed for 30 seconds.", 20, player -> {
				Acts.heal(player, 0.25);
				act.buff(player, "marching_loaf", 30, SPEED, 40);
			}, "minecraft:bread", 1, "minecraft:iron_nugget", 1);
		kit.odd("loose_needle", "Loose Needle", Items.IRON_NUGGET, "It swings to whoever is nearest. Take care how you hold it.",
			Kit.click("Swing North", 0, 40, "For six seconds you are north. Every enemy within 18 blocks glows and is drawn steadily towards you.", player -> {
				ServerLevel level = player.level();
				Tasks.Handle north = Tasks.every(5, () -> {
					Vec3 at = player.position();
					for (LivingEntity each : Gear.nearby(level, at, 18, Gear.enemies(player))) {
						Acts.effect(each, MobEffects.GLOWING, 1.5, 1);
						Vec3 way = at.subtract(each.position()).multiply(1, 0, 1);
						if (!Gear.resistsControl(each) && way.length() > 2.5) {
							Vec3 v = way.normalize().scale(0.3);
							each.setDeltaMovement(v.x, each.getDeltaMovement().y, v.z);
							each.needsSync = true;
						}
					}
					Sfx.circle(level, at.add(0, 0.2, 0), 18, ParticleTypes.END_ROD, 48);
				});
				Tasks.later(120, north::cancel);
				Acts.sound(player, "block.respawn_anchor.set_spawn", 1.2, 0.8);
			}));

		creatures(kit);
		site("truenorth_survey_hut", "The Survey Hut", 4, "truenorth_filing", "truenorth_filing", "truenorth_horseshoe");
		site("truenorth_needle_works", "The Needle Works", 3, "truenorth_horseshoe", "truenorth_filing", "truenorth_filing");
		site("truenorth_float_yard", "The Float Yard", 3, "truenorth_horseshoe", "truenorth_horseshoe", "truenorth_filing");
		kit.loot("truenorth_survey_hut", Loot.drop("minecraft:paper", 3, 8, 0.7), Loot.drop("marching_loaf", 1, 3, 0.6), Loot.rare("pocket_compass", 0.02));
		kit.loot("truenorth_needle_works", Loot.drop("minecraft:iron_nugget", 6, 20, 0.8), Loot.drop("division_scrap", 1, 3, 0.4), Loot.drop("ferrous_porridge", 1, 2, 0.5), Loot.rare("dip_needle", 0.02));
		kit.loot("truenorth_float_yard", Loot.drop("minecraft:iron_ingot", 3, 9, 0.6), Loot.drop("minecraft:redstone", 4, 12, 0.6), Loot.rare("loose_needle", 0.01));
		kit.loot("truenorth_the_pole", Loot.drop("minecraft:gold_ingot", 4, 12, 0.6), Loot.drop("ferrous_porridge", 2, 4, 0.8));
	}

	private void creatures(Kit kit) {
		filing = kit.creature(MobType.define("truenorth_filing", EntityTypes.ZOMBIE).name("Filing").hp(30).speed(1.0).every(80, mob -> {
			// It reaches out for metal and for nothing else. Somebody with none on is walked past.
			if (mob.getTarget() instanceof ServerPlayer player && player.distanceToSqr(mob) > 16 && player.distanceToSqr(mob) < 289) {
				if (pullOn(player) <= 0) {
					mob.setTarget(null);
					return;
				}
				ServerLevel level = (ServerLevel) mob.level();
				Vec3 from = mob.position().add(0, 0.1, 0), to = player.position();
				Telegraph.line(level, from, to, 1.2, 16, DARK).onFire(() -> {
					Vec3 way = mob.position().subtract(player.position()).multiply(1, 0, 1).normalize();
					if (player.isAlive()) {
						shove(player, way.x * 1.1, 0.2, way.z * 1.1);
					}
				});
				Acts.sound(mob, "block.respawn_anchor.charge", 1.0, 0.8);
			}
		}), Look.suit("truenorth_filing").withHead());
		horseshoe = kit.creature(MobType.define("truenorth_horseshoe", EntityTypes.STRAY).name("Horseshoe").hp(24).equip(EquipmentSlot.MAINHAND, "minecraft:bow").every(60, mob -> {
			// Anything that comes close is shoved back. Metal is shoved harder.
			if (mob.getTarget() instanceof ServerPlayer player && player.distanceToSqr(mob) < 49) {
				ServerLevel level = (ServerLevel) mob.level();
				Vec3 at = mob.position();
				Telegraph.circle(level, at, 7, 14, FIELD).onFire(() -> {
					if (player.isAlive() && player.position().distanceTo(at) < 7) {
						Vec3 away = player.position().subtract(at).multiply(1, 0, 1).normalize();
						double power = 0.9 + 0.3 * Math.min(3, pullOn(player));
						shove(player, away.x * power, 0.35, away.z * power);
					}
				});
				Acts.sound(mob, "block.respawn_anchor.deplete", 1.0, 1.4);
			}
		}), Look.suit("truenorth_horseshoe").withHead());
		MobType needleback = kit.creature(MobType.define("truenorth_needleback", EntityTypes.VINDICATOR).name("Needleback").hp(46).speed(1.1).scale(1.15)
			.equip(EquipmentSlot.MAINHAND, "minecraft:iron_axe").every(50, mob -> {
				// It points. Whoever is on the line is reeled in along it and met at the other end.
				if (mob.getTarget() instanceof ServerPlayer player && player.distanceToSqr(mob) > 36 && player.distanceToSqr(mob) < 576) {
					ServerLevel level = (ServerLevel) mob.level();
					Vec3 from = mob.position().add(0, 0.1, 0), to = player.position();
					Telegraph.line(level, from, to, 1.6, 24, RED).onFire(() -> {
						Vec3 line = to.subtract(from), rel = player.position().subtract(from);
						double t = Math.clamp(rel.dot(line) / Math.max(0.01, line.lengthSqr()), 0, 1);
						if (player.isAlive() && from.add(line.scale(t)).distanceTo(player.position()) < 1.5) {
							Vec3 reel = mob.position().subtract(player.position()).multiply(1, 0, 1).normalize();
							shove(player, reel.x * 1.4, 0.25, reel.z * 1.4);
							Tasks.later(10, () -> {
								if (player.isAlive() && player.distanceToSqr(mob) < 12) {
									Damage.deal(player, mob, Hit.mob(Vitals.maxHp(player) * 0.13).knockback(0));
								}
							});
						}
					});
					Acts.sound(mob, "block.respawn_anchor.charge", 1.2, 0.6);
				}
			}), Look.suit("truenorth_needleback").withHead());
		local(filing, 6);
		local(horseshoe, 4);
		hunter(needleback);
		body = kit.creature(CopyBoss.body("truenorth_true_north", "True North", EntityTypes.ZOMBIE, 2.8), null);
	}

	@Override
	public CopyBoss boss(ServerLevel level, Vec3 centre, int participants) {
		return new Pole(this, level, centre, participants);
	}

	/**
	 * True North: the surveyor every compass came to point at. He stands with a long needle through his back, red half up and pale
	 * half down, and a ring of lodestone turning round his waist. He sweeps the needle round the floor, throws wells that drag
	 * everyone in and snap shut, pulls lines through the room along both ends of the needle and, late on, picks a north and strikes
	 * everywhere else.
	 */
	private static final class Pole extends CopyBoss {
		Pole(Copy copy, ServerLevel level, Vec3 centre, int participants) {
			super(copy, body, level, centre, participants, rare("loose_needle", 0.08), rare("pocket_compass", 0.04));
			basicAttack(pct(11), 1.7);
			move(needleSweep(), 1.8, 14);
			move(lodestoneFall(), 1.6, 15);
			move(circles("Filings Rise", DARK, 3.2, 17, Blk.of("cc:lode_sand"), target -> {
				List<Vec3> spots = new ArrayList<>();
				for (Vec3 each : everyone()) {
					for (int k = 1; k <= 5; k++) {
						spots.add(boss().position().add(each.subtract(boss().position()).scale(k / 5.0)));
					}
				}
				return spots;
			}), 1.4, 11);
			move(lanes("Both Ends", RED, 2.2, 21, target -> {
				List<Vec3> ends = new ArrayList<>();
				for (Vec3 each : everyone()) {
					Vec3 way = com.civilcraft.slayer.Kit.flat(each.subtract(boss().position())).normalize();
					ends.add(boss().position().subtract(way.scale(30)));
					ends.add(boss().position().add(way.scale(30)));
				}
				return ends;
			}), 1.4, 9);
			move(magneticNorth().fromPhase(2), 2.0, 22);
			phase(0.6, () -> {
				say("&7The needle goes round once on its own.");
				call(horseshoe, 2, 9);
			});
			phase(0.3, () -> {
				say("&cEvery compass you own is facing him.");
				call(filing, 3, 9);
			});
		}

		/** Both ends of the needle sweep the floor, starting at whoever he is looking at. They keep going. */
		private Move needleSweep() {
			return Move.of("Needle Sweep", (fight, target, windup) -> {
				Vec3 at = boss().position();
				double start = Math.atan2(target.getZ() - at.z, target.getX() - at.x);
				for (int i = 0; i < 10; i++) {
					for (int end = 0; end < 2; end++) {
						double a = start + i * Math.PI / 10 + end * Math.PI;
						Vec3 to = at.add(Math.cos(a) * 26, 0, Math.sin(a) * 26);
						Telegraph mark = Telegraph.line(level(), at, to, 2.2, windup + i * 5, end == 0 ? RED : PALE);
						fight.mark(mark, () -> {
							fight.hit(mark, pct(19), 0.5, at);
							Acts.sound(boss(), "block.respawn_anchor.charge", 1.5, 0.6 + 0.04 * (mark.hashCode() % 5));
						});
					}
				}
			});
		}

		/** Lodestones drop on everyone, and where each lands it becomes a well that drags the room in for four seconds and then snaps shut. */
		private Move lodestoneFall() {
			return Move.of("Lodestone Fall", (fight, target, windup) -> {
				List<Vec3> spots = new ArrayList<>(everyone());
				spots.add(centre().add(boss().getRandom().nextGaussian() * 6, 0, boss().getRandom().nextGaussian() * 6));
				for (Vec3 at : spots.subList(0, Math.min(4, spots.size()))) {
					Telegraph mark = Telegraph.circle(level(), at, 4, windup, DARK);
					fight.mark(mark, () -> {
						fight.hit(mark, pct(22), 0.8, at);
						Erupt.spikes(level(), at, 4, 8, Blk.of("cc:lode_rock"), new Erupt.Options(2.6f, 0.9f, 12, 6));
						Telegraph well = Telegraph.circle(level(), at, 11, 80, FIELD);
						for (int t = 0; t < 80; t += 4) {
							fight.after(t, () -> {
								for (ServerPlayer player : fight.present()) {
									Vec3 way = at.subtract(player.position()).multiply(1, 0, 1);
									double d = way.length();
									if (d > 1.5 && d < 11) {
										shove(player, way.normalize().x * 0.16, 0, way.normalize().z * 0.16);
									}
								}
								Sfx.circle(level(), at.add(0, 0.4, 0), 8, ParticleTypes.ELECTRIC_SPARK, 20);
							});
						}
						Telegraph snap = Telegraph.circle(level(), at, 3.6, 92, RED);
						fight.mark(snap, () -> {
							fight.hit(snap, pct(30), 1.0, at);
							Acts.sound(boss(), "block.anvil.land", 2, 0.5);
						});
					});
				}
			});
		}

		/** He picks a north. Everywhere else on the floor is struck, and the only quiet is in the wedge that points at it. */
		private Move magneticNorth() {
			return Move.of("Magnetic North", (fight, target, windup) -> {
				Vec3 at = boss().position();
				double north = boss().getRandom().nextDouble() * Math.PI * 2;
				Telegraph.line(level(), at, at.add(Math.cos(north) * 30, 0, Math.sin(north) * 30), 5.0, windup, PALE);
				say("&7North is that way.");
				int[] rings = {10, 20};
				int[] counts = {6, 12};
				for (int r = 0; r < rings.length; r++) {
					for (int k = 0; k < counts[r]; k++) {
						double a = Math.PI * 2 * k / counts[r] + (r == 1 ? Math.PI / counts[r] : 0);
						double off = Math.abs(Math.atan2(Math.sin(a - north), Math.cos(a - north)));
						if (off < 0.5) {
							continue;
						}
						Vec3 spot = at.add(Math.cos(a) * rings[r], 0, Math.sin(a) * rings[r]);
						Telegraph mark = Telegraph.circle(level(), spot, 5, windup + 8, DARK);
						fight.mark(mark, () -> fight.hit(mark, pct(26), 0.7, spot));
					}
				}
			});
		}

		@Override
		protected void dress() {
			hideBody(boss());
			BlockState coat = Blk.of("gray_concrete"), cloth = Blk.of("black_concrete"), skin = Blk.of("white_terracotta"), white = Blk.of("white_concrete"), red = Blk.of("red_concrete"),
				iron = Blk.of("iron_block"), stone = Blk.of("lodestone");
			Body man = Body.on(boss())
				.block(cloth, 0, 1.4, 0, 1.7f, 2.8f, 1.1f).block(coat, 0, 3.7, 0, 1.9f, 1.6f, 1.2f).block(coat, 0, 4.3, 0, 2.6f, 0.5f, 1.1f)
				.block(coat, -1.45, 3.3, 0.1, 0.55f, 1.9f, 0.6f).block(coat, 1.45, 3.3, 0.1, 0.55f, 1.9f, 0.6f)
				.block(skin, 0, 5.2, 0.05, 0.95f, 1.0f, 0.95f).block(cloth, 0, 5.85, 0, 1.3f, 0.15f, 1.3f).block(cloth, 0, 6.1, 0, 0.9f, 0.45f, 0.9f)
				.block(white, 0, 3.9, 0.66, 0.9f, 0.9f, 0.1f).block(red, 0, 3.9, 0.72, 0.12f, 0.7f, 0.06f)
				.block(red, 0, 9.5, -0.9, 0.6f, 6.0f, 0.6f).block(red, 0, 13.1, -0.9, 0.35f, 1.2f, 0.35f).block(white, 0, 2.3, -0.9, 0.6f, 3.8f, 0.6f)
				.block(iron, 0, 6.5, -0.9, 2.4f, 0.25f, 0.5f).block(iron, 0, 6.5, -0.9, 0.5f, 0.25f, 2.4f);
			for (int i = 0; i < 8; i++) {
				double a = Math.PI * 2 * i / 8;
				man.block(stone, Math.cos(a) * 3.0, 2.2 + (i % 2) * 1.1, Math.sin(a) * 3.0, 0.8f, 0.8f, 0.8f, i * 45f);
			}
			man.start();
			onCleanup(man::stop);
		}
	}
}
