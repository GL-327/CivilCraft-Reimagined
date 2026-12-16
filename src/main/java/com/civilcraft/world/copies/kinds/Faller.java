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
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.protocol.game.ClientboundSetEntityMotionPacket;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

/**
 * Copy 46, The Faller. One cliff with no top and no bottom. The copy is a row of gorges 240 blocks apart in Z. Between them stand slabs
 * of solid rock, and in each gorge the town wall carries shelves of seven heights while the far wall carries narrow trails. Every
 * column has at most one shelf, so the ground is single valued and a structure can ask what it stands on. Shelves are joined by
 * rope ladders and by rope bridges where both walls stand level, a net hangs under every bridge and a catch of cobweb and slime
 * lies on the bottom. A man who fell in 1998 still falls past, every four minutes, and the wall keeps a hand under anyone who
 * falls after him.
 */
public final class Faller extends Copy {
	private static final String[] PARTS = {"ledge_gardens", "hawser_reach", "slate_face", "cloud_decks"};
	/** Distance between gorges, the width of one gorge, the width of a town cell and of a trail cell. */
	private static final int P = 240, G = 136, WB = 96, WA = 64;
	/** Height of the lowest shelf and the gap between shelves, and the height of the bottom net. */
	private static final int LOW = -10, TIER = 44, TOP = 6, NET = -50;
	private static final int NONE = Integer.MIN_VALUE;
	private static final int EVERY = 4800;
	private static final int ROPE = 0xD8B070;
	private static final int PALE = 0xE8F0F6;
	private static final int SLATE = 0x5C6878;
	private static final String[] SAYS = {"Sorry!", "Excuse me.", "Mind your heads!", "Is it Tuesday?", "Thank you, that is kind.", "Not again.", "Hello! Goodbye!", "Is anyone coming?"};
	private static final Map<UUID, Long> PASSED = new HashMap<>();
	private static MobType ropehand;
	private static MobType spotter;
	private static MobType passer;
	private static MobType body;

	public Faller() {
		super("46", "The Faller", -43, 0xC9A66B);
	}

	@Override
	public String arrival() {
		return "Reading: down. A man has just gone past and said sorry.";
	}

	@Override
	public List<String> biomes() {
		return List.of(PARTS);
	}

	@Override
	public List<String> rock() {
		return List.of("cc:cliffrock", "cc:ledge_flag", "cc:cloud_chalk");
	}

	@Override
	public String bossPlace() {
		return "faller_last_ledge";
	}

	@Override
	public int siteSpacing() {
		return P;
	}

	/** Structures may hang a little over the edge of a shelf: the shelf is the only ground there is. */
	@Override
	public boolean floats() {
		return true;
	}

	/** A structure stands on the top of a shelf and never between two. */
	@Override
	public int level(int y) {
		return LOW + TIER * (int) Math.clamp(Math.round((y - LOW) / (double) TIER), 0, TOP);
	}

	@Override
	public Land land(long seed, Ground original) {
		return new Gorges(seed);
	}

	/**
	 * Once a second for each person. The wall catches anyone who has fallen a long way, and every four minutes of the world's clock a
	 * man falls past the ledge, in the middle of the gorge, saying something polite.
	 */
	@Override
	public void breathe(ServerPlayer player, ServerLevel level) {
		long now = level.getGameTime();
		if (!player.onGround() && !player.isInWater() && player.fallDistance > 12) {
			Acts.effect(player, MobEffects.SLOW_FALLING, 7, 0);
			Acts.sound(player, "item.elytra.flying", 1.0, 0.8);
			Txt.actionBar(player, "&7The wall puts a hand under you.");
		}
		long cycle = now / EVERY;
		if (now % EVERY < 20 && !Long.valueOf(cycle).equals(PASSED.get(player.getUUID()))) {
			PASSED.put(player.getUUID(), cycle);
			passBy(player, level, cycle);
		}
	}

	/** He starts high over the gorge's middle and goes by at a walking pace for a man in his position, loudly. */
	private static void passBy(ServerPlayer player, ServerLevel level, long cycle) {
		int t = Math.floorMod(player.getBlockZ(), P);
		double middle = player.getBlockZ() - t + G * 0.5;
		String line = SAYS[(int) Math.floorMod(cycle * 7 + player.getUUID().hashCode(), (long) SAYS.length)];
		Txt.send(player, "&7Somebody goes past. &f\"" + line + "\"");
		Acts.sound(player, "entity.phantom.swoop", 2.0, 0.6);
		if (t >= G || Math.abs(player.getZ() - middle) > 70) {
			return;
		}
		double x = player.getX() + level.getRandom().nextInt(13) - 6, z = middle;
		double from = Math.min(player.getY() + 90, 300);
		Mob man = Mobs.spawn(passer, level, new Vec3(x, from, z));
		man.setNoAi(true);
		man.setNoGravity(true);
		man.setPermanentlyInvulnerable(true);
		man.setSilent(true);
		man.addTag("faller_passer");
		falling(man, level, x, from, z, 0);
	}

	private static void falling(Mob man, ServerLevel level, double x, double y, double z, int step) {
		if (!man.isAlive() || y < -56 || step > 260) {
			man.discard();
			return;
		}
		man.teleportTo(x, y, z);
		man.setDeltaMovement(0, -0.9, 0);
		if (step % 6 == 0) {
			Sfx.burst(level, new Vec3(x, y + 1, z), ParticleTypes.CLOUD, 3, 0.05);
		}
		if (step % 40 == 0) {
			Acts.sound(level, new Vec3(x, y, z), "entity.villager.no", 1.5, 0.7);
		}
		Tasks.later(1, () -> falling(man, level, x, y - 0.9, z, step + 1));
	}

	/**
	 * A row of gorges. In each the town wall (high Z) stands at the back of a shelf 50 to 68 blocks deep and the far wall carries trails
	 * 12 to 26 deep. A shelf is a thick plate at the wall that thins as it comes out, so under it is only air. Its height is the tier of
	 * the cell it is in, and tiers change slowly along the wall so that neighbours differ by one at most.
	 */
	private static final class Gorges extends Land {
		private final BlockState rock = b("cc:cliffrock"), flag = b("cc:ledge_flag"), weave = b("cc:hawser_weave"), chalk = b("cc:cloud_chalk"), grass = b("grass_block"),
			bed = b("bedrock"), slime = b("slime_block"), web = b("cobweb"), air = b("air"), north = b("ladder[facing=north]"), south = b("ladder[facing=south]"),
			plank = b("bamboo_planks"), fence = b("bamboo_fence"), post = b("stripped_bamboo_block"), chain = b("iron_chain[axis=y]"), lantern = b("lantern"),
			hung = b("lantern[hanging=true]"), hay = b("hay_block"), barrel = b("barrel[facing=up]"), fern = b("fern"), spruce = b("spruce_log[axis=y]"),
			needles = b("spruce_leaves[persistent=true]");

		Gorges(long seed) {
			super(seed);
		}

		@Override
		public int seaLevel() {
			return -40;
		}

		private static double sq(double v) {
			return v * v;
		}

		private static int yOf(int tier) {
			return LOW + TIER * tier;
		}

		private int tierAt(double x) {
			return (int) Math.clamp(Math.round(3 + 3.1 * Noise.at(seed ^ 0x46, x, 0, 900)), 0, TOP);
		}

		private int cellB(int x) {
			return Math.floorDiv(x, WB);
		}

		private int tierB(int x) {
			return tierAt(cellB(x) * WB + WB / 2.0);
		}

		private int cellA(int x) {
			return Math.floorDiv(x + 32, WA);
		}

		private int tierA(int x) {
			return tierAt(cellA(x) * WA - 32 + WA / 2.0);
		}

		/** How far the town shelf comes out at this X. It pinches to a neck at the edge of its cell. */
		private double depthB(int x) {
			int i = cellB(x), edge = Math.min(x - i * WB, i * WB + WB - 1 - x);
			double base = 50 + 18 * Noise.unit(Noise.hash(seed, i, 5));
			return Noise.mix(9, base, Noise.step(0, 16, edge)) + 2.5 * Noise.at(seed ^ 2, x, 0, 11);
		}

		private double depthA(int x) {
			int i = cellA(x), local = x + 32, edge = Math.min(local - i * WA, i * WA + WA - 1 - local);
			double base = 12 + 14 * Noise.unit(Noise.hash(seed, i, 6));
			return Noise.mix(6, base, Noise.step(0, 12, edge)) + 1.5 * Noise.at(seed ^ 3, x, 0, 9);
		}

		/** The top of the shelf under a spot, with {@code margin} blocks of leeway past the edge of a town shelf, or NONE. */
		private int ledgeY(int x, int z, int margin) {
			int t = Math.floorMod(z, P);
			if (t >= G) {
				return NONE;
			}
			if (G - 1 - t < depthB(x) + margin) {
				return yOf(tierB(x));
			}
			return t < depthA(x) ? yOf(tierA(x)) : NONE;
		}

		/** Where there is no ground there is an answer far under the sea level that jumps about, so nothing is ever sited on it. */
		@Override
		public int surface(int x, int z) {
			int y = ledgeY(x, z, 6);
			return y != NONE ? y : -104 - (int) (Noise.unit(Noise.hash(seed, Math.floorDiv(x, 6), Math.floorDiv(z, 6), 9)) * 360);
		}

		@Override
		public int biome(int x, int z) {
			return (int) (Noise.cell(seed ^ 1, x, 0, 300).roll(1) * 4);
		}

		/** From and to of a rope ladder up the wall at this X, or null. A long one runs from the bottom net, a short one joins a shelf to a higher neighbour. */
		private int[] ladder(int x, boolean town) {
			int w = town ? WB : WA, local = town ? x - cellB(x) * WB : x + 32 - cellA(x) * WA;
			int mine = town ? tierB(x) : tierA(x);
			if (local == 8) {
				return new int[] {NET + 1, yOf(mine) + 1};
			}
			if (local == w - 1 || local == 0) {
				int next = town ? tierB(x + (local == 0 ? -1 : 1)) : tierA(x + (local == 0 ? -1 : 1));
				if (next > mine) {
					return new int[] {yOf(mine) + 1, yOf(next) + 1};
				}
			}
			return null;
		}

		@Override
		public void column(Column c) {
			int x = c.x, z = c.z, t = Math.floorMod(z, P);
			c.set(c.minY, bed);
			if (t >= G) {
				slab(c, t);
				return;
			}
			c.fill(c.minY + 1, c.minY + 2, slime);
			c.set(NET, web);
			int top = NONE, thick = 0, u = 0;
			boolean town = false;
			double depth = 0;
			int uB = G - 1 - t;
			double dB = depthB(x);
			if (uB < dB) {
				top = yOf(tierB(x));
				thick = (int) (4 + 13 * sq(1 - uB / dB));
				town = true;
				u = uB;
				depth = dB;
			} else {
				double dA = depthA(x);
				if (t < dA) {
					top = yOf(tierA(x));
					thick = (int) (3 + 9 * sq(1 - t / dA));
					u = t;
					depth = dA;
				}
			}
			if (top != NONE) {
				int kind = biome(x, z);
				c.fill(top - thick + 1, top - 1, rock);
				c.set(top, kind == 0 ? grass : kind == 1 ? weave : kind == 3 ? chalk : flag);
				if (u == 0) {
					int[] rungs = ladder(x, town);
					if (rungs != null) {
						c.fill(rungs[0], rungs[1], town ? north : south);
					}
				}
				return;
			}
			bridge(c, x, t);
		}

		/** A slab of rock the whole height of the world, with rooms in it and bands of flag. */
		private void slab(Column c, int t) {
			c.fill(c.minY + 1, c.maxY, rock);
			for (int y = c.minY + 2; y < c.maxY; y++) {
				if (Math.floorMod(y * 5 + ((c.x * 3 + c.z * 7) >> 3), 41) < 3) {
					c.set(y, flag);
				}
			}
			if (t >= G + 8 && t <= P - 9) {
				for (int y = -48; y < 290; y += 4) {
					if (Noise.at(seed ^ 41, c.x, y, c.z, 26) > 0.52) {
						c.fill(y, y + 3, air);
					}
				}
			}
		}

		/** Where both walls stand at one height there is a bridge of three planks with a rail, a lamp every ten blocks and a net twelve blocks under it. */
		private void bridge(Column c, int x, int t) {
			int k = Math.floorDiv(x + 28, 112), bx = k * 112 + 28, dx = Math.abs(x - bx);
			if (dx > 4 || tierB(bx) != tierA(bx)) {
				return;
			}
			int y = yOf(tierB(bx));
			int from = (int) Math.ceil(depthA(bx)), to = G - 1 - (int) Math.ceil(depthB(bx));
			if (t < from - 1 || t > to + 1) {
				return;
			}
			c.set(y - 14, web);
			if (dx <= 1) {
				if (Noise.unit(Noise.hash(seed, x, t, 3)) > 0.05) {
					c.set(y, plank);
				}
			} else if (dx == 2) {
				c.set(y + 1, fence);
				if (t % 10 == 0) {
					c.fill(y + 1, y + 2, post);
					c.set(y + 3, lantern);
				}
			}
		}

		@Override
		public void dress(Dresser d) {
			d.scatter(1.6, -1, (x, y, z) -> {
				int top = ledgeY(x, z, 0);
				if (top == NONE) {
					return;
				}
				int kind = biome(x, z);
				int ground = top + 1;
				switch (kind) {
					case 0 -> {
						if (d.random.nextInt(3) == 0) {
							d.conifer(x, ground, z, d.range(7, 13), 3.0, spruce, needles);
						} else {
							d.patch(x, ground, z, 4, 8, fern);
						}
					}
					case 1 -> {
						d.post(x, ground, z, d.range(3, 6), post);
						d.set(x, ground + 6, z, lantern);
						d.set(x + 1, ground, z, hay);
						if (d.random.nextBoolean()) {
							d.set(x + 1, ground + 1, z, hay);
						}
						int len = d.range(8, 22);
						d.hang(x + 2, top - 2, z, len, chain);
						d.set(x + 2, top - 2 - len, z, hung);
					}
					case 2 -> d.spike(x, ground, z, 1.3, d.range(4, 10), d.range(-1.5, 1.5), d.range(-1.5, 1.5), rock);
					default -> d.blob(x, ground, z, d.range(2.0, 4.0), d.range(1.2, 2.2), d.range(2.0, 4.0), 0.3, false, chalk);
				}
				if (d.random.nextInt(8) == 0) {
					d.set(x - 1, ground, z + 1, barrel);
				}
			});
		}
	}

	@Override
	protected void content(Kit kit) {
		Acts act = kit.acts();
		kit.block("cliffrock", "Cliffrock", 1.4, 0, "Dark rock in long sheets. It has been looked at from the side for a very long time.");
		kit.block("ledge_flag", "Ledge Flag", 1.2, 0, "Flat stone trimmed to fit a shelf. Somebody ran a line along it first.");
		kit.block("hawser_weave", "Hawser Weave", 0.8, 0, "Rope laid in rows until it was a floor. It holds.");
		kit.block("cloud_chalk", "Cloud Chalk", 0.9, 0, "White and soft and cold. The crews wrote the day's count on it.");
		kit.ore("ledgestone", "Ledgestone", 0, -20, 300, 0, Items.CLAY_BALL, "Pale stone from the underside of a shelf. The shelf was fine until it was mined.");
		kit.ore("gravitite", "Gravitite", 1, -60, 140, 0, Items.IRON_NUGGET, "Heavy for its size and heavier the longer it is held. It pulls toward the bottom.");
		kit.ore("ropecoal", "Ropecoal", 2, -20, 220, 0, Items.COAL, "Black fibre in a seam. It burns slowly and smells of tar and of a long day.");
		kit.ore("windlass_iron", "Windlass Iron", 3, 90, 310, 2, Items.IRON_INGOT, "Iron the crews cranked out of the high rock. The grain runs in turns.");
		kit.part("loose_end", "The Loose End", Items.LEAD, "The end of a rope that was not tied to anything. It has been a long way and says nothing.");

		kit.armour("belayer", "Belayer", new String[] {"Lamp Cap", "Belay Harness", "Coil Greaves", "Crampon Boots"}, 0xC9A66B, 1.0,
				"Webbing and rope and a cape cut from a tent. The crews wore it to be hauled up by somebody else.", HEALTH, 40, DEFENSE, 10)
			.two("Slack. +50 Health and +20 Speed.", HEALTH, 50, SPEED, 20)
			.four("Brake: whenever you fall faster than you can run you float down instead. Height: you have 1 more Strength for every 3 blocks you stand above the bottom net, up to 90. Spread: sneak to open the cape for six seconds and glide where you look.", STRENGTH, 40)
			.always(player -> {
				if (!player.onGround() && player.getDeltaMovement().y < -0.7) {
					Acts.effect(player, MobEffects.SLOW_FALLING, 2, 0);
				}
				act.buff(player, "belayer_height", 1.5, STRENGTH, (int) Math.min(90, Math.max(0, (player.getY() + 50) / 3)));
			})
			.on(1, Kit.sneak("Spread", 25, 18, "With the whole set worn, opens the cape for six seconds. You glide where you look and cannot fall.", player -> {
				if (Gear.setForm(player, "belayer") <= 0) {
					return;
				}
				Acts.sound(player, "item.elytra.flying", 1.4, 1.0);
				for (int i = 0; i < 60; i++) {
					int step = i;
					Tasks.later(i * 2, () -> {
						if (!player.isAlive() || step > 3 && player.onGround()) {
							return;
						}
						Vec3 look = player.getLookAngle();
						double up = step == 0 ? 0.7 : Math.max(look.y * 0.4, -0.06);
						player.setDeltaMovement(look.x * 0.7, up, look.z * 0.7);
						player.connection.send(new ClientboundSetEntityMotionPacket(player));
						player.resetFallDistance();
					});
				}
			})).winged().make();

		kit.gear("fall_line", "Fall Line", ItemKind.SWORD, true, "The edge is straight and always points the same way. That way is down.",
			List.of(Kit.click("Let Go", 60, 9, "Throws you up and lets go. You come straight back down and everything within five blocks of where you land is cut for 380 and flung off its feet.", player -> {
				ServerLevel level = player.level();
				Vec3 m = player.getDeltaMovement();
				player.setDeltaMovement(m.x, 1.1, m.z);
				player.connection.send(new ClientboundSetEntityMotionPacket(player));
				Acts.sound(player, "entity.breeze.wind_burst", 1.2, 0.8);
				boolean[] done = new boolean[1];
				Tasks.later(9, () -> {
					if (player.isAlive()) {
						player.setDeltaMovement(0, -2.6, 0);
						player.connection.send(new ClientboundSetEntityMotionPacket(player));
					}
				});
				for (int i = 12; i <= 40; i += 2) {
					int at = i;
					Tasks.later(i, () -> {
						if (done[0] || !player.isAlive() || at < 40 && !player.onGround()) {
							return;
						}
						done[0] = true;
						Vec3 here = player.position();
						Gear.nearby(level, here, 5, Gear.enemies(player)).forEach(each -> {
							act.strike(player, each, 380);
							if (!Gear.resistsControl(each)) {
								Vec3 away = each.position().subtract(here).multiply(1, 0, 1);
								away = away.lengthSqr() < 0.01 ? new Vec3(1, 0, 0) : away.normalize();
								each.setDeltaMovement(away.x * 1.1, 0.7, away.z * 1.1);
								each.needsSync = true;
							}
						});
						Sfx.circle(level, here.add(0, 0.3, 0), 5, ParticleTypes.CLOUD, 30);
						Acts.sound(level, here, "entity.iron_golem.damage", 1.5, 0.5);
					});
				}
			})), DAMAGE, 204, STRENGTH, 90, CRIT_DAMAGE, 40);
		kit.gear("grapple_bow", "Hawser Bow", ItemKind.BOW, false, "The string is the thin end of a rope that is wound inside the stave. It pays out.",
			List.of(Kit.swing("Grapple", 30, 6, "Fires the line where you look, up to 40 blocks. What is there is cut for 250. Then the line draws you to it and you fall like a leaf for four seconds.", player -> {
				ServerLevel level = player.level();
				Vec3 eye = player.getEyePosition(), to = Acts.aim(player, 40);
				Gear.nearby(level, to, 2.5, Gear.enemies(player)).forEach(each -> act.strike(player, each, 250));
				Vec3 way = to.subtract(player.position());
				double dist = way.length();
				if (dist > 2) {
					Vec3 go = way.normalize().scale(Math.min(2.0, dist * 0.12));
					player.setDeltaMovement(go.x, go.y + 0.35, go.z);
					player.connection.send(new ClientboundSetEntityMotionPacket(player));
					Acts.effect(player, MobEffects.SLOW_FALLING, 4, 0);
				}
				Beam.fire(level, eye.add(0, -0.3, 0), to, new Beam.Options(ROPE, 0.12f, 10, true));
				Acts.sound(player, "entity.fishing_bobber.retrieve", 1.2, 0.8);
			})), DAMAGE, 176, STRENGTH, 75, CRIT_CHANCE, 12);
		kit.gear("counterweight", "Counterweight", ItemKind.MACE, false, "A sack of rock on a haft. It goes down so something else can go up.",
			List.of(Kit.click("Haul", 55, 10, "Everything within five blocks is thrown 12 blocks up and cut for 150. If it comes down within four seconds it is cut for 300 more when it lands.", player -> {
				ServerLevel level = player.level();
				Vec3 at = player.position();
				Gear.nearby(level, at, 5, Gear.enemies(player)).forEach(each -> {
					act.strike(player, each, 150);
					if (Gear.resistsControl(each)) {
						return;
					}
					each.setDeltaMovement(0, 1.9, 0);
					each.needsSync = true;
					boolean[] landed = new boolean[1];
					for (int i = 1; i <= 8; i++) {
						Tasks.later(20 + i * 8, () -> {
							if (!landed[0] && each.isAlive() && each.onGround()) {
								landed[0] = true;
								act.strike(player, each, 300);
								Sfx.burst(level, each.position().add(0, 0.2, 0), ParticleTypes.CLOUD, 10, 0.2);
							}
						});
					}
				});
				Sfx.circle(level, at.add(0, 0.3, 0), 5, ParticleTypes.CLOUD, 30);
				Acts.sound(player, "entity.iron_golem.attack", 1.4, 0.6);
			})), DAMAGE, 236, STRENGTH, 100, DEFENSE, 25);
		kit.gear("datum_pole", "Datum Pole", ItemKind.STAFF, false, "A survey pole. Whatever it is held against is declared the same height as the one who holds it.",
			List.of(Kit.click("Level Off", 70, 12, "Brings every enemy within 16 blocks to your height. What was above you is dropped and what was below is hoisted. Each is cut for 280 and held almost still for two seconds.", player -> {
				ServerLevel level = player.level();
				Vec3 at = player.position();
				Gear.nearby(level, at, 16, Gear.enemies(player)).forEach(each -> {
					act.strike(player, each, 280);
					double dy = at.y - each.getY();
					if (Math.abs(dy) > 1.5 && !Gear.resistsControl(each)) {
						each.setDeltaMovement(0, Math.clamp(dy * 0.25, -2.2, 1.6), 0);
						each.needsSync = true;
					}
					Acts.effect(each, MobEffects.SLOWNESS, 2, 6);
					Sfx.burst(level, each.position().add(0, 1, 0), ParticleTypes.END_ROD, 6, 0.1);
				});
				Sfx.circle(level, at.add(0, 0.2, 0), 16, ParticleTypes.END_ROD, 60);
				Acts.sound(player, "block.chain.place", 1.4, 0.7);
			})), DAMAGE, 84, INTELLIGENCE, 224);
		kit.gear("piton", "Piton", ItemKind.DAGGER, false, "An iron spike with an eye. It is driven in so something can be hung from it, and it will do for the something.",
			List.of(Kit.onHit("Dead Weight", 0, "Anything you hit that is not standing on the ground is cut for 220 more.", (player, target) -> {
				if (!target.onGround()) {
					act.strike(player, target, 220);
					Sfx.burst(player.level(), target.getEyePosition(), ParticleTypes.CRIT, 8, 0.2);
				}
			})), DAMAGE, 128, STRENGTH, 70, CRIT_CHANCE, 25);

		kit.tool(ItemKind.PICKAXE, "arrest_pick", "Arrest Pick", "A pick with a long hooked beak. It is for the one moment where you stop being a person falling.",
			Kit.click("Self Arrest", 30, 14, "Digs in. Your fall stops dead and for six seconds you cannot fall faster than a leaf.", player -> {
				player.setDeltaMovement(0, 0, 0);
				player.connection.send(new ClientboundSetEntityMotionPacket(player));
				player.resetFallDistance();
				Acts.effect(player, MobEffects.SLOW_FALLING, 6, 0);
				Sfx.burst(player.level(), player.position().add(0, 1, 0), ParticleTypes.CRIT, 12, 0.3);
				Acts.sound(player, "block.stone.hit", 1.4, 0.7);
			}));
		kit.tool(ItemKind.TOOL_AXE, "hawser_axe", "Hawser Axe", "A short axe for a rope that has to go now.", null, STRENGTH, 12);
		kit.tool(ItemKind.SHOVEL, "ledge_spade", "Ledge Spade", "Square and narrow. It is for a shelf, where there is room for one and a half people.", null, DEFENSE, 14);
		kit.tool(ItemKind.HOE, "terrace_hoe", "Terrace Hoe", "Takes a strip of soil from the wall and lays it on the ledge. Beans, mostly.", null, HEALTH, 22);
		kit.tool(ItemKind.FISHING_ROD, "belay_line", "Belay Line", "A rod and a very long line. Whatever it brings up has come a long way.", null, INTELLIGENCE, 20);

		kit.charm("spare_rope", "Spare Rope", Items.LEAD, "Forty fathoms, coiled small. Everyone carried one and nobody ever got it out in time.",
			"While you are in the air you have 60 more Defense and 20 more Speed.", player -> {
				if (!player.onGround()) {
					act.buff(player, "spare_rope", 1.5, DEFENSE, 60, SPEED, 20);
				}
			}, HEALTH, 30, SPEED, 5);
		kit.charm("carabiner", "Carabiner", Items.IRON_NUGGET, "A clip that shuts by itself. It has opened exactly once.",
			"You take no damage from falls. While you sneak you mend 1% of your health every two seconds.", player -> {
				if (!player.onGround() && player.getDeltaMovement().y < -0.8) {
					Acts.effect(player, MobEffects.SLOW_FALLING, 2, 0);
				}
				if (player.isShiftKeyDown() && Acts.every(player, "carabiner", 4)) {
					Acts.heal(player, 0.01);
				}
			}, HEALTH, 40, STRENGTH, 15);
		kit.food("ledge_biscuit", "Ledge Biscuit", Items.COOKIE, "Baked to last a month and kept for years. It can be thrown to the next ledge and eaten there.", "Eat",
			"Heals 20% of your health and gives 60 more Defense for 30 seconds.", 25, player -> {
				Acts.heal(player, 0.2);
				act.buff(player, "ledge_biscuit", 30, DEFENSE, 60);
			}, "minecraft:wheat", 3, "minecraft:honey_bottle", 1);
		kit.food("billy_tea", "Billy Tea", Items.RABBIT_STEW, "Black and sweet and drunk standing, with one foot on the rope.", "Drink",
			"Heals 35% of your health. For 20 seconds you fall like a leaf.", 40, player -> {
				Acts.heal(player, 0.35);
				Acts.effect(player, MobEffects.SLOW_FALLING, 20, 0);
			}, "minecraft:dried_kelp", 2, "minecraft:glass_bottle", 1);
		kit.odd("winch_handle", "Winch Handle", Items.LEAD, "Worn smooth on one side. Turn it and something a long way off turns the other way.",
			Kit.click("Wind Up", 0, 25, "Hauls you straight up about 30 blocks as if you were a bucket. Then it lets go and you float down for fourteen seconds.", player -> {
				Vec3 m = player.getDeltaMovement();
				player.setDeltaMovement(m.x * 0.2, 2.4, m.z * 0.2);
				player.connection.send(new ClientboundSetEntityMotionPacket(player));
				Acts.effect(player, MobEffects.SLOW_FALLING, 14, 0);
				Sfx.burst(player.level(), player.position().add(0, 0.5, 0), ParticleTypes.CLOUD, 12, 0.2);
				Acts.sound(player, "block.chain.break", 1.4, 0.6);
			}));

		creatures(kit);
		site("faller_net_station", "The Net Station", 4, "faller_ropehand", "faller_ropehand", "faller_spotter");
		site("faller_winch_house", "The Winch House", 3, "faller_spotter", "faller_ropehand", "faller_ropehand");
		site("faller_rope_walk", "The Rope Walk", 3, "faller_ropehand", "faller_spotter");
		kit.loot("faller_net_station", Loot.drop("minecraft:string", 3, 9, 0.7), Loot.drop("ledge_biscuit", 1, 3, 0.6), Loot.rare("carabiner", 0.02));
		kit.loot("faller_winch_house", Loot.drop("minecraft:iron_ingot", 3, 9, 0.6), Loot.drop("billy_tea", 1, 2, 0.5), Loot.rare("spare_rope", 0.02));
		kit.loot("faller_rope_walk", Loot.drop("minecraft:string", 4, 12, 0.8), Loot.drop("minecraft:leather", 2, 8, 0.6), Loot.rare("winch_handle", 0.01));
		kit.loot("faller_last_ledge", Loot.drop("minecraft:gold_ingot", 4, 12, 0.6), Loot.drop("billy_tea", 2, 4, 0.8));
	}

	private void creatures(Kit kit) {
		ropehand = kit.creature(MobType.define("faller_ropehand", EntityTypes.ZOMBIE).name("Ropehand").hp(30).speed(1.0).every(100, mob -> {
			// A lasso for anyone who is a little too far off and not on the same level.
			if (mob.getTarget() instanceof ServerPlayer player && player.distanceToSqr(mob) > 49 && player.distanceToSqr(mob) < 289) {
				ServerLevel level = (ServerLevel) mob.level();
				Beam.fire(level, mob.getEyePosition(), player.getEyePosition(), new Beam.Options(ROPE, 0.1f, 8, true));
				for (int i = 0; i < 5; i++) {
					Tasks.later(i * 3, () -> {
						Vec3 way = mob.position().subtract(player.position()).multiply(1, 0, 1);
						if (player.isAlive() && way.lengthSqr() > 4) {
							Vec3 go = way.normalize().scale(0.5);
							player.setDeltaMovement(go.x, 0.15, go.z);
							player.connection.send(new ClientboundSetEntityMotionPacket(player));
						}
					});
				}
				Acts.sound(mob, "entity.fishing_bobber.throw", 1.2, 0.7);
			}
		}), Look.suit("faller_ropehand").withHead());
		spotter = kit.creature(MobType.define("faller_spotter", EntityTypes.STRAY).name("Spotter").hp(24).equip(EquipmentSlot.MAINHAND, "minecraft:bow").every(80, mob -> {
			// A shout from the wall side that moves whoever is standing near the drop.
			if (mob.getTarget() instanceof ServerPlayer player && player.distanceToSqr(mob) < 400) {
				ServerLevel level = (ServerLevel) mob.level();
				Vec3 at = player.position();
				Telegraph.circle(level, at, 3.5, 20, PALE).onFire(() -> {
					if (player.isAlive() && player.position().distanceTo(at) <= 3.5) {
						Damage.deal(player, mob, Hit.mob(Vitals.maxHp(player) * 0.08).knockback(0));
						Vec3 away = player.position().subtract(mob.position()).multiply(1, 0, 1);
						if (away.lengthSqr() > 0.01) {
							player.setDeltaMovement(away.normalize().scale(1.1).add(0, 0.45, 0));
							player.connection.send(new ClientboundSetEntityMotionPacket(player));
						}
					}
				});
				Acts.sound(mob, "entity.breeze.wind_burst", 1.0, 1.5);
			}
		}), Look.suit("faller_spotter").withHead());
		MobType cutter = kit.creature(MobType.define("faller_cutter", EntityTypes.VINDICATOR).name("Line Cutter").hp(46).speed(1.1).scale(1.15)
			.equip(EquipmentSlot.MAINHAND, "minecraft:iron_axe").every(60, mob -> {
				// It goes up and comes down on you.
				if (mob.getTarget() instanceof ServerPlayer player && player.distanceToSqr(mob) > 36 && player.distanceToSqr(mob) < 400) {
					ServerLevel level = (ServerLevel) mob.level();
					Vec3 at = player.position();
					Telegraph.circle(level, at, 3.2, 22, ROPE).onFire(() -> {
						if (player.isAlive() && player.position().distanceTo(at) <= 3.2) {
							Damage.deal(player, mob, Hit.mob(Vitals.maxHp(player) * 0.13).knockback(0));
						}
					});
					Tasks.later(6, () -> {
						if (mob.isAlive()) {
							mob.teleportTo(at.x, at.y + 10, at.z);
						}
					});
					Acts.sound(mob, "entity.phantom.swoop", 1.2, 0.8);
				}
			}), Look.suit("faller_cutter").withHead());
		passer = kit.creature(MobType.define("faller_passer", EntityTypes.ZOMBIE).name("A Man").hp(20), Look.suit("faller_passer").withHead());
		local(ropehand, 6);
		local(spotter, 4);
		hunter(cutter);
		body = kit.creature(CopyBoss.body("faller_man", "The Faller", EntityTypes.ZOMBIE, 2.6), null);
	}

	@Override
	public CopyBoss boss(ServerLevel level, Vec3 centre, int participants) {
		return new TheFaller(this, level, centre, participants);
	}

	/**
	 * The Faller: the man himself, who has been falling since 1998 and has at last found something to land on. He drops his kit, tumbles
	 * across the floor in a cross, sends ropes after everyone and takes the floor out from under them. Past two thirds of his health
	 * he goes past again, three times, and what is in the way is taken down with him.
	 */
	private static final class TheFaller extends CopyBoss {
		TheFaller(Copy copy, ServerLevel level, Vec3 centre, int participants) {
			super(copy, body, level, centre, participants, rare("winch_handle", 0.08), rare("carabiner", 0.05));
			basicAttack(pct(11), 1.7);
			move(circles("Dropped Kit", ROPE, 3.2, 17, Blk.of("cc:cliffrock"), target -> round(target.position(), 4, 5, boss().getRandom().nextDouble() * 6)), 1.4, 9);
			move(tumble(), 1.6, 12);
			move(slack(), 1.5, 11);
			move(floorGoes(), 1.8, 15);
			move(goesPast().fromPhase(2), 2.0, 22);
			phase(0.6, () -> {
				say("&7He says sorry. He means it.");
				call(ropehand, 2, 9);
			});
			phase(0.3, () -> {
				say("&cHe has seen the ledge. He is going to try for it.");
				call(spotter, 3, 9);
			});
		}

		/** He rolls across the floor in a line through someone, and a moment after crosses it the other way. Standing on the old line is the mistake. */
		private Move tumble() {
			return Move.of("Tumble", (fight, target, windup) -> {
				Vec3 way = com.civilcraft.slayer.Kit.flat(target.position().subtract(boss().position()));
				if (way.lengthSqr() < 0.01) {
					way = new Vec3(1, 0, 0);
				}
				way = way.normalize();
				Vec3 side = new Vec3(-way.z, 0, way.x), mid = target.position();
				for (int i = 0; i < 2; i++) {
					Vec3 dir = i == 0 ? way : side;
					Vec3 from = mid.subtract(dir.scale(28)), to = mid.add(dir.scale(28));
					Telegraph mark = Telegraph.line(level(), from, to, 4.5, windup + i * 22, PALE);
					fight.mark(mark, () -> {
						fight.hit(mark, pct(18), 0.9, from);
						Beam.fire(level(), from.add(0, 0.6, 0), to.add(0, 0.6, 0), new Beam.Options(PALE, 0.5f, 6, true));
					});
				}
				Acts.sound(boss(), "entity.phantom.swoop", 2, 0.6);
			});
		}

		/** A rope from him to each of them. Whoever is still on it when it comes tight is cut and hauled toward him. */
		private Move slack() {
			return Move.of("Slack", (fight, target, windup) -> {
				Vec3 at = boss().position();
				for (ServerPlayer player : fight.present()) {
					Vec3 way = com.civilcraft.slayer.Kit.flat(player.position().subtract(at));
					if (way.lengthSqr() < 0.01) {
						continue;
					}
					Vec3 dir = way.normalize(), end = at.add(dir.scale(Math.min(30, way.length() + 6)));
					Telegraph mark = Telegraph.line(level(), at, end, 1.8, windup + 24, ROPE);
					fight.mark(mark, () -> {
						fight.hit(mark, pct(14), 0.2, at);
						Beam.fire(level(), at.add(0, 1.2, 0), end.add(0, 1.2, 0), new Beam.Options(ROPE, 0.2f, 8, true));
						Vec3 off = player.position().subtract(at);
						double along = off.dot(dir), across = off.subtract(dir.scale(along)).length();
						if (player.isAlive() && along > 0 && across < 1.8) {
							player.setDeltaMovement(dir.scale(-1.3).add(0, 0.3, 0));
							player.connection.send(new ClientboundSetEntityMotionPacket(player));
						}
					});
				}
				Acts.sound(boss(), "entity.fishing_bobber.throw", 2, 0.6);
			});
		}

		/** Everyone on the ground when it ends is struck. It is meant to be jumped. */
		private Move floorGoes() {
			return Move.of("The Floor Goes", (fight, target, windup) -> {
				Vec3 at = boss().position();
				fight.cue(SoundEvents.ANVIL_LAND, 0.5f);
				Telegraph whole = Telegraph.circle(level(), at, 30, windup + 36, ROPE);
				fight.mark(whole, () -> {
					for (ServerPlayer player : fight.present()) {
						if (player.onGround() && player.isAlive()) {
							Damage.deal(player, boss(), Hit.mob(damage(pct(22))).knockback(0));
						}
					}
					Sfx.circle(level(), at.add(0, 0.5, 0), 20, ParticleTypes.CLOUD, 80);
					Acts.sound(boss(), "block.stone.break", 3, 0.5);
				});
				for (int t = windup; t < windup + 36; t += 12) {
					fight.after(t, () -> Sfx.circle(level(), at.add(0, 0.6, 0), 4 + level().getGameTime() % 9, ParticleTypes.CLOUD, 14));
				}
			});
		}

		/** The fall of 1998, three times in a row. A wide lane across the floor each, and something comes down it from a long way up. */
		private Move goesPast() {
			return Move.of("Goes Past", (fight, target, windup) -> {
				Vec3 mid = centre();
				double turn = boss().getRandom().nextDouble() * Math.PI;
				for (int i = 0; i < 3; i++) {
					double a = turn + i * 1.0471975;
					Vec3 along = new Vec3(Math.cos(a), 0, Math.sin(a)), off = new Vec3(-along.z, 0, along.x).scale((i - 1) * 9);
					Vec3 from = mid.add(off).subtract(along.scale(30)), to = mid.add(off).add(along.scale(30));
					Telegraph mark = Telegraph.line(level(), from, to, 7, windup + i * 28, PALE);
					fight.mark(mark, () -> {
						fight.hit(mark, pct(26), 1.4, mid);
						for (int k = -3; k <= 3; k++) {
							Vec3 p = mid.add(off).add(along.scale(k * 8));
							Beam.fire(level(), p.add(0, 36, 0), p, new Beam.Options(PALE, 0.7f, 8, true));
						}
						Acts.sound(boss(), "entity.phantom.swoop", 3, 0.5);
					});
				}
				say("&7Somebody goes past.");
			});
		}

		@Override
		protected void dress() {
			hideBody(boss());
			BlockState jacket = Blk.of("orange_concrete"), trousers = Blk.of("blue_concrete"), skin = Blk.of("white_terracotta"), helmet = Blk.of("red_concrete"), rope = Blk.of("hay_block"),
				cord = Blk.of("white_wool"), boots = Blk.of("black_concrete"), lamp = Blk.of("sea_lantern"), cloth = Blk.of("white_concrete");
			Body man = Body.on(boss())
				.block(boots, -0.9, 0.5, 0, 1.3f, 1.0f, 1.8f).block(boots, 0.9, 0.5, 0, 1.3f, 1.0f, 1.8f)
				.block(trousers, -0.9, 2.4, 0, 1.3f, 3.0f, 1.3f, 6f).block(trousers, 0.9, 2.4, 0, 1.3f, 3.0f, 1.3f, -6f)
				.block(jacket, 0, 5.6, 0, 3.4f, 3.6f, 1.9f).block(rope, 0, 5.6, 0, 3.7f, 0.9f, 2.2f).block(rope, 0, 4.6, 0, 3.7f, 0.9f, 2.2f)
				.block(cloth, 0, 6.6, 1.0, 3.0f, 0.5f, 0.2f).block(skin, 0, 8.6, 0, 1.9f, 1.9f, 1.9f).block(helmet, 0, 9.7, 0, 2.3f, 0.9f, 2.3f).block(lamp, 0, 9.5, 1.2, 0.7f, 0.7f, 0.3f)
				.block(jacket, -2.4, 7.2, 0, 1.0f, 3.4f, 1.0f, 150f).block(jacket, 2.4, 7.2, 0, 1.0f, 3.4f, 1.0f, -150f)
				.block(skin, -3.3, 9.0, 0, 0.8f, 0.8f, 0.8f).block(skin, 3.3, 9.0, 0, 0.8f, 0.8f, 0.8f)
				.block(cord, 0.0, 12.4, -0.8, 0.35f, 5.2f, 0.35f, 4f).block(cord, 0.5, 16.0, -1.2, 0.35f, 2.8f, 0.35f, -10f);
			man.start();
			onCleanup(man::stop);
		}
	}
}
