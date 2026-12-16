package com.civilcraft.world.copies.kinds;

import static com.civilcraft.stats.Stat.*;

import com.civilcraft.core.Tasks;
import com.civilcraft.items.ItemKind;
import com.civilcraft.items.ability.slayer.Gear;
import com.civilcraft.mobs.Loot;
import com.civilcraft.mobs.MobTiers;
import com.civilcraft.mobs.MobType;
import com.civilcraft.mobs.Mobs;
import com.civilcraft.mobs.boss.Move;
import com.civilcraft.mobs.look.Look;
import com.civilcraft.slayer.Body;
import com.civilcraft.stats.Mana;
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
import com.civilcraft.world.copies.land.Ground;
import com.civilcraft.world.copies.land.Land;
import com.civilcraft.world.copies.land.Noise;
import com.civilcraft.world.protect.Protection;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.WeakHashMap;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.RandomSource;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/**
 * Copy 68, The Surface. Water an ankle deep to the horizon, held still over a skin of glass, and under the glass the country the water
 * shows: towers, trees and hills hanging down from it with lit windows in them, over a lit floor of their own. Above the water there is
 * almost nothing. Everything under it has a twin above it that is only a stump, a lamp or a cairn standing on a dry stone. The water
 * is kept still by the copy itself: whatever tries to run is put back.
 */
public final class Surface extends Copy {
	private static final String[] PARTS = {"mirror_city", "hanging_wood", "under_hills", "colonnade"};
	private static final int SKIN = 90;
	/** What the copy's creatures are tagged with so the rest of the code counts and clears them as its own. */
	private static final String LOCAL = "cc_copy_local";
	private static final int SILVER = 0xCFE4F6;
	private static final int DEEP = 0x34425F;
	private static final Map<UUID, int[]> STILL = new HashMap<>();
	private static final Map<Mob, Vec3> LAST = new WeakHashMap<>();
	private static MobType wader;
	private static MobType glint;
	private static MobType body;

	public Surface() {
		super("68", "The Surface", -61, 0xB8D0E4);
	}

	@Override
	public String arrival() {
		return "Reading: surface only. The water is the right depth and has not moved since you looked.";
	}

	@Override
	public List<String> biomes() {
		return List.of(PARTS);
	}

	@Override
	public List<String> rock() {
		return List.of("cc:still_slate", "cc:hung_brick", "deepslate");
	}

	@Override
	public String bossPlace() {
		return "surface_far_pane";
	}

	@Override
	public int bossSink() {
		return 21;
	}

	/** What hangs under the skin is part of the structures too, so nothing needs ground under it. */
	@Override
	public boolean floats() {
		return true;
	}

	/** A structure always has its skin level with the copy's, so its dry floor stands level with the water. */
	@Override
	public int level(int y) {
		return SKIN;
	}

	@Override
	public net.minecraft.core.@org.jspecify.annotations.Nullable BlockPos arrivalHint() {
		return new BlockPos(0, 0, 0);
	}

	@Override
	public Land land(long seed, Ground original) {
		return new Skin(seed);
	}

	/**
	 * Once a second for each person. The water is put back wherever it tries to run, anybody under the glass falls as if they were
	 * being let down on a thread, wading costs nothing, and the copy's own creatures are kept about on the water, where the ordinary
	 * kind of spawn finds no dry ground to stand them on.
	 */
	@Override
	public void breathe(ServerPlayer player, ServerLevel level) {
		still(level, player);
		if (player.getY() < SKIN - 1) {
			Acts.effect(player, MobEffects.SLOW_FALLING, 4, 0);
		} else if (player.isInWater()) {
			Acts.effect(player, MobEffects.SPEED, 2, 1);
		}
		if (Acts.every(player, "surface_crowd", 3)) {
			populate(player, level);
		}
	}

	/** Water that is not a source, or a source over a hole in the skin, is taken away. A broken pane drips for a second and then is dry. */
	private static void still(ServerLevel level, ServerPlayer player) {
		if (player.getY() < SKIN - 3) {
			return;
		}
		BlockPos.MutableBlockPos at = new BlockPos.MutableBlockPos();
		int cx = player.getBlockX(), cz = player.getBlockZ(), reach = 12;
		for (int x = cx - reach; x <= cx + reach; x++) {
			for (int z = cz - reach; z <= cz + reach; z++) {
				at.set(x, SKIN + 1, z);
				BlockState state = level.getBlockState(at);
				if (state.is(Blocks.WATER) && (!state.getFluidState().isSource() || level.getBlockState(at.below()).isAir())) {
					level.setBlock(at, Blocks.AIR.defaultBlockState(), 2);
				}
			}
		}
	}

	private void populate(ServerPlayer player, ServerLevel level) {
		if (player.getY() < SKIN - 3 || player.isSpectator() || locals().isEmpty()) {
			return;
		}
		List<Mob> near = level.getEntitiesOfClass(Mob.class, new AABB(player.blockPosition()).inflate(52, 30, 52), mob -> mob.entityTags().contains(LOCAL));
		if (near.size() >= 8 + (int) Math.round(8 * depth())) {
			return;
		}
		RandomSource random = player.getRandom();
		int total = locals().stream().mapToInt(Copy.Local::weight).sum(), roll = random.nextInt(total);
		MobType type = locals().getLast().type();
		for (Copy.Local local : locals()) {
			if ((roll -= local.weight()) < 0) {
				type = local.type();
				break;
			}
		}
		for (int i = 0; i < 5; i++) {
			double angle = random.nextDouble() * Math.PI * 2, far = 18 + random.nextDouble() * 24;
			int x = (int) (player.getX() + Math.cos(angle) * far), z = (int) (player.getZ() + Math.sin(angle) * far);
			if (!level.hasChunk(x >> 4, z >> 4)) {
				continue;
			}
			BlockPos spot = new BlockPos(x, SKIN + 1, z);
			if (!level.getBlockState(spot).is(Blocks.WATER)) {
				spot = spot.above();
				if (!level.getBlockState(spot).isAir() || !level.getBlockState(spot.below()).isSolid()) {
					continue;
				}
			}
			if (!Protection.allowsSpawn(level, spot)) {
				continue;
			}
			double chance = 0.05 + 0.3 * depth();
			int tier = 0;
			while (tier < 1 + (int) Math.round(6 * depth()) && random.nextDouble() < chance) {
				tier++;
			}
			int mobLevel = Math.max(1, mobLevel() + random.nextInt(5) - 2);
			Mob mob = Mobs.spawnConfigured(type, level, Vec3.atBottomCenterOf(spot), mobLevel, tier, MobTiers.maxHp(type.maxHp(), mobLevel, tier), type.damage(), type.scale());
			mob.addTag(LOCAL);
			return;
		}
	}

	/**
	 * Four countries under one sheet of water, in cells about 260 blocks across: towers hung by their roofs, trees that grow down,
	 * hills of rock that point at the floor and a colonnade of pillars holding the glass up over a bright plaza. Every one of them is
	 * seen through the glass, and every one has its twin on the water: a lamp post, a stump, a cairn, a stone with a pillar's head on it.
	 */
	private static final class Skin extends Land {
		private static final int LANDING = 16;
		private final BlockState hung = b("cc:hung_brick"), slate = b("cc:still_slate"), lit = b("cc:window_lit"), tile = b("cc:silver_floor"), glass = b("glass"),
			water = b("water"), bed = b("bedrock"), deep = b("deepslate"), moss = b("moss_block"), dirt = b("dirt"), snow = b("snow_block"), log = b("pale_oak_log[axis=y]"),
			leaves = b("pale_oak_leaves[persistent=true]"), flower = b("flowering_azalea_leaves[persistent=true]"), pillar = b("quartz_pillar[axis=y]"),
			head = b("chiseled_quartz_block"), rod = b("end_rod[facing=up]"), air = b("air"), sea = b("sea_lantern"), quartz = b("smooth_quartz");

		Skin(long seed) {
			super(seed);
		}

		@Override
		public int seaLevel() {
			return 60;
		}

		private int kind(int x, int z) {
			return Math.min(3, (int) (Noise.cell(seed ^ 1, x, z, 260).roll(1) * 4));
		}

		@Override
		public int biome(int x, int z) {
			return kind(x, z);
		}

		private int floorOf(int kind, int x, int z, double edge) {
			double base = 28 + 8 * Noise.layers(seed ^ 2, x, z, 150, 3);
			if (kind != 3) {
				return (int) Math.round(base);
			}
			double own = SKIN - 13 + 2 * Noise.layers(seed ^ 3, x, z, 40, 2);
			return (int) Math.round(Noise.mix(base, own, Noise.step(2, 60, edge)));
		}

		/** How far a column is from the middle of whatever hangs below it, and how wide its stone on the water is. Zero width means none. */
		private double[] pad(int kind, int x, int z) {
			double landing = Math.hypot(x, z);
			if (landing <= LANDING) {
				return new double[] {landing, LANDING + 0.5};
			}
			switch (kind) {
				case 0 -> {
					Noise.Cell cell = Noise.cell(seed ^ 11, x, z, 30);
					return cell.roll(1) < 0.8 ? new double[] {cell.distance(), 3.2 + 3.3 * cell.roll(2) + 0.6} : new double[] {0, 0};
				}
				case 1 -> {
					Noise.Cell cell = Noise.cell(seed ^ 21, x, z, 24);
					return cell.roll(1) < 0.75 ? new double[] {cell.distance(), 1.9 + 0.8 * cell.roll(2)} : new double[] {0, 0};
				}
				case 2 -> {
					Noise.Cell cell = Noise.cell(seed ^ 31, x, z, 90);
					return cell.roll(1) < 0.92 ? new double[] {cell.distance(), 2.8} : new double[] {0, 0};
				}
				default -> {
					int px = Math.floorDiv(x, 12) * 12 + 6, pz = Math.floorDiv(z, 12) * 12 + 6;
					return Noise.unit(Noise.hash(seed ^ 41, px, pz)) < 0.55 ? new double[] {Math.hypot(x - px, z - pz), 2.4} : new double[] {0, 0};
				}
			}
		}

		private boolean dry(int kind, int x, int z) {
			double[] pad = pad(kind, x, z);
			return pad[1] > 0 && pad[0] <= pad[1];
		}

		/** The stone stands one block over the glass so the water cannot run onto it. */
		@Override
		public int surface(int x, int z) {
			return dry(kind(x, z), x, z) ? SKIN + 1 : SKIN;
		}

		@Override
		public void column(Column c) {
			Noise.Cell big = Noise.cell(seed ^ 1, c.x, c.z, 260);
			int kind = Math.min(3, (int) (big.roll(1) * 4)), floor = floorOf(kind, c.x, c.z, big.edge());
			ground(c, kind, floor);
			double[] pad = pad(kind, c.x, c.z);
			boolean stone = pad[1] > 0 && pad[0] <= pad[1];
			double landing = Math.hypot(c.x, c.z);
			switch (kind) {
				case 0 -> tower(c, floor);
				case 1 -> tree(c, floor);
				case 2 -> hill(c, floor);
				default -> colonnade(c, floor);
			}
			if (landing <= LANDING) {
				// Under the dais the foot of a cone, so it hangs there like a coin on a thread.
				for (int y = SKIN - 1; y >= SKIN - 1 - (int) ((LANDING - landing) * 1.1); y--) {
					c.set(y, landing > LANDING - 2 ? hung : (y + c.x + c.z) % 5 == 0 ? slate : hung);
				}
			}
			if (stone) {
				c.set(SKIN, hung);
				boolean home = landing <= LANDING;
				c.set(SKIN + 1, home ? ((c.x >> 2) + (c.z >> 2)) % 2 == 0 ? tile : slate : (c.x + c.z) % 2 == 0 ? tile : hung);
				if (home && landing > LANDING - 1.5 && Math.floorMod(c.x * 7 + c.z * 13, 6) == 0) {
					c.set(SKIN + 2, rod);
					c.set(SKIN + 3, sea);
				}
				if (!home && pad[0] < 0.6) {
					above(c, kind);
				}
			} else {
				c.set(SKIN, glass);
				c.set(SKIN + 1, water);
			}
		}

		/** The one thing standing over each thing below, and hardly anything at all. */
		private void above(Column c, int kind) {
			switch (kind) {
				case 0 -> {
					c.set(SKIN + 2, rod);
					c.set(SKIN + 3, rod);
					c.set(SKIN + 4, sea);
				}
				case 1 -> {
					c.set(SKIN + 2, log);
					c.set(SKIN + 3, log);
				}
				case 2 -> {
					c.set(SKIN + 2, slate);
					c.set(SKIN + 3, slate);
					c.set(SKIN + 4, snow);
				}
				default -> c.set(SKIN + 2, head);
			}
		}

		/** Floor, stone under it and the rooms that run under that. */
		private void ground(Column c, int kind, int floor) {
			c.set(c.minY, bed);
			for (int y = c.minY + 1; y < floor; y++) {
				c.set(y, y < -8 ? deep : Math.floorMod(y * 3 + (c.x >> 3), 19) == 0 ? hung : slate);
			}
			BlockState top = switch (kind) {
				case 0 -> ((c.x >> 3) + (c.z >> 3)) % 2 == 0 ? tile : slate;
				case 1 -> moss;
				case 2 -> Noise.at(seed ^ 5, c.x, c.z, 11) > 0.35 ? snow : slate;
				default -> ((c.x >> 2) + (c.z >> 2)) % 2 == 0 ? tile : slate;
			};
			c.set(floor, top);
			if (kind == 1) {
				c.set(floor - 1, dirt);
			}
			// Rooms under the floor, where two slow fields cross zero, and bigger ones low down. Digging here is what the floor is for.
			for (int y = -52; y < floor - 8; y += 4) {
				double a = Noise.at(seed ^ 61, c.x, y, c.z, 38), b = Noise.at(seed ^ 62, c.x, y, c.z, 38);
				if (Math.abs(a) < 0.06 && Math.abs(b) < 0.06 || y < 4 && Noise.at(seed ^ 63, c.x, y, c.z, 56) > 0.54) {
					c.fill(y, y + 3, air);
				}
			}
		}

		/** A tower hung by its roof: it narrows to a point, has a floor every seven blocks with a well down the middle and a lit window in every other bay. */
		private void tower(Column c, int floor) {
			Noise.Cell cell = Noise.cell(seed ^ 11, c.x, c.z, 30);
			if (cell.roll(1) >= 0.8) {
				return;
			}
			double radius = 3.2 + 3.3 * cell.roll(2), d = cell.distance();
			if (d > radius + 0.5) {
				return;
			}
			int length = Math.min((int) (22 + cell.roll(3) * 30), SKIN - floor - 8);
			int sector = (int) Math.floor((Math.atan2(c.z - cell.z(), c.x - cell.x()) + Math.PI) / (Math.PI * 2 / 12));
			for (int depth = 1; depth <= length; depth++) {
				double t = depth / (double) length, r = radius * (1 - 0.92 * Math.pow(t, 1.1));
				if (d > r) {
					break;
				}
				int y = SKIN - depth, bay = depth % 7;
				if (d > r - 1.3 || r < 2.2) {
					c.set(y, bay >= 3 && bay <= 4 && sector % 2 == 0 && r > 2.5 && depth > 2 ? lit : hung);
				} else if (bay == 0 && d > 1.2) {
					c.set(y, tile);
				}
			}
		}

		/** A tree that grows down: the trunk hangs from the glass and the crown is at the far end, in two tiers. */
		private void tree(Column c, int floor) {
			Noise.Cell cell = Noise.cell(seed ^ 21, c.x, c.z, 24);
			if (cell.roll(1) >= 0.75) {
				return;
			}
			double d = cell.distance(), trunk = 1.0 + 0.8 * cell.roll(2), rx = 5.2 + 2.2 * cell.roll(4), ry = 3.8 + 1.4 * cell.roll(4);
			int length = Math.min((int) (16 + cell.roll(3) * 20), SKIN - floor - 10), crown = SKIN - length;
			for (int depth = 1; depth <= length; depth++) {
				if (d <= trunk * (1 - 0.3 * depth / (double) length) + 0.4) {
					c.set(SKIN - depth, log);
				}
			}
			double[][] tiers = {{crown, rx, ry}, {crown + length * 0.38, rx * 0.66, ry * 0.7}};
			for (double[] tier : tiers) {
				if (d > tier[1] + 1) {
					continue;
				}
				for (int y = (int) (tier[0] - tier[2]); y <= (int) (tier[0] + tier[2]); y++) {
					double dy = (y - tier[0]) / tier[2], ragged = Noise.at(seed ^ 22, c.x, y, c.z, 5);
					if ((d / tier[1]) * (d / tier[1]) + dy * dy <= 1 - 0.3 * Math.abs(ragged) && y < SKIN && c.get(y).isAir()) {
						c.set(y, ragged > 0.45 ? flower : leaves);
					}
				}
			}
		}

		/** A hill hung from the glass: biggest at the middle, rough at the edges, ending in a point at the floor with snow on it. */
		private void hill(Column c, int floor) {
			Noise.Cell cell = Noise.cell(seed ^ 31, c.x, c.z, 90);
			if (cell.roll(1) >= 0.92) {
				return;
			}
			double reach = 24 + 16 * cell.roll(3), d = cell.distance();
			if (d >= reach) {
				return;
			}
			double depth = (36 + 40 * cell.roll(2)) * Math.pow(1 - d / reach, 1.5) + 5 * Noise.layers(seed ^ 32, c.x, c.z, 16, 2);
			int deepest = Math.min((int) depth, SKIN - floor - 8);
			for (int dd = 1; dd <= deepest; dd++) {
				int y = SKIN - dd;
				c.set(y, dd > deepest - 6 ? snow : Math.floorMod(dd + (c.x >> 4), 17) == 0 ? hung : slate);
				if (dd > 6 && dd < deepest - 5 && dd % 4 == 0 && Noise.at(seed ^ 33, c.x, y, c.z, 14) > 0.5) {
					c.fill(y, y + 1, air);
				}
			}
		}

		/** A bright court under the glass with pillars standing in it every twelve blocks and the glass resting on them. */
		private void colonnade(Column c, int floor) {
			int px = Math.floorDiv(c.x, 12) * 12 + 6, pz = Math.floorDiv(c.z, 12) * 12 + 6;
			double d = Math.hypot(c.x - px, c.z - pz);
			if (d > 1.7) {
				return;
			}
			for (int y = floor + 1; y < SKIN; y++) {
				c.set(y, y == floor + 1 || y == SKIN - 1 ? quartz : d < 1.0 || (y + c.x + c.z) % 3 != 0 ? pillar : quartz);
			}
		}
	}

	@Override
	protected void content(Kit kit) {
		Acts act = kit.acts();
		kit.block("hung_brick", "Hung Brick", 1.6, 0, "It was laid from the top. Every course is a little closer to the water than the last.");
		kit.block("still_slate", "Still Slate", 1.4, 0, "Grey rock with a faint pale line through it, level in every direction you hold it.");
		kit.block("window_lit", "Lit Window", 0.8, 13, "Somebody left the light on. It is the light of a room that nobody is in.");
		kit.block("silver_floor", "Silver Floor", 1.2, 0, "Polished until you can see your boots in it. Your boots are a little ahead.");
		kit.ore("reflectite", "Reflectite", 0, -30, 88, 0, Items.IRON_NUGGET, "A flake of metal with a face in it. The face is not yours and is polite about it.");
		kit.ore("meniscus", "Meniscus", 1, -48, 88, 0, Items.LAPIS_LAZULI, "A bead that curves where it touches. Water climbs a little way up the side of it.");
		kit.ore("stillsilver", "Stillsilver", 2, -60, 40, 0, Items.IRON_INGOT, "Heavy and perfectly calm. Nothing has ever moved inside it.");
		kit.ore("underlight", "Underlight", 3, -64, 10, 10, Items.GLOW_INK_SAC, "The light that the surface keeps for itself. It came out of the floor warm and a little late.");
		kit.part("still_hand", "Hand That Waved", Items.QUARTZ, "It was raised to say hello and nobody lowered it. It is still saying it.");

		kit.armour("mirrorplate", "Mirrorplate", new String[] {"Smooth Face", "Pair of Plates", "Waterline Greaves", "Wading Boots"}, 0xDCE8F2, 1.0,
				"A face with nothing on it, plates above the line and the same plates upside down below it.", DEFENSE, 40, HEALTH, 60)
			.two("Even Water. You wade at full speed in water of any depth and have +30 Defense.", DEFENSE, 30, SPEED, 10)
			.four("Second Hit: whatever strikes you is struck back from the other side a second and a half later for 140.", STRENGTH, 40, HEALTH, 80)
			.always(player -> {
				if (player.isInWater() && Acts.every(player, "mirrorplate_wade", 10)) {
					Acts.effect(player, MobEffects.SPEED, 2, 1);
				}
			})
			.on(1, Kit.onHurt("Second Hit", 3, "With the whole set worn, whatever strikes you is struck from the other side a second and a half later for 140.", (player, from) -> {
				if (Gear.setForm(player, "mirrorplate") > 0) {
					Tasks.later(30, () -> {
						if (from.isAlive() && player.isAlive()) {
							act.strike(player, from, 140);
							Sfx.burst(player.level(), from.getEyePosition(), ParticleTypes.END_ROD, 14, 0.2);
							Acts.sound(player, "block.glass.break", 0.6, 1.8);
						}
					});
				}
			})).winged().make();

		kit.gear("waterline", "Waterline", ItemKind.SWORD, true, "The bright half is the blade. The dark half is what the blade looks like from underneath.",
			List.of(Kit.click("Both Sides", 60, 8, "Marks the spot you are looking at and the spot the same distance behind you and cuts both after half a second for 210. Whatever stood in both is cut once more for 120.", player -> {
				Vec3 front = Acts.aim(player, 9), mine = player.position(), back = new Vec3(mine.x * 2 - front.x, front.y, mine.z * 2 - front.z);
				Set<LivingEntity> caught = new HashSet<>();
				act.blast(player, front, SILVER, 4.5, 10, 210, hit -> caught.addAll(hit));
				act.blast(player, back, DEEP, 4.5, 10, 210, hit -> hit.stream().filter(caught::contains).forEach(each -> act.strike(player, each, 120)));
				Acts.sound(player, "block.glass.place", 1, 1.6);
			})), DAMAGE, 205, STRENGTH, 85, CRIT_DAMAGE, 50, DEFENSE, 20);
		kit.gear("true_drop", "True Drop", ItemKind.SPEAR, false, "It knows one direction and it is down. You are persuading it.",
			List.of(Kit.click("Drop the Line", 50, 7, "A lane 20 blocks long cuts for 250 and a second later the same lane cuts back along itself for 150.", player -> {
				ServerLevel level = player.level();
				Vec3 eye = player.getEyePosition().add(0, -0.4, 0), end = eye.add(player.getLookAngle().scale(20));
				Gear.along(player, eye, end, 1.2).forEach(each -> act.strike(player, each, 250));
				Beam.fire(level, eye, end, new Beam.Options(SILVER, 0.2f, 8, true));
				Tasks.later(20, () -> {
					Gear.along(player, eye, end, 1.2).forEach(each -> act.strike(player, each, 150));
					Beam.fire(level, end, eye, new Beam.Options(DEEP, 0.2f, 8, true));
					Acts.sound(level, eye, "item.trident.return", 1, 0.8);
				});
				Acts.sound(player, "item.trident.throw", 1, 1.3);
			})), DAMAGE, 180, STRENGTH, 85, SPEED, 10);
		kit.gear("skipstone_bow", "Skipstone Bow", ItemKind.BOW, false, "Every arrow lands, and then lands again a little further on.",
			List.of(Kit.onHit("Skip", 0, "An arrow that lands skips on to the nearest other enemy within eight blocks and again from there, three times in all, each skip cutting for 120.", (player, target) -> {
				act.chain(player, target, SILVER, 3, 8, 120);
				Acts.sound(player, "entity.fishing_bobber.splash", 0.6, 1.8);
			})), DAMAGE, 172, STRENGTH, 78, CRIT_CHANCE, 12);
		kit.gear("looking_glass", "Looking Glass", ItemKind.STAFF, false, "Hold it up and the room behind you looks back a moment later.",
			List.of(Kit.click("Show Them", 75, 12, "A beam 22 blocks long cuts for 140. Two seconds later everything it cut is cut again for 140, as if somebody else had seen it too.", player -> {
				ServerLevel level = player.level();
				List<LivingEntity> seen = act.lance(player, SILVER, 22, 1.5, 140);
				Tasks.later(40, () -> seen.forEach(each -> {
					if (each.isAlive()) {
						act.strike(player, each, 140);
						Sfx.burst(level, each.getEyePosition(), ParticleTypes.END_ROD, 10, 0.15);
					}
				}));
				Acts.sound(player, "block.amethyst_block.chime", 1.2, 1.4);
			})), DAMAGE, 90, INTELLIGENCE, 222);
		kit.gear("meniscus_maul", "Meniscus Maul", ItemKind.MACE, false, "The head is the curve water makes where it meets glass. It is very heavy for how thin it is.",
			List.of(Kit.click("Surface Tension", 55, 7, "Slams the ground five blocks round for 230. Whatever is hit is held to the spot for three seconds, as if the water had closed round its feet.", player -> {
				Vec3 at = player.position().add(com.civilcraft.slayer.Kit.flat(player.getLookAngle()).scale(2.5));
				act.blast(player, at, SILVER, 5, 8, 230, hit -> hit.forEach(each -> {
					if (!Gear.resistsControl(each)) {
						Gear.slow(each, 95, 60);
						each.setDeltaMovement(0, 0, 0);
						each.needsSync = true;
					}
				}));
				Acts.sound(player, "entity.player.splash.high_speed", 1, 0.7);
			})), DAMAGE, 240, STRENGTH, 100, DEFENSE, 25);

		kit.tool(ItemKind.PICKAXE, "dowsing_pick", "Dowsing Pick", "It points down. It has always known what is down there and is not allowed to say.",
			Kit.click("Look Down", 30, 20, "Draws a line to the nearest ore in the nine by nine column under your feet within 40 blocks. For 12 seconds you have 80 more Mining Speed to get to it.", player -> {
				ServerLevel level = player.level();
				Set<net.minecraft.world.level.block.Block> ores = new HashSet<>();
				ores().forEach(ore -> ores.add(Blk.of("cc:" + ore.blockId()).getBlock()));
				BlockPos mid = player.blockPosition();
				BlockPos best = null;
				for (int dy = 1; dy <= 40; dy++) {
					for (int dx = -4; dx <= 4; dx++) {
						for (int dz = -4; dz <= 4; dz++) {
							BlockPos at = mid.offset(dx, -dy, dz);
							if (ores.contains(level.getBlockState(at).getBlock()) && (best == null || at.distSqr(mid) < best.distSqr(mid))) {
								best = at.immutable();
							}
						}
					}
					if (best != null) {
						break;
					}
				}
				if (best != null) {
					Beam.fire(level, player.position().add(0, 0.2, 0), Vec3.atCenterOf(best), new Beam.Options(0xFFE79A, 0.12f, 60, false));
					act.buff(player, "dowsing_pick", 12, MINING_SPEED, 80);
				}
				Acts.sound(player, "block.amethyst_block.resonate", 1, 0.8);
			}), HEALTH, 30);
		kit.tool(ItemKind.TOOL_AXE, "hanging_axe", "Hanging Axe", "It cuts from the top of the tree down, which is how the trees here were made.", null, STRENGTH, 12);
		kit.tool(ItemKind.SHOVEL, "skimming_spade", "Skimming Spade", "Takes the top off and leaves the rest where it is.", null, SPEED, 10);
		kit.tool(ItemKind.HOE, "still_hoe", "Still Hoe", "Nothing grows faster for it. It just stands there while you wait.", null, HEALTH, 30);
		kit.tool(ItemKind.FISHING_ROD, "plumb_rod", "Plumb Rod", "The line goes straight down and whatever is on the end of it looks up.", null, INTELLIGENCE, 30);

		kit.charm("pocket_puddle", "Pocket Puddle", Items.GLASS_BOTTLE, "It has been in the bottle a long time and has never once leaned to one side.",
			"While you stand in water you mend 1% of your health every two seconds.", player -> {
				if (player.isInWater() && Acts.every(player, "pocket_puddle", 4)) {
					Acts.heal(player, 0.01);
				}
			}, HEALTH, 60, HEALTH_REGEN, 8);
		kit.charm("second_penny", "Second Penny", Items.GOLD_NUGGET, "Heads is where you are. Tails is where you are, upside down.",
			"Stand still for two seconds and you have 120 more Defense for as long as you do not move.", player -> {
				int[] still = STILL.computeIfAbsent(player.getUUID(), id -> new int[2]);
				Vec3 here = player.position();
				int now = (int) (Tasks.tick() & 0x7FFFFFFF), spot = Math.floorMod((int) (here.x * 2) * 31 + (int) (here.z * 2) * 17 + (int) here.y, 100_003);
				still[0] = spot == still[1] ? still[0] + 1 : 0;
				still[1] = spot;
				if (still[0] >= 4) {
					act.buff(player, "second_penny", 1.5, DEFENSE, 120);
				}
			}, DEFENSE, 20, HEALTH, 40);
		kit.food("wading_bread", "Wading Bread", Items.BREAD, "It rose upside down and tastes the right way up.", "Eat", "Heals 35% of your health and gives 40 more Speed for 30 seconds.", 20, player -> {
			Acts.heal(player, 0.35);
			act.buff(player, "wading_bread", 30, SPEED, 40);
		}, "minecraft:bread", 2, "minecraft:sugar", 1);
		kit.food("meniscus_cordial", "Meniscus Cordial", Items.POTION, "It stands a little higher at the edge of the glass than it does in the middle.", "Drink",
			"Fills 60% of your mana and gives 70 more Intelligence for 30 seconds.", 35, player -> {
				Mana.restore(player, Mana.max(player) * 0.6);
				act.buff(player, "meniscus_cordial", 30, INTELLIGENCE, 70);
			}, "minecraft:glass_bottle", 1, "minecraft:lapis_lazuli", 1);
		kit.odd("hand_mirror", "Hand Mirror", Items.SPYGLASS, "Whoever is in it keeps their mouth moving. You have never caught them saying anything.",
			Kit.click("Two Places", 0, 45, "Marks where you stand. Five seconds later you are pulled back to the mark from wherever you went, and everything within four blocks of you then is thrown clear.", player -> {
				ServerLevel level = player.level();
				Vec3 mark = player.position();
				Sfx.circle(level, mark.add(0, 0.2, 0), 1.4, ParticleTypes.END_ROD, 20);
				Tasks.later(100, () -> {
					if (!player.isAlive() || player.level() != level) {
						return;
					}
					Vec3 here = player.position();
					Gear.nearby(level, here, 4, Gear.enemies(player)).forEach(each -> {
						if (!Gear.resistsControl(each)) {
							Vec3 away = each.position().subtract(here).multiply(1, 0, 1);
							each.setDeltaMovement(away.lengthSqr() < 0.01 ? new Vec3(0.8, 0.4, 0) : away.normalize().scale(1.2).add(0, 0.4, 0));
							each.needsSync = true;
						}
					});
					player.teleportTo(mark.x, mark.y, mark.z);
					player.resetFallDistance();
					Sfx.circle(level, mark.add(0, 0.2, 0), 2.4, ParticleTypes.END_ROD, 28);
					Acts.sound(player, "block.glass.break", 1, 1.4);
				});
				Acts.sound(player, "block.amethyst_block.chime", 1, 1.6);
			}));

		creatures(kit);
		sunk("surface_waving_post", "The Waving Post", 4, 16, "surface_wader", "surface_wader", "surface_glint");
		sunk("surface_counting_house", "The Counting House", 3, 34, "surface_glint", "surface_glint", "surface_wader");
		sunk("surface_root_orchard", "The Root Orchard", 3, 16, "surface_wader", "surface_wader", "surface_wader");
		kit.loot("surface_waving_post", Loot.drop("minecraft:paper", 3, 8, 0.7), Loot.drop("wading_bread", 1, 3, 0.6), Loot.rare("pocket_puddle", 0.02));
		kit.loot("surface_counting_house", Loot.drop("minecraft:paper", 4, 12, 0.8), Loot.drop("division_scrap", 1, 3, 0.4), Loot.drop("meniscus_cordial", 1, 2, 0.5), Loot.rare("second_penny", 0.02));
		kit.loot("surface_root_orchard", Loot.drop("minecraft:glow_berries", 4, 12, 0.7), Loot.drop("minecraft:iron_ingot", 3, 9, 0.6), Loot.rare("hand_mirror", 0.01));
		kit.loot("surface_far_pane", Loot.drop("minecraft:gold_ingot", 4, 12, 0.6), Loot.drop("meniscus_cordial", 2, 4, 0.8));
	}

	private void creatures(Kit kit) {
		wader = kit.creature(MobType.define("surface_wader", EntityTypes.ZOMBIE).name("Wader").hp(30).every(30, mob -> {
			// It does what you do a moment late: whichever way its target has gone since the last look, it goes the same way.
			if (mob.getTarget() instanceof ServerPlayer player && player.distanceToSqr(mob) < 400 && player.distanceToSqr(mob) > 9) {
				Vec3 before = LAST.put(mob, player.position());
				if (before != null) {
					Vec3 moved = player.position().subtract(before).multiply(1, 0, 1);
					if (moved.lengthSqr() > 4) {
						Vec3 go = moved.normalize().scale(0.8);
						mob.setDeltaMovement(go.x, 0.25, go.z);
						Sfx.burst((ServerLevel) mob.level(), mob.position().add(0, 0.1, 0), ParticleTypes.SPLASH, 8, 0.1);
					}
				}
			}
		}), Look.suit("surface_wader").withHead());
		glint = kit.creature(MobType.define("surface_glint", EntityTypes.STRAY).name("Glint").hp(24).equip(EquipmentSlot.MAINHAND, "minecraft:bow").every(70, mob -> {
			// It holds the mirror up. Anybody who is looking straight at it gets the sun in the eyes.
			if (mob.getTarget() instanceof ServerPlayer player && player.distanceToSqr(mob) < 900) {
				Vec3 toward = mob.getEyePosition().subtract(player.getEyePosition()).normalize();
				if (player.getLookAngle().dot(toward) > 0.6) {
					Acts.effect(player, MobEffects.BLINDNESS, 1.5, 0);
					Sfx.burst((ServerLevel) mob.level(), mob.getEyePosition(), ParticleTypes.END_ROD, 12, 0.3);
					Acts.sound(mob, "block.glass.hit", 1.2, 1.9);
				}
			}
		}), Look.suit("surface_glint").withHead());
		MobType underhand = kit.creature(MobType.define("surface_underhand", EntityTypes.VINDICATOR).name("Underhand").hp(46).speed(1.1).scale(1.1)
			.equip(EquipmentSlot.MAINHAND, "minecraft:iron_axe").every(50, mob -> {
				// A hand comes up from underneath the place the target is standing, and anybody who has not moved by then is taken hold of.
				if (mob.getTarget() instanceof ServerPlayer player && player.distanceToSqr(mob) > 9 && player.distanceToSqr(mob) < 900) {
					ServerLevel level = (ServerLevel) mob.level();
					Vec3 at = player.position();
					Telegraph.circle(level, at, 2.6, 24, DEEP).onFire(() -> {
						if (player.isAlive() && player.position().distanceTo(at) <= 2.6) {
							Damage.deal(player, mob, Hit.mob(Vitals.maxHp(player) * 0.14).knockback(0));
							Acts.effect(player, MobEffects.SLOWNESS, 2, 3);
						}
					});
					Acts.sound(mob, "block.glass.step", 1.2, 0.6);
				}
			}), Look.suit("surface_underhand").withHead());
		local(wader, 6);
		local(glint, 4);
		hunter(underhand);
		body = kit.creature(CopyBoss.body("surface_waves_back", "What Waves Back", EntityTypes.ZOMBIE, 2.6), null);
	}

	@Override
	public CopyBoss boss(ServerLevel level, Vec3 centre, int participants) {
		return new WavesBack(this, level, centre, participants);
	}

	/**
	 * What Waves Back: whatever stood in the water and raised a hand until somebody raised one to it. It is a figure standing on the glass
	 * with its twin hanging from the other side, and it does what everyone in the place does a moment after they do it: it walks their
	 * steps again, it strikes where they stand and the other side of the pool as well, and in the end it waves, and it does not like to
	 * be waved at.
	 */
	private static final class WavesBack extends CopyBoss {
		WavesBack(Copy copy, ServerLevel level, Vec3 centre, int participants) {
			super(copy, body, level, centre, participants, rare("hand_mirror", 0.04), rare("second_penny", 0.08));
			basicAttack(pct(11), 1.7);
			move(replay(), 2.0, 14);
			move(twoSides(), 1.7, 12);
			move(circles("Ripples", SILVER, 3.4, 17, Blk.of("cc:silver_floor"), target -> round(boss().position(), 6, 10, boss().getRandom().nextDouble() * 6)), 1.4, 9);
			move(lanes("Light Across", 0xFFF2C8, 2.2, 20, target -> {
				List<Vec3> ends = new ArrayList<>();
				for (Vec3 each : everyone()) {
					Vec3 way = com.civilcraft.slayer.Kit.flat(each.subtract(boss().position()));
					ends.add(boss().position().subtract(way.scale(8)));
					ends.add(boss().position().add(way.scale(30)));
				}
				return ends;
			}), 1.5, 8);
			move(circles("From Below", DEEP, 2.7, 18, null, target -> everyone()).fromPhase(2), 1.3, 9);
			move(wave().fromPhase(2), 1.8, 20);
			phase(0.6, () -> {
				say("&7It lifts a hand and somebody in the water lifts one back.");
				call(wader, 2, 9);
			});
			phase(0.3, () -> {
				say("&7There are two of it now and the second is on your side.");
				call(glint, 2, 10);
			});
		}

		/** For two seconds it watches where everyone walks. Then it walks it again, one footprint after another, and strikes each one. */
		private Move replay() {
			return Move.of("Replay", (fight, target, windup) -> {
				List<Vec3> path = new ArrayList<>();
				for (int t = 0; t < windup; t += 6) {
					fight.after(t, () -> {
						for (ServerPlayer player : fight.present()) {
							Vec3 at = player.position();
							path.add(at);
							Sfx.burst(level(), at.add(0, 0.1, 0), ParticleTypes.END_ROD, 3, 0.02);
						}
					});
				}
				fight.cue(SoundEvents.EVOKER_PREPARE_SUMMON, 1.4f);
				fight.after(windup, () -> {
					for (int i = 0; i < path.size(); i++) {
						Vec3 at = path.get(i);
						fight.after(i * 2, () -> {
							Telegraph mark = Telegraph.circle(level(), at, 2.4, 18, SILVER);
							fight.mark(mark, () -> fight.hit(mark, pct(13), 0.4, at));
						});
					}
				});
			});
		}

		/** Everyone's place and the place across the pool from it, struck together. Stand on the line through the middle and there is one place. */
		private Move twoSides() {
			return Move.of("Two Sides", (fight, target, windup) -> {
				Vec3 mid = centre();
				fight.cue(SoundEvents.EVOKER_PREPARE_ATTACK, 0.7f);
				for (Vec3 at : everyone()) {
					Vec3 across = new Vec3(mid.x * 2 - at.x, at.y, mid.z * 2 - at.z);
					for (Vec3 spot : at.distanceTo(across) < 6 ? List.of(at) : List.of(at, across)) {
						Telegraph mark = Telegraph.circle(level(), spot, 3.6, windup, spot == at ? SILVER : DEEP);
						fight.mark(mark, () -> fight.hit(mark, pct(21), 0.6, spot));
					}
				}
			});
		}

		/** It waves. Anyone who has not moved a couple of blocks by the time it comes down has waved back, and is struck. */
		private Move wave() {
			return Move.of("Wave", (fight, target, windup) -> {
				Vec3 at = boss().position();
				Map<UUID, Vec3> start = new HashMap<>();
				fight.after(0, () -> fight.present().forEach(player -> start.put(player.getUUID(), player.position())));
				Telegraph mark = Telegraph.circle(level(), at, 28, windup, DEEP);
				say("&7It lifts a hand. Do not wave back.");
				fight.mark(mark, () -> {
					for (ServerPlayer player : fight.present()) {
						Vec3 was = start.get(player.getUUID());
						if (was != null && player.position().distanceTo(at) < 28 && player.position().subtract(was).multiply(1, 0, 1).lengthSqr() < 5) {
							Damage.deal(player, boss(), Hit.mob(Vitals.maxHp(player) * 0.34).knockback(0));
							Sfx.burst(level(), player.getEyePosition(), ParticleTypes.END_ROD, 20, 0.3);
						}
					}
					Acts.sound(boss(), "block.glass.break", 3, 0.6);
				});
			});
		}

		@Override
		protected void dress() {
			hideBody(boss());
			BlockState glass = Blk.of("light_blue_stained_glass"), dark = Blk.of("blue_stained_glass"), core = Blk.of("sea_lantern"), coreDark = Blk.of("blue_concrete"),
				face = Blk.of("smooth_quartz"), faceDark = Blk.of("black_concrete"), gold = Blk.of("gold_block");
			// Each piece is given standing, and the same piece is hung from the other side of the glass, dark, at the same distance under it.
			double[][] parts = {
				{-0.9, 2.2, 0, 1.3f, 4.4f, 1.3f, 0}, {0.9, 2.2, 0, 1.3f, 4.4f, 1.3f, 0},
				{0, 4.7, 0, 3.4f, 0.8f, 1.8f, 0}, {0, 7.1, 0, 3.4f, 4.4f, 1.8f, 0},
				{-2.3, 6.0, 0, 1.0f, 4.2f, 1.1f, 0}, {2.5, 9.0, 0, 1.0f, 4.6f, 1.1f, 8}, {2.7, 11.6, 0, 1.6f, 1.6f, 0.5f, 8}
			};
			Body figure = Body.on(boss());
			for (double[] each : parts) {
				figure.block(glass, each[0], each[1], each[2], (float) each[3], (float) each[4], (float) each[5], (float) each[6]);
				figure.block(dark, each[0], -each[1], each[2], (float) each[3], (float) each[4], (float) each[5], (float) each[6]);
			}
			figure.block(core, 0, 7.1, 0, 0.8f, 3.6f, 0.8f).block(coreDark, 0, -7.1, 0, 0.8f, 3.6f, 0.8f);
			figure.block(face, 0, 10.0, 0, 2.2f, 2.8f, 2.2f).block(gold, 0, 10.0, 1.12f, 2.3f, 0.14f, 0.1f);
			figure.block(faceDark, 0, -10.0, 0, 2.2f, 2.8f, 2.2f).block(gold, 0, -10.0, 1.12f, 2.3f, 0.14f, 0.1f);
			figure.start();
			onCleanup(figure::stop);
		}
	}
}
