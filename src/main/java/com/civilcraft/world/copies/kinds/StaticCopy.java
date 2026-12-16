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
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.WeakHashMap;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/**
 * Copy 103, Static. The last thing on this channel to answer. The land is a picture that will not hold: snow that grains, bars of
 * colour stepped like a test card, hills that were torn sideways along scan lines and then repeated a little too far over, and long
 * hum bars crossing the picture. Places the land itself marks flicker on a slow beat that everyone in the copy shares: floor strips
 * go dark one scan line at a time, gates in the test card stand and fall and echoes of the ghost hills come and go in slices. The
 * boss is only there on the beat.
 */
public final class StaticCopy extends Copy {
	private static final String[] PARTS = {"snow_field", "test_card", "ghost_hills", "hum_bars"};
	private static final int CYAN = 0x6CF0F0;
	private static final int MAGENTA = 0xF05AC8;
	private static final int GREEN = 0x7CFFA0;
	private static final int GREY = 0xC8D0D4;
	private static final Map<UUID, double[]> STILL = new HashMap<>();
	private static final Map<LivingEntity, int[]> PIXELS = new WeakHashMap<>();
	private static MobType viewer;
	private static MobType ghost;
	private static MobType cutter;
	private static MobType body;

	public StaticCopy() {
		super("103", "Static", -90, 0xB8D8D0);
	}

	@Override
	public String arrival() {
		return "Reading: noise. Something on this channel is still answering.";
	}

	@Override
	public List<String> biomes() {
		return List.of(PARTS);
	}

	@Override
	public List<String> rock() {
		return List.of("cc:raster_rock", "cc:static_snow");
	}

	@Override
	public String bossPlace() {
		return "static_transmitter_floor";
	}

	@Override
	public Land land(long seed, Ground original) {
		return new Tube(seed);
	}

	/** The beat is kept up for everyone near a marked place. It is the only thing here that moves blocks. */
	@Override
	public void breathe(ServerPlayer player, ServerLevel level) {
		Beat.run(player, level);
	}

	/**
	 * The flicker. Where it happens, when and how tall are all worked out from the seed and the clock, so the land that lays a marked
	 * place and the code that keeps its beat always agree. A marked place is a stack of Scan Blocks. When it is down only a cyan line is
	 * left on the ground where the stack stood, and that line is also how the beat finds it again. A stack is never more than three
	 * blocks tall with solid ground under it, so going down is a drop of less than three blocks. It is never put up where somebody
	 * stands and it is never touched where anything is built over it. Near a player no more blocks are changed in a second than
	 * {@link #BUDGET}, spread among everyone in the copy.
	 */
	static final class Beat {
		/** Ticks in one beat. */
		static final int STEP = 40;
		static final int STRIP = 1;
		static final int GATE = 2;
		static final int GHOST = 3;
		private static final int REACH = 22;
		private static final int BUDGET = 240;
		private static final int FLAGS = Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE;
		private static long second = -1;
		private static int spent;
		private static BlockState on;
		private static BlockState off;

		private Beat() {
		}

		static int step(long tick) {
			return (int) (tick / STEP);
		}

		private static boolean field(long seed, int x, int z, int size, int margin) {
			int lx = Math.floorMod(x, size), lz = Math.floorMod(z, size);
			return lx >= margin && lx < size - margin && lz >= margin && lz < size - margin
				&& Math.floorMod(Noise.hash(seed ^ 9, Math.floorDiv(x, size), Math.floorDiv(z, size)), 100) < 55;
		}

		static int ghostHeight(long seed, int x, int z) {
			return (int) (Noise.step(0.05, 0.55, Noise.layers(seed ^ 51, x - 41, z, 70, 2)) * 3.99);
		}

		/** Nothing is marked at 0. Otherwise the type is in the low two bits and the height of the stack above them. */
		static int mark(long seed, Noise.Cell cell, int x, int z) {
			if (cell.edge() < 50) {
				return 0;
			}
			switch ((int) (cell.roll(1) * 4)) {
				case 0:
					return field(seed, x, z, 64, 7) ? STRIP | 1 << 2 : 0;
				case 3:
					return field(seed ^ 5, x, z, 96, 10) ? STRIP | 1 << 2 : 0;
				case 1:
					int lx = Math.floorMod(x, 40);
					if (Math.floorMod(z, 20) >= 2 || lx < 5 || lx >= 35) {
						return 0;
					}
					return Math.floorMod(Noise.hash(seed ^ 6, Math.floorDiv(x, 40), Math.floorDiv(z, 20)), 100) < 65 ? GATE | 3 << 2 : 0;
				default:
					int h = ghostHeight(seed, x, z);
					return h == 0 ? 0 : GHOST | h << 2;
			}
		}

		/** Whether the stack stands on a beat. A strip goes dark for one beat in six and the dark moves down the picture. */
		static boolean up(long seed, int kind, int x, int z, int step) {
			return switch (kind) {
				case 0 -> Math.floorMod(Math.floorDiv(z, 3) - step, 6) != 0;
				case 3 -> Math.floorMod(Math.floorDiv(z, 6) + step, 8) >= 2;
				case 1 -> Math.floorMod(step + (int) Math.floorMod(Noise.hash(seed ^ 7, Math.floorDiv(x, 40), Math.floorDiv(z, 20)), 5), 5) >= 2;
				default -> Math.floorMod(Math.floorDiv(x + z, 12) + step, 4) >= 2;
			};
		}

		private static List<AABB> bodiesNear(ServerLevel level, ServerPlayer player) {
			AABB box = new AABB(player.getX() - REACH - 2, player.getY() - 48, player.getZ() - REACH - 2, player.getX() + REACH + 2, player.getY() + 48, player.getZ() + REACH + 2);
			List<AABB> boxes = new ArrayList<>();
			for (LivingEntity each : level.getEntitiesOfClass(LivingEntity.class, box)) {
				boxes.add(each.getBoundingBox());
			}
			return boxes;
		}

		static void run(ServerPlayer player, ServerLevel level) {
			long tick = Tasks.tick();
			if (tick / 20 != second) {
				second = tick / 20;
				spent = 0;
			}
			if (spent >= BUDGET) {
				return;
			}
			if (on == null) {
				on = Blk.of("cc:scan_block");
				off = Blk.of("cyan_carpet");
			}
			long seed = level.getSeed();
			long now = level.getGameTime();
			int step = step(now);
			int quota = Math.min(BUDGET - spent, Math.max(40, BUDGET / Math.max(1, level.players().size())));
			int used = 0;
			int sparks = 0;
			boolean closing = false;
			boolean opening = false;
			boolean tell = now % STEP >= STEP - 20;
			List<AABB> bodies = null;
			BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
			int span = REACH * 2 + 1;
			int turn = level.getRandom().nextInt(span);
			for (int i = 0; i < span && used < quota; i++) {
				int z = player.getBlockZ() - REACH + (i + turn) % span;
				for (int x = player.getBlockX() - REACH; x <= player.getBlockX() + REACH && used < quota; x++) {
					if (!level.hasChunkAt(pos.set(x, 64, z))) {
						continue;
					}
					int top = level.getHeight(Heightmap.Types.WORLD_SURFACE, x, z);
					BlockState at = level.getBlockState(pos.set(x, top - 1, z));
					boolean standing = at.is(on.getBlock());
					if (!standing && !at.is(off.getBlock())) {
						continue;
					}
					Noise.Cell cell = Noise.cell(seed ^ 1, x, z, 230);
					int code = mark(seed, cell, x, z);
					if (code == 0) {
						continue;
					}
					int kind = (int) (cell.roll(1) * 4);
					int height = code >> 2;
					boolean want = up(seed, kind, x, z, step);
					if (tell && (code & 3) == GATE && want != up(seed, kind, x, z, step + 1)) {
						closing |= want;
						opening |= !want;
						if (sparks < 10 && (x + z) % 4 == 0) {
							sparks++;
							Sfx.burst(level, new Vec3(x + 0.5, top + 0.4, z + 0.5), ParticleTypes.ELECTRIC_SPARK, 2, 0.1);
						}
					}
					if (want == standing) {
						continue;
					}
					int y0 = standing ? top - height : top - 1;
					BlockState floor = level.getBlockState(pos.set(x, y0 - 1, z));
					if (!floor.isFaceSturdy(level, pos, Direction.UP) || floor.is(on.getBlock())) {
						continue;
					}
					if (standing) {
						if (!level.getBlockState(pos.set(x, y0, z)).is(on.getBlock())) {
							continue;
						}
						level.setBlock(pos.set(x, y0, z), off, FLAGS);
						for (int k = 1; k < height; k++) {
							level.setBlock(pos.set(x, y0 + k, z), Blocks.AIR.defaultBlockState(), FLAGS);
						}
					} else {
						if (bodies == null) {
							bodies = bodiesNear(level, player);
						}
						AABB cellBox = new AABB(x, y0, z, x + 1, y0 + height, z + 1).inflate(0.3, 0.1, 0.3);
						if (bodies.stream().anyMatch(cellBox::intersects)) {
							continue;
						}
						for (int k = 0; k < height; k++) {
							level.setBlock(pos.set(x, y0 + k, z), on, FLAGS);
						}
					}
					used += height;
					spent += height;
				}
			}
			if (closing || opening) {
				Acts.sound(player, "block.note_block.bit", 0.7, closing ? 0.6 : 1.5);
			}
		}
	}

	/**
	 * Four kinds of picture in cells about 230 blocks across. Snow fields lie low and grainy with dropouts cut square out of them.
	 * The test card steps up and down in bars of colour. Ghost hills are torn sideways along scan lines, a few blocks at a time and now
	 * and then a whole band, and each is repeated a little too far over. Hum bars are long embankments that cross the picture.
	 */
	private static final class Tube extends Land {
		private static final int BASE = 84;
		private final BlockState snow = b("cc:static_snow"), rock = b("cc:raster_rock"), scan = b("cc:scan_block"), bed = b("bedrock"), black = b("black_concrete"),
			dark = b("gray_concrete"), light = b("light_gray_concrete"), white = b("white_concrete"), iron = b("iron_bars"), lamp = b("sea_lantern"), bedrockFloor = b("blackstone");
		private final BlockState[] bars = {b("white_concrete"), b("yellow_concrete"), b("cyan_concrete"), b("lime_concrete"), b("magenta_concrete"), b("red_concrete"), b("blue_concrete")};

		Tube(long seed) {
			super(seed);
		}

		@Override
		public int seaLevel() {
			return 40;
		}

		private static double hill(long seed, double x, double z) {
			return 34 * Math.pow(0.5 + 0.5 * Noise.layers(seed ^ 11, x, z, 120, 3), 1.7) + 8 * Noise.ridge(seed ^ 12, x, z, 60);
		}

		/** Everything one column needs to know about the ground there. */
		private final class Here {
			int kind;
			double blend;
			double h;
			double wave;
			int bar;
			int mark;
			boolean pit;

			Here(int x, int z) {
				Noise.Cell cell = Noise.cell(seed ^ 1, x, z, 230);
				kind = (int) (cell.roll(1) * 4);
				blend = Noise.step(2, 46, cell.edge());
				double base = BASE + 8 * Noise.layers(seed ^ 2, x, z, 300, 3);
				double own;
				switch (kind) {
					case 0 -> {
						own = base - 3 + 6 * Noise.layers(seed ^ 3, x, z, 80, 2);
						Noise.Cell hole = Noise.cell(seed ^ 6, x, z, 120);
						if (hole.roll(1) < 0.45 && blend > 0.7) {
							double w = 5 + hole.roll(2) * 9, d = 4 + hole.roll(3) * 7, dx = Math.abs(x - hole.x()), dz = Math.abs(z - hole.z());
							if (dx < w && dz < d) {
								pit = true;
								own -= 14;
							} else if (dx < w + 2 && dz < d + 2) {
								own += 1;
							}
						} else if (Math.floorMod(Noise.hash(seed ^ 8, x, z), 9) == 0) {
							own += 1;
						}
					}
					case 1 -> {
						int slab = Math.floorDiv(x, 22);
						bar = Math.floorMod(slab, 7);
						own = base + 2 + Math.abs(Math.floorMod(slab, 12) - 6) * 5 + 6 * Noise.layers(seed ^ 16, x, z, 60, 2);
					}
					case 2 -> {
						long row = Noise.hash(seed ^ 13, Math.floorDiv(z, 4), 0);
						double shift = Noise.unit(Noise.hash(seed ^ 14, Math.floorDiv(z, 31), 1)) * 36 - 18;
						if (Math.floorMod(row, 3) == 0) {
							shift += (Noise.unit(row >> 3) - 0.5) * 10;
						}
						own = base + 4 + Math.max(hill(seed, x + shift, z), 0.7 * hill(seed, x + shift - 47, z));
					}
					default -> {
						wave = Math.sin(z / 11.0 + 2.5 * Noise.at(seed ^ 17, x, z, 140));
						own = base + 3 + 9 * wave + 6 * Noise.layers(seed ^ 18, x, z, 170, 2);
					}
				}
				h = Noise.mix(base, own, blend);
				mark = Beat.mark(seed, cell, x, z);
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
			return (int) (Noise.cell(seed ^ 1, x, z, 230).roll(1) * 4);
		}

		@Override
		public void column(Column c) {
			Here h = new Here(c.x, c.z);
			int top = h.top();
			c.set(c.minY, bed);
			c.fill(c.minY + 1, top, rock);
			for (int y = c.minY + 2; y < top - 2; y++) {
				if (Math.floorMod(y + (c.x >> 3), 7) == 0) {
					c.set(y, snow);
				}
			}
			// Sheets of empty ground where two slow fields cross zero, a long way under the picture.
			for (int y = -48; y < top - 10; y += 6) {
				if (Math.abs(Noise.at(seed ^ 31, c.x, y, c.z, 42)) < 0.07 && Math.abs(Noise.at(seed ^ 32, c.x, y, c.z, 42)) < 0.07) {
					c.fill(y, y + 2, b("air"));
				}
			}
			switch (h.kind) {
				case 0 -> {
					c.fill(top - 1, top, h.pit ? black : snow);
					if (h.pit) {
						c.fill(top - 5, top - 2, bedrockFloor);
					}
				}
				case 1 -> c.fill(top - 2, top, bars[h.bar]);
				case 2 -> c.fill(top - 2, top, snow);
				default -> c.fill(top - 2, top, h.wave < -0.3 ? black : h.wave < 0.3 ? dark : light);
			}
			if (h.mark != 0) {
				if ((h.mark & 3) == Beat.STRIP) {
					c.set(top, scan);
				} else {
					c.fill(top + 1, top + (h.mark >> 2), scan);
				}
			}
		}

		private boolean free(int x, int z) {
			return Beat.mark(seed, Noise.cell(seed ^ 1, x, z, 230), x, z) == 0;
		}

		@Override
		public void dress(Dresser d) {
			// Dead pixels in the sky: single blocks and short scan segments with nothing holding them up.
			for (int part = 0; part < 4; part++) {
				d.scatter(1.2, part, (x, y, z) -> {
					int n = d.range(1, 4);
					boolean across = d.random.nextBoolean();
					int top = y + d.range(24, 70);
					for (int i = 0; i < n; i++) {
						d.set(x + (across ? i : 0), top, z + (across ? 0 : i), d.random.nextInt(3) == 0 ? white : light);
					}
				});
			}
			// Snow fields: aerials that nobody took down, a mast with three crossbars and a wire to the ground.
			d.scatter(0.2, 0, (x, y, z) -> {
				if (!free(x, z)) {
					return;
				}
				int h = d.range(12, 26);
				d.post(x, y - 1, z, h, iron);
				for (int i = 0; i < 3; i++) {
					int at = y + h - 3 - i * 4, w = 4 - i;
					d.beam(x - w, at, z, x + w, at, z, 0.5, 0.5, iron);
				}
				d.set(x, y + h, z, lamp);
			});
			d.scatter(0.5, 0, (x, y, z) -> {
				if (free(x, z)) {
					d.spike(x, y, z, 0.9, d.range(2, 5), d.range(-1.0, 1.0), d.range(-1.0, 1.0), snow);
				}
			});
			// Test card: tall single stripes of colour, as if the bars had been pulled up.
			d.scatter(0.3, 1, (x, y, z) -> {
				if (free(x, z)) {
					d.post(x, y - 1, z, d.range(8, 22), bars[Math.floorMod(Math.floorDiv(x, 22), 7)]);
				}
			});
			// Ghost hills: spikes of snow that lean the way the picture was torn.
			d.scatter(0.6, 2, (x, y, z) -> {
				if (free(x, z)) {
					d.spike(x, y, z, d.range(1.0, 2.2), d.range(5, 12), 3.0, 0.0, snow);
				}
			});
			// Hum bars: pylons of dark concrete with a lamp at the top.
			d.scatter(0.18, 3, (x, y, z) -> {
				if (free(x, z)) {
					int h = d.range(14, 30);
					d.post(x, y - 1, z, h, black);
					d.set(x, y + h, z, lamp);
					d.beam(x - 3, y + h - 2, z, x + 3, y + h - 2, z, 0.5, 0.5, iron);
				}
			});
			d.scatter(0.5, 3, (x, y, z) -> {
				if (free(x, z)) {
					d.blob(x, y, z, d.range(2.0, 4.0), d.range(1.0, 2.0), d.range(2.0, 4.0), 0.3, false, white);
				}
			});
		}
	}

	@Override
	protected void content(Kit kit) {
		Acts act = kit.acts();
		kit.block("static_snow", "Static Snow", 0.8, 0, "Grey and white and never settling. Walk on it and it keeps its grain.");
		kit.block("raster_rock", "Raster Rock", 1.6, 0, "Rock laid down in lines. Each line sits a little to the side of the last.");
		kit.block("scan_block", "Scan Block", 1.2, 1, "Here one moment and gone the next. Take one home and it stays put, which is worse.");
		kit.ore("noisestone", "Noisestone", 0, -20, 160, 0, Items.IRON_NUGGET, "The grain that is left when nothing is being said. It hisses a little in the hand.");
		kit.ore("bandwidth", "Bandwidth", 1, -40, 130, 0, Items.COPPER_INGOT, "A bar of whatever room there was. There is less of it each time.");
		kit.ore("phosphor", "Phosphor", 2, -64, 70, 3, Items.GLOWSTONE_DUST, "Green and slow to fade. It keeps the last picture and shows it to anybody who looks.");
		kit.ore("snowglass", "Snowglass", 3, -64, 0, 1, Items.PRISMARINE_CRYSTALS, "Snow that the tube kept warm until it set clear. Do not look through it for long.");
		kit.part("carrier_tone", "Carrier Tone", Items.AMETHYST_SHARD, "A tone with nothing riding on it. Hold it to your ear and it waits for you to say something.");

		kit.armour("scanline", "Scanline", new String[] {"Aerial Crown", "Raster Plate", "Hold Greaves", "Roll Boots"}, 0xB8D8D0, 0.95,
				"Grey as a dead channel with the lines still running. Some of it was never drawn.", SPEED, 15, CRIT_CHANCE, 8)
			.two("Interlaced. +30 Crit Damage and +20 Speed.", CRIT_DAMAGE, 30, SPEED, 20)
			.four("Dropout: on every third beat of this world you fall out of the picture for two seconds. Nothing can see you and you have 220 more Defense.", STRENGTH, 30)
			.always(player -> {
				long now = player.level().getGameTime();
				if (Math.floorMod(Beat.step(now), 3) == 0 && now % Beat.STEP < 20) {
					act.buff(player, "scanline_dropout", 2.2, DEFENSE, 220);
					Acts.effect(player, MobEffects.INVISIBILITY, 2.2, 1);
				}
			}).winged().make();

		kit.gear("vertical_hold", "Vertical Hold", ItemKind.SWORD, true, "The picture rolls and a knob says it will stop. It will not. Turn it anyway.",
			List.of(Kit.click("Roll the Picture", 60, 9, "A lane 12 blocks long cuts for 230. A second later the picture rolls back: whatever it cut is dragged to you and cut for 230 again.", player -> {
				ServerLevel level = player.level();
				Vec3 eye = player.getEyePosition().add(0, -0.4, 0), end = eye.add(player.getLookAngle().scale(12));
				List<LivingEntity> cut = Gear.along(player, eye, end, 1.3);
				cut.forEach(each -> act.strike(player, each, 230));
				Beam.fire(level, eye, end, new Beam.Options(GREEN, 0.3f, 8, true));
				Acts.sound(player, "block.note_block.snare", 1, 0.6);
				Tasks.later(20, () -> {
					Vec3 home = player.position();
					for (LivingEntity each : cut) {
						if (!each.isAlive()) {
							continue;
						}
						if (!Gear.resistsControl(each)) {
							Vec3 way = home.subtract(each.position()).multiply(1, 0, 1);
							each.setDeltaMovement(way.lengthSqr() < 0.1 ? Vec3.ZERO : way.normalize().scale(1.4).add(0, 0.2, 0));
							each.needsSync = true;
						}
						act.strike(player, each, 230);
					}
					Beam.fire(level, end, player.getEyePosition().add(0, -0.4, 0), new Beam.Options(MAGENTA, 0.2f, 8, false));
					Acts.sound(player, "block.note_block.snare", 1, 0.9);
				});
			})), DAMAGE, 205, STRENGTH, 85, CRIT_DAMAGE, 50, SPEED, 10);
		kit.gear("dead_pixel", "Dead Pixel", ItemKind.DAGGER, false, "A single point that stays lit. Everything else about it is hard to see.",
			List.of(Kit.onHit("Burn a Pixel", 0, "Every fifth hit on the same enemy burns a dead pixel into it. It takes 520 more and glows for six seconds.", (player, target) -> {
				int[] count = PIXELS.computeIfAbsent(target, key -> new int[1]);
				count[0]++;
				Sfx.burst(player.level(), target.getEyePosition(), ParticleTypes.ELECTRIC_SPARK, 2, 0.1);
				if (count[0] >= 5) {
					count[0] = 0;
					act.strike(player, target, 520);
					Acts.effect(target, MobEffects.GLOWING, 6, 1);
					Acts.sound(player, "block.note_block.bit", 1, 1.8);
				}
			})), DAMAGE, 120, STRENGTH, 60, CRIT_CHANCE, 25, CRIT_DAMAGE, 70);
		kit.gear("ghost_aerial", "Ghost Aerial", ItemKind.BOW, false, "A long bow of bent antenna. What it hits comes back a second after.",
			List.of(Kit.onHit("Ghosting", 0, "A struck enemy leaves its picture behind. One second later whatever stands where it was is cut for 220.", (player, target) -> {
				ServerLevel level = player.level();
				Vec3 where = target.position();
				Telegraph.circle(level, where, 2.5, 20, CYAN).onFire(() -> {
					Gear.nearby(level, where, 2.5, Gear.enemies(player)).forEach(each -> act.strike(player, each, 220));
					Sfx.burst(level, where.add(0, 1, 0), ParticleTypes.END_ROD, 6, 0.2);
					Acts.sound(level, where, "block.note_block.bell", 1, 0.8);
				});
			})), DAMAGE, 170, STRENGTH, 75, CRIT_CHANCE, 14);
		kit.gear("burn_in_maul", "Burn-In Maul", ItemKind.MACE, false, "A hammer that leaves its own outline on the ground. The outline stays after the ground has gone.",
			List.of(Kit.click("Burn In", 55, 8, "Slams the ground five blocks round for 240 and burns the picture in. For six seconds anything standing in it is cut for 70 every half second.", player -> {
				Vec3 at = player.position().add(com.civilcraft.slayer.Kit.flat(player.getLookAngle()).scale(2.5));
				ServerLevel level = player.level();
				act.blast(player, at, GREEN, 5, 10, 240, hit -> {
					Sfx.burst(level, at, ParticleTypes.ELECTRIC_SPARK, 24, 0.4);
					Acts.sound(level, at, "block.anvil.land", 1, 0.6);
					Acts.patch(player, at, GREEN, 5, 120, each -> act.strike(player, each, 70));
				});
			})), DAMAGE, 240, STRENGTH, 100, DEFENSE, 25);
		kit.gear("rotary_dial", "Rotary Dial", ItemKind.STAFF, false, "Forty channels and one of them is somebody. Every click lands on somebody else.",
			List.of(Kit.click("Cross-talk", 70, 11, "Picks the enemy you aim at and talks through up to six more within nine blocks of each other, cutting each for 150.", player -> {
				LivingEntity first = Gear.aimedEnemy(player, 24);
				if (first == null) {
					first = Gear.nearestEnemy(player, player.position(), 16);
				}
				if (first != null) {
					act.chain(player, first, MAGENTA, 6, 9, 150);
					Acts.sound(player, "block.note_block.pling", 1, 0.5);
				}
			})), DAMAGE, 84, INTELLIGENCE, 224);

		kit.tool(ItemKind.PICKAXE, "aerial_pick", "Aerial Pick", "A telescoping aerial with a pick on the end. It points at things you cannot see.",
			Kit.click("Pick Up a Signal", 30, 20, "Pulls out the aerial. Lines of light run to the three nearest ores of this world within 16 blocks.", player -> {
				ServerLevel level = player.level();
				java.util.Set<Block> ores = new java.util.HashSet<>();
				ores().forEach(ore -> ores.add(Blk.of("cc:" + ore.blockId()).getBlock()));
				BlockPos mid = player.blockPosition();
				List<BlockPos> found = new ArrayList<>();
				for (BlockPos each : BlockPos.betweenClosed(mid.offset(-16, -16, -16), mid.offset(16, 16, 16))) {
					if (ores.contains(level.getBlockState(each).getBlock())) {
						found.add(each.immutable());
					}
				}
				found.sort((a, b) -> Double.compare(a.distSqr(mid), b.distSqr(mid)));
				Vec3 from = player.getEyePosition().add(0, -0.3, 0);
				for (int i = 0; i < Math.min(3, found.size()); i++) {
					Vec3 to = Vec3.atCenterOf(found.get(i));
					for (int k = 0; k < 4; k++) {
						Tasks.later(k * 10, () -> Sfx.line(level, from, to, ParticleTypes.END_ROD, 0.9));
					}
				}
				Acts.sound(player, "block.note_block.bit", 1, 1.2);
			}));
		kit.tool(ItemKind.TOOL_AXE, "cable_axe", "Cable Axe", "Cuts coax in one stroke. Cuts everything else in two.", null, STRENGTH, 12);
		kit.tool(ItemKind.SHOVEL, "tube_spade", "Tube Spade", "For digging through the picture. The picture closes up behind you.", null, DEFENSE, 14);
		kit.tool(ItemKind.HOE, "scan_hoe", "Scan Hoe", "The rows come out straight and one row off.", null, HEALTH, 22);
		kit.tool(ItemKind.FISHING_ROD, "coax_rod", "Coax Rod", "The line is a length of cable. What bites does not seem to mind the signal.", null, INTELLIGENCE, 20);

		kit.charm("hold_knob", "Hold Knob", Items.ECHO_SHARD, "Nobody was meant to touch it. Everybody did.",
			"Stand still for three seconds and you have 90 more Defense until you move.", player -> {
				double[] last = STILL.computeIfAbsent(player.getUUID(), key -> new double[] {player.getX(), player.getZ(), 0});
				boolean still = Math.hypot(player.getX() - last[0], player.getZ() - last[1]) < 0.4;
				last[0] = player.getX();
				last[1] = player.getZ();
				last[2] = still ? last[2] + 1 : 0;
				if (last[2] >= 3) {
					act.buff(player, "hold_knob", 1.5, DEFENSE, 90);
				}
			}, HEALTH, 30, DEFENSE, 10);
		kit.charm("colour_bar_card", "Colour Bar Card", Items.PAPER, "Seven stripes and a note to say they are correct.",
			"Each beat of this world shows another bar. Red gives you 40 Strength, green 40 Defense and blue 15 Speed, in turn.", player -> {
				int bar = Math.floorMod(Beat.step(player.level().getGameTime()), 3);
				if (bar == 0) {
					act.buff(player, "colour_bar", 2.5, STRENGTH, 40);
				} else if (bar == 1) {
					act.buff(player, "colour_bar", 2.5, DEFENSE, 40);
				} else {
					act.buff(player, "colour_bar", 2.5, SPEED, 15);
				}
			}, STRENGTH, 20, SPEED, 6);
		kit.food("valve_soup", "Warm Valve Soup", Items.BEETROOT_SOUP, "Heated by a tube that had given up on the picture. It tastes of dust and a little of home.", "Eat",
			"Heals 30% of your health and gives 60 more Defense for 20 seconds.", 25, player -> {
				Acts.heal(player, 0.3);
				act.buff(player, "valve_soup", 20, DEFENSE, 60);
			}, "minecraft:bowl", 1, "minecraft:redstone", 2);
		kit.food("snow_jar", "Snow Jar", Items.HONEY_BOTTLE, "Snow kept in a jar so that it would stop moving. It did not stop.", "Drink",
			"Gives 50 more Intelligence and 20 more Speed for 30 seconds and puts you out if you are on fire.", 40, player -> {
				act.buff(player, "snow_jar", 30, INTELLIGENCE, 50, SPEED, 20);
				player.clearFire();
			}, "minecraft:glass_bottle", 1, "minecraft:snowball", 4);
		kit.odd("lost_remote", "Lost Remote", Items.CLOCK, "One button is worn flat. It is the one for the next channel.",
			Kit.click("Change Channel", 40, 12, "Steps you 14 blocks where you look and leaves the old picture behind. A second later it goes off for 300 within five blocks.", player -> {
				ServerLevel level = player.level();
				Vec3 old = player.position();
				if (Acts.blink(player, 14)) {
					act.blast(player, old, MAGENTA, 5, 20, 300, hit -> Sfx.burst(level, old.add(0, 1, 0), ParticleTypes.END_ROD, 12, 0.3));
					Acts.sound(player, "block.note_block.bit", 1, 0.5);
				}
			}));

		creatures(kit);
		site("static_relay_mast", "The Relay Mast", 4, "static_viewer", "static_viewer", "static_ghost");
		site("static_listening_hut", "The Listening Hut", 3, "static_ghost", "static_viewer", "static_viewer");
		site("static_studio", "The Studio", 3, "static_ghost", "static_ghost", "static_viewer");
		kit.loot("static_relay_mast", Loot.drop("minecraft:copper_ingot", 3, 9, 0.7), Loot.drop("minecraft:redstone", 4, 12, 0.6), Loot.rare("colour_bar_card", 0.02));
		kit.loot("static_listening_hut", Loot.drop("minecraft:paper", 3, 8, 0.7), Loot.drop("valve_soup", 1, 3, 0.6), Loot.drop("division_scrap", 1, 3, 0.4), Loot.rare("hold_knob", 0.02));
		kit.loot("static_studio", Loot.drop("minecraft:gold_ingot", 3, 10, 0.6), Loot.drop("snow_jar", 1, 3, 0.6), Loot.rare("lost_remote", 0.01));
		kit.loot("static_transmitter_floor", Loot.drop("minecraft:gold_ingot", 4, 12, 0.6), Loot.drop("valve_soup", 2, 4, 0.8));
	}

	private void creatures(Kit kit) {
		viewer = kit.creature(MobType.define("static_viewer", EntityTypes.ZOMBIE).name("Viewer").hp(30).speed(1.0).every(20, mob -> {
			// It is only tuned in on every other beat. In between it is gone.
			if (Math.floorMod(Beat.step(mob.level().getGameTime()), 2) == 0) {
				mob.removeEffect(MobEffects.INVISIBILITY);
			} else {
				Acts.effect(mob, MobEffects.INVISIBILITY, 2.5, 1);
			}
		}), Look.suit("static_viewer").withHead());
		ghost = kit.creature(MobType.define("static_ghost", EntityTypes.STRAY).name("Ghost").hp(24).equip(EquipmentSlot.MAINHAND, "minecraft:bow").every(60, mob -> {
			// It copies. Where you were standing a second and a half ago something is about to be.
			if (mob.getTarget() instanceof ServerPlayer player && player.distanceToSqr(mob) < 900) {
				Vec3 where = player.position();
				Telegraph.circle((ServerLevel) mob.level(), where, 2.8, 30, CYAN).onFire(() -> {
					if (player.isAlive() && player.position().distanceTo(where) <= 2.8) {
						Damage.deal(player, mob, Hit.mob(Vitals.maxHp(player) * 0.1).knockback(0));
					}
				});
				Acts.sound(mob, "block.note_block.bit", 1.2, 0.6);
			}
		}), Look.suit("static_ghost").withHead());
		cutter = kit.creature(MobType.define("static_cutter", EntityTypes.VINDICATOR).name("Jump Cutter").hp(46).speed(1.1).scale(1.15)
			.equip(EquipmentSlot.MAINHAND, "minecraft:iron_axe").every(50, mob -> {
				// It cuts to behind you. The spot is marked first and it only has to be somewhere else.
				if (mob.getTarget() instanceof ServerPlayer player && player.distanceToSqr(mob) > 49 && player.distanceToSqr(mob) < 676) {
					ServerLevel level = (ServerLevel) mob.level();
					Vec3 behind = player.position().subtract(com.civilcraft.slayer.Kit.flat(player.getLookAngle()).scale(3));
					Telegraph.circle(level, behind, 2.4, 24, MAGENTA).onFire(() -> {
						AABB there = mob.getBoundingBox().move(behind.subtract(mob.position()));
						if (!mob.isAlive() || !level.noCollision(mob, there)) {
							return;
						}
						mob.teleportTo(behind.x, behind.y, behind.z);
						if (player.isAlive() && player.position().distanceTo(behind) < 3.2) {
							Damage.deal(player, mob, Hit.mob(Vitals.maxHp(player) * 0.14).knockback(0));
						}
					});
					Acts.sound(mob, "block.note_block.snare", 1.2, 0.7);
				}
			}), Look.suit("static_cutter").withHead());
		local(viewer, 6);
		local(ghost, 4);
		hunter(cutter);
		body = kit.creature(CopyBoss.body("static_carrier_wave", "The Carrier Wave", EntityTypes.ZOMBIE, 2.6), null);
	}

	@Override
	public CopyBoss boss(ServerLevel level, Vec3 centre, int participants) {
		return new CarrierWave(this, level, centre, participants);
	}

	/**
	 * The Carrier Wave: the signal that was left on after everything it carried had stopped. It is only there on the beat. Its body is
	 * drawn as a standing wave and goes out between beats, and while it is out nothing touches it. It sweeps the floor in scan lines,
	 * strikes where you were a moment ago, scatters noise, tears the floor in rows, crosses the lines and in the end turns three
	 * quarters of the floor to dead air.
	 */
	private static final class CarrierWave extends CopyBoss {
		private Body shown;
		private boolean there;

		CarrierWave(Copy copy, ServerLevel level, Vec3 centre, int participants) {
			super(copy, body, level, centre, participants, rare("hold_knob", 0.08), rare("lost_remote", 0.04));
			basicAttack(pct(10), 1.6);
			move(scanLine(), 1.5, 12);
			move(ghosting(), 1.2, 10);
			move(noiseBurst(), 1.4, 9);
			move(lanes("Tear", MAGENTA, 4.0, 17, target -> {
				List<Vec3> ends = new ArrayList<>();
				for (int i = 0; i < 4; i++) {
					double z = (i - 1.5) * 12, from = -26 + (i % 2) * 24;
					ends.add(centre().add(from, 0, z));
					ends.add(centre().add(from + 28, 0, z));
				}
				return ends;
			}), 1.6, 11);
			move(circles("Crossed Lines", CYAN, 4, 15, Blk.of("cc:scan_block"), target -> {
				List<Vec3> spots = new ArrayList<>(round(boss().position(), 4, 13, boss().getRandom().nextDouble() * 6));
				spots.add(target.position());
				return spots;
			}), 1.5, 9);
			move(channelChange().fromPhase(2), 2.0, 14);
			move(deadAir().fromPhase(3), 2.0, 20);
			phase(0.6, () -> {
				say("&7The picture tears across.");
				call(ghost, 2, 9);
			});
			phase(0.3, () -> {
				say("&7Nothing is on. Something is still sending.");
				call(viewer, 3, 9);
			});
		}

		/** There for two beats in three at first and one in two later. */
		private boolean tuned() {
			int step = Beat.step(level().getGameTime());
			return phase() <= 1 ? Math.floorMod(step, 3) != 2 : Math.floorMod(step, 4) < 2;
		}

		@Override
		protected double damageTakenScale() {
			return there ? 1 : 0;
		}

		@Override
		protected void tickBody() {
			boolean now = tuned();
			if (now != there) {
				there = now;
				show();
				Acts.sound(boss(), "block.note_block.bit", 1.5, now ? 1.6 : 0.5);
			}
		}

		private void show() {
			if (shown != null) {
				shown.stop();
			}
			shown = there ? build() : null;
			if (shown != null) {
				shown.start();
			}
		}

		/** Rows are struck one after another down the floor, and what has been struck is safe. */
		private Move scanLine() {
			return Move.of("Scan Line", (fight, target, windup) -> {
				Vec3 mid = centre();
				boolean across = boss().getRandom().nextBoolean();
				int way = boss().getRandom().nextBoolean() ? 1 : -1;
				for (int i = 0; i < 7; i++) {
					double off = (i - 3) * 8.0 * way;
					Vec3 from = across ? mid.add(-26, 0, off) : mid.add(off, 0, -26), to = across ? mid.add(26, 0, off) : mid.add(off, 0, 26);
					int n = i;
					fight.after(i * 12, () -> {
						Telegraph mark = Telegraph.line(level(), from, to, 4.5, windup, CYAN);
						fight.mark(mark, () -> {
							fight.hit(mark, pct(13), 0.6, from);
							Acts.sound(boss(), "block.note_block.hat", 1.2, 0.6 + n * 0.1);
						});
					});
				}
			});
		}

		/** After the wind-up it marks where everyone is standing and strikes there a moment later. */
		private Move ghosting() {
			return Move.of("Ghosting", (fight, target, windup) -> {
				Acts.sound(boss(), "block.note_block.bell", 1.5, 0.5);
				fight.after(windup, () -> {
					for (Vec3 at : everyone()) {
						Telegraph mark = Telegraph.circle(level(), at, 3.4, 30, MAGENTA);
						fight.mark(mark, () -> {
							fight.hit(mark, pct(18), 0.6, at);
							Sfx.burst(level(), at.add(0, 1, 0), ParticleTypes.END_ROD, 8, 0.2);
						});
					}
				});
			});
		}

		/** Snow: a scatter of small marks across the floor, each going off at its own time. */
		private Move noiseBurst() {
			return Move.of("Noise Burst", (fight, target, windup) -> {
				List<Vec3> spots = new ArrayList<>(everyone());
				for (int i = 0; i < 14; i++) {
					double a = boss().getRandom().nextDouble() * Math.PI * 2, r = Math.sqrt(boss().getRandom().nextDouble()) * 24;
					spots.add(centre().add(Math.cos(a) * r, 0, Math.sin(a) * r));
				}
				for (int i = 0; i < spots.size(); i++) {
					Vec3 at = spots.get(i);
					fight.after(i * 4, () -> {
						Telegraph mark = Telegraph.circle(level(), at, 3.0, windup, GREY);
						fight.mark(mark, () -> {
							fight.hit(mark, pct(9), 0.4, at);
							Sfx.burst(level(), at.add(0, 0.5, 0), ParticleTypes.WHITE_ASH, 10, 0.3);
						});
					});
				}
			});
		}

		/** Three of the four quarters round it are struck. The one left is the channel that is still on. */
		private Move channelChange() {
			return Move.of("Channel Change", (fight, target, windup) -> {
				Vec3 at = boss().position();
				int quiet = boss().getRandom().nextInt(4);
				double turn = boss().getRandom().nextDouble() * Math.PI / 2;
				for (int q = 0; q < 4; q++) {
					double a = turn + q * Math.PI / 2;
					Telegraph mark = Telegraph.cone(level(), at, new Vec3(Math.cos(a), 0, Math.sin(a)), 84, 34, windup, q == quiet ? 0xFFFFFF : MAGENTA);
					if (q == quiet) {
						fight.mark(mark, () -> {
						});
					} else {
						fight.mark(mark, () -> fight.hit(mark, pct(30), 1.0, at));
					}
				}
				Acts.sound(boss(), "block.note_block.pling", 2, 0.5);
			});
		}

		/** Everyone not standing in one of the three lit circles is struck when the picture goes. */
		private Move deadAir() {
			return Move.of("Dead Air", (fight, target, windup) -> {
				List<Vec3> safe = round(centre(), 3, 13, boss().getRandom().nextDouble() * 6);
				for (Vec3 at : safe) {
					fight.mark(Telegraph.circle(level(), at, 4.0, windup, 0xFFFFFF), () -> {
					});
				}
				say("&7Get into the picture.");
				Acts.sound(boss(), "block.note_block.bass", 3, 0.5);
				fight.after(windup, () -> {
					for (ServerPlayer player : fight.present()) {
						if (safe.stream().noneMatch(at -> at.distanceTo(player.position()) <= 4.0)) {
							Damage.deal(player, boss(), Hit.mob(fight.damage(pct(36))).knockback(0));
						}
					}
					Sfx.circle(level(), centre().add(0, 0.5, 0), 20, ParticleTypes.WHITE_ASH, 80);
					Acts.sound(boss(), "block.glass.break", 3, 0.5);
				});
			});
		}

		@Override
		protected void dress() {
			hideBody(boss());
			there = tuned();
			show();
			onCleanup(() -> {
				if (shown != null) {
					shown.stop();
				}
			});
		}

		/** Two waves in step and out of it, one over the other, standing on a transmitter box with a dish on top. */
		private Body build() {
			BlockState glass = Blk.of("light_blue_stained_glass"), white = Blk.of("white_concrete"), cyan = Blk.of("cyan_concrete"), magenta = Blk.of("magenta_concrete"),
				dark = Blk.of("black_concrete"), lamp = Blk.of("sea_lantern"), iron = Blk.of("iron_block"), scan = Blk.of("cc:scan_block");
			Body wave = Body.on(boss())
				.block(dark, 0, 0.7, 0, 3.4f, 1.4f, 3.4f).block(scan, 0, 1.65, 0, 2.4f, 0.5f, 2.4f).block(iron, 0, 2.2, 0, 1.2f, 0.7f, 1.2f)
				.block(lamp, 0, 1.0, 1.72, 1.4f, 0.4f, 0.12f)
				.block(glass, 0, 7.0, 0, 3.8f, 8.4f, 0.4f);
			for (int i = 0; i < 12; i++) {
				double y = 2.8 + i * 0.7, a = Math.sin(i * 0.8) * 1.5;
				wave.block(i % 2 == 0 ? cyan : white, a, y, 0, 1.0f, 0.7f, 1.0f).block(i % 2 == 0 ? magenta : lamp, -a, y, 0, 1.0f, 0.7f, 1.0f);
			}
			return wave.block(iron, 0, 11.6, 0, 0.4f, 2.4f, 0.4f).block(white, 0, 12.9, 0, 3.4f, 0.3f, 3.4f).block(lamp, 0, 13.3, 0, 0.8f, 0.5f, 0.8f);
		}
	}
}
