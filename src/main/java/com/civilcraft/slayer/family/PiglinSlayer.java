package com.civilcraft.slayer.family;

import com.civilcraft.core.text.Txt;
import com.civilcraft.mobs.Family;
import com.civilcraft.mobs.Loot;
import com.civilcraft.mobs.MobType;
import com.civilcraft.mobs.Mobs;
import com.civilcraft.mobs.boss.Move;
import com.civilcraft.mobs.boss.Moves;
import com.civilcraft.mobs.boss.Prop;
import com.civilcraft.slayer.Body;
import com.civilcraft.slayer.Gear;
import com.civilcraft.slayer.Kit;
import com.civilcraft.slayer.MoveSpec;
import com.civilcraft.slayer.SlayerFamily;
import com.civilcraft.slayer.SlayerFight;
import com.civilcraft.slayer.SlayerTier;
import com.civilcraft.slayer.Slayers;
import com.civilcraft.vfx.Displays;
import com.civilcraft.vfx.Erupt;
import com.civilcraft.vfx.Meteor;
import com.civilcraft.vfx.Scene;
import com.civilcraft.vfx.SceneVfx;
import com.civilcraft.vfx.Sfx;
import com.civilcraft.vfx.Telegraph;
import com.civilcraft.vfx.Xf;
import eu.pb4.polymer.virtualentity.api.elements.BlockDisplayElement;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.BossEvent;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.memory.MemoryModuleType;
import net.minecraft.world.entity.monster.piglin.AbstractPiglin;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

/** The Piglin slayer: The Gilded Warlord, an armoured piglin brute with a huge golden axe. */
public final class PiglinSlayer {
	static final MoveSpec CLEAVE = new MoveSpec("Gold Cleave", 20, 40, 8);
	static final MoveSpec WAR_CHARGE = new MoveSpec("War Charge", 24, 45, 13);
	static final MoveSpec TRIBUTE = new MoveSpec("Call Tribute", 30, 0, 30);
	static final MoveSpec TOSS = new MoveSpec("Coin Toss", 24, 25, 11);
	static final MoveSpec COLLAPSE = new MoveSpec("Treasury Collapse", 30, 50, 18);
	static final MoveSpec RANSOM = new MoveSpec("Warlord's Ransom", 20, 0, 0);

	private static final int GOLD_COLOUR = 0xFFC83A;
	private static final BlockState GOLD = Blocks.GOLD_BLOCK.defaultBlockState();
	private static final int BACKSWING_DELAY_TICKS = 12;
	private static final double CLEAVE_LENGTH = 6;
	private static final double PILLAR_RING = 12;
	private static final int PILLARS = 4;
	private static final int ADD_CAP = 8;
	private static final int TOSS_CIRCLES = 5;
	private static final double SQUARE = 5;
	private static final int SQUARES_LIT = 5;
	private static final double CHEST_RING = 12;
	private static final int RANSOM_TICKS = 200;
	private static final int CHEST_STUN_TICKS = 40;
	private static final double STUNNED_TAKEN = 1.25;
	private static final double RANSOM_TAKEN = 0.25;
	private static final double CHEST_SHARE = 0.04;

	static final MobType T1_BOSS = MobType.define("gilded_warlord", EntityTypes.PIGLIN_BRUTE)
		.name("The Gilded Warlord").level(30).hp(45_000).damage(Gear.G2_PLUS.raw(13)).defense(20).scale(2.2)
		.equip(EquipmentSlot.HEAD, "minecraft:golden_helmet")
		.equip(EquipmentSlot.MAINHAND, "minecraft:golden_axe");

	static final MobType T2_BOSS = MobType.define("gilded_warlord_ii", EntityTypes.PIGLIN_BRUTE)
		.name("The Gilded Warlord II").level(50).hp(200_000).damage(Gear.G3_PLUS.raw(13)).defense(5).scale(2.2)
		.equip(EquipmentSlot.HEAD, "minecraft:golden_helmet")
		.equip(EquipmentSlot.CHEST, "minecraft:golden_chestplate")
		.equip(EquipmentSlot.MAINHAND, "minecraft:golden_axe");

	// The catalog gives guards one damage figure for contact and bolts; they shoot, so the bolt figure is the one used.
	// Lowered from 10 to 7: with several guards up, their bolts were half of all the damage a player took in the fight.
	static final MobType T1_GUARD = MobType.define("piglin_guard", EntityTypes.PIGLIN)
		.name("Piglin Guard").level(30).hp(400).damage(Gear.G2_PLUS.raw(7)).scale(1.2)
		.equip(EquipmentSlot.HEAD, "minecraft:golden_helmet")
		.equip(EquipmentSlot.MAINHAND, "minecraft:crossbow")
		.every(20, PiglinSlayer::hunt);

	static final MobType T2_GUARD = MobType.define("piglin_guard_ii", EntityTypes.PIGLIN)
		.name("Piglin Guard II").level(50).hp(1_600).damage(Gear.G3_PLUS.raw(7)).scale(1.2)
		.equip(EquipmentSlot.HEAD, "minecraft:golden_helmet")
		.equip(EquipmentSlot.MAINHAND, "minecraft:crossbow")
		.every(20, PiglinSlayer::hunt);

	static final MobType CHEST = MobType.define("tribute_chest", EntityTypes.ZOMBIE)
		.name("Tribute Chest").level(50).hp(T2_BOSS.profile().maxHp() * CHEST_SHARE).scale(1.0);

	static final Loot T1_LOOT = Loot.of(
		Loot.drop("gilt_scrap", 8, 16, 1),
		Loot.drop("enchanted_gold", 1, 2, 1),
		Loot.scaled("warlord_seal", 1, 1, 0.35),
		Loot.rare("gilded_core", 0.04));

	static final Loot T2_LOOT = Loot.of(
		Loot.drop("gilt_scrap", 24, 40, 1),
		Loot.drop("warlord_seal", 2, 3, 1),
		Loot.scaled("gilded_core", 1, 1, 0.30),
		Loot.rare("warlord_heartstone", 0.03),
		Loot.rare(Slayers.book("echo_edge", 3), 0.02));

	static final SlayerTier T1 = new SlayerTier(1, Gear.G2_PLUS, 20_000, 80, 50, 5_000, T1_BOSS, T1_LOOT, GildedWarlord::new);
	static final SlayerTier T2 = new SlayerTier(2, Gear.G3_PLUS, 150_000, 120, 280, 40_000, T2_BOSS, T2_LOOT, GildedWarlord::new);

	private PiglinSlayer() {
	}

	static void register() {
		Slayers.register(SlayerFamily.of(Family.PIGLIN, "Piglin")
			.boss("The Gilded Warlord")
			.colour(GOLD_COLOUR, BossEvent.BossBarColor.YELLOW)
			.icon(Items.GOLD_INGOT)
			.requires(2, "enderman")
			.common("gilt_scrap")
			.tiers(T1, T2));
	}

	static List<MoveSpec> specs(int tier) {
		return tier == 1 ? List.of(CLEAVE, WAR_CHARGE, TRIBUTE, TOSS) : List.of(CLEAVE, WAR_CHARGE, TRIBUTE, TOSS, COLLAPSE, RANSOM);
	}

	/** Piglins fight through their brain, so a target must be put in its memory; they also never turn into zombies here. */
	private static void hunt(Mob mob) {
		if (mob instanceof AbstractPiglin piglin) {
			piglin.setImmuneToZombification(true);
		}
		Player nearest = mob.level().getNearestPlayer(mob, 24);
		if (nearest != null && !nearest.isCreative() && !nearest.isSpectator()) {
			mob.setTarget(nearest);
			mob.getBrain().setMemory(MemoryModuleType.ATTACK_TARGET, nearest);
		}
	}

	static final class GildedWarlord extends SlayerFight {
		private final MobType guard;
		private final List<Prop> chests = new ArrayList<>();
		private boolean ransom;

		GildedWarlord(SlayerTier tier, ServerLevel level, Vec3 centre) {
			super(tier, level, centre);
			boolean second = tier.number() >= 2;
			guard = second ? T2_GUARD : T1_GUARD;
			basicAttack(pct(13), 1.7);

			use(CLEAVE, raw -> goldCleave(raw).range(0, 7));
			use(WAR_CHARGE, raw -> Moves.charge(WAR_CHARGE.name(), 16, 3, raw, Kit.blocks(6), 2));
			use(TRIBUTE, raw -> callTribute().when(fight -> Mobs.ownedBy(fight.owner()).size() - 1 <= ADD_CAP - PILLARS));
			use(TOSS, raw -> coinToss(raw).range(0, 26));
			phase(0.5, this::gildedFury);
			if (second) {
				use(COLLAPSE, raw -> treasuryCollapse(raw).range(0, 20));
				Move ransomMove = build(RANSOM, raw -> warlordsRansom());
				phase(0.3, () -> castNext(ransomMove));
			}
		}

		@Override
		protected void dress() {
			((AbstractPiglin) boss()).setImmuneToZombification(true);
			Body body = Body.on(boss())
				.block(Blocks.OAK_PLANKS.defaultBlockState(), 1.6, 2.6, 0.9, 0.22f, 3.4f, 0.22f)
				.block(GOLD, 1.6, 4.0, 0.9, 0.3f, 1.2f, 1.5f)
				.block(GOLD, 1.0, 3.7, 0, 0.9f, 0.45f, 0.9f)
				.block(GOLD, -1.0, 3.7, 0, 0.9f, 0.45f, 0.9f);
			if (tier().number() >= 2) {
				body.block(GOLD, 0, 3.0, 0.5, 1.3f, 1.3f, 0.2f);
			}
			body.start();
			onCleanup(body::stop);
		}

		@Override
		protected double damageTakenScale() {
			return (ransom ? RANSOM_TAKEN : 1) * (stunned() ? STUNNED_TAKEN : 1);
		}

		private void gildedFury() {
			for (ServerPlayer player : present()) {
				Txt.actionBar(player, "&6Gilded Fury");
			}
		}

		/** A wide swing in front; in the second phase a second marker behind it lands twelve ticks later. */
		private Move goldCleave(double raw) {
			return Move.of(CLEAVE.name(), (fight, target, windup) -> {
				ServerLevel level = fight.level();
				Vec3 from = fight.boss().position();
				Vec3 front = Kit.flat(target.position().subtract(from));
				fight.face(from.add(front));
				fight.cue(SoundEvents.RAVAGER_ROAR, 0.8f);
				Telegraph swing = Telegraph.cone(level, from, front, 120, CLEAVE_LENGTH, windup, Kit.RED);
				fight.mark(swing, () -> {
					fight.hit(swing, raw, 0.9, from);
					Sfx.play(level, from, SoundEvents.PLAYER_ATTACK_SWEEP, 2f, 0.6f);
					Sfx.burst(level, from.add(front.scale(3)).add(0, 1.5, 0), ParticleTypes.SWEEP_ATTACK, 6, 0.1);
				});
				if (fight.phase() >= 2) {
					Telegraph back = Telegraph.cone(level, from, front.scale(-1), 180, CLEAVE_LENGTH, windup + BACKSWING_DELAY_TICKS, Kit.ORANGE);
					fight.mark(back, () -> {
						fight.hit(back, raw, 0.9, from);
						Sfx.play(level, from, SoundEvents.PLAYER_ATTACK_SWEEP, 2f, 0.5f);
						Sfx.burst(level, from.add(front.scale(-3)).add(0, 1.5, 0), ParticleTypes.SWEEP_ATTACK, 6, 0.1);
					});
				}
			}).recovery(1.4);
		}

		/** Gold pillars rise at the rim and a crossbow guard steps out of each. */
		private Move callTribute() {
			return Move.of(TRIBUTE.name(), (fight, target, windup) -> {
				ServerLevel level = fight.level();
				fight.cue(SoundEvents.EVOKER_PREPARE_SUMMON, 0.7f);
				double start = level.getRandom().nextDouble() * Math.PI * 2;
				for (int i = 0; i < PILLARS; i++) {
					double angle = start + i * Math.PI * 2 / PILLARS;
					Vec3 spot = Kit.ground(level, centre.x + Math.cos(angle) * PILLAR_RING, centre.z + Math.sin(angle) * PILLAR_RING, centre.y);
					pillar(spot, windup);
					fight.mark(Telegraph.circle(level, spot, 1.2, windup, GOLD_COLOUR), () -> {
						Mob mob = Mobs.spawn(guard, level, spot, fight.owner());
						ServerPlayer victim = Kit.nearest(fight.present(), spot);
						if (victim != null) {
							mob.setTarget(victim);
						}
						level.sendParticles(ParticleTypes.POOF, spot.x, spot.y + 1, spot.z, 20, 0.4, 0.8, 0.4, 0.02);
						Sfx.play(level, spot, SoundEvents.PIGLIN_ANGRY, 1.5f, 0.8f);
					});
				}
			});
		}

		private void pillar(Vec3 spot, int ticks) {
			Scene scene = Scene.at(level, spot).budget(SceneVfx.Kind.ESSENTIAL, 2);
			BlockDisplayElement column = scene.add(Displays.block(GOLD, Xf.at(0, 0, 0).scale(1.2f, 0.2f, 1.2f).pivot(0.5f, 0, 0.5f)));
			scene.at(1, () -> scene.tween(column, Xf.at(0, 0, 0).scale(1.2f, 4f, 1.2f).pivot(0.5f, 0, 0.5f), ticks));
			scene.lifetime(ticks + 20).start();
		}

		/** Gold blocks rain on five spots around the target. */
		private Move coinToss(double raw) {
			return Move.of(TOSS.name(), (fight, target, windup) -> {
				ServerLevel level = fight.level();
				fight.cue(SoundEvents.PIGLIN_ADMIRING_ITEM, 0.6f);
				for (int i = 0; i < TOSS_CIRCLES; i++) {
					double angle = level.getRandom().nextDouble() * Math.PI * 2;
					double reach = Math.sqrt(level.getRandom().nextDouble()) * 6;
					Vec3 spot = Kit.ground(level, target.getX() + Math.cos(angle) * reach, target.getZ() + Math.sin(angle) * reach, target.getY());
					Telegraph marker = Telegraph.circle(level, spot, 2, windup, Kit.RED);
					Meteor.Options coin = new Meteor.Options(windup - 3, 14, 2, 1.1f, GOLD, 0xFFD24A);
					fight.after(1, () -> Meteor.fall(level, spot, coin, () -> {
					}));
					fight.mark(marker, () -> fight.hit(marker, raw, 0.6, spot));
				}
			});
		}

		/** A three-by-three grid of squares around the boss; five light up and erupt in gold spikes. */
		private Move treasuryCollapse(double raw) {
			return Move.of(COLLAPSE.name(), (fight, target, windup) -> {
				ServerLevel level = fight.level();
				Vec3 mid = fight.boss().position();
				fight.cue(SoundEvents.ANVIL_LAND, 0.6f);
				List<Integer> cells = new ArrayList<>(List.of(0, 1, 2, 3, 4, 5, 6, 7, 8));
				Collections.shuffle(cells, new java.util.Random(level.getRandom().nextLong()));
				for (int cell : cells.subList(0, SQUARES_LIT)) {
					Vec3 square = Kit.ground(level, mid.x + (cell % 3 - 1) * SQUARE, mid.z + (cell / 3 - 1) * SQUARE, mid.y);
					Telegraph marker = Telegraph.line(level, square.add(-SQUARE / 2, 0, 0), square.add(SQUARE / 2, 0, 0), SQUARE, windup, GOLD_COLOUR);
					fight.mark(marker, () -> {
						fight.hit(marker, raw, 0.6, square);
						Erupt.spikes(level, square, 2, 4, GOLD, Erupt.Options.DEFAULT);
					});
				}
			}).recovery(1.2);
		}

		/** Two tribute chests at the rim: until both are broken, or ten seconds pass, he takes a quarter damage. */
		private Move warlordsRansom() {
			return Move.of(RANSOM.name(), (fight, target, windup) -> {
				fight.cue(SoundEvents.PIGLIN_ADMIRING_ITEM, 0.5f);
				double start = level.getRandom().nextDouble() * Math.PI * 2;
				for (int i = 0; i < 2; i++) {
					double angle = start + i * Math.PI;
					Vec3 spot = Kit.ground(level, centre.x + Math.cos(angle) * CHEST_RING, centre.z + Math.sin(angle) * CHEST_RING, centre.y);
					fight.mark(Telegraph.circle(level, spot, 1.5, windup, GOLD_COLOUR), () -> plantChest(spot));
				}
				fight.after(windup + 1, () -> {
					ransom = true;
					for (ServerPlayer player : fight.present()) {
						Txt.actionBar(player, "&6Tribute called. Break both chests.");
					}
					fight.after(RANSOM_TICKS, () -> ransom = false);
					watchChests(new boolean[2]);
				});
			}).recovery(1);
		}

		private void plantChest(Vec3 at) {
			Prop chest = Prop.plant(this, CHEST, at);
			chests.add(chest);
			Body box = Body.on(chest.mob())
				.block(GOLD, 0, 0.45, 0, 1.2f, 0.9f, 0.9f)
				.block(Blocks.RAW_GOLD_BLOCK.defaultBlockState(), 0, 1.05, 0, 1.2f, 0.3f, 0.9f);
			box.start();
			onCleanup(box::stop);
		}

		private void watchChests(boolean[] counted) {
			int broken = 0;
			for (int i = 0; i < chests.size() && i < counted.length; i++) {
				if (!chests.get(i).standing()) {
					broken++;
					if (!counted[i]) {
						counted[i] = true;
						stun(CHEST_STUN_TICKS);
						Sfx.play(level, chests.get(i).position(), SoundEvents.ANVIL.breakSound().orElseThrow().value(), 1.5f, 0.8f);
					}
				}
			}
			if (broken == counted.length) {
				ransom = false;
				return;
			}
			if (ransom) {
				after(5, () -> watchChests(counted));
			}
		}
	}
}
