package com.civilcraft.slayer.family;

import com.civilcraft.core.Ids;
import com.civilcraft.core.Tasks;
import com.civilcraft.core.text.Txt;
import com.civilcraft.mobs.Family;
import com.civilcraft.mobs.Loot;
import com.civilcraft.mobs.MobType;
import com.civilcraft.mobs.Mobs;
import com.civilcraft.mobs.boss.BossFight;
import com.civilcraft.mobs.boss.Move;
import com.civilcraft.mobs.boss.Moves;
import com.civilcraft.slayer.Body;
import com.civilcraft.slayer.Gear;
import com.civilcraft.slayer.Kit;
import com.civilcraft.slayer.MoveSpec;
import com.civilcraft.slayer.SlayerFamily;
import com.civilcraft.slayer.SlayerFight;
import com.civilcraft.slayer.SlayerTier;
import com.civilcraft.slayer.Slayers;
import com.civilcraft.stats.Vitals;
import com.civilcraft.stats.damage.Damage;
import com.civilcraft.stats.damage.DamageEvents;
import com.civilcraft.stats.damage.Hit;
import com.civilcraft.vfx.Clickable;
import com.civilcraft.vfx.DamageNumbers;
import com.civilcraft.vfx.Displays;
import com.civilcraft.vfx.Meteor;
import com.civilcraft.vfx.Scene;
import com.civilcraft.vfx.SceneVfx;
import com.civilcraft.vfx.Sfx;
import com.civilcraft.vfx.Shockwave;
import com.civilcraft.vfx.Telegraph;
import com.civilcraft.vfx.Tether;
import com.civilcraft.vfx.Xf;
import eu.pb4.polymer.virtualentity.api.elements.BlockDisplayElement;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.BossEvent;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

/** The Spider slayer: The Broodweaver, a bloated spider hauling an egg-sac abdomen. */
public final class SpiderSlayer {
	static final MoveSpec VOLLEY = new MoveSpec("Web Volley", 16, 25, 9);
	static final MoveSpec POUNCE = new MoveSpec("Pounce", 20, 40, 11);
	static final MoveSpec HATCH = new MoveSpec("Brood Hatch", 40, 0, 30);
	static final MoveSpec SNARE = new MoveSpec("Silk Snare", 20, 15, 16);
	static final MoveSpec NOVA = new MoveSpec("Venom Nova", 16, 35, 15);
	static final MoveSpec CANOPY = new MoveSpec("Canopy Rain", 20, 20, 0);
	static final MoveSpec MOTHER = new MoveSpec("Brood Mother", 20, 0, 0);

	private static final int VENOM = 0x7FD14A;
	private static final int SILK = 0xE8E8E8;
	private static final BlockState WOOL = Blocks.WOOL.white().defaultBlockState();
	private static final double SAC_RING = 6;
	private static final double MOTHER_RING = 13;
	private static final int HATCH_SAC_HITS = 2;
	private static final int MOTHER_SAC_HITS = 3;
	private static final int SPIDERLING_CAP = 8;
	private static final int MOTHER_SPAWN_TICKS = 160;
	private static final int ROOT_TICKS = 20;
	/** Venom is a few true-damage ticks of a small share of max HP, so a poisoned hit costs a bounded extra and never stacks. */
	private static final double VENOM_SHARE = 0.01;
	private static final int BASIC_VENOM_TICKS = 2;
	private static final int NOVA_VENOM_TICKS = 3;
	private static final int VENOM_GAP_TICKS = 20;
	private static final int VENOM_IMMUNE_TICKS = 80;
	private static final double NOVA_LIFT = 0.2;
	private static final Map<UUID, Long> VENOMED = new HashMap<>();
	private static final double NOVA_SPEED = 0.4;
	private static final int NOVA_TICKS = 42;
	private static final int RAIN_WAVES = 3;
	private static final int RAIN_DROPS = 6;
	private static final int RAIN_GAP_TICKS = 30;
	private static final int DROP_TICKS = 20;

	static final MobType T1_BOSS = MobType.define("broodweaver", EntityTypes.SPIDER)
		.name("The Broodweaver").level(20).hp(10_000).damage(Gear.G1.raw(11)).defense(5).scale(3.0);

	static final MobType T2_BOSS = MobType.define("broodweaver_ii", EntityTypes.SPIDER)
		.name("The Broodweaver II").level(40).hp(38_000).damage(Gear.G2.raw(11)).defense(15).scale(3.0);

	// Spiders calm down in daylight and drop their target; the hook picks it back up.
	static final MobType T1_SPIDERLING = MobType.define("brood_spiderling", EntityTypes.CAVE_SPIDER)
		.name("Brood Spiderling").level(20).hp(150).damage(Gear.G1.raw(4)).scale(1.5).every(20, Kit::hunt);

	static final MobType T2_SPIDERLING = MobType.define("brood_spiderling_ii", EntityTypes.CAVE_SPIDER)
		.name("Brood Spiderling II").level(40).hp(600).damage(Gear.G2.raw(4)).scale(1.5).every(20, Kit::hunt);

	static final Loot T1_LOOT = Loot.of(
		Loot.drop("brood_silk", 8, 16, 1),
		Loot.drop("enchanted_string", 1, 2, 1),
		Loot.scaled("venom_gland", 1, 1, 0.35),
		Loot.rare("brood_core", 0.04));

	static final Loot T2_LOOT = Loot.of(
		Loot.drop("brood_silk", 24, 40, 1),
		Loot.drop("venom_gland", 2, 3, 1),
		Loot.scaled("brood_core", 1, 1, 0.30),
		Loot.rare("weaver_heartstone", 0.03),
		Loot.rare(Slayers.book("hunters_tally", 5), 0.02),
		Loot.rare("pet_bramble_mantis", 0.01));

	static final SlayerTier T1 = new SlayerTier(1, Gear.G1, 2_000, 80, 25, 500, T1_BOSS, T1_LOOT, Broodweaver::new);
	static final SlayerTier T2 = new SlayerTier(2, Gear.G2, 15_000, 120, 150, 4_000, T2_BOSS, T2_LOOT, Broodweaver::new);

	private SpiderSlayer() {
	}

	static void register() {
		Slayers.register(SlayerFamily.of(Family.SPIDER, "Spider")
			.boss("The Broodweaver")
			.colour(0x8A4FD0, BossEvent.BossBarColor.PURPLE)
			.icon(Items.SPIDER_EYE)
			.combat(5)
			.common("brood_silk")
			.tiers(T1, T2));
		// Cave spiders poison on contact, whatever the difficulty.
		DamageEvents.AFTER_HIT.register((victim, attacker, amount, crit, kind) -> {
			if (attacker instanceof Mob mob && victim instanceof ServerPlayer && isSpiderling(mob)) {
				// The cave spider body still adds vanilla poison, which costs 5% of max HP a tick; venom replaces it.
				Tasks.later(1, () -> victim.removeEffect(MobEffects.POISON));
				venom(victim, BASIC_VENOM_TICKS);
			}
		});
	}

	/** Starts venom on {@code victim} unless it is already running; each tick goes through the damage pipeline as true damage. */
	private static void venom(LivingEntity victim, int ticks) {
		long now = Tasks.tick();
		if (VENOMED.getOrDefault(victim.getUUID(), 0L) > now) {
			return;
		}
		// Entries that have run out go now, so the map holds only what is still poisoned or immune.
		VENOMED.values().removeIf(until -> until <= now);
		VENOMED.put(victim.getUUID(), now + ticks * VENOM_GAP_TICKS + VENOM_IMMUNE_TICKS);
		for (int i = 1; i <= ticks; i++) {
			Tasks.later(i * VENOM_GAP_TICKS, () -> {
				if (victim.isAlive()) {
					Damage.deal(victim, null, Hit.trueDamage(Vitals.maxHp(victim) * VENOM_SHARE).knockback(0).style(DamageNumbers.Style.POISON));
				}
			});
		}
	}

	static List<MoveSpec> specs(int tier) {
		return tier == 1 ? List.of(VOLLEY, POUNCE, HATCH, SNARE, CANOPY) : List.of(VOLLEY, POUNCE, HATCH, SNARE, CANOPY, NOVA, MOTHER);
	}

	private static boolean isSpiderling(Mob mob) {
		var profile = Mobs.storedProfile(mob);
		return profile != null && (T1_SPIDERLING.id().equals(profile.typeId()) || T2_SPIDERLING.id().equals(profile.typeId()));
	}

	/** An egg sac on the ground: it can be broken with a few hits, and tells its owner when it is. */
	private static final class Sac {
		private final ServerLevel level;
		private final Scene scene;
		private final BlockDisplayElement body;
		private final Vec3 spot;
		private final int needed;
		private final Runnable onBroken;
		private int hits;
		private boolean standing = true;

		Sac(ServerLevel level, Vec3 spot, int needed, boolean glowing, Runnable onBroken) {
			this.level = level;
			this.spot = spot;
			this.needed = needed;
			this.onBroken = onBroken;
			this.scene = Scene.at(level, spot).budget(SceneVfx.Kind.ESSENTIAL, 3);
			float turn = level.getRandom().nextFloat() * 360;
			this.body = scene.add(glowing ? Displays.glow(Displays.fullBright(Displays.block(WOOL, small(turn))), 0xFFFFFF) : Displays.block(WOOL, small(turn)));
			scene.add(Displays.block(WOOL, Xf.at(0.4, 1.0, 0.25).scale(0.8f).centered()));
			Clickable.attach(scene, 1.5f, 1.9f, (player, attack) -> {
				if (attack && standing) {
					hit();
				}
			});
			scene.start();
		}

		private static Xf small(float turn) {
			return Xf.at(0, 0, 0).rotY(turn).scale(0.2f).pivot(0.5f, 0, 0.5f);
		}

		/** Swells out of the ground over {@code ticks}. */
		void grow(int ticks) {
			scene.at(1, () -> scene.tween(body, Xf.at(0, 0, 0).scale(1.5f, 1.9f, 1.5f).pivot(0.5f, 0, 0.5f), ticks));
		}

		boolean standing() {
			return standing;
		}

		Vec3 spot() {
			return spot;
		}

		private void hit() {
			hits++;
			Sfx.play(level, spot, SoundEvents.WOOL.hitSound().orElseThrow().value(), 1.5f, 0.8f);
			level.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, WOOL), spot.x, spot.y + 1, spot.z, 8, 0.4, 0.5, 0.4, 0.05);
			if (hits >= needed) {
				remove();
				Sfx.play(level, spot, SoundEvents.SLIME_SQUISH, 1.5f, 0.7f);
				level.sendParticles(ParticleTypes.ITEM_SLIME, spot.x, spot.y + 1, spot.z, 20, 0.5, 0.5, 0.5, 0.1);
				onBroken.run();
			}
		}

		void remove() {
			standing = false;
			scene.stop();
		}
	}

	static final class Broodweaver extends SlayerFight {
		private final MobType spiderling;
		private final List<Sac> motherSacs = new ArrayList<>();
		private boolean motherUp;

		Broodweaver(SlayerTier tier, ServerLevel level, Vec3 centre) {
			super(tier, level, centre);
			boolean second = tier.number() >= 2;
			spiderling = second ? T2_SPIDERLING : T1_SPIDERLING;
			basicAttack(pct(11), 1.5);

			use(VOLLEY, raw -> webVolley(raw));
			use(POUNCE, raw -> Moves.leap(POUNCE.name(), 3, raw).range(4, 22));
			use(HATCH, raw -> broodHatch());
			use(SNARE, raw -> Moves.tether(SNARE.name(), 20, raw, 1.6, Tether.Options.cord(SILK)));
			Move canopy = build(CANOPY, this::canopyRain);
			phase(0.5, () -> castNext(canopy));
			if (second) {
				use(NOVA, raw -> venomNova(raw));
				Move mother = build(MOTHER, raw -> broodMother());
				phase(0.25, () -> castNext(mother));
			}
		}

		@Override
		protected void dress() {
			Body body = Body.on(boss())
				.block(WOOL, 0, 2.1, -2.3, 2.8f, 2.4f, 3.2f)
				.block(WOOL, 1.2, 2.9, -3.1, 1.2f, 1.3f, 1.3f)
				.block(WOOL, -1.2, 2.6, -3.4, 1.0f, 1.1f, 1.1f)
				.block(WOOL, 0.1, 3.4, -1.7, 1.1f, 1.0f, 1.1f);
			if (tier().number() >= 2) {
				body.block(Blocks.COBWEB.defaultBlockState(), 0, 3.0, -2.6, 3.2f, 2.6f, 3.2f);
			}
			body.start();
			onCleanup(body::stop);
		}

		@Override
		protected double damageTakenScale() {
			return motherUp && motherSacs.stream().anyMatch(Sac::standing) ? 0.5 : 1;
		}

		@Override
		protected void onBasicHit(LivingEntity target) {
			venom(target, BASIC_VENOM_TICKS);
		}

		/** Three webs fly out and land around the target's feet; anyone caught is stuck for a second. */
		private Move webVolley(double raw) {
			return Move.of(VOLLEY.name(), (fight, target, windup) -> {
				ServerLevel level = fight.level();
				Vec3 mouth = fight.boss().position().add(0, fight.boss().getBbHeight() * 0.6, 0);
				fight.cue(SoundEvents.SPIDER_AMBIENT, 0.6f);
				for (int i = 0; i < 3; i++) {
					double angle = level.getRandom().nextDouble() * Math.PI * 2;
					double reach = i == 0 ? 0 : 2.5 + level.getRandom().nextDouble();
					Vec3 spot = Kit.ground(level, target.getX() + Math.cos(angle) * reach, target.getZ() + Math.sin(angle) * reach, target.getY());
					Telegraph marker = Telegraph.circle(level, spot, 2, windup, SILK);
					flyingWeb(level, mouth, spot.add(0, 0.4, 0), windup);
					fight.mark(marker, () -> {
						for (ServerPlayer player : fight.hit(marker, raw, 0, spot)) {
							Kit.root(player, ROOT_TICKS);
							cobweb(level, player.position());
						}
					});
				}
			});
		}

		private static void flyingWeb(ServerLevel level, Vec3 from, Vec3 to, int ticks) {
			Scene scene = Scene.at(level, from).budget(SceneVfx.Kind.COSMETIC, 1);
			BlockDisplayElement web = scene.add(Displays.block(WOOL, Xf.identity().scale(0.5f).centered()));
			scene.at(1, () -> scene.tween(web, Xf.at(to.subtract(from)).scale(0.5f).centered(), ticks - 1));
			scene.lifetime(ticks).start();
		}

		private static void cobweb(ServerLevel level, Vec3 at) {
			Scene scene = Scene.at(level, at).budget(SceneVfx.Kind.COSMETIC, 1);
			scene.add(Displays.block(Blocks.COBWEB.defaultBlockState(), Xf.at(0, 0, 0).scale(1.4f, 1.4f, 1.4f).pivot(0.5f, 0, 0.5f)));
			scene.lifetime(ROOT_TICKS).start();
			Sfx.play(level, at, SoundEvents.COBWEB.placeSound().orElseThrow().value(), 1.5f, 1f);
		}

		/** Three egg sacs swell around the arena; any left standing when they finish burst into cave spiders. */
		private Move broodHatch() {
			return Move.of(HATCH.name(), (fight, target, windup) -> {
				ServerLevel level = fight.level();
				fight.cue(SoundEvents.SPIDER_AMBIENT, 0.4f);
				double start = level.getRandom().nextDouble() * Math.PI * 2;
				for (int i = 0; i < 3; i++) {
					double angle = start + i * Math.PI * 2 / 3;
					Vec3 spot = Kit.ground(level, centre.x + Math.cos(angle) * SAC_RING, centre.z + Math.sin(angle) * SAC_RING, centre.y);
					Telegraph[] marker = new Telegraph[1];
					Sac sac = new Sac(level, spot, HATCH_SAC_HITS, false, () -> marker[0].cancel());
					sac.grow(windup);
					fight.onCleanup(sac::remove);
					marker[0] = fight.mark(Telegraph.circle(level, spot, 1.6, windup, SILK), () -> {
						if (sac.standing()) {
							sac.remove();
							hatch(level, spot, fight);
						}
					});
				}
			});
		}

		private void hatch(ServerLevel level, Vec3 spot, BossFight fight) {
			Sfx.play(level, spot, SoundEvents.SLIME_SQUISH, 2f, 0.6f);
			level.sendParticles(ParticleTypes.ITEM_SLIME, spot.x, spot.y + 1, spot.z, 30, 0.6, 0.6, 0.6, 0.1);
			for (int i = 0; i < 2 && Mobs.ownedBy(fight.owner()).size() - 1 < SPIDERLING_CAP; i++) {
				spawnSpiderling(level, spot.add(level.getRandom().nextDouble() * 1.6 - 0.8, 0, level.getRandom().nextDouble() * 1.6 - 0.8), fight);
			}
		}

		private void spawnSpiderling(ServerLevel level, Vec3 at, BossFight fight) {
			Mob mob = Mobs.spawn(spiderling, level, at, fight.owner());
			ServerPlayer victim = Kit.nearest(fight.present(), at);
			if (victim != null) {
				mob.setTarget(victim);
			}
		}

		/** Leaps to the arena edge, rains venom around the target in three waves, and leaps back. */
		private Move canopyRain(double raw) {
			return Move.of(CANOPY.name(), (fight, target, windup) -> {
				ServerLevel level = fight.level();
				Mob boss = fight.boss();
				double angle = level.getRandom().nextDouble() * Math.PI * 2;
				Vec3 edge = Kit.ground(level, centre.x + Math.cos(angle) * (SlayerFight.ARENA_RADIUS - 3), centre.z + Math.sin(angle) * (SlayerFight.ARENA_RADIUS - 3), centre.y);
				fight.cue(SoundEvents.RAVAGER_ROAR, 0.8f);
				landing(fight, boss.position(), edge, windup, 0);
				int rainStart = windup + 10;
				for (int wave = 0; wave < RAIN_WAVES; wave++) {
					fight.after(rainStart + wave * RAIN_GAP_TICKS, () -> venomDrops(fight, raw));
				}
				int back = rainStart + RAIN_WAVES * RAIN_GAP_TICKS;
				fight.after(back, () -> landing(fight, boss.position(), centre, 20, 0));
			}).recovery(7);
		}

		/** A harmless landing circle and an arc through the air for the boss, {@code delay} ticks from now. */
		private static void landing(BossFight fight, Vec3 from, Vec3 to, int ticks, int delay) {
			ServerLevel level = fight.level();
			Mob boss = fight.boss();
			fight.mark(Telegraph.circle(level, to, 3, ticks, Kit.PURPLE), () -> {
			});
			Sfx.play(level, to, SoundEvents.ENDERMAN_TELEPORT, 1.2f, 0.5f);
			int flight = Math.min(12, ticks - 4);
			double height = 4 + from.distanceTo(to) * 0.25;
			for (int i = 1; i <= flight; i++) {
				double t = (double) i / flight;
				Vec3 point = from.lerp(to, t).add(0, height * 4 * t * (1 - t), 0);
				fight.after(delay + ticks - flight + i, () -> boss.teleportTo(point.x, point.y, point.z));
			}
		}

		private void venomDrops(BossFight fight, double raw) {
			ServerLevel level = fight.level();
			ServerPlayer victim = Kit.nearest(fight.present(), fight.boss().position());
			if (victim == null) {
				return;
			}
			fight.cue(SoundEvents.SPIDER_AMBIENT, 1.2f);
			for (int i = 0; i < RAIN_DROPS; i++) {
				double angle = level.getRandom().nextDouble() * Math.PI * 2;
				double reach = Math.sqrt(level.getRandom().nextDouble()) * 4.5;
				Vec3 spot = Kit.ground(level, victim.getX() + Math.cos(angle) * reach, victim.getZ() + Math.sin(angle) * reach, victim.getY());
				Telegraph marker = Telegraph.circle(level, spot, 1.5, DROP_TICKS, VENOM);
				Meteor.Options fall = new Meteor.Options(DROP_TICKS - 3, 14, 2, 0.9f, Blocks.SLIME_BLOCK.defaultBlockState(), VENOM);
				fight.after(1, () -> Meteor.fall(level, spot, fall, () -> {
				}));
				fight.mark(marker, () -> fight.hit(marker, raw, 0.3, spot));
			}
		}

		/** A ring wave rolls out from the boss at 8 blocks a second; it is a block high, so a jump clears it. */
		private Move venomNova(double raw) {
			return Move.of(NOVA.name(), (fight, target, windup) -> {
				ServerLevel level = fight.level();
				Mob boss = fight.boss();
				Vec3 at = boss.position();
				fight.cue(SoundEvents.WARDEN_SONIC_CHARGE, 0.8f);
				fight.mark(Telegraph.circle(level, at, 3, windup, VENOM), () -> {
					Set<UUID> struck = new HashSet<>();
					for (int t = 1; t <= NOVA_TICKS; t++) {
						double radius = NOVA_SPEED * t;
						fight.after(t, () -> {
							Sfx.circle(level, at.add(0, 0.4, 0), radius, ParticleTypes.ITEM_SLIME, (int) (radius * 5) + 8);
							for (ServerPlayer player : fight.present()) {
								double distance = Math.hypot(player.getX() - at.x, player.getZ() - at.z);
								// Judged once, as the wave overtakes the player: a jump that is up at that tick clears it, a window of about ten ticks.
								boolean grounded = !level.noCollision(player, player.getBoundingBox().move(0, -NOVA_LIFT, 0));
								if (distance <= radius && struck.add(player.getUUID()) && grounded
									&& Damage.deal(player, boss, Hit.mob(fight.damage(raw)).knockback(0))) {
									venom(player, NOVA_VENOM_TICKS);
								}
							}
						});
					}
					for (int ring = 1; ring <= 4; ring++) {
						double radius = 4.0 * ring;
						fight.after((int) (radius / NOVA_SPEED), () -> Shockwave.ring(level, at, radius, new Shockwave.Options(1, 0.35, 3, 1.2)));
					}
					Sfx.play(level, at, SoundEvents.WARDEN_SONIC_BOOM, 2f, 0.7f);
				});
			}).recovery(2.4);
		}

		/** Three sacs glow at the arena edge: the boss is rooted and takes half damage until all are broken. */
		private Move broodMother() {
			return Move.of(MOTHER.name(), (fight, target, windup) -> {
				ServerLevel level = fight.level();
				fight.cue(SoundEvents.RAVAGER_ROAR, 0.6f);
				double start = level.getRandom().nextDouble() * Math.PI * 2;
				for (int i = 0; i < 3; i++) {
					double angle = start + i * Math.PI * 2 / 3;
					Vec3 spot = Kit.ground(level, centre.x + Math.cos(angle) * MOTHER_RING, centre.z + Math.sin(angle) * MOTHER_RING, centre.y);
					Sac sac = new Sac(level, spot, MOTHER_SAC_HITS, true, this::motherSacBroken);
					sac.grow(windup);
					motherSacs.add(sac);
					fight.onCleanup(sac::remove);
				}
				fight.after(windup, () -> {
					motherUp = true;
					rootBoss(true);
					for (ServerPlayer player : fight.present()) {
						Txt.actionBar(player, "&dBreak the three glowing egg sacs.");
					}
					fight.after(MOTHER_SPAWN_TICKS, this::motherBrood);
				});
			}).recovery(1);
		}

		private void motherBrood() {
			if (!motherUp) {
				return;
			}
			for (Sac sac : motherSacs) {
				if (sac.standing() && Mobs.ownedBy(owner()).size() - 1 < SPIDERLING_CAP) {
					spawnSpiderling(level, sac.spot(), this);
				}
			}
			after(MOTHER_SPAWN_TICKS, this::motherBrood);
		}

		private void motherSacBroken() {
			if (motherSacs.stream().anyMatch(Sac::standing)) {
				return;
			}
			motherUp = false;
			rootBoss(false);
			Sfx.play(level, boss().position(), SoundEvents.RAVAGER_STUNNED, 2f, 0.8f);
			for (ServerPlayer player : present()) {
				Txt.actionBar(player, "&aThe Broodweaver is open to hits.");
			}
		}

		private void rootBoss(boolean rooted) {
			AttributeInstance speed = boss().getAttribute(Attributes.MOVEMENT_SPEED);
			if (speed == null) {
				return;
			}
			if (rooted) {
				speed.addOrReplacePermanentModifier(new AttributeModifier(Ids.of("brood_mother_root"), -1, AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL));
			} else {
				speed.removeModifier(Ids.of("brood_mother_root"));
			}
		}
	}
}
