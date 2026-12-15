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
import com.civilcraft.stats.Mana;
import com.civilcraft.stats.Vitals;
import com.civilcraft.stats.damage.Damage;
import com.civilcraft.stats.damage.Hit;
import com.civilcraft.world.copies.Acts;
import com.civilcraft.world.copies.Blk;
import com.civilcraft.world.copies.Copy;
import com.civilcraft.world.copies.CopyBoss;
import com.civilcraft.world.copies.Kit;
import com.civilcraft.world.protect.Protection;
import com.civilcraft.world.copies.land.Column;
import com.civilcraft.world.copies.land.Dresser;
import com.civilcraft.world.copies.land.Echo;
import com.civilcraft.world.copies.land.Ground;
import com.civilcraft.world.copies.land.Land;
import com.civilcraft.world.copies.land.Noise;
import com.civilcraft.vfx.Beam;
import com.civilcraft.vfx.Telegraph;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.network.protocol.game.ClientboundSetEntityMotionPacket;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

/**
 * Copy 12, Worn Through. Almost nothing of the original is left but the shape of its hills, and that is only a skin: a few blocks
 * of felt and turf with nothing under it. It has worn through in holes and torn in long rips. The last repair crew stitched the
 * rips shut with thread you can walk along, darned what holes they could and sewed patches of other places over the thin parts,
 * until the thread ran out.
 */
public final class WornThrough extends Copy {
	private static final String[] PATCHES = {"threadbare", "sandcloth", "frostcloth", "mosscloth", "embercloth"};
	private static final Map<UUID, Safe> SAFE = new HashMap<>();
	private static final Map<UUID, Long> CAUGHT = new HashMap<>();
	private static final Map<UUID, Long> THIMBLE = new HashMap<>();
	private static final Map<UUID, Long> TIED = new HashMap<>();
	private static final Map<UUID, Deque<Vec3>> TRAIL = new HashMap<>();
	private static MobType ragdoll;
	private static MobType unpicker;
	private static MobType body;

	/** Where somebody last stood on something, and in which world. */
	private record Safe(Object world, Vec3 at) {
	}

	public WornThrough() {
		super("12", "Worn Through", 4, 0xC04A5A);
	}

	@Override
	public String arrival() {
		return "Mind where you put your feet. There is nothing under them.";
	}

	@Override
	public List<String> biomes() {
		return List.of(PATCHES);
	}

	@Override
	public List<String> rock() {
		return List.of("cc:worn_felt", "stone");
	}

	@Override
	public String bossPlace() {
		return "worn_cutting_floor";
	}

	@Override
	public Land land(long seed, Ground original) {
		return new Cloth(seed, original);
	}

	/**
	 * A skin of ground five to fourteen blocks thick laid over the original's hills, pulled up to twice their height and rucked into
	 * folds. Under it lumps of stone hang down where it sags, and under those there is nothing at all. Long rips run through it and
	 * round holes are worn in it; their edges droop and fray. The rips are crossed by stitches of thread a block wide, the holes are
	 * darned with a lattice or left open and square patches of four other kinds of ground are sewn over it with a running stitch.
	 */
	private static final class Cloth extends Echo {
		private final BlockState felt = b("cc:worn_felt"), thread = b("cc:seam_thread"), lint = b("cc:lint"), stone = b("stone"), grass = b("grass_block"), dirt = b("dirt"), coarse = b("coarse_dirt"),
			sand = b("sand"), sandstone = b("sandstone"), snow = b("snow_block"), ice = b("packed_ice"), moss = b("moss_block"), mud = b("mud"), nylium = b("crimson_nylium"), rack = b("netherrack"),
			wart = b("nether_wart_block"), log = b("oak_log[axis=y]"), leaves = b("oak_leaves[persistent=true]"), azalea = b("azalea_leaves[persistent=true]"), birch = b("birch_leaves[persistent=true]"),
			needle = b("iron_block"), air = b("air"), tuft = b("short_grass"), dead = b("dead_bush"), cactus = b("cactus"), layer = b("snow[layers=2]"), spruce = b("spruce_log[axis=y]"),
			spruceLeaves = b("spruce_leaves[persistent=true]"), carpet = b("moss_carpet"), fungus = b("crimson_fungus"), roots = b("crimson_roots"), shroom = b("shroomlight"), wool = b("white_wool");
		private final BlockState[] buttons = {b("red_concrete"), b("blue_concrete"), b("yellow_concrete"), b("black_concrete"), b("white_concrete")};

		Cloth(long seed, Ground original) {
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

		/** Everything a column needs to know about the cloth over it. */
		private final class Here {
			final int kind;
			final double inside;
			final double whole;
			final int top;
			final int bottom;
			final int under;
			final boolean torn;
			final boolean stitch;

			Here(int x, int z) {
				Noise.Cell cell = Noise.cell(seed ^ 80, x, z, 150);
				int k = 0;
				double in = -1;
				if (cell.roll(1) < 0.42) {
					double a = 22 + cell.roll(2) * 28, b = 22 + cell.roll(3) * 28;
					double edge = Math.min(a - Math.abs(x - cell.x()), b - Math.abs(z - cell.z()));
					if (edge > 0) {
						k = 1 + (int) (cell.roll(4) * 4);
						in = edge;
					}
				}
				kind = k;
				inside = in;
				int base = smooth(x, z);
				double h = 96 + (base - 63) * 2.0;
				if (h < 84) {
					h = 84 - (84 - h) * 0.35;
				}
				h += 28 * Math.pow(Noise.ridge(seed ^ 61, x, z, 210), 2) + 9 * Noise.layers(seed ^ 62, x, z, 90, 2) + (k > 0 ? 2 : 0);
				whole = h;
				double rip = Noise.ridge(seed ^ 70, x, z, 320), hole = Noise.at(seed ^ 71, x, z, 80);
				torn = rip > 0.955 || hole > 0.6;
				double droop = Math.max(Math.max(0, (rip - 0.88) / 0.075), Math.max(0, (hole - 0.5) / 0.1));
				droop = Math.min(1, droop);
				top = (int) Math.round(h - 9 * droop * droop);
				double thick = (5 + 8 * (0.5 + 0.5 * Noise.at(seed ^ 63, x, z, 60))) * (1 - 0.6 * droop);
				double sag = 34 * Math.pow(Math.max(0, Noise.at(seed ^ 64, x, z, 120)), 2) * (1 - droop);
				bottom = (int) Math.round(top - thick - sag);
				under = (int) Math.round(top - thick);
				boolean line = false;
				if (rip > 0.88) {
					// Stitches cross the rip, so they run across whichever way it goes.
					double alongX = Math.abs(Noise.ridge(seed ^ 70, x + 4, z, 320) - Noise.ridge(seed ^ 70, x - 4, z, 320));
					double alongZ = Math.abs(Noise.ridge(seed ^ 70, x, z + 4, 320) - Noise.ridge(seed ^ 70, x, z - 4, 320));
					line = alongX > alongZ ? Math.floorMod(z, 6) == 0 : Math.floorMod(x, 6) == 0;
				}
				if (!line && hole > 0.5 && Noise.at(seed ^ 72, x, z, 300) > 0.15) {
					// This hole was darned before the thread ran out.
					line = Math.floorMod(x, 3) == 0 || Math.floorMod(z, 3) == 0;
				}
				stitch = line;
			}

			int thread() {
				return (int) Math.round(whole) - 1;
			}
		}

		@Override
		protected int reshape(int x, int z, int base) {
			return surface(x, z);
		}

		@Override
		public int surface(int x, int z) {
			Here h = new Here(x, z);
			if (h.torn) {
				return h.stitch ? h.thread() : -65;
			}
			return h.stitch ? Math.max(h.top, h.thread()) : h.top;
		}

		@Override
		public int biome(int x, int z) {
			Noise.Cell cell = Noise.cell(seed ^ 80, x, z, 150);
			if (cell.roll(1) < 0.42) {
				double a = 22 + cell.roll(2) * 28, b = 22 + cell.roll(3) * 28;
				if (Math.abs(x - cell.x()) < a && Math.abs(z - cell.z()) < b) {
					return 1 + (int) (cell.roll(4) * 4);
				}
			}
			return 0;
		}

		@Override
		public void column(Column c) {
			Here h = new Here(c.x, c.z);
			if (h.stitch) {
				c.set(h.thread(), thread);
			}
			if (h.torn) {
				return;
			}
			int top = h.top;
			c.fill(h.bottom, top, felt);
			if (h.under - h.bottom > 3) {
				// Where it sags, a lump of stone hangs in it.
				c.fill(h.bottom + 1, h.under - 1, stone);
			}
			c.set(h.bottom, lint);
			if (Noise.at(seed ^ 65, c.x, c.z, 4) > 0.35) {
				c.set(h.bottom - 1, lint);
			}
			// The weave shows in the felt: every fourth course is a thread running through it.
			for (int y = h.bottom + 2; y < top - 3; y++) {
				if (Math.floorMod(y + (Math.floorMod(c.x, 8) < 4 ? 0 : 2), 4) == 0 && Noise.at(seed ^ 66, c.x, y, 30) > 0.25) {
					c.set(y, thread);
				}
			}
			switch (h.kind) {
				case 1 -> {
					c.fill(top - 3, top - 1, sandstone);
					c.set(top, sand);
				}
				case 2 -> {
					c.fill(top - 2, top - 1, ice);
					c.set(top, snow);
				}
				case 3 -> {
					c.fill(top - 2, top - 1, mud);
					c.set(top, moss);
				}
				case 4 -> {
					c.fill(top - 3, top - 1, rack);
					c.set(top, Noise.at(seed ^ 67, c.x, c.z, 20) > 0.4 ? wart : nylium);
				}
				default -> {
					c.fill(top - 2, top - 1, dirt);
					double worn = Noise.at(seed ^ 68, c.x, c.z, 40);
					c.set(top, worn > 0.45 ? felt : worn > 0.3 ? coarse : grass);
				}
			}
			if (h.kind > 0 && h.inside < 1.6 && Math.floorMod(c.x + c.z, 4) < 2) {
				// The running stitch that holds the patch on.
				c.set(top, thread);
			} else if (h.top < h.whole - 5) {
				c.set(top, lint);
			}
			if (h.stitch && h.thread() <= top) {
				c.set(top, thread);
			}
		}

		@Override
		public void dress(Dresser d) {
			d.scatter(0.9, 0, (x, y, z) -> {
				if (d.get(x, y - 1, z).getBlock() != grass.getBlock()) {
					return;
				}
				int roll = d.random.nextInt(12);
				if (roll < 6) {
					d.patch(x, y, z, 3, 8, tuft);
				} else if (roll < 8) {
					// A tree mended with somebody else's leaves.
					int trunk = d.range(4, 6);
					d.post(x, y - 1, z, trunk + 1, log);
					d.blob(x - 1, y + trunk, z, 2.2, 1.8, 2.2, 0.3, true, leaves);
					d.blob(x + 1, y + trunk + 1, z + 1, 1.8, 1.4, 1.8, 0.3, true, d.random.nextBoolean() ? azalea : birch);
				} else if (roll < 10) {
					// A button the size of a pond, sewn on with a cross.
					BlockState colour = buttons[d.random.nextInt(buttons.length)];
					double r = d.range(2.6, 4.2);
					d.disc(x, y, z, r, false, colour);
					for (int dx = -1; dx <= 1; dx += 2) {
						for (int dz = -1; dz <= 1; dz += 2) {
							d.set(x + dx, y, z + dz, air);
						}
					}
					d.beam(x - 1, y + 1, z - 1, x + 1, y + 1, z + 1, 0.4, 0.4, thread);
					d.beam(x - 1, y + 1, z + 1, x + 1, y + 1, z - 1, 0.4, 0.4, thread);
				} else {
					// A loose end lying where it was dropped.
					double a = d.random.nextDouble() * Math.PI * 2;
					d.beam(x, y, z, x + Math.cos(a) * 9, y, z + Math.sin(a) * 9, 0.5, 0.5, thread);
				}
			});
			d.scatter(0.03, -1, (x, y, z) -> {
				// A needle left standing in the cloth, with its thread still on.
				int tall = d.range(26, 40);
				double lx = d.range(-4.0, 4.0), lz = d.range(-4.0, 4.0);
				d.beam(x, y - 4, z, x + lx, y + tall, z + lz, 1.4, 0.5, needle);
				double ex = x + lx * 0.85, ey = y + tall * 0.85, ez = z + lz * 0.85;
				d.set((int) Math.round(ex), (int) Math.round(ey), (int) Math.round(ez), air);
				d.set((int) Math.round(ex), (int) Math.round(ey) + 1, (int) Math.round(ez), air);
				d.beam(ex, ey, ez, x - lx * 2, y, z - lz * 2, 0.45, 0.45, thread);
			});
			// Loose threads and lint hang off every torn edge.
			d.scatter(4, -1, (x, y, z) -> {
				for (int[] side : new int[][] {{1, 0}, {-1, 0}, {0, 1}, {0, -1}}) {
					if (d.get(x + side[0], y - 1, z + side[1]).isAir() && d.get(x + side[0], y - 3, z + side[1]).isAir()) {
						d.hang(x + side[0], y - 1, z + side[1], d.range(3, 11), d.random.nextInt(3) == 0 ? wool : thread);
						return;
					}
				}
			});
			d.scatter(0.6, 1, (x, y, z) -> d.patch(x, y, z, 3, 4, d.random.nextInt(3) == 0 ? cactus : dead));
			d.scatter(0.7, 2, (x, y, z) -> {
				if (d.random.nextInt(3) == 0) {
					d.conifer(x, y, z, d.range(5, 8), 1.8, spruce, spruceLeaves);
				}
				d.patch(x, y, z, 3, 8, layer);
			});
			d.scatter(0.8, 3, (x, y, z) -> {
				if (d.random.nextBoolean()) {
					d.blob(x, y, z, 1.8, 1.4, 1.8, 0.3, true, azalea);
				}
				d.patch(x, y, z, 3, 8, carpet);
			});
			d.scatter(0.8, 4, (x, y, z) -> {
				if (d.random.nextInt(4) == 0) {
					d.blob(x, y, z, 1.2, 1.0, 1.2, 0.3, false, shroom);
				}
				d.patch(x, y, z, 3, 6, d.random.nextBoolean() ? fungus : roots);
			});
		}
	}

	@Override
	protected void content(Kit kit) {
		Acts act = kit.acts();
		kit.block("worn_felt", "Worn Felt", 1.0, 0, "The ground here. Hold it up to the light and you can see through it.");
		kit.block("seam_thread", "Seam Thread", 0.8, 0, "Strong enough to walk on. There is not much of it left.");
		kit.block("lint", "Lint", 0.3, 0, "What the world sheds. It comes off on your boots.");
		kit.ore("threadiron", "Threadiron", 0, 40, 230, 0, Items.IRON_NUGGET, "Iron drawn out so fine it can be sewn with.");
		kit.ore("patchstone", "Patchstone", 1, 40, 210, 0, Items.FLINT, "Every piece is a different stone, joined to the next one with a seam.");
		kit.ore("needlelight", "Needlelight", 2, 30, 180, 7, Items.GLOWSTONE_DUST, "A sliver of light with an eye in one end.");
		kit.ore("frayed_gold", "Frayed Gold", 3, 20, 150, 2, Items.GOLD_NUGGET, "Gold that has come undone at the edges.");
		kit.part("pattern_piece", "Pattern Piece", Items.PAPER, "The paper pattern of this world, cut out and pinned. Most of it is missing.");

		kit.armour("patchwork", "Patchwork", new String[] {"Pin Collar", "Patchwork Robe", "Patched Skirts", "Darned Slippers"}, 0x8A5A8A, 0.95,
				"Sewn from whatever the crew could cut off something else.", INTELLIGENCE, 45, HEALTH, 30)
			.two("Mended. +30 Health and +40 Intelligence.", HEALTH, 30, INTELLIGENCE, 40)
			.four("Stitched In: when you fall through the cloth a thread catches you and draws you back to where you last stood, once every thirty seconds.", DEFENSE, 35)
			.always(player -> {
				long now = Tasks.tick();
				if (player.onGround()) {
					SAFE.put(player.getUUID(), new Safe(player.level().dimension(), player.position()));
					return;
				}
				Safe last = SAFE.get(player.getUUID());
				Vec3 safe = last == null || !last.world().equals(player.level().dimension()) ? null : last.at();
				if (safe != null && player.getY() < safe.y - 24 && now - CAUGHT.getOrDefault(player.getUUID(), -9999L) > 600) {
					CAUGHT.put(player.getUUID(), now);
					Beam.fire(player.level(), player.position(), safe, new Beam.Options(0xC04A5A, 0.15f, 10, true));
					player.teleportTo(safe.x, safe.y + 0.5, safe.z);
					player.resetFallDistance();
					Acts.sound(player, "entity.fishing_bobber.retrieve", 1, 0.6);
				}
			}).winged().make();

		kit.gear("last_needle", "The Last Needle", ItemKind.SPEAR, true, "The crew had one needle left at the end. This is it, and it is still threaded.",
			List.of(Kit.click("Thread the Needle", 55, 7, "Goes through everything in a line fourteen blocks long and draws them all up together on the thread.", player -> {
				List<LivingEntity> hit = act.lance(player, 0xC04A5A, 14, 1.2, 230);
				if (hit.size() > 1) {
					Vec3 middle = Vec3.ZERO;
					for (LivingEntity each : hit) {
						middle = middle.add(each.position());
					}
					Vec3 knot = middle.scale(1.0 / hit.size());
					hit.stream().filter(each -> !Gear.resistsControl(each)).forEach(each -> {
						each.setDeltaMovement(knot.subtract(each.position()).scale(0.25).add(0, 0.25, 0));
						each.needsSync = true;
					});
				}
				Acts.sound(player, "entity.fishing_bobber.throw", 1, 0.7);
			})), DAMAGE, 182, STRENGTH, 82, SPEED, 12, CRIT_DAMAGE, 40);
		kit.gear("seam_ripper", "Seam Ripper", ItemKind.DAGGER, false, "Made for undoing. It is better at it than anything here was at doing.",
			List.of(Kit.onHit("Down the Back Seam", 0.4, "A hit from behind goes along the back seam and opens it: a second cut, much deeper.", (player, target) -> {
				if (com.civilcraft.slayer.Kit.flat(player.getLookAngle()).dot(com.civilcraft.slayer.Kit.flat(target.getLookAngle())) > 0.5) {
					act.strike(player, target, 250);
					Acts.sound(player, "entity.sheep.shear", 1, 1.3);
				}
			})), DAMAGE, 116, STRENGTH, 60, CRIT_CHANCE, 20, SPEED, 10);
		kit.gear("thimble_mace", "Thimble", ItemKind.MACE, false, "A thimble for a hand the size of a house. The dents in it are the size of you.",
			List.of(Kit.click("Thimble On", 40, 10, "For four seconds blows come off you as off a thimble, and the first thing you hit in that time is struck as hard again.", player -> {
				THIMBLE.put(player.getUUID(), (long) Tasks.tick() + 80);
				Acts.effect(player, MobEffects.RESISTANCE, 4, 3);
				Acts.sound(player, "block.anvil.place", 0.6, 1.6);
			}), Kit.onHit("Pressed Home", 0, "The hit that ends Thimble On.", (player, target) -> {
				Long until = THIMBLE.get(player.getUUID());
				if (until != null && Tasks.tick() <= until) {
					THIMBLE.remove(player.getUUID());
					act.strike(player, target, 330);
					Acts.sound(player, "block.anvil.land", 0.8, 1.2);
				}
			})), DAMAGE, 248, STRENGTH, 100, DEFENSE, 30);
		kit.gear("pinking_shears", "Pinking Shears", ItemKind.AXE, false, "Cuts a zigzag edge so nothing frays. Nothing it cuts stops bleeding either.",
			List.of(Kit.onHit("Pinked", 3, "What you cut bleeds: three more cuts, one a second.", (player, target) -> {
				for (int i = 1; i <= 3; i++) {
					Tasks.later(i * 20, () -> {
						if (target.isAlive() && player.isAlive()) {
							act.strike(player, target, 75);
							Acts.sound(target, "entity.sheep.shear", 0.5, 0.8);
						}
					});
				}
			})), DAMAGE, 236, STRENGTH, 96);
		kit.gear("spool_staff", "Spool Staff", ItemKind.STAFF, false, "The spool is empty. What came off it is still going round.",
			List.of(Kit.click("Unwind", 70, 8, "A thread comes off the spool and swings round you for two seconds, cutting everything it passes.", player -> {
				ServerLevel level = player.level();
				Map<LivingEntity, Integer> last = new HashMap<>();
				double[] angle = {Math.atan2(player.getLookAngle().z, player.getLookAngle().x)};
				int[] age = {0};
				Tasks.Handle spin = Tasks.every(2, () -> {
					if (!player.isAlive() || player.level() != level) {
						return;
					}
					age[0] += 2;
					angle[0] += 0.32;
					Vec3 from = player.position().add(0, 1, 0), to = from.add(Math.cos(angle[0]) * 8, 0, Math.sin(angle[0]) * 8);
					Beam.fire(level, from, to, new Beam.Options(0xC04A5A, 0.08f, 3, false));
					for (LivingEntity each : Gear.along(player, from, to, 0.9)) {
						if (age[0] - last.getOrDefault(each, -99) >= 10) {
							last.put(each, age[0]);
							act.strike(player, each, 95);
						}
					}
				});
				Tasks.later(40, spin::cancel);
				Acts.sound(player, "entity.fishing_bobber.throw", 1, 1.4);
			})), DAMAGE, 86, INTELLIGENCE, 218);

		kit.tool(ItemKind.PICKAXE, "unpicking_pick", "Unpicking Pick", "It takes things apart one stitch at a time. Rock has stitches here.", null, INTELLIGENCE, 25);
		kit.tool(ItemKind.TOOL_AXE, "bias_axe", "Bias Axe", "It only cuts across the grain. There is no other way to cut here.", null, STRENGTH, 12);
		kit.tool(ItemKind.SHOVEL, "lint_scoop", "Lint Scoop", "For clearing the fluff out of the bottom of the world.", null, SPEED, 6);
		kit.tool(ItemKind.HOE, "hemming_hoe", "Hemming Hoe", "Turns the ground over at the edge so it does not fray.", null, HEALTH, 25);
		kit.tool(ItemKind.FISHING_ROD, "spool_rod", "Spool Rod", "Cast it down through a hole. What bites is underneath everything.", null, INTELLIGENCE, 20);

		kit.charm("loose_thread", "Loose Thread", Items.STRING, "It comes off your sleeve however much of it you pull.",
			"It trails behind you. Enemies who cross the last ten steps of it are tangled and slowed.", player -> {
				Deque<Vec3> trail = TRAIL.computeIfAbsent(player.getUUID(), key -> new ArrayDeque<>());
				trail.addFirst(player.position());
				while (trail.size() > 10) {
					trail.removeLast();
				}
				for (Vec3 at : trail) {
					Gear.nearby(player.level(), at, 1.3, Gear.enemies(player)).forEach(each -> Acts.effect(each, MobEffects.SLOWNESS, 1.5, 3));
				}
			}, SPEED, 10, INTELLIGENCE, 40);
		kit.charm("lucky_pin", "Lucky Pin", Items.IRON_NUGGET, "Found in the floor of the tent, point up, the hard way.",
			"Once a second the nearest enemy within five blocks is pricked.", player -> {
				LivingEntity near = Gear.nearestEnemy(player, player.position(), 5);
				if (near != null) {
					act.strike(player, near, 80);
				}
			}, CRIT_CHANCE, 6, STRENGTH, 20);
		kit.food("pin_money_bun", "Pin Money Bun", Items.BREAD, "Bought with the money they kept for pins. They had no pins left to buy.", "Eat",
			"+15 Crit Chance and +35 Crit Damage for 20 seconds.", 25, player -> act.buff(player, "pin_money_bun", 20, CRIT_CHANCE, 15, CRIT_DAMAGE, 35), "minecraft:wheat", 3);
		kit.food("spool_soup", "Spool Soup", Items.MUSHROOM_STEW, "Long noodles, wound on a spool so they would keep.", "Drink",
			"Heals 20% of your health and gives back 30% of your mana.", 25, player -> {
				Acts.heal(player, 0.2);
				Mana.restore(player, Mana.max(player) * 0.3);
			}, "minecraft:brown_mushroom", 2, "minecraft:bowl", 1);
		kit.odd("last_reel", "Last Reel", Items.STRING, "The last of the thread. There is enough for one more bridge, then one more, then one more.",
			Kit.click("Sew a Bridge", 0, 40, "Sews a thread you can walk on from your feet to where you are looking, up to twenty blocks. It comes undone after thirty seconds.", player -> {
				ServerLevel level = player.level();
				Vec3 from = player.position().add(0, -0.5, 0), to = Acts.aim(player, 20).add(0, -0.5, 0);
				BlockState stitch = Blk.of("cc:seam_thread");
				List<BlockPos> laid = new ArrayList<>();
				int steps = (int) Math.ceil(from.distanceTo(to) * 2);
				for (int i = 0; i <= steps; i++) {
					BlockPos at = BlockPos.containing(from.lerp(to, i / (double) Math.max(1, steps)));
					if (level.getBlockState(at).isAir() && !laid.contains(at) && Protection.allow(player, Protection.Action.PLACE, at)) {
						level.setBlockAndUpdate(at, stitch);
						laid.add(at);
					}
				}
				Tasks.later(600, () -> laid.forEach(at -> {
					if (level.getBlockState(at).getBlock() == stitch.getBlock()) {
						level.setBlockAndUpdate(at, Blk.of("air"));
					}
				}));
				Acts.sound(player, "entity.fishing_bobber.throw", 1, 0.5);
			}));

		creatures(kit);
		site("worn_repair_tent", "The Repair Crew's Tent", 4, "worn_ragdoll", "worn_ragdoll", "worn_unpicker");
		site("worn_spool_yard", "The Spool Yard", 3, "worn_unpicker", "worn_unpicker", "worn_ragdoll");
		site("worn_thimble_house", "The Thimble House", 3, "worn_ragdoll", "worn_unpicker");
		kit.loot("worn_repair_tent", Loot.drop("minecraft:string", 4, 12, 0.8), Loot.drop("spool_soup", 1, 2, 0.6), Loot.drop("crew_tag", 1, 1, 0.08), Loot.rare("last_reel", 0.01));
		kit.loot("worn_spool_yard", Loot.drop("minecraft:white_wool", 4, 10, 0.6), Loot.drop("minecraft:iron_ingot", 3, 9, 0.6), Loot.rare("loose_thread", 0.02));
		kit.loot("worn_thimble_house", Loot.drop("pin_money_bun", 1, 3, 0.7), Loot.drop("division_scrap", 1, 3, 0.4), Loot.rare("lucky_pin", 0.02));
		kit.loot("worn_cutting_floor", Loot.drop("minecraft:gold_ingot", 4, 12, 0.6), Loot.drop("spool_soup", 2, 4, 0.8));
	}

	private void creatures(Kit kit) {
		ragdoll = kit.creature(MobType.define("worn_ragdoll", EntityTypes.ZOMBIE).name("Ragdoll").hp(28).speed(1.15).every(10, mob -> {
			// Once, when it is nearly done for, it stuffs itself back up with lint.
			if (!mob.entityTags().contains("worn_restuffed") && Vitals.hp(mob) < Vitals.maxHp(mob) * 0.3) {
				mob.addTag("worn_restuffed");
				Damage.heal(mob, Vitals.maxHp(mob) * 0.5);
				Acts.ring((ServerLevel) mob.level(), mob.position(), Blk.of("white_wool"), 8, 0.9, 0.3f, 30);
				Acts.sound(mob, "block.wool.place", 1, 0.7);
			}
		}), Look.suit("worn_ragdoll").withHead());
		unpicker = kit.creature(MobType.define("worn_unpicker", EntityTypes.SKELETON).name("Unpicker").hp(22).equip(EquipmentSlot.MAINHAND, "minecraft:bow").every(100, mob -> {
			// It pulls out the stitch you are standing on.
			if (mob.getTarget() instanceof ServerPlayer player && player.distanceToSqr(mob) < 400) {
				BlockPos under = player.blockPosition().below();
				if (mob.level().getBlockState(under).getBlock() == Blk.of("cc:seam_thread").getBlock()) {
					mob.level().setBlockAndUpdate(under, Blk.of("air"));
					Acts.sound(player, "entity.sheep.shear", 1, 0.7);
				}
			}
		}), Look.suit("worn_unpicker").withHead());
		MobType baster = kit.creature(MobType.define("worn_baster", EntityTypes.WITHER_SKELETON).name("The Baster").hp(42).scale(1.15).equip(EquipmentSlot.MAINHAND, "minecraft:shears").every(20, mob -> {
			// It tacks you to itself with a long loose stitch, and will not let you get further than the thread.
			if (!(mob.getTarget() instanceof ServerPlayer player) || player.distanceToSqr(mob) > 900) {
				return;
			}
			long now = Tasks.tick(), until = TIED.getOrDefault(mob.getUUID(), -1L);
			if (now > until + 100 && player.distanceToSqr(mob) < 100) {
				TIED.put(mob.getUUID(), now + 100);
				Acts.sound(mob, "entity.fishing_bobber.throw", 1, 0.5);
			} else if (now <= until) {
				Beam.fire((ServerLevel) mob.level(), mob.getEyePosition(), player.getEyePosition(), new Beam.Options(0xE8D8C8, 0.06f, 20, false));
				if (player.distanceToSqr(mob) > 64) {
					Vec3 back = mob.position().subtract(player.position()).normalize().scale(0.9);
					player.setDeltaMovement(back.x, 0.3, back.z);
					player.connection.send(new ClientboundSetEntityMotionPacket(player));
				}
			}
		}), Look.suit("worn_baster").withHead());
		local(ragdoll, 6);
		local(unpicker, 4);
		hunter(baster);
		body = kit.creature(CopyBoss.body("worn_seamstress", "The Seamstress", EntityTypes.WITHER_SKELETON, 2.0), null);
	}

	@Override
	public CopyBoss boss(ServerLevel level, Vec3 centre, int participants) {
		return new Seamstress(this, level, centre, participants);
	}

	/** The cloth creaks underfoot, and now and then something tears a long way off. */
	@Override
	public void breathe(ServerPlayer player, ServerLevel level) {
		if (level.getRandom().nextInt(12) == 0) {
			Vec3 off = player.position().add(level.getRandom().nextGaussian() * 20, -4, level.getRandom().nextGaussian() * 20);
			Acts.sound(level, off, level.getRandom().nextBoolean() ? "block.wool.break" : "entity.sheep.shear", 0.6, 0.5);
		}
	}

	/**
	 * The Seamstress. She sews a zigzag through the floor, closes her shears on whoever is between the blades, scatters pins, tacks
	 * people to her and in the end pulls a thread through the room so that everyone in it is gathered up on one line, and then cuts
	 * along it.
	 */
	private static final class Seamstress extends CopyBoss {
		private static final int RED = 0xC04A5A;

		Seamstress(Copy copy, ServerLevel level, Vec3 centre, int participants) {
			super(copy, body, level, centre, participants, rare("lucky_pin", 0.08), rare("last_reel", 0.04));
			basicAttack(pct(11), 1.6);
			move(lanes("Running Stitch", RED, 2, 22, target -> {
				Vec3 way = com.civilcraft.slayer.Kit.flat(target.position().subtract(boss().position())), side = new Vec3(-way.z, 0, way.x);
				if (way.lengthSqr() < 0.01) {
					way = new Vec3(1, 0, 0);
					side = new Vec3(0, 0, 1);
				}
				List<Vec3> ends = new ArrayList<>();
				Vec3 start = target.position().subtract(way.scale(12));
				for (int i = 0; i < 6; i++) {
					Vec3 a = start.add(way.scale(i * 4)).add(side.scale(i % 2 == 0 ? -4 : 4)), b = start.add(way.scale(i * 4 + 4)).add(side.scale(i % 2 == 0 ? 4 : -4));
					ends.add(a);
					ends.add(b);
				}
				return ends;
			}), 1.4, 9);
			move(shears(), 1.5, 11);
			move(circles("Pins", 0xD8D8E0, 1.4, 18, Blk.of("end_rod"), target -> {
				List<Vec3> spots = new ArrayList<>();
				for (Vec3 each : everyone()) {
					spots.addAll(round(each, 5, 3.6, boss().getRandom().nextDouble() * 6));
					spots.add(each);
				}
				return spots;
			}), 1.2, 10);
			move(Moves.tether("Tack", 20, pct(12), 0.9), 1.3, 13);
			move(Moves.pool("Spilled Dye", 4, 6, pct(5)), 1.0, 15);
			move(gather().fromPhase(2), 1.6, 14);
			phase(0.6, () -> {
				say("&7She calls for more stuffing. The dolls come.");
				call(ragdoll, 3, 9);
			});
			phase(0.3, () -> {
				say("&cShe has started unpicking the room.");
				call(unpicker, 2, 9);
			});
		}

		/** The blades open either side of whoever she faces and close: first the two edges, then down the middle. */
		private Move shears() {
			return Move.of("Cut Along the Line", (fight, target, windup) -> {
				Vec3 at = boss().position(), way = com.civilcraft.slayer.Kit.flat(target.position().subtract(at));
				if (way.lengthSqr() < 0.01) {
					way = new Vec3(1, 0, 0);
				}
				for (double turn : new double[] {-0.5, 0.5}) {
					Vec3 end = at.add(com.civilcraft.slayer.Kit.rotate(way, turn).scale(22));
					Telegraph mark = Telegraph.line(level(), at, end, 2.4, windup, 0xD8D8E0);
					fight.mark(mark, () -> fight.hit(mark, pct(24), 0.6, at));
				}
				Vec3 end = at.add(way.scale(24));
				fight.after(12, () -> {
					Telegraph mark = Telegraph.line(level(), at, end, 3, Math.max(16, windup), RED);
					fight.mark(mark, () -> {
						fight.hit(mark, pct(28), 0.4, at);
						Acts.sound(level(), at, "entity.sheep.shear", 2, 0.5);
					});
				});
			});
		}

		/** A thread is pulled through the room. Everyone is gathered up on its line, and then she cuts along it. */
		private Move gather() {
			return Move.of("Gather", (fight, target, windup) -> {
				double a = boss().getRandom().nextDouble() * Math.PI;
				Vec3 along = new Vec3(Math.cos(a), 0, Math.sin(a)), from = centre().subtract(along.scale(22)), to = centre().add(along.scale(22));
				Beam.fire(level(), from.add(0, 1, 0), to.add(0, 1, 0), new Beam.Options(RED, 0.15f, 20, true));
				for (ServerPlayer player : present()) {
					Vec3 off = player.position().subtract(centre());
					Vec3 onLine = centre().add(along.scale(off.dot(along)));
					Vec3 pull = onLine.subtract(player.position()).scale(0.3);
					player.setDeltaMovement(pull.x, 0.35, pull.z);
					player.connection.send(new ClientboundSetEntityMotionPacket(player));
				}
				fight.after(14, () -> {
					Telegraph mark = Telegraph.line(level(), from, to, 3.2, Math.max(18, windup), RED);
					fight.mark(mark, () -> fight.hit(mark, pct(32), 0.8, centre()));
				});
			});
		}

		@Override
		protected void dress() {
			hideBody(boss());
			BlockState form = Blk.of("white_wool"), pole = Blk.of("dark_oak_planks"), cushion = Blk.of("red_wool"), steel = Blk.of("iron_block"), skirt = Blk.of("magenta_wool");
			Body worn = Body.on(boss())
				.block(pole, 0, 0.1, 0, 1.8f, 0.2f, 1.8f).block(pole, 0, 1.0, 0, 0.25f, 1.8f, 0.25f)
				.block(skirt, 0, 2.2, 0, 1.8f, 0.9f, 1.4f).block(Blk.of("light_blue_wool"), 0, 2.2, 0.72, 0.9f, 0.7f, 0.04f)
				.block(form, 0, 2.9, 0, 1.0f, 0.5f, 0.8f).block(form, 0, 3.6, 0, 1.4f, 0.9f, 0.95f).block(Blk.of("yellow_wool"), 0, 3.4, 0.5, 0.4f, 0.4f, 0.04f)
				.block(cushion, 0, 4.5, 0, 0.9f, 0.6f, 0.9f).block(steel, 0.2, 5.0, 0.1, 0.06f, 0.6f, 0.06f).block(steel, -0.25, 5.0, -0.1, 0.06f, 0.55f, 0.06f).block(steel, 0, 5.05, 0.3, 0.06f, 0.6f, 0.06f)
				.block(Blk.of("lime_wool"), 0.2, 5.3, 0.1, 0.16f, 0.16f, 0.16f).block(Blk.of("blue_wool"), -0.25, 5.3, -0.1, 0.16f, 0.16f, 0.16f)
				.block(steel, 1.2, 3.4, 0.4, 0.2f, 0.2f, 2.4f).block(steel, -1.2, 3.4, 0.4, 0.2f, 0.2f, 2.4f).block(Blk.of("black_concrete"), 1.2, 3.4, -0.9, 0.5f, 0.5f, 0.3f)
				.block(Blk.of("black_concrete"), -1.2, 3.4, -0.9, 0.5f, 0.5f, 0.3f).block(Blk.of("cc:seam_thread"), 0.8, 1.8, 0.75, 0.08f, 2.0f, 0.08f);
			worn.start();
			onCleanup(worn::stop);
		}
	}
}
