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
import com.civilcraft.world.copies.DeepOre;
import com.civilcraft.world.copies.Kit;
import com.civilcraft.world.copies.land.Column;
import com.civilcraft.world.copies.land.Dresser;
import com.civilcraft.world.copies.land.Ground;
import com.civilcraft.world.copies.land.Land;
import com.civilcraft.world.copies.land.Noise;
import com.civilcraft.world.ore.VoidOre;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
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
 * Copy 40, Bonewood. A forest grown from the skeleton of something too big to see whole and long dead. Nothing here breathes or
 * moves. Bone has grown over bone for so long that it grows like wood: rings in the trunks, horn for branches and pale moss over
 * the lot. Standing still is what the place rewards and then punishes: after five quiet seconds bark grows over you. Moving
 * tears it off. The ground is four parts of the one body: ribs standing in cages over a mossy forest floor, vertebral ridges with
 * a canal down the crest, marrow fens where the spongy bone holds amber pools and the joints where cartilage domes sit hollow
 * in their sockets.
 */
public final class Bonewood extends Copy {
	private static final String[] PARTS = {"ribwood", "spine_ridge", "marrow_fen", "knuckle_joint"};
	private static final int IVORY = 0xE8E0C8;
	private static final int AMBER = 0xD9A030;
	private static final int MOSS = 0x8E9C7A;
	private static final Map<UUID, double[]> STILL = new HashMap<>();
	private static final Map<UUID, long[]> RINGS = new HashMap<>();
	private static final Map<LivingEntity, long[]> NOTCHES = new HashMap<>();
	private static Acts acts;
	private static MobType surveyor;
	private static MobType gleaner;
	private static MobType body;

	public Bonewood() {
		super("40", "Bonewood", -38, 0xC9BE9E);
	}

	@Override
	public String arrival() {
		return "Reading: old. Whatever this grew from stopped a long time ago and nobody told the trees.";
	}

	@Override
	public List<String> biomes() {
		return List.of(PARTS);
	}

	@Override
	public List<String> rock() {
		return List.of("cc:old_bone", "cc:cancellous", "cc:cartilage");
	}

	@Override
	public String bossPlace() {
		return "bonewood_hollow";
	}

	@Override
	public Land land(long seed, Ground original) {
		return new Skeleton(seed);
	}

	/**
	 * Bark grows over anyone who stays put. After five seconds without moving more than a step it starts: 60 more Defense and 20 more
	 * for each second after that up to 180. Moving off tears it away. The tearing slows you for two seconds.
	 */
	@Override
	public void breathe(ServerPlayer player, ServerLevel level) {
		Vec3 at = player.position();
		double[] was = STILL.get(player.getUUID());
		boolean quiet = was != null && Math.hypot(was[0] - at.x, was[2] - at.z) < 0.6 && Math.abs(was[1] - at.y) < 0.6;
		if (quiet) {
			was[3]++;
			if (was[3] >= 5) {
				acts.buff(player, "bonewood_bark", 2, DEFENSE, (int) Math.min(180, 60 + 20 * (was[3] - 5)));
				Sfx.burst(level, at.add(0, 1, 0), ParticleTypes.COMPOSTER, 4, 0.3);
				if (was[3] == 5) {
					Acts.sound(player, "block.moss.place", 1.2, 0.6);
				}
			}
			return;
		}
		if (was != null && was[3] >= 5 && !player.isShiftKeyDown()) {
			Acts.effect(player, MobEffects.SLOWNESS, 2, 2);
			Sfx.burst(level, at.add(0, 1, 0), ParticleTypes.WHITE_ASH, 14, 0.4);
			Acts.sound(player, "block.bone_block.break", 1.2, 0.7);
		}
		STILL.put(player.getUUID(), new double[] {at.x, at.y, at.z, 0});
	}

	/**
	 * Four parts of one body, in cells about 230 blocks across. Ribs stand in cages of arches over a mossy floor of horn trees. The
	 * spine is a ridge of vertebrae with a canal worn down the top. The fen is spongy bone full of amber pools. The joint is a
	 * cartilage dome, hollow inside and ringed by a moat where the socket was.
	 */
	private static final class Skeleton extends Land {
		private static final int BASE = 86;
		private static final int WATER = BASE - 7;
		private final double wx, wz;
		private final BlockState old = b("cc:old_bone"), bark = b("cc:bone_bark"), spongy = b("cc:cancellous"), cart = b("cc:cartilage"), bed = b("bedrock"), air = b("air"),
			water = b("water"), moss = b("pale_moss_block"), horn = b("bone_block"), glow = b("shroomlight"), leaves = b("pale_oak_leaves[persistent=true]"),
			shelf = b("brown_mushroom_block"), stem = b("mushroom_stem"), calcite = b("calcite"), pale = b("pale_moss_carpet");

		Skeleton(long seed) {
			super(seed);
			double a = Noise.unit(Noise.hash(seed, 40, 1)) * Math.PI * 2;
			wx = Math.cos(a);
			wz = Math.sin(a);
		}

		@Override
		public int seaLevel() {
			return WATER;
		}

		private static double sq(double v) {
			return v * v;
		}

		/** Everything one column needs to know about the ground there. */
		private final class Here {
			final int x, z;
			int kind;
			double blend;
			double h;
			// ribs
			boolean rib, foot;
			int ribLow = -1, ribHigh = -1;
			// ridge
			double crest;
			// fen
			boolean pool;
			// joint
			boolean dome, mouth, pillar, moat;
			int floorY, inner;

			Here(int x, int z) {
				this.x = x;
				this.z = z;
				Noise.Cell cell = Noise.cell(seed ^ 1, x, z, 230);
				kind = (int) (cell.roll(1) * 4);
				blend = Noise.step(2, 50, cell.edge());
				double base = BASE + 8 * Noise.layers(seed ^ 2, x, z, 300, 3) + 4 * Math.sin((x * wx + z * wz) / 70.0);
				double own;
				switch (kind) {
					case 0 -> {
						own = base + 5 * Noise.layers(seed ^ 3, x, z, 48, 3);
						Noise.Cell cage = Noise.cell(seed ^ 6, x, z, 150);
						double ang = cage.roll(1) * Math.PI, ax = Math.cos(ang), az = Math.sin(ang);
						double dx = x - cage.x(), dz = z - cage.z();
						double p = dx * ax + dz * az, u = Math.abs(-dx * az + dz * ax);
						double spacing = 15 + cage.roll(2) * 6, reach = 40 + cage.roll(3) * 22;
						double idx = Math.rint(p / spacing), pd = Math.abs(p - idx * spacing);
						if (blend > 0.8 && cage.edge() > 8 && Math.abs(idx * spacing) < reach && pd < 1.9) {
							double len = Math.sqrt(Math.max(0.05, 1 - sq(idx * spacing / (reach + spacing))));
							double span = (22 + 8 * cage.roll(4)) * (0.5 + 0.5 * len), rise = (28 + 14 * cage.roll(5)) * len;
							if (u <= span) {
								double rel = Math.sqrt(Math.max(0, 1 - sq(u / span)));
								double mid = BASE + 2 + rise * rel;
								double slope = rise * u / (sq(span) * Math.max(0.12, rel));
								double half = Math.min(12, 2.0 * Math.sqrt(1 + sq(slope)));
								ribLow = (int) Math.round(mid - half);
								ribHigh = (int) Math.round(mid + half);
								rib = true;
								foot = u > span - 3;
							} else if (u <= span + 2.5) {
								ribLow = (int) Math.round(BASE + 2);
								ribHigh = (int) Math.round(BASE + 5);
								rib = true;
								foot = true;
							}
						}
					}
					case 1 -> {
						double r1 = Noise.ridge(seed ^ 11, x, z, 130), r2 = Noise.ridge(seed ^ 13, x, z, 56);
						crest = Math.max(r1, 0.5 * r2);
						Noise.Cell knob = Noise.cell(seed ^ 14, x, z, 38);
						double t = knob.distance() / (9 + knob.roll(2) * 5);
						double bump = t < 1 ? 7 * Math.sqrt(1 - t * t) * Math.min(1, crest * 2) : 0;
						double groove = crest > 0.86 ? (crest - 0.86) / 0.14 * 9 : 0;
						own = base + 4 + 56 * Math.pow(crest, 1.3) + bump - groove + 2 * Noise.layers(seed ^ 12, x, z, 20, 2);
					}
					case 2 -> {
						own = base - 12 + 9 * Noise.layers(seed ^ 21, x, z, 64, 3) + 4 * Noise.at(seed ^ 22, x, z, 22);
						pool = own < WATER;
					}
					default -> {
						Noise.Cell ball = Noise.cell(seed ^ 31, x, z, 120);
						double r = 30 + ball.roll(2) * 10, t = ball.distance() / r, big = 40 + ball.roll(3) * 22;
						double flo = base - 2;
						dome = t < 1;
						own = flo + (dome ? big * Math.pow(1 - Math.pow(t, 2.6), 0.55) : 0);
						moat = t >= 1 && t < 1.42;
						if (moat) {
							own = flo - 11 * Math.sin((t - 1) / 0.42 * Math.PI) + 2;
						}
						floorY = (int) Math.round(Noise.mix(base, flo, blend));
						inner = floorY + (int) (blend * (big * Math.pow(1 - Math.pow(Math.min(1, t / 0.86), 2.6), 0.55) - 8));
						double a = ball.roll(4) * Math.PI * 2;
						double ddx = x - ball.x(), ddz = z - ball.z();
						double along = ddx * Math.cos(a) + ddz * Math.sin(a), perp = -ddx * Math.sin(a) + ddz * Math.cos(a);
						mouth = dome && t > 0.55 && t < 1.04 && along > 0 && Math.abs(perp) < 4.5 && blend > 0.6;
						pillar = dome && Noise.cell(seed ^ 32, x, z, 19).distance() < 1.7;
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
			return (int) (Noise.cell(seed ^ 1, x, z, 230).roll(1) * 4);
		}

		@Override
		public void column(Column c) {
			Here h = new Here(c.x, c.z);
			int top = h.top();
			c.set(c.minY, bed);
			c.fill(c.minY + 1, top, old);
			// Growth in the bone: seams of spongy bone and the odd marrow cave, all of it older than the forest.
			for (int y = c.minY + 3; y < top - 4; y++) {
				if (Math.floorMod(y * 3 + ((c.x * 5 + c.z * 7) >> 3), 31) < 4) {
					c.set(y, spongy);
				}
			}
			for (int y = -56; y < top - 9; y += 4) {
				if (Noise.at(seed ^ 41, c.x, y, c.z, 22) > 0.5) {
					c.fill(y, y + 3, air);
					if (Noise.at(seed ^ 42, c.x, y, c.z, 30) > 0.35) {
						c.fill(y, y + 1, water);
					}
				}
			}
			switch (h.kind) {
				case 0 -> {
					c.fill(top - 2, top - 1, bark);
					c.set(top, Noise.at(seed ^ 7, c.x, c.z, 9) > -0.15 ? moss : bark);
					if (h.rib) {
						int low = h.foot ? top + 1 : Math.max(h.ribLow, top + 1);
						for (int y = low; y <= h.ribHigh; y++) {
							c.set(y, y == h.ribHigh && Noise.at(seed ^ 8, c.x, c.z, 5) > -0.2 ? moss : (y + c.x + c.z) % 7 == 0 ? horn : old);
						}
					}
				}
				case 1 -> {
					c.fill(top - 3, top - 1, bark);
					c.set(top, h.crest > 0.7 ? old : Noise.at(seed ^ 15, c.x, c.z, 8) > 0.1 ? moss : bark);
				}
				case 2 -> {
					c.fill(top - 3, top - 1, spongy);
					c.set(top, h.pool ? spongy : Noise.at(seed ^ 23, c.x, c.z, 11) > 0.25 ? moss : spongy);
					if (h.pool) {
						c.fill(top + 1, WATER, water);
					}
				}
				default -> {
					if (h.moat) {
						c.fill(top - 3, top, cart);
						c.fill(top + 1, WATER, water);
					} else if (h.dome) {
						c.fill(top - 6, top, cart);
						if (h.inner > h.floorY + 3) {
							int ceiling = Math.min(h.inner, top - 7);
							c.fill(h.floorY + 1, ceiling, air);
							c.set(h.floorY, spongy);
							if (h.pillar) {
								c.fill(h.floorY + 1, ceiling, horn);
							} else if (Math.floorMod(c.x * 29 + c.z * 17, 47) == 0) {
								c.set(ceiling, glow);
							}
							if (Math.hypot(h.x - Noise.cell(seed ^ 31, h.x, h.z, 120).x(), h.z - Noise.cell(seed ^ 31, h.x, h.z, 120).z()) < 7) {
								c.fill(h.floorY + 1, h.floorY + 2, water);
							}
						}
						if (h.mouth) {
							c.fill(h.floorY + 1, Math.min(h.floorY + 10, top - 3), air);
							c.set(h.floorY, cart);
						}
					} else {
						c.fill(top - 2, top - 1, cart);
						c.set(top, cart);
					}
				}
			}
		}

		/** A tree of bone: a trunk with rings in it, horn for branches and a crown of grey leaves and moss. */
		private void boneTree(Dresser d, int x, int y, int z) {
			double high = d.range(14.0, 26.0), lx = d.range(-2.5, 2.5), lz = d.range(-2.5, 2.5);
			d.beam(x, y - 2, z, x + lx, y + high, z + lz, 2.6, 1.1, bark);
			for (int k = 3; k < high - 2; k += 5) {
				d.disc((int) Math.round(x + lx * k / high), y + k, (int) Math.round(z + lz * k / high), 2.5 - k * 0.04, false, old);
			}
			int n = d.range(3, 5);
			for (int i = 0; i < n; i++) {
				double a = d.range(0.0, 6.28), at = high * d.range(0.45, 0.95), sx = x + lx * at / high, sz = z + lz * at / high;
				double ex = sx + Math.cos(a) * d.range(4.0, 8.0), ey = y + at + d.range(4.0, 8.0), ez = sz + Math.sin(a) * d.range(4.0, 8.0);
				d.beam(sx, y + at, sz, ex, ey, ez, 1.1, 0.5, horn);
				for (int t = 0; t < 3; t++) {
					double f = 0.4 + t * 0.25;
					d.spike((int) Math.round(sx + (ex - sx) * f), (int) Math.round(y + at + (ey - y - at) * f), (int) Math.round(sz + (ez - sz) * f), 0.5, d.range(3, 5),
						Math.cos(a + 1.2) * 2, Math.sin(a + 1.2) * 2, horn);
				}
				d.blob(ex, ey + 1, ez, 2.4, 1.4, 2.4, 0.5, true, leaves);
			}
			d.blob(x + lx, y + high + 1, z + lz, 3, 1.6, 3, 0.4, true, moss);
		}

		@Override
		public void dress(Dresser d) {
			d.scatter(1.5, 0, (x, y, z) -> boneTree(d, x, y, z));
			d.scatter(0.6, 0, (x, y, z) -> {
				d.post(x, y, z, d.range(2, 4), horn);
				d.disc(x, y + 4, z, 2.5, true, moss);
			});
			d.scatter(0.9, 0, (x, y, z) -> d.blob(x, y + 1, z, d.range(2.0, 3.5), 1.1, d.range(2.0, 3.5), 0.4, false, shelf));
			d.scatter(1.8, 0, (x, y, z) -> d.patch(x, y, z, 4, 6, pale));
			// Spine: processes standing off the crest and cairns of loose vertebrae.
			d.scatter(1.6, 1, (x, y, z) -> d.spike(x, y, z, d.range(1.0, 1.8), d.range(9, 18), d.range(-3.0, 3.0), d.range(-3.0, 3.0), horn));
			d.scatter(0.4, 1, (x, y, z) -> {
				int n = d.range(3, 6);
				for (int i = 0; i < n; i++) {
					d.disc(x, y + i * 2, z, 3.2 - (i % 2) * 0.8, false, old);
					d.disc(x, y + i * 2 + 1, z, 1.8, false, bark);
				}
			});
			d.scatter(1.0, 1, (x, y, z) -> d.patch(x, y, z, 3, 5, pale));
			// Fen: bracket fungus on stumps, cysts of glowing marrow and bone pillars rising out of the pools.
			d.scatter(1.2, 2, (x, y, z) -> {
				int stemHigh = d.range(4, 9);
				d.post(x, y, z, stemHigh, stem);
				d.blob(x, y + stemHigh, z, d.range(3.0, 5.0), 1.3, d.range(3.0, 5.0), 0.4, false, shelf);
			});
			d.scatter(0.5, 2, (x, y, z) -> d.blob(x, y, z, 1.5, 1.2, 1.5, 0.3, false, glow));
			d.scatter(0.5, 2, (x, y, z) -> d.post(x, y, z, d.range(6, 14), old));
			d.scatter(1.0, 2, (x, y, z) -> d.patch(x, y, z, 5, 7, pale));
			// Joint: spires of cartilage and pale tendons strung between knobs of calcite.
			d.scatter(0.9, 3, (x, y, z) -> d.spike(x, y, z, d.range(1.6, 2.6), d.range(14, 26), d.range(-3.0, 3.0), d.range(-3.0, 3.0), cart));
			d.scatter(0.5, 3, (x, y, z) -> {
				double a = d.range(0.0, 6.28);
				d.blob(x, y + 1, z, 1.8, 1.8, 1.8, 0.2, false, calcite);
				d.beam(x, y + 2, z, x + Math.cos(a) * 9, y + d.range(6.0, 10.0), z + Math.sin(a) * 9, 0.6, 0.6, calcite);
			});
		}
	}

	@Override
	protected void content(Kit kit) {
		acts = kit.acts();
		Acts act = acts;
		kit.block("old_bone", "Old Bone", 1.6, 0, "Bone that has been bone for a very long time. It goes in rings if you cut it.");
		kit.block("bone_bark", "Bone Bark", 1.1, 0, "A grey skin that grew over the bone. It lifts in strips like bark.");
		kit.block("cancellous", "Cancellous Bone", 0.9, 1, "A honeycomb of small rooms with amber in them. The amber does not run out.");
		kit.block("cartilage", "Cartilage", 1.2, 0, "Smooth and blue white and a little cold. It sits where two bones used to meet.");
		kit.ore("ossite", "Ossite", 0, 0, 200, 0, Items.BONE_MEAL, "A white rock the bone put down as it grew. It chalks your fingers.");
		DeepOre.take(this, VoidOre.MARROWSTONE);
		kit.ore("ivorine", "Ivorine", 2, -50, 120, 0, Items.IRON_NUGGET, "Smooth and yellowed and as dense as a tusk. Somebody once called it ivory and was wrong in a nice way.");
		kit.ore("cartilage_opal", "Cartilage Opal", 3, -64, 60, 3, Items.PRISMARINE_CRYSTALS, "A milky stone with the colours caught inside. It forms where the joints wore against each other.");
		kit.part("keystone_rib", "Keystone Rib", Items.BONE, "The one rib the others lean on. Take it out and they lean on nothing.");

		kit.armour("boughcage", "Boughcage", new String[] {"Antler Crown", "Outer Ribcage", "Kneecap Greaves", "Splay Boots"}, 0xCFC4A4, 1.0,
				"The ribs go on the outside and the horn grows up from the shoulders. Whoever made it wanted to be a tree and a cage at once.", HEALTH, 40, DEFENSE, 10)
			.two("Hardwood. +50 Health and +30 Defense.", HEALTH, 50, DEFENSE, 30)
			.four("Bough: every enemy within 10 blocks gives you 12 more Strength, up to eight of them. Splay: sneak to open your ribs. Everything within five blocks is cut for 260 and thrown back. You have 120 more Defense for four seconds.", STRENGTH, 40)
			.always(player -> {
				ServerLevel level = player.level();
				int near = Gear.nearby(level, player.position(), 10, Gear.enemies(player)).size();
				if (near > 0) {
					act.buff(player, "boughcage_bough", 1.5, STRENGTH, 12 * Math.min(8, near));
				}
			})
			.on(1, Kit.sneak("Splay the Ribs", 40, 18, "With the whole set worn, opens your ribs. Everything within five blocks is cut for 260 and thrown back. You have 120 more Defense for four seconds.", player -> {
				if (Gear.setForm(player, "boughcage") <= 0) {
					return;
				}
				ServerLevel level = player.level();
				Vec3 at = player.position();
				Gear.nearby(level, at, 5, Gear.enemies(player)).forEach(each -> {
					act.strike(player, each, 260);
					if (!Gear.resistsControl(each)) {
						Vec3 away = each.position().subtract(at).multiply(1, 0, 1);
						away = away.lengthSqr() < 0.01 ? new Vec3(1, 0, 0) : away.normalize();
						each.setDeltaMovement(away.x * 1.5, 0.35, away.z * 1.5);
						each.needsSync = true;
					}
				});
				act.buff(player, "boughcage_splay", 4, DEFENSE, 120);
				Sfx.circle(level, at.add(0, 0.5, 0), 5, ParticleTypes.WHITE_ASH, 40);
				Acts.sound(player, "block.bone_block.break", 1.6, 0.5);
			})).winged().make();

		kit.gear("heartwood_saber", "Heartwood Saber", ItemKind.SWORD, true, "Cut from the middle of a rib where the rings are oldest. It has been counting since before anyone could read.",
			List.of(Kit.click("Add a Ring", 55, 7, "Cuts everything within five blocks in front of you for 220. A cut within six seconds of the last grows a ring: each ring adds 60 damage and a block of reach. The fifth cut fells the tree. Everything within nine blocks is cut for 600 and thrown down. Then the rings are gone.", player -> {
				ServerLevel level = player.level();
				long now = Tasks.tick();
				long[] st = RINGS.get(player.getUUID());
				int rings = st != null && now - st[1] < 120 ? (int) st[0] : 0;
				Vec3 at = player.position();
				if (rings >= 4) {
					RINGS.remove(player.getUUID());
					Gear.nearby(level, at, 9, Gear.enemies(player)).forEach(each -> {
						act.strike(player, each, 600);
						if (!Gear.resistsControl(each)) {
							each.setDeltaMovement(0, -0.9, 0);
							each.needsSync = true;
						}
					});
					Sfx.circle(level, at.add(0, 0.4, 0), 9, ParticleTypes.WHITE_ASH, 60);
					Acts.sound(level, at, "block.bone_block.break", 2, 0.4);
					return;
				}
				RINGS.put(player.getUUID(), new long[] {rings + 1, now});
				double reach = 5 + rings;
				Vec3 look = com.civilcraft.slayer.Kit.flat(player.getLookAngle());
				Gear.nearby(level, at, reach, Gear.enemies(player)).forEach(each -> {
					Vec3 to = com.civilcraft.slayer.Kit.flat(each.position().subtract(at));
					if (to.lengthSqr() < 1 || look.normalize().dot(to.normalize()) > 0.3) {
						act.strike(player, each, 220 + 60 * rings);
					}
				});
				Sfx.circle(level, at.add(look.scale(2)).add(0, 1, 0), 2 + rings, ParticleTypes.CRIT, 12 + rings * 6);
				Acts.sound(player, "block.bone_block.hit", 1.4, 1.2 - rings * 0.15);
			})), DAMAGE, 205, STRENGTH, 90, CRIT_DAMAGE, 35);
		kit.gear("notch_axe", "Notch Axe", ItemKind.AXE, false, "It never takes the tree down in one go. It takes a little out of the same place three times.",
			List.of(Kit.onHit("Notch", 0, "Each hit cuts a notch in what you hit. The third notch inside eight seconds fells it: it takes 700 and is thrown flat. Everything within eight blocks behind it in a line takes 280.", (player, target) -> {
				long now = Tasks.tick();
				NOTCHES.values().removeIf(v -> v[1] < now);
				long[] st = NOTCHES.get(target);
				if (st == null) {
					st = new long[2];
				}
				st[0]++;
				st[1] = now + 160;
				NOTCHES.put(target, st);
				ServerLevel level = player.level();
				Sfx.burst(level, target.getEyePosition(), ParticleTypes.CRIT, 6, 0.2);
				Acts.sound(level, target.position(), "block.bone_block.hit", 1.0, 0.8 + st[0] * 0.2);
				if (st[0] >= 3) {
					NOTCHES.remove(target);
					act.strike(player, target, 700);
					Vec3 way = com.civilcraft.slayer.Kit.flat(target.position().subtract(player.position()));
					way = way.lengthSqr() < 0.01 ? new Vec3(1, 0, 0) : way.normalize();
					if (!Gear.resistsControl(target)) {
						target.setDeltaMovement(way.x * 0.8, -0.4, way.z * 0.8);
						target.needsSync = true;
					}
					Vec3 from = target.position().add(0, 1, 0);
					Gear.along(player, from, from.add(way.scale(8)), 1.3).forEach(each -> {
						if (each != target) {
							act.strike(player, each, 280);
						}
					});
					Beam.fire(level, from, from.add(way.scale(8)), new Beam.Options(IVORY, 0.3f, 8, true));
					Acts.sound(level, target.position(), "block.bone_block.break", 2, 0.5);
				}
			})), DAMAGE, 232, STRENGTH, 100, DEFENSE, 15);
		kit.gear("marrow_needle", "Marrow Needle", ItemKind.DAGGER, false, "Hollow all the way through. It was made to take something out of a bone and it does not mind what bone.",
			List.of(Kit.click("Tap", 35, 5, "Stabs the nearest enemy within five blocks of where you look for 240 and leaves a pool of marrow under it for six seconds. Enemies in the pool are slowed. You mend 1% of your health every half second you stand in it.", player -> {
				ServerLevel level = player.level();
				Vec3 eye = player.getEyePosition(), look = player.getLookAngle();
				List<LivingEntity> hit = new ArrayList<>(Gear.along(player, eye, eye.add(look.scale(5)), 1.2));
				hit.sort((a, b) -> Double.compare(a.distanceToSqr(player), b.distanceToSqr(player)));
				if (hit.isEmpty()) {
					return;
				}
				LivingEntity first = hit.getFirst();
				act.strike(player, first, 240);
				Vec3 at = first.position();
				Acts.patch(player, at, AMBER, 3, 120, each -> Acts.effect(each, MobEffects.SLOWNESS, 1, 3));
				for (int i = 0; i < 12; i++) {
					Tasks.later(i * 10, () -> {
						if (player.isAlive() && player.position().distanceTo(at) <= 3) {
							Acts.heal(player, 0.01);
							Sfx.burst(level, player.position().add(0, 1.2, 0), ParticleTypes.COMPOSTER, 3, 0.2);
						}
					});
				}
				Acts.sound(player, "block.honey_block.slide", 1.2, 1.2);
			})), DAMAGE, 168, STRENGTH, 60, CRIT_CHANCE, 14, SPEED, 10);
		kit.gear("tine_bow", "Tine Bow", ItemKind.BOW, false, "The limbs are two antlers grown toward each other. The arrows forgive that it forks.",
			List.of(Kit.onHit("Fork", 3, "An arrow that lands splits along three tines. Each tine finds a different enemy within eight blocks of the first and cuts it for 140. With nobody else near, the arrow is driven in and the first is cut for 140 more.", (player, target) -> {
				ServerLevel level = player.level();
				Vec3 at = target.position().add(0, 1, 0);
				List<LivingEntity> others = new ArrayList<>(Gear.nearby(level, target.position(), 8, Gear.enemies(player)));
				others.remove(target);
				others.sort((a, b) -> Double.compare(a.distanceToSqr(target), b.distanceToSqr(target)));
				if (others.isEmpty()) {
					act.strike(player, target, 140);
					Sfx.burst(level, at, ParticleTypes.CRIT, 8, 0.2);
					return;
				}
				for (int i = 0; i < Math.min(3, others.size()); i++) {
					LivingEntity each = others.get(i);
					act.strike(player, each, 140);
					Beam.fire(level, at, each.position().add(0, 1, 0), new Beam.Options(IVORY, 0.12f, 6, true));
				}
				Acts.sound(level, target.position(), "block.bone_block.hit", 1.2, 1.5);
			})), DAMAGE, 176, STRENGTH, 75, CRIT_CHANCE, 12);
		kit.gear("sapling_rod", "Sapling Rod", ItemKind.STAFF, false, "A pale shoot in a clay cap. It grows toward whatever is nearest and has not been fed.",
			List.of(Kit.click("Graft", 70, 12, "Plants a shoot where you look, up to 24 blocks away. For four seconds it grows. Each second it cuts everything around it for more and in a wider circle: 60 in two blocks then 110 in three then 170 in four and 240 in five.", player -> {
				ServerLevel level = player.level();
				Vec3 at = Acts.aim(player, 24);
				double[] hits = {60, 110, 170, 240};
				for (int i = 0; i < 4; i++) {
					double radius = 2 + i, dmg = hits[i];
					Tasks.later(i * 20 + 10, () -> {
						Gear.nearby(level, at, radius, Gear.enemies(player)).forEach(each -> act.strike(player, each, dmg));
						Sfx.circle(level, at.add(0, 0.3, 0), radius, ParticleTypes.WHITE_ASH, 18 + (int) radius * 4);
						Sfx.burst(level, at.add(0, radius * 0.5, 0), ParticleTypes.COMPOSTER, 6, 0.3);
						Acts.sound(level, at, "block.moss.place", 1.2, 0.6 + radius * 0.1);
					});
				}
			})), DAMAGE, 80, INTELLIGENCE, 230);

		kit.tool(ItemKind.PICKAXE, "knocking_pick", "Knocking Pick", "You tap the rock and listen. Ore sounds like ore and bone sounds like somebody in.",
			Kit.click("Knock", 30, 18, "Taps the rock. The five nearest ores of this world within 18 blocks answer: a line of dust runs to each one and the knock gets higher the closer it is.", player -> {
				ServerLevel level = player.level();
				java.util.Set<net.minecraft.world.level.block.Block> found = new java.util.HashSet<>();
				ores().forEach(ore -> found.add(Blk.of("cc:" + ore.blockId()).getBlock()));
				BlockPos mid = player.blockPosition();
				List<BlockPos> list = new ArrayList<>();
				for (BlockPos each : BlockPos.betweenClosed(mid.offset(-18, -18, -18), mid.offset(18, 18, 18))) {
					if (found.contains(level.getBlockState(each).getBlock())) {
						list.add(each.immutable());
					}
				}
				list.sort((a, b) -> Double.compare(a.distSqr(mid), b.distSqr(mid)));
				Vec3 from = player.getEyePosition().add(0, -0.4, 0);
				for (int i = 0; i < Math.min(5, list.size()); i++) {
					Vec3 to = Vec3.atCenterOf(list.get(i));
					double near = Math.max(0, 1 - from.distanceTo(to) / 18);
					for (int k = 0; k < 10; k++) {
						double f = k / 10.0;
						Tasks.later(k * 2, () -> Sfx.burst(level, from.add(to.subtract(from).scale(f)), ParticleTypes.WHITE_ASH, 1, 0));
					}
					Tasks.later(10 + i * 3, () -> Acts.sound(level, to, "block.bone_block.hit", 1.4, 0.6 + near));
				}
				Acts.sound(player, "block.bone_block.hit", 1.2, 0.7);
			}));
		kit.tool(ItemKind.TOOL_AXE, "ringsplitter", "Ringsplitter", "It splits along the rings and never across them. Somebody tried across once.", null, STRENGTH, 12);
		kit.tool(ItemKind.SHOVEL, "marrow_scoop", "Marrow Scoop", "A bowl on a bone handle. It was for the amber and it is the right size for anything soft.", null, DEFENSE, 14);
		kit.tool(ItemKind.HOE, "lichen_scraper", "Lichen Scraper", "A flat blade for taking the grey off a rib so you can see if it is a rib.", null, HEALTH, 22);
		kit.tool(ItemKind.FISHING_ROD, "sinew_rod", "Sinew Rod", "Dried tendon for a line. It was strung between two joints before it was strung between you and a fish.", null, INTELLIGENCE, 20);

		kit.charm("knucklebone", "Knucklebone", Items.BONE, "One small round bone from a joint the size of a hill. Nothing it was part of has moved in years.",
			"Fall more than four blocks and you fall slowly.", player -> {
				if (player.fallDistance > 4) {
					Acts.effect(player, MobEffects.SLOW_FALLING, 3, 1);
				}
			}, HEALTH, 30, DEFENSE, 15);
		kit.charm("sapwood_locket", "Sapwood Locket", Items.HONEYCOMB, "A drop of amber set in a bone clasp. It is warm and it smells of nothing.",
			"Ten seconds without being hurt and you mend 1% of your health every second.", player -> {
				if (player.tickCount - player.getLastHurtByMobTimestamp() > 200 && Acts.every(player, "sapwood_locket", 2)) {
					Acts.heal(player, 0.01);
				}
			}, HEALTH, 40, STRENGTH, 15);
		kit.food("marrow_jelly", "Marrow Jelly", Items.HONEY_BOTTLE, "Set in the bowl of a hip bone. It tastes like the colour amber and a long way down.", "Drink",
			"Heals 35% of your health and gives 60 more Health and 40 more Defense for 25 seconds.", 25, player -> {
				Acts.heal(player, 0.35);
				act.buff(player, "marrow_jelly", 25, HEALTH, 60, DEFENSE, 40);
			}, "minecraft:bone", 2, "minecraft:honey_bottle", 1);
		kit.food("lichen_cracker", "Lichen Cracker", Items.COOKIE, "Grey and dry and made of what grows on the ribs. It keeps and so does everything else here.", "Eat",
			"Heals 20% of your health and gives 25 more Speed and 20 more Strength for 30 seconds.", 25, player -> {
				Acts.heal(player, 0.2);
				act.buff(player, "lichen_cracker", 30, SPEED, 25, STRENGTH, 20);
			}, "minecraft:wheat", 2, "minecraft:moss_block", 1);
		kit.odd("ring_plug", "Ring Plug", Items.BONE_MEAL, "A plug of bone drilled out of a rib to count its rings. There are too many and the sample is not long enough.",
			Kit.click("Count the Rings", 0, 40, "Counts the rings in the rock. Everything within 14 blocks is stopped by how old the place is: slowed hard for four seconds and cut for 150.", player -> {
				ServerLevel level = player.level();
				Vec3 at = player.position();
				Gear.nearby(level, at, 14, Gear.enemies(player)).forEach(each -> {
					act.strike(player, each, 150);
					Acts.effect(each, MobEffects.SLOWNESS, 4, 7);
				});
				Sfx.circle(level, at.add(0, 0.5, 0), 14, ParticleTypes.WHITE_ASH, 60);
				Acts.sound(player, "block.bone_block.break", 1.4, 0.5);
			}));

		creatures(kit);
		site("bonewood_survey_camp", "The Survey Camp", 4, "bonewood_surveyor", "bonewood_surveyor", "bonewood_gleaner");
		site("bonewood_marrow_press", "The Marrow Press", 3, "bonewood_gleaner", "bonewood_surveyor", "bonewood_surveyor");
		site("bonewood_lookout", "The Lookout", 3, "bonewood_gleaner", "bonewood_gleaner", "bonewood_surveyor");
		kit.loot("bonewood_survey_camp", Loot.drop("minecraft:paper", 3, 8, 0.7), Loot.drop("lichen_cracker", 1, 3, 0.6), Loot.rare("knucklebone", 0.02));
		kit.loot("bonewood_marrow_press", Loot.drop("minecraft:honey_bottle", 2, 6, 0.7), Loot.drop("division_scrap", 1, 3, 0.4), Loot.drop("marrow_jelly", 1, 2, 0.5), Loot.rare("sapwood_locket", 0.02));
		kit.loot("bonewood_lookout", Loot.drop("minecraft:string", 3, 9, 0.7), Loot.drop("minecraft:spyglass", 1, 1, 0.1), Loot.rare("ring_plug", 0.01));
		kit.loot("bonewood_hollow", Loot.drop("minecraft:gold_ingot", 4, 12, 0.6), Loot.drop("marrow_jelly", 2, 4, 0.8));
	}

	private static double segment(Vec3 a, Vec3 b, Vec3 p) {
		Vec3 ab = b.subtract(a);
		double t = Math.clamp(p.subtract(a).dot(ab) / Math.max(0.0001, ab.lengthSqr()), 0, 1);
		return a.add(ab.scale(t)).distanceTo(p);
	}

	private void creatures(Kit kit) {
		surveyor = kit.creature(MobType.define("bonewood_surveyor", EntityTypes.ZOMBIE).name("Surveyor").hp(30).speed(0.9).every(60, mob -> {
			// It sights down a line at whoever it is looking at. The line is a rib, driven out of the ground along it.
			if (mob.getTarget() instanceof ServerPlayer player && player.distanceToSqr(mob) > 25 && player.distanceToSqr(mob) < 400) {
				ServerLevel level = (ServerLevel) mob.level();
				Vec3 from = mob.position();
				Vec3 way = com.civilcraft.slayer.Kit.flat(player.position().subtract(from));
				if (way.lengthSqr() < 1) {
					return;
				}
				Vec3 to = from.add(way.normalize().scale(16));
				Telegraph.line(level, from, to, 1.6, 26, IVORY).onFire(() -> {
					if (player.isAlive() && segment(from, to, player.position()) <= 1.3) {
						Damage.deal(player, mob, Hit.mob(Vitals.maxHp(player) * 0.11).knockback(0));
					}
					Beam.fire(level, from.add(0, 0.4, 0), to.add(0, 0.4, 0), new Beam.Options(IVORY, 0.3f, 6, true));
				});
				Acts.sound(mob, "block.bone_block.step", 1.2, 0.6);
			}
		}), Look.suit("bonewood_surveyor").withHead());
		gleaner = kit.creature(MobType.define("bonewood_gleaner", EntityTypes.STRAY).name("Gleaner").hp(24).equip(EquipmentSlot.MAINHAND, "minecraft:bow").every(100, mob -> {
			// It sheds. Splinters come down in a ring round it, for anyone who has come in under the antlers.
			if (mob.getTarget() instanceof ServerPlayer player && player.distanceToSqr(mob) < 144) {
				ServerLevel level = (ServerLevel) mob.level();
				Vec3 at = mob.position();
				Telegraph.ring(level, at, 3, 7, 28, MOSS).onFire(() -> {
					double away = player.position().distanceTo(at);
					if (player.isAlive() && away >= 3 && away <= 7) {
						Damage.deal(player, mob, Hit.mob(Vitals.maxHp(player) * 0.09).knockback(0));
						Acts.effect(player, MobEffects.SLOWNESS, 2, 1);
					}
				});
				Acts.sound(mob, "block.bone_block.break", 1.0, 1.2);
			}
		}), Look.suit("bonewood_gleaner").withHead());
		MobType searcher = kit.creature(MobType.define("bonewood_searcher", EntityTypes.VINDICATOR).name("Searcher").hp(46).speed(1.05).scale(1.15)
			.equip(EquipmentSlot.MAINHAND, "minecraft:iron_axe").every(70, mob -> {
				// It has been looking for a long time. Wherever you stop, it puts a root down.
				if (mob.getTarget() instanceof ServerPlayer player && player.distanceToSqr(mob) > 16 && player.distanceToSqr(mob) < 484) {
					ServerLevel level = (ServerLevel) mob.level();
					Vec3 at = player.position();
					Telegraph.circle(level, at, 2.6, 24, AMBER).onFire(() -> {
						if (player.isAlive() && player.position().distanceTo(at) <= 2.6) {
							Damage.deal(player, mob, Hit.mob(Vitals.maxHp(player) * 0.12).knockback(0));
							Acts.effect(player, MobEffects.SLOWNESS, 4, 3);
						}
						Sfx.burst(level, at.add(0, 0.5, 0), ParticleTypes.COMPOSTER, 14, 0.4);
					});
					Acts.sound(mob, "block.moss.place", 1.4, 0.5);
				}
			}), Look.suit("bonewood_searcher").withHead());
		local(surveyor, 6);
		local(gleaner, 4);
		hunter(searcher);
		body = kit.creature(CopyBoss.body("bonewood_ribcage", "The Ribcage", EntityTypes.ZOMBIE, 2.8), null);
	}

	@Override
	public CopyBoss boss(ServerLevel level, Vec3 centre, int participants) {
		return new Ribcage(this, level, centre, participants);
	}

	/**
	 * The Ribcage: the middle of the animal, which closed round whatever it was holding and kept closing. It reaches with ribs, shuts
	 * rings of them in toward the middle, pinches each person between two walls and then a fist. At the end it grows over the
	 * floor so that whoever stops moving is rooted and struck.
	 */
	private static final class Ribcage extends CopyBoss {
		Ribcage(Copy copy, ServerLevel level, Vec3 centre, int participants) {
			super(copy, body, level, centre, participants, rare("sapwood_locket", 0.08), rare("ring_plug", 0.04));
			basicAttack(pct(11), 1.7);
			move(close(), 1.8, 16);
			move(pinch(), 1.5, 12);
			move(circles("Marrow Burst", AMBER, 4.5, 15, Blk.of("cc:cancellous"), target -> round(target.position(), 4, 7, boss().getRandom().nextDouble() * 6)), 1.4, 9);
			move(lanes("Falling Rib", IVORY, 2.2, 20, target -> {
				List<Vec3> ends = new ArrayList<>();
				for (Vec3 each : everyone()) {
					Vec3 way = com.civilcraft.slayer.Kit.flat(each.subtract(boss().position()));
					Vec3 across = way.lengthSqr() < 0.01 ? new Vec3(0, 0, 1) : new Vec3(-way.z, 0, way.x).normalize();
					ends.add(each.add(across.scale(-16)));
					ends.add(each.add(across.scale(16)));
				}
				return ends;
			}), 1.4, 8);
			move(growOver().fromPhase(2), 2.0, 24);
			phase(0.6, () -> {
				say("&7Pale moss comes up the ribs. The cage gets smaller by a hand.");
				call(gleaner, 2, 9);
			});
			phase(0.3, () -> {
				say("&cIt is closing. It was always closing.");
				call(surveyor, 3, 9);
			});
		}

		/** Three bands of rib shut in toward the middle, each a moment after the one outside it. The gaps between them are the only floor left. */
		private Move close() {
			return Move.of("The Ribs Close", (fight, target, windup) -> {
				Vec3 mid = centre();
				double[][] bands = {{25, 30}, {16, 21}, {7, 12}};
				for (int i = 0; i < bands.length; i++) {
					Telegraph ring = Telegraph.ring(level(), mid, bands[i][0], bands[i][1], windup + i * 24, IVORY);
					double edge = bands[i][1];
					fight.mark(ring, () -> {
						fight.hit(ring, pct(19), 0.9, mid);
						Sfx.circle(level(), mid.add(0, 0.5, 0), edge, ParticleTypes.WHITE_ASH, 60);
					});
				}
				Acts.sound(boss(), "block.bone_block.break", 2, 0.5);
			});
		}

		/** Two walls come in on each person from either side, then a fist where they were. Standing in the middle is the mistake. */
		private Move pinch() {
			return Move.of("Pinch", (fight, target, windup) -> {
				for (ServerPlayer player : fight.present()) {
					Vec3 at = player.position();
					Vec3 way = com.civilcraft.slayer.Kit.flat(at.subtract(boss().position()));
					way = way.lengthSqr() < 0.01 ? new Vec3(1, 0, 0) : way.normalize();
					Vec3 side = new Vec3(-way.z, 0, way.x);
					double[] gaps = {6.5, 3.2};
					for (int i = 0; i < gaps.length; i++) {
						for (int sign = -1; sign <= 1; sign += 2) {
							Vec3 from = at.add(side.scale(sign * gaps[i])).add(way.scale(-9));
							Vec3 to = at.add(side.scale(sign * gaps[i])).add(way.scale(9));
							Telegraph wall = Telegraph.line(level(), from, to, 2.2, windup + i * 20, IVORY);
							fight.mark(wall, () -> fight.hit(wall, pct(14), 0.4, at));
						}
					}
					Telegraph fist = Telegraph.circle(level(), at, 2.8, windup + 44, AMBER);
					fight.mark(fist, () -> {
						fight.hit(fist, pct(20), 0.9, at);
						Sfx.burst(level(), at.add(0, 1, 0), ParticleTypes.COMPOSTER, 16, 0.5);
					});
				}
				Acts.sound(boss(), "block.bone_block.step", 2, 0.6);
			});
		}

		/** Bark runs over the floor for four seconds. Whoever has stopped moving is rooted and struck. Whoever keeps moving is not. */
		private Move growOver() {
			return Move.of("Growing Over", (fight, target, windup) -> {
				Vec3 at = boss().position();
				Map<UUID, Vec3> last = new HashMap<>();
				Telegraph whole = Telegraph.circle(level(), centre(), 31, windup + 80, MOSS);
				fight.mark(whole, () -> Sfx.circle(level(), centre().add(0, 0.5, 0), 20, ParticleTypes.WHITE_ASH, 80));
				for (int t = windup; t < windup + 80; t += 16) {
					fight.after(t, () -> {
						Sfx.circle(level(), at.add(0, 1, 0), 3 + (level().getGameTime() % 9), ParticleTypes.COMPOSTER, 12);
						for (ServerPlayer player : fight.present()) {
							Vec3 was = last.put(player.getUUID(), player.position());
							if (was != null && was.distanceTo(player.position()) < 0.6 && player.isAlive()) {
								Damage.deal(player, boss(), Hit.mob(damage(pct(9))).knockback(0));
								Acts.effect(player, MobEffects.SLOWNESS, 2, 3);
								Sfx.burst(level(), player.position().add(0, 1, 0), ParticleTypes.COMPOSTER, 10, 0.2);
							}
						}
					});
				}
			});
		}

		@Override
		protected void dress() {
			hideBody(boss());
			BlockState bone = Blk.of("cc:old_bone"), horn = Blk.of("bone_block"), bark = Blk.of("cc:bone_bark"), moss = Blk.of("pale_moss_block"), lamp = Blk.of("shroomlight"),
				leaf = Blk.of("pale_oak_leaves[persistent=true]");
			Body cage = Body.on(boss())
				.block(horn, 0, 0.4, 0, 1.4f, 0.8f, 1.4f).block(bone, 0, 1.2, 0, 1.2f, 0.8f, 1.2f).block(horn, 0, 2.0, 0, 1.2f, 0.8f, 1.2f)
				.block(bone, 0, 2.8, 0, 1.2f, 0.8f, 1.2f).block(horn, 0, 3.6, 0, 1.2f, 0.8f, 1.2f).block(bone, 0, 4.4, 0, 1.2f, 0.8f, 1.2f)
				.block(lamp, 0, 2.9, 0.1, 0.9f, 0.9f, 0.9f);
			for (int sign = -1; sign <= 1; sign += 2) {
				for (int i = 0; i < 5; i++) {
					double y = 1.3 + i * 0.85, out = 1.5 + 0.35 * Math.sin((i + 0.5) / 5.0 * Math.PI) * 2;
					cage.block(bone, sign * out * 0.5, y + 0.2, 0.1, (float) out, 0.32f, 0.5f, sign * -18f)
						.block(horn, sign * (out + 0.6), y - 0.2, 0.6, 0.34f, 1.1f, 0.5f, sign * 8f)
						.block(bone, sign * (out * 0.7), y - 0.5, 1.2, (float) out * 0.9f, 0.3f, 0.45f, sign * 14f);
				}
				cage.block(bark, sign * 0.6, 5.3, 0, 0.5f, 1.8f, 0.5f, sign * 20f).block(horn, sign * 1.5, 6.3, 0, 0.4f, 1.8f, 0.4f, sign * 38f)
					.block(horn, sign * 2.5, 7.0, 0, 0.3f, 1.3f, 0.3f, sign * 62f).block(horn, sign * 1.2, 7.4, 0, 0.3f, 1.2f, 0.3f, sign * 10f);
			}
			cage.block(leaf, -2.4, 7.6, 0, 1.4f, 0.9f, 1.4f).block(leaf, 2.4, 7.6, 0, 1.4f, 0.9f, 1.4f).block(moss, 0, 5.1, 0, 1.3f, 0.5f, 1.3f);
			cage.start();
			onCleanup(cage::stop);
		}
	}
}
