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
import com.civilcraft.stats.Vitals;
import com.civilcraft.vfx.Beam;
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
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.network.protocol.game.ClientboundSetEntityMotionPacket;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

/**
 * Copy 6, Dry Sea. The water never came through. The sea bed lies a hundred blocks under the old shore, down shelf after shelf of
 * beaches the sea left as it went, into canyons of dead coral and white salt flats where the ships came to rest. The sky is white and
 * the sun does not move. A Division sailed in one evening and in the morning there was nothing under the keel.
 */
public final class DrySea extends Copy {
	private static MobType sailor;
	private static MobType shellback;
	private static MobType body;
	private static final Map<String, int[]> SALT = new HashMap<>();
	private static final Map<Integer, Long> ENCRUSTED = new HashMap<>();
	private static final Map<UUID, Long> BUBBLE = new HashMap<>();
	private static final Map<UUID, Double> FALLING = new HashMap<>();

	public DrySea() {
		super("6", "Dry Sea", 66, 0xD8D0B8);
	}

	@Override
	public String arrival() {
		return "Low tide. The lowest there has ever been.";
	}

	@Override
	public List<String> biomes() {
		return List.of("drysea_shelves", "drysea_reef", "drysea_saltpan");
	}

	@Override
	public List<String> rock() {
		return List.of("cc:seabed_silt", "stone", "deepslate", "sandstone");
	}

	@Override
	public String bossPlace() {
		return "drysea_whale_fall";
	}

	@Override
	public Land land(long seed, Ground original) {
		return new Seabed(seed, original);
	}

	/**
	 * Where the original had sea, and in wide arms where it did not, the ground goes down. First a shelf at the old shore, then two
	 * more, each the line the water stood at for a while, then the open floor a hundred blocks under, cut with canyons. Out on the
	 * floor there is dead reef with coral towers up to sixty blocks high. Elsewhere there is salt pan, flat and white and cracked.
	 */
	private static final class Seabed extends Echo {
		private static final int SHELVES = 0;
		private static final int REEF = 1;
		private static final int PAN = 2;
		private static final int PAN_FLOOR = -14;
		private final BlockState stone = b("stone"), deep = b("deepslate"), silt = b("cc:seabed_silt"), crust = b("cc:brine_crust"), reef = b("cc:bleached_reef"), sand = b("sand"),
			sandstone = b("sandstone"), coarse = b("coarse_dirt"), grass = b("grass_block"), kelp = b("dried_kelp_block"), bed = b("bedrock"), bone = b("bone_block[axis=y]"),
			boneX = b("bone_block[axis=x]"), bush = b("dead_bush"), glow = b("sea_lantern"), plank = b("spruce_planks"), plankStair = b("spruce_stairs[facing=east]"), gravel = b("gravel"), air = b("air"),
			fence = b("spruce_fence");
		private final BlockState[] coral = {b("dead_brain_coral_block"), b("dead_tube_coral_block"), b("dead_horn_coral_block"), b("dead_fire_coral_block"), b("dead_bubble_coral_block")};
		private final BlockState[] fans = {b("dead_brain_coral_fan"), b("dead_tube_coral"), b("dead_horn_coral_fan"), b("dead_fire_coral"), b("dead_bubble_coral_fan")};

		Seabed(long seed, Ground original) {
			super(seed, original);
		}

		@Override
		public boolean echo() {
			return false;
		}

		/** No sea, so nothing is kept above the floor for it. */
		@Override
		public int seaLevel() {
			return -56;
		}

		/** How deep the water would have been here, in the original's own blocks, with the old sea arms that cross the land added. */
		private double depth(int x, int z, int base) {
			double arm = Noise.step(0.28, 0.52, Noise.at(seed ^ 7, x, z, 420)) * 42 - Math.max(0, base - 62) * 0.7;
			return Math.max(62 - base, arm) + Noise.at(seed ^ 8, x, z, 38) * 2;
		}

		@Override
		public int biome(int x, int z) {
			int base = smooth(x, z);
			if (depth(x, z, base) < 15) {
				return SHELVES;
			}
			return Noise.at(seed ^ 9, x, z, 240) > -0.1 ? REEF : PAN;
		}

		@Override
		public int surface(int x, int z) {
			return reshape(x, z, smooth(x, z));
		}

		@Override
		protected int reshape(int x, int z, int base) {
			double d = depth(x, z, base);
			if (d <= 0) {
				return (int) Math.min(210, 62 + (base - 62) * 1.35);
			}
			if (d < 4) {
				return 59;
			}
			if (d < 9) {
				return 47;
			}
			if (d < 15) {
				return 33;
			}
			if (Noise.at(seed ^ 9, x, z, 240) <= -0.1) {
				return PAN_FLOOR;
			}
			double floor = 20 - (d - 15) * 3.2 + Noise.layers(seed ^ 10, x, z, 60, 3) * 10;
			double cut = Noise.ridge(seed ^ 5, x, z, 220);
			if (cut > 0.78) {
				floor -= (cut - 0.78) / 0.22 * 42;
			}
			return (int) Math.max(-54, floor);
		}

		@Override
		public void column(Column c) {
			int top = surface(c.x, c.z);
			int biome = biome(c.x, c.z);
			c.fill(c.minY, 0, deep);
			c.fill(1, top, stone);
			caves(c, top, 0.09);
			c.set(c.minY, bed);
			// Every few blocks down the cliffs there is a white line of salt: the water stood there for a while on its way out.
			for (int y = Math.max(c.minY + 2, top - 80); y < Math.min(top, 62); y++) {
				if (c.solid(y)) {
					c.set(y, Math.floorMod(y, 11) < 2 ? crust : Math.floorMod(y, 11) < 6 ? silt : sandstone);
				}
			}
			if (top >= 62) {
				c.fill(top - 3, top - 1, top < 66 ? sand : coarse);
				c.set(top, top < 66 ? sand : Noise.at(seed ^ 11, c.x, c.z, 24) > 0.2 ? coarse : grass);
				return;
			}
			long h = Noise.hash(seed, c.x, c.z, 4);
			double roll = Noise.unit(h);
			if (biome == SHELVES) {
				// An old beach: sand, a wrack line of dried kelp and the odd lump of reef.
				c.fill(top - 2, top, sand);
				if (roll < 0.06) {
					c.set(top, kelp);
				} else if (roll < 0.08) {
					c.set(top + 1, reef);
				}
				return;
			}
			if (biome == PAN) {
				// Salt pan, cracked into plates.
				Noise.Cell plate = Noise.cell(seed ^ 12, c.x, c.z, 7);
				c.fill(top - 2, top, crust);
				if (plate.edge() < 0.7) {
					c.set(top, silt);
				}
				if (roll < 0.004) {
					c.fill(top + 1, top + 2 + (int) (Noise.unit(Noise.mix(h)) * 6), crust);
				}
				return;
			}
			c.fill(top - 3, top, silt);
			if (roll < 0.03) {
				c.set(top, gravel);
			}
			coral(c, top);
		}

		/** Towers of dead coral, each of one kind, with arms out at every few blocks and often a flat table at the top. */
		private void coral(Column c, int top) {
			Noise.Cell t = Noise.cell(seed ^ 13, c.x, c.z, 26);
			if (t.roll(1) > 0.6) {
				return;
			}
			BlockState kind = coral[(int) (t.roll(2) * coral.length)];
			int foot = surface((int) t.x(), (int) t.z());
			double r = 1.4 + t.roll(3) * 2.2, d = t.distance();
			int tall = 18 + (int) (t.roll(4) * 44);
			double angle = Math.atan2(c.z - t.z(), c.x - t.x());
			if (d < r) {
				c.fill(top + 1, foot + tall, kind);
				if (d < 0.8 && t.roll(5) < 0.25) {
					c.set(foot + 2, glow);
				}
				return;
			}
			for (int k = 1; k * 7 < tall - 4; k++) {
				// An arm every seven blocks, turned a third of the way round from the one under it.
				double way = t.roll(6) * Math.PI * 2 + k * 2.1, off = Math.abs(Math.atan2(Math.sin(angle - way), Math.cos(angle - way)));
				double length = 3 + t.roll(7 + k) * 5;
				if (off * d < 1.0 && d < r + length) {
					int y = foot + k * 7 + (int) ((d - r) * 0.6);
					c.fill(y, y + 1, kind);
				}
			}
			double table = 5 + t.roll(9) * 4;
			if (t.roll(10) < 0.55 && d < table) {
				int y = foot + tall - (int) (d * 0.25);
				c.set(y, kind);
				if (d > table - 1.2 && Noise.unit(Noise.hash(seed, c.x, c.z, 14)) < 0.5) {
					c.set(y - 1, kind);
				}
			}
		}

		@Override
		public void dress(Dresser d) {
			// Fans and twigs of dead coral on the reef floor, and now and then the ribs of something large.
			d.scatter(6, REEF, (x, y, z) -> {
				if (d.random.nextInt(40) == 0) {
					double a = d.random.nextDouble() * Math.PI;
					for (int i = -2; i <= 2; i++) {
						d.arch((int) (x + Math.cos(a + Math.PI / 2) * i * 3), y, (int) (z + Math.sin(a + Math.PI / 2) * i * 3), a, 9 - Math.abs(i) * 2, 7 - Math.abs(i), 0.6, bone);
					}
					d.beam(x - Math.cos(a + Math.PI / 2) * 8, y, z - Math.sin(a + Math.PI / 2) * 8, x + Math.cos(a + Math.PI / 2) * 8, y, z + Math.sin(a + Math.PI / 2) * 8, 0.9, 0.5, boneX);
					return;
				}
				if (d.get(x, y - 1, z).isSolid() && d.get(x, y, z).isAir()) {
					d.set(x, y, z, fans[d.random.nextInt(fans.length)]);
				}
			});
			// Rowing boats left where the water put them, on their sides in the salt.
			d.scatter(0.15, PAN, (x, y, z) -> {
				for (int i = 0; i < 5; i++) {
					d.set(x + i, y, z, plank);
					d.set(x + i, y, z + 1, i == 0 || i == 4 ? plank : plankStair);
					d.set(x + i, y + 1, z + (i % 2), i == 0 || i == 4 ? air : plank);
				}
				d.set(x + 2, y + 1, z - 1, fence);
			});
			// Dead bushes on the dry land and the shelves, and a whale vertebra here and there.
			d.scatter(1.5, SHELVES, (x, y, z) -> {
				if (d.random.nextInt(30) == 0) {
					d.blob(x, y, z, 1.6, 1.2, 1.6, 0.1, false, bone);
					return;
				}
				if (d.get(x, y - 1, z).getBlock() == sand.getBlock() || d.get(x, y - 1, z).getBlock() == coarse.getBlock()) {
					d.set(x, y, z, bush);
				}
			});
		}
	}

	@Override
	protected void content(Kit kit) {
		Acts act = kit.acts();
		kit.block("brine_crust", "Brine Crust", 1.0, 0, "The salt the sea left behind. It is all the sea left behind.");
		kit.block("seabed_silt", "Seabed Silt", 0.9, 0, "Dry, fine and grey. It still smells of fish.");
		kit.block("bleached_reef", "Bleached Reef", 1.6, 0, "Coral gone white and hard. Something small used to live in every hole.");
		kit.ore("brinestone", "Brinestone", 0, -60, 120, 0, Items.QUARTZ, "Salt that set into stone when the water left it.");
		kit.ore("hullrust", "Hullrust", 1, -64, 70, 0, Items.RAW_IRON, "Rust in the shape of a hull plate. It still has its rivets.");
		kit.ore("pearlslate", "Pearlslate", 2, -64, 20, 2, Items.PRISMARINE_CRYSTALS, "Slate with pearl in the layers. Every layer was a tide.");
		kit.ore("deepblue", "Deepblue", 3, -64, -20, 5, Items.LAPIS_LAZULI, "The colour the water was. It kept it.");
		kit.part("tideless_earbone", "Whale's Ear Bone", Items.BONE, "Hold it to your ear. The sea is in there, the whole of it.");

		kit.armour("diving_dress", "Diving Dress", new String[] {"Brass Helmet", "Corselet and Dress", "Weighted Trousers", "Lead Boots"}, 0x8A7A5A, 1.2,
				"Made for forty fathoms. Worn in none.", DEFENSE, 22, HEALTH, 30)
			.two("Pressure: +45 Defense.", DEFENSE, 45)
			.four("Lead Boots: land from a fall of five blocks or more and the ground round you takes it instead, 240 to everything within four blocks.", STRENGTH, 30)
			.always(player -> {
				Double was = FALLING.put(player.getUUID(), player.fallDistance);
				if (was != null && was >= 5 && player.onGround()) {
					act.blast(player, player.position(), 0xC8A050, 4, 1, 240, hit -> {
					});
					Erupt.spikes(player.level(), player.position(), 3, 6, Blk.of("cc:seabed_silt"), new Erupt.Options(1.4f, 0.8f, 10, 5));
					Acts.sound(player, "entity.iron_golem.damage", 1, 0.5);
				}
			}).make();

		kit.gear("tideless_harpoon", "Tideless Harpoon", ItemKind.SPEAR, true, "Barbed for something that swims in air.",
			List.of(Kit.click("Haul In", 55, 7, "Throws a line at the enemy you look at from up to twenty blocks off. It is hauled to your feet. What cannot be moved hauls you to it.", player -> {
				LivingEntity target = Gear.aimedEnemy(player, 20);
				if (target == null) {
					return;
				}
				Vec3 hand = player.getEyePosition().add(0, -0.4, 0), them = target.getBoundingBox().getCenter();
				Beam.fire(player.level(), hand, them, new Beam.Options(0xD8C8A0, 0.1f, 10, false));
				if (Gear.resistsControl(target)) {
					Vec3 way = them.subtract(player.position()).normalize();
					player.setDeltaMovement(way.x * 2.2, 0.45, way.z * 2.2);
					player.connection.send(new ClientboundSetEntityMotionPacket(player));
					player.resetFallDistance();
				} else {
					Vec3 way = player.position().subtract(target.position());
					target.setDeltaMovement(way.x * 0.28, 0.35 + Math.max(0, way.y) * 0.08, way.z * 0.28);
					target.needsSync = true;
				}
				act.strike(player, target, 260);
				Acts.sound(player, "item.trident.riptide_1", 1, 0.8);
			})), DAMAGE, 205, STRENGTH, 90, CRIT_DAMAGE, 45);
		kit.gear("last_watch_cutlass", "Cutlass of the Last Watch", ItemKind.SWORD, false, "Whoever had the last watch saw it go. They did not write down how.",
			List.of(Kit.onHit("Salt in It", 0, "Every hit leaves salt in the wound. Each hit on the same enemy within four seconds cuts again for 40 more than the last, up to 200.", (player, target) -> {
				String key = player.getUUID() + "/" + target.getId();
				int now = (int) Tasks.tick();
				int[] was = SALT.get(key);
				int stacks = was != null && now - was[1] < 80 ? Math.min(5, was[0] + 1) : 0;
				SALT.put(key, new int[] {stacks, now});
				if (stacks > 0) {
					act.strike(player, target, 40 * stacks);
				}
			})), DAMAGE, 190, STRENGTH, 85, CRIT_CHANCE, 10);
		kit.gear("sounding_lead", "Sounding Lead", ItemKind.MACE, false, "For finding the bottom. It found it.",
			List.of(Kit.click("Sound the Depth", 60, 8, "Drops the lead where you look. It strikes for 120 plus 14 for every block it falls below your feet, up to 700.", player -> {
				Vec3 at = Acts.aim(player, 24);
				double drop = Math.max(0, player.getY() - at.y);
				double hit = Math.min(700, 120 + drop * 14);
				act.blast(player, at, 0x5A8AC8, 3, (int) Math.min(30, 8 + drop), hit, each -> Acts.sound(player.level(), at, "block.anvil.land", 1, 0.5 + Math.min(0.5, drop / 60)));
				Beam.fire(player.level(), player.getEyePosition(), at, new Beam.Options(0x8A8070, 0.08f, 14, false));
			})), DAMAGE, 255, STRENGTH, 100);
		kit.gear("salted_bow", "Salted Bow", ItemKind.BOW, false, "Strung with gut that dried in the salt. Whatever it hits dries too.",
			List.of(Kit.onHit("Encrust", 0, "An enemy you shoot goes stiff with salt for four seconds and moves at half speed.", (player, target) -> {
				ENCRUSTED.put(target.getId(), Tasks.tick() + 80);
				if (!Gear.resistsControl(target)) {
					Acts.effect(target, MobEffects.SLOWNESS, 4, 2);
				}
			}), Kit.onKill("Salt Burst", 0, "An enemy killed while it is stiff with salt bursts, striking everything within four blocks for 320.", (player, dead) -> {
				Long until = ENCRUSTED.remove(dead.getId());
				if (until != null && until >= Tasks.tick()) {
					act.blast(player, dead.position(), 0xF2EEE2, 4, 2, 320, hit -> {
					});
					Acts.ring(player.level(), dead.position(), Blk.of("cc:brine_crust"), 6, 1.2, 0.4f, 20);
					Acts.sound(player, "block.coral_block.break", 1.2, 0.6);
				}
			})), DAMAGE, 170, STRENGTH, 75, CRIT_CHANCE, 12);
		kit.gear("ghost_tide_staff", "Ghost Tide Staff", ItemKind.STAFF, false, "The water left. This remembers where it was.",
			List.of(Kit.click("The Old Wave", 70, 6, "A wave that is not there rolls out twelve blocks ahead, carrying every enemy along with it and striking each as it goes.", player -> {
				Vec3 start = player.position(), way = com.civilcraft.slayer.Kit.flat(player.getLookAngle());
				ServerLevel level = player.level();
				for (int i = 1; i <= 6; i++) {
					Vec3 front = start.add(way.scale(i * 2));
					Tasks.later(i * 3, () -> {
						Telegraph.circle(level, front, 2.4, 4, 0x6AA8E8);
						for (LivingEntity each : Gear.nearby(level, front, 2.6, Gear.enemies(player))) {
							if (!Gear.resistsControl(each)) {
								each.setDeltaMovement(way.x * 0.9, 0.2, way.z * 0.9);
								each.needsSync = true;
							}
							act.strike(player, each, 95);
						}
						Acts.sound(level, front, "entity.generic.splash", 0.8, 0.7);
					});
				}
			})), DAMAGE, 90, INTELLIGENCE, 215);

		kit.tool(ItemKind.PICKAXE, "brine_pick", "Brine Pick", "The salt comes off in sheets.", null, MINING_FORTUNE, 10);
		kit.tool(ItemKind.TOOL_AXE, "hull_axe", "Hull Axe", "Kept on deck for cutting away rigging in a storm.", null, STRENGTH, 15);
		kit.tool(ItemKind.SHOVEL, "silt_scoop", "Silt Scoop", "There is always more silt under the silt.", null, MINING_SPEED, 20);
		kit.tool(ItemKind.HOE, "kelp_rake", "Kelp Rake", "The kelp has dried where it lay. It still comes up in rows.", null, FARMING_FORTUNE, 10);
		kit.tool(ItemKind.FISHING_ROD, "dry_line", "Dry Line", "You can cast it. Nothing will bite. You can cast it anyway.", null, SEA_CREATURE_CHANCE, 2);

		kit.charm("deep_weight", "Deep Weight", Items.HEAVY_WEIGHTED_PRESSURE_PLATE, "A diver's weight. It is happier the lower you go.",
			"Below where the sea stood, you have 45 more Strength and 30 more Defense.", player -> {
				if (player.getY() < 62) {
					act.buff(player, "deep_weight", 1, STRENGTH, 45, DEFENSE, 30);
				}
			}, STRENGTH, 15, DEFENSE, 15);
		kit.charm("last_bubble", "Last Bubble", Items.GLASS_BOTTLE, "A bubble of the sea's own air, corked.",
			"When you drop under a fifth of your health it lets go: five seconds of Resistance III and Slow Falling. Once a minute.", player -> {
				long now = Tasks.tick();
				Long last = BUBBLE.get(player.getUUID());
				if (Vitals.hp(player) < Vitals.maxHp(player) * 0.2 && (last == null || now - last > 1200)) {
					BUBBLE.put(player.getUUID(), now);
					Acts.effect(player, MobEffects.RESISTANCE, 5, 3);
					Acts.effect(player, MobEffects.SLOW_FALLING, 5, 1);
					Acts.sound(player, "block.bubble_column.upwards_inside", 1.2, 1);
				}
			}, HEALTH, 50, HEALTH_REGEN, 6);
		kit.food("dried_fish", "Dried Fish", Items.DRIED_KELP, "Caught in no water. Dried in no time.", "Eat", "Gives 30 more Crit Damage and 15 more Crit Chance for a minute.", 30,
			player -> act.buff(player, "dried_fish", 60, CRIT_DAMAGE, 30, CRIT_CHANCE, 15), "minecraft:cod", 2, "minecraft:dried_kelp", 2);
		kit.food("bottled_sea", "Bottled Sea", Items.POTION, "The last of it. Somebody thought to keep some.", "Drink", "Puts out fire and gives Fire Resistance and 25 more Health Regen for a minute.", 45, player -> {
			player.clearFire();
			Acts.effect(player, MobEffects.FIRE_RESISTANCE, 60, 1);
			act.buff(player, "bottled_sea", 60, HEALTH_REGEN, 25);
		}, "minecraft:glass_bottle", 2, "minecraft:kelp", 2);
		kit.odd("listening_shell", "Listening Shell", Items.NAUTILUS_SHELL, "Hold it to your ear. You can hear where everything is.",
			Kit.click("Listen", 0, 30, "For ten seconds every creature within forty blocks shows through walls.", player -> {
				Gear.nearby(player.level(), player.position(), 40, Gear.enemies(player)).forEach(each -> Acts.effect(each, MobEffects.GLOWING, 10, 1));
				Acts.sound(player, "ambient.underwater.loop.additions.rare", 1, 1);
			}));

		sailor = kit.creature(MobType.define("drysea_beached_hand", EntityTypes.ZOMBIE).name("Beached Hand").hp(30).speed(1.0).equip(EquipmentSlot.MAINHAND, "minecraft:iron_shovel")
			.every(80, mob -> {
				// It coughs up the salt it is full of. Whoever is close gets it in the eyes.
				LivingEntity target = mob.getTarget();
				if (target != null && target.distanceToSqr(mob) < 16 && mob.level() instanceof ServerLevel level) {
					Acts.effect(target, MobEffects.BLINDNESS, 2, 1);
					Acts.ring(level, mob.position(), Blk.of("cc:brine_crust"), 6, 1.4, 0.3f, 20);
					Acts.sound(mob, "entity.drowned.ambient", 1, 0.6);
				}
			}), Look.suit("drysea_beached_hand").withHead());
		shellback = kit.creature(MobType.define("drysea_shellback", EntityTypes.SKELETON).name("Shellback").hp(24).equip(EquipmentSlot.MAINHAND, "minecraft:bow")
			.every(10, mob -> {
				// Hurt, it pulls in under its helmet and waits.
				if (mob.hurtTime == 9) {
					Acts.effect(mob, MobEffects.RESISTANCE, 3, 3);
					Acts.effect(mob, MobEffects.SLOWNESS, 3, 6);
					Acts.sound(mob, "block.iron_trapdoor.close", 1, 0.7);
				}
			}), Look.suit("drysea_shellback").withHead());
		hunter(kit.creature(MobType.define("drysea_netman", EntityTypes.VINDICATOR).name("The Netman").hp(44).speed(1.15).scale(1.1).equip(EquipmentSlot.MAINHAND, "minecraft:trident")
			.every(60, mob -> {
				// It casts a net and drags whoever is in it in.
				LivingEntity target = mob.getTarget();
				if (target != null && target.distanceToSqr(mob) < 144 && target.distanceToSqr(mob) > 9) {
					Vec3 way = mob.position().subtract(target.position()).normalize();
					target.setDeltaMovement(way.x * 1.3, 0.3, way.z * 1.3);
					target.needsSync = true;
					if (target instanceof ServerPlayer player) {
						player.connection.send(new ClientboundSetEntityMotionPacket(player));
					}
					Acts.effect(target, MobEffects.SLOWNESS, 2, 2);
					Acts.sound(mob, "entity.fishing_bobber.retrieve", 1.2, 0.6);
				}
			}), Look.suit("drysea_netman").withHead()));
		local(sailor, 6);
		local(shellback, 4);
		body = kit.creature(CopyBoss.body("drysea_tideless", "The Tideless", EntityTypes.ZOMBIE, 2.8), null);

		site("drysea_wreck", "The Wreck of the Patience", 4, "drysea_beached_hand", "drysea_beached_hand", "drysea_shellback");
		site("drysea_lighthouse", "The Light on the Shelf", 3, "drysea_shellback", "drysea_beached_hand");
		site("drysea_diving_station", "The Diving Station", 3, "drysea_beached_hand", "drysea_shellback", "drysea_shellback");
		kit.loot("drysea_wreck", Loot.drop("dried_fish", 1, 3, 0.7), Loot.drop("minecraft:gold_ingot", 2, 7, 0.5), Loot.drop("minecraft:string", 2, 6, 0.4), Loot.rare("deep_weight", 0.02));
		kit.loot("drysea_lighthouse", Loot.drop("minecraft:candle", 2, 6, 0.6), Loot.drop("bottled_sea", 1, 2, 0.5), Loot.drop("minecraft:iron_ingot", 3, 9, 0.5), Loot.rare("last_bubble", 0.02));
		kit.loot("drysea_diving_station", Loot.drop("division_scrap", 1, 3, 0.5), Loot.drop("minecraft:copper_ingot", 4, 12, 0.7), Loot.drop("crew_tag", 1, 1, 0.08), Loot.rare("listening_shell", 0.01));
		kit.loot("drysea_whale_fall", Loot.drop("minecraft:gold_ingot", 4, 12, 0.6), Loot.drop("minecraft:bone_block", 2, 6, 0.7));
	}

	@Override
	public CopyBoss boss(ServerLevel level, Vec3 centre, int participants) {
		return new Tideless(this, level, centre, participants);
	}

	/**
	 * The Tideless, the bones of a whale that never noticed the water was gone. It swims round its fall in air, breaches up out of
	 * the salt under people and at the end brings back a tide that is not there, a wall with one gap in it.
	 */
	private static final class Tideless extends CopyBoss {
		private static final int SALT = 0xF2EEE2;
		private static final int DEEP = 0x3A6AB8;
		private static final int FOAM = 0xBCE0F0;

		Tideless(Copy copy, ServerLevel level, Vec3 centre, int participants) {
			super(copy, body, level, centre, participants, rare("deep_weight", 0.08), rare("listening_shell", 0.04));
			basicAttack(pct(12), 1.8);
			move(breach(), 1.5, 10);
			move(swimRound(), 1.4, 13);
			move(Moves.summon("All Hands", sailor, 2, 5), 1.2, 20);
			move(Moves.barrage("Falling Barnacles", 6, 2.5, pct(18)), 1.2, 12);
			move(undertow(), 1.6, 14);
			move(ghostTide().fromPhase(2), 1.9, 16);
			phase(0.6, () -> {
				say("&7It turns in the air as if it were deep. Something comes down with it.");
				call(sailor, 3, 9);
			});
			phase(0.3, () -> {
				say("&cIt remembers the tide.");
				call(shellback, 3, 9);
			});
		}

		/** It goes down into the salt and comes up under somebody. */
		private Move breach() {
			return Move.of("Breach", (fight, target, windup) -> {
				fight.cue(SoundEvents.ELDER_GUARDIAN_AMBIENT, 0.5f);
				Vec3 at = target.position();
				Telegraph mark = Telegraph.circle(level(), at, 3.2, windup, SALT);
				fight.after(Math.max(1, windup - 8), () -> boss().teleportTo(at.x, at.y - 3, at.z));
				fight.mark(mark, () -> {
					boss().teleportTo(at.x, at.y, at.z);
					for (ServerPlayer hit : fight.hit(mark, pct(32), 0, at)) {
						hit.setDeltaMovement(hit.getDeltaMovement().x, 1.1, hit.getDeltaMovement().z);
						hit.connection.send(new ClientboundSetEntityMotionPacket(hit));
					}
					Erupt.spikes(level(), at, 3.2, 8, Blk.of("cc:brine_crust"), new Erupt.Options(2.8f, 0.9f, 14, 8));
				});
			});
		}

		/** It swims a lap of its fall. Each mark goes off as it passes and it is where the last one went off. */
		private Move swimRound() {
			return Move.of("Swims Round", (fight, target, windup) -> {
				fight.cue(SoundEvents.ELDER_GUARDIAN_CURSE, 0.6f);
				double start = boss().getRandom().nextDouble() * Math.PI * 2;
				int dir = boss().getRandom().nextBoolean() ? 1 : -1;
				for (int i = 0; i < 18; i++) {
					double a = start + dir * i * Math.PI / 9;
					Vec3 at = centre().add(Math.cos(a) * 13, 0, Math.sin(a) * 13);
					Telegraph mark = Telegraph.circle(level(), at, 3, windup + i * 3, DEEP);
					fight.mark(mark, () -> {
						boss().teleportTo(at.x, at.y, at.z);
						fight.hit(mark, pct(22), 0.8, at);
					});
				}
			});
		}

		/** The water that is not there goes out all at once and takes everyone toward it, and then it comes down on them. */
		private Move undertow() {
			return Move.of("Undertow", (fight, target, windup) -> {
				fight.cue(SoundEvents.BUBBLE_COLUMN_UPWARDS_AMBIENT, 0.5f);
				Vec3 at = boss().position();
				for (ServerPlayer player : present()) {
					Vec3 way = at.subtract(player.position());
					if (way.horizontalDistanceSqr() > 4) {
						way = way.normalize();
						player.setDeltaMovement(way.x * 1.4, 0.25, way.z * 1.4);
						player.connection.send(new ClientboundSetEntityMotionPacket(player));
					}
				}
				Telegraph mark = Telegraph.circle(level(), at, 6, windup, FOAM);
				fight.mark(mark, () -> fight.hit(mark, pct(30), 1.2, at));
			});
		}

		/** A wall of old water crosses the whole fall, strip after strip, with one gap in it to stand in. */
		private Move ghostTide() {
			return Move.of("The Ghost Tide", (fight, target, windup) -> {
				fight.cue(SoundEvents.ELDER_GUARDIAN_CURSE, 0.4f);
				double a = boss().getRandom().nextDouble() * Math.PI * 2;
				Vec3 way = new Vec3(Math.cos(a), 0, Math.sin(a)), side = new Vec3(-way.z, 0, way.x);
				double gap = (boss().getRandom().nextDouble() - 0.5) * 18;
				for (int i = 0; i < 9; i++) {
					Vec3 middle = centre().add(way.scale(-18 + i * 4.5));
					int when = windup + i * 5;
					Vec3[][] parts = {{middle.add(side.scale(-22)), middle.add(side.scale(gap - 2.6))}, {middle.add(side.scale(gap + 2.6)), middle.add(side.scale(22))}};
					for (Vec3[] part : parts) {
						Telegraph mark = Telegraph.line(level(), part[0], part[1], 4.4, when, DEEP);
						fight.mark(mark, () -> fight.hit(mark, pct(34), 1.0, middle.subtract(way.scale(3))));
					}
				}
			});
		}

		@Override
		protected void dress() {
			hideBody(boss());
			BlockState bone = Blk.of("bone_block"), dark = Blk.of("dead_brain_coral_block"), salt = Blk.of("calcite"), eye = Blk.of("sea_lantern"), barnacle = Blk.of("dead_tube_coral_block");
			Body worn = Body.on(boss())
				.block(bone, 0, 2.4, 1.6, 2.2f, 1.6f, 2.6f).block(bone, 0, 1.6, 2.4, 1.8f, 0.4f, 2.2f).block(salt, 0, 1.9, 3.3, 1.4f, 0.3f, 0.8f)
				.block(eye, 0.9, 2.6, 1.8, 0.3f, 0.3f, 0.3f).block(eye, -0.9, 2.6, 1.8, 0.3f, 0.3f, 0.3f)
				.block(bone, 0, 2.6, -0.2, 0.9f, 0.9f, 0.9f).block(bone, 0, 2.7, -1.2, 0.8f, 0.8f, 0.8f).block(bone, 0, 2.8, -2.2, 0.7f, 0.7f, 0.7f).block(bone, 0, 2.9, -3.1, 0.6f, 0.6f, 0.6f)
				.block(bone, 0, 3.0, -3.9, 0.5f, 0.5f, 0.5f).block(bone, 0, 3.1, -4.7, 2.6f, 0.25f, 0.8f)
				.block(bone, 1.1, 2.0, -0.4, 0.2f, 1.6f, 0.2f, 20).block(bone, -1.1, 2.0, -0.4, 0.2f, 1.6f, 0.2f, -20).block(bone, 1.0, 2.1, -1.4, 0.2f, 1.4f, 0.2f, 20).block(bone, -1.0, 2.1, -1.4, 0.2f, 1.4f, 0.2f, -20)
				.block(bone, 1.6, 2.2, 0.3, 1.4f, 0.2f, 0.7f).block(bone, -1.6, 2.2, 0.3, 1.4f, 0.2f, 0.7f)
				.block(barnacle, 0.6, 3.25, 1.2, 0.4f, 0.3f, 0.4f).block(dark, -0.5, 3.2, 0.9, 0.35f, 0.3f, 0.35f);
			worn.start();
			onCleanup(worn::stop);
		}
	}

	/** Under the white sky the heat comes off the salt. Stand out on it long enough and your eyes go. */
	@Override
	public void breathe(ServerPlayer player, ServerLevel level) {
		BlockPos under = player.blockPosition().below();
		if (level.getBlockState(under).is(Blk.of("cc:brine_crust").getBlock()) && level.canSeeSky(player.blockPosition()) && level.getRandom().nextInt(6) == 0) {
			Acts.effect(player, MobEffects.NAUSEA, 4, 1);
		}
		if (level.getRandom().nextInt(25) == 0) {
			Acts.sound(level, player.position().add(level.getRandom().nextGaussian() * 20, 4, level.getRandom().nextGaussian() * 20), "ambient.underwater.exit", 0.4, 0.6);
		}
	}
}
