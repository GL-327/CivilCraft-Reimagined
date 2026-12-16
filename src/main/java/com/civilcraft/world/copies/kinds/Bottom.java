package com.civilcraft.world.copies.kinds;

import static com.civilcraft.stats.Stat.*;

import com.civilcraft.core.Tasks;
import com.civilcraft.items.ItemKind;
import com.civilcraft.items.ability.slayer.Gear;
import com.civilcraft.mobs.MobType;
import com.civilcraft.mobs.boss.Move;
import com.civilcraft.mobs.look.Look;
import com.civilcraft.slayer.Body;
import com.civilcraft.stats.Vitals;
import com.civilcraft.stats.damage.Damage;
import com.civilcraft.stats.damage.Hit;
import com.civilcraft.vfx.Beam;
import com.civilcraft.vfx.Displays;
import com.civilcraft.vfx.Erupt;
import com.civilcraft.vfx.Scene;
import com.civilcraft.vfx.SceneVfx;
import com.civilcraft.vfx.Sfx;
import com.civilcraft.vfx.Telegraph;
import com.civilcraft.vfx.Xf;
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
import eu.pb4.polymer.virtualentity.api.elements.BlockDisplayElement;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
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
import net.minecraft.world.entity.Mob;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

/**
 * Copy 124, The Bottom. Sigma-7 as the copies remember it after 123 tries: one site copied so often that its gatehouse stands a hundred
 * times at a hundred sizes, its corridor is a canyon, its cables lie like rivers and its gantries are hills. Every copy above has left
 * a scrap of itself lying about. The way down here leads nowhere, and what holds it is the first machine at the size of a mountain.
 */
public final class Bottom extends Copy {
	private static final String[] PARTS = {"gate_ranks", "corridor_canyon", "cable_run", "gantry_hills", "the_spill"};
	private static final int AMBER = 0xFFB03A;
	private static final int LIGHT = 0x8DF3E3;
	private static final int COOL = 0x7FD8FF;
	private static final int STEAM = 0xE8EEF0;
	private static final int HOT = 0xFF5A36;
	private static final int GREEN = 0xA6FF8A;
	private static final int[] ORE_COLOURS = {0x8FB4D8, 0xD4AE5A, 0xC4F3F4, 0xFFF6D6};
	/** One block from each copy above, as it lies in the spill. A name that is not there yet is a plain stone. */
	private static final String[] SCRAP_IDS = {"mown_turf", "chart_stone", "twicebark", "riserstone", "brine_crust", "leafmould", "wattle_daub", "lint", "blank_paper", "dune_glass", "pleura",
		"celadon_glaze", "wrack_stone", "lode_rock", "shred_drift", "old_bone", "cliffrock", "scald_ice", "canvas_red", "bolt_glass", "silver_floor", "crayon_turf", "rust_scale", "ghost_print",
		"moon_rind", "ash_drift", "scan_block", "lilac_stone", "seam_gneiss", "sill_stone", "leftover_turf"};
	private static final Map<UUID, long[]> SPOOL = new HashMap<>();
	private static final Map<LivingEntity, Long> WIRED = new HashMap<>();
	private static final Map<UUID, Long> LAST_HURT = new HashMap<>();
	private static final Map<UUID, Long> FUSE = new HashMap<>();
	private static MobType porter;
	private static MobType cableHand;
	private static MobType body;

	public Bottom() {
		super("124", "The Bottom", -100, 0xA8C8D8);
	}

	@Override
	public String arrival() {
		return "Reading: none. The same room is here at every size.";
	}

	@Override
	public List<String> biomes() {
		return List.of(PARTS);
	}

	@Override
	public List<String> rock() {
		return List.of("cc:sigma_slab", "cc:formwork", "cc:gantry_plate");
	}

	@Override
	public String bossPlace() {
		return "bottom_start_up_hall";
	}

	@Override
	public Land land(long seed, Ground original) {
		return new Site(seed);
	}

	private static BlockState scrap(String id) {
		try {
			return Blk.of("cc:" + id);
		} catch (RuntimeException missing) {
			return Blk.of("stone");
		}
	}

	/**
	 * Five kinds of the same site in cells about 260 blocks across. Gatehouses stand in three rows of sizes, every one the same drawing.
	 * Corridors are canyons with their doors cut in the rim and their ceiling beams left across. Cables lie side by side as thick as
	 * rivers. Gantries are hills of open framework. The spill is where the other copies have fallen in.
	 */
	private static final class Site extends Land {
		private static final int BASE = 72;
		private static final int[] LEVELS = {-40, 8, 30};
		private static final int[] GATE_CELL = {52, 110, 260};
		private static final double[] GATE_MIN = {4, 11, 24};
		private static final double[] GATE_SPREAD = {6, 11, 26};
		private final BlockState slab = b("cc:sigma_slab"), form = b("cc:formwork"), plate = b("cc:gantry_plate"), sheath = b("cc:cable_sheath"), bed = b("bedrock"), air = b("air"),
			lamp = b("sea_lantern"), yellow = b("yellow_concrete");
		private final BlockState[] strands = {b("orange_concrete"), b("light_blue_concrete"), b("black_concrete"), b("yellow_concrete"), b("white_concrete")};
		private final BlockState[] scraps = new BlockState[SCRAP_IDS.length];

		Site(long seed) {
			super(seed);
			for (int i = 0; i < scraps.length; i++) {
				scraps[i] = scrap(SCRAP_IDS[i]);
			}
		}

		@Override
		public int seaLevel() {
			return 20;
		}

		private static double sq(double v) {
			return v * v;
		}

		/** Everything one column needs to know about the ground there. */
		private final class Here {
			final int x, z;
			int kind;
			double blend, base;
			int top, ground;
			boolean built, road;
			int lintelLo, lintelHi;
			int strand = -1;
			boolean clamp, rail, floorLine;
			int scrapAt = -1;

			Here(int x, int z) {
				this.x = x;
				this.z = z;
				Noise.Cell cell = Noise.cell(seed ^ 1, x, z, 260);
				kind = (int) (cell.roll(1) * 5);
				blend = Noise.step(2, 46, cell.edge());
				base = BASE + 8 * Noise.layers(seed ^ 2, x, z, 320, 3);
				double own = base;
				int towerTop = 0;
				switch (kind) {
					case 0 -> {
						own = base + 1.5 * Noise.layers(seed ^ 3, x, z, 40, 2);
						int ref = (int) Math.round(base);
						for (int layer = 0; layer < 3 && blend > 0.5; layer++) {
							Noise.Cell g = Noise.cell(seed ^ (7 + layer), x, z, GATE_CELL[layer]);
							double s = GATE_MIN[layer] + GATE_SPREAD[layer] * g.roll(1), half = 0.5 * s, tower = Math.max(2, 0.35 * s + 1), depth = 0.4 * s + 2;
							double au = Math.abs(x - g.x()), aw = Math.abs(z - g.z());
							if (au >= half && au <= half + tower && aw <= depth * 0.5) {
								towerTop = Math.max(towerTop, ref + (int) (1.5 * s) + (au > half + tower - 1 || aw > depth * 0.5 - 1 ? 1 : 0));
							} else if (au > half + tower && au <= 1.9 * s && aw <= 0.1 * s + 1) {
								towerTop = Math.max(towerTop, ref + (int) (0.55 * s) + 1 + ((int) (au / (0.1 * s + 2)) % 2 == 0 ? (int) Math.max(1, 0.05 * s) : 0));
							}
							if (au < half && aw <= 0.3 * s) {
								lintelLo = ref + (int) (s * (0.9 + 0.2 * sq(au / half)));
								lintelHi = ref + (int) (1.3 * s);
							}
							if (au < half && aw <= depth * 0.5 + 1) {
								road = true;
							}
						}
					}
					case 1 -> {
						Noise.Cell cn = Noise.cell(seed ^ 11, x, z, 220);
						boolean alongX = cn.roll(2) < 0.5;
						double d = alongX ? z - cn.z() : x - cn.x(), along = alongX ? x - cn.x() : z - cn.z();
						double width = 12 + 26 * cn.roll(3), depth = 14 + 34 * cn.roll(4), ad = Math.abs(d);
						double plateau = base + 2 + 2 * Noise.layers(seed ^ 12, x, z, 60, 2);
						int phase = Math.floorMod((int) Math.floor(along), 30);
						if (ad < width / 2) {
							own = base - depth + 1.2 * Noise.at(seed ^ 13, x, z, 14);
							rail = Math.abs(ad - width * 0.22) < 0.8;
							floorLine = ad < 0.6;
							if (phase < 2 && blend > 0.6) {
								lintelLo = (int) Math.round(plateau);
								lintelHi = lintelLo + 1;
							}
						} else {
							own = plateau - (ad < width / 2 + 6 && phase >= 10 && phase < 20 ? 7 : 0);
						}
					}
					case 2 -> {
						double th = Noise.cell(seed ^ 21, x, z, 300).roll(5) * Math.PI, p = -x * Math.sin(th) + z * Math.cos(th), q = x * Math.cos(th) + z * Math.sin(th);
						long i = (long) Math.floor(p / 36.0);
						double centre = (i + 0.5) * 36 + 5 * (Noise.unit(Noise.hash(seed ^ 22, i, 0)) - 0.5), r = 6 + 11 * Noise.unit(Noise.hash(seed ^ 23, i, 1));
						double t = (p - centre) / r;
						own = base - 3;
						if (Math.abs(t) < 1) {
							double sag = 0.82 + 0.18 * Noise.at(seed ^ 24, q, i * 97.0, 60);
							own += 3 + r * 0.95 * Math.sqrt(1 - t * t) * sag;
							clamp = Math.floorMod((int) Math.floor(q), 64) < 3;
							if (Math.abs(t) < 0.22) {
								strand = (int) (Noise.unit(Noise.hash(seed ^ 25, i, 2)) * strands.length);
							}
						}
					}
					case 3 -> {
						double t = 0.5 + 0.5 * Noise.layers(seed ^ 31, x, z, 180, 3);
						own = base + 4 + 70 * Math.pow(Math.max(0, t), 1.5) + 14 * Noise.ridge(seed ^ 32, x, z, 90);
					}
					default -> {
						own = base + 2 + 9 * (0.5 + 0.5 * Noise.layers(seed ^ 41, x, z, 50, 3));
						Noise.Cell sc = Noise.cell(seed ^ 42, x, z, 26);
						scrapAt = (int) (sc.roll(1) * scraps.length) % scraps.length;
						own += 4 * Math.max(0, 1 - sc.distance() / 12.0) * sc.roll(2);
					}
				}
				ground = (int) Math.round(Noise.mix(base, own, blend));
				top = ground;
				if (towerTop > top) {
					top = towerTop;
					built = true;
				}
			}
		}

		@Override
		public int surface(int x, int z) {
			return new Here(x, z).top;
		}

		@Override
		public int biome(int x, int z) {
			return (int) (Noise.cell(seed ^ 1, x, z, 260).roll(1) * 5);
		}

		@Override
		public void column(Column c) {
			Here h = new Here(c.x, c.z);
			int top = h.top;
			c.set(c.minY, bed);
			c.fill(c.minY + 1, top, slab);
			for (int y = c.minY + 2; y < top - 4; y++) {
				int band = Math.floorMod(y * 3 + ((c.x * 7 + c.z * 5) >> 4), 37);
				if (band < 2) {
					c.set(y, form);
				} else if (band == 20) {
					c.set(y, plate);
				}
			}
			// Service passages under the ground, along a grid, with a light in the roof now and then.
			for (int lvl : LEVELS) {
				if (h.ground - lvl > 11 && (Math.floorMod(c.x + 17, 80) < 5 || Math.floorMod(c.z + 41, 80) < 5) && Noise.at(seed ^ 51, c.x, lvl, c.z, 60) > -0.3) {
					c.fill(lvl + 1, lvl + 4, air);
					if (Math.floorMod(c.x * 7 + c.z * 5, 23) == 0) {
						c.set(lvl + 4, lamp);
					}
				}
			}
			switch (h.kind) {
				case 0 -> {
					if (h.built) {
						for (int y = h.ground + 1; y <= top; y++) {
							c.set(y, y % 9 == 0 || y == top ? form : plate);
						}
					} else if (h.road) {
						c.set(top, Math.floorMod(c.x, 5) == 0 ? yellow : plate);
					} else {
						c.set(top, Noise.at(seed ^ 14, c.x, c.z, 9) > 0.55 ? form : slab);
					}
					if (h.lintelHi > 0) {
						c.fill(h.lintelLo, h.lintelHi, plate);
						c.set(h.lintelHi + 1, form);
					}
				}
				case 1 -> {
					c.set(top, h.floorLine ? yellow : h.rail ? plate : Noise.at(seed ^ 15, c.x, c.z, 7) > 0.5 ? form : slab);
					if (top < h.base - 8) {
						c.fill(top - 3, top - 1, form);
					}
					if (h.lintelHi > 0) {
						c.fill(h.lintelLo, h.lintelHi, plate);
					}
				}
				case 2 -> {
					c.fill(top - 2, top - 1, sheath);
					c.set(top, h.clamp ? plate : h.strand >= 0 ? strands[h.strand] : sheath);
				}
				case 3 -> {
					int depth = 14;
					if (top - depth > c.minY + 4) {
						for (int y = top - depth; y < top - 2; y++) {
							boolean member = Math.floorMod(c.x + c.z + y, 10) == 0 || Math.floorMod(c.x - c.z + y, 10) == 0 || Math.floorMod(c.x, 10) == 0 && Math.floorMod(c.z, 10) == 0
								|| Math.floorMod(y, 10) == 0 && (Math.floorMod(c.x, 10) == 0 || Math.floorMod(c.z, 10) == 0);
							c.set(y, member ? plate : air);
						}
					}
					c.set(top - 2, plate);
					c.set(top - 1, plate);
					c.set(top, Noise.at(seed ^ 16, c.x, c.z, 5) > 0.6 ? form : plate);
				}
				default -> {
					for (int y = top - 3; y < top; y++) {
						c.set(y, scraps[h.scrapAt]);
					}
					c.set(top, scraps[(h.scrapAt + (Noise.at(seed ^ 17, c.x, c.z, 6) > 0.4 ? 1 : 0)) % scraps.length]);
				}
			}
		}

		@Override
		public void dress(Dresser d) {
			// Gate ranks: a barrier post and a lamp, standing where somebody once put one.
			d.scatter(0.7, 0, (x, y, z) -> {
				d.post(x, y, z, d.range(2, 3), plate);
				d.set(x, y + 3, z, lamp);
			});
			// Corridor canyons: a stub of cable standing up out of the rim.
			d.scatter(0.5, 1, (x, y, z) -> d.post(x, y, z, d.range(3, 6), sheath));
			// Cable runs: junction boxes where a clamp was meant to be.
			d.scatter(0.8, 2, (x, y, z) -> d.blob(x, y + 1, z, d.range(1.5, 3.0), d.range(1.2, 2.4), d.range(1.5, 3.0), 0.2, false, plate));
			// Gantry hills: a mast with a lamp on the end.
			d.scatter(0.45, 3, (x, y, z) -> {
				d.spike(x, y, z, 0.7, d.range(6, 11), d.range(-0.5, 0.5), d.range(-0.5, 0.5), plate);
				d.blob(x, y + 8, z, 1.1, 1.1, 1.1, 0.1, false, lamp);
			});
			// The spill: heaps of what fell in.
			d.scatter(2.4, 4, (x, y, z) -> {
				BlockState a = scraps[d.range(0, scraps.length - 1)], other = scraps[d.range(0, scraps.length - 1)];
				d.blob(x, y + 1, z, d.range(2.0, 5.0), d.range(1.5, 3.5), d.range(2.0, 5.0), 0.35, false, a);
				d.patch(x, y, z, 5, 8, other);
			});
			// Everywhere else the odd one: a boulder of a single block from some copy above.
			for (int biome = 0; biome < 4; biome++) {
				d.scatter(0.25, biome, (x, y, z) -> d.blob(x, y + 1, z, d.range(1.2, 3.0), d.range(1.0, 2.2), d.range(1.2, 3.0), 0.3, false, scraps[d.range(0, scraps.length - 1)]));
			}
		}
	}

	@Override
	protected void content(Kit kit) {
		Acts act = kit.acts();
		kit.block("sigma_slab", "Sigma Slab", 1.4, 0, "Poured, stamped and numbered. The numbers are all the same.");
		kit.block("formwork", "Formwork", 1.0, 0, "The boards the pour was set in. The pour has gone and the boards have stayed.");
		kit.block("gantry_plate", "Gantry Plate", 1.8, 0, "Grating and plate riveted to the next one. All of it was made to be walked on.");
		kit.block("cable_sheath", "Cable Sheath", 0.8, 0, "The jacket of a cable. Cut it open and there is more jacket.");
		kit.ore("sigmite", "Sigmite", 0, -40, 140, 0, Items.IRON_NUGGET, "Grey and plain. It was in the walls of the first room and the floor and the walls of the room after that.");
		kit.ore("firstmetal", "Firstmetal", 1, -50, 110, 0, Items.RAW_GOLD, "The first metal anyone drew on a plan. It is a little too good for what it was drawn for.");
		kit.ore("zero_glass", "Zero Glass", 2, -60, 60, 2, Items.QUARTZ, "Glass with nothing in it. You can see through it to where the glass would be.");
		kit.ore("origin", "Origin", 3, -64, -10, 4, Items.ECHO_SHARD, "What was here before anything was put in. There is very little left. It is quiet in the hand.");
		kit.part("first_spool", "First Spool", Items.LEAD, "The first spool of cable run off the first reel. There is still some on it.");

		kit.armour("as_specified", "As Specified", new String[] {"Specified Helm", "Specified Cuirass", "Specified Greaves", "Specified Boots"}, 0xE9EEEF, 1.0,
				"Armour made once to the drawing and never worn. It fits. It is rated for everything and has never been asked.", HEALTH, 45, DEFENSE, 12)
			.two("Within Tolerance. +60 Health and +25 Defense.", HEALTH, 60, DEFENSE, 25)
			.four("Within Tolerance: every second you go without being hit raises your Defense by 9 and your Strength by 4, up to 90 and 40 at ten seconds. A hit puts it back to nothing. Hold Position: sneak to stand fast for four seconds, taking 60% less damage and unable to walk.", STRENGTH, 40)
			.always(player -> {
				long since = Tasks.tick() - LAST_HURT.getOrDefault(player.getUUID(), 0L);
				double f = Math.min(1, since / 200.0);
				act.buff(player, "as_specified", 1.5, DEFENSE, (int) (90 * f), STRENGTH, (int) (40 * f));
			})
			.on(0, Kit.onHurt("Back To Spec", 0, "With the whole set worn, a hit on you sets Within Tolerance back to nothing.", (player, attacker) -> {
				if (Gear.setForm(player, "as_specified") > 0) {
					LAST_HURT.put(player.getUUID(), Tasks.tick());
				}
			}))
			.on(1, Kit.sneak("Hold Position", 40, 25, "With the whole set worn, you stand fast for four seconds. You take 60% less damage and you cannot walk.", player -> {
				if (Gear.setForm(player, "as_specified") <= 0) {
					return;
				}
				Acts.effect(player, MobEffects.RESISTANCE, 4, 3);
				Acts.effect(player, MobEffects.SLOWNESS, 4, 7);
				Sfx.circle(player.level(), player.position().add(0, 0.2, 0), 2.4, ParticleTypes.ELECTRIC_SPARK, 24);
				Acts.sound(player, "block.anvil.land", 1.2, 0.7);
			})).winged().make();

		kit.gear("cold_start", "Cold Start", ItemKind.SWORD, true, "Run in order. Nothing gets to the third step without the first two.",
			List.of(Kit.click("Spool Up", 30, 1.0, "Three clicks inside eight seconds run the start-up in order. The first cuts a lane nine blocks long for 200. The second cuts fifteen for 300. The third cuts twenty-six for 520 and throws everything within five blocks of you away for 200 more. A pause longer than eight seconds starts it again.", player -> {
				long now = Tasks.tick();
				long[] state = SPOOL.get(player.getUUID());
				int stage = state != null && now < state[1] ? (int) state[0] + 1 : 1;
				ServerLevel level = player.level();
				if (stage == 1) {
					act.lance(player, AMBER, 9, 2.0, 200);
					Acts.sound(player, "block.piston.extend", 1.0, 0.8);
				} else if (stage == 2) {
					act.lance(player, AMBER, 15, 3.2, 300);
					Acts.sound(player, "block.piston.extend", 1.2, 0.6);
				} else {
					act.lance(player, LIGHT, 26, 5.5, 520);
					Vec3 here = player.position();
					Gear.nearby(level, here, 5, Gear.enemies(player)).forEach(each -> {
						act.strike(player, each, 200);
						if (!Gear.resistsControl(each)) {
							Vec3 away = each.position().subtract(here).multiply(1, 0, 1);
							away = away.lengthSqr() < 0.01 ? new Vec3(1, 0, 0) : away.normalize();
							each.setDeltaMovement(away.x * 1.6, 0.4, away.z * 1.6);
							each.needsSync = true;
						}
					});
					Sfx.circle(level, here.add(0, 0.4, 0), 5, ParticleTypes.ELECTRIC_SPARK, 36);
					Acts.sound(player, "block.beacon.activate", 1.4, 1.2);
					stage = 0;
				}
				SPOOL.put(player.getUUID(), new long[] {stage, now + 160});
			})), DAMAGE, 205, STRENGTH, 90, CRIT_DAMAGE, 40);
		kit.gear("gatepost_lance", "Gatepost Lance", ItemKind.SPEAR, false, "A gate you can carry. It is the same gate as the one it was copied from, only smaller. Everything here is.",
			List.of(Kit.click("Same Gate, Larger", 50, 8, "Three lanes cut ahead of you one after the other, each from the same spot and each bigger than the last: ten blocks long and two wide for 200, sixteen and three for 260, then twenty-four and six for 340.", player -> {
				double[] reach = {10, 16, 24}, width = {1.4, 3.0, 6.0}, damage = {200, 260, 340};
				for (int i = 0; i < 3; i++) {
					int n = i;
					Tasks.later(i * 8, () -> {
						if (player.isAlive()) {
							act.lance(player, AMBER, reach[n], width[n], damage[n]);
							Acts.sound(player, "block.iron_door.open", 1.0, 0.7 + 0.2 * n);
						}
					});
				}
			})), DAMAGE, 180, STRENGTH, 85, SPEED, 10);
		kit.gear("long_cable_bow", "Long Cable", ItemKind.BOW, false, "A bow strung with cable. The cable goes on a good deal further than it should.",
			List.of(Kit.onHit("Live Line", 0, "Each arrow wires its target for twelve seconds. Hitting a wired enemy sends 130 down the wire to every other wired enemy within 16 blocks. The fourth wire closes the circuit: all of them are cut for 450 and the wires are gone.", (player, target) -> {
				long now = Tasks.tick();
				WIRED.entrySet().removeIf(e -> e.getValue() < now || !e.getKey().isAlive());
				WIRED.put(target, now + 240);
				ServerLevel level = player.level();
				for (LivingEntity each : new ArrayList<>(WIRED.keySet())) {
					if (each != target && each.distanceTo(target) < 16) {
						Beam.fire(level, target.getEyePosition(), each.getEyePosition(), new Beam.Options(LIGHT, 0.2f, 6, true));
						act.strike(player, each, 130);
					}
				}
				if (WIRED.size() >= 4) {
					List<LivingEntity> all = new ArrayList<>(WIRED.keySet());
					WIRED.clear();
					all.forEach(each -> {
						act.strike(player, each, 450);
						Sfx.burst(level, each.getEyePosition(), ParticleTypes.ELECTRIC_SPARK, 18, 0.3);
					});
					Acts.sound(level, target.position(), "block.beacon.activate", 1.4, 1.4);
				}
			})), DAMAGE, 170, STRENGTH, 75, CRIT_CHANCE, 12);
		kit.gear("scale_maul", "Scale Maul", ItemKind.MACE, false, "One drum drawn three times. You can hit with any of them and the others come along.",
			List.of(Kit.click("Three Sizes", 55, 8, "Marks a spot three blocks ahead and beats it three times, each wider than the last: four blocks for 180, seven for 240 and eleven for 320 with everything it catches thrown outward. Whatever stays in the middle takes all three.", player -> {
				ServerLevel level = player.level();
				Vec3 at = player.position().add(com.civilcraft.slayer.Kit.flat(player.getLookAngle()).scale(3));
				double[] radius = {4, 7, 11}, damage = {180, 240, 320};
				for (int i = 0; i < 3; i++) {
					int n = i;
					Tasks.later(i * 9, () -> Telegraph.circle(level, at, radius[n], 10, AMBER).onFire(() -> {
						Gear.nearby(level, at, radius[n], Gear.enemies(player)).forEach(each -> {
							act.strike(player, each, damage[n]);
							if (n > 0 && !Gear.resistsControl(each)) {
								Vec3 away = each.position().subtract(at).multiply(1, 0, 1);
								away = away.lengthSqr() < 0.01 ? new Vec3(1, 0, 0) : away.normalize();
								each.setDeltaMovement(away.x * (0.7 + 0.5 * n), 0.35, away.z * (0.7 + 0.5 * n));
								each.needsSync = true;
							}
						});
						Sfx.circle(level, at.add(0, 0.3, 0), radius[n] * 0.6, ParticleTypes.ELECTRIC_SPARK, 24);
						Acts.sound(level, at, "entity.iron_golem.damage", 1.3, 0.5 + 0.2 * n);
					}));
				}
			})), DAMAGE, 240, STRENGTH, 100, DEFENSE, 25);
		kit.gear("interlock_rod", "Interlock", ItemKind.STAFF, false, "A lock for whatever you are standing next to. It does not ask which side you were on.",
			List.of(Kit.click("Interlock", 70, 14, "Locks a ring five blocks wide where you look, up to 20 blocks away, for five seconds. Whatever is inside is held fast and cut for 90 every half second. While it holds you have 80 more Defense.", player -> {
				Vec3 at = Acts.aim(player, 20);
				act.buff(player, "interlock", 5, DEFENSE, 80);
				Acts.patch(player, at, AMBER, 5, 100, each -> {
					act.strike(player, each, 90);
					Acts.effect(each, MobEffects.SLOWNESS, 1, 8);
					Vec3 m = each.getDeltaMovement();
					each.setDeltaMovement(0, Math.min(m.y, 0), 0);
					each.needsSync = true;
				});
				Sfx.sphere(player.level(), at.add(0, 1.5, 0), 2.5, ParticleTypes.ELECTRIC_SPARK, 24);
				Acts.sound(player, "block.iron_door.close", 1.4, 0.6);
			})), DAMAGE, 84, INTELLIGENCE, 224);

		kit.tool(ItemKind.PICKAXE, "pilot_pick", "Pilot Pick", "The first hole is always the pilot. It goes where the others will.",
			Kit.click("Pilot Hole", 30, 18, "Runs a line from you to the nearest ore of each kind this world holds within 28 blocks. The lines are drawn for five seconds.", player -> {
				ServerLevel level = player.level();
				List<Copy.Ore> list = ores();
				Block[] blocks = new Block[list.size()];
				for (int i = 0; i < blocks.length; i++) {
					blocks[i] = Blk.of("cc:" + list.get(i).blockId()).getBlock();
				}
				BlockPos mid = player.blockPosition();
				BlockPos[] best = new BlockPos[blocks.length];
				double[] near = new double[blocks.length];
				java.util.Arrays.fill(near, Double.MAX_VALUE);
				for (BlockPos each : BlockPos.betweenClosed(mid.offset(-28, -28, -28), mid.offset(28, 28, 28))) {
					Block here = level.getBlockState(each).getBlock();
					for (int i = 0; i < blocks.length; i++) {
						if (here == blocks[i]) {
							double d = each.distSqr(mid);
							if (d < near[i]) {
								near[i] = d;
								best[i] = each.immutable();
							}
						}
					}
				}
				for (int i = 0; i < blocks.length; i++) {
					if (best[i] == null) {
						continue;
					}
					Vec3 to = Vec3.atCenterOf(best[i]);
					int colour = ORE_COLOURS[Math.min(i, ORE_COLOURS.length - 1)];
					for (int k = 0; k < 6; k++) {
						Tasks.later(k * 16, () -> {
							if (player.isAlive()) {
								Beam.fire(level, player.getEyePosition().add(0, -0.4, 0), to, new Beam.Options(colour, 0.1f, 8, true));
							}
						});
					}
				}
				Acts.sound(player, "block.beacon.power_select", 1.0, 1.4);
			}));
		kit.tool(ItemKind.TOOL_AXE, "gantry_axe", "Gantry Axe", "Made for cutting through things that were bolted together on a bad day.", null, STRENGTH, 12);
		kit.tool(ItemKind.SHOVEL, "pour_spade", "Pour Spade", "For lifting what was poured and has gone off.", null, DEFENSE, 14);
		kit.tool(ItemKind.HOE, "verge_hoe", "Verge Hoe", "Keeps the verge by the gate tidy. The gate is a long way from the verge.", null, HEALTH, 22);
		kit.tool(ItemKind.FISHING_ROD, "umbilical_rod", "Umbilical Rod", "A hose with a hook on it. What takes the hook comes in a straight line.", null, INTELLIGENCE, 20);

		kit.charm("site_badge", "Site Badge", Items.NAME_TAG, "A number and a photograph that is nearly you. It got you through every gate there was.",
			"While no enemy is within 18 blocks you are 25 faster and mend 1% of your health every two seconds.", player -> {
				if (Gear.nearby(player.level(), player.position(), 18, Gear.enemies(player)).isEmpty()) {
					act.buff(player, "site_badge", 1.5, SPEED, 25);
					if (Acts.every(player, "site_badge", 4)) {
						Acts.heal(player, 0.01);
					}
				}
			}, HEALTH, 30, SPEED, 5);
		kit.charm("spare_fuse", "Spare Fuse", Items.REDSTONE, "The one in the box that nobody was allowed to use.",
			"While an enemy is within 12 blocks you have 50 more Defense. Once a minute, when you fall under a quarter of your health, it blows and you mend 30%.", player -> {
				if (!Gear.nearby(player.level(), player.position(), 12, Gear.enemies(player)).isEmpty()) {
					act.buff(player, "spare_fuse", 1.5, DEFENSE, 50);
				}
				long now = Tasks.tick();
				if (player.getHealth() < player.getMaxHealth() * 0.25 && now >= FUSE.getOrDefault(player.getUUID(), 0L)) {
					FUSE.put(player.getUUID(), now + 1200);
					Acts.heal(player, 0.3);
					Sfx.burst(player.level(), player.position().add(0, 1, 0), ParticleTypes.ELECTRIC_SPARK, 20, 0.4);
					Acts.sound(player, "block.beacon.deactivate", 1.0, 1.6);
				}
			}, HEALTH, 40, DEFENSE, 15);
		kit.food("shift_roll", "Shift Roll", Items.BREAD, "Wrapped in paper at the start of every shift. There were always exactly enough.", "Eat",
			"Heals 25% of your health and gives 40 more Defense and 25 more Strength for 25 seconds.", 25, player -> {
				Acts.heal(player, 0.25);
				act.buff(player, "shift_roll", 25, DEFENSE, 40, STRENGTH, 25);
			}, "minecraft:bread", 2, "minecraft:cooked_beef", 1);
		kit.food("canteen_tea", "Canteen Tea", Items.HONEY_BOTTLE, "Hot at six. Hot at six again. The tin never says when it was filled.", "Drink",
			"Heals 40% of your health and gives 50 more Health for 20 seconds.", 40, player -> {
				Acts.heal(player, 0.4);
				act.buff(player, "canteen_tea", 20, HEALTH, 50);
			}, "minecraft:glass_bottle", 1, "minecraft:sugar", 2);
		kit.odd("lamp_test", "Lamp Test", Items.REDSTONE_LAMP, "Press it and every lamp must come on. The ones that do not are the ones that matter.",
			Kit.click("All Lamps On", 0, 40, "Every enemy within 24 blocks lights up for ten seconds, is cut for 150 and is slowed for three. Nothing can stand in the dark here.", player -> {
				ServerLevel level = player.level();
				Gear.nearby(level, player.position(), 24, Gear.enemies(player)).forEach(each -> {
					act.strike(player, each, 150);
					Acts.effect(each, MobEffects.GLOWING, 10, 1);
					Acts.effect(each, MobEffects.SLOWNESS, 3, 3);
				});
				Sfx.circle(level, player.position().add(0, 0.5, 0), 24, ParticleTypes.ELECTRIC_SPARK, 80);
				Acts.sound(player, "block.beacon.power_select", 1.6, 1.0);
			}));

		creatures(kit);
		site("bottom_gatehouse_nest", "The Gate Book", 4, "bottom_porter", "bottom_porter", "bottom_cable_hand");
		site("bottom_corridor_b", "Corridor B", 3, "bottom_cable_hand", "bottom_porter", "bottom_porter");
		site("bottom_control_desk", "The Control Desk", 3, "bottom_porter", "bottom_cable_hand", "bottom_cable_hand");
		kit.loot("bottom_gatehouse_nest", com.civilcraft.mobs.Loot.drop("minecraft:paper", 3, 8, 0.7), com.civilcraft.mobs.Loot.drop("shift_roll", 1, 3, 0.6), com.civilcraft.mobs.Loot.rare("site_badge", 0.02));
		kit.loot("bottom_corridor_b", com.civilcraft.mobs.Loot.drop("minecraft:iron_ingot", 3, 9, 0.6), com.civilcraft.mobs.Loot.drop("division_scrap", 1, 3, 0.4),
			com.civilcraft.mobs.Loot.drop("canteen_tea", 1, 2, 0.5), com.civilcraft.mobs.Loot.rare("spare_fuse", 0.02));
		kit.loot("bottom_control_desk", com.civilcraft.mobs.Loot.drop("minecraft:redstone", 3, 9, 0.7), com.civilcraft.mobs.Loot.drop("minecraft:copper_ingot", 2, 8, 0.6),
			com.civilcraft.mobs.Loot.rare("lamp_test", 0.01));
		kit.loot("bottom_start_up_hall", com.civilcraft.mobs.Loot.drop("minecraft:gold_ingot", 4, 12, 0.6), com.civilcraft.mobs.Loot.drop("shift_roll", 2, 4, 0.8));
	}

	/** How far a point is from the line between two others, flat on the ground. */
	private static double along(Vec3 from, Vec3 to, Vec3 at) {
		Vec3 line = to.subtract(from).multiply(1, 0, 1), rel = at.subtract(from).multiply(1, 0, 1);
		double len = line.lengthSqr();
		double t = len < 0.0001 ? 0 : Math.max(0, Math.min(1, rel.dot(line) / len));
		return rel.subtract(line.scale(t)).length();
	}

	private void creatures(Kit kit) {
		porter = kit.creature(MobType.define("bottom_porter", EntityTypes.ZOMBIE).name("Porter").hp(30).speed(1.0).every(80, mob -> {
			// It stops whoever is coming and asks for the pass. The ground under them is marked, and the asking is not a request.
			if (mob.getTarget() instanceof ServerPlayer player && player.distanceToSqr(mob) > 25 && player.distanceToSqr(mob) < 400) {
				ServerLevel level = (ServerLevel) mob.level();
				Vec3 at = player.position();
				Telegraph.circle(level, at, 3, 24, 0xFFD84A).onFire(() -> {
					if (player.isAlive() && player.position().distanceTo(at) <= 3) {
						Damage.deal(player, mob, Hit.mob(Vitals.maxHp(player) * 0.08).knockback(0));
						Acts.effect(player, MobEffects.SLOWNESS, 2, 4);
					}
				});
				Acts.sound(mob, "block.iron_door.close", 1.0, 0.7);
			}
		}), Look.suit("bottom_porter").withHead());
		cableHand = kit.creature(MobType.define("bottom_cable_hand", EntityTypes.STRAY).name("Cable Hand").hp(24).equip(EquipmentSlot.MAINHAND, "minecraft:bow").every(100, mob -> {
			// It pays out cable in a straight line. Whoever is on the line is hit and brought a few steps nearer.
			if (mob.getTarget() instanceof ServerPlayer player && player.distanceToSqr(mob) > 36 && player.distanceToSqr(mob) < 576) {
				ServerLevel level = (ServerLevel) mob.level();
				Vec3 from = mob.position(), to = player.position();
				Telegraph.line(level, from, to, 2.2, 24, AMBER).onFire(() -> {
					if (player.isAlive() && along(from, to, player.position()) <= 1.4) {
						Damage.deal(player, mob, Hit.mob(Vitals.maxHp(player) * 0.09).knockback(0));
						Vec3 way = from.subtract(player.position()).multiply(1, 0, 1);
						if (way.lengthSqr() > 4) {
							player.setDeltaMovement(way.normalize().scale(1.2).add(0, 0.2, 0));
							player.connection.send(new ClientboundSetEntityMotionPacket(player));
						}
					}
					Beam.fire(level, from.add(0, 1, 0), to.add(0, 1, 0), new Beam.Options(AMBER, 0.2f, 6, true));
				});
				Acts.sound(mob, "block.chain.place", 1.2, 0.6);
			}
		}), Look.suit("bottom_cable_hand").withHead());
		MobType inspector = kit.creature(MobType.define("bottom_inspector", EntityTypes.VINDICATOR).name("Inspector").hp(46).speed(1.1).scale(1.15)
			.equip(EquipmentSlot.MAINHAND, "minecraft:iron_axe").every(70, mob -> {
				// It walks the line and is suddenly beside you. Whatever it lit is struck.
				if (mob.getTarget() instanceof ServerPlayer player && player.distanceToSqr(mob) > 64 && player.distanceToSqr(mob) < 900) {
					ServerLevel level = (ServerLevel) mob.level();
					double a = mob.getRandom().nextDouble() * Math.PI * 2;
					Vec3 beside = player.position().add(Math.cos(a) * 3.6, 0, Math.sin(a) * 3.6);
					mob.teleportTo(beside.x, player.getY(), beside.z);
					Vec3 at = player.position();
					Telegraph.circle(level, at, 3.4, 18, LIGHT).onFire(() -> {
						if (player.isAlive() && player.position().distanceTo(at) <= 3.4) {
							Damage.deal(player, mob, Hit.mob(Vitals.maxHp(player) * 0.13).knockback(0));
						}
					});
					Acts.sound(mob, "block.beacon.power_select", 1.2, 1.5);
				}
			}), Look.suit("bottom_inspector").withHead());
		local(porter, 6);
		local(cableHand, 4);
		hunter(inspector);
		body = kit.creature(CopyBoss.body("bottom_machine", "The Machine", EntityTypes.ZOMBIE, 5.0).speed(0.0), null);
	}

	@Override
	public CopyBoss boss(ServerLevel level, Vec3 centre, int participants) {
		return new Machine(this, level, centre, participants);
	}

	/**
	 * The Machine: the first one, at the size of a building, standing where it always stood and not able to go anywhere. It fights with
	 * its parts. First it runs the old start-up in order, five steps and then the same five again. Then it tries to finish the job: the
	 * same steps larger, the door and a wave that goes through the room from the middle outwards. Last it is only tired, and the one thing
	 * it still does with any force is stand down, once, for the whole room except one small place.
	 */
	private static final class Machine extends CopyBoss {
		private int cursor;

		Machine(Copy copy, ServerLevel level, Vec3 centre, int participants) {
			super(copy, body, level, centre, participants, rare("site_badge", 0.08), rare("lamp_test", 0.04));
			selfMoving();
			basicAttack(pct(9), 2.0);
			move(coolant().when(f -> at() == 0).range(0, 70), 1.6, 2);
			move(pressure().when(f -> at() == 1).range(0, 70), 1.6, 2);
			move(spinUp().when(f -> at() == 2).range(0, 70), 1.6, 2);
			move(ignition().when(f -> at() == 3).range(0, 70), 1.6, 2);
			move(load().when(f -> at() == 4).range(0, 70), 1.6, 2);
			move(door().when(f -> at() == 5 && phase() >= 2).range(0, 70), 1.8, 2);
			move(finish().when(f -> at() == 6 && phase() == 2).range(0, 70), 1.8, 2);
			move(standDown().when(f -> at() == 6 && phase() >= 3).range(0, 70), 2.0, 2);
			phase(0.6, () -> {
				say("&7It runs the start-up again. The job is not done.");
				call(porter, 3, 12);
			});
			phase(0.25, () -> {
				say("&8It slows down. It is only tired now.");
				call(cableHand, 2, 10);
			});
		}

		/** Where it is in the sequence. Five steps to begin with, then seven once it goes on to the door and the wave. */
		private int at() {
			return cursor % (phase() >= 2 ? 7 : 5);
		}

		private boolean big() {
			return phase() >= 2;
		}

		private double soft() {
			return phase() >= 3 ? 0.75 : 1.0;
		}

		private int slow() {
			return phase() >= 3 ? 24 : 0;
		}

		private void step(String text) {
			cursor++;
			say("&7" + text);
		}

		@Override
		protected double damageTakenScale() {
			return phase() >= 3 ? 1.2 : 1.0;
		}

		@Override
		protected void tickBody() {
			Mob mob = boss();
			Vec3 at = mob.position();
			if (Math.hypot(at.x - centre().x, at.z - centre().z) > 1.2) {
				mob.teleportTo(centre().x, at.y, centre().z);
			}
			mob.setDeltaMovement(0, mob.getDeltaMovement().y, 0);
			mob.setYRot(0);
			mob.setYBodyRot(0);
			mob.setYHeadRot(0);
		}

		/** A part of the machine reaches from one point to another, holds, and draws back. Only to look at. */
		private void limb(Vec3 from, Vec3 to, float thick, BlockState state, int reach, int hold) {
			Vec3 d = to.subtract(from);
			float len = (float) d.length();
			Scene scene = Scene.at(level(), from).budget(SceneVfx.Kind.COSMETIC, 2);
			BlockDisplayElement element = scene.add(Displays.block(state, Xf.identity().scale(0.01f)));
			scene.at(1, () -> scene.tween(element, Xf.identity().aim(d.x, d.y, d.z).scale(thick, thick, len).pivot(0.5f, 0.5f, 0f), Math.max(2, reach)));
			scene.at(reach + hold, () -> scene.tween(element, Xf.identity().aim(d.x, d.y, d.z).scale(thick, thick, 0.05f).pivot(0.5f, 0.5f, 0f), 8));
			scene.lifetime(reach + hold + 14).start();
		}

		/** 1. Pipes burst out of the base along lanes across the room. */
		private Move coolant() {
			return Move.of("Coolant", (fight, target, windup) -> {
				boolean big = big();
				step("START-UP 1: COOLANT");
				Vec3 mid = boss().position();
				int n = big ? 6 : 4, wait = windup + slow();
				double turn = boss().getRandom().nextDouble() * Math.PI;
				for (int i = 0; i < n; i++) {
					double a = turn + Math.PI * 2 * i / n;
					Vec3 to = mid.add(Math.cos(a) * 31, 0, Math.sin(a) * 31);
					Telegraph mark = Telegraph.line(level(), mid, to, big ? 4.2 : 3.0, wait + i * 3, COOL);
					fight.mark(mark, () -> {
						fight.hit(mark, pct(11 * soft()), 0.7, mid);
						Beam.fire(level(), mid.add(0, 1, 0), to.add(0, 1, 0), new Beam.Options(COOL, 0.7f, 6, true));
					});
					limb(mid.add(0, 2.5, 0), to.add(0, 1.2, 0), 1.6f, Blk.of("copper_block"), wait + i * 3, 8);
				}
				Acts.sound(boss(), "block.piston.extend", 2, 0.5);
			});
		}

		/** 2. A valve opens under everybody and then the whole base lets go in a ring. */
		private Move pressure() {
			return Move.of("Pressure", (fight, target, windup) -> {
				boolean big = big();
				step("START-UP 2: PRESSURE");
				Vec3 mid = boss().position();
				int wait = windup + slow();
				for (ServerPlayer player : fight.present()) {
					Vec3 at = player.position();
					Telegraph small = Telegraph.circle(level(), at, big ? 4.6 : 3.6, wait, STEAM);
					fight.mark(small, () -> fight.hit(small, pct(14 * soft()), 0.4, at));
				}
				Telegraph ring = Telegraph.ring(level(), mid, 5.5, big ? 19 : 14, wait + 24, STEAM);
				fight.mark(ring, () -> {
					fight.hit(ring, pct(18 * soft()), 1.0, mid);
					Sfx.circle(level(), mid.add(0, 0.5, 0), big ? 14 : 10, ParticleTypes.CLOUD, 70);
				});
				Acts.sound(boss(), "entity.breeze.wind_burst", 2, 0.6);
			});
		}

		/** 3. Two arms turn round the machine like a spindle, one lane after another. Run the way they go. */
		private Move spinUp() {
			return Move.of("Spin-Up", (fight, target, windup) -> {
				boolean big = big();
				step("START-UP 3: SPIN");
				Vec3 mid = boss().position();
				int arms = big ? 3 : 2, wait = windup + slow();
				Vec3 first = com.civilcraft.slayer.Kit.flat(target.position().subtract(mid));
				double base = Math.atan2(first.z, first.x), way = boss().getRandom().nextBoolean() ? 1 : -1;
				for (int arm = 0; arm < arms; arm++) {
					for (int i = 0; i < 12; i++) {
						double a = base + Math.PI * 2 * arm / arms + way * i * 0.24;
						Vec3 to = mid.add(Math.cos(a) * 34, 0, Math.sin(a) * 34);
						Telegraph mark = Telegraph.line(level(), mid, to, big ? 3.4 : 2.6, wait + i * 5, AMBER);
						fight.mark(mark, () -> {
							fight.hit(mark, pct(9 * soft()), 0.6, mid);
							Beam.fire(level(), mid.add(0, 1, 0), to.add(0, 1, 0), new Beam.Options(AMBER, 0.5f, 5, true));
						});
					}
				}
				Acts.sound(boss(), "block.beacon.power_select", 2, 0.5);
			});
		}

		/** 4. Pistons come down over everybody and over some places nobody is. */
		private Move ignition() {
			return Move.of("Ignition", (fight, target, windup) -> {
				boolean big = big();
				step("START-UP 4: IGNITION");
				Vec3 mid = boss().position();
				int wait = windup + slow();
				List<Vec3> spots = new ArrayList<>(everyone());
				for (int i = 0; i < (big ? 3 : 2); i++) {
					double a = boss().getRandom().nextDouble() * Math.PI * 2, r = 7 + boss().getRandom().nextDouble() * 16;
					spots.add(mid.add(Math.cos(a) * r, 0, Math.sin(a) * r));
				}
				double radius = big ? 4.4 : 3.4;
				for (Vec3 at : spots) {
					Telegraph mark = Telegraph.circle(level(), at, radius, wait, HOT);
					fight.mark(mark, () -> {
						fight.hit(mark, pct(20 * soft()), 0.9, at);
						Erupt.spikes(level(), at, radius, 6, Blk.of("cc:gantry_plate"), new Erupt.Options(3.0f, 1.0f, 10, 6));
						Acts.sound(level(), at, "block.anvil.land", 1.6, 0.5);
					});
					limb(at.add(0, 26, 0), at.add(0, 0.1, 0), (float) (radius * 0.7), Blk.of("iron_block"), wait, 10);
				}
				Acts.sound(boss(), "block.piston.extend", 2, 0.4);
			});
		}

		/** 5. A cable is shot at everyone and winds them in. The machine closes on the place they end up. */
		private Move load() {
			return Move.of("Load", (fight, target, windup) -> {
				boolean big = big();
				step("START-UP 5: LOAD");
				Vec3 mid = boss().position();
				int wait = windup + slow();
				for (ServerPlayer player : fight.present()) {
					Vec3 at = player.position();
					Telegraph lane = Telegraph.line(level(), mid, at, 2.4, wait, GREEN);
					fight.mark(lane, () -> {
						for (ServerPlayer hit : fight.hit(lane, pct(10 * soft()), 0.1, mid)) {
							Vec3 in = mid.subtract(hit.position()).multiply(1, 0, 1);
							if (in.lengthSqr() > 4) {
								hit.setDeltaMovement(in.normalize().scale(2.0).add(0, 0.3, 0));
								hit.connection.send(new ClientboundSetEntityMotionPacket(hit));
							}
						}
						Beam.fire(level(), mid.add(0, 1, 0), at.add(0, 1, 0), new Beam.Options(GREEN, 0.5f, 6, true));
					});
					limb(mid.add(0, 3, 0), at.add(0, 1, 0), 1.2f, Blk.of("cc:cable_sheath"), wait, 10);
				}
				double radius = big ? 9 : 7;
				Telegraph close = Telegraph.circle(level(), mid, radius, wait + 36, HOT);
				fight.mark(close, () -> {
					fight.hit(close, pct(26 * soft()), 1.3, mid);
					Sfx.circle(level(), mid.add(0, 0.5, 0), radius, ParticleTypes.ELECTRIC_SPARK, 70);
				});
				Acts.sound(boss(), "block.chain.place", 2, 0.5);
			});
		}

		/** 6. It tries to open the door. A wide lane goes from the middle of the room to the ring in the far wall, three times. It always ends at the ring. */
		private Move door() {
			return Move.of("Open The Door", (fight, target, windup) -> {
				step("START-UP 6: OPEN THE DOOR");
				Vec3 mid = boss().position();
				CopySites.Placed place = CopyWorlds.sites(copy).nearestBossPlace(mid.x, mid.z);
				BlockPos zone = place == null ? null : place.zone("tunnel");
				Vec3 end = zone == null ? mid.add(0, 0, 29) : new Vec3(zone.getX() + 0.5, mid.y, zone.getZ() + 0.5);
				Vec3 way = end.subtract(mid).multiply(1, 0, 1);
				Vec3 far = way.lengthSqr() < 1 ? mid.add(0, 0, 30) : mid.add(way.normalize().scale(Math.max(26, way.length() + 4)));
				int wait = windup + slow();
				for (int i = 0; i < 3; i++) {
					Telegraph mark = Telegraph.line(level(), mid, far, 9, wait + i * 22, AMBER);
					fight.mark(mark, () -> {
						fight.hit(mark, pct(20 * soft()), 1.0, mid);
						Beam.fire(level(), mid.add(0, 1.5, 0), far.add(0, 1.5, 0), new Beam.Options(AMBER, 1.6f, 8, true));
						Acts.sound(level(), mid, "block.beacon.activate", 2, 0.5);
					});
				}
				Acts.sound(boss(), "block.iron_door.open", 2, 0.4);
			});
		}

		/** 7. It tries to finish the job. A wave goes outward from the middle one band at a time. Whoever is behind it is safe. */
		private Move finish() {
			return Move.of("Finish The Job", (fight, target, windup) -> {
				step("It is trying to finish it.");
				Vec3 mid = boss().position();
				double[] inner = {0, 8, 16, 24}, outer = {8, 16, 24, 34};
				int wait = windup + slow();
				for (int i = 0; i < 4; i++) {
					Telegraph mark = i == 0 ? Telegraph.circle(level(), mid, outer[i], wait, LIGHT) : Telegraph.ring(level(), mid, inner[i], outer[i], wait + i * 28, LIGHT);
					int n = i;
					fight.mark(mark, () -> {
						fight.hit(mark, pct(17 * soft()), 1.1, mid);
						Sfx.circle(level(), mid.add(0, 0.5, 0), outer[n], ParticleTypes.ELECTRIC_SPARK, 40 + n * 10);
					});
				}
				Acts.sound(boss(), "block.beacon.power_select", 2, 0.5);
			});
		}

		/** 7, once it is tired. The whole room is struck except one small circle somewhere. It is slow and it does not look as if it wants to. */
		private Move standDown() {
			return Move.of("Stand Down", (fight, target, windup) -> {
				step("It has nothing left for this. It does it anyway.");
				Vec3 mid = boss().position();
				double a = boss().getRandom().nextDouble() * Math.PI * 2, r = 6 + boss().getRandom().nextDouble() * 18;
				Vec3 safe = mid.add(Math.cos(a) * r, 0, Math.sin(a) * r);
				int wait = windup + 70;
				Telegraph spot = Telegraph.circle(level(), safe, 5, wait, GREEN);
				Telegraph whole = Telegraph.circle(level(), mid, 33, wait, 0xFF8C5A);
				fight.mark(whole, () -> {
					for (ServerPlayer player : fight.present()) {
						if (player.isAlive() && player.position().distanceTo(safe) > 5) {
							Damage.deal(player, boss(), Hit.mob(damage(pct(32))).knockback(0));
							Sfx.burst(level(), player.position().add(0, 1, 0), ParticleTypes.ELECTRIC_SPARK, 14, 0.3);
						}
					}
					Sfx.circle(level(), mid.add(0, 0.5, 0), 30, ParticleTypes.CLOUD, 90);
					Acts.sound(level(), mid, "entity.breeze.wind_burst", 3, 0.4);
					fight.stun(120);
				});
				Acts.sound(boss(), "block.beacon.deactivate", 2, 0.5);
			});
		}

		@Override
		protected void dress() {
			hideBody(boss());
			BlockState plate = Blk.of("cc:gantry_plate"), glass = Blk.of("light_blue_stained_glass"), core = Blk.of("sea_lantern"), iron = Blk.of("iron_block"), sheath = Blk.of("cc:cable_sheath"),
				white = Blk.of("white_concrete"), yellow = Blk.of("yellow_concrete");
			Body machine = Body.on(boss())
				.block(glass, 0, 4.9, 0, 3.6f, 10.0f, 3.6f)
				.block(core, 0, 4.9, 0, 1.3f, 9.0f, 1.3f)
				.block(plate, 0, 0.6, 0, 6.6f, 1.2f, 6.6f)
				.block(yellow, 0, 1.3, 0, 6.8f, 0.3f, 6.8f);
			for (int i = 0; i < 4; i++) {
				machine.block(iron, 0, 2.0 + i * 2.5, 0, 4.2f, 0.5f, 4.2f);
			}
			machine.block(plate, 0, 11.4, 0, 7.4f, 1.4f, 7.4f).block(white, 0, 12.4, 0, 5.4f, 0.6f, 5.4f).block(core, 0, 13.4, 0, 2.2f, 1.6f, 2.2f)
				.block(plate, 0, 15.6, 0, 14.0f, 0.7f, 1.4f).block(plate, 0, 15.6, 0, 1.4f, 0.7f, 14.0f).block(sheath, 5.6, 8.2, 0, 0.9f, 5.0f, 0.9f).block(sheath, -5.6, 8.2, 0, 0.9f, 5.0f, 0.9f);
			machine.start();
			onCleanup(machine::stop);
		}
	}
}
