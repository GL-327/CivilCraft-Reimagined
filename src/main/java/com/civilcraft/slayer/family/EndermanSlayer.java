package com.civilcraft.slayer.family;

import com.civilcraft.core.text.Txt;
import com.civilcraft.mixin.MobAccessor;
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
import com.civilcraft.stats.damage.Damage;
import com.civilcraft.stats.damage.Hit;
import com.civilcraft.vfx.Displays;
import com.civilcraft.vfx.Scene;
import com.civilcraft.vfx.SceneVfx;
import com.civilcraft.vfx.Sfx;
import com.civilcraft.vfx.Shockwave;
import com.civilcraft.vfx.Telegraph;
import com.civilcraft.vfx.Tether;
import com.civilcraft.vfx.Xf;
import eu.pb4.polymer.virtualentity.api.elements.BlockDisplayElement;
import java.util.List;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.BossEvent;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;

/** The Enderman slayer: The Riftwalker, a tall figure of the void that trails purple afterimages. */
public final class EndermanSlayer {
	static final MoveSpec BLINK = new MoveSpec("Blink Strike", 16, 40, 9);
	static final MoveSpec LANCES = new MoveSpec("Void Lances", 24, 30, 12);
	static final MoveSpec NULL_RIFT = new MoveSpec("Null Rift", 60, 35, 20);
	static final MoveSpec SWAP = new MoveSpec("Phase Swap", 20, 0, 25);
	static final MoveSpec COLLAPSE = new MoveSpec("Rift Collapse", 40, 55, 22);
	/** Percent is what touching the singularity costs. */
	static final MoveSpec HORIZON = new MoveSpec("Event Horizon", 20, 50, 0);
	/** Not a move the boss picks: what a struck mirror does after its wind-up. */
	static final MoveSpec MIRROR_BURST = new MoveSpec("Mirror Burst", 16, 20, 0);

	private static final int DARK = 0x3B1060;
	private static final int VANISH_TICKS = 10;
	private static final double BEHIND = 1.2;
	private static final double LANCE_LENGTH = 20;
	private static final int ORBS = 3;
	private static final double ORB_RADIUS = 4;
	private static final int ORB_PULL_TICKS = 12;
	private static final double ORB_PULL = 0.2;
	private static final int MIRRORS = 2;
	private static final int MIRROR_RESPAWN_TICKS = 240;
	private static final double BURST_RADIUS = 3;
	private static final double WEDGE_LENGTH = SlayerFight.ARENA_RADIUS + 1;
	private static final double ANCHOR_RING = 13;
	private static final int ANCHORS = 3;
	private static final double SHELL_RADIUS = 2.5;
	private static final double HORIZON_LIFT = 3;
	private static final int HORIZON_IMMUNE_TICKS = 120;
	private static final int HORIZON_MAX_TICKS = 600;
	private static final int HORIZON_BEAT = 4;
	private static final double HORIZON_PULL = 0.16;
	private static final double ANCHOR_SHARE = 0.03;

	static final MobType T1_BOSS = MobType.define("riftwalker", EntityTypes.ENDERMAN)
		.name("The Riftwalker").level(30).hp(30_000).damage(Gear.G2.raw(12)).defense(15).scale(1.6);

	static final MobType T2_BOSS = MobType.define("riftwalker_ii", EntityTypes.ENDERMAN)
		.name("The Riftwalker II").level(50).hp(120_000).damage(Gear.G3.raw(12)).defense(20).scale(1.6);

	/** A mirror dies to a single hit. It stands still and is moved by the fight, so it needs no damage of its own. */
	static final MobType MIRROR = MobType.define("rift_mirror", EntityTypes.ENDERMAN)
		.name("The Riftwalker").level(30).hp(1).scale(1.6);

	static final MobType ANCHOR = MobType.define("rift_anchor", EntityTypes.ZOMBIE)
		.name("Rift Anchor").level(50).hp(T2_BOSS.profile().maxHp() * ANCHOR_SHARE).scale(1.3);

	static final Loot T1_LOOT = Loot.of(
		Loot.drop("null_dust", 8, 16, 1),
		Loot.drop("enchanted_ender_pearl", 1, 1, 1),
		Loot.scaled("phase_lens", 1, 1, 0.35),
		Loot.rare("null_core", 0.04));

	static final Loot T2_LOOT = Loot.of(
		Loot.drop("null_dust", 24, 40, 1),
		Loot.drop("phase_lens", 2, 3, 1),
		Loot.scaled("null_core", 1, 1, 0.30),
		Loot.rare("riftwalker_heartstone", 0.03),
		Loot.rare(Slayers.book("aegis_pulse", 3), 0.02),
		Loot.rare(Slayers.book("overcharge", 5), 0.02));

	static final SlayerTier T1 = new SlayerTier(1, Gear.G2, 10_000, 60, 40, 2_500, T1_BOSS, T1_LOOT, Riftwalker::new);
	static final SlayerTier T2 = new SlayerTier(2, Gear.G3, 75_000, 90, 220, 20_000, T2_BOSS, T2_LOOT, Riftwalker::new);

	private EndermanSlayer() {
	}

	static void register() {
		Slayers.register(SlayerFamily.of(Family.ENDERMAN, "Enderman")
			.boss("The Riftwalker")
			.colour(Kit.PURPLE, BossEvent.BossBarColor.PURPLE)
			.icon(Items.ENDER_PEARL)
			.combat(15)
			.requires(3, "zombie", "spider", "skeleton", "slime")
			.common("null_dust")
			.tiers(T1, T2));
	}

	static List<MoveSpec> specs(int tier) {
		return tier == 1 ? List.of(BLINK, LANCES, NULL_RIFT, SWAP) : List.of(BLINK, LANCES, NULL_RIFT, SWAP, COLLAPSE, HORIZON);
	}

	static final class Riftwalker extends SlayerFight {
		private final Mob[] mirrors = new Mob[MIRRORS];
		private final Prop[] anchors = new Prop[ANCHORS];
		private boolean hidden;
		private boolean blinking;
		private boolean horizon;
		private boolean immune;
		private Scene hole;

		Riftwalker(SlayerTier tier, ServerLevel level, Vec3 centre) {
			super(tier, level, centre);
			boolean second = tier.number() >= 2;
			basicAttack(pct(12), 1.6);

			use(BLINK, raw -> blinkStrike(raw).range(0, 30));
			use(LANCES, raw -> voidLances(raw).range(3, LANCE_LENGTH));
			use(NULL_RIFT, raw -> nullRift(raw).range(0, 26));
			use(SWAP, raw -> phaseSwap().range(5, 30));
			phase(0.5, this::shatteredStep);
			if (second) {
				use(COLLAPSE, raw -> riftCollapse(raw).range(0, 30));
				Move singularity = build(HORIZON, this::eventHorizon);
				phase(0.3, () -> castNext(singularity));
			}
		}

		/** The vanilla goals that freeze it when stared at or have it carry blocks off the arena floor are not wanted. */
		@Override
		protected void dress() {
			((MobAccessor) boss()).civilcraft$goals().removeAllGoals(goal -> {
				String name = goal.getClass().getSimpleName();
				return name.equals("EndermanFreezeWhenLookedAt") || name.equals("EndermanTakeBlockGoal") || name.equals("EndermanLeaveBlockGoal");
			});
			after(2, this::rhythm);
		}

		@Override
		protected double damageTakenScale() {
			return immune ? 0 : 1;
		}

		/** Every other tick: the real boss's trail, and the mirrors following it once there are any. */
		private void rhythm() {
			Mob boss = boss();
			if (!hidden) {
				level.sendParticles(ParticleTypes.REVERSE_PORTAL, boss.getX(), boss.getY() + 1.6, boss.getZ(), 4, 0.35, 1.0, 0.35, 0.02);
			}
			if (phase() >= 2) {
				for (int slot = 0; slot < MIRRORS; slot++) {
					followBoss(slot);
				}
			}
			after(2, this::rhythm);
		}

		/** Slot 0 mirrors the boss through the arena's centre, slot 1 across its north-south line. */
		private Vec3 mirrorSpot(int slot) {
			Mob boss = boss();
			double x = 2 * centre.x - boss.getX();
			double z = slot == 0 ? 2 * centre.z - boss.getZ() : boss.getZ();
			return Kit.ground(level, x, z, boss.getY());
		}

		private void followBoss(int slot) {
			Mob mirror = mirrors[slot];
			if (mirror == null) {
				return;
			}
			if (!mirror.isAlive()) {
				mirrors[slot] = null;
				burst(mirror.position());
				after(MIRROR_RESPAWN_TICKS, () -> spawnMirror(slot));
			} else if (!blinking) {
				Vec3 at = mirrorSpot(slot);
				mirror.teleportTo(at.x, at.y, at.z);
				mirror.setYRot(boss().getYRot() + (slot == 0 ? 180 : 0));
				mirror.setYHeadRot(mirror.getYRot());
			}
		}

		private void spawnMirror(int slot) {
			Vec3 at = mirrorSpot(slot);
			Mob mirror = Mobs.spawn(MIRROR, level, at, owner());
			mirror.setNoAi(true);
			mirror.setSilent(true);
			mirror.setCustomNameVisible(false);
			mirrors[slot] = mirror;
			Sfx.burst(level, at.add(0, 1.5, 0), ParticleTypes.PORTAL, 40, 0.5);
		}

		/** A struck mirror goes off sixteen ticks later; its marker is the only warning. */
		private void burst(Vec3 at) {
			Telegraph marker = Telegraph.circle(level, at, BURST_RADIUS, MIRROR_BURST.windupTicks(), Kit.PURPLE);
			cue(SoundEvents.ENDERMAN_SCREAM, 1.4f);
			double raw = pct(MIRROR_BURST.percent());
			mark(marker, () -> {
				hit(marker, raw, 0.8, at);
				Shockwave.ring(level, at, BURST_RADIUS + 1, Shockwave.Options.DEFAULT);
				Sfx.burst(level, at.add(0, 1, 0), ParticleTypes.REVERSE_PORTAL, 60, 0.4);
			});
		}

		/** Two mirrors take its place beside the boss; only the real one trails particles, and none show a name plate. */
		private void shatteredStep() {
			boss().setCustomNameVisible(false);
			for (int slot = 0; slot < MIRRORS; slot++) {
				spawnMirror(slot);
			}
			for (ServerPlayer player : present()) {
				Txt.actionBar(player, "&5Shattered Step. Only the real one leaves a trail.");
			}
		}

		private void vanish(Mob who) {
			Sfx.burst(level, who.position().add(0, 1.5, 0), ParticleTypes.PORTAL, 50, 0.6);
			Sfx.play(level, who.position(), SoundEvents.ENDERMAN_TELEPORT, 2f, 0.5f);
			who.setNoGravity(true);
			// High above the arena, out of sight, rather than a second copy of the entity: displays ride with it.
			who.teleportTo(who.getX(), Math.min(who.getY() + 60, level.getMaxY() - 3), who.getZ());
			if (who == boss()) {
				hidden = true;
			}
		}

		private void reappear(Mob who, Vec3 spot, Vec3 facing) {
			Vec3 at = Kit.ground(level, spot.x, spot.z, spot.y);
			who.setNoGravity(false);
			who.teleportTo(at.x, at.y, at.z);
			Vec3 look = facing.subtract(at);
			who.setYRot((float) Math.toDegrees(Math.atan2(-look.x, look.z)));
			who.setYHeadRot(who.getYRot());
			Sfx.burst(level, at.add(0, 1.5, 0), ParticleTypes.REVERSE_PORTAL, 80, 0.2);
			Sfx.play(level, at, SoundEvents.ENDERMAN_TELEPORT, 2f, 0.7f);
			if (who == boss()) {
				hidden = false;
			}
		}

		/** One circle just behind the target for the boss and, once the mirrors exist, one for each mirror: all copies strike. */
		private Move blinkStrike(double raw) {
			return Move.of(BLINK.name(), (fight, target, windup) -> {
				Vec3 behind = Kit.flat(target.getLookAngle()).scale(-BEHIND);
				blinking = true;
				strikeAt(fight, boss(), target, behind, windup, raw);
				for (int slot = 0; slot < MIRRORS; slot++) {
					if (mirrors[slot] != null && mirrors[slot].isAlive()) {
						strikeAt(fight, mirrors[slot], target, Kit.rotate(behind, Math.toRadians(slot == 0 ? 120 : -120)), windup, raw);
					}
				}
				fight.after(windup + 12, () -> blinking = false);
			});
		}

		private void strikeAt(BossFight fight, Mob who, LivingEntity target, Vec3 offset, int windup, double raw) {
			Vec3 spot = target.position().add(offset);
			Telegraph marker = Telegraph.circle(level, spot, 2, windup, Kit.PURPLE);
			if (who == boss()) {
				fight.cue(SoundEvents.ENDERMAN_STARE, 1.2f);
				fight.face(target.position());
			}
			fight.after(windup - VANISH_TICKS, () -> {
				if (who.isAlive()) {
					vanish(who);
				}
			});
			fight.mark(marker, () -> {
				// A mirror broken before its blow falls does not land it.
				if (!who.isAlive()) {
					return;
				}
				reappear(who, spot, target.position());
				fight.hit(marker, raw, 0.8, spot);
			});
		}

		private Move voidLances(double raw) {
			return Move.of(LANCES.name(), (fight, target, windup) -> {
				fight.face(target.position());
				fight.cue(SoundEvents.ENDERMAN_STARE, 0.8f);
				lances(fight, target.position(), windup, raw);
			}).recovery(0.8);
		}

		private void lances(BossFight fight, Vec3 aim, int windup, double raw) {
			Kit.fan(fight, fight.boss().position(), aim, 5, 60, LANCE_LENGTH, 1, windup, Kit.PURPLE, raw, fight.boss().getBbHeight() * 0.6);
		}

		/** Three orbs gather near the target; in the last twelve ticks they drag in anything inside their radius, then burst. */
		private Move nullRift(double raw) {
			return Move.of(NULL_RIFT.name(), (fight, target, windup) -> {
				fight.cue(SoundEvents.ENDER_EYE_DEATH, 0.6f);
				fight.face(target.position());
				Telegraph[] markers = new Telegraph[ORBS];
				Vec3[] spots = new Vec3[ORBS];
				double start = level.getRandom().nextDouble() * Math.PI * 2;
				for (int i = 0; i < ORBS; i++) {
					double angle = start + i * Math.PI * 2 / ORBS;
					double reach = 1.5 + level.getRandom().nextDouble() * 2.5;
					spots[i] = Kit.ground(level, target.getX() + Math.cos(angle) * reach, target.getZ() + Math.sin(angle) * reach, target.getY());
					markers[i] = Telegraph.circle(level, spots[i], ORB_RADIUS, windup, Kit.PURPLE);
					orb(spots[i], windup);
					Telegraph marker = markers[i];
					Vec3 spot = spots[i];
					fight.mark(marker, () -> {
						fight.hit(marker, raw, 0.6, spot);
						Shockwave.ring(level, spot, ORB_RADIUS, Shockwave.Options.DEFAULT);
						Sfx.play(level, spot, SoundEvents.ENDERMAN_SCREAM, 1.5f, 0.7f);
					});
				}
				for (int t = windup - ORB_PULL_TICKS; t < windup; t++) {
					fight.after(t, () -> {
						for (ServerPlayer player : fight.present()) {
							for (int i = 0; i < ORBS; i++) {
								if (markers[i].contains(player.position())) {
									Vec3 push = Kit.flat(spots[i].subtract(player.position())).scale(ORB_PULL);
									player.setDeltaMovement(push.x, player.getDeltaMovement().y, push.z);
									player.needsSync = true;
									break;
								}
							}
						}
					});
				}
			}).recovery(1);
		}

		private void orb(Vec3 spot, int ticks) {
			Scene scene = Scene.at(level, spot.add(0, 1.8, 0)).budget(SceneVfx.Kind.ESSENTIAL, 2);
			BlockDisplayElement shell = scene.add(Displays.glow(Displays.fullBright(Displays.block(Blocks.STAINED_GLASS.purple().defaultBlockState(), Xf.identity().scale(0.6f).centered())), Kit.PURPLE));
			scene.add(Displays.fullBright(Displays.block(Blocks.CRYING_OBSIDIAN.defaultBlockState(), Xf.identity().scale(0.35f).centered())));
			scene.at(1, () -> scene.tween(shell, Xf.identity().scale(2.2f).rotY(90).centered(), ticks - 1));
			scene.lifetime(ticks + 4).start();
		}

		/** A tether, then the boss and its target trade places and a fan of lances is already lining up on the new spot. */
		private Move phaseSwap() {
			return Move.of(SWAP.name(), (fight, target, windup) -> {
				Mob boss = fight.boss();
				Tether link = Tether.link(boss, target, Tether.Options.cord(Kit.PURPLE));
				fight.onCleanup(link::stop);
				fight.cue(SoundEvents.ENDERMAN_STARE, 1.4f);
				fight.after(windup, () -> {
					link.stop();
					if (!(target instanceof ServerPlayer victim) || !victim.isAlive() || victim.distanceTo(boss) > 30 || !boss.hasLineOfSight(victim)) {
						return;
					}
					Vec3 bossAt = boss.position();
					Vec3 victimAt = victim.position();
					boss.teleportTo(victimAt.x, victimAt.y, victimAt.z);
					victim.teleportTo(bossAt.x, bossAt.y, bossAt.z);
					for (Vec3 spot : List.of(bossAt, victimAt)) {
						Sfx.burst(level, spot.add(0, 1.5, 0), ParticleTypes.REVERSE_PORTAL, 60, 0.3);
						Sfx.play(level, spot, SoundEvents.ENDERMAN_TELEPORT, 2f, 0.8f);
					}
					fight.face(bossAt);
					lances(fight, bossAt, LANCES.windupTicks(), pct(LANCES.percent()));
				});
			}).recovery(1.6);
		}

		/** The boss walks to the centre and two of four quadrants darken. */
		private Move riftCollapse(double raw) {
			return Move.of(COLLAPSE.name(), (fight, target, windup) -> {
				Mob boss = fight.boss();
				Vec3 mid = Kit.ground(level, centre.x, centre.z, centre.y);
				Sfx.burst(level, boss.position().add(0, 1.5, 0), ParticleTypes.PORTAL, 60, 0.6);
				boss.teleportTo(mid.x, mid.y, mid.z);
				fight.cue(SoundEvents.ENDERMAN_SCREAM, 0.5f);
				double turn = level.getRandom().nextDouble() * Math.PI / 2;
				int first = level.getRandom().nextInt(4);
				int second = (first + 1 + level.getRandom().nextInt(3)) % 4;
				for (int quadrant : new int[] {first, second}) {
					Vec3 direction = Kit.rotate(new Vec3(1, 0, 0), turn + (quadrant + 0.5) * Math.PI / 2);
					Telegraph marker = Telegraph.cone(level, mid, direction, 90, WEDGE_LENGTH, windup, DARK);
					fight.mark(marker, () -> {
						fight.hit(marker, raw, 1.0, mid);
						Sfx.burst(level, mid.add(direction.scale(8)).add(0, 1, 0), ParticleTypes.REVERSE_PORTAL, 80, 0.5);
					});
				}
			}).recovery(1);
		}

		/**
		 * The boss rises to the centre and a singularity opens, pulling gently inward while three anchors at the rim
		 * hold it open. The boss cannot be hurt for six seconds or until the anchors are broken, and the hole closes by
		 * itself after thirty if they are not.
		 */
		private Move eventHorizon(double touch) {
			return Move.of(HORIZON.name(), (fight, target, windup) -> {
				Mob boss = fight.boss();
				Vec3 mid = Kit.ground(level, centre.x, centre.z, centre.y);
				fight.cue(SoundEvents.ENDERMAN_SCREAM, 0.4f);
				Sfx.burst(level, boss.position().add(0, 1.5, 0), ParticleTypes.PORTAL, 60, 0.6);
				boss.teleportTo(mid.x, mid.y + HORIZON_LIFT, mid.z);
				boss.setNoGravity(true);
				Vec3[] spots = new Vec3[ANCHORS];
				double start = level.getRandom().nextDouble() * Math.PI * 2;
				for (int i = 0; i < ANCHORS; i++) {
					double angle = start + i * Math.PI * 2 / ANCHORS;
					spots[i] = Kit.ground(level, centre.x + Math.cos(angle) * ANCHOR_RING, centre.z + Math.sin(angle) * ANCHOR_RING, centre.y);
					fight.mark(Telegraph.circle(level, spots[i], 1.5, windup, Kit.ORANGE), () -> {
					});
				}
				fight.mark(Telegraph.circle(level, mid, SHELL_RADIUS, windup, Kit.PURPLE), () -> openHorizon(mid, spots, touch));
			}).recovery(0.5);
		}

		private void openHorizon(Vec3 mid, Vec3[] spots, double touch) {
			horizon = true;
			immune = true;
			stun(HORIZON_IMMUNE_TICKS);
			for (int i = 0; i < ANCHORS; i++) {
				anchors[i] = Prop.plant(this, ANCHOR, spots[i]);
				Body crystal = Body.on(anchors[i].mob())
					.block(Blocks.OBSIDIAN.defaultBlockState(), 0, 0.25, 0, 1.1f, 0.5f, 1.1f)
					.block(Blocks.STAINED_GLASS.purple().defaultBlockState(), 0, 1.6, 0, 1.0f, 1.0f, 1.0f, 45)
					.block(Blocks.AMETHYST_BLOCK.defaultBlockState(), 0, 1.6, 0, 0.5f, 0.5f, 0.5f, 45);
				crystal.start();
				onCleanup(crystal::stop);
			}
			hole = Scene.at(level, mid.add(0, 2.2, 0)).budget(SceneVfx.Kind.ESSENTIAL, 3);
			hole.add(Displays.block(Blocks.CONCRETE.black().defaultBlockState(), Xf.identity().scale(2.4f).rotY(45).rotX(35).centered()));
			hole.add(Displays.glow(Displays.fullBright(Displays.block(Blocks.STAINED_GLASS.purple().defaultBlockState(), Xf.identity().scale(3.4f).rotY(20).centered())), Kit.PURPLE));
			hole.start();
			onCleanup(hole::stop);
			Sfx.play(level, mid, SoundEvents.END_PORTAL_SPAWN, 2f, 0.6f);
			for (ServerPlayer player : present()) {
				Txt.actionBar(player, "&5Event Horizon. Break the anchors at the rim.");
			}
			after(HORIZON_IMMUNE_TICKS, () -> {
				immune = false;
				boss().setNoGravity(false);
			});
			after(1, () -> horizonTick(mid, 0, touch));
		}

		private void horizonTick(Vec3 mid, int age, double touch) {
			if (!horizon) {
				return;
			}
			boolean broken = true;
			for (Prop anchor : anchors) {
				broken &= !anchor.standing();
			}
			if (broken || age >= HORIZON_MAX_TICKS) {
				closeHorizon(broken);
				return;
			}
			if (age % HORIZON_BEAT == 0) {
				drag(mid, touch);
			}
			after(1, () -> horizonTick(mid, age + 1, touch));
		}

		/** Every fourth tick: a nudge toward the centre (0.16 now and then is 0.08 blocks a tick once friction has its say) and the cost of touching it. */
		private void drag(Vec3 mid, double touch) {
			for (Prop anchor : anchors) {
				if (anchor.standing()) {
					Sfx.line(level, anchor.position().add(0, 1.6, 0), mid.add(0, 2.2, 0), ParticleTypes.END_ROD, 1.2);
				}
			}
			Sfx.circle(level, mid.add(0, 0.3, 0), SHELL_RADIUS + 3, ParticleTypes.REVERSE_PORTAL, 24);
			for (ServerPlayer player : present()) {
				Vec3 toward = mid.subtract(player.position());
				double distance = Math.hypot(toward.x, toward.z);
				if (distance <= SHELL_RADIUS && Math.abs(player.getY() - mid.y - 2) <= 3.5) {
					if (Damage.deal(player, boss(), Hit.mob(damage(touch)).knockback(0))) {
						Damage.knockback(player, mid, Kit.blocks(6));
					}
				} else if (distance > SHELL_RADIUS) {
					Vec3 push = Kit.flat(toward).scale(HORIZON_PULL);
					player.setDeltaMovement(push.x, player.getDeltaMovement().y, push.z);
					player.needsSync = true;
				}
			}
		}

		private void closeHorizon(boolean broken) {
			horizon = false;
			immune = false;
			if (hole != null) {
				hole.stop();
			}
			for (Prop anchor : anchors) {
				if (anchor.standing()) {
					anchor.remove();
				}
			}
			Shockwave.ring(level, centre, 8, Shockwave.Options.DEFAULT);
			Sfx.play(level, centre, SoundEvents.ENDERMAN_DEATH, 2f, 0.5f);
			for (ServerPlayer player : present()) {
				Txt.actionBar(player, broken ? "&aThe anchors break and the tunnel shuts." : "&7The tunnel shuts on its own.");
			}
		}
	}
}
