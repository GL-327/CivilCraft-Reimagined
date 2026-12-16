package com.civilcraft.world.copies.kinds;

import static com.civilcraft.stats.Stat.*;

import com.civilcraft.core.Tasks;
import com.civilcraft.core.hud.Sidebar;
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
import com.civilcraft.world.copies.Copies;
import com.civilcraft.world.copies.Copy;
import com.civilcraft.world.copies.CopyBoss;
import com.civilcraft.world.copies.CopySites;
import com.civilcraft.world.copies.CopyWorlds;
import com.civilcraft.world.copies.Kit;
import com.civilcraft.world.copies.Landing;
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
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.protocol.game.ClientboundSetEntityMotionPacket;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/**
 * Copy 112, The Doors. Fields of doors that all lead to the same place, and the place is different each time. Doors stand alone in
 * the grass, in rows like an orchard, stacked up into terraced hills and laid flat in the ground like hatches. Walk through one
 * that stands open and you come out at another spot of this same copy, a few hundred blocks off and always on safe ground. The
 * sidebar says which way the tunnel is, so nobody is ever lost for long.
 */
public final class Doors extends Copy {
	private static final String[] PARTS = {"door_orchard", "stacked_hills", "hatch_flats", "frame_country"};
	private static final int LIGHT = 0xFFD58A;
	private static final int KEY = 0xFFEFC4;
	private static final int DARK = 0x4A3A34;
	/** Ticks before the next door works for somebody who has just been through one. */
	private static final int WAIT = 140;
	private static final int FURTHEST = 340;
	private static final int NEAREST = 120;
	private static final String[] WAYS = {"ahead", "ahead right", "right", "behind right", "behind", "behind left", "left", "ahead left"};
	private static final Map<UUID, Long> SWUNG = new HashMap<>();
	private static final Map<UUID, double[]> STILL = new HashMap<>();
	private static final Map<LivingEntity, Long> POSTED = new HashMap<>();
	private static final Map<UUID, Long> SHUT = new HashMap<>();
	private static boolean armed;
	private static MobType lodger;
	private static MobType caller;
	private static MobType body;

	public Doors() {
		super("112", "The Doors", -95, 0xD0894F);
	}

	@Override
	public String arrival() {
		return "Reading: none. You came in by a door. There are a great many of them. Crouch in a doorway and it will wait.";
	}

	@Override
	public List<String> biomes() {
		return List.of(PARTS);
	}

	@Override
	public List<String> rock() {
		return List.of("cc:sill_stone", "cc:hatch_plate");
	}

	@Override
	public String bossPlace() {
		return "doors_threshold_hall";
	}

	@Override
	public Land land(long seed, Ground original) {
		return new Fields(seed);
	}

	// ------------------------------------------------------------------ the doors

	/** Goes through whatever door somebody is standing in, if it is open. Runs every other tick. */
	private static void watch() {
		long now = Tasks.tick();
		for (ServerPlayer player : Tasks.server().getPlayerList().getPlayers()) {
			if (!(Copies.of(player.level()) instanceof Doors copy) || !player.isAlive() || player.isSpectator() || player.isShiftKeyDown() || player.isPassenger()) {
				continue;
			}
			if (!inOpenDoor(player.level(), player)) {
				continue;
			}
			Long until = SWUNG.get(player.getUUID());
			if (until != null && until > now) {
				if (now % 20 < 2) {
					Txt.actionBar(player, "&7The doors are still swinging.");
				}
				continue;
			}
			copy.through(player);
		}
	}

	private static boolean inOpenDoor(ServerLevel level, ServerPlayer player) {
		AABB box = player.getBoundingBox();
		for (BlockPos at : BlockPos.betweenClosed(BlockPos.containing(box.minX + 0.05, box.minY, box.minZ + 0.05), BlockPos.containing(box.maxX - 0.05, box.maxY - 0.05, box.maxZ - 0.05))) {
			BlockState state = level.getBlockState(at);
			if ((state.is(BlockTags.DOORS) || state.is(BlockTags.TRAPDOORS)) && state.hasProperty(BlockStateProperties.OPEN) && state.getValue(BlockStateProperties.OPEN)) {
				return true;
			}
		}
		return false;
	}

	/** Out of the door and into another spot of the same copy. Never the boss's place and never inside somebody's building. */
	private void through(ServerPlayer player) {
		ServerLevel level = player.level();
		CopySites sites = CopyWorlds.sites(this);
		CopySites.Placed boss = sites.nearestBossPlace(player.getX(), player.getZ());
		if (boss != null && Math.hypot(boss.middleX() - player.getX(), boss.middleZ() - player.getZ()) < Math.max(boss.width(), boss.depth()) / 2.0 + 24) {
			return;
		}
		for (int attempt = 0; attempt < 6; attempt++) {
			double angle = player.getRandom().nextDouble() * Math.PI * 2, far = NEAREST + player.getRandom().nextDouble() * (FURTHEST - NEAREST);
			int x = (int) (player.getX() + Math.cos(angle) * far), z = (int) (player.getZ() + Math.sin(angle) * far);
			List<CopySites.Placed> near = sites.near(x, z, 150);
			BlockPos spot = Landing.near(level, x, z, 10, pos -> clear(near, sites.bossPlaces(), pos));
			if (spot == null) {
				continue;
			}
			Vec3 from = player.position();
			Sfx.burst(level, from.add(0, 1, 0), ParticleTypes.POOF, 10, 0.1);
			Acts.sound(level, from, "block.wooden_door.close", 1.0, 0.8);
			player.teleportTo(spot.getX() + 0.5, spot.getY(), spot.getZ() + 0.5);
			player.resetFallDistance();
			SWUNG.put(player.getUUID(), Tasks.tick() + WAIT);
			Vec3 to = player.position();
			Sfx.burst(level, to.add(0, 1, 0), ParticleTypes.END_ROD, 12, 0.1);
			Acts.sound(level, to, "block.wooden_door.open", 1.0, 1.1);
			Txt.actionBar(player, "&7Somewhere else in the same place. &dTunnel &f" + tunnelWay(player));
			return;
		}
		Txt.actionBar(player, "&7The door opens on a wall. Try another.");
	}

	private static boolean clear(List<CopySites.Placed> near, List<CopySites.Placed> bosses, BlockPos pos) {
		for (CopySites.Placed placed : near) {
			if (pos.getX() >= placed.x() - 4 && pos.getX() < placed.x() + placed.width() + 4 && pos.getZ() >= placed.z() - 4 && pos.getZ() < placed.z() + placed.depth() + 4) {
				return false;
			}
		}
		return bosses.stream().allMatch(boss -> Math.hypot(boss.middleX() - pos.getX(), boss.middleZ() - pos.getZ()) > 110);
	}

	/** How far the tunnel is and which way, as the person is facing. */
	private static String tunnelWay(ServerPlayer player) {
		Copy copy = Copies.of(player.level());
		if (copy == null) {
			return "";
		}
		BlockPos tunnel = CopyWorlds.sites(copy).arrival();
		double dx = tunnel.getX() + 0.5 - player.getX(), dz = tunnel.getZ() + 0.5 - player.getZ();
		double yaw = Math.toRadians(player.getYRot()), fx = -Math.sin(yaw), fz = Math.cos(yaw);
		double rel = Math.atan2(fx * dz - fz * dx, fx * dx + fz * dz);
		int slot = Math.floorMod((int) Math.round(rel / (Math.PI / 4)), 8);
		return Math.round(Math.hypot(dx, dz)) + " m, " + WAYS[slot];
	}

	// ------------------------------------------------------------------ the land

	/**
	 * Four kinds of ground in cells about 220 blocks across. The orchard rolls gently under rows of doors. The hills are stacked in
	 * five block treads with a fence of doors along every lip. The flats are level and set with hatches that open on a pit. In the
	 * frame country the mesas stand up in tiers with giant door frames in rows along their tops. Under all of it runs a grid of long
	 * corridors with no house round them.
	 */
	private static final class Fields extends Land {
		private static final int BASE = 84;
		private static final String[] WOODS = {"oak", "spruce", "birch", "jungle", "acacia", "dark_oak", "mangrove", "cherry", "bamboo", "crimson", "warped", "pale_oak", "poplar", "iron", "copper",
			"exposed_copper", "oxidized_copper"};
		private static final String[] FACES = {"north", "east", "south", "west"};
		private static final int[] LEVELS = {-44, -12, 22};
		private final BlockState[] doors = new BlockState[WOODS.length * 16];
		private final BlockState[] hatchStates = new BlockState[WOODS.length * 8];
		private final BlockState turf = b("cc:doormat_turf"), timber = b("cc:jamb_timber"), stone = b("cc:sill_stone"), plate = b("cc:hatch_plate"), bed = b("bedrock"), dirt = b("dirt"),
			grass = b("short_grass"), air = b("air"), postLog = b("stripped_dark_oak_log[axis=y]"), beamX = b("stripped_dark_oak_log[axis=x]"), beamZ = b("stripped_dark_oak_log[axis=z]"),
			sillX = b("smooth_stone_slab[type=bottom]"), leaves = b("oak_leaves[persistent=true]"), log = b("oak_log[axis=y]"), bars = b("iron_bars"), lamp = b("lantern[hanging=false]"),
			stripped = b("stripped_pale_oak_log[axis=y]");

		Fields(long seed) {
			super(seed);
			for (int w = 0; w < WOODS.length; w++) {
				for (int f = 0; f < 4; f++) {
					for (int o = 0; o < 2; o++) {
						for (int u = 0; u < 2; u++) {
							doors[((w * 4 + f) * 2 + o) * 2 + u] = b(WOODS[w] + "_door[facing=" + FACES[f] + ",half=" + (u == 0 ? "lower" : "upper") + ",hinge=left,open=" + (o == 1) + "]");
						}
						hatchStates[(w * 4 + f) * 2 + o] = b(WOODS[w] + "_trapdoor[facing=" + FACES[f] + ",half=bottom,open=" + (o == 1) + "]");
					}
				}
			}
		}

		/** Everything one column needs to know about the ground there. */
		private final class Here {
			int kind;
			double blend;
			double h;
			boolean hatch;
			int hatchWood;
			int hatchFace;
			boolean hatchOpen;
			double mesaEdge = 1;

			Here(int x, int z) {
				Noise.Cell cell = Noise.cell(seed ^ 1, x, z, 220);
				kind = (int) (cell.roll(1) * 4);
				blend = Noise.step(2, 48, cell.edge());
				double base = BASE + 7 * Noise.layers(seed ^ 2, x, z, 320, 3);
				double own;
				switch (kind) {
					case 0 -> own = base + 7 * Noise.layers(seed ^ 3, x, z, 95, 3) + 3 * Math.max(0, Noise.at(seed ^ 4, x, z, 45));
					case 1 -> {
						Noise.Cell hill = Noise.cell(seed ^ 11, x, z, 125);
						double r = 40 + hill.roll(2) * 14, t = Math.min(1.4, hill.distance() / r), amp = 36 + hill.roll(3) * 56;
						double raw = amp * Math.pow(Math.max(0, 1 - t * t), 0.9) + 5 * Noise.at(seed ^ 12, x, z, 34);
						own = base + 2 + 5 * Math.floor(Math.max(0, raw) / 5);
					}
					case 2 -> {
						own = base - 6 + 1.5 * Noise.layers(seed ^ 21, x, z, 60, 2);
						Noise.Cell pad = Noise.cell(seed ^ 22, x, z, 9);
						if (pad.roll(1) < 0.5 && pad.distance() < 1.7 && blend > 0.6) {
							hatch = true;
							hatchWood = (int) (pad.roll(2) * WOODS.length);
							hatchFace = (int) (pad.roll(3) * 4);
							hatchOpen = pad.roll(4) < 0.3;
						}
					}
					default -> {
						Noise.Cell mesa = Noise.cell(seed ^ 31, x, z, 175);
						int tier = (int) (mesa.roll(2) * 4);
						double crown = BASE + 14 + tier * 26 + 4 * Noise.layers(seed ^ 32, x, z, 50, 2);
						mesaEdge = Noise.step(0, 12, mesa.edge());
						own = Noise.mix(base - 6, crown, mesaEdge);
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
			c.fill(c.minY + 1, top - 4, stone);
			int shift = (c.x >> 5) * 5 + (c.z >> 5) * 3;
			for (int y = c.minY + 2; y < top - 6; y++) {
				if (Math.floorMod(y + shift, 19) < 3) {
					c.set(y, plate);
				}
			}
			// Corridors under the ground: long straight halls five wide and four high on a grid, each stretch there or not.
			int mx = Math.floorMod(c.x, 48), mz = Math.floorMod(c.z, 48);
			if (mx < 5 || mz < 5) {
				for (int i = 0; i < LEVELS.length; i++) {
					int y0 = LEVELS[i];
					if (y0 + 5 >= top - 6) {
						continue;
					}
					int gx = Math.floorDiv(c.x, 48), gz = Math.floorDiv(c.z, 48);
					boolean along = mz < 5 && Noise.unit(Noise.hash(seed ^ 51, gx, gz, i)) < 0.62;
					boolean across = mx < 5 && Noise.unit(Noise.hash(seed ^ 52, gx, gz, i)) < 0.62;
					if (along || across) {
						c.fill(y0, y0 + 3, air);
						c.set(y0 - 1, Math.floorMod(c.x + c.z, 4) == 0 ? timber : plate);
					}
				}
			}
			switch (h.kind) {
				case 0 -> {
					c.fill(top - 3, top - 1, dirt);
					c.set(top, turf);
				}
				case 1 -> {
					c.fill(top - 3, top - 1, stone);
					c.fill(top - 1, top, timber);
				}
				case 2 -> {
					c.fill(top - 3, top - 1, stone);
					if (h.hatch) {
						c.fill(top - 3, top - 1, air);
						c.set(top, hatchStates[(h.hatchWood * 4 + h.hatchFace) * 2 + (h.hatchOpen ? 1 : 0)]);
					} else {
						c.set(top, plate);
					}
				}
				default -> {
					for (int y = Math.max(c.minY + 1, top - 70); y < top - 3; y++) {
						if (((y >> 2) & 3) == 0) {
							c.set(y, timber);
						}
					}
					c.fill(top - 3, top - 1, stone);
					if (h.mesaEdge > 0.97 && Noise.at(seed ^ 41, c.x, c.z, 30) > 0.1) {
						c.fill(top - 3, top - 1, dirt);
						c.set(top, turf);
					} else {
						c.set(top, stone);
					}
				}
			}
		}

		private BlockState door(int wood, int face, boolean open, boolean upper) {
			return doors[((wood * 4 + face) * 2 + (open ? 1 : 0)) * 2 + (upper ? 1 : 0)];
		}

		private void hang(Dresser d, int x, int y, int z, int wood, int face, boolean open) {
			d.set(x, y, z, door(wood, face, open, false));
			d.set(x, y + 1, z, door(wood, face, open, true));
		}

		/** A door frame of timber: two posts and a lintel, with a sill, standing across x or across z. */
		private void frame(Dresser d, int x, int y, int z, boolean acrossX, int width, int height, int thick) {
			int half = width / 2;
			for (int t = 0; t < thick; t++) {
				for (int side = -1; side <= 1; side += 2) {
					int px = acrossX ? x + side * half : x + t, pz = acrossX ? z + t : z + side * half;
					for (int dy = -3; dy < height; dy++) {
						if (dy >= 0 || d.get(px, y + dy, pz).isAir()) {
							d.set(px, y + dy, pz, dy >= 0 ? postLog : timber);
						}
					}
				}
				for (int i = -half; i <= half; i++) {
					int px = acrossX ? x + i : x + t, pz = acrossX ? z + t : z + i;
					d.set(px, y + height, pz, acrossX ? beamX : beamZ);
					d.set(px, y + height + 1, pz, i == -half || i == half || i == 0 ? stripped : sillX);
				}
			}
		}

		@Override
		public void dress(Dresser d) {
			// Doors in the grass, one at a time, and every so often one with its own frame.
			d.scatter(0.55, 0, (x, y, z) -> {
				int wood = d.range(0, WOODS.length - 1), face = d.range(0, 3);
				hang(d, x, y, z, wood, face, d.random.nextInt(3) == 0);
				if (d.random.nextInt(5) == 0) {
					frame(d, x, y, z, face % 2 == 0, 3, 3, 1);
				}
			});
			d.scatter(0.9, 0, (x, y, z) -> d.set(x, y, z, grass));
			// A tree that fruits doors.
			d.scatter(0.18, 0, (x, y, z) -> {
				int trunk = d.range(5, 8);
				d.tree(x, y, z, trunk, d.range(2.5, 3.6), log, leaves);
				for (int i = 0; i < 4; i++) {
					int ox = (i < 2 ? 3 : -3), oz = (i % 2 == 0 ? 3 : -3);
					hang(d, x + ox, y + trunk - 3 - d.range(0, 2), z + oz, d.range(0, WOODS.length - 1), d.range(0, 3), false);
				}
			});
			// The orchard: doors on a lattice eight blocks apart, a colour to a row, all facing the way of their row.
			int ax = Math.floorDiv(d.x0 + 7, 8) * 8, az = Math.floorDiv(d.z0 + 7, 8) * 8;
			for (int x = ax; x < d.x0 + 16; x += 8) {
				for (int z = az; z < d.z0 + 16; z += 8) {
					Noise.Cell grove = Noise.cell(seed ^ 7, x, z, 100);
					if (biome(x, z) == 0 && grove.roll(1) < 0.55 && grove.distance() < 34) {
						int row = Math.floorDiv(z, 8);
						int wood = Math.floorMod(row * 5 + (int) (grove.roll(2) * WOODS.length), WOODS.length);
						boolean open = Noise.unit(Noise.hash(seed ^ 8, x, z)) < 0.22;
						hang(d, x, surface(x, z) + 1, z, wood, row % 2 == 0 ? 0 : 2, open);
					}
				}
			}
			// The hills: a fence of doors along the lip of every tread, and now and then a stack of them to the summit.
			for (int x = d.x0; x < d.x0 + 16; x++) {
				for (int z = d.z0; z < d.z0 + 16; z++) {
					if (biome(x, z) != 1 || Noise.unit(Noise.hash(seed ^ 61, x, z)) > 0.55) {
						continue;
					}
					int top = surface(x, z);
					int face = surface(x, z - 1) <= top - 3 ? 0 : surface(x + 1, z) <= top - 3 ? 1 : surface(x, z + 1) <= top - 3 ? 2 : surface(x - 1, z) <= top - 3 ? 3 : -1;
					if (face >= 0) {
						hang(d, x, top + 1, z, Math.floorMod(x / 9 + z / 9, WOODS.length), face, Noise.unit(Noise.hash(seed ^ 62, x, z)) < 0.12);
					}
				}
			}
			d.scatter(0.2, 1, (x, y, z) -> {
				int n = d.range(3, 8), wood = d.range(0, WOODS.length - 1);
				for (int i = 0; i < n; i++) {
					hang(d, x, y + i * 2, z, (wood + i) % WOODS.length, (i % 2) * 2, false);
				}
				d.set(x, y + n * 2, z, lamp);
			});
			// The flats: doors adrift in the air in loose flocks, and trapdoors flapping among them.
			d.scatter(0.14, 2, (x, y, z) -> {
				int n = d.range(5, 9);
				for (int i = 0; i < n; i++) {
					hang(d, x + d.range(-9, 10), y + d.range(8, 26), z + d.range(-9, 10), d.range(0, WOODS.length - 1), d.range(0, 3), d.random.nextBoolean());
				}
			});
			d.scatter(0.2, 2, (x, y, z) -> {
				int wood = d.range(0, WOODS.length - 1);
				for (int i = 0; i < 6; i++) {
					d.set(x + d.range(-8, 9), y + d.range(5, 20), z + d.range(-8, 9), hatchStates[(wood * 4 + d.range(0, 3)) * 2 + 1]);
				}
			});
			d.scatter(0.25, 2, (x, y, z) -> {
				d.post(x, y, z, d.range(4, 9), bars);
				d.set(x, y + 9, z, lamp);
			});
			// The frame country: giant frames in rows along the mesas, a little lower each time and then tall again.
			for (int x = Math.floorDiv(d.x0 + 12, 13) * 13; x < d.x0 + 16; x += 13) {
				Noise.Cell row = Noise.cell(seed ^ 33, x, d.z0 + 8, 130);
				int rz = (int) Math.round(row.z());
				if (biome(x, rz) == 3 && row.roll(1) < 0.8 && rz >= d.z0 && rz < d.z0 + 16 && surface(x, rz) > BASE + 22) {
					int step = Math.floorMod(x / 13, 5);
					frame(d, x, surface(x, rz) + 1, rz, true, 9 - step, 28 - step * 4, 2);
				}
			}
			d.scatter(0.12, 3, (x, y, z) -> {
				int face = d.range(0, 3);
				hang(d, x, y, z, d.range(0, WOODS.length - 1), face, d.random.nextBoolean());
				frame(d, x, y, z, face % 2 == 0, 5, 6, 1);
			});
		}
	}

	// ------------------------------------------------------------------ content

	@Override
	protected void content(Kit kit) {
		Acts act = kit.acts();
		kit.block("doormat_turf", "Doormat Turf", 0.7, 0, "Grass that grew wiry and said welcome. It wipes your feet for you.");
		kit.block("jamb_timber", "Jamb Timber", 1.5, 0, "Painted so often that the paint is the wood now. It gives a little when leaned on.");
		kit.block("sill_stone", "Sill Stone", 1.6, 0, "The step in front of every door. Worn in the middle by one person.");
		kit.block("hatch_plate", "Hatch Plate", 2.0, 0, "Iron the colour of a cellar. It rings when it is stood on.");
		kit.ore("hingeiron", "Hingeiron", 0, -20, 150, 0, Items.IRON_NUGGET, "It bends one way and not the other. It has been bending that way for a long time.");
		kit.ore("knobbrass", "Knobbrass", 1, -40, 130, 0, Items.COPPER_INGOT, "Gone green where a hand has not been. Every lump has a stem like a knob.");
		kit.ore("thresholdstone", "Thresholdstone", 2, -64, 70, 1, Items.QUARTZ, "Pale and dished in the middle. It remembers being stepped over.");
		kit.ore("keylight", "Keylight", 3, -64, 0, 6, Items.GLOWSTONE_DUST, "The light that shows under a door when somebody is home. It is under this one too.");
		kit.part("doorman_latch", "Latch of the Doorman", Items.TRIPWIRE_HOOK, "It has been lifted ten thousand times and is still springy. Hold it and every door nearby feels a little less shut.");

		kit.armour("doorframe", "Doorframe", new String[] {"Fanlight Helm", "Frame and Leaf", "Skirting Greaves", "Doormat Boots"}, 0x3F8A78, 1.0,
				"A painted door held on one arm and a frame worn on the back. Between them there is only room for you.", DEFENSE, 40, HEALTH, 30)
			.two("Hung true. +40 Defense and +25 Health.", DEFENSE, 40, HEALTH, 25)
			.four("Shut the Door: whatever hits you is shoved back four blocks and slowed for two seconds, once every five seconds. Stand still for three seconds and the frame takes the weight: 120 more Defense.", STRENGTH, 40)
			.always(player -> {
				if (Gear.setForm(player, "doorframe") <= 0) {
					return;
				}
				long now = Tasks.tick();
				double[] was = STILL.computeIfAbsent(player.getUUID(), key -> new double[] {player.getX(), player.getZ(), now});
				if (Math.hypot(player.getX() - was[0], player.getZ() - was[1]) > 0.4) {
					was[0] = player.getX();
					was[1] = player.getZ();
					was[2] = now;
				} else if (now - was[2] >= 60) {
					act.buff(player, "doorframe_still", 1.5, DEFENSE, 120);
				}
			})
			.on(1, Kit.onHurt("Shut the Door", 0, "With the whole set worn, what hits you is shoved back four blocks and slowed for two seconds. Once every five seconds.", (player, attacker) -> {
				if (Gear.setForm(player, "doorframe") <= 0) {
					return;
				}
				long now = Tasks.tick();
				Long last = SHUT.get(player.getUUID());
				if (last != null && now - last < 100 || attacker == null || Gear.resistsControl(attacker)) {
					return;
				}
				SHUT.put(player.getUUID(), now);
				Vec3 away = attacker.position().subtract(player.position()).multiply(1, 0, 1);
				if (away.lengthSqr() > 0.01) {
					away = away.normalize();
					attacker.setDeltaMovement(away.x * 1.3, 0.25, away.z * 1.3);
					attacker.needsSync = true;
				}
				Gear.slow(attacker, 60, 40);
				Acts.sound(player, "block.wooden_door.close", 1.4, 0.7);
				Sfx.burst(player.level(), player.position().add(0, 1, 0), ParticleTypes.POOF, 8, 0.1);
			})).winged().make();

		kit.gear("skeleton_key", "Skeleton Key", ItemKind.SWORD, true, "It opens anything and has never once been asked to explain itself.",
			List.of(Kit.click("Through the Lock", 55, 7, "Walk through whatever is in front of you. Up to nine blocks ahead you come out the far side. Everything you went through is cut for 240 and slowed for two seconds.", player -> {
				ServerLevel level = player.level();
				Vec3 eye = player.getEyePosition(), look = player.getLookAngle(), from = eye.add(0, -0.4, 0);
				Gear.along(player, from, eye.add(look.scale(9)), 1.3).forEach(each -> {
					act.strike(player, each, 240);
					Gear.slow(each, 60, 40);
				});
				Sfx.burst(level, player.position().add(0, 1, 0), ParticleTypes.END_ROD, 10, 0.08);
				if (Acts.blink(player, 9)) {
					Beam.fire(level, from, player.getEyePosition().add(0, -0.4, 0), new Beam.Options(KEY, 0.2f, 8, true));
					Sfx.burst(level, player.position().add(0, 1, 0), ParticleTypes.END_ROD, 10, 0.08);
				}
				Acts.sound(player, "block.iron_door.open", 1.0, 1.5);
			})), DAMAGE, 205, STRENGTH, 85, CRIT_DAMAGE, 50, INTELLIGENCE, 30);
		kit.gear("peephole_lance", "Peephole Lance", ItemKind.SPEAR, false, "A fisheye at the tip. Whatever is out there looks very small and very sure of itself.",
			List.of(Kit.click("Look Through", 60, 8, "Closes one eye and looks down the shaft. The first enemy in sight within 30 blocks is cut for 300 and for 12 more for every block it is away.", player -> {
				LivingEntity first = Gear.aimedEnemy(player, 30);
				Vec3 eye = player.getEyePosition().add(0, -0.3, 0), end = Acts.aim(player, 30);
				if (first != null) {
					end = first.getBoundingBox().getCenter();
					act.strike(player, first, Math.min(660, 300 + 12 * player.distanceTo(first)));
					Sfx.burst(player.level(), end, ParticleTypes.CRIT, 12, 0.3);
				}
				Beam.fire(player.level(), eye, end, new Beam.Options(KEY, 0.08f, 8, false));
				Acts.sound(player, "block.iron_trapdoor.open", 1.0, 1.7);
			})), DAMAGE, 178, STRENGTH, 85, CRIT_CHANCE, 10);
		kit.gear("letterbox_bow", "Letterbox Bow", ItemKind.BOW, false, "The limbs are a brass flap on a spring. Whatever comes through it was addressed to somebody.",
			List.of(Kit.onHit("Posted", 0, "A struck enemy is marked for three seconds. When the three are up it takes 260 again and everything within three blocks of it takes 130.", (player, target) -> {
				long now = Tasks.tick();
				POSTED.values().removeIf(until -> until < now - 200);
				if (POSTED.containsKey(target) && POSTED.get(target) > now) {
					return;
				}
				POSTED.put(target, now + 60);
				Sfx.burst(player.level(), target.getEyePosition(), ParticleTypes.ENCHANT, 8, 0.4);
				Tasks.later(60, () -> {
					if (!target.isAlive()) {
						return;
					}
					act.strike(player, target, 260);
					Gear.nearby(player.level(), target.position(), 3, Gear.enemies(player)).stream().filter(each -> each != target).forEach(each -> act.strike(player, each, 130));
					Sfx.burst(player.level(), target.getBoundingBox().getCenter(), ParticleTypes.POOF, 14, 0.15);
					Acts.sound(target, "block.wooden_door.open", 1.0, 1.4);
				});
			})), DAMAGE, 172, STRENGTH, 75, CRIT_CHANCE, 12);
		kit.gear("door_ram", "Door Ram", ItemKind.MACE, false, "A length of oak with iron on one end and two handles. It has opened every door it was told not to.",
			List.of(Kit.click("Break It Down", 55, 8, "Charge nine blocks forward with the ram out. Everything in the lane is cut for 280 and thrown into the air.", player -> {
				ServerLevel level = player.level();
				Vec3 eye = player.getEyePosition().add(0, -0.5, 0), look = com.civilcraft.slayer.Kit.flat(player.getLookAngle());
				Gear.along(player, eye, eye.add(look.scale(9)), 1.4).forEach(each -> {
					act.strike(player, each, 280);
					if (!Gear.resistsControl(each)) {
						each.setDeltaMovement(look.x * 0.5, 0.9, look.z * 0.5);
						each.needsSync = true;
					}
				});
				Acts.leap(player, 1.7, 0.2);
				Sfx.line(level, eye, eye.add(look.scale(9)), ParticleTypes.CLOUD, 0.7);
				Acts.sound(player, "block.wooden_door.close", 1.6, 0.5);
			})), DAMAGE, 240, STRENGTH, 100, DEFENSE, 25);
		kit.gear("fanlight_staff", "Fanlight Staff", ItemKind.STAFF, false, "A half circle of glass on a pole with every spoke picked out. It lets light in.",
			List.of(Kit.click("Let the Light In", 70, 11, "A fan of light 140 degrees wide opens in front of you for 14 blocks. A moment later everything in it is cut for 320 and glows for six seconds. What is in the outer half is blinded for three.", player -> {
				ServerLevel level = player.level();
				Vec3 at = player.position(), look = com.civilcraft.slayer.Kit.flat(player.getLookAngle());
				Telegraph.cone(level, at, look, 140, 14, 16, KEY).onFire(() -> Gear.nearby(level, at, 14, Gear.enemies(player)).stream()
					.filter(each -> Gear.inCone(each.getX() - at.x, each.getZ() - at.z, look.x, look.z, 70)).forEach(each -> {
						act.strike(player, each, 320);
						Acts.effect(each, MobEffects.GLOWING, 6, 1);
						if (each.position().distanceTo(at) > 7) {
							Acts.effect(each, MobEffects.BLINDNESS, 3, 1);
						}
					}));
				Acts.sound(player, "block.beacon.activate", 1.0, 1.8);
			})), DAMAGE, 84, INTELLIGENCE, 224);

		kit.tool(ItemKind.PICKAXE, "jemmy_pick", "Jemmy Pick", "Made for getting in where nobody invited you. It does the same to rock.", null, STRENGTH, 14);
		kit.tool(ItemKind.TOOL_AXE, "panel_axe", "Panel Axe", "Cuts a clean panel out of anything. Never a whole door.", null, STRENGTH, 12);
		kit.tool(ItemKind.SHOVEL, "threshold_spade", "Threshold Spade", "For lifting the step and seeing what it was keeping out.", null, DEFENSE, 14);
		kit.tool(ItemKind.HOE, "mat_rake", "Mat Rake", "Combs the bristles back up. Somebody must come home on time.", null, HEALTH, 22);
		kit.tool(ItemKind.FISHING_ROD, "bell_pull_rod", "Bell Pull Rod", "Pull the cord and see who answers. Mostly it is something with a mouth.", null, INTELLIGENCE, 20);

		kit.charm("safety_chain", "Safety Chain", Items.IRON_CHAIN, "Slides across at night. Nobody has ever got out of the habit of it.",
			"Below 40% health the chain goes on and you have 150 more Defense.", player -> {
				if (Vitals.hp(player) < Vitals.maxHp(player) * 0.4) {
					act.buff(player, "safety_chain", 1.5, DEFENSE, 150);
				}
			}, HEALTH, 35, DEFENSE, 10);
		kit.charm("rubber_wedge", "Rubber Wedge", Items.BRICK, "Kicked under the door to keep it open. It kept very still for a very long time.",
			"While you sneak you have 70 more Strength and 70 more Defense.", player -> {
				if (player.isShiftKeyDown()) {
					act.buff(player, "rubber_wedge", 1.5, STRENGTH, 70, DEFENSE, 70);
				}
			}, STRENGTH, 20, HEALTH, 25);
		kit.food("porch_tea", "Porch Tea", Items.BEETROOT_SOUP, "Hot and weak and left out to cool. Somebody was meant to come back for it.", "Drink",
			"Heals 25% of your health and gives 40 more Speed for 30 seconds.", 30, player -> {
				Acts.heal(player, 0.25);
				act.buff(player, "porch_tea", 30, SPEED, 40);
			}, "minecraft:glass_bottle", 1, "minecraft:sugar", 1);
		kit.food("pantry_cake", "Pantry Cake", Items.PUMPKIN_PIE, "Kept for visitors. There have not been any. It is very good.", "Eat",
			"Heals 40% of your health and gives 50 more Strength and 50 more Defense for 25 seconds.", 40, player -> {
				Acts.heal(player, 0.4);
				act.buff(player, "pantry_cake", 25, STRENGTH, 50, DEFENSE, 50);
			}, "minecraft:wheat", 3, "minecraft:egg", 1);
		kit.odd("home_key", "Key to the Front Door", Items.TRIPWIRE_HOOK, "It fits a door that is a long way off. Whoever cut it had a good memory.",
			Kit.click("Find the Front Door", 0, 20, "A trail of light runs from you towards the tunnel for a few seconds and the sidebar tells you the way.", player -> {
				ServerLevel level = player.level();
				Copy copy = Copies.of(level);
				if (copy == null) {
					return;
				}
				BlockPos tunnel = CopyWorlds.sites(copy).arrival();
				Vec3 way = new Vec3(tunnel.getX() + 0.5 - player.getX(), 0, tunnel.getZ() + 0.5 - player.getZ());
				if (way.lengthSqr() < 1) {
					return;
				}
				Vec3 step = way.normalize(), from = player.position().add(0, 0.3, 0);
				for (int i = 0; i < 6; i++) {
					int k = i;
					Tasks.later(i * 4, () -> Sfx.line(level, from.add(step.scale(3 + k * 5)), from.add(step.scale(8 + k * 5)), ParticleTypes.END_ROD, 0.6));
				}
				Txt.actionBar(player, "&dTunnel &f" + tunnelWay(player));
				Acts.sound(player, "block.iron_door.open", 0.8, 1.9);
			}));

		if (!armed) {
			armed = true;
			Sidebar.addLine(3, player -> {
				Copy copy = Copies.of(player.level());
				return copy instanceof Doors ? Txt.of("&dTunnel &f" + tunnelWay(player)) : null;
			});
			ServerLifecycleEvents.SERVER_STARTED.register(server -> Tasks.every(2, Doors::watch));
		}

		creatures(kit);
		site("doors_wardrobe", "The Wardrobe", 4, "doors_lodger", "doors_lodger", "doors_caller");
		site("doors_corridor", "The Long Corridor", 4, "doors_caller", "doors_lodger", "doors_lodger");
		site("doors_one_wall", "The Room With One Wall", 3, "doors_caller", "doors_caller", "doors_lodger");
		kit.loot("doors_wardrobe", Loot.drop("minecraft:paper", 3, 8, 0.7), Loot.drop("porch_tea", 1, 3, 0.6), Loot.rare("rubber_wedge", 0.02));
		kit.loot("doors_corridor", Loot.drop("minecraft:iron_ingot", 3, 9, 0.6), Loot.drop("division_scrap", 1, 3, 0.4), Loot.drop("pantry_cake", 1, 2, 0.5), Loot.rare("safety_chain", 0.02));
		kit.loot("doors_one_wall", Loot.drop("minecraft:paper", 2, 6, 0.6), Loot.drop("minecraft:amethyst_shard", 2, 6, 0.4), Loot.drop("porch_tea", 1, 2, 0.5), Loot.rare("home_key", 0.01));
		kit.loot("doors_threshold_hall", Loot.drop("minecraft:gold_ingot", 4, 12, 0.6), Loot.drop("pantry_cake", 2, 4, 0.8));
	}

	private void creatures(Kit kit) {
		lodger = kit.creature(MobType.define("doors_lodger", EntityTypes.ZOMBIE).name("Lodger").hp(32).speed(1.0).every(60, mob -> {
			// It shuts the door on you. A door it is carrying, from the side nearest you, round all of it.
			if (mob.getTarget() instanceof ServerPlayer player && player.distanceToSqr(mob) < 49) {
				Vec3 at = mob.position();
				Telegraph.circle((ServerLevel) mob.level(), at, 3.4, 24, DARK).onFire(() -> {
					if (player.isAlive() && player.position().distanceTo(at) <= 3.4) {
						Damage.deal(player, mob, Hit.mob(Vitals.maxHp(player) * 0.1).knockback(0));
					}
					Acts.sound(mob, "block.wooden_door.close", 1.4, 0.6);
				});
				Acts.sound(mob, "block.wooden_door.open", 1.0, 0.7);
			}
		}), Look.suit("doors_lodger").withHead());
		caller = kit.creature(MobType.define("doors_caller", EntityTypes.STRAY).name("Caller").hp(24).equip(EquipmentSlot.MAINHAND, "minecraft:bow").every(80, mob -> {
			// It knocks and a door comes down on whoever answers.
			if (mob.getTarget() instanceof ServerPlayer player && player.distanceToSqr(mob) < 900) {
				Vec3 at = player.position();
				Telegraph.circle((ServerLevel) mob.level(), at, 2.2, 34, KEY).onFire(() -> {
					if (player.isAlive() && player.position().distanceTo(at) <= 2.2) {
						Damage.deal(player, mob, Hit.mob(Vitals.maxHp(player) * 0.12).knockback(0));
					}
					Sfx.burst((ServerLevel) mob.level(), at.add(0, 0.3, 0), ParticleTypes.POOF, 12, 0.15);
					Acts.sound(mob, "block.wooden_door.close", 1.4, 0.8);
				});
				Acts.sound(mob, "entity.zombie.attack_wooden_door", 1.2, 1.1);
			}
		}), Look.suit("doors_caller").withHead());
		MobType steward = kit.creature(MobType.define("doors_steward", EntityTypes.VINDICATOR).name("Steward").hp(46).speed(1.1).scale(1.15)
			.equip(EquipmentSlot.MAINHAND, "minecraft:iron_axe").every(50, mob -> {
				// A hand comes out of a door and takes hold of whoever stayed too long on the step.
				if (mob.getTarget() instanceof ServerPlayer player && player.distanceToSqr(mob) > 49 && player.distanceToSqr(mob) < 784) {
					Vec3 from = mob.position().add(0, 0.1, 0), to = player.position();
					Telegraph.line((ServerLevel) mob.level(), from, to, 1.8, 26, DARK).onFire(() -> {
						Vec3 line = to.subtract(from), rel = player.position().subtract(from);
						double t = Math.clamp(rel.dot(line) / Math.max(0.01, line.lengthSqr()), 0, 1);
						if (player.isAlive() && from.add(line.scale(t)).distanceTo(player.position()) < 1.5) {
							Damage.deal(player, mob, Hit.mob(Vitals.maxHp(player) * 0.13).knockback(0));
							Vec3 in = mob.position().subtract(player.position()).multiply(1, 0, 1);
							if (in.lengthSqr() > 0.01) {
								in = in.normalize();
								player.setDeltaMovement(in.x * 1.3, 0.25, in.z * 1.3);
								player.connection.send(new ClientboundSetEntityMotionPacket(player));
							}
						}
					});
					Acts.sound(mob, "block.iron_door.open", 1.2, 0.6);
				}
			}), Look.suit("doors_steward").withHead());
		local(lodger, 6);
		local(caller, 4);
		hunter(steward);
		body = kit.creature(CopyBoss.body("doors_doorman", "The Doorman", EntityTypes.ZOMBIE, 2.8), null);
	}

	@Override
	public CopyBoss boss(ServerLevel level, Vec3 centre, int participants) {
		return new Doorman(this, level, centre, participants);
	}

	private static Vec3 flat(Vec3 v) {
		Vec3 f = new Vec3(v.x, 0, v.z);
		return f.lengthSqr() < 1e-6 ? new Vec3(1, 0, 0) : f.normalize();
	}

	/**
	 * The Doorman, who was hired to keep the door and was never told which. He opens doors in the floor under whoever stands still
	 * and in the air over their heads, shuts the room in from both sides, turns a key round the whole hall and comes out of a door
	 * you were not looking at.
	 */
	private static final class Doorman extends CopyBoss {
		Doorman(Copy copy, ServerLevel level, Vec3 centre, int participants) {
			super(copy, body, level, centre, participants, rare("safety_chain", 0.08), rare("home_key", 0.04));
			basicAttack(pct(10), 1.6);
			move(circles("Knock Knock", LIGHT, 2.4, 17, Blk.of("cc:jamb_timber"), target -> {
				Vec3 way = flat(target.position().subtract(boss().position()));
				List<Vec3> spots = new ArrayList<>();
				for (int k = 0; k < 3; k++) {
					spots.add(target.position().add(way.scale(k * 4.5)));
				}
				return spots;
			}), 1.4, 9);
			move(hatches(), 1.7, 13);
			move(airDoor(), 1.6, 12);
			move(comesOut(), 1.8, 14);
			move(slamShut(), 1.8, 14);
			move(turnKey(), 1.5, 12);
			move(openHouse().fromPhase(2), 2.0, 22);
			phase(0.6, () -> {
				say("&7A bell rings somewhere. Somebody has come to see him.");
				call(caller, 2, 9);
			});
			phase(0.3, () -> {
				say("&cEvery door in the hall comes open at once.");
				call(lodger, 3, 9);
			});
		}

		/** A hatch opens under each person where they stand, and a second one where they stood when the first went off. */
		private Move hatches() {
			return Move.of("Hatches", (fight, target, windup) -> {
				for (int wave = 0; wave < 2; wave++) {
					fight.after(wave * (windup / 2), () -> {
						for (ServerPlayer player : fight.present()) {
							Vec3 at = player.position();
							Telegraph mark = Telegraph.circle(level(), at, 2.8, windup, DARK);
							fight.mark(mark, () -> {
								fight.hit(mark, pct(19), 0.4, at);
								Sfx.burst(level(), at.add(0, 0.2, 0), ParticleTypes.POOF, 14, 0.2);
								Acts.sound(boss(), "block.wooden_trapdoor.open", 2, 0.7);
							});
						}
						Acts.sound(boss(), "block.wooden_trapdoor.close", 1.6, 0.6);
					});
				}
			});
		}

		/** A door opens in the air over each person. Whoever is under it is pulled up through it and let go. */
		private Move airDoor() {
			return Move.of("Door in the Air", (fight, target, windup) -> {
				for (ServerPlayer player : fight.present()) {
					Vec3 at = player.position();
					Telegraph mark = Telegraph.circle(level(), at, 3.2, windup, KEY);
					for (int t = 0; t < windup; t += 6) {
						fight.after(t, () -> rect(at.add(0, 7, 0), new Vec3(1, 0, 0), 1.5, 3.4));
					}
					fight.mark(mark, () -> {
						for (ServerPlayer hit : fight.hit(mark, pct(25), 0, at)) {
							hit.setDeltaMovement(0, 0.95, 0);
							hit.connection.send(new ClientboundSetEntityMotionPacket(hit));
						}
						Acts.sound(boss(), "block.wooden_door.open", 2, 1.2);
					});
				}
			});
		}

		/** He goes out through a door in front of him and comes out of one behind you. It is drawn in the air a moment before. */
		private Move comesOut() {
			return Move.of("Comes Out", (fight, target, windup) -> {
				Vec3 behind = flat(target.getLookAngle()).scale(-1);
				Vec3 spot = target.position().add(behind.scale(5));
				Vec3 side = new Vec3(-behind.z, 0, behind.x);
				Telegraph mark = Telegraph.circle(level(), spot, 4.6, windup, LIGHT);
				for (int t = 0; t < windup; t += 4) {
					fight.after(t, () -> rect(spot.add(0, 1.6, 0), side, 1.0, 2.0));
				}
				Acts.sound(boss(), "block.wooden_door.open", 2, 0.6);
				fight.mark(mark, () -> {
					boss().teleportTo(spot.x, spot.y, spot.z);
					fight.hit(mark, pct(34), 1.0, spot);
					Sfx.burst(level(), spot.add(0, 1, 0), ParticleTypes.END_ROD, 20, 0.2);
					Acts.sound(boss(), "block.wooden_door.close", 2.2, 0.5);
				});
			});
		}

		/** Two walls close in from the sides, one stride at a time, and the only room left is the line between them. */
		private Move slamShut() {
			return Move.of("Slam Shut", (fight, target, windup) -> {
				Vec3 mid = centre();
				Vec3 axis = flat(target.position().subtract(mid));
				Vec3 side = new Vec3(-axis.z, 0, axis.x);
				double[] offsets = {17, 12, 7};
				for (int i = 0; i < offsets.length; i++) {
					for (int sign = -1; sign <= 1; sign += 2) {
						Vec3 c = mid.add(side.scale(sign * offsets[i]));
						Vec3 from = c.subtract(axis.scale(28)), to = c.add(axis.scale(28));
						Telegraph mark = Telegraph.line(level(), from, to, 5, windup + i * 14, DARK);
						fight.mark(mark, () -> {
							fight.hit(mark, pct(23), 0.8, c);
							Acts.sound(boss(), "block.wooden_door.close", 2, 0.6);
						});
					}
				}
			});
		}

		/** A key turns in the lock: one lane after another sweeps round the hall, the way the key goes. */
		private Move turnKey() {
			return Move.of("Turn the Key", (fight, target, windup) -> {
				Vec3 at = boss().position();
				double start = Math.atan2(target.getZ() - at.z, target.getX() - at.x);
				for (int i = 0; i < 6; i++) {
					double a = start + i * Math.PI / 6;
					Vec3 to = at.add(Math.cos(a) * 28, 0, Math.sin(a) * 28);
					Telegraph mark = Telegraph.line(level(), at, to, 3.4, windup + i * 7, LIGHT);
					fight.mark(mark, () -> {
						fight.hit(mark, pct(20), 0.6, at);
						Acts.sound(boss(), "block.iron_door.open", 1.6, 0.8);
					});
				}
			});
		}

		/** Every door in the hall opens: eight lanes out from him, then eight more in between. */
		private Move openHouse() {
			return Move.of("Open House", (fight, target, windup) -> {
				Vec3 at = boss().position();
				for (int pass = 0; pass < 2; pass++) {
					for (int i = 0; i < 8; i++) {
						double a = Math.PI / 4 * i + pass * Math.PI / 8;
						Vec3 to = at.add(Math.cos(a) * 28, 0, Math.sin(a) * 28);
						Telegraph mark = Telegraph.line(level(), at, to, 3, windup + pass * 26, pass == 0 ? KEY : DARK);
						fight.mark(mark, () -> {
							fight.hit(mark, pct(22), 0.6, at);
							Acts.sound(boss(), "block.wooden_door.open", 1.6, 1.0);
						});
					}
				}
			});
		}

		/** A door frame drawn in particles, standing at a spot and facing across {@code side}. */
		private void rect(Vec3 base, Vec3 side, double half, double high) {
			Vec3 a = base.subtract(side.scale(half)).add(0, -high / 2, 0), b = base.add(side.scale(half)).add(0, -high / 2, 0);
			Sfx.line(level(), a, a.add(0, high, 0), ParticleTypes.END_ROD, 0.5);
			Sfx.line(level(), b, b.add(0, high, 0), ParticleTypes.END_ROD, 0.5);
			Sfx.line(level(), a.add(0, high, 0), b.add(0, high, 0), ParticleTypes.END_ROD, 0.5);
		}

		@Override
		protected void dress() {
			hideBody(boss());
			BlockState leaf = Blk.of("warped_planks"), panel = Blk.of("stripped_warped_stem"), frame = Blk.of("dark_oak_planks"), iron = Blk.of("iron_block"), knob = Blk.of("waxed_oxidized_copper"),
				hole = Blk.of("black_concrete"), glow = Blk.of("shroomlight"), glass = Blk.of("yellow_stained_glass"), mat = Blk.of("brown_wool"), jamb = Blk.of("cc:jamb_timber");
			Body door = Body.on(boss())
				.block(mat, 0, 0.15, 0.5, 4.6f, 0.3f, 3.6f).block(glow, 0, 0.4, 1.0, 3.6f, 0.14f, 1.8f)
				.block(frame, -2.45, 4.4, 0, 0.9f, 8.8f, 1.4f).block(frame, 2.45, 4.4, 0, 0.9f, 8.8f, 1.4f).block(frame, 0, 8.95, 0, 5.8f, 0.9f, 1.4f)
				.block(leaf, 0, 4.3, 0.15, 4.0f, 8.4f, 0.7f)
				.block(panel, -0.95, 2.4, 0.55, 1.5f, 2.6f, 0.2f).block(panel, 0.95, 2.4, 0.55, 1.5f, 2.6f, 0.2f)
				.block(panel, -0.95, 6.2, 0.55, 1.5f, 2.6f, 0.2f).block(panel, 0.95, 6.2, 0.55, 1.5f, 2.6f, 0.2f)
				.block(hole, 0, 4.1, 0.58, 0.3f, 0.9f, 0.12f).block(hole, 0, 4.6, 0.58, 0.55f, 0.6f, 0.12f).block(glow, 0, 4.6, 0.64, 0.3f, 0.35f, 0.06f)
				.block(hole, 0, 3.3, 0.58, 1.9f, 0.3f, 0.12f).block(glow, 0, 3.3, 0.63, 1.5f, 0.1f, 0.05f)
				.block(knob, 1.6, 4.3, 0.75, 0.6f, 0.6f, 0.6f).block(iron, 1.6, 4.3, 0.5, 0.25f, 0.25f, 0.5f)
				.block(frame, 0, 9.6, 0, 5.2f, 0.5f, 1.2f).block(glass, 0, 10.2, 0, 4.2f, 0.9f, 0.7f).block(glass, 0, 10.9, 0, 3.0f, 0.7f, 0.7f).block(glass, 0, 11.5, 0, 1.6f, 0.6f, 0.7f)
				.block(glow, 0, 10.4, 0, 0.5f, 1.6f, 0.5f).block(frame, -1.6, 10.5, 0, 0.2f, 1.4f, 0.3f).block(frame, 1.6, 10.5, 0, 0.2f, 1.4f, 0.3f);
			for (int sign = -1; sign <= 1; sign += 2) {
				door.block(leaf, sign * 3.9, 5.4, 0.3, 0.5f, 5.8f, 2.4f).block(panel, sign * 4.0, 5.4, 0.3, 0.3f, 3.6f, 1.4f)
					.block(iron, sign * 3.3, 8.0, 0, 0.5f, 0.5f, 0.5f).block(iron, sign * 3.3, 3.0, 0, 0.5f, 0.5f, 0.5f)
					.block(leaf, sign * 6.0, 9.0, -2.0, 1.6f, 3.2f, 0.3f, 25f * sign).block(jamb, sign * 6.0, 9.0, -2.0, 0.8f, 1.2f, 0.34f, 25f * sign);
			}
			door.start();
			onCleanup(door::stop);
		}
	}
}
