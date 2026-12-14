package com.civilcraft.slayer.understudy;

import com.civilcraft.core.Tasks;
import com.civilcraft.core.config.Config;
import com.civilcraft.core.text.Txt;
import com.civilcraft.economy.Coins;
import com.civilcraft.economy.Reason;
import com.civilcraft.items.content.UnderstudyItems;
import com.civilcraft.mobs.Family;
import com.civilcraft.mobs.boss.BossFight;
import com.civilcraft.mobs.boss.Move;
import com.civilcraft.mobs.boss.Moves;
import com.civilcraft.skills.Skill;
import com.civilcraft.skills.Skills;
import com.civilcraft.skills.XpTable;
import com.civilcraft.slayer.Gear;
import com.civilcraft.slayer.Kit;
import com.civilcraft.slayer.MoveSpec;
import com.civilcraft.stats.Vitals;
import com.civilcraft.stats.damage.Damage;
import com.civilcraft.stats.damage.DamageEvents;
import com.civilcraft.stats.damage.Hit;
import com.civilcraft.stats.damage.Strike;
import com.civilcraft.vfx.Arena;
import com.civilcraft.vfx.Displays;
import com.civilcraft.vfx.Telegraph;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.function.Function;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/**
 * The Understudy fight. {@link Lessons} and {@link Traits} decide what it has learned; this class feeds them the hits and the
 * summoner's habits, applies what they say and casts the moves. Everything it shows goes through {@link UnderstudyFx}.
 */
final class UnderstudyFight extends BossFight {
	static final double ARENA_RADIUS = 20;

	static final MoveSpec FILING = new MoveSpec("Filing Slam", 26, 60, 9);
	static final MoveSpec TAGS = new MoveSpec("Tag Volley", 24, 45, 10);
	static final MoveSpec CALIBRATION = new MoveSpec("Calibration Ring", 28, 50, 14);
	static final MoveSpec CROSS = new MoveSpec("Cross-Reference", 30, 50, 13);
	static final MoveSpec MEASURE = new MoveSpec("Measure Up", 22, 55, 12);
	static final MoveSpec PLAYBACK = new MoveSpec("Playback", 30, 40, 20);
	static final MoveSpec DRAWERS = new MoveSpec("Drawer Drop", 30, 55, 16);
	static final MoveSpec INK = new MoveSpec("Ink Spill", 30, 28, 18);
	static final MoveSpec LAST_FITTING = new MoveSpec("Last Fitting", 36, 90, 20);
	static final MoveSpec LUNGE = new MoveSpec("Long Reach Lunge", 20, 65, 15);
	static final MoveSpec PULL_DOWN = new MoveSpec("Pull-Down Slam", 28, 70, 14);

	private static final int BASIC_PERCENT = 18;
	private static final double PER_EXTRA_PLAYER = 0.5;
	private static final double ENRAGE_SHARE = 0.8;
	private static final double HELPER_XP_SHARE = 0.25;
	private static final double MIN_HELPER_SHARE = 0.01;
	private static final double REWARD_COINS_SHARE = 0.15;
	private static final int LAMP_LUNGE = 4;
	private static final int LAMP_SLAM = 5;
	private static final int LAMP_WOUND = 6;
	private static final int LAMP_TRUE = 7;

	private final Lessons lessons = new Lessons();
	private final Traits traits = new Traits();
	private final UUID hunter;
	private final boolean paid;
	private final Map<UUID, Float> lastHealth = new HashMap<>();
	private final Map<Move, Double> reach = new HashMap<>();
	private UnderstudyFx fx;
	private Move seen;
	private boolean defeated;
	private int ticks;
	private int woundUntil;
	private int awayTicks;
	private double lastRaw;

	UnderstudyFight(ServerLevel level, Vec3 centre, UUID hunter, boolean paid) {
		super(Understudy.BOSS, level, centre, ARENA_RADIUS);
		this.hunter = hunter;
		this.paid = paid;
		emerge(60);
		arenaLingers(60);
		arenaStyle(this::runes);
		basicAttack(pct(BASIC_PERCENT), 1.8);
		enrageAfter(Config.get().understudyTimeLimitSeconds * ENRAGE_SHARE);

		reach(add(FILING, raw -> Moves.slam(FILING.name(), 6.5, raw).range(0, 8)), 6.5);
		add(TAGS, this::tagVolley);
		reach(add(CALIBRATION, raw -> Moves.nova(CALIBRATION.name(), 3, 10, raw).range(0, 14)), 10);
		add(CROSS, this::crossReference);
		reach(add(MEASURE, raw -> Moves.charge(MEASURE.name(), 14, 3, raw, Kit.blocks(6), 1.5).range(4, 14)), -1);
		add(PLAYBACK, this::playback).weight(2).when(fight -> Understudy.lastCast(hunter) != null);
		reach(add(LUNGE, raw -> Moves.charge(LUNGE.name(), 26, 3, raw, Kit.blocks(6), 1).range(10, 26)).weight(2).when(fight -> traits.lunge()), -2);
		add(PULL_DOWN, this::pullDown).weight(2).when(fight -> traits.slam());

		add(DRAWERS, raw -> Moves.barrage(DRAWERS.name(), 4, 2.8, raw)).fromPhase(2);
		add(INK, raw -> Moves.pool(INK.name(), 4.5, 6, raw)).fromPhase(3);
		Move fitting = reach(add(LAST_FITTING, raw -> Moves.nova(LAST_FITTING.name(), 5, 15, raw)).fromPhase(4), 15);
		phase(0.75, () -> bar("&8It has seen enough of that."));
		phase(0.5, () -> bar("&8It has begun to copy your timing."));
		phase(0.25, () -> {
			bar("&8The gantry drops to the floor.");
			castNext(fitting);
		});
	}

	/** Hooks that every Understudy fight shares. Registered once. */
	static void listen() {
		DamageEvents.BEFORE_HIT.register(strike -> {
			if (BossFight.of(strike.victim()) instanceof UnderstudyFight fight) {
				fight.shield(strike);
			} else if (strike.attacker() != null && strike.kind() == Hit.Kind.MOB && BossFight.of(strike.attacker()) instanceof UnderstudyFight fight
				&& strike.victim().getUUID().equals(fight.hunter)) {
				fight.lastRaw = strike.base();
			}
		});
		DamageEvents.AFTER_HIT.register((victim, attacker, amount, crit, kind) -> {
			if (BossFight.of(victim) instanceof UnderstudyFight fight) {
				fight.studied(kind, amount, attacker);
			} else if (victim instanceof ServerPlayer player && attacker != null && kind == Hit.Kind.MOB
				&& BossFight.of(attacker) instanceof UnderstudyFight fight && player.getUUID().equals(fight.hunter)) {
				fight.struck(player, amount);
			}
		});
	}

	private double pct(double percent) {
		return Gear.G4.raw(percent);
	}

	/** Remembers what a ready-made move does after its wind-up: a positive radius is a ground blow, -1 a dash and -2 a lunge. */
	private Move reach(Move move, double radius) {
		reach.put(move, radius);
		return move;
	}

	private Move add(MoveSpec spec, Function<Double, Move> make) {
		Move move = spec.tune(make.apply(spec.raw(Gear.G4)));
		move(move);
		return move;
	}

	@Override
	protected void onStart() {
		Mob body = boss();
		body.setSilent(true);
		body.setCanPickUpLoot(false);
		// Effects, not the plain flag: vanilla clears that, and a zombie would burn in daylight.
		body.addEffect(new MobEffectInstance(MobEffects.INVISIBILITY, MobEffectInstance.INFINITE_DURATION, 0, false, false, false));
		body.addEffect(new MobEffectInstance(MobEffects.FIRE_RESISTANCE, MobEffectInstance.INFINITE_DURATION, 0, false, false, false));
		fx = new UnderstudyFx(body);
		fx.start();
		onCleanup(() -> {
			if (!defeated) {
				fx.despawn();
			}
			fx.stop();
		});
		after(Config.get().understudyTimeLimitSeconds * 20, () -> stop("&7The Understudy has finished its study. It is gone."));
	}

	@Override
	protected void onTick() {
		ticks++;
		showCast();
		Lessons.Kind done = lessons.tick();
		if (done != null) {
			learned(done);
		}
		ServerPlayer owner = summoner();
		if (owner != null && owner.isAlive()) {
			watch(owner);
		}
		if (ticks % 20 == 0) {
			boolean away = owner == null || Math.hypot(owner.getX() - centre.x, owner.getZ() - centre.z) > Config.get().slayerAwayBlocks;
			awayTicks = away ? awayTicks + 20 : 0;
			if (awayTicks >= Config.get().slayerAwaySeconds * 20) {
				stop("&7The summoner left. The Understudy is gone.");
			}
		}
	}

	@Override
	protected double healthScale(int participants) {
		return 1 + PER_EXTRA_PLAYER * (participants - 1);
	}

	@Override
	protected double cadenceScale(int participants) {
		return phase() >= 4 ? 0.8 : 1;
	}

	/** Loot is rolled for the summoner alone. */
	@Override
	protected void distributeLoot(Map<UUID, Double> shares, Vec3 at) {
		ServerPlayer owner = summoner();
		if (owner != null && owner.level() == level) {
			UnderstudyItems.LOOT.dropFor(owner, level, at, 1, 1);
		}
	}

	/** Plays the wind-up and the aftermath of a move the moment the base class starts it. */
	private void showCast() {
		Move move = casting();
		if (move == seen) {
			return;
		}
		seen = move;
		if (move == null || fx == null) {
			return;
		}
		int windup = move.windupTicks();
		fx.gather(windup);
		Double radius = reach.get(move);
		if (radius == null) {
			return;
		}
		if (radius > 0) {
			Vec3 at = boss().position();
			after(windup, () -> fx.strike(at, radius, UnderstudyFx.BRASS));
		} else {
			after(windup, () -> {
				if (radius == -2) {
					fx.lunge(14);
				} else {
					fx.dash(10, UnderstudyFx.BRASS);
				}
			});
		}
	}

	@Override
	protected void onDefeat() {
		defeated = true;
		fx.death();
		ServerPlayer owner = summoner();
		if (!paid || owner == null || owner.level() != level) {
			return;
		}
		Understudy.mark(hunter);
		long coins = Math.round(Config.get().understudyPrice * REWARD_COINS_SHARE);
		double xp = XpTable.slayerBoss(Family.WARDEN, 2) * 3;
		Coins.give(hunter, coins, Reason.SLAYER_REWARD, Understudy.NAME);
		Skills.addXp(owner, Skill.COMBAT, xp);
		Txt.send(owner, "&6The Understudy is recontained. It is now on your file.");
		Txt.send(owner, "&7+" + Txt.num(Math.round(xp)) + " Combat XP, +" + Txt.num(coins) + " coins");
		for (Map.Entry<UUID, Double> share : Damage.shares(boss()).entrySet()) {
			ServerPlayer helper = level.getServer().getPlayerList().getPlayer(share.getKey());
			if (helper != null && !share.getKey().equals(hunter) && share.getValue() >= MIN_HELPER_SHARE) {
				Skills.addXp(helper, Skill.COMBAT, xp * HELPER_XP_SHARE);
			}
		}
	}

	// What it learns from damage.

	private void shield(Strike strike) {
		if (strike.kind() != Hit.Kind.ENVIRONMENT) {
			strike.multiply(1 - lessons.resistance(Lessons.Kind.of(strike.kind())));
		}
	}

	private void studied(Hit.Kind kind, double amount, @Nullable Entity attacker) {
		if (!(attacker instanceof ServerPlayer)) {
			return;
		}
		Lessons.Kind studied = Lessons.Kind.of(kind);
		switch (lessons.dealt(studied, amount, Vitals.maxHp(boss()))) {
			case STARTED -> {
				fx.sweep(Lessons.RESCAN_TICKS, UnderstudyFx.colour(studied));
				bar("&7It is studying your " + studied.label() + " damage.");
			}
			case BROKEN -> {
				fx.abort();
				bar("&aYou broke the Rescan.");
			}
			case NONE -> {
			}
		}
	}

	private void learned(Lessons.Kind kind) {
		int rank = lessons.rank(kind);
		Damage.heal(boss(), Lessons.HEAL_SHARE * Vitals.maxHp(boss()));
		fx.learned(UnderstudyFx.colour(kind), kind.ordinal(), rank);
		fx.lamp(kind.ordinal(), rank);
		say("&7The Understudy learned your " + kind.label() + " damage. It takes " + Math.round((1 - lessons.resistance(kind)) * 100) + "% of it now.");
	}

	// What it learns about the summoner.

	private void watch(ServerPlayer owner) {
		if (traits.distance(owner.distanceTo(boss()))) {
			fx.lamp(LAMP_LUNGE, 1);
			say("&7The Understudy saw you keep your distance. It learned to lunge.");
		}
		if (traits.feet(Kit.airborne(level, owner))) {
			fx.lamp(LAMP_SLAM, 1);
			say("&7The Understudy saw you stay in the air. It learned to pull you down.");
		}
		float health = owner.getHealth();
		Float before = lastHealth.get(hunter);
		if (before != null && health > before) {
			float gained = health - before;
			if (traits.healed(ticks, gained / owner.getMaxHealth())) {
				fx.lamp(LAMP_WOUND, 1);
				say("&7The Understudy saw you heal. Its hits now wound.");
			}
			if (ticks < woundUntil) {
				owner.setHealth(before + gained * (float) (1 - Traits.WOUND_CUT));
				health = owner.getHealth();
			}
		}
		lastHealth.put(hunter, health);
	}

	private void struck(ServerPlayer player, double taken) {
		if (traits.hit(lastRaw, taken)) {
			fx.lamp(LAMP_TRUE, traits.trueRank());
			say("&7The Understudy learned to get past your Defense. Its hits add " + Math.round(traits.trueShare() * 100) + "% true damage.");
		}
		if (traits.wound()) {
			woundUntil = ticks + Traits.WOUND_TICKS;
			Txt.actionBar(player, "&cWounded. You heal less for a few seconds.");
		}
		double extra = traits.trueShare() * Vitals.maxHp(player);
		if (extra > 0) {
			// A tick later: this runs inside the hit that caused it.
			Tasks.later(1, () -> {
				if (player.isAlive() && player.level() == level) {
					Damage.deal(player, boss(), Hit.trueDamage(extra).knockback(0).ignoringIFrames());
				}
			});
		}
	}

	// Moves of its own.

	/** Five paper lanes fan out toward the target. */
	private Move tagVolley(double raw) {
		return Move.of(TAGS.name(), (fight, target, windup) -> {
			Mob body = fight.boss();
			fight.cue(SoundEvents.CHAIN.placeSound().orElseThrow().value(), 1.2f);
			fight.face(target.position());
			Kit.fan(fight, body.position(), target.position(), 5, 80, 20, 1.8, windup, UnderstudyFx.PAPER, raw, body.getBbHeight() * 0.6);
		}).range(3, 22);
	}

	/** Two lanes cross on the target's feet. */
	private Move crossReference(double raw) {
		return Move.of(CROSS.name(), (fight, target, windup) -> {
			Vec3 spot = Kit.ground(level, target.getX(), target.getZ(), target.getY());
			Vec3 along = Kit.flat(spot.subtract(fight.boss().position()));
			fight.cue(SoundEvents.CHAIN.placeSound().orElseThrow().value(), 0.8f);
			fight.face(spot);
			for (Vec3 direction : List.of(along, Kit.rotate(along, Math.PI / 2))) {
				Vec3 from = spot.subtract(direction.scale(11));
				Vec3 to = spot.add(direction.scale(11));
				Telegraph marker = Telegraph.line(level, from, to, 2.2, windup, Kit.RED);
				fight.mark(marker, () -> {
					fight.hit(marker, raw, 0.4, spot);
					fx.beam(from.add(0, 0.5, 0), to.add(0, 0.5, 0), UnderstudyFx.BRASS);
					fx.strike(spot, 3, UnderstudyFx.BRASS);
				});
			}
		}).range(0, 30);
	}

	/** The summoner's last ability comes back at them as a marked area. */
	private Move playback(double raw) {
		return Move.of(PLAYBACK.name(), (fight, target, windup) -> {
			Understudy.Cast cast = Understudy.lastCast(hunter);
			ServerPlayer owner = summoner();
			if (cast == null || owner == null) {
				return;
			}
			Vec3 at = Kit.ground(level, owner.getX(), owner.getZ(), owner.getY());
			double radius = Math.clamp(3 + cast.mana() / 30.0, 3.5, 9);
			int colour = UnderstudyFx.colour(Lessons.Kind.ABILITY);
			fight.cue(SoundEvents.ELDER_GUARDIAN_CURSE, 1.3f);
			fight.face(at);
			bar("&dPlayback: " + cast.name());
			// A slow ability comes back as a ring with a safe middle.
			Telegraph marker = cast.cooldownSeconds() >= 8
				? Telegraph.ring(level, at, radius * 0.35, radius, windup, colour)
				: Telegraph.circle(level, at, radius, windup, colour);
			fight.mark(marker, () -> {
				fight.hit(marker, raw, 0.6, at);
				fx.echo(at, radius, colour);
			});
		});
	}

	/** Hits the ground under the target and drags anyone above it down. */
	private Move pullDown(double raw) {
		return Move.of(PULL_DOWN.name(), (fight, target, windup) -> {
			Vec3 at = Kit.ground(level, target.getX(), target.getZ(), target.getY());
			fight.cue(SoundEvents.ELDER_GUARDIAN_CURSE, 0.8f);
			fight.face(at);
			Telegraph marker = Telegraph.circle(level, at, 6, windup, UnderstudyFx.traitColour(1));
			fight.mark(marker, () -> {
				fight.hit(marker, raw, 0, at);
				for (ServerPlayer player : fight.present()) {
					if (Math.hypot(player.getX() - at.x, player.getZ() - at.z) <= 8 && Kit.airborne(level, player)) {
						player.setDeltaMovement(0, -2, 0);
						player.needsSync = true;
						fx.pull(player.position());
					}
				}
				fx.slamImpact(at, 6);
			});
		}).range(0, 40);
	}

	// Helpers.

	private @Nullable ServerPlayer summoner() {
		return level.getServer().getPlayerList().getPlayer(hunter);
	}

	/** A line in chat for everyone in the fight. */
	private void say(String line) {
		for (ServerPlayer player : present()) {
			Txt.send(player, line);
		}
	}

	private void bar(String line) {
		for (ServerPlayer player : present()) {
			Txt.actionBar(player, line);
		}
	}

	private Arena.Options runes() {
		BlockPos floor = BlockPos.containing(centre).below();
		BlockState ground = level.getBlockState(floor);
		BlockState pillar = ground.isCollisionShapeFullBlock(level, floor) ? ground : Blocks.DEEPSLATE.defaultBlockState();
		return new Arena.Options(pillar, Displays.concrete(UnderstudyFx.BRASS), 6);
	}
}
