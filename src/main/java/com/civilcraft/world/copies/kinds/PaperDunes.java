package com.civilcraft.world.copies.kinds;

import static com.civilcraft.stats.Stat.*;

import com.civilcraft.core.Tasks;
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
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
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
 * Copy 35, Paper Dunes. A records office that was moved out here so nobody would read it. Shredded reports have drifted into dunes
 * with every strip running the same way, the shelving was never taken down and stands as canyons laid out on a grid of aisles, the
 * redaction bars have grown into long black walls on a flat of lined paper with ink wells and stamp prints pressed into it, and
 * where the carbon copies were left the hills come in threes, each one fainter and a little further along. Now and then something
 * is stamped: a circle marks the ground near you and whoever is still in it is received, which is slow.
 */
public final class PaperDunes extends Copy {
	private static final String[] PARTS = {"shred_dunes", "shelf_canyons", "redaction_flats", "carbon_copies"};
	private static final int STAMP = 0xB8322E;
	private static final int INK = 0x1A1A24;
	private static final int BLUE = 0x4A62C8;
	private static final int PALE = 0x9CB0F0;
	private static final int PAPER = 0xEADFC0;
	private static final Map<UUID, Vec3> STILL = new HashMap<>();
	private static final Map<LivingEntity, Long> STAPLED = new HashMap<>();
	private static MobType clerk;
	private static MobType redactor;
	private static MobType body;

	public PaperDunes() {
		super("35", "Paper Dunes", -33, 0xD8CFB4);
	}

	@Override
	public String arrival() {
		return "Reading: faint. The paper is moving and nobody is holding it.";
	}

	@Override
	public List<String> biomes() {
		return List.of(PARTS);
	}

	@Override
	public List<String> rock() {
		return List.of("cc:file_stack", "cc:black_bar", "cc:carbon_sheet", "cc:shred_drift");
	}

	@Override
	public String bossPlace() {
		return "paper_dunes_wrong_drawer";
	}

	@Override
	public Land land(long seed, Ground original) {
		return new Stacks(seed);
	}

	/** Loose pages go by on a draught and now and then a stamp comes down near somebody. Anyone still under it is received. */
	@Override
	public void breathe(ServerPlayer player, ServerLevel level) {
		Vec3 at = player.position();
		var random = level.getRandom();
		Sfx.burst(level, at.add(random.nextGaussian() * 7, 1 + random.nextInt(5), random.nextGaussian() * 7), ParticleTypes.WHITE_ASH, 14, 0.6);
		if (random.nextInt(24) != 0) {
			return;
		}
		Vec3 spot = new Vec3(at.x + random.nextGaussian() * 4, at.y, at.z + random.nextGaussian() * 4);
		Telegraph.circle(level, spot, 3.2, 30, STAMP).onFire(() -> {
			for (ServerPlayer each : level.players()) {
				Vec3 off = each.position().subtract(spot);
				if (each.isAlive() && Math.abs(off.y) < 3 && off.multiply(1, 0, 1).length() <= 3.2) {
					Acts.effect(each, MobEffects.SLOWNESS, 3, 2);
				}
			}
			Sfx.burst(level, spot.add(0, 0.5, 0), ParticleTypes.WHITE_ASH, 30, 0.3);
			Acts.sound(level, spot, "block.anvil.land", 0.8, 1.4);
		});
		Acts.sound(level, spot, "item.book.page_turn", 1.2, 0.7);
	}

	/**
	 * Four kinds of ground in cells about 240 blocks across. Dunes of shred are crossed ridges with a fine ripple, every strip running
	 * one way. Canyons are laid out on a grid, stacks of different heights between aisles seven wide, the wall faces banded like shelves
	 * with pigeonholes cut three deep. Flats lie nearly level with ink wells, stamp prints pressed into the paper and long black bars
	 * raised in rows with gaps. Carbon hills are one set of hills laid down three times, each copy shifted along and lower than the last.
	 */
	private static final class Stacks extends Land {
		private static final int BASE = 80;
		private static final int PERIOD = 38;
		private static final int AISLE = 7;
		private static final int WELL = BASE - 4;
		private final int ox, oz;
		private final BlockState drift = b("cc:shred_drift"), stack = b("cc:file_stack"), bar = b("cc:black_bar"), carbon = b("cc:carbon_sheet"), bed = b("bedrock"), water = b("water"),
			white = b("white_concrete"), ghost1 = b("blue_terracotta"), ghost2 = b("light_blue_terracotta"), stamp = b("red_terracotta"), air = b("air"), grey = b("light_gray_concrete"),
			tin = b("gray_concrete"), iron = b("iron_block"), slab = b("smooth_quartz_slab[type=bottom]"), text = b("smooth_stone_slab[type=bottom]"), log = b("stripped_dark_oak_log"),
			red = b("red_concrete"), blueGlass = b("blue_stained_glass"), lightGlass = b("light_blue_stained_glass"), whiteGlass = b("white_stained_glass"), bars = b("iron_bars"),
			blueSlab = b("dark_prismarine_slab[type=bottom]"), quartz = b("smooth_quartz");

		Stacks(long seed) {
			super(seed);
			ox = (int) (Noise.hash(seed, 35, 1) & 63);
			oz = (int) (Noise.hash(seed, 35, 2) & 63);
		}

		@Override
		public int seaLevel() {
			return 30;
		}

		private double hills(long salt, double x, double z) {
			double v = 0.5 + 0.5 * Noise.layers(seed ^ salt, x, z, 100, 3);
			return 12 + 38 * Math.pow(Math.max(0, v), 2.2);
		}

		/** Everything one column needs to know about the ground there. */
		private final class Here {
			int kind;
			double blend;
			double h;
			boolean aisle;
			boolean pockets;
			int along;
			int copy;
			boolean ink;
			boolean raised;
			int print;

			Here(int x, int z) {
				Noise.Cell cell = Noise.cell(seed ^ 1, x, z, 240);
				kind = (int) (cell.roll(1) * 4);
				blend = Noise.step(2, 46, cell.edge());
				double base = BASE + 8 * Noise.layers(seed ^ 2, x, z, 300, 3);
				double own;
				switch (kind) {
					case 0 -> {
						double swell = 0.5 + 0.5 * Noise.layers(seed ^ 4, x, z, 170, 2);
						own = BASE + 4 + 34 * Math.pow(Noise.ridge(seed ^ 3, x, z, 70), 1.5) + 12 * swell + 1.2 * Math.sin(x * 0.5 + 2 * Noise.at(seed ^ 5, x, z, 30));
					}
					case 1 -> {
						int px = Math.floorMod(x + ox, PERIOD), pz = Math.floorMod(z + oz, PERIOD);
						int bx = Math.floorDiv(x + ox, PERIOD), bz = Math.floorDiv(z + oz, PERIOD);
						aisle = px < AISLE || pz < AISLE;
						double cellH = BASE + 22 + 38 * Noise.unit(Noise.hash(seed ^ 7, bx, bz));
						if (Noise.unit(Noise.hash(seed ^ 8, bx, bz)) < 0.14) {
							cellH = BASE + 8;
						}
						own = aisle ? BASE + 1 + 1.5 * Noise.at(seed ^ 9, x, z, 17) : cellH + 1.5 * Noise.at(seed ^ 10, x, z, 11);
						if (!aisle && blend > 0.85) {
							int dx = Math.min(px - AISLE, PERIOD - 1 - px), dz = Math.min(pz - AISLE, PERIOD - 1 - pz);
							pockets = Math.min(dx, dz) < 3;
							along = dx <= dz ? z : x;
						}
					}
					case 2 -> {
						own = BASE - 3 + 0.8 * Noise.at(seed ^ 16, x, z, 40);
						Noise.Cell well = Noise.cell(seed ^ 13, x, z, 120);
						double r = 9 + well.roll(2) * 8, t = well.distance() / r;
						if (well.roll(1) < 0.3 && t < 1) {
							ink = true;
							own = WELL - 3 * (1 - t * t);
						} else {
							Noise.Cell mark = Noise.cell(seed ^ 14, x, z, 70);
							double dx = Math.abs(x - mark.x()), dz = Math.abs(z - mark.z());
							if (mark.roll(1) < 0.42 && dx <= 8 && dz <= 4) {
								print = dx > 7 || dz > 3 ? 1 : dz <= 1 && dx <= 5.5 ? 2 : 0;
							}
							int row = Math.floorDiv(z + oz, 11), lz = Math.floorMod(z + oz, 11);
							int off = (int) (Noise.hash(seed ^ 15, row, 0) & 31);
							int seg = Math.floorDiv(x + off, 41), lx = Math.floorMod(x + off, 41);
							if (print == 0 && lz >= 2 && lz <= 7 && lx >= 3 && lx <= 38 && Noise.unit(Noise.hash(seed ^ 15, row, seg + 1)) < 0.45) {
								raised = true;
								own += 3;
							}
						}
					}
					default -> {
						double f0 = hills(17, x, z), f1 = hills(17, x - 17, z - 11) - 5, f2 = hills(17, x - 34, z - 22) - 10;
						double top = Math.max(f0, Math.max(f1, f2));
						copy = top == f0 ? 0 : top == f1 ? 1 : 2;
						own = BASE + top;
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
			return (int) (Noise.cell(seed ^ 1, x, z, 240).roll(1) * 4);
		}

		@Override
		public void column(Column c) {
			Here h = new Here(c.x, c.z);
			int top = h.top();
			c.set(c.minY, bed);
			c.fill(c.minY + 1, top, stack);
			for (int y = c.minY + 2; y < top - 2; y++) {
				if (Math.floorMod(y, 17) == 0) {
					c.set(y, bar);
				} else if (Math.floorMod(y + c.x / 7, 29) == 0) {
					c.set(y, carbon);
				}
			}
			// Storeys: wide low rooms stacked like drawers, each storey with its own shape and a few pillars left standing.
			for (int y = -52; y < top - 12; y += 12) {
				if (Noise.at(seed ^ (31 + y), c.x, c.z, 60) > 0.38 && Noise.at(seed ^ 32, c.x, c.z, 8) < 0.55) {
					c.fill(y, y + 4, air);
				}
			}
			switch (h.kind) {
				case 0 -> {
					c.fill(top - 3, top, drift);
					boolean strip = Math.floorMod(c.z, 5) == 0 || Noise.at(seed ^ 18, c.x, c.z, 24) > 0.55;
					c.set(top, strip ? white : drift);
				}
				case 1 -> {
					if (h.aisle) {
						c.fill(top - 2, top, stack);
						c.set(top, Math.floorMod(c.x + c.z, 9) == 0 ? bar : Noise.at(seed ^ 12, c.x, c.z, 6) > 0.35 ? drift : stack);
					} else {
						for (int y = BASE; y < top; y++) {
							boolean plank = Math.floorMod(y, 6) == 0;
							c.set(y, plank ? bar : stack);
							if (h.pockets && y >= BASE + 4 && y < top - 3 && Math.floorMod(y, 6) >= 2 && Math.floorMod(y, 6) <= 4 && Math.floorMod(h.along, 4) >= 1 && Math.floorMod(h.along, 4) <= 2) {
								c.set(y, Noise.unit(Noise.hash(seed ^ 19, c.x * 31 + y, c.z)) < 0.22 ? drift : air);
							}
						}
						c.set(top, Noise.at(seed ^ 20, c.x, c.z, 7) > 0.2 ? drift : stack);
					}
				}
				case 2 -> {
					if (h.ink) {
						c.set(top, bar);
						c.fill(top + 1, WELL, water);
					} else if (h.raised) {
						c.fill(top - 3, top, bar);
					} else {
						c.fill(top - 2, top, drift);
						c.set(top, h.print > 0 ? stamp : Math.floorMod(c.z + c.x / 40, 4) == 0 ? white : drift);
					}
				}
				default -> {
					c.fill(top - 2, top, h.copy == 0 ? carbon : h.copy == 1 ? ghost1 : ghost2);
					c.set(top, h.copy == 0 ? carbon : h.copy == 1 ? ghost1 : ghost2);
				}
			}
		}

		/** A loose sheet in the air: slabs in a rotated rectangle with every other row a grey line of type. */
		private void page(Dresser d, int x, int y, int z, double angle, int length, int width, double rise, BlockState first, BlockState second) {
			double cos = Math.cos(angle), sin = Math.sin(angle);
			for (int i = 0; i < length; i++) {
				for (int j = 0; j < width; j++) {
					int px = (int) Math.round(x + cos * i - sin * j), pz = (int) Math.round(z + sin * i + cos * j);
					d.set(px, y + (int) Math.round(rise * i / length), pz, j % 2 == 0 ? first : second);
				}
			}
		}

		@Override
		public void dress(Dresser d) {
			// Dunes: crumpled balls, tufts of shred stood on end and sheets that are being blown about.
			d.scatter(0.5, 0, (x, y, z) -> {
				double r = d.range(2.5, 5.5);
				d.blob(x, y + r * 0.5, z, r, r * 0.85, r, 0.5, false, white);
				d.blob(x + 1, y + r * 0.4, z, r * 0.6, r * 0.5, r * 0.6, 0.6, false, drift);
			});
			d.scatter(0.6, 0, (x, y, z) -> {
				for (int i = 0; i < 4; i++) {
					d.spike(x + d.range(-3, 3), y, z + d.range(-3, 3), 1.2, d.range(8, 18), d.range(-4.0, 4.0), d.range(-4.0, 4.0), drift);
				}
			});
			d.scatter(0.7, 0, (x, y, z) -> page(d, x, y + d.range(3, 16), z, d.range(0.0, 6.28), d.range(4, 7), d.range(3, 5), d.range(-2.0, 3.0), slab, text));
			// Canyons: filing towers on the stacks and bridges of paper thrown over the aisles.
			d.scatter(0.5, 1, (x, y, z) -> {
				if (y < BASE + 18) {
					return;
				}
				int height = d.range(6, 14);
				for (int i = 0; i < height; i++) {
					BlockState layer = i % 4 == 3 ? iron : i % 2 == 0 ? tin : grey;
					for (int dx = -1; dx <= 1; dx++) {
						for (int dz = -1; dz <= 1; dz++) {
							d.set(x + dx, y + i, z + dz, layer);
						}
					}
					if (i % 4 == 1) {
						d.set(x, y + i, z - 2, bar);
					}
				}
				d.set(x, y + height, z, slab);
			});
			d.scatter(0.9, 1, (x, y, z) -> {
				Here here = new Here(x, z);
				if (!here.aisle || y > BASE + 6) {
					return;
				}
				boolean alongX = Math.floorMod(z + oz, PERIOD) < AISLE;
				int dx = alongX ? 0 : 1, dz = alongX ? 1 : 0;
				int left = new Here(x - dx * 8, z - dz * 8).top(), right = new Here(x + dx * 8, z + dz * 8).top();
				if (Math.abs(left - right) > 6 || Math.min(left, right) < BASE + 12) {
					return;
				}
				int hy = Math.min(left, right);
				d.beam(x - dx * 9, hy, z - dz * 9, x + dx * 9, hy, z + dz * 9, 1.0, 1.0, stack);
				d.beam(x - dx * 9 + dz, hy, z - dz * 9 + dx, x + dx * 9 + dz, hy, z + dz * 9 + dx, 1.0, 1.0, stack);
				d.set(x, hy + 1, z, bar);
			});
			d.scatter(0.6, 1, (x, y, z) -> {
				if (y > BASE + 6) {
					return;
				}
				for (int i = 0; i < 3; i++) {
					for (int j = 0; j < 2; j++) {
						d.set(x + i, y, z + j, tin);
						d.set(x + i, y + 1, z + j, i == 1 ? iron : grey);
					}
				}
			});
			// Flats: monuments with the middle blacked out, planted rubber stamps and staples driven in standing up.
			d.scatter(0.12, 2, (x, y, z) -> {
				int height = d.range(22, 44);
				for (int i = 0; i < height; i++) {
					BlockState layer = i > height * 0.35 && i < height * 0.65 ? bar : stack;
					for (int dx = -1; dx <= 1; dx++) {
						for (int dz = -1; dz <= 1; dz++) {
							d.set(x + dx, y + i, z + dz, layer);
						}
					}
				}
				for (int dx = -2; dx <= 2; dx++) {
					for (int dz = -2; dz <= 2; dz++) {
						d.set(x + dx, y + height, z + dz, slab);
					}
				}
			});
			d.scatter(0.07, 2, (x, y, z) -> {
				for (int dx = -3; dx <= 3; dx++) {
					for (int dz = -3; dz <= 3; dz++) {
						d.set(x + dx, y, z + dz, stamp);
						d.set(x + dx, y + 1, z + dz, stamp);
					}
				}
				d.post(x, y + 2, z, 9, log);
				for (int dx = -1; dx <= 1; dx++) {
					for (int dz = -1; dz <= 1; dz++) {
						d.set(x + dx, y + 11, z + dz, log);
					}
				}
			});
			d.scatter(0.18, 2, (x, y, z) -> d.arch(x, y - 1, z, d.range(0.0, Math.PI), d.range(9.0, 14.0), d.range(5.0, 8.0), 0.9, iron));
			// Carbon: one spire stood up three times, each copy lighter and shorter and set along from the last.
			d.scatter(0.2, 3, (x, y, z) -> {
				BlockState[] copies = {carbon, blueGlass, lightGlass};
				for (int k = 0; k < 3; k++) {
					int px = x + k * 5, pz = z + k * 3;
					d.spike(px, d.land.surface(px, pz) + 1, pz, 1.8 - 0.3 * k, 22 - k * 5, 0, 0, copies[k]);
				}
			});
			d.scatter(0.5, 3, (x, y, z) -> page(d, x, y + d.range(3, 12), z, d.range(0.0, 6.28), d.range(4, 6), d.range(3, 4), d.range(-1.0, 2.0), blueSlab, blueSlab));
			d.scatter(0.3, 3, (x, y, z) -> d.disc(x, y - 1, z, d.range(2.0, 4.0), false, ghost1));
		}
	}

	@Override
	protected void content(Kit kit) {
		Acts act = kit.acts();
		kit.block("shred_drift", "Shred Drift", 0.9, 0, "Strips as wide as a finger. They all run the same way and nobody has read one.");
		kit.block("file_stack", "File Stack", 1.5, 0, "Manila gone to board under its own weight. The labels are on the inside.");
		kit.block("black_bar", "Black Bar", 1.8, 0, "A solid mark where a line used to be. It is very thorough.");
		kit.block("carbon_sheet", "Carbon Sheet", 1.1, 0, "Blue on one side and the same on the other. Everything pressed on it was pressed twice.");
		kit.ore("pulpstone", "Pulpstone", 0, -20, 140, 0, Items.CLAY_BALL, "Stock that was pressed until it was rock. It still takes a stamp.");
		kit.ore("staple_iron", "Staple Iron", 1, -40, 120, 0, Items.IRON_NUGGET, "Every vein is two prongs and a bridge. Nothing is held together by it any more.");
		kit.ore("redact", "Redact", 2, -64, 40, 0, Items.COAL, "It is black all the way through. Whatever it was over, it is the only thing left.");
		kit.ore("carbon_blue", "Carbon Blue", 3, -64, 0, 1, Items.LAPIS_LAZULI, "Pressed hard enough that the copy went through. It comes off on everything.");
		kit.part("misfiled_tab", "Tab of the Misfiled", Items.PAPER, "A tab from a folder in the wrong drawer. The label has been struck out and rewritten and struck out.");

		kit.armour("unread", "Unread", new String[] {"Barred Mask", "Cloak of Pages", "Binder Greaves", "Staple Boots"}, 0xE8DDBE, 1.0,
				"Pages pinned in tiers with the lines blacked out. Nothing about the wearer has been read.", DEFENSE, 40, HEALTH, 30)
			.two("Filed. +25 Defense and +40 Health.", DEFENSE, 25, HEALTH, 40)
			.four("Struck Out: whatever hurts you is blinded and slowed for three seconds, once every eight seconds. Anything that blinds or darkens you makes you 40 faster while it lasts.", HEALTH, 60)
			.always(player -> {
				if (Acts.every(player, "unread_dark", 2) && (player.hasEffect(MobEffects.DARKNESS) || player.hasEffect(MobEffects.BLINDNESS))) {
					act.buff(player, "unread_dark", 3, SPEED, 40);
				}
			})
			.on(1, Kit.onHurt("Struck Out", 8, "With the whole set worn, whatever hurts you is blinded and slowed for three seconds.", (player, attacker) -> {
				if (Gear.setForm(player, "unread") <= 0 || attacker == null) {
					return;
				}
				Acts.effect(attacker, MobEffects.BLINDNESS, 3, 0);
				Gear.slow(attacker, 50, 60);
				Sfx.burst(player.level(), attacker.getEyePosition(), ParticleTypes.SQUID_INK, 12, 0.2);
				Acts.sound(player, "item.book.put", 1.2, 0.6);
			})).winged().make();

		kit.gear("paper_knife", "Paper Knife", ItemKind.SWORD, true, "It has opened everything addressed to anyone. It does not care about the name.",
			List.of(Kit.click("Slit", 45, 7, "Cuts a line nine blocks long for 260 and you go through it.", player -> {
				ServerLevel level = player.level();
				Vec3 look = com.civilcraft.slayer.Kit.flat(player.getLookAngle());
				Vec3 from = player.position().add(0, 1, 0), to = from.add(look.scale(9));
				Gear.along(player, from, to, 1.3).forEach(each -> act.strike(player, each, 260));
				Beam.fire(level, from, to, new Beam.Options(PAPER, 0.2f, 6, true));
				Acts.leap(player, 1.1, 0.12);
				Acts.sound(player, "item.trident.throw", 1, 1.6);
			})), DAMAGE, 205, STRENGTH, 85, CRIT_DAMAGE, 55, SPEED, 10);
		kit.gear("hole_punch", "Hole Punch", ItemKind.SPEAR, false, "Two holes, one on each side of the page. The page was not asked.",
			List.of(Kit.click("Punch Out", 50, 7, "Drives a punch 16 blocks ahead for 280 through everything in the line. Whatever it passes is pinned in place for two seconds.", player -> {
				ServerLevel level = player.level();
				Vec3 eye = player.getEyePosition().add(0, -0.4, 0), end = eye.add(player.getLookAngle().scale(16));
				Gear.along(player, eye, end, 1.1).forEach(each -> {
					act.strike(player, each, 280);
					Gear.slow(each, 90, 40);
				});
				Beam.fire(level, eye, end, new Beam.Options(0xC8C8D4, 0.18f, 8, true));
				Sfx.line(level, eye, end, ParticleTypes.CRIT, 0.8);
				Acts.sound(player, "block.iron_trapdoor.close", 1.4, 0.7);
			})), DAMAGE, 178, STRENGTH, 85, SPEED, 10);
		kit.gear("fanfold_bow", "Fanfold Bow", ItemKind.BOW, false, "One long sheet folded over and over until it would hold. It will unfold again.",
			List.of(Kit.onHit("Staple", 0, "A hit staples the enemy in place for a second and a half. Hit it again before it comes free and the staple tears out for 260.", (player, target) -> {
				long now = Tasks.tick();
				STAPLED.values().removeIf(until -> until < now);
				Long until = STAPLED.remove(target);
				if (until != null) {
					act.strike(player, target, 260);
					Sfx.burst(player.level(), target.getBoundingBox().getCenter(), ParticleTypes.CRIT, 14, 0.4);
					Acts.sound(player, "block.chain.break", 1.2, 1.2);
				} else {
					STAPLED.put(target, now + 30);
					Gear.slow(target, 95, 30);
					Sfx.burst(player.level(), target.getBoundingBox().getCenter(), ParticleTypes.ELECTRIC_SPARK, 8, 0.2);
					Acts.sound(player, "block.iron_trapdoor.open", 1, 1.6);
				}
			})), DAMAGE, 172, STRENGTH, 75, CRIT_CHANCE, 12);
		kit.gear("shredder_maul", "Shredder Maul", ItemKind.MACE, false, "The cutting drum of an office shredder on a handle. It does not jam. It has stopped trying.",
			List.of(Kit.click("Strip Cut", 55, 8, "Cuts five lanes ahead, 12 blocks long, with a gap between each. Everything is cut for 210 in every lane it stands in.", player -> {
				ServerLevel level = player.level();
				Vec3 look = com.civilcraft.slayer.Kit.flat(player.getLookAngle());
				Vec3 side = new Vec3(-look.z, 0, look.x);
				for (int i = -2; i <= 2; i++) {
					Vec3 from = player.position().add(0, 0.8, 0).add(side.scale(i * 2.0)).add(look.scale(1.5)), to = from.add(look.scale(12));
					Gear.along(player, from, to, 0.8).forEach(each -> act.strike(player, each, 210));
					Sfx.line(level, from, to, ParticleTypes.CRIT, 0.6);
				}
				Acts.sound(player, "block.grindstone.use", 1.4, 0.6);
			})), DAMAGE, 240, STRENGTH, 100, DEFENSE, 25);
		kit.gear("black_marker", "Black Marker", ItemKind.STAFF, false, "The cap is gone. It has not dried out. It will not.",
			List.of(Kit.click("Redact", 70, 12, "Blacks out a circle five blocks wide where you aim, up to 18 blocks off. Everything in it is cut for 130 and blinded and weakened for five seconds.", player -> {
				ServerLevel level = player.level();
				Vec3 at = Acts.aim(player, 18);
				Gear.nearby(level, at, 5, Gear.enemies(player)).forEach(each -> {
					act.strike(player, each, 130);
					Acts.effect(each, MobEffects.BLINDNESS, 5, 0);
					Acts.effect(each, MobEffects.WEAKNESS, 5, 1);
				});
				for (int i = 1; i <= 5; i++) {
					double r = i;
					Tasks.later(i * 2, () -> Sfx.circle(level, at.add(0, 0.2, 0), r, ParticleTypes.SQUID_INK, (int) (r * 8)));
				}
				Acts.sound(player, "entity.squid.squirt", 1.4, 0.6);
			})), DAMAGE, 84, INTELLIGENCE, 224);

		kit.tool(ItemKind.PICKAXE, "index_pick", "Index Pick", "A geologist's hammer with a red thread tied to it. It has been tied to a good deal.",
			Kit.click("Cross-Reference", 30, 25, "Pins a thread between the nearest eight ores of this world within 14 blocks. The thread stays up for eight seconds.", player -> {
				ServerLevel level = player.level();
				Set<net.minecraft.world.level.block.Block> ores = new HashSet<>();
				ores().forEach(ore -> ores.add(Blk.of("cc:" + ore.blockId()).getBlock()));
				BlockPos mid = player.blockPosition();
				List<BlockPos> found = new ArrayList<>();
				for (BlockPos each : BlockPos.betweenClosed(mid.offset(-14, -14, -14), mid.offset(14, 14, 14))) {
					if (ores.contains(level.getBlockState(each).getBlock())) {
						found.add(each.immutable());
					}
				}
				found.sort((a, b) -> Double.compare(a.distSqr(mid), b.distSqr(mid)));
				List<Vec3> points = new ArrayList<>();
				for (int i = 0; i < Math.min(8, found.size()); i++) {
					points.add(Vec3.atCenterOf(found.get(i)));
				}
				if (points.isEmpty()) {
					return;
				}
				Tasks.Handle thread = Tasks.every(8, () -> {
					Vec3 last = player.position().add(0, 1, 0);
					for (Vec3 each : points) {
						Sfx.line(level, last, each, ParticleTypes.CRIT, 1.2);
						Sfx.burst(level, each, ParticleTypes.GLOW, 2, 0.1);
						last = each;
					}
				});
				Tasks.later(160, thread::cancel);
				Acts.sound(player, "item.book.page_turn", 1.2, 0.8);
			}));
		kit.tool(ItemKind.TOOL_AXE, "trimmer_axe", "Trimmer Axe", "It cuts a ream in one go and leaves the edges true.", null, STRENGTH, 12);
		kit.tool(ItemKind.SHOVEL, "shred_scoop", "Shred Scoop", "For moving a dune a bin at a time. The bin is never full.", null, DEFENSE, 14);
		kit.tool(ItemKind.HOE, "ruled_hoe", "Ruled Hoe", "It draws the furrows ruled and straight. There is nothing to put in them.", null, HEALTH, 22);
		kit.tool(ItemKind.FISHING_ROD, "ribbon_rod", "Ribbon Rod", "The line is a typewriter ribbon. What bites comes up with a line of print on it.", null, INTELLIGENCE, 20);

		kit.charm("binder_clip", "Binder Clip", Items.IRON_NUGGET, "Black, with two wire handles folded down. It holds anything and has held nothing for years.",
			"Stand still for a second and you have 80 more Defense until you move.", player -> {
				Vec3 now = player.position(), before = STILL.put(player.getUUID(), now);
				if (before != null && before.distanceToSqr(now) < 0.04) {
					act.buff(player, "binder_clip", 2, DEFENSE, 80);
				}
			}, HEALTH, 30, DEFENSE, 10);
		kit.charm("carbon_slip", "Carbon Slip", Items.PAPER, "A blue sheet with something pressed into the back of it. The something is you.",
			"At full health the copy is perfect and you have 60 more Strength. Below 70% it fades and you have 40 more Defense instead.", player -> {
				double share = Vitals.hp(player) / Math.max(1, Vitals.maxHp(player));
				if (share >= 0.99) {
					act.buff(player, "carbon_full", 2, STRENGTH, 60);
				} else if (share < 0.7) {
					act.buff(player, "carbon_faint", 2, DEFENSE, 40);
				}
			}, HEALTH, 40, STRENGTH, 15);
		kit.food("canteen_bun", "Canteen Bun", Items.BREAD, "The same bun since the office opened. It has the same crumbs on it.", "Eat", "Heals 30% of your health and gives 40 more Strength for 25 seconds.", 25, player -> {
			Acts.heal(player, 0.3);
			act.buff(player, "canteen_bun", 25, STRENGTH, 40);
		}, "minecraft:wheat", 2, "minecraft:paper", 1);
		kit.food("forgotten_tea", "Forgotten Tea", Items.HONEY_BOTTLE, "Left on a desk on the first day. Nobody has asked whose it was.", "Drink",
			"Gives 70 more Intelligence and 20 more Speed for 30 seconds and clears darkness and blindness.", 40, player -> {
				act.buff(player, "forgotten_tea", 30, INTELLIGENCE, 70, SPEED, 20);
				player.removeEffect(MobEffects.DARKNESS);
				player.removeEffect(MobEffects.BLINDNESS);
			}, "minecraft:glass_bottle", 1, "minecraft:paper", 1);
		kit.odd("rubber_stamp", "Rubber Stamp", Items.BRUSH, "Everything here is waiting for this. It says RECEIVED and nothing else.",
			Kit.click("Received", 0, 35, "Stamps the ground in front of you. Everything inside five blocks is cut for 200 and moves at a third of its speed for six seconds.", player -> {
				ServerLevel level = player.level();
				Vec3 at = player.position().add(com.civilcraft.slayer.Kit.flat(player.getLookAngle()).scale(5));
				Telegraph.circle(level, at, 5, 14, STAMP).onFire(() -> {
					Gear.nearby(level, at, 5, Gear.enemies(player)).forEach(each -> act.strike(player, each, 200));
					Gear.slowZone(player, at, 5, 120, 67, STAMP);
					Sfx.burst(level, at.add(0, 0.5, 0), ParticleTypes.WHITE_ASH, 40, 0.4);
					Acts.sound(level, at, "block.anvil.land", 1.4, 1.2);
				});
			}));

		creatures(kit);
		site("paper_dunes_registry", "The Registry", 4, "paper_dunes_clerk", "paper_dunes_clerk", "paper_dunes_redactor");
		site("paper_dunes_pulp_mill", "The Pulp Mill", 3, "paper_dunes_redactor", "paper_dunes_clerk", "paper_dunes_clerk");
		site("paper_dunes_duplication_office", "The Duplication Office", 3, "paper_dunes_clerk", "paper_dunes_redactor", "paper_dunes_redactor");
		kit.loot("paper_dunes_registry", Loot.drop("minecraft:paper", 4, 14, 0.8), Loot.drop("canteen_bun", 1, 3, 0.6), Loot.rare("binder_clip", 0.02));
		kit.loot("paper_dunes_pulp_mill", Loot.drop("minecraft:paper", 4, 12, 0.7), Loot.drop("minecraft:iron_ingot", 3, 8, 0.6), Loot.drop("forgotten_tea", 1, 2, 0.5), Loot.rare("carbon_slip", 0.02));
		kit.loot("paper_dunes_duplication_office", Loot.drop("minecraft:paper", 6, 16, 0.8), Loot.drop("minecraft:ink_sac", 3, 9, 0.6), Loot.rare("rubber_stamp", 0.01));
		kit.loot("paper_dunes_wrong_drawer", Loot.drop("minecraft:gold_ingot", 4, 12, 0.6), Loot.drop("forgotten_tea", 2, 4, 0.8), Loot.drop("canteen_bun", 2, 4, 0.8));
	}

	private void creatures(Kit kit) {
		clerk = kit.creature(MobType.define("paper_dunes_clerk", EntityTypes.ZOMBIE).name("Clerk").hp(30).speed(1.0).every(60, mob -> {
			// It hands you a form. Whoever is still standing where it was handed over has received it.
			if (mob.getTarget() instanceof ServerPlayer player && player.distanceToSqr(mob) > 9 && player.distanceToSqr(mob) < 100) {
				Vec3 at = player.position();
				Telegraph.circle((ServerLevel) mob.level(), at, 2.6, 24, STAMP).onFire(() -> {
					Vec3 off = player.position().subtract(at);
					if (player.isAlive() && off.multiply(1, 0, 1).length() <= 2.6) {
						Damage.deal(player, mob, Hit.mob(Vitals.maxHp(player) * 0.1).knockback(0));
						Acts.effect(player, MobEffects.SLOWNESS, 2, 1);
					}
				});
				Acts.sound(mob, "item.book.page_turn", 1.2, 0.7);
			}
		}), Look.suit("paper_dunes_clerk").withHead());
		redactor = kit.creature(MobType.define("paper_dunes_redactor", EntityTypes.STRAY).name("Redactor").hp(24).equip(EquipmentSlot.MAINHAND, "minecraft:bow").every(80, mob -> {
			// It strikes a bar through you. Anything under the bar goes dark.
			if (mob.getTarget() instanceof ServerPlayer player && player.distanceToSqr(mob) > 25 && player.distanceToSqr(mob) < 484) {
				Vec3 at = player.position(), way = at.subtract(mob.position()).multiply(1, 0, 1).normalize(), side = new Vec3(-way.z, 0, way.x);
				Vec3 from = at.subtract(side.scale(5)), to = at.add(side.scale(5));
				Telegraph.line((ServerLevel) mob.level(), from, to, 2.4, 26, INK).onFire(() -> {
					Vec3 line = to.subtract(from), rel = player.position().subtract(from);
					double t = Math.clamp(rel.dot(line) / Math.max(0.01, line.lengthSqr()), 0, 1);
					if (player.isAlive() && from.add(line.scale(t)).distanceTo(player.position()) < 1.4) {
						Damage.deal(player, mob, Hit.mob(Vitals.maxHp(player) * 0.08).knockback(0));
						Acts.effect(player, MobEffects.DARKNESS, 3, 0);
					}
				});
				Acts.sound(mob, "entity.squid.squirt", 1.0, 0.8);
			}
		}), Look.suit("paper_dunes_redactor").withHead());
		MobType archivist = kit.creature(MobType.define("paper_dunes_archivist", EntityTypes.VINDICATOR).name("Archivist").hp(46).speed(1.1).scale(1.15)
			.equip(EquipmentSlot.MAINHAND, "minecraft:iron_axe").every(50, mob -> {
				// It retrieves what it wants. Anyone on the line when it closes is drawn in to the desk.
				if (mob.getTarget() instanceof ServerPlayer player && player.distanceToSqr(mob) > 49 && player.distanceToSqr(mob) < 576) {
					Vec3 from = mob.position().add(0, 0.1, 0), to = player.position();
					Telegraph.line((ServerLevel) mob.level(), from, to, 1.4, 24, BLUE).onFire(() -> {
						Vec3 line = to.subtract(from), rel = player.position().subtract(from);
						double t = Math.clamp(rel.dot(line) / Math.max(0.01, line.lengthSqr()), 0, 1);
						if (player.isAlive() && from.add(line.scale(t)).distanceTo(player.position()) < 1.4) {
							Damage.deal(player, mob, Hit.mob(Vitals.maxHp(player) * 0.1).knockback(0));
							Vec3 pull = mob.position().subtract(player.position()).multiply(1, 0, 1).normalize();
							player.setDeltaMovement(pull.x * 1.3, 0.3, pull.z * 1.3);
							player.connection.send(new ClientboundSetEntityMotionPacket(player));
						}
					});
					Acts.sound(mob, "item.book.put", 1.2, 0.5);
				}
			}), Look.suit("paper_dunes_archivist").withHead());
		local(clerk, 6);
		local(redactor, 4);
		hunter(archivist);
		body = kit.creature(CopyBoss.body("paper_dunes_misfiled", "The Misfiled", EntityTypes.ZOMBIE, 2.8), null);
	}

	@Override
	public CopyBoss boss(ServerLevel level, Vec3 centre, int participants) {
		return new Misfiled(this, level, centre, participants);
	}

	/**
	 * The Misfiled: something that was put in the wrong drawer and has been filed there ever since. It stamps where you stand and moves
	 * whoever it catches to the opposite side of the room, cuts the floor into strips that come twice, strikes black bars through
	 * everyone, presses carbon copies of its own attacks, and in the second half collates the floor in a spiral.
	 */
	private static final class Misfiled extends CopyBoss {
		Misfiled(Copy copy, ServerLevel level, Vec3 centre, int participants) {
			super(copy, body, level, centre, participants, rare("rubber_stamp", 0.06), rare("carbon_slip", 0.08));
			basicAttack(pct(11), 1.7);
			move(wrongDrawer(), 1.6, 12);
			move(shredderComb(), 1.8, 13);
			move(redact(), 1.5, 11);
			move(carbonCopy(), 1.4, 10);
			move(circles("Stamp", STAMP, 4.5, 22, Blk.of("red_terracotta"), target -> {
				Vec3 way = com.civilcraft.slayer.Kit.flat(target.position().subtract(boss().position()));
				List<Vec3> spots = new ArrayList<>();
				for (int k = 0; k < 3; k++) {
					spots.add(target.position().add(way.scale(5.5 * k)));
				}
				return spots;
			}), 1.3, 9);
			move(collate().fromPhase(2), 1.8, 15);
			phase(0.6, () -> {
				say("&7Something has noticed it is in the wrong place and is looking for the right one.");
				call(clerk, 2, 9);
			});
			phase(0.3, () -> {
				say("&cThe labels on every drawer are struck out at once.");
				call(redactor, 2, 9);
			});
		}

		/** A stamp comes down on each person. Whoever is still under it is carried to the opposite side of the room. */
		private Move wrongDrawer() {
			return Move.of("Wrong Drawer", (fight, target, windup) -> {
				Vec3 mid = centre();
				for (ServerPlayer player : fight.present()) {
					Vec3 at = player.position();
					Telegraph mark = Telegraph.circle(level(), at, 3.2, windup, STAMP);
					fight.mark(mark, () -> {
						for (ServerPlayer each : fight.hit(mark, pct(16), 0.2, at)) {
							Vec3 off = each.position().subtract(mid).multiply(-1, 0, -1);
							if (off.length() > 22) {
								off = off.normalize().scale(22);
							}
							Vec3 to = mid.add(off);
							each.teleportTo(to.x, mid.y, to.z);
							each.resetFallDistance();
							Acts.effect(each, MobEffects.SLOWNESS, 2, 1);
							Sfx.burst(level(), to.add(0, 1, 0), ParticleTypes.WHITE_ASH, 24, 0.4);
						}
						Acts.sound(boss(), "item.book.put", 2, 0.6);
					});
				}
			});
		}

		/** Strips cut across the room, then a second set between them a moment later. The only gap that lasts is the first cut. */
		private Move shredderComb() {
			return Move.of("Shredder Comb", (fight, target, windup) -> {
				Vec3 mid = centre();
				double a = boss().getRandom().nextDouble() * Math.PI;
				Vec3 way = new Vec3(Math.cos(a), 0, Math.sin(a)), side = new Vec3(-way.z, 0, way.x);
				for (int pass = 0; pass < 2; pass++) {
					for (int i = -4; i <= 4; i++) {
						double off = i * 5.0 + pass * 2.5;
						if (Math.abs(off) > 22) {
							continue;
						}
						Vec3 from = mid.add(side.scale(off)).subtract(way.scale(24)), to = from.add(way.scale(48));
						Telegraph mark = Telegraph.line(level(), from, to, 2.2, windup + pass * 26, pass == 0 ? PAPER : STAMP);
						fight.mark(mark, () -> {
							fight.hit(mark, pct(15), 0.3, mid);
							Acts.sound(boss(), "block.grindstone.use", 1.4, 0.6);
						});
					}
				}
			});
		}

		/** Black bars struck through everyone in parallel. Whoever they cut is left in the dark. */
		private Move redact() {
			return Move.of("Redact", (fight, target, windup) -> {
				double a = boss().getRandom().nextDouble() * Math.PI;
				Vec3 way = new Vec3(Math.cos(a), 0, Math.sin(a));
				List<Vec3> placed = new ArrayList<>();
				for (ServerPlayer player : fight.present()) {
					Vec3 at = player.position();
					Vec3 across = new Vec3(-way.z, 0, way.x);
					boolean near = placed.stream().anyMatch(each -> Math.abs(each.subtract(at).dot(across)) < 4);
					if (near) {
						continue;
					}
					placed.add(at);
					Vec3 from = at.subtract(way.scale(30)), to = at.add(way.scale(30));
					Telegraph mark = Telegraph.line(level(), from, to, 6, windup + 8, INK);
					fight.mark(mark, () -> {
						for (ServerPlayer each : fight.hit(mark, pct(24), 0.4, at)) {
							Acts.effect(each, MobEffects.DARKNESS, 4, 0);
						}
						Sfx.line(level(), from.add(0, 1, 0), to.add(0, 1, 0), ParticleTypes.SQUID_INK, 0.8);
						Acts.sound(boss(), "entity.squid.squirt", 2, 0.5);
					});
				}
			});
		}

		/** Stamps land where people stand and then land again in the same places, fainter, half a second after the first. */
		private Move carbonCopy() {
			return Move.of("Carbon Copy", (fight, target, windup) -> {
				List<Vec3> spots = new ArrayList<>();
				for (ServerPlayer player : fight.present()) {
					spots.add(player.position());
				}
				for (int k = 0; k < 2; k++) {
					spots.add(target.position().add(boss().getRandom().nextGaussian() * 6, 0, boss().getRandom().nextGaussian() * 6));
				}
				for (Vec3 at : spots) {
					Telegraph mark = Telegraph.circle(level(), at, 3.4, windup, BLUE);
					fight.mark(mark, () -> fight.hit(mark, pct(14), 0.4, at));
					fight.after(windup + 24, () -> {
						Telegraph copy = Telegraph.circle(level(), at, 3.4, 26, PALE);
						fight.mark(copy, () -> {
							fight.hit(copy, pct(14), 0.4, at);
							Acts.sound(boss(), "block.note_block.bit", 1.5, 0.6);
						});
					});
				}
			});
		}

		/** The floor is collated outward in a spiral, one stamp after another, so there is no standing still and no standing far. */
		private Move collate() {
			return Move.of("Collate", (fight, target, windup) -> {
				Vec3 mid = centre();
				double turn = boss().getRandom().nextDouble() * Math.PI * 2;
				for (int i = 0; i < 9; i++) {
					double ang = turn + i * 0.9, r = 4 + i * 2.2;
					Vec3 at = mid.add(Math.cos(ang) * r, 0, Math.sin(ang) * r);
					Telegraph mark = Telegraph.circle(level(), at, 3.6, windup + i * 9, STAMP);
					fight.mark(mark, () -> {
						fight.hit(mark, pct(15), 0.5, at);
						Acts.sound(boss(), "block.anvil.land", 1.2, 1.3);
					});
				}
			});
		}

		@Override
		protected void dress() {
			hideBody(boss());
			BlockState file = Blk.of("cc:file_stack"), bar = Blk.of("cc:black_bar"), carbon = Blk.of("cc:carbon_sheet"), drift = Blk.of("cc:shred_drift"), lamp = Blk.of("sea_lantern"),
				stamp = Blk.of("red_concrete"), iron = Blk.of("iron_block"), pencil = Blk.of("yellow_concrete"), oak = Blk.of("stripped_dark_oak_log"), white = Blk.of("white_concrete"),
				tab = Blk.of("red_terracotta");
			Body folder = Body.on(boss())
				.block(drift, 0, 0.5, 0, 6.4f, 0.9f, 3.8f).block(white, 0, 1.1, 0.1, 5.6f, 0.5f, 3.2f, 20f)
				.block(file, 0, 5.4, -0.9, 5.6f, 9.6f, 0.4f).block(bar, 0, 7.6, -0.66, 4.6f, 0.7f, 0.1f).block(bar, -0.4, 6.4, -0.66, 3.4f, 0.7f, 0.1f)
				.block(file, 1.8, 10.5, -0.9, 1.8f, 0.8f, 0.4f).block(bar, 1.8, 10.5, -0.66, 1.4f, 0.35f, 0.1f)
				.block(file, -4.4, 5.0, 1.2, 4.8f, 9.0f, 0.35f, 70f).block(file, 4.2, 4.6, 1.4, 4.4f, 8.2f, 0.35f, -62f)
				.block(iron, 2.8, 9.4, -0.9, 0.5f, 0.2f, 0.2f).block(iron, -2.8, 9.4, -0.9, 0.5f, 0.2f, 0.2f)
				.block(carbon, 0, 4.2, 0.6, 3.2f, 3.2f, 3.2f, 45f).block(carbon, 0.2, 4.4, 0.7, 2.7f, 2.7f, 2.7f)
				.block(lamp, -0.8, 4.8, 2.2, 0.6f, 0.8f, 0.15f).block(lamp, 0.7, 4.5, 2.2, 0.95f, 1.1f, 0.15f).block(lamp, 0.0, 3.5, 2.2, 0.4f, 0.4f, 0.15f)
				.block(bar, 0, 2.8, 2.2, 1.9f, 0.35f, 0.1f)
				.block(stamp, 1.0, 9.0, 0.5, 1.6f, 0.4f, 1.6f).block(oak, 1.0, 10.3, 0.5, 0.5f, 2.2f, 0.5f)
				.block(pencil, -1.7, 9.0, 0.4, 0.35f, 3.2f, 0.35f).block(pencil, -2.3, 8.6, 0.9, 0.35f, 2.6f, 0.35f).block(tab, 0, 0.9, 1.9, 1.2f, 0.4f, 0.2f);
			folder.start();
			onCleanup(folder::stop);
		}
	}
}
