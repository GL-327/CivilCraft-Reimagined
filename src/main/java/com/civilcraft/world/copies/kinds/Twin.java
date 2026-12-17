package com.civilcraft.world.copies.kinds;

import static com.civilcraft.stats.Stat.CRIT_CHANCE;
import static com.civilcraft.stats.Stat.CRIT_DAMAGE;
import static com.civilcraft.stats.Stat.DAMAGE;
import static com.civilcraft.stats.Stat.DEFENSE;
import static com.civilcraft.stats.Stat.FARMING_FORTUNE;
import static com.civilcraft.stats.Stat.FISHING_SPEED;
import static com.civilcraft.stats.Stat.FORAGING_FORTUNE;
import static com.civilcraft.stats.Stat.HEALTH;
import static com.civilcraft.stats.Stat.HEALTH_REGEN;
import static com.civilcraft.stats.Stat.INTELLIGENCE;
import static com.civilcraft.stats.Stat.MINING_FORTUNE;
import static com.civilcraft.stats.Stat.MINING_SPEED;
import static com.civilcraft.stats.Stat.SPEED;
import static com.civilcraft.stats.Stat.STRENGTH;

import com.civilcraft.core.Tasks;
import com.civilcraft.items.Ability;
import com.civilcraft.items.ItemKind;
import com.civilcraft.items.Trigger;
import com.civilcraft.items.ability.slayer.Gear;
import com.civilcraft.mobs.Loot;
import com.civilcraft.mobs.MobType;
import com.civilcraft.mobs.boss.Move;
import com.civilcraft.mobs.boss.Moves;
import com.civilcraft.mobs.look.Look;
import com.civilcraft.slayer.Body;
import com.civilcraft.stats.Mana;
import com.civilcraft.stats.Vitals;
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
import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Items;
import net.minecraft.world.phys.Vec3;

/**
 * Copy 2, The Twin. The server world's own ground, hill for hill, with nobody in it. The lawns are mown, lamps are lit, tables
 * are laid out of doors and the people who do it only move when nobody is looking at them.
 */
public final class Twin extends Copy {
	private static MobType guest;
	private static MobType body;

	public Twin() {
		super("2", "The Twin", 97, 0xE8D8B0);
	}

	@Override
	public String arrival() {
		return "You know this hill. Somebody has mown it.";
	}

	@Override
	public List<String> biomes() {
		return List.of();
	}

	@Override
	public List<String> rock() {
		return List.of("stone", "deepslate", "granite", "diorite", "andesite", "tuff");
	}

	@Override
	public String bossPlace() {
		return "twin_manor";
	}

	/** Everything here comes in a pair, the manor too. */
	@Override
	public int bossRooms() {
		return 2;
	}

	@Override
	public boolean originalStructures() {
		return true;
	}

	@Override
	public Land land(long seed, Ground original) {
		return new Lawn(seed, original);
	}

	/** The original's ground with nothing moved. Only what has been done to it since is different. */
	private static final class Lawn extends Echo {
		private final net.minecraft.world.level.block.state.BlockState turf = b("cc:mown_turf"), grass = b("grass_block"), lamp = b("lantern"), post = b("spruce_fence"),
			table = b("spruce_pressure_plate"), leg = b("spruce_fence"), candle = b("candle[lit=true,candles=2]"), path = b("cc:swept_path"), plate = b("spruce_slab[type=top]"),
			seatWest = b("spruce_stairs[facing=west]"), seatEast = b("spruce_stairs[facing=east]"), hedge = b("azalea_leaves[persistent=true]");

		Lawn(long seed, Ground original) {
			super(seed, original);
		}

		@Override
		protected int reshape(int x, int z, int base) {
			return base;
		}

		@Override
		public int biome(int x, int z) {
			return -1;
		}

		@Override
		public void column(Column c) {
			int top = c.top();
			if (c.get(top) != grass) {
				return;
			}
			// A path winds through the middle of some lawns, as if it went somewhere.
			if (Noise.at(seed ^ 3, c.x, c.z, 420) > 0.12 && Math.abs(Noise.at(seed ^ 4, c.x, c.z, 190)) < 0.018) {
				c.set(top, path);
			} else if (Noise.at(seed ^ 2, c.x, c.z, 130) > 0.2) {
				c.set(top, turf);
			}
		}

		@Override
		public void dress(Dresser d) {
			d.scatter(0.12, -1, (x, y, z) -> {
				if (d.get(x, y - 1, z).getBlock() != turf.getBlock()) {
					return;
				}
				switch (d.random.nextInt(5)) {
					case 0 -> {
						// A table for two, laid and lit.
						d.set(x, y, z, plate);
						d.set(x, y + 1, z, candle);
						// A stair's back is on the side it faces, so each seat faces away from the table.
						d.set(x - 1, y, z, seatWest);
						d.set(x + 1, y, z, seatEast);
					}
					case 1 -> {
						// A bed made up in the open.
						d.set(x, y, z, b("white_bed[facing=north,part=foot]"));
						d.set(x, y, z - 1, b("white_bed[facing=north,part=head]"));
						d.set(x + 1, y, z - 1, plate);
						d.set(x + 1, y + 1, z - 1, lamp);
					}
					case 2 -> {
						for (int i = -3; i <= 3; i++) {
							d.set(x + i, y, z, hedge);
							d.set(x + i, y + 1, z, hedge);
						}
					}
					default -> {
						d.post(x, y, z, 3, post);
						d.set(x, y + 3, z, lamp);
					}
				}
			});
		}
	}

	@Override
	protected void content(Kit kit) {
		Acts act = kit.acts();
		kit.block("mown_turf", "Mown Turf", 0.6, 0, "Cut in stripes, this morning by the look of it.");
		kit.block("swept_path", "Swept Path", 0.8, 0, "There is not a leaf on it.");
		kit.ore("twinsilver", "Twinsilver", 0, -32, 110, 0, Items.IRON_NUGGET, "Every piece has another just like it somewhere near.");
		kit.ore("warmstone", "Warmstone", 1, -40, 64, 3, Items.BRICK, "Warm, like a seat somebody has only just left.");
		kit.ore("halfgold", "Halfgold", 2, -64, 32, 0, Items.GOLD_NUGGET, "Gold on one side. Nobody has found what the other side is.");
		kit.ore("keepsake", "Keepsake", 3, -64, 8, 5, Items.AMETHYST_SHARD, "Look into it long enough and you remember something that did not happen to you.");
		kit.part("house_bell", "House Bell", Items.BELL, "Ring it and something in another room stands up.");

		kit.armour("housekeep", "Housekeeping", new String[] {"Starched Cap", "Pressed Apron", "Creased Trousers", "Quiet Shoes"}, 0x2A2C36, 1.0,
				"Laid out for you at the foot of the bed. It is your size.", HEALTH_REGEN, 12, SPEED, 8)
			.two("Nothing is out of place. +20 Speed.", SPEED, 20)
			.four("Good Order: eight seconds after you were last hurt you are tidied up, +90 Defense and 3% of your health a second until something touches you.", DEFENSE, 20)
			.always(player -> {
				if (Tasks.tick() - player.getLastHurtByMobTimestamp() > 160 && player.hurtTime == 0 && player.tickCount % 20 == 0 && Vitals.hp(player) > 0) {
					act.buff(player, "good_order", 1.5, DEFENSE, 90);
					Acts.heal(player, 0.03);
				}
			}).make();

		kit.gear("carver_for_twelve", "Carver for Twelve", ItemKind.SWORD, true, "There were places laid for twelve. The joint is still warm.",
			List.of(Ability.of("Serve", Trigger.RIGHT_CLICK, "Carves three thin lines out in front of you. Each one cuts everything it passes through.", Acts.go(player -> {
				for (int turn = -18; turn <= 18; turn += 18) {
					Vec3 look = com.civilcraft.slayer.Kit.rotate(player.getLookAngle(), Math.toRadians(turn));
					Vec3 from = player.getEyePosition().add(0, -0.4, 0), to = from.add(look.scale(9));
					Gear.along(player, from, to, 0.9).forEach(hit -> act.strike(player, hit, 190));
					com.civilcraft.vfx.Beam.fire(player.level(), from, to, new com.civilcraft.vfx.Beam.Options(0xF2E8D0, 0.12f, 6, false));
				}
				Acts.sound(player, "item.trident.throw", 0.9f, 1.5f);
			})).mana(45).cooldown(4)), DAMAGE, 205, STRENGTH, 90, CRIT_DAMAGE, 45);
		kit.gear("letter_knife", "Letter Knife", ItemKind.DAGGER, false, "For opening what is not addressed to you.",
			List.of(Ability.of("First Cut", Trigger.ON_HIT, "The first cut on something that is unhurt goes in twice as deep again.", use -> {
				LivingEntity target = use.context().target();
				if (target == null || Vitals.hp(target) + use.context().amount() < Vitals.maxHp(target) * 0.99) {
					return false;
				}
				act.strike(use.player(), target, 260);
				Acts.sound(use.player(), "item.book.page_turn", 1f, 1.4f);
				return true;
			})), DAMAGE, 118, STRENGTH, 60, CRIT_CHANCE, 16, SPEED, 8);
		kit.gear("iron_doorstop", "Iron Doorstop", ItemKind.MACE, false, "It has held a door for longer than you have been alive.",
			List.of(Ability.of("Held Open", Trigger.RIGHT_CLICK, "Sets it down hard where you are looking. Nothing inside the ring can leave it for four seconds.", Acts.go(player -> {
				Vec3 at = Acts.aim(player, 12);
				act.blast(player, at, 0xB8B0A0, 4, 8, 160, hit -> Acts.sound(player, "block.anvil.land", 0.7f, 0.7f));
				Acts.patch(player, at, 0xB8B0A0, 4, 80, held -> Acts.effect(held, MobEffects.SLOWNESS, 0.8, 8));
			})).mana(60).cooldown(9)), DAMAGE, 250, STRENGTH, 100);
		kit.gear("curtain_rail", "Curtain Rail", ItemKind.BOW, false, "The cord is the pull from the drawing room. The tassel is still on it.",
			List.of(Ability.of("Draw the Curtain", Trigger.LEFT_CLICK, "Drops a curtain across the way ahead. Whoever walks through it comes out slow and half blind.", Acts.go(player -> {
				Vec3 ahead = Acts.aim(player, 10), side = com.civilcraft.slayer.Kit.rotate(com.civilcraft.slayer.Kit.flat(player.getLookAngle()), Math.PI / 2);
				for (int i = -2; i <= 2; i++) {
					Acts.patch(player, ahead.add(side.scale(i * 2.2)), 0x8A2438, 1.4, 120, caught -> {
						Acts.effect(caught, MobEffects.SLOWNESS, 2, 3);
						Acts.effect(caught, MobEffects.WEAKNESS, 2, 2);
					});
				}
				Acts.sound(player, "block.wool.place", 1f, 0.6f);
			})).mana(50).cooldown(12)), DAMAGE, 165, STRENGTH, 80, CRIT_CHANCE, 10);
		kit.gear("bell_pull", "Bell Pull", ItemKind.STAFF, false, "Pull it and wait. Somebody always comes.",
			List.of(Ability.of("Ring Three Times", Trigger.RIGHT_CLICK, "Rings where you stand three times, wider each time. Every ring strikes what it reaches.", Acts.go(player -> {
				for (int ring = 0; ring < 3; ring++) {
					int wide = 4 + ring * 2;
					Tasks.later(ring * 12, () -> {
						if (player.isAlive()) {
							act.blast(player, player.position(), 0xF0D890, wide, 4, 130, hit -> {
							});
							Acts.sound(player, "block.bell.use", 1f, 1.3f - wide * 0.06f);
						}
					});
				}
			})).mana(70).cooldown(5)), DAMAGE, 85, INTELLIGENCE, 210);

		kit.gear("coal_hammer", "Coal Hammer", ItemKind.PICKAXE, false, "Hung by the scuttle, where it belongs.",
			List.of(Ability.of("Stoke", Trigger.RIGHT_CLICK, "+120 Mining Speed for 12 seconds.", Acts.go(player -> act.buff(player, "stoke", 12, MINING_SPEED, 120))).mana(30).cooldown(25)),
			DAMAGE, 60, MINING_SPEED, 160, MINING_FORTUNE, 28);
		kit.gear("kindling_axe", "Kindling Axe", ItemKind.TOOL_AXE, false, "The log pile never gets any smaller.", List.of(), DAMAGE, 80, FORAGING_FORTUNE, 45, STRENGTH, 20);
		kit.gear("ash_shovel", "Ash Shovel", ItemKind.SHOVEL, false, "The grates are swept before anyone is up.", List.of(), DAMAGE, 50, MINING_SPEED, 190, SPEED, 6);
		kit.gear("border_edger", "Border Edger", ItemKind.HOE, false, "Cuts a lawn so straight it looks drawn.", List.of(), DAMAGE, 40, FARMING_FORTUNE, 48, SPEED, 8);
		kit.gear("pond_rod", "Pond Rod", ItemKind.FISHING_ROD, false, "The fish in the pond have been counted.", List.of(), DAMAGE, 30, FISHING_SPEED, 34, HEALTH, 40);

		kit.charm("spare_key", "Spare Key", Items.TRIPWIRE_HOOK, "It was under the mat. It fits every door in this world.",
			"Indoors, with a roof close over your head, you mend.", player -> {
				BlockPos head = player.blockPosition();
				for (int up = 2; up <= 6; up++) {
					if (player.level().getBlockState(head.above(up)).isSolid()) {
						Acts.heal(player, 0.008);
						return;
					}
				}
			}, HEALTH, 60, DEFENSE, 20);
		kit.charm("kettle_lid", "Kettle Lid", Items.HEAVY_WEIGHTED_PRESSURE_PLATE, "It rattles when there is somebody else in the house.",
			"Stand still and your mana comes to the boil.", player -> {
				if (player.getDeltaMovement().horizontalDistanceSqr() < 0.0004) {
					Mana.restore(player, Mana.max(player) * 0.02);
				}
			}, INTELLIGENCE, 90);
		kit.food("sunday_roast", "Sunday Roast", Items.COOKED_BEEF, "It has been Sunday here for some time.", "Eat", "Heals 35% of your health.", 12, player -> Acts.heal(player, 0.35),
			"minecraft:beef", 2, "minecraft:potato", 2);
		kit.food("cold_tea", "Cold Tea", Items.HONEY_BOTTLE, "Poured for somebody who did not come down.", "Drink", "+40 Speed for 30 seconds.", 20,
			player -> Acts.effect(player, MobEffects.SPEED, 30, 2), "minecraft:wheat_seeds", 4, "minecraft:glass_bottle", 2);
		kit.odd("place_setting", "Place Setting", Items.BOWL, "One knife, one fork and one spoon. The card has your name on it.",
			Ability.of("Sit Down", Trigger.RIGHT_CLICK, "Lays a table where you stand for ten seconds. Everyone on your side near it eats: 5% of their health each second, and nothing can push them.", Acts.go(player -> {
				Vec3 at = player.position();
				Acts.ring(player.level(), at, Blk.of("white_wool"), 8, 2.6, 0.5f, 200);
				Tasks.Handle meal = Tasks.every(20, () -> player.level().players().stream().filter(each -> each.position().distanceTo(at) < 6 && (each == player || Gear.friendly(player, each))).forEach(each -> {
					Acts.heal(each, 0.05);
					Acts.effect(each, MobEffects.RESISTANCE, 1.5, 1);
				}));
				Tasks.later(200, meal::cancel);
				Acts.sound(player, "block.decorated_pot.insert", 1f, 1.2f);
			})).cooldown(60));

		creatures(kit);
		site("twin_kept_house", "The Kept House", 5, "twin_houseguest", "twin_houseguest", "twin_footman");
		site("twin_fete", "The Garden Party", 3, "twin_footman", "twin_footman", "twin_houseguest", "twin_houseguest");
		site("twin_division_one", "Division 1's Second House", 2, "twin_houseguest", "twin_houseguest", "twin_houseguest");
		kit.loot("twin_kept_house", Loot.drop("minecraft:candle", 1, 4, 0.6), Loot.drop("sunday_roast", 1, 2, 0.5), Loot.drop("minecraft:iron_ingot", 3, 9, 0.6), Loot.rare("spare_key", 0.02));
		kit.loot("twin_fete", Loot.drop("cold_tea", 1, 3, 0.7), Loot.drop("minecraft:cake", 1, 1, 0.5), Loot.drop("minecraft:gold_ingot", 2, 6, 0.4), Loot.rare("kettle_lid", 0.02));
		kit.loot("twin_division_one", Loot.drop("crew_tag", 1, 1, 0.08), Loot.drop("enchanted_iron", 1, 4, 0.5), Loot.drop("division_scrap", 1, 3, 0.4), Loot.rare("place_setting", 0.01));
		kit.loot("twin_manor", Loot.drop("sunday_roast", 2, 4, 0.8), Loot.drop("minecraft:gold_ingot", 4, 12, 0.6));
	}

	private void creatures(Kit kit) {
		guest = kit.creature(MobType.define("twin_houseguest", EntityTypes.ZOMBIE).name("Houseguest").hp(26).speed(1.25)
			.equip(EquipmentSlot.OFFHAND, "minecraft:candle").every(4, Twin::unwatched), Look.suit("twin_guest").withHead());
		MobType footman = kit.creature(MobType.define("twin_footman", EntityTypes.SKELETON).name("Footman").hp(22)
			.equip(EquipmentSlot.MAINHAND, "minecraft:bow"), Look.suit("twin_footman").withHead());
		MobType valet = kit.creature(MobType.define("twin_valet", EntityTypes.WITHER_SKELETON).name("The Valet").hp(40).scale(1.15)
			.equip(EquipmentSlot.MAINHAND, "minecraft:shears").every(140, mob -> {
				// He is always just behind you.
				LivingEntity target = mob.getTarget();
				if (target != null && target.distanceToSqr(mob) > 9) {
					Vec3 behind = target.position().subtract(target.getLookAngle().multiply(1, 0, 1).normalize().scale(2));
					BlockPos spot = BlockPos.containing(behind);
					if (mob.level().getBlockState(spot).isAir() && mob.level().getBlockState(spot.above()).isAir()) {
						mob.teleportTo(behind.x, target.getY(), behind.z);
						Acts.sound(mob, "block.wooden_door.close", 1, 0.7);
					}
				}
			}), Look.suit("twin_valet").withHead());
		local(guest, 6);
		local(footman, 4);
		hunter(valet);
		body = kit.creature(CopyBoss.body("twin_housekeeper", "The Housekeeper", EntityTypes.ZOMBIE, 2.4), null);
	}

	/** Stands like furniture while anybody is looking at it. */
	private static void unwatched(Mob mob) {
		boolean seen = false;
		for (Player player : mob.level().players()) {
			if (player.distanceToSqr(mob) < 32 * 32 && !player.isSpectator()) {
				Vec3 way = mob.getEyePosition().subtract(player.getEyePosition()).normalize();
				seen |= player.getLookAngle().dot(way) > 0.62 && player.hasLineOfSight(mob);
			}
		}
		mob.setNoAi(seen && mob.hurtTime == 0);
	}

	@Override
	public CopyBoss boss(ServerLevel level, Vec3 centre, int participants) {
		return new Housekeeper(this, level, centre, participants);
	}

	/**
	 * The Housekeeper. Everything has its place: a broom that sweeps people to the wall, places laid for each of them that close
	 * like a cloche, and at the end the floor itself is done in squares, one half and then the other.
	 */
	private static final class Housekeeper extends CopyBoss {
		private static final int LINEN = 0xF2EBDC;
		private static final int TILE = 4;
		private int turn;

		Housekeeper(Copy copy, ServerLevel level, Vec3 centre, int participants) {
			super(copy, body, level, centre, participants, rare("spare_key", 0.08), rare("place_setting", 0.04));
			basicAttack(pct(11), 1.6);
			move(Moves.breath("Sweep", 110, 11, pct(24)), 1.2, 7);
			move(circles("A Place for Everyone", LINEN, 2.6, 34, Blk.of("quartz_block"), target -> everyone()), 1.5, 9);
			move(circles("Lay the Table", LINEN, 2.2, 26, Blk.of("white_wool"), target -> {
				List<Vec3> places = new ArrayList<>(round(boss().position(), 5, 5, turn * 0.4));
				places.addAll(round(boss().position(), 9, 10, turn++ * 0.4));
				return places;
			}), 1.4, 12);
			move(Moves.nova("Shake the Rug", 4, 13, pct(28)), 1.5, 14);
			move(squares().fromPhase(3), 1.8, 11);
			phase(0.65, () -> {
				say("&7She claps twice. Somebody gets up.");
				call(guest, 3, 8);
			});
			phase(0.35, () -> {
				say("&cShe has started on the floor.");
				call(guest, 2, 9);
			});
		}

		/** Half the floor in squares, then the other half a moment after. The safe half is always the one that has just been done. */
		private Move squares() {
			return Move.of("Do the Floor", (fight, target, windup) -> {
				int side = turn++ % 2;
				for (int half = 0; half < 2; half++) {
					int odd = (half + side) % 2;
					after(half * 22, () -> {
						for (int i = -3; i <= 3; i++) {
							for (int j = -3; j <= 3; j++) {
								if (Math.floorMod(i + j, 2) == odd) {
									Vec3 at = centre().add(i * TILE, 0, j * TILE);
									var mark = com.civilcraft.vfx.Telegraph.circle(level(), at, TILE / 2.0, windup, LINEN);
									fight.mark(mark, () -> fight.hit(mark, pct(22), 0.3, at, true));
								}
							}
						}
					});
				}
			});
		}

		@Override
		protected void dress() {
			hideBody(boss());
			var black = Blk.of("black_wool");
			var white = Blk.of("quartz_block");
			var skin = Blk.of("bone_block");
			Body worn = Body.on(boss())
				.block(black, 0, 1.3, 0, 2.6f, 2.6f, 2.2f).block(black, 0, 2.9, 0, 1.8f, 1.2f, 1.4f).block(white, 0, 1.6, 1.0, 1.5f, 2.6f, 0.3f)
				.block(white, 0, 3.2, 0.66, 1.2f, 0.8f, 0.2f).block(black, 1.1, 2.7, 0, 0.5f, 1.9f, 0.6f).block(black, -1.1, 2.7, 0.2, 0.5f, 1.9f, 0.6f)
				.block(skin, 0, 4.1, 0, 1.0f, 1.1f, 1.0f).block(white, 0, 4.75, -0.1, 1.3f, 0.35f, 1.3f).block(white, 0, 5.0, -0.2, 0.8f, 0.4f, 0.8f)
				.block(Blk.of("gold_block"), 0.95, 1.9, 1.05, 0.35f, 0.35f, 0.15f).block(Blk.of("gold_block"), 0.95, 1.5, 1.05, 0.12f, 0.5f, 0.12f)
				.block(Blk.of("stripped_spruce_log"), -1.7, 2.6, 0.9, 0.2f, 4.8f, 0.2f).block(Blk.of("hay_block"), -1.7, 0.4, 0.9, 1.0f, 0.9f, 0.5f);
			worn.start();
			onCleanup(worn::stop);
		}
	}

	private static com.civilcraft.world.boss.Rewards.Rare rare(String item, double chance) {
		return new com.civilcraft.world.boss.Rewards.Rare(item, chance, chance / 3);
	}

	/** Who lives here never goes short. */
	@Override
	public void breathe(ServerPlayer player, ServerLevel level) {
		if (player.tickCount % 200 < 20 && level.getRandom().nextInt(4) == 0) {
			Vec3 off = player.position().add(level.getRandom().nextGaussian() * 9, 1, level.getRandom().nextGaussian() * 9);
			Acts.sound(level, off, level.getRandom().nextBoolean() ? "block.wooden_door.close" : "block.lantern.place", 0.5, 0.8);
		}
	}
}
