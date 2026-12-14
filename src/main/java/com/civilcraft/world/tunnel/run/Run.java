package com.civilcraft.world.tunnel.run;

import com.civilcraft.CivilCraft;
import com.civilcraft.core.Tasks;
import com.civilcraft.core.config.Config;
import com.civilcraft.core.player.Profiles;
import com.civilcraft.core.text.Sys;
import com.civilcraft.core.text.Txt;
import com.civilcraft.drius.Drius;
import com.civilcraft.economy.Coins;
import com.civilcraft.economy.Reason;
import com.civilcraft.gather.Gathering;
import com.civilcraft.items.CustomItems;
import com.civilcraft.mobs.Loot;
import com.civilcraft.mobs.Mobs;
import com.civilcraft.mobs.boss.BossFight;
import com.civilcraft.records.Records;
import com.civilcraft.slayer.Kit;
import com.civilcraft.vfx.Billboard;
import com.civilcraft.vfx.Clickable;
import com.civilcraft.vfx.Displays;
import com.civilcraft.vfx.Scene;
import com.civilcraft.vfx.SceneVfx;
import com.civilcraft.vfx.Sfx;
import com.civilcraft.vfx.Xf;
import com.civilcraft.world.capitol.Capitol;
import com.civilcraft.world.station.Dressing;
import com.civilcraft.world.tunnel.Copies;
import com.civilcraft.world.tunnel.Copies.Handle;
import com.civilcraft.world.tunnel.Depth;
import com.civilcraft.world.tunnel.Tunnel;
import eu.pb4.polymer.virtualentity.api.elements.BlockDisplayElement;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ThreadLocalRandom;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/**
 * One team's trip down the copies. It owns the team, the sample case, the copy they stand in, the bad copies of themselves
 * and the keeper, and moves through {@link Phase}s: wait for the copy, walk to origin, beat the keeper, then choose.
 */
final class Run {
	private static final double[] STAGES = {0.05, 0.3, 0.5, 0.7};
	private static final double KEEPER_WAKES = 36;
	private static final int MOB_CAP = 10;
	private static final double SIGN_GAP = 16;
	private static final double TUNNEL_SIZE = 0.6;
	private static final String MONUMENT_BLOCK = "minecraft:quartz_stairs";
	private static final int STACK = 64;

	private static int count;

	final int id = ++count;
	private final String owner = "tunnel_run:" + id;
	private final long seed = ThreadLocalRandom.current().nextLong();
	private final Random random = new Random(seed);
	private final boolean free;
	private final List<UUID> team = new ArrayList<>();
	private final List<UUID> fees = new ArrayList<>();
	private final Map<UUID, Doubles.Look> looks = new HashMap<>();
	private final SampleCase sample = new SampleCase();
	private final List<Scene> scenery = new ArrayList<>();
	private Phase phase = Phase.BUILDING;
	private int depth;
	private int named;
	private int stage;
	private double startDistance = 1;
	private long windowEnd;
	private @Nullable Handle copy;
	private @Nullable Handle previous;
	private Vec3 tunnel = Vec3.ZERO;
	private @Nullable BlockDisplayElement pane;
	private @Nullable Keeper keeper;

	private Run(List<ServerPlayer> players, boolean free) {
		this.free = free;
		for (ServerPlayer player : players) {
			team.add(player.getUUID());
			if (!free) {
				fees.add(player.getUUID());
			}
		}
	}

	/** Starts a run for these contractors, who have paid unless {@code free}. The first copy is built at {@code firstDepth}. */
	static Run launch(List<ServerPlayer> players, int firstDepth, boolean free) {
		Run run = new Run(players, free);
		TunnelRuns.add(run);
		run.tell("Transfer under way.");
		Copies.capture(Tasks.server().overworld(), Capitol.center(), Config.get().tunnelRadius).whenComplete((scan, error) -> {
			if (run.phase == Phase.ENDED) {
				return;
			}
			if (error != null) {
				run.fail(error);
				return;
			}
			try {
				run.copy = Copies.build(firstDepth, scan, run.seed);
			} catch (RuntimeException failure) {
				run.fail(failure);
				return;
			}
			run.awaitCopy();
		});
		return run;
	}

	Phase phase() {
		return phase;
	}

	int depth() {
		return depth;
	}

	boolean has(UUID player) {
		return team.contains(player);
	}

	SampleCase sample() {
		return sample;
	}

	String owner() {
		return owner;
	}

	/** Whole seconds left in this copy's window. */
	int windowSeconds() {
		return (int) Math.max(0, (windowEnd - Tasks.tick() + 19) / 20);
	}

	double distanceToOrigin(ServerPlayer player) {
		return Math.hypot(player.getX() - tunnel.x, player.getZ() - tunnel.z);
	}

	private void go(Phase to) {
		if (!phase.canGo(to)) {
			throw new IllegalStateException("A run cannot go from " + phase + " to " + to);
		}
		phase = to;
	}

	private List<ServerPlayer> online() {
		List<ServerPlayer> players = new ArrayList<>();
		for (UUID id : team) {
			ServerPlayer player = Tasks.server().getPlayerList().getPlayer(id);
			if (player != null) {
				players.add(player);
			}
		}
		return players;
	}

	private void tell(String text) {
		for (ServerPlayer player : online()) {
			Sys.say(player, text);
		}
	}

	private void awaitCopy() {
		Handle building = copy;
		building.ready().whenComplete((done, error) -> {
			if (phase == Phase.ENDED || building != copy) {
				return;
			}
			if (error != null) {
				fail(error);
			} else {
				arrive();
			}
		});
	}

	/** The first copy never came: the fees go back. A later one failing sends the team home with the case as it stands. */
	private void fail(Throwable error) {
		CivilCraft.LOGGER.warn("A tunnel copy could not be built", error);
		if (depth == 0) {
			for (UUID id : fees) {
				Coins.give(id, Config.get().transferFee, Reason.TUNNEL_RUN, "Transfer fee returned");
			}
			tell("Transfer cancelled. Fee returned.");
			for (ServerPlayer player : online()) {
				TunnelRuns.home(player);
			}
			end();
		} else {
			finish("Transfer cancelled.");
		}
	}

	private void arrive() {
		Handle here = copy;
		Handle old = previous;
		previous = null;
		clearScenery();
		go(Phase.EXPLORING);
		depth = here.depth();
		BlockPos edge = here.edge();
		BlockPos stand = here.propSpot(MONUMENT_BLOCK);
		tunnel = new Vec3(stand.getX() + 0.5, stand.getY() + (here.level().getBlockState(stand).isAir() ? 0 : 1), stand.getZ() + 0.5);
		Vec3 start = Vec3.atBottomCenterOf(edge);
		startDistance = Math.max(1, Math.hypot(tunnel.x - start.x, tunnel.z - start.z));
		float yaw = yawToward(start, tunnel);
		looks.clear();
		for (ServerPlayer player : online()) {
			looks.put(player.getUUID(), Doubles.look(player));
			player.teleportTo(here.level(), start.x, start.y, start.z, Set.of(), yaw, 0, true);
			RunData data = Profiles.of(player).get(RunData.KEY);
			data.deepest = Math.max(data.deepest, depth);
			Profiles.of(player).markDirty();
			Records.tunnelDepth(player, depth);
			Sys.say(player, "Proceed to origin.");
		}
		buildScenery(here, start);
		Drius.copyReady(here);
		stage = 0;
		keeper = null;
		windowEnd = Tasks.tick() + Config.get().tunnelWindowMinutes * 1200L;
		if (old != null) {
			Copies.release(old);
		}
	}

	/** Facing from {@code from} to {@code to}, as a yaw. */
	private static float yawToward(Vec3 from, Vec3 to) {
		return (float) Math.toDegrees(Math.atan2(-(to.x - from.x), to.z - from.z));
	}

	private void buildScenery(Handle here, Vec3 start) {
		ServerLevel level = here.level();
		Vec3 toward = Kit.flat(tunnel.subtract(start));
		float signYaw = yawToward(tunnel, start);
		double length = Math.hypot(tunnel.x - start.x, tunnel.z - start.z);
		int number = 0;
		for (double along = 4; along < length - 8; along += SIGN_GAP) {
			int x = (int) Math.floor(start.x + toward.x * along - toward.z * 2.5);
			int z = (int) Math.floor(start.z + toward.z * along + toward.x * 2.5);
			Vec3 spot = new Vec3(x + 0.5, level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x, z), z + 0.5);
			List<Component> lines = List.of(Txt.of("&e&l" + Names.sign("ORIGIN", depth, seed + number++)), Txt.of("&e↑"));
			Billboard board = Billboard.create(level, spot.add(0, 1.6, 0), signYaw, lines).facesViewer(false).scale(1.5f);
			board.scene().add(Displays.skyLit(Displays.block(Blocks.OAK_PLANKS.defaultBlockState(), Xf.at(0, -0.8, 0).scale(0.14f, 1.6f, 0.14f).centered())));
			scenery.add(board.scene());
		}
		Scene host = Scene.at(level, tunnel).budget(SceneVfx.Kind.ESSENTIAL, 14);
		pane = Gateway.build(host, Gateway.SHUT_COLOUR, (float) TUNNEL_SIZE);
		Clickable.attach(host, 2.6f, 4.4f, (player, attack) -> use(player));
		Dressing.label(host, 7 * TUNNEL_SIZE + 0.9, Txt.of("&b&l" + Names.sign("ORIGIN", depth, seed)));
		host.start();
		scenery.add(host);
	}

	private void clearScenery() {
		for (Scene scene : scenery) {
			scene.stop();
		}
		scenery.clear();
		pane = null;
	}

	/** Once a second: the window, the bad copies and the keeper. */
	void tick() {
		if (phase == Phase.ENDED || phase == Phase.BUILDING) {
			return;
		}
		if (Tasks.tick() >= windowEnd) {
			sample.scale(SampleCase.WINDOW_SHARE);
			finish("Transfer window closed.");
			return;
		}
		if (phase != Phase.EXPLORING) {
			return;
		}
		ServerPlayer lead = lead();
		if (lead == null) {
			return;
		}
		double distance = distanceToOrigin(lead);
		double progress = Math.clamp(1 - distance / startDistance, 0, 1);
		while (stage < STAGES.length && progress >= STAGES[stage]) {
			stage++;
			spawnGroup(lead, distance);
		}
		if (distance <= KEEPER_WAKES) {
			wakeKeeper();
		}
	}

	/** The contractor closest to the tunnel. */
	private @Nullable ServerPlayer lead() {
		ServerLevel level = copy == null ? null : copy.level();
		return online().stream().filter(player -> player.level() == level).min(Comparator.comparingDouble(this::distanceToOrigin)).orElse(null);
	}

	private void spawnGroup(ServerPlayer lead, double distance) {
		int alive = (int) Mobs.ownedBy(owner).stream().filter(Mob::isAlive).count();
		int size = Math.min(MOB_CAP - alive, 2 + depth / 2 + random.nextInt(2));
		if (size <= 0 || looks.isEmpty()) {
			return;
		}
		Vec3 toward = Kit.flat(tunnel.subtract(lead.position()));
		double ahead = Math.min(22, distance * 0.6);
		Vec3 around = lead.position().add(toward.scale(ahead));
		List<Doubles.Look> who = List.copyOf(looks.values());
		for (int i = 0; i < size; i++) {
			Doubles.Look look = who.get(random.nextInt(who.size()));
			Doubles.spawn(lead.level(), around, look, depth, seed + named++, owner, id, random);
		}
		Sfx.play(lead.level(), around, SoundEvents.PORTAL_AMBIENT, 1.5f, 0.6f);
	}

	private void wakeKeeper() {
		go(Phase.KEEPER);
		Doubles.Look best = looks.values().stream().max(Comparator.comparingDouble(Doubles.Look::score)).orElseThrow();
		ServerLevel level = copy.level();
		Vec3 toward = Kit.flat(Vec3.atCenterOf(copy.edge()).subtract(tunnel));
		Vec3 centre = Kit.ground(level, tunnel.x + toward.x * 4, tunnel.z + toward.z * 4, tunnel.y);
		keeper = new Keeper(level, centre, depth, best, Names.name(best.name(), depth, seed ^ depth));
		keeper.start();
	}

	/** The keeper fight ended. A win opens the tunnel; a fight that fell apart leaves the keeper to wake again. */
	void keeperEnded(BossFight fight, boolean defeated) {
		if (fight != keeper || phase == Phase.ENDED) {
			return;
		}
		keeper = null;
		if (defeated) {
			sample.addKeeper(depth, random);
			open();
		} else if (phase == Phase.KEEPER) {
			phase = Phase.EXPLORING;
		}
	}

	private void open() {
		go(Phase.OPEN);
		if (pane != null) {
			pane.setBlockState(Displays.glass(Gateway.OPEN_COLOUR));
		}
		Sfx.play(copy.level(), tunnel, SoundEvents.END_PORTAL_SPAWN, 2f, 0.8f);
		tell("Origin reached. The tunnel is open.");
	}

	/** Admin: the keeper falls now, whether or not it has woken. */
	boolean skip() {
		if (keeper != null && phase == Phase.KEEPER) {
			keeper.boss().kill(copy.level());
			return true;
		}
		if (phase == Phase.EXPLORING) {
			sample.addKeeper(depth, random);
			open();
			return true;
		}
		return false;
	}

	void killed() {
		sample.addKill(depth, random);
	}

	private void use(ServerPlayer player) {
		if (!has(player.getUUID())) {
			return;
		}
		if (phase == Phase.OPEN) {
			new TunnelMenu(player, this).open();
		} else {
			Txt.send(player, "&cThe tunnel is shut.");
		}
	}

	/** Continue to origin: the next copy is made from this one, or at the last copy the team is put back at the real Capitol. */
	void next() {
		if (phase != Phase.OPEN) {
			return;
		}
		if (depth >= Depth.runStops()) {
			for (ServerPlayer player : online()) {
				Records.tunnelEnd(player);
			}
			sample.scale(SampleCase.END_BONUS);
			finish("Transfer complete. Welcome back to Sigma-7.");
			return;
		}
		go(Phase.BUILDING);
		tell("Transfer under way.");
		previous = copy;
		try {
			copy = Copies.buildNext(previous, seed + depth);
		} catch (RuntimeException failure) {
			fail(failure);
			return;
		}
		awaitCopy();
	}

	/** Signal for recovery: back to the site with everything collected. */
	void recover() {
		if (phase != Phase.ENDED) {
			finish("Transfer complete.");
		}
	}

	/** Pays the case out evenly, puts everyone back at the site and closes the run. */
	void finish(String line) {
		List<ServerPlayer> here = online();
		// The pieces that do not divide go to the first ones dealt to, so the list starts somewhere else each time.
		Collections.shuffle(here);
		List<SampleCase.Payout> parts = sample.deal(Math.max(1, team.size()));
		for (int i = 0; i < here.size(); i++) {
			ServerPlayer player = here.get(i);
			Sys.say(player, line);
			pay(player, parts.get(i));
			TunnelRuns.home(player);
		}
		end();
	}

	/** A contractor dies in the copy or disconnects: recovered at once with half of their share, and the rest stays in the case. */
	void leaveEarly(ServerPlayer player, boolean disconnected) {
		SampleCase.Payout share = sample.leave(Math.max(1, team.size()), SampleCase.DEATH_SHARE);
		team.remove(player.getUUID());
		looks.remove(player.getUUID());
		if (disconnected) {
			if (share.coins() > 0) {
				Coins.give(player.getUUID(), share.coins(), Reason.TUNNEL_RUN, "Sample case");
			}
			RunData data = Profiles.of(player).get(RunData.KEY);
			share.items().forEach((item, amount) -> data.owed.merge(item, amount, Integer::sum));
			Profiles.of(player).markDirty();
		} else {
			// The death is still being handled: the move waits a tick.
			Tasks.later(1, () -> {
				pay(player, share);
				TunnelRuns.home(player);
			});
		}
		if (team.isEmpty()) {
			end();
		}
	}

	private void end() {
		if (phase == Phase.ENDED) {
			return;
		}
		phase = Phase.ENDED;
		TunnelRuns.remove(this);
		clearScenery();
		if (keeper != null) {
			keeper.stop("&7The keeper stands down.");
		}
		Mobs.endOwner(owner);
		if (copy != null) {
			Copies.release(copy);
		}
		if (previous != null) {
			Copies.release(previous);
		}
		team.clear();
	}

	/** Hands over coins and items and says what was paid. */
	static void pay(ServerPlayer player, SampleCase.Payout payout) {
		if (payout.coins() > 0) {
			Coins.give(player.getUUID(), payout.coins(), Reason.TUNNEL_RUN, "Sample case");
		}
		give(player, payout.items());
		Sys.say(player, "Case paid: " + payout.describe(Run::itemName) + ".");
	}

	static void give(ServerPlayer player, Map<String, Integer> items) {
		items.forEach((item, amount) -> {
			for (int left = amount; left > 0; left -= STACK) {
				ItemStack stack = Loot.resolve(item, Math.min(left, STACK));
				if (stack != null) {
					Gathering.give(player, stack);
				}
			}
		});
	}

	static String itemName(String id) {
		var item = CustomItems.get(id);
		return item == null ? id : item.name();
	}
}
