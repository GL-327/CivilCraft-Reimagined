package com.civilcraft.world.tunnel;

import com.civilcraft.CivilCraft;
import com.civilcraft.core.Tasks;
import com.civilcraft.core.text.Txt;
import com.civilcraft.economy.Coins;
import com.civilcraft.economy.Reason;
import com.civilcraft.gather.Gathering;
import com.civilcraft.mobs.Loot;
import com.civilcraft.vfx.Beam;
import com.civilcraft.vfx.Clickable;
import com.civilcraft.vfx.Displays;
import com.civilcraft.vfx.FloatingItem;
import com.civilcraft.vfx.Fx;
import com.civilcraft.vfx.Scene;
import com.civilcraft.vfx.SceneVfx;
import com.civilcraft.vfx.Sfx;
import com.civilcraft.vfx.Telegraph;
import com.civilcraft.vfx.Xf;
import com.civilcraft.world.boss.EventSites;
import eu.pb4.polymer.virtualentity.api.elements.BlockDisplayElement;
import eu.pb4.polymer.virtualentity.api.elements.TextDisplayElement;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.Iterator;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ThreadLocalRandom;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerBossEvent;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.RandomSource;
import net.minecraft.world.BossEvent;
import net.minecraft.world.entity.Display;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/**
 * One thin spot: a place in a copy where the void it formed in shows through. It is marked by a pillar of light and waits.
 * When someone walks into it, it opens and what the copy made badly comes up through it in waves. Hold it until the last
 * wave is down and a cache is left behind, one share for each person who fought there.
 *
 * <p>Everything it makes is its own and goes when it ends: the light, the creatures that are still standing, the boss bar
 * and the cache. A cache nobody opened is handed out to the people it was for.
 */
final class ThinSpot {
	enum Phase {
		MARKED, FIGHT, CACHE, DONE
	}

	static final int COLOUR = 0x3FE0C5;
	static final int DEEP = 0x0B1A1F;
	static final double OPEN_RADIUS = 5;
	static final double ARENA = 9;
	static final double FIGHT_RANGE = 28;
	static final double BAR_RANGE = 48;
	static final int MARKED_TICKS = 20 * 60 * 5;
	static final int FIGHT_TICKS = 20 * 60 * 4;
	static final int CACHE_TICKS = 20 * 90;
	static final int ABANDON_TICKS = 20 * 25;
	static final int WAVE_GAP = 50;
	static final String TAG = "cc_thin_spot";

	private final ServerLevel level;
	private final int copy;
	private final Vec3 centre;
	private final List<Mob> mobs = new ArrayList<>();
	private final Set<UUID> fought = new HashSet<>();
	private final Set<UUID> claimed = new HashSet<>();
	private final ServerBossEvent bar;
	private Phase phase = Phase.MARKED;
	private long phaseStart;
	private int wave;
	private long nextWave = -1;
	private int emptyTicks;
	private Beam beam;
	private Scene tear;
	private TextDisplayElement label;
	private BlockDisplayElement hole;
	private BlockDisplayElement rim;
	private FloatingItem cache;

	ThinSpot(ServerLevel level, int copy, Vec3 centre) {
		this.level = level;
		this.copy = copy;
		this.centre = centre;
		this.phaseStart = Tasks.tick();
		this.bar = new ServerBossEvent(UUID.randomUUID(), Txt.of("&3Thin Spot"), BossEvent.BossBarColor.BLUE, BossEvent.BossBarOverlay.NOTCHED_10);
	}

	int copy() {
		return copy;
	}

	ServerLevel level() {
		return level;
	}

	Vec3 centre() {
		return centre;
	}

	Phase phase() {
		return phase;
	}

	boolean done() {
		return phase == Phase.DONE;
	}

	// ------------------------------------------------------------------ the mark

	void mark() {
		beam = Beam.sky(level, centre, MARKED_TICKS + FIGHT_TICKS, COLOUR);
		tear = Scene.at(level, centre).budget(SceneVfx.Kind.ESSENTIAL, 3);
		// A square of nothing lying on the ground, turning slowly, with a thin edge of light around it.
		hole = tear.add(Displays.fullBright(Displays.block(Displays.concrete(DEEP), holePose(0, 3.2f))));
		rim = tear.add(Displays.fullBright(Displays.block(Displays.glass(COLOUR), holePose(45, 3.6f))));
		label = tear.add(Displays.billboard(Displays.fullBright(Displays.text(Txt.of("&3&lThin Spot\n&7Something shows through"),
			Xf.at(0, 3.4, 0).scale(1.1f))), Display.BillboardConstraints.CENTER));
		int[] turn = {0};
		tear.every(20, () -> {
			turn[0] += 30;
			tear.tween(hole, holePose(turn[0], 3.2f), 20);
			tear.tween(rim, holePose(45 - turn[0] * 0.6f, 3.6f), 20);
		});
		tear.every(10, () -> level.sendParticles(ParticleTypes.REVERSE_PORTAL, centre.x, centre.y + 0.4, centre.z, 6, 1.3, 0.2, 1.3, 0.02));
		tear.every(50, () -> Fx.ring(level, centre.add(0, 0.08, 0), 4.5, COLOUR, 30, "ring_dotted"));
		tear.start();
		Sfx.play(level, centre, SoundEvents.BEACON_ACTIVATE, 2f, 0.5f);
	}

	private static Xf holePose(float degrees, float size) {
		return Xf.at(0, -0.18, 0).rotY(degrees).scale(size * 0.7f, 0.24f, size * 0.7f).pivot(0.5f, 0, 0.5f);
	}

	/** One call a second from {@link Anomalies}. */
	void tick() {
		long now = Tasks.tick();
		switch (phase) {
			case MARKED -> {
				if (now - phaseStart > MARKED_TICKS) {
					fade("&7The thin spot closed over.");
					return;
				}
				for (ServerPlayer player : near(OPEN_RADIUS + 1)) {
					if (horizontal(player.position()) <= OPEN_RADIUS && Math.abs(player.getY() - centre.y) < 6) {
						open();
						return;
					}
				}
			}
			case FIGHT -> fightTick(now);
			case CACHE -> {
				if (now - phaseStart > CACHE_TICKS) {
					handOut();
				}
			}
			default -> {
			}
		}
		refreshBar();
	}

	/** Every few ticks while fighting: drops creatures that are gone and sends the strays back at someone. */
	void quickTick() {
		if (phase != Phase.FIGHT) {
			return;
		}
		for (Iterator<Mob> it = mobs.iterator(); it.hasNext(); ) {
			Mob mob = it.next();
			if (!mob.isAlive() || mob.isRemoved()) {
				it.remove();
			} else if (horizontal(mob.position()) > FIGHT_RANGE + 12) {
				// Wandered off or knocked far away: it goes back into the void rather than hold the fight up.
				mob.discard();
				it.remove();
			} else if (mob.getTarget() == null || !mob.getTarget().isAlive()) {
				ServerPlayer target = nearest();
				if (target != null) {
					mob.setTarget(target);
				}
			}
		}
	}

	// ------------------------------------------------------------------ the fight

	private void open() {
		phase = Phase.FIGHT;
		phaseStart = Tasks.tick();
		nextWave = phaseStart + 30;
		Telegraph.ring(level, centre, ARENA - 0.6, ARENA, 40, COLOUR);
		Fx.dome(level, centre, 3.5, COLOUR, 30);
		Sfx.play(level, centre, SoundEvents.WARDEN_EMERGE, 1.6f, 1.4f);
		Sfx.play(level, centre, SoundEvents.END_PORTAL_SPAWN, 1.2f, 1.6f);
		label.setText(Txt.of("&3&lThin Spot\n&7Something is coming up"));
		tear.touch();
		say("&3The thin spot opens. Things come up through it.");
	}

	private void fightTick(long now) {
		List<ServerPlayer> near = near(FIGHT_RANGE);
		for (ServerPlayer player : near) {
			fought.add(player.getUUID());
		}
		if (near.isEmpty()) {
			emptyTicks += 20;
			if (emptyTicks > ABANDON_TICKS) {
				fade("&7Nobody held the thin spot. It closed over.");
				return;
			}
		} else {
			emptyTicks = 0;
		}
		if (now - phaseStart > FIGHT_TICKS) {
			fade("&7The thin spot closed over before it was held.");
			return;
		}
		if (!mobs.isEmpty() || near.isEmpty()) {
			return;
		}
		if (nextWave < 0) {
			nextWave = now + WAVE_GAP;
		}
		if (now < nextWave) {
			return;
		}
		nextWave = -1;
		if (wave < AnomalyLoot.waves(copy)) {
			spawnWave(near.size());
		} else {
			leaveCache();
		}
	}

	private void spawnWave(int people) {
		wave++;
		int count = AnomalyLoot.perWave(copy, people);
		RandomSource random = level.getRandom();
		for (int i = 0, tries = 0; i < count && tries < count * 4; tries++) {
			double angle = random.nextDouble() * Math.PI * 2;
			double reach = 3 + random.nextDouble() * (ARENA - 4);
			Vec3 spot = EventSites.ground(level, (int) Math.floor(centre.x + Math.cos(angle) * reach), (int) Math.floor(centre.z + Math.sin(angle) * reach));
			if (spot == null || Math.abs(spot.y - centre.y) > 8) {
				continue;
			}
			// A plain spawn of the copy, so the creature rolls its level, tier and faults from this depth like any other there.
			Mob mob = CopySpawns.pick(copy, random).spawn(level, BlockPos.containing(spot), EntitySpawnReason.NATURAL);
			if (mob == null) {
				continue;
			}
			i++;
			mob.setPersistenceRequired();
			mob.addTag(TAG);
			ServerPlayer target = nearest();
			if (target != null) {
				mob.setTarget(target);
			}
			mobs.add(mob);
			Fx.pillar(level, spot, 3.2, 0.45, COLOUR, 14);
			level.sendParticles(ParticleTypes.REVERSE_PORTAL, spot.x, spot.y + 0.6, spot.z, 24, 0.3, 0.6, 0.3, 0.08);
		}
		if (mobs.isEmpty()) {
			// Nowhere to stand around the spot. Try again shortly rather than skip a wave.
			wave--;
			return;
		}
		Sfx.play(level, centre, SoundEvents.SCULK_CLICKING, 1.6f, 0.7f);
		Fx.ring(level, centre.add(0, 0.1, 0), ARENA, COLOUR, 16);
		label.setText(Txt.of("&3&lThin Spot\n&7Wave " + wave + " of " + AnomalyLoot.waves(copy)));
		tear.touch();
	}

	// ------------------------------------------------------------------ the cache

	private void leaveCache() {
		phase = Phase.CACHE;
		phaseStart = Tasks.tick();
		if (beam != null) {
			beam.stop();
			beam = null;
		}
		label.setText(Txt.of("&b&lCache\n&7Click to open"));
		tear.touch();
		cache = FloatingItem.levitate(level, centre, new ItemStack(Items.VAULT), new FloatingItem.Options(1.4, 0.15, 1.6f, 120, 10));
		cache.flash(COLOUR);
		Clickable.attach(cache.scene(), 1.8f, 2.8f, (player, attack) -> claim(player));
		Sfx.play(level, centre, SoundEvents.AMETHYST_BLOCK_RESONATE, 1.4f, 0.8f);
		say("&bThe thin spot settled. It left a cache behind.");
	}

	private void claim(ServerPlayer player) {
		if (phase != Phase.CACHE || player.level() != level) {
			return;
		}
		if (!fought.contains(player.getUUID())) {
			Txt.actionBar(player, "&7This cache is for the people who held the thin spot.");
			return;
		}
		if (!claimed.add(player.getUUID())) {
			Txt.actionBar(player, "&7You already took your share.");
			return;
		}
		reward(player);
		cache.burst();
		if (claimed.containsAll(fought)) {
			finish();
		}
	}

	/** The cache ran out of time: everyone it was for who is still here gets their share anyway. */
	private void handOut() {
		for (UUID id : fought) {
			if (claimed.contains(id)) {
				continue;
			}
			ServerPlayer player = level.getServer().getPlayerList().getPlayer(id);
			if (player != null && player.level() == level) {
				claimed.add(id);
				reward(player);
			}
		}
		finish();
	}

	private void reward(ServerPlayer player) {
		long coins = AnomalyLoot.coins(copy);
		List<String> got = new ArrayList<>();
		if (Coins.purse(player.getUUID()) <= Coins.MAX_BALANCE - coins) {
			Coins.give(player.getUUID(), coins, Reason.MOB_KILL, "Thin spot in copy " + copy);
			got.add("&6" + Txt.num(coins) + " coins");
		}
		for (AnomalyLoot.Find find : AnomalyLoot.cache(copy, ThreadLocalRandom.current())) {
			ItemStack stack = Loot.resolve(find.item(), find.count());
			if (stack == null || stack.isEmpty()) {
				CivilCraft.LOGGER.warn("Thin spot cache item {} does not exist", find.item());
				continue;
			}
			String name = stack.getHoverName().getString();
			got.add("&f" + find.count() + "x " + name);
			Gathering.give(player, stack);
			if (find.rare()) {
				Txt.send(player, "&bAn odd find in the cache: &f" + name);
				Sfx.play(level, player.position(), SoundEvents.PLAYER_LEVELUP, 0.8f, 1.6f);
			}
		}
		Txt.send(player, "&bFrom the cache: " + String.join("&7, ", got) + "&b.");
		Sfx.play(level, player.position(), SoundEvents.AMETHYST_BLOCK_CHIME, 1.2f, 1.3f);
	}

	// ------------------------------------------------------------------ the end

	private void finish() {
		say("&7The thin spot is gone.");
		stop();
	}

	private void fade(String message) {
		say(message);
		Sfx.play(level, centre, SoundEvents.BEACON_DEACTIVATE, 1.5f, 0.6f);
		level.sendParticles(ParticleTypes.REVERSE_PORTAL, centre.x, centre.y + 1, centre.z, 80, 1.5, 1, 1.5, 0.1);
		stop();
	}

	/** Takes away everything it made. Safe to call more than once and after the copy has gone. */
	void stop() {
		if (phase == Phase.DONE) {
			return;
		}
		phase = Phase.DONE;
		for (Mob mob : mobs) {
			if (!mob.isRemoved()) {
				// A rider that came through with it goes too.
				mob.getPassengers().forEach(Entity::discard);
				mob.discard();
			}
		}
		mobs.clear();
		bar.removeAllPlayers();
		if (beam != null) {
			beam.stop();
			beam = null;
		}
		if (tear != null) {
			tear.stop();
		}
		if (cache != null) {
			cache.stop();
		}
	}

	// ------------------------------------------------------------------ the people around it

	/** What to show someone in the copy who is within reach of a spot that has not opened yet, or null. */
	@Nullable
	String hint(ServerPlayer player, double range) {
		if (phase != Phase.MARKED || player.level() != level) {
			return null;
		}
		double dx = centre.x - player.getX(), dz = centre.z - player.getZ();
		double distance = Math.hypot(dx, dz);
		if (distance > range || distance <= OPEN_RADIUS) {
			return null;
		}
		return "&3Thin spot &f" + AnomalyLoot.arrow(dx, dz, player.getYRot()) + " &7" + Math.round(distance) + "m";
	}

	private void refreshBar() {
		if (phase != Phase.FIGHT && phase != Phase.CACHE) {
			bar.removeAllPlayers();
			return;
		}
		int waves = AnomalyLoot.waves(copy);
		if (phase == Phase.FIGHT) {
			bar.setName(Txt.of("&3Thin Spot &8| &7copy " + copy + " &8| &fwave " + Math.max(1, wave) + " of " + waves));
			bar.setProgress((float) Math.clamp(1 - (Tasks.tick() - phaseStart) / (double) FIGHT_TICKS, 0, 1));
		} else {
			bar.setName(Txt.of("&bCache &8| &7open it before it goes"));
			bar.setProgress((float) Math.clamp(1 - (Tasks.tick() - phaseStart) / (double) CACHE_TICKS, 0, 1));
		}
		Set<ServerPlayer> keep = new HashSet<>(near(BAR_RANGE));
		for (ServerPlayer player : List.copyOf(bar.getPlayers())) {
			if (!keep.contains(player)) {
				bar.removePlayer(player);
			}
		}
		for (ServerPlayer player : keep) {
			bar.addPlayer(player);
		}
	}

	private void say(String message) {
		for (ServerPlayer player : near(BAR_RANGE)) {
			Txt.send(player, message);
		}
	}

	private @Nullable ServerPlayer nearest() {
		ServerPlayer best = null;
		double bestDistance = FIGHT_RANGE * FIGHT_RANGE;
		for (ServerPlayer player : level.players()) {
			double distance = player.position().distanceToSqr(centre);
			if (!player.isSpectator() && !player.isCreative() && player.isAlive() && distance < bestDistance) {
				best = player;
				bestDistance = distance;
			}
		}
		return best;
	}

	private List<ServerPlayer> near(double radius) {
		List<ServerPlayer> out = new ArrayList<>();
		for (ServerPlayer player : level.players()) {
			if (!player.isSpectator() && player.isAlive() && player.position().distanceToSqr(centre) <= radius * radius) {
				out.add(player);
			}
		}
		return out;
	}

	private double horizontal(Vec3 pos) {
		return Math.hypot(pos.x - centre.x, pos.z - centre.z);
	}
}
