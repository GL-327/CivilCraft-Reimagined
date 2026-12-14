package com.civilcraft.slayer.family;

import com.civilcraft.core.text.Txt;
import com.civilcraft.mobs.Family;
import com.civilcraft.mobs.Loot;
import com.civilcraft.mobs.MobType;
import com.civilcraft.mobs.Mobs;
import com.civilcraft.mobs.boss.BossFight;
import com.civilcraft.mobs.boss.Move;
import com.civilcraft.mobs.boss.Prop;
import com.civilcraft.slayer.Body;
import com.civilcraft.slayer.Gear;
import com.civilcraft.slayer.Kit;
import com.civilcraft.slayer.MoveSpec;
import com.civilcraft.slayer.SlayerFamily;
import com.civilcraft.slayer.SlayerFight;
import com.civilcraft.slayer.SlayerTier;
import com.civilcraft.slayer.Slayers;
import com.civilcraft.vfx.Beam;
import com.civilcraft.vfx.Erupt;
import com.civilcraft.vfx.Sfx;
import com.civilcraft.vfx.Telegraph;
import java.util.List;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.BossEvent;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

/** The Skeleton slayer: The Bone Marshal, a tall skeleton in a coat of bone plate with a war banner on its back. */
public final class SkeletonSlayer {
	static final MoveSpec STORM = new MoveSpec("Arrow Storm", 30, 8, 14);
	static final MoveSpec DRUM_STORM = new MoveSpec("Arrow Storm", 30, 8, 10);
	static final MoveSpec LANCE = new MoveSpec("Marrow Lance", 20, 35, 8);
	static final MoveSpec WALL = new MoveSpec("Bone Wall", 20, 20, 25);
	static final MoveSpec RETREAT = new MoveSpec("Retreat Volley", 16, 30, 10);
	static final MoveSpec FAN = new MoveSpec("Volley Fan", 20, 15, 12);
	static final MoveSpec COMMAND = new MoveSpec("Last Command", 20, 0, 0);

	private static final int BONE = 0xE8E0C8;
	private static final BlockState BONE_BLOCK = Blocks.BONE_BLOCK.defaultBlockState();
	private static final BlockState CLOTH = Blocks.WOOL.red().defaultBlockState();
	private static final double STORM_RADIUS = 5;
	private static final int STORM_PULSES = 6;
	private static final int STORM_GAP_TICKS = 5;
	private static final int RAIN_ARROWS = 8;
	private static final double LANCE_LENGTH = 16;
	private static final double WALL_HALF = 5;
	private static final double WALL_WIDTH = 1.5;
	private static final int WALL_SPIKES = 5;
	private static final int ARCHERS = 3;
	private static final int ADD_CAP = 8;
	private static final double RETREAT_RANGE = 3;
	private static final int PRESSURE_TICKS = 40;
	private static final double FLIP_DISTANCE = 6;
	private static final int FLIP_TICKS = 10;
	private static final int COMMAND_TICKS = 200;
	private static final int RIM_WARNING_TICKS = 30;
	private static final double RIM_INNER = 6;

	static final MobType T1_BOSS = MobType.define("bone_marshal", EntityTypes.SKELETON)
		.name("The Bone Marshal").level(20).hp(12_000).damage(Gear.G1.raw(12)).defense(10).scale(2.2)
		.equip(EquipmentSlot.HEAD, "minecraft:iron_helmet")
		.equip(EquipmentSlot.MAINHAND, "minecraft:iron_sword");

	static final MobType T2_BOSS = MobType.define("bone_marshal_ii", EntityTypes.SKELETON)
		.name("The Bone Marshal II").level(40).hp(45_000).damage(Gear.G2.raw(12)).defense(10).scale(2.2)
		.equip(EquipmentSlot.HEAD, "minecraft:iron_helmet")
		.equip(EquipmentSlot.CHEST, "minecraft:chainmail_chestplate")
		.equip(EquipmentSlot.MAINHAND, "minecraft:iron_sword");

	// Helmets keep the adds from burning in daylight.
	static final MobType T1_SERGEANT = MobType.define("bone_sergeant", EntityTypes.SKELETON)
		.name("Skeleton Sergeant").level(20).hp(500).damage(Gear.G1.raw(8)).scale(1.3)
		.equip(EquipmentSlot.HEAD, "minecraft:iron_helmet")
		.equip(EquipmentSlot.MAINHAND, "minecraft:iron_sword")
		.every(20, Kit::hunt);

	static final MobType T2_SERGEANT = MobType.define("bone_sergeant_ii", EntityTypes.SKELETON)
		.name("Skeleton Sergeant II").level(40).hp(2_000).damage(Gear.G2.raw(8)).scale(1.3)
		.equip(EquipmentSlot.HEAD, "minecraft:iron_helmet")
		.equip(EquipmentSlot.MAINHAND, "minecraft:iron_sword")
		.every(20, Kit::hunt);

	static final MobType T1_ARCHER = MobType.define("bone_archer", EntityTypes.SKELETON)
		.name("Skeleton Archer").level(20).hp(200).damage(Gear.G1.raw(6)).scale(1.1)
		.equip(EquipmentSlot.HEAD, "minecraft:leather_helmet")
		.equip(EquipmentSlot.MAINHAND, "minecraft:bow")
		.every(20, Kit::hunt);

	static final MobType T2_ARCHER = MobType.define("bone_archer_ii", EntityTypes.SKELETON)
		.name("Skeleton Archer II").level(40).hp(800).damage(Gear.G2.raw(6)).scale(1.1)
		.equip(EquipmentSlot.HEAD, "minecraft:leather_helmet")
		.equip(EquipmentSlot.MAINHAND, "minecraft:bow")
		.every(20, Kit::hunt);

	static final MobType BANNER = MobType.define("marshal_banner", EntityTypes.ZOMBIE)
		.name("Marshal's Banner").level(40).hp(2_000).scale(1.4);

	static final Loot T1_LOOT = Loot.of(
		Loot.drop("marrow_shard", 8, 16, 1),
		Loot.drop("enchanted_bone", 1, 2, 1),
		Loot.scaled("marshal_insignia", 1, 1, 0.35),
		Loot.rare("ossein_core", 0.04));

	static final Loot T2_LOOT = Loot.of(
		Loot.drop("marrow_shard", 24, 40, 1),
		Loot.drop("marshal_insignia", 2, 3, 1),
		Loot.scaled("ossein_core", 1, 1, 0.30),
		Loot.rare("marshal_heartstone", 0.03),
		Loot.rare(Slayers.book("seeker", 3), 0.02),
		Loot.rare(Slayers.book("thick_file", 3), 0.02));

	static final SlayerTier T1 = new SlayerTier(1, Gear.G1, 2_500, 90, 25, 600, T1_BOSS, T1_LOOT, BoneMarshal::new);
	static final SlayerTier T2 = new SlayerTier(2, Gear.G2, 18_000, 135, 150, 5_000, T2_BOSS, T2_LOOT, BoneMarshal::new);

	private SkeletonSlayer() {
	}

	static void register() {
		Slayers.register(SlayerFamily.of(Family.SKELETON, "Skeleton")
			.boss("The Bone Marshal")
			.colour(BONE, BossEvent.BossBarColor.WHITE)
			.icon(Items.BONE)
			.combat(5)
			.common("marrow_shard")
			.tiers(T1, T2));
	}

	static List<MoveSpec> specs(int tier) {
		return tier == 1 ? List.of(STORM, DRUM_STORM, LANCE, WALL, RETREAT) : List.of(STORM, DRUM_STORM, LANCE, WALL, RETREAT, FAN, COMMAND);
	}

	static final class BoneMarshal extends SlayerFight {
		private final MobType sergeant;
		private final MobType archer;
		private final double bannerScale;
		private int closeTicks;
		private Prop banner;
		private Telegraph rim;

		BoneMarshal(SlayerTier tier, ServerLevel level, Vec3 centre) {
			super(tier, level, centre);
			boolean second = tier.number() >= 2;
			sergeant = second ? T2_SERGEANT : T1_SERGEANT;
			archer = second ? T2_ARCHER : T1_ARCHER;
			// Catalog defense is worth 1 / (1 + DEF / 100) of a hit, so doubling it takes a hit down to (100 + DEF) / (100 + 2 DEF).
			double defense = tier.boss().profile().defense();
			bannerScale = (100 + defense) / (100 + 2 * defense);
			basicAttack(pct(12), 1.6);

			use(STORM, raw -> arrowStorm(raw).range(0, 24).when(fight -> fight.phase() < 2));
			use(DRUM_STORM, raw -> arrowStorm(raw).range(0, 24).fromPhase(2));
			use(LANCE, raw -> marrowLance(raw).range(0, LANCE_LENGTH));
			use(WALL, raw -> boneWall(raw).range(5, 22).when(fight -> Mobs.ownedBy(fight.owner()).size() - 1 <= ADD_CAP - ARCHERS));
			use(RETREAT, raw -> retreatVolley(raw).range(0, 6).when(fight -> closeTicks >= PRESSURE_TICKS));
			phase(0.5, this::marshalsDrum);
			if (second) {
				use(FAN, raw -> volleyFan(raw).range(4, 24));
				Move command = build(COMMAND, raw -> lastCommand());
				phase(0.3, () -> castNext(command));
			}
			after(5, this::watchPressure);
		}

		@Override
		protected void dress() {
			Body body = Body.on(boss())
				.block(BONE_BLOCK, 0, 2.5, 0.33, 1.2f, 1.5f, 0.14f)
				.block(BONE_BLOCK, 0.85, 3.2, 0, 0.55f, 0.35f, 0.6f)
				.block(BONE_BLOCK, -0.85, 3.2, 0, 0.55f, 0.35f, 0.6f)
				.block(BONE_BLOCK, 0, 3.6, -0.5, 0.14f, 4.2f, 0.14f)
				.block(BONE_BLOCK, 0.45, 5.6, -0.5, 1.0f, 0.12f, 0.12f)
				.block(CLOTH, 0.5, 4.95, -0.5, 0.95f, 1.2f, 0.07f);
			if (tier().number() >= 2) {
				body.block(Blocks.GOLD_BLOCK.defaultBlockState(), 0.85, 3.42, 0, 0.6f, 0.1f, 0.65f)
					.block(Blocks.GOLD_BLOCK.defaultBlockState(), -0.85, 3.42, 0, 0.6f, 0.1f, 0.65f);
			}
			body.start();
			onCleanup(body::stop);
		}

		@Override
		protected double damageTakenScale() {
			return banner != null && banner.standing() ? bannerScale : 1;
		}

		/** Counts how long someone has stood in the Marshal's face; Retreat Volley is its answer to that. */
		private void watchPressure() {
			Mob boss = boss();
			boolean pressed = present().stream().anyMatch(player -> player.distanceTo(boss) <= RETREAT_RANGE + boss.getBbWidth() / 2);
			closeTicks = pressed ? closeTicks + 5 : 0;
			after(5, this::watchPressure);
		}

		private static Vec3 muzzle(BossFight fight) {
			return fight.boss().position().add(0, fight.boss().getBbHeight() * 0.7, 0);
		}

		/** The Marshal fires straight up; the arrows come down on the marked circle six times in a second and a half. */
		private Move arrowStorm(double raw) {
			return Move.of(STORM.name(), (fight, target, windup) -> {
				ServerLevel level = fight.level();
				Vec3 spot = Kit.ground(level, target.getX(), target.getZ(), target.getY());
				fight.face(spot);
				fight.cue(SoundEvents.SKELETON_SHOOT, 0.5f);
				Sfx.line(level, muzzle(fight), muzzle(fight).add(0, 14, 0), ParticleTypes.CRIT, 0.7);
				Telegraph marker = Telegraph.circle(level, spot, STORM_RADIUS, windup, Kit.RED);
				fight.mark(marker, () -> storm(fight, marker, spot, 0, STORM_RADIUS, raw));
			});
		}

		private static void storm(BossFight fight, Telegraph marker, Vec3 at, double inner, double outer, double raw) {
			ServerLevel level = fight.level();
			for (int pulse = 0; pulse < STORM_PULSES; pulse++) {
				fight.after(pulse * STORM_GAP_TICKS + 1, () -> {
					for (int i = 0; i < RAIN_ARROWS; i++) {
						double angle = level.getRandom().nextDouble() * Math.PI * 2;
						double reach = Math.sqrt(inner * inner + level.getRandom().nextDouble() * (outer * outer - inner * inner));
						Vec3 point = Kit.ground(level, at.x + Math.cos(angle) * reach, at.z + Math.sin(angle) * reach, at.y);
						Sfx.line(level, point.add(0, 7, 0), point, ParticleTypes.CRIT, 0.6);
					}
					Sfx.play(level, at, SoundEvents.ARROW_HIT, 1.5f, 0.8f);
					// Eight percent every quarter second is faster than the invulnerability window.
					fight.hit(marker, raw, 0, at, true);
				});
			}
		}

		private Move marrowLance(double raw) {
			return Move.of(LANCE.name(), (fight, target, windup) -> {
				ServerLevel level = fight.level();
				Vec3 from = fight.boss().position();
				Vec3 to = from.add(Kit.flat(target.position().subtract(from)).scale(LANCE_LENGTH));
				fight.face(to);
				fight.cue(SoundEvents.SKELETON_SHOOT, 0.7f);
				Telegraph marker = Telegraph.line(level, from, to, 1, windup, Kit.RED);
				fight.mark(marker, () -> {
					fight.hit(marker, raw, 0.8, from);
					Beam.fire(level, muzzle(fight), to.add(0, 1, 0), Beam.Options.DEFAULT.withColour(BONE));
					Sfx.play(level, from, SoundEvents.CROSSBOW_SHOOT, 2f, 0.6f);
				});
			});
		}

		/** A row of bone spikes between the Marshal and its target, with three archers rising behind it. */
		private Move boneWall(double raw) {
			return Move.of(WALL.name(), (fight, target, windup) -> {
				ServerLevel level = fight.level();
				Mob boss = fight.boss();
				Vec3 from = boss.position();
				Vec3 toward = Kit.flat(target.position().subtract(from));
				Vec3 side = new Vec3(-toward.z, 0, toward.x);
				Vec3 mid = from.add(toward.scale(Math.clamp(from.distanceTo(target.position()) * 0.6, 3, 12)));
				Vec3 left = Kit.ground(level, mid.x - side.x * WALL_HALF, mid.z - side.z * WALL_HALF, mid.y);
				Vec3 right = Kit.ground(level, mid.x + side.x * WALL_HALF, mid.z + side.z * WALL_HALF, mid.y);
				fight.face(mid);
				fight.cue(SoundEvents.SKELETON_AMBIENT, 0.5f);
				Telegraph marker = Telegraph.line(level, left, right, WALL_WIDTH, windup, BONE);
				fight.mark(marker, () -> {
					fight.hit(marker, raw, 0.6, mid);
					for (int i = 0; i < WALL_SPIKES; i++) {
						Erupt.spikes(level, left.lerp(right, (i + 0.5) / WALL_SPIKES), 0.8, 2, BONE_BLOCK, Erupt.Options.DEFAULT);
					}
				});
				Vec3 behind = mid.subtract(toward.scale(2.5));
				for (int i = 0; i < ARCHERS; i++) {
					Vec3 spot = Kit.ground(level, behind.x + side.x * (i - 1) * 4, behind.z + side.z * (i - 1) * 4, from.y);
					fight.mark(Telegraph.circle(level, spot, 1, windup, BONE), () -> spawnAdd(fight, archer, spot));
				}
				Vec3 step = toward.scale(-0.5);
				for (int i = 1; i <= 8; i++) {
					fight.after(windup + i, () -> boss.move(MoverType.SELF, step));
				}
			}).recovery(1.2);
		}

		private static void spawnAdd(BossFight fight, MobType type, Vec3 spot) {
			ServerLevel level = fight.level();
			Mob mob = Mobs.spawn(type, level, spot, fight.owner());
			ServerPlayer victim = Kit.nearest(fight.present(), spot);
			if (victim != null) {
				mob.setTarget(victim);
			}
			level.sendParticles(ParticleTypes.POOF, spot.x, spot.y + 0.5, spot.z, 16, 0.4, 0.5, 0.4, 0.02);
			Sfx.play(level, spot, SoundEvents.SKELETON_AMBIENT, 1.2f, 0.8f);
		}

		/** A blast at its own feet for whoever is hugging it, then a backflip away from them. */
		private Move retreatVolley(double raw) {
			return Move.of(RETREAT.name(), (fight, target, windup) -> {
				ServerLevel level = fight.level();
				Mob boss = fight.boss();
				Vec3 feet = boss.position();
				closeTicks = 0;
				ServerPlayer pressing = Kit.nearest(fight.present(), feet);
				Vec3 away = Kit.flat(feet.subtract(pressing != null ? pressing.position() : target.position()));
				if (Math.hypot(feet.x + away.x * FLIP_DISTANCE - centre.x, feet.z + away.z * FLIP_DISTANCE - centre.z) > SlayerFight.ARENA_RADIUS - 2) {
					away = Kit.flat(centre.subtract(feet));
				}
				Vec3 landing = Kit.ground(level, feet.x + away.x * FLIP_DISTANCE, feet.z + away.z * FLIP_DISTANCE, feet.y);
				fight.cue(SoundEvents.SKELETON_SHOOT, 0.9f);
				Telegraph marker = Telegraph.circle(level, feet, 2, windup, Kit.RED);
				fight.mark(marker, () -> {
					fight.hit(marker, raw, 1.0, feet);
					Sfx.burst(level, feet.add(0, 1, 0), ParticleTypes.CRIT, 30, 0.4);
					for (int i = 1; i <= FLIP_TICKS; i++) {
						double t = (double) i / FLIP_TICKS;
						Vec3 point = feet.lerp(landing, t).add(0, 2.5 * 4 * t * (1 - t), 0);
						fight.after(i, () -> boss.teleportTo(point.x, point.y, point.z));
					}
				});
			}).recovery(0.8);
		}

		private Move volleyFan(double raw) {
			return Move.of(FAN.name(), (fight, target, windup) -> {
				Vec3 from = fight.boss().position();
				fight.face(target.position());
				fight.cue(SoundEvents.SKELETON_SHOOT, 0.4f);
				Kit.fan(fight, from, target.position(), 7, 90, 20, 1, windup, Kit.RED, raw, fight.boss().getBbHeight() * 0.7);
			}).recovery(0.8);
		}

		private void marshalsDrum() {
			for (int i = 0; i < 2; i++) {
				double angle = level.getRandom().nextDouble() * Math.PI * 2;
				Vec3 at = boss().position();
				spawnAdd(this, sergeant, Kit.ground(level, at.x + Math.cos(angle) * 4, at.z + Math.sin(angle) * 4, at.y));
			}
			for (ServerPlayer player : present()) {
				Txt.actionBar(player, "&7Marshal's Drum. Two sergeants join.");
			}
		}

		/** The war banner goes up beside the Marshal; if it is still standing after ten seconds the rim of the arena is shelled. */
		private Move lastCommand() {
			return Move.of(COMMAND.name(), (fight, target, windup) -> {
				ServerLevel level = fight.level();
				Mob boss = fight.boss();
				double yaw = Math.toRadians(boss.yBodyRot);
				Vec3 at = Kit.ground(level, boss.getX() + Math.sin(yaw) * 2.5, boss.getZ() - Math.cos(yaw) * 2.5, boss.getY());
				fight.cue(SoundEvents.RAVAGER_ROAR, 0.8f);
				fight.mark(Telegraph.circle(level, at, 1.5, windup, Kit.ORANGE), () -> plantBanner(at));
			}).recovery(1);
		}

		private void plantBanner(Vec3 at) {
			banner = Prop.plant(this, BANNER, at);
			Body flag = Body.on(banner.mob())
				.block(BONE_BLOCK, 0, 1.3, 0, 0.14f, 2.6f, 0.14f)
				.block(BONE_BLOCK, 0.4, 2.6, 0, 0.9f, 0.1f, 0.1f)
				.block(CLOTH, 0.45, 1.95, 0, 0.85f, 1.2f, 0.07f);
			flag.start();
			onCleanup(flag::stop);
			Sfx.play(level, at, SoundEvents.ANVIL.placeSound().orElseThrow().value(), 1.5f, 0.7f);
			for (ServerPlayer player : present()) {
				Txt.actionBar(player, "&6Break the war banner.");
			}
			after(COMMAND_TICKS - RIM_WARNING_TICKS, this::shellRim);
			watchBanner();
		}

		private void shellRim() {
			if (!banner.standing()) {
				return;
			}
			double raw = pct(STORM.percent());
			Telegraph marker = Telegraph.ring(level, centre, RIM_INNER, SlayerFight.ARENA_RADIUS + 1, RIM_WARNING_TICKS, Kit.RED);
			rim = marker;
			cue(SoundEvents.SKELETON_SHOOT, 0.5f);
			mark(marker, () -> {
				if (banner.standing()) {
					storm(this, marker, centre, RIM_INNER, SlayerFight.ARENA_RADIUS, raw);
				}
			});
		}

		private void watchBanner() {
			if (banner.standing()) {
				after(5, this::watchBanner);
				return;
			}
			if (rim != null) {
				rim.cancel();
			}
			Sfx.play(level, banner.position(), SoundEvents.ANVIL.breakSound().orElseThrow().value(), 1.5f, 0.8f);
			for (ServerPlayer player : present()) {
				Txt.actionBar(player, "&aThe banner is down.");
			}
		}
	}
}
