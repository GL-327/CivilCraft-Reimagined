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
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

/**
 * Copy 3, Left Hand. The server world seen in a mirror and pulled up a third higher. Its rivers climb the hills, some of its trees
 * stand on their heads and the people who came to map it are still following their own compasses.
 */
public final class LeftHand extends Copy {
	private static MobType hander;
	private static MobType body;

	public LeftHand() {
		super("3", "Left Hand", 92, 0x7FB8C8);
	}

	@Override
	public String arrival() {
		return "It is all here. It is all on the other side.";
	}

	@Override
	public List<String> biomes() {
		return List.of();
	}

	@Override
	public List<String> rock() {
		return List.of("stone", "deepslate", "cc:counter_slate");
	}

	@Override
	public String bossPlace() {
		return "left_meridian";
	}

	@Override
	public boolean mirrored() {
		return true;
	}

	@Override
	public int biomePace() {
		return 2;
	}

	@Override
	public Land land(long seed, Ground original) {
		return new Mirror(seed, original);
	}

	private static final class Mirror extends Echo {
		private final BlockState rock = b("stone"), deep = b("deepslate"), slate = b("cc:counter_slate"), grass = b("grass_block"), dirt = b("dirt"), sand = b("sand"), water = b("water"),
			snow = b("snow_block"), bed = b("bedrock"), chalk = b("cc:chart_stone"), log = b("birch_log[axis=y]"), leaves = b("birch_leaves[persistent=true]"), root = b("hanging_roots"), sign = b("stripped_birch_log[axis=y]");

		Mirror(long seed, Ground original) {
			super(seed, original);
		}

		@Override
		public boolean echo() {
			// The original's own chunk cannot be turned round, so each column is read from the other side instead.
			return false;
		}

		@Override
		public boolean original() {
			return true;
		}

		@Override
		public int surface(int x, int z) {
			return reshape(x, z, smooth(x, z));
		}

		@Override
		protected int reshape(int x, int z, int base) {
			return base <= 63 ? base : (int) Math.round(63 + (base - 63) * 1.35);
		}

		@Override
		public int biome(int x, int z) {
			return -1;
		}

		@Override
		public void column(Column c) {
			int top = surface(c.x, c.z);
			c.fill(c.minY, 0, deep);
			c.fill(1, top, rock);
			caves(c, top, 0.11);
			c.fill(top + 1, 62, water);
			c.set(c.minY, bed);
			double lean = (c.x + c.z * 0.4 + top * 1.6) / 11;
			for (int y = top - 40; y < top; y++) {
				// Bands in the rock that lean the wrong way.
				if (Math.floorMod((int) Math.floor((c.x - y * 1.7) / 9), 5) == 0 && c.solid(y)) {
					c.set(y, slate);
				}
			}
			BlockState skin = top < 64 ? sand : top > 168 ? snow : grass;
			c.set(top, skin);
			c.fill(top - 3, top - 1, top < 64 ? sand : dirt);
			double river = Math.abs(Noise.at(seed ^ 5, c.x, c.z, 260));
			if (top > 66 && river < 0.028) {
				// It runs up the hill, level with the ground all the way.
				c.set(top, water);
				c.set(top - 1, chalk);
			} else if (top > 66 && river < 0.045) {
				c.set(top, chalk);
			} else if (Math.floorMod((int) lean, 37) == 0 && top > 70 && skin == grass && Noise.at(seed ^ 6, c.x, c.z, 90) > 0.45) {
				c.set(top, chalk);
			}
		}

		@Override
		public void dress(Dresser d) {
			d.scatter(0.5, -1, (x, y, z) -> {
				if (d.get(x, y - 1, z).getBlock() != grass.getBlock()) {
					return;
				}
				if (d.random.nextInt(5) == 0) {
					// A surveyor's post. Every one of them points at whoever is reading it.
					d.post(x, y, z, 3, sign);
					d.set(x, y + 3, z, chalk);
					return;
				}
				// A tree on its head: the crown on the ground and the roots in the air.
				int tall = d.range(6, 10);
				d.blob(x, y + 1, z, 2.8, 2.2, 2.8, 0.3, true, leaves);
				d.post(x, y, z, tall, log);
				for (int i = 0; i < 6; i++) {
					double a = i * Math.PI / 3;
					d.beam(x, y + tall, z, x + Math.cos(a) * 3, y + tall + d.range(0, 2), z + Math.sin(a) * 3, 0.4, 0.4, log);
				}
			});
		}
	}

	@Override
	protected void content(Kit kit) {
		Acts act = kit.acts();
		kit.block("counter_slate", "Counter Slate", 1.8, 0, "Every band in it leans the wrong way.");
		kit.block("chart_stone", "Chart Stone", 1.2, 0, "Pale and flat. Somebody has started a map on it.");
		kit.ore("sinistrite", "Sinistrite", 0, -40, 130, 0, Items.PRISMARINE_SHARD, "It can only be picked up with the left hand. Try it.");
		kit.ore("mirrorlead", "Mirrorlead", 1, -48, 70, 0, Items.IRON_NUGGET, "A dull metal with one bright side, and the bright side is always away from you.");
		kit.ore("widdershin", "Widdershin", 2, -64, 30, 0, Items.COPPER_NUGGET, "Screws made of it tighten the other way.");
		kit.ore("backglass", "Backglass", 3, -64, 6, 4, Items.AMETHYST_SHARD, "You can see the back of your own head in it.");
		kit.part("backwards_compass", "Backwards Compass", Items.COMPASS, "It is sure of itself. It has always been sure of itself.");

		kit.armour("contrary", "Contrary", new String[] {"Sighting Hood", "One-Shouldered Coat", "Wrong-Buttoned Breeches", "Left Boots"}, 0x3F6E7C, 1.0,
				"Cut from a pattern that was read through the back of the paper.", STRENGTH, 22, CRIT_CHANCE, 5)
			.two("What is meant for you finds its way back. +12 Crit Chance.", CRIT_CHANCE, 12)
			.four("The Other Way: a fifth of every blow you take lands on whoever dealt it, and you mend by 3% of your health.", STRENGTH, 45)
			.on(1, Kit.onHurt("The Other Way", 0.5, "With the whole set worn, a blow comes back to whoever dealt it and you mend by 3% of your health.", (player, from) -> {
				if (Gear.setForm(player, "contrary") > 0) {
					act.strike(player, from, 120);
					Acts.heal(player, 0.03);
				}
			})).make();

		kit.gear("the_other_sabre", "The Other Sabre", ItemKind.SWORD, true, "It hangs on the right hip. It was made for somebody who was you.",
			List.of(Kit.click("Step Back", 40, 4, "Throws you back the way you came and leaves the cut standing where you were. It opens a moment later.", player -> {
				Vec3 at = player.position();
				Acts.leap(player, -1.3, 0.35);
				act.blast(player, at, 0x7FE0F0, 4.5, 10, 360, hit -> hit.forEach(each -> Acts.effect(each, MobEffects.WEAKNESS, 4, 1)));
				Acts.sound(player, "item.trident.return", 1, 0.8);
			})), DAMAGE, 210, STRENGTH, 85, CRIT_DAMAGE, 50);
		kit.gear("widdershins_axe", "Widdershins Axe", ItemKind.AXE, false, "Swing it the way that feels wrong.",
			List.of(Kit.onHit("Widdershins", 0, "Every fourth hit turns you right round against the clock and cuts everything beside you.", (player, target) -> {
				if (Acts.every(player, "widdershins", 4)) {
					Gear.slash(player, 0xD8884A, 4.5, 350);
					Gear.nearby(player.level(), player.position(), 4.5, Gear.enemies(player)).forEach(each -> act.strike(player, each, 180));
					Acts.sound(player, "entity.player.attack.sweep", 1, 0.6);
				}
			})), DAMAGE, 235, STRENGTH, 100);
		kit.gear("backsight", "Backsight", ItemKind.SPEAR, false, "A levelling staff with a point at each end, since nobody could agree which was the front.",
			List.of(Kit.click("Fore and Back", 45, 3, "A thrust in front of you and the same thrust behind you.", player -> {
				Vec3 eye = player.getEyePosition().add(0, -0.4, 0), look = player.getLookAngle();
				for (int side = -1; side <= 1; side += 2) {
					Vec3 end = eye.add(look.scale(11 * side));
					Gear.along(player, eye, end, 0.9).forEach(each -> act.strike(player, each, 300));
					com.civilcraft.vfx.Beam.fire(player.level(), eye, end, new com.civilcraft.vfx.Beam.Options(0x9CE8F0, 0.2f, 7, true));
				}
			})), DAMAGE, 175, STRENGTH, 85, SPEED, 10);
		kit.gear("return_bow", "Return Bow", ItemKind.BOW, false, "The arrow has already been where it is going.",
			List.of(Kit.onHit("On the Way Back", 0.4, "Each arrow comes back to your hand and goes through everything in between.", (player, target) -> {
				Vec3 from = target.getBoundingBox().getCenter(), to = player.getEyePosition().add(0, -0.4, 0);
				Gear.along(player, from, to, 1).stream().filter(each -> each != target).forEach(each -> act.strike(player, each, 150));
				com.civilcraft.vfx.Beam.fire(player.level(), from, to, new com.civilcraft.vfx.Beam.Options(0xBFEFF6, 0.1f, 6, false));
			})), DAMAGE, 170, STRENGTH, 75, CRIT_CHANCE, 12);
		kit.gear("looking_glass_rod", "Looking-Glass Rod", ItemKind.STAFF, false, "There is somebody in it. They look tired.",
			List.of(Kit.click("Change Places", 70, 7, "You and the enemy you are looking at change places. Where you had been goes off under them.", player -> {
				LivingEntity target = Gear.aimedEnemy(player, 18);
				if (target == null || Gear.resistsControl(target)) {
					return;
				}
				Vec3 mine = player.position(), theirs = target.position();
				player.teleportTo(theirs.x, theirs.y, theirs.z);
				target.teleportTo(mine.x, mine.y, mine.z);
				act.blast(player, mine, 0x9CE8F0, 4, 12, 420, hit -> {
				});
				Acts.sound(player, "entity.illusioner.mirror_move", 1, 1);
			})), DAMAGE, 90, INTELLIGENCE, 215);

		kit.tool(ItemKind.PICKAXE, "left_pick", "Left Pick", "The right one is in the other world.",
			Kit.click("Other Side", 40, 18, "Puts you on the far side of a wall, up to six blocks thick, if there is room there.", player -> {
				Vec3 look = player.getLookAngle();
				for (int far = 2; far <= 8; far++) {
					BlockPos spot = BlockPos.containing(player.position().add(look.scale(far)));
					if (far > 2 && player.level().getBlockState(spot).isAir() && player.level().getBlockState(spot.above()).isAir() && player.level().getBlockState(spot.below()).isSolid()) {
						player.teleportTo(spot.getX() + 0.5, spot.getY(), spot.getZ() + 0.5);
						Acts.sound(player, "entity.enderman.teleport", 0.7, 0.7);
						return;
					}
				}
			}));
		kit.tool(ItemKind.TOOL_AXE, "wrong_felling_axe", "Wrong Felling Axe", "Trees here fall up if you let them.", null, STRENGTH, 15);
		kit.tool(ItemKind.SHOVEL, "backfill_spade", "Backfill Spade", "It is better at filling holes. It will dig if you ask.", null, DEFENSE, 12);
		kit.tool(ItemKind.HOE, "reverse_drill", "Reverse Drill", "The rows come out facing you.", null, SPEED, 8);
		kit.tool(ItemKind.FISHING_ROD, "upstream_rod", "Upstream Rod", "The fish are going the other way. So is the river.", null, SPEED, 6);

		kit.charm("plumb_twist", "Plumb Twist", Items.STRING, "A plumb line that hangs up.", "Every fall you take is as if it were half as far.", player -> {
			if (player.fallDistance > 4) {
				player.fallDistance *= 0.5;
			}
		}, STRENGTH, 25, SPEED, 8);
		kit.charm("second_north", "Second North", Items.RECOVERY_COMPASS, "There are two of them here. It points at the one you did not ask for.", "While you are walking backwards you have 60 more Defense.", player -> {
			Vec3 step = player.getKnownMovement();
			if (step.horizontalDistanceSqr() > 0.002 && step.multiply(1, 0, 1).dot(player.getLookAngle().multiply(1, 0, 1)) < 0) {
				act.buff(player, "second_north", 1, DEFENSE, 60);
			}
		}, CRIT_DAMAGE, 18, HEALTH, 40);
		kit.food("pudding_first", "Pudding First", Items.PUMPKIN_PIE, "Dinner is after.", "Eat", "Heals 20% of your health and gives 60 more Strength for 20 seconds.", 25, player -> {
			Acts.heal(player, 0.2);
			act.buff(player, "pudding_first", 20, STRENGTH, 60);
		}, "minecraft:sugar", 2, "minecraft:egg", 1);
		kit.food("yesterday_soup", "Yesterday's Soup", Items.BEETROOT_SOUP, "It is warmer every time you put it down.", "Drink", "Takes every bad thing off you.", 40,
			player -> player.getActiveEffects().stream().map(effect -> effect.getEffect()).filter(effect -> !effect.value().isBeneficial()).toList().forEach(player::removeEffect),
			"minecraft:bowl", 2, "minecraft:carrot", 2);
		kit.odd("undo", "Undo", Items.CLOCK, "A small brass switch with one word on it.",
			Kit.click("Undo", 0, 45, "Marks where you are and how hurt you are. Ten seconds later you are back there and as well as you were.", player -> {
				Vec3 at = player.position();
				ServerLevel level = player.level();
				double hp = com.civilcraft.stats.Vitals.hp(player);
				Acts.ring(level, at, Blk.of("light_blue_stained_glass"), 6, 1.2, 0.3f, 200);
				Tasks.later(200, () -> {
					if (player.isAlive() && player.level() == level) {
						player.teleportTo(at.x, at.y, at.z);
						com.civilcraft.stats.damage.Damage.heal(player, Math.max(0, hp - com.civilcraft.stats.Vitals.hp(player)));
						Acts.sound(player, "block.lever.click", 1, 0.6);
					}
				});
			}));

		hander = kit.creature(MobType.define("left_hander", EntityTypes.ZOMBIE).name("Left-Hander").hp(28).speed(1.1).equip(EquipmentSlot.OFFHAND, "minecraft:iron_shovel"), Look.suit("left_hander").withHead());
		MobType walker = kit.creature(MobType.define("left_backwalker", EntityTypes.STRAY).name("Backwalker").hp(22).equip(EquipmentSlot.MAINHAND, "minecraft:bow").every(90, mob -> {
			// It is always exactly on the other side of you.
			LivingEntity target = mob.getTarget();
			if (target != null && target.distanceToSqr(mob) < 400) {
				Vec3 to = target.position().scale(2).subtract(mob.position());
				BlockPos spot = BlockPos.containing(to.x, target.getY(), to.z);
				for (int dy = 3; dy >= -3; dy--) {
					BlockPos feet = spot.above(dy);
					if (mob.level().getBlockState(feet).isAir() && mob.level().getBlockState(feet.above()).isAir() && mob.level().getBlockState(feet.below()).isSolid()) {
						mob.teleportTo(feet.getX() + 0.5, feet.getY(), feet.getZ() + 0.5);
						Acts.sound(mob, "entity.illusioner.mirror_move", 0.6, 1.4);
						return;
					}
				}
			}
		}), Look.suit("left_backwalker").withHead());
		hunter(kit.creature(MobType.define("left_your_left", EntityTypes.VINDICATOR).name("Your Left").hp(44).speed(1.2).scale(1.1).equip(EquipmentSlot.MAINHAND, "minecraft:iron_axe").every(30, mob -> {
			LivingEntity target = mob.getTarget();
			if (target instanceof ServerPlayer player && player.distanceToSqr(mob) < 36) {
				// It keeps to the left of whoever it is after, where they are not looking.
				Vec3 left = com.civilcraft.slayer.Kit.rotate(com.civilcraft.slayer.Kit.flat(player.getLookAngle()), -Math.PI / 2);
				mob.getNavigation().moveTo(player.getX() + left.x * 1.5, player.getY(), player.getZ() + left.z * 1.5, 1.4);
			}
		}), null));
		local(hander, 6);
		local(walker, 4);
		body = kit.creature(CopyBoss.body("left_surveyor", "The Other Surveyor", EntityTypes.SKELETON, 2.2), null);

		site("left_map_room", "The Map Room", 4, "left_hander", "left_hander", "left_backwalker");
		site("left_turned_house", "The House on Its Roof", 4, "left_hander", "left_backwalker");
		site("left_circle", "Where They Stopped Walking", 3, "left_backwalker", "left_backwalker", "left_hander");
		kit.loot("left_map_room", Loot.drop("minecraft:paper", 4, 12, 0.8), Loot.drop("survey_pole", 1, 1, 0.06), Loot.drop("core_sample", 1, 1, 0.05), Loot.rare("second_north", 0.02));
		kit.loot("left_turned_house", Loot.drop("pudding_first", 1, 2, 0.6), Loot.drop("minecraft:iron_ingot", 3, 10, 0.6), Loot.rare("plumb_twist", 0.02));
		kit.loot("left_circle", Loot.drop("yesterday_soup", 1, 2, 0.5), Loot.drop("division_scrap", 1, 3, 0.4), Loot.rare("undo", 0.01));
		kit.loot("left_meridian", Loot.drop("minecraft:gold_ingot", 4, 12, 0.6), Loot.drop("minecraft:paper", 6, 16, 0.8));
	}

	@Override
	public CopyBoss boss(ServerLevel level, Vec3 centre, int participants) {
		return new Surveyor(this, level, centre, participants);
	}

	/**
	 * The Other Surveyor. It measures people. A bearing taken on each of them comes back as a line from the far wall, three stakes
	 * make a triangle that shuts, and it would rather be standing where you are.
	 */
	private static final class Surveyor extends CopyBoss {
		private static final int INK = 0x58C8DC;

		Surveyor(Copy copy, ServerLevel level, Vec3 centre, int participants) {
			super(copy, body, level, centre, participants, rare("second_north", 0.08), rare("undo", 0.04));
			basicAttack(pct(11), 1.7);
			move(lanes("Take a Bearing", INK, 2, 28, target -> {
				List<Vec3> ends = new ArrayList<>();
				for (Vec3 each : everyone()) {
					Vec3 way = com.civilcraft.slayer.Kit.flat(each.subtract(centre()));
					ends.add(centre().add(way.scale(17)));
					ends.add(centre().subtract(way.scale(17)));
				}
				return ends;
			}), 1.5, 8);
			move(triangle(), 1.6, 12);
			move(Moves.nova("Contour", 5, 9, pct(26)), 1.3, 10);
			move(Moves.nova("Outer Contour", 10, 16, pct(26)).fromPhase(2), 1.5, 13);
			move(swap(), 1.2, 15);
			phase(0.6, () -> {
				say("&7It has found an error. It is you.");
				call(hander, 3, 9);
			});
			phase(0.3, () -> {
				say("&cIt turns the map over and starts again.");
				call(hander, 2, 9);
			});
		}

		private Move triangle() {
			return lanes("Triangulate", 0xF0E890, 2.4, 30, target -> {
				List<Vec3> stakes = round(target.position(), 3, 8, target.getRandom().nextDouble() * 6);
				return List.of(stakes.get(0), stakes.get(1), stakes.get(1), stakes.get(2), stakes.get(2), stakes.get(0));
			});
		}

		/** Changes places with whoever it is fighting, and where it was is not a good place to be. */
		private Move swap() {
			return Move.of("The Other Place", (fight, target, windup) -> {
				Vec3 at = boss().position();
				var mark = com.civilcraft.vfx.Telegraph.circle(level(), at, 5, windup + 16, INK);
				fight.after(windup, () -> {
					Vec3 theirs = target.position();
					target.teleportTo(at.x, at.y, at.z);
					boss().teleportTo(theirs.x, theirs.y, theirs.z);
					Acts.sound(boss(), "entity.illusioner.mirror_move", 1.4, 0.7);
				});
				fight.mark(mark, () -> fight.hit(mark, pct(34), 0.8, at));
			});
		}

		@Override
		protected void dress() {
			hideBody(boss());
			BlockState brass = Blk.of("waxed_cut_copper"), dark = Blk.of("stripped_dark_oak_log"), glass = Blk.of("light_blue_stained_glass"), cloth = Blk.of("cyan_terracotta");
			Body worn = Body.on(boss())
				.block(dark, 0.9, 1.5, 0.5, 0.22f, 3.2f, 0.22f).block(dark, -0.9, 1.5, 0.5, 0.22f, 3.2f, 0.22f).block(dark, 0, 1.5, -0.9, 0.22f, 3.2f, 0.22f)
				.block(cloth, 0, 3.0, 0, 1.5f, 1.5f, 1.0f).block(cloth, -1.2, 3.5, 0, 1.2f, 0.9f, 1.3f).block(brass, -1.2, 4.05, 0, 1.4f, 0.25f, 1.5f)
				.block(cloth, -1.3, 2.5, 0.4, 0.5f, 1.7f, 0.5f).block(cloth, 0.95, 2.7, 0.2, 0.36f, 1.3f, 0.36f)
				.block(brass, 0, 4.1, 0, 1.0f, 0.35f, 1.0f).block(brass, 0, 4.7, 0.2, 0.9f, 0.9f, 2.0f).block(glass, 0, 4.7, 1.25, 0.7f, 0.7f, 0.2f).block(brass, 0, 4.7, -0.95, 0.5f, 0.5f, 0.4f)
				.block(brass, 0.7, 4.7, 0.1, 0.2f, 0.9f, 0.9f).block(Blk.of("red_concrete"), 0, 5.3, 0.2, 0.15f, 0.5f, 0.15f);
			worn.start();
			onCleanup(worn::stop);
		}
	}
}
