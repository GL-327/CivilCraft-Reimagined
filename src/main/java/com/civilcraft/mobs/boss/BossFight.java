package com.civilcraft.mobs.boss;

import com.civilcraft.CivilCraft;
import com.civilcraft.core.Perms;
import com.civilcraft.core.Tasks;
import com.civilcraft.core.config.Config;
import com.civilcraft.core.text.Txt;
import com.civilcraft.mobs.Loot;
import com.civilcraft.mobs.MobType;
import com.civilcraft.mobs.Mobs;
import com.civilcraft.stats.Vitals;
import com.civilcraft.stats.damage.Damage;
import com.civilcraft.stats.damage.DamageEvents;
import com.civilcraft.stats.damage.Hit;
import com.civilcraft.vfx.Arena;
import com.civilcraft.vfx.Beam;
import com.civilcraft.vfx.Sfx;
import com.civilcraft.vfx.Shockwave;
import com.civilcraft.vfx.Telegraph;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.Iterator;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.function.Supplier;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.fabricmc.fabric.api.event.Event;
import net.fabricmc.fabric.api.event.EventFactory;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.commands.Commands;
import net.minecraft.core.Holder;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerBossEvent;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.BossEvent;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.CollisionContext;
import org.jspecify.annotations.Nullable;

/**
 * A boss fight: the boss, its arena, who is taking part, a boss bar, phases, an enrage timer and the move
 * scheduler. A subclass declares its moves and phases in its constructor and the base does the rest: picking moves,
 * holding the boss still through wind-ups, basic attacks on a real cooldown, keeping the boss in its arena and
 * un-sticking it, group scaling, loot by damage share and cleaning up everything the fight spawned.
 *
 * <p>Base a boss on a mob whose melee goes through {@code Mob.doHurtTarget} (zombies, skeletons, piglins, spiders,
 * vindicators...). See {@code mobs.example.BarrowBrute} for a complete fight.
 */
public abstract class BossFight {
	@FunctionalInterface
	public interface Ended {
		void ended(BossFight fight, boolean defeated);
	}

	public static final Event<Ended> ENDED = EventFactory.createArrayBacked(Ended.class, listeners -> (fight, defeated) -> {
		for (Ended listener : listeners) {
			listener.ended(fight, defeated);
		}
	});

	private record Phase(double below, Runnable onEnter) {
	}

	private record Timer(int due, Runnable action) {
	}

	private static final List<BossFight> ACTIVE = new ArrayList<>();
	private static final int REFRESH_TICKS = 10;
	private static final int MOVE_GAP_TICKS = 20;
	private static final int ABANDON_TICKS = 60 * 20;
	private static final double ENRAGE_COOLDOWN = 0.6;
	private static final double ENRAGE_DAMAGE = 1.5;
	private static final double MIN_SHARE = 0.05;
	private static final int WARN_COLOUR = 0xB04CFF;

	protected final ServerLevel level;
	protected final Vec3 centre;
	protected final double radius;
	private final MobType type;
	private final String owner = "boss:" + UUID.randomUUID();
	private final List<Move> moves = new ArrayList<>();
	private final List<Phase> phases = new ArrayList<>();
	private final Map<Move, Integer> readyAt = new HashMap<>();
	private final Set<UUID> participants = new LinkedHashSet<>();
	private final List<ServerPlayer> present = new ArrayList<>();
	private final List<Timer> timers = new ArrayList<>();
	private final List<Timer> dueBuffer = new ArrayList<>();
	private final List<Telegraph> marks = new ArrayList<>();
	private final List<Runnable> cleanups = new ArrayList<>();
	private final ServerBossEvent bar;
	private String shown;

	private Mob boss;
	private @Nullable Arena arena;
	private Supplier<Arena.Options> arenaStyle = () -> Arena.Options.DEFAULT;
	private boolean arenaless;
	private boolean selfMoving;
	private int arenaLinger;
	private Loot loot = Loot.EMPTY;
	private double minShare = MIN_SHARE;
	private double basicDamage;
	private int basicCooldown = 30;
	private int enrageAt = -1;
	private int age;
	private int phase = 1;
	private boolean enraged;
	private boolean ended;
	private int scaledFor = 1;
	private double baseMaxHp;
	private int emergeTicks;
	private int stunUntil;
	private @Nullable Move forced;

	private @Nullable Move casting;
	private int castAge;
	private int castEnd;
	private Vec3 facing = Vec3.ZERO;
	private int nextMoveAt = 40;
	private int lastBasic = -1000;

	private int absentTicks;
	private int leashTicks;
	private int stuckChecks;
	private int unstickAllowedAt;
	private double lastTargetDistance = Double.MAX_VALUE;

	protected BossFight(MobType type, ServerLevel level, Vec3 centre, double radius) {
		this.type = type;
		this.level = level;
		this.centre = centre;
		this.radius = radius;
		this.shown = type.name();
		this.bar = new ServerBossEvent(UUID.randomUUID(), Txt.of("&c" + type.name()), BossEvent.BossBarColor.RED, BossEvent.BossBarOverlay.NOTCHED_10);
	}

	public static void init() {
		ServerTickEvents.END_SERVER_TICK.register(server -> {
			// Indexed: a fight may start another one while it ticks.
			for (int i = 0; i < ACTIVE.size(); i++) {
				BossFight fight = ACTIVE.get(i);
				try {
					fight.tick();
				} catch (RuntimeException e) {
					CivilCraft.LOGGER.error("Boss fight {} failed and was stopped", fight.type.id(), e);
					try {
						// Stopped the proper way, so whoever started the fight hears that it is over.
						fight.stop("&7The fight broke off.");
					} catch (RuntimeException again) {
						CivilCraft.LOGGER.error("Boss fight {} could not be stopped cleanly", fight.type.id(), again);
						fight.cleanup();
					}
				}
			}
			ACTIVE.removeIf(fight -> fight.ended);
		});
		DamageEvents.BEFORE_HIT.register(strike -> {
			BossFight fight = of(strike.victim());
			if (fight == null) {
				return;
			}
			// Drowning, suffocation, fall and fire never hurt a boss; everything else is scaled by the fight.
			strike.multiply(strike.kind() == Hit.Kind.ENVIRONMENT ? 0 : fight.damageTakenScale());
		});
		ServerLifecycleEvents.SERVER_STOPPING.register(server -> {
			for (BossFight fight : List.copyOf(ACTIVE)) {
				fight.cleanup();
			}
			ACTIVE.clear();
		});
		CommandRegistrationCallback.EVENT.register((dispatcher, context, selection) -> dispatcher.register(Commands.literal("cca")
			.then(Commands.literal("boss").requires(Perms.admin())
				.then(Commands.literal("stop").executes(c -> {
					int count = ACTIVE.size();
					for (BossFight fight : List.copyOf(ACTIVE)) {
						fight.stop("&7The fight was called off.");
					}
					c.getSource().sendSuccess(() -> Component.literal("Stopped " + count + " boss fight(s)."), false);
					return count;
				})))));
	}

	public static @Nullable BossFight of(Entity entity) {
		for (BossFight fight : ACTIVE) {
			if (fight.boss == entity) {
				return fight;
			}
		}
		return null;
	}

	public static List<BossFight> active() {
		return List.copyOf(ACTIVE);
	}

	/** Spawns the boss, raises the arena and starts the fight. */
	public final BossFight start() {
		boss = Mobs.spawn(type, level, centre, owner);
		baseMaxHp = Vitals.maxHp(boss) * Config.get().bossHealthMultiplier;
		if (Config.get().bossHealthMultiplier != 1) {
			Mobs.setMaxHp(boss, baseMaxHp);
		}
		setBase(Attributes.KNOCKBACK_RESISTANCE, 0.8);
		setBase(Attributes.FOLLOW_RANGE, radius * 2);
		arena = arenaless ? null : Arena.raise(level, centre, radius, arenaStyle.get());
		Sfx.play(level, centre, SoundEvents.WITHER_SPAWN, 1.2f, 0.7f);
		ACTIVE.add(this);
		if (emergeTicks > 0) {
			bury();
		}
		onStart();
		return this;
	}

	// Declared by subclasses, in their constructor.

	protected final void move(Move move) {
		moves.add(move);
	}

	/** Runs {@code onEnter} once when HP first drops to {@code belowFraction} (0.5 = half); each one raises the phase by 1. */
	protected final void phase(double belowFraction, Runnable onEnter) {
		phases.add(new Phase(belowFraction, onEnter));
		phases.sort(Comparator.comparingDouble(Phase::below).reversed());
	}

	/** The boss's plain melee hit, used whenever the target is in reach and no move is running. */
	protected final void basicAttack(double damage, double cooldownSeconds) {
		this.basicDamage = damage;
		this.basicCooldown = Math.max(10, (int) Math.round(cooldownSeconds * 20));
	}

	/** After this long, cooldowns shorten and every hit lands harder. */
	protected final void enrageAfter(double seconds) {
		this.enrageAt = (int) Math.round(seconds * 20);
	}

	/** Rolled for every participant with at least {@code minimumShare} of the damage. */
	protected final void loot(Loot table, double minimumShare) {
		this.loot = table;
		this.minShare = minimumShare;
	}

	/**
	 * The fight moves the boss itself (flying and burrowing bosses): the boss is never judged stuck and never teleported
	 * beside a player for failing to walk there.
	 */
	protected final void selfMoving() {
		selfMoving = true;
	}

	/** For fights that only need the leash: no pillars or glyphs are raised. */
	protected final void withoutArena() {
		arenaless = true;
	}

	protected final void arenaStyle(Arena.Options style) {
		this.arenaStyle = () -> style;
	}

	/** For styles that need the world (terrain blocks): read when the arena rises, so a fight can be built without a level. */
	protected final void arenaStyle(Supplier<Arena.Options> style) {
		this.arenaStyle = style;
	}

	/** The arena stays up this many ticks after the fight ends before it sinks away. */
	protected final void arenaLingers(int ticks) {
		this.arenaLinger = ticks;
	}

	/**
	 * The boss starts buried and climbs out over this many ticks, invulnerable and idle. Nothing it does, no move and
	 * no basic attack, starts before it stands.
	 */
	protected final void emerge(int ticks) {
		this.emergeTicks = ticks;
	}

	/** Casts this move as soon as the boss is free (phase moves that are used once, or at once on entering a phase). */
	protected final void castNext(Move move) {
		this.forced = move;
	}

	/** Shows {@code name} on the boss bar and the name plate in place of the type's name. Call from {@link #onStart}. */
	protected final void rename(String name) {
		shown = name;
		bar.setName(Txt.of("&c" + name));
		Mobs.alias(boss, name);
	}

	protected final void barColour(BossEvent.BossBarColor colour) {
		bar.setColor(colour);
	}

	// Overridable.

	/** Max HP multiplier for this many participants. Called when a new player joins in; HP never scales back down. */
	protected double healthScale(int participants) {
		return 1;
	}

	/** Cooldown multiplier for this many participants (below 1 attacks more often). */
	protected double cadenceScale(int participants) {
		return 1;
	}

	/** Multiplier on every non-environmental hit the boss takes: below 1 while a mechanic shields it. */
	protected double damageTakenScale() {
		return 1;
	}

	/** Who is paid out when the boss dies: by default everyone with enough of the damage, rolled by their share. */
	protected void distributeLoot(Map<UUID, Double> shares, Vec3 at) {
		int qualified = (int) shares.values().stream().filter(share -> share >= minShare).count();
		shares.forEach((id, share) -> {
			ServerPlayer player = level.getServer().getPlayerList().getPlayer(id);
			if (share >= minShare && player != null && player.level() == level) {
				loot.dropFor(player, level, at, share, qualified);
			}
		});
	}

	/** Called after the plain melee hit landed on {@code target}: poison, hunger and the like. */
	protected void onBasicHit(LivingEntity target) {
	}

	protected void onStart() {
	}

	protected void onTick() {
	}

	protected void onDefeat() {
	}

	// For moves.

	public Mob boss() {
		return boss;
	}

	public ServerLevel level() {
		return level;
	}

	public Vec3 centre() {
		return centre;
	}

	public double radius() {
		return radius;
	}

	public int phase() {
		return phase;
	}

	public boolean enraged() {
		return enraged;
	}

	/** Key for {@link Mobs#spawn(MobType, ServerLevel, Vec3, String)}: adds spawned with it vanish with the fight. */
	public String owner() {
		return owner;
	}

	/** Participants who are alive, in survival and inside the arena right now. */
	public List<ServerPlayer> present() {
		return present;
	}

	/** {@code base} with the server's boss damage setting and the enrage bonus. */
	public double damage(double base) {
		double tuned = base * Config.get().bossDamageMultiplier;
		return enraged ? tuned * ENRAGE_DAMAGE : tuned;
	}

	/** Runs {@code action} after {@code ticks}, unless the fight has ended by then. */
	public void after(int ticks, Runnable action) {
		timers.add(new Timer(age + Math.max(1, ticks), action));
	}

	/** Runs when the fight ends, however it ends: stop tethers, sustained beams and the like here. */
	public void onCleanup(Runnable action) {
		cleanups.add(action);
	}

	/** Tracks a telegraph so it is cancelled with the fight, and runs {@code onFire} only if the fight is still on. */
	public Telegraph mark(Telegraph telegraph, Runnable onFire) {
		marks.add(telegraph);
		telegraph.onFire(() -> {
			if (!ended) {
				onFire.run();
			}
		});
		return telegraph;
	}

	/**
	 * Damages every participant inside the telegraph's footprint who can see its centre (or stands right on it), so
	 * a marker that spills through a wall does not hit the room behind. Knockback pushes away from {@code from}.
	 */
	public List<ServerPlayer> hit(Telegraph telegraph, double amount, double knockback, Vec3 from) {
		return hit(telegraph, amount, knockback, from, false);
	}

	/** {@code rapid} skips the invulnerability window, for storms that land several times a second. */
	public List<ServerPlayer> hit(Telegraph telegraph, double amount, double knockback, Vec3 from, boolean rapid) {
		Vec3 middle = telegraph.scene().pos().add(0, 1.2, 0);
		List<ServerPlayer> hit = new ArrayList<>();
		Hit strike = Hit.mob(damage(amount)).knockback(0);
		for (ServerPlayer player : present) {
			if (telegraph.contains(player.position()) && canSee(middle, player) && Damage.deal(player, boss, rapid ? strike.ignoringIFrames() : strike)) {
				if (knockback > 0) {
					Damage.knockback(player, from, knockback);
				}
				hit.add(player);
			}
		}
		return hit;
	}

	/** The wind-up tell every move starts with: a sound, an arm swing and a puff at the boss's feet. */
	public void cue(SoundEvent sound, float pitch) {
		Sfx.play(level, boss.position(), sound, 2f, pitch);
		boss.swingForAttack(InteractionHand.MAIN_HAND);
		level.sendParticles(ParticleTypes.POOF, boss.getX(), boss.getY() + 0.2, boss.getZ(), 20, boss.getBbWidth() / 2, 0.1, boss.getBbWidth() / 2, 0.02);
	}

	/** The boss turns to this point and keeps facing it for the rest of the wind-up. */
	public void face(Vec3 point) {
		this.facing = point;
	}

	/** The boss stands dazed for this long: no moves, no basic attacks, no walking. */
	public void stun(int ticks) {
		stunUntil = Math.max(stunUntil, age + ticks);
		Sfx.play(level, boss.position(), SoundEvents.ANVIL_LAND, 1.5f, 0.6f);
		level.sendParticles(ParticleTypes.CRIT, boss.getX(), boss.getY() + boss.getBbHeight(), boss.getZ(), 24, 0.6, 0.3, 0.6, 0.2);
	}

	public boolean stunned() {
		return age < stunUntil;
	}

	/** The move being wound up or recovered from right now, or null while the boss walks and swings plainly. */
	public @Nullable Move casting() {
		return casting;
	}

	/** The moves in the order they were declared, for tests that check every one against the catalog. */
	public List<Move> moves() {
		return List.copyOf(moves);
	}

	/** Ends the fight without a winner. */
	public void stop(String message) {
		if (ended) {
			return;
		}
		tell(message);
		ENDED.invoker().ended(this, false);
		cleanup();
	}

	private void tick() {
		if (ended) {
			return;
		}
		age++;
		if (boss.isDeadOrDying()) {
			defeat();
			return;
		}
		if (boss.isRemoved()) {
			stop("&7" + called() + " slipped away.");
			return;
		}
		runTimers();
		if (age % REFRESH_TICKS == 0) {
			refreshParticipants();
			if (present.isEmpty()) {
				absentTicks += REFRESH_TICKS;
				if (absentTicks >= ABANDON_TICKS) {
					stop("&7" + called() + " lost interest and sank back into the earth.");
					return;
				}
			} else {
				absentTicks = 0;
			}
			marks.removeIf(t -> t.ticksLeft() == 0);
		}
		bar.setProgress((float) Math.clamp(boss.getHealth() / boss.getMaxHealth(), 0, 1));
		if (age <= emergeTicks) {
			climb();
			onTick();
			return;
		}
		checkPhase();
		checkEnrage();
		if (casting != null) {
			holdForCast();
		} else if (age < stunUntil) {
			holdStunned();
		} else if (!walkBackToArena()) {
			LivingEntity target = target();
			if (target != null) {
				unstick(target);
				basicAttack(target);
				pickForced(target);
				pickMove(target);
			}
		}
		onTick();
	}

	private void runTimers() {
		if (timers.isEmpty()) {
			return;
		}
		dueBuffer.clear();
		Iterator<Timer> it = timers.iterator();
		while (it.hasNext()) {
			Timer timer = it.next();
			if (timer.due() <= age) {
				dueBuffer.add(timer);
				it.remove();
			}
		}
		for (Timer timer : dueBuffer) {
			if (!ended) {
				timer.action().run();
			}
		}
		dueBuffer.clear();
	}

	/** What people call this boss: the name it was given, or its type's when a phase is all that was added to that. */
	private String called() {
		return shown.startsWith(type.name()) ? type.name() : shown;
	}

	private void refreshParticipants() {
		for (ServerPlayer player : level.players()) {
			if (eligible(player) && horizontalDistance(player.position(), centre) <= radius) {
				participants.add(player.getUUID());
			}
		}
		participants.addAll(Damage.shares(boss).keySet());
		present.clear();
		for (UUID id : participants) {
			ServerPlayer player = level.getServer().getPlayerList().getPlayer(id);
			if (player != null && player.level() == level && eligible(player) && horizontalDistance(player.position(), centre) <= reach()) {
				present.add(player);
			}
		}
		for (ServerPlayer viewer : List.copyOf(bar.getPlayers())) {
			if (viewer.level() != level || horizontalDistance(viewer.position(), centre) > radius * 2) {
				bar.removePlayer(viewer);
			}
		}
		for (ServerPlayer player : level.players()) {
			if (horizontalDistance(player.position(), centre) <= radius * 2) {
				bar.addPlayer(player);
			}
		}
		if (present.size() > scaledFor) {
			scaledFor = present.size();
			Mobs.setMaxHp(boss, baseMaxHp * healthScale(scaledFor));
		}
	}

	/** The arena plus a margin: players this close still count as present, and the boss may chase them this far. */
	private double reach() {
		return radius + 4;
	}

	private static boolean eligible(ServerPlayer player) {
		return player.isAlive() && !player.isSpectator() && !player.isCreative();
	}

	private void checkPhase() {
		if (phase - 1 >= phases.size()) {
			return;
		}
		Phase next = phases.get(phase - 1);
		if (boss.getHealth() / boss.getMaxHealth() <= next.below()) {
			phase++;
			bar.setName(Txt.of("&c" + shown + " &7- Phase " + phase));
			Sfx.play(level, boss.position(), SoundEvents.WARDEN_ROAR, 2f, 0.8f);
			Shockwave.ring(level, boss.position(), 6, Shockwave.Options.DEFAULT);
			next.onEnter().run();
		}
	}

	private void checkEnrage() {
		if (!enraged && enrageAt > 0 && age >= enrageAt) {
			enraged = true;
			bar.setColor(BossEvent.BossBarColor.RED);
			bar.setName(Txt.of("&4&l" + shown + " &c(Enraged)"));
			tell("&4" + called() + " is enraged!");
			Sfx.play(level, boss.position(), SoundEvents.ENDER_DRAGON_GROWL, 2f, 0.6f);
		}
	}

	private @Nullable LivingEntity target() {
		if (present.isEmpty()) {
			return null;
		}
		// Only participants are fought: pets, villagers and golems that wander in are ignored.
		if (boss.getTarget() instanceof ServerPlayer current && present.contains(current) && current.isAlive()) {
			return current;
		}
		ServerPlayer nearest = null;
		for (ServerPlayer player : present) {
			if (nearest == null || player.distanceToSqr(boss) < nearest.distanceToSqr(boss)) {
				nearest = player;
			}
		}
		boss.setTarget(nearest);
		return nearest;
	}

	private void bury() {
		boss.setPermanentlyInvulnerable(true);
		boss.setNoAi(true);
		boss.setNoGravity(true);
		boss.noPhysics = true;
		boss.teleportTo(centre.x, centre.y - depth(), centre.z);
	}

	private double depth() {
		return boss.getBbHeight() + 0.5;
	}

	/** One step of the rise: the boss glides up through the ground, shedding dirt, and is released when it stands. */
	private void climb() {
		double t = Math.min(1, (double) age / emergeTicks);
		boss.teleportTo(centre.x, centre.y - depth() * (1 - t), centre.z);
		if (age % 4 == 0) {
			level.sendParticles(ParticleTypes.POOF, centre.x, centre.y + 0.2, centre.z, 8, boss.getBbWidth() / 2, 0.1, boss.getBbWidth() / 2, 0.02);
			Sfx.play(level, centre, SoundEvents.GRAVEL.breakSound().orElseThrow().value(), 1.5f, 0.6f);
		}
		if (age >= emergeTicks) {
			boss.noPhysics = false;
			boss.setNoGravity(false);
			boss.setNoAi(false);
			boss.setPermanentlyInvulnerable(false);
			Shockwave.ring(level, centre, radius * 0.4, Shockwave.Options.DEFAULT);
			Sfx.play(level, centre, SoundEvents.WARDEN_EMERGE, 2f, 0.8f);
		}
	}

	private void holdStunned() {
		boss.getNavigation().stop();
		Vec3 motion = boss.getDeltaMovement();
		boss.setDeltaMovement(0, motion.y, 0);
		if (age % 6 == 0) {
			level.sendParticles(ParticleTypes.CRIT, boss.getX(), boss.getY() + boss.getBbHeight(), boss.getZ(), 4, 0.5, 0.2, 0.5, 0.1);
		}
	}

	private void pickForced(LivingEntity target) {
		if (forced != null) {
			Move move = forced;
			forced = null;
			cast(move, target);
		}
	}

	private void holdForCast() {
		boss.getNavigation().stop();
		if (castAge < casting.windupTicks()) {
			Vec3 motion = boss.getDeltaMovement();
			boss.setDeltaMovement(0, motion.y, 0);
			turnTo(facing);
			if (castAge % 4 == 0) {
				Sfx.circle(level, boss.position().add(0, 0.15, 0), boss.getBbWidth() * 0.8, ParticleTypes.SMOKE, 12);
			}
		}
		if (++castAge >= castEnd) {
			casting = null;
		}
	}

	private void pickMove(LivingEntity target) {
		if (age < nextMoveAt || moves.isEmpty()) {
			return;
		}
		double distance = boss.distanceTo(target);
		double total = 0;
		for (Move move : moves) {
			if (readyAt.getOrDefault(move, 0) <= age && move.usable(this, distance)) {
				total += move.weight();
			}
		}
		if (total <= 0) {
			return;
		}
		double roll = level.getRandom().nextDouble() * total;
		for (Move move : moves) {
			if (readyAt.getOrDefault(move, 0) <= age && move.usable(this, distance)) {
				roll -= move.weight();
				if (roll <= 0) {
					cast(move, target);
					return;
				}
			}
		}
	}

	private void cast(Move move, LivingEntity target) {
		casting = move;
		castAge = 0;
		castEnd = move.windupTicks() + move.recoveryTicks();
		facing = target.position();
		boss.getNavigation().stop();
		double cooldown = move.cooldownTicks() * cadenceScale(Math.max(1, present.size())) * (enraged ? ENRAGE_COOLDOWN : 1);
		readyAt.put(move, age + (int) cooldown);
		nextMoveAt = age + castEnd + MOVE_GAP_TICKS;
		move.start(this, target);
	}

	private void basicAttack(LivingEntity target) {
		if (basicDamage <= 0 || age - lastBasic < basicCooldown) {
			return;
		}
		double reach = boss.getBbWidth() / 2 + target.getBbWidth() / 2 + 1.5;
		if (boss.distanceTo(target) <= reach && boss.hasLineOfSight(target)) {
			lastBasic = age;
			boss.swingForAttack(InteractionHand.MAIN_HAND);
			if (Damage.deal(target, boss, Hit.mob(damage(basicDamage)))) {
				onBasicHit(target);
			}
		}
	}

	/** Walks back when it strays; leaps after 3 s and teleports after 6 s if the way back is blocked. True while outside. */
	private boolean walkBackToArena() {
		if (horizontalDistance(boss.position(), centre) <= reach()) {
			leashTicks = 0;
			return false;
		}
		leashTicks++;
		boss.setTarget(null);
		if (leashTicks % 20 == 1) {
			boss.getNavigation().moveTo(centre.x, centre.y, centre.z, 1.2);
		}
		if (leashTicks == 60) {
			Vec3 toward = centre.subtract(boss.position()).multiply(1, 0, 1).normalize();
			boss.setDeltaMovement(toward.x * 1.2, 0.9, toward.z * 1.2);
			Sfx.play(level, boss.position(), SoundEvents.RAVAGER_STUNNED, 1.5f, 0.8f);
		} else if (leashTicks >= 120) {
			blink(centre);
			leashTicks = 0;
		}
		return true;
	}

	/** No progress toward the target for a while: jump (out of water if need be), then teleport beside it with a warning. */
	private void unstick(LivingEntity target) {
		if (selfMoving || age % 20 != 0) {
			return;
		}
		double distance = boss.distanceTo(target);
		double reach = boss.getBbWidth() / 2 + target.getBbWidth() / 2 + 1.5;
		// A wide boss overlaps the terrain beside it without being stuck, so being "in a wall" only counts when it is also not getting anywhere.
		boolean stuck = distance > reach + 1 && (boss.isInWall() || lastTargetDistance - distance < 0.5);
		lastTargetDistance = distance;
		stuckChecks = stuck ? stuckChecks + 1 : 0;
		if (stuckChecks == 3) {
			Vec3 toward = target.position().subtract(boss.position()).multiply(1, 0, 1).normalize();
			double up = boss.isInWater() ? 1.1 : 0.6;
			boss.setDeltaMovement(toward.x * 0.6, up, toward.z * 0.6);
		} else if (stuckChecks >= 6 && age >= unstickAllowedAt) {
			stuckChecks = 0;
			unstickAllowedAt = age + 200;
			Vec3 away = boss.position().subtract(target.position()).multiply(1, 0, 1);
			Vec3 spot = target.position().add(away.lengthSqr() < 1e-4 ? new Vec3(2.5, 0, 0) : away.normalize().scale(2.5));
			Telegraph warning = mark(Telegraph.circle(level, spot, 1.5, 20, WARN_COLOUR), () -> blink(spot));
			Sfx.play(level, spot, SoundEvents.ENDERMAN_TELEPORT, 1.5f, 0.5f);
			casting = null;
			nextMoveAt = Math.max(nextMoveAt, age + warning.ticksLeft() + MOVE_GAP_TICKS);
		}
	}

	private void blink(Vec3 to) {
		level.sendParticles(ParticleTypes.PORTAL, boss.getX(), boss.getY() + 1, boss.getZ(), 60, 0.6, 1, 0.6, 0.4);
		boss.teleportTo(to.x, to.y, to.z);
		boss.setDeltaMovement(Vec3.ZERO);
		level.sendParticles(ParticleTypes.REVERSE_PORTAL, to.x, to.y + 1, to.z, 60, 0.6, 1, 0.6, 0.1);
		Sfx.play(level, to, SoundEvents.ENDERMAN_TELEPORT, 1.5f, 0.6f);
	}

	private void defeat() {
		Vec3 at = boss.position();
		Sfx.impactStack(level, at, 2);
		Sfx.play(level, at, SoundEvents.UI_TOAST_CHALLENGE_COMPLETE.value(), 1.5f, 1f);
		Shockwave.ring(level, at, radius * 0.6, Shockwave.Options.DEFAULT);
		Beam.sky(level, at, 80, 0xFFD24A);
		Map<UUID, Double> shares = Damage.shares(boss);
		tell("&6" + called() + " &7is down.");
		shares.entrySet().stream().sorted(Map.Entry.<UUID, Double>comparingByValue().reversed()).limit(3).forEach(e -> {
			ServerPlayer player = level.getServer().getPlayerList().getPlayer(e.getKey());
			String name = player != null ? player.getGameProfile().name() : "?";
			tell("&e" + name + " &7- " + Math.round(e.getValue() * 100) + "% of the damage");
		});
		distributeLoot(shares, at);
		onDefeat();
		ENDED.invoker().ended(this, true);
		cleanup();
	}

	private void cleanup() {
		if (ended) {
			return;
		}
		ended = true;
		casting = null;
		timers.clear();
		for (Telegraph mark : marks) {
			mark.cancel();
		}
		marks.clear();
		for (Runnable action : cleanups) {
			try {
				action.run();
			} catch (RuntimeException e) {
				CivilCraft.LOGGER.error("Boss cleanup failed", e);
			}
		}
		cleanups.clear();
		bar.removeAllPlayers();
		if (arena != null) {
			Arena closing = arena;
			if (arenaLinger > 0) {
				Tasks.later(arenaLinger, closing::close);
			} else {
				closing.close();
			}
		}
		// Removes the boss if it is still standing and every add the fight summoned.
		Mobs.endOwner(owner);
	}

	private void tell(String message) {
		for (ServerPlayer player : bar.getPlayers()) {
			Txt.send(player, message);
		}
	}

	private void turnTo(Vec3 point) {
		double dx = point.x - boss.getX(), dz = point.z - boss.getZ();
		if (dx * dx + dz * dz < 1e-4) {
			return;
		}
		float yaw = (float) Math.toDegrees(Math.atan2(-dx, dz));
		boss.setYRot(yaw);
		boss.setYHeadRot(yaw);
		boss.setYBodyRot(yaw);
	}

	private boolean canSee(Vec3 from, ServerPlayer player) {
		if (player.position().distanceToSqr(from.x, player.getY(), from.z) < 4) {
			return true;
		}
		ClipContext clip = new ClipContext(from, player.getEyePosition(), ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, CollisionContext.empty());
		return level.clip(clip).getType() == HitResult.Type.MISS;
	}

	private void setBase(Holder<Attribute> attribute, double value) {
		AttributeInstance instance = boss.getAttribute(attribute);
		if (instance != null) {
			instance.setBaseValue(value);
		}
	}

	private static double horizontalDistance(Vec3 a, Vec3 b) {
		double dx = a.x - b.x, dz = a.z - b.z;
		return Math.sqrt(dx * dx + dz * dz);
	}
}
