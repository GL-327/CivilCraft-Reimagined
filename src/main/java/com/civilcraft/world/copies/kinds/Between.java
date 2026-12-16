package com.civilcraft.world.copies.kinds;

import static com.civilcraft.stats.Stat.*;

import com.civilcraft.core.Tasks;
import com.civilcraft.items.ItemKind;
import com.civilcraft.items.ability.slayer.Gear;
import com.civilcraft.mobs.Loot;
import com.civilcraft.mobs.MobType;
import com.civilcraft.stats.Mana;
import com.civilcraft.stats.Vitals;
import com.civilcraft.vfx.Beam;
import com.civilcraft.vfx.Sfx;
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
import com.civilcraft.world.tunnel.HeavenBuilds;
import java.util.List;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.animal.sheep.Sheep;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/**
 * 103.5, the one MFLUX never counted. It lies between two copies of this world and is a copy of another, which had a big bang of
 * its own. The ground is the original's and everything that grows on it is not: mint grass, lilac sky, blossom on the wind and
 * islands that never came down. Nothing in it means harm, so it has no boss, no hunter and no way on.
 */
public final class Between extends Copy {
	public Between() {
		super("103.5", "Between", 0, 0xC8A8F0);
	}

	@Override
	public String arrival() {
		return "The display is blank. It is a very clear day.";
	}

	@Override
	public List<String> biomes() {
		return List.of();
	}

	/** Every biome of the original has a twin here in this world's own colours (tools/heaven.py). */
	@Override
	public String twins() {
		return "heaven";
	}

	@Override
	public List<String> rock() {
		return List.of("stone", "deepslate", "cc:lilac_stone", "granite", "diorite", "andesite", "tuff");
	}

	@Override
	public String bossPlace() {
		return "";
	}

	@Override
	public @Nullable CopyBoss boss(ServerLevel level, Vec3 centre, int participants) {
		return null;
	}

	@Override
	public void breathe(ServerPlayer player, ServerLevel level) {
		// Standing in it mends you.
		Acts.effect(player, MobEffects.REGENERATION, 3, 1);
	}

	@Override
	public Land land(long seed, Ground original) {
		return new Morning(seed, original);
	}

	/** The original's ground a little taller, with islands standing over it that water falls from and never lands. */
	private static final class Morning extends Echo {
		private static final int APART = 210;
		private final BlockState rock = b("stone"), water = b("water"), grass = b("grass_block"), dirt = b("dirt"), lilac = b("cc:lilac_stone"), dew = b("cc:dew_glass"),
			petals = b("pink_petals[flower_amount=4]"), log = b("cherry_log"), bloom = b("cherry_leaves[persistent=true]"), vine = b("azalea_leaves[persistent=true]");

		Morning(long seed, Ground original) {
			super(seed, original);
		}

		@Override
		protected int reshape(int x, int z, int base) {
			return base <= 64 ? base : 64 + (int) Math.round((base - 64) * 1.25);
		}

		@Override
		public int biome(int x, int z) {
			return -1;
		}

		@Override
		public void column(Column c) {
			int base = c.top();
			move(c, base, reshape(c.x, c.z, base), 62, rock, water);
			Noise.Cell cell = Noise.cell(seed ^ 31, c.x, c.z, APART);
			double reach = 16 + 26 * cell.roll(1);
			if (cell.roll(2) > 0.62 || cell.distance() >= reach) {
				return;
			}
			double in = 1 - cell.distance() / reach, ragged = Noise.at(seed ^ 32, c.x, c.z, 13);
			int crown = 168 + (int) (cell.roll(3) * 40) + (int) (3 * Noise.at(seed ^ 33, c.x, c.z, 22) + 4 * Math.sqrt(in));
			int root = crown - 2 - (int) (Math.pow(in, 0.7) * reach * 0.9 * (0.75 + 0.35 * ragged));
			if (root >= crown) {
				return;
			}
			for (int y = root; y <= crown; y++) {
				c.set(y, y == crown ? grass : y > crown - 4 ? dirt : Math.floorMod(y + (int) (ragged * 3), 7) == 0 ? dew : lilac);
			}
			// One thread of water goes over the side of each and is mist before it is half way down.
			double side = cell.roll(4) * Math.PI * 2;
			double across = (c.x - cell.x()) * -Math.sin(side) + (c.z - cell.z()) * Math.cos(side), along = (c.x - cell.x()) * Math.cos(side) + (c.z - cell.z()) * Math.sin(side);
			if (Math.abs(across) < 1 && along > 0 && in > 0.12) {
				c.set(crown, water);
				c.set(crown - 1, lilac);
			}
		}

		@Override
		public void dress(Dresser d) {
			HeavenBuilds.decorate(d.level, new ChunkPos(d.x0 >> 4, d.z0 >> 4), seed);
			d.scatter(0.35, -1, (x, y, z) -> {
				if (d.get(x, y - 1, z).getBlock() != grass.getBlock()) {
					return;
				}
				// A blossom tree that leans into the wind and drops its petals on one side.
				int tall = d.range(7, 12);
				double lean = d.range(2.0, 5.0), turn = d.range(0.0, Math.PI * 2), tx = x + Math.cos(turn) * lean, tz = z + Math.sin(turn) * lean;
				d.beam(x, y - 1, z, tx, y + tall, tz, 1.0, 0.5, log);
				for (int i = 0; i < 5; i++) {
					double a = turn + i * 1.26;
					d.blob(tx + Math.cos(a) * 3, y + tall + d.range(-1, 2), tz + Math.sin(a) * 3, 3.2, 1.9, 3.2, 0.35, true, i == 4 ? vine : bloom);
				}
				d.patch((int) tx, y, (int) tz, 5, 26, petals);
			});
		}
	}

	@Override
	protected void content(Kit kit) {
		Acts act = kit.acts();
		kit.block("lilac_stone", "Lilac Stone", 1.4, 0, "Cool and slightly soft, as if it had not made up its mind.");
		kit.block("dew_glass", "Dew Glass", 0.8, 9, "Morning, kept.");
		kit.ore("lilacite", "Lilacite", 0, -40, 140, 0, Items.AMETHYST_SHARD, "It smells of rain on a warm road.");
		kit.ore("blossomgold", "Blossomgold", 1, -48, 80, 0, Items.GOLD_NUGGET, "It came up out of the ground in the shape of a petal.");
		kit.ore("dewstone", "Dewstone", 2, -64, 40, 6, Items.PRISMARINE_CRYSTALS, "Hold it and you remember being rested.");
		kit.ore("morninglass", "Morninglass", 3, -64, 10, 10, Items.QUARTZ, "The light in it is coming up.");

		kit.armour("petalwake", "Petalwake", new String[] {"Flower Halo", "Petal Mantle", "Gold-Thread Skirts", "Grass Slippers"}, 0xF2C8E4, 0.95,
				"Somebody sewed it for the pleasure of sewing it.", INTELLIGENCE, 120, HEALTH_REGEN, 14)
			.two("The air is easy here. You fall softly and +15 Speed.", SPEED, 15)
			.four("Kind Company: people on your side within eight blocks mend 2% of their health each second, and so do you. An enemy that strikes you forgets how for two seconds.", ABILITY_DAMAGE, 20, HEALTH, 60)
			.always(player -> {
				if (player.fallDistance > 3) {
					Acts.effect(player, MobEffects.SLOW_FALLING, 1.5, 1);
				}
				if (player.tickCount % 20 == 0) {
					for (ServerPlayer near : player.level().players()) {
						if (near == player || near.distanceToSqr(player) < 64 && Gear.friendly(player, near)) {
							Acts.heal(near, 0.02);
						}
					}
				}
			})
			.on(1, Kit.onHurt("Kind Company", 4, "With the whole set worn, whatever strikes you is too ashamed to do it again for two seconds.", (player, from) -> {
				if (Gear.setForm(player, "petalwake") > 0) {
					Acts.effect(from, MobEffects.WEAKNESS, 2, 10);
					Sfx.burst(player.level(), from.getEyePosition(), ParticleTypes.CHERRY_LEAVES, 18, 0.2);
				}
			})).winged().make();

		kit.gear("kind_edge", "Kind Edge", ItemKind.SWORD, true, "It would rather not. It is very good at it.",
			List.of(Kit.onHit("What It Takes It Gives", 0.5, "A tenth of every hit goes back into you, and half as much into everyone on your side nearby.", (player, target) -> {
				for (ServerPlayer near : player.level().players()) {
					if (near == player || near.distanceToSqr(player) < 100 && Gear.friendly(player, near)) {
						Acts.heal(near, near == player ? 0.025 : 0.0125);
					}
				}
				Sfx.burst(player.level(), target.getEyePosition(), ParticleTypes.CHERRY_LEAVES, 8, 0.15);
			}), Kit.click("Lay It Down", 60, 12, "Everything within nine blocks puts its weapon down for three seconds. Then it remembers, all at once.", player -> {
				Vec3 at = player.position();
				Gear.nearby(player.level(), at, 9, Gear.enemies(player)).forEach(each -> {
					Acts.effect(each, MobEffects.WEAKNESS, 3, 10);
					Acts.effect(each, MobEffects.SLOWNESS, 3, 4);
				});
				Acts.sound(player, "block.amethyst_block.chime", 1.2, 0.7);
				Tasks.later(60, () -> act.blast(player, at, 0xF2B8E0, 9, 6, 520, hit -> {
				}));
			})), DAMAGE, 215, STRENGTH, 85, CRIT_DAMAGE, 45, HEALTH_REGEN, 10);
		kit.gear("long_stem", "Long Stem", ItemKind.SPEAR, false, "It is still growing. Give it water.",
			List.of(Kit.click("Take Root", 50, 7, "Throws the spear into the ground where you are looking. A thicket comes up round it and holds whatever is there.", player -> {
				Vec3 at = Acts.aim(player, 16);
				act.eruption(player, at, 0x9CE8C0, 4.5, 10, 280, Blk.of("flowering_azalea_leaves"), hit -> hit.forEach(each -> Acts.effect(each, MobEffects.SLOWNESS, 4, 8)));
				Acts.sound(player, "block.azalea_leaves.place", 1.2, 0.6);
			})), DAMAGE, 180, STRENGTH, 85, SPEED, 12);
		kit.gear("petalfall", "Petalfall", ItemKind.BOW, false, "Each arrow is a season shorter than the last.",
			List.of(Kit.onHit("Petals After", 1, "A moment after an arrow lands, petals come down on the spot and cut what is under them.", (player, target) -> {
				Vec3 at = target.position();
				for (int i = 1; i <= 3; i++) {
					Tasks.later(i * 8, () -> {
						Sfx.burst(player.level(), at.add(0, 4, 0), ParticleTypes.CHERRY_LEAVES, 40, 0.5);
						Gear.nearby(player.level(), at, 3.5, Gear.enemies(player)).forEach(each -> act.strike(player, each, 75));
					});
				}
			})), DAMAGE, 172, STRENGTH, 78, CRIT_CHANCE, 12);
		kit.gear("first_light", "First Light", ItemKind.STAFF, false, "Point it at the dark and it is simply morning there.",
			List.of(Kit.click("Daybreak", 75, 4, "A wide beam that burns what it finds and mends anyone on your side who is standing in it.", player -> {
				act.lance(player, 0xFFE6B0, 22, 1.6, 400).forEach(each -> each.igniteForSeconds(3));
				Vec3 eye = player.getEyePosition(), look = player.getLookAngle();
				for (ServerPlayer near : player.level().players()) {
					double along = near.position().subtract(eye).dot(look);
					if (near != player && along > 0 && along < 22 && near.getEyePosition().distanceTo(eye.add(look.scale(along))) < 2.4 && Gear.friendly(player, near)) {
						Acts.heal(near, 0.2);
					}
				}
				Acts.sound(player, "block.beacon.power_select", 0.8, 1.5);
			})), DAMAGE, 95, INTELLIGENCE, 225, HEALTH_REGEN, 8);
		kit.gear("dewfall", "Dewfall", ItemKind.MACE, false, "The head is one drop. It has never broken.",
			List.of(Kit.click("Heavy Dew", 55, 6, "Brings the drop down in front of you. Rings of water run out from it and carry things away.", player -> {
				Vec3 at = player.position().add(player.getLookAngle().multiply(1, 0, 1).normalize().scale(3));
				for (int ring = 0; ring < 3; ring++) {
					double wide = 3 + ring * 2;
					Tasks.later(ring * 6, () -> {
						act.blast(player, at, 0x8FE8F0, wide, 2, 130, hit -> {
						});
						Acts.pull(player, at, wide, -0.7);
					});
				}
				Acts.sound(player, "entity.player.splash.high_speed", 1, 0.8);
			})), DAMAGE, 250, STRENGTH, 100, HEALTH, 60);

		kit.tool(ItemKind.PICKAXE, "gentle_pick", "Gentle Pick", "It asks the stone first.",
			Kit.click("Ask", 35, 20, "For fifteen seconds the stone gives way: +140 Mining Speed and +20 Mining Fortune.", player -> act.buff(player, "gentle_pick", 15, MINING_SPEED, 140, MINING_FORTUNE, 20)), HEALTH, 30);
		kit.tool(ItemKind.TOOL_AXE, "pruning_axe", "Pruning Axe", "The tree is better for it.", null, HEALTH_REGEN, 6);
		kit.tool(ItemKind.SHOVEL, "planting_spade", "Planting Spade", "Nobody here has ever dug a grave.", null, SPEED, 10);
		kit.tool(ItemKind.HOE, "row_maker", "Row Maker", "It makes a straight line look like an idea.", null, HEALTH, 40);
		kit.tool(ItemKind.FISHING_ROD, "lazy_rod", "Lazy Rod", "The fish come over to see how you are.", null, INTELLIGENCE, 40);

		kit.charm("four_leaf_sky", "Four-Leaf Sky", Items.PINK_PETALS, "A clover with the weather in it.", "Once a minute, when you fall under a third of your health, a third of it comes back.", player -> {
			if (Vitals.hp(player) < Vitals.maxHp(player) / 3 && !player.getCooldowns().isOnCooldown(Items.PINK_PETALS.getDefaultInstance())) {
				player.getCooldowns().addCooldown(Items.PINK_PETALS.getDefaultInstance(), 1_200);
				Acts.heal(player, 0.33);
				Acts.sound(player, "block.amethyst_block.resonate", 1, 1.2);
			}
		}, HEALTH, 80, MAGIC_FIND, 6);
		kit.charm("pocket_morning", "Pocket Morning", Items.SUNFLOWER, "Open it a crack and the birds start.", "It is never dark for you, and your mana comes back as if you had slept.", player -> {
			Acts.effect(player, MobEffects.NIGHT_VISION, 12, 1);
			Mana.restore(player, Mana.max(player) * 0.006);
		}, INTELLIGENCE, 100);
		kit.food("honey_toast", "Honey Toast", Items.HONEY_BOTTLE, "Cut into triangles, which is how you know.", "Eat", "Heals half of your health.", 15, player -> Acts.heal(player, 0.5),
			"minecraft:bread", 2, "minecraft:honey_bottle", 1);
		kit.food("petal_tea", "Petal Tea", Items.POTION, "Drink it while it is looking at you.", "Drink", "Fills your mana and gives 60 more Ability Damage for 30 seconds.", 30, player -> {
			Mana.restore(player, Mana.max(player));
			act.buff(player, "petal_tea", 30, ABILITY_DAMAGE, 60);
		}, "minecraft:pink_petals", 4, "minecraft:glass_bottle", 2);
		kit.odd("good_afternoon", "Good Afternoon", Items.SUNFLOWER, "About four hours of one, folded small.",
			Kit.click("Unfold", 0, 180, "Lays a good afternoon over the ground round you for twenty seconds. Nothing inside it can be hurt, and that means everyone.", player -> {
				Vec3 at = player.position();
				ServerLevel level = player.level();
				Acts.ring(level, at, Blk.of("cherry_leaves"), 12, 7, 0.6f, 400);
				Tasks.Handle calm = Tasks.every(10, () -> {
					for (LivingEntity each : level.getEntitiesOfClass(LivingEntity.class, net.minecraft.world.phys.AABB.ofSize(at, 14, 10, 14), each -> each.position().distanceTo(at) < 7)) {
						Acts.effect(each, MobEffects.RESISTANCE, 1, 5);
						Acts.effect(each, MobEffects.WEAKNESS, 1, 10);
					}
					level.sendParticles(ParticleTypes.CHERRY_LEAVES, at.x, at.y + 4, at.z, 14, 4, 1, 4, 0.02);
				});
				Tasks.later(400, calm::cancel);
				Beam.sky(level, at, 60, 0xFFE6F4);
				Acts.sound(player, "block.beehive.work", 1.2, 0.8);
			}));

		creatures(kit);

		site("between_orangery", "The Orangery", 4);
		site("between_moon_bridge", "The Moon Bridge", 4);
		site("between_bandstand", "The Listening Garden", 3);
		kit.loot("between_orangery", Loot.drop("honey_toast", 1, 3, 0.7), Loot.drop("minecraft:glow_berries", 4, 12, 0.6), Loot.rare("pocket_morning", 0.03));
		kit.loot("between_moon_bridge", Loot.drop("petal_tea", 1, 2, 0.6), Loot.drop("minecraft:gold_ingot", 4, 12, 0.5), Loot.rare("four_leaf_sky", 0.03));
		kit.loot("between_bandstand", Loot.drop("minecraft:amethyst_shard", 4, 10, 0.6), Loot.drop("minecraft:cookie", 4, 12, 0.6), Loot.rare("good_afternoon", 0.02));
	}

	/**
	 * Three that never mean anything by it. Each has a passive vanilla body, so none of them has an attack to use, and none is ever
	 * handed a target. They are here for the look of the place.
	 */
	private void creatures(Kit kit) {
		MobType ewe = kit.creature(MobType.define("between_mint_ewe", EntityTypes.SHEEP).name("Mint Ewe").hp(20).every(80, mob -> {
			// Its wool is the colour of the grass and it sheds petals that rise instead of fall.
			if (mob instanceof Sheep sheep && sheep.getColor() != DyeColor.LIME) {
				sheep.setColor(DyeColor.LIME);
			}
			((ServerLevel) mob.level()).sendParticles(ParticleTypes.CHERRY_LEAVES, mob.getX(), mob.getY() + 0.9, mob.getZ(), 6, 0.4, 0.2, 0.4, 0.02);
		}), null);
		MobType lark = kit.creature(MobType.define("between_chime_lark", EntityTypes.PARROT).name("Chime Lark").hp(12).every(140, mob -> {
			// It sings one clear note and waits a moment, as if the afternoon might answer.
			Acts.sound(mob, "block.amethyst_block.chime", 0.9, 0.8 + mob.getRandom().nextFloat() * 0.8);
		}), null);
		MobType wisp = kit.creature(MobType.define("between_dew_wisp", EntityTypes.ALLAY).name("Dew Wisp").hp(14).every(100, mob -> {
			// It hangs over whoever is nearest and lets a little rest fall on them. It has never been asked to.
			if (mob.level() instanceof ServerLevel level) {
				ServerPlayer near = (ServerPlayer) level.getNearestPlayer(mob, 6);
				if (near != null && !near.isSpectator()) {
					Acts.heal(near, 0.01);
					level.sendParticles(ParticleTypes.HAPPY_VILLAGER, near.getX(), near.getY() + 1.2, near.getZ(), 5, 0.3, 0.4, 0.3, 0.0);
				}
				level.sendParticles(ParticleTypes.FALLING_DRIPSTONE_WATER, mob.getX(), mob.getY(), mob.getZ(), 3, 0.2, 0.1, 0.2, 0.0);
			}
		}), null);
		local(ewe, 6);
		local(lark, 4);
		local(wisp, 3);
	}
}
